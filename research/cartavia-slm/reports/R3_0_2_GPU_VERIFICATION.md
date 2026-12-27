# CARTAVIA R3.0.2 — Live Tesla T4 GPU Smoke Test Verification

- **Status:** **`PASS`** *(executed live on Google Colab Tesla T4 via `colab-mcp`)*
- **Hardware:** `Tesla T4` (`14,912.69 MiB` VRAM, single visible GPU `CUDA_VISIBLE_DEVICES=0`)
- **Runtime:** `python 3.13.18` · `torch 2.14.1+cu130` · `transformers 5.27.1` · `peft 0.22.0`
- **Model:** `unsloth/gemma-3-270m-it` (mirror of `google/gemma-3-270m-it`)
- **Dataset:** `datasets/r3_0_smoke_eligible_64.jsonl` (`48` train / `16` eval clean-room fixtures, SHA-256 `45c4c4c229beff7398b69c2e93886b6b049a68e379e131bf2612b4df5e310ace`, **zero Gemini rows**)

## 1. Critical Empirical Discovery: Gemma 3 FP16 Overflow → FP32 Fix
| Run | Precision | Loss (Step 1 → 8) | Grad Norm | Eval Loss | LoRA L2 Δ | Peak Alloc VRAM | Status |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Attempt 1 | `fp16` | `0.0 → 0.0` | `nan` | `nan` | `0.0` | `3,073.99 MiB` | `FAILED` (FP16 overflow) |
| **Attempt 2 (Fix)** | **`fp32`** | **`4.4437 → 2.9983`** | **`12.38 → 4.57` (finite)** | **`3.2731`** | **`0.522406`** | **`3,441.89 MiB`** | **`PASS`** |

- **Root Cause:** Gemma 3 overflows `float16` dynamic range during forward/backward on Tesla T4 (which lacks native `bf16`). Because the 270M model's weights are only `1.08 GiB` in `fp32`, running `dtype=torch.float32` (`fp16=False, bf16=False`) completely eliminates `NaN` logits and fits inside `3.57 GiB` reserved VRAM out of `14.91 GiB`.

## 2. Acceptance Checklist (`R3.0.2_FP32_FIX`)
- `8/8` finite decreasing optimizer updates: **PASS** (`4.4437 → 4.3572 → 4.1289 → 3.6039 → 3.4298 → 3.2801 → 3.2597 → 2.9983`)
- Zero CUDA OOM / zero NaN / zero Inf: **PASS** (`peak_allocated=3,441.89 MiB`, `peak_reserved=3,572.0 MiB`)
- Trainable parameters: **`3,796,992` (`1.3965%`)**
- LoRA weights updated: **PASS** (`L2 Δ = 0.522406`)
- Frozen base unchanged: **PASS** (`max_abs_diff = 0.0`)
- Adapter saved (`48,614,305` bytes) & reloaded deterministically: **PASS** (`reloaded_deterministic_match = True`)
- Timing: `load = 1.31s`, `train = 76.34s` (`9.446s/step`, `3.39 ex/s`, `316.83 sup tok/s`), `val = 1.96s`.
- **Important:** Smoke adapter is **pipeline validation only** and is **NOT** reused as initialization for R3.1.

## 3. Single-Batch Overfit & Label Decoding Diagnostic (`VERIFIED`, `logging_nan_inf_filter=False`)
- **Decoded supervised label sequences:** `5/5` verified (`sup_shifted = [86, 83, 72, 92, 71]`, all `eot_in_sup = True`, BOS count `= 1`, prefix match `= True`).
- **10-step single-batch overfit (`bs=2`, `sup_tok=169`, `lr=2e-4`, `fp32`):**
  - Raw loss: **`4.4408 → 3.1234 → 2.5367 → 2.0905 → 1.6669 → 1.2954 → 0.9655 → 0.6777 → 0.4273 → 0.2382`** (`loss_dropped = true`, 10/10 finite positive)
  - Gradient norm: **`17.4648 → 8.7114 → 6.0012 → 5.7783 → 4.9771 → 4.6686 → 4.5881 → 4.6085 → 3.8417 → 2.6800`** (10/10 finite positive)
  - `lora_l2_delta = 2.185924` · `frozen_base_max_abs_diff = 0.0` · `peak_alloc_vram_mb = 5,689.14 MiB` · `peak_resv_vram_mb = 5,726.0 MiB`

