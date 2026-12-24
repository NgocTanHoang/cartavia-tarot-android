# CARTAVIA — Device Test Matrix (G4.9)

| Thiết bị | OS / API | RAM vật lý | Biến thể kiểm thử | Trạng thái | Cold Start (TB) | Startup / Post PSS | Jank (`gfxinfo`) | Ghi chú |
|---|---|---:|---|---|---|---|---|---|
| **TECNO_CLA5** (`192.168.1.3:37805`) | Android (API 26+ target 35) | 7,685 MB | Release-equivalent R8 (`app-release-unsigned.apk` ký tạm bằng debug keystore qua `zipalign` + `apksigner`) | `TESTED` | `289.2 ms` (10 lần, min `267`, max `351`) | `34.58 MB` -> `60.63 MB` | `0.11%` (`1/932` frames, P95 `22 ms`) | `slm_loaded_in_memory = false` |
| **Thiết bị 4 GB RAM vật lý** (Target Baseline) | Android 8.0+ | 4,096 MB | Chưa có thiết bị vật lý kết nối | `BLOCKED_DEVICE_UNAVAILABLE` | — | — | — | Không dùng số liệu `TECNO_CLA5` để suy diễn đạt chuẩn 4 GB |
