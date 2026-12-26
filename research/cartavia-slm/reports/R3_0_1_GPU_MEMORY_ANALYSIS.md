# CARTAVIA R3.0.1 — GPU Memory Analysis (Tesla T4, 14.56 GiB VRAM)

## 1. Verified Run 1 Failure Analysis (`R3.0`, `kernel_id: 154950292`)
- **Hardware:** `Tesla T4` (`14.56 GiB` VRAM).
- **Failure:** `torch.OutOfMemoryError` at step 0 backward (`Tried to allocate 2.88 GiB`, `13.57 GiB` already in use: `10.06 GiB` allocated + `3.30 GiB` reserved).
- **Root causes identified:**
  1. `per_device_train_batch_size=8` × `seq_len=512` × `vocab_size=262,144` produces massive logits/cross-entropy tensors (`fp32` logits alone: **`8 × 512 × 262,144 × 4 bytes = 4.00 GiB`**; `fp16` logits: **`2.00 GiB`**).
  2. Kaggle's dual-T4 environment activated `nn.DataParallel`, duplicating buffers and warnings.
  3. `gradient_checkpointing` was disabled (`use_cache=True`).

## 2. Theoretical Logits Memory Comparison (Estimated, `vocab = 262,144`, `seq_len = 512`)

| Configuration | `fp16` Logits | `fp32` Logits | Status |
| :--- | :---: | :---: | :--- |
| Run 1 (`bs=8`, no ckpt, DP) | `2.00 GiB` | `4.00 GiB` | `VERIFIED OOM` (`13.57 GiB` used) |
| **R3.0.1 Profile A (`bs=2, ga=16`, ckpt, single GPU)** | **`0.50 GiB`** | **`1.00 GiB`** | `SUBMITTED (estimated safe on 14.56 GiB)` |
| **R3.0.1 Fallback B (`bs=1, ga=32`, ckpt, single GPU)** | **`0.25 GiB`** | **`0.50 GiB`** | `SUBMITTED (estimated ultra-safe fallback)` |

## 3. Verification Status
- Actual 9-point CUDA memory timeline for `R3.0.1` (`1_before_model_load` → `9_after_cleanup`) is **pending Kaggle output** from `kernel_id: 155248741`. No measured numbers are fabricated.
