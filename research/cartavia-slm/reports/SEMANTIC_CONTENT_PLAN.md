# CARTAVIA — Đặc Tả Semantic Content Plan (`v1.0.0`)

## 1. Mục tiêu kiến trúc Neuro-Symbolic Hybrid

Trong kiến trúc **Neuro-Symbolic Hybrid** của CARTAVIA:
- **Symbolic / Kotlin Knowledge & Reasoning Engine** (`TarotKnowledgeBase`, `TarotKnowledgeGraph`, `VietnameseNlpAnalyzer`, `ContextBuilder`, `ExpertRuleEngine`) giữ vai trò **nguồn sự thật ngữ nghĩa duy nhất**: xác định lá bài, chiều Upright/Reversed, ý nghĩa cốt lõi theo lĩnh vực, quan hệ giữa các lá và ràng buộc an toàn.
- **On-device SLM (nếu được triển khai ở các pha sau)** chỉ thực hiện **Data-to-Text**: chuyển `SemanticContentPlan` đã được kiểm duyệt thành một đoạn tổng hợp tiếng Việt tự nhiên, **không** tự suy diễn nghĩa lá bài hay đưa ra lời khuyên y tế/pháp lý/tài chính.
- **Enhanced Offline Engine V2.3 (`NarrativeComposer`)** luôn là mặc định production và fallback vĩnh viễn.

## 2. Cấu trúc dữ liệu Kotlin (`domain/engine/plan/`)

Các thành phần thuần Kotlin (không phụ thuộc Android framework):
- [CardSemanticPlan.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/plan/CardSemanticPlan.kt)
- [SemanticContentPlan.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/plan/SemanticContentPlan.kt)
- [SemanticContentPlanBuilder.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/plan/SemanticContentPlanBuilder.kt)
- [CompactPlanSerializer.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/plan/CompactPlanSerializer.kt)
- [SemanticPlanValidator.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/engine/plan/SemanticPlanValidator.kt)

### Tách biệt Metadata nội bộ và Input cho mô hình
- `internal_metadata` (`session_seed`, `valence_trajectory`, `average_valence`, `internal_signals`, `fallback_synthesis_vi`) chỉ tồn tại trong bản **Full JSON** phục vụ nghiên cứu và debug.
- Không bao giờ đưa dữ liệu nhật ký riêng tư (`JournalEntryEntity`) hoặc mã nội bộ (`QUESTION_NEGATION_WITH_BRIGHT_CARDS`, `SHIFTING_POLARITY`) vào prompt gửi cho mô hình.

## 3. Hai định dạng tuần tự hóa (`CompactPlanSerializer`)

### A. Full JSON Representation (`toFullJson`)
Dùng cho dataset nghiên cứu (`research/cartavia-slm/samples/semantic_plans_r1_90.json`, 90 mẫu tổng hợp) và logging đánh giá.

### B. Compact Model-Facing Representation (`toCompactPrompt`)
Tối ưu cho cửa sổ ngữ cảnh ngắn (`ctx = 512`, mục tiêu input `<= 320` tokens):

```text
TASK:VI_SYNTHESIS
FOCUS:CAREER
INTENT:DECISION
EMOTION:CALM
SPREAD:SCA
SCENARIO:Chuyển hướng nghề nghiệp
S:Eight of Cups|U|Buông bỏ điều đã hoàn thành vai trò để tìm hướng đi phù hợp hơn.
C:The Moon|R|Cảm giác mơ hồ dần lắng xuống khi bạn đối chiếu lại thực tế.
A:The Hermit|U|Lắng nghe giá trị cốt lõi trước khi đưa ra quyết định lớn.
THEME:Chuyển hướng nghề nghiệp
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```

**Bảo vệ chống cắt xén (Truncation Guard):** Khi độ dài vượt `maxBodyChars`, serializer chỉ lược bỏ dòng quan hệ `REL:` tùy chọn trước, tuyệt đối giữ nguyên thông tin vị trí trải bài, tên lá bài, chiều `U`/`R` và dòng `RULE:`.

## 4. Lớp kiểm tra ngữ nghĩa (`SemanticPlanValidator`)

Phân tách rạch ròi giữa **Hard Rejections** (buộc fallback về `NarrativeComposer V2.3`) và **Soft Warnings** (cảnh báo chất lượng biên tập):

- **Hard Rejections:**
  - `EMPTY_OUTPUT` hoặc `TRUNCATED_OR_TOO_SHORT` (`< 25` ký tự).
  - `INTERNAL_TOKEN_LEAK` (`\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b`) hoặc `UNRESOLVED_TEMPLATE_VAR` (`\{[a-zA-Z0-9_]+\}`).
  - `FORBIDDEN_FATALISTIC_PHRASE` / `EXCESSIVE_DETERMINISM`.
  - `UNEXPECTED_CARD_NAME` (mô hình bịa tên lá bài Tarot không có trong `SemanticContentPlan`).
  - `ORIENTATION_CONTRADICTION` (ghi ngược Upright/Reversed so với kế hoạch).
  - `UNSUPPORTED_OR_NON_VIETNAMESE_LANGUAGE`.
- **Soft Warnings:**
  - `MISSING_TERMINAL_PUNCTUATION`
  - `REPEATED_SENTENCE`
  - `UNSUPPORTED_PERSONAL_ASSUMPTION`
- **Không** bắt buộc đoạn tổng hợp ngắn phải nhắc lại toàn bộ tên tiếng Anh của mọi lá bài.

### Giới hạn của kiểm tra dựa trên từ khóa / Regex
`SemanticPlanValidator` chỉ là chốt chặn tất định nhẹ ở mức bề mặt từ vựng và cấu trúc; nó **không thể** chứng minh đầy đủ tính mạch lạc ngữ dụng sâu hay phát hiện mọi lỗi diễn giải tinh tế bằng biểu thức chính quy.
