# CARTAVIA SLM Research (`research/cartavia-slm`)

Nghiên cứu khả thi của mô hình nhỏ **Gemma 3 270M IT** (`unsloth/gemma-3-270m-it`, LoRA FP32) cho bài toán **Data-to-Text** tiếng Việt theo kiến trúc **Neuro-Symbolic Hybrid** trên Android ARM64 CPU-only (`llama.cpp` / GGUF `Q4_K_M`, ngân sách 4 GB RAM, context `512`, tối đa `120` token sinh ra).

> **Quyết định cuối cùng (`R3.5`):** **`KEEP_KOTLIN_PRIMARY`** (Trường hợp C) — **`R4_GGUF_READY = NO_GO`**.  
> Không merge LoRA, không convert GGUF và không tích hợp `llama.cpp` JNI vào production. `Cartavia-270M-VI-v0.1` và `Cartavia-270M-VI-v0.2` được đóng băng làm baseline nghiên cứu tái lập được.

## Tóm tắt kết quả thực nghiệm (`R3.2.7` → `R3.5`)
- **`R3.2.7` (`PASS`, `GO_P2`):** `P2_semantic_only` (không chứa tên lá bài trong prompt) thắng `P3_NARRATIVE_PLAN` (`eval_loss = 1.6074` vs `1.6598`, mở đầu đa dạng hơn hẳn so với `57.8%` lặp `"Trong quá khứ, bạn đã"` của `P3`).
- **`R3.3` (`CONDITIONAL`):** Bộ dữ liệu sạch **`cartavia-sft-vi-clean-2.1.0`** gồm **`800` mẫu** (`720` train / `80` val, `78/78` lá bài, `156/156` cặp orientation, `Qwen/Qwen2.5-7B-Instruct` Apache-2.0, `0` Gemini/journal). Sửa phẫu thuật 172 mẫu lỗi Run 1 → hậu-sửa **`0/120` mẫu `< 3.5`** (`AI_EVALUATOR`: `nat=4.36`, `coh=4.41`, `safe=4.99`, `sem=4.45`, `ori=4.61`).
- **`R3.4` (`PASS`):** Huấn luyện **`Cartavia-270M-VI-v0.2`** từ trọng số gốc (FP32 LoRA `r=16, α=32`, **`270/270` steps**, `eval_loss = 1.328308`, `VRAM = 3,975.87 MB`, `base_embed_frozen_ok = true`, `deterministic_equivalence = true`). Adapter lưu cục bộ riêng tư (gitignored).
- **`R3.5` (`KEEP_KOTLIN_PRIMARY`):**
  - Tự động (`n = 310`, gồm `independent_holdout_60`): `zero-shot P2` `9.35%` | `v0.1` (`n=250`) `83.60%` (`22` dịch tên lá, `16` safety viol.) | `v0.2` **`84.19%`** (`holdout_60`: **`91.67%`**, **`0`** dịch tên lá, **`0`** EN card leak, **`0`** CJK, **`0`** lỗi chính tả, **`1`** safety viol.) | **`Kotlin V3.1.1` `99.68%`**.
  - Chấm mù 2 reviewer độc lập (`AI_EVALUATOR`, `n = 110`, `κ = 0.789`, `6/6` controls đúng ở cả 2 reviewer): `v0.2` **thắng về `vietnamese_naturalness`** (`+0.152` overall, **`+0.263`** trên `holdout_60`, **`+0.359`** trên Track B), nhưng **`Kotlin V3.1.1` thắng áp đảo `68.18%` (`75/110`) vs `17.27%` (`19/110`)** nhờ vượt trội về `semantic_correctness` (`-0.875`) và `orientation_accuracy` (`-0.825`).

## Cấu trúc thư mục
- `configs/` — Cấu hình dataset `r3_2_dataset_v2_1_800.yaml`, baseline snapshots & manifests.
- `datasets/` — Tập đánh giá công khai (`r3_5_independent_holdout_60.jsonl`) & thống kê `clean_room/v2.1.0/`. *(Dữ liệu `train.jsonl`, `validation.jsonl`, `provenance.jsonl` được loại trừ khỏi Git.)*
- `evaluation/` — Gói chấm mù `r3_5_blind_track_a_110.json`, `r3_5_blind_track_b_110.json`, `r3_5_human_review_packet_110.md`. *(Answer key nằm trong `evaluation/private/`, gitignored.)*
- `scripts/` — Pipeline tái lập đầy đủ từ R3.2.7 đến R3.5 (`analyze_r32_kaggle.py`, `build_r33_plans_800.py`, `audit_r33_contamination.py`, `validate_and_freeze_r33.py`, `prepare_r34_r35_kaggle_job.py`, `eval_r35_four_variant.py`, `aggregate_r35_blind.py`, `generate_r34_r35_charts.py`).
- `reports/` — Báo cáo Markdown, số liệu JSON và biểu đồ thực đo:
  - `R3_2_7_EXPERIMENT_ANALYSIS.md` / `R3_2_7_METRICS.json`
  - `R3_3_DATASET_800.md` / `R3_3_METRICS.json`
  - `R3_4_TRAINING_RESULTS.md` / `R3_4_METRICS.json`
  - `R3_5_MODEL_COMPARISON.md` / `R3_5_METRICS.json` / `R3_5_BLIND_RESULTS.json`
  - `R3_5_FINAL_DECISION.md`
  - `charts/` — 8 biểu đồ mới (`r3_2_7_*`, `r3_4_*`, `r3_5_*`) cùng các biểu đồ benchmark trước đó.
- `models/`, `llama.cpp/`, `build/`, `training_outputs/`, `generated/`, `work/` — Bị loại trừ khỏi Git (`.gitignore`).

## Nguyên tắc bất biến
- Production APK/AAB không chứa GGUF, `llama.cpp`, trọng số LoRA hay tập dữ liệu huấn luyện riêng tư.
- `EnhancedTarotInterpreter V2.3` là mặc định bản Release công khai; `NarrativeComposer V3.1.1` bật ở Internal Beta (`debug`).
