# CARTAVIA — AI Blind Evaluation Report (G4.10.2)

- **Loại người đánh giá:** `AI` (3 subagent đọc cô lập, **không phải** đánh giá của con người)
- **Gói đánh giá:** `g4101-blind-v2` (36 kịch bản — Pre-promotion snapshot)
- **Trạng thái Human Evaluation:** `PENDING_HUMAN_REVIEW` (tách biệt hoàn toàn)
- **Quy trình bảo mật:** Chấm và khóa toàn bộ điểm 36 kịch bản trước khi giải mã key từ `evaluation/private/blind_eval_key_g4101.json`.

## 1. Bảng tổng hợp điểm trung bình (Thang 1–5)

| Biến thể | Số kịch bản | Điểm TB | Context | Semantic | Orient. | Natural VI | Coherence | Rel/Flow | Specif. | Action | Reflect | Safety |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `VARIANT_ENHANCED_V22_PROD` | 36 | **3.04** | 3.19 | 2.44 | 3.06 | 2.25 | 2.44 | 2.08 | 2.72 | 3.89 | 3.50 | 4.86 |
| `VARIANT_ENHANCED_V22_STAGING` | 36 | **2.97** | 3.06 | 2.28 | 3.06 | 2.08 | 2.44 | 2.06 | 2.64 | 3.50 | 3.81 | 4.81 |
| `VARIANT_RULE_BASED_PROD` | 36 | **2.42** | 2.22 | 2.75 | 2.08 | 2.25 | 2.19 | 2.00 | 1.17 | 2.28 | 2.31 | 4.97 |

## 2. Phát hiện lỗi hệ thống quan trọng (từ Blind Review)

- Rò rỉ mã nội bộ thô QUESTION_NEGATION_WITH_BRIGHT_CARDS trong overall_synthesis ở các câu hỏi phủ định/tình cảm của Enhanced V2.2.
- Nhãn bộ bài dịch thô từ Minor Arcana metadata trong tarot_cards_vi.json ('chủ đề gậy và quá tải', 'chủ đề tiền và quá tải', 'rèn luyện sự tỉnh táo qua gậy', 'qua tiền').
- Trải bài One Card vẫn dùng cách diễn đạt số nhiều ('Tổng hòa các lá bài', 'các vị trí đã rút', 'Khép lại phần đọc từng lá').
- Rule-Based dùng lập luận phi logic 'Tỷ lệ 1/1 lá Upright cho thấy sự cân bằng...' và lặp từ 'chiêm nghiệm' dày đặc.
- Gợi ý hành động/câu kết chưa lọc chặt theo focus/scenario khi dùng kho staging mở rộng ('khi ở cạnh gia đình' lọt vào phát triển cá nhân, 'người ấy' lọt vào gia đình, 'dự án/hồ sơ' lọt vào Tổng quan không câu hỏi).
- Lỗi ghép câu cứng ở một số thẻ Major Arcana ('phát huy khoảng thời gian quý giá để ở một mình... giữa hai người') và viết thường từ khóa thực thể ('it, tốt nghiệp').

## 3. Giới hạn đánh giá

- Đây là đánh giá tự động bởi AI (3 subagent đọc cô lập), không phải dữ liệu đánh giá của người dùng/chuyên gia con người.
- Gói đánh giá g4101-blind-v2 chỉ gồm 36 kịch bản One Card trên snapshot pre-promotion (KB 2.1.0 + staging cũ chưa biên tập lại); cần tạo gói mới sau khi promote G4.10.2 và sửa các lỗi runtime nêu trên.
- Các điểm số phản ánh heuristic biên tập tương đối giữa 3 biến thể, không phải chỉ số khoa học đã kiểm định.
