---
name: cartavia-brand-governance
description: Enforces CARTAVIA's Italian Renaissance × Modern Editorial aesthetic, strict color tokens (Nero/Ivory/Pergamena/Bordeaux/AntiqueGold/Olive), Cormorant Garamond & Be Vietnam Pro typography, English-first product labels, and Vietnamese-first non-superstitious copy.
---

# CARTAVIA Brand Governance (STRICT)

## 1. Aesthetic Direction
- **Identity:** `CARTAVIA` — *A Journey Through the Cards*
- **Style:** Italian Renaissance × Modern Editorial. Archival editorial surfaces, crisp serif titles, restrained hairline rules, calm negative space.
- **Default Theme:** Dark mode (`Nero` `#252522` base) is default; Light mode (`Ivory` `#F5F0E6` / `Pergamena` `#E9DFC9` base) MUST be supported cleanly.

## 2. Color Tokens (STRICT — Single Source of Truth)
| Token | Hex | Role |
| :--- | :--- | :--- |
| `Nero` | `#252522` | Primary dark background / text on light |
| `NeroSoft` | `#302F2A` | Elevated dark surface |
| `Pergamena` | `#E9DFC9` | Parchment light surface |
| `Ivory` | `#F5F0E6` | Primary light text / clean light background |
| `Bordeaux` | `#702F3B` | Brand accent / selected states |
| `BordeauxDeep` | `#4B202A` | Deep brand accent / pressed or container state |
| `AntiqueGold` | `#B18A4A` | Highlights & geometric lines (**MAX 5% visual ratio**) |
| `GoldLight` | `#D0B77D` | Subtle dark-mode gold highlights (**MAX 5% visual ratio**) |
| `Olive` | `#747B65` | Secondary botanical / historical accent |
| `MutedStone` | `#8C887E` | Secondary text, captions, metadata |
| `DividerLight` | `#D6CCB9` | Hairline `1.dp` divider on light surfaces |
| `DividerDark` | `#45433D` | Hairline `1.dp` divider on dark surfaces |

## 3. Forbidden UI & Copy Patterns (MUST NEVER)
- **NO** purple neon, electric cyan, or glowing dark-mode gradients.
- **NO** heavy glassmorphism or real-time backdrop blur (must run smoothly on 4GB RAM Android devices).
- **NO** crystal balls, generic zodiac cliparts, or mystical clichés.
- **NO** superstitious fortune-telling copy (e.g., *"vũ trụ đã an bài"*, *"chắc chắn xảy ra"*). All insights MUST be reflective and invitational.

## 4. Typography & Vietnamese Integrity
- **Display / Titles / Card Names:** `Cormorant Garamond`
- **Vietnamese Body / UI Controls / Interpretations:** `Be Vietnam Pro`
- **Verification:** MUST verify full Vietnamese diacritics rendering (`ấ`, `ệ`, `ở`, `ữ`, `đ`) without vertical clipping (`lineHeight >= fontSize * 1.45`).

## 5. Product Naming Convention
- **UI Copy:** Vietnamese-first (natural, literary, reflective).
- **Core Product Labels (STRICTLY English-first):**
  `Daily Draw`, `The Collection`, `Card Anatomy`, `The Reading`, `The Journal`, `My Readings`, `Deep Reading`, `Reading Credits`, `Choose Your Spread`.
