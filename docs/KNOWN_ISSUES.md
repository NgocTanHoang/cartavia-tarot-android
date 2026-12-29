# CARTAVIA — Known Issues (G4.14 / R3.5)

1. **Artwork Minor Arcana chưa hoàn thiện (`PENDING_ARTWORK_REVIEW`):**
   - Hiện có **`29/78`** cặp WebP (`full` + `thumbnail`) đã được duyệt và đóng gói (`22` Major Arcana + `7` Minor Arcana).
   - **`49/78`** lá Minor Arcana còn lại đang chờ hoàn thiện và duyệt trong Review Studio; giao diện hiển thị fallback biên tập có chủ đích.
2. **Đánh giá con người chưa hoàn tất (`HUMAN_EVALUATION_COMPLETE = PENDING`):**
   - Bộ `40` ca G4.14 (`V2.3` vs `V3.1.1`) và bộ `110 + 6` ca R3.5 (`v0.2` vs `V3.1.1`) đã sẵn sàng, nhưng chưa có điểm chấm từ người đọc/biên tập viên thực tế.
3. **Kiểm thử trên thiết bị vật lý `4 GB RAM` & cài đặt G4.14 trên máy thật (`ANDROID_4GB_VERIFIED = PENDING`):**
   - Chưa có thiết bị vật lý `4 GB` RAM để đo trực tiếp.
   - Thiết bị `TECNO CLA5` (`7,685.6 MB` RAM) đã ngắt kết nối wireless ADB trước bước cài bản `app-debug.apk` G4.14 mới nên cần kết nối lại để QA thị giác trực tiếp.
4. **Ghi chú nghiên cứu SLM (`R3.3`–`R3.5`, đã đóng băng `KEEP_KOTLIN_PRIMARY`):**
   - `CR21_0403` trong `cartavia-sft-vi-clean-2.1.0` là **false positive** do cụm tiếng Việt thường `"sự chuyển hóa"` khớp với alias của lá *Death*.
   - `49/720` target tập train (và `6/80` tập val) vượt `120` Gemma token, gây cắt câu ở `9/310` đầu ra `v0.2` khi `max_new_tokens = 120`.
   - `v0.2` đạt `strict_pass = 84.19%` (`holdout_60`: `91.67%`) và tự nhiên hơn `Kotlin V3.1.1`, nhưng còn kém về độ chính xác ngữ nghĩa/orientation (`KEEP_KOTLIN_PRIMARY`, `R4_GGUF_READY = NO_GO`).
5. **Thước đo UX trên màn hình nhỏ (`<= 360dp`, `fontScale = 2.0x`):**
   - Một số hàng badge/chip vẫn cần rà soát thị giác trực tiếp trên thiết bị nhỏ.
6. **G5 (Billing / Auth / Cloud Sync):**
   - Chủ động hoãn (`DEFERRED`), không thuộc phạm vi G4.x.
