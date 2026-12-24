#!/usr/bin/env python3
"""
CARTAVIA Gate G4.9.2 — Explicit Reviewed Artwork Promotion CLI.
Reads branding/tarot-deck/review-decisions.json, validates decision == APPROVED,
verifies SHA-256 hash & source image dimensions, and only promotes on --apply.
Never auto-approves artwork.
"""

from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
MANIFEST_PATH = ROOT / "branding/tarot-deck/artwork-manifest.json"
DECISIONS_PATH = ROOT / "branding/tarot-deck/review-decisions.json"
FULL_DIR = ROOT / "app/src/main/assets/tarot/full"
THUMB_DIR = ROOT / "app/src/main/assets/tarot/thumbnails"


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(description="Promote human-approved Tarot artwork drafts.")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--dry-run", action="store_true")
    mode.add_argument("--apply", action="store_true")
    args = parser.parse_args()

    manifest = json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))
    if not DECISIONS_PATH.exists():
        print("No review-decisions.json found; 0 cards eligible for promotion.")
        return 0

    decisions = json.loads(DECISIONS_PATH.read_text(encoding="utf-8")).get("decisions", {})
    eligible = []
    skipped = []

    for entry in manifest.get("cards", []):
        cid = entry["card_id"]
        dec = decisions.get(cid)
        if not dec or dec.get("decision") != "APPROVED":
            continue
        if entry.get("status") == "APPROVED":
            continue
        draft_rel = entry.get("draft_path") or f"branding/tarot-deck/drafts/{cid}.png"
        draft_path = ROOT / draft_rel
        if not draft_path.exists():
            skipped.append((cid, f"Missing draft file: {draft_rel}"))
            continue
        actual_hash = sha256_file(draft_path)
        if dec.get("artwork_sha256") and dec["artwork_sha256"] != actual_hash:
            skipped.append((cid, "SHA-256 mismatch since review decision"))
            continue
        with Image.open(draft_path) as im:
            w, h = im.size
            if w < 720 or h < 1200:
                skipped.append((cid, f"Resolution below 720x1200: {w}x{h}"))
                continue
        eligible.append((entry, draft_path, actual_hash))

    print(f"Eligible APPROVED drafts: {len(eligible)} | Skipped/Invalid: {len(skipped)}")
    for cid, reason in skipped:
        print(f"  SKIP {cid}: {reason}")

    if args.dry_run:
        for entry, draft_path, _ in eligible:
            print(f"  DRY-RUN would promote {entry['card_id']} from {draft_path}")
        return 0

    for entry, draft_path, _ in eligible:
        cid = entry["card_id"]
        with Image.open(draft_path) as im:
            rgb = im.convert("RGB")
            full_out = FULL_DIR / f"{cid}.webp"
            thumb_out = THUMB_DIR / f"{cid}.webp"
            rgb.resize((720, 1200), Image.Resampling.LANCZOS).save(full_out, "WEBP", quality=85)
            rgb.resize((240, 400), Image.Resampling.LANCZOS).save(thumb_out, "WEBP", quality=75)
        entry["status"] = "APPROVED"
        entry["full_asset_path"] = f"app/src/main/assets/tarot/full/{cid}.webp"
        entry["thumb_asset_path"] = f"app/src/main/assets/tarot/thumbnails/{cid}.webp"
        entry["sha256"] = sha256_file(FULL_DIR / f"{cid}.webp")

    manifest["approved_count"] = sum(1 for c in manifest["cards"] if c.get("status") == "APPROVED")
    manifest["generated_pending_review_count"] = sum(1 for c in manifest["cards"] if c.get("status") in ("GENERATED_PENDING_REVIEW", "NEEDS_REVISION"))
    manifest["prompt_ready_count"] = sum(1 for c in manifest["cards"] if c.get("status") == "PROMPT_READY")
    MANIFEST_PATH.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    # Synchronize branding/tarot-deck/asset-provenance.csv for promoted cards
    prov_path = ROOT / "branding/tarot-deck/asset-provenance.csv"
    if prov_path.exists() and eligible:
        import csv
        from datetime import datetime, timezone
        promoted_map = {e["card_id"]: e for e, _, _ in eligible}
        today = datetime.now(timezone.utc).strftime("%Y-%m-%d")
        with prov_path.open("r", encoding="utf-8", newline="") as f:
            reader = csv.DictReader(f)
            fieldnames = reader.fieldnames
            rows = list(reader)
        for row in rows:
            cid = row.get("card_id")
            if cid in promoted_map:
                dec = decisions.get(cid, {})
                row["artist_or_source"] = dec.get("source_attribution", "CARTAVIA AI Art Draft (Visual QA Approved)")
                row["commercial_use_approved"] = "true"
                row["approval_date"] = today
                row["status"] = "APPROVED"
                row["full_dimensions"] = "720x1200"
                row["thumb_dimensions"] = "240x400"
                row["sha256"] = promoted_map[cid]["sha256"]
        with prov_path.open("w", encoding="utf-8", newline="") as f:
            writer = csv.DictWriter(f, fieldnames=fieldnames)
            writer.writeheader()
            writer.writerows(rows)

    print(f"Promoted {len(eligible)} assets. Total APPROVED: {manifest['approved_count']}/78")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
