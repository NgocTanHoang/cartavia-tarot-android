# CARTAVIA — Internal Beta Guide (v0.4.9-internal-beta)

## 1. Mục tiêu Đợt Thử nghiệm Nội bộ
Xác minh độ ổn định, trải nghiệm đọc tiếng Việt, khả năng hoạt động hoàn toàn offline, và hành vi quyền riêng tư của bản **G4.9 Internal Beta** (`applicationId = com.cartavia.app`, `versionCode = 2`, `versionName = "0.4.9-internal-beta"`).

---

## 2. Yêu cầu Cài đặt & Chiến lược Bảo toàn Dữ liệu
- **Kênh cài đặt:** ADB hoặc tệp APK nội bộ ký bằng khóa thử nghiệm nội bộ (không phát hành công khai lên Google Play).
- **Bảo toàn dữ liệu Room v4 & DataStore:** Giữ nguyên `applicationId = com.cartavia.app` và lược đồ `CartaviaDatabase` v4; không dùng destructive migration.
- **Lưu ý chữ ký:** Nếu cài bản Release ký bằng keystore nội bộ khác với Debug keystore trước đó, cần gỡ bản Debug trước khi cài hoặc dùng cùng keystore thử nghiệm nội bộ.

---

## 3. Quy tắc Riêng tư Khi Thử nghiệm
- Không thu thập tự động nội dung câu hỏi cá nhân hoặc nhật ký *The Journal* trong báo cáo lỗi.
- Khi gửi phản hồi, người thử nghiệm chỉ mô tả bước tái hiện và màn hình gặp lỗi; không cần đính kèm nội dung câu hỏi riêng tư.

---

## 4. Mẫu Báo cáo Phản hồi (Feedback Template)

```markdown
- Device model:
- Android version:
- RAM:
- Theme (Warm Obsidian / Florentine Vellum):
- Reproduction steps:
- Expected behavior:
- Actual behavior:
- Screenshot availability (Yes/No):
- Severity (Critical / Major / Minor / Cosmetic):
- Interpretation quality feedback (Optional):
```
