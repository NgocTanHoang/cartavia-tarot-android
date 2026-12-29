"""
Merges R3.3 Run 1 accepted records + Resume accepted records + Final-2 records
in exact r3_3_plans_800.jsonl order into r3_3_merged_800.jsonl.
Reports exact accepted count and writes any remaining unresolved plans.
"""
from __future__ import annotations

import json
import pathlib
import sys

PLANS_PATH = pathlib.Path("research/cartavia-slm/work/r3_3_plans_800.jsonl")
DEFAULT_SOURCES = [
    pathlib.Path("research/cartavia-slm/work/r3_3_kaggle_raw/r3_3_generated_800.jsonl"),
    pathlib.Path("research/cartavia-slm/work/r3_3_kaggle_resume_raw/r3_3_resume_accepted.jsonl"),
    pathlib.Path("research/cartavia-slm/work/r3_3_kaggle_final2_raw/r3_3_final2_accepted.jsonl"),
]
OUT_PATH = pathlib.Path("research/cartavia-slm/work/r3_3_kaggle_raw/r3_3_merged_800.jsonl")
STILL_UNRESOLVED = pathlib.Path("research/cartavia-slm/work/r3_3_unresolved_after_resume.jsonl")


def load_jsonl(p: pathlib.Path) -> list[dict]:
    if not p.exists():
        return []
    return [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]


def main():
    plans = load_jsonl(PLANS_PATH)
    by_id: dict[str, dict] = {}
    sources = [pathlib.Path(a) for a in sys.argv[1:]] if len(sys.argv) > 1 else DEFAULT_SOURCES
    source_counts = {}
    for src in sources:
        rows = load_jsonl(src)
        added = 0
        for r in rows:
            if r["sample_id"] not in by_id:
                by_id[r["sample_id"]] = r
                added += 1
        source_counts[str(src)] = {"total": len(rows), "newly_added": added}

    merged = []
    unresolved = []
    for p in plans:
        sid = p["sample_id"]
        if sid in by_id:
            merged.append(by_id[sid])
        else:
            unresolved.append(p)

    OUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    OUT_PATH.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in merged) + "\n", encoding="utf-8")
    if unresolved:
        STILL_UNRESOLVED.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in unresolved) + "\n", encoding="utf-8")
    elif STILL_UNRESOLVED.exists():
        STILL_UNRESOLVED.unlink()

    print(json.dumps({
        "plans_total": len(plans),
        "sources": source_counts,
        "merged_total": len(merged),
        "still_unresolved": len(unresolved),
    }, indent=2, ensure_ascii=False))
    if unresolved:
        print(f"Remaining sample_ids (first 15): {[u['sample_id'] for u in unresolved[:15]]}")
        sys.exit(2)


if __name__ == "__main__":
    main()
