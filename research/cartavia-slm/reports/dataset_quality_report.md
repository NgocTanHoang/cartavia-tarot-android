# CARTAVIA R2 — Báo Cáo Chất Lượng Dataset (`dataset_quality_report.md`)

## 1. Tổng quan Kiểm định
- **Tổng ứng viên sinh ra:** `1680` (100 Pilot + 1,580 PoC).
- **Tổng đạt chuẩn đưa vào SFT:** **`1560`** (phân bổ đúng mục tiêu: `ONE_CARD=468`, `DAILY_DRAW=156`, `PPF=312`, `SCA=312`, `MBS=156`, `DIFFICULT=156`).
- **Phần dư giữ ngoài (`surplus_buffer`):** `120` mẫu lưu tại `datasets/rejected/r2_surplus_buffer.jsonl`.
- **Sửa lại trong Pilot:** `1` (`R2_PLAN_0023`); **Loại bỏ do lỗi validator:** `0` (`1,680/1,680` vượt qua `validate_dataset.py`).

## 2. Thống kê Token (Gemma 3 Tokenizer, 262,145 vocab)
- **Input (`compact_prompt`):** min `106`, max `221`, trung bình **`163.41`** tokens.
- **Output (`assistant`):** min `56`, max `85`, trung bình **`73.04`** tokens (nằm gọn trong mục tiêu 60–80, tối đa ≤ 120).
- **Tổng chuỗi tối đa (kèm chat template overhead):** **`319`** tokens (≤ 512).

## 3. Độ phủ & Chống rò rỉ (Leakage Checks)
- **Độ phủ lá bài:** **`78/78`** lá, **`156/156`** cặp lá-chiều (Upright/Reversed).
- **Chia tập theo nhóm (`train / validation / test`):** **`1248 / 156 / 156`**.
- **Trùng lặp target giữa các tập:** `0`.
- **Trùng lặp prompt giữa các tập:** `train∩val=0`, `train∩test=0`, `val∩test=0`.
- **Giao thoa với tập đánh giá G4.10.3:** `0`.
