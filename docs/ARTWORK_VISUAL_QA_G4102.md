# CARTAVIA — Autonomous AI Visual QA Report (G4.10.2)

- **Người đánh giá:** `AI` (`antigravity-ai-visual-qa-g4102`), kiểm tra trực quan độ phân giải cao (`read_file` `MediaResolution: high`) đối chiếu trực tiếp với 4 lá Major Arcana đã duyệt (`major_00`, `major_02`, `major_03`, `major_17`) và ảnh gallery tổng hợp trên hai nền **Warm Obsidian** / **Florentine Vellum**.
- **Lưu ý quy trình:** `wands_13` đã có quyết định `APPROVED` trước đó từ chủ dự án trong `branding/tarot-deck/review-decisions.json` (khớp SHA-256) và được AI xác nhận lại ở mức `96/100`.
- **Ngưỡng duyệt:** `>= 90/100` và không có lỗi chí mạng (sai số lượng biểu tượng, chữ lạ, lỗi giải phẫu, sai nhận diện lá bài).

## 1. Bảng chấm điểm chi tiết (11 ứng viên đã kiểm tra)

| Mã lá / PoC | Nguồn | Nh.quán (25) | Biểu tượng (20) | Ch.lượng vẽ (20) | Bố cục (15) | Kỹ thuật (10) | Thumbnail (10) | Tổng | Vàng (ước tính) | Quyết định |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---|
| `wands_01` | AI Draft (`756×1260`) | 24 | 19 | 19 | 14 | 10 | 9 | **95** | 1.52% | **APPROVED** (Promoted) |
| `cups_01` | AI Draft (`756×1260`) | 24 | 19 | 20 | 14 | 9 | 10 | **96** | 0.57% | **APPROVED** (Promoted) |
| `swords_01` | AI Draft (`756×1260`) | 24 | 20 | 19 | 14 | 9 | 10 | **96** | 0.81% | **APPROVED** (Promoted) |
| `pentacles_01` | AI Draft (`749×1248`) | 24 | 20 | 19 | 14 | 9 | 10 | **96** | 3.06% | **APPROVED** (Promoted) |
| `wands_13` | AI Draft (`756×1260`) | 25 | 19 | 19 | 14 | 10 | 9 | **96** | 2.42% | **APPROVED** (Owner + AI, Promoted) |
| `cups_13` | AI Draft (`756×1260`) | 24 | 20 | 19 | 14 | 9 | 9 | **95** | 1.34% | **APPROVED** (Promoted) |
| `swords_13` | AI Draft (`756×1260`) | 22 | 20 | 19 | 12 | 7 | 9 | **89** | 0.98% | **NEEDS_REVISION** (Held back) |
| `pentacles_13` | AI Draft (`756×1260`) | 24 | 20 | 19 | 14 | 10 | 9 | **96** | 1.14% | **APPROVED** (Promoted) |
| `poc_wands_01` | Procedural SVG PoC | 9 | 10 | 6 | 7 | 6 | 4 | **42** | 0.90% | **REJECTED** |
| `poc_swords_03` | Procedural SVG PoC | 8 | 7 | 6 | 7 | 6 | 4 | **38** | 0.14% | **REJECTED** |
| `poc_pentacles_08` | Procedural SVG PoC | 8 | 8 | 6 | 7 | 6 | 5 | **40** | 5.28% | **REJECTED** |

## 2. Ghi nhận lỗi cụ thể & Lý do giữ lại
- **`swords_13` (89/100 — `NEEDS_REVISION`):** Minh họa khuôn mặt, bàn tay và thanh kiếm rất tốt, **nhưng** tồn tại **viền cắt chữ nhật sắc cạnh** bao quanh vùng nền xám/trời bên trong mép giấy kem (nhìn thấy rõ trên cả nền Obsidian và Vellum trong `review-gallery`). Cần crop nhẹ sát viền 3:5 hoặc feather cạnh trước khi promote.
- **3 mẫu Procedural PoC (`REJECTED`):** Vector phẳng tối giản kiểu sơ đồ, không đạt chuẩn khắc đồng Phục Hưng thế kỷ 15; `poc_swords_03` lệch hình tượng truyền thống (3 kiếm dựng ngược trên mảng phẳng kiểu khiên), `poc_pentacles_08` vượt ngân sách vàng `5%` (`5.28%`). Không khuyến nghị mở rộng hướng procedural SVG cho bộ bài chính.

## 3. Tồn kho artwork sau promotion
- **Tổng số lá đã APPROVED và promote:** **`29/78`** (22 Major Arcana + 4 Aces + 3 Queens: `wands_13`, `cups_13`, `pentacles_13`).
- **`NEEDS_REVISION`:** `1` (`swords_13`).
- **`PROMPT_READY`:** `48` lá Minor Arcana còn lại (chưa tạo hàng loạt trong gate này).
- **Dung lượng WebP production:** full `4,027.7 KB` (`720×1200`, q85) · thumbnail `373.6 KB` (`240×400`, q75).
- **Provenance & hash:** Đã cập nhật đồng bộ `branding/tarot-deck/artwork-manifest.json`, `branding/tarot-deck/asset-provenance.csv`, và `branding/tarot-deck/review-decisions.json`.
