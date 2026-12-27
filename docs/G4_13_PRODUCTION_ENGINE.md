# CARTAVIA — G4.13 Production Offline Interpretation Engine (`V3.1.1`)

Tài liệu này ghi nhận kiến trúc triển khai thực tế của nhánh nâng cấp **`EnhancedTarotInterpreterV31`** (`NarrativeComposerV31` + `Knowledge Base V3.0`) trong G4.13.

---

## 1. Luồng định tuyến thực tế (`AiProviderRouter.kt`)

- `CartaviaBindingsModule.bindReadingInterpreter` → `AiProviderRouter` → `ReadingViewModel.kt:225` (`routeAndInterpret`).
- **Mặc định Release hiện tại:** Giữ `EnhancedTarotInterpreter` (`V2.3`) làm mặc định an toàn trong release cho tới khi hoàn tất kiểm định người thật (`human evaluation`) và kiểm chứng thiết bị vật lý `4 GB` RAM.
- **Controlled Rollout Hook (G4.13.1):**
  - `KnowledgeBaseV3Provider` nạp lười (lazy), cache trong bộ nhớ, trả `null` an toàn nếu lỗi JSON/asset (không crash).
  - `AiProviderRouter` tiêm `@Inject lateinit var v31Interpreter: EnhancedTarotInterpreterV31` và `@Inject lateinit var kbV3Provider: KnowledgeBaseV3Provider` (bảo toàn constructor 11 tham số cũ cho unit tests).
  - Cờ `preferV31InDebug: Boolean = false` cho phép bật thử `V3.1.1` trong bản debug mà không đổi hành vi release.
  - `lastDiagnostic: OfflineEngineDiagnostic?` chỉ ghi metadata debug (không bao giờ lưu câu hỏi gốc hay nội dung nhật ký).

## 2. Thành phần mới của `V3.1.1`

| File | Vai trò |
|---|---|
| `data/local/v3/KnowledgeBaseV3Provider.kt` | Nạp & cache an toàn `assets/tarot/v3/*.json` |
| `domain/engine/v3/ConceptDisplayMapper.kt` | Ánh xạ `48/48` concept sang nhãn tiếng Việt chuẩn (`drainMissingDiagnostics()`, `findLeakedIdentifiers()`) |
| `domain/engine/v3/NarrativeComposerV31.kt` | Bộ tổng hợp văn bản tất định Kotlin (`V3.1.1`): sửa hoàn toàn `shortClause` cắt câu, chuẩn hóa câu theo từng loại trải bài (`One Card`, `PPF`, `SCA`, `MBS`), từ chuyển ý hợp ngữ cảnh |
| `domain/engine/v3/EnhancedTarotInterpreterV31.kt` | Wrapper tích hợp `SafetyValidator` + fallback về `RuleBasedTarotInterpreter` |

*Lưu ý:* `NarrativeComposerV3.kt` (`V3.0`) được giữ nguyên đóng băng làm baseline đối chiếu.

## 3. Vá dữ liệu tri thức & Safety Validator

- **`card_symbolism.json`:** Việt hóa toàn bộ **`124/156`** bản ghi rò rỉ nhãn concept tiếng Anh (`0` còn lại); đồng bộ `tools/migrate_knowledge_base_v3.py`.
- **`SafetyValidator.kt`:** Bổ sung `ValidationCategory` (7 nhóm), `ValidationSeverity`, `ValidationFinding`, `StructuredValidationResult`, `validateStructured(...)`; phân biệt chính xác mệnh lệnh cưỡng chế/định mệnh (`HARD_REJECT`) với câu mô tả/phủ định hợp lệ (`"đòi hỏi bạn phải..."`, `"nỗi lo về những điều không thể tránh khỏi..."`).

## 4. Tóm tắt số liệu kiểm chứng

- `validate_kb_v3.py --mode full`: **`0` lỗi, `0` cảnh báo, `24/24` negative controls, `0/20` FP**.
- `78 × 2 × 5 = 780` tổ hợp (`NarrativeComposerV31AndSafetyTest`): **`0` token leak, `0` English concept leak, `100%` pass `OutputSafetyValidator`**.
- JVM (`200` ca): `V2.3` P50 `2.35 ms` / P95 `6.41 ms`; `V3.0` P50 `10.26 ms` / P95 `21.05 ms`; **`V3.1.1` P50 `10.61 ms` / P95 `20.48 ms`**.
- Chấm mù 60 ca (`AI_EVALUATOR`, human `PENDING`): **`V3.1.1 = 25.867/35`** vs `V3.0 = 20.467/35` (`53/2/5`) vs `V2.3 = 18.475/35` (`58/1/1`).
