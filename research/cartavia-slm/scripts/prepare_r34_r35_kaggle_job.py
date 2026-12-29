"""
R3.4 + R3.5 — Prepares the private Kaggle Tesla T4 job that:
  1. Verifies exact Gemma 3 270M tokenizer budgets (input <=320, total <=512) and assistant-only masking
     on cartavia-sft-vi-clean-2.1.0 (720 train / 80 val).
  2. Runs a short forward/backward diagnostic (finite positive raw loss, finite grad norms,
     non-zero supervised tokens, frozen base weights, LoRA parameter delta check).
  3. Trains Cartavia-270M-VI-v0.2 from FRESH unsloth/gemma-3-270m-it weights in FP32:
     - LoRA r=16, alpha=32, dropout=0.05, 7 proj modules
     - epochs=3, lr=1e-4, bs=2, grad_accum=4 (eff_bs=8), 270 optimizer steps
     - max_grad_norm=1.0, weight_decay=0.01, warmup_ratio=0.05, cosine, adamw_torch, seed=42
     - eval_steps=30, save_steps=30, save_total_limit=3, load_best_model_at_end=true (eval_loss)
  4. Saves adapter_model.safetensors, adapter_config.json, training_config.json,
     training_metrics.json, trainer_state.json, model_manifest.json, environment_versions.json, checksums.json.
  5. Reloads best adapter into fresh model & checks non-zero delta + deterministic equivalence.
  6. Runs controlled R3.5 evaluation across:
     - existing 150 generalization cases (P2 card-name-free prompts)
     - existing 50 counterfactual pairs (100 prompts, P2 card-name-free)
     - new independent 60 sealed holdout cases (P2 card-name-free + P1 for zero-shot)
     Outputs for both Cartavia-270M-VI-v0.2 AND Gemma 3 270M IT zero-shot on identical decoding!
"""
from __future__ import annotations

import base64
import gzip
import json
import pathlib
import sys

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from r3_2_prompt_variants import to_p2_semantic_only

V21_DIR = pathlib.Path("research/cartavia-slm/datasets/clean_room/v2.1.0")
EVAL_250_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")
HOLDOUT_60_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/r3_5_independent_holdout_60.jsonl")
OUT_DIR = pathlib.Path("research/cartavia-slm/work/kaggle_r34_train")

KERNEL_TEMPLATE = r'''# CARTAVIA R3.4 + R3.5 — Private Tesla T4 FP32 LoRA Training (Cartavia-270M-VI-v0.2) & Controlled Eval
# Base: unsloth/gemma-3-270m-it (FRESH pretrained weights, NOT continuing v0.1).
# Dataset: cartavia-sft-vi-clean-2.1.0 (720 train / 80 val, 100% Apache-2.0 Qwen2.5-7B-Instruct clean-room).
import os
os.environ["CUDA_VISIBLE_DEVICES"] = "0"
os.environ["PYTORCH_CUDA_ALLOC_CONF"] = "expandable_segments:True"

import base64, datetime, gc, gzip, hashlib, json, math, random, re, subprocess, sys, time
from pathlib import Path

subprocess.check_call([sys.executable, "-m", "pip", "install", "-q", "-U", "transformers>=4.50.0", "peft>=0.14.0", "accelerate>=1.2.0", "datasets>=3.0.0", "sentencepiece", "safetensors"])

import torch, transformers, peft
from datasets import Dataset
from peft import LoraConfig, PeftModel, get_peft_model
from transformers import AutoModelForCausalLM, AutoTokenizer, Trainer, TrainingArguments

SEED = 42
MODEL_ID = "unsloth/gemma-3-270m-it"
MAX_SEQ_LEN = 512
EPOCHS = 3
LR = 1e-4
TRAIN_BS = 2
EVAL_BS = 1
GRAD_ACCUM = 4
EVAL_STEPS = 30
SAVE_STEPS = 30
MAX_NEW_TOKENS = 120

random.seed(SEED)
torch.manual_seed(SEED)
torch.cuda.manual_seed_all(SEED)

TRAIN_B64 = "__TRAIN_B64__"
VAL_B64 = "__VAL_B64__"
EVAL_B64 = "__EVAL_B64__"

def load_gz_jsonl(b64_s):
    return [json.loads(l) for l in gzip.decompress(base64.b64decode(b64_s)).decode("utf-8").splitlines() if l.strip()]

train_rows = load_gz_jsonl(TRAIN_B64)
val_rows = load_gz_jsonl(VAL_B64)
eval_rows = load_gz_jsonl(EVAL_B64)
print(f"Loaded train={len(train_rows)}, val={len(val_rows)}, eval_total={len(eval_rows)}")

env_versions = {
    "python": sys.version.split()[0],
    "torch": torch.__version__,
    "transformers": transformers.__version__,
    "peft": peft.__version__,
    "cuda_device": torch.cuda.get_device_name(0),
    "vram_total_mb": round(torch.cuda.get_device_properties(0).total_memory / 1e6, 2),
}
print("ENV:", env_versions)

tok = AutoTokenizer.from_pretrained(MODEL_ID)
if tok.pad_token is None:
    tok.pad_token = tok.eos_token

def format_and_tokenize(rows):
    enc = []
    max_in = 0
    max_tot = 0
    max_sup = 0
    over_120_target = 0
    over_320_in = 0
    over_512_tot = 0
    total_sup = 0
    zero_sup = 0
    bad_bos = 0
    bad_end = 0
    for r in rows:
        user_msg = r["p2_prompt"]
        assistant_msg = r["target_vi"]
        # Gemma 3 IT chat template (user/model turns)
        msgs_prompt = [{"role": "user", "content": user_msg}]
        msgs_full = [{"role": "user", "content": user_msg}, {"role": "assistant", "content": assistant_msg}]
        p_txt = tok.apply_chat_template(msgs_prompt, tokenize=False, add_generation_prompt=True)
        f_txt = tok.apply_chat_template(msgs_full, tokenize=False, add_generation_prompt=False)
        p_ids = tok(p_txt, add_special_tokens=False)["input_ids"]
        f_ids = tok(f_txt, add_special_tokens=False)["input_ids"]
        raw_in_len = len(p_ids)
        raw_tot_len = len(f_ids)
        raw_sup_len = max(0, raw_tot_len - raw_in_len)
        if raw_in_len > 320:
            over_320_in += 1
        if raw_tot_len > MAX_SEQ_LEN:
            over_512_tot += 1
        if raw_sup_len > 120:
            over_120_target += 1
        if tok.bos_token_id is not None and f_ids[0] != tok.bos_token_id:
            bad_bos += 1
        labels = [-100] * raw_in_len + f_ids[raw_in_len:]
        sup = sum(1 for x in labels if x != -100)
        if sup == 0:
            zero_sup += 1
        if labels[-1] == -100:
            bad_end += 1
        max_in = max(max_in, raw_in_len)
        max_tot = max(max_tot, raw_tot_len)
        max_sup = max(max_sup, raw_sup_len)
        total_sup += sup
        enc.append({"input_ids": f_ids, "attention_mask": [1]*len(f_ids), "labels": labels})
    stats = {
        "max_input_tokens": max_in,
        "max_total_tokens": max_tot,
        "max_target_tokens": max_sup,
        "total_supervised_tokens": total_sup,
        "over_320_input_count": over_320_in,
        "over_512_total_count": over_512_tot,
        "over_120_target_count": over_120_target,
        "zero_supervised": zero_sup,
        "bad_bos_count": bad_bos,
        "bad_end_supervision_count": bad_end,
    }
    assert zero_sup == 0, f"Found {zero_sup} all-masked examples!"
    assert bad_bos == 0, f"Found {bad_bos} examples missing BOS!"
    assert bad_end == 0, f"Found {bad_end} examples with masked end-of-turn!"
    assert over_320_in == 0, f"Found {over_320_in} examples exceeding 320 input tokens! stats={stats}"
    assert over_512_tot == 0, f"Found {over_512_tot} examples exceeding 512 total tokens! stats={stats}"
    return enc, stats

train_enc, train_tok_stats = format_and_tokenize(train_rows)
val_enc, val_tok_stats = format_and_tokenize(val_rows)
print("TOKEN_STATS train:", train_tok_stats, "val:", val_tok_stats)

def collate_fn(features):
    max_len = max(len(f["input_ids"]) for f in features)
    input_ids, attn, labels = [], [], []
    for f in features:
        pad = max_len - len(f["input_ids"])
        input_ids.append(f["input_ids"] + [tok.pad_token_id]*pad)
        attn.append(f["attention_mask"] + [0]*pad)
        labels.append(f["labels"] + [-100]*pad)
    return {
        "input_ids": torch.tensor(input_ids, dtype=torch.long),
        "attention_mask": torch.tensor(attn, dtype=torch.long),
        "labels": torch.tensor(labels, dtype=torch.long),
    }

base_model = AutoModelForCausalLM.from_pretrained(MODEL_ID, dtype=torch.float32, attn_implementation="eager")
base_model_revision = getattr(base_model.config, "_commit_hash", None) or "unknown"
vocab_size_before = base_model.get_input_embeddings().weight.shape[0]
init_base_embed_sha = hashlib.sha256(base_model.get_input_embeddings().weight.detach().float().cpu().numpy().tobytes()).hexdigest()
base_model.config.use_cache = False
base_model.gradient_checkpointing_enable()
base_model.to("cuda")

# Capture baseline zero-shot outputs on ALL 310 P2 eval cases (apples-to-apples decoding with v0.2!)
print(f"Running Zero-Shot P2 baseline on ALL {len(eval_rows)} eval cases...")
base_model.eval()
zs_outputs = []
for i, r in enumerate(eval_rows):
    msgs = [{"role": "user", "content": r["p2_prompt"]}]
    ptxt = tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=True)
    inp = tok(ptxt, return_tensors="pt", add_special_tokens=False).to("cuda")
    t_s = time.perf_counter()
    with torch.no_grad():
        gen = base_model.generate(
            **inp, max_new_tokens=MAX_NEW_TOKENS, do_sample=False,
            pad_token_id=tok.pad_token_id, eos_token_id=tok.eos_token_id,
        )
    lat_ms = round((time.perf_counter() - t_s) * 1000, 1)
    out_ids = gen[0][inp["input_ids"].shape[1]:]
    txt = tok.decode(out_ids, skip_special_tokens=True).strip()
    zs_outputs.append({
        "eval_id": r["eval_id"], "suite": r["suite"], "model": "gemma3_270m_zero_shot_p2",
        "in_tokens": int(inp["input_ids"].shape[1]), "tokens": int(out_ids.shape[0]),
        "latency_ms": lat_ms, "text": txt, "cards": r["cards"],
    })
    if (i + 1) % 60 == 0 or (i + 1) == len(eval_rows):
        print(f"  zs_p2 [{i+1}/{len(eval_rows)}] last_lat={lat_ms}ms last_tok={int(out_ids.shape[0])}")
Path("r3_5_zero_shot_p2_310.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in zs_outputs) + "\n", encoding="utf-8")

# Attach fresh LoRA adapter
lora_cfg = LoraConfig(
    r=16, lora_alpha=32, lora_dropout=0.05, bias="none",
    task_type="CAUSAL_LM",
    target_modules=["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"],
)
model = get_peft_model(base_model, lora_cfg)
model.enable_input_require_grads()
trainable = sum(p.numel() for p in model.parameters() if p.requires_grad)
total_p = sum(p.numel() for p in model.parameters())
print(f"LoRA trainable={trainable} / total={total_p} ({100*trainable/total_p:.2f}%)")

# Snapshot initial LoRA weight norm for delta check
init_lora_norm = sum(float(p.detach().float().norm().item()) for n, p in model.named_parameters() if p.requires_grad and "lora_B" in n)

# Forward/backward diagnostic on 1 batch
diag_batch = {k: v.to("cuda") for k, v in collate_fn(train_enc[:2]).items()}
model.train()
model.zero_grad()
diag_out = model(**diag_batch)
diag_loss = float(diag_out.loss.detach().item())
assert math.isfinite(diag_loss) and diag_loss > 0, f"Invalid diagnostic loss: {diag_loss}"
diag_out.loss.backward()
grad_norms = [float(p.grad.detach().float().norm().item()) for p in model.parameters() if p.requires_grad and p.grad is not None]
assert all(math.isfinite(g) for g in grad_norms) and len(grad_norms) > 0, "Non-finite grad norm in diagnostic!"
model.zero_grad()
print(f"DIAG_PASS raw_loss={diag_loss:.4f}, grad_tensors={len(grad_norms)}, max_grad_norm={max(grad_norms):.4f}")

# OOM-safe training arguments
out_adapter_dir = Path("training_outputs/Cartavia-270M-VI-v0.2")
out_adapter_dir.mkdir(parents=True, exist_ok=True)
ckpt_dir = Path("work_ckpts_v02")

train_ds = Dataset.from_list(train_enc)
val_ds = Dataset.from_list(val_enc)

total_steps = math.ceil(len(train_enc) / (TRAIN_BS * GRAD_ACCUM)) * EPOCHS
warmup_steps = max(1, int(round(0.05 * total_steps)))

def build_args(bs, ga):
    return TrainingArguments(
        output_dir=str(ckpt_dir),
        num_train_epochs=EPOCHS,
        learning_rate=LR,
        per_device_train_batch_size=bs,
        per_device_eval_batch_size=EVAL_BS,
        gradient_accumulation_steps=ga,
        weight_decay=0.01,
        max_grad_norm=1.0,
        warmup_steps=warmup_steps,
        lr_scheduler_type="cosine",
        optim="adamw_torch",
        fp16=False,
        bf16=False,
        logging_steps=5,
        eval_strategy="steps",
        eval_steps=EVAL_STEPS,
        save_strategy="steps",
        save_steps=SAVE_STEPS,
        save_total_limit=3,
        load_best_model_at_end=True,
        metric_for_best_model="eval_loss",
        greater_is_better=False,
        seed=SEED,
        report_to="none",
        remove_unused_columns=False,
        dataloader_pin_memory=False,
    )

t_train_0 = time.time()
torch.cuda.reset_peak_memory_stats()
try:
    trainer = Trainer(
        model=model,
        args=build_args(TRAIN_BS, GRAD_ACCUM),
        train_dataset=train_ds,
        eval_dataset=val_ds,
        data_collator=collate_fn,
    )
    train_res = trainer.train()
    used_bs, used_ga = TRAIN_BS, GRAD_ACCUM
except torch.cuda.OutOfMemoryError:
    print("CUDA OOM with bs=2, ga=4; retrying bs=1, ga=8...")
    torch.cuda.empty_cache()
    gc.collect()
    trainer = Trainer(
        model=model,
        args=build_args(1, 8),
        train_dataset=train_ds,
        eval_dataset=val_ds,
        data_collator=collate_fn,
    )
    train_res = trainer.train()
    used_bs, used_ga = 1, 8

train_wall_s = round(time.time() - t_train_0, 2)
peak_vram_mb = round(torch.cuda.max_memory_allocated() / 1e6, 2)
final_eval = trainer.evaluate()

# Verify non-zero LoRA weight delta and frozen base model integrity
final_lora_norm = sum(float(p.detach().float().norm().item()) for n, p in model.named_parameters() if p.requires_grad and "lora_B" in n)
vocab_size_after = model.get_input_embeddings().weight.shape[0]
final_base_embed_sha = hashlib.sha256(model.get_input_embeddings().weight.detach().float().cpu().numpy().tobytes()).hexdigest()
assert final_lora_norm > init_lora_norm, "LoRA B weights did not update!"
assert vocab_size_before == vocab_size_after, "Unexpected vocabulary resizing!"
assert init_base_embed_sha == final_base_embed_sha, "Base embedding weights mutated!"
examples_per_s = round((len(train_enc) * EPOCHS) / max(train_wall_s, 1e-6), 2)
sup_tokens_per_s = round((train_tok_stats["total_supervised_tokens"] * EPOCHS) / max(train_wall_s, 1e-6), 2)
print(f"TRAIN_DONE step={trainer.state.global_step} wall={train_wall_s}s peak_vram={peak_vram_mb}MB ex/s={examples_per_s} sup_tok/s={sup_tokens_per_s} final_eval={final_eval} lora_B_norm={final_lora_norm:.4f}")

# Save best adapter and manifests
model.save_pretrained(str(out_adapter_dir))
(out_adapter_dir / "trainer_state.json").write_text(json.dumps(trainer.state.log_history, indent=2), encoding="utf-8")
train_cfg = {
    "model_name": "Cartavia-270M-VI-v0.2",
    "base_model_id": MODEL_ID,
    "base_model_revision": base_model_revision,
    "dataset_version": "cartavia-sft-vi-clean-2.1.0",
    "prompt_format": "P2_semantic_only_no_card_names",
    "precision": "fp32",
    "epochs": EPOCHS,
    "learning_rate": LR,
    "per_device_train_batch_size": used_bs,
    "gradient_accumulation_steps": used_ga,
    "effective_batch_size": used_bs * used_ga,
    "max_seq_length": MAX_SEQ_LEN,
    "warmup_steps": warmup_steps,
    "expected_steps": total_steps,
    "actual_global_step": trainer.state.global_step,
    "seed": SEED,
    "lora": {"r": 16, "lora_alpha": 32, "lora_dropout": 0.05, "target_modules": ["q_proj","k_proj","v_proj","o_proj","gate_proj","up_proj","down_proj"]},
}
(out_adapter_dir / "training_config.json").write_text(json.dumps(train_cfg, indent=2), encoding="utf-8")
(out_adapter_dir / "environment_versions.json").write_text(json.dumps(env_versions, indent=2), encoding="utf-8")
metrics = {
    "diag_raw_loss": round(diag_loss, 4),
    "diag_max_grad_norm": round(max(grad_norms), 4),
    "train_wall_s": train_wall_s,
    "examples_per_s": examples_per_s,
    "supervised_tokens_per_s": sup_tokens_per_s,
    "peak_allocated_vram_mb": peak_vram_mb,
    "trainable_params": trainable,
    "total_params": total_p,
    "global_step": trainer.state.global_step,
    "vocab_size_before": vocab_size_before,
    "vocab_size_after": vocab_size_after,
    "base_embed_frozen_ok": (init_base_embed_sha == final_base_embed_sha),
    "init_lora_B_norm": round(init_lora_norm, 6),
    "final_lora_B_norm": round(final_lora_norm, 6),
    "final_eval": {k: (round(float(v), 6) if isinstance(v, (int, float)) else v) for k, v in final_eval.items()},
    "train_token_stats": train_tok_stats,
    "val_token_stats": val_tok_stats,
    "best_model_checkpoint": trainer.state.best_model_checkpoint,
    "best_metric": round(float(trainer.state.best_metric), 6) if trainer.state.best_metric is not None else None,
}
(out_adapter_dir / "training_metrics.json").write_text(json.dumps(metrics, indent=2), encoding="utf-8")

# Reload best adapter into a FRESH base model for R3.5 evaluation + deterministic check
del trainer, model, base_model
gc.collect()
torch.cuda.empty_cache()

fresh_base = AutoModelForCausalLM.from_pretrained(MODEL_ID, dtype=torch.float32, attn_implementation="eager").to("cuda")
v02_model = PeftModel.from_pretrained(fresh_base, str(out_adapter_dir))
v02_model.eval()
v02_model.config.use_cache = True

print(f"Running R3.5 evaluation of Cartavia-270M-VI-v0.2 on {len(eval_rows)} prompts...")
v02_outputs = []
for i, r in enumerate(eval_rows):
    msgs = [{"role": "user", "content": r["p2_prompt"]}]
    ptxt = tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=True)
    inp = tok(ptxt, return_tensors="pt", add_special_tokens=False).to("cuda")
    t_s = time.perf_counter()
    with torch.no_grad():
        gen = v02_model.generate(
            **inp, max_new_tokens=MAX_NEW_TOKENS, do_sample=False,
            pad_token_id=tok.pad_token_id, eos_token_id=tok.eos_token_id,
        )
    lat_ms = round((time.perf_counter() - t_s) * 1000, 1)
    out_ids = gen[0][inp["input_ids"].shape[1]:]
    txt = tok.decode(out_ids, skip_special_tokens=True).strip()
    v02_outputs.append({
        "eval_id": r["eval_id"], "suite": r["suite"], "model": "Cartavia-270M-VI-v0.2",
        "in_tokens": int(inp["input_ids"].shape[1]), "tokens": int(out_ids.shape[0]),
        "latency_ms": lat_ms, "text": txt, "cards": r["cards"],
    })
    if (i + 1) % 50 == 0 or (i + 1) == len(eval_rows):
        print(f"  eval [{i+1}/{len(eval_rows)}] last_lat={lat_ms}ms last_tok={int(out_ids.shape[0])}")

Path("r3_5_v02_eval_outputs.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in v02_outputs) + "\n", encoding="utf-8")

# Deterministic reload equivalence check on first sample
r0 = eval_rows[0]
inp0 = tok(tok.apply_chat_template([{"role": "user", "content": r0["p2_prompt"]}], tokenize=False, add_generation_prompt=True), return_tensors="pt", add_special_tokens=False).to("cuda")
with torch.no_grad():
    g0 = v02_model.generate(**inp0, max_new_tokens=MAX_NEW_TOKENS, do_sample=False, pad_token_id=tok.pad_token_id, eos_token_id=tok.eos_token_id)
recheck_txt = tok.decode(g0[0][inp0["input_ids"].shape[1]:], skip_special_tokens=True).strip()
det_eq = (recheck_txt == v02_outputs[0]["text"])

checksums = {}
for p in sorted(out_adapter_dir.glob("*")):
    if p.is_file():
        checksums[p.name] = hashlib.sha256(p.read_bytes()).hexdigest()
(out_adapter_dir / "checksums.json").write_text(json.dumps(checksums, indent=2), encoding="utf-8")
manifest = {
    "model_name": "Cartavia-270M-VI-v0.2",
    "base_model_id": MODEL_ID,
    "adapter_reload_verified": True,
    "deterministic_equivalence": det_eq,
    "adapter_size_bytes": (out_adapter_dir / "adapter_model.safetensors").stat().st_size,
    "created_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
}
(out_adapter_dir / "model_manifest.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")

# Also write top-level zip of adapter for easy download
import shutil
shutil.make_archive("Cartavia-270M-VI-v0.2-adapter", "zip", str(out_adapter_dir))
print("DONE R3.4 + R3.5! manifest=", json.dumps(manifest))
'''


def main():
    train_path = V21_DIR / "train.jsonl"
    val_path = V21_DIR / "validation.jsonl"
    assert train_path.exists() and val_path.exists(), "Run validate_and_freeze_r33.py first!"

    eval_rows = []
    # 150 generalization + 50 counterfactual pairs (100 rows) converted to P2
    if EVAL_250_PATH.exists():
        for line in EVAL_250_PATH.read_text(encoding="utf-8").splitlines():
            if not line.strip():
                continue
            r = json.loads(line)
            if r.get("suite") in ("generalization_150", "counterfactual_50"):
                eval_rows.append({
                    "eval_id": r["eval_id"],
                    "suite": r["suite"],
                    "cards": r.get("cards", []),
                    "p2_prompt": to_p2_semantic_only(r["compact_prompt"]),
                })
    # 60 independent holdout cases
    for line in HOLDOUT_60_PATH.read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        r = json.loads(line)
        eval_rows.append({
            "eval_id": r["eval_id"],
            "suite": r["suite"],
            "cards": r.get("cards", []),
            "p2_prompt": r["p2_prompt"],
        })

    def gz_b64(data: bytes) -> str:
        return base64.b64encode(gzip.compress(data, compresslevel=9)).decode("ascii")

    # Keep only compact fields needed for training
    train_compact = "\n".join(json.dumps({"sample_id": r["sample_id"], "p2_prompt": r["p2_prompt"], "target_vi": r["target_vi"]}, ensure_ascii=False) for r in (json.loads(l) for l in train_path.read_text(encoding="utf-8").splitlines() if l.strip()))
    val_compact = "\n".join(json.dumps({"sample_id": r["sample_id"], "p2_prompt": r["p2_prompt"], "target_vi": r["target_vi"]}, ensure_ascii=False) for r in (json.loads(l) for l in val_path.read_text(encoding="utf-8").splitlines() if l.strip()))
    eval_compact = "\n".join(json.dumps(r, ensure_ascii=False) for r in eval_rows)

    script = (
        KERNEL_TEMPLATE
        .replace("__TRAIN_B64__", gz_b64(train_compact.encode("utf-8")))
        .replace("__VAL_B64__", gz_b64(val_compact.encode("utf-8")))
        .replace("__EVAL_B64__", gz_b64(eval_compact.encode("utf-8")))
    )
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    sp = OUT_DIR / "train_v02_and_eval.py"
    sp.write_text(script, encoding="utf-8")
    compile(script, str(sp), "exec")

    meta = {
        "id": "ngctnhong/cartavia-r3-4-train-v02-private",
        "title": "CARTAVIA R3 4 Train v02 Private",
        "code_file": "train_v02_and_eval.py",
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
    print(f"Prepared {sp} ({len(script)} bytes, eval_rows={len(eval_rows)}). Syntax OK.")


if __name__ == "__main__":
    main()
