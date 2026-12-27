# CARTAVIA R1 — Báo Cáo Benchmark Android (`gemma-3-270m-it-Q4_K_M`)

## 1. Cấu hình Phần cứng & Môi trường Biên dịch

- **Thiết bị đo thực tế:** `TECNO CLA5` (`MT6789` — MediaTek Helio G99, `arm64-v8a`, `8` nhân CPU, Android `16`).
- **RAM vật lý báo cáo bởi kernel (`/proc/meminfo`):** `MemTotal = 7,870,028 kB` (~`7,685.6 MB`), `MemAvailable = 2,049,492 kB` (~`2,001.5 MB`).
  > **Cảnh báo phân loại thiết bị:** `TECNO_CLA5` thuộc phân khúc **8 GB RAM**, **không phải** thiết bị 4 GB RAM vật lý. Kiểm chứng trên thiết bị **4 GB RAM thật vẫn đang PENDING**.
- **Model:** `unsloth/gemma-3-270m-it-GGUF` (`gemma-3-270m-it-Q4_K_M.gguf`), dung lượng đĩa **`253,115,424` bytes** (`241.39 MiB`), SHA-256 `b1baabd6b729e4041822220d3e648e00d99cac5df86b10dffb77bcccf0688e39`.
- **Runtime:** `llama.cpp` commit `5090ef2882aa8c665218b633b840ef48afd186c0` (`ggml 1.3.0`), biên dịch chéo bằng Android NDK `27.2.12479018` (`Clang 18.0.3`, `CMake 3.22.1`) với cờ CPU-only `-march=armv8.2-a+dotprod+fp16 -O3 -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static -DBUILD_SHARED_LIBS=OFF -DGGML_OPENMP=OFF -DGGML_VULKAN=OFF`.
- **Kích thước binary sau strip:** `llama-bench` = `6,558,864` bytes (`6.26 MiB`); `llama-completion` = `8,946,632` bytes (`8.53 MiB`).

### Lệnh tái lập (Reproducible Commands)
```powershell
python -u research/cartavia-slm/benchmark/run_android_benchmark.py
```

---

## 2. Kết quả Ma trận Profile A–F (`llama-bench`, `ctx=512, b=64, ub=32, ngl=0, lm=mmap, r=3`)

| Profile | Threads | `n_gen` | Prompt `pp128` (tok/s) | Prompt `pp256` (tok/s) | Gen `tg` (tok/s) | Gen Duration (ms) | Stddev (tok/s) |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **A** | 2 | 80 | 137.69 | 130.04 | 32.03 | 2,499.00 | 0.80 |
| **B** | 3 | 80 | 133.31 | 122.05 | 25.53 | 3,264.34 | 6.11 |
| **C** | 4 | 80 | 158.05 | 152.15 | 38.79 | 2,062.18 | 0.23 |
| **D** | 2 | 120 | 139.16 | 130.66 | **43.98** | 2,728.71 | 0.32 |
| **E** | 3 | 120 | 142.14 | 131.76 | 39.71 | 3,021.75 | 0.12 |
| **F** | 4 | 120 | **160.80** | **152.54** | 42.90 | 2,797.45 | 0.06 |

---

## 3. Cold Load, Warm Load & Bộ nhớ (`llama-completion`, `t=4, c=512, n=120, --ignore-eos`)

| Chế độ | Load Time (ms) | Prompt Eval (140 tok) | Gen Speed (119 tok) | Total Time (ms) | Standalone Peak PSS | Standalone Peak RSS |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Cold Run** | **1,029.41** | 873.96 ms (160.19 tok/s) | 38.78 tok/s | 4,064.75 | **492.65 MB** | 495.41 MB |
| **Warm Run** | 1,082.08 | 875.00 ms (160.00 tok/s) | 37.99 tok/s | 4,108.48 | **492.59 MB** | 495.36 MB |

### Tách biệt Bộ nhớ Standalone vs Ứng dụng CARTAVIA
- **Standalone SLM Peak PSS:** `492.65 MB` (`llama-completion` độc lập).
- **CARTAVIA Baseline App PSS:** `25.6 MB` ngay sau `am start` trên `TECNO_CLA5` (và theo benchmark G4.8 trước đây: cold-start `72.6 MB`, khi đọc bài đầy đủ `219.2 MB`).
- **Ước tính tổng PSS khi tích hợp (cộng gộp):**
  - Tại thời điểm khởi động nguội: `72.6 + 492.6 = ~565.2 MB` (hoặc `25.6 + 492.6 = 518.2 MB` ngay lúc mở app).
  - Trong phiên đọc bài thực tế (kèm hình ảnh lá bài + Compose): `219.2 + 492.6 = ~711.8 MB` (**vượt** mục tiêu ưu tiên `<= 650 MB`, nhưng **nằm trong** ngưỡng thử nghiệm tối đa `<= 850 MB`).

---

## 4. Kiểm tra Bền vững 20 Lượt Liên tiếp & Nhiệt độ (`t=4, n=120`)

- **Nhiệt độ pin:** `38.7°C` (lượt 1) → `39.7°C` (lượt 20), `Thermal Status: 1`.
- **Trung bình 5 lượt đầu:** **38.46 tok/s** (~4,085 ms/lượt).
- **Trung bình 5 lượt cuối:** **33.73 tok/s** (lượt 19 tụt xuống 20.05 tok/s, lượt 20 hồi lên 31.88 tok/s).
- **Độ suy giảm hiệu năng (Thermal Degradation):** **12.3%**.
- **Số lần crash / ANR:** **0**.

---

## 5. Mô phỏng Trải nghiệm Người dùng (UX Timing Simulation)

Đo trực tiếp từ mã nguồn màn hình hiện tại:
- `PauseAndBreatheScreen`: chu kỳ thở `4,000 ms` (mỗi nhịp `1,333 ms`). Đây là cửa sổ tự nhiên để preload model (tốn `~1,029 ms` cold load) nếu người dùng bật chế độ AI.
- `ShuffleAndDrawScreen`: tách bài `340 ms` + xào bài 3 nhịp `1,500 ms` + trễ sau chọn `280 ms` = `~2,120 ms` (chưa tính thời gian tay người dùng chạm chọn lá). Với Reduced Motion: `~450 ms + 280 ms`.
- `CardRevealScreen`: lật từng lá `560 ms`/lá (`1,680 ms` cho 3 lá).
- **Tổng cửa sổ tự nhiên sau khi chọn xong bài:** tối thiểu `~2,000 ms` (hoặc `0 ms` khi bật Reduced Motion).
- **Thời gian chạy SLM cho 1 đoạn tổng hợp ngắn (~80 tokens sinh + 140 tokens prompt):** `~875 ms` (prompt) + `~2,062 ms` (gen 80 tokens) = **`~2.94 s`** (cộng `~1.03 s` nếu chưa preload).
- **Chiến lược chờ / hủy & fallback:** Không kéo dài animation nhân tạo. Hiển thị ngay kết quả `Enhanced Offline Engine V2.3` (0–19 ms) nếu SLM chưa xong trong giới hạn timeout (`<= 2.0 s` chờ thêm), và **không bao giờ ghi đè** kết quả đang hiển thị khi người dùng đã bắt đầu đọc.
