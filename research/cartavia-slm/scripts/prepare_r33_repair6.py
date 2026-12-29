from __future__ import annotations

import base64
import gzip
import json
import pathlib

IDS = {"CR21_0449", "CR21_0605", "CR21_0649", "CR21_0679", "CR21_0694", "CR21_0717"}
PLANS_PATH = pathlib.Path("research/cartavia-slm/work/r3_3_plans_800.jsonl")
OUT_DIR = pathlib.Path("research/cartavia-slm/work/kaggle_r33_repair6")

TEMPLATE = r'''import os
os.environ["CUDA_VISIBLE_DEVICES"] = "0"
import base64, gzip, json, re, subprocess, sys
from pathlib import Path

subprocess.check_call([sys.executable, "-m", "pip", "install", "-q", "-U", "transformers>=4.49.0", "accelerate>=1.2.0", "bitsandbytes>=0.45.0", "sentencepiece"])

import torch
from transformers import AutoModelForCausalLM, AutoTokenizer, BitsAndBytesConfig

PLANS_B64 = "__PLANS_B64__"
plans = [json.loads(l) for l in gzip.decompress(base64.b64decode(PLANS_B64)).decode("utf-8").splitlines() if l.strip()]

TEACHER_ID = "Qwen/Qwen2.5-7B-Instruct"
TEACHER_REV = "a09a35458c702b33eeacc393d103063234e8bc28"
SYS = (
    "Bạn là biên tập viên tiếng Việt của CARTAVIA. Chỉ xuất ĐÚNG 1 đoạn văn tiếng Việt tự nhiên, "
    "điềm tĩnh, 3 câu hoàn chỉnh (55-88 từ). Bắt đầu bằng chữ cái tiếng Việt viết hoa, kết thúc bằng dấu chấm. "
    "TUYỆT ĐỐI KHÔNG dùng: (Reversed), Reversed, Upright, lá bài, trải bài, chiều ngược, chiều xuôi, "
    "tạo độ tương phản, extern, Mục tiêu:, Đề xuất:, Ghi chú:, hoặc ký tự Thái/Trung/Nhật/Hàn."
)
BAD_RE = re.compile(
    r"(reversed|upright|lá bài|trải bài|chiều ngược|chiều xuôi|tạo độ tương phản|"
    r"extern|mục tiêu:|đề xuất:|ghi chú:|[\u0e00-\u0e7f\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af])",
    re.I,
)

tok = AutoTokenizer.from_pretrained(TEACHER_ID, revision=TEACHER_REV)
tok.pad_token_id = 151643
bnb = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_quant_type="nf4", bnb_4bit_compute_dtype=torch.float16, bnb_4bit_use_double_quant=True)
model = AutoModelForCausalLM.from_pretrained(TEACHER_ID, revision=TEACHER_REV, quantization_config=bnb, device_map="auto")
model.eval()

out = []
for p in plans:
    clean_p = (
        p["p2_prompt"]
        .replace("(Reversed)", "")
        .replace("Reversed", "")
        .replace("lá bài", "góc nhìn")
        .replace("Ở chiều ngược, ", "")
        .replace("tạo độ tương phản", "bổ sung cho nhau")
    )
    best = ""
    toks = 0
    used = 0
    for a in range(6):
        msgs = [{"role": "system", "content": SYS}, {"role": "user", "content": clean_p}]
        ptxt = tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=True)
        inp = tok(ptxt, return_tensors="pt", truncation=False).to("cuda")
        with torch.no_grad():
            g = model.generate(
                **inp, min_new_tokens=56, max_new_tokens=180,
                do_sample=True, temperature=0.6 + 0.05 * a, top_p=0.9,
                pad_token_id=151643, eos_token_id=151645,
            )
        gid = g[0][inp["input_ids"].shape[1]:]
        t = re.sub(r"\s+", " ", tok.decode(gid, skip_special_tokens=True)).strip()
        if t and t[0].isupper() and t.endswith((".", "!", "?")) and not BAD_RE.search(t) and len(t.split()) >= 45:
            best = t
            toks = int(gid.shape[0])
            used = a + 1
            break
    assert best, f"Failed {p['sample_id']}"
    out.append({
        **p,
        "target_vi": best,
        "training_eligibility": "PERMITTED",
        "teacher_model_id": TEACHER_ID,
        "teacher_revision": TEACHER_REV,
        "license": "apache-2.0",
        "generation_method": "clean_room_teacher_repair6",
        "generation_date": "2026-12-29",
        "generation_config": "4bit_nf4_clean_prompt_max180",
        "attempt_used": used,
        "teacher_tokens": toks,
    })
    print(f"OK {p['sample_id']} (attempt {used}, {len(best.split())}w): {best[:90]}")

Path("r3_3_repair6_accepted.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in out) + "\n", encoding="utf-8")
print("REPAIR6_DONE:", len(out))
'''


def main():
    plans = [json.loads(l) for l in PLANS_PATH.read_text(encoding="utf-8").splitlines() if l.strip()]
    sel = [p for p in plans if p["sample_id"] in IDS]
    pb = base64.b64encode(gzip.compress("\n".join(json.dumps(x, ensure_ascii=False) for x in sel).encode("utf-8"), compresslevel=9)).decode("ascii")
    code = TEMPLATE.replace("__PLANS_B64__", pb)
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    sp = OUT_DIR / "repair6.py"
    sp.write_text(code, encoding="utf-8")
    compile(code, str(sp), "exec")
    meta = {
        "id": "ngctnhong/cartavia-r3-3-repair-6-private",
        "title": "CARTAVIA R3 3 Repair 6 Private",
        "code_file": "repair6.py",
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
    print(f"Prepared {sp} ({len(sel)} plans). Syntax OK.")


if __name__ == "__main__":
    main()
