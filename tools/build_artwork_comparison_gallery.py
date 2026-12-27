#!/usr/bin/env python3
"""
CARTAVIA Gate G4.10.1 — Consolidated Artwork Comparison Gallery Builder.
Combines existing Approved Major Arcana references, existing 8 AI drafts (4 Aces + 4 Queens),
and existing 3 procedural PoCs (wands_01, swords_03, pentacles_08) into:
  - branding/tarot-deck/review-gallery/index.html (Dark/Light, Upright/Reversed, Full/Thumb)
  - branding/tarot-deck/review-gallery/comparison_gallery_obsidian.png
  - branding/tarot-deck/review-gallery/comparison_gallery_vellum.png

Does NOT generate new artwork and does NOT approve any draft automatically.
"""

from __future__ import annotations

import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "branding/tarot-deck/review-gallery"

ITEMS = [
    ("Major Ref: The Fool", "APPROVED", "app/src/main/assets/tarot/full/major_00.webp"),
    ("Major Ref: The Empress", "APPROVED", "app/src/main/assets/tarot/full/major_03.webp"),
    ("Major Ref: The Hermit", "APPROVED", "app/src/main/assets/tarot/full/major_09.webp"),
    ("Major Ref: The Star", "APPROVED", "app/src/main/assets/tarot/full/major_17.webp"),
    ("AI Draft: Ace of Wands", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/wands_01.png"),
    ("AI Draft: Ace of Cups", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/cups_01.png"),
    ("AI Draft: Ace of Swords", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/swords_01.png"),
    ("AI Draft: Ace of Pentacles", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/pentacles_01.png"),
    ("AI Draft: Queen of Wands", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/wands_13.png"),
    ("AI Draft: Queen of Cups", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/cups_13.png"),
    ("AI Draft: Queen of Swords", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/swords_13.png"),
    ("AI Draft: Queen of Pentacles", "GENERATED_PENDING_REVIEW", "branding/tarot-deck/drafts/pentacles_13.png"),
    ("Procedural PoC: Ace of Wands", "POC_EXPERIMENTAL", "branding/tarot-deck/procedural-poc/wands_01_hires.png"),
    ("Procedural PoC: Three of Swords", "POC_EXPERIMENTAL", "branding/tarot-deck/procedural-poc/swords_03_hires.png"),
    ("Procedural PoC: Eight of Pentacles", "POC_EXPERIMENTAL", "branding/tarot-deck/procedural-poc/pentacles_08_hires.png"),
]


def render_sheet(bg_rgb: tuple[int, int, int], text_rgb: tuple[int, int, int], out_path: Path) -> None:
    cols = 5
    tile_w, tile_h = 180, 300
    pad = 16
    label_h = 34
    rows = (len(ITEMS) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * (tile_w + pad) + pad, rows * (tile_h + label_h + pad) + pad), bg_rgb)
    draw = ImageDraw.Draw(sheet)

    for idx, (label, status, rel) in enumerate(ITEMS):
        r, c = divmod(idx, cols)
        x = pad + c * (tile_w + pad)
        y = pad + r * (tile_h + label_h + pad)
        p = ROOT / rel
        if p.exists():
            with Image.open(p) as im:
                thumb = im.convert("RGB").resize((tile_w, tile_h), Image.Resampling.LANCZOS)
            sheet.paste(thumb, (x, y))
        draw.text((x, y + tile_h + 4), f"{label[:24]}\n[{status[:12]}]", fill=text_rgb)

    sheet.save(out_path, "PNG")


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    obsidian_png = OUT_DIR / "comparison_gallery_obsidian.png"
    vellum_png = OUT_DIR / "comparison_gallery_vellum.png"
    render_sheet((28, 27, 25), (244, 239, 230), obsidian_png)
    render_sheet((244, 239, 230), (30, 29, 27), vellum_png)

    cards_json = [
        {"label": label, "status": status, "rel": f"../../../{rel}"}
        for label, status, rel in ITEMS
    ]
    html = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<title>CARTAVIA Consolidated Artwork Comparison Gallery</title>
<style>
  body {{ margin: 0; font-family: system-ui, sans-serif; padding: 18px; background: #1C1B19; color: #F4EFE6; }}
  body.vellum {{ background: #F4EFE6; color: #1E1D1B; }}
  .bar {{ display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 16px; align-items: center; }}
  button {{ padding: 7px 12px; border: 1px solid #8C6628; background: transparent; color: inherit; border-radius: 4px; cursor: pointer; }}
  .grid {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(210px, 1fr)); gap: 14px; }}
  .card {{ border: 1px solid rgba(140,102,40,0.45); border-radius: 6px; padding: 10px; }}
  .card img {{ width: 100%; aspect-ratio: 3 / 5; object-fit: cover; border-radius: 4px; }}
  .card img.rev {{ transform: rotate(180deg); }}
  .card img.thumb {{ width: 120px; display: block; margin: 0 auto; }}
  .meta {{ font-size: 0.82rem; margin-top: 8px; }}
</style>
</head>
<body>
  <div class="bar">
    <strong>CARTAVIA — Consolidated Artwork Comparison Gallery (G4.10.1)</strong>
    <button onclick="document.body.classList.toggle('vellum')">Toggle Obsidian / Vellum</button>
    <button onclick="document.querySelectorAll('.card img').forEach(i => i.classList.toggle('rev'))">Toggle Upright / Reversed (180°)</button>
    <button onclick="document.querySelectorAll('.card img').forEach(i => i.classList.toggle('thumb'))">Toggle Full / Thumbnail</button>
  </div>
  <div class="grid" id="grid"></div>
<script>
const items = {json.dumps(cards_json, ensure_ascii=False)};
document.getElementById('grid').innerHTML = items.map(it => `
  <div class="card">
    <img src="${{it.rel}}" alt="${{it.label}}" />
    <div class="meta"><strong>${{it.label}}</strong><br/><small>${{it.status}}</small></div>
  </div>`).join('');
</script>
</body>
</html>
"""
    (OUT_DIR / "index.html").write_text(html, encoding="utf-8")
    print(f"Generated {OUT_DIR / 'index.html'}, {obsidian_png}, {vellum_png}")


if __name__ == "__main__":
    main()
