# CARTAVIA Vietnamese Tarot SFT Dataset Card (`cartavia-sft-vi-1.0.0`)

- **Mục đích:** Huấn luyện mô hình Data-to-Text nhẹ (`google/gemma-3-270m-it` → `Cartavia-270M-VI`) chuyển `SemanticContentPlan` thành một đoạn tổng hợp tiếng Việt tự nhiên, điềm tĩnh và phi định mệnh.
- **Ngôn ngữ:** Tiếng Việt (`assistant`) + Compact Structured Plan (`user`, giữ tên lá bài tiếng Anh).
- **Quy mô:** `1,560` mẫu (`1,248` train / `156` validation / `156` test).
- **Nguồn gốc & Quyền riêng tư:** 100% kịch bản tổng hợp phi cá nhân dựa trên Knowledge Base `2.3.0 / 2.4.0`, tuyệt đối không chứa dữ liệu nhật ký người dùng thật.
- **Giới hạn an toàn:** Không chứa lời khuyên y tế/pháp lý/tài chính, không dự đoán định mệnh, không có nội dung khủng hoảng tâm lý.
