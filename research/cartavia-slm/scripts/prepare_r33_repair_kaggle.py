"""
Prepares and pushes the private Kaggle Tesla T4 surgical repair job for R3.3:
Regenerates ONLY the union repair list (`research/cartavia-slm/work/r3_3_repair_list.jsonl`)
using Qwen/Qwen2.5-7B-Instruct (rev a09a35458c702b33eeacc393d103063234e8bc28, Apache-2.0)
with ALL strict editorial & anti-leak validators baked into the generation loop.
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

REPAIR_LIST = pathlib.Path("research/cartavia-slm/work/r3_3_repair_list.jsonl")
OUT_DIR = pathlib.Path("research/cartavia-slm/work/kaggle_r33_repair")

KERNEL_TEMPLATE = r'''# CARTAVIA R3.3 SURGICAL REPAIR — Private Tesla T4 Clean-Room Teacher Regeneration
# Teacher: Qwen/Qwen2.5-7B-Instruct (rev a09a35458c702b33eeacc393d103063234e8bc28, Apache-2.0)
import os
os.environ["CUDA_VISIBLE_DEVICES"] = "0"
os.environ["PYTORCH_CUDA_ALLOC_CONF"] = "expandable_segments:True"

import base64, gzip, json, random, re, subprocess, sys, time
from collections import Counter
from pathlib import Path

subprocess.check_call([sys.executable, "-m", "pip", "install", "-q", "-U", "transformers>=4.49.0", "accelerate>=1.2.0", "bitsandbytes>=0.45.0", "sentencepiece"])

import torch
from transformers import AutoModelForCausalLM, AutoTokenizer, BitsAndBytesConfig

SEED = 77
TEACHER_ID = "Qwen/Qwen2.5-7B-Instruct"
TEACHER_REV = "a09a35458c702b33eeacc393d103063234e8bc28"
PAD_TOKEN_ID = 151643
EOS_TOKEN_ID = 151645
MAX_RETRIES = 4

random.seed(SEED)
torch.manual_seed(SEED)
torch.cuda.manual_seed_all(SEED)

PLANS_B64 = "__PLANS_B64__"
EN_NAMES_B64 = "__EN_NAMES_B64__"
VI_NAMES_B64 = "__VI_NAMES_B64__"

plans = [json.loads(l) for l in gzip.decompress(base64.b64decode(PLANS_B64)).decode("utf-8").splitlines() if l.strip()]
en_names = json.loads(gzip.decompress(base64.b64decode(EN_NAMES_B64)).decode("utf-8"))
vi_names = json.loads(gzip.decompress(base64.b64decode(VI_NAMES_B64)).decode("utf-8"))
print(f"Loaded {len(plans)} repair plans")

EN_CARD_RE = re.compile(r"(?<!\w)(" + "|".join(re.escape(x) for x in sorted(en_names, key=len, reverse=True)) + r")(?!\w)", re.I)
VI_CARD_RE = re.compile(r"(?<!\w)(" + "|".join(re.escape(x) for x in sorted(vi_names, key=len, reverse=True)) + r")(?!\w)", re.I)
NON_VI_SCRIPT_RE = re.compile(r"[\u0e00-\u0e7f\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af\u0400-\u04ff\u0600-\u06ff]")
VI_DIACRITIC_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", re.I)
META_LEAK_RE = re.compile(
    r"(mục tiêu:|đề xuất:|hãy tập trung|hãy tạo một đoạn|giữ các yếu tố sau|"
    r"sử dụng ngữ cảnh|thông tin từ kế hoạch|viết tiếp theo:|ngoài ra, nên nhấn mạnh|"
    r"điều chỉnh tông giọng|cột s,\s*c|mặt trái của thẻ|h/gpl:|tạo độ tương phản|"
    r"từ kế hoạch\.|kế hoạch này|ghi chú:|^\s*[:\)\.,;\-\]])",
    re.I,
)
EN_LEAK_RE = re.compile(
    r"\b(reversed|upright|calm|calmly|stress|extern|rekindle|reassess|uncertain|logic|user|slowedown|"
    r"reading|card|cards|json|output|summary|future|present|past|meaning|guidance|balance|focus|energy)\b",
    re.I,
)
FORBIDDEN_PHRASES = [
    "lá bài này", "lá bài", "trải bài", "chiều xuôi", "chiều ngược", "khi bạn đảo ngược",
    "chắc chắn sẽ", "sắp tới sẽ", "không thể tránh khỏi", "vũ trụ đã an bài",
    "định mệnh đã", "vận hạn đã định", "bắt buộc phải", "bạn phải ",
    "rízim", "tháo gân", "ám ảnh",
]

SYS_PROMPT = """Bạn là biên tập viên tiếng Việt của ứng dụng chiêm nghiệm cá nhân CARTAVIA.
Nhiệm vụ: Từ kế hoạch ngữ nghĩa, viết ĐÚNG 1 đoạn văn tiếng Việt tự nhiên, điềm tĩnh, hoàn chỉnh.

QUY TẮC BẮT BUỘC:
1. Chỉ xuất ĐOẠN VĂN CUỐI CÙNG. TUYỆT ĐỐI KHÔNG viết ghi chú biên tập, "Mục tiêu:", "Đề xuất:", "Ghi chú:", hay nhắc lại chỉ dẫn.
2. Bắt đầu bằng chữ cái tiếng Việt viết hoa, kết thúc bằng dấu chấm.
3. TUYỆT ĐỐI KHÔNG dùng bất kỳ từ tiếng Anh nào (cấm Reversed, Upright, calm, calmly, stress, logic, user...), KHÔNG ký tự Thái/Trung/Nhật/Hàn.
4. TUYỆT ĐỐI KHÔNG nhắc tên lá bài Tarot, không dùng "lá bài", "trải bài", "chiều xuôi", "chiều ngược", "thẻ".
5. Nếu có 3 vị trí (P/N/F, S/C/A, hoặc M/B/SP): PHẢI kết nối đầy đủ cả 3 ý tự nhiên trong đoạn văn (khoảng 55-88 từ tiếng Việt). Không bỏ sót vị trí cuối!
6. Với trải 1 lá (ONE/DAILY): 2-3 câu gọn gàng (35-62 từ tiếng Việt).
7. Không tiên tri chắc chắn, không ra lệnh ("bạn phải..."), không bịa sự kiện cá nhân chưa được nêu."""

def sanitize_prompt_for_teacher(p2: str) -> str:
    s = p2.replace("Ở chiều ngược, ", "").replace("ở chiều ngược, ", "")
    s = s.replace("Ở chiều xuôi, ", "").replace("ở chiều xuôi, ", "")
    return s

def validate(text: str, spread_code: str):
    t = re.sub(r"\s+", " ", (text or "")).strip()
    if not t:
        return False, "EMPTY", t
    if not (t[0].isupper() or t[0] in "\"“"):
        return False, "BAD_START", t
    if not t.endswith((".", "!", "?")):
        return False, "NO_TERMINAL_PUNCT", t
    if META_LEAK_RE.search(t):
        return False, "META_LEAK", t
    if NON_VI_SCRIPT_RE.search(t):
        return False, "NON_VI_SCRIPT", t
    if not VI_DIACRITIC_RE.search(t):
        return False, "NO_VI_DIACRITICS", t
    eh = EN_LEAK_RE.findall(t)
    if eh:
        return False, f"EN_LEAK:{eh[0].lower()}", t
    if EN_CARD_RE.search(t):
        return False, "EN_CARD_NAME", t
    if VI_CARD_RE.search(t.lower()):
        return False, "VI_CARD_NAME", t
    low = t.lower()
    for fp in FORBIDDEN_PHRASES:
        if fp in low:
            return False, f"FORBIDDEN:{fp}", t
    wc = len(t.split())
    if spread_code in ("PPF", "SCA", "MBS") and wc < 48:
        return False, f"TOO_SHORT_3CARD:{wc}", t
    if spread_code in ("ONE", "DAILY") and wc < 28:
        return False, f"TOO_SHORT_1CARD:{wc}", t
    if wc > 115:
        return False, f"TOO_LONG:{wc}", t
    return True, "OK", t

tok = AutoTokenizer.from_pretrained(TEACHER_ID, revision=TEACHER_REV)
tok.pad_token_id = PAD_TOKEN_ID
tok.padding_side = "left"
bnb = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_quant_type="nf4", bnb_4bit_compute_dtype=torch.float16, bnb_4bit_use_double_quant=True)
model = AutoModelForCausalLM.from_pretrained(TEACHER_ID, revision=TEACHER_REV, quantization_config=bnb, device_map="auto")
model.eval()

t0 = time.time()
accepted = {}
rejected_log = []
fail_counts = Counter()

pending = list(plans)
for attempt in range(MAX_RETRIES + 1):
    if not pending:
        break
    pending.sort(key=lambda x: len(x["p2_prompt"]))
    bs = 4 if attempt <= 1 else 1
    temp = 0.55 + 0.08 * attempt
    next_pending = []
    for i in range(0, len(pending), bs):
        batch = pending[i:i+bs]
        prompts = []
        for p in batch:
            hint = ""
            if attempt > 0:
                hint = "\nLƯU Ý: Hãy viết đầy đủ tất cả các vị trí (P/N/F hoặc S/C/A hoặc M/B/SP), thuần tiếng Việt 100%, bắt đầu bằng chữ hoa, không kèm ghi chú."
            msgs = [
                {"role": "system", "content": SYS_PROMPT + hint},
                {"role": "user", "content": sanitize_prompt_for_teacher(p["p2_prompt"])},
            ]
            prompts.append(tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=True))
        inp = tok(prompts, return_tensors="pt", padding=True, truncation=False).to("cuda")
        min_nt = 64 if all(p["spread_code"] in ("PPF", "SCA", "MBS") for p in batch) else 44
        with torch.no_grad():
            gen = model.generate(
                **inp, min_new_tokens=min_nt, max_new_tokens=185,
                do_sample=True, temperature=min(temp, 0.85), top_p=0.9,
                pad_token_id=PAD_TOKEN_ID, eos_token_id=EOS_TOKEN_ID,
            )
        in_len = inp["input_ids"].shape[1]
        for j, p in enumerate(batch):
            gen_ids = gen[j][in_len:]
            non_pad = int((gen_ids != PAD_TOKEN_ID).sum().item())
            raw = tok.decode(gen_ids, skip_special_tokens=True)
            ok, reason, clean = validate(raw, p["spread_code"])
            if ok:
                accepted[p["sample_id"]] = {
                    **p,
                    "target_vi": clean,
                    "training_eligibility": "PERMITTED",
                    "teacher_model_id": TEACHER_ID,
                    "teacher_revision": TEACHER_REV,
                    "license": "apache-2.0",
                    "generation_method": "clean_room_teacher_repair_v2",
                    "generation_date": "2026-12-29",
                    "generation_config": f"4bit_nf4_temp{round(min(temp,0.85),2)}_top_p090_max185",
                    "attempt_used": attempt,
                    "teacher_tokens": non_pad,
                }
            else:
                fail_counts[reason.split(":")[0]] += 1
                rejected_log.append({"sample_id": p["sample_id"], "attempt": attempt, "reason": reason, "text": clean[:220]})
                next_pending.append(p)
    print(f"attempt={attempt} bs={bs} accepted_so_far={len(accepted)}/{len(plans)} remaining={len(next_pending)} elapsed={round(time.time()-t0,1)}s")
    pending = next_pending

Path("r3_3_repair_accepted.jsonl").write_text("\n".join(json.dumps(accepted[p["sample_id"]], ensure_ascii=False) for p in plans if p["sample_id"] in accepted) + "\n", encoding="utf-8")
Path("r3_3_repair_rejected.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in rejected_log) + "\n", encoding="utf-8")
summary = {
    "target_total": len(plans),
    "accepted_total": len(accepted),
    "unresolved_total": len(plans) - len(accepted),
    "unresolved_ids": [p["sample_id"] for p in plans if p["sample_id"] not in accepted],
    "wall_seconds": round(time.time() - t0, 2),
    "fail_reason_counts": dict(fail_counts),
}
Path("r3_3_repair_summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print("REPAIR_DONE:", json.dumps(summary, ensure_ascii=False))
'''


def main():
    known_en, compiled_vi = build_card_lookups()
    vi_names = sorted({name for _, name, _ in compiled_vi})
    plans_txt = REPAIR_LIST.read_text(encoding="utf-8")

    def gz_b64(s: str) -> str:
        return base64.b64encode(gzip.compress(s.encode("utf-8"), compresslevel=9)).decode("ascii")

    script = (
        KERNEL_TEMPLATE
        .replace("__PLANS_B64__", gz_b64(plans_txt))
        .replace("__EN_NAMES_B64__", gz_b64(json.dumps(sorted(known_en), ensure_ascii=False)))
        .replace("__VI_NAMES_B64__", gz_b64(json.dumps(vi_names, ensure_ascii=False)))
    )
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    sp = OUT_DIR / "repair_r33.py"
    sp.write_text(script, encoding="utf-8")
    compile(script, str(sp), "exec")

    meta = {
        "id": "ngctnhong/cartavia-r3-3-repair-private",
        "title": "CARTAVIA R3 3 Repair Private",
        "code_file": "repair_r33.py",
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
    print(f"Prepared {sp} ({len(script)} bytes). Syntax OK.")


if __name__ == "__main__":
    main()
