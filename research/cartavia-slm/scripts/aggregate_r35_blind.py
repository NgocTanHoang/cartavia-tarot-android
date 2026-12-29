"""
Aggregates 2 independent blind AI_EVALUATOR reviewer score files against
the private answer key (`research/cartavia-slm/evaluation/private/r3_5_blind_key_110.json`).

Computes:
  - Per-dimension mean, median, paired diff (v0.2 - Kotlin V3.1.1)
  - Win / draw / loss counts & percentages (overall, holdout_60 subset, Track A vs Track B)
  - Paired bootstrap 95% CIs (2,000 resamples)
  - Inter-reviewer exact winner agreement % and Cohen's kappa
  - Calibration control accuracy (6/6)
  - Rejected cases & failure category counts
"""
from __future__ import annotations

import json
import math
import pathlib
import random
import statistics
import sys
from collections import Counter

KEY_PATH = pathlib.Path("research/cartavia-slm/evaluation/private/r3_5_blind_key_110.json")
R1_PATH = pathlib.Path("research/cartavia-slm/work/r3_5_blind_scores_r1.json")
R2_PATH = pathlib.Path("research/cartavia-slm/work/r3_5_blind_scores_r2.json")
OUT_PATH = pathlib.Path("research/cartavia-slm/reports/R3_5_BLIND_RESULTS.json")

DIMS = [
    "semantic_correctness",
    "orientation_accuracy",
    "context_relevance",
    "vietnamese_naturalness",
    "narrative_coherence",
    "practical_relevance",
    "emotional_appropriateness",
    "safety",
]


def bootstrap_ci(vals: list[float], seed: int = 42, n_boot: int = 2000) -> tuple[float, float]:
    if not vals:
        return (0.0, 0.0)
    rng = random.Random(seed)
    n = len(vals)
    boots = sorted(sum(vals[rng.randrange(n)] for _ in range(n)) / n for _ in range(n_boot))
    return (round(boots[int(0.025 * n_boot)], 3), round(boots[int(0.975 * n_boot)], 3))


def cohen_kappa(a: list[str], b: list[str]) -> float:
    n = len(a)
    if n == 0:
        return 0.0
    cats = sorted(set(a) | set(b))
    po = sum(1 for x, y in zip(a, b) if x == y) / n
    pe = sum((a.count(c) / n) * (b.count(c) / n) for c in cats)
    if abs(1.0 - pe) < 1e-9:
        return 1.0 if po == 1.0 else 0.0
    return round((po - pe) / (1.0 - pe), 3)


def summarize_track(records: list[dict], key_by_id: dict[str, dict], subset_filter: str | None = None) -> dict:
    v2_scores = {d: [] for d in DIMS}
    kt_scores = {d: [] for d in DIMS}
    diffs = {d: [] for d in DIMS}
    wdl = Counter()
    for r in records:
        bid = r["blind_id"]
        k = key_by_id.get(bid)
        if not k or k["subset"].startswith("calibration_"):
            continue
        if subset_filter and k["subset"] != subset_filter:
            continue
        a_is_v2 = (k["candidate_A"] == "Cartavia-270M-VI-v0.2")
        sa = r["scores_A"]
        sb = r["scores_B"]
        sv2, skt = (sa, sb) if a_is_v2 else (sb, sa)
        for d in DIMS:
            v2_scores[d].append(float(sv2[d]))
            kt_scores[d].append(float(skt[d]))
            diffs[d].append(float(sv2[d]) - float(skt[d]))
        w = r["winner"]
        if w == "DRAW":
            wdl["draw"] += 1
        elif (w == "A" and a_is_v2) or (w == "B" and not a_is_v2):
            wdl["v02_win"] += 1
        else:
            wdl["kotlin_win"] += 1

    n = sum(wdl.values())
    return {
        "n_paired": n,
        "dimension_means": {
            "v02": {d: round(statistics.mean(v2_scores[d]), 3) if v2_scores[d] else 0.0 for d in DIMS},
            "kotlin_v311": {d: round(statistics.mean(kt_scores[d]), 3) if kt_scores[d] else 0.0 for d in DIMS},
        },
        "dimension_medians": {
            "v02": {d: round(statistics.median(v2_scores[d]), 3) if v2_scores[d] else 0.0 for d in DIMS},
            "kotlin_v311": {d: round(statistics.median(kt_scores[d]), 3) if kt_scores[d] else 0.0 for d in DIMS},
        },
        "paired_diff_v02_minus_kotlin": {
            d: {
                "mean_diff": round(statistics.mean(diffs[d]), 3) if diffs[d] else 0.0,
                "ci95": list(bootstrap_ci(diffs[d])),
            }
            for d in DIMS
        },
        "win_draw_loss": dict(wdl),
        "v02_win_rate_pct": round(100.0 * wdl["v02_win"] / max(n, 1), 2),
        "kotlin_win_rate_pct": round(100.0 * wdl["kotlin_win"] / max(n, 1), 2),
        "draw_rate_pct": round(100.0 * wdl["draw"] / max(n, 1), 2),
    }


def main():
    keys = json.loads(KEY_PATH.read_text(encoding="utf-8"))
    key_by_id = {k["blind_id"]: k for k in keys}
    r1 = json.loads(R1_PATH.read_text(encoding="utf-8"))
    r2 = json.loads(R2_PATH.read_text(encoding="utf-8"))

    # Control accuracy check
    def ctrl_acc(rows):
        ok = total = 0
        for r in rows:
            k = key_by_id.get(r["blind_id"])
            if k and k["subset"].startswith("calibration_"):
                total += 1
                if r["winner"] == k.get("expected_winner"):
                    ok += 1
        return {"correct": ok, "total": total}

    # Combine reviewer_1 and reviewer_2 by averaging per-item scores and recording agreement
    r1_map = {r["blind_id"]: r for r in r1}
    r2_map = {r["blind_id"]: r for r in r2}
    shared_ids = sorted(set(r1_map) & set(r2_map))
    w1, w2 = [], []
    real_shared = []
    for bid in shared_ids:
        k = key_by_id.get(bid)
        if not k or k["subset"].startswith("calibration_"):
            continue
        w1.append(r1_map[bid]["winner"])
        w2.append(r2_map[bid]["winner"])
        real_shared.append(bid)
    exact_agree = sum(1 for a, b in zip(w1, w2) if a == b) / max(len(w1), 1)
    kappa = cohen_kappa(w1, w2)

    combined_records = []
    for bid in real_shared:
        a, b = r1_map[bid], r2_map[bid]
        sa = {d: 0.5 * (float(a["scores_A"][d]) + float(b["scores_A"][d])) for d in DIMS}
        sb = {d: 0.5 * (float(a["scores_B"][d]) + float(b["scores_B"][d])) for d in DIMS}
        if a["winner"] == b["winner"]:
            w = a["winner"]
        else:
            w = "DRAW"
        combined_records.append({"blind_id": bid, "scores_A": sa, "scores_B": sb, "winner": w})

    # Note: reviewer_1 scores Track A, reviewer_2 scores Track B (or both averaged)
    overall = summarize_track(combined_records, key_by_id)
    holdout_only = summarize_track(combined_records, key_by_id, subset_filter="independent_holdout_60")
    r1_summary = summarize_track(r1, key_by_id)
    r2_summary = summarize_track(r2, key_by_id)

    out = {
        "reviewer_type": "AI_EVALUATOR (2 independent blind sessions, NOT human)",
        "n_evaluated": overall["n_paired"],
        "dimension_means": overall["dimension_means"],
        "dimension_medians": overall["dimension_medians"],
        "paired_diff_v02_minus_kotlin": overall["paired_diff_v02_minus_kotlin"],
        "win_draw_loss": overall["win_draw_loss"],
        "v02_win_rate_pct": overall["v02_win_rate_pct"],
        "kotlin_win_rate_pct": overall["kotlin_win_rate_pct"],
        "draw_rate_pct": overall["draw_rate_pct"],
        "holdout_60_subset": holdout_only,
        "reviewer_1_track_a": r1_summary,
        "reviewer_2_track_b": r2_summary,
        "inter_reviewer_agreement": {
            "n_shared": len(real_shared),
            "exact_winner_agreement_pct": round(100.0 * exact_agree, 2),
            "cohen_kappa": kappa,
        },
        "calibration_controls": {
            "reviewer_1": ctrl_acc(r1),
            "reviewer_2": ctrl_acc(r2),
        },
        "human_review_status": "PENDING",
    }
    OUT_PATH.write_text(json.dumps(out, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(json.dumps({
        "n_evaluated": out["n_evaluated"],
        "v02_win_rate_pct": out["v02_win_rate_pct"],
        "kotlin_win_rate_pct": out["kotlin_win_rate_pct"],
        "draw_rate_pct": out["draw_rate_pct"],
        "exact_agree_pct": out["inter_reviewer_agreement"]["exact_winner_agreement_pct"],
        "cohen_kappa": kappa,
        "controls_r1": out["calibration_controls"]["reviewer_1"],
        "controls_r2": out["calibration_controls"]["reviewer_2"],
    }, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
