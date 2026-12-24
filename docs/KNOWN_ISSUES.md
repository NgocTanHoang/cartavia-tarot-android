# CARTAVIA — Known Issues (G4.9)

1. **Artwork Minor Arcana chưa hoàn thiện (`PENDING_ARTWORK_REVIEW`):**
   - Mới có `22/78` lá Major Arcana được duyệt và đóng gói WebP trong APK/AAB.
   - `8/78` bản nháp (4 Aces + 4 Queens) và `3` PoC thủ tục đang ở ngoài production để chờ duyệt trong Review Studio.
   - `56/78` lá Minor Arcana hiển thị fallback biên tập có chủ đích trên giao diện.
2. **Kho nội dung mở rộng đang chờ duyệt (`PENDING_EDITORIAL_REVIEW`):**
   - `343` mục trong `evaluation/staging_corpus/expanded_editorial_corpus_vi.json` chưa được đưa vào production cho tới khi hoàn tất duyệt biên tập.
3. **Chưa có số liệu benchmark trên máy vật lý `4 GB RAM` (`BLOCKED_DEVICE_UNAVAILABLE`):**
   - Chưa kết nối được thiết bị vật lý 4 GB RAM để đo Peak PSS trực tiếp.
4. **Đánh giá con người (`PENDING_HUMAN_REVIEW`):**
   - Bộ `36` tình huống đối chiếu mù (`Engine A/B/C`) chưa có điểm chấm từ reviewer thực tế.
5. **Thước đo UX trên màn hình `<= 360dp` ở `fontScale = 2.0x`:**
   - Một số hàng badge/chip có thể cần kiểm tra thị giác trực tiếp trên thiết bị nhỏ thực tế.
