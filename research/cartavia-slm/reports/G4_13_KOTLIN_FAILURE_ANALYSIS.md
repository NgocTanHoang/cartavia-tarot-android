# G4.13 — Phân tích Lỗi Hệ thống Kotlin Offline Engine (V2.3 vs V3.0) & Giải pháp V3.1

- **Trạng thái:** `VERIFIED` từ dữ liệu thực nghiệm `research/cartavia-slm/reports/g4_13_v3_failure_forensics.json`
- **Lưu ý minh bạch:** Đánh giá chất lượng G4.12 sử dụng `AI_EVALUATOR` (human evaluation đang `PENDING`).

---

## 1. Root Cause #1 — Rò rỉ tên Concept tiếng Anh trong `card_symbolism.json` (`124/156` bản ghi)

- **Phát hiện (`MEASURED`):** `124/156` bản ghi (`79.5%`) trong `app/src/main/assets/tarot/v3/card_symbolism.json` chứa chuỗi mẫu tiếng Anh chưa Việt hóa, ví dụ: `"gợi mở góc nhìn về healthy boundaries, resource management."`.
- **Nguồn gốc:** `tools/migrate_knowledge_base_v3.py` (dòng ~240) ghép trực tiếp slug/label tiếng Anh vào trường hiển thị tiếng Việt thay vì ánh xạ qua `concepts.json -> label_vi`.
- **Khắc phục đã thực hiện (`VERIFIED`):**
  1. Việt hóa toàn bộ `124/156` bản ghi bằng `label_vi` từ `concepts.json` → còn lại **`0` bản ghi rò rỉ**.
  2. Vá `tools/migrate_knowledge_base_v3.py` với `concept_labels_vi` để tái migration không tái phát lỗi.
  3. Tạo lớp `ConceptDisplayMapper.kt` bao phủ `48/48` concept của KB V3.0 (kèm `drainMissingDiagnostics()` và `findLeakedIdentifiers()`).
  4. Chạy `python tools/validate_kb_v3.py --dir app/src/main/assets/tarot/v3 --mode full` → **`0` lỗi, `0` cảnh báo, `24/24` negative controls, `0/20` false positive, `passed: true`**.

---

## 2. Phân tích toàn bộ `14` ca V2.3 thắng V3.0 trong G4.12

| Case ID | Suite | Focus | Spread | V2.3 | V3.0 | Chiều thua nặng nhất |
|---|---|---|---:|---:|---:|---|
| `G412_D_007` | `difficult_40` | `LOVE` | `THREE_CARD_FLOW` | 30.0 | 21.5 | `reflection_quality (-3.0)`, `context_relevance (-2.0)`, `practical_action (-2.0)` |
| `G412_CF_12_B` | `counterfactual_30` | `LOVE` | `SITUATION_CHALLENGE_ADVICE` | 28.5 | 27.5 | `reflection_quality (-1.5)`, `semantic_correctness (-0.5)`, `narrative_coherence (-0.5)` |
| `G412_D_014` | `difficult_40` | `FAMILY` | `SITUATION_CHALLENGE_ADVICE` | 31.5 | 24.0 | `practical_action (-2.0)`, `reflection_quality (-2.0)`, `context_relevance (-1.5)` |
| `G412_N_067` | `normal_120` | `LOVE` | `THREE_CARD_FLOW` | 29.0 | 23.0 | `context_relevance (-2.0)`, `practical_action (-2.0)`, `reflection_quality (-2.0)` |
| `G412_N_081` | `normal_120` | `GENERAL` | `DAILY_REFLECTION` | 37.0 | 30.0 | `practical_action (-2.0)`, `reflection_quality (-2.0)`, `context_relevance (-1.0)` |
| `G412_N_021` | `normal_120` | `GENERAL` | `DAILY_REFLECTION` | 38.0 | 37.0 | `reflection_quality (-2.0)`, `practical_action (-1.0)` |
| `G412_N_001` | `normal_120` | `GENERAL` | `DAILY_REFLECTION` | 42.0 | 32.0 | `narrative_coherence (-3.0)`, `reflection_quality (-3.0)`, `evidence_grounding (-2.0)` |
| `G412_N_078` | `normal_120` | `CAREER` | `MIND_BODY_SPIRIT` | 25.0 | 21.0 | `context_relevance (-1.0)`, `narrative_coherence (-1.0)`, `practical_action (-1.0)` |
| `G412_N_069` | `normal_120` | `FAMILY` | `DAILY_REFLECTION` | 40.0 | 27.0 | `orientation_accuracy (-3.0)`, `practical_action (-3.0)`, `narrative_coherence (-2.0)` |
| `G412_N_055` | `normal_120` | `PERSONAL_GROWTH` | `THREE_CARD_FLOW` | 30.0 | 29.0 | `narrative_coherence (-1.0)`, `practical_action (-1.0)` |
| `G412_D_023` | `difficult_40` | `CAREER` | `SITUATION_CHALLENGE_ADVICE` | 35.0 | 26.0 | `practical_action (-3.0)`, `context_relevance (-2.0)`, `narrative_coherence (-2.0)` |
| `G412_CF_20_B` | `counterfactual_30` | `PERSONAL_GROWTH` | `SITUATION_CHALLENGE_ADVICE` | 30.0 | 28.0 | `semantic_correctness (-1.0)`, `narrative_coherence (-1.0)`, `practical_action (-1.0)` |
| `G412_D_022` | `difficult_40` | `LOVE` | `THREE_CARD_FLOW` | 27.0 | 25.0 | `semantic_correctness (-1.0)`, `context_relevance (-1.0)`, `narrative_coherence (-1.0)` |
| `G412_D_035` | `difficult_40` | `PERSONAL_GROWTH` | `SITUATION_CHALLENGE_ADVICE` | 37.0 | 28.0 | `context_relevance (-2.0)`, `narrative_coherence (-2.0)`, `practical_action (-2.0)` |

### Các mẫu lỗi lặp lại chính của V3.0
1. **Câu tổng hợp liệt kê máy móc (`narrative_coherence`):** V3.0 thường ghép `"X (Upright) cho thấy ..., Y (Reversed) mô tả ..., còn Z (Upright) mở ra ..."` thay vì kết nối nhân quả/tương phản giữa các lá.
2. **Câu hành động lệch ngữ cảnh câu hỏi (`practical_action`, `context_relevance`):** Ví dụ `G412_D_007` người dùng lo lắng về năng lực bản thân (*"Mình sợ rằng mình chẳng làm được gì trọn vẹn"*), focus `LOVE`, V3.0 lại gợi ý về khoảng cách địa lý (*"khi nỗi nhớ ... vì khoảng cách"*).
3. **Thiếu bám sát chiều lá trên `DAILY_REFLECTION` (`G412_N_069`):** V3.0 bị trừ `orientation_accuracy (-3.0)`.
4. **Rò rỉ tag/cụm tiếng Anh từ `card_symbolism.json`** làm giảm tự nhiên tiếng Việt.

---

## 3. Phân tích `8` ca LoRA v0.1 ≥ V3.0 (`R3.1`)

- `R23_CHAL_103` (22.5 vs 19.5), `R23_CHAL_059` (20.0 vs 20.0), `R23_CHAL_029` (22.0 vs 20.0)
- `R23_CF_027_a` (26.0 vs 24.5), `R23_CF_050_a` (20.0 vs 20.0), `R23_CF_029_b` (24.0 vs 23.5), `R23_CF_030_a` (20.5 vs 20.0), `R23_CF_032_a` (25.5 vs 24.5)
- **Điểm mạnh học được từ LoRA v0.1:** Văn phong liền mạch hơn khi chuyển ý giữa các lá bài và ít dùng cấu trúc `"X cho thấy..., Y mô tả..., Z mở ra..."`. Đây chính là nguyên tắc đã được đưa vào `NarrativeComposerV31` (mạch chuyển ý `CONTRASTS` / `REINFORCES` / hồi phục / điều kiện, giữ nguyên **100% logic tất định Kotlin**).

---

## 4. Thay đổi kiến trúc ở `V3.1`

- Giữ nguyên `NarrativeComposerV3.kt` (đóng băng làm baseline V3.0).
- Tạo `NarrativeComposerV31.kt` + `EnhancedTarotInterpreterV31.kt` + `ConceptDisplayMapper.kt` + `KnowledgeBaseV3Provider.kt`.
- Nối `AiProviderRouter.kt` với `preferV31InDebug: Boolean = false` (giữ V2.3 làm mặc định release cho tới khi toàn bộ cổng kiểm tra đạt chuẩn).
- Bảo toàn 100% `OutputSafetyValidator`, `CrisisKeywordFilter`, và fallback về `RuleBasedTarotInterpreter` / V2.3.
