# CARTAVIA R2.2 — Nguồn Gốc Teacher & Quyền Huấn Luyện (`R2_2_TEACHER_PROVENANCE.md`)

## 1. Tài liệu Điều khoản Chính thức Đã Đối chiếu
1. **Gemini API Additional Terms of Service — Use Restrictions** (Google AI for Developers):
   - *"You may not use the Services to develop models that compete with the Services (e.g., Gemini API or Google AI Studio). You also may not attempt to reverse engineer, extract or replicate any component of the Services, including the underlying data or models (e.g., parameter weights)."*
   - Hạn chế này áp dụng cho **cả gói miễn phí lẫn gói trả phí** (sự khác biệt giữa Free/Paid chỉ là việc Google có dùng dữ liệu của người dùng để cải thiện sản phẩm của Google hay không).
2. **Gemma Terms of Use** (áp dụng cho **Gemma 3**, bao gồm `google/gemma-3-270m-it`):
   - Cho phép fine-tuning, sử dụng thương mại và phân phối lại mô hình phái sinh (*Model Derivatives*) kèm điều khoản pass-along và tuân thủ **Gemma Prohibited Use Policy**.
   - Lưu ý: Quyền fine-tune Gemma 3 **không** tự động hợp thức hóa dữ liệu huấn luyện có nguồn gốc hạn chế từ dịch vụ khác.
3. **Phiên làm việc Coding Agent Subagent (`Gemini Neon` / `Gemini Flash`):**
   - Không có văn bản cấp phép riêng xác nhận quyền dùng đầu ra subagent để chưng cất (*distill*) hoặc huấn luyện mô hình ngôn ngữ mới.

## 2. Phân loại Trạng thái Tách biệt (`TRAINING_ELIGIBILITY` vs `COMMERCIAL_DISTRIBUTION`)

| Tập dữ liệu | Nguồn gốc Target | `TRAINING_ELIGIBILITY` | `COMMERCIAL_DISTRIBUTION` | Ghi chú |
| :--- | :--- | :---: | :---: | :--- |
| **`SemanticContentPlan` (`r2_plans_1680_v110.jsonl`)** | Kotlin `SemanticContentPlanBuilder` + KB CARTAVIA | **`TRAINING_PERMITTED`** | Nội bộ dự án | Đầu vào thuộc sở hữu hoàn toàn của CARTAVIA |
| **`v1.0.0` (1,560 mẫu)** | Gemini Neon / Flash agent sessions | **`TRAINING_RESTRICTED`** / **`TRAINING_PERMISSION_UNVERIFIED`** | **`COMMERCIAL_DISTRIBUTION_UNVERIFIED`** | Bảo tồn bất biến làm baseline đối chiếu |
| **`v1.1.0` (1,560 mẫu)** | Gemini Flash agent sessions | **`TRAINING_RESTRICTED`** / **`TRAINING_PERMISSION_UNVERIFIED`** | **`COMMERCIAL_DISTRIBUTION_UNVERIFIED`** | Bảo tồn bất biến làm baseline đối chiếu |
| **`v1.2.0` (`train+val` biên tập lại)** | Viết lại từ `v1.1.0` bởi AI reviewer/editor | **`TRAINING_RESTRICTED`** / **`TRAINING_PERMISSION_UNVERIFIED`** | **`COMMERCIAL_DISTRIBUTION_UNVERIFIED`** | **Viết lại bằng AI không tự xóa bỏ ràng buộc nguồn gốc gốc** |
| **`r3_0_smoke_eligible_64.jsonl`** (`48` train + `16` eval) | **Clean-room**: sinh mới độc lập từ Kotlin `SemanticContentPlan` + biên tập trực tiếp không dựa trên `v1.0.0/v1.1.0/v1.2.0` | **`TRAINING_PERMITTED`** | Đủ điều kiện kiểm thử kỹ thuật | Chỉ dùng cho GPU smoke test R3.0 trên Kaggle |

## 3. Lộ trình Thay thế Clean-Room Trước Full R3 (Nếu cần Phát hành Thương mại)
1. **Giữ nguyên** toàn bộ `SemanticContentPlan` (`r2_plans_1680_v110.jsonl`) do dự án tự sở hữu.
2. **Thay thế hoàn toàn** cột `assistant` bằng một trong hai nguồn hợp lệ:
   - **Biên tập viên tiếng Việt người thật** viết theo `VIETNAMESE_EDITORIAL_STANDARD.md` (tối ưu nhất cho chất lượng và pháp lý).
   - **Teacher open-weights giấy phép permissive** (ví dụ: model Apache 2.0) chạy cục bộ / cloud riêng để sinh bản nháp, sau đó người thật kiểm duyệt.
3. Tuyệt đối **không** upload `v1.0.0`, `v1.1.0`, hoặc `v1.2.0` lên kho công khai hay dùng cho full R3 thương mại khi chưa có xác nhận pháp lý rõ ràng.
