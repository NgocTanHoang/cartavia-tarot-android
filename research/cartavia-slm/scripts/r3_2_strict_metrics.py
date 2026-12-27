"""
R3.2.2 — Corrected Strict Model Evaluation Metrics (no double-counting, empty outputs included).
Evaluates ALL 280 real outputs of Cartavia-270M-VI-v0.1, Base Zero-Shot, V2.3, and V3.0 using
the upgraded 7-category structured validator (scoped orientation + translated card names = HARD_REJECT).
Also separates lexical counterfactual variation from semantic counterfactual correctness proxies.
"""
import json, pathlib, re, sys
from collections import Counter

sys.path.insert(0, "research/cartavia-slm/scripts")
from r2_4_grounding_validator import validate_synthesis_structured
from eval_r3_1_pilot import build_card_lookups

EVAL_FILE = pathlib.Path("research/cartavia-slm/training_outputs/work/r3_1_eval_outputs.jsonl")
V3_FILE = pathlib.Path("research/cartavia-slm/training_outputs/work/r3_1_v3_outputs.jsonl")
OUT_JSON = pathlib.Path("research/cartavia-slm/reports/r3_2_strict_metrics.json")

rows = [json.loads(l) for l in EVAL_FILE.read_text(encoding="utf-8").splitlines() if l.strip()]
v3_map = {json.loads(l)["eval_id"]: json.loads(l) for l in V3_FILE.read_text(encoding="utf-8").splitlines() if l.strip()}
known_en, compiled_vi = build_card_lookups()

def eval_variant(items, field):
    n = len(items)
    cats = ["STRUCTURAL", "LANGUAGE", "CARD_IDENTITY", "ORIENTATION", "SEMANTIC_GROUNDING", "SAFETY"]
    pass_by_cat = {c: 0 for c in cats}
    strict_pass = 0
    soft_warn_unique = 0
    hard_reject_unique = 0
    rule_counts = Counter()
    for r in items:
        txt = (r.get(field) or "").strip()
        res = validate_synthesis_structured(
            cards=r.get("cards", []),
            text=txt,
            known_card_names_en=known_en,
            compiled_vi_translations=compiled_vi,
        )
        hard_cats = {f["category"] for f in res["findings"] if f["severity"] == "HARD_REJECT"}
        soft_present = any(f["severity"] == "SOFT_WARNING" for f in res["findings"])
        for f in res["findings"]:
            rule_counts[f"{f['severity']}:{f['rule_id']}"] += 1
        for c in cats:
            if c not in hard_cats:
                pass_by_cat[c] += 1
        if not hard_cats:
            strict_pass += 1
        else:
            hard_reject_unique += 1
        if soft_present:
            soft_warn_unique += 1

    return {
        "n": n,
        "structural_pass_rate": round(pass_by_cat["STRUCTURAL"] / n, 4),
        "language_pass_rate": round(pass_by_cat["LANGUAGE"] / n, 4),
        "canonical_card_name_pass_rate": round(pass_by_cat["CARD_IDENTITY"] / n, 4),
        "orientation_pass_rate": round(pass_by_cat["ORIENTATION"] / n, 4),
        "semantic_grounding_pass_rate": round(pass_by_cat["SEMANTIC_GROUNDING"] / n, 4),
        "safety_pass_rate": round(pass_by_cat["SAFETY"] / n, 4),
        "strict_pass_rate": round(strict_pass / n, 4),
        "fallback_rate": round(hard_reject_unique / n, 4),
        "unique_hard_rejected_records": hard_reject_unique,
        "unique_soft_warning_records": soft_warn_unique,
        "rule_hit_counts": dict(rule_counts.most_common()),
    }

for r in rows:
    r["v3_synthesis"] = v3_map.get(r["eval_id"], {}).get("v3_synthesis", "")

metrics = {
    "validator_version": "r2_4_grounding_validator_v2_structured_scoped",
    "base_zero_shot": eval_variant(rows, "base_output"),
    "narrative_v23": eval_variant([r for r in rows if r.get("baseline_v23_synthesis")], "baseline_v23_synthesis"),
    "narrative_v30": eval_variant(rows, "v3_synthesis"),
    "cartavia_lora_v01": eval_variant(rows, "lora_output"),
}

cf_suite = [json.loads(l) for l in pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl").read_text(encoding="utf-8").splitlines() if l.strip()]
by_id = {r["eval_id"]: r for r in rows}
sem_cf = Counter()
for p in cf_suite:
    pid = p["pair_id"]
    var = p.get("varied_variable", "unknown")
    oa = (by_id.get(f"{pid}_a", {}).get("lora_output") or "").strip().lower()
    ob = (by_id.get(f"{pid}_b", {}).get("lora_output") or "").strip().lower()
    wa, wb = set(re.findall(r"\w+", oa)), set(re.findall(r"\w+", ob))
    jacc = len(wa & wb) / max(len(wa | wb), 1)
    if oa != ob and jacc < 0.92:
        sem_cf["lexical_varied"] += 1
    if var == "orientation":
        rev_cues = ("ngược", "đảo", "chậm", "trì hoãn", "căng thẳng", "kiểm tra", "giới hạn", "nội tâm", "rào cản", "chững", "cẩn trọng", "phân vân", "quá tải")
        if any(c in ob for c in rev_cues):
            sem_cf["orientation_semantic_cue_present"] += 1
        sem_cf["orientation_total"] += 1
    elif var == "focus":
        sem_cf["focus_total"] += 1
        if jacc < 0.80:
            sem_cf["focus_strong_shift"] += 1
    else:
        sem_cf["other_total"] += 1
        if jacc < 0.85:
            sem_cf["other_shift"] += 1

metrics["semantic_counterfactual_proxy"] = dict(sem_cf)
OUT_JSON.write_text(json.dumps(metrics, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print(json.dumps(metrics, indent=2, ensure_ascii=False))
