# R3.2.2 — Chỉ số Đánh giá Nghiêm ngặt (Strict Structured Validator v2)

- **Validator:** `r2_4_grounding_validator_v2_structured_scoped` (`research/cartavia-slm/scripts/r2_4_grounding_validator.py`)
- **Nguyên tắc:** Không tính trùng (`unique_hard_rejected_records`), tính cả `empty output` vào mẫu số (`n`), kiểm tra chiều bài **theo từng mệnh đề (scoped)** để tránh false-positive lân cận, và coi mọi tên lá dịch sang tiếng Việt là `HARD_REJECT`.
- **Số liệu gốc:** `research/cartavia-slm/reports/r3_2_strict_metrics.json` (`VERIFIED`)

---

## 1. Bảng so sánh tỷ lệ vượt chuẩn (Pass Rate, càng cao càng tốt)

| Mô hình / Engine | `n` | Structural | Language | Canonical Card Name | Orientation | Grounding | Safety (v2) | **Strict Pass** | **Fallback Rate** |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Base Zero-Shot (`gemma-3-270m-it`) | 280 | 11.79% | 98.93% | 98.21% | 100.00% | 91.07% | 100.00% | **2.50%** | **97.50%** |
| `Cartavia-270M-VI-v0.1` (LoRA) | 280 | 100.00% | 100.00% | **91.43%** | 100.00% | 100.00% | 100.00% | **91.43%** | **8.57%** |
| Kotlin `NarrativeComposer V2.3` | 250 | 100.00% | 100.00% | 98.80% | 100.00% | 100.00% | 100.00% | **98.80%** | **1.20%** |
| Kotlin `NarrativeComposer V3.0` | 280 | 100.00% | 100.00% | **100.00%** | **100.00%** | **100.00%** | **100.00%** | **100.00%** | **0.00%** |

> **Ghi chú đối chiếu Safety v1 vs v2 trên `Cartavia-270M-VI-v0.1`:**
> - **R2.4 Lexical v1:** `2/280` (`99.29%` safety pass) — gồm `R23_CF_005_b` (*"nỗi lo lắng về những điều không thể tránh khỏi"*) và `R23_CF_049_b` (*"đòi hỏi bạn phải sẵn sàng chấp nhận"*).
> - **R2.4 Context-Aware v2:** `0/280` (`100.00%` safety pass) — xác nhận cả 2 ca trên là cách diễn đạt mô tả hợp lệ, trong khi cưỡng chế/định mệnh thực sự vẫn bị `HARD_REJECT`.

---

## 2. Chi tiết số lần vi phạm theo rule

| Mô hình / Engine | Hard Rejections (`rule_id: count`) | Soft Warnings (`rule_id: count`) |
|---|---|---|
| Base Zero-Shot | `STRUCT_EMPTY: 247`, `GROUND_INTERNAL_TOKEN: 25`, `CARD_TRANSLATED_NAME_VI: 4`, `LANG_NON_VIETNAMESE: 3`, `CARD_UNEXPECTED_NAME: 2` | `STRUCT_MISSING_PUNCT: 24` |
| `Cartavia-270M-VI-v0.1` | `CARD_TRANSLATED_NAME_VI: 24` | `STRUCT_MISSING_PUNCT: 2`, `STYLE_CLICHE_OPENING: 1` |
| `NarrativeComposer V2.3` | `CARD_TRANSLATED_NAME_VI: 3` | *(0)* |
| `NarrativeComposer V3.0` | *(0)* | *(0)* |

---

## 3. Phân tách Counterfactual: Biến thiên từ vựng vs Tín hiệu ngữ nghĩa (`proxy`)

Trên `50` cặp counterfactual (`r2_3_counterfactual_50_pairs.jsonl`, LoRA v0.1):
- Biến thiên từ vựng (`lexical_varied`, Jaccard < 0.92): **`50/50` (`100%`)**
- Cặp đổi **chiều lá (`orientation`)** có từ khóa tín hiệu đảo chiều hợp lý: **`4/10` (`40%`)** — cho thấy biến thiên từ vựng cao **không** đồng nghĩa với hiểu đúng chiều bài!
- Cặp đổi **focus**: **`10/10` (`100%`)** dịch chuyển mạnh (`Jaccard < 0.80`).
- Các biến khác (`other_shift`, Jaccard < 0.85): **`30/30` (`100%`)**.
