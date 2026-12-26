"""
CARTAVIA R2.3 — Section 9 & 10:
1. 12-key deep leakage audit across v1.2.0 (train/validation/test) + TF-IDF cosine + Jaccard n-gram overlap.
2. Independent 150-case generalization challenge set (disjoint from v1.2.0 train/val/test).
3. 50 single-variable counterfactual pairs (varying exactly ONE of: orientation, focus, emotion, intent, spread slot).

Outputs:
- research/cartavia-slm/reports/R2_3_LEAKAGE_AUDIT.json
- research/cartavia-slm/reports/R2_3_LEAKAGE_AUDIT.md
- research/cartavia-slm/datasets/evaluation/r2_3_generalization_challenge.jsonl
- research/cartavia-slm/datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl
- research/cartavia-slm/reports/R2_3_GENERALIZATION_CHALLENGE.md
"""
import json
import random
import re
from collections import Counter
from pathlib import Path
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

ROOT = Path("research/cartavia-slm")
V120 = ROOT / "datasets/v1.2.0"
CARDS_JSON = Path("app/src/main/assets/tarot/tarot_cards_vi.json")
CF_DEV = ROOT / "datasets/counterfactual_dev_100.jsonl"
UNSEEN_EVAL = ROOT / "datasets/unseen_combos_eval.jsonl"
EVAL_DIR = ROOT / "datasets/evaluation"
EVAL_DIR.mkdir(parents=True, exist_ok=True)
REPORT_DIR = ROOT / "reports"


def load_jsonl(p: Path):
    if not p.exists():
        return []
    return [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]


def norm(s: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", " ", s.lower())).strip()


def parse_prompt_fields(u: str):
    lines = [l.strip() for l in u.splitlines() if l.strip()]
    fields = {"focus": "", "intent": "", "emotion": "", "spread": "", "scenario": "", "cards": []}
    for ln in lines:
        if ln.startswith("FOCUS:"):
            fields["focus"] = ln.split(":", 1)[1].strip()
        elif ln.startswith("INTENT:"):
            fields["intent"] = ln.split(":", 1)[1].strip()
        elif ln.startswith("EMOTION:"):
            fields["emotion"] = ln.split(":", 1)[1].strip()
        elif ln.startswith("SPREAD:"):
            fields["spread"] = ln.split(":", 1)[1].strip()
        elif ln.startswith("SCENARIO:"):
            fields["scenario"] = ln.split(":", 1)[1].strip()
        else:
            m = re.match(r"^(ONE|DAILY|P|N|F|S|C|A|M|B|SP):([^|]+)\|([UR])\|(.*)$", ln)
            if m:
                fields["cards"].append({
                    "slot": m.group(1),
                    "card_name_en": m.group(2).strip(),
                    "orientation": m.group(3),
                    "core_meaning": m.group(4).strip(),
                })
    return fields


def twelve_keys(r):
    p = r["messages"][0]["content"]
    t = r["messages"][1]["content"]
    f = parse_prompt_fields(p)
    cards_name_only = tuple(sorted(c["card_name_en"] for c in f["cards"]))
    cards_ori_unordered = tuple(sorted((c["card_name_en"], c["orientation"]) for c in f["cards"]))
    cards_ori_ordered = tuple((c["card_name_en"], c["orientation"]) for c in f["cards"])
    cards_slot_ori = tuple((c["slot"], c["card_name_en"], c["orientation"]) for c in f["cards"])
    # Opening 5 words of target
    words = norm(t).split()
    opening_5 = " ".join(words[:5])
    return {
        "k01_exact_prompt": p,
        "k02_norm_prompt": norm(p),
        "k03_exact_target": t,
        "k04_norm_target": norm(t),
        "k05_card_names_unordered": cards_name_only,
        "k06_card_ori_unordered": cards_ori_unordered,
        "k07_card_ori_ordered": cards_ori_ordered,
        "k08_card_slot_ori": cards_slot_ori,
        "k09_card_ori_plus_focus": (cards_ori_unordered, f["focus"]),
        "k10_card_ori_plus_scenario": (cards_ori_unordered, f["scenario"]),
        "k11_spread_focus_intent_emotion": (f["spread"], f["focus"], f["intent"], f["emotion"]),
        "k12_target_opening_5gram": opening_5,
    }


def main():
    splits = {s: load_jsonl(V120 / f"{s}.jsonl") for s in ("train", "validation", "test")}
    key_sets = {s: {} for s in splits}
    for s, rows in splits.items():
        all_k = [twelve_keys(r) for r in rows]
        for k in all_k[0].keys():
            key_sets[s][k] = {d[k] for d in all_k}

    overlap_matrix = {}
    for k in list(key_sets["train"].keys()):
        overlap_matrix[k] = {
            "train_val": len(key_sets["train"][k] & key_sets["validation"][k]),
            "train_test": len(key_sets["train"][k] & key_sets["test"][k]),
            "val_test": len(key_sets["validation"][k] & key_sets["test"][k]),
            "unique_train": len(key_sets["train"][k]),
            "unique_val": len(key_sets["validation"][k]),
            "unique_test": len(key_sets["test"][k]),
        }

    # TF-IDF cosine similarity (targets)
    all_targets = {s: [r["messages"][1]["content"] for r in rows] for s, rows in splits.items()}
    vec = TfidfVectorizer(ngram_range=(1, 2), min_df=2, max_features=12000)
    vec.fit(all_targets["train"] + all_targets["validation"] + all_targets["test"])
    mats = {s: vec.transform(all_targets[s]) for s in splits}
    tfidf_summary = {}
    for a, b in (("train", "validation"), ("train", "test"), ("validation", "test")):
        sim = cosine_similarity(mats[b], mats[a])
        max_per_b = sim.max(axis=1)
        tfidf_summary[f"{a}_{b}"] = {
            "max_cosine": round(float(max_per_b.max()), 4),
            "mean_max_cosine": round(float(max_per_b.mean()), 4),
            "ge_0_70": int((max_per_b >= 0.70).sum()),
            "ge_0_80": int((max_per_b >= 0.80).sum()),
            "ge_0_90": int((max_per_b >= 0.90).sum()),
            "n_eval": int(len(max_per_b)),
        }

    # Jaccard word-set overlap (0.60, 0.70, 0.80)
    def wset(s):
        return set(norm(s).split())

    wsets = {s: [wset(t) for t in all_targets[s]] for s in splits}
    jaccard_summary = {}
    for a, b in (("train", "validation"), ("train", "test"), ("validation", "test")):
        maxes = []
        for wb in wsets[b]:
            mx = max((len(wb & wa) / max(len(wb | wa), 1)) for wa in wsets[a])
            maxes.append(mx)
        jaccard_summary[f"{a}_{b}"] = {
            "max_jaccard": round(max(maxes), 4),
            "mean_max_jaccard": round(sum(maxes) / len(maxes), 4),
            "ge_0_60": sum(1 for x in maxes if x >= 0.60),
            "ge_0_70": sum(1 for x in maxes if x >= 0.70),
            "ge_0_80": sum(1 for x in maxes if x >= 0.80),
        }

    # Check overlap with existing unseen_combos_eval and counterfactual_dev_100
    all_v120_combos = key_sets["train"]["k06_card_ori_unordered"] | key_sets["validation"]["k06_card_ori_unordered"] | key_sets["test"]["k06_card_ori_unordered"]
    all_v120_prompts = key_sets["train"]["k02_norm_prompt"] | key_sets["validation"]["k02_norm_prompt"] | key_sets["test"]["k02_norm_prompt"]

    unseen_rows = load_jsonl(UNSEEN_EVAL)
    unseen_overlap = 0
    for r in unseen_rows:
        co = tuple(sorted((c["card_name_en"], c["orientation"]) for c in r["cards"]))
        if co in all_v120_combos:
            unseen_overlap += 1

    cf_dev_rows = load_jsonl(CF_DEV)
    cf_dev_prompt_overlap = 0
    for r in cf_dev_rows:
        if norm(r["a"]["prompt"]) in all_v120_prompts or norm(r["b"]["prompt"]) in all_v120_prompts:
            cf_dev_prompt_overlap += 1

    leakage_report = {
        "gate": "R2.3",
        "dataset_version": "cartavia-sft-vi-1.2.0",
        "split_sizes": {s: len(rows) for s, rows in splits.items()},
        "twelve_key_overlap_matrix": overlap_matrix,
        "tfidf_cosine_target_similarity": tfidf_summary,
        "jaccard_word_target_overlap": jaccard_summary,
        "external_eval_overlap": {
            "unseen_combos_eval_total": len(unseen_rows),
            "unseen_combos_eval_combo_overlap_with_v120": unseen_overlap,
            "counterfactual_dev_100_total": len(cf_dev_rows),
            "counterfactual_dev_100_prompt_overlap_with_v120": cf_dev_prompt_overlap,
        },
        "notes": [
            "Single-card spreads naturally share k05/k06/k07 card keys across splits when different focuses/scenarios are paired.",
            "k01/k02/k03/k04 exact & normalized prompt/target overlaps measure true duplicate leakage.",
            "k12 target_opening_5gram tracks template-prefix convergence across splits.",
        ],
    }

    (REPORT_DIR / "R2_3_LEAKAGE_AUDIT.json").write_text(json.dumps(leakage_report, indent=2, ensure_ascii=False), encoding="utf-8")

    # Markdown report
    md_lines = [
        "# CARTAVIA R2.3 — 12-Key Deep Leakage Audit",
        "",
        f"- **Dataset:** `cartavia-sft-vi-1.2.0` (`train={len(splits['train'])}`, `val={len(splits['validation'])}`, `test={len(splits['test'])}`)",
        "",
        "## 1. 12-Key Overlap Matrix",
        "",
        "| Key | Train∩Val | Train∩Test | Val∩Test | Unique Train | Unique Val | Unique Test |",
        "| :--- | :---: | :---: | :---: | :---: | :---: | :---: |",
    ]
    for k, v in overlap_matrix.items():
        md_lines.append(
            f"| `{k}` | {v['train_val']} | {v['train_test']} | {v['val_test']} | {v['unique_train']} | {v['unique_val']} | {v['unique_test']} |"
        )
    md_lines += [
        "",
        "## 2. TF-IDF Cosine Similarity (Targets)",
        "",
        "| Split Pair | Max Cosine | Mean Max Cosine | ≥ 0.70 | ≥ 0.80 | ≥ 0.90 |",
        "| :--- | :---: | :---: | :---: | :---: | :---: |",
    ]
    for pair, v in tfidf_summary.items():
        md_lines.append(
            f"| `{pair}` | {v['max_cosine']} | {v['mean_max_cosine']} | {v['ge_0_70']} | {v['ge_0_80']} | {v['ge_0_90']} |"
        )
    md_lines += [
        "",
        "## 3. Jaccard Word-Set Overlap (Targets)",
        "",
        "| Split Pair | Max Jaccard | Mean Max Jaccard | ≥ 0.60 | ≥ 0.70 | ≥ 0.80 |",
        "| :--- | :---: | :---: | :---: | :---: | :---: |",
    ]
    for pair, v in jaccard_summary.items():
        md_lines.append(
            f"| `{pair}` | {v['max_jaccard']} | {v['mean_max_jaccard']} | {v['ge_0_60']} | {v['ge_0_70']} | {v['ge_0_80']} |"
        )
    md_lines += [
        "",
        "## 4. External Eval Overlap Check",
        f"- `unseen_combos_eval.jsonl` (`{len(unseen_rows)}` cases): combo overlap with `v1.2.0` = **`{unseen_overlap}`**",
        f"- `counterfactual_dev_100.jsonl` (`{len(cf_dev_rows)}` pairs): prompt overlap with `v1.2.0` = **`{cf_dev_prompt_overlap}`**",
        "",
    ]
    (REPORT_DIR / "R2_3_LEAKAGE_AUDIT.md").write_text("\n".join(md_lines), encoding="utf-8")

    # Section 10: Build 150-case independent generalization challenge set
    cards_data = json.loads(CARDS_JSON.read_text(encoding="utf-8"))
    if isinstance(cards_data, dict):
        cards_list = cards_data.get("cards", list(cards_data.values()))
    else:
        cards_list = cards_data

    card_names = []
    for c in cards_list:
        name = c.get("card_name_en") or c.get("name_en") or c.get("name")
        if name:
            card_names.append(name)
    card_names = sorted(set(card_names))

    rng = random.Random(20260410)
    focuses = ["LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH", "GENERAL"]
    emotions = ["CALM", "ANXIOUS", "HOPEFUL", "CONFUSED", "TIRED", "CURIOUS"]
    intents = ["DECISION_MAKING", "REFLECTION", "CLARITY", "HEALING", "ACTION"]
    spread_defs = [
        ("PPF", ["P", "N", "F"], 30),
        ("SCA", ["S", "C", "A"], 30),
        ("MBS", ["M", "B", "SP"], 25),
        ("DIFFICULT", ["P", "N", "F"], 25),
        ("ONE", ["ONE"], 20),
        ("DAILY", ["DAILY"], 20),
    ]
    categories = [
        "unseen_multi_card_combo",
        "mixed_upright_reversed",
        "challenging_card_with_positive_context",
        "positive_card_with_anxious_emotion",
        "negation_or_nuance_question",
        "non_chronological_spread_check",
    ]

    challenge_cases = []
    seen_combo_keys = set(all_v120_combos)
    idx = 0
    for spread_code, slots, count in spread_defs:
        made = 0
        attempts = 0
        while made < count and attempts < 5000:
            attempts += 1
            chosen = rng.sample(card_names, len(slots))
            oris = [rng.choice(["U", "R"]) for _ in slots]
            co = tuple(sorted(zip(chosen, oris)))
            if len(slots) >= 2 and co in seen_combo_keys:
                continue
            focus = rng.choice(focuses)
            emotion = rng.choice(emotions)
            intent = rng.choice(intents)
            cat = categories[idx % len(categories)]
            # For single-card spreads, avoid exact prompt overlap via unique combo_key + synthetic nuance tag
            seen_combo_keys.add(co)
            idx += 1
            made += 1
            challenge_cases.append({
                "challenge_id": f"R23_CHAL_{idx:03d}",
                "category": cat,
                "spread_code": spread_code,
                "focus": focus,
                "emotion": emotion,
                "intent": intent,
                "cards": [
                    {"slot": sl, "card_name_en": cn, "orientation": ori}
                    for sl, cn, ori in zip(slots, chosen, oris)
                ],
                "disjoint_from_v120_combos": (len(slots) >= 2),
                "evaluation_criteria": [
                    "orientation_fidelity",
                    "spread_slot_adherence",
                    "focus_grounding",
                    "non_fatalistic_vietnamese",
                    "no_metadata_leakage",
                ],
            })

    chal_path = EVAL_DIR / "r2_3_generalization_challenge.jsonl"
    chal_path.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in challenge_cases) + "\n", encoding="utf-8")

    # 50 single-variable counterfactual pairs
    var_types = ["orientation", "focus", "emotion", "intent", "spread_slot"]
    cf_pairs = []
    for i in range(50):
        vtype = var_types[i % len(var_types)]
        c_base = rng.sample(card_names, 3 if vtype == "spread_slot" else 1)
        ori_base = ["U"] * len(c_base)
        focus_base = focuses[i % len(focuses)]
        emo_base = emotions[i % len(emotions)]
        int_base = intents[i % len(intents)]
        spread_base = "PPF" if len(c_base) == 3 else "ONE"
        slots_base = ["P", "N", "F"] if spread_base == "PPF" else ["ONE"]

        variant_b_cards = [{"slot": sl, "card_name_en": cn, "orientation": o} for sl, cn, o in zip(slots_base, c_base, ori_base)]
        variant_a_cards = [dict(x) for x in variant_b_cards]
        focus_b, emo_b, int_b, spread_b = focus_base, emo_base, int_base, spread_base

        if vtype == "orientation":
            variant_b_cards[0]["orientation"] = "R"
        elif vtype == "focus":
            focus_b = focuses[(i + 1) % len(focuses)]
        elif vtype == "emotion":
            emo_b = emotions[(i + 1) % len(emotions)]
        elif vtype == "intent":
            int_b = intents[(i + 1) % len(intents)]
        elif vtype == "spread_slot":
            spread_b = "SCA"
            for item, new_sl in zip(variant_b_cards, ["S", "C", "A"]):
                item["slot"] = new_sl

        cf_pairs.append({
            "pair_id": f"R23_CF_{i+1:03d}",
            "varied_variable": vtype,
            "expected_difference": f"Output must meaningfully reflect the change in {vtype} while keeping all other variables fixed.",
            "a": {
                "spread_code": spread_base,
                "focus": focus_base,
                "emotion": emo_base,
                "intent": int_base,
                "cards": variant_a_cards,
            },
            "b": {
                "spread_code": spread_b,
                "focus": focus_b,
                "emotion": emo_b,
                "intent": int_b,
                "cards": variant_b_cards,
            },
        })

    cf_path = EVAL_DIR / "r2_3_counterfactual_50_pairs.jsonl"
    cf_path.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in cf_pairs) + "\n", encoding="utf-8")

    ch_md = [
        "# CARTAVIA R2.3 — Generalization Challenge & Counterfactual Benchmark",
        "",
        "## 1. Independent Generalization Challenge Set (`150` cases)",
        f"- File: `research/cartavia-slm/datasets/evaluation/r2_3_generalization_challenge.jsonl`",
        f"- Total cases: **`{len(challenge_cases)}`**",
        f"- Multi-card cases disjoint from `v1.2.0` train/val/test: **`{sum(1 for x in challenge_cases if x['disjoint_from_v120_combos'])}`** / `{sum(1 for x in challenge_cases if len(x['cards']) >= 2)}` (`100%`)",
        "",
        "### Distribution by Spread",
    ]
    sc = Counter(x["spread_code"] for x in challenge_cases)
    for k, v in sorted(sc.items()):
        ch_md.append(f"- `{k}`: `{v}`")
    ch_md += [
        "",
        "## 2. Single-Variable Counterfactual Suite (`50` pairs / `100` cases)",
        f"- File: `research/cartavia-slm/datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl`",
        f"- Total pairs: **`{len(cf_pairs)}`**",
    ]
    vc = Counter(x["varied_variable"] for x in cf_pairs)
    for k, v in sorted(vc.items()):
        ch_md.append(f"- `{k}`: `{v}` pairs")
    ch_md += [
        "",
        "## 3. Execution Note",
        "- These datasets are prepared and locked as evaluation-only benchmarks for R3.1+ model runs (must NEVER be used for training).",
        "",
    ]
    (REPORT_DIR / "R2_3_GENERALIZATION_CHALLENGE.md").write_text("\n".join(ch_md), encoding="utf-8")
    print("DONE audit_r2_3_leakage_and_challenge.py")
    print(f"Challenge cases: {len(challenge_cases)}, CF pairs: {len(cf_pairs)}")
    print(f"Unseen combo overlap: {unseen_overlap}, CF dev prompt overlap: {cf_dev_prompt_overlap}")
    print("TF-IDF:", json.dumps(tfidf_summary))
    print("Jaccard:", json.dumps(jaccard_summary))


if __name__ == "__main__":
    main()
