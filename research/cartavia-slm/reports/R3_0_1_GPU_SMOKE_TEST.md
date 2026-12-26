# CARTAVIA R3.0.1 — Private Kaggle Tesla T4 GPU Smoke Test

- **Status:** **`SUBMITTED — AWAITING KAGGLE GPU OUTPUT`** *(no GPU metrics fabricated)*
- **Private Notebook:** [`ngctnhong/cartavia-r3-0-1-gemma-270m-smoke-private`](https://www.kaggle.com/code/ngctnhong/cartavia-r3-0-1-gemma-270m-smoke-private) (`kernel_id: 155248741`, `version: 1`)
- **Dataset:** `r3_0_smoke_eligible_64.jsonl` (`48` train / `16` eval clean-room Kotlin `NarrativeComposer V2.3` fixtures, SHA-256 `45c4c4c229beff7398b69c2e93886b6b049a68e379e131bf2612b4df5e310ace`, **zero Gemini rows**).
- **Privacy:** `is_private = true`.

## 1. Blocker Resolution Verified
- Earlier Kaggle error `"Maximum batch GPU session count of 2 reached."` was **resolved** by cancelling both stale sessions (`388545659` and `388549408`).
- Earlier title error (`> 50` chars) was **resolved** with title `"CARTAVIA R3.0.1 Gemma 270M Smoke (Private)"` (`42` chars).
- GPU quota confirmed wide open: **`108,000s` total / `0s` used / `0s` reserved**.

## 2. T4-Safe Smoke Configuration Submitted
- `CUDA_VISIBLE_DEVICES=0` (disables `nn.DataParallel` overhead on dual-T4).
- `PYTORCH_CUDA_ALLOC_CONF=expandable_segments:True`.
- `dtype=torch.float16`, `attn_implementation="eager"`, `use_cache=False`, `gradient_checkpointing=True`, `enable_input_require_grads()`.
- Profile A: `per_device_train_batch_size=2`, `gradient_accumulation_steps=16` (`effective_batch_size=32`), with automatic Fallback B (`bs=1, ga=32`) on OOM.
- Captures: 9 CUDA memory snapshots, per-step `r3_0_1_training_log.jsonl`, weight L2 delta, frozen-base check, adapter save/reload, and 10 base-vs-adapter inference comparisons.

## 3. Current Poll Result (Honest Status)
- `get_notebook_session_status` → `{}`
- `list_notebook_session_output` → `{"log": ""}`
- **Action to harvest:** When Kaggle's runner completes (or after triggering **Run All** manually in the Kaggle UI if the batch queue stays idle), download `r3_0_1_smoke_metrics.json` and `r3_0_1_training_log.jsonl` into `research/cartavia-slm/reports/`.
