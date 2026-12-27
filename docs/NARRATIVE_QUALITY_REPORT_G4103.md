# CARTAVIA — Narrative Quality & Offline Engine V2.3 Report (G4.10.3)

- **Phiên bản Engine:** `enhanced-offline-2.3` (`NarrativeComposer.kt`)
- **Phiên bản Knowledge Base:** `2.3.0` (`TarotKnowledgeBase.kt`, `ReadingInterpretation.kt`)

---

## 1. Vá rò rỉ định danh nội bộ (P0)
- **Nguyên nhân gốc (`ContextBuilder.kt`):** `ReadingContextPacket` trước đây lưu `contradictorySignals: List<String>` chứa chuỗi thô `"QUESTION_NEGATION_WITH_BRIGHT_CARDS"` và `"SHIFTING_POLARITY"`, khiến `NarrativeComposer` ghép thẳng tên mã nội bộ vào `overallSynthesis`.
- **Khắc phục:**
  - Chuyển sang `enum class ContradictorySignal { SHIFTING_POLARITY, QUESTION_NEGATION_WITH_BRIGHT_CARDS }` trong `internalSignals`.
  - Ánh xạ tường minh trong `NarrativeComposer.renderInternalSignals(...)` sang tiếng Việt tự nhiên, bình tĩnh.
  - Bổ sung kiểm tra tự động trong [SafetyValidator.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/safety/SafetyValidator.kt) chặn mọi chuỗi dạng `ALL_CAPS_SNAKE_CASE` (`\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b`) và biến mẫu chưa thay thế (`\{[a-zA-Z0-9_]+\}`) trên tất cả trường đầu ra.

---

## 2. Chiến lược riêng cho One Card & Daily Draw (P1)
- Cả `NarrativeComposer` và `RuleBasedTarotInterpreter` đều tách nhánh riêng khi `drawnCards.size == 1`:
  - Loại bỏ hoàn toàn cụm số nhiều và thống kê vô nghĩa (`"Tổng hòa các lá bài"`, `"các vị trí đã rút"`, `"Khép lại phần đọc từng lá"`, `"Mở đầu ở vị trí"`, `"Tỷ lệ 1/1 lá Upright"`).
  - **Daily Draw** (không câu hỏi, không scenario, `GENERAL`): sử dụng giọng điệu nhẹ nhàng, súc tích, khuyến khích quan sát trong ngày và tận dụng `symbolism` của lá bài thay vì giả định người dùng hỏi về công việc hay tình cảm.
  - **Focused One Card:** liên kết trực tiếp lá bài với chủ đề đã chọn, định dạng chuẩn tên viết tắt thực thể (`IT`, `CV`, `HR`, `AI`, `UI`, `UX`, `QA`).

---

## 3. Lập luận đa lá theo từng trải bài & Lọc ngữ cảnh (P1)
- **`THREE_CARD_FLOW` (Past – Present – Future):** diễn giải mạch nền tảng quá khứ → điểm tựa hiện tại → xu hướng mở ra ở tương lai (phi định mệnh: *"không phải kết cục cố định"*), kết hợp `EnergyTrajectory`.
- **`MIND_BODY_SPIRIT` (Situation – Challenge – Advice):** đặt trọng tâm vào bối cảnh → nút thắt thử thách → hướng tiếp cận tháo gỡ trực tiếp; không áp đặt ngữ điệu dòng thời gian lên trải bài phi thời gian.
- **Lọc cứng ngữ cảnh (`ExpertRuleEngine.kt` & `OfflineContentRetriever.kt`):**
  - Bắt buộc khớp `scenario` nếu fragment có gắn `scenario` (chặn rò rỉ câu chuyện "mới tìm hiểu" vào câu hỏi tình cảm khác).
  - Lọc cứng theo `focus` cho `curatedActions` và `curatedPrompts` trước khi chấm điểm concept (chặn câu `"khi ở cạnh gia đình"` lọt vào phát triển cá nhân hoặc `"hồ sơ/dự án"` lọt vào Daily Draw).

---

## 4. Ví dụ đối chiếu tiếng Việt Trước → Sau

### Ví dụ 1 — `swords_03` (`Three of Swords`, Tình cảm, câu hỏi phủ định)
- **Trước (V2.2 + KB 2.2.0):** `"Tổng hòa các lá bài trong phiên chiêm nghiệm về Tình cảm hôm nay, Three of Swords đặt điểm tựa quan sát chính. QUESTION_NEGATION_WITH_BRIGHT_CARDS"` + `"Ba Kiếm khắc họa những bước phát triển đầu tiên và sự cộng hưởng trong tư duy minh bạch... chủ đề kiếm và quá tải."`
- **Sau (V2.3 + KB 2.3.0):** `"Đặt Three of Swords (Upright) cạnh băn khoăn về Tình cảm, trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức."` + `"Three of Swords (Upright) — Tổn thương do lời nói sắc bén, hiểu nhầm nặng hoặc chia xa; cần thời gian lắng dịu trước khi đối thoại lại. Cảm giác đau lòng hoặc đối diện sự thật khó chịu đang cần được nâng niu."`

### Ví dụ 2 — `pentacles_08` (`Eight of Pentacles`, Sự nghiệp, tìm việc IT)
- **Trước (V2.2 + KB 2.2.0):** `"...xoay quanh mối quan tâm về it, tốt nghiệp... Eight of Pentacles (Upright) — Ở khía cạnh công việc, lá bài phản ánh nhịp độ chuyển biến nhanh... chủ đề tiền và quá tải."`
- **Sau (V2.3 + KB 2.3.0):** `"Đặt Eight of Pentacles (Upright) cạnh băn khoăn về Sự nghiệp (xoay quanh IT, tốt nghiệp), trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức."` + `"Eight of Pentacles (Upright) — Thời điểm vàng để nâng cấp chuyên môn, hoàn thiện hồ sơ năng lực, luyện kỹ năng nền tảng hoặc làm sản phẩm thật chỉn chu."`

### Ví dụ 3 — `major_00` (`The Fool`, Daily Draw không câu hỏi)
- **Trước (V2.2 + KB 2.2.0):** `"Mở đầu ở vị trí Thông điệp trọng tâm, The Fool (Upright)... Tâm thế hiện tại đang soi chiếu rõ chủ đề khởi đầu mới và do dự... Tỷ lệ 1/1 lá Upright..."`
- **Sau (V2.3 + KB 2.3.0):** `"Trong nhịp sống hôm nay, lá The Fool (Upright) gợi nhắc một điểm quan sát gọn nhẹ để bạn lắng nghe cách mình phản hồi qua từng việc nhỏ. Nhân vật trẻ tuổi đứng bên rìa vách đá..."`
