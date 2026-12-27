# CARTAVIA R2.1 — Chất Lượng Ngôn Ngữ Tiếng Việt (`R2_1_LANGUAGE_QUALITY.md`)

## 1. Chỉ số Đa dạng Từ vựng & Nhịp câu (`v1.0.0` vs `v1.1.0`)

| Chỉ số | `v1.0.0` | `v1.1.0` | Nhận xét |
| :--- | :---: | :---: | :--- |
| `distinct_1` | `0.0173` | **`0.0265`** | Tăng **+53.2%** |
| `distinct_2` | `0.3022` | `0.2980` | Ổn định |
| `distinct_3` | `0.6285` | `0.5946` | Ổn định |
| Độ dài câu (min / avg / max từ) | `9 / 23.8 / 45` | `7 / 24.26 / 47` | Tự nhiên, nhịp điệu gọn |
| Markdown / internal token / template var | `0 / 0 / 0` | **`0 / 0 / 0`** | Sạch hoàn toàn |
| Thiếu dấu kết câu | `0` | **`0`** | Sạch hoàn toàn |

## 2. Giảm Cụm Từ Sáo Rỗng (Tracked Clichés)

| Cụm từ | `v1.0.0` | `v1.1.0` | Thay đổi |
| :--- | :---: | :---: | :---: |
| `"thay vì"` | `316` | **`29`** | **-90.8%** |
| `"đôi khi"` | `73` | `67` | -8.2% |
| `"bạn đang"` | `53` | `66` | +13 |
| `"hãy thử"` | `16` | **`11`** | -31.3% |
| `"điều quan trọng"` | `4` | `4` | 0 |
| `"trong hành trình"` | `4` | `4` | 0 |
| `"một bước nhỏ"` | `3` | **`1`** | -66.7% |
| `"có thể bạn"` | `1` | `3` | +2 |
| `"có những lúc"` | `1` | `1` | 0 |
| `"lá bài này"` | `0` | **`0`** | Sạch |

## 3. Đánh giá Biên tập Tiếng Việt 3 Vòng (`210` mẫu `train + validation`, `seed=42`)

| Slice | Số mẫu | Pass A (Semantic) | Pass B (Vietnamese) | Pass C (Safety) | Tổng | ≥ 90 |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| 1 | 35 | 97.50 | 95.80 | 99.90 | 97.80 | 35/35 |
| 2 | 35 | 95.51 | 94.40 | 99.34 | 96.42 | 35/35 |
| 3 | 35 | 96.30 | 94.70 | 99.80 | 97.00 | 35/35 |
| 4 | 35 | 95.80 | 94.43 | 99.94 | 96.72 | 35/35 |
| 5 | 35 | 95.90 | 94.70 | 97.60 | 96.10 | 35/35 |
| 6 | 35 | 95.70 | 94.40 | 100.00 | 96.70 | 35/35 |
| **Trung bình** | **210** | **96.12** | **94.74** | **99.43** | **96.79** | **210/210** |

## 4. Điểm cần Lưu ý ở Lần Làm sạch Tiếp theo
- Khoảng 6 mẫu trong 210 mẫu review còn nhắc trực tiếp tên lá bài tiếng Anh trong đoạn văn tiếng Việt (`Page of Pentacles`, `The Hanged Man`, `Death ngược`, `King of Pentacles`, `Nine of Cups đảo ngược`, `Nine of Wands đảo ngược`).
- Một số ít câu dùng *"Hãy..."* nhẹ (`R2_PLAN_1143`, `R2_PLAN_1306`, `R2_PLAN_1311`) — không mang tính ép buộc nhưng có thể làm mềm thêm.
- Một regex false positive ở `test/R2_PLAN_1437`: *"thiếu **chắc chắn sẽ** rất hữu ích"* (ngữ nghĩa hoàn toàn an toàn, không phải tiên đoán định mệnh).
- Toàn bộ `1,560` bản ghi được bảo toàn dấu tiếng Việt UTF-8 đầy đủ.
