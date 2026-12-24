#!/usr/bin/env python3
"""
CARTAVIA Tarot Asset Validator & Contact Sheet Generator (G4.2)
Validates 78-card inventory, WebP dimensions (720x1200 & 240x400),
SHA-256 duplicates, asset-provenance.csv / artwork-manifest.json sync,
and optionally generates a contact sheet of available artwork.
"""

from __future__ import annotations

import argparse
import csv
import hashlib
import json
from pathlib import Path
import sys
from PIL import Image

FULL_SIZE = (720, 1200)
THUMB_SIZE = (240, 400)


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def generate_contact_sheet(image_paths: list[Path], out_path: Path, cols: int = 6) -> None:
    if not image_paths:
        return
    tile_w, tile_h = 120, 200
    rows = (len(image_paths) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * tile_w, rows * tile_h), (28, 27, 25))
    for idx, p in enumerate(image_paths):
        with Image.open(p) as im:
            thumb = im.convert("RGB").resize((tile_w, tile_h), Image.Resampling.LANCZOS)
        r, c = divmod(idx, cols)
        sheet.paste(thumb, (c * tile_w, r * tile_h))
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path, format="PNG")
    print(f"Contact sheet written to {out_path} ({len(image_paths)} cards)")


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate CARTAVIA 78-card WebP assets.")
    parser.add_argument("--cards-json", type=Path, default=Path("app/src/main/assets/tarot/tarot_cards_vi.json"))
    parser.add_argument("--assets-dir", type=Path, default=Path("app/src/main/assets/tarot"))
    parser.add_argument("--provenance-csv", type=Path, default=Path("branding/tarot-deck/asset-provenance.csv"))
    parser.add_argument("--manifest-json", type=Path, default=Path("branding/tarot-deck/artwork-manifest.json"))
    parser.add_argument("--contact-sheet", type=Path, default=None)
    parser.add_argument("--per-suit-sheets", type=Path, default=None, help="Output directory for per-suit contact sheets")
    args = parser.parse_args()

    cards_data = json.loads(args.cards_json.read_text(encoding="utf-8"))["cards"]
    card_ids = [c["id"] for c in cards_data]
    full_dir = args.assets_dir / "full"
    thumb_dir = args.assets_dir / "thumbnails"

    present_full: list[Path] = []
    missing: list[str] = []
    errors: list[str] = []
    hashes: dict[str, list[str]] = {}
    total_full_bytes = 0
    total_thumb_bytes = 0

    for cid in card_ids:
        fp = full_dir / f"{cid}.webp"
        tp = thumb_dir / f"{cid}.webp"
        if not fp.exists() or not tp.exists():
            missing.append(cid)
            continue
        present_full.append(fp)
        total_full_bytes += fp.stat().st_size
        total_thumb_bytes += tp.stat().st_size
        with Image.open(fp) as im:
            if im.size != FULL_SIZE:
                errors.append(f"{fp.name}: expected {FULL_SIZE}, got {im.size}")
        with Image.open(tp) as im:
            if im.size != THUMB_SIZE:
                errors.append(f"{tp.name}: expected {THUMB_SIZE}, got {im.size}")
        digest = sha256_file(fp)
        hashes.setdefault(digest, []).append(cid)

    duplicates = {k: v for k, v in hashes.items() if len(v) > 1}
    if duplicates:
        errors.append(f"Duplicate artwork SHA-256 detected: {duplicates}")

    csv_approved = 0
    if args.provenance_csv.exists():
        with args.provenance_csv.open("r", encoding="utf-8", newline="") as f:
            for row in csv.DictReader(f):
                if row.get("status") == "APPROVED":
                    csv_approved += 1
                    cid = row["card_id"]
                    fp = full_dir / f"{cid}.webp"
                    if not fp.exists():
                        errors.append(f"{cid}: marked APPROVED in CSV but missing {fp}")
                    elif row.get("sha256") and sha256_file(fp) != row["sha256"]:
                        errors.append(f"{cid}: SHA-256 mismatch against asset-provenance.csv")

    print(f"Total deck cards: {len(card_ids)}")
    print(f"Present WebP pairs (full + thumb): {len(present_full)}/{len(card_ids)}")
    print(f"Approved in CSV: {csv_approved}/{len(card_ids)}")
    print(f"Missing WebP pairs: {len(missing)}")
    print(f"Total WebP footprint: full={total_full_bytes / 1024:.1f} KB, thumb={total_thumb_bytes / 1024:.1f} KB")
    if args.manifest_json.exists():
        manifest = json.loads(args.manifest_json.read_text(encoding="utf-8"))
        print(f"Manifest entries: {len(manifest.get('cards', []))}")

    if args.contact_sheet:
        generate_contact_sheet(present_full, args.contact_sheet)

    if args.per_suit_sheets:
        drafts_dir = Path("branding/tarot-deck/drafts")
        for suit_prefix in ("major", "wands", "cups", "swords", "pentacles"):
            suit_imgs: list[Path] = []
            for cid in card_ids:
                if not cid.startswith(f"{suit_prefix}_"):
                    continue
                prod_fp = full_dir / f"{cid}.webp"
                draft_fp = drafts_dir / f"{cid}.png"
                if prod_fp.exists():
                    suit_imgs.append(prod_fp)
                elif draft_fp.exists():
                    suit_imgs.append(draft_fp)
            if suit_imgs:
                generate_contact_sheet(suit_imgs, args.per_suit_sheets / f"sheet_{suit_prefix}.png")

    if errors:
        for err in errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
