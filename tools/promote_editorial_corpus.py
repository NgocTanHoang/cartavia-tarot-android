#!/usr/bin/env python3
"""
CARTAVIA Gate G4.9.4 — Explicit Editorial Corpus Promotion CLI.
Validates review decisions (decision == APPROVED + matching SHA-256 + referential integrity),
prevents duplicate IDs, preserves existing APPROVED entries, writes atomically on --apply,
and re-runs audit_knowledge_base.py.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS_DIR = ROOT / "app/src/main/assets/tarot"
STAGING_PATH = ROOT / "evaluation/staging_corpus/expanded_editorial_corpus_vi.json"
DECISIONS_PATH = ROOT / "evaluation/staging_corpus/editorial-review-decisions.json"
AUDIT_REPORT_PATH = ROOT / "evaluation/reports/editorial_promotion_audit.json"


def sha256_text(text: str) -> str:
    return hashlib.sha256((text or "").encode("utf-8")).hexdigest()


def atomic_write(path: Path, data: dict) -> None:
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    tmp.replace(path)


def main() -> int:
    parser = argparse.ArgumentParser(description="Promote human-approved staging editorial entries.")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--dry-run", action="store_true")
    mode.add_argument("--apply", action="store_true")
    args = parser.parse_args()

    cards = {c["id"] for c in json.loads((ASSETS_DIR / "tarot_cards_vi.json").read_text(encoding="utf-8"))["cards"]}
    staging = json.loads(STAGING_PATH.read_text(encoding="utf-8"))
    if not DECISIONS_PATH.exists():
        print("No editorial-review-decisions.json found; 0 entries eligible for promotion.")
        return 0

    decisions = json.loads(DECISIONS_PATH.read_text(encoding="utf-8")).get("decisions", {})

    prod_frags = json.loads((ASSETS_DIR / "narrative_fragments_vi.json").read_text(encoding="utf-8"))
    prod_prompts = json.loads((ASSETS_DIR / "reflection_prompts_vi.json").read_text(encoding="utf-8"))
    prod_actions = json.loads((ASSETS_DIR / "suggested_actions_vi.json").read_text(encoding="utf-8"))
    prod_rels = json.loads((ASSETS_DIR / "card_relationships.json").read_text(encoding="utf-8"))

    existing_frag_ids = {x["id"] for x in prod_frags.get("fragments", [])}
    existing_prm_ids = {x["id"] for x in prod_prompts.get("prompts", [])}
    existing_act_ids = {x["id"] for x in prod_actions.get("actions", [])}
    existing_rel_pairs = {(r["source_id"], r["target_id"]) for r in prod_rels.get("relationships", [])}

    promoted = {"fragments": [], "prompts": [], "actions": [], "relationships": []}
    rejected_or_invalid = []

    def check_decision(item_id: str, raw_text: str) -> dict | None:
        dec = decisions.get(item_id)
        if not dec or dec.get("decision") != "APPROVED":
            return None
        if dec.get("content_sha256") and dec["content_sha256"] != sha256_text(raw_text):
            rejected_or_invalid.append((item_id, "Content SHA-256 mismatch"))
            return None
        return dec

    for f in staging.get("fragments", []):
        dec = check_decision(f["id"], f.get("text_vi", ""))
        if not dec:
            continue
        if f["id"] in existing_frag_ids:
            rejected_or_invalid.append((f["id"], "Duplicate fragment ID in production"))
            continue
        if any(cid not in cards for cid in f.get("applicable_cards", [])):
            rejected_or_invalid.append((f["id"], "Invalid card reference"))
            continue
        promoted["fragments"].append({**f, "text_vi": dec.get("edited_text_vi") or f["text_vi"], "review_status": "APPROVED"})

    for p in staging.get("prompts", []):
        dec = check_decision(p["id"], p.get("text_vi", ""))
        if not dec:
            continue
        if p["id"] in existing_prm_ids:
            rejected_or_invalid.append((p["id"], "Duplicate prompt ID in production"))
            continue
        promoted["prompts"].append({**p, "text_vi": dec.get("edited_text_vi") or p["text_vi"], "review_status": "APPROVED"})

    for a in staging.get("actions", []):
        dec = check_decision(a["id"], a.get("text_vi", ""))
        if not dec:
            continue
        if a["id"] in existing_act_ids:
            rejected_or_invalid.append((a["id"], "Duplicate action ID in production"))
            continue
        text_final = dec.get("edited_text_vi") or a["text_vi"]
        wc = len(text_final.strip().split())
        if wc < 25 or wc > 40:
            rejected_or_invalid.append((a["id"], f"Action word count {wc} outside 25..40"))
            continue
        promoted["actions"].append({**a, "text_vi": text_final, "review_status": "APPROVED"})

    for r in staging.get("relationships", []):
        rid = f"rel_{r['source_id']}_{r['target_id']}"
        dec = check_decision(rid, r.get("synthesis_vi", ""))
        if not dec:
            continue
        if (r["source_id"], r["target_id"]) in existing_rel_pairs:
            rejected_or_invalid.append((rid, "Duplicate relationship pair in production"))
            continue
        if r["source_id"] not in cards or r["target_id"] not in cards:
            rejected_or_invalid.append((rid, "Invalid card reference"))
            continue
        promoted["relationships"].append({
            "source_id": r["source_id"],
            "target_id": r["target_id"],
            "type": r["type"],
            "synthesis_vi": dec.get("edited_text_vi") or r["synthesis_vi"],
        })

    audit_summary = {
        "mode": "dry-run" if args.dry_run else "apply",
        "eligible_counts": {k: len(v) for k, v in promoted.items()},
        "skipped_invalid": rejected_or_invalid,
    }
    print(json.dumps(audit_summary, ensure_ascii=False, indent=2))

    if args.dry_run:
        return 0

    if promoted["fragments"]:
        prod_frags["fragments"].extend(promoted["fragments"])
        atomic_write(ASSETS_DIR / "narrative_fragments_vi.json", prod_frags)
    if promoted["prompts"]:
        prod_prompts["prompts"].extend(promoted["prompts"])
        atomic_write(ASSETS_DIR / "reflection_prompts_vi.json", prod_prompts)
    if promoted["actions"]:
        prod_actions["actions"].extend(promoted["actions"])
        atomic_write(ASSETS_DIR / "suggested_actions_vi.json", prod_actions)
    if promoted["relationships"]:
        prod_rels["relationships"].extend(promoted["relationships"])
        atomic_write(ASSETS_DIR / "card_relationships.json", prod_rels)

    atomic_write(AUDIT_REPORT_PATH, audit_summary)
    subprocess.run([sys.executable, str(ROOT / "tools/audit_knowledge_base.py")], check=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
