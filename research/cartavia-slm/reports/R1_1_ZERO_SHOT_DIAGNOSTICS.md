# CARTAVIA R1.1 — Chẩn Đoán Zero-Shot (`R1_1_ZERO_SHOT_DIAGNOSTICS.md`)

## 1. Mục tiêu & Thiết lập Chẩn đoán

Điều tra nguyên nhân kết quả `0/10` ở R1 trên `gemma-3-270m-it-Q4_K_M.gguf` (`TECNO_CLA5`, CPU-only, `c=512, b=64, ub=32, t=4, ngl=0`).
Thử nghiệm `5` mẫu đa dạng (`R1_PLAN_01, 02, 07, 14, 71`) × `3` chiến lược prompt (`A_COMPACT`, `B_NATURAL_VI`, `C_ONE_SHOT`) × `2` chế độ giải mã (`GREEDY_RP11`: `temp=0.0, repeat-penalty=1.1`; `LOWTEMP_RP11`: `temp=0.3, top-p=0.9, repeat-penalty=1.1`) sử dụng `-cnv -st --jinja --simple-io`.
Dữ liệu đầy đủ: [R1_1_ZERO_SHOT_DIAGNOSTICS.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/R1_1_ZERO_SHOT_DIAGNOSTICS.json).

---

## 2. Kết quả So sánh Prompt & Cấu hình

| Chiến lược Prompt | Chế độ `llama-completion` | Hiện tượng quan sát thực tế | Đánh giá |
| :--- | :--- | :--- | :--- |
| **R1 cũ (`A_COMPACT`)** | `--no-conversation --jinja` (`repeat-penalty=1.0`) | Lặp vô hạn `**ĐỀ_VỀ_THIẾ_TÁT**` hoặc `**ĐÁNH:**` | Lỗi **cấu hình inference** (thiếu `-cnv -st` và `repeat-penalty`) |
| **A (`A_COMPACT`)** | `-cnv -st --jinja --simple-io` (`rp=1.1`) | Xuất `[end of text]` (0 tokens sinh) ở **10/10** lượt | Mô hình 270M chưa được huấn luyện định dạng `TASK:VI_SYNTHESIS` nên dừng ngay ở EOS |
| **B (`B_NATURAL_VI`)** | `-cnv -st --jinja --simple-io` (`rp=1.1`) | Sinh đủ `119` tokens tiếng Việt chuẩn UTF-8, **nhưng** chào hỏi kiểu chatbot (*"Chào mừng bạn đến với..."*), làm lộ `THREE_CARD_FLOW` và bỏ qua nội dung lá bài | Lỗi **năng lực zero-shot của 270M** (không bám sự thật đầu vào, không giữ cấu trúc 1 đoạn) |
| **C (`C_ONE_SHOT`)** | `-cnv -st --jinja --simple-io` (`rp=1.1`) | Khen ngược lại ví dụ (*"Tuyệt vời! Đây là một đoạn tổng hợp rất tốt..."*), lặp lại `**TASK:**`, hoặc chép nguyên văn *The Hermit* từ ví dụ vào trải bài Gia đình (`R1_PLAN_71`) | Lỗi **năng lực in-context learning của 270M** |

---

## 3. Phân định Nguyên nhân Gốc

1. **Cấu hình inference (đã sửa):** Thiếu `-cnv -st` và `--repeat-penalty 1.1` khiến R1 rơi vào vòng lặp token `**ĐÁNH:**` / `**ĐỀ_...**`.
2. **UTF-8 & Tokenizer:** Hoạt động bình thường (`has_vi_diacritics = true`, không lỗi mã hóa UTF-8).
3. **SemanticPlanValidator:** **0 false positive** — bộ kiểm tra đã chặn đúng mọi ca rò rỉ `THREE_CARD_FLOW`, `**TASK:**` và ảo giác lá bài không có trong kế hoạch.
4. **Kết luận cốt lõi:** Ngay cả khi sửa đúng chat template và repeat penalty, `gemma-3-270m-it` ở trạng thái chưa fine-tune **không đủ khả năng** thực hiện Data-to-Text từ `SemanticContentPlan` bằng zero-shot hay one-shot. Do đó **Supervised Fine-Tuning (SFT + LoRA)** ở R2/R3 là điều kiện bắt buộc để đánh giá chất lượng mô hình 270M.
