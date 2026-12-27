# R3.2.3 & R3.2.4 — Thử nghiệm Biến thể Prompt (`P1 / P2 / P3`) & Ablation trên GPU

- **Trạng thái chuẩn bị dữ liệu (`P1 / P2 / P3`):** **`VERIFIED`** — `research/cartavia-slm/datasets/evaluation/r3_2_ablation_prompts_60.jsonl` (`60` ca phân tầng: `40` generalization + `20` counterfactual).
- **Trạng thái thực thi GPU (`R3.2.4`):** **`GPU_QUEUED`** trên **Kaggle Private Tesla T4** (`ngctnhong/cartavia-r3-2-prompt-ablation-minitrain-private`, `is_private = true`, `enable_gpu = true`). Chưa có số liệu suy luận trả về tại thời điểm đóng báo cáo; **không suy diễn hoặc tạo số liệu giả**.

---

## 1. Thiết kế 3 biến thể prompt đồng bộ (`r3_2_prompt_variants.py`)

| Biến thể | Mô tả | Chứa tên lá bài? | Max độ dài (ký tự) |
|---|---|---:|---:|
| `P1_existing` | Đầu ra gốc của `CompactPlanSerializer` | Có (`EN/VI`) | *(gốc)* |
| `P2_semantic_only` | Chỉ giữ `focus`, `intent`, `emotion`, `spread`, `role`, `orientation`, nghĩa lõi & quy tắc an toàn | **Không (`0%`)** | `774` |
| `P3_narrative_plan` | JSON gọn gồm `central_observation`, `tension`, `possible_direction`, `tone` | **Không (`0%`)** | `624` |

## 2. Cấu hình Ablation đã đẩy lên Kaggle Private T4

- Model: `unsloth/gemma-3-270m-it` (`torch.float32`, `attn_implementation="eager"`).
- `5` cấu hình giải mã × `60` prompt = `300` suy luận:
  - `P1_greedy`
  - `P2_semantic_greedy`
  - `P2_semantic_temp03` (`temperature=0.3, top_p=0.9, top_k=30, repetition_penalty=1.1`)
  - `P3_narrative_greedy`
  - `P3_narrative_temp03`
- **Colab MCP:** Trả lỗi `Unknown tool: get_cells` trong phiên này nên chuyển sang Kaggle CLI (`2.2.5`), đã xác thực và đẩy thành công Version 1 (quota còn `108,000 s` / tuần).

## 3. Lệnh thu kết quả & chấm nghiêm ngặt sau khi job `COMPLETE`

```powershell
kaggle kernels status ngctnhong/cartavia-r3-2-prompt-ablation-minitrain-private
kaggle kernels output ngctnhong/cartavia-r3-2-prompt-ablation-minitrain-private -p "$env:USERPROFILE\cartavia_r32_out"
```
Sau đó chạy `analyze_r32_kaggle.py` để chấm bằng `r2_4_grounding_validator_v2_structured_scoped`.
