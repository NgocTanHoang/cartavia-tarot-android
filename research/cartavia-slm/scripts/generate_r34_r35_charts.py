"""
Generates the remaining 6 real-data charts for R3.4 + R3.5:
  1. r3_4_v02_loss_curve.png       (Training and validation loss across optimizer steps)
  2. r3_5_strict_pass_rates.png    (Strict validator pass rates across 4 variants)
  3. r3_5_orientation_accuracy.png (Orientation & counterfactual metrics)
  4. r3_5_hallucination_claims.png (Unsupported claims, translated names, safety, repetition)
  5. r3_5_blind_comparison.png     (Kotlin V3.1.1 vs Gemma v0.2 AI_EVALUATOR blind eval)
  6. r3_5_token_distribution.png   (Input/output token distribution for v0.2)

Uses ONLY actual measured JSON files — zero placeholder data.
"""
from __future__ import annotations

import json
import pathlib
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

CHARTS = pathlib.Path("research/cartavia-slm/reports/charts")
CHARTS.mkdir(parents=True, exist_ok=True)

# Editorial palette (Italian Renaissance × Modern Editorial)
BG = "#F4EFE6"
SURFACE = "#E6DEC8"
TEXT = "#1E1D1B"
MUTED = "#524E46"
BORDEAUX = "#6B2735"
GOLD = "#8C6628"
OLIVE = "#566348"
SLATE = "#4A5866"

plt.rcParams.update({
    "figure.facecolor": BG,
    "axes.facecolor": "#FAF6EE",
    "axes.edgecolor": "#CFC5B2",
    "axes.labelcolor": TEXT,
    "xtick.color": MUTED,
    "ytick.color": MUTED,
    "text.color": TEXT,
    "font.size": 10,
    "axes.titlesize": 12,
    "axes.titleweight": "bold",
})


def chart_loss_curve():
    state_p = pathlib.Path("research/cartavia-slm/training_outputs/Cartavia-270M-VI-v0.2/trainer_state.json")
    if not state_p.exists():
        print("Skip loss curve: trainer_state.json missing")
        return
    logs = json.loads(state_p.read_text(encoding="utf-8"))
    tr_x = [x["step"] for x in logs if "loss" in x]
    tr_y = [x["loss"] for x in logs if "loss" in x]
    ev_x = [x["step"] for x in logs if "eval_loss" in x]
    ev_y = [x["eval_loss"] for x in logs if "eval_loss" in x]

    fig, ax = plt.subplots(figsize=(8.2, 4.6))
    ax.plot(tr_x, tr_y, color=SLATE, linewidth=1.8, alpha=0.85, label="Training loss (FP32)")
    ax.plot(ev_x, ev_y, color=BORDEAUX, linewidth=2.4, marker="o", markersize=5, label="Validation loss (n=80)")
    if ev_y:
        bi = ev_y.index(min(ev_y))
        ax.annotate(f"Best: {ev_y[bi]:.4f} (step {ev_x[bi]})",
                    xy=(ev_x[bi], ev_y[bi]), xytext=(ev_x[bi], ev_y[bi] + 0.12),
                    arrowprops=dict(arrowstyle="->", color=GOLD), fontsize=9, fontweight="bold", color=BORDEAUX)
    ax.set_title("Cartavia-270M-VI-v0.2 — Training & Validation Loss (270 Steps, FP32)")
    ax.set_xlabel("Optimizer Step")
    ax.set_ylabel("Cross-Entropy Loss")
    ax.grid(True, linestyle="--", alpha=0.35)
    ax.legend(frameon=False)
    fig.tight_layout()
    fig.savefig(CHARTS / "r3_4_v02_loss_curve.png", dpi=160)
    plt.close(fig)


def chart_strict_pass(r35: dict):
    o = r35["overall"]
    labels = [
        "Gemma 3 270M\nZero-Shot\n(n=310)",
        "Cartavia v0.1\nMatched\n(n=250)",
        "Cartavia v0.2\nModel-Only\n(n=310)",
        "Cartavia v0.2\n+ Fallback\n(n=310)",
        "Kotlin V3.1.1\nBaseline\n(n=310)",
    ]
    vals = [
        o["gemma3_270m_zero_shot_p2_310"]["strict_pass_rate"],
        o["cartavia_v01_matched_250"]["strict_pass_rate"],
        o["cartavia_v02_model_only_310"]["strict_pass_rate"],
        r35["fallback_assisted_v02_310"]["strict_pass_rate"],
        o["kotlin_v311_310"]["strict_pass_rate"],
    ]
    colors = [SLATE, GOLD, BORDEAUX, OLIVE, "#3E3B35"]
    fig, ax = plt.subplots(figsize=(8.6, 4.8))
    bars = ax.bar(labels, vals, color=colors, width=0.58, edgecolor="#1E1D1B", linewidth=0.6)
    ax.axhline(95, color=BORDEAUX, linestyle="--", linewidth=1.1, alpha=0.65, label="R3.5 Target (95%)")
    for b, v in zip(bars, vals):
        ax.text(b.get_x() + b.get_width()/2, v + 1.5, f"{v:.1f}%", ha="center", va="bottom", fontweight="bold", fontsize=9.5)
    ax.set_ylim(0, 112)
    ax.set_ylabel("Strict Validator Pass Rate (%)")
    ax.set_title("R3.5 — Strict Validator Pass Rates (Model-Only vs Fallback-Assisted)")
    ax.grid(axis="y", linestyle="--", alpha=0.35)
    ax.legend(frameon=False, loc="lower right")
    fig.tight_layout()
    fig.savefig(CHARTS / "r3_5_strict_pass_rates.png", dpi=160)
    plt.close(fig)


def chart_hallucinations(r35: dict):
    o = r35["overall"]
    models = ["v0.1 (n=250)", "v0.2 (n=310)", "Kotlin V3.1.1 (n=310)"]
    keys = ["cartavia_v01_matched_250", "cartavia_v02_model_only_310", "kotlin_v311_310"]
    trans = [o[k]["translated_card_name_rate"] for k in keys]
    unsup = [o[k]["unsupported_claim_rate"] for k in keys]
    rep = [o[k]["severe_repetition_rate"] for k in keys]
    safe = [round(100.0 * o[k]["safety_violations"] / max(o[k]["n"], 1), 2) for k in keys]

    x = range(len(models))
    w = 0.2
    fig, ax = plt.subplots(figsize=(8.6, 4.8))
    ax.bar([i - 1.5*w for i in x], trans, width=w, color=BORDEAUX, label="Translated Card Name (%)")
    ax.bar([i - 0.5*w for i in x], unsup, width=w, color=GOLD, label="Unsupported Claim Proxy (%)")
    ax.bar([i + 0.5*w for i in x], rep, width=w, color=SLATE, label="Severe Repetition (%)")
    ax.bar([i + 1.5*w for i in x], safe, width=w, color=OLIVE, label="Safety Violation (%)")
    ax.set_xticks(list(x))
    ax.set_xticklabels(models)
    ax.set_ylabel("Error Rate (%) — Lower is Better")
    ax.set_title("R3.5 — Hallucination, Translated Names, Repetition & Safety Rates")
    ax.grid(axis="y", linestyle="--", alpha=0.35)
    ax.legend(frameon=False)
    fig.tight_layout()
    fig.savefig(CHARTS / "r3_5_hallucination_claims.png", dpi=160)
    plt.close(fig)


def chart_tokens(r35: dict):
    td = r35["token_distributions"]
    in_t = td.get("v02_in_tokens", [])
    out_t = td.get("v02_out_tokens", [])
    if not in_t or not out_t:
        return
    fig, axes = plt.subplots(1, 2, figsize=(9.2, 4.2))
    axes[0].hist(in_t, bins=18, color=SLATE, edgecolor="#1E1D1B", linewidth=0.5, alpha=0.88)
    axes[0].axvline(320, color=BORDEAUX, linestyle="--", linewidth=1.4, label="Budget (320)")
    axes[0].set_title("v0.2 Input Tokens (n=310)")
    axes[0].set_xlabel("Tokens")
    axes[0].set_ylabel("Count")
    axes[0].legend(frameon=False)

    axes[1].hist(out_t, bins=18, color=BORDEAUX, edgecolor="#1E1D1B", linewidth=0.5, alpha=0.88)
    axes[1].axvline(120, color=GOLD, linestyle="--", linewidth=1.4, label="Max gen (120)")
    axes[1].set_title("v0.2 Output Tokens (n=310)")
    axes[1].set_xlabel("Tokens")
    axes[1].legend(frameon=False)
    fig.suptitle("R3.5 — Token Length Distribution (Cartavia-270M-VI-v0.2)", fontweight="bold")
    fig.tight_layout()
    fig.savefig(CHARTS / "r3_5_token_distribution.png", dpi=160)
    plt.close(fig)


def chart_orientation_and_cf(r35: dict):
    cf = r35.get("counterfactual_50", {})
    labels = ["Output Changed\n(All 50 pairs)", "Orientation Pairs\nChanged", "Both Strict Pass\n(All 50 pairs)", "Unsupported Claim\n(Pair rate)"]
    vals = [
        cf.get("output_changed_rate", 0),
        cf.get("orientation_pairs_changed_rate", 0),
        cf.get("both_strict_pass_rate", 0),
        cf.get("unsupported_claim_pair_rate", 0),
    ]
    colors = [OLIVE, GOLD, BORDEAUX, SLATE]
    fig, ax = plt.subplots(figsize=(8.0, 4.5))
    bars = ax.bar(labels, vals, color=colors, width=0.55, edgecolor="#1E1D1B", linewidth=0.6)
    for b, v in zip(bars, vals):
        ax.text(b.get_x() + b.get_width()/2, v + 1.5, f"{v:.1f}%", ha="center", fontweight="bold")
    ax.set_ylim(0, 112)
    ax.set_ylabel("Percentage (%)")
    ax.set_title("R3.5 — Counterfactual 50-Pair Diagnostics (Cartavia-270M-VI-v0.2)")
    ax.grid(axis="y", linestyle="--", alpha=0.35)
    fig.tight_layout()
    fig.savefig(CHARTS / "r3_5_orientation_accuracy.png", dpi=160)
    plt.close(fig)


def chart_blind():
    bp = pathlib.Path("research/cartavia-slm/reports/R3_5_BLIND_RESULTS.json")
    if not bp.exists():
        print("Skip blind chart: R3_5_BLIND_RESULTS.json missing")
        return
    b = json.loads(bp.read_text(encoding="utf-8"))
    dims = list(b["dimension_means"]["v02"].keys())
    v2 = [b["dimension_means"]["v02"][d] for d in dims]
    kt = [b["dimension_means"]["kotlin_v311"][d] for d in dims]

    x = range(len(dims))
    w = 0.36
    fig, ax = plt.subplots(figsize=(10.2, 4.9))
    ax.bar([i - w/2 for i in x], v2, width=w, color=BORDEAUX, label="Cartavia-270M-VI-v0.2")
    ax.bar([i + w/2 for i in x], kt, width=w, color=GOLD, label="Kotlin V3.1.1")
    ax.set_xticks(list(x))
    ax.set_xticklabels([d.replace("_", "\n") for d in dims], fontsize=8.5)
    ax.set_ylim(0, 5.5)
    ax.set_ylabel("Mean Score (1–5)")
    ax.set_title(f"R3.5 — Blind Evaluation (AI_EVALUATOR, Track A, n={b['n_evaluated']})")
    ax.grid(axis="y", linestyle="--", alpha=0.35)
    ax.legend(frameon=False)
    fig.tight_layout()
    fig.savefig(CHARTS / "r3_5_blind_comparison.png", dpi=160)
    plt.close(fig)


def main():
    r35_p = pathlib.Path("research/cartavia-slm/reports/R3_5_METRICS.json")
    chart_loss_curve()
    if r35_p.exists():
        r35 = json.loads(r35_p.read_text(encoding="utf-8"))
        chart_strict_pass(r35)
        chart_hallucinations(r35)
        chart_tokens(r35)
        chart_orientation_and_cf(r35)
    chart_blind()
    print("Charts generated in", CHARTS)


if __name__ == "__main__":
    main()
