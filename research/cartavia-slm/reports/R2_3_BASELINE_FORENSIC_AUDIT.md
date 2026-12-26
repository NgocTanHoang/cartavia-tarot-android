# CARTAVIA R2.3 — Điều Tra Pháp Y Bất Thường Điểm Baseline `NarrativeComposer V2.3` (`R2_3_BASELINE_FORENSIC_AUDIT.md`)

## 1. Giải thích Chênh lệch **`4.438 / 5` (G4.10.3)** vs **`3.42 / 100` (R2.2)**
- **`G4.10.3 (4.438/5)`** chấm **toàn bộ bài trải 6 phần** (ý nghĩa từng lá + liên kết + hành động gợi ý + câu hỏi tự vấn).
- **`R2.2 (3.42/100, 101/120 REJECT)`** chỉ trích duy nhất trường **`overallSynthesis`** (`internal_metadata.fallback_synthesis_vi`) — vốn chỉ là **1 câu khung định hướng mẫu** (`"Đặt <Card> cạnh băn khoăn về <Focus>, trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức."`), rồi đem so trực diện với đoạn tổng hợp đầy đủ ý nghĩa từng lá của `v1.1.0`/`v1.2.0` dưới rubric `REJECT = 0`.
- Do đó **không được so sánh trực tiếp** hai con số `4.438/5` và `3.42/100`.

## 2. Phân loại Gốc rễ (`120` case điểm thấp / `101` `REJECT` đã xuất tại `R2_3_BASELINE_REJECTED_CASES.jsonl`)

| Nhóm nguyên nhân | Số case | Tỷ lệ |
| :--- | :---: | :---: |
| `E_SCOPE_MISMATCH_OVERALL_VS_FULL` | **70** | 58.3% |
| `C_D_UPSTREAM_METADATA_LEAK` | **45** | 37.5% |
| `E_RUBRIC_MISMATCH_AND_A_BOILERPLATE` | **4** | 3.3% |
| `A_ACTUAL_BOILERPLATE_QUALITY` | **1** | 0.8% |

## 3. Lỗi Dữ liệu Nguồn Thực tế Phát hiện Thêm
- Một số bản ghi `fallback_synthesis_vi` chứa rò rỉ nhãn thực thể **`(xoay quanh IT)`** hoặc **`(...)`** sao chép trực tiếp mô tả `scenario` từ `scenarios.json` (ví dụ `R2_PLAN_0003`: *"Đặt The High Priestess (Upright) cạnh băn khoăn về Tình cảm (xoay quanh IT) trong bối cảnh Yêu xa (Soi chiếu cách duy trì...)"*).
- **Hệ quả:** Trường `overallSynthesis` hiện tại **không** phù hợp làm target clean-room đứng độc lập cho SLM; ở R2.3, cần tách **Track A** (chỉ tổng hợp) và **Track B** (ghép vào bài đọc 6 phần đầy đủ).
