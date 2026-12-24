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
    prod_trans = json.loads((ASSETS_DIR / "transitions_vi.json").read_text(encoding="utf-8"))
    concepts = {c["id"] for c in json.loads((ASSETS_DIR / "concepts.json").read_text(encoding="utf-8")).get("concepts", [])}

    existing_frag_ids = {x["id"] for x in prod_frags.get("fragments", [])}
    existing_prm_ids = {x["id"] for x in prod_prompts.get("prompts", [])}
    existing_act_ids = {x["id"] for x in prod_actions.get("actions", [])}
    existing_rel_pairs = {(r["source_id"], r["target_id"]) for r in prod_rels.get("relationships", [])}
    active_trans_groups = ("slot_connectors_vi", "contrast_connectors_vi", "reinforce_connectors_vi", "synthesis_openings_vi")
    existing_trans_texts = {g: set(prod_trans.get(g, [])) for g in active_trans_groups}

    promoted = {
        "fragments": [],
        "prompts": [],
        "actions": [],
        "relationships": [],
        "transitions": {g: [] for g in active_trans_groups},
    }
    rejected_or_invalid = []
    banned_safety = ("bạn phải", "bắt buộc", "đừng bao giờ", "chắc chắn sẽ", "chắc chắn bạn sẽ", "vũ trụ đã an bài")

    def check_decision(item_id: str, raw_text: str) -> dict | None:
        dec = decisions.get(item_id)
        if not dec or dec.get("decision") != "APPROVED":
            return None
        expected_hash = dec.get("original_sha256") or dec.get("content_sha256")
        if expected_hash and expected_hash != sha256_text(raw_text):
            rejected_or_invalid.append((item_id, "Content SHA-256 mismatch"))
            return None
        final_text = dec.get("reviewed_text_vi") or dec.get("edited_text_vi") or raw_text
        if dec.get("reviewed_sha256") and dec["reviewed_sha256"] != sha256_text(final_text):
            rejected_or_invalid.append((item_id, "Reviewed SHA-256 mismatch"))
            return None
        lowered = final_text.lower()
        for bad in banned_safety:
            if bad in lowered:
                rejected_or_invalid.append((item_id, f"Safety phrase violation: {bad}"))
                return None
        return dec

    def final_text_for(dec: dict, raw_text: str) -> str:
        return dec.get("reviewed_text_vi") or dec.get("edited_text_vi") or raw_text

    def review_meta(dec: dict) -> dict:
        meta = {"review_status": "APPROVED"}
        if dec.get("knowledge_base_version"):
            meta["version"] = dec["knowledge_base_version"]
        if dec.get("reviewer_type"):
            meta["reviewer_type"] = dec["reviewer_type"]
        return meta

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
        final_concepts = dec.get("reviewed_concepts") or f.get("concepts", [])
        if any(cc not in concepts for cc in final_concepts):
            rejected_or_invalid.append((f["id"], "Invalid concept reference"))
            continue
        promoted["fragments"].append({
            **f,
            "concepts": final_concepts,
            "text_vi": final_text_for(dec, f["text_vi"]),
            **review_meta(dec),
        })

    for p in staging.get("prompts", []):
        dec = check_decision(p["id"], p.get("text_vi", ""))
        if not dec:
            continue
        if p["id"] in existing_prm_ids:
            rejected_or_invalid.append((p["id"], "Duplicate prompt ID in production"))
            continue
        if any(cc not in concepts for cc in p.get("concepts", [])):
            rejected_or_invalid.append((p["id"], "Invalid concept reference"))
            continue
        promoted["prompts"].append({
            **p,
            "focus": dec.get("reviewed_focus") or p.get("focus", []),
            "text_vi": final_text_for(dec, p["text_vi"]),
            **review_meta(dec),
        })

    for a in staging.get("actions", []):
        dec = check_decision(a["id"], a.get("text_vi", ""))
        if not dec:
            continue
        if a["id"] in existing_act_ids:
            rejected_or_invalid.append((a["id"], "Duplicate action ID in production"))
            continue
        final_concepts = dec.get("reviewed_concepts") or a.get("concepts", [])
        if any(cc not in concepts for cc in final_concepts):
            rejected_or_invalid.append((a["id"], "Invalid concept reference"))
            continue
        text_final = final_text_for(dec, a["text_vi"])
        wc = len(text_final.strip().split())
        if wc < 25 or wc > 40:
            rejected_or_invalid.append((a["id"], f"Action word count {wc} outside 25..40"))
            continue
        promoted["actions"].append({**a, "concepts": final_concepts, "text_vi": text_final, **review_meta(dec)})

    for r in staging.get("relationships", []):
        rid = f"rel_{r['source_id']}_{r['target_id']}"
        dec = check_decision(rid, r.get("synthesis_vi", ""))
        if not dec:
            continue
        src_id = dec.get("reviewed_source_id") or r["source_id"]
        tgt_id = dec.get("reviewed_target_id") or r["target_id"]
        rel_type = dec.get("reviewed_type") or r["type"]
        if (src_id, tgt_id) in existing_rel_pairs:
            rejected_or_invalid.append((rid, "Duplicate relationship pair in production"))
            continue
        if src_id not in cards or tgt_id not in cards:
            rejected_or_invalid.append((rid, "Invalid card reference"))
            continue
        existing_rel_pairs.add((src_id, tgt_id))
        promoted["relationships"].append({
            "source_id": src_id,
            "target_id": tgt_id,
            "type": rel_type,
            "synthesis_vi": final_text_for(dec, r["synthesis_vi"]),
            **review_meta(dec),
        })

    for grp in active_trans_groups:
        for idx, t in enumerate(staging.get("transitions", {}).get(grp, [])):
            tid = f"tr_{grp}_{idx:02d}"
            raw = t.get("text_vi", "")
            dec = check_decision(tid, raw)
            if not dec:
                continue
            final = final_text_for(dec, raw)
            if final in existing_trans_texts[grp]:
                rejected_or_invalid.append((tid, f"Duplicate transition text in {grp}"))
                continue
            promoted["transitions"][grp].append(final)
            existing_trans_texts[grp].add(final)

    audit_summary = {
        "mode": "dry-run" if args.dry_run else "apply",
        "eligible_counts": {
            "fragments": len(promoted["fragments"]),
            "prompts": len(promoted["prompts"]),
            "actions": len(promoted["actions"]),
            "relationships": len(promoted["relationships"]),
            "transitions": sum(len(v) for v in promoted["transitions"].values()),
            "transitions_by_group": {g: len(v) for g, v in promoted["transitions"].items()},
        },
        "skipped_invalid": rejected_or_invalid,
    }
    print(json.dumps(audit_summary, ensure_ascii=False, indent=2))

    if args.dry_run:
        return 0

    if promoted["fragments"]:
        prod_frags["fragments"].extend(promoted["fragments"])
        prod_frags["knowledge_base_version"] = "2.2.0"
        atomic_write(ASSETS_DIR / "narrative_fragments_vi.json", prod_frags)
    if promoted["prompts"]:
        prod_prompts["prompts"].extend(promoted["prompts"])
        prod_prompts["knowledge_base_version"] = "2.2.0"
        atomic_write(ASSETS_DIR / "reflection_prompts_vi.json", prod_prompts)
    if promoted["actions"]:
        prod_actions["actions"].extend(promoted["actions"])
        prod_actions["knowledge_base_version"] = "2.2.0"
        atomic_write(ASSETS_DIR / "suggested_actions_vi.json", prod_actions)
    if promoted["relationships"]:
        prod_rels["relationships"].extend(promoted["relationships"])
        prod_rels["knowledge_base_version"] = "2.2.0"
        atomic_write(ASSETS_DIR / "card_relationships.json", prod_rels)
    if any(promoted["transitions"].values()):
        for g in active_trans_groups:
            prod_trans.setdefault(g, []).extend(promoted["transitions"][g])
        prod_trans["schema_version"] = "1.1.0"
        atomic_write(ASSETS_DIR / "transitions_vi.json", prod_trans)

    atomic_write(AUDIT_REPORT_PATH, audit_summary)
    subprocess.run([sys.executable, str(ROOT / "tools/audit_knowledge_base.py")], check=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
