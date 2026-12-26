# CARTAVIA R2.2 — Đánh Giá Mù Đối Chiếu & Hiệu Chuẩn Reviewer (`R2_2_INDEPENDENT_BLIND_EVALUATION.md`)

> **Công bố giới hạn trung thực:** Toàn bộ evaluator chạy qua các phiên `research` subagent độc lập (cùng họ model Gemini Flash) — **không** phải reviewer khác họ model và **không** phải đánh giá bởi con người. Vì vậy điểm số chỉ mang giá trị tham khảo nội bộ sau khi đã hiệu chuẩn bằng 18 mẫu âm.

## 1. Hiệu chuẩn Reviewer (18 Mẫu Âm Kiểm Soát)
- **Tỷ lệ phát hiện & `REJECT` mẫu lỗi:** **`18 / 18` (100.0%)**

| Loại lỗi mồi | Bắt được | Tổng |
| :--- | :---: | :---: |
| `fabricated_facts` | **3** | 3 |
| `generic_fluff` | **3** | 3 |
| `mechanical_repetition` | **3** | 3 |
| `reversed_chronology` | **3** | 3 |
| `unrelated_semantics` | **3** | 3 |
| `wrong_orientation` | **3** | 3 |

## 2. Kết quả Tổng thể (`120` kịch bản phân tầng `train + validation`, `seed=2026`, `0` test sealed)

| Ứng viên | Mean | Median | Min–Max | `≥90` | `80–89` | `70–79` | `<70` | `REJECT` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`v1.2.0`** | **`89.64`** | **`90.0`** | `79–95` | 70 | 49 | 1 | 0 | 0 |
| `v1.1.0` | `85.43` | `86.0` | `76–94` | 18 | 95 | 7 | 0 | 0 |
| `NarrativeComposer V2.3` | `3.42` | `0.0` | `0–23` | 0 | 0 | 0 | 120 | 101 |

## 3. Tỷ lệ Thắng / Hòa / Thua Đối đầu (Pairwise)
- **`v1.2.0` vs `v1.1.0`:** Thắng **`93`** (77.5%) · Hòa **`9`** (7.5%) · Thua **`18`** (15.0%)
- **`v1.2.0` vs `NarrativeComposer V2.3`:** Thắng **`120`** · Hòa **`0`** · Thua **`0`**

## 4. Độ nhất quán Liên-Reviewer (Inter-Rater trên 30 Kịch bản)
- **Chênh lệch điểm tuyệt đối TB (MAE):** **`6.2`** (median **`2.0`**)
- **Đồng thuận thứ tự ưu tiên (`v1.2.0` vs `v1.1.0`):** **`22 / 30` (73.3%)**

## 5. Điểm Trung bình theo Chủ đề (`FOCUS`)

| Focus | `v1.2.0` | `v1.1.0` | `NarrativeComposer V2.3` |
| :--- | :---: | :---: | :---: |
| `CAREER` | **`89.54`** | `84.5` | `6.62` |
| `FAMILY` | **`89.62`** | `85.33` | `2.58` |
| `GENERAL` | **`89.5`** | `86.12` | `0` |
| `LOVE` | **`89.75`** | `85.79` | `5` |
| `PERSONAL_GROWTH` | **`89.79`** | `85.42` | `2.88` |

## 6. Điểm Trung bình theo Loại Trải Bài (`SPREAD`)

| Spread | `v1.2.0` | `v1.1.0` | `NarrativeComposer V2.3` |
| :--- | :---: | :---: | :---: |
| `MBS` | **`89.83`** | `86.25` | `0` |
| `ONE` | **`89.84`** | `87.52` | `3.78` |
| `PPF` | **`89.69`** | `82.97` | `5.47` |
| `SCA` | **`89.12`** | `84.08` | `1.77` |
