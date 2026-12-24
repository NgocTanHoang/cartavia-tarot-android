# CARTAVIA PROJECT RULES
@.agents/skills/cartavia-brand-governance/SKILL.md
@.agents/skills/cartavia-safety-ethics/SKILL.md
@.agents/skills/cartavia-offline-engine/SKILL.md
@.agents/skills/cartavia-compose-ui/SKILL.md

**Project:** `CARTAVIA` (*A Journey Through the Cards*) — Premium Tarot & Personal Reflection App (Android Native, Kotlin, Jetpack Compose).

## Non-Negotiable Rules
- **Design System Single Source of Truth:** Follow `docs/CARTAVIA_DESIGN_SYSTEM.md` (Version 1.0) for all tonal surfaces, restrained gold accents (`<= 5%`, active/selected only), `0.dp` elevation, `CardRadius` (`6.dp`) / `ControlRadius` (`4.dp`), typography, and responsive breakpoints.
- **Gated Roadmap (G0–G3 Offline-First):** NO Backend APIs, Retrofit/OkHttp/Ktor, Google Sign-In, Google Play Billing, or local LLMs until G4–G5.
- **Aesthetic:** Italian Renaissance × Modern Editorial. Dark mode (`Nero` `#252522`) is default; Light mode (`Ivory` `#F5F0E6` / `Pergamena` `#E9DFC9`) is also supported. `AntiqueGold` (`#B18A4A`) / `GoldLight` (`#D0B77D`) <= 5% visual ratio.
- **Forbidden:** NO purple neon, NO heavy glassmorphism/blur, NO crystal balls, NO generic zodiac cliparts, NO superstitious fortune-telling copy (*"vũ trụ đã an bài"*, *"chắc chắn xảy ra"*).
- **Safety, Ethics & Balanced Guidance:** Follow `[Acknowledge Emotional State] + [Suggest a Safe, Immediate Micro-Action]` (`suggested_action`, 25–40 Vietnamese words). NEVER use coercive commands (*"Bạn phải..."*, *"Bắt buộc..."*, *"Đừng bao giờ..."*) or destiny predictions (*"Chắc chắn sẽ..."*, *"Vận hạn đã định..."*). Enforce `LegalConsentManager` (`accepted_terms_version = "1.0"`, `16+` gate) and `CrisisKeywordFilter.containsCrisisIndicators()` before shuffling.
- **Typography:** `Cormorant Garamond` (Display/Titles/Card Names) + `Be Vietnam Pro` (Vietnamese body/UI/interpretations). Verify full Vietnamese diacritics.
- **Two-Tier Bilingual Boundary:**
  - *English-Only Layer (`Cormorant Garamond`):* All 78 card titles (`name_en`), arcana/suit names (`Major Arcana`, `Wands`, `Cups`, `Swords`, `Pentacles`), orientation tags (`Upright`, `Reversed`), spread titles (`One Card`, `Past – Present – Future`, `Situation – Challenge – Advice`), and primary feature headers (`Daily Draw`, `The Collection`, `Card Anatomy`, `The Reading`, `The Journal`, `My Readings`, `Deep Reading`, `Reading Credits`, `Choose Your Spread`) without Vietnamese subtitles. Keep `name_vi` in `tarot_cards_vi.json` strictly as hidden search metadata.
  - *Vietnamese-Only Layer (`Be Vietnam Pro`):* All user data collection prompts, question placeholders, reflection topics (`Tổng quan`, `Tình cảm`, `Sự nghiệp`), breathing ritual guidance, interpretations, `suggested_action`, `reflection_prompt`, settings labels, and legal/crisis screens.
- **Card Draw Integrity:** `java.security.SecureRandom` + Fisher–Yates shuffle; `Upright`/`Reversed` calculated independently **before** any UI animation starts.
- **4GB RAM Budget:** Coil thumbnail caching + strict downsampling; never load all 78 WebP images into memory at once. Respect system reduced-motion settings.
