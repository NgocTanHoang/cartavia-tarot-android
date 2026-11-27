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

## 3. Canonical Color Tokens (`branding/colors/cartavia-colors.json`)
- **Dark Mode (Default):** `Nero` (`#252522`) background, `NeroSoft` (`#302F2A`) elevated surface, `Ivory` (`#F5F0E6`) text, `DividerDark` (`#45433D`) rules, `GoldLight` (`#D0B77D`) subtle highlights.
- **Light Mode:** `Ivory` (`#F5F0E6`) background, `Pergamena` (`#E9DFC9`) parchment surface, `Nero` (`#252522`) text, `DividerLight` (`#D6CCB9`) rules, `AntiqueGold` (`#B18A4A`) highlights.
- **Brand & Semantic Accents:** `Bordeaux` (`#702F3B`) & `BordeauxDeep` (`#4B202A`) for primary/selected states; `Olive` (`#747B65`) for botanical/historical accents; `MutedStone` (`#8C887E`) for secondary text.

---

## 4. Typography Scale (`Cormorant Garamond` + `Be Vietnam Pro`)
- **Display / Titles / Card Names:** `Cormorant Garamond` (`displayLarge` `36sp` down to `titleLarge` `18sp`).
- **Vietnamese Body / UI Controls / Interpretations:** `Be Vietnam Pro` (`titleMedium` `16sp` down to `Caption / labelSmall` `11sp`), with `lineHeight >= 1.45×` to preserve full Vietnamese diacritics.
