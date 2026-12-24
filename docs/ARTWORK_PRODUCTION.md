# CARTAVIA — Tarot Artwork Production Status (G4.2)

## 1. Inventory Summary
- **Major Arcana (`major_00`..`major_21`):** `22 / 22` `APPROVED` (`720×1200` full WebP: `2,607.9 KB`, `240×400` thumbnail WebP: `254.3 KB`).
- **Minor Arcana (`wands`, `cups`, `swords`, `pentacles` `01`..`14`):** `56 / 56` individual production prompts generated in `branding/tarot-deck/prompts/` + `master-style.md` + `branding/tarot-deck/artwork-manifest.json`.
- **Batch 1 Drafts (4 Aces):** `wands_01.png`, `cups_01.png`, `swords_01.png`, `pentacles_01.png` generated in `branding/tarot-deck/drafts/` and marked `GENERATED_PENDING_REVIEW` (not yet approved or packaged into `app/src/main/assets/tarot/`).
- **Batches 2–4 (52 remaining Minor Arcana):** `PROMPT_READY`.

## 2. Tooling & Runtime Fallback
- `tools/generate_minor_arcana_prompts.py`: Generates all 56 unique prompts + `artwork-manifest.json`.
- `tools/process_tarot_assets.py`: Converts approved PNGs to `720×1200` (q85) and `240×400` (q75) WebP + SHA-256 + `asset-provenance.csv`.
- `tools/validate_tarot_assets.py`: Validates dimensions, SHA-256 duplicates, CSV/manifest sync, and optional contact sheet export.
- **Runtime Fallback:** `TarotCardFrame.kt` renders `RenaissanceCardPlaceholder` for any Minor Arcana card lacking a WebP asset, keeping all 78 cards playable in `DeckScope.FULL_DECK` without crashing.


---

## Cập nhật Gate G4.8 — Đánh giá Batch A (4 Aces) & Tạo Nháp Batch B (4 Queens)
- **Batch A (4 Aces — `GENERATED_PENDING_REVIEW`):**
  - `wands_01.png`, `cups_01.png`, `swords_01.png`, `pentacles_01.png` đều bám sát phong cách khắc đồng Phục Hưng Ý × Biên tập Hiện đại (`#F5F0E6` / `#E9DFC9` / `#252522`, điểm nhấn `#B18A4A` ≤ 5%, không chữ/số/khung), cần duyệt thủ công trước khi chuyển sang WebP production.
- **Batch B (4 Queens — `GENERATED_PENDING_REVIEW`):**
  - Đã tạo 4 bản nháp `wands_13.png`, `cups_13.png`, `swords_13.png`, `pentacles_13.png` (`756x1260`, tỷ lệ `3:5`) lưu tại `branding/tarot-deck/drafts/` và cập nhật `branding/tarot-deck/artwork-manifest.json` (`22 APPROVED`, `8 GENERATED_PENDING_REVIEW`, `48 PROMPT_READY`).
- **Công cụ kiểm tra:** `tools/validate_tarot_assets.py --per-suit-sheets branding/tarot-deck/contact_sheets` tạo 5 contact sheet theo bộ (`major`, `wands`, `cups`, `swords`, `pentacles`).
