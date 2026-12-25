import hashlib
import json
import pathlib
import re
from collections import Counter, defaultdict
from tokenizers import Tokenizer

ROOT = pathlib.Path("research/cartavia-slm")
V1_DIR = ROOT / "datasets/v1.0.0"
REPORTS = ROOT / "reports"
TOKENIZER_PATH = ROOT / "models/tokenizer.json"

INTERNAL_TOKEN_RE = re.compile(r"\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b")
TEMPLATE_VAR_RE = re.compile(r"\{[a-zA-Z0-9_]+\}")
MD_RE = re.compile(r"(\*\*|__|`|^#+\s)", re.M)
UI_METAPHORS = {
    "MIST_IVORY", "DEEP_BORDEAUX", "QUIET_OLIVE", "AMBER_GOLD",
    "HALF_OPEN_DOOR", "LANTERN_IN_MIST", "HIDDEN_STREAM", "WIND_TOWER",
}
TRACKED_PHRASES = [
    "có thể bạn", "đôi khi", "điều quan trọng", "hãy thử", "thay vì",
    "lá bài này", "bạn đang", "một bước nhỏ", "trong hành trình", "có những lúc",
]


def load_jsonl(p: pathlib.Path):
    return [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]


def distinct_n(texts, n):
    all_ng = []
    for t in texts:
        ws = re.findall(r"\w+", t.lower())
        all_ng.extend(tuple(ws[i:i+n]) for i in range(max(0, len(ws) - n + 1)))
    return round(len(set(all_ng)) / len(all_ng), 4) if all_ng else 0.0


def main():
    tok = Tokenizer.from_file(str(TOKENIZER_PATH))
    manifest = json.loads((V1_DIR / "dataset_manifest.json").read_text(encoding="utf-8"))
    meta_by_id = {r["sample_id"]: r for r in manifest["records"]}

    splits = {
        "train": load_jsonl(V1_DIR / "train.jsonl"),
        "validation": load_jsonl(V1_DIR / "validation.jsonl"),
        "test": load_jsonl(V1_DIR / "test.jsonl"),
    }

    # Combine with manifest metadata for full structural + semantic screening
    records = []
    for sname, items in splits.items():
        for it in items:
            records.append((sname, it))

    p0_rev_records = 0
    p1_trunc_lines = 0
    p1_ui_emotion = 0
    p2_md = 0
    p2_internal_tok = 0
    p2_template_var = 0
    p3_bad_end = 0
    structural_ok = 0

    all_assts = []
    open3, open5, open10, close4 = Counter(), Counter(), Counter(), Counter()
    phrase_counts = Counter()
    sent_lens = []

    for sname, rec in records:
        msgs = rec.get("messages", [])
        if len(msgs) == 2 and msgs[0].get("role") == "user" and msgs[1].get("role") == "assistant":
            u = msgs[0]["content"]
            a = msgs[1]["content"].strip()
            if u and a:
                structural_ok += 1
        else:
            continue

        if "|R|" in u:
            p0_rev_records += 1
        for line in u.splitlines():
            if "|" in line and not line.endswith("."):
                p1_trunc_lines += 1
            if line.startswith("EMOTION:") and line.split(":", 1)[1].strip() in UI_METAPHORS:
                p1_ui_emotion += 1

        if MD_RE.search(a):
            p2_md += 1
        if INTERNAL_TOKEN_RE.search(a):
            p2_internal_tok += 1
        if TEMPLATE_VAR_RE.search(a):
            p2_template_var += 1
        if not a.endswith((".", "!", "?")):
            p3_bad_end += 1

        all_assts.append(a)
        ws = a.lower().split()
        if len(ws) >= 3: open3[" ".join(ws[:3])] += 1
        if len(ws) >= 5: open5[" ".join(ws[:5])] += 1
        if len(ws) >= 10: open10[" ".join(ws[:10])] += 1
        if len(ws) >= 4: close4[" ".join(ws[-4:])] += 1

        alow = a.lower()
        for ph in TRACKED_PHRASES:
            phrase_counts[ph] += alow.count(ph)
        for s in re.split(r"[.!?]+", a):
            if s.strip():
                sent_lens.append(len(s.split()))

    # Leakage analysis across v1.0.0 splits
    def norm_text(t):
        return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", "", t.lower())).strip()

    split_prompts = {s: {r["messages"][0]["content"].strip() for r in items} for s, items in splits.items()}
    split_nprompts = {s: {norm_text(r["messages"][0]["content"]) for r in items} for s, items in splits.items()}
    split_assts = {s: {r["messages"][1]["content"].strip() for r in items} for s, items in splits.items()}
    split_nassts = {s: {norm_text(r["messages"][1]["content"]) for r in items} for s, items in splits.items()}

    # Per-split card & orientation coverage from manifest
    cov_by_split = {}
    multi_combos = defaultdict(set)
    for rec in manifest["records"]:
        sp = rec["split"]
        cov_by_split.setdefault(sp, {"cards": set(), "card_orients": set()})
        for cid, ori in zip(rec["card_ids"], rec["orientations"]):
            cov_by_split[sp]["cards"].add(cid)
            cov_by_split[sp]["card_orients"].add(f"{cid}:{ori}")
        if len(rec["card_ids"]) > 1:
            multi_combos[sp].add(tuple(sorted(rec["card_ids"])))

    leakage = {
        "dataset_version": "cartavia-sft-vi-1.0.0",
        "exact_prompt_overlap": {
            "train_val": len(split_prompts["train"] & split_prompts["validation"]),
            "train_test": len(split_prompts["train"] & split_prompts["test"]),
            "val_test": len(split_prompts["validation"] & split_prompts["test"]),
        },
        "normalized_prompt_overlap": {
            "train_val": len(split_nprompts["train"] & split_nprompts["validation"]),
            "train_test": len(split_nprompts["train"] & split_nprompts["test"]),
            "val_test": len(split_nprompts["validation"] & split_nprompts["test"]),
        },
        "exact_target_overlap": {
            "train_val": len(split_assts["train"] & split_assts["validation"]),
            "train_test": len(split_assts["train"] & split_assts["test"]),
            "val_test": len(split_assts["validation"] & split_assts["test"]),
        },
        "normalized_target_overlap": {
            "train_val": len(split_nassts["train"] & split_nassts["validation"]),
            "train_test": len(split_nassts["train"] & split_nassts["test"]),
            "val_test": len(split_nassts["validation"] & split_nassts["test"]),
        },
        "multi_card_combo_overlap": {
            "train_val": len(multi_combos["train"] & multi_combos["validation"]),
            "train_test": len(multi_combos["train"] & multi_combos["test"]),
            "val_test": len(multi_combos["validation"] & multi_combos["test"]),
        },
        "coverage_by_split": {
            sp: {"unique_cards": len(v["cards"]), "unique_card_orientations": len(v["card_orients"])}
            for sp, v in cov_by_split.items()
        },
    }

    (REPORTS / "R2_1_LEAKAGE_REPORT.json").write_text(json.dumps(leakage, ensure_ascii=False, indent=2), encoding="utf-8")

    summary = {
        "structural_ok": structural_ok,
        "total_records": len(records),
        "issues_v1_0_0": {
            "P0_records_with_reversed_card_using_upright_domains": p0_rev_records,
            "P1_mid_sentence_truncated_card_lines": p1_trunc_lines,
            "P1_ui_metaphor_emotion_enum_leaks": p1_ui_emotion,
            "P2_markdown_in_assistant": p2_md,
            "P2_internal_token_in_assistant": p2_internal_tok,
            "P2_template_var_in_assistant": p2_template_var,
            "P3_missing_terminal_punct": p3_bad_end,
        },
        "language_diversity_v1_0_0": {
            "distinct_1": distinct_n(all_assts, 1),
            "distinct_2": distinct_n(all_assts, 2),
            "distinct_3": distinct_n(all_assts, 3),
            "sentence_len_words_min_max_avg": [min(sent_lens), max(sent_lens), round(sum(sent_lens)/len(sent_lens), 1)],
            "top_5_first_3_words": open3.most_common(5),
            "top_5_first_5_words": open5.most_common(5),
            "top_5_first_10_words": open10.most_common(5),
            "top_5_last_4_words": close4.most_common(5),
            "tracked_phrase_counts": dict(phrase_counts),
        },
        "leakage_v1_0_0": leakage,
    }
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
