"""Generates R3.2.7 real-data charts from R3_2_7_METRICS.json (zero placeholders)."""
import json, pathlib
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

METRICS = json.loads(pathlib.Path("research/cartavia-slm/reports/R3_2_7_METRICS.json").read_text(encoding="utf-8"))
OUT_DIR = pathlib.Path("research/cartavia-slm/reports/charts")
OUT_DIR.mkdir(parents=True, exist_ok=True)

# Editorial Warm Palette
BG = "#1C1B19"
PANEL = "#272522"
TEXT = "#F4EFE6"
MUTED = "#C4BEB2"
GOLD = "#E2C88B"
BURG = "#9B4657"
OLIVE = "#7E8C69"
GRID = "#3E3B35"

plt.rcParams.update({
    "figure.facecolor": BG,
    "axes.facecolor": PANEL,
    "axes.edgecolor": GRID,
    "axes.labelcolor": TEXT,
    "xtick.color": MUTED,
    "ytick.color": MUTED,
    "text.color": TEXT,
    "grid.color": GRID,
    "grid.linewidth": 0.6,
})

# 1. Prompt variant & mini-train strict pass vs non-empty
labels = ["ZS P1\ngreedy", "ZS P2\ngreedy", "ZS P2\ntemp0.3", "ZS P3\ngreedy", "ZS P3\ntemp0.3", "v0.1\n(n=60)", "Mini P2\n(n=90)", "Mini P3\n(n=90)"]
zs = METRICS["zero_shot_ablation_60"]
mt = METRICS["mini_train_eval_90"]
v01 = METRICS["v01_matched_ablation_60"]
strict_vals = [
    zs["P1_greedy"]["strict_pass_rate"] * 100,
    zs["P2_semantic_greedy"]["strict_pass_rate"] * 100,
    zs["P2_semantic_temp03"]["strict_pass_rate"] * 100,
    zs["P3_narrative_greedy"]["strict_pass_rate"] * 100,
    zs["P3_narrative_temp03"]["strict_pass_rate"] * 100,
    v01["strict_pass_rate"] * 100,
    mt["P2_NO_CARD_NAME"]["strict_pass_rate"] * 100,
    mt["P3_NARRATIVE_PLAN"]["strict_pass_rate"] * 100,
]
nonempty_vals = [
    zs["P1_greedy"]["non_empty_rate"] * 100,
    zs["P2_semantic_greedy"]["non_empty_rate"] * 100,
    zs["P2_semantic_temp03"]["non_empty_rate"] * 100,
    zs["P3_narrative_greedy"]["non_empty_rate"] * 100,
    zs["P3_narrative_temp03"]["non_empty_rate"] * 100,
    v01["non_empty_rate"] * 100,
    mt["P2_NO_CARD_NAME"]["non_empty_rate"] * 100,
    mt["P3_NARRATIVE_PLAN"]["non_empty_rate"] * 100,
]

x = range(len(labels))
w = 0.36
fig, ax = plt.subplots(figsize=(10.5, 4.8))
ax.bar([i - w/2 for i in x], nonempty_vals, w, label="Non-empty (%)", color=OLIVE)
ax.bar([i + w/2 for i in x], strict_vals, w, label="Strict pass (%)", color=GOLD)
ax.set_xticks(list(x))
ax.set_xticklabels(labels, fontsize=9)
ax.set_ylim(0, 112)
ax.set_ylabel("Tỷ lệ (%)")
ax.set_title("R3.2.7 — So sánh Biến thể Prompt & Mini-Training (Zero-Shot vs LoRA FP32)", pad=12)
ax.grid(axis="y", alpha=0.5)
ax.legend(facecolor=PANEL, edgecolor=GRID)
for i, v in enumerate(strict_vals):
    ax.text(i + w/2, v + 1.8, f"{v:.1f}", ha="center", va="bottom", fontsize=7.5, color=GOLD)
fig.tight_layout()
fig.savefig(OUT_DIR / "r3_2_7_prompt_variant_comparison.png", dpi=150)
plt.close(fig)

# 2. Mini-train eval_loss curves (P2 vs P3)
fig, ax = plt.subplots(figsize=(8.5, 4.4))
for arm, color in [("P2_NO_CARD_NAME", GOLD), ("P3_NARRATIVE_PLAN", BURG)]:
    pts = METRICS["mini_train_training_summary"][arm]["eval_loss_curve"]
    seen = {}
    for p in pts:
        seen[p["step"]] = p["eval_loss"]
    xs = sorted(seen.keys())
    ys = [seen[s] for s in xs]
    ax.plot(xs, ys, marker="o", linewidth=2.2, color=color, label=f"{arm} (final={ys[-1]:.4f})")
ax.set_xlabel("Optimizer Step")
ax.set_ylabel("Validation Loss (FP32)")
ax.set_title("R3.2.5 — Đường cong eval_loss: P2_NO_CARD_NAME vs P3_NARRATIVE_PLAN", pad=12)
ax.grid(True, alpha=0.5)
ax.legend(facecolor=PANEL, edgecolor=GRID)
fig.tight_layout()
fig.savefig(OUT_DIR / "r3_2_7_minitrain_eval_loss.png", dpi=150)
plt.close(fig)

print("Saved R3.2.7 charts to", OUT_DIR)
