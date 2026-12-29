# R3.2.7 — Phân tích Kết quả Thực nghiệm Kaggle (P1/P2/P3 & Mini-Training)

- **Nguồn artifact gốc:** `ngctnhong/cartavia-r3-2-prompt-ablation-minitrain-private` (Version `1`, trạng thái **`COMPLETE`**, Tesla T4 `14,911.69 MB` VRAM)
- **Môi trường:** `Python 3.13.16`, `PyTorch 2.11.0+cu130`, `Transformers 5.27.1`, `PEFT 0.22.0`
- **Model nền:** `unsloth/gemma-3-270m-it` (`torch.float32`, `attn_implementation="eager"`)
- **Kiểm tra toàn vẹn:** **`300/300`** output ablation, **`180/180`** output mini-training, **`0`** lỗi traceback/CUDA/NaN trong log, **`0`** giá trị loss/metric không hữu hạn.
- **Dữ liệu số máy đọc:** [`R3_2_7_METRICS.json`](R3_2_7_METRICS.json)

## 1. Checksum SHA-256 artifact thô (đã lưu cục bộ ngoài Git công khai)

| Tệp | Kích thước | SHA-256 |
|---|---:|---|
| `r3_2_kaggle_summary.json` | 7,699 B | `19A0F1F9F92BCE33210D26CC617DEEA58A0FC04FD754C3924232391C51AD56BC` |
| `r3_2_ablation_outputs.jsonl` | 133,119 B | `30686523F34B722551A83C43C8089899BFD4A34900DB07C7474B78B4E7B049F1` |
| `r3_2_arm_outputs.jsonl` | 185,790 B | `8D45D4BA0A8499A19412193F59D18CED60B4F3EA746CFCBB8C1915526B528D8F` |
| `cartavia-r3-2-prompt-ablation-minitrain-private.log` | 201,742 B | `89C70B9AE2493CB9D300CBBEF9E832F1DED9EBC94211EC2508B4EFF9DC2B0070` |

## 2. Kết quả Zero-Shot Ablation (`n = 60` mỗi cấu hình)

| Cấu hình | Non-empty | Vietnamese | Strict Pass | Translated Name | EN Card Mention | Mean Tokens |
|---|---:|---:|---:|---:|---:|---:|
| `P1_greedy` | 5.00% (3/60) | 5.00% | 1.67% | 0 | 2 | 5.63 |
| `P2_semantic_greedy` | 3.33% (2/60) | 3.33% | 3.33% | 0 | 0 | 2.40 |
| `P2_semantic_temp03` | 5.00% (3/60) | 3.33% | 3.33% | 0 | 0 | 2.63 |
| `P3_narrative_greedy` | 100.00% | 10.00% | **0.00%** | 0 | 0 | 70.75 |
| `P3_narrative_temp03` | 100.00% | 20.00% | **0.00%** | 0 | 0 | 77.85 |

**Nhận xét:** Base `gemma-3-270m-it` zero-shot không tuân thủ hợp đồng đầu ra tiếng Việt trên cả 3 định dạng (`P1`/`P2` sụp về rỗng `95–97%`; `P3` phản hồi nhận xét bằng tiếng Anh về JSON thay vì tổng hợp Tarot). SFT là bắt buộc.

## 3. So sánh Mini-Training Không Tên Lá (`78` steps, `205` train / `30` val, FP32, `r=16, α=32, lr=1e-4, seed=42`)

| Chỉ số | `P2_NO_CARD_NAME` (n=90) | `P3_NARRATIVE_PLAN` (n=90) | `v0.1` matched (n=60) |
|---|---:|---:|---:|
| `eval_loss` (step 78) | **`1.6074`** | `1.6598` | *(P1 legacy)* |
| Peak GPU VRAM | `3,293.76 MB` | `2,805.23 MB` | — |
| Train wall time | `127.98 s` | `113.29 s` | — |
| Non-empty rate | **100.0%** (90/90) | **100.0%** (90/90) | 100.0% (60/60) |
| Sentence completion | 98.89% (89/90) | 98.89% (89/90) | 98.33% (59/60) |
| Vietnamese diacritics | **100.0%** | **100.0%** | — |
| Translated card names | **0 (0.0%)** | **0 (0.0%)** | 4 (6.67%) |
| Any EN card mention | **0 (0.0%)** | **0 (0.0%)** | 3 (5.00%) |
| CJK / Severe rep / Safety | **0 / 0 / 0** | **0 / 0 / 0** | — |
| Suspect spelling | **0** | **0** | — |
| **Strict pass rate** | **100.0% (90/90)** | **100.0% (90/90)** | **93.33% (56/60)** |
| Mean / Max tokens | 83.56 / 120 | 81.61 / 120 | 75.10 / — |

**Lộ trình `eval_loss`:**
- `P2_NO_CARD_NAME`: step 20 `1.7377` → step 40 `1.6420` → step 60 `1.6102` → step 78 **`1.6074`**
- `P3_NARRATIVE_PLAN`: step 20 `1.7962` → step 40 `1.6916` → step 60 `1.6623` → step 78 **`1.6598`**

**Paired Bootstrap 95% CI:**
- `P2_NO_CARD_NAME` vs `v0.1` (`n=60` matched): **`+6.67%` CI `[+1.67%, +13.33%]`** (`4` cải thiện, `0` hồi quy).
- `P3_NARRATIVE_PLAN` vs `v0.1` (`n=60` matched): **`+6.67%` CI `[+1.67%, +13.33%]`**.
- `P2` vs `P3` `strict_pass` (`n=90`): `0.00%` (trần 100%).
- `P2` vs `P3` tokens (`n=90`): `+1.94` CI `[-1.54, +5.46]`.

**Xác minh liên hệ dịch tên lá bài trên `v0.1`:** `22/24` (`91.67%`) bản ghi dịch tên lá bài trên toàn bộ `280` mẫu `v0.1` có đồng thời tên lá tiếng Việt trong prompt đầu vào.

## 4. Kiểm tra định tính thực tế (tại sao chọn `P2`, không chọn `P3`)

1. **Đa dạng mở câu vượt trội của `P2`:** `P3` mở đầu **`52/90` (`57.8%`)** mẫu bằng `"Trong quá khứ, bạn đã"` (kể cả trên trải bài không phải PPF), thậm chí bịa ngữ cảnh `"Trong cuộc hẹn sắp tới"` (`R23_CHAL_010`). `P2` phân tán hơn (`31/90` `"Trong tình huống này, bạn"`, `22/90` `"Trong quá khứ, bạn đã"`, `10/90` `"Trong tình huống hiện tại,"`).
2. **Bảo toàn cấu trúc ngữ nghĩa:** `P2` giữ rõ `FOCUS`, `INTENT`, `EMOTION`, `SPREAD`, `ROLE|ORIENTATION|MEANING`; `P3` làm mất nhãn `UPRIGHT`/`REVERSED`, `INTENT`, và gộp quá cứng vào 3 trường cố định.
3. **Lưu ý làm sạch bắt buộc cho R3.3 (do lỗi kết hợp khi regex xóa tên lá trong v2.0.0):**
   - Trong dữ liệu mini-train R3.2.5, regex thay tên lá thành `"lá bài này"` khiến model học lặp cụm `"lá bài này"` và `"Khi bạn đảo ngược"`.
   - Một số cặp phản thực (`R23_CF_009`, `varied=intent`) cho output trùng hệt vì tín hiệu `INTENT` trên tập 205 mẫu chưa đủ mạnh.
   - **Giải pháp R3.3:** Sinh mới trực tiếp **800 target không tên lá tự nhiên** bằng `Qwen/Qwen2.5-7B-Instruct` (không dùng regex cắt vá trên target cũ), siết đa dạng mở câu, cấm cụm tiên tri nhẹ (`"sắp tới sẽ..."`), và tách rõ cặp phản thực `ORIENTATION`/`FOCUS`/`INTENT`/`EMOTION`.

## 5. Quyết định Cổng R3.2.7

- **Quyết định:** **`GO_P2`** *(chọn `P2_semantic_only` không tên lá làm biểu diễn đầu vào cho `cartavia-sft-vi-clean-2.1.0`)*
- **Lưu ý phạm vi:** Thử nghiệm mini-train thay đổi đồng thời cả định dạng prompt (bỏ tên lá) và target (đã xóa tên lá) — đây là can thiệp kết hợp (`combined intervention`), không quy kết riêng cho prompt.
- **Chỉ số biên tập (`naturalness`, `coherence >= 4.0/5`):** **`PENDING`** *(sẽ chấm độc lập ở R3.3 và R3.5)*.
- **Bước tiếp theo:** Triển khai song song **G4.14** (Internal Beta `V3.1.1`) và **R3.3** (sinh 800 mẫu `P2` sạch bằng `Qwen2.5-7B-Instruct` trên Kaggle Tesla T4 riêng tư).
