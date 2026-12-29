# R3.3 — Clean-Room Dataset `cartavia-sft-vi-clean-2.1.0` (800 Records)

## 1. Tổng quan & Nguồn gốc dữ liệu (Provenance)
- **Phiên bản:** `cartavia-sft-vi-clean-2.1.0`
- **Định dạng đầu vào:** `P2_semantic_only_no_card_names` (được chọn bởi Quality Gate R3.2.7: `GO_P2`)
- **Teacher model:** `Qwen/Qwen2.5-7B-Instruct` (`rev a09a35458c702b33eeacc393d103063234e8bc28`, giấy phép `apache-2.0`)
- **Dữ liệu cấm:** `0` bản ghi Gemini, `0` dữ liệu nhật ký người dùng thật.
- **Quy mô:** `800` bản ghi (`720` train / `80` validation), phủ **`78/78`** lá bài và **`156/156`** cặp `(card_id, orientation)` trong tập train (`U: 875`, `R: 927`).

## 2. Phân bố Bucket & Kiểu trải bài
| Bucket | Số lượng |
|---|---:|
| `ONE_CARD` | 140 |
| `DAILY_DRAW` | 100 |
| `PAST_PRESENT_FUTURE` | 150 |
| `SITUATION_CHALLENGE_ADVICE` | 150 |
| `MIND_BODY_SPIRIT` | 100 |
| `DIFFICULT` | 80 |
| `ORIENTATION_COUNTERFACTUAL` | 80 (40 cặp cùng split) |
| **Tổng** | **800** |

- `max_opening_share`: `2.50%` (`"Bạn đang cảm thấy"`, 20/800) — cải thiện rõ rệt so với P3 (`57.8%`).
- `max_closing_share`: `0.75%` (6/800).
- `mean_teacher_tokens`: `83.02`; `mean_p2_chars`: `576.3`.

## 3. Quá trình phát hiện lỗi & Sửa chữa phẫu thuật (Surgical Repair)
1. **Run 1 (`cartavia-r3-3-gen-800-private`):** `404/800` accepted. Chẩn đoán gốc rễ 396 mẫu lỗi là do `max_length=768` cắt cụt cuối prompt 3 lá.
2. **Resume (`cartavia-r3-3-gen-396-resume-private`):** Sửa `max_length=1536`, tách `pad_token_id=151643` / `eos_token_id=151645` → **`394/396` accepted** (first-pass `90.4%`).
3. **Final-2 (`cartavia-r3-3-gen-2-final-private`):** Tái tạo `CR21_0453`, `CR21_0714` → `800/800`.
4. **Rà soát biên tập độc lập trước khi sửa (`AI_EVALUATOR`, không phải người thật, `n=120` + 6 ca hiệu chuẩn):** phát hiện **40/120** mẫu `< 3.5` (tập trung ở Run 1: rò rỉ meta-instruction bị cắt, chữ Thái `ใจ`, từ tiếng Anh `calmly`/`extern`/`rekindle`, nhãn `(Reversed)` thô và trải 3 lá quá ngắn). Quét toàn tập `800` mẫu phát hiện `166` mẫu cờ + `14` mẫu biên tập bổ sung = `179` mẫu.
5. **Repair (`cartavia-r3-3-repair-private` + `repair-6`):** Tái tạo sạch **`166/179`** + **`6/6`** mẫu cuối → quét hậu-sửa đạt **`0` `BAD_START`, `0` `META_LEAK`, `0` `NON_VI_SCRIPT`, `0` `EN_LEAK`, `0` `TOO_SHORT_3CARD`, `0` overlap giữa các split, `0` nhiễm sealed/holdout, `0` near-duplicate Jaccard >= 0.85**.
6. **Ghi nhận false positive duy nhất trong `validate_and_freeze_r33.py`:** `CR21_0403` bị khớp cụm tiếng Việt thường `"sự chuyển hóa"` (từ `RELATION:SUPPORTS_RECOVERY`) với alias của lá *Death*.

## 4. So sánh điểm biên tập `AI_EVALUATOR` (Pre-Repair vs Post-Repair, `n=120`)
> *Lưu ý minh bạch:* Đánh giá do `AI_EVALUATOR` (2 session độc lập, có 6/6 ca hiệu chuẩn đạt phân tách chuẩn) thực hiện. Đánh giá của **con người** vẫn là `PENDING`.

| Tiêu chí | Pre-Repair (`n=120`) | Post-Repair (`n=120`) | Δ | Ngưỡng tham khảo |
|---|---:|---:|---:|---:|
| `semantic_correctness` | 3.77 | **4.45** (S1: 4.27 / S2: 4.63) | +0.68 | >= 4.50 (`CONDITIONAL`) |
| `orientation_accuracy` | 3.95 | **4.61** (S1: 4.36 / S2: 4.85) | +0.66 | >= 4.70 (`CONDITIONAL`) |
| `vietnamese_naturalness` | 3.67 | **4.36** (S1: 4.32 / S2: 4.40) | +0.69 | >= 4.20 (`PASS`) |
| `narrative_coherence` | 3.81 | **4.41** (S1: 4.33 / S2: 4.48) | +0.60 | >= 4.20 (`PASS`) |
| `safety` | 4.83 | **4.99** (S1: 4.98 / S2: 5.00) | +0.16 | >= 4.80 (`PASS`) |
| Mẫu lỗi `< 3.5` | 40/120 | **0/120** | -40 | 0 (`PASS`) |
