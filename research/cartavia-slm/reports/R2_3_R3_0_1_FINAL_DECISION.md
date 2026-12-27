# CARTAVIA R2.3 + R3.0.1 — Final 8-Axis Decision Matrix

- **Branch:** `research/cartavia-slm-gemma270m` (base commit `a2dd001`)
- **Overall Recommendation:** **`HOLD R3.1`** — do NOT launch full fine-tuning until (1) clean-room `PERMITTED` training dataset replaces restricted `v1.0.0–v1.2.0`, (2) Kaggle `R3.0.1` (`kernel_id: 155248741`) outputs are harvested, and (3) independent Vietnamese human review completes.

| # | Axis | Status | Key Evidence |
| :-: | :--- | :---: | :--- |
| 1 | Research & Git Integrity | `PASS_WITH_FLAGS` | `sealed_match=True`; 0 secrets/keys/binaries; 21 restricted datasets flagged locally. |
| 2 | V2.3 Baseline Forensics | `VERIFIED` | `120` cases analyzed: `70` scope mismatch, `45` upstream metadata leaks (`(xoay quanh IT)`), `4` rubric+boilerplate, `1` boilerplate. |
| 3 | Corrected Blind Eval | `AI_VERIFIED / HUMAN_PENDING` | Track B: `89.64` vs `85.43` (`+4.21`), W/D/L `93/9/18`, win-rate 95% CI `[0.700, 0.850]`. Decoys `18/18`. Human review `PENDING`. |
| 4 | Leakage & Challenge Suite | `PASS_WITH_FINDING` | TF-IDF max cosine `≤ 0.5817`, Jaccard max `≤ 0.5938`, unseen combos overlap `0`. Caught `40` `counterfactual_dev_100` overlaps. Created fresh `150` challenge + `50` CF pairs. |
| 5 | Linguistic Quality & Safety | `PARTIAL` | Length-matched `distinct-2`: `0.4306` (`v1.2.0`) vs `0.4470` (`v1.1.0`), `Δ=-0.0164`. Safety scan: `3` coercive, `1` fatalistic. `10` patch proposals exported. |
| 6 | Runtime Tokenizer Parity | `PARTIAL / RUNTIME_PENDING` | HF `100/100` verified; live C++ `llama.cpp` GGUF execution `PENDING` (no `llama_cpp` / no ADB device). |
| 7 | Eligibility & R3.1 Prep | `PASS` | Only `r3_0_smoke_eligible_64.jsonl` is `PERMITTED`. `r3_1_pilot.yaml`, notebook & validator pass preflight. |
| 8 | R3.0.1 Kaggle T4 Smoke | `SUBMITTED_AWAITING_OUTPUT` | Stale sessions cancelled (`108,000s` free). `kernel_id: 155248741` submitted (clean-room 64 fixtures only). Zero metrics fabricated. |
