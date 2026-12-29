# CARTAVIA — Release Notes (`v0.4.9-internal-beta`)

- **Phiên bản:** `0.4.9-internal-beta` (`versionCode = 2`)
- **Trạng thái:** `INTERNAL_BETA_READY` (`V3.1.1` bật trong `debug` Internal Beta; bản `release` công khai giữ nguyên `V2.3` an toàn cho tới khi hoàn tất Human Review & QA máy 4 GB).

## Điểm mới chính (G4.11 → G4.14 & R3.2.7 → R3.5)

1. **Knowledge Base V3.0 & `NarrativeComposer V3.1.1` (G4.11–G4.13):**
   - Chuẩn hóa KB V3.0 (`78` lá bài, `156` orientation meanings, `780` contextual meanings, `48` concepts, `75` relationships, `21` scenarios).
   - Khắc phục `124/156` điểm rò rỉ khái niệm tiếng Anh trong `card_symbolism.json`, thêm `ConceptDisplayMapper` và `SafetyValidator` 7 nhóm.
2. **Kích hoạt `V3.1.1` cho Internal Beta (G4.14):**
   - Thêm cờ `BuildConfig.ENABLE_V31_INTERNAL_BETA` (`true` ở `debug`, `false` ở `release`) trong `app/build.gradle.kts`.
   - `AiProviderRouter` định tuyến mặc định sang `enhanced-offline-v3.1` ở Internal Beta, fallback an toàn về `V2.3` khi thiếu/lỗi KB V3 hoặc kích hoạt `output_safety_fallback`.
   - `JournalEntryEntity` mã hóa `engineVersion` và `knowledgeBaseVersion` ngay trong cột `interpretationSourceLabel` — **0 migration Room v4**, tương thích ngược 100% nhật ký cũ.
   - Bổ sung `6` unit test định tuyến & tương thích (`G414InternalBetaRoutingTest`) và tách đường dẫn output của test khỏi file lịch sử đóng băng.
   - Kiểm chứng: `testDebugUnitTest` **`127/127` PASS**, `testReleaseUnitTest` **`84/84` PASS**, `lintDebug` & `lintVitalRelease` **PASS**, `app-release-unsigned.apk` **`7,330,112 B` (+0 B)**, `app-release.aab` **`10,068,816 B` (+0.02%)**.
3. **Bộ đánh giá mù cho con người (G4.14 & R3.5):**
   - Xuất sẵn bộ **`40` ca** (`V2.3` vs `V3.1.1`): `evaluation/reports/g4_14_human_review_packet_40.md`.
   - Xuất sẵn bộ **`110 + 6` ca** (`Cartavia-270M-VI-v0.2` vs `V3.1.1`): `research/cartavia-slm/evaluation/r3_5_human_review_packet_110.md`.
4. **Kết thúc chu trình nghiên cứu SLM `R3.2.7`–`R3.5`:**
   - Chọn `P2_semantic_only` (`R3.2.7`: `GO_P2`), tạo bộ dữ liệu sạch 800 mẫu `cartavia-sft-vi-clean-2.1.0` (`R3.3`), huấn luyện thành công `Cartavia-270M-VI-v0.2` (`R3.4`, 270 steps FP32, `eval_loss=1.328308`).
   - Quyết định cuối cùng `R3.5`: **`KEEP_KOTLIN_PRIMARY`** (`R4_GGUF_READY = NO_GO`); giữ Kotlin làm engine trọng tâm, đóng băng `v0.2` làm baseline nghiên cứu.
5. **Bảo mật & Quyền riêng tư (kế thừa G4.9+):**
   - Khóa cứng `BuildConfig.GEMINI_API_KEY = ""` trên Release, `android:allowBackup="false"`, không đóng gói GGUF/LoRA/`liblitertlm_jni.so` hay dữ liệu riêng tư vào APK/AAB.
