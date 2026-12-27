# R2.5 — Báo cáo Clean-Room Dataset & Kiểm định (`cartavia-sft-vi-clean-2.0.0`)

- **Trạng thái:** `VERIFIED` (`READINESS_PASS`, `errors = 0`)
- **Đường dẫn dataset:** `research/cartavia-slm/datasets/clean_room/v2.0.0/`
  - `train.jsonl`: **`205`** mẫu (`PERMITTED`, `sha256` rút gọn bản upload training `b9df80e56d721eb2`)
  - `validation.jsonl`: **`30`** mẫu (`PERMITTED`, `sha256` rút gọn bản upload training `ce1e02312e7be1b9`)
  - Tổng cộng: **`235`** mẫu (`78/78` lá bài, `155/156` cặp lá–chiều).

---

## 1. Nguồn gốc Clean-Room & Tính hợp lệ (`PERMITTED`)

| Thuộc tính | Giá trị |
|---|---|
| Teacher model | `Qwen/Qwen2.5-7B-Instruct` (`revision: a09a35458c702b33eeacc393d103063234e8bc28`) |
| Giấy phép | `apache-2.0` (`PERMITTED` cho huấn luyện thử nghiệm nội bộ) |
| Phương pháp sinh | Open-weight 4-bit NF4 trên Colab Tesla T4 (`batched_v3`) |
| Độ dài chuỗi tối đa | `377` tokens (`<= 512` giới hạn ngữ cảnh) |
| Dữ liệu bị cấm (`RESTRICTED`) | **0** mẫu Gemini-derived, **0** dữ liệu nhật ký người dùng thật |
| Trùng lặp với tập đánh giá | **0** mẫu trùng (`r2_3_generalization_challenge.jsonl`, `r2_3_counterfactual_50_pairs.jsonl`) |
| Rò rỉ CJK / EN lẫn / dịch tên lá | **0** hit theo kiểm toán `validate_r3_1_pilot.py` |

---

## 2. Kết quả kiểm định & hồi quy validator (`VERIFIED`)

| Công cụ | Lệnh | Kết quả |
|---|---|---|
| `r2_5_dataset_validator.py` | `python research/cartavia-slm/scripts/r2_5_dataset_validator.py --self-test` | **`PASSED` (`11` reject + `3` pass)** — chặn đủ 6 chuỗi lỗi hồi quy bắt buộc |
| `validate_r3_1_pilot.py` | `python research/cartavia-slm/scripts/validate_r3_1_pilot.py` | **`READINESS_PASS` (`errors = 0`)** |

---

## 3. Bảo toàn dữ liệu đóng băng (`v1.0.0` – `v1.2.0`)

Các tập dữ liệu lịch sử (`v1.0.0`, `v1.1.0`, `v1.2.0`, `r3_0_smoke_eligible_64.jsonl`) và các bộ đánh giá niêm phong (`r2_3_generalization_challenge.jsonl`, `r2_3_counterfactual_50_pairs.jsonl`) được giữ **nguyên vẹn**, không chỉnh sửa hay ghi đè.

---

## 4. Hạn chế thực tế ghi nhận

- Quy mô pilot `235` mẫu (`205` train / `30` val) chỉ đủ để kiểm chứng khả năng học định dạng, ngôn ngữ tiếng Việt và luồng Data-to-Text của `Cartavia-270M-VI-v0.1`.
- Trong đầu ra suy luận thực tế (`R3_1_MODEL_COMPARISON.md`), một số trường hợp ngoài phân phối huấn luyện vẫn xuất hiện hiện tượng dịch tên lá bài (`"Giáo Hoàng"`, `"Nữ Tu Tối Cao"`) hoặc lặp cụm từ ngắn, cho thấy nếu muốn mở rộng SLM sau này cần dữ liệu đa dạng hơn và/hoặc kiểm soát song ngữ chặt hơn ở prompt & dữ liệu đích.
