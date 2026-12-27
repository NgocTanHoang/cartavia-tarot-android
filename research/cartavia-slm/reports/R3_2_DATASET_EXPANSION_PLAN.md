# R3.2.6 — Kế hoạch Mở rộng Dataset Clean-Room `cartavia-sft-vi-clean-2.1.0` (`800` mẫu)

- **File cấu hình:** `research/cartavia-slm/configs/r3_2_dataset_v2_1_800.yaml`
- **Trạng thái:** **`PREPARED_NOT_GENERATED`** *(chỉ sinh toàn bộ 800 mẫu sau khi cổng mini-training `R3.2.5` vượt ngưỡng nghiệm thu).*

---

## 1. Quy mô & phân chia tập dữ liệu

- **Tổng mục tiêu:** `800` mẫu clean-room `PERMITTED`
  - `train`: **`720`**
  - `validation`: **`80`**
- **Quy tắc chống rò rỉ (Group-Aware Split):**
  - Cả hai thành viên của mỗi cặp `ORIENTATION_COUNTERFACTUAL` bắt buộc nằm **chung một split**.
  - Phân tầng đồng đều theo `spread`, `focus`, và `orientation`.
  - **Không trùng lặp (0% overlap)** với các tập kiểm định niêm phong: `G4.12`, `G4.13`, `r2_3_generalization_challenge`, `r2_3_counterfactual_50_pairs`.

## 2. Phân bố theo trải bài & loại ca khó

| Nhóm | Số mẫu | Tỷ trọng |
|---|---:|---:|
| `ONE_CARD` | 140 | 17.5% |
| `DAILY_DRAW` | 100 | 12.5% |
| `PAST_PRESENT_FUTURE` | 150 | 18.75% |
| `SITUATION_CHALLENGE_ADVICE` | 150 | 18.75% |
| `MIND_BODY_SPIRIT` | 100 | 12.5% |
| `DIFFICULT` (câu hỏi phủ định/mơ hồ/bất an) | 80 | 10.0% |
| `ORIENTATION_COUNTERFACTUAL` (40 cặp xuôi/ngược) | 80 | 10.0% |

## 3. Provenance & Nguồn teacher được phép

- **Teacher:** `Qwen/Qwen2.5-7B-Instruct` (`rev: a09a35458c702b33eeacc393d103063234e8bc28`, license `apache-2.0`).
- **Nguồn bị cấm tuyệt đối:** Mọi output từ Gemini API; dữ liệu nhật ký thật của người dùng.

## 4. Thay đổi trọng tâm từ phân tích lỗi R3.2

1. **Card-Name-Free Task (`P2` hoặc `P3` tùy kết quả R3.2.5):** Không đưa tên lá tiếng Anh/tiếng Việt vào prompt hay target của SLM → **0% lỗi dịch tên lá** (thay vì `24/280`).
2. **Sắc thái chiều ngược (`Reversed`) & counterfactual:** Bổ sung `80` mẫu cặp xuôi/ngược trực tiếp để khắc phục tỷ lệ `4/10` orientation semantic cue ở LoRA v0.1.
3. **Kiểm tra chính tả & hoàn thiện câu:** Lọc tự động các token vô nghĩa (VD: `rízim`, `tháo gân`) và đảm bảo độ dài target nằm gọn dưới `95` token (tránh cắt câu ở trần `120` token).
4. **Ngân sách sequence:** `max_input_tokens = 320`, `max_output_tokens = 120`, `max_seq_len = 512`.
