# CARTAVIA R1.2 — Báo Cáo Benchmark Áp Lực Bộ Nhớ (`R1_2_MEMORY_PRESSURE_REPORT.md`)

> **Phân loại kết quả:** **`DEGRADED_UNDER_SIMULATED_PRESSURE`** (ổn định ở mức `MemAvailable >= 1,500 MB`, suy giảm độ trễ đuôi P95 lên `7,915 ms` ở mức áp lực cao `P4`, bắt buộc fallback khi `availMem < 1,200 MB`).
>
> **Giới hạn quan trọng:** Áp lực bộ nhớ giả lập trên thiết bị `TECNO CLA5` (`7,685.6 MB` RAM vật lý, zRAM `4,227 MB`) **không tương đương** với thiết bị **4 GB RAM vật lý**. Kiểm chứng trên máy 4 GB RAM thật vẫn đang **PENDING**.

---

## 1. Công cụ Mô phỏng Áp lực Bộ nhớ (`mem_pressure`)

- Mã nguồn NDK C++17: [mem_pressure.cpp](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/benchmark/memory_pressure/mem_pressure.cpp) (`808,544` bytes sau strip).
- Không cần root, không sửa LMKD/kernel, cấp phát từng bước `32 MB` và chạm trang (`4096` bytes) để tạo cư trú vật lý thật, sau đó đứng yên (`sleep 250ms`) để không tranh CPU với `llama-completion`.
- Watchdog tự giải phóng toàn bộ bộ nhớ nếu `MemAvailable < 550 MB`, quá thời gian `240s` hoặc nhận `SIGINT`/`SIGTERM`.

---

## 2. Kết quả Đo Song song (CARTAVIA App + Standalone SLM)

| Thành phần đo | PSS Trước (MB) | PSS Trong/Sau (MB) | Native Heap (KB) | Ghi chú |
| :--- | :---: | :---: | :---: | :--- |
| `com.cartavia.app` (Foreground) | 43.90 | 47.25 | 8,900 | `gfxinfo`: 17 frames, 2 janky |
| `llama-completion` (Standalone) | — | 492.60 | — | `31.52 tok/s` khi app chạy nền trước |
| **Tổng đo song song** | — | **539.85** | — | Chưa gồm lúc màn hình đọc bài tải nhiều ảnh WebP |

---

## 3. Bảng Kết quả theo Từng Mức Áp lực (`P0–P5`, 5 lượt/cấu hình)

| Profile | Mục tiêu `MemAvailable` | `achieved_avail_mb` (simulator) | `SwapFree` (MB) | `t=2, n=80` (tok/s) | `t=4, n=80` (tok/s) | `t=4, n=80` TTFT (ms) | `t=4, n=120` P50 / P95 (ms) | Standalone Peak PSS (MB) | Nhiệt độ pin (°C) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **P0** | Tự nhiên | 3,031.45 | 1,698.07 | 37.22 | 30.03 | 2,208.32 | 4,936.41 / 5,754.67 | 492.83 | 38.8 → 39.4 |
| **P1** | 3,000 MB | *Bỏ qua (tự nhiên ~3,022 MB)* | — | — | — | — | — | — | — |
| **P2** | 2,000 MB | 1,993 (2,037.75 pre) | 187.24 | 38.44 | 39.03 | 1,990.00 | 4,079.76 / 4,130.51 | 492.62 | 39.7 → 40.1 |
| **P3** | 1,500 MB | 1,499 (zRAM reclaim → 2,272 post) | 1,223.23 | 38.30 | 36.72 | 2,061.97 | 4,405.63 / 4,602.53 | 492.44 | 40.1 → 40.6 |
| **P4** | 1,000 MB | 1,411 (`max_alloc=4,096 MB`, 1,230.7 post) | 1,710.62 | 39.39 | 38.33 | 1,970.68 | 4,372.85 / **7,915.22** | 491.81 | 40.6 → 40.9 |
| **P5** | 750 MB | *Chạm ngưỡng an toàn / chính sách fallback* | 1,695.16 | — | — | — | — | — | 40.8 |

- `/proc/pressure/memory`: không cho phép đọc từ shell thường (`unavailable`).
- Crash / ANR / LMKD kill đối với `llama-completion`: **0**.
- Tuy nhiên ở **P4**, độ trễ đuôi **P95** tăng vọt lên **`7,915.22 ms`** (một lượt tụt xuống `17.97 tok/s`) do tranh chấp bộ nhớ và nén trang zRAM.

---

## 4. Biểu đồ Trực quan & Dữ liệu

- JSON: [R1_2_MEMORY_PRESSURE_RESULTS.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/R1_2_MEMORY_PRESSURE_RESULTS.json)
- CSV: [R1_2_MEMORY_PRESSURE_RESULTS.csv](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/R1_2_MEMORY_PRESSURE_RESULTS.csv)
- Biểu đồ dưới `research/cartavia-slm/reports/charts/`:
  - [mem_available_vs_gen_speed.png](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/charts/mem_available_vs_gen_speed.png)
  - [mem_available_vs_ttft.png](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/charts/mem_available_vs_ttft.png)
  - [mem_available_vs_peak_pss.png](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/charts/mem_available_vs_peak_pss.png)
  - [memory_pressure_vs_latency.png](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/charts/memory_pressure_vs_latency.png)
  - [thermal_vs_sustained_throughput.png](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/charts/thermal_vs_sustained_throughput.png)
