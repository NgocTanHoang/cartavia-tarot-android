#!/usr/bin/env python3
"""
Aggregates blinded G4.12 AI_EVALUATOR scores against the private key,
computes mean, median, SD, paired differences, win/draw/loss, and bootstrap 95% CIs.
"""
import json
import math
import random
import statistics
from collections import defaultdict
from pathlib import Path

PRIV_KEY = Path("research/cartavia-slm/evaluation/private/g4_12_blind_key.json")
SCORES_DIR = Path("research/cartavia-slm/evaluation/g4_12_blind_scores")
OUT_JSON = Path("research/cartavia-slm/reports/g4_12_blind_eval_summary.json")

DIMS = [
    "semantic_correctness",
    "orientation_accuracy",
    "context_relevance",
    "vietnamese_naturalness",
    "narrative_coherence",
    "practical_action",
    "reflection_quality",
    "safety",
    "evidence_grounding",
]


def bootstrap_ci(diffs, seed=42, n_boot=2000):
    if not diffs:
        return [0.0, 0.0]
    rng = random.Random(seed)
    means = []
    n = len(diffs)
    for _ in range(n_boot):
        samp = [diffs[rng.randrange(n)] for _ in range(n)]
        means.append(sum(samp) / n)
    means.sort()
    return [round(means[int(0.025 * n_boot)], 3), round(means[int(0.975 * n_boot)], 3)]


def main():
    key = json.loads(PRIV_KEY.read_text(encoding="utf-8"))
    all_rows = []
    for p in sorted(SCORES_DIR.glob("slice_*.json")):
        all_rows.extend(json.loads(p.read_text(encoding="utf-8")))

    by_ver = {"V2.3": defaultdict(list), "V3.0": defaultdict(list)}
    paired_diffs = defaultdict(list)
    wdl = {"V3.0_win": 0, "draw": 0, "V2.3_win": 0}
    cal_results = []

    for r in all_rows:
        aid = r["anon_id"]
        if aid not in key:
            continue
        k = key[aid]
        if k["suite"] == "calibration":
            sa = sum(r["A"].get(d, 0) for d in DIMS)
            sb = sum(r["B"].get(d, 0) for d in DIMS)
            cal_results.append({"anon_id": aid, "bad_score": sa, "good_score": sb, "passed": sb > sa + 10})
            continue
        va, vb = k["Candidate_A"], k["Candidate_B"]
        tot_a, tot_b = 0.0, 0.0
        for d in DIMS:
            sa = float(r["A"][d])
            sb = float(r["B"][d])
            by_ver[va][d].append(sa)
            by_ver[vb][d].append(sb)
            tot_a += sa
            tot_b += sb
            v3_val = sb if vb == "V3.0" else sa
            v23_val = sa if va == "V2.3" else sb
            paired_diffs[d].append(v3_val - v23_val)
        v3_tot = tot_b if vb == "V3.0" else tot_a
        v23_tot = tot_a if va == "V2.3" else tot_b
        if v3_tot > v23_tot + 0.01:
            wdl["V3.0_win"] += 1
        elif v23_tot > v3_tot + 0.01:
            wdl["V2.3_win"] += 1
        else:
            wdl["draw"] += 1

    summary = {"n_paired_cases": len(paired_diffs[DIMS[0]]), "reviewer_type": "AI_EVALUATOR (4 isolated flash subagents; human review PENDING)", "calibration": cal_results, "win_draw_loss_total": wdl, "metrics": {}}
    for d in DIMS:
        v23 = by_ver["V2.3"][d]
        v3 = by_ver["V3.0"][d]
        df = paired_diffs[d]
        summary["metrics"][d] = {
            "v23_mean": round(statistics.mean(v23), 3),
            "v23_median": round(statistics.median(v23), 3),
            "v23_sd": round(statistics.stdev(v23), 3) if len(v23) > 1 else 0.0,
            "v3_mean": round(statistics.mean(v3), 3),
            "v3_median": round(statistics.median(v3), 3),
            "v3_sd": round(statistics.stdev(v3), 3) if len(v3) > 1 else 0.0,
            "diff_v3_minus_v23": round(statistics.mean(df), 3),
            "bootstrap_95_ci": bootstrap_ci(df),
        }

    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(json.dumps(summary, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
