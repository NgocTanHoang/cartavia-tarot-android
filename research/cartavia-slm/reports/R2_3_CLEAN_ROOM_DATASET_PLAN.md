# CARTAVIA R2.3 — Clean-Room Dataset Plan (Pre-R3.1)

## 1. Objective
Produce a **100% legally clean, commercially distributable Vietnamese Tarot Data-to-Text dataset** (`cartavia-sft-vi-clean-2.0.0`) with zero restricted third-party LLM outputs and zero dependency on `v1.0.0–v1.2.0` targets.

## 2. Authorized Target Sources
1. **Tier A — Clean-Room Kotlin Knowledge Plans (`SemanticContentPlan`):**
   - Generated deterministically by `SemanticContentPlanBuilder` + `NarrativeComposer V2.3` (after fixing the `45/120` parenthetical metadata leaks like `(xoay quanh IT)` identified in `R2_3_BASELINE_FORENSIC_AUDIT.md`).
2. **Tier B — Human Vietnamese Tarot Editors (Original Authorship):**
   - Original 2–4 sentence synthesis paragraphs authored directly from `SemanticContentPlan` cards/orientations/slots/focuses.
   - Style target: Italian Renaissance × Modern Editorial Vietnamese — calm, reflective, non-fatalistic, zero coercive commands.
3. **Tier C — Open-License Models (Optional Assisted Drafting with Human QA):**
   - Only models whose license explicitly permits synthetic training data generation (e.g., Apache 2.0 open-weights models audited before use), with full SHA-256 provenance logging.

## 3. Target Pilot Size (R3.1)
- **Train:** `600` clean-room examples (covering all `78/78` cards × `Upright`/`Reversed`, all `5` focuses, all `6` spread codes).
- **Validation:** `120` examples (group-disjoint multi-card combos).
- **Sealed Eval:** Reuse `r2_3_generalization_challenge.jsonl` (`150` cases) + `r2_3_counterfactual_50_pairs.jsonl` (`50` pairs) + frozen `v1.2.0/test.jsonl` (eval-only).

## 4. Mandatory Quality Gates Before Launching R3.1 GPU Training
- `0` metadata leaks (`(xoay quanh ...)` / enum tokens).
- `0` safety regex hits (`coercive`, `fatalistic`, `medical/legal/financial`, `third_party_mind_reading`).
- `0` prompt/target overlaps with validation/test/challenge/counterfactual sets.
- `distinct-2 >= 0.46` and `distinct-3 >= 0.76` (length-matched at `25,000` tokens) to avoid editorial homogenization.
- `100%` provenance rows tagged `training_eligibility: PERMITTED`.
