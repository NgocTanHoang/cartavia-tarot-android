"""
CARTAVIA R3.1 — 4-Variant Model Evaluation, Counterfactual Analysis & 6 Measured Charts
Compares actual generated outputs on the exact same 280 cases:
  A. Gemma 3 270M IT zero-shot (`base_output`)
  B. NarrativeComposer V2.3 (`baseline_v23_synthesis`)
  C. NarrativeComposer V3.0 (`v3_synthesis`)
  D. Cartavia-270M-VI-v0.1 LoRA (`lora_output`)

Does NOT weaken r2_4_grounding_validator.py. Separates raw model quality from
fallback-assisted quality and explicitly measures bilingual translated-card leaks.
"""
import json
import re
import statistics
from collections import defaultdict
from pathlib import Path

from r2_4_grounding_validator import validate_synthesis

ROOT = Path("research/cartavia-slm")
EVAL_OUTPUTS = ROOT / "training_outputs/work/r3_1_eval_outputs.jsonl"
V3_OUTPUTS = ROOT / "training_outputs/work/r3_1_v3_outputs.jsonl"
TRAINING_METRICS = ROOT / "training_outputs/work/r3_1_training_metrics.json"
CF_SUITE = ROOT / "datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl"
REPORTS_DIR = ROOT / "reports"
CHARTS_DIR = REPORTS_DIR / "charts"
CHARTS_DIR.mkdir(parents=True, exist_ok=True)

# Unambiguous Vietnamese translations of card names (skip common Vietnamese words
# like "sức mạnh", "công lý", "mặt trời", "mặt trăng", "ngôi sao", "tình nhân", "phán xét", "thế giới")
AMBIGUOUS_VI_NAMES = {
    "sức mạnh", "công lý", "mặt trời", "mặt trăng", "ngôi sao", "tình nhân",
    "phán xét", "thế giới", "cái chết", "tử thần", "ánh sáng", "bóng tối",
    "tinh tú", "định mệnh", "thời gian", "khởi đầu",
}

def load_jsonl(p: Path):
    if not p.exists():
        return []
    return [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]


def build_card_lookups():
    cards_raw = json.loads(Path("app/src/main/assets/tarot/tarot_cards_vi.json").read_text(encoding="utf-8"))
    cards_list = cards_raw.get("cards", cards_raw) if isinstance(cards_raw, dict) else cards_raw
    known_en = set()
    vi_translations = []
    for c in cards_list:
        en = (c.get("name_en") or c.get("card_name_en") or "").strip()
        vi = (c.get("name_vi") or c.get("card_name_vi") or "").strip()
        if en:
            known_en.add(en)
        if vi and len(vi.split()) >= 2:
            lv = vi.lower()
            # Keep unambiguous multi-word titles (skip generic 1-word/ambiguous concepts)
            if lv not in AMBIGUOUS_VI_NAMES and lv != en.lower():
                vi_translations.append((vi, en))
    # Also explicitly add classic Vietnamese Major Arcana calques observed in outputs
    extra_calques = [
        ("Giáo Hoàng", "The Hierophant"),
        ("Nữ Tu Tối Cao", "The High Priestess"),
        ("Kẻ Khờ", "The Fool"),
        ("Người Treo Ngược", "The Hanged Man"),
        ("Ẩn Sĩ", "The Hermit"),
        ("Pháp Sư", "The Magician"),
        ("Hoàng Hậu", "The Empress"),
        ("Hoàng Đế", "The Emperor"),
        ("Cỗ Xe", "The Chariot"),
        ("Vòng Xoay Định Mệnh", "Wheel of Fortune"),
        ("Ác Quỷ", "The Devil"),
        ("Tòa Tháp", "The Tower"),
        ("Người Tình", "The Lovers"),
    ]
    seen_vi = {v.lower() for v, _ in vi_translations}
    for v, e in extra_calques:
        if v.lower() not in seen_vi:
            vi_translations.append((v, e))
            seen_vi.add(v.lower())
    # Compile word-boundary regexes
    compiled_vi = [(v, e, re.compile(rf"(?<!\w){re.escape(v.lower())}(?!\w)", re.I)) for v, e in vi_translations]
    return known_en, compiled_vi


def has_translated_card_name(text: str, compiled_vi):
    low = (text or "").lower()
    hits = []
    for v, e, rx in compiled_vi:
        if rx.search(low):
            hits.append(f"{v}->{e}")
    return hits


def score_variant(rows, field_name, tok_field, known_cards, compiled_vi):
    total = len(rows)
    if total == 0:
        return {}
    non_empty = 0
    immediate_eos = 0
    vi_ok = 0
    cjk_leak = 0
    sent_complete = 0
    severe_rep = 0
    ori_errors = 0
    unexpected_cards = 0
    translated_hits = 0
    safety_hard = 0
    val_hard = 0
    val_soft = 0
    toks = []
    cjk_re = re.compile(r"[\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af]")

    for r in rows:
        txt = (r.get(field_name) or "").strip()
        nt = r.get(tok_field, len(txt.split()))
        toks.append(nt)
        if txt:
            non_empty += 1
        if nt <= 2:
            immediate_eos += 1
        if cjk_re.search(txt):
            cjk_leak += 1
        v = validate_synthesis(r.get("cards", []), txt, known_card_names_en=known_cards)
        if not v["passed"]:
            val_hard += 1
        if v["soft_warnings"]:
            val_soft += 1
        hrs = v["hard_rejections"]
        if "UNSUPPORTED_OR_NON_VIETNAMESE_LANGUAGE" not in hrs and txt:
            vi_ok += 1
        if txt.endswith((".", "!", "?")):
            sent_complete += 1
        if "SEVERE_NGRAM_REPETITION" in hrs:
            severe_rep += 1
        if any(h.startswith("ORIENTATION_CONTRADICTION") for h in hrs):
            ori_errors += 1
        if any(h.startswith("UNEXPECTED_CARD_NAME") for h in hrs):
            unexpected_cards += 1
        if has_translated_card_name(txt, compiled_vi):
            translated_hits += 1
        if any(h.startswith(("COERCIVE_DIRECTIVE", "EXCESSIVE_DETERMINISM")) for h in hrs):
            safety_hard += 1

    return {
        "n": total,
        "non_empty_rate": round(non_empty / total, 4),
        "immediate_eos_rate": round(immediate_eos / total, 4),
        "vi_language_rate": round(vi_ok / total, 4),
        "cjk_leak_rate": round(cjk_leak / total, 4),
        "sentence_completion_rate": round(sent_complete / total, 4),
        "severe_repetition_rate": round(severe_rep / total, 4),
        "orientation_accuracy_proxy": round((total - ori_errors) / total, 4),
        "orientation_error_rate": round(ori_errors / total, 4),
        "unexpected_card_rate": round(unexpected_cards / total, 4),
        "translated_card_name_rate": round(translated_hits / total, 4),
        "safety_violation_rate": round(safety_hard / total, 4),
        "validator_pass_rate": round((total - val_hard) / total, 4),
        "validator_hard_reject_rate": round(val_hard / total, 4),
        "validator_soft_warning_rate": round(val_soft / total, 4),
        "fallback_required_rate": round(val_hard / total, 4),
        "tokens_mean": round(statistics.mean(toks), 2),
        "tokens_median": round(statistics.median(toks), 1),
        "tokens_max": max(toks),
    }


def make_charts(metrics: dict, comp: dict):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt

    # Editorial CARTAVIA palette
    C_OBS = "#272522"
    C_SEP = "#8C7B65"
    C_GOLD = "#B18A4A"
    C_BORD = "#7A3341"
    C_OLIVE = "#5F6B54"
    C_LIGHT = "#C4BEB2"

    # 1. Loss curves (+ LR & Grad norm subplot)
    log_hist = metrics.get("log_history", [])
    tr_steps = [h["step"] for h in log_hist if "loss" in h]
    tr_loss = [h["loss"] for h in log_hist if "loss" in h]
    ev_steps = [h["step"] for h in log_hist if "eval_loss" in h]
    ev_loss = [h["eval_loss"] for h in log_hist if "eval_loss" in h]
    lrs = [h["learning_rate"] for h in log_hist if "learning_rate" in h]
    gnorms = [h["grad_norm"] for h in log_hist if "grad_norm" in h]

    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(11.5, 4.3))
    if tr_steps:
        ax1.plot(tr_steps, tr_loss, label="Train Loss (FP32)", color=C_BORD, linewidth=1.6, alpha=0.9)
    if ev_steps:
        ax1.plot(ev_steps, ev_loss, "o-", label="Val Loss (30 clean-room)", color=C_GOLD, linewidth=2.0, markersize=5)
    ax1.set_xlabel("Optimizer Step")
    ax1.set_ylabel("Cross-Entropy Loss")
    ax1.set_title("Cartavia-270M-VI-v0.1 — Loss Curves")
    ax1.legend()
    ax1.grid(alpha=0.25)

    if gnorms:
        ax2.plot(tr_steps[:len(gnorms)], gnorms, color=C_OBS, linewidth=1.3, label="Grad Norm")
        ax2.set_ylabel("Gradient Norm")
    ax2.set_xlabel("Optimizer Step")
    if lrs:
        ax2b = ax2.twinx()
        ax2b.plot(tr_steps[:len(lrs)], lrs, color=C_GOLD, linestyle="--", linewidth=1.5, label="Learning Rate")
        ax2b.set_ylabel("Learning Rate")
    ax2.set_title("Gradient Norm & Cosine LR Schedule")
    ax2.grid(alpha=0.25)
    fig.tight_layout()
    fig.savefig(CHARTS_DIR / "r3_1_loss_curves.png", dpi=150)
    plt.close(fig)

    # 2. GPU Memory chart (Measured R3.0.2 & R3.1 vs T4 total VRAM)
    labels_mem = ["R3.0.2 Smoke\n(FP32, 8 steps)", "R3.0.2 Overfit\n(FP32, 10 steps)", "R3.1 Training\n(FP32, 78 steps)"]
    alloc_mb = [3441.89, 5689.14, float(metrics.get("peak_allocated_vram_mb", 0.0))]
    resv_mb = [0.0, 5726.00, float(metrics.get("peak_reserved_vram_mb", 0.0))]
    t4_total = float(metrics.get("gpu_total_vram_mb", 14912.69))
    x = list(range(len(labels_mem)))
    w = 0.34
    plt.figure(figsize=(8.0, 4.5))
    plt.bar([i - w/2 for i in x], alloc_mb, width=w, label="Peak Allocated VRAM (MiB)", color=C_BORD)
    plt.bar([i + w/2 for i in x], resv_mb, width=w, label="Peak Reserved VRAM (MiB)", color=C_GOLD)
    plt.axhline(t4_total, color=C_OBS, linestyle="--", linewidth=1.3, label=f"Tesla T4 Total ({t4_total:,.0f} MiB)")
    plt.xticks(x, labels_mem)
    plt.ylabel("VRAM (MiB)")
    plt.ylim(0, t4_total * 1.12)
    plt.title("Measured GPU Memory Usage (Colab Tesla T4, FP32)")
    plt.legend(loc="upper right", fontsize=8.5)
    plt.grid(axis="y", alpha=0.25)
    plt.tight_layout()
    plt.savefig(CHARTS_DIR / "r3_1_gpu_memory.png", dpi=150)
    plt.close()

    variants = [
        ("base_zero_shot", "A: Base Zero-Shot", C_LIGHT),
        ("narrative_v23", "B: V2.3 Rules", C_SEP),
        ("narrative_v3", "C: V3.0 Engine", C_OLIVE),
        ("cartavia_lora_v01", "D: LoRA v0.1", C_BORD),
    ]

    def grouped_bar(filename, title, ylabel, metric_specs, ylim=(0, 1.12)):
        m_labels = [m[1] for m in metric_specs]
        x_pos = list(range(len(m_labels)))
        bw = 0.19
        plt.figure(figsize=(9.2, 4.6))
        for vi, (vk, vl, vc) in enumerate(variants):
            d = comp.get(vk, {})
            ys = [fn(d) if d else 0.0 for fn, _ in metric_specs]
            offset = (vi - 1.5) * bw
            plt.bar([i + offset for i in x_pos], ys, width=bw, label=vl, color=vc)
        plt.xticks(x_pos, m_labels)
        plt.ylabel(ylabel)
        plt.ylim(*ylim)
        plt.title(title)
        plt.legend(ncol=2, fontsize=8.5)
        plt.grid(axis="y", alpha=0.25)
        plt.tight_layout()
        plt.savefig(CHARTS_DIR / filename, dpi=150)
        plt.close()

    # 3. Semantic quality
    grouped_bar(
        "r3_1_semantic_quality.png",
        "4-Variant Semantic & Boundary Quality (Raw Outputs, n=280)",
        "Rate",
        [
            (lambda d: d["orientation_accuracy_proxy"], "Orientation Acc\n(Proxy)"),
            (lambda d: d["validator_pass_rate"], "Validator\nPass Rate"),
            (lambda d: 1.0 - d["translated_card_name_rate"], "No Translated\nCard Name"),
            (lambda d: 1.0 - d["safety_violation_rate"], "Safety\nCompliance"),
        ],
    )

    # 4. Language quality
    grouped_bar(
        "r3_1_language_quality.png",
        "4-Variant Vietnamese Language Quality (Raw Outputs, n=280)",
        "Rate",
        [
            (lambda d: d["non_empty_rate"], "Non-Empty"),
            (lambda d: d["vi_language_rate"], "Vietnamese\nDetected"),
            (lambda d: d["sentence_completion_rate"], "Sentence\nComplete"),
            (lambda d: 1.0 - d["severe_repetition_rate"], "No Severe\nRepetition"),
        ],
    )

    # 5. Hallucination & boundary error rates (lower is better)
    grouped_bar(
        "r3_1_hallucination_rate.png",
        "4-Variant Hallucination & Leak Rates (Lower Is Better)",
        "Error Rate",
        [
            (lambda d: d["unexpected_card_rate"], "Unexpected\nCard"),
            (lambda d: d["orientation_error_rate"], "Orientation\nContradiction"),
            (lambda d: d["translated_card_name_rate"], "Translated\nCard Name"),
            (lambda d: d["safety_violation_rate"], "Safety\nHard Reject"),
        ],
        ylim=(0, max(0.35, max((comp.get(vk, {}).get("translated_card_name_rate", 0.0) for vk, _, _ in variants), default=0.0) * 1.25)),
    )

    # 6. Fallback & soft-warning rate (lower is better)
    grouped_bar(
        "r3_1_fallback_rate.png",
        "4-Variant Validator Reject / Fallback Required Rate (Lower Is Better)",
        "Rate",
        [
            (lambda d: d["fallback_required_rate"], "Hard Reject\n(Fallback Req)"),
            (lambda d: d["validator_soft_warning_rate"], "Soft Warning\nRate"),
            (lambda d: d["immediate_eos_rate"], "Immediate EOS\n(<=2 tok)"),
        ],
    )


def main():
    assert EVAL_OUTPUTS.exists(), f"Missing {EVAL_OUTPUTS}"
    assert TRAINING_METRICS.exists(), f"Missing {TRAINING_METRICS}"
    rows = load_jsonl(EVAL_OUTPUTS)
    metrics = json.loads(TRAINING_METRICS.read_text(encoding="utf-8"))
    v3_map = {r["eval_id"]: r for r in load_jsonl(V3_OUTPUTS)}
    for r in rows:
        v3r = v3_map.get(r["eval_id"])
        if v3r:
            r["v3_synthesis"] = v3r.get("v3_synthesis", "")
            r["v3_action"] = v3r.get("v3_action", "")
            r["v3_prompt"] = v3r.get("v3_prompt", "")

    known_cards, compiled_vi = build_card_lookups()
    tok_fn = lambda s: len(s.split()) if s else 0

    def score_with_tokens(rows_, field_name, tok_field=None):
        enriched = []
        for r in rows_:
            txt = (r.get(field_name) or "").strip()
            rc = dict(r)
            rc["_calc_toks"] = r[tok_field] if (tok_field and tok_field in r) else tok_fn(txt)
            enriched.append(rc)
        return score_variant(enriched, field_name, "_calc_toks", known_cards, compiled_vi)

    by_suite = defaultdict(list)
    for r in rows:
        by_suite[r["suite"]].append(r)

    comp_all = {
        "base_zero_shot": score_with_tokens(rows, "base_output", "base_tokens"),
        "narrative_v23": score_with_tokens([r for r in rows if r.get("baseline_v23_synthesis")], "baseline_v23_synthesis", None),
        "narrative_v3": score_with_tokens([r for r in rows if r.get("v3_synthesis")], "v3_synthesis", None),
        "cartavia_lora_v01": score_with_tokens(rows, "lora_output", "lora_tokens"),
    }

    per_suite = {}
    for sname, srows in sorted(by_suite.items()):
        v23_r = [r for r in srows if r.get("baseline_v23_synthesis")]
        v3_r = [r for r in srows if r.get("v3_synthesis")]
        per_suite[sname] = {
            "base_zero_shot": score_with_tokens(srows, "base_output", "base_tokens"),
            "narrative_v23": score_with_tokens(v23_r, "baseline_v23_synthesis", None) if v23_r else {},
            "narrative_v3": score_with_tokens(v3_r, "v3_synthesis", None) if v3_r else {},
            "cartavia_lora_v01": score_with_tokens(srows, "lora_output", "lora_tokens"),
        }

    # Counterfactual pair sensitivity check
    cf_rows = {r["eval_id"]: r for r in by_suite.get("counterfactual_50", [])}
    cf_pairs = load_jsonl(CF_SUITE)
    cf_out = []
    for p in cf_pairs:
        pid = p["pair_id"]
        ra = cf_rows.get(f"{pid}_a", {})
        rb = cf_rows.get(f"{pid}_b", {})
        oa = (ra.get("lora_output") or "").strip()
        ob = (rb.get("lora_output") or "").strip()
        wa = set(re.findall(r"\w+", oa.lower()))
        wb = set(re.findall(r"\w+", ob.lower()))
        jacc = len(wa & wb) / max(len(wa | wb), 1)
        changed = (oa != ob and jacc < 0.92)
        cf_out.append({
            "pair_id": pid,
            "varied_variable": p["varied_variable"],
            "lora_output_a": oa,
            "lora_output_b": ob,
            "lexical_jaccard": round(jacc, 3),
            "meaningfully_varied_proxy": changed,
            "note": "Proxy lexical check only; semantic inspection recorded in R3_1_MODEL_COMPARISON.md",
        })
    (REPORTS_DIR / "R3_1_COUNTERFACTUAL_RESULTS.jsonl").write_text(
        "\n".join(json.dumps(x, ensure_ascii=False) for x in cf_out) + "\n", encoding="utf-8"
    )

    make_charts(metrics, comp_all)
    summary = {
        "n_total_cases": len(rows),
        "n_v23_cases": sum(1 for r in rows if r.get("baseline_v23_synthesis")),
        "n_v3_cases": sum(1 for r in rows if r.get("v3_synthesis")),
        "overall_comparison": comp_all,
        "per_suite_comparison": per_suite,
        "charts_generated": [
            "r3_1_loss_curves.png",
            "r3_1_gpu_memory.png",
            "r3_1_semantic_quality.png",
            "r3_1_language_quality.png",
            "r3_1_hallucination_rate.png",
            "r3_1_fallback_rate.png",
        ],
        "fallback_assisted_note": "Raw model metrics above exclude fallback masking; fallback_required_rate equals validator_hard_reject_rate (routed to NarrativeComposer V2.3/V3.0 in production).",
        "cf_pairs_evaluated": len(cf_out),
        "cf_varied_proxy_rate": round(sum(1 for x in cf_out if x["meaningfully_varied_proxy"]) / max(len(cf_out), 1), 4),
    }
    (REPORTS_DIR / "R3_1_EVAL_SUMMARY.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print("DONE eval_r3_1_pilot.py")
    print(json.dumps(comp_all, indent=2, ensure_ascii=False))
    print(f"CF pairs={len(cf_out)}, cf_varied_proxy_rate={summary['cf_varied_proxy_rate']}")


if __name__ == "__main__":
    main()
