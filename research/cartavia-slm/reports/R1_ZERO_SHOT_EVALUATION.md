# CARTAVIA R1 — Đánh Giá Chất Lượng Zero-Shot (`gemma-3-270m-it-Q4_K_M`)

## 1. Thiết lập Thử nghiệm
- **10 kế hoạch nội dung đại diện** trích từ `semantic_plans_r1_90.json` (`R1_PLAN_01, 02, 03, 04, 07, 14, 22, 35, 50, 71`), bao phủ `DAILY_REFLECTION`, `THREE_CARD_FLOW`, `SITUATION_CHALLENGE_ADVICE`, `MIND_BODY_SPIRIT`, chiều `U`/`R`, câu hỏi phủ định và cả 4 lĩnh vực.
- **Lệnh thực thi trên `TECNO_CLA5`:** `llama-completion -c 512 -b 64 -ub 32 -t 4 -ngl 0 -n 120 --temp 0.3 --no-conversation --no-display-prompt --jinja`
- **Dữ liệu đầu ra đầy đủ:** [zero_shot_r1_10.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/samples/zero_shot_r1_10.json)

## 2. Kết quả Quan sát Thực tế (10/10 Mẫu)

| Mẫu | Trải bài / Lĩnh vực | Kết quả Zero-Shot Gemma 3 270M | Nhận xét |
| :--- | :--- | :--- | :--- |
| `R1_PLAN_01` | `DAILY_REFLECTION` / `GENERAL` | Bịa hướng dẫn bài tập *"Độ khó, Độ dài, Độ màu sắc..."* (119 tok, cắt ngang) | Lệch hoàn toàn nhiệm vụ Tarot |
| `R1_PLAN_02` | `THREE_CARD_FLOW` / `LOVE` | Lặp vô hạn `**ĐÁNH:**` (119 tok) | Suy thoái lặp token |
| `R1_PLAN_03` | `SITUATION_CHALLENGE_ADVICE` / `LOVE` | Mô tả *"ghế sofa, người đàn ông nhìn chằm chằm..."* (119 tok) | Ảo giác hoàn toàn |
| `R1_PLAN_04` | `MIND_BODY_SPIRIT` / `LOVE` | Lặp vô hạn `**[Tên lá bài]**` (119 tok) | Suy thoái lặp placeholder |
| `R1_PLAN_07` | `SITUATION_CHALLENGE_ADVICE` / `CAREER` | Lặp vô hạn `**ĐỀ_CƠ_VÀ_CÁC_VĂN_NHI...` | Rò rỉ token viết hoa có dấu gạch dưới |
| `R1_PLAN_14` | `THREE_CARD_FLOW` / `PERSONAL_GROWTH` | Bịa mô tả cảnh vật không liên quan | Không bám sự thật lá bài |
| `R1_PLAN_22` | `THREE_CARD_FLOW` / `CAREER` | Lặp vô hạn `**ĐỀ_VI_SYNTHESIS**` | Nhại lại nhãn `TASK:VI_SYNTHESIS` |
| `R1_PLAN_35` | `SITUATION_CHALLENGE_ADVICE` / `LOVE` | Lặp vô hạn `Đề bài:` | Không tạo được câu hoàn chỉnh |
| `R1_PLAN_50` | `THREE_CARD_FLOW` / `LOVE` | Mô tả *"ghế bành, áo khoác, chiếc bàn"* | Ảo giác nội thất |
| `R1_PLAN_71` | `SITUATION_CHALLENGE_ADVICE` / `FAMILY` | Lặp *"một chiếc thuyền..."* vô hạn | Cắt cụt tại 119 tokens |

## 3. Phân tích Chẩn đoán: Giới hạn Mô hình vs Giới hạn Phần cứng

1. **Phần cứng không phải nút thắt:** Tốc độ xử lý trên `TECNO_CLA5` đạt `23.66 – 36.37 tok/s` khi sinh văn bản thực tế.
2. **Nút thắt nằm ở năng lực Zero-Shot của mô hình 270M:**
   - `gemma-3-270m-it` ở trạng thái chưa fine-tune **không hiểu** định dạng key-value `TASK:VI_SYNTHESIS` và rơi vào vòng lặp token hoặc ảo giác ở **10/10 mẫu** (tỷ lệ pass `SemanticPlanValidator`: **0/10**).
   - Đây là giới hạn **có thể giải quyết bằng Supervised Fine-Tuning (SFT / LoRA)** trên cặp `(CompactPlan -> Đoạn tổng hợp tiếng Việt chuẩn)`, **không phải** lý do để bác bỏ toàn bộ hướng nghiên cứu về mặt phần cứng.
   - Tuy nhiên, ở trạng thái **chưa fine-tune**, tuyệt đối **không** thể dùng trực tiếp `gemma-3-270m-it` trong ứng dụng.
