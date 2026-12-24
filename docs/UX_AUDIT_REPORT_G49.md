# CARTAVIA — End-to-End Android UX Audit Report (G4.9.6)

## 1. Phạm vi Kiểm toán (14 Màn hình Production)
Đã kiểm tra mã nguồn và cấu trúc responsive/inset/theme/accessibility của toàn bộ 14 màn hình:
`LegalDisclaimerScreen`, `HomeScreen`, `LibraryScreen`, `CardDetailScreen`, `SpreadSelectionScreen`, `QuestionInputScreen`, `PauseAndBreatheScreen`, `ShuffleAndDrawScreen`, `CardRevealScreen`, `ReadingResultScreen`, `JournalScreen`, `JournalDetailScreen`, `SettingsScreen`, `CrisisSupportScreen`.

Kiểm thử tự động Robolectric Compose bổ sung tại [UxAuditResponsiveVerificationTest.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/testDebug/java/com/cartavia/app/ui/UxAuditResponsiveVerificationTest.kt) qua các độ rộng `320dp`, `360dp`, `393dp`, `412dp`, `600dp` và `fontScale` `1.0x`, `1.3x`, `1.5x`, `2.0x` trên cả hai theme (`Warm Obsidian` và `Florentine Vellum`).

---

## 2. Phân loại Phát hiện (Categorized UX Findings)

### Critical (0)
- Không phát hiện lỗi crash, kẹt điều hướng, mất nút CTA hoặc chồng lấn không thể thao tác.

### Major (1 — Đã khắc phục trong G4.9.6)
- **[FIXED] `CrisisSupportScreen.kt` thiếu `statusBarsPadding()` và `navigationBarsPadding()`:** Trên Android 15 edge-to-edge (`targetSdk = 35`), tiêu đề trên cùng và nút quay lại ở đáy có nguy cơ sát mép system bar ở `320dp` / `fontScale = 2.0x`. Đã bổ sung `statusBarsPadding().navigationBarsPadding()` vào `Column` cuộn.

### Minor (2 — Ghi nhận theo dõi)
- **Fallback minh họa Minor Arcana (`56/78` lá):** Trong `LibraryScreen`, `CardDetailScreen` và `ReadingResultScreen`, 56 lá Minor Arcana hiển thị khung chữ biên tập thay cho tranh WebP cho đến khi artwork được duyệt. Đã xác nhận không gây crash hay vỡ layout.
- **Một số hàng badge/chip dài ở `320dp` + `fontScale = 2.0x`:** Cần tiếp tục kiểm tra thị giác trực tiếp trên màn hình nhỏ thực tế.

### Cosmetic (1)
- Khoảng trống đáy của một số màn hình phụ thuộc `CartaviaBottomDock` thay đổi nhẹ theo thanh điều hướng cử chỉ của từng OEM Android.

### Pending Physical Verification
- Kiểm tra TalkBack đọc trọn vẹn luồng *The Reading* (trải bài -> lật bài -> kết quả -> lưu *The Journal*) trên thiết bị `4 GB RAM` vật lý (`BLOCKED_DEVICE_UNAVAILABLE`).
- Kiểm tra cuộn và `fontScale = 2.0x` trực tiếp trên màn hình `<= 360dp` thực tế.
