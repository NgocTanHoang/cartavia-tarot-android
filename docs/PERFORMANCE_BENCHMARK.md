# CARTAVIA — Performance & Release Footprint Benchmark

## 1. Status Legend
- `MEASURED`: Recorded from actual tool/device execution in this repo.
- `PENDING_REVIEW`: Requires physical 4GB device run or human review.

## 2. Release APK Footprint (`LiteRT-LM` Feature Freeze)
- **Baseline Release APK (with `litertlm-android` bundled):** `53,215,767` bytes (`~50.75 MB`) — `MEASURED`.
- **Post-G4.1 Release APK (`debugImplementation(libs.litertlm.android)` + `Release LocalSlmRuntime` stub):** **`5,534,828` bytes (`~5.28 MB`)**, giảm **`47,680,939` bytes (`-89.6%`)** — `MEASURED`.
- **Debug APK (bao gồm `litertlm-android` phục vụ nghiên cứu):** `64,623,429` bytes (`~61.63 MB`) — `MEASURED`.

## 3. Physical Device Telemetry (`TECNO_CLA5`, `7,685 MB` RAM)
- **Cold-start PSS sau G4.1–G4.6 (`adb shell dumpsys meminfo com.cartavia.app`):** **`74,357 KB` (`72.6 MB` Total PSS)**, `Native Heap = 5,295 KB` (`0 MB` SLM được nạp) — `MEASURED`.
- **Tier 1 Offline 5-session 3-card stress test:** `211.1 MB` -> `218.4 MB` -> `219.2 MB` (Peak PSS) -> `199.5 MB` -> `204.7 MB`; `0.56%` jank (`46/8,250` frames), `90th=25ms`, `95th=30ms`, `99th=61ms` (`MEASURED`).
- **Tier 2 Experimental Local SLM (`Qwen3-0.6B.litertlm`, `585 MB`):** GPU Delegate `2,402–2,476 MB` PSS (`MemoryGuardTriggered` > `1,650 MB`); CPU-only `1,912.4 MB` PSS (`MEASURED` — frozen from `AUTO` default).
- **Target 4GB RAM Device Verification:** `PENDING_REVIEW` (physical 4GB device not attached; `TECNO_CLA5` `7,685 MB` used as benchmark proxy).


---

## Cập nhật Gate G4.8 — Benchmark Thiết bị & Artifact Release
- **Artifacts G4.8:**
  - `app-debug.apk`: `64,641,517` bytes (`61.65 MB`, chứa `liblitertlm_jni.so` phục vụ debug-only).
  - `app-release-unsigned.apk`: `5,536,336` bytes (`5.28 MB`, `0` LiteRT `.so`, `0` model files).
  - `app-release.aab`: `8,244,820` bytes (`7.86 MB`, `0` LiteRT `.so`, `0` model files).
- **`TECNO_CLA5` (7,685 MB RAM — `app-debug.apk`):**
  - Cold start (5 lần): `1931`, `1741`, `1855`, `1621`, `1716` ms (trung bình `1,772.8 ms`).
  - Warm start (3 lần): `WaitTime` `37`, `33`, `42` ms (trung bình `37.3 ms`).
  - Startup PSS: `79,725 KB` (`77.86 MB`); Post-scroll PSS: `88,816 KB` (`86.73 MB`).
  - Kiểm tra SLM trong RAM: `NO_SLM_LOADED`.
  - `gfxinfo`: không thu được khung hình khi process chuyển trạng thái (`Failure while dumping the app`).
- **Thiết bị mục tiêu 4 GB RAM:** `BLOCKED_DEVICE_UNAVAILABLE` (không kết nối thiết bị 4 GB vật lý trong phiên này; không dùng số liệu `TECNO_CLA5` để suy diễn đạt chuẩn 4 GB).


---

## Cập nhật Gate G4.9.7 — Release-Equivalent Benchmark (`TECNO_CLA5`)
- **Script tái lập:** `tools/benchmark_android_device.py` (`zipalign` + `apksigner` v2/v3 trên `app-release-unsigned.apk`, không commit APK ký tạm).
- **Artifact Release:** `app-release-unsigned.apk` = `5,536,336` bytes (`0` `liblitertlm_jni.so`, `0` model files, `0` `AIzaSy` trong DEX); `app-release.aab` = `8,244,820` bytes.
- **Số liệu đo trực tiếp trên `TECNO_CLA5` (R8 Release-Equivalent):**
  - Cold start (10 lần): `267, 339, 277, 273, 274, 274, 277, 351, 284, 276` ms -> trung bình **`289.2 ms`**.
  - Warm start (10 lần): trung bình **`84.5 ms`**.
  - Startup PSS: **`35,408 KB` (`34.58 MB`)**; Post-interaction PSS: **`62,088 KB` (`60.63 MB`)**.
  - Foreground `gfxinfo`: **`932` frames rendered, `1` janky frame (`0.11%`), P95 `22 ms`**.
  - SLM trong bộ nhớ: **`false`** (`slm_loaded_in_memory = false`).
- **Thiết bị mục tiêu `4 GB RAM`:** `BLOCKED_DEVICE_UNAVAILABLE`.
