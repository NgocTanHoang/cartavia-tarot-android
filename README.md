# CARTAVIA — *A Journey Through the Cards*

**CARTAVIA** is a privacy-first, offline-first Android Native **Tarot & Personal Reflection** application designed for Vietnamese users in an **Italian Renaissance × Modern Editorial** aesthetic.

> **Branch:** `research/cartavia-slm-gemma270m` (in sync with `origin/research/cartavia-slm-gemma270m` at `9717d86` | PR #1 merged to `origin/main` at `42cd753`).  
> **App Version:** `0.4.9-internal-beta` (`versionCode = 2`, `minSdk = 26`, `targetSdk = 35`).

---

## App Preview — *Florentine Vellum* (Live Capture on `TECNO CLA5`)

| Home | The Collection | Choose Your Spread | The Journal | Settings |
|:---:|:---:|:---:|:---:|:---:|
| ![Home](docs/screenshots/home_light.png) | ![The Collection](docs/screenshots/collection_light.png) | ![Choose Your Spread](docs/screenshots/reading_light.png) | ![The Journal](docs/screenshots/journal_light.png) | ![Settings](docs/screenshots/settings_light.png) |

---

## Current Milestone Status

| Gate / Track | Status | Highlights |
|---|---|---|
| **G0 — Foundation & Safety** | ✅ Completed | Dual Theme (`Warm Obsidian` Dark / `Florentine Vellum` Light), `Cormorant Garamond` + `Be Vietnam Pro`, `SecureRandom` Fisher–Yates shuffle, `LegalConsentManager` (`16+`), `CrisisKeywordFilter`. |
| **G1 — Knowledge & Collection** | ✅ Completed | 78-card Vietnamese dataset (`tarot_cards_vi.json`), *The Collection*, *Card Anatomy*, programmatic `TarotCardFrame`. |
| **G2 — The Reading Experience** | ✅ Completed | Scoped `ReadingGraph`: *Choose Your Spread* → *Question Input* (domain, scenario, emotional probes) → *Pause & Breathe* → *Shuffle & Draw* → *3D Card Reveal* → *Reading Result*. |
| **G3 — Journal & Offline Core** | ✅ Completed | Room Database v4 (*The Journal*, detail view, local personalization), DataStore preferences, Settings, offline privacy controls. |
| **G4.0–G4.10 — Hybrid AI & Review Studio** | ✅ Completed | `AiProviderRouter`, `RuleBasedTarotInterpreter`, `EnhancedTarotInterpreter` (`V2.3` default), 3-layer `SafetyValidator`, debug-only LiteRT-LM experimental runtime, Gemini Cascade proxy contract, local `tools/cartavia-review-studio/`. |
| **G4.11–G4.12 — Knowledge Base V3.0** | ✅ Completed | Normalized KB V3.0 (`78` cards, `156` orientation meanings, `780` contextual meanings, `48` concepts, `75` relationships, `21` scenarios), `EnhancedTarotInterpreterV3`. |
| **G4.13 — Offline Engine `V3.1.1`** | 🟡 `CONDITIONAL_GO` | Fixed `124/156` English concept leaks in `card_symbolism.json`, added `ConceptDisplayMapper`, `NarrativeComposerV31`, `KnowledgeBaseV3Provider`, and structured 7-category `SafetyValidator`. Human evaluation is **`PENDING`**. |
| **R0–R3.2 — Neuro-Symbolic SLM Research** | 🔬 Research (`NO_GO` for prod) | `Cartavia-270M-VI-v0.1` (LoRA on `unsloth/gemma-3-270m-it`) identified `24/280` prompt-induced translated card names (`strict_pass_rate = 91.43%`). Card-name-free `P2/P3` prompt ablation & mini-training pushed to private **Kaggle Tesla T4** (`QUEUED`). |
| **G5 — Billing / Auth / Cloud Sync** | ⏸ Deferred | Intentionally out of scope during G4.x. |

---

## Tarot Deck Artwork

Currently **29 / 78** WebP card pairs (`full` + `thumbnail`) are approved and integrated (`22` Major Arcana + `7` Minor Arcana). Remaining cards are tracked in `branding/tarot-deck/`.

![Major Arcana Contact Sheet](branding/tarot-deck/contact_sheets/sheet_major.png)

---

## Verified Benchmarks & Evaluation Charts

### 1. Offline Engine Quality (`G4.13`, `n = 60` blind cases, `AI_EVALUATOR` / Human `PENDING`)
- **`V3.1.1` vs `V2.3`:** **`58 wins / 1 draw / 1 loss`** (mean diff **`+7.392 / 35`**, 95% CI `[+6.342, +8.433]`)
- **`V3.1.1` vs `V3.0`:** **`53 wins / 2 draws / 5 losses`** (mean diff **`+5.400 / 35`**, 95% CI `[+4.342, +6.483]`)
- **Totals (`/35.0`):** `V2.3 = 18.475 ± 2.707` | `V3.0 = 20.467 ± 3.853` | **`V3.1.1 = 25.867 ± 3.295`**
- **JVM Latency (`200` cases):** `V2.3` P50 `2.35 ms` / P95 `6.41 ms` | `V3.0` P50 `10.26 ms` / P95 `21.05 ms` | **`V3.1.1` P50 `10.61 ms` / P95 `20.48 ms`**

| Blind Quality Comparison (`V2.3` vs `V3.0` vs `V3.1.1`) | Kotlin JVM Latency (`200` Cases) |
|:---:|:---:|
| ![Blind Comparison](research/cartavia-slm/reports/charts/g4_13_v23_v30_v31_blind_comparison.png) | ![JVM Latency](research/cartavia-slm/reports/charts/kotlin_jvm_latency_g413.png) |

### 2. Strict Validation & SLM Error Forensics (`R3.2`)
- **Strict Pass Rate:** Base Zero-Shot `2.50%` | LoRA `v0.1` `91.43%` | Kotlin `V2.3` `98.80%` | Kotlin `V3.0` **`100.00%`**
- **Key Finding:** `24/24` (`100%`) of LoRA `v0.1` translated card-name errors occurred when the input prompt itself contained a Vietnamese card name.

| Strict Structured Validator v2 Pass Rates | `Cartavia-270M-VI-v0.1` Error Forensics |
|:---:|:---:|
| ![Strict Validation](research/cartavia-slm/reports/charts/strict_validation_pass_rates_r32.png) | ![LoRA Errors](research/cartavia-slm/reports/charts/gemma_v01_error_distribution.png) |

### 3. Android Build & Device Verification
- **Unit Tests:** `testDebugUnitTest` **`121/121` PASS** | `testReleaseUnitTest` **`78/78` PASS**
- **Release Artifacts (R8 shrunk, `0` forbidden entries):**
  - `app-release-unsigned.apk`: **`7,330,112` bytes**
  - `app-release.aab`: **`10,066,469` bytes**
- **Lint:** `lintDebug` & `lintVitalRelease` **PASS**
- **Physical Device (`TECNO CLA5`, Android 16, `mt6789`, `7,685.6 MB` RAM):** debug steady cold start `1,886 ms`, `TOTAL PSS = 73.17 MB`, `0` crash/ANR. *(Physical `4 GB` RAM verification remains `PENDING`.)*

---

## Architecture & Design Principles

- **Platform:** Kotlin, Jetpack Compose, Material 3 (`CartaviaTheme`), Clean Architecture, MVVM + UDF, Hilt, Room v4, DataStore, Navigation Compose Type-Safe, Coroutines/Flow.
- **Bilingual Boundary:**
  - *English (`Cormorant Garamond`):* Card names, arcana/suits, `Upright`/`Reversed`, spread titles, core section headers (`Home`, `The Reading`, `The Collection`, `The Journal`).
  - *Vietnamese (`Be Vietnam Pro`):* Instructions, questions, interpretations, scenarios, emotional probes, suggested actions, reflection prompts, legal & safety content.
- **Safety & Privacy:** `CrisisKeywordFilter` intercepts crisis queries locally **before** shuffling or interpretation; `OutputSafetyValidator` enforces non-deterministic, non-coercive framing; no personal journal data leaves the device.
- **Visual System:** `0.dp` elevation, `1.dp` hairline borders, restrained gold accents (`≤ 5%`), zero glassmorphism/neon.
  - **Dark (`Warm Obsidian`):** `#1C1B19` background, `#272522` surface, `#F4EFE6` text, `#E2C88B` champagne gold, `#7A3341` bordeaux.
  - **Light (`Florentine Vellum`):** `#F2ECE1` background, `#E6DEC8` surface, `#1E1D1B` ink, `#8C6628` bronze-gold, `#6B2735` bordeaux.

---

## Quick Verification Commands

```powershell
# Validation scripts
python tools/validate_kb_v3.py --dir app/src/main/assets/tarot/v3 --mode full
python tools/audit_knowledge_base.py
python tools/validate_tarot_assets.py
node tools/cartavia-review-studio/test_studio_integrity.mjs

# Android tests, lint & release build
./gradlew testDebugUnitTest testReleaseUnitTest assembleDebug assembleRelease bundleRelease lintDebug lintVitalRelease
```

---

## Key Documentation

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — Application architecture & module layout
- [docs/CARTAVIA_DESIGN_SYSTEM.md](docs/CARTAVIA_DESIGN_SYSTEM.md) — Dual Theme design system & tokens
- [docs/G4_13_PRODUCTION_ENGINE.md](docs/G4_13_PRODUCTION_ENGINE.md) — Offline Engine `V3.1.1` architecture
- [research/cartavia-slm/reports/G4_13_R3_2_FINAL_DECISION.md](research/cartavia-slm/reports/G4_13_R3_2_FINAL_DECISION.md) — Gate decision matrix
- [research/cartavia-slm/reports/G4_13_V31_BLIND_EVALUATION.md](research/cartavia-slm/reports/G4_13_V31_BLIND_EVALUATION.md) — 60-case blind eval report
- [research/cartavia-slm/reports/G4_13_ANDROID_BENCHMARK.md](research/cartavia-slm/reports/G4_13_ANDROID_BENCHMARK.md) — `TECNO CLA5` telemetry
- [research/cartavia-slm/reports/R3_2_LORA_ERROR_ANALYSIS.md](research/cartavia-slm/reports/R3_2_LORA_ERROR_ANALYSIS.md) — `Cartavia-270M-VI-v0.1` forensics
- [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md) — Offline-first privacy commitment

---

## License & Intellectual Property

This codebase is shared under a [Source-Available License](./LICENSE) for technical review and personal study. The CARTAVIA brand identity, Tarot illustrations, and Vietnamese interpretation datasets (`tarot_cards_vi.json`, `assets/tarot/v3/*.json`) are strictly **All Rights Reserved** and may not be redistributed or used commercially.
