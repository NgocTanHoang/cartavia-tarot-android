# R3.4 — Kết quả huấn luyện `Cartavia-270M-VI-v0.2` (FP32 LoRA)

## 1. Cấu hình & Môi trường thực thi
- **Kaggle Kernel:** `ngctnhong/cartavia-r3-4-train-v02-private` (`v1`, `COMPLETE`, private)
- **GPU:** `Tesla T4` (`15,636.04 MB VRAM`)
- **Base model:** `unsloth/gemma-3-270m-it` (tải mới từ trọng số gốc, **không** tiếp nối adapter v0.1)
- **Dataset:** `cartavia-sft-vi-clean-2.1.0` (`720` train / `80` val, `P2_semantic_only_no_card_names`)
- **Precision:** `FP32` (`fp16=False`, `bf16=False`, ổn định số học hoàn toàn)
- **LoRA:** `r=16`, `lora_alpha=32`, `lora_dropout=0.05`, 7 module (`q/k/v/o/gate/up/down_proj`)
- **Optimizer / Lịch học:** `adamw_torch`, `lr=1e-4`, `cosine`, `warmup=14`, `bs=2`, `grad_accum=4` (`eff_bs=8`), **`3` epochs = `270` optimizer steps**
- **Môi trường:** `Python 3.13.16`, `torch 2.11.0+cu130`, `transformers 5.27.1`, `peft 0.22.0`

## 2. Kết quả chẩn đoán & Kiểm định trước/sau huấn luyện
| Chỉ tiêu | Yêu cầu | Thực tế đo được | Trạng thái |
|---|---:|---:|---|
| Diagnostic raw loss | Hữu hạn, `> 0` | `2.4889` | PASS |
| Diagnostic max grad norm | Hữu hạn | `3.6513` | PASS |
| Global optimizer steps | `270` | **`270`** | PASS |
| Best validation loss | Hữu hạn, giảm ổn định | **`1.328308`** (step 270; so với R3.2 mini-train `1.6074`, **-0.2791**) | PASS |
| Train wall time | — | `498.02 s` (`8.3 phút`) | PASS |
| Throughput | — | `4.34 ex/s`, `345.8 sup_tok/s` | PASS |
| Peak allocated VRAM | `< 15,636 MB` | `3,975.87 MB` | PASS |
| Trainable / Total params | LoRA | `3,796,992 / 271,895,168` (`1.40%`) | PASS |
| Vocab size before == after | Không đổi | `262,144 == 262,144` | PASS |
| Base embedding frozen | `true` | **`true`** | PASS |
| LoRA B weight norm delta | `> 0` | `0.0 → 20.731433` | PASS |
| Fresh reload verified | `true` | **`true`** | PASS |
| Deterministic equivalence | `true` | **`true`** | PASS |
| `max_input_tokens` (train/val) | `<= 320` | `263 / 277` (`0` vượt) | PASS |
| `max_total_tokens` (train/val) | `<= 512` | `379 / 384` (`0` vượt) | PASS |
| `zero_supervised / bad_bos / bad_end` | `0` | **`0 / 0 / 0`** | PASS |
| Train targets `> 120` Gemma tokens | Lưu ý | `49 / 720` (val: `6 / 80`) — giải thích 9/310 ca chạm giới hạn `max_new_tokens=120` | NOTE |

## 3. Artifact & Checksums (riêng tư, gitignored)
- Lưu trữ cục bộ tại: `research/cartavia-slm/training_outputs/Cartavia-270M-VI-v0.2/`
- `adapter_model.safetensors`: `15,220,968 B` — SHA-256: `4c517a48f6c622741b421e33c2231aa2f131020cbf5a29e7551e35298341a98a`
- `Cartavia-270M-VI-v0.2-adapter.zip`: `14,112,391 B` — SHA-256: `4C57BAF7FDE85E85F09426D4FDB3985DCCBA41586F4CD826A27A259BEFA9E542`
- **Chưa merge LoRA, chưa convert GGUF** (tuân thủ nghiêm ngặt quy định R3.4).
- Adapter gốc `Cartavia-270M-VI-v0.1` được giữ nguyên bất biến.
