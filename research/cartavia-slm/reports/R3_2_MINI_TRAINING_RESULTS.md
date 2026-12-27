# R3.2.5 — Thử nghiệm Huấn luyện Nhỏ Không Tên Lá (`Arm A: P2` vs `Arm B: P3`)

- **Trạng thái thực thi GPU:** **`GPU_QUEUED`** trên **Kaggle Private Tesla T4** (`ngctnhong/cartavia-r3-2-prompt-ablation-minitrain-private`). **Chưa có số liệu `eval_loss`, `VRAM` hay output sinh ra** — không giả định kết quả trước khi job kết thúc.
- **Trạng thái dữ liệu đầu vào đã kiểm chứng cục bộ (`VERIFIED`):**
  - Nguồn duy nhất: `research/cartavia-slm/datasets/clean_room/v2.0.0/{train,validation}.jsonl` (`205` train / `30` val, 100% `PERMITTED` clean-room `Qwen2.5-7B-Instruct` Apache-2.0; `0` dữ liệu Gemini, `0` dữ liệu nhật ký người dùng).
  - Loại bỏ sạch tên lá bài ở **cả prompt và target** bằng regex `(?:lá\s+bài\s+)?<card_name>` + chuẩn hóa `"chiều xuôi"`/`"chiều ngược"` → **`residual_card_name_leaks = 0 / 235`**.

---

## 1. So sánh 2 nhánh đã cấu hình trong Kaggle Job (cùng seed & hyperparameter với R3.1)

| Tham số | Arm A (`P2_NO_CARD_NAME`) | Arm B (`P3_NARRATIVE_PLAN`) |
|---|---|---|
| Base model | `unsloth/gemma-3-270m-it` (mới hoàn toàn) | `unsloth/gemma-3-270m-it` (mới hoàn toàn) |
| Precision / Attention | `torch.float32`, `eager` | `torch.float32`, `eager` |
| LoRA | `r=16, alpha=32, dropout=0.05`, 7 proj modules | `r=16, alpha=32, dropout=0.05`, 7 proj modules |
| Hyperparams | `epochs=3, lr=1e-4, eff_bs=8, warmup_steps=4, seed=42` | `epochs=3, lr=1e-4, eff_bs=8, warmup_steps=4, seed=42` |
| Prompt format | `P2_semantic_only` (không tên lá) | `P3_narrative_plan` (JSON không tên lá) |
| Target format | `target_clean` (`0` tên lá) | `target_clean` (`0` tên lá) |
| Đánh giá sau huấn luyện | `60` ablation + `30` val = `90` mẫu | `60` ablation + `30` val = `90` mẫu |

## 2. Điều kiện mở cổng `DATASET_800_EXPANSION_READY`

Chỉ chuyển trạng thái `cartavia-sft-vi-clean-2.1.0` (`800` mẫu) từ `PREPARED_NOT_GENERATED` sang sinh dữ liệu khi Arm chiến thắng đạt:
1. `translated_card_name_hits == 0` (hoặc giảm về mức `0%`).
2. `strict_pass_rate` cải thiện rõ rệt so với `91.43%` của `v0.1`.
3. Kiểm định `eval_loss` hội tụ ổn định và không có lỗi chính tả mới đáng kể.
