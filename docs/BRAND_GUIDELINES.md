# CARTAVIA — Brand Guidelines (v1.0)

**Version:** v1.0  
**Tagline:** *A Journey Through the Cards*  
**Creative Direction:** Italian Renaissance × Modern Editorial

---

## 1. Visual Philosophy
CARTAVIA evokes a Florentine archival folio: quiet `Nero` obsidian or `Ivory` vellum surfaces, restrained `1dp` hairline rules, and `AntiqueGold` geometry used sparingly (**maximum 5% visual ratio**).

### Forbidden Patterns
- **NO** purple neon or glowing gradients.
- **NO** heavy glassmorphism or real-time backdrop blur (must run smoothly on 4GB RAM Android devices).
- **NO** crystal balls or generic zodiac cliparts.
- **NO** superstitious fortune-telling copy (*"vũ trụ đã an bài"*, *"chắc chắn xảy ra"*).

---

## 2. Mathematical Vector Logo (`branding/logo/svg/`)
- **Primary Symbol (`cartavia-symbol.svg`, `200×200` viewBox):**
  - Outer diamond: `M100 18 L164 100 L100 182 L36 100 Z` (`stroke-width="2.5"`)
  - Vertical axis: `M100 18 V182` (`stroke-width="1.5"`)
  - Horizontal axis: `M36 100 H164` (`stroke-width="1.5"`)
  - Inner prism facet: `M100 18 L164 100 L100 100` (`stroke-width="1"`)
  - Central focal point: `<circle cx="100" cy="100" r="4.5" fill="currentColor" />`
- **Small Symbol (`cartavia-symbol-small.svg`, `24×24` viewBox):** Simplified geometry with thicker strokes (`1.6` / `1.0`) and no inner prism facet to prevent line congestion at `<= 24px`.

---

## 3. Canonical Color Tokens (`Color.kt` & `docs/CARTAVIA_DESIGN_SYSTEM.md` v1.1)
- **Dark Mode — `Warm Obsidian` (Default):** `#1C1B19` background (`WarmObsidian`), `#272522` surface (`SmokedUmber`), `#33302B` elevated (`WarmSlate`), `#F4EFE6` primary text (`SoftWarmIvory`), `#C4BEB2` secondary text (`BrightAlabaster`), `#E2C88B` champagne gold ornament (`ChampagneGold`), `#3E3B35` divider (`DarkBorderSubtle`), `#7A3341` primary action (`WarmBordeaux`).
- **Light Mode — `Florentine Vellum`:** `#F2ECE1` / `#F4EFE6` background (`FlorentineVellum`), `#E6DEC8` surface (`AgedPergamena`), `#FAF6EE` elevated (`SoftIvoryHighlight`), `#1E1D1B` / `#1E1D1A` ink text (`EngravingInk`), `#524E46` sepia secondary text (`RichSepiaInk`), `#8C6628` bronze-gold ornament (`BurnishedBronzeGold`), `#CFC5B2` divider (`LightBorderSubtle`), `#6B2735` primary action (`DeepBordeauxInk`).
- **Semantic Accents:** `BordeauxDeep` (`#4B202A`) for pressed states; `Olive` (`#747B65`) for grounded botanical/calm micro-action indicators.

---

## 4. Typography Scale (`Cormorant Garamond` + `Be Vietnam Pro`)
- **Display / Titles / Card Names:** `Cormorant Garamond` (`displayLarge` `36sp` down to `titleLarge` `18sp`).
- **Vietnamese Body / UI Controls / Interpretations:** `Be Vietnam Pro` (`titleMedium` `16sp` down to `Caption / labelSmall` `11sp`), with `lineHeight >= 1.45×` to preserve full Vietnamese diacritics.
