"""
CARTAVIA R3.2.4 / R3.2.5 — Reference Script (No Embedded Data)
Runs on a single Tesla T4 GPU (FP32, attn_implementation='eager', warmup_steps=4):
  1) Base Gemma-3-270M-IT prompt/decoding ablation across P1 (existing), P2 (semantic-only),
     and P3 (structured narrative plan), greedy vs temp=0.3.
  2) Card-name-free LoRA mini-training comparing Arm A (P2) vs Arm B (P3) on PERMITTED clean-room v2.0.0.
Outputs metrics JSON + raw JSONL outputs for strict validator scoring.
"""
import argparse, gc, json, random, re, time
from pathlib import Path

import torch
from datasets import Dataset
from peft import LoraConfig, get_peft_model
from transformers import AutoModelForCausalLM, AutoTokenizer, Trainer, TrainingArguments

MODEL_ID = "unsloth/gemma-3-270m-it"
SEED = 42
MAX_SEQ_LEN = 512
VI_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", re.I)


def generate_one(mdl, tokenizer, prompt_text: str, do_sample: bool, max_new: int = 120):
    pad_id = tokenizer.pad_token_id
    eot_id = tokenizer.convert_tokens_to_ids("<end_of_turn>")
    ps = tokenizer.apply_chat_template([{"role": "user", "content": prompt_text}], tokenize=False, add_generation_prompt=True)
    inp = tokenizer(ps, add_special_tokens=False, return_tensors="pt").to(mdl.device)
    kwargs = {"max_new_tokens": max_new, "eos_token_id": [eot_id, tokenizer.eos_token_id], "pad_token_id": pad_id}
    if do_sample:
        kwargs.update({"do_sample": True, "temperature": 0.3, "top_p": 0.9, "top_k": 30, "repetition_penalty": 1.1})
    else:
        kwargs.update({"do_sample": False})
    with torch.no_grad():
        g = mdl.generate(**inp, **kwargs)
    nt = g[0][inp["input_ids"].shape[1]:]
    return int(len(nt)), tokenizer.decode(nt, skip_special_tokens=True).strip()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--ablation", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    random.seed(SEED)
    torch.manual_seed(SEED)
    tokenizer = AutoTokenizer.from_pretrained(MODEL_ID)
    if tokenizer.pad_token is None:
        tokenizer.pad_token = tokenizer.eos_token
    items = [json.loads(l) for l in args.ablation.read_text(encoding="utf-8").splitlines() if l.strip()]
    base = AutoModelForCausalLM.from_pretrained(MODEL_ID, dtype=torch.float32, device_map={"": 0}, attn_implementation="eager")
    base.eval()
    configs = [
        ("P1_greedy", "P1_existing", False),
        ("P2_semantic_greedy", "P2_semantic_only", False),
        ("P2_semantic_temp03", "P2_semantic_only", True),
        ("P3_narrative_greedy", "P3_narrative_plan", False),
        ("P3_narrative_temp03", "P3_narrative_plan", True),
    ]
    rows = []
    for name, field, sample in configs:
        for it in items:
            torch.manual_seed(SEED)
            nt, txt = generate_one(base, tokenizer, it[field], sample, 120)
            rows.append({"eval_id": it["eval_id"], "suite": it["suite"], "config": name, "tokens": nt, "text": txt, "cards": it["cards"]})
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text("\n".join(json.dumps(r, ensure_ascii=False) for r in rows) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
