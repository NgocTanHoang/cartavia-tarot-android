import json
import re
from collections import Counter
from pathlib import Path

ROOT = Path("research/cartavia-slm")
V120 = ROOT / "datasets/v1.2.0"
CF_PATH = ROOT / "datasets/counterfactual_dev_100.jsonl"
OUT_JSON = ROOT / "reports/R2_2_DATA_LEAKAGE_REPORT.json"


def load_jsonl(p: Path):
    return [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]


def norm(s: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", "", s.lower())).strip()


def parse_cards_and_scenario(u: str):
    cards = re.findall(r"^(?:ONE|DAILY|P|N|F|S|C|A|M|B|SP):([^|]+)\|([UR])\|", u, re.M)
    scen = ""
    for ln in u.splitlines():
        if ln.startswith("SCENARIO:"):
            scen = ln.split(":", 1)[1].strip()
    return cards, scen


def main():
    splits = {s: load_jsonl(V120 / f"{s}.jsonl") for s in ("train", "validation", "test")}

    ep, np_, et, nt = {}, {}, {}, {}
    combo_records = {}
    for s, rows in splits.items():
        ep[s] = {r["messages"][0]["content"] for r in rows}
        np_[s] = {norm(r["messages"][0]["content"]) for r in rows}
        et[s] = {r["messages"][1]["content"] for r in rows}
        nt[s] = {norm(r["messages"][1]["content"]) for r in rows}
        combo_records[s] = []
        for r in rows:
            cards, scen = parse_cards_and_scenario(r["messages"][0]["content"])
            if len(cards) >= 2:
                combo_records[s].append((cards, scen, r["sample_id"]))

    def classify_overlaps(s1, s2):
        counts = Counter()
        for c1, sc1, id1 in combo_records[s1]:
            names1 = frozenset(n for n, _ in c1)
            co1 = frozenset(c1)
            for c2, sc2, id2 in combo_records[s2]:
                names2 = frozenset(n for n, _ in c2)
                if names1 != names2:
                    continue
                co2 = frozenset(c2)
                if co1 == co2 and sc1 == sc2 and c1 == c2:
                    counts["same_cards_same_ori_same_order_same_scenario"] += 1
                elif co1 == co2 and sc1 == sc2:
                    counts["same_cards_same_ori_diff_order_same_scenario"] += 1
                elif co1 == co2 and sc1 != sc2:
                    counts["same_cards_same_ori_diff_scenario"] += 1
                elif co1 != co2:
                    counts["same_cards_diff_ori"] += 1
                else:
                    counts["distinct_semantic_contexts"] += 1
        return dict(counts)

    def jac(a, b):
        return len(a & b) / max(len(a | b), 1)
    tok_sets = {s: [set(re.findall(r"\w+", r["messages"][1]["content"].lower())) for r in rows] for s, rows in splits.items()}
    near_dups = {}
    for a, b in (("train", "validation"), ("train", "test"), ("validation", "test")):
        hits = 0
        for ta in tok_sets[a]:
            if any(jac(ta, tb) >= 0.70 for tb in tok_sets[b]):
                hits += 1
        near_dups[f"{a}_{b}"] = hits

    cf_prompts = set()
    if CF_PATH.exists():
        for row in load_jsonl(CF_PATH):
            cf_prompts.add(norm(row["a"]["prompt"]))
            cf_prompts.add(norm(row["b"]["prompt"]))
    cf_overlap = {s: len(np_[s] & cf_prompts) for s in ("train", "validation", "test")}

    report = {
        "dataset_version": "cartavia-sft-vi-1.2.0",
        "exact_prompt_overlap": {
            "train_val": len(ep["train"] & ep["validation"]),
            "train_test": len(ep["train"] & ep["test"]),
            "val_test": len(ep["validation"] & ep["test"]),
        },
        "normalized_prompt_overlap": {
            "train_val": len(np_["train"] & np_["validation"]),
            "train_test": len(np_["train"] & np_["test"]),
            "val_test": len(np_["validation"] & np_["test"]),
        },
        "exact_target_overlap": {
            "train_val": len(et["train"] & et["validation"]),
            "train_test": len(et["train"] & et["test"]),
            "val_test": len(et["validation"] & et["test"]),
        },
        "normalized_target_overlap": {
            "train_val": len(nt["train"] & nt["validation"]),
            "train_test": len(nt["train"] & nt["test"]),
            "val_test": len(nt["validation"] & nt["test"]),
        },
        "near_duplicate_targets_jaccard_ge_070": near_dups,
        "multi_card_combo_classification": {
            "train_val": classify_overlaps("train", "validation"),
            "train_test": classify_overlaps("train", "test"),
            "val_test": classify_overlaps("validation", "test"),
        },
        "counterfactual_prompt_overlap": cf_overlap,
    }
    OUT_JSON.write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Wrote {OUT_JSON}:")
    print(json.dumps(report, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
