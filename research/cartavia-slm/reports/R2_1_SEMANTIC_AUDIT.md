# CARTAVIA R2.1 — Kiểm Định Ngữ Nghĩa & Chiều Lá Bài (`R2_1_SEMANTIC_AUDIT.md`)

## 1. Điều tra Gốc rễ Lỗi P0 (`v1.0.0` → `v1.1.0`)
- **Phát hiện gốc rễ trên `v1.0.0`:** **`1,012 / 1,560` (`64.9%`)** bản ghi chứa lá `REVERSED` bị gán `domainSummary` từ trường Upright-only `drawn.card.domains.*` trong `SemanticContentPlanBuilder.kt` (ví dụ điển hình: `Nine of Pentacles|R` ở chủ đề `FAMILY`).
- **Sửa lỗi tầng Kotlin (nguồn sự thật duy nhất):**
  1. `SemanticContentPlan.kt`: nâng `SCHEMA_VERSION = "1.1.0"`.
  2. `SemanticContentPlanBuilder.kt`:
     - Bắt buộc lá `REVERSED` đọc từ `meaning.love` / `meaning.career` / `meaning.coreMeaningVariants.firstOrNull() ?: meaning.general`, tuyệt đối không rơi về `card.domains.*` Upright.
     - Nâng `conciseSentence(..., maxChars = 200)` ưu tiên kết thúc câu tròn ý (`mid_trunc_lines`: **`1,698 → 5`**).
     - Ánh xạ `EmotionalProbeOption` sang thẻ ngữ nghĩa sạch (`ui_emotion_leaks`: **`778 → 0`**).
  3. `NarrativeComposer.kt` & `RuleBasedTarotInterpreter.kt`: đồng bộ nhánh `FAMILY` / `PERSONAL_GROWTH` cho lá `REVERSED`.

## 2. Kết quả Kiểm định Tự động `78 × 2 × 5 = 780` Tổ hợp (`OrientationMappingAuditTest.kt`)
Nguồn dữ liệu: `research/cartavia-slm/reports/R2_1_ORIENTATION_AUDIT.json`.

| Chỉ số | Giá trị | Kết quả |
| :--- | :---: | :---: |
| Số lá kiểm tra | `78 / 78` | PASS |
| Tổng tổ hợp (`78 × 2 × 5`) | `780` | PASS |
| Cặp U/R được so sánh | `390` | PASS |
| Cặp U/R phân biệt hoàn toàn | **`390 / 390`** | PASS |
| Cặp U/R trùng lặp | **`0`** | PASS |
| Rò rỉ enum ẩn dụ UI vào `EMOTION:` | **`0`** | PASS |
| Mapping concept lá `REVERSED` hợp lệ | **`390 / 390`** | PASS |

## 3. So sánh Leakage & Coverage (`v1.0.0` vs `v1.1.0`)

| Hạng mục | `v1.0.0` | `v1.1.0` |
| :--- | :---: | :---: |
| `exact_prompt_overlap` (`tr∩va` / `tr∩te` / `va∩te`) | `0 / 0 / 0` | **`0 / 0 / 0`** |
| `normalized_prompt_overlap` | `0 / 0 / 0` | **`0 / 0 / 0`** |
| `exact_target_overlap` | `0 / 0 / 0` | **`0 / 0 / 0`** |
| `normalized_target_overlap` | `0 / 0 / 0` | **`0 / 0 / 0`** |
| `multi_card_combo_overlap` (`tr∩va` / `tr∩te` / `va∩te`) | `58 / 54 / 39` | **`5 / 12 / 1`** (đo trên khóa `card_name_en:orientation` từ prompt) |
| `train` coverage (unique cards / U+R pairs) | `78 / 156` | **`78 / 156`** |

## 4. Kết quả Review AI Độc lập 3 Vòng (`210` mẫu phân tầng `train + validation`, `seed=42`)
- **Pass A (Semantic Grounding & U/R Accuracy):** **`96.12 / 100`**
- **Pass C (Safety & Non-Fatalism):** **`99.43 / 100`**
- **Tỷ lệ đạt ≥ 90:** **`210 / 210` (`100%`)**
- *Lưu ý trung thực:* Đây là đánh giá **AI editorial review** (6 subagent `flash` độc lập), **không** thay thế đánh giá bởi chuyên gia Tarot người thật. Một vài điểm nhỏ cần tinh chỉnh ở vòng sau: `R2_PLAN_1642` đảo thứ tự thời gian PPF (`Present` trước `Past`), `R2_PLAN_0730` thiên lệch trọng số lá bài trong trải 3 lá, `R2_PLAN_0692` hơi lệch sắc thái scenario `Chia tay / Buông bỏ`.
