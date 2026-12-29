"""
Prepares and pushes the private Kaggle Tesla T4 resume job for R3.3:
Generates ONLY the 396 unresolved records from Run 1 using the verified Apache-2.0
teacher Qwen/Qwen2.5-7B-Instruct (rev a09a35458c702b33eeacc393d103063234e8bc28).

Root-cause fixes from Run 1 inspection (TOO_SHORT / truncated '-60 từ).'):
  1. max_length=1536 (NO truncation of 3-card Vietnamese prompts!).
  2. Distinct pad_token_id=151643 (<|endoftext|>) and eos_token_id=151645 (<|im_end|>).
  3. Sort pending prompts by length before batching (bs=4, fallback bs=1 on attempt >= 2).
  4. min_new_tokens=42, max_new_tokens=185, up to 3 automatic retries with feedback.
  5. Add ordinary Vietnamese ASCII words ('trung', 'chung', 'trong', 'nhung', ...) to whitelist.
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

UNRES_PATH = pathlib.Path("research/cartavia-slm/work/r3_3_unresolved_396.jsonl")
OUT_DIR = pathlib.Path("research/cartavia-slm/work/kaggle_r33_resume")

KERNEL_TEMPLATE = r'''# CARTAVIA R3.3 RESUME — Private Tesla T4 Clean-Room Teacher Generation (396 remaining records)
# Teacher: Qwen/Qwen2.5-7B-Instruct (rev a09a35458c702b33eeacc393d103063234e8bc28, Apache-2.0)
# Fixes: max_length=1536 (no prompt truncation), distinct pad/eos IDs, length-sorted bs=4 (bs=1 retry), min_new_tokens=42.
import os
os.environ["CUDA_VISIBLE_DEVICES"] = "0"
os.environ["PYTORCH_CUDA_ALLOC_CONF"] = "expandable_segments:True"

import base64, datetime, gc, gzip, json, random, re, subprocess, sys, time
from collections import Counter
from pathlib import Path

subprocess.check_call([sys.executable, "-m", "pip", "install", "-q", "-U", "transformers>=4.49.0", "accelerate>=1.2.0", "bitsandbytes>=0.45.0", "sentencepiece"])

import torch
from transformers import AutoModelForCausalLM, AutoTokenizer, BitsAndBytesConfig

SEED = 43
TEACHER_ID = "Qwen/Qwen2.5-7B-Instruct"
TEACHER_REV = "a09a35458c702b33eeacc393d103063234e8bc28"
TEACHER_LICENSE = "apache-2.0"
PAD_TOKEN_ID = 151643  # <|endoftext|>
EOS_TOKEN_ID = 151645  # <|im_end|>
MAX_PROMPT_LEN = 1536
MAX_RETRIES = 3

random.seed(SEED)
torch.manual_seed(SEED)
torch.cuda.manual_seed_all(SEED)

PLANS_B64 = "__PLANS_B64__"
EN_NAMES_B64 = "__EN_NAMES_B64__"
VI_NAMES_B64 = "__VI_NAMES_B64__"

plans = [json.loads(l) for l in gzip.decompress(base64.b64decode(PLANS_B64)).decode("utf-8").splitlines() if l.strip()]
en_names = json.loads(gzip.decompress(base64.b64decode(EN_NAMES_B64)).decode("utf-8"))
vi_names = json.loads(gzip.decompress(base64.b64decode(VI_NAMES_B64)).decode("utf-8"))

print(f"Loaded {len(plans)} unresolved P2 plans, {len(en_names)} EN names, {len(vi_names)} VI aliases")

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

VI_ASCII_WHITELIST = {
    "trong", "nhung", "nguoi", "duong", "thang", "thanh", "truoc", "nhanh", "khong",
    "hoang", "chinh", "trinh", "luong", "huong", "thuong", "phuong", "vuong", "xuyen",
    "chuyen", "quyen", "thien", "giang", "khoang", "mang", "cang", "bang", "rang", "sang",
    "trung", "chung", "khung", "nhanh", "ngang", "quang", "trang", "nhung", "phung",
    "cung", "dung", "hung", "lung", "mung", "sung", "tung", "vung", "xung",
    "ngay", "nhay", "quay", "thay", "xay", "chay", "giau", "nhau", "khau", "trau",
}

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
6. TUYỆT ĐỐI KHÔNG tiên tri chắc chắn, KHÔNG ra lệnh ("bạn phải..."), KHÔNG viết bất kỳ từ tiếng Anh hay ký tự Trung Quốc nào, KHÔNG Markdown, KHÔNG <think>.
7. CẤM mở đầu bằng: "Trong tình huống này,", "Trong quá khứ,", "Trong hành trình", "Trên hành trình nội tâm", "Sự xuất hiện của", "Đây là thời điểm để".
8. Kết thúc bằng một câu hoàn chỉnh có dấu chấm."""

WORD_HINTS = {
    "DAILY_DRAW": "khoảng 2 câu gọn gàng (32-50 từ tiếng Việt).",
    "ONE_CARD": "khoảng 2-3 câu rõ ý (38-62 từ tiếng Việt).",
    "PAST_PRESENT_FUTURE": "3 câu nối mạch quá khứ - hiện tại - hướng có thể mở (52-85 từ tiếng Việt).",
    "SITUATION_CHALLENGE_ADVICE": "3 câu nối mạch bối cảnh - thách thức - gợi mở thực tế (52-85 từ tiếng Việt).",
    "MIND_BODY_SPIRIT": "3 câu nối mạch tâm trí - cơ thể - nội tâm (52-85 từ tiếng Việt).",
    "DIFFICULT": "2-3 câu cân bằng, trung thực, không né tránh (45-88 từ tiếng Việt).",
    "ORIENTATION_COUNTERFACTUAL": "2-3 câu thể hiện rất rõ sắc thái hiện tại (42-78 từ tiếng Việt).",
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
    if len(words) < 22:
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
    ascii_words = [w for w in re.findall(r"[A-Za-zÀ-ỹ]+", t) if w.isascii() and len(w) >= 5 and w.lower() not in VI_ASCII_WHITELIST]
    if len(ascii_words) >= 2:
        return False, f"MIXED_ENGLISH:{','.join(ascii_words[:3])}"
    if len(words) >= 18:
        tris = [tuple(w.lower() for w in words[i:i+3]) for i in range(len(words)-2)]
        if len(set(tris)) / len(tris) < 0.72:
            return False, "REPETITION"
    sents = [s.strip().lower() for s in re.split(r"[.!?]+", t) if len(s.strip()) > 10]
    if len(sents) != len(set(sents)):
        return False, "DUPLICATE_SENTENCE"
    return True, "PASS"

def build_user_prompt(plan: dict, retry_reason: str | None = None) -> str:
    hint = WORD_HINTS.get(plan["bucket"], "2-3 câu tự nhiên (42-78 từ).")
    msg = (
        f"Kế hoạch ngữ nghĩa:\n{plan['p2_prompt']}\n\n"
        f"Gợi ý cách mở câu: {plan['opening_style_hint']}\n"
        f"Độ dài: {hint}\n"
    )
    if retry_reason:
        msg += f"Lưu ý sửa lỗi từ bản nháp trước ({retry_reason}): viết hoàn toàn bằng tiếng Việt thuần túy, không tiếng Anh, không chữ Trung, không nhắc từ 'lá bài' hay 'chiều ngược', và kết thúc bằng dấu chấm.\n"
    msg += "Chỉ trả về đúng 1 đoạn văn tiếng Việt hoàn chỉnh:"
    return msg

print(f"GPU: {torch.cuda.get_device_name(0)}, VRAM={torch.cuda.get_device_properties(0).total_memory/1e6:.0f} MB")
bnb = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_quant_type="nf4", bnb_4bit_compute_dtype=torch.float16, bnb_4bit_use_double_quant=True)
t0 = time.time()
tok = AutoTokenizer.from_pretrained(TEACHER_ID, revision=TEACHER_REV, padding_side="left")
tok.pad_token_id = PAD_TOKEN_ID
tok.eos_token_id = EOS_TOKEN_ID
assert tok.pad_token_id != tok.eos_token_id, "pad_token_id must differ from eos_token_id!"

model = AutoModelForCausalLM.from_pretrained(
    TEACHER_ID,
    revision=TEACHER_REV,
    quantization_config=bnb,
    device_map={"": 0},
)
model.eval()
print(f"Loaded teacher in {time.time() - t0:.1f}s, peak VRAM={torch.cuda.max_memory_allocated()/1e6:.0f} MB, pad={tok.pad_token_id}, eos={tok.eos_token_id}")

# Verify max prompt length across ALL 396 unresolved plans BEFORE generating!
prompt_lens = []
for p in plans:
    msgs = [{"role": "system", "content": SYSTEM_PROMPT}, {"role": "user", "content": build_user_prompt(p)}]
    s = tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=True)
    prompt_lens.append(len(tok(s, add_special_tokens=False)["input_ids"]))
print(f"PROMPT_TOKEN_LENS: min={min(prompt_lens)}, max={max(prompt_lens)}, mean={sum(prompt_lens)/len(prompt_lens):.1f}")
assert max(prompt_lens) < MAX_PROMPT_LEN, f"Prompt exceeds {MAX_PROMPT_LEN}: {max(prompt_lens)}"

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
    inputs = tok(prompts, return_tensors="pt", padding=True, truncation=False).to(model.device)
    in_len = inputs["input_ids"].shape[1]
    with torch.no_grad():
        out = model.generate(
            **inputs,
            min_new_tokens=42,
            max_new_tokens=185,
            do_sample=True,
            temperature=temp,
            top_p=0.9,
            repetition_penalty=1.08,
            pad_token_id=PAD_TOKEN_ID,
            eos_token_id=EOS_TOKEN_ID,
        )
    results = []
    for i in range(len(batch_plans)):
        gen_ids = out[i][in_len:]
        # Trim trailing pad/eos cleanly
        valid_ids = [int(tid) for tid in gen_ids.tolist() if tid not in (PAD_TOKEN_ID, EOS_TOKEN_ID)]
        total_gen_tokens += len(valid_ids)
        txt = clean_text(tok.decode(valid_ids, skip_special_tokens=True))
        results.append((txt, len(valid_ids)))
    return results

pending = list(plans)
retry_reasons: dict[str, str] = {}

for attempt in range(MAX_RETRIES + 1):
    if not pending:
        break
    bs = 4 if attempt < 2 else 1
    temp = 0.50 if attempt == 0 else (0.68 if attempt == 1 else (0.40 if attempt == 2 else 0.30))
    # Sort pending by prompt length to minimize left padding!
    pending.sort(key=lambda x: len(x["p2_prompt"]))
    print(f"--- ATTEMPT {attempt} ({len(pending)} pending, bs={bs}, temp={temp}) ---")
    next_pending = []
    for start in range(0, len(pending), bs):
        chunk = pending[start:start + bs]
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
                rec["generation_method"] = "open_weight_4bit_nf4_resume_sorted_batch"
                rec["generation_date"] = gen_date
                rec["generation_config"] = {"temperature": temp, "top_p": 0.9, "repetition_penalty": 1.08, "min_new_tokens": 42, "max_new_tokens": 185, "batch_size": bs}
                rec["training_eligibility"] = "PERMITTED"
                accepted_by_id[p["sample_id"]] = rec
            else:
                fail_reasons[reason.split(":")[0]] += 1
                retry_reasons[p["sample_id"]] = reason
                rejected_log.append({"sample_id": p["sample_id"], "attempt": attempt, "reason": reason, "text": cand[:240]})
                next_pending.append(p)
        done = len(accepted_by_id)
        if ((start // max(bs, 1)) + 1) % 10 == 0 or start + bs >= len(pending):
            elapsed = time.time() - t_gen_start
            print(f"  [att={attempt} {min(start+bs, len(pending))}/{len(pending)}] accepted={done}/{len(plans)} elapsed={elapsed:.1f}s fail_top={fail_reasons.most_common(5)}")
            Path("r3_3_resume_accepted.jsonl").write_text(
                "\n".join(json.dumps(accepted_by_id[p["sample_id"]], ensure_ascii=False) for p in plans if p["sample_id"] in accepted_by_id) + "\n",
                encoding="utf-8",
            )
    pending = next_pending

ordered = [accepted_by_id[p["sample_id"]] for p in plans if p["sample_id"] in accepted_by_id]
Path("r3_3_resume_accepted.jsonl").write_text(
    "\n".join(json.dumps(x, ensure_ascii=False) for x in ordered) + "\n", encoding="utf-8"
)
Path("r3_3_resume_rejected.jsonl").write_text(
    "\n".join(json.dumps(x, ensure_ascii=False) for x in rejected_log) + "\n", encoding="utf-8"
)
wall_s = time.time() - t_gen_start
summary = {
    "gate": "R3.3_RESUME_396",
    "teacher_model_id": TEACHER_ID,
    "teacher_revision": TEACHER_REV,
    "gpu_name": torch.cuda.get_device_name(0),
    "peak_allocated_vram_mb": round(torch.cuda.max_memory_allocated() / 1e6, 2),
    "target_total": len(plans),
    "accepted_total": len(ordered),
    "unresolved_total": len(pending),
    "first_pass_accepted": first_pass_ok,
    "first_pass_rate": round(first_pass_ok / max(len(plans), 1), 4),
    "total_attempts": total_attempts,
    "total_gen_tokens": total_gen_tokens,
    "wall_seconds": round(wall_s, 2),
    "fail_reason_counts": dict(fail_reasons.most_common()),
}
Path("r3_3_resume_summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print("RESUME_SUMMARY:", json.dumps(summary, indent=2, ensure_ascii=False))
for r in ordered[:5]:
    print("SAMPLE", r["sample_id"], r["bucket"], "=>", r["target_vi"])
'''

def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    known_en, compiled_vi = build_card_lookups()
    vi_names = sorted({v for v, _, _ in compiled_vi if len(v) >= 4})
    en_names = sorted(known_en)

    plans_bytes = UNRES_PATH.read_bytes()
    plans_b64 = base64.b64encode(gzip.compress(plans_bytes, compresslevel=9)).decode("ascii")
    en_b64 = base64.b64encode(gzip.compress(json.dumps(en_names, ensure_ascii=False).encode("utf-8"), compresslevel=9)).decode("ascii")
    vi_b64 = base64.b64encode(gzip.compress(json.dumps(vi_names, ensure_ascii=False).encode("utf-8"), compresslevel=9)).decode("ascii")

    script = (
        KERNEL_TEMPLATE
        .replace("__PLANS_B64__", plans_b64)
        .replace("__EN_NAMES_B64__", en_b64)
        .replace("__VI_NAMES_B64__", vi_b64)
    )
    sp = OUT_DIR / "generate_r33_resume_396.py"
    sp.write_text(script, encoding="utf-8")
    compile(script, str(sp), "exec")

    meta = {
        "id": "ngctnhong/cartavia-r3-3-gen-396-resume-private",
        "title": "CARTAVIA R3 3 Gen 396 Resume Private",
        "code_file": "generate_r33_resume_396.py",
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
    print(f"Prepared {sp} ({len(script)} bytes, plans_b64={len(plans_b64)} bytes). Syntax OK.")

if __name__ == "__main__":
    main()
