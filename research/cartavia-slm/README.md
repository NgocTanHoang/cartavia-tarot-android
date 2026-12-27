# CARTAVIA SLM Research (`research/cartavia-slm`)

Nghiên cứu tính khả thi của mô hình **Gemma 3 270M IT** (`unsloth/gemma-3-270m-it-GGUF`, `Q4_K_M`) cho bài toán **Data-to-Text** tiếng Việt theo kiến trúc **Neuro-Symbolic Hybrid** trên Android ARM64 CPU-only.

## Cấu trúc thư mục
- `configs/` — Snapshot baseline (`baseline_g4103.json`), manifest model (`model_manifest.json`).
- `benchmark/` — Script benchmark ADB (`run_android_benchmark.py`), script kiểm tra zero-shot.
- `samples/` — Tập mẫu nghiên cứu tổng hợp (`semantic_plans_r1_90.json`, hoàn toàn phi cá nhân).
- `reports/` — Các báo cáo R0.1 & R1 (`SEMANTIC_CONTENT_PLAN.md`, `R0_1_FOUNDATION_REPORT.md`, `R1_ANDROID_BENCHMARK.md`, `R1_ANDROID_BENCHMARK.json`, `R1_ZERO_SHOT_EVALUATION.md`, `R1_GO_NO_GO_DECISION.md`).
- `models/`, `llama.cpp/`, `build/` — Bị loại trừ khỏi Git (`.gitignore`).

## Nguyên tắc bất biến
- Production APK không chứa GGUF, llama.cpp hay thư viện SLM.
- `Enhanced Offline Engine V2.3` luôn là mặc định production và fallback vĩnh viễn.
