# CARTAVIA R2.1 — Nguồn Gốc Dữ Liệu Teacher & Quyền Sử Dụng (`R2_1_TEACHER_PROVENANCE.md`)

## 1. Bảng Ghi nhận Nguồn gốc (Provenance)

| Tập dữ liệu / Giai đoạn | Teacher Environment | Vai trò | Ngày sinh | Trạng thái Quyền huấn luyện |
| :--- | :--- | :--- | :---: | :---: |
| **Input Plans (`r2_plans_1680_v110.jsonl`)** | Kotlin `SemanticContentPlanBuilder` + KB `2.3.0 / 2.4.0` (dữ liệu nội bộ CARTAVIA) | Tạo `compact_prompt` đầu vào | 2026-12-25 | Sở hữu nội bộ dự án |
| **`v1.0.0` Pilot 100** | Subagent session (Gemini Neon) | Baseline đối chiếu (đã lưu trữ) | 2026-12-25 | **`PROVENANCE_UNVERIFIED`** |
| **`v1.0.0` PoC 1,580** | `run_workflow` subagent sessions (Gemini Flash) | Baseline đối chiếu (đã lưu trữ) | 2026-12-25 | **`PROVENANCE_UNVERIFIED`** |
| **`v1.1.0` Regenerated 1,560** | `run_workflow` subagent sessions (Gemini Flash) | Nghiên cứu khả thi nội bộ (private R3) | 2026-12-25 | **`PROVENANCE_UNVERIFIED`** |

## 2. Đánh giá Tuân thủ & Giới hạn
- **Không** đưa ra kết luận pháp lý giả định: không có văn bản cấp phép thương mại riêng từ nhà cung cấp API cho việc chưng cất (*distillation*) đầu ra mô hình Gemini thành mô hình sản phẩm thương mại.
- Vì vậy, toàn bộ target AI được phân loại trung thực là **`PROVENANCE_UNVERIFIED`** đối với **phát hành thương mại / production**.
- **Được phép trong phạm vi hiện tại:** Giữ dữ liệu ở chế độ **riêng tư nội bộ** để kiểm chứng pipeline huấn luyện SFT + LoRA (Gate R3 feasibility). Trước khi thương mại hóa bất kỳ mô hình fine-tuned nào, cần thay thế bằng **teacher open-weights có giấy phép rõ ràng** (ví dụ Apache 2.0 / Gemma Terms cho phép) hoặc **biên tập viên người thật**.
- **Không** tải dataset lên kho công khai (Hugging Face / Kaggle Public).
