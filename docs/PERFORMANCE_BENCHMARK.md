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
