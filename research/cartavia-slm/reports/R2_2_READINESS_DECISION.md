# CARTAVIA R2.2 + R3.0 — Quyết Định Sẵn Sàng (`R2_2_READINESS_DECISION.md`)

## Bốn Quyết Định Tách Biệt

| Trục Đánh Giá | Quyết Định | Tóm tắt Căn cứ |
| :--- | :---: | :--- |
| **`DATASET_QUALITY`** | **`CONDITIONAL_READY`** | `1,404/1,404` mẫu `train+val` đã rà soát từng dòng (`bad_lines=0`), 17 cụm từ cờ giảm **`36 → 0`**, đánh giá mù hiệu chuẩn (`18/18` mẫu âm bị `REJECT`) cho **`v1.2.0` thắng `93/120` (`77.5%`)** trước `v1.1.0` (`mean 85.43 → 89.64`, `PPF +6.72`, `SCA +5.04`). Vẫn ở `CONDITIONAL_READY` vì chưa có đánh giá của biên tập viên người thật và chưa có reviewer khác họ model. |
| **`TRAINING_ELIGIBILITY`** | **`RESTRICTED`** | `v1.0.0`, `v1.1.0`, và `v1.2.0` đều bắt nguồn từ đầu ra phiên agent Gemini (`TRAINING_RESTRICTED` / `TRAINING_PERMISSION_UNVERIFIED`, `COMMERCIAL_DISTRIBUTION_UNVERIFIED`). Theo Gemini API Additional ToS (Use Restrictions), việc viết lại target không tự xóa bỏ ràng buộc nguồn gốc. **Phát hiện quan trọng:** `internal_metadata.fallback_synthesis_vi` của `NarrativeComposer V2.3` chỉ là khung tổng quan (`101/120 REJECT` khi đứng độc lập), nên **không** đủ chất lượng làm target clean-room cuối cùng cho full R3. |
| **`TRAINING_PIPELINE`** | **`BLOCKED`** | Run 1 trên Kaggle Tesla T4 (`14.56 GiB`) chạy thật, tải thành công `unsloth/gemma-3-270m-it` (`236` tensors, `torch 2.11.0+cu130`, `transformers 5.27.1`, `peft 0.22.0`), và bắt đúng lỗi `CUDA out of memory` tại `per_device_train_batch_size=8` + `nn.DataParallel`. Run 2 đã sửa T4-safe (`CUDA_VISIBLE_DEVICES=0`, `gradient_checkpointing=True`, `bs=2, grad_accum=16`) và submit trên slug private mới nhưng Kaggle runner chưa trả log/output (`time_used=0s`, `r3_0_smoke_metrics.json` `404`). |
| **`FULL_R3_DECISION`** | **`BLOCKED`** | Chưa khởi chạy full 3-epoch R3 (`117` steps) cho đến khi đồng thời giải quyết 2 điều kiện: (1) xác nhận hoàn tất smoke test Run 2 trên Tesla T4 để lấy `sec_per_step` và `peak VRAM` thực tế; (2) thay thế target bằng bộ **clean-room `TRAINING_PERMITTED`** (biên tập viên người thật hoặc teacher open-weights giấy phép permissive trên `SemanticContentPlan` của CARTAVIA). |

## Tóm tắt Kỹ thuật Đã Xác minh
- **Tokenizer Parity (`R2_2_TOKENIZER_PARITY.md`):** Chênh `262,145` vs `262,144` chỉ là `+1` added token `<image_soft_token>: 262144`; GGUF khớp `tokens=262,144, bos=2, eos=106, pad=0`; parity `100/100` prompt tiếng Việt.
- **Bảo toàn dữ liệu:** `v1.0.0` (6/6 file), `v1.1.0` (3/3 split) và `v1.2.0/test.jsonl` (sealed) khớp SHA-256 nguyên bản byte-for-byte.
- **Leakage (`R2_2_DATA_LEAKAGE_REPORT.json`):** `exact / normalized / near-dup (Jaccard>=0.70)` = **`0 / 0 / 0`**.
- **Counterfactual (`R2_2_COUNTERFACTUAL_EVALUATION.md`):** `52` cặp (`104` case), `avg Jaccard = 0.2542`, + `40` tổ hợp 3 lá chưa từng gặp (`unseen_combos_eval.jsonl`).
- **Notebook R3:** Đã cập nhật cấu hình T4-safe, `eval_steps=13`, `save_steps=13`, `EarlyStoppingCallback(3)`, `warmup_ratio=0.08`, `max_grad_norm=1.0`, provenance gate (`CONFIRM_CLEANROOM_ELIGIBLE = False`), `ast.parse` sạch cả 6 code cell.
