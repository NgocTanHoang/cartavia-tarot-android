# CARTAVIA R2.1 — Quyết Định Sẵn Sàng Huấn Luyện R3 (`R2_1_READINESS_DECISION.md`)

## Quyết định: **`CONDITIONAL_READY`** (Sẵn sàng có điều kiện cho R3 nghiên cứu nội bộ)

### 1. Bằng chứng Kỹ thuật Đã Đạt (`GO` cho thử nghiệm nội bộ)
1. **Bảo toàn Baseline `v1.0.0`:** Lưu trữ bất biến tại `research/cartavia-slm/datasets/v1.0.0/` kèm SHA-256 `baseline_hashes.json`.
2. **Sửa triệt để lỗi P0 Orientation & P1 Truncation/Emotion ở Kotlin:** `OrientationMappingAuditTest` xác nhận **`78 × 2 × 5 = 780`** tổ hợp, **`0 / 390`** cặp U/R trùng lặp, **`0`** rò rỉ enum cảm xúc UI.
3. **Dataset `cartavia-sft-vi-1.1.0` hoàn chỉnh (`1,560` mẫu):** `train=1,248`, `validation=156`, `test=156`; `bad_lines=0`; `0` vi phạm an toàn thực sự; `0` rò rỉ exact/normalized prompt & target.
4. **Cải thiện rõ rệt chất lượng tiếng Việt:** *"thay vì"* giảm **90.8%** (`316 → 29`); `distinct_1` tăng **+53.2%** (`0.0173 → 0.0265`); review AI độc lập 3 vòng trên `210` mẫu đạt **`96.79 / 100`** (`210/210 ≥ 90`).
5. **Gemma 3 Tokenizer & Masking chuẩn:** `all_masked=0`, `bos_count==1` trên 100% mẫu, `max_seq_len=361 <= 512`, `output` trung bình `74.0` token.
6. **Notebook R3 Preflight sạch:** `gradient_accumulation_steps=4` (effective batch `32`), `AssistantOnlyMaskingCollator` tường minh, tách riêng `test.jsonl`, `ast.parse` sạch cả 6 code cell.
7. **Live Real-Device Benchmark (`TECNO CLA5` / Helio G99, Android 16):** `gemma-3-270m-it-Q4_K_M.gguf` chạy CPU-only `mmap` đạt **`40.11 tok/s`** (`t=2`, `n=80`) / **`39.50 tok/s`** (`t=4`, `n=80`), warm end-to-end `~2.9–3.0s`, nhiệt độ ổn định `38.9°C → 39.0°C`.

### 2. Điều kiện Bắt buộc Trước khi Thương mại hóa / Phát hành Production
1. **Nguồn gốc Teacher (`PROVENANCE_UNVERIFIED`):** Dữ liệu target `v1.1.0` sinh qua phiên agent Gemini chỉ được phép dùng cho **nghiên cứu khả thi nội bộ (private R3)**. **Không** phát hành thương mại mô hình huấn luyện từ tập này và **không** tải dataset lên kho công khai.
2. **Đánh giá Con người:** Điểm `96.79 / 100` là đánh giá **AI**, không thay thế human evaluation trước khi mở rộng sang production.
3. **Thiết bị 4 GB RAM vật lý:** Benchmark `TECNO CLA5` hiện là thiết bị `7,685.6 MB` RAM vật lý (đã đo thêm dưới áp lực nền `MemAvailable = 1,330.1 MB`). Cần xác thực trên máy 4 GB RAM vật lý trước khi bật SLM cho người dùng phổ thông.
4. **Tinh chỉnh nhỏ trước bản `v1.2.0`:** Chuẩn hóa bỏ ~6 chỗ nhắc tên lá bài tiếng Anh trong văn tiếng Việt và rà soát thứ tự thời gian PPF (`R2_PLAN_1642`).

### 3. Hành động Tiếp theo Được Phép
- Cho phép **commit local** trên nhánh `research/cartavia-slm-gemma270m` (không `git push`, không kèm model binary).
- Chờ phê duyệt riêng của chủ dự án trước khi khởi chạy GPU training **Gate R3**.
