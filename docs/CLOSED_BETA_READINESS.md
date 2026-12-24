# CARTAVIA — Closed Beta Readiness Report (Gate G4.8)

- **Trạng thái Gate G4.8:** `G4.8 IMPLEMENTED — RELEASE VALIDATION PENDING`
- **G5 (Billing / Credits / Auth / Sync):** `DEFERRED` (không triển khai trong G4.x)
- **Local SLM (LiteRT-LM):** `FEATURE FREEZE` (chỉ bật thử nghiệm trong Debug; đã loại hoàn toàn khỏi Release APK/AAB)

---

## 1. Ghi chú phát hành cho người thử nghiệm (Release Notes — Tiếng Việt)

- **Trải nghiệm cốt lõi 100% Offline & Riêng tư:** Rút bài, xáo bài (`SecureRandom` + Fisher–Yates), và nhận luận giải tiếng Việt đầy đủ mà không cần kết nối Internet hay tải mô hình AI nặng.
- **Bộ máy luận giải Offline V2.2 (`enhanced-offline-2.2`):** Nâng cấp cách kết nối mạch giữa các lá bài, giảm lặp câu/lặp ý, bổ sung diễn giải chiều Reversed đa dạng và giữ chuẩn gợi ý hành động `25–40` từ thực tế, không phán xét hay tiên tri định mệnh.
- **Phân tích ngữ cảnh tiếng Việt cải tiến:** Nhận diện tốt hơn câu hỏi không dấu, từ viết tắt phổ biến và tình huống bất đồng/ra quyết định.
- **Bảo vệ an toàn & quyền riêng tư:** Kiểm tra khủng hoảng (`CrisisKeywordFilter`) chạy cục bộ trước khi rút bài; tắt sao lưu đám mây (`android:allowBackup="false"`) để nhật ký chiêm nghiệm chỉ nằm trên thiết bị.
- **Bộ sưu tập 78 lá (The Collection):** Hiển thị đầy đủ 78 lá với 22 tranh Major Arcana hoàn chỉnh và khung chữ biên tập chỉn chu cho các lá Minor Arcana đang hoàn thiện minh họa.

---

## 2. Các vấn đề đã biết (Known Issues)

1. **Minh họa Minor Arcana đang sản xuất:** Hiện mới có `22/78` tranh Major Arcana được duyệt (`APPROVED`); `8/78` bản nháp (4 Aces + 4 Queens) ở trạng thái `GENERATED_PENDING_REVIEW`; `48/78` lá còn lại ở trạng thái `PROMPT_READY` và hiển thị fallback biên tập trong ứng dụng.
2. **Chưa có thiết bị vật lý 4 GB RAM:** Benchmark vật lý trên máy 4 GB RAM hiện ở trạng thái `BLOCKED_DEVICE_UNAVAILABLE` (mới đo trên `TECNO_CLA5` 8 GB RAM).
3. **Đánh giá con người (Human Evaluation):** Bộ 36 tình huống đối chiếu mù (`evaluation/reports/human_evaluation_blind_v22.md`) đang ở trạng thái `PENDING_HUMAN_REVIEW`.
4. **Kho nội dung mở rộng đang chờ duyệt biên tập:** `186` fragments, `56` quan hệ cặp bài, `24` prompts, `24` actions và `53` transitions mới trong `evaluation/staging_corpus/expanded_editorial_corpus_vi.json` được gắn `GENERATED_PENDING_REVIEW` và chưa đưa vào bản phát hành cho tới khi duyệt thủ công.

---

## 3. Danh sách kiểm tra Closed Beta (Beta Testing Checklist)

- [ ] Mở app lần đầu: kiểm tra màn hình Legal Disclaimer (`16+`, `accepted_terms_version = "1.0"`).
- [ ] Bật chế độ Máy bay (Airplane Mode): thực hiện trải bài `One Card`, `Past – Present – Future`, `Situation – Challenge – Advice`.
- [ ] Nhập câu hỏi tự do tiếng Việt có dấu và không dấu; kiểm tra phần tổng hợp & gợi ý `25–40` từ.
- [ ] Lưu kết quả vào *The Journal*, bấm lưu lại lần nữa để xác nhận không tạo bản ghi trùng lặp.
- [ ] Chuyển đổi qua lại Dark Mode (`Warm Obsidian`) và Light Mode (`Florentine Vellum`) khi đang xem kết quả.
- [ ] Duyệt đủ 78 lá trong *The Collection*, thử tìm kiếm theo tên tiếng Anh/tiếng Việt và bộ lọc suit.
- [ ] Kiểm tra mục *Settings*: xác nhận không hiển thị các tùy chọn Local SLM thử nghiệm trên bản Release.

---

## 4. Ma trận tương thích thiết bị (Device Compatibility Matrix)

| Phân khúc | Cấu hình | Trạng thái | Ghi chú |
|---|---|---|---|
| **Baseline mục tiêu** | Android 8.0+ (API 26+), 4 GB RAM | `BLOCKED_DEVICE_UNAVAILABLE` | Chưa có máy vật lý 4 GB để đo trực tiếp; Release APK loại bỏ hoàn toàn LiteRT-LM |
| **Thiết bị kiểm thử hiện có** | `TECNO_CLA5` (Android, 7,685 MB RAM) | `VERIFIED (Debug APK)` | Cold start TB `1,772.8 ms`, Startup PSS `77.86 MB`, `NO_SLM_LOADED` |

---

## 5. Mẫu báo cáo phản hồi (Feedback Reporting Template)

```markdown
- Thiết bị & phiên bản Android:
- Phiên bản ứng dụng (APK/AAB):
- Chế độ mạng (Offline / Wi-Fi):
- Màn hình gặp sự cố (Collection / Reading / Result / Journal / Settings):
- Mô tả ngắn & bước tái hiện:
- Ảnh chụp màn hình (nếu có — tránh đính kèm câu hỏi riêng tư nếu không muốn chia sẻ):
```

---

## 6. Danh sách kiểm tra Quyền riêng tư (Privacy Review Checklist)

- [x] `android:allowBackup="false"` trong `AndroidManifest.xml` (ngăn sao lưu tự động dữ liệu Journal).
- [x] `CrisisKeywordFilter` chạy 100% cục bộ trước khi xáo bài hoặc gọi AI.
- [x] Không log câu hỏi cá nhân, ghi chú Journal hay nội dung khủng hoảng trong production (`app/src/main/java`).
- [x] Không nhúng production Gemini API key trong APK/AAB (`BuildConfig.GEMINI_API_KEY` mặc định rỗng).
- [x] Local personalization (Journal context) chỉ dùng cục bộ trên thiết bị và tôn trọng lựa chọn opt-in.
- [x] Chế độ Cloud AI hoàn toàn tùy chọn và tắt được trong `SettingsScreen`.

---

## 7. Trạng thái Artwork & Đóng gói Release

- **Artwork:** `22/78` `APPROVED` (Major Arcana WebP `720x1200` + `240x400`, tổng `2,607.9 KB` full + `254.3 KB` thumb), `8/78` `GENERATED_PENDING_REVIEW` (4 Aces + 4 Queens drafts), `48/78` `PROMPT_READY`.
- **Artifacts Release (G4.8):**
  - `app-release-unsigned.apk`: `5,536,336` bytes (`5.28 MB`) — `litertlm_jni.so`: **0**, model files: **0**.
  - `app-release.aab`: `8,244,820` bytes (`7.86 MB`) — `litertlm_jni.so`: **0**, model files: **0**.
  - `app-debug.apk`: `64,641,517` bytes (`61.65 MB`) (chứa `liblitertlm_jni.so` phục vụ nghiên cứu nội bộ debug-only).
