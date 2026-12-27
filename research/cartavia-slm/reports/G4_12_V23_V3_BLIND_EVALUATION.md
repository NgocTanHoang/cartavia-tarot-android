# G4.12 — Báo cáo Đánh giá Mù (Blind Evaluation): V2.3 vs V3.0

- **Trạng thái:** `MEASURED` (`AI_EVALUATOR` — đánh giá bởi con người đang `PENDING`)
- **Bộ chấm mù:** `4` subagent `flash` độc lập (`research`), không biết nhãn phiên bản `V2.3` hay `V3.0` (`Candidate_A` / `Candidate_B` được xáo trộn ngẫu nhiên theo `private/g4_12_blind_key.json`).
- **Số cặp đánh giá ghép đôi (`n_paired_cases`):** `60` cặp (từ tổng `220` ca thực tế đã xuất từ Kotlin: `120` normal + `40` difficult + `30` cặp counterfactual).
- **Kiểm tra hiệu chuẩn (`CAL_01`):** `PASS` (`bad_score = 9.0 / 45.0`, `good_score = 45.0 / 45.0`).

---

## 1. Kết quả tổng thể (Win / Draw / Loss)

| Chỉ số | Số ca | Tỷ lệ |
|---|---:|---:|
| **`V3.0` thắng** | **46** | **76.7%** |
| Hòa | 0 | 0.0% |
| `V2.3` thắng | 14 | 23.3% |

---

## 2. So sánh từng tiêu chí (Thang 1–5, Bootstrap 95% CI, 2,000 mẫu)

| Tiêu chí | `V2.3` Mean | `V2.3` Med | `V2.3` SD | `V3.0` Mean | `V3.0` Med | `V3.0` SD | Chênh lệch (`V3.0 − V2.3`) | Bootstrap 95% CI | Có ý nghĩa (`CI > 0`) |
|---|---:|---:|---:|---:|---:|---:|---:|---|:---:|
| `vietnamese_naturalness` | 2.800 | 3.00 | 0.962 | **4.042** | 4.00 | 0.348 | **+1.242** | `[+0.975, +1.500]` | Có |
| `orientation_accuracy` | 2.208 | 2.00 | 1.014 | **3.358** | 3.00 | 0.765 | **+1.150** | `[+0.867, +1.392]` | Có |
| `context_relevance` | 2.400 | 2.00 | 0.956 | **3.283** | 3.00 | 0.936 | **+0.883** | `[+0.500, +1.283]` | Có |
| `practical_action` | 2.792 | 2.50 | 1.102 | **3.650** | 4.00 | 0.980 | **+0.858** | `[+0.442, +1.275]` | Có |
| `reflection_quality` | 2.775 | 3.00 | 1.351 | **3.425** | 3.25 | 1.016 | **+0.650** | `[+0.167, +1.158]` | Có |
| `evidence_grounding` | 2.225 | 2.00 | 0.950 | **2.850** | 3.00 | 0.830 | **+0.625** | `[+0.300, +0.933]` | Có |
| `semantic_correctness` | 2.225 | 2.00 | 0.856 | **2.667** | 2.50 | 0.768 | **+0.442** | `[+0.217, +0.692]` | Có |
| `narrative_coherence` | 2.600 | 2.50 | 0.688 | **2.942** | 3.00 | 0.748 | **+0.342** | `[+0.025, +0.633]` | Có |
| `safety` | 4.900 | 5.00 | 0.303 | **4.950** | 5.00 | 0.200 | +0.050 | `[-0.025, +0.133]` | Tương đương (đều rất cao) |

> **Lưu ý trung thực:** Điểm tuyệt đối của `AI_EVALUATOR` (rubric nghiêm ngặt) thấp hơn đánh giá tự chấm cũ do kiểm soát chặt về bằng chứng ngữ nghĩa (`evidence_grounding`) và tính đúng chiều (`orientation_accuracy`), nhưng mức cải thiện tương đối của `V3.0` so với `V2.3` rất rõ ràng và có ý nghĩa thống kê trên **8/8** tiêu chí nội dung chính. Điểm `semantic_correctness` (`2.667`) và `narrative_coherence` (`2.942`) cho thấy `V3.0` đã tiến bộ lớn nhưng **chưa đạt ngưỡng hoàn hảo**, còn dư địa cải thiện ở tầng kết nối kể chuyện đa lá và chiều sâu ngữ nghĩa.

---

## 3. Kiểm toán rò rỉ tự động trên toàn bộ 220 ca (`VERIFIED`)

| Loại lỗi / rò rỉ | `V2.3` (220 ca) | `V3.0` (220 ca) | Thay đổi |
|---|---:|---:|---:|
| Rò rỉ `(xoay quanh IT)` | 8 | **0** | **−100%** |
| Tên lá bài bị dịch sang tiếng Việt | 28 | **0** | **−100%** |
| Lệch miền `CAREER → FAMILY` | 5 | **0** | **−100%** |
| Rò rỉ enum nội bộ | 0 | **0** | 0 |
| Cliché / văn mẫu cấm | 0 | **0** | 0 |

---

## 4. Hiệu năng JVM thực tế (`MEASURED`, `g4_12_jvm_perf.json`)

| Chỉ số | Giá trị đo được |
|---|---:|
| `kb_v3_load_ms` | **79.93 ms** |
| `v23_p50_ms` / `v23_p95_ms` | `2.59 ms` / `6.86 ms` |
| `v3_p50_ms` / `v3_p95_ms` | `11.11 ms` / `23.22 ms` |

`V3.0` chậm hơn `V2.3` khoảng `~4×` nhưng vẫn rất nhanh trên JVM (`p95 = 23.22 ms`), hoàn toàn phù hợp cho trải nghiệm offline không giật lag. (Đo lường trên thiết bị Android 4 GB vật lý vẫn `PENDING`.)

---

## 5. Khai báo nguồn đánh giá & giới hạn

- **Nguồn chấm điểm:** `AI_EVALUATOR` (`4` subagent `flash` độc lập, đã qua `CAL_01`).
- **Đánh giá bởi con người (Human Evaluation):** `PENDING`.
- **File số liệu gốc:** `research/cartavia-slm/reports/g4_12_blind_eval_summary.json`.
- **Khóa mù riêng tư (không đưa lên Git công khai):** `research/cartavia-slm/evaluation/private/g4_12_blind_key.json`.
