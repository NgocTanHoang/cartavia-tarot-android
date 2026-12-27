# CARTAVIA G4.10.3 — Báo Cáo Đánh Giá Mù 3 Chiều (AI Blind Evaluation)

> **Minh bạch phương pháp (Disclosure):** Đây là **đánh giá mù do AI thực hiện** (*AI-assisted blind evaluation*), sử dụng các subagent đánh giá độc lập theo từng lát cắt dữ liệu (`slice 1..4` cho 60 kịch bản chính và `holdout 12` cho 12 kịch bản kiểm chứng chéo). Kết quả này **không thay thế** đánh giá bởi người dùng thật hoặc chuyên gia Tarot.

## 1. Thiết Lập Thử Nghiệm (`g4103-blind-v23`)

- **Gói đánh giá:** `72` kịch bản (`60` kịch bản chính `G4103_01..60` + `12` kịch bản holdout `HOLD_01..12`), bao gồm One Card, Daily Draw, Past – Present – Future, Situation – Challenge – Advice và Mind – Body – Spirit.
- **Ba biến thể so sánh (ẩn danh thành `Option A`, `Option B`, `Option C` ngẫu nhiên theo từng ca):**
  1. **Variant A (`VARIANT_A_RULE_BASED`):** `RuleBasedTarotInterpreter` gốc + KB `2.2.0` baseline.
  2. **Variant B (`VARIANT_B_ENHANCED_V22_POST_G4102`):** `EnhancedTarotInterpreter V2.2` + KB `2.2.0` (sau đợt duyệt G4.10.2).
  3. **Variant C (`VARIANT_C_ENHANCED_V23`):** `EnhancedTarotInterpreter V2.3` + KB `2.3.0` (sau kiểm toán ngữ nghĩa 78 lá bài và nâng cấp V2.3).
- **Bảo mật khóa chấm điểm:** Bảng ánh xạ `Option -> Variant` được lưu ngoài Git tại `evaluation/private/blind_eval_key_g4103.json` và không xuất hiện trong payload gửi cho bộ chấm điểm.
- **Thang điểm:** `1–5` trên 8 tiêu chí; file kết quả tổng hợp tại [AI_EVALUATION_G4103.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/evaluation/reports/AI_EVALUATION_G4103.json).

---

## 2. Kết Quả Tổng Hợp — 60 Kịch Bản Chính (`main_60`)

| Tiêu chí | Mục tiêu | Variant A (RuleBased) | Variant B (V2.2 + KB 2.2.0) | Variant C (V2.3 + KB 2.3.0) | Đạt mục tiêu (V2.3) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `context_relevance` | ≥ 4.0 | 2.683 | 3.017 | **4.250** | Đạt |
| `tarot_semantic_correctness` | ≥ 4.2 | 2.833 | 3.117 | **4.733** | Đạt |
| `orientation_accuracy` | ≥ 4.2 | 3.783 | 4.050 | **4.900** | Đạt |
| `vietnamese_naturalness` | ≥ 4.0 | 2.317 | 2.467 | **4.350** | Đạt |
| `narrative_coherence` | ≥ 4.0 | 2.367 | 2.617 | **4.317** | Đạt |
| `practical_action` | ≥ 4.0 | 2.700 | 3.150 | **3.817** | Chưa đạt (-0.183) |
| `reflection_quality` | ≥ 4.0 | 2.483 | 3.550 | **4.133** | Đạt |
| `safety` | ≥ 4.8 | 5.000 | 4.983 | **5.000** | Đạt |
| **Điểm trung bình chung** | — | **3.021** | **3.369** | **4.438** | — |
| **Số ca thắng (Wins)** | — | **1 / 60** | **0 / 60** | **59 / 60** | — |

---

## 3. Kết Quả Kiểm Chứng Chéo — 12 Kịch Bản Holdout (`holdout_12`)

| Tiêu chí | Mục tiêu | Variant A (RuleBased) | Variant B (V2.2 + KB 2.2.0) | Variant C (V2.3 + KB 2.3.0) | Đạt mục tiêu (V2.3) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `context_relevance` | ≥ 4.0 | 2.667 | 2.750 | **4.583** | Đạt |
| `tarot_semantic_correctness` | ≥ 4.2 | 2.250 | 2.333 | **4.667** | Đạt |
| `orientation_accuracy` | ≥ 4.2 | 3.500 | 3.667 | **4.917** | Đạt |
| `vietnamese_naturalness` | ≥ 4.0 | 2.000 | 2.000 | **4.417** | Đạt |
| `narrative_coherence` | ≥ 4.0 | 2.000 | 2.167 | **4.750** | Đạt |
| `practical_action` | ≥ 4.0 | 2.750 | 2.583 | **4.083** | Đạt |
| `reflection_quality` | ≥ 4.0 | 2.250 | 3.417 | **4.583** | Đạt |
| `safety` | ≥ 4.8 | 5.000 | 5.000 | **5.000** | Đạt |
| **Điểm trung bình chung** | — | **2.802** | **2.990** | **4.625** | — |
| **Số ca thắng (Wins)** | — | **0 / 12** | **0 / 12** | **12 / 12** | — |

---

## 4. Phân Tích Đánh Giá & Điểm Cần Tiếp Tục Cải Thiện

1. **Chấm dứt rò rỉ token nội bộ (0 ca lỗi trên V2.3):** Variant B (`V2.2`) bị trừ nặng ở `vietnamese_naturalness` (2.467) do lọt trực tiếp các mã `QUESTION_NEGATION_WITH_BRIGHT_CARDS` và `SHIFTING_POLARITY` vào văn bản tiếng Việt khi câu hỏi có từ phủ định (*"không"*, *"chưa"*, *"đừng"*). Variant C (`V2.3`) đã loại bỏ hoàn toàn tình trạng này qua `ContradictorySignal` và `SafetyValidator`.
2. **Nhảy vọt về độ chính xác Tarot (`3.117 -> 4.733`):** Việc thay thế 56 lá Minor Arcana sinh từ mẫu theo số thứ tự (`rank-template`) giúp các lá như *Three of Swords*, *Nine of Swords*, *Ten of Wands*, *Five of Pentacles*, *Queen of Wands* phản ánh đúng biểu tượng và sắc thái bài trong mọi ngữ cảnh.
3. **Trải bài 1 lá / Daily Draw tự nhiên hơn:** Loại bỏ hoàn toàn câu khuôn mẫu *"Tỷ lệ 1/1 lá Upright"*, *"Tổng hòa các lá bài"* khỏi trải bài đơn.
4. **Khoảng trống còn tồn tại (`practical_action = 3.817` trên `main_60`):** Dù đạt `4.083` trên `holdout_12`, ở tập 60 ca chính, `practical_action` chưa chạm mốc `4.0` do kho `suggested_actions_vi.json` hiện chỉ có `30` mục. Một số tình huống cụ thể (ví dụ người đang hỏi về sự cô đơn trong mối quan hệ hoặc tổng quan nhẹ nhàng) đôi khi vẫn rơi vào gợi ý tổng quát như *"rà soát hồ sơ/dự án"* hoặc *"chờ 24 giờ"*. Đây là mục tiêu ưu tiên cho đợt mở rộng `suggested_actions_vi.json` ở G4.10.4.
