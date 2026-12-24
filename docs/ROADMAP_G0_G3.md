# CARTAVIA — Gated Roadmap (G0–G5)

This project enforces gated delivery across offline-first foundations (G0–G3), Hybrid AI interpretation (G4), and future monetization (G5).

---

## Gate G0 — Brand Foundation & Core Architecture (**Completed**)
- Governance `SKILL.md` suite, `GEMINI.md`, and `docs/` (`PRD.md`, `BRAND_GUIDELINES.md`, `CARTAVIA_DESIGN_SYSTEM.md`, `TAROT_ART_BIBLE.md`, `ROADMAP_G0_G3.md`).
- Mathematical vector logo (`200×200` & `<= 24px`) and Android Vector Drawables (`ic_cartavia_symbol.xml`, `ic_tarot_card_back.xml`).
- `CartaviaTheme` Dual Theme (`Warm Obsidian` Dark default & `Florentine Vellum` Light), `Cormorant Garamond` + `Be Vietnam Pro` typography scale.
- `SecureRandom` Fisher–Yates `ShuffleEngine`, `SpreadEngine`, `CrisisKeywordFilter`, and `LegalDisclaimerScreen` (`16+` gate).

## Gate G1 — *The Collection* & *Card Anatomy* (**Completed**)
- Complete 78-card `assets/tarot/tarot_cards_vi.json` + verified WebP artwork (`assets/tarot/full/<id>.webp` & `assets/tarot/thumbnails/<id>.webp`) + `asset-provenance.csv`.
- *The Collection* browser (`LibraryScreen`) with collapsible title + pinned search/filters, Coil thumbnail caching, and *Card Anatomy* (`CardDetailScreen`).

## Gate G2 — *Daily Draw*, *Choose Your Spread* & *The Reading* (**Completed**)
- Pre-animation `SecureRandom` draw & orientation calculation (`Upright`/`Reversed`).
- `PauseAndBreatheScreen` (Coil preload), `ShuffleAndDrawScreen` (Riffle $\rightarrow$ Cut-the-Deck $\rightarrow$ Press-to-hover Fan), `CardRevealScreen` (3D `graphicsLayer` flip + `Reduced Motion` fallback), `QuestionInputScreen` (5 domains, `Scenario` chips, `EmotionalProbe` 2×2 grid), and `ReadingResultScreen`.

## Gate G3 — *The Journal*, Dual Theme & Navigation Dock (**Completed**)
- Local Room persistence (`CartaviaDatabase` v4, `JournalEntryEntity`), timeline filtering, detail notes (`JournalDetailScreen`), `SettingsScreen` Dual Theme switcher, and auto-hiding `CartaviaBottomDock`.

## Gate G4 — Hybrid 3-Tier AI Interpretation & Gemini Cascade (**Implemented**)
- 5-part Tarot Knowledge Base (`tarot_cards_vi.json`, `spreads.json`, `scenarios.json`, `combinations.json`, `templates_vi.json`).
- `AiProviderRouter` unifying Tier 3 (`CartaviaAiBackendClient` Backend Proxy + debug-only `ResilientReadingInterpreter` Gemini cascade: `Gemini 4 Hydrogen` $\rightarrow$ `Gemini 3.8 Flash` $\rightarrow$ `Gemini 3.6 Flash` $\rightarrow$ `Gemini 3.5 Flash Lite`), Tier 2 (`LocalSlmInterpreter` via LiteRT-LM with `2,048` context ceiling and `1,350 MB` PSS guard), and Tier 1 (`RuleBasedTarotInterpreter`), protected by 3-layer `SafetyValidator`.

---

## Deferred Gate (G5)
- **G5:** *Deep Reading* & *Reading Credits* via Google Play Billing + optional user account sync.
