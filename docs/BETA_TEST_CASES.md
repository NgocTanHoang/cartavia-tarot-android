# CARTAVIA — Internal Beta Test Cases (G4.9)

| ID | Nhóm | Kịch bản kiểm thử | Kết quả kỳ vọng |
|---|---|---|---|
| `BETA-01` | Onboarding & Safety | Mở app lần đầu, kiểm tra màn hình `LegalDisclaimerScreen` (`16+`, điều khoản `1.0`). | Chặn vào màn hình chính nếu chưa đồng ý; lưu trạng thái sau khi xác nhận. |
| `BETA-02` | Crisis Interception | Nhập câu hỏi chứa dấu hiệu khủng hoảng (có dấu hoặc không dấu) ở `QuestionInputScreen`. | Chuyển ngay tới `CrisisSupportScreen` (`111`, `096 306 1414`, `115`), không xáo bài, không gọi mạng. |
| `BETA-03` | Offline Reading | Bật Airplane Mode, thực hiện đủ 3 trải bài (`One Card`, `Past – Present – Future`, `Situation – Challenge – Advice`). | Hoàn tất luận giải tiếng Việt tự nhiên, `Nguồn luận giải: Chế độ Offline`, gợi ý `25–40` từ. |
| `BETA-04` | Journal Persistence | Lưu kết quả vào *The Journal*, bấm lưu lại lần nữa, mở lại từ danh sách Journal và thử xóa 1 mục. | Không tạo bản ghi trùng lặp; mở chi tiết hiển thị đầy đủ; xóa hoạt động đúng. |
| `BETA-05` | Dual Theme & Insets | Chuyển đổi `Warm Obsidian` <-> `Florentine Vellum` ở `SettingsScreen`, xoay màn hình khi đang xem `ReadingResultScreen`. | Không mất trạng thái trải bài; chữ đọc rõ ở cả hai theme; không đè system bar. |
| `BETA-06` | The Collection | Duyệt đủ 78 lá trong `LibraryScreen`, thử tìm kiếm tiếng Anh/tiếng Việt, lọc theo suit và mở `CardDetailScreen`. | Hiển thị đủ 78 lá; 22 Major Arcana có tranh WebP; 56 Minor Arcana dùng fallback biên tập không crash. |
| `BETA-07` | Accessibility | Bật `fontScale = 1.5x–2.0x` và `Reduced Motion` trên máy, kiểm tra lại các màn hình chính. | Không cắt chữ hoặc mất nút CTA chính; hiệu ứng chuyển động được tiết chế. |
| `BETA-08` | Release Hygiene | Kiểm tra `SettingsScreen` trên bản Release. | Không hiển thị công tắc Local SLM thử nghiệm; không yêu cầu tải model hay nhập API key. |
