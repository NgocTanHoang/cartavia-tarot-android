---
name: cartavia-brand-governance
description: Enforces CARTAVIA's Italian Renaissance × Modern Editorial aesthetic, strict color tokens (Nero/Ivory/Pergamena/Bordeaux/AntiqueGold/Olive), Cormorant Garamond & Be Vietnam Pro typography, English-first product labels, and Vietnamese-first non-superstitious copy.
---

# CARTAVIA Brand Governance (STRICT)

**Design System Single Source of Truth:** `docs/CARTAVIA_DESIGN_SYSTEM.md` (Version 1.0).

## 1. Aesthetic Direction
- **Identity:** `CARTAVIA` — *A Journey Through the Cards*
- **Style:** Italian Renaissance × Modern Editorial. Archival editorial surfaces, crisp serif titles, restrained `1.dp` hairline rules, `0.dp` elevation, calm negative space.
- **Default Theme:** Dark mode (`Nero` `#252522` base) is default; Light mode (`Ivory` `#F5F0E6` / `Pergamena` `#E9DFC9` base) MUST be supported cleanly.

## 2. Color Tokens (STRICT — Single Source of Truth)
| Token | Hex | Role |
| :--- | :--- | :--- |
| `Nero` | `#252522` | Primary dark background / text on light |
| `NeroSoft` | `#302F2A` | Dark `SurfaceContainer` |
| `NeroElevated` | `#3A3832` | Elevated dark surface (`SurfaceElevated`) |
| `Pergamena` | `#E9DFC9` | Parchment light surface & `SurfaceEditorialInset` |
| `Ivory` | `#F5F0E6` | Primary light text / clean light background |
| `Bordeaux` | `#702F3B` | Primary CTA fill (`CartaviaPrimaryButton`, NO gold border) |
| `BordeauxDeep` | `#4B202A` | Deep brand accent / pressed or container state |
| `AntiqueGold` | `#B18A4A` | Active/selected borders & primary ornaments (**MAX 5% visual ratio**) |
| `GoldLight` | `#D0B77D` | Subtle dark-mode gold highlights (**MAX 5% visual ratio**) |
| `Olive` | `#747B65` | Secondary botanical / historical accent |
| `StoneLight` | `#ABA79D` | Dark-mode accessible secondary text (WCAG AA) |
| `MutedStoneAccessible` | `#6E6A61` | Light-mode accessible secondary text (WCAG AA) |
| `MutedStone` | `#8C887E` | Legacy muted stone token |
| `DividerLight` | `#D6CCB9` | Default `1.dp` hairline border/divider on light surfaces |
| `DividerDark` | `#45433D` | Default `1.dp` hairline border/divider on dark surfaces |

## 3. Forbidden UI & Copy Patterns (MUST NEVER)
- **NO** purple neon, electric cyan, or glowing dark-mode gradients.
- **NO** heavy glassmorphism or real-time backdrop blur (must run smoothly on 4GB RAM Android devices).
- **NO** crystal balls, generic zodiac cliparts, or mystical clichés.
- **NO** superstitious fortune-telling copy (e.g., *"vũ trụ đã an bài"*, *"chắc chắn xảy ra"*). All insights MUST be reflective and invitational.

## 4. Typography & Vietnamese Integrity
- **Display / Titles / Card Names:** `Cormorant Garamond`
- **Vietnamese Body / UI Controls / Interpretations:** `Be Vietnam Pro`
- **Verification:** MUST verify full Vietnamese diacritics rendering (`ấ`, `ệ`, `ở`, `ữ`, `đ`) without vertical clipping (`lineHeight >= fontSize * 1.45`).

## 5. Two-Tier Bilingual Boundary (STRICT)
- **Tier 1 — English-Only Layer (Tarot Taxonomy & Core Brand Pillars, `Cormorant Garamond`):**
  - All 78 card titles (`name_en`), arcana/suit names (`Major Arcana`, `Minor Arcana`, `Wands`, `Cups`, `Swords`, `Pentacles`), orientation tags (`Upright`, `Reversed`), spread titles (`One Card`, `Past – Present – Future`, `Situation – Challenge – Advice`), and primary feature headers (`Daily Draw`, `The Collection`, `Card Anatomy`, `The Reading`, `The Journal`, `My Readings`, `Deep Reading`, `Reading Credits`, `Choose Your Spread`) MUST be rendered **strictly in English** without Vietnamese subtitles.
  - `name_vi` in `tarot_cards_vi.json` is retained exclusively as **hidden search metadata** in `The Collection` (NEVER render `name_vi` on UI cards or headers).
- **Tier 2 — Vietnamese-Only Layer (User Data Collection, Reflection & Guidance, `Be Vietnam Pro`):**
  - All user-facing data collection prompts, question input placeholders, reflection topic chips/tabs (`Tổng quan`, `Tình cảm`, `Sự nghiệp`), breathing ritual guidance, card interpretations, `suggested_action`, `reflection_prompt`, settings labels, and legal/crisis screens MUST be **100% in natural, refined Vietnamese**.
