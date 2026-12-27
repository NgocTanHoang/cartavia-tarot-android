# CARTAVIA R2.2 — Báo Cáo Biên Tập Tiếng Việt Toàn Tập (`R2_2_VIETNAMESE_EDITORIAL_REVIEW.md`)

- **Tổng mẫu `train + validation` đã rà soát từng dòng:** **`1404 / 1,404`** (`bad_lines = 0`)
- **Tập `test.jsonl` (sealed):** giữ nguyên tuyệt đối (SHA-256 khớp `v1.1.0`).

## 1. Phân bố Quyết định Biên tập (Dispositions)

| Quyết định | Số lượng | Tỷ lệ |
| :--- | :---: | :---: |
| `KEEP` | **50** | 3.6% |
| `MINOR_EDIT` | **928** | 66.1% |
| `MAJOR_REWRITE` | **424** | 30.2% |
| `REGENERATE` | **2** | 0.1% |
| `REJECT` | **0** | 0.0% |

## 2. So sánh Chỉ số Trước & Sau (`v1.1.0` vs `v1.2.0`, `train + validation`)

| Chỉ số | `v1.1.0` | `v1.2.0` |
| :--- | :---: | :---: |
| `distinct_1` | `0.0289` | **`0.0249`** |
| `distinct_2` | `0.3112` | **`0.2753`** |
| `distinct_3` | `0.6101` | **`0.5628`** |
| Trùng lặp exact / norm | `0 / 0` | **`0 / 0`** |
| Tổng 17 cụm từ cờ kiểm tra | `36` | **`0`** |
| Độ dài câu (min / avg / max từ) | `7 / 24.27 / 47` | **`12 / 26.95 / 51`** |
| Tỷ lệ tập trung trong `60–80` token | `99.15%` | **`32.91%`** |
| Full seq max tokens | `361` | **`387`** (`<= 512`) |
| Lỗi `markdown / internal / safety / incomplete` | `{}` | **`{'safety': 3}`** |

## 3. Phân bố Token Đầu ra theo Spread (Adaptive Length)

| Spread | Mục tiêu | `v1.1.0` (min / mean / max) | `v1.2.0` (min / mean / max) |
| :--- | :---: | :---: | :---: |
| `MBS` | `65–110` | `63 / 72.55 / 79` | **`63 / 89.13 / 109`** |
| `ONE` | `40–80` | `59 / 69.99 / 79` | **`47 / 61.93 / 77`** |
| `PPF` | `65–110` | `63 / 73.4 / 79` | **`65 / 95.52 / 113`** |
| `SCA` | `65–110` | `62 / 73.69 / 85` | **`69 / 93.69 / 113`** |
