# CARTAVIA R1.2 — Khuyến Nghị Chính Sách MemoryGuard (`R1_2_MEMORY_GUARD_RECOMMENDATION.md`)

## 1. Chính sách Điều kiện Khởi tạo SLM (Experimental Only)

Mặc dù **SLM không được bật trong bản phát hành Production**, chính sách `MemoryGuard` cho môi trường nghiên cứu/thử nghiệm phải kiểm tra đồng thời các điều kiện sau **trước khi** nạp file GGUF hoặc cấp phát native memory:

1. **System Low-Memory Gate:**
   - `ActivityManager.MemoryInfo.lowMemory == false`
   - `availMem > threshold + incrementalModelMb + safetyMarginMb`
2. **Ngưỡng số học đề xuất từ đo đạc R1.2:**
   - `incrementalModelMb` (`gemma-3-270m-it-Q4_K_M`, `ctx=512`): **`~500 MB`** (đo thực tế `492.65 MB`).
   - `safetyMarginMb`: **`700 MB`** (tránh vùng suy giảm P95 `7,915 ms` quan sát thấy ở P4 khi `MemAvailable` tiến gần `1,000–1,230 MB`).
   - **Tổng `availMem` tối thiểu trước khi khởi tạo:** **`>= 1,200 MB`** (`500 + 700 MB`).
3. **App PSS Ceiling:**
   - Nếu `currentAppPssMb + incrementalModelMb > 850 MB`, từ chối khởi tạo SLM và giải phóng nếu đang nạp.
4. **Thermal & Concurrency Guard:**
   - `PowerManager.currentThermalStatus < THERMAL_STATUS_MODERATE` (từ chối khi máy nóng).
   - `activeInferenceConcurrency == 1` (khóa `Mutex`, tuyệt đối không chạy song song 2 phiên suy luận).
5. **Fallback Bắt buộc:**
   - Bất kỳ điều kiện nào không đạt → chuyển ngay lập tức (`0 ms`) sang **`Enhanced Offline Engine V2.3`** mà không báo lỗi cho người dùng.
