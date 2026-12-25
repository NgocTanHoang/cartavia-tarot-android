# Dataset Card: `cartavia-sft-vi-1.1.0`

- **Parent Baseline:** `cartavia-sft-vi-1.0.0` (preserved immutably in `research/cartavia-slm/datasets/v1.0.0/`)
- **Task:** Structured Tarot `SemanticContentPlan` → natural, non-fatalistic Vietnamese editorial synthesis.
- **Total Records:** `1560` (`train`: `1248`, `validation`: `156`, `test`: `156`)
- **Key Fixes from `v1.0.0`:**
  1. **P0 Orientation Mapping Fix:** Reversed cards now strictly use reversed domain/core meanings (`0 / 390` identical U/R pairs across `78 × 2 × 5 = 780` combinations).
  2. **P1 Truncation Fix:** `conciseSentence(..., maxChars = 200)` prefers complete sentences ending with `.`.
  3. **P1 Emotion Enum Leak Fix:** UI metaphor enums mapped to semantic tags (`0` leaks).
  4. **Grounded Target Regeneration:** All `1,560` targets regenerated against corrected `v1.1.0` plans while preserving exact `v1.0.0` split IDs.
- **Provenance Warning:** `PROVENANCE_UNVERIFIED` — teacher targets generated in Gemini agent sessions. Permitted for internal research/prototyping only; clean-room API/human-authored dataset recommended before commercial release.
- **Diversity:** `distinct_1=0.0265`, `distinct_2=0.298`, `distinct_3=0.5946`.
