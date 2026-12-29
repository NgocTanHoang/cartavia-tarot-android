"""
Prepares and optionally pushes the private Kaggle Tesla T4 job for R3.3:
Generates 800 native card-name-free Vietnamese targets using verified Apache-2.0
teacher Qwen/Qwen2.5-7B-Instruct (rev a09a35458c702b33eeacc393d103063234e8bc28).
Zero Gemini data, zero journal data, zero public upload.
"""
from __future__ import annotations

import base64
import gzip
import json
import pathlib
import sys

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from eval_r3_1_pilot import build_card_lookups

PLANS_PATH = pathlib.Path("research/cartavia-slm/work/r3_3_plans_800.jsonl")
OUT_DIR = pathlib.Path("research/cartavia-slm/work/kaggle_r33_gen")

KERNEL_SCRIPT_TEMPLATE = r'''# CARTAVIA R3.3 — Private Tesla T4 Clean-Room Teacher Generation (800 records, P2 card-name-free)
# Teacher: Qwen/Qwen2.5-7B-Instruct (rev a09a35458c702b33eeacc393d103063234e8bc28, Apache-2.0)
# Zero Gemini outputs, zero user journal content.
import os
os.environ["CUDA_VISIBLE_DEVICES"] = "0"
os.environ["PYTORCH_CUDA_ALLOC_CONF"] = "expandable_segments:True"

import base64, datetime, gc, gzip, json, random, re, subprocess, sys, time
from collections import Counter
from pathlib import Path

subprocess.check_call([sys.executable, "-m", "pip", "install", "-q", "-U", "transformers>=4.49.0", "accelerate>=1.2.0", "bitsandbytes>=0.45.0", "sentencepiece"])

import torch
from transformers import AutoModelForCausalLM, AutoTokenizer, BitsAndBytesConfig

SEED = 42
TEACHER_ID = "Qwen/Qwen2.5-7B-Instruct"
TEACHER_REV = "a09a35458c702b33eeacc393d103063234e8bc28"
TEACHER_LICENSE = "apache-2.0"
BATCH_SIZE = 8
MAX_RETRIES = 2

random.seed(SEED)
torch.manual_seed(SEED)
torch.cuda.manual_seed_all(SEED)

PLANS_B64 = "__PLANS_B64__"
EN_NAMES_B64 = "__EN_NAMES_B64__"
VI_NAMES_B64 = "__VI_NAMES_B64__"

plans = [json.loads(l) for l in gzip.decompress(base64.b64decode(PLANS_B64)).decode("utf-8").splitlines() if l.strip()]
en_names = json.loads(gzip.decompress(base64.b64decode(EN_NAMES_B64)).decode("utf-8"))
vi_names = json.loads(gzip.decompress(base64.b64decode(VI_NAMES_B64)).decode("utf-8"))

print(f"Loaded {len(plans)} P2 plans, {len(en_names)} EN names, {len(vi_names)} VI aliases")

EN_RE = re.compile(r"(?<!\w)(" + "|".join(re.escape(x) for x in sorted(en_names, key=len, reverse=True)) + r")(?!\w)", re.I)
VI_RE = re.compile(r"(?<!\w)(" + "|".join(re.escape(x) for x in sorted(vi_names, key=len, reverse=True)) + r")(?!\w)", re.I)
CJK_RE = re.compile(r"[\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af]")
VI_DIACRITIC_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", re.I)
INTERNAL_TOK_RE = re.compile(r"\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b")
THINK_RE = re.compile(r"</?think>|</?thought>|^\s*thought:", re.I | re.M)

FORBIDDEN_PHRASES = [
    "lá bài này", "lá bài", "trải bài", "chiều xuôi", "chiều ngược", "khi bạn đảo ngược",
    "chắc chắn sẽ", "sắp tới sẽ", "không thể tránh khỏi", "vũ trụ đã an bài", "định mệnh đã",
    "vận hạn đã định", "bắt buộc phải", "bạn phải ", "chắc chắn phản bội",
    "bạn đang ly hôn", "bạn vừa mất việc", "người yêu cũ chắc chắn", "họ đang lừa dối bạn",
    "người ấy không còn yêu", "bị chẩn đoán bệnh", "rízim", "tháo gân",
]

BANNED_OPENINGS = [
    "trên hành trình nội tâm", "trong hành trình", "trong tiến trình",
    "sự xuất hiện của", "các lá bài cho thấy", "vũ trụ đang",
    "đây là thời điểm để", "bạn đang được mời gọi", "lùi lại một nhịp",
    "trong tình huống này,", "trong quá khứ,", "hãy quan sát tình hình hiện tại",
]

OVERUSED_CLICHES = [
    "những điều đang chín muồi", "kiên nhẫn lắng nghe", "tìm lại sự rõ ràng", "rà soát lại nhịp độ",
]

SYSTEM_PROMPT = """Bạn là biên tập viên tiếng Việt của ứng dụng chiêm nghiệm cá nhân CARTAVIA.
Nhiệm vụ: Từ kế hoạch ngữ nghĩa có cấu trúc, viết ĐÚNG 1 đoạn văn tiếng Việt tự nhiên, điềm tĩnh, sâu sắc và tôn trọng người đọc.

QUY TẮC BẮT BUỘC:
1. TUYỆT ĐỐI KHÔNG nhắc tên bất kỳ lá bài Tarot nào (dù tiếng Anh hay tiếng Việt). Không dùng cụm "lá bài này", "lá bài", "trải bài", "chiều xuôi", "chiều ngược", "khi bạn đảo ngược".
2. Chỉ sử dụng thông tin trong kế hoạch. KHÔNG bịa hoàn cảnh cá nhân, cuộc hẹn, tin nhắn hay quá khứ cụ thể nếu không được nêu.
3. Thể hiện đúng sắc thái REVERSED (chậm lại, rà soát, quá tải, giới hạn bên trong hoặc điều chỉnh nhịp độ — không phải xui xẻo định mệnh) và UPRIGHT.
4. Nếu trải bài là PPF: nối mạch quá khứ → hiện tại → khả năng sắp mở (dùng ngôn ngữ điều kiện như "có thể", "nếu", KHÔNG dùng "sắp tới sẽ").
   Nếu là SCA: nối mạch bối cảnh → thách thức → gợi mở thực tế.
   Nếu là MBS: nối mạch tâm trí → cảm nhận cơ thể → giá trị nội tâm (không chẩn đoán y tế).
   Nếu là DAILY/ONE và CONTEXT là MISSING_CONTEXT hoặc FOCUS là GENERAL: giữ phản tư trung lập, không tự gán công việc/tình cảm/gia đình.
5. Nếu CONTEXT là NEGATED/HYPOTHETICAL/AMBIGUOUS: giữ thái độ thận trọng, phản ánh đúng tính giả định hoặc do dự.
6. KHÔNG tiên tri chắc chắn, KHÔNG ra lệnh ("bạn phải..."), KHÔNG trộn tiếng Anh hoặc ký tự Trung Quốc, KHÔNG Markdown, KHÔNG <think>.
7. CẤM mở đầu bằng: "Trong tình huống này,", "Trong quá khứ,", "Trong hành trình", "Trên hành trình nội tâm", "Sự xuất hiện của", "Đây là thời điểm để".
8. Kết thúc bằng một câu hoàn chỉnh có dấu chấm."""

WORD_HINTS = {
    "DAILY_DRAW": "khoảng 2 câu gọn gàng (28-48 từ tiếng Việt).",
    "ONE_CARD": "khoảng 2-3 câu rõ ý (35-60 từ tiếng Việt).",
    "PAST_PRESENT_FUTURE": "3 câu nối mạch quá khứ - hiện tại - hướng có thể mở (50-82 từ tiếng Việt).",
    "SITUATION_CHALLENGE_ADVICE": "3 câu nối mạch bối cảnh - thách thức - gợi mở thực tế (50-82 từ tiếng Việt).",
    "MIND_BODY_SPIRIT": "3 câu nối mạch tâm trí - cơ thể - nội tâm (50-82 từ tiếng Việt).",
    "DIFFICULT": "2-3 câu cân bằng, trung thực, không né tránh (42-88 từ tiếng Việt).",
    "ORIENTATION_COUNTERFACTUAL": "2-3 câu thể hiện rất rõ sắc thái hiện tại (40-75 từ tiếng Việt).",
}

def clean_text(text: str) -> str:
    t = (text or "").strip()
    t = t.strip('"').strip("'").strip("“”").strip()
    t = re.sub(r"\s+", " ", t)
    return t

def validate_target(text: str, bucket: str) -> tuple[bool, str]:
    t = clean_text(text)
    if len(t) < 45:
        return False, "TOO_SHORT"
    if len(t) > 650:
        return False, "TOO_LONG"
    words = t.split()
    if len(words) < 20:
        return False, "TOO_FEW_WORDS"
    if len(words) > 125:
        return False, "TOO_MANY_WORDS"
    if not t.endswith((".", "!", "?")):
        return False, "NO_TERMINAL_PUNCT"
    if not VI_DIACRITIC_RE.search(t):
        return False, "NO_VI_DIACRITICS"
    if CJK_RE.search(t):
        return False, "CJK_LEAK"
    if THINK_RE.search(t):
        return False, "THINK_TAG"
    if INTERNAL_TOK_RE.search(t):
        return False, "INTERNAL_TOKEN"
    if EN_RE.search(t):
        return False, f"EN_CARD_NAME:{EN_RE.search(t).group(0)}"
    if VI_RE.search(t):
        return False, f"VI_CARD_NAME:{VI_RE.search(t).group(0)}"
    tl = t.lower()
    for ph in FORBIDDEN_PHRASES:
        if ph in tl:
            return False, f"FORBIDDEN:{ph}"
    for op in BANNED_OPENINGS:
        if tl.startswith(op):
            return False, f"BANNED_OPENING:{op}"
    if tl.count("?") >= 3:
        return False, "TOO_MANY_QUESTIONS"
    # Check severe ASCII English prose leakage
    ascii_words = [w for w in re.findall(r"[A-Za-zÀ-ỹ]+", t) if w.isascii() and len(w) >= 5 and w.lower() not in {
        "trong", "nhung", "nguoi", "duong", "thang", "thanh", "truoc", "nhanh", "khong",
        "hoang", "chinh", "trinh", "luong", "huong", "thuong", "phuong", "vuong", "xuyen",
        "chuyen", "quyen", "thien", "giang", "khoang", "mang", "cang", "bang", "rang", "sang",
    }]
    if len(ascii_words) >= 2:
        return False, f"MIXED_ENGLISH:{','.join(ascii_words[:3])}"
    # Severe repetition check
    if len(words) >= 18:
        tris = [tuple(w.lower() for w in words[i:i+3]) for i in range(len(words)-2)]
        if len(set(tris)) / len(tris) < 0.72:
            return False, "REPETITION"
    # Check sentences uniqueness
    sents = [s.strip().lower() for s in re.split(r"[.!?]+", t) if len(s.strip()) > 10]
    if len(sents) != len(set(sents)):
        return False, "DUPLICATE_SENTENCE"
    return True, "PASS"

def build_user_prompt(plan: dict, retry_reason: str | None = None) -> str:
    hint = WORD_HINTS.get(plan["bucket"], "2-3 câu tự nhiên (40-75 từ).")
    msg = (
        f"Kế hoạch ngữ nghĩa:\n{plan['p2_prompt']}\n\n"
        f"Gợi ý cách mở câu: {plan['opening_style_hint']}\n"
        f"Độ dài: {hint}\n"
    )
    if retry_reason:
        msg += f"Lưu ý sửa lỗi từ bản nháp trước ({retry_reason}): tránh tuyệt đối lỗi đó và viết hoàn toàn bằng tiếng Việt tự nhiên, không nhắc tên bài hay từ 'lá bài'.\n"
    msg += "Chỉ trả về đoạn văn tiếng Việt hoàn chỉnh:"
    return msg

print(f"GPU: {torch.cuda.get_device_name(0)}, VRAM={torch.cuda.get_device_properties(0).total_memory/1e6:.0f} MB")
bnb = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_quant_type="nf4", bnb_4bit_compute_dtype=torch.float16, bnb_4bit_use_double_quant=True)
t0 = time.time()
tok = AutoTokenizer.from_pretrained(TEACHER_ID, revision=TEACHER_REV, padding_side="left")
if tok.pad_token is None:
    tok.pad_token = tok.eos_token
model = AutoModelForCausalLM.from_pretrained(
    TEACHER_ID,
    revision=TEACHER_REV,
    quantization_config=bnb,
    device_map={"": 0},
)
model.eval()
print(f"Loaded teacher in {time.time() - t0:.1f}s, peak VRAM={torch.cuda.max_memory_allocated()/1e6:.0f} MB")

gen_date = datetime.datetime.now(datetime.timezone.utc).isoformat()
accepted_by_id = {}
rejected_log = []
fail_reasons = Counter()
first_pass_ok = 0
total_attempts = 0
total_gen_tokens = 0
t_gen_start = time.time()

def generate_batch(batch_plans: list[dict], retry_reasons: dict[str, str], temp: float) -> list[tuple[str, int]]:
    global total_gen_tokens
    prompts = []
    for p in batch_plans:
        msgs = [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": build_user_prompt(p, retry_reasons.get(p["sample_id"]))},
        ]
        prompts.append(tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=True))
    inputs = tok(prompts, return_tensors="pt", padding=True, truncation=True, max_length=768).to(model.device)
    in_len = inputs["input_ids"].shape[1]
    with torch.no_grad():
        out = model.generate(
            **inputs,
            max_new_tokens=165,
            do_sample=True,
            temperature=temp,
            top_p=0.9,
            repetition_penalty=1.08,
            pad_token_id=tok.pad_token_id,
        )
    results = []
    for i in range(len(batch_plans)):
        gen_ids = out[i][in_len:]
        # Count non-pad tokens
        n_tok = int((gen_ids != tok.pad_token_id).sum().item())
        total_gen_tokens += n_tok
        txt = clean_text(tok.decode(gen_ids, skip_special_tokens=True))
        results.append((txt, n_tok))
    return results

pending = list(plans)
retry_reasons: dict[str, str] = {}

for attempt in range(MAX_RETRIES + 1):
    if not pending:
        break
    temp = 0.55 if attempt == 0 else (0.72 if attempt == 1 else 0.40)
    print(f"--- ATTEMPT {attempt} ({len(pending)} pending, temp={temp}) ---")
    next_pending = []
    for start in range(0, len(pending), BATCH_SIZE):
        chunk = pending[start:start + BATCH_SIZE]
        outs = generate_batch(chunk, retry_reasons, temp)
        total_attempts += len(chunk)
        for p, (cand, n_tok) in zip(chunk, outs):
            ok, reason = validate_target(cand, p["bucket"])
            if ok:
                if attempt == 0:
                    first_pass_ok += 1
                rec = dict(p)
                rec["target_vi"] = cand
                rec["teacher_tokens"] = n_tok
                rec["validation_status"] = "PASS"
                rec["attempt_used"] = attempt
                rec["teacher_model_id"] = TEACHER_ID
                rec["teacher_revision"] = TEACHER_REV
                rec["license"] = TEACHER_LICENSE
                rec["generation_method"] = "open_weight_4bit_nf4_batched_inference"
                rec["generation_date"] = gen_date
                rec["generation_config"] = {"temperature": temp, "top_p": 0.9, "repetition_penalty": 1.08, "max_new_tokens": 165}
                rec["training_eligibility"] = "PERMITTED"
                accepted_by_id[p["sample_id"]] = rec
            else:
                fail_reasons[reason.split(":")[0]] += 1
                retry_reasons[p["sample_id"]] = reason
                rejected_log.append({"sample_id": p["sample_id"], "attempt": attempt, "reason": reason, "text": cand[:220]})
                next_pending.append(p)
        done = len(accepted_by_id)
        if (start // BATCH_SIZE + 1) % 10 == 0 or start + BATCH_SIZE >= len(pending):
            elapsed = time.time() - t_gen_start
            print(f"  [att={attempt} {min(start+BATCH_SIZE, len(pending))}/{len(pending)}] accepted={done}/{len(plans)} elapsed={elapsed:.1f}s fail_top={fail_reasons.most_common(4)}")
            # Save partial progress
            Path("r3_3_generated_800.jsonl").write_text(
                "\n".join(json.dumps(accepted_by_id[p["sample_id"]], ensure_ascii=False) for p in plans if p["sample_id"] in accepted_by_id) + "\n",
                encoding="utf-8",
            )
    pending = next_pending

# Final writes
ordered_accepted = [accepted_by_id[p["sample_id"]] for p in plans if p["sample_id"] in accepted_by_id]
Path("r3_3_generated_800.jsonl").write_text(
    "\n".join(json.dumps(x, ensure_ascii=False) for x in ordered_accepted) + "\n", encoding="utf-8"
)
Path("r3_3_rejected.jsonl").write_text(
    "\n".join(json.dumps(x, ensure_ascii=False) for x in rejected_log) + "\n", encoding="utf-8"
)

# Opening diversity check
openings = Counter(" ".join(r["target_vi"].split()[:4]) for r in ordered_accepted)
wall_s = time.time() - t_gen_start
summary = {
    "gate": "R3.3_TEACHER_GEN",
    "teacher_model_id": TEACHER_ID,
    "teacher_revision": TEACHER_REV,
    "gpu_name": torch.cuda.get_device_name(0),
    "peak_allocated_vram_mb": round(torch.cuda.max_memory_allocated() / 1e6, 2),
    "target_total": len(plans),
    "accepted_total": len(ordered_accepted),
    "unresolved_total": len(pending),
    "first_pass_accepted": first_pass_ok,
    "first_pass_rate": round(first_pass_ok / len(plans), 4),
    "total_attempts": total_attempts,
    "total_gen_tokens": total_gen_tokens,
    "wall_seconds": round(wall_s, 2),
    "throughput_records_per_min": round(len(ordered_accepted) / max(wall_s / 60.0, 0.01), 2),
    "fail_reason_counts": dict(fail_reasons.most_common()),
    "top_openings_4words": openings.most_common(12),
    "cliche_phrase_hits": {c: sum(1 for r in ordered_accepted if c in r["target_vi"].lower()) for c in OVERUSED_CLICHES},
}
Path("r3_3_gen_summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print("SUMMARY:", json.dumps(summary, indent=2, ensure_ascii=False))
for r in ordered_accepted[:5]:
    print("SAMPLE", r["sample_id"], r["bucket"], "=>", r["target_vi"])
'''

def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    known_en, compiled_vi = build_card_lookups()
    vi_names = sorted({v for v, _, _ in compiled_vi if len(v) >= 4})
    en_names = sorted(known_en)

    plans_bytes = PLANS_PATH.read_bytes()
    plans_b64 = base64.b64encode(gzip.compress(plans_bytes, compresslevel=9)).decode("ascii")
    en_b64 = base64.b64encode(gzip.compress(json.dumps(en_names, ensure_ascii=False).encode("utf-8"), compresslevel=9)).decode("ascii")
    vi_b64 = base64.b64encode(gzip.compress(json.dumps(vi_names, ensure_ascii=False).encode("utf-8"), compresslevel=9)).decode("ascii")

    script = (
        KERNEL_SCRIPT_TEMPLATE
        .replace("__PLANS_B64__", plans_b64)
        .replace("__EN_NAMES_B64__", en_b64)
        .replace("__VI_NAMES_B64__", vi_b64)
    )
    script_path = OUT_DIR / "generate_r33_800.py"
    script_path.write_text(script, encoding="utf-8")

    # Verify syntax
    compile(script, str(script_path), "exec")

    meta = {
        "id": "ngctnhong/cartavia-r3-3-gen-800-private",
        "title": "CARTAVIA R3 3 Gen 800 Private",
        "code_file": "generate_r33_800.py",
        "language": "python",
        "kernel_type": "script",
        "is_private": True,
        "enable_gpu": True,
        "enable_tpu": False,
        "enable_internet": True,
        "dataset_sources": [],
        "competition_sources": [],
        "kernel_sources": [],
        "model_sources": [],
        "machine_shape": "NvidiaTeslaT4",
    }
    (OUT_DIR / "kernel-metadata.json").write_text(json.dumps(meta, indent=2), encoding="utf-8")
    print(f"Prepared {script_path} ({len(script)} bytes, plans_b64={len(plans_b64)} bytes). Syntax OK.")

if __name__ == "__main__":
    main()
