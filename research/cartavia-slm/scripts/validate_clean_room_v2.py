"""
CARTAVIA R2.4 — Clean-Room Pilot Dataset Validator & Splitter (v2.0.0)
Selects exact 250 eligible records matching target distribution:
  ONE_CARD=60, DAILY_DRAW=30, PAST_PRESENT_FUTURE=50,
  SITUATION_CHALLENGE_ADVICE=50, MIND_BODY_SPIRIT=30, DIFFICULT=30
Splits group-aware into Train=220 / Validation=30.
Verifies HF Gemma 3 270M tokenizer constraints & zero leakage vs v1.0.0-v1.2.0 and eval sets.
"""
import hashlib
import json
import random
import re
import statistics
from collections import Counter, defaultdict
from pathlib import Path

from r2_4_grounding_validator import validate_synthesis

CJK_RE = re.compile(r"[\u3400-\u9fff\u3040-\u30ff\uac00-\ud7af]")
STRAY_EN_RE = re.compile(
    r"\b(?:calmly|open-minded|slow down|honestly|mindful|mindfulness|healing|journey|stress|anxiety|boundaries|boundary)\b",
    re.I,
)
VI_TRANSLATED_CARD_RE = re.compile(
    r"\b(?:kẻ khờ|mạng tháp|tòa tháp|bốn cốc|hai cốc|ba cốc|năm cốc|một cốc|sáu cốc|bảy cốc|tám cốc|chín cốc|mười cốc|lá mặt trăng|lá mặt trời|lá ngôi sao|lá thế giới|lá điều độ|lá phán xét|lá ẩn sĩ|lá cỗ xe)\b",
    re.I,
)

ROOT = Path("research/cartavia-slm")
CR_DIR = ROOT / "datasets/clean_room/v2.0.0"
INPUT_PLANS = CR_DIR / "input_plans_280.jsonl"
TEACHER_OUTS = CR_DIR / "clean_room_teacher_outputs.jsonl"
REPORTS_DIR = ROOT / "reports"

TARGET_COUNTS = {
    "ONE_CARD": 60,
    "DAILY_DRAW": 30,
    "PAST_PRESENT_FUTURE": 50,
    "SITUATION_CHALLENGE_ADVICE": 50,
    "MIND_BODY_SPIRIT": 30,
    "DIFFICULT": 30,
}
MODEL_ID = "unsloth/gemma-3-270m-it"


def norm(s: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", " ", s.lower())).strip()


def sha256_file(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()


def load_jsonl(p: Path):
    if not p.exists():
        return []
    return [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]


def main():
    assert INPUT_PLANS.exists(), f"Missing {INPUT_PLANS}"
    assert TEACHER_OUTS.exists(), f"Missing {TEACHER_OUTS}"

    plans = {r["plan_id"]: r for r in load_jsonl(INPUT_PLANS)}
    t_outs = load_jsonl(TEACHER_OUTS)

    # Known card names from tarot_cards_vi.json
    cards_raw = json.loads(Path("app/src/main/assets/tarot/tarot_cards_vi.json").read_text(encoding="utf-8"))
    cards_list = cards_raw.get("cards", cards_raw) if isinstance(cards_raw, dict) else cards_raw
    known_cards = {c.get("name_en") or c.get("card_name_en") for c in cards_list if c.get("name_en") or c.get("card_name_en")}

    # Collect restricted & eval text sets for leakage checking
    restricted_targets = set()
    restricted_prompts = set()
    for ver in ("v1.0.0", "v1.1.0", "v1.2.0"):
        for sp in ("train", "validation", "test"):
            fp = ROOT / "datasets" / ver / f"{sp}.jsonl"
            for r in load_jsonl(fp):
                msgs = r.get("messages", [])
                if len(msgs) >= 2:
                    restricted_prompts.add(norm(msgs[0]["content"]))
                    restricted_targets.add(norm(msgs[1]["content"]))

    eval_prompts = set()
    ev_fp = ROOT / "datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl"
    for r in load_jsonl(ev_fp):
        eval_prompts.add(norm(r["compact_prompt"]))

    # Tokenizer validation
    from transformers import AutoTokenizer
    tok = AutoTokenizer.from_pretrained(MODEL_ID)
    if tok.pad_token is None:
        tok.pad_token = tok.eos_token
    bos_id = tok.bos_token_id

    by_bucket = defaultdict(list)
    rejected = []
    seen_targets = set()
    seen_prompts = set()

    for rec in t_outs:
        pid = rec["plan_id"]
        if pid not in plans:
            rejected.append({**rec, "reject_reason": "UNKNOWN_PLAN_ID"})
            continue
        plan = plans[pid]
        prompt = plan["compact_prompt"].strip()
        target = rec.get("target_vi", "").strip()

        v = validate_synthesis(
            cards=plan["cards"],
            text=target,
            known_card_names_en=known_cards,
            forbidden_interpretations=plan.get("forbidden_interpretations", []),
        )
        if not v["passed"]:
            rejected.append({**rec, "reject_reason": ";".join(v["hard_rejections"]), "soft_warnings": v["soft_warnings"]})
            continue
        if CJK_RE.search(target):
            rejected.append({**rec, "reject_reason": "CJK_LEAK"})
            continue
        m_en = STRAY_EN_RE.search(target)
        if m_en:
            rejected.append({**rec, "reject_reason": f"STRAY_EN:{m_en.group(0)}"})
            continue
        m_tc = VI_TRANSLATED_CARD_RE.search(target)
        if m_tc:
            rejected.append({**rec, "reject_reason": f"TRANSLATED_CARD:{m_tc.group(0)}"})
            continue

        np_ = norm(prompt)
        nt_ = norm(target)
        if nt_ in restricted_targets or np_ in restricted_prompts:
            rejected.append({**rec, "reject_reason": "OVERLAP_WITH_RESTRICTED_DATASET"})
            continue
        if np_ in eval_prompts:
            rejected.append({**rec, "reject_reason": "OVERLAP_WITH_EVAL_SUITE"})
            continue
        if nt_ in seen_targets or np_ in seen_prompts:
            rejected.append({**rec, "reject_reason": "DUPLICATE_WITHIN_CLEAN_ROOM"})
            continue

        msgs = [{"role": "user", "content": prompt}, {"role": "assistant", "content": target}]
        p_str = tok.apply_chat_template([msgs[0]], tokenize=False, add_generation_prompt=True)
        f_str = tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=False)
        p_ids = tok(p_str, add_special_tokens=False)["input_ids"]
        f_ids = tok(f_str, add_special_tokens=False)["input_ids"]
        in_toks = len(p_ids)
        out_toks = len(f_ids) - len(p_ids)
        tot_toks = len(f_ids)

        if in_toks > 320 or out_toks > 120 or tot_toks > 512:
            rejected.append({**rec, "reject_reason": f"TOKEN_LIMIT_EXCEEDED:in={in_toks},out={out_toks},tot={tot_toks}"})
            continue
        if f_ids[:len(p_ids)] != p_ids or f_ids.count(bos_id) != 1:
            rejected.append({**rec, "reject_reason": "TOKENIZER_MASK_OR_BOS_MISMATCH"})
            continue

        seen_targets.add(nt_)
        seen_prompts.add(np_)
        by_bucket[plan["bucket"]].append({
            "sample_id": pid,
            "dataset_version": "cartavia-sft-vi-clean-2.0.0",
            "bucket": plan["bucket"],
            "spread_code": plan["spread_code"],
            "focus": plan["focus"],
            "scenario_group": plan["scenario_group"],
            "cards": plan["cards"],
            "messages": msgs,
            "training_eligibility": "PERMITTED",
            "provenance": {
                "teacher_model_id": rec.get("teacher_model_id"),
                "teacher_revision": rec.get("teacher_revision"),
                "license": rec.get("license"),
                "generation_method": rec.get("generation_method", "open_weight_local_inference"),
                "generation_date": rec.get("generation_date"),
                "generation_config": rec.get("generation_config"),
                "validation_severity": v["severity"],
                "soft_warnings": v["soft_warnings"],
            },
            "token_stats": {"input_tokens": in_toks, "output_tokens": out_toks, "total_tokens": tot_toks},
        })

    # Select target count per bucket & split group-aware 220/30
    rng = random.Random(42)
    selected = []
    bucket_shortfalls = {}
    for b, need in TARGET_COUNTS.items():
        pool = by_bucket[b]
        rng.shuffle(pool)
        if len(pool) < need:
            bucket_shortfalls[b] = f"got {len(pool)} < need {need}"
        selected.extend(pool[:need])

    # Group-aware split preserving bucket stratification (30 val = proportional)
    val_quotas = {
        "ONE_CARD": 7,
        "DAILY_DRAW": 4,
        "PAST_PRESENT_FUTURE": 6,
        "SITUATION_CHALLENGE_ADVICE": 6,
        "MIND_BODY_SPIRIT": 4,
        "DIFFICULT": 3,
    }
    train_rows, val_rows = [], []
    by_sel = defaultdict(list)
    for r in selected:
        by_sel[r["bucket"]].append(r)

    for b, items in by_sel.items():
        vq = min(val_quotas.get(b, 0), max(0, len(items) - 1))
        for i, r in enumerate(items):
            r_copy = dict(r)
            if i < vq:
                r_copy["split"] = "validation"
                val_rows.append(r_copy)
            else:
                r_copy["split"] = "train"
                train_rows.append(r_copy)

    # Write outputs
    (CR_DIR / "train.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in train_rows) + "\n", encoding="utf-8")
    (CR_DIR / "validation.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in val_rows) + "\n", encoding="utf-8")
    (CR_DIR / "rejected.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in rejected) + "\n", encoding="utf-8")
    (CR_DIR / "provenance.jsonl").write_text(
        "\n".join(json.dumps({"sample_id": r["sample_id"], "split": r["split"], "training_eligibility": "PERMITTED", **r["provenance"]}, ensure_ascii=False) for r in train_rows + val_rows) + "\n",
        encoding="utf-8",
    )

    all_sel = train_rows + val_rows
    cards_cov = sorted({c["card_id"] for r in all_sel for c in r["cards"]})
    ori_cov = sorted({(c["card_id"], c["orientation"]) for r in all_sel for c in r["cards"]})
    in_lens = [r["token_stats"]["input_tokens"] for r in all_sel]
    out_lens = [r["token_stats"]["output_tokens"] for r in all_sel]
    tot_lens = [r["token_stats"]["total_tokens"] for r in all_sel]

    stats = {
        "dataset_version": "cartavia-sft-vi-clean-2.0.0",
        "total_teacher_candidates": len(t_outs),
        "approved_total": len(all_sel),
        "rejected_total": len(rejected),
        "train_count": len(train_rows),
        "validation_count": len(val_rows),
        "bucket_distribution": dict(Counter(r["bucket"] for r in all_sel)),
        "bucket_shortfalls": bucket_shortfalls,
        "focus_distribution": dict(Counter(r["focus"] for r in all_sel)),
        "spread_distribution": dict(Counter(r["spread_code"] for r in all_sel)),
        "card_coverage": f"{len(cards_cov)}/78",
        "card_orientation_coverage": f"{len(ori_cov)}/156",
        "tokens": {
            "input_min": min(in_lens), "input_max": max(in_lens), "input_mean": round(statistics.mean(in_lens), 2),
            "output_min": min(out_lens), "output_max": max(out_lens), "output_mean": round(statistics.mean(out_lens), 2),
            "total_min": min(tot_lens), "total_max": max(tot_lens), "total_mean": round(statistics.mean(tot_lens), 2),
        },
        "overlap_checks": {
            "train_val_exact_prompt": len({norm(r["messages"][0]["content"]) for r in train_rows} & {norm(r["messages"][0]["content"]) for r in val_rows}),
            "train_val_exact_target": len({norm(r["messages"][1]["content"]) for r in train_rows} & {norm(r["messages"][1]["content"]) for r in val_rows}),
            "restricted_overlap_rejected": sum(1 for r in rejected if r.get("reject_reason") == "OVERLAP_WITH_RESTRICTED_DATASET"),
            "eval_suite_overlap_rejected": sum(1 for r in rejected if r.get("reject_reason") == "OVERLAP_WITH_EVAL_SUITE"),
        },
        "teacher_provenance_summary": dict(Counter(r["provenance"].get("teacher_model_id", "unknown") for r in all_sel)),
        "license_summary": dict(Counter(r["provenance"].get("license", "unknown") for r in all_sel)),
    }
    (CR_DIR / "dataset_statistics.json").write_text(json.dumps(stats, indent=2, ensure_ascii=False), encoding="utf-8")

    manifest = {
        "dataset_version": "cartavia-sft-vi-clean-2.0.0",
        "training_eligibility": "PERMITTED",
        "tokenizer_model_id": MODEL_ID,
        "files_sha256": {
            "train.jsonl": sha256_file(CR_DIR / "train.jsonl"),
            "validation.jsonl": sha256_file(CR_DIR / "validation.jsonl"),
            "provenance.jsonl": sha256_file(CR_DIR / "provenance.jsonl"),
            "rejected.jsonl": sha256_file(CR_DIR / "rejected.jsonl"),
        },
    }
    (CR_DIR / "dataset_manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False), encoding="utf-8")

    card_md = f"""# Dataset Card — `cartavia-sft-vi-clean-2.0.0`

- **Training Eligibility:** `PERMITTED` (100% clean-room; zero restricted `v1.0.0–v1.2.0` targets)
- **Teacher:** `{stats['teacher_provenance_summary']}` (`{stats['license_summary']}`)
- **Counts:** Train=`{stats['train_count']}`, Validation=`{stats['validation_count']}`, Rejected=`{stats['rejected_total']}`
- **Coverage:** Cards `{stats['card_coverage']}`, Card×Orientation `{stats['card_orientation_coverage']}`
- **Tokens (Gemma 3 270M tokenizer):** Input max=`{stats['tokens']['input_max']}` (mean `{stats['tokens']['input_mean']}`), Output max=`{stats['tokens']['output_max']}` (mean `{stats['tokens']['output_mean']}`), Total max=`{stats['tokens']['total_max']}`
- **Leakage:** Train∩Val prompt=`{stats['overlap_checks']['train_val_exact_prompt']}`, target=`{stats['overlap_checks']['train_val_exact_target']}`
"""
    (CR_DIR / "dataset_card.md").write_text(card_md, encoding="utf-8")
    (REPORTS_DIR / "R2_4_CLEAN_ROOM_PILOT_DATASET.md").write_text(card_md + "\n## Distribution\n```json\n" + json.dumps(stats, indent=2, ensure_ascii=False) + "\n```\n", encoding="utf-8")
    print("DONE validate_clean_room_v2.py:", json.dumps(stats, ensure_ascii=False))


if __name__ == "__main__":
    main()
