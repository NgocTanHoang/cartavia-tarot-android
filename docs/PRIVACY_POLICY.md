# Chính Sách Quyền Riêng Tư — CARTAVIA (Privacy Policy)

**Cập nhật lần cuối:** 2026-11-27  
**Phiên bản Điều khoản áp dụng:** `terms_v1.0`  
**Email liên hệ nhà phát triển:** `support@cartavia.app`

---

## 1. Nguyên tắc Cốt lõi (Offline-First & Privacy-First)
**CARTAVIA** (*A Journey Through the Cards*) được xây dựng theo triết lý bảo vệ quyền riêng tư tối đa:
- **Giai đoạn G0–G3 (Ngoại tuyến hoàn toàn):** Toàn bộ dữ liệu bộ bài, lịch sử trải bài (*My Readings*) và nhật ký suy ngẫm (*The Journal*) được lưu trữ **cục bộ 100% trên thiết bị của bạn** thông qua cơ sở dữ liệu Room. Ứng dụng không thu thập, không đồng bộ và không gửi dữ liệu cá nhân lên máy chủ bên ngoài.
- **Lưu vết xác nhận Điều khoản (Audit Log):** Ứng dụng chỉ lưu cục bộ trạng thái xác nhận điều khoản (`has_accepted_terms`), mã phiên bản (`terms_v1.0`), xác nhận độ tuổi 16+ và dấu thời gian (`timestamp`) để tuân thủ yêu cầu pháp lý và hiển thị lại nếu điều khoản được cập nhật.

---

## 2. Xử lý câu hỏi với AI Đám mây & AI Thiết bị (Tùy chọn ở G4)
Bên cạnh chế độ mặc định **100% ngoại tuyến (`Bản chuẩn Offline` / `Local SLM` trên thiết bị)**, người dùng có thể chủ động bật hoặc tắt tính năng **Luận giải AI đám mây (Google Gemini API / CARTAVIA Backend Proxy)** và nhập khóa API cá nhân trực tiếp trong mục **Settings**:
- **Sàng lọc an toàn cục bộ trước khi gửi:** `CrisisKeywordFilter` luôn kiểm tra câu hỏi trên thiết bị *trước* khi bất kỳ dữ liệu nào rời khỏi máy.
- **Xử lý ẩn danh:** Chỉ bối cảnh trải bài (tên lá bài, chiều lá, chủ đề, câu hỏi đã lọc) được gửi ẩn danh qua HTTPS để tổng hợp góc nhìn tham khảo; ứng dụng không gửi định danh cá nhân hay dữ liệu nhật ký *The Journal*.
> *"Nội dung câu hỏi của bạn được xử lý ẩn danh qua AI để tạo góc nhìn tham khảo, không lưu trữ định danh cá nhân."*

---

## 3. Giới hạn Độ tuổi & Phân loại Nội dung
- Ứng dụng dành cho người dùng **từ 16 tuổi trở lên** (hoặc có sự đồng ý của người giám hộ hợp pháp), được khai báo đúng trong bảng hỏi Content Rating (IARC) trên Google Play Console.
- **Danh mục Google Play:** **Lifestyle** (Phong cách sống) hoặc **Entertainment** (Giải trí) — tuyệt đối không thuộc danh mục Medical hay Health & Fitness.
- CARTAVIA không cung cấp tư vấn, chẩn đoán hay điều trị y tế, tâm lý, pháp lý hoặc tài chính.

---

## 4. Liên hệ & Yêu cầu Gỡ bỏ Nội dung (Tuân thủ quy định tại Việt Nam)
Mọi phản hồi, góp ý hoặc yêu cầu gỡ bỏ nội dung theo quy định quản lý ứng dụng tại Việt Nam, xin vui lòng liên hệ trực tiếp nhà phát triển qua email:
- **Email:** `support@cartavia.app`


---

## Cập nhật Gate G4.8 — Cứng hóa Quyền riêng tư
- `android:allowBackup="false"` trong `app/src/main/AndroidManifest.xml` nhằm ngăn sao lưu tự động dữ liệu nhật ký chiêm nghiệm (`CartaviaDatabase` / DataStore) lên đám mây.
- Đã kiểm toán mã nguồn `app/src/main/java`: không ghi log câu hỏi cá nhân, ghi chú Journal hay nội dung khủng hoảng ra logcat.
- Local SLM (LiteRT-LM) được đóng băng ở chế độ Debug-only và loại bỏ hoàn toàn khỏi bản phát hành Release.
