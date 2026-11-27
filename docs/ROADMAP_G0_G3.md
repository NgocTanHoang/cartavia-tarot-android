# CARTAVIA — Gated Roadmap (G0–G3)

This project strictly enforces gated delivery. No Backend APIs, Google Sign-In, or Google Play Billing may be introduced before G4–G5.

---

## Gate G0 — Brand Foundation & Core Architecture (Current)
- Governance `SKILL.md` suite, `CLAUDE.md`, `.cursorrules`, and `docs/` (`PRD.md` v1.1, `BRAND_GUIDELINES.md` v1.0, `TAROT_ART_BIBLE.md`, `ROADMAP_G0_G3.md`).
- Mathematical vector logo (`200×200` & `<= 24px`) and Android Vector Drawables (`ic_cartavia_symbol.xml`, `ic_tarot_card_back.xml`).
- `CartaviaTheme` (Dark `Nero` default, Light `Ivory`/`Pergamena`), `Cormorant Garamond` + `Be Vietnam Pro` typography scale (`36sp`–`11sp`).
- `tarot_cards_vi.json` schema + 4 prototype cards with `General`/`Love`/`Career`/`Advice` meanings.
- `SecureRandom` Fisher–Yates `ShuffleEngine` + deterministic `OfflineInterpretationEngine` + unit tests.

## Gate G1 — *The Collection* & *Card Anatomy* (78 Cards)
- Complete 78-card `tarot_cards_vi.json` + verified WebP deck + `asset-provenance.csv`.
- *The Collection* browser with Coil downsampling/thumbnail caching and *Card Anatomy* detail view.

## Gate G2 — *Daily Draw*, *Choose Your Spread* & *The Reading*
- Pre-animation `SecureRandom` card draw & orientation calculation.
- Reduced-motion & haptic-compliant card reveal and deterministic contextual synthesis.

## Gate G3 — *The Journal* & *My Readings*
- Local Room persistence, reflection notes, reading history, and 4GB RAM + accessibility polish.

---

## Deferred Gates (G4–G5)
- **G4:** Backend sync API + Google Sign-In.
- **G5:** *Deep Reading* & *Reading Credits* via Google Play Billing.
