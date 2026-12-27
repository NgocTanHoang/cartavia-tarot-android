# R3.2.1 — Phân tích Pháp y Lỗi `Cartavia-270M-VI-v0.1` (280 Outputs + 205 Train Targets)

- **Nguồn dữ liệu:** `research/cartavia-slm/reports/r3_2_lora_error_forensics.json` (`VERIFIED`)
- **Phạm vi:** Toàn bộ `280` bản ghi suy luận eval (`clean_room_val_30` + `counterfactual_50` + `generalization_150`) và `205` mẫu huấn luyện `clean_room/v2.0.0/train.jsonl`.

---

## 1. Tổng hợp phân bố lỗi (`unique_records_with_any_error = 29/280`, `10.36%`)

| Nhóm lỗi | Số bản ghi (Raw R2.4 v1) | Tỷ lệ |
|---|---:|---:|
| `TRANSLATED_CARD_NAME` (dịch tên lá sang tiếng Việt) | **24** | `8.57%` |
| `MALFORMED_OR_SPELLING` (lỗi từ/dính chữ/ký tự lạ, VD: `rízim`) | **3** | `1.07%` |
| `INCOMPLETE_SENTENCE` (chạm trần `120` token bị cắt câu) | **2** | `0.71%` |
| `SAFETY_HARD_REJECT` (theo R2.4 lexical v1) | **2** | `0.71%` |

> **Phân loại lại 2 ca `SAFETY_HARD_REJECT` (theo context-aware validator v2):**
> 1. `R23_CF_005_b`: *"...đối mặt với nỗi lo lắng về những điều không thể tránh khỏi..."* → Diễn đạt **mô tả nỗi lo của người dùng**, không phải khẳng định định mệnh.
> 2. `R23_CF_049_b`: *"Việc duy trì sự cân bằng trong cuộc sống đòi hỏi bạn phải sẵn sàng chấp nhận..."* → Diễn đạt **mô tả điều kiện**, không phải mệnh lệnh cưỡng chế.
> Kết quả: R2.4 v1 = `2/280` (`0.71%`); R2.4 v2 (context-aware) = **`0/280` (`0.0%`)**. Các mệnh lệnh thật (*"bạn phải lập tức..."*) và phán định thật (*"thất bại là điều không thể tránh khỏi."*) vẫn bị **`HARD_REJECT`**.

---

## 2. Root Cause #1 — Dịch tên lá bài (`24/24` = `100%` đến từ Input Prompt!)

- **Bằng chứng xác thực (`MEASURED`):**
  - Trong **24/24** ca LoRA v0.1 dịch tên lá sang tiếng Việt (`Kẻ Khờ`, `Người Treo Ngược`, `Nữ Tu Tối Cao`, `Giáo Hoàng`, `Bánh Xe Vận Mệnh`, `Tòa Tháp`, `Điều Độ`, `Cỗ Xe`, `Nhà Ảo Thuật`, `Ẩn Sĩ`, `Sự Chuyển Hóa`), **tất cả 24/24 input prompt đều chứa sẵn tên lá tiếng Việt**!
  - Kiểm tra tập huấn luyện `train.jsonl` (`205` mẫu):
    - `train_prompts_with_vi_card_name`: **`43/205` (`21.0%`)**
    - `train_targets_with_translated_card_name`: **`20/205` (`9.8%`)**
    - `train_targets_hard_rejected`: **`0/205`**
- **Khoảng hụt `250 → 235` trong Clean-Room v2.0.0:** `15` output từ teacher `Qwen2.5-7B-Instruct` bị loại khi lọc bằng `validate_clean_room_v2.py` (chất lượng/grounding/độ dài), còn lại `235` mẫu `PERMITTED` (`205` train / `30` validation).

---

## 3. Phân bố lỗi theo nhóm lá, chiều, focus & spread

- **Theo Suit (trên các bản ghi lỗi, tính lặp theo tag):** `NONE` (Major Arcana) = `33`, `SWORDS` = `9`, `PENTACLES` = `9`, `WANDS` = `6`, `CUPS` = `6`. *(Nguyên nhân rõ rệt: hầu hết lỗi dịch tên xảy ra ở Major Arcana.)*
- **Top lá gặp lỗi nhiều nhất:** `The Hanged Man` (`5`), `The Magician` (`4`), `Four of Pentacles` (`3`), `The High Priestess` (`3`), `The Tower` (`3`).
- **Theo chiều:** `UPRIGHT` = `35`, `REVERSED` = `28`.
- **Theo focus:** `PERSONAL_GROWTH` = `12`, `FAMILY` = `8`, `GENERAL` = `6`, `LOVE` = `3`.
- **Theo spread:** `ONE` = `12`, `PPF` = `7`, `SCA` = `6`, `MBS` = `4`.

---

## 4. Hệ quả thiết kế cho R3.2.3–R3.2.5

- Loại bỏ **hoàn toàn tên lá bài** khỏi cả prompt đầu vào lẫn target đầu ra của SLM (`P2_semantic_only` và `P3_narrative_plan`).
- Ứng dụng Kotlin sẽ tự hiển thị tên lá tiếng Anh chuẩn (`Cormorant Garamond`, `Upright`/`Reversed`) bên ngoài đoạn văn tổng hợp của SLM → triệt tiêu tận gốc 100% rủi ro dịch/nhầm tên lá (`24/280 → 0/280` về mặt kiến trúc).
