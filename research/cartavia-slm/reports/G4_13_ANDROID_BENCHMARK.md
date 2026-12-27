# G4.13.7 — Báo cáo Benchmark Thiết bị Android Thực tế (`TECNO_CLA5`)

- **Trạng thái thiết bị:** Đã kết nối qua wireless ADB (`192.168.1.2:43711`) — **`MEASURED`**.
- **Lưu ý phần cứng quan trọng:** `TECNO CLA5` là thiết bị **`7,685.6 MB` (~8 GB) RAM vật lý**, **KHÔNG PHẢI** thiết bị `4 GB` RAM vật lý → Cổng `ANDROID_4GB_VERIFIED` tiếp tục giữ trạng thái **`PENDING`**.

---

## 1. Thông số thiết bị thực tế

| Thông số | Giá trị đo được |
|---|---|
| Model | `TECNO CLA5` |
| SoC / Hardware | `mt6789` (MediaTek Helio G99) |
| Android / SDK | Android `16` (API `36`) |
| `MemTotal` | `7,870,028 kB` (`7,685.6 MB`) |
| `MemAvailable` (khi đo) | `2,933,168 kB` (`2,864.4 MB`) |
| Bộ nhớ trống `/data` | `33 GB` / `226 GB` (`86%` đã dùng) |

---

## 2. Kết quả cài đặt & đo hiệu năng (`app-debug.apk`, `0.4.9-internal-beta`, `versionCode=2`)

| Chỉ số | Bản cũ cài sẵn (`0.1.0-g0`, 2026-12-25) | Bản mới G4.13 (`0.4.9-internal-beta`, lần 1 sau cài) | **Bản mới G4.13 (cold start ổn định)** |
|---|---:|---:|---:|
| `LaunchState` | `COLD` | `UNKNOWN` (lần đầu post-install) | **`COLD`** |
| `TotalTime` (`am start -W`) | `390 ms` | *(—)* | **`1,886 ms`** *(debug, chưa AOT release)* |
| `WaitTime` (`am start -W`) | `399 ms` | `3,077 ms` | **`1,892 ms`** |
| `TOTAL PSS` | `22,640 KB` (`22.1 MB`) | `75,226 KB` (`73.5 MB`) | **`74,926 KB` (`73.17 MB`)** |
| `TOTAL RSS` | `118,732 KB` (`115.9 MB`) | `177,480 KB` (`173.3 MB`) | **`176,608 KB` (`172.47 MB`)** |
| `Java Heap` | `4,064 KB` | `14,220 KB` | **`14,192 KB` (`13.86 MB`)** |
| `Native Heap` | `4,384 KB` | `6,264 KB` | **`6,196 KB` (`6.05 MB`)** |
| `SwapPss` | `691 KB` | `407 KB` | **`453 KB`** |
| Frames / Janky (cold frame) | `3` frames / `1` janky (`33.3%`) | `3` frames / `1` janky (`33.3%`) | `3` frames / `1` janky (`33.3%`) |
| `AndroidRuntime:E` / `FATAL` | `0` | **`0`** | **`0`** |

> **Giải thích chênh lệch giữa bản `debug` (`0.4.9-internal-beta`, `1,886 ms`, `73.2 MB`) và bản cài cũ:** Bản `debug` mới chứa đầy đủ Hilt + Room + KB V3 + debug Local SLM runtime (`liblitertlm_jni.so`), chưa qua R8/AOT. Hiệu năng release thực tế cần được đối chiếu riêng sau `assembleRelease`.

---

## 3. Các hạng mục kiểm thử thiết bị còn `PENDING`

- Kiểm tra **UI end-to-end tương tác tay** từng màn hình (Daily Draw, One Card, 3-card spreads, Journal, Settings, Crisis routing, chuyển đổi Dual Theme, chế độ máy bay offline).
- Đo **jank cuộn dài** (`Collection`, `Journal`, `ReadingResult`).
- Kiểm chứng trên **thiết bị vật lý `4 GB` RAM** (`ANDROID_4GB_VERIFIED = PENDING`).
