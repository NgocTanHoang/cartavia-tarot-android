#!/usr/bin/env python3
"""
CARTAVIA Tarot Asset Processing Pipeline (Phase 0-1)
Reads approved high-res PNGs from branding/tarot-deck/approved/<card_id>.png,
validates 3:5 aspect ratio, exports downsampled WebP assets for 4GB RAM Android
devices, computes SHA-256 checksums, and updates branding/tarot-deck/asset-provenance.csv.
"""

from __future__ import annotations

import argparse
import csv
import datetime as dt
import hashlib
from pathlib import Path
import sys
from PIL import Image

FULL_SIZE = (720, 1200)
THUMB_SIZE = (240, 400)
FULL_QUALITY = 85
THUMB_QUALITY = 75
TARGET_RATIO = 3.0 / 5.0
RATIO_TOLERANCE = 0.03


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def center_crop_to_ratio(img: Image.Image, target_ratio: float) -> Image.Image:
    w, h = img.size
    current_ratio = w / h
    if abs(current_ratio - target_ratio) <= 0.005:
        return img
    if current_ratio > target_ratio:
        new_w = int(round(h * target_ratio))
        left = (w - new_w) // 2
        return img.crop((left, 0, left + new_w, h))
    new_h = int(round(w / target_ratio))
    top = (h - new_h) // 2
    return img.crop((0, top, w, top + new_h))


def process_image(
    png_path: Path,
    full_dir: Path,
    thumb_dir: Path,
    center_crop: bool,
) -> tuple[str, str, str]:
    card_id = png_path.stem.lower()
    with Image.open(png_path) as raw:
        img = raw.convert("RGBA")
        w, h = img.size
        ratio = w / h
        if abs(ratio - TARGET_RATIO) > RATIO_TOLERANCE:
            if not center_crop:
                raise ValueError(
                    f"{png_path.name}: aspect ratio {w}x{h} ({ratio:.3f}) != 3:5 (0.600). "
                    "Pass --center-crop to crop automatically."
                )
            img = center_crop_to_ratio(img, TARGET_RATIO)

        full_img = img.resize(FULL_SIZE, Image.Resampling.LANCZOS)
        thumb_img = img.resize(THUMB_SIZE, Image.Resampling.LANCZOS)

        full_out = full_dir / f"{card_id}.webp"
        thumb_out = thumb_dir / f"{card_id}.webp"
        full_img.save(full_out, format="WEBP", quality=FULL_QUALITY, method=6)
        thumb_img.save(thumb_out, format="WEBP", quality=THUMB_QUALITY, method=6)

        return (
            f"{FULL_SIZE[0]}x{FULL_SIZE[1]}",
            f"{THUMB_SIZE[0]}x{THUMB_SIZE[1]}",
            sha256_file(full_out),
        )


def update_provenance_csv(
    csv_path: Path,
    updates: dict[str, tuple[str, str, str]],
) -> None:
    if not csv_path.exists():
        raise FileNotFoundError(f"Provenance CSV not found: {csv_path}")

    with csv_path.open("r", encoding="utf-8", newline="") as f:
        reader = csv.DictReader(f)
        fieldnames = list(reader.fieldnames or [])
        rows = list(reader)

    for col in ("full_dimensions", "thumb_dimensions", "sha256", "status"):
        if col not in fieldnames:
            fieldnames.append(col)

    today = dt.date.today().isoformat()
    for row in rows:
        cid = row.get("card_id", "")
        if cid in updates:
            full_dim, thumb_dim, checksum = updates[cid]
            row["full_dimensions"] = full_dim
            row["thumb_dimensions"] = thumb_dim
            row["sha256"] = checksum
            row["status"] = "APPROVED"
            row["commercial_use_approved"] = "true"
            row["approval_date"] = today

    with csv_path.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Convert approved CARTAVIA PNGs into 720x1200 & 240x400 WebP assets."
    )
    parser.add_argument(
        "--approved-dir",
        type=Path,
        default=Path("branding/tarot-deck/approved"),
        help="Directory containing approved <card_id>.png files.",
    )
    parser.add_argument(
        "--assets-dir",
        type=Path,
        default=Path("app/src/main/assets/tarot"),
        help="Target Android tarot assets directory.",
    )
    parser.add_argument(
        "--provenance-csv",
        type=Path,
        default=Path("branding/tarot-deck/asset-provenance.csv"),
        help="Path to asset-provenance.csv.",
    )
    parser.add_argument(
        "--center-crop",
        action="store_true",
        help="Center-crop PNGs that deviate from the 3:5 aspect ratio.",
    )
    args = parser.parse_args()

    full_dir = args.assets_dir / "full"
    thumb_dir = args.assets_dir / "thumbnails"
    full_dir.mkdir(parents=True, exist_ok=True)
    thumb_dir.mkdir(parents=True, exist_ok=True)

    if not args.approved_dir.exists():
        print(f"No approved directory found at {args.approved_dir}; nothing to process.")
        return 0

    png_files = sorted(args.approved_dir.glob("*.png"))
    if not png_files:
        print(f"No PNG files found in {args.approved_dir}; nothing to process.")
        return 0

    updates: dict[str, tuple[str, str, str]] = {}
    for png_path in png_files:
        full_dim, thumb_dim, checksum = process_image(
            png_path, full_dir, thumb_dir, args.center_crop
        )
        cid = png_path.stem.lower()
        updates[cid] = (full_dim, thumb_dim, checksum)
        print(f"Processed {cid}: full={full_dim}, thumb={thumb_dim}, sha256={checksum[:12]}...")

    update_provenance_csv(args.provenance_csv, updates)
    print(f"Updated provenance CSV for {len(updates)} card(s).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
