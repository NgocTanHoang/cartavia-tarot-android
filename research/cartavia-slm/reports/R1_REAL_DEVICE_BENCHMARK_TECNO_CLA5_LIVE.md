# CARTAVIA — Live Real-Device SLM Benchmark (`TECNO_CLA5`)

- **Timestamp (UTC):** `2026-12-25T15:18:55.855844+00:00`
- **Device:** `TECNO CLA5` (`MT6789`, Android 16, `arm64-v8a`, 8 cores)
- **Model:** `gemma-3-270m-it-Q4_K_M.gguf` (CPU-only, `mmap`, `-b 64 -ub 32 -ngl 0`)
- **Pre-State:** `MemTotal=7685.6 MB`, `MemAvailable=1330.1 MB`, Battery `58%` @ `37.8°C`
- **Post-State:** `MemAvailable=3145.3 MB`, Battery `57%` @ `39.2°C`

## 1. `llama-bench` Results (`r=3`)

| Threads | Prompt (`p`) | Gen (`n`) | `avg_ts` (tok/s) | `stddev_ts` |
| :---: | :---: | :---: | :---: | :---: |
| 2 | 128 | 0 | 135.63 | 1.84 |
| 2 | 256 | 0 | 131.33 | 0.05 |
| 2 | 0 | 80 | 39.44 | 2.68 |
| 2 | 0 | 120 | 39.39 | 1.39 |
| 3 | 128 | 0 | 138.76 | 6.32 |
| 3 | 256 | 0 | 126.45 | 3.72 |
| 3 | 0 | 80 | 35.16 | 2.44 |
| 3 | 0 | 120 | 39.35 | 0.07 |
| 4 | 128 | 0 | 155.81 | 1.30 |
| 4 | 256 | 0 | 146.82 | 3.43 |
| 4 | 0 | 80 | 31.42 | 16.93 |
| 4 | 0 | 120 | 26.51 | 7.23 |

## 2. Sustained 80-Token Generation (`llama-completion --ignore-eos`, `r=5` each)

| Threads | Avg Load (ms) | Avg Prompt Eval (ms / tok/s) | Avg Gen (`n=80`) (ms / tok/s) | Min–Max Gen (tok/s) |
| :---: | :---: | :---: | :---: | :---: |
| 2 | 1046.7 | 1033.0 / 135.53 | 1976.0 / 40.11 | 35.89–42.45 |
| 4 | 1053.4 | 893.3 / 156.76 | 2000.0 / 39.50 | 38.77–39.89 |

- **Pre:** `level: 57 |   temperature: 389 |   Capacity level: 3`
- **Post:** `level: 57 |   temperature: 390 |   Capacity level: 3`

> **Key Finding (Helio G99 `2×A76 + 6×A55`):** `t=2` delivers higher stability and avoids big/little thread contention and thermal jitter observed at `t=4` under sustained decoding.
