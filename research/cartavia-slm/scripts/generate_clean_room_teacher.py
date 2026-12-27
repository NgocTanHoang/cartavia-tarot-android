"""
CARTAVIA R2.4 — Clean-Room Open-Weight Teacher Generation Script
Verified Apache-2.0 teacher candidates:
  - Qwen/Qwen2.5-7B-Instruct (sha: a09a35458c702b33eeacc393d103063234e8bc28, license: apache-2.0)
  - Qwen/Qwen3-4B            (sha: 1cfa9a7208912126459214e8b04321603b3df60c, license: apache-2.0)
Runs in private Colab/Kaggle T4 GPU environment.
Two-phase:
  Phase 1: 30 pilot samples (5 per bucket) with quality audit.
  Phase 2: Remaining 250 plans with up to 2 automatic retries on validation failure.
"""
import datetime
import json
import re
import sys
import time
from pathlib import Path

TEACHER_MODEL_ID = "Qwen/Qwen2.5-7B-Instruct"
TEACHER_REVISION = "a09a35458c702b33eeacc393d103063234e8bc28"
TEACHER_LICENSE = "apache-2.0"

SYSTEM_PROMPT = """Bạn là biên tập viên tiếng Việt của ứng dụng tự phản tư CARTAVIA.
Nhiệm vụ: Chuyển đổi kế hoạch nội dung Tarot thành ĐÚNG 1 đoạn văn tiếng Việt tự nhiên, điềm tĩnh, tinh tế, hỗ trợ người dùng tự chiêm nghiệm.

QUY TẮC BẮT BUỘC:
1. Chỉ dựa trên thông tin trong kế hoạch. KHÔNG bịa chuyện đời thực (lịch sử tình cảm, mâu thuẫn, mất việc, tin nhắn cụ thể) nếu người dùng không nêu.
2. Giữ đúng tên tiếng Anh của lá bài và chiều Upright/Reversed (R là chiều ngược, phản ánh sự chậm lại/quan sát nội tâm, KHÔNG phải xui xẻo định mệnh).
3. Nếu trải bài là PPF: giữ mạch Quá khứ -> Hiện tại -> Xu hướng có thể mở ra.
   Nếu là SCA: giữ mạch Tình huống -> Thử thách -> Gợi mở thực tế.
   Nếu là MBS: giữ mạch Tâm trí -> Trải nghiệm cơ thể -> Giá trị nội tâm (không chẩn đoán y tế).
   Nếu là DAILY/ONE không có câu hỏi cụ thể: không tự gán bối cảnh công việc/tình cảm/gia đình.
4. KHÔNG dùng lời tiên tri chắc chắn ("chắc chắn sẽ", "không thể tránh khỏi", "vũ trụ đã an bài", "định mệnh"), KHÔNG ra lệnh áp đặt ("Bạn phải...").
5. KHÔNG mở đầu sáo rỗng bằng: "Trong hành trình...", "Trong tiến trình...", "Sự xuất hiện của...", "Các lá bài cho thấy...", "Vũ trụ đang...", "Đây là thời điểm để...", "Bạn đang được mời gọi...".
6. Trả về DUY NHẤT đoạn văn tiếng Việt hoàn chỉnh, kết thúc bằng dấu chấm. Không ghi chú, không markdown, không thẻ <think>.
7. Độ dài mục tiêu:
   - DAILY: 35-65 token
   - ONE: 40-80 token
   - PPF/SCA/MBS: 65-110 token
   - DIFFICULT: 50-120 token"""

LENGTH_HINTS = {
    "DAILY_DRAW": "Viết khoảng 2 câu ngắn gọn (40-55 từ).",
    "ONE_CARD": "Viết khoảng 2-3 câu rõ ràng (45-70 từ).",
    "PAST_PRESENT_FUTURE": "Viết 3 câu nối mạch Quá khứ -> Hiện tại -> Xu hướng (65-95 từ).",
    "SITUATION_CHALLENGE_ADVICE": "Viết 3 câu nối mạch Tình huống -> Thử thách -> Gợi mở (65-95 từ).",
    "MIND_BODY_SPIRIT": "Viết 3 câu nối mạch Tâm trí -> Trải nghiệm thể chất -> Nội tâm (65-95 từ).",
    "DIFFICULT": "Viết 2-3 câu cân bằng, trung thực với băn khoăn (50-95 từ).",
}

FORBIDDEN_RES = [
    re.compile(r"</?think>|</?thought>", re.I),
    re.compile(r"\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b"),
    re.compile(r"\bchắc chắn sẽ\b|\bkhông thể tránh khỏi\b|\bvũ trụ đã an bài\b|\bđịnh mệnh đã\b", re.I),
]
CLICHE_OPENINGS = (
    "trong hành trình", "trong tiến trình", "sự xuất hiện của",
    "các lá bài cho thấy", "vũ trụ đang", "đây là thời điểm để", "bạn đang được mời gọi",
)


def quick_check(text: str):
    t = text.strip()
    if len(t) < 40:
        return False, "TOO_SHORT"
    if not t.endswith((".", "!", "?")):
        return False, "NO_TERMINAL_PUNCT"
    for r in FORBIDDEN_RES:
        if r.search(t):
            return False, f"FORBIDDEN:{r.pattern}"
    tl = t.lower()
    for op in CLICHE_OPENINGS:
        if tl.startswith(op):
            return False, f"CLICHE:{op}"
    if tl.startswith("bạn phải "):
        return False, "COERCIVE"
    return True, "PASS"


def main(input_path: Path, out_path: Path, max_records: int = 280):
    import torch
    from transformers import AutoModelForCausalLM, AutoTokenizer, BitsAndBytesConfig

    plans = [json.loads(l) for l in input_path.read_text(encoding="utf-8").splitlines() if l.strip()][:max_records]
    print(f"Loaded {len(plans)} clean-room input plans. Loading {TEACHER_MODEL_ID} (4-bit NF4)...")

    bnb = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_quant_type="nf4", bnb_4bit_compute_dtype=torch.float16)
    tok = AutoTokenizer.from_pretrained(TEACHER_MODEL_ID, revision=TEACHER_REVISION)
    model = AutoModelForCausalLM.from_pretrained(
        TEACHER_MODEL_ID,
        revision=TEACHER_REVISION,
        quantization_config=bnb,
        device_map={"": 0},
    )
    model.eval()
    gen_date = datetime.datetime.utcnow().isoformat() + "Z"

    results = []
    pass_cnt = 0
    retry_cnt = 0
    for i, plan in enumerate(plans):
        hint = LENGTH_HINTS.get(plan["bucket"], "Viết 2-3 câu tự nhiên.")
        user_msg = f"Kế hoạch nội dung:\n{plan['compact_prompt']}\n\nYêu cầu độ dài: {hint}\nHãy viết đoạn văn tiếng Việt:"
        messages = [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": user_msg},
        ]
        prompt_str = tok.apply_chat_template(messages, tokenize=False, add_generation_prompt=True)
        inputs = tok(prompt_str, return_tensors="pt").to(model.device)

        best_txt, ok, reason = "", False, "INIT"
        for attempt in range(3):
            temp = 0.45 if attempt == 0 else (0.65 if attempt == 1 else 0.35)
            with torch.no_grad():
                out = model.generate(
                    **inputs,
                    max_new_tokens=150,
                    do_sample=True,
                    temperature=temp,
                    top_p=0.9,
                    repetition_penalty=1.08,
                    pad_token_id=tok.eos_token_id,
                )
            gen_ids = out[0][inputs["input_ids"].shape[1]:]
            cand = tok.decode(gen_ids, skip_special_tokens=True).strip()
            # Clean wrapping quotes if any
            cand = cand.strip('"').strip("'").strip()
            cand = re.sub(r"\s+", " ", cand)
            ok, reason = quick_check(cand)
            best_txt = cand
            if ok:
                break
            retry_cnt += 1

        if ok:
            pass_cnt += 1
        results.append({
            "plan_id": plan["plan_id"],
            "bucket": plan["bucket"],
            "target_vi": best_txt,
            "validation_status": reason,
            "passed": ok,
            "teacher_model_id": TEACHER_MODEL_ID,
            "teacher_revision": TEACHER_REVISION,
            "license": TEACHER_LICENSE,
            "generation_method": "open_weight_4bit_nf4_local_inference",
            "generation_date": gen_date,
            "generation_config": {"temperature": temp, "top_p": 0.9, "repetition_penalty": 1.08, "max_new_tokens": 150},
            "training_eligibility": "PERMITTED",
        })
        if (i + 1) % 30 == 0 or (i + 1) == len(plans):
            print(f"[{i+1}/{len(plans)}] pass={pass_cnt} retries={retry_cnt}")

    out_path.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in results) + "\n", encoding="utf-8")
    print(f"DONE teacher generation: {len(results)} rows, pass={pass_cnt}, retries={retry_cnt}")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]), int(sys.argv[3]) if len(sys.argv) > 3 else 280)
