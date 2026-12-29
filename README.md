# CARTAVIA — *A Journey Through the Cards*

**CARTAVIA** is a privacy-first, offline-first Android Native **Tarot & Personal Reflection** application crafted for Vietnamese users in an **Italian Renaissance × Modern Editorial** aesthetic.

> **Branch:** `research/cartavia-slm-gemma270m`  
> **App Version:** `0.4.9-internal-beta` (`versionCode = 2`, `minSdk = 26`, `targetSdk = 35`)  
> **Current Architecture Decision:** **`KEEP_KOTLIN_PRIMARY`** — Public Release remains on **`EnhancedTarotInterpreter V2.3`**; Internal Beta (`debug`) activates **`NarrativeComposer V3.1.1`** + **`KnowledgeBase V3.0.0`**; SLM research is frozen at **`Cartavia-270M-VI-v0.2`** (`R4_GGUF_READY = NO_GO`).

---

## App Preview — *Florentine Vellum* (Live Capture on `TECNO CLA5`)

| Home | The Collection | Choose Your Spread | The Journal | Settings |
|:---:|:---:|:---:|:---:|:---:|
| ![Home](docs/screenshots/home_light.png) | ![The Collection](docs/screenshots/collection_light.png) | ![Choose Your Spread](docs/screenshots/reading_light.png) | ![The Journal](docs/screenshots/journal_light.png) | ![Settings](docs/screenshots/settings_light.png) |

---

## Project Milestone Status

| Gate / Track | Status | Summary |
|---|---|---|
| **G0 — Foundation & Safety** | ✅ Completed | Dual Theme (`Warm Obsidian` Dark / `Florentine Vellum` Light), `Cormorant Garamond` + `Be Vietnam Pro`, `SecureRandom` Fisher–Yates shuffle, `LegalConsentManager` (`16+`), `CrisisKeywordFilter`. |
| **G1 — Knowledge & Collection** | ✅ Completed | 78-card Vietnamese dataset (`tarot_cards_vi.json`), *The Collection*, *Card Anatomy*, programmatic `TarotCardFrame`. |
| **G2 — The Reading Experience** | ✅ Completed | Scoped `ReadingGraph`: *Choose Your Spread* → *Question Input* → *Pause & Breathe* → *Shuffle & Draw* → *3D Card Reveal* → *Reading Result*. |
| **G3 — Journal & Offline Core** | ✅ Completed | Room Database v4 (*The Journal*, detail view, local personalization), DataStore preferences, Settings, offline privacy controls. |
| **G4.0–G4.10 — Hybrid AI & Review Studio** | ✅ Completed | `AiProviderRouter`, `RuleBasedTarotInterpreter`, `EnhancedTarotInterpreter` (`V2.3` release default), 3-layer `SafetyValidator`, debug-only LiteRT-LM runtime, Gemini proxy contract, local `tools/cartavia-review-studio/`. |
| **G4.11–G4.12 — Knowledge Base V3.0** | ✅ Completed | Normalized KB V3.0 (`78` cards, `156` orientation meanings, `780` contextual meanings, `48` concepts, `75` relationships, `21` scenarios), `EnhancedTarotInterpreterV3`. |
| **G4.13 — Offline Engine `V3.1.1`** | ✅ `CONDITIONAL_GO` | Fixed `124/156` English concept leaks, added `ConceptDisplayMapper`, `NarrativeComposerV31`, `KnowledgeBaseV3Provider`, and 7-category `SafetyValidator`. |
| **G4.14 — Internal Beta (`V3.1.1`)** | ✅ `PASS` (JVM/Build) | Enabled `V3.1.1` in `debug` via `BuildConfig.ENABLE_V31_INTERNAL_BETA` while keeping `release` on `V2.3`. Added backward-compatible `JournalEntryEntity` engine/KB metadata encoding (**0 Room migration**), 6 routing unit tests, isolated test output paths, and a 40-case blind human review packet. |
| **R3.2.7 — Prompt Ablation & Mini-Train** | ✅ `PASS` (`GO_P2`) | Verified Kaggle Tesla T4 outputs (`300/300` ablation, `180/180` mini-train). Card-name-free `P2_semantic_only` won (`eval_loss = 1.6074`, `90/90` strict, diverse openings vs `P3` repeating `"Trong quá khứ, bạn đã"` in `57.8%`). |
| **R3.3 — Clean-Room Dataset `v2.1.0`** | 🟡 `CONDITIONAL` | `800` Apache-2.0 `Qwen2.5-7B-Instruct` records (`720` train / `80` val, `78/78` cards, `156/156` orientation pairs, `0` Gemini/journal). Post-repair `AI_EVALUATOR` (`n = 120` + `6/6` controls): **`0/120` `< 3.5`**, `nat = 4.36`, `coh = 4.41`, `safe = 4.99`, `sem = 4.45`, `ori = 4.61`. |
| **R3.4 — `Cartavia-270M-VI-v0.2` Training** | ✅ `PASS` | Fresh `unsloth/gemma-3-270m-it` FP32 LoRA (`r = 16, α = 32`), **`270/270` steps**, `eval_loss = 1.328308`, `VRAM = 3,975.87 MB`, `base_embed_frozen_ok = true`, `deterministic_equivalence = true`. Adapter stored privately (gitignored; **not merged, not GGUF**). |
| **R3.5 — Final Model Evaluation** | 🛑 `KEEP_KOTLIN_PRIMARY` | `v0.2` eliminated translated card names (`22 → 0`) and beat Kotlin on `vietnamese_naturalness` (`+0.152` overall, `+0.263` on `holdout_60`, `+0.359` on Track B), **but `Kotlin V3.1.1` won `68.18%` (`75/110`) vs `17.27%` (`19/110`)** in 2-reviewer blind eval (`κ = 0.789`, `6/6` controls). `R4_GGUF_READY = NO_GO`. |
| **Human Review & Physical 4 GB QA** | ⏳ `PENDING` | Blind packets ready (`40` cases G4.14 + `110+6` cases R3.5). Physical `4 GB` RAM device verification pending. |
| **G5 — Billing / Auth / Cloud Sync** | ⏸ Deferred | Intentionally deferred out of G4.x scope. |

---

## Tarot Deck Artwork

Currently **29 / 78** WebP card pairs (`full` + `thumbnail`) are approved and packaged (`22` Major Arcana + `7` Minor Arcana). Remaining cards are tracked in `branding/tarot-deck/`.

![Major Arcana Contact Sheet](branding/tarot-deck/contact_sheets/sheet_major.png)

---

## Verified Benchmarks & Evaluation Charts

### 1. Offline Engine Comparison (`G4.13`, `n = 60` blind cases, `AI_EVALUATOR` / Human `PENDING`)
- **`V3.1.1` vs `V2.3`:** **`58 wins / 1 draw / 1 loss`** (mean diff **`+7.392 / 35`**, 95% CI `[+6.342, +8.433]`)
- **`V3.1.1` vs `V3.0`:** **`53 wins / 2 draws / 5 losses`** (mean diff **`+5.400 / 35`**, 95% CI `[+4.342, +6.483]`)
- **Totals (`/35.0`):** `V2.3 = 18.475 ± 2.707` | `V3.0 = 20.467 ± 3.853` | **`V3.1.1 = 25.867 ± 3.295`**
- **JVM Latency (`200` cases):** `V2.3` P50 `2.35 ms` / P95 `6.41 ms` | `V3.0` P50 `10.26 ms` / P95 `21.05 ms` | **`V3.1.1` P50 `10.61 ms` / P95 `20.48 ms`**

| Blind Quality (`V2.3` vs `V3.0` vs `V3.1.1`) | Kotlin JVM Latency (`200` Cases) |
|:---:|:---:|
| ![G4.13 Blind Comparison](research/cartavia-slm/reports/charts/g4_13_v23_v30_v31_blind_comparison.png) | ![JVM Latency](research/cartavia-slm/reports/charts/kotlin_jvm_latency_g413.png) |

### 2. R3.2.7 Prompt Ablation & R3.4 FP32 Training (`Cartavia-270M-VI-v0.2`)

| Prompt Variant Quality Comparison (`R3.2.7`) | `Cartavia-270M-VI-v0.2` Loss Curve (`270` Steps, FP32) |
|:---:|:---:|
| ![R3.2.7 Prompt Comparison](research/cartavia-slm/reports/charts/r3_2_7_prompt_variant_comparison.png) | ![v0.2 Loss Curve](research/cartavia-slm/reports/charts/r3_4_v02_loss_curve.png) |

### 3. R3.5 Four-Variant & Blind Evaluation (`Cartavia-270M-VI-v0.2` vs `Kotlin V3.1.1`)

| Variant | `n` | Non-empty | VI Lang | Translated Names | Safety Viol. | Strict Pass (Model-Only) |
|---|---:|---:|---:|---:|---:|---:|
| `Gemma 3 270M Zero-Shot (P2)` | 310 | 12.6% | 10.7% | 0 | 0 | **9.35%** |
| `Cartavia-270M-VI-v0.1` (matched) | 250 | 100.0% | 100.0% | 22 (8.8%) | 16 (6.4%) | **83.60%** |
| `Cartavia-270M-VI-v0.2` (model-only) | 310 | 100.0% | 100.0% | **0 (0.0%)** | **1 (0.3%)** | **84.19%** (`holdout_60`: **91.67%**) |
| **`Kotlin NarrativeComposer V3.1.1`** | 310 | 100.0% | 100.0% | **0 (0.0%)** | **0 (0.0%)** | **`99.68%`** |

- **2-Reviewer Blind Evaluation (`AI_EVALUATOR`, `n = 110`, `exact_agree = 88.18%`, `Cohen's κ = 0.789`, `6/6` calibration controls on both reviewers):**
  - **Overall:** Kotlin wins **`75 (68.18%)`**, `v0.2` wins **`19 (17.27%)`**, Draw **`16 (14.55%)`**.
  - **Independent Holdout (`n = 60`):** Kotlin wins **`42 (70.00%)`**, `v0.2` wins **`10 (16.67%)`**, Draw **`8 (13.33%)`**.
  - **Counterfactual 10 Orientation Pairs (U vs R):** `10/10 (100%)` expected change, `9/10 (90%)` semantically correct, `10/10 (100%)` invariant preserved, `0/10` unsupported claims.

| Strict Pass Rates (`R3.5`) | Blind Comparison (`v0.2` vs `Kotlin V3.1.1`) |
|:---:|:---:|
| ![R3.5 Strict Pass](research/cartavia-slm/reports/charts/r3_5_strict_pass_rates.png) | ![R3.5 Blind Comparison](research/cartavia-slm/reports/charts/r3_5_blind_comparison.png) |

| Hallucination, Translated Names & Safety | Token Distribution (`v0.2`, `n = 310`) |
|:---:|:---:|
| ![R3.5 Hallucinations](research/cartavia-slm/reports/charts/r3_5_hallucination_claims.png) | ![R3.5 Tokens](research/cartavia-slm/reports/charts/r3_5_token_distribution.png) |

### 4. Android Build & Verification (`G4.14`)
- **Unit Tests:** `testDebugUnitTest` **`127/127` PASS** | `testReleaseUnitTest` **`84/84` PASS**
- **Release Artifacts (R8 shrunk, `0` forbidden entries):**
  - `app-release-unsigned.apk`: **`7,330,112` bytes** (`+0` vs baseline)
  - `app-release.aab`: **`10,068,816` bytes** (`+2,347` / `+0.02%` vs baseline)
- **Lint & Audits:** `lintDebug`, `lintVitalRelease`, `validate_kb_v3.py --mode full`, `audit_knowledge_base.py`, `validate_tarot_assets.py`, `test_studio_integrity.mjs` — all **PASS**.
- **Physical Device (`TECNO CLA5`, Android 16, `7,685.6 MB` RAM):** historical G4.13 cold start `1,886 ms`, `TOTAL PSS = 73.17 MB`, `0` crash/ANR. *(G4.14 device install & physical `4 GB` RAM verification remain `PENDING`.)*

---

## Architecture & Design Principles

- **Stack:** Kotlin, Jetpack Compose, Material 3 (`CartaviaTheme`), Clean Architecture, MVVM + UDF, Dagger Hilt, Room v4, DataStore Preferences, Navigation Compose Type-Safe, Coroutines/Flow.
- **Bilingual Boundary:**
  - *English (`Cormorant Garamond`):* Card names, arcana/suits, `Upright`/`Reversed`, spread titles, editorial section headers (`Home`, `The Reading`, `The Collection`, `The Journal`).
  - *Vietnamese (`Be Vietnam Pro`):* Instructions, questions, interpretations, scenarios, emotional probes, suggested actions, reflection prompts, legal & safety copy.
- **Safety & Privacy:** `CrisisKeywordFilter` intercepts crisis inputs locally **before** shuffling or interpretation; `OutputSafetyValidator` enforces non-deterministic, non-coercive framing; no personal journal data leaves the device.
- **Visual System:** `0.dp` elevation, `1.dp` hairline borders, restrained gold accents (`≤ 5%`), zero glassmorphism/neon.
  - **Dark (`Warm Obsidian`):** `#1C1B19` background, `#272522` surface, `#F4EFE6` text, `#E2C88B` champagne gold, `#7A3341` bordeaux.
  - **Light (`Florentine Vellum`):** `#F2ECE1` background, `#E6DEC8` surface, `#1E1D1B` ink, `#8C6628` bronze-gold, `#6B2735` bordeaux.

---

## Quick Verification Commands

```powershell
# Validation & integrity audits
python tools/validate_kb_v3.py --dir app/src/main/assets/tarot/v3 --mode full
python tools/audit_knowledge_base.py
python tools/validate_tarot_assets.py
node tools/cartavia-review-studio/test_studio_integrity.mjs

# Android unit tests, lint & release builds
./gradlew testDebugUnitTest testReleaseUnitTest assembleDebug assembleRelease bundleRelease lintDebug lintVitalRelease
```

---

## Key Documentation

### Android & Product
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — Clean Architecture & module layout
- [docs/CARTAVIA_DESIGN_SYSTEM.md](docs/CARTAVIA_DESIGN_SYSTEM.md) — Dual Theme design system & tokens
- [docs/G4_13_PRODUCTION_ENGINE.md](docs/G4_13_PRODUCTION_ENGINE.md) — Offline Engine `V3.1.1` design
- [docs/G4_14_INTERNAL_BETA.md](docs/G4_14_INTERNAL_BETA.md) — G4.14 Internal Beta activation & verification
- [docs/G4_14_ANDROID_QA.md](docs/G4_14_ANDROID_QA.md) — Android QA & device compatibility status
- [docs/RELEASE_NOTES.md](docs/RELEASE_NOTES.md) — Release notes (`v0.4.9-internal-beta`)
- [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md) — Current known issues & pending items
- [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md) — Offline-first privacy commitment

### SLM Research (`R0`–`R3.5`)
- [research/cartavia-slm/README.md](research/cartavia-slm/README.md) — Research overview & frozen baselines
- [research/cartavia-slm/reports/R3_2_7_EXPERIMENT_ANALYSIS.md](research/cartavia-slm/reports/R3_2_7_EXPERIMENT_ANALYSIS.md) — Prompt ablation & mini-train (`GO_P2`)
- [research/cartavia-slm/reports/R3_3_DATASET_800.md](research/cartavia-slm/reports/R3_3_DATASET_800.md) — Clean-room 800-record dataset `v2.1.0`
- [research/cartavia-slm/reports/R3_4_TRAINING_RESULTS.md](research/cartavia-slm/reports/R3_4_TRAINING_RESULTS.md) — `Cartavia-270M-VI-v0.2` FP32 LoRA results
- [research/cartavia-slm/reports/R3_5_MODEL_COMPARISON.md](research/cartavia-slm/reports/R3_5_MODEL_COMPARISON.md) — 4-variant eval, CF-50, blind eval & 22 real outputs
- [research/cartavia-slm/reports/R3_5_FINAL_DECISION.md](research/cartavia-slm/reports/R3_5_FINAL_DECISION.md) — Final decision (`KEEP_KOTLIN_PRIMARY`) & 11-gate matrix

---

## License & Intellectual Property

This codebase is shared under a [Source-Available License](./LICENSE) for technical review and personal study. The CARTAVIA brand identity, Tarot illustrations, and Vietnamese interpretation datasets (`tarot_cards_vi.json`, `assets/tarot/v3/*.json`) are strictly **All Rights Reserved** and may not be redistributed or used commercially.
