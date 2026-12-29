# R3.5 — Quyết Định Cuối Cùng & Ma Trận 11 Quality Gate

## 1. Quyết định chính thức: **`KEEP_KOTLIN_PRIMARY`** (Trường hợp C)
**Không** merge LoRA, **không** convert GGUF, **không** tích hợp `llama.cpp` JNI vào sản phẩm ở giai đoạn này (`R4_GGUF_READY = NO_GO`).

### Lý do kỹ thuật dựa trên dữ liệu đo thực tế
1. **`Cartavia-270M-VI-v0.2` đạt bước tiến nghiên cứu rất rõ rệt so với `v0.1` và `zero-shot`:**
   - Giảm dịch tên lá bài từ **`22` → `0` (`0.0%`)**, EN card leak từ `21` → **`0`**, lỗi chính tả từ `3` → **`0`**, safety violation từ **`16` → `1` (`0.3%`)**.
   - Trên tập xác nhận độc lập `independent_holdout_60`: `strict_pass = 91.67%`, `0` dịch tên lá, `0` lỗi chính tả, `0` lặp, `0` vi phạm an toàn.
   - Trên **10 cặp Counterfactual Orientation (U vs R)**: `10/10 (100%)` đổi đúng chiều, `9/10 (90%)` đúng ngữ nghĩa, `10/10` giữ bất biến, `0` unsupported claims.
   - **Đặc biệt về độ tự nhiên tiếng Việt (`vietnamese_naturalness`):** `v0.2` **vượt có ý nghĩa thống kê** `Kotlin V3.1.1`:
     - Toàn bộ `n=110`: `3.805` vs `3.652` (**`+0.152`**, 95% CI `[+0.023, +0.277]`).
     - Riêng `holdout_60`: `3.892` vs `3.629` (**`+0.263`**, 95% CI `[+0.133, +0.396]`).
     - Riêng `Track B`: `3.764` vs `3.405` (**`+0.359`**, 95% CI `[+0.227, +0.495]`).
2. **Tuy nhiên, `v0.2` chưa đạt ngưỡng thay thế hoặc làm engine chính so với `Kotlin V3.1.1`:**
   - Chấm mù 2 reviewer (`n=110`, `κ = 0.789`, `6/6` controls đúng ở cả 2 reviewer): **Kotlin V3.1.1 thắng `68.18%` (`75/110`)**, `v0.2` thắng `17.27%` (`19/110`), hòa `14.55%` (`16/110`).
   - Khoảng cách độ chính xác còn lớn: `semantic_correctness` **`-0.875`**, `orientation_accuracy` **`-0.825`**, `context_relevance` **`-0.509`**, `narrative_coherence` **`-0.373`**.
   - Strict validator `model-only`: `84.19%` (fallback trigger `15.81%`, vượt ngưỡng `<= 5%`), chưa đạt mục tiêu `>= 95%`.
3. **Hướng đi tiếp theo (Khuyến nghị):**
   - **Giữ `Kotlin V3.1.1` làm engine trọng tâm** (hoàn thiện Internal Beta G4.14, thu thập chấm điểm từ người đọc thật với bộ 40 ca sẵn sàng).
   - **Đóng băng `Cartavia-270M-VI-v0.2`** như một baseline nghiên cứu có thể tái lập đầy đủ (giữ nguyên cả `v0.1` và `v0.2` + báo cáo đối chiếu) cho portfolio AI Engineer.
   - *(Tùy chọn dài hạn — Trường hợp B)* Nếu muốn tiếp tục nghiên cứu Hybrid trong tương lai, chỉ nên cho SLM viết lại văn phong 1–2 câu tổng hợp ngắn trên phần nghĩa Kotlin đã khóa, kèm bộ lọc nghiêm ngặt và dataset sạch quy mô lớn hơn (`>=2,500` mẫu không chứa prompt echo).

## 2. Ma trận 11 Quality Gate
| Quality Gate | Trạng thái | Mục tiêu | Thực tế đo được | Cỡ mẫu | Bằng chứng | Vấn đề còn lại |
|---|---|---|---|---|---|---|
| `R3_2_KAGGLE_RESULTS_VERIFIED` | **PASS** | Xác minh 100% artifact & metrics | `300/300` ablation, `180/180` mini-train, `0` lỗi log | `480` | `reports/R3_2_7_METRICS.json` | — |
| `R3_2_PROMPT_SELECTION_READY` | **PASS** | Chọn biến thể tối ưu | `GO_P2` (`eval_loss=1.6074`, `strict=90/90`, mở đầu đa dạng) | `90` | `reports/R3_2_7_EXPERIMENT_ANALYSIS.md` | — |
| `R3_3_DATASET_800_READY` | **CONDITIONAL** | `800` mẫu sạch, biên tập `>=4.2–4.8` | `720/80`, `156/156` pairs, `0/120` mẫu `<3.5`, `nat=4.36`, `coh=4.41`, `safe=4.99`, `sem=4.45`, `ori=4.61` | `800` (`120` ed.) | `reports/R3_3_DATASET_800.md` | `sem`/`ori` thiếu `0.05`/`0.09` so với ngưỡng lý tưởng; 1 alias FP (`CR21_0403`); human review `PENDING` |
| `R3_4_TRAINING_SUCCESS` | **PASS** | `270` steps FP32, reload ổn định | `270/270` steps, `eval_loss=1.3283`, `VRAM=3,976 MB`, `det_eq=true`, base frozen OK | `720` train / `80` val | `reports/R3_4_TRAINING_RESULTS.md` | `49/720` target dài `>120` token |
| `R3_5_MODEL_QUALITY_READY` | **NO_GO** | `strict>=95%`, win `>=60%`, `nat/coh>=4.3` | `strict=84.19%` (`holdout=91.67%`), `v0.2` win `17.27%` vs Kotlin `68.18%`, `sem=-0.875`, `ori=-0.825` | `310` auto / `110` blind | `reports/R3_5_MODEL_COMPARISON.md` | Chưa đủ độ chính xác ngữ nghĩa/orientation để thay Kotlin |
| `R4_GGUF_READY` | **NO_GO** | Phụ thuộc `R3_5` | Chưa merge LoRA, chưa convert GGUF | — | `reports/R3_5_FINAL_DECISION.md` | Dừng tại `KEEP_KOTLIN_PRIMARY` |
| `KOTLIN_V311_INTERNAL_BETA_READY` | **PASS** | Build/test/lint/routing sạch | `127/127` debug, `84/84` release, APK/AAB/lint PASS, `V3.1.1` bật qua `BuildConfig` | `211` unit tests | `docs/G4_14_INTERNAL_BETA.md` | Chờ cài test trực tiếp khi thiết bị ADB kết nối lại |
| `KOTLIN_V311_PUBLIC_RELEASE_READY` | **CONDITIONAL** | Hoàn tất human review + QA máy thật | Release mặc định vẫn giữ `V2.3` an toàn | `40` ca review sẵn sàng | `docs/G4_14_ANDROID_QA.md` | Chờ kết quả người đọc thật & QA máy 4GB |
| `HUMAN_EVALUATION_COMPLETE` | **PENDING** | Chấm bởi người dùng thật | Đã xuất gói 40 ca G4.14 & gói 110+6 ca R3.5 | `40` + `116` | `evaluation/reports/g4_14_human_review_packet_40.json` | Chưa có reviewer người thật |
| `ANDROID_4GB_VERIFIED` | **PENDING** | Xác minh trên máy thật 4GB RAM | Chưa có thiết bị 4GB (máy trước đó `TECNO CLA5` 7.68 GB đã ngắt ADB) | `0` máy 4GB | `docs/G4_14_ANDROID_QA.md` | Chờ thiết bị vật lý 4GB |
| `GITHUB_PR_READY` | **PASS** (scoped) | Commit cục bộ sạch, không push/merge | Tách riêng commit Android production (1–3) và research (4–8) | — | `git log` | Không tự động push hoặc merge vào `main` |
