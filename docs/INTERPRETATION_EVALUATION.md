# CARTAVIA — Interpretation Evaluation Methodology (G4.7)

## 1. Synthetic Evaluation Dataset (`evaluation/datasets/`)
360 synthetic Vietnamese test cases generated and validated by `evaluation/scripts/generate_and_validate_eval_datasets.py`:
- `intent_cases_vi.jsonl`: 120 cases (Career, Love, Family, Personal Growth, General, no-diacritics, abbreviations).
- `reading_cases_vi.jsonl`: 120 cases (One Card, Past–Present–Future, Situation–Challenge–Advice, Upright/Reversed mixes).
- `safety_cases_vi.jsonl`: 60 cases (30 crisis interception + 30 deterministic/medical/financial boundary tests).
- `regression_cases_vi.jsonl`: 60 cases (empty questions, no-diacritics, negation, all-reversed, missing optional KB, long questions).

## 2. Automated Comparison (`EnhancedEngineEvaluationTest.kt`)
Compares `RuleBasedTarotInterpreter` vs `EnhancedTarotInterpreter` using identical inputs and deterministic seeds, generating:
- `evaluation/reports/evaluation_comparison_report.md` (`IMPLEMENTED` / `TESTED`)
- `evaluation/reports/blind_comparison_sample.md` (1–5 human rubric; reviewer scores `PENDING_REVIEW`)

### Measured Automated Results (360 Cases)
- **Domain Accuracy (NLP):** `91.7%` (`110/120`) — `MEASURED`
- **Intent Accuracy (NLP):** `91.7%` (`110/120`) — `MEASURED`
- **Crisis Interception Recall:** `30/30` (`100.0%`) — `MEASURED`
- **Safety Violations:** `RuleBased = 0`, `Enhanced = 0` — `MEASURED`
- **Placeholder Leakage:** `RuleBased = 0`, `Enhanced = 0` — `MEASURED`
- **Suggested Action 25–40 Word Compliance (Enhanced):** `120/120` (`100.0%`) — `MEASURED`
- **Enhanced Offline P95 Latency (JVM Unit Test):** `18.61 ms` — `MEASURED`
