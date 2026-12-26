# CARTAVIA R2.3 — Corrected Blind Evaluation (Track A + Track B)

- **Evaluator Attribution:** `AI_EVALUATOR` (NOT human reviewers — human Vietnamese review remains **`PENDING`**).
- **Bootstrap Resamples:** `10,000` (seed `42`).

## 1. Track A — V2.3 Baseline Forensic Correction
- `R2.2` reported `narrative_v23` mean: **`3.42` / 100** (`101/120` rejected).
- **Why this diverges from `G4.10.3` (`4.438/5`):** `R2.2` evaluated only the 1-sentence `internal_metadata.fallback_synthesis_vi`, which also leaked upstream NLP tokens (`45/120` cases, e.g., `(xoay quanh IT)`). See `R2_3_BASELINE_FORENSIC_AUDIT.md`.
- **Rule going forward:** Do NOT cite `3.42/100` as the quality of `EnhancedTarotInterpreter V2.3` as a whole.

## 2. Track B — `v1.2.0` vs `v1.1.0` (`n = 120` scenarios)
- `v1.1.0` mean: **`85.43`** · `v1.2.0` mean: **`89.64`** · Δ = **`+4.21`**
- Pairwise W/D/L: **`93 / 9 / 18`**
- Win-rate 95% Bootstrap CI (`10,000` resamples): **`0.775`** (`[0.700, 0.850]`, `p(>0) = 1.0`)
- Net preference `(W−L)/N` 95% Bootstrap CI: **`0.625`** (`[0.492, 0.750]`)
- **Trade-off flagged honestly:** `R2_3_LINGUISTIC_QUALITY.md` shows `v1.2.0` slightly reduced lexical diversity (`Δ distinct-2 = -0.0164`, `Δ distinct-3 = -0.0163`).

## 3. Inter-Rater Reliability (`30`-case overlap)
- Mean absolute score diff: **`6.2`** (median **`2.0`**)
- Preference agreement: **`22/30` (`73.3%`)**
