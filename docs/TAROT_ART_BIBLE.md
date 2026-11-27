# CARTAVIA — Tarot Art Bible (78-Card Edition)

## 1. Visual & Technical Standards
- **Direction:** 15th-century Italian Renaissance engraving × Modern Editorial framing.
- **Unified Asset Naming Convention (1:1 with `tarot_cards_vi.json` `id`):**
  - **Major Arcana (22):** `major_00.webp` .. `major_21.webp`
  - **Minor Arcana (56):** `wands_01.webp`..`wands_14.webp`, `cups_01.webp`..`cups_14.webp`, `swords_01.webp`..`swords_14.webp`, `pentacles_01.webp`..`pentacles_14.webp` (`01` = Ace, `11` = Page, `12` = Knight, `13` = Queen, `14` = King).
- **Text-Free Artwork Canvas:** Generated/commissioned PNGs MUST contain **zero embedded text, Roman numerals, or borders**; all numerals, frames, and `Cormorant Garamond` titles are rendered programmatically by `TarotCardFrame.kt`.
- **Output Specifications (3:5 Aspect Ratio):**
  - Full Reading Asset: `app/src/main/assets/tarot/full/<card_id>.webp` (`720×1200px`, WebP quality `85`).
  - Library Thumbnail: `app/src/main/assets/tarot/thumbnails/<card_id>.webp` (`240×400px`, WebP quality `75`).
- **Character & Costume Consistency:**
  - 15th-century Florentine wool/linen tunics, architectural stone arches, muted archival palette (`Nero #252522` ink shading, `Ivory #F5F0E6` / `Pergamena #E9DFC9` parchment highlights, `Bordeaux #702F3B` drapery, `Olive #747B65` botanicals, `AntiqueGold #B18A4A` ≤ 5% celestial/emblem accents).

---

## 2. 11-Batch Production Schedule
| Batch | Cards | Count | Target |
| :--- | :--- | :---: | :--- |
| **Batch 0 (Prototype)** | `major_00`, `major_01`, `major_02`, `major_17` | 4 | G1 Visual Gate |
| **Batch 1** | `major_03` .. `major_09` | 7 | G1/G2 |
| **Batch 2** | `major_10` .. `major_16` | 7 | G1/G2 |
| **Batch 3** | `major_18` .. `major_21` | 4 | G1/G2 |
| **Batch 4–5** | `wands_01`..`wands_07`, `wands_08`..`wands_14` | 14 | G2 |
| **Batch 6–7** | `cups_01`..`cups_07`, `cups_08`..`cups_14` | 14 | G2 |
| **Batch 8–9** | `swords_01`..`swords_07`, `swords_08`..`swords_14` | 14 | G2 |
| **Batch 10–11** | `pentacles_01`..`pentacles_07`, `pentacles_08`..`pentacles_14` | 14 | G2 |

---

## 3. Complete 78-Card Visual Inventory
- **Major Arcana (`major_00`..`major_21`):**
  `00` The Fool · `01` The Magician · `02` The High Priestess · `03` The Empress · `04` The Emperor · `05` The Hierophant · `06` The Lovers · `07` The Chariot · `08` Strength · `09` The Hermit · `10` Wheel of Fortune · `11` Justice · `12` The Hanged Man · `13` Death · `14` Temperance · `15` The Devil · `16` The Tower · `17` The Star · `18` The Moon · `19` The Sun · `20` Judgement · `21` The World.
- **Minor Arcana (`01`–`10` Pips, `11` Page, `12` Knight, `13` Queen, `14` King):**
  - `wands_01`..`wands_14` (Fire — carved olive-wood staffs, laurel leaves, warm ochre/bordeaux)
  - `cups_01`..`cups_14` (Water — Renaissance chalices, calm stone basins, olive-sage ripples)
  - `swords_01`..`swords_14` (Air — Florentine rapiers, geometric wind lines, muted stone clouds)
  - `pentacles_01`..`pentacles_14` (Earth — engraved gold coins, botanical wreaths, limestone terraces)

---

## 4. Ready-to-Use Prototype Generation Prompts (Text-Free, 3:5 Vertical)

### `major_00` — The Fool (*Kẻ Khờ*)
> 15th-century Italian Renaissance woodcut and fine ink engraving on warm archival ivory parchment (#F5F0E6), modern editorial composition, 3:5 vertical aspect ratio. A young Florentine traveler in a simple linen tunic and muted bordeaux cloak (#702F3B) stands poised at the edge of a sunlit limestone cliff, looking upward toward a distant horizon rather than down. In one hand they hold a single white botanical rose; a small faithful hound sits calmly at their heels. Fine crosshatching in charcoal ink (#252522), subtle olive foliage (#747B65), minimal antique gold leaf (#B18A4A, under 5% of frame) on a small morning sun. Clean, uncluttered negative space, no text, no letters, no numerals, no border frame.

### `major_01` — The Magician (*Nhà Ảo Thuật*)
> 15th-century Italian Renaissance woodcut and fine ink engraving on warm archival ivory parchment (#F5F0E6), modern editorial composition, 3:5 vertical aspect ratio. A composed Florentine scholar-artisan in a tailored bordeaux (#702F3B) and charcoal (#252522) robe stands behind a carved stone workbench, one hand raised skyward and the other pointing toward the earth. On the table rest four subtle elemental emblems: an olive-wood staff, a pewter chalice, a slender steel blade, and an engraved coin. Above their head floats a delicate hairline antique gold (#B18A4A) lemniscate. Fine ink crosshatching, botanical olive accents (#747B65), generous editorial negative space, no text, no letters, no numerals, no border frame.

### `major_02` — The High Priestess (*Nữ Tu Tối Cao*)
> 15th-century Italian Renaissance woodcut and fine ink engraving on deep warm stone-ivory parchment (#E9DFC9), modern editorial composition, 3:5 vertical aspect ratio. A serene female scholar in flowing deep charcoal (#252522) and muted olive (#747B65) drapery sits calmly between two fluted classical marble columns, one dark obsidian and one pale ivory. Behind her hangs a quiet woven tapestry of pomegranates; in her lap she holds a closed rolled parchment scroll. A slender antique gold (#B18A4A, under 5%) crescent moon rests at her feet. Fine architectural linework, tranquil atmosphere, no text, no letters, no numerals, no border frame.

### `major_17` — The Star (*Ngôi Sao*)
> 15th-century Italian Renaissance woodcut and fine ink engraving on warm archival parchment (#F5F0E6) transitioning into soft twilight charcoal sky (#252522), modern editorial composition, 3:5 vertical aspect ratio. A peaceful figure in simple draped ivory linen kneels beside a still stone basin, gently pouring clear water from two terracotta amphorae into the pool and onto fertile olive-green earth (#747B65). Above in the quiet night sky shines one dominant geometric 8-point antique gold star (#B18A4A, under 5%) surrounded by seven small star points. Contemplative, restorative mood, fine crosshatching, no text, no letters, no numerals, no border frame.
