# G4.14 — Internal Beta Activation (`NarrativeComposer V3.1.1`)

- **Nhánh:** `research/cartavia-slm-gemma270m`
- **Mục tiêu:** Bật **`NarrativeComposer V3.1.1`** + **`KnowledgeBase V3.0.0`** mặc định trong bản build nội bộ (`debug` / Internal Beta), **giữ nguyên `EnhancedTarotInterpreter V2.3`** làm mặc định trên bản `release` công khai cho tới khi có kết quả Human Review thực tế.

## 1. Thay đổi mã nguồn (tối thiểu, an toàn)

| Tệp | Thay đổi |
|---|---|
| `app/build.gradle.kts` | Thêm `buildConfigField("boolean", "ENABLE_V31_INTERNAL_BETA", ...)` (`true` ở `debug`, `false` ở `release`). |
| `app/src/main/java/com/cartavia/app/domain/engine/AiProviderRouter.kt` | Đặt `preferV31InDebug = BuildConfig.ENABLE_V31_INTERNAL_BETA`; bổ sung reset `selectedComposer = "RuleBasedTarotInterpreter"` khi kích hoạt `output_safety_fallback`; giữ nguyên kiểm tra `InputSafetyResult.CrisisIntercepted` trước mọi xử lý và `lastDiagnostic` không bao giờ ghi câu hỏi/nhật ký người dùng. |
| `app/src/main/java/com/cartavia/app/core/database/JournalEntryEntity.kt` | Bổ sung `encodeSourceMetadata`, `parseDisplayLabel`, `parseEngineVersion`, `parseKnowledgeBaseVersion` để lưu phiên bản engine & KB thực tế trong cột `interpretationSourceLabel` **không cần migration Room**. |
| `app/src/main/java/com/cartavia/app/presentation/reading/ReadingViewModel.kt` | Ghi đầy đủ `engineSourceLabel`, `interpreterVersion`, `knowledgeBaseVersion` khi lưu nhật ký. |
| `app/src/main/java/com/cartavia/app/presentation/journal/JournalDetailScreen.kt` | Hiển thị `currentEntry.displaySourceLabel` (giữ badge biên tập sạch, tương thích ngược bản ghi cũ). |
| `app/src/test/java/com/cartavia/app/domain/v3/KnowledgeBaseV3AndEngineTest.kt` | Chuyển đường dẫn xuất báo cáo JVM/G4.12 sang `research/cartavia-slm/generated/g4_12/` để không ghi đè file lịch sử đóng băng. |
| `app/src/test/java/com/cartavia/app/domain/engine/G414InternalBetaRoutingTest.kt` | Thêm `6` unit test mới kiểm chứng cờ `BuildConfig`, định tuyến `V3.1.1` ở internal beta, giữ `V2.3` ở release, fallback an toàn khi thiếu KB V3, chặn khủng hoảng trước `V3.1.1`, và tương thích ngược `JournalEntryEntity`. |

## 2. Kết quả kiểm thử & artifact thực tế (`MEASURED`)

- `testDebugUnitTest`: **`127/127 PASS`** (`35` file, `0` fail, `0` error, `0` skip)
- `testReleaseUnitTest`: **`84/84 PASS`** (`30` file, `0` fail, `0` error, `0` skip)
- `assembleDebug`, `assembleRelease`, `bundleRelease`, `lintDebug`, `lintVitalRelease`, `minifyReleaseWithR8`: **`BUILD SUCCESSFUL`** (`127` Gradle tasks)
- `app-release-unsigned.apk`: **`7,330,112` bytes** (**`+0 bytes`** so với baseline `7,330,112`), `234` entries, **`0` forbidden entries**
- `app-release.aab`: **`10,068,816` bytes** (`+2,347 bytes` / `+0.02%` so với baseline `10,066,469`), `241` entries, **`0` forbidden entries**
- `validate_kb_v3.py --mode full`: **`0` lỗi, `0` cảnh báo, `24/24` neg, `0/20` FP, `passed: true`**
- `audit_knowledge_base.py`: **`invalid_kg_refs: 0, missing_metadata: 0, unapproved_in_prod: 0`**
- `validate_tarot_assets.py`: **`29/78` WebP pairs, `78` manifest entries**
- `test_studio_integrity.mjs`: **`leakage_hits: 0, PASS`**

## 3. Bộ Đánh giá Mù cho Người chấm (40 ca)

- Tệp dành cho người chấm (đã ẩn danh hoàn toàn, xáo trộn `A/B` ngẫu nhiên):
  - `evaluation/reports/g4_14_human_review_packet_40.json` (`sha256[:16] = c75b2668d19cf17a`)
  - `evaluation/reports/g4_14_human_review_packet_40.md`
- Đáp án tách riêng ngoài Git công khai: `evaluation/private/g4_14_human_review_key_40.json`
- Cân bằng vị trí `A`: `V3.1.1 = 24`, `V2.3 = 16`, **`leak_hits = 0`**
- Trạng thái: **`PENDING_HUMAN_REVIEW`**
