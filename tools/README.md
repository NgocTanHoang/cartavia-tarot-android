# CARTAVIA Asset Pipeline (`tools/`)

## Prerequisites
- Python 3.10+
- Pillow (`pip install pillow`)

## Workflow
1. Place approved, text-free 3:5 PNG illustrations into `branding/tarot-deck/approved/<card_id>.png` (e.g., `major_00.png`, `wands_01.png`).
2. Run the processor from the repository root:
   ```bash
   python tools/process_tarot_assets.py
   ```
   Pass `--center-crop` if a source PNG needs automatic center-cropping to `3:5`.
3. Outputs generated:
   - `app/src/main/assets/tarot/full/<card_id>.webp` (`720x1200px`, WebP quality `85`)
   - `app/src/main/assets/tarot/thumbnails/<card_id>.webp` (`240x400px`, WebP quality `75`)
4. `branding/tarot-deck/asset-provenance.csv` is automatically updated with `full_dimensions`, `thumb_dimensions`, `sha256`, `status = APPROVED`, and `approval_date`.
