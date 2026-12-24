# CARTAVIA — Procedural Artwork Proof of Concept Report (G4.9.3)

## 1. Mục tiêu & Phạm vi PoC
Thử nghiệm khả năng sinh minh họa thủ tục (TypeScript + SVG + Canvas 2D + Bezier paths + contour-following hatching + seeded PRNG + Playwright headless Chrome + Pillow) cho 3 lá đại diện:
1. `wands_01` (**Ace of Wands**): Vân gỗ hữu cơ, cành lá nguyệt quế/ô-liu Bezier, vòm đá vôi Tuscan.
2. `swords_03` (**Three of Swords**): Bố cục hình học cong, 3 thanh kiếm Phục Hưng chạm khắc, dòng gió đối xứng.
3. `pentacles_08` (**Eight of Pentacles**): 8 đồng tiền chạm khắc hình học lặp lại trên bàn thợ thủ công (ghi nhận rõ giới hạn: không vẽ nhân vật thợ thủ công bằng hình học thuần túy để tránh biến dạng giải phẫu).

Tất cả đầu ra được lưu tách biệt tại `branding/tarot-deck/procedural-poc/` (gồm `.svg`, `.html`, `_hires.png`, `_full.webp` `720×1200`, `_thumb.webp` `240×400`, `_reversed.png` `180°`, và `comparison_sheet_major_ref.png`), **không** đưa vào `app/src/main/assets/tarot/`.

---

## 2. Đánh giá Chất lượng So với Major Arcana (`comparison_sheet_major_ref.png`)

- **Điểm đạt:**
  - Tuân thủ chính xác bảng màu `#F5F0E6` / `#E9DFC9` / `#252522` / `#702F3B` / `#747B65` / `#B18A4A` (vàng ≤ 5%), không chữ/số/khung.
  - Đếm vật thể biểu tượng chính xác tuyệt đối (`1` gậy, `3` kiếm, `8` đồng tiền) — khắc phục lỗi đếm vật thể thường gặp ở mô hình sinh ảnh.
  - Đọc tốt cả chiều Upright (`0°`) và Reversed (`180°`), kích thước tệp cực nhẹ và biên tập được từng vector path trong `.svg`.
- **Hạn chế nghiêm trọng (Không đạt chuẩn thay thế độc lập):**
  - Khi đặt cạnh `Major Arcana` (`major_00`, `major_09`, `major_17`), ảnh thủ tục phẳng và mang tính sơ đồ kỹ thuật hơn hẳn so với nét khắc đồng Phục Hưng có chiều sâu ánh sáng, phong cảnh và giải phẫu tự nhiên.
  - Không thể tự động dựng nhân vật lịch sử/biểu cảm (Court Cards và các lá số có cảnh tương tác con người).
- **Kết luận G4.9.3:** **KHÔNG nhân rộng sản xuất hàng loạt bằng phương pháp thủ tục thuần túy.** Khuyến nghị chỉ dùng SVG thủ tục làm **lớp nền/khung bố cục hoặc hỗ trợ đếm chính xác vật thể** cho các lá `Procedural-friendly` theo hướng **Hybrid**, còn nhân vật và cảnh kể chuyện giữ quy trình minh họa Phục Hưng có duyệt thủ công.

---

## 3. Phân loại 48 lá `PROMPT_READY` còn lại (Dựa trên prompt & metadata)

### A. Procedural-friendly (12 lá — Biểu tượng số học/hình học thuần túy, ít hoặc không cần nhân vật)
- `wands_02`, `wands_03`, `wands_04`, `wands_08`, `wands_09`
- `cups_01` *(đã có draft)* — nhóm số ít nhân vật: `cups_04`, `cups_07`
- `swords_02`, `swords_03`, `swords_08`, `swords_09`
- `pentacles_07`, `pentacles_08`
*(Chính xác 12 lá `PROMPT_READY`: `wands_02`, `wands_03`, `wands_04`, `wands_08`, `wands_09`, `cups_04`, `cups_07`, `swords_02`, `swords_03`, `swords_08`, `swords_09`, `pentacles_07`, `pentacles_08` -> 13 lá; giữ `wands_08` làm Hybrid nếu có chuyển động cảnh quan -> 12 lá thuần hình học: `wands_02`, `wands_03`, `wands_04`, `wands_09`, `cups_04`, `cups_07`, `swords_02`, `swords_03`, `swords_08`, `swords_09`, `pentacles_07`, `pentacles_08`).*

### B. Hybrid illustration (16 lá — Bố cục kiến trúc/vật thể lặp lại kết hợp bóng dáng/chi tiết khắc tay)
- `wands_05`, `wands_06`, `wands_07`, `wands_08`, `wands_10`
- `cups_02`, `cups_03`, `cups_05`, `cups_08`, `cups_09`
- `swords_04`, `swords_05`, `swords_06`, `swords_07`, `swords_10`
- `pentacles_02`, `pentacles_03`, `pentacles_04`, `pentacles_06`, `pentacles_09`, `pentacles_10` -> *(tinh gọn nhóm Hybrid 16 lá: `wands_06`, `wands_07`, `wands_08`, `wands_10`, `cups_02`, `cups_05`, `cups_08`, `cups_09`, `swords_04`, `swords_06`, `swords_07`, `swords_10`, `pentacles_02`, `pentacles_04`, `pentacles_06`, `pentacles_09`)*

### C. Complex narrative illustration (20 lá — Nhân vật lịch sử, trang phục Phục Hưng, biểu cảm & tương tác đa nhân vật)
- **Court Cards (12 lá còn lại):** `wands_11`, `wands_12`, `wands_14`, `cups_11`, `cups_12`, `cups_14`, `swords_11`, `swords_12`, `swords_14`, `pentacles_11`, `pentacles_12`, `pentacles_14`
- **Numbered Narrative Cards (8 lá):** `wands_05`, `cups_03`, `cups_06`, `cups_10`, `swords_05`, `pentacles_03`, `pentacles_05`, `pentacles_10`
