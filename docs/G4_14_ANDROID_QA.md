# G4.14 — Báo cáo QA Android & Tương thích Thiết bị

## 1. Kiểm thử tự động (JVM / Robolectric)

- Toàn bộ `127/127` debug unit test và `84/84` release unit test **PASS** (`0` hồi quy).
- Các luồng đã được xác minh tự động:
  - Cờ `BuildConfig.ENABLE_V31_INTERNAL_BETA == BuildConfig.DEBUG` (`false` ở release).
  - Internal Beta (`isDebugBuild = true`) tự động chọn `enhanced-offline-v3.1` (`KB 3.0.0`), ghi `OfflineEngineDiagnostic` không chứa câu hỏi/nhật ký cá nhân.
  - Public Release (`isDebugBuild = false`) giữ nguyên `NarrativeComposer V2.3`.
  - Thiếu/lỗi `KnowledgeBaseV3` fallback an toàn về `V2.3` với `fallbackReason = kb_v3_load_failed:*`.
  - Từ khóa khủng hoảng bị chặn ở lớp `SafetyValidator` trước `V3.1.1`.
  - `JournalEntryEntity` bảo toàn `engineVersion` và `knowledgeBaseVersion` mà không cần migration Room v4, tương thích ngược hoàn toàn với bản ghi cũ (`"Chế độ Offline"`).
  - Không tải Local SLM khi khởi động; không gọi mạng trong chế độ `AUTO` / `OFFLINE_RULES`.

## 2. Thiết bị vật lý

- Thiết bị đã kết nối ở đầu phiên: **`TECNO CLA5`**, Android `16`, `MemTotal = 7,870,028 kB` (`7,685.6 MB` RAM vật lý).
- **Trạng thái cài đặt cuối phiên:** Kết nối wireless ADB (`_adb-tls-connect._tcp`) đã ngắt trước bước `adb install -r app-debug.apk`, nên kiểm thử giao diện trực tiếp bản G4.14 mới trên thiết bị được đánh dấu **`PENDING`** (không giả lập kết quả).
- **Lưu ý 4 GB RAM:** Không có thiết bị vật lý `4 GB` RAM → **`ANDROID_4GB_VERIFIED = PENDING`**.

## 3. Hạng mục còn lại trước khi mở `V3.1.1` cho Public Release

1. Kết nối lại `TECNO CLA5` qua ADB/USB để cài `app-debug.apk` và chụp kiểm chứng màn hình `V3.1.1` + `JournalDetailScreen`.
2. Thực hiện chấm mù trên bộ 40 ca (`evaluation/reports/g4_14_human_review_packet_40.md`) với người dùng/biên tập viên thực tế.
3. Kiểm thử thực tế trên thiết bị Android `4 GB` RAM trước khi thay đổi mặc định `release`.
