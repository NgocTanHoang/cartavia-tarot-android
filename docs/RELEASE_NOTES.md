# CARTAVIA — Release Notes (`v0.4.9-internal-beta`)

- **Phiên bản:** `0.4.9-internal-beta` (`versionCode = 2`)
- **Trạng thái:** `INTERNAL_BETA_READY` (Chưa đạt `RELEASE_CANDIDATE_READY` công khai)

## Điểm mới chính
1. **Bảo mật & Quyền riêng tư:**
   - Khóa cứng `BuildConfig.GEMINI_API_KEY = ""` trên bản Release (không nhúng key từ `local.properties` vào APK/AAB).
   - Đặt `android:allowBackup="false"` để nhật ký cá nhân chỉ lưu cục bộ trên thiết bị.
   - Loại bỏ hoàn toàn runtime Local SLM (`liblitertlm_jni.so`) khỏi bản Release.
2. **Bộ máy Luận giải Offline V2.2 (`enhanced-offline-2.2`):**
   - Cải thiện mạch liên kết giữa các lá bài, đa dạng hóa cách diễn đạt chiều `Reversed`, chống lặp cụm khái niệm và lọc nghiêm ngặt `reviewStatus == "APPROVED"`.
   - Cải thiện phân loại ngữ cảnh tiếng Việt (từ viết tắt, không dấu, tách bạch mâu thuẫn vs quyết định).
3. **Sửa lỗi UX Edge-to-Edge:**
   - Bổ sung `statusBarsPadding()` và `navigationBarsPadding()` cho `CrisisSupportScreen`.
4. **Công cụ Phát triển Nội bộ (không đóng gói vào APK):**
   - Ra mắt `CARTAVIA Review Studio` (`tools/cartavia-review-studio/`) phục vụ duyệt Artwork, duyệt Editorial Staging, xem trước Reading từ Kotlin engine và chấm điểm mù Human Evaluation.
