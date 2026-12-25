# CARTAVIA R1 — Quyết Định Khả Thi (`R1_GO_NO_GO_DECISION.md`)

## Quyết định chính thức: **`CONDITIONAL_GO`**

> **Phân loại:** `CONDITIONAL_GO` — Phần cứng ARM64 CPU-only (`llama.cpp` + `gemma-3-270m-it-Q4_K_M`) đạt và vượt các ngưỡng tốc độ/khởi tạo/nhiệt độ trên `TECNO_CLA5` (Helio G99, 8 GB RAM), nhưng **chưa đủ điều kiện cấp `GO` toàn phần** vì 2 điều kiện bắt buộc còn thiếu.

---

## 1. Bảng Đối chiếu Tiêu chí Nghiệm thu R1

| Tiêu chí | Ngưỡng mục tiêu | Kết quả đo thực tế (`TECNO_CLA5`) | Trạng thái |
| :--- | :---: | :---: | :---: |
| Cold model load | ≤ 1.5 s | **1.03 s** (`1,029.41 ms`) | Đạt |
| Generation speed | ≥ 15 tok/s (ưu tiên) / ≥ 10 tok/s | **38.8 – 44.0 tok/s** (2–4 threads) | Đạt vượt mức |
| Sustained thermal (20 lượt) | Không suy giảm nghiêm trọng | **12.3%** (`38.46 → 33.73 tok/s`, +1.0°C) | Đạt |
| Crash / ANR | 0 | **0** | Đạt |
| Standalone SLM Peak PSS | — | **492.65 MB** (RSS 495.41 MB) | Đo được |
| Full App Peak PSS (ước tính) | ≤ 650 MB (ưu tiên) / ≤ 850 MB (tối đa) | **~565 MB** (cold) / **~711.8 MB** (active) | Đạt ngưỡng tối đa (vượt ngưỡng ưu tiên 650 MB) |
| Xác minh thiết bị **4 GB RAM thật** | Bắt buộc cho `GO` | **Chưa có thiết bị 4 GB vật lý** (`TECNO_CLA5` là 7.69 GB) | **PENDING** |
| Zero-shot Data-to-Text tiếng Việt | Kiểm tra tính khả thi | **0/10** (lặp/ảo giác; cần SFT ở R2) | Cần Fine-tuning |
| Production APK tách biệt hoàn toàn | 0 GGUF / 0 SLM lib | **Đạt** (`Enhanced Offline V2.3` mặc định) | Đạt |

---

## 2. Điều kiện Bắt buộc Trước khi Triển khai R2/R3

1. **Kiểm chứng trên thiết bị 4 GB RAM vật lý (Helio G99 / tương đương):** Vì tổng PSS ước tính khi đọc bài thực tế là `~711.8 MB`, trên máy 4 GB RAM cần xác minh thực nghiệm xem Android LMKD có giữ ổn định dưới `<= 850 MB` hay không.
2. **Fine-tuning chuyên biệt Data-to-Text (R2):** Chỉ thực hiện trên cặp `(CompactPlan -> Đoạn tổng hợp tiếng Việt 3–4 câu)` với `SemanticPlanValidator` làm chốt chặn fallback về `NarrativeComposer V2.3`.
3. **Không đưa vào Production Release:** `Enhanced Offline Engine V2.3` tiếp tục là engine mặc định duy nhất trong bản phát hành cho người dùng cuối.
