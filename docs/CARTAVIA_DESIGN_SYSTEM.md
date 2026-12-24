# CARTAVIA DESIGN SYSTEM · VERSION 1.1

**Aesthetic Direction:** Italian Renaissance × Modern Editorial  
**Platform:** Android Native (Kotlin + Jetpack Compose, Material 3 overridden by `CartaviaTheme`)  
**Core Principle:** Renaissance art lives in the woodcut illustrations, serif typography, and warm archival tones. Modern Editorial lives in disciplined grid geometry, purposeful negative space, restrained borders, and clear visual hierarchy.

---

## 01. Tonal Surface Hierarchy & Dual Theme Color System (`Color.kt`)
Never treat the screen as a single flat plane, and never rely on neon gradients or drop-shadow glows. Create depth through tonal layering, hairline rules, and localized parchment accents across both **Warm Obsidian (Dark, Default)** and **Florentine Vellum (Light)** themes.

| Semantic Token | Dark Mode (`Warm Obsidian`, Default) | Light Mode (`Florentine Vellum`) | Role & Usage Rule |
| :--- | :--- | :--- | :--- |
| `BackgroundPrimary` | `WarmObsidian` (`#1C1B19`) | `FlorentineVellum` (`#F2ECE1`) / `Ivory` (`#F4EFE6`) | Base screen canvas |
| `SurfaceContainer` | `SmokedUmber` (`#272522`) | `AgedPergamena` (`#E6DEC8`) | Content sections, reading synthesis panels |
| `SurfaceElevated` | `WarmSlate` (`#33302B`) | `SoftIvoryHighlight` (`#FAF6EE`) | Active cards, bottom sheets, modal dialogs |
| `SurfaceEditorialInset` | `AgedPergamena` (`#E6DEC8`) | `AgedPergamena` (`#E6DEC8`) | Localized archival callout (`EditorialInsetPanel`) for `suggested_action` & `reflection_prompt` using `EngravingInk` (`#1E1D1B` / `#1E1D1A`) text |
| `ActionPrimary` | `WarmBordeaux` (`#7A3341`) | `DeepBordeauxInk` (`#6B2735`) | Primary CTA fill (`CartaviaPrimaryButton`, paired with warm ivory text, **NO gold border**) |
| `ActionPressed` | `BordeauxDeep` (`#4B202A`) | `BordeauxDeep` (`#4B202A`) | Pressed/active button state |
| `TextPrimary` | `SoftWarmIvory` (`#F4EFE6`) | `EngravingInk` (`#1E1D1B` / `#1E1D1A`) | Headings, card titles, body copy |
| `TextSecondary` | `BrightAlabaster` (`#C4BEB2`) | `RichSepiaInk` (`#524E46`) | Accessible WCAG AA (≥ 4.5:1) captions, subtitles, orientation tags |
| `AccentGold` / `Ornament` | `ChampagneGold` (`#E2C88B`) | `BurnishedBronzeGold` (`#8C6628`) | **≤ 5% visual budget** — active/selected borders (`1.5.dp`) and primary ornaments ONLY |
| `AccentPositive` | `Olive` (`#747B65`) | `Olive` (`#747B65`) | Grounded micro-action callout, calm indicators |
| `BorderSubtle` | `DarkBorderSubtle` (`#3E3B35`) | `LightBorderSubtle` (`#CFC5B2`) | Default `1.dp` hairline rules and card borders |

### Restrained Gold Accent Rule
- `ChampagneGold` (`#E2C88B` Dark) / `BurnishedBronzeGold` (`#8C6628` Light) is strictly a focal accent (**≤ 5% area**) for `isSelected = true` / `isHighlighted = true` borders and primary editorial ornaments.
- **NEVER** use gold for default card borders or button outlines. Default borders use `1.dp` `DarkBorderSubtle` (`#3E3B35`) / `LightBorderSubtle` (`#CFC5B2`).

---

## 02. Typography Hierarchy & Two-Tier Bilingual Boundary
- **`Cormorant Garamond`** (`Display`, `Heading`, `CardTitle`, `RomanNumerals`):
  - Strictly English-only Tarot taxonomy: all 78 card titles (`name_en`), arcana/suit names (`Major Arcana`, `Wands`, `Cups`, `Swords`, `Pentacles`), orientation tags (`Upright`, `Reversed`), spread titles, and core feature headers (`Daily Draw`, `The Collection`, `Card Anatomy`, `The Reading`, `The Journal`).
  - `name_vi` in `tarot_cards_vi.json` remains hidden search metadata only.
- **`Be Vietnam Pro`** (`Body`, `Label`, `Caption`):
  - Zero wide letter-spacing (`0.sp`) on Vietnamese lowercase UI labels and body copy.
  - Line heights tuned ≥ 1.45× for full Vietnamese diacritics (`ấ`, `ệ`, `ở`, `ữ`, `đ`).
  - Accessible `BrightAlabaster` (`#C4BEB2`) on `WarmObsidian` (`#1C1B19`) in Dark mode and `RichSepiaInk` (`#524E46`) on `FlorentineVellum` (`#F2ECE1`) in Light mode for secondary text.

---

## 03. Editorial Corner Radius & Elevation
- **`CardRadius = 6.dp`**: `TarotCardFrame` outer frame.
- **`ControlRadius = 4.dp`**: Buttons (`CartaviaPrimaryButton`, `CartaviaSecondaryButton`), inputs, and editorial inset panels (`EditorialInsetPanel`).
- **`SheetRadius = 8.dp`**: Bottom sheets and modal dialogs.
- **Elevation (`0.dp`)**: Zero drop shadows or neon glows across all cards and controls.

---

## 04. Core Component Specifications
- **`TarotCardFrame`:** Single `1.dp` neutral border (`DividerDark` / `DividerLight`), switching to `1.5.dp` `AntiqueGold` **only** when `isSelected = true` or `isHighlighted = true`. Neutral `TextSecondary` Roman numeral and `1.dp` hairline divider; adaptive `Cormorant Garamond` `titleEn` (`15.sp` down to `10.5.sp`, auto-shrinking if needed so titles never truncate).
- **`CartaviaPrimaryButton`:** Solid `WarmBordeaux` (`#7A3341` Dark) / `DeepBordeauxInk` (`#6B2735` Light), warm ivory text (`#F4EFE6` / `#FAF6EE`), `4.dp` radius, **NO gold border**, `fillMaxWidth()` when `maxWidth < 600.dp`, and `widthIn(min = 220.dp, max = 320.dp)` on wider viewports.
- **`CartaviaSecondaryButton`:** Transparent fill, `1.dp` `BorderSubtle` outline, `4.dp` radius, matching responsive width constraint.
- **`EditorialInsetPanel`:** Archival `AgedPergamena` (`#E6DEC8`) container with `EngravingInk` (`#1E1D1B` / `#1E1D1A`) ink typography for `suggested_action` & `reflection_prompt`.

---

## 05. Responsive Breakpoints (`CardRevealScreen`)
- **Narrow / Split-Screen (`maxWidth < 680.dp` or Tablet Portrait):**
  - 5-Card (`Five-Card Cross`) uses an adaptive **2-row editorial grid (2 cards top + 3 cards bottom)** so every card has generous width and zero title truncation.
- **Tablet Portrait (`600.dp <= maxWidth < 900.dp`):**
  - 1-Card: `280.dp` hero card; 3-Card: single row (`20.dp` gap); CTAs constrained to `widthIn(min = 220.dp, max = 320.dp)`.
- **Tablet Landscape (`maxWidth >= 900.dp && maxWidth > maxHeight`):**
  - 1-Card: Two-column editorial stage (Left 40% card + slot metadata; Right 60% header + divider + constrained CTAs).
  - 3-Card: Horizontal gallery row (`28.dp` gap, generous card scaling up to `58%` height).
  - 5-Card: Single wide 5-column row (`16.dp` gap).

---

## 06. Editorial Rhythm & Ornament Restraint (v1.1)
- **Chapter-Only Ornaments:** Use `RenaissanceDivider` (with diamond ornament) ONLY for major chapter transitions; use plain `1.dp` `HorizontalDivider(hairlineBorder)` between sibling items.
- **Tight Tonal Stages:** Size `SurfaceContainer` stage mats tightly around content (`wrapContentHeight`) rather than stretching empty vertical voids.
- **Edge-to-Edge Safe Insets:** Apply `statusBarsPadding()` and `navigationBarsPadding()` on full-bleed screens without `Scaffold`.
