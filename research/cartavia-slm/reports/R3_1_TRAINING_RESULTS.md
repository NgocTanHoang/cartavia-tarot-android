# R3.1 — Báo cáo Kết quả Huấn luyện LoRA (`Cartavia-270M-VI-v0.1`)

- **Trạng thái:** `MEASURED` (huấn luyện thực tế trên Google Colab **Tesla T4**, `14,912.69 MiB` VRAM)
- **File số liệu gốc:** `research/cartavia-slm/training_outputs/work/r3_1_training_metrics.json` (`28,284` bytes, `sha256[:16] = 441777d0f5eabc86`)
- **Biểu đồ:**
  - `research/cartavia-slm/reports/charts/r3_1_loss_curves.png`
  - `research/cartavia-slm/reports/charts/r3_1_gpu_memory.png`

---

## 1. Cấu hình huấn luyện chính xác

| Tham số | Giá trị |
|---|---|
| Base model | `unsloth/gemma-3-270m-it` (mirror của `google/gemma-3-270m-it`) |
| Revision | `23cf460f6bb16954176b3ddcc8d4f250501458a9` |
| Dtype | **`torch.float32`** (`fp16=False`, `bf16=False`, `attn_implementation="eager"`) — khắc phục lỗi tràn số FP16 của Gemma 3 trên T4 |
| LoRA | `r = 16`, `lora_alpha = 32`, `lora_dropout = 0.05`, `target_modules = q/k/v/o/gate/up/down_proj` |
| Tham số trainable | **`3,796,992 / 271,895,168` (`1.3965%`)** |
| Dataset | `train.jsonl = 205`, `validation.jsonl = 30` (`PERMITTED` clean-room `v2.0.0`, assistant-only loss masking, `BOS == 1`) |
| Batch size / Epochs | `per_device_train_batch_size = 2`, `grad_accum = 4` (`eff_bs = 8`), `epochs = 3`, **`78/78` bước** |
| Optimizer / Schedule | `adamw_torch`, `lr = 1e-4`, `cosine`, `warmup_steps = 4` (tương thích `transformers` v5), `weight_decay = 0.01`, `max_grad_norm = 1.0`, `seed = 42` |
| `logging_nan_inf_filter` | `False` |

> **Ghi chú tương thích môi trường:** Phiên bản `transformers` v5 trên Colab đã loại bỏ tham số `warmup_ratio`; cấu hình thực chạy đã dùng `warmup_steps = 4` (≈ 5% của 78 bước). Không sử dụng adapter smoke cũ — mô hình được khởi tạo **mới hoàn toàn** từ base weights.

---

## 2. Đường cong Validation Loss (giảm đơn điệu 8/8 mốc)

| Optimizer Step | Validation Loss |
|---:|---:|
| 10 | `1.747093` |
| 20 | `1.624774` |
| 30 | `1.568003` |
| 40 | `1.530402` |
| 50 | `1.507820` |
| 60 | `1.504113` |
| 70 | `1.503202` |
| **78 (best)** | **`1.502681`** |

---

## 3. Kiểm chứng kỹ thuật & tài nguyên GPU (`MEASURED`)

| Chỉ số | Giá trị đo được | Kết quả |
|---|---:|:---:|
| Thời gian huấn luyện (`train_wall_s`) | `145.89 s` (`2m 23s` loop, `2m 54s` cả eval & reload) | `MEASURED` |
| Peak Allocated VRAM (R3.1, 78 steps) | **`4,175.56 MiB`** / `14,912.69 MiB` T4 | `MEASURED` |
| `lora_l2_delta` | **`1.760372`** (`> 0`) | `VERIFIED` |
| `frozen_base_max_abs_diff` | **`0.0`** | `VERIFIED` |
| `reloaded_deterministic_match` | **`True`** | `VERIFIED` |

---

## 4. Artifact Adapter & Bảo mật Git

Adapter chỉ lưu riêng tư (không commit weights vào Git):

| File | Kích thước (bytes) | `sha256[:16]` | Lưu trữ |
|---|---:|---|---|
| `adapter_model.safetensors` | `15,220,968` | `1bd384dc4ec61691` | Colab private (ignored in Git) |
| `adapter_config.json` | `1,203` | `e2644650562e561b` | Local gitignored (`training_outputs/`) |
| `trainer_state.json` | `17,102` | `16095ca74d2b85a5` | Colab private |
| `tokenizer.json` | `33,384,567` | `daab2354f8a74e70` | Colab private |
| `chat_template.jinja` | `1,654` | `af95fbef33b76a50` | Colab private |

> **Giới hạn:** Benchmark suy luận GGUF `Q4_K_M` qua `llama.cpp` trên thiết bị Android `4 GB` RAM vật lý đang **`PENDING`**.
