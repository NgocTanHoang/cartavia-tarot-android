# G4.13.6 — Đánh giá Mù Độc lập 3 Chiều (`V2.3 vs V3.0 vs V3.1 / V3.1.1`)

- **Loại người chấm:** `AI_EVALUATOR` (`4` subagent độc lập bị cô lập hoàn toàn, chỉ đọc gói chấm ẩn danh `A`/`B`/`C`, không tiếp cận private key).
- **Trạng thái người thật (Human Evaluation):** **`PENDING`**.
- **Tập xuất dữ liệu mới (tách biệt hoàn toàn G4.12):** `200` trường hợp (`normal_100 = 100`, `difficult_40 = 40`, `counterfactual_30 = 60`), seed `20261228`.
- **Mẫu chấm mù phân tầng:** `60` trường hợp (`24` normal, `18` difficult, `18` counterfactual), xáo trộn `A`/`B`/`C` độc lập từng ca.
- **Biểu đồ:** `research/cartavia-slm/reports/charts/g4_13_v23_v30_v31_blind_comparison.png`

---

## 1. Kiểm định tự động toàn bộ `200` ca (`g4_13_auto_200_audit.json`)

| Engine | `n` | Token Leak | English Concept Leak | Hard Safety Hits | Cliché Openings | Unique Synthesis Ratio | JVM P50 (ms) | JVM P95 (ms) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `Enhanced V2.3` | 200 | 0 | 0 | 0 | 0 | `91.5%` | `2.35` | `6.41` |
| `Enhanced V3.0` (sau vá `card_symbolism`) | 200 | 0 | 0 | 0 | 0 | **`100.0%`** | `10.26` | `21.05` |
| **`Enhanced V3.1.1`** | 200 | 0 | 0 | 0 | 0 | **`100.0%`** | `10.61` | **`20.48`** |

---

## 2. Kết quả chấm mù Vòng 1 (`V3.1` trước khi vá `shortClause`) — `g4_13_v31_blind_summary.json`

- **Tổng điểm (/35.0):** `V2.3 = 18.325 ± 2.866`, `V3.0 = 20.475 ± 3.769`, `V3.1 = 24.892 ± 3.558`.
- **Cặp thắng/hòa/thua:** `V3.1 vs V2.3 = 56/0/4` (`+6.567`, 95% CI `[+5.442, +7.683]`); `V3.1 vs V3.0 = 49/0/11` (`+4.417`, 95% CI `[+3.300, +5.500]`).
- **Hạn chế phát hiện:** `natural_vietnamese` của `V3.1` tụt xuống **`3.042`** (so với `4.017` của `V3.0`, chênh `-0.975`) do `15/60` ca bị cắt câu ngang (`take(162)`), ghép giới từ cứng (`"về trong công việc"`, `"tới ở phương diện"`) và từ chuyển ý lệch vai trò.

---

## 3. Kết quả chấm mù Vòng 2 (`V3.1.1` sau khi vá trọn vẹn câu & ngữ pháp) — `g4_13_v311_blind_summary.json`

| Chiều đánh giá (1–5) | `V2.3` (Mean ± SD) | `V3.0` (Mean ± SD) | **`V3.1.1` (Mean ± SD)** | `V3.1.1 − V2.3` [95% CI] | `V3.1.1 − V3.0` [95% CI] |
|---|---:|---:|---:|---:|---:|
| `natural_vietnamese` | `3.350 ± 0.441` | `3.783 ± 0.308` | **`3.542 ± 0.572`** | `+0.192 [+0.042, +0.358]` | `-0.242 [-0.392, -0.100]` |
| `semantic_correctness` | `2.008 ± 0.323` | `2.150 ± 0.976` | **`4.175 ± 0.427`** | **`+2.167 [+2.025, +2.300]`** | **`+2.025 [+1.775, +2.267]`** |
| `orientation_accuracy` | `1.858 ± 0.475` | `2.508 ± 0.809` | **`4.417 ± 0.344`** | **`+2.558 [+2.400, +2.717]`** | **`+1.908 [+1.683, +2.100]`** |
| `narrative_coherence` | `2.292 ± 0.345` | `2.550 ± 0.681` | **`3.558 ± 0.533`** | **`+1.267 [+1.108, +1.408]`** | **`+1.008 [+0.817, +1.192]`** |
| `context_relevance` | `2.425 ± 0.604` | `2.783 ± 0.798` | **`3.425 ± 0.741`** | **`+1.000 [+0.783, +1.217]`** | **`+0.642 [+0.425, +0.875]`** |
| `practical_action` | `3.325 ± 0.706` | `3.375 ± 0.815` | **`3.350 ± 0.891`** | `+0.025 [-0.242, +0.300]` | `-0.025 [-0.250, +0.217]` |
| `reflection_quality` | `3.217 ± 0.766` | `3.317 ± 0.861` | **`3.400 ± 0.855`** | `+0.183 [-0.142, +0.492]` | `+0.083 [-0.167, +0.350]` |
| **Tổng (/35.0)** | **`18.475 ± 2.707`** | **`20.467 ± 3.853`** | **`25.867 ± 3.295`** | **`+7.392 [+6.342, +8.433]`** | **`+5.400 [+4.342, +6.483]`** |

### Thống kê thắng / hòa / thua (`n = 60`)

| Cặp so sánh | Thắng | Hòa | Thua | Mean Diff | 95% Bootstrap CI |
|---|---:|---:|---:|---:|---:|
| **`V3.1.1` vs `V2.3`** | **58** | 1 | 1 | **`+7.392`** | `[+6.342, +8.433]` |
| **`V3.1.1` vs `V3.0`** | **53** | 2 | 5 | **`+5.400`** | `[+4.342, +6.483]` |
| `V3.0` vs `V2.3` | 39 | 4 | 17 | `+1.992` | `[+1.092, +2.958]` |

---

## 4. Kết luận & Hạn chế

- **Vá `shortClause` & ngữ pháp đã hiệu quả rõ rệt:** `natural_vietnamese` tăng `+0.500` điểm (`3.042 → 3.542`), **vượt `V2.3`** với ý nghĩa thống kê (`CI [+0.042, +0.358]`).
- **`V3.1.1` dẫn đầu tuyệt đối** về độ chính xác ngữ nghĩa (`4.18`), độ chính xác chiều bài (`4.42`), mạch lạc (`3.56`) và bám ngữ cảnh (`3.43`).
- **Điểm cần cải thiện tiếp ở chu kỳ sau:** độ súc tích `natural_vietnamese` của `V3.1.1` vẫn thấp hơn nhẹ `V3.0` (`-0.242`) do đoạn văn nhiều chi tiết hơn; đồng thời **`practical_action` (`3.35`)** và **`reflection_quality` (`3.40`)** còn dư địa cá nhân hóa sâu hơn.
- **Lưu ý minh bạch:** Toàn bộ điểm số trên do `AI_EVALUATOR` chấm; **cần bổ sung đánh giá người thật (`PENDING`)** trước khi bật mặc định release.
