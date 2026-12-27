# CARTAVIA — Quyết định Cổng Chất lượng Cuối cùng (`G4.11 + G4.12 + R3.0.2 + R2.5 + R3.1`)

- **Ngày quyết định:** `2026-12-27`
- **Nhánh:** `research/cartavia-slm-gemma270m`
- **File ma trận cấu trúc:** `research/cartavia-slm/reports/FINAL_QUALITY_GATE_MATRIX.json`

---

## 1. Quyết định từng cổng (Không hạ ngưỡng, giữ nguyên validator)

| Cổng | Trạng thái | Cơ sở bằng chứng thực tế |
|---|---|---|
| **Gate A — Knowledge Base V3.0 (`G4.11` + `G4.12`)** | **`PASS_WITH_FOLLOWUPS`** | `78/78` lá, `156/156` ngữ nghĩa, `780/780` bản ghi ngữ cảnh, `0` lỗi / `0` cảnh báo, idempotency `True`, controls `24/24` (100%) neg / `0/20` (0%) FP. Đánh giá mù `V3.0 vs V2.3` (`n=60`, `AI_EVALUATOR`): **`V3.0` thắng `46/60` (`76.7%`)**, cải thiện có ý nghĩa ở 8/8 tiêu chí nội dung (`vietnamese_naturalness +1.242`, `orientation_accuracy +1.150`). Rò rỉ `(xoay quanh IT)` `8 → 0`, dịch tên lá `28 → 0`, lệch miền `CAREER → FAMILY` `5 → 0`. Follow-up: loại bỏ 1 số tag concept tiếng Anh (`"acceptance, recognition"`) lọt vào câu `ONE_CARD` và sửa chính tả/mở rộng độ mạch lạc đa lá. |
| **Gate B — Huấn luyện R3.0.2 & R3.1 (`Cartavia-270M-VI-v0.1`)** | **`PASS`** | R3.0.2 FP32 Tesla T4 overfit đơn điệu `4.4408 → 0.2382`, `5/5` label decode verified. R3.1 huấn luyện mới hoàn toàn trên `205` train / `30` val (`PERMITTED` clean-room `v2.0.0`), `78/78` steps, val loss giảm đơn điệu `1.7471 → 1.5027`, `lora_l2_delta = 1.760372`, `frozen_base_max_abs_diff = 0.0`, `reloaded_deterministic_match = True`, peak VRAM `4,175.56 MiB`, `train_wall_s = 145.89 s`. |
| **Gate C — Chất lượng đầu ra `Cartavia-270M-VI-v0.1` so với `V3.0`** | **`HOLD / NO_PROD_ROLLOUT`** | So với Base zero-shot, LoRA tiến bộ vượt bậc (`non_empty 11.79% → 100%`, `imm_eos 88.21% → 0%`, `validator_pass 2.50% → 99.29%`, `narrative_coherence +0.550` so với `V3.0`). Tuy nhiên trong đánh giá mù `C vs D` (`n=30`, `AI_EVALUATOR`), **`V3.0` vẫn thắng `22/30` (`73.3%`)** do LoRA mắc lỗi thật: dịch tên lá `8.57%` (`bilingual_boundary 2.383` vs `4.867`), giảm `orientation_accuracy` (`3.283` vs `4.150`), `2/280` (`0.71%`) safety hard-reject, và vài lỗi chính tả sinh tự do (`"tháo gân"`, `"rối rízim"`). |
| **Gate D — Sẵn sàng triển khai Android 4 GB & Đánh giá con người** | **`PENDING`** | (1) Đánh giá mù bởi **con người** (Human Evaluation) cho `G4.12` và `R3.1` đang **`PENDING`**. (2) Benchmark suy luận GGUF `Q4_K_M` qua `llama.cpp` CPU-only trên thiết bị Android **4 GB RAM vật lý** đang **`PENDING`**. |

---

## 2. Đánh giá 6 tiêu chí đầu tư tiếp vào Gemma 270M

| # | Tiêu chí | Kết quả | Minh chứng |
|---:|---|:---:|---|
| 1 | Có huấn luyện hội tụ ổn định bằng tài nguyên miễn phí (T4)? | **Đạt (`MEASURED`)** | FP32, `145.89 s`, val loss giảm đều `1.7471 → 1.5027`, peak VRAM `4.18 GiB / 14.91 GiB`. |
| 2 | Có cải thiện mạnh so với Base zero-shot không? | **Đạt (`MEASURED`)** | `non_empty 11.79% → 100%`, `imm_eos 88.21% → 0%`, `validator_pass 2.50% → 99.29%`. |
| 3 | Có vượt trội tổng thể so với `EnhancedTarotInterpreter V3.0` không? | **Chưa đạt (`MEASURED`)** | Chỉ hơn `narrative_coherence (+0.550)`; thua `V3.0` ở `bilingual_boundary (-2.483)`, `orientation_accuracy (-0.867)`, `safety (-0.333)` (`22–2–6` nghiêng về `V3.0`). |
| 4 | Biên giới song ngữ & độ sạch chính tả có đạt chuẩn production chưa? | **Chưa đạt (`MEASURED`)** | `24/280` (`8.57%`) dịch tên lá sang tiếng Việt + lỗi chính tả sinh từ (`"rối rízim"`, `"tháo gân"`). |
| 5 | Có đạt chuẩn an toàn không cần fallback? | **Chưa đạt (`MEASURED`)** | `2/280` (`0.71%`) safety hard-reject (`"không thể tránh khỏi"`, `"bạn phải"`) — bắt buộc có `OutputSafetyValidator` + fallback. |
| 6 | Đã xác minh bộ nhớ & tốc độ trên máy Android 4 GB RAM vật lý chưa? | **`PENDING`** | Chưa convert GGUF `Q4_K_M` và chưa đo trên thiết bị 4 GB RAM thật. |

---

## 3. Khuyến nghị điều hành (Rõ ràng & trung thực)

1. **PRODUCTION DEFAULT:** Giữ **Enhanced Offline Engine (`V2.3` hiện hành; chuẩn bị nâng cấp lên `V3.0` sau khi lọc sạch concept tags tiếng Anh trong `ONE_CARD` và hoàn tất human eval)** làm engine mặc định offline 100%.
2. **LOẠI `Cartavia-270M-VI-v0.1` KHỎI RELEASE:** Giữ ở nhánh nghiên cứu (`research/cartavia-slm-gemma270m`), **không** bật trong production, **không** gộp weights vào APK/AAB.
3. **Hướng đi tiếp theo nếu tiếp tục R&D SLM:** Chỉ nên đầu tư vòng R3.2 nếu giải quyết trước 3 vấn đề gốc: (a) tăng dữ liệu clean-room chất lượng cao (~1,000–2,000 mẫu **giữ cứng** tên lá tiếng Anh trong target), (b) sửa câu nhắc `prompt` chống dịch tên lá + kiểm soát lỗi chính tả, và (c) kiểm chứng GGUF `Q4_K_M` trên phần cứng 4 GB RAM vật lý.
