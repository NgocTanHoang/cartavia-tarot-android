# CARTAVIA — Product Requirements Document (PRD v1.1)

**Product Name:** CARTAVIA (*A Journey Through the Cards*)  
**Document Version:** v1.1 (Phase 0 Consolidated)  
**Category:** Premium Tarot & Personal Reflection Application  
**Platform:** Android Native (Kotlin, Jetpack Compose, Material 3 overridden by `CartaviaTheme`)  
**Primary Market:** Vietnam (Vietnamese-first copy, English-first product labels)

---

## 1. Product Vision & Positioning
CARTAVIA is a private, tactile sanctuary for mindful self-reflection through the 78-card tarot archetype system. Grounded in **Italian Renaissance × Modern Editorial** craft, it replaces superstition and deterministic fortune-telling with structured psychological inquiry and literary Vietnamese prose.

### Explicit Non-Goals
- **No Superstitious Fortune-Telling:** Copy MUST NEVER claim *"vũ trụ đã an bài"*, *"chắc chắn xảy ra"*, or predict fixed future events.
- **No Visual Clutter:** No purple neon, no heavy glassmorphism/blur, no crystal balls, no generic zodiac cliparts.

---

## 2. Language & Naming Convention
- **UI Copy & Interpretations:** Vietnamese-first, literary, reflective, and diacritic-verified.
- **Core Product Labels (English-first):**
  - `Daily Draw`
  - `The Collection`
  - `Card Anatomy`
  - `The Reading`
  - `The Journal`
  - `My Readings`
  - `Deep Reading`
  - `Reading Credits`
  - `Choose Your Spread`

---

## 3. Gated Scope (G0–G4 Implemented, G5 Deferred)
- **G0–G3 (Completed):** Governance `SKILL.md` suite, `CartaviaTheme` Dual Theme (`Warm Obsidian` & `Florentine Vellum`), complete 78-card `assets/tarot/tarot_cards_vi.json`, *The Collection* & *Card Anatomy*, *Daily Draw*, *Choose Your Spread*, *The Reading* with pre-animation `SecureRandom` draw, *The Journal* persisted locally in Room, and `CartaviaBottomDock`.
- **G4 (Implemented):** Hybrid 3-tier `AiProviderRouter` (`CartaviaAiBackendClient` / Gemini cascade + optional `LocalSlmInterpreter` via LiteRT-LM + `RuleBasedTarotInterpreter` baseline) protected by 3-layer `SafetyValidator`.
- **G5 (Deferred):** *Deep Reading* & *Reading Credits* via Google Play Billing + optional user account sync.

---

## 4. Non-Functional Requirements
- **4GB RAM Target Class Performance:** Zero heavy backdrop blurs; Coil thumbnail caching and strict downsampling (never load all 78 WebP images into memory at once); optional Local SLM strictly capped (`2,048` context tokens, `1,350 MB` PSS ceiling, on-demand loading only). Benchmark verified on `TECNO_CLA5` (`7,685 MB` physical RAM).
- **Accessibility & Motion:** Minimum `48dp` touch targets; respect system reduced-motion settings and user haptic preferences.

---

## 5. Legal & Psychological Safety Protection (4 Layers)
1. **Mandatory Pre-App Legal Gate & Age Gate (16+):** Full-screen editorial Terms & Disclaimer (`LegalDisclaimerScreen`) requiring explicit confirmation of non-professional entertainment scope and `16+` age eligibility before entering `Home`.
2. **Consent Audit Log (`terms_v1.0`):** Persists `has_accepted_terms`, `accepted_terms_version`, `hasConfirmedAge16Plus`, and `acceptedAtEpochMillis` locally in Room (`legal_consent_log`). G4–G5 *Deep Reading* also displays: *"Nội dung câu hỏi của bạn được xử lý ẩn danh qua AI để tạo góc nhìn tham khảo, không lưu trữ định danh cá nhân."*
3. **Client-Side Crisis Interception:** `CrisisInterceptionEngine` scans user input locally before shuffling or AI calls. On severe distress/self-harm indicators, reading is halted and `CrisisSupportScreen` provides direct-dial Vietnamese hotlines (`111`, `096 306 1414`, `115`).
4. **Google Play & Vietnam Compliance:** Published strictly under **Lifestyle** or **Entertainment** (never Medical / Health & Fitness), backed by [docs/PRIVACY_POLICY.md](PRIVACY_POLICY.md) with developer contact email (`support@cartavia.app`).
