"""
CARTAVIA R3.1 — Standalone LoRA Pilot Training Script (Cartavia-270M-VI-v0.1)
Fresh pretrained base model (unsloth/gemma-3-270m-it). NEVER resumes smoke adapter.
Designed for private Colab/Kaggle Tesla T4 GPU execution.
"""
import os
os.environ["CUDA_VISIBLE_DEVICES"] = "0"
os.environ["PYTORCH_CUDA_ALLOC_CONF"] = "expandable_segments:True"

import gc
import hashlib
import json
import math
import random
import shutil
import statistics
import sys
import time
from pathlib import Path

import torch
import transformers
import peft
from datasets import Dataset
from peft import LoraConfig, PeftModel, get_peft_model
from transformers import AutoModelForCausalLM, AutoTokenizer, Trainer, TrainingArguments

SEED = 42
MODEL_ID = "unsloth/gemma-3-270m-it"
MAX_SEQ_LEN = 512
EPOCHS = 3
LR = 1e-4
TRAIN_BS = 2
GRAD_ACCUM = 4  # effective_batch_size = 8
EVAL_STEPS = 10
SAVE_STEPS = 10

GEN_CFG = {
    "do_sample": True,
    "temperature": 0.3,
    "top_p": 0.9,
    "top_k": 30,
    "max_new_tokens": 120,
    "repetition_penalty": 1.1,
}


def sha256_file(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()


def load_permitted_jsonl(path: Path):
    rows = [json.loads(l) for l in path.read_text(encoding="utf-8").splitlines() if l.strip()]
    bad = [i for i, r in enumerate(rows) if r.get("training_eligibility") != "PERMITTED"]
    assert not bad, f"Blocked {len(bad)} non-PERMITTED rows in {path}"
    return rows


def run_pilot(
    train_path: Path,
    val_path: Path,
    eval_prompts_path: Path,
    out_dir: Path,
    work_dir: Path,
):
    random.seed(SEED)
    torch.manual_seed(SEED)
    if torch.cuda.is_available():
        torch.cuda.manual_seed_all(SEED)
        assert torch.cuda.device_count() == 1
        torch.cuda.reset_peak_memory_stats()

    out_dir.mkdir(parents=True, exist_ok=True)
    work_dir.mkdir(parents=True, exist_ok=True)

    train_rows = load_permitted_jsonl(train_path)
    val_rows = load_permitted_jsonl(val_path)
    eval_rows = [json.loads(l) for l in eval_prompts_path.read_text(encoding="utf-8").splitlines() if l.strip()] if eval_prompts_path.exists() else []

    tokenizer = AutoTokenizer.from_pretrained(MODEL_ID)
    if tokenizer.pad_token is None:
        tokenizer.pad_token = tokenizer.eos_token
    bos_id = tokenizer.bos_token_id
    pad_id = tokenizer.pad_token_id
    eot_id = tokenizer.convert_tokens_to_ids("<end_of_turn>")

    def tokenize_fn(ex):
        msgs = ex["messages"]
        p_str = tokenizer.apply_chat_template([msgs[0]], tokenize=False, add_generation_prompt=True)
        f_str = tokenizer.apply_chat_template(msgs, tokenize=False, add_generation_prompt=False)
        p_ids = tokenizer(p_str, add_special_tokens=False)["input_ids"]
        f_ids = tokenizer(f_str, add_special_tokens=False)["input_ids"]
        assert len(f_ids) <= MAX_SEQ_LEN
        assert f_ids[:len(p_ids)] == p_ids
        assert f_ids.count(bos_id) == 1
        labels = ([-100] * len(p_ids)) + f_ids[len(p_ids):]
        return {"input_ids": f_ids, "attention_mask": [1] * len(f_ids), "labels": labels}

    train_ds = Dataset.from_list(train_rows).map(tokenize_fn, remove_columns=list(train_rows[0].keys()))
    val_ds = Dataset.from_list(val_rows).map(tokenize_fn, remove_columns=list(val_rows[0].keys()))

    class DynamicPadCollator:
        def __call__(self, features):
            ml = max(len(f["input_ids"]) for f in features)
            if ml % 8 != 0:
                ml = ((ml // 8) + 1) * 8
            inp, attn, lbl = [], [], []
            for f in features:
                pn = ml - len(f["input_ids"])
                inp.append(f["input_ids"] + [pad_id] * pn)
                attn.append(f["attention_mask"] + [0] * pn)
                lbl.append(f["labels"] + [-100] * pn)
            return {
                "input_ids": torch.tensor(inp, dtype=torch.long),
                "attention_mask": torch.tensor(attn, dtype=torch.long),
                "labels": torch.tensor(lbl, dtype=torch.long),
            }

    def train_with_bs(bs: int, ga: int):
        base = AutoModelForCausalLM.from_pretrained(MODEL_ID, dtype=torch.float32, device_map={"": 0}, attn_implementation="eager")
        base.config.use_cache = False
        base.gradient_checkpointing_enable()
        base.enable_input_require_grads()

        lora_cfg = LoraConfig(
            r=16, lora_alpha=32, lora_dropout=0.05, bias="none", task_type="CAUSAL_LM",
            target_modules=["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"],
        )
        model = get_peft_model(base, lora_cfg)
        trainable_p = sum(p.numel() for p in model.parameters() if p.requires_grad)
        total_p = sum(p.numel() for p in model.parameters())

        ckpt_dir = work_dir / "ckpts"
        args = TrainingArguments(
            output_dir=str(ckpt_dir),
            num_train_epochs=EPOCHS,
            per_device_train_batch_size=bs,
            per_device_eval_batch_size=1,
            gradient_accumulation_steps=ga,
            gradient_checkpointing=True,
            learning_rate=LR,
            lr_scheduler_type="cosine",
            warmup_ratio=0.05,
            weight_decay=0.01,
            max_grad_norm=1.0,
            optim="adamw_torch",
            fp16=False,
            bf16=False,
            logging_steps=1,
            eval_strategy="steps",
            eval_steps=EVAL_STEPS,
            save_strategy="steps",
            save_steps=SAVE_STEPS,
            save_total_limit=3,
            load_best_model_at_end=True,
            metric_for_best_model="eval_loss",
            greater_is_better=False,
            prediction_loss_only=True,
            seed=SEED,
            report_to="none",
        )
        trainer = Trainer(model=model, args=args, train_dataset=train_ds, eval_dataset=val_ds, data_collator=DynamicPadCollator())
        t0 = time.time()
        trainer.train()
        train_wall_s = round(time.time() - t0, 2)
        t_ev0 = time.time()
        final_eval = trainer.evaluate()
        eval_wall_s = round(time.time() - t_ev0, 2)

        model.save_pretrained(str(out_dir))
        tokenizer.save_pretrained(str(out_dir))
        (out_dir / "trainer_state.json").write_text(json.dumps(trainer.state.__dict__, indent=2, default=str), encoding="utf-8")

        # Deterministic pre-save check
        model.eval()
        model.config.use_cache = True
        p0 = tokenizer.apply_chat_template([val_rows[0]["messages"][0]], tokenize=False, add_generation_prompt=True)
        i0 = tokenizer(p0, add_special_tokens=False, return_tensors="pt").to(model.device)
        with torch.no_grad():
            g0 = model.generate(**i0, max_new_tokens=64, do_sample=False, eos_token_id=[eot_id, tokenizer.eos_token_id], pad_token_id=pad_id)
        pre_out = tokenizer.decode(g0[0][i0["input_ids"].shape[1]:], skip_special_tokens=True).strip()

        metrics = {
            "model_name": "Cartavia-270M-VI-v0.1",
            "base_model_id": MODEL_ID,
            "intended_base_model": "google/gemma-3-270m-it",
            "gpu_name": torch.cuda.get_device_name(0) if torch.cuda.is_available() else "CPU",
            "gpu_total_vram_mb": round(torch.cuda.get_device_properties(0).total_memory / (1024**2), 2) if torch.cuda.is_available() else 0.0,
            "peak_allocated_vram_mb": round(torch.cuda.max_memory_allocated() / (1024**2), 2) if torch.cuda.is_available() else 0.0,
            "peak_reserved_vram_mb": round(torch.cuda.max_memory_reserved() / (1024**2), 2) if torch.cuda.is_available() else 0.0,
            "batch_size": bs,
            "grad_accum": ga,
            "effective_batch_size": bs * ga,
            "epochs": EPOCHS,
            "lr": LR,
            "global_step": trainer.state.global_step,
            "best_checkpoint": trainer.state.best_model_checkpoint,
            "best_eval_loss": trainer.state.best_metric,
            "final_eval": final_eval,
            "train_wall_s": train_wall_s,
            "eval_wall_s": eval_wall_s,
            "trainable_params": trainable_p,
            "total_params": total_p,
            "trainable_pct": round(100.0 * trainable_p / total_p, 4),
            "log_history": trainer.state.log_history,
            "pre_save_greedy_sample": pre_out,
        }
        del trainer, model, base
        gc.collect()
        if torch.cuda.is_available():
            torch.cuda.empty_cache()
        return metrics

    try:
        metrics = train_with_bs(TRAIN_BS, GRAD_ACCUM)
    except torch.OutOfMemoryError:
        gc.collect()
        torch.cuda.empty_cache()
        metrics = train_with_bs(1, 8)

    # Reload verification + real inference for A (base) and C (LoRA)
    eval_cases = []
    for r in val_rows:
        eval_cases.append({"eval_id": r["sample_id"], "suite": "clean_room_val_30", "compact_prompt": r["messages"][0]["content"], "reference_target": r["messages"][1]["content"], "cards": r["cards"]})
    for r in eval_rows:
        eval_cases.append({"eval_id": r["eval_id"], "suite": r["suite"], "compact_prompt": r["compact_prompt"], "baseline_v23_synthesis": r.get("baseline_v23_synthesis", ""), "cards": r["cards"]})

    def generate_batch(mdl, prompt_text: str, deterministic: bool = False):
        ps = tokenizer.apply_chat_template([{"role": "user", "content": prompt_text}], tokenize=False, add_generation_prompt=True)
        inp = tokenizer(ps, add_special_tokens=False, return_tensors="pt").to(mdl.device)
        with torch.no_grad():
            if deterministic:
                g = mdl.generate(**inp, max_new_tokens=64, do_sample=False, eos_token_id=[eot_id, tokenizer.eos_token_id], pad_token_id=pad_id)
            else:
                g = mdl.generate(**inp, eos_token_id=[eot_id, tokenizer.eos_token_id], pad_token_id=pad_id, **GEN_CFG)
        nt = g[0][inp["input_ids"].shape[1]:]
        return int(len(nt)), tokenizer.decode(nt, skip_special_tokens=True).strip()

    re_base = AutoModelForCausalLM.from_pretrained(MODEL_ID, dtype=torch.float32, device_map={"": 0}, attn_implementation="eager")
    re_base.eval()
    base_res = {}
    for c in eval_cases:
        torch.manual_seed(SEED)
        base_res[c["eval_id"]] = generate_batch(re_base, c["compact_prompt"], deterministic=False)

    re_model = PeftModel.from_pretrained(re_base, str(out_dir))
    re_model.eval()
    _, post_out = generate_batch(re_model, val_rows[0]["messages"][0]["content"], deterministic=True)
    metrics["reloaded_deterministic_match"] = (post_out == metrics["pre_save_greedy_sample"])

    out_jsonl = []
    for c in eval_cases:
        torch.manual_seed(SEED)
        ad_n, ad_txt = generate_batch(re_model, c["compact_prompt"], deterministic=False)
        bt_n, bt_txt = base_res[c["eval_id"]]
        out_jsonl.append({
            **c,
            "base_tokens": bt_n,
            "base_output": bt_txt,
            "lora_tokens": ad_n,
            "lora_output": ad_txt,
        })

    (work_dir / "r3_1_eval_outputs.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in out_jsonl) + "\n", encoding="utf-8")
    adapter_size_bytes = sum(f.stat().st_size for f in out_dir.rglob("*") if f.is_file())
    metrics["adapter_size_bytes"] = adapter_size_bytes

    env_info = {"python": sys.version.split()[0], "torch": torch.__version__, "transformers": transformers.__version__, "peft": peft.__version__}
    (out_dir / "environment_versions.json").write_text(json.dumps(env_info, indent=2), encoding="utf-8")
    (out_dir / "training_config.json").write_text(json.dumps({"model_id": MODEL_ID, "epochs": EPOCHS, "lr": LR, "bs": metrics["batch_size"], "ga": metrics["grad_accum"], "gen_cfg": GEN_CFG, "seed": SEED}, indent=2), encoding="utf-8")
    (out_dir / "training_metrics.json").write_text(json.dumps(metrics, indent=2, ensure_ascii=False), encoding="utf-8")
    checksums = {f.name: sha256_file(f) for f in sorted(out_dir.iterdir()) if f.is_file() and f.name != "checksums.json"}
    (out_dir / "checksums.json").write_text(json.dumps(checksums, indent=2), encoding="utf-8")
    shutil.make_archive(str(work_dir / "cartavia_270m_vi_v0_1_adapter"), "zip", str(out_dir))
    (work_dir / "r3_1_training_metrics.json").write_text(json.dumps(metrics, indent=2, ensure_ascii=False), encoding="utf-8")
    print("DONE R3.1:", "steps=", metrics["global_step"], "best_eval_loss=", metrics["best_eval_loss"], "reload_match=", metrics["reloaded_deterministic_match"])


if __name__ == "__main__":
    run_pilot(
        train_path=Path("research/cartavia-slm/datasets/clean_room/v2.0.0/train.jsonl"),
        val_path=Path("research/cartavia-slm/datasets/clean_room/v2.0.0/validation.jsonl"),
        eval_prompts_path=Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl"),
        out_dir=Path("research/cartavia-slm/training_outputs/Cartavia-270M-VI-v0.1"),
        work_dir=Path("research/cartavia-slm/training_outputs/work"),
    )
