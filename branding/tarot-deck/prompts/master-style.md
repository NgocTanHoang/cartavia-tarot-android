# CARTAVIA — Master Artwork Style Guide (Minor Arcana & Major Arcana)

## 1. Visual Identity
- **Style:** 15th-century Italian Renaissance woodcut & fine ink crosshatching × Modern Editorial composition.
- **Aspect Ratio & Resolution:** `3:5` vertical (`720×1200` full, `240×400` thumbnail).
- **Canvas Rule:** Strictly **text-free** (no letters, no Roman/Arabic numerals, no card titles, no decorative borders or watermarks). `TarotCardFrame.kt` renders frames, numerals, and `Cormorant Garamond` titles in code.

## 2. Archival Color Palette
| Token | Hex | Role & Ratio |
| :--- | :--- | :--- |
| `Ivory` | `#F5F0E6` | Warm archival parchment base / highlights (~45–55%) |
| `Pergamena` | `#E9DFC9` | Aged parchment midtone / architectural stone (~20–25%) |
| `Nero` | `#252522` | Fine charcoal ink linework & crosshatching (~15–20%) |
| `Bordeaux` | `#702F3B` | Florentine wool/linen cloaks & drapery accents (~5–8%) |
| `Olive` | `#747B65` | Botanical foliage, laurel, hills, calm water (~5–8%) |
| `AntiqueGold` | `#B18A4A` | Restrained celestial/emblem leaf accents (**<= 5%** of frame) |

## 3. Suit Visual Grammar (Minor Arcana)
- **Wands (Fire):** Hand-carved olive-wood staffs with sprouting leaves, warm morning/hearth light, limestone courtyards & terracotta hillsides.
- **Cups (Water):** Hammered pewter/silver Renaissance chalices, carved stone basins, quiet canals & cypress gardens.
- **Swords (Air):** Slender Florentine steel rapiers, crisp geometric wind lines, high stone loggias & windswept marble terraces.
- **Pentacles (Earth):** Engraved antique-gold coins with geometric star/floral motifs, botanical wreaths, workshops, orchards & limestone arches.

## 4. Safe Area & Readability
- **Safe Area:** Keep all primary faces, hands, and key symbolic objects within the inner `82%` width × `84%` height (minimum `9%` horizontal / `8%` vertical margin) so `TarotCardFrame`'s top arch never clips key symbolism.
- **Upright / Reversed:** Maintain balanced vertical silhouettes so 180° rotation in `CardRevealScreen` and `TarotCardFrame` remains visually legible.

## 5. Standard Negative Prompt
`text, letters, typography, watermark, signature, Roman numerals, border frame, neon, purple glow, glassmorphism, glossy 3D CGI, modern clothing, crystal ball, anime, photorealistic photography, oversaturated colors`
