# CARTAVIA R3.0 — Private Kaggle Tesla T4 GPU Smoke Test (`R3_0_GPU_SMOKE_TEST.md`)

- **Trạng thái Pipeline:** **`BLOCKED`** *(Run 1 chạy thật trên T4 nhưng gặp OOM có ích; Run 2 đã sửa triệt để và submit nhưng Kaggle GPU queue chưa trả kết quả thực thi — **không bịa số đo**).*
- **Quyền dữ liệu:** Chỉ sử dụng **64 clean-room fixtures** (`48` train / `16` eval từ Kotlin `NarrativeComposer V2.3`, `TRAINING_PERMITTED`). **Không** upload bất kỳ dòng dữ liệu Gemini nào (`v1.0.0–v1.2.0`).
- **Quyền riêng tư:** Toàn bộ notebook đều đặt **`is_private: true`**.

## 1. Kết quả Thực tế **Run 1** (`version 1`, `kernel_id: 154950292`)
- **Notebook:** [`ngctnhong/cartavia-r3-0-gemma-3-270m-smoke-test-private`](https://www.kaggle.com/code/ngctnhong/cartavia-r3-0-gemma-3-270m-smoke-test-private)
- **Phần cứng & Môi trường thực tế đã xác nhận:**
  - GPU: **`Tesla T4`** (`14.56 GiB` VRAM)
  - `python 3.13.16` · `torch 2.11.0+cu130` · `transformers 5.27.1` · `peft 0.22.0`
  - Model tải thành công: `unsloth/gemma-3-270m-it` (`236` tensors, bản mirror công khai của `google/gemma-3-270m-it`)
  - Tokenize & assistant-only masking: `train=48` (`531.96 ex/s`), `eval=16` (`592.32 ex/s`), `all_masked=0`, `bos_count==1`
- **Lỗi thật bắt được (`ERROR` tại step 0 backward):**
  - `torch.OutOfMemoryError: CUDA out of memory. Tried to allocate 2.88 GiB. GPU 0 has a total capacity of 14.56 GiB...` (`13.57 GiB` đang dùng: `10.06 GiB` allocated + `3.30 GiB` reserved).
  - **Nguyên nhân:** `per_device_train_batch_size=8` + Kaggle bật **`nn.DataParallel`** (cảnh báo trong log) + chưa bật `gradient_checkpointing`.

## 2. Bản sửa **Run 2** (`kernel_id: 155241505`)
- **Notebook:** [`ngctnhong/cartavia-r3-0-gemma-3-270m-smoke-v2-private`](https://www.kaggle.com/code/ngctnhong/cartavia-r3-0-gemma-3-270m-smoke-v2-private)
- **Các sửa đổi T4-safe đã áp dụng:**
  1. `os.environ["CUDA_VISIBLE_DEVICES"] = "0"` (tắt `nn.DataParallel`).
  2. `os.environ["PYTORCH_CUDA_ALLOC_CONF"] = "expandable_segments:True"`.
  3. Đổi `torch_dtype` (deprecated) → `dtype=torch.float16`.
  4. `base_model.config.use_cache = False` + `gradient_checkpointing_enable()` + `enable_input_require_grads()`.
  5. Giữ nguyên **`effective_batch_size = 32`** qua `per_device_train_batch_size = 2`, `gradient_accumulation_steps = 16`.
- **Trạng thái hiện tại:** `get_notebook_session_status` trả `{}` và `log` rỗng (`gpu_quota.time_used = 0s`, `time_reserved = 0s`). File `r3_0_smoke_metrics.json` trả `404` vì Kaggle runner chưa xuất output.
- **Ước tính thời gian `117` step (3 epochs):** Chưa công bố số đo do Run 2 chưa trả `sec_per_step` thực tế.

## 3. Hành động Tiếp theo Để Hoàn tất R3.0
- Mở [notebook Run 2 trên Kaggle](https://www.kaggle.com/code/ngctnhong/cartavia-r3-0-gemma-3-270m-smoke-v2-private), nhấn **Run All** thủ công hoặc chờ Kaggle queue hoàn tất để thu `r3_0_smoke_metrics.json` (tối đa 8 step).
