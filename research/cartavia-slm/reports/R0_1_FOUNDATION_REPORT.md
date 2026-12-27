# CARTAVIA — Báo Cáo Nền Tảng Ngữ Nghĩa R0.1 (`R0_1_FOUNDATION_REPORT.md`)

## 1. Tách biệt & Chuẩn hóa Định danh Trải bài (Spread Identity)

### Vấn đề phát hiện
Trước R0.1, `SpreadType.MIND_BODY_SPIRIT` trong [Spread.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/model/Spread.kt), [SpreadEngine.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/SpreadEngine.kt) và [spreads.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/assets/tarot/spreads.json) bị gán nhầm nhãn `"Situation – Challenge – Advice"` với các vị trí `Situation / Challenge / Advice`.

### Khắc phục đã triển khai
- Thêm `SpreadType.SITUATION_CHALLENGE_ADVICE` (`Situation – Challenge – Advice` / `Tình huống – Thử thách – Gợi mở`, các vị trí `Situation`, `Challenge`, `Advice`).
- Chuẩn hóa `SpreadType.MIND_BODY_SPIRIT` thành `Mind – Body – Spirit` (`Tâm trí – Thân thể – Nội tâm`, các vị trí `Mind`, `Body`, `Spirit`).
- Bảo toàn tương thích ngược với các bản ghi Room DB v4 cũ lưu enum `"MIND_BODY_SPIRIT"`.
- Tách nhánh trong [NarrativeComposer.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/enhanced/NarrativeComposer.kt) và [OfflineInterpretationEngine.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/OfflineInterpretationEngine.kt) để **không** áp dụng ngôn ngữ dòng thời gian (Quá khứ → Hiện tại → Tương lai) hay quỹ đạo năng lượng theo thời gian cho hai trải bài phi thời gian `SITUATION_CHALLENGE_ADVICE` và `MIND_BODY_SPIRIT`.
- Kiểm chứng qua `R01FoundationAndPlanTest` và `TarotKnowledgeBaseTest` (5 spreads trong `spreads.json`).

---

## 2. Khắc phục Nguyên nhân gốc `practical_action` (3.817/5) & Mở rộng Nội dung

### Nguyên nhân gốc phát hiện trong G4.10.3
1. **Rò rỉ liên lĩnh vực trong dữ liệu:** `act_career_01` (rà soát hồ sơ/dự án) có `focus: ["CAREER", "GENERAL"]`, còn `act_stb_01` (dọn bàn làm việc) có `focus: ["CAREER", "FAMILY", "GENERAL"]`, khiến trải bài Tổng quan hoặc Gia đình nhận gợi ý công việc.
2. **Thiếu metadata `scenarios` / `intents` / `applicable_cards`:** `CuratedActionSpec` và `CuratedPromptSpec` trước đây chỉ lọc theo `focus` và `concepts`, khiến các câu hỏi *cô đơn trong tình yêu* hoặc *bất đồng gia đình* không ưu tiên được hành động đúng kịch bản.
3. **Thiếu đa dạng hóa khi đồng điểm:** `OfflineContentRetriever` sắp xếp theo `id` tăng dần nên luôn chọn cùng một mục đầu bảng.

### Cải tiến đã triển khai
- Mở rộng `CuratedActionSpec` / `CuratedPromptSpec` ([TarotKnowledgeBase.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/model/TarotKnowledgeBase.kt), [TarotAssetDataSource.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/data/local/TarotAssetDataSource.kt)) thêm `scenarios`, `intents`, `applicable_cards`.
- Nâng cấp [OfflineContentRetriever.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/enhanced/OfflineContentRetriever.kt) theo 8 tầng ưu tiên:
  1. An toàn (`APPROVED`, không chứa token/biến mẫu).
  2. Tương thích `focus` nghiêm ngặt.
  3. Tương thích `scenario` (`+10` nếu khớp, `-12` nếu gắn kịch bản khác).
  4. Độ phù hợp `intent` (`+4`).
  5. Khớp `applicableCards` (`+4`/lá) & `concepts` (`+2`/concept).
  6. Ngưỡng hữu ích tối thiểu (`score >= 2`, nếu không đạt sẽ dùng gợi ý riêng của lá bài).
  7. Đa dạng hóa tất định theo `sessionSeed` trong nhóm điểm cao nhất.
  8. Loại trừ lịch sử cá nhân hóa gần đây.
- Sửa `act_career_01` (chỉ giữ `CAREER`), `act_stb_01` (bỏ `FAMILY`), mở rộng:
  - [suggested_actions_vi.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/assets/tarot/suggested_actions_vi.json): **30 → 90** mục (bao phủ đủ 19 `scenarios` và `GENERAL`, đều `APPROVED`, `reviewer_type: "AI"`, `version: "2.4.0"`).
  - [reflection_prompts_vi.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/assets/tarot/reflection_prompts_vi.json): **30 → 62** mục (`APPROVED`, `reviewer_type: "AI"`, `version: "2.4.0"`).
- Kiểm chứng không rò rỉ chéo lĩnh vực trong `R01FoundationAndPlanTest` (`love_conflict` cô đơn không nhận gợi ý hồ sơ; `GENERAL` không nhận rà soát hồ sơ; `family_disagreement` không nhận dọn bàn làm việc).
- **Lưu ý trung thực:** Một đợt đánh giá mù toàn bộ 60 ca mới sau khi mở rộng lên 90 hành động chưa được chạy lại trong phiên này; điểm `3.817/5` của G4.10.3 được giữ nguyên làm mốc tham chiếu trước sửa lỗi, còn hiệu quả thực tế sau mở rộng được xác nhận bằng unit test hồi quy `zero cross-domain leakage` và kiểm toán KB (`invalid_kg_refs = 0`, `unapproved_in_prod = 0`).

---

## 3. Dataset Mẫu Nghiên cứu (`semantic_plans_r1_90.json`)

- Xuất **90** `SemanticContentPlan` tổng hợp (dùng kịch bản giả lập tiếng Việt, không dùng dữ liệu nhật ký thật) tại [semantic_plans_r1_90.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/samples/semantic_plans_r1_90.json).
- Bao phủ đủ `DAILY_REFLECTION`, `THREE_CARD_FLOW`, `SITUATION_CHALLENGE_ADVICE`, `MIND_BODY_SPIRIT`, chiều `U`/`R`/hỗn hợp, câu hỏi phủ định, câu hỏi trống (Daily Draw) và cả 5 lĩnh vực.
