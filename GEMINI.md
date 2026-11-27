# CARTAVIA PROJECT RULES
@.agents/skills/cartavia-brand-governance/SKILL.md
@.agents/skills/cartavia-safety-ethics/SKILL.md
@.agents/skills/cartavia-offline-engine/SKILL.md
@.agents/skills/cartavia-compose-ui/SKILL.md

**Project:** `CARTAVIA` (*A Journey Through the Cards*) — Premium Tarot & Personal Reflection App (Android Native, Kotlin, Jetpack Compose).

## Non-Negotiable Rules
- **Gated Roadmap (G0–G3 Offline-First):** NO Backend APIs, Retrofit/OkHttp/Ktor, Google Sign-In, Google Play Billing, or local LLMs until G4–G5.
- **Aesthetic:** Italian Renaissance × Modern Editorial. Dark mode (`Nero` `#252522`) is default; Light mode (`Ivory` `#F5F0E6` / `Pergamena` `#E9DFC9`) is also supported. `AntiqueGold` (`#B18A4A`) / `GoldLight` (`#D0B77D`) <= 5% visual ratio.
- **Forbidden:** NO purple neon, NO heavy glassmorphism/blur, NO crystal balls, NO generic zodiac cliparts, NO superstitious fortune-telling copy (*"vũ trụ đã an bài"*, *"chắc chắn xảy ra"*).
- **Safety, Ethics & Balanced Guidance:** Follow `[Acknowledge Emotional State] + [Suggest a Safe, Immediate Micro-Action]` (`suggested_action`, 25–40 Vietnamese words). NEVER use coercive commands (*"Bạn phải..."*, *"Bắt buộc..."*, *"Đừng bao giờ..."*) or destiny predictions (*"Chắc chắn sẽ..."*, *"Vận hạn đã định..."*). Enforce `LegalConsentManager` (`accepted_terms_version = "1.0"`, `16+` gate) and `CrisisKeywordFilter.containsCrisisIndicators()` before shuffling.
- **Typography:** `Cormorant Garamond` (Display/Titles/Card Names) + `Be Vietnam Pro` (Vietnamese body/UI/interpretations). Verify full Vietnamese diacritics.
- **Naming:** Vietnamese-first UX copy; English-first core labels (`Daily Draw`, `The Collection`, `Card Anatomy`, `The Reading`, `The Journal`, `My Readings`, `Deep Reading`, `Reading Credits`, `Choose Your Spread`).
- **Card Draw Integrity:** `java.security.SecureRandom` + Fisher–Yates shuffle; `Upright`/`Reversed` calculated independently **before** any UI animation starts.
- **4GB RAM Budget:** Coil thumbnail caching + strict downsampling; never load all 78 WebP images into memory at once. Respect system reduced-motion settings.
