# G4.13 + R3.2 — Quyết định Cổng Chất lượng & Tổng kết Thực nghiệm

- **Nhánh:** `research/cartavia-slm-gemma270m`
- **Baseline gốc:** `ba6356b` (`pre_g4_13_r3_2/baseline_manifest.json`)
- **Lưu ý minh bạch:** Đánh giá mù sử dụng `AI_EVALUATOR` (human evaluation **`PENDING`**). Thiết bị kiểm thử `TECNO_CLA5` có **`7,685.6 MB` RAM vật lý** (không phải 4 GB). Job GPU riêng tư Kaggle R3.2 hiện ở trạng thái **`KernelWorkerStatus.QUEUED`**.

---

## 1. Bảng 6 quyết định cổng độc lập

| Cổng quyết định | Trạng thái | Căn cứ xác thực |
|---|---|---|
| **`KOTLIN_V31_PRODUCTION_READY`** | **`CONDITIONAL_GO`** *(đề xuất bật sau human eval)* | `V3.1.1` thắng **`58/1/1` vs `V2.3`** (`+7.392`, CI `[+6.342, +8.433]`) và **`53/2/5` vs `V3.0`** (`+5.400`, CI `[+4.342, +6.483]`), `0` token leak, `0` English concept leak trên `780/780` tổ hợp, JVM P95 **`20.48 ms`**, Debug `121/121`, Release `78/78`, R8 APK `+0.22%`, `0` forbidden entries. Giữ `V2.3` làm mặc định release cho tới khi có **human eval**. |
| **`GEMMA_V01_PRODUCTION_READY`** | **`NO_GO`** | `24/280` lỗi dịch tên lá bài (`strict_pass_rate = 91.43%`, `fallback_rate = 8.57%`), `3` lỗi chính tả/token lạ (`rízim`), `2` câu cắt cụt ở trần 120 token, counterfactual orientation cue `4/10`, chưa benchmark `llama.cpp` GGUF Q4_K_M trên Android `4 GB`. |
| **`GEMMA_V02_RESEARCH_READY`** | **`PENDING_GPU_RESULT`** | Đã chuẩn bị xong `P1/P2/P3` (`60` prompt phân tầng) + clean-room không tên lá (`0/235` residual card-name leaks) và đã đẩy job riêng tư lên **Kaggle Tesla T4** (`ngctnhong/cartavia-r3-2-prompt-ablation-minitrain-private`, hiện **`QUEUED`**). Chờ kết quả thật trước khi quyết định. |
| **`DATASET_800_EXPANSION_READY`** | **`BLOCKED_BY_R3_2_5`** | Cấu hình `r3_2_dataset_v2_1_800.yaml` (`720` train / `80` val) đã sẵn sàng (`PREPARED_NOT_GENERATED`), chờ kết quả mini-training Arm A (`P2`) vs Arm B (`P3`). |
| **`ANDROID_4GB_VERIFIED`** | **`PENDING`** | Đã cài đặt và đo thành công trên `TECNO_CLA5` (`7,685.6 MB` RAM vật lý, Android 16: cold start debug `1,886 ms`, `PSS = 73.17 MB`, `0` crash). Chưa có thiết bị vật lý `4 GB` RAM. |
| **`GITHUB_SYNC_READY`** | **`LOCAL_ONLY_NO_PUSH`** | Commit cục bộ theo nhóm logic, đã loại trừ toàn bộ weights/private keys/file lịch sử sinh lại. Chưa push/merge theo đúng ràng buộc G4.13 + R3.2. |

---

## 2. Kết quả build & kiểm thử cuối cùng (`MEASURED`)

- `python tools/validate_kb_v3.py --dir app/src/main/assets/tarot/v3 --mode full`: **`0` lỗi, `0` cảnh báo, `24/24` neg, `0/20` FP, `passed: true`**.
- `python tools/audit_knowledge_base.py`: **`invalid_kg_refs: 0`, `missing_metadata: 0`, `unapproved_in_prod: 0`**.
- `python tools/validate_tarot_assets.py`: **`29/78` WebP pairs, `78` manifest entries, pass**.
- `node tools/cartavia-review-studio/test_studio_integrity.mjs`: **`leakage_hits: 0`, pass**.
- `python research/cartavia-slm/scripts/r2_5_dataset_validator.py --self-test`: **`PASSED (11 reject + 3 pass)`**.
- `testDebugUnitTest`: **`121/121` PASS** (`0` fail, `0` error, `34` files).
- `testReleaseUnitTest`: **`78/78` PASS** (`0` fail, `0` error, `29` files).
- `lintDebug` & `lintVitalRelease`: **PASS**.
- `app-release-unsigned.apk`: **`7,330,112` bytes** (`+16,356` vs `7,313,756`), **`0` forbidden entries**.
- `app-release.aab`: **`10,066,469` bytes** (`+9,629` vs `10,056,840`), **`0` forbidden entries**.
