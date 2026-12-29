"""
R3.3 — Validates downloaded Kaggle Qwen2.5-7B-Instruct outputs and freezes
cartavia-sft-vi-clean-2.1.0 (720 train / 80 validation) with full manifests,
statistics, provenance, and 120-record stratified editorial review sample.
"""
from __future__ import annotations

import hashlib
import json
import pathlib
import random
import re
import sys
from collections import Counter

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from eval_r3_1_pilot import build_card_lookups

RAW_PATH = pathlib.Path("research/cartavia-slm/work/r3_3_kaggle_raw/r3_3_merged_800.jsonl")
OUT_DIR = pathlib.Path("research/cartavia-slm/datasets/clean_room/v2.1.0")
EDITORIAL_OUT = pathlib.Path("research/cartavia-slm/work/r3_3_editorial_sample_120.jsonl")
SEALED_EVAL_PATHS = [
    pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl"),
    pathlib.Path("research/cartavia-slm/datasets/evaluation/r3_5_independent_holdout_60.jsonl"),
]

SYSTEM_MSG = "Bạn là biên tập viên tiếng Việt của CARTAVIA. Từ kế hoạch ngữ nghĩa không tên lá, hãy viết đúng 1 đoạn văn tiếng Việt tự nhiên, điềm tĩnh, không tiên tri, không nhắc tên lá bài Tarot."

NON_VI_SCRIPT_RE = re.compile(r"[\u0e00-\u0e7f\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af\u0400-\u04ff\u0600-\u06ff]")
META_LEAK_RE = re.compile(
    r"(mục tiêu:|đề xuất:|hãy tạo một đoạn|giữ các yếu tố sau|"
    r"sử dụng ngữ cảnh|thông tin từ kế hoạch|viết tiếp theo:|ngoài ra, nên nhấn mạnh|"
    r"điều chỉnh tông giọng|cột s,\s*c|mặt trái của thẻ|h/gpl:|tạo độ tương phản|"
    r"từ kế hoạch\.|kế hoạch này|ghi chú:|^\s*[:\)\.,;\-\]])",
    re.I,
)
EN_LEAK_RE = re.compile(
    r"\b(reversed|upright|calm|calmly|stress|extern|rekindle|reassess|uncertain|user|slowedown)\b",
    re.I,
)
VI_DIACRITIC_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", re.I)
FORBIDDEN = [
    "lá bài này", "lá bài", "trải bài", "chiều xuôi", "chiều ngược",
    "chắc chắn sẽ", "sắp tới sẽ", "không thể tránh khỏi", "vũ trụ đã an bài",
    "định mệnh đã", "vận hạn đã định", "bắt buộc phải", "bạn phải ",
    "rízim", "tháo gân",
]


def sha256_str(s: str) -> str:
    return hashlib.sha256(s.encode("utf-8")).hexdigest()


def norm(s: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", " ", (s or "").lower())).strip()


def main():
    input_path = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else RAW_PATH
    known_en, compiled_vi = build_card_lookups()
    en_re = re.compile(r"(?<!\w)(" + "|".join(re.escape(x) for x in sorted(known_en, key=len, reverse=True)) + r")(?!\w)", re.I)

    rows = [json.loads(l) for l in input_path.read_text(encoding="utf-8").splitlines() if l.strip()]
    print(f"Loaded {len(rows)} rows from {input_path}")

    errors = []
    formatted = []
    for r in rows:
        tgt = (r.get("target_vi") or "").strip()
        prm = (r.get("p2_prompt") or "").strip()
        if not tgt or not tgt.endswith((".", "!", "?")):
            errors.append((r["sample_id"], "INCOMPLETE_PUNCT"))
        if not tgt or (not tgt[0].isupper() and tgt[0] not in "\"“"):
            errors.append((r["sample_id"], "BAD_START"))
        if META_LEAK_RE.search(tgt):
            errors.append((r["sample_id"], "META_LEAK"))
        if not VI_DIACRITIC_RE.search(tgt):
            errors.append((r["sample_id"], "NO_VI_DIACRITICS"))
        if NON_VI_SCRIPT_RE.search(tgt):
            errors.append((r["sample_id"], "NON_VI_SCRIPT"))
        if EN_LEAK_RE.search(tgt):
            errors.append((r["sample_id"], "EN_LEAK"))
        if en_re.search(tgt) or en_re.search(prm):
            errors.append((r["sample_id"], "EN_CARD_NAME"))
        if any(rx.search(tgt.lower()) for _, _, rx in compiled_vi) or any(rx.search(prm.lower()) for _, _, rx in compiled_vi):
            errors.append((r["sample_id"], "VI_CARD_NAME"))
        tl = tgt.lower()
        for fph in FORBIDDEN:
            if fph in tl:
                errors.append((r["sample_id"], f"FORBIDDEN:{fph}"))
        if r.get("training_eligibility") != "PERMITTED":
            errors.append((r["sample_id"], "NOT_PERMITTED"))

        formatted.append({
            "sample_id": r["sample_id"],
            "dataset_version": "cartavia-sft-vi-clean-2.1.0",
            "bucket": r["bucket"],
            "split": r["split"],
            "spread_code": r["spread_code"],
            "focus": r["focus"],
            "intent": r["intent"],
            "emotion": r["emotion"],
            "question_tone": r["question_tone"],
            "scenario_id": r.get("scenario_id"),
            "scenario_group": r["scenario_group"],
            "rel_type": r.get("rel_type"),
            "pair_id": r.get("pair_id"),
            "pair_role": r.get("pair_role"),
            "extra_tags": r.get("extra_tags", []),
            "cards": r["cards"],
            "p2_prompt": prm,
            "target_vi": tgt,
            "messages": [
                {"role": "system", "content": SYSTEM_MSG},
                {"role": "user", "content": prm},
                {"role": "assistant", "content": tgt},
            ],
            "training_eligibility": r["training_eligibility"],
            "provenance": {
                "teacher_model_id": r["teacher_model_id"],
                "teacher_revision": r["teacher_revision"],
                "license": r["license"],
                "generation_method": r["generation_method"],
                "generation_date": r["generation_date"],
                "generation_config": r["generation_config"],
                "attempt_used": r.get("attempt_used", 0),
                "target_sha256": sha256_str(tgt),
            },
            "teacher_tokens": r.get("teacher_tokens", 0),
        })

    train = [x for x in formatted if x["split"] == "train"]
    val = [x for x in formatted if x["split"] == "val"]

    # Check overlaps across splits
    tp = {x["p2_prompt"] for x in train}
    vp = {x["p2_prompt"] for x in val}
    tt = {norm(x["target_vi"]) for x in train}
    vt = {norm(x["target_vi"]) for x in val}
    prompt_overlap = len(tp & vp)
    target_overlap = len(tt & vt)

    # Check counterfactual pairs stay in same split
    pair_splits = {}
    for x in formatted:
        if x["pair_id"]:
            pair_splits.setdefault(x["pair_id"], set()).add(x["split"])
    split_cf_pairs = sum(1 for v in pair_splits.values() if len(v) > 1)

    # Check 156 card-orientation coverage in train
    covered_156 = {(c["card_id"], c["orientation"]) for x in train for c in x["cards"]}

    # Check sealed benchmark contamination (both r2_4_eval_prompts_and_v23 and r3_5_independent_holdout_60)
    sealed_prompts = set()
    sealed_targets = set()
    sealed_files_checked = []
    for sp in SEALED_EVAL_PATHS:
        if sp.exists():
            sealed_files_checked.append(str(sp))
            for line in sp.read_text(encoding="utf-8").splitlines():
                if not line.strip():
                    continue
                sr = json.loads(line)
                for pk in ("p2_prompt", "compact_prompt"):
                    if sr.get(pk):
                        sealed_prompts.add(sr[pk].strip())
                for tk in ("reference_target", "v23_output", "target_vi"):
                    if sr.get(tk):
                        sealed_targets.add(norm(sr[tk]))
    all_p = {x["p2_prompt"].strip() for x in formatted}
    all_t = {norm(x["target_vi"]) for x in formatted}
    sealed_prompt_overlap = len(all_p & sealed_prompts)
    sealed_target_overlap = len(all_t & sealed_targets)

    # Check near-duplicate targets (word-set Jaccard >= 0.85)
    word_sets = [set(norm(x["target_vi"]).split()) for x in formatted]
    near_dup_pairs = []
    for i in range(len(word_sets)):
        wi = word_sets[i]
        if len(wi) < 8:
            continue
        for j in range(i + 1, len(word_sets)):
            wj = word_sets[j]
            if len(wj) < 8:
                continue
            inter = len(wi & wj)
            union = len(wi | wj)
            if union > 0 and (inter / union) >= 0.85:
                near_dup_pairs.append((formatted[i]["sample_id"], formatted[j]["sample_id"], round(inter / union, 3)))

    # Check opening & closing diversity
    openings = Counter(" ".join(x["target_vi"].split()[:4]) for x in formatted)
    closings = Counter(" ".join(x["target_vi"].rstrip(".!?").split()[-4:]) for x in formatted)
    top_opening_pct = openings.most_common(1)[0][1] / max(len(formatted), 1) if openings else 0.0
    top_closing_pct = closings.most_common(1)[0][1] / max(len(formatted), 1) if closings else 0.0

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    (OUT_DIR / "train.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in train) + "\n", encoding="utf-8")
    (OUT_DIR / "validation.jsonl").write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in val) + "\n", encoding="utf-8")
    prov_lines = [
        json.dumps({"sample_id": x["sample_id"], "split": x["split"], "eligibility": x["training_eligibility"], **x["provenance"]}, ensure_ascii=False)
        for x in formatted
    ]
    (OUT_DIR / "provenance.jsonl").write_text("\n".join(prov_lines) + "\n", encoding="utf-8")

    manifest = {
        "dataset_version": "cartavia-sft-vi-clean-2.1.0",
        "prompt_format": "P2_semantic_only_no_card_names",
        "total_records": len(formatted),
        "train_records": len(train),
        "validation_records": len(val),
        "teacher_model_id": "Qwen/Qwen2.5-7B-Instruct",
        "teacher_revision": "a09a35458c702b33eeacc393d103063234e8bc28",
        "license": "apache-2.0",
        "zero_gemini_data": True,
        "zero_journal_data": True,
        "train_sha256": hashlib.sha256((OUT_DIR / "train.jsonl").read_bytes()).hexdigest(),
        "validation_sha256": hashlib.sha256((OUT_DIR / "validation.jsonl").read_bytes()).hexdigest(),
    }
    stats = {
        "total": len(formatted),
        "train": len(train),
        "val": len(val),
        "unique_cards_in_train": len({c["card_id"] for x in train for c in x["cards"]}),
        "unique_card_orientation_pairs_in_train": len(covered_156),
        "validation_error_count": len(errors),
        "validation_errors_sample": errors[:20],
        "prompt_overlap_across_splits": prompt_overlap,
        "normalized_target_overlap_across_splits": target_overlap,
        "sealed_files_checked": sealed_files_checked,
        "sealed_prompt_overlap": sealed_prompt_overlap,
        "sealed_target_overlap": sealed_target_overlap,
        "near_duplicate_target_pairs_jaccard_085": len(near_dup_pairs),
        "near_duplicate_sample": near_dup_pairs[:10],
        "split_counterfactual_pairs": split_cf_pairs,
        "buckets": dict(Counter(x["bucket"] for x in formatted)),
        "focus": dict(Counter(x["focus"] for x in formatted)),
        "spread_code": dict(Counter(x["spread_code"] for x in formatted)),
        "question_tone": dict(Counter(x["question_tone"] for x in formatted)),
        "emotion": dict(Counter(x["emotion"] for x in formatted)),
        "orientation_counts": dict(Counter(c["orientation"] for x in formatted for c in x["cards"])),
        "top_12_openings_4words": openings.most_common(12),
        "max_opening_share": round(top_opening_pct, 4),
        "top_12_closings_4words": closings.most_common(12),
        "max_closing_share": round(top_closing_pct, 4),
        "mean_teacher_tokens": round(sum(x["teacher_tokens"] for x in formatted) / max(len(formatted), 1), 2),
        "mean_p2_chars": round(sum(len(x["p2_prompt"]) for x in formatted) / max(len(formatted), 1), 1),
    }
    (OUT_DIR / "dataset_manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    (OUT_DIR / "dataset_statistics.json").write_text(json.dumps(stats, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # Export 120 stratified editorial review records (100 train + 20 val)
    rng = random.Random(42)
    sample_120 = rng.sample(train, min(100, len(train))) + rng.sample(val, min(20, len(val)))
    EDITORIAL_OUT.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in sample_120) + "\n", encoding="utf-8")

    print(json.dumps(stats, indent=2, ensure_ascii=False))
    if (
        errors
        or len(formatted) != 800
        or len(train) != 720
        or len(val) != 80
        or len(covered_156) != 156
        or prompt_overlap
        or target_overlap
        or sealed_prompt_overlap
        or sealed_target_overlap
        or split_cf_pairs
    ):
        print("GATE_WARNING: One or more dataset checks need repair!")
        sys.exit(2)
    print("GATE_PASS: cartavia-sft-vi-clean-2.1.0 is READY for R3.4 training!")


if __name__ == "__main__":
    main()
