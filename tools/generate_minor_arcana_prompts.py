#!/usr/bin/env python3
"""
Generates 56 unique Italian Renaissance x Modern Editorial illustration prompts
for all Minor Arcana cards (Wands, Cups, Swords, Pentacles) grounded in
app/src/main/assets/tarot/tarot_cards_vi.json, plus branding/tarot-deck/artwork-manifest.json.
"""

from __future__ import annotations

import csv
import json
from pathlib import Path

ROOT = Path(".")
CARDS_JSON = ROOT / "app/src/main/assets/tarot/tarot_cards_vi.json"
PROVENANCE_CSV = ROOT / "branding/tarot-deck/asset-provenance.csv"
PROMPTS_DIR = ROOT / "branding/tarot-deck/prompts"
MANIFEST_PATH = ROOT / "branding/tarot-deck/artwork-manifest.json"

SUIT_SPEC = {
    "WANDS": {
        "dir": "wands",
        "object": "carved olive-wood staff with sprouting laurel leaves",
        "objects": "carved olive-wood staffs with sprouting laurel leaves",
        "setting": "sun-warmed Tuscan limestone courtyard, distant cypress hills, terracotta parapet",
        "lighting": "warm morning amber sunlight casting crisp diagonal ink shadows",
        "clothing": "15th-century Florentine wool tunic in ivory and muted bordeaux (#702F3B) with leather belt",
        "colors": "Ivory #F5F0E6 (48%), Pergamena #E9DFC9 (22%), Nero #252522 (17%), Bordeaux #702F3B (6%), Olive #747B65 (4%), AntiqueGold #B18A4A (<=3%)",
    },
    "CUPS": {
        "dir": "cups",
        "object": "hammered pewter-and-ivory Renaissance chalice",
        "objects": "hammered pewter-and-ivory Renaissance chalices",
        "setting": "tranquil Florentine stone cloister beside a still reflecting basin and olive reeds",
        "lighting": "soft diffused courtyard twilight with gentle water reflections",
        "clothing": "flowing 15th-century Florentine linen robe in pale ivory (#F5F0E6) and muted olive-sage (#747B65)",
        "colors": "Ivory #F5F0E6 (50%), Pergamena #E9DFC9 (22%), Nero #252522 (16%), Olive #747B65 (6%), Bordeaux #702F3B (3%), AntiqueGold #B18A4A (<=3%)",
    },
    "SWORDS": {
        "dir": "swords",
        "object": "slender Florentine steel rapier with simple crossguard",
        "objects": "slender Florentine steel rapiers with simple crossguards",
        "setting": "elevated marble loggia overlooking crisp geometric wind currents and distant stone arches",
        "lighting": "cool high-altitude daylight with sharp architectural crosshatching",
        "clothing": "tailored 15th-century Florentine scholar cloak in charcoal ink (#252522) over ivory linen",
        "colors": "Ivory #F5F0E6 (46%), Pergamena #E9DFC9 (24%), Nero #252522 (20%), Olive #747B65 (4%), Bordeaux #702F3B (3%), AntiqueGold #B18A4A (<=3%)",
    },
    "PENTACLES": {
        "dir": "pentacles",
        "object": "engraved antique-gold geometric coin",
        "objects": "engraved antique-gold geometric coins",
        "setting": "Florentine artisan workshop terrace with carved stone bench, olive orchard, and terraced garden",
        "lighting": "steady late-afternoon golden-hour light illuminating fine stone textures",
        "clothing": "15th-century Florentine guild artisan apron and tunic in warm parchment, olive (#747B65), and bordeaux (#702F3B)",
        "colors": "Ivory #F5F0E6 (45%), Pergamena #E9DFC9 (24%), Nero #252522 (17%), Olive #747B65 (6%), Bordeaux #702F3B (4%), AntiqueGold #B18A4A (<=4%)",
    },
}

RANK_STORY = {
    1: ("Batch 1", "A single luminous emblem offered from calm sky/stone space", "Centered iconic vertical focus with generous negative space", "Single hand or stone pedestal presenting the emblem"),
    2: ("Batch 4", "Quiet contemplation between two balanced options at a threshold", "Symmetrical dual-column balance", "Standing figure weighing two distinct emblems"),
    3: ("Batch 4", "Early collaborative craftsmanship and looking toward a wider horizon", "Rule-of-thirds foreground figure with distant landscape", "Figure or trio examining initial progress"),
    4: ("Batch 4", "Restful consolidation and sheltered pause inside a stone structure", "Stable architectural framing", "Seated or resting figure beneath four ordered emblems"),
    5: ("Batch 4", "Constructive friction or scarcity calling for calm reassessment", "Asymmetrical tension across a stone threshold", "Figures navigating uneven arrangement of five emblems"),
    6: ("Batch 4", "Reciprocity, quiet recognition, and steady forward passage", "Balanced diagonal flow", "Central exchange or measured movement with six emblems"),
    7: ("Batch 4", "Resolute stance, discernment, and patient evaluation of choices", "Elevated vantage point with clear separation", "Figure standing firm amidst seven emblems"),
    8: ("Batch 4", "Focused momentum, disciplined craft, or deliberate departure", "Rhythmic linear progression", "Swift ordered motion or dedicated handwork with eight emblems"),
    9: ("Batch 4", "Earned resilience, self-reliance, and quiet watchfulness before completion", "Contained protective semi-circle", "Solitary composed figure surrounded by nine emblems"),
    10: ("Batch 4", "Culmination of a cycle, shared legacy, and transition of responsibility", "Full-arch generational or architectural panorama", "Completed arrangement of ten emblems in a courtyard"),
    11: ("Batch 3", "Curious Florentine apprentice observing the element with fresh attention", "Upright youthful three-quarter portrait", "Young apprentice holding one emblem attentively"),
    12: ("Batch 3", "Focused Florentine envoy in purposeful motion across stone terrain", "Dynamic lateral profile in motion", "Cloaked rider/envoy advancing with one emblem"),
    13: ("Batch 2", "Composed Florentine matriarch seated on a carved limestone throne", "Centered regal seated portrait", "Seated Queen holding one emblem with calm authority"),
    14: ("Batch 3", "Seasoned Florentine master seated in architectural equilibrium", "Monumental centered enthroned composition", "Seated King holding one emblem with steady mastery"),
}

PLACEMENT_BY_RANK = {
    1: "1 primary emblem centered in the upper-middle safe area, framed by subtle radiating ink lines.",
    2: "2 emblems balanced symmetrically left and right at chest/eye level.",
    3: "3 emblems arranged in a gentle ascending triad—two in the foreground, one overlooking the horizon.",
    4: "4 emblems forming a stable rectangular sanctuary or resting neatly beside the seated figure.",
    5: "5 emblems split asymmetrically (3 foreground, 2 background) to convey tension without clutter.",
    6: "6 emblems aligned in two harmonious rows or a measured exchange across the center.",
    7: "7 emblems arranged as 1 held/foreground focal emblem and 6 arrayed along the stone terrace.",
    8: "8 emblems arranged in a clean rhythmic diagonal or workshop row with clear negative space.",
    9: "9 emblems forming a calm protective arc behind or beside the solitary figure.",
    10: "10 emblems integrated into the stone archways and courtyard foreground in a balanced 4-4-2 or 6-4 grouping.",
    11: "1 emblem held delicately at eye level by the apprentice, framed against open parchment sky.",
    12: "1 emblem angled forward in the envoy's hand, leading the eye across the frame.",
    13: "1 emblem resting serenely in the Queen's hand/lap while subtle botanical/stone motifs flank the throne.",
    14: "1 emblem held upright in the King's dominant hand, anchored by classical columns.",
}


def build_prompt_md(card: dict) -> str:
    cid = card["id"]
    name_en = card["name_en"]
    suit = card["suit"]
    num = int(card["card_number"])
    spec = SUIT_SPEC[suit]
    batch, story, composition, subject = RANK_STORY[num]
    obj_count = 1 if num in (1, 11, 12, 13, 14) else num
    obj_label = spec["object"] if obj_count == 1 else spec["objects"]
    placement = PLACEMENT_BY_RANK[num]
    symbolism = card.get("symbolism", "").strip()
    upright_kw = ", ".join(card.get("keywords", {}).get("upright", []))
    reversed_kw = ", ".join(card.get("keywords", {}).get("reversed", []))

    return f"""# {cid} — {name_en} ({batch})

- **card_id:** `{cid}`
- **English card name:** {name_en}
- **Symbolic meaning:** {symbolism} (Upright keywords: {upright_kw} | Reversed keywords: {reversed_kw})
- **Visual storytelling:** {story}. Grounded in {name_en}'s narrative: {card['upright']['general']}
- **Composition:** {composition}, 3:5 vertical aspect ratio (`720x1200`), generous archival negative space at top arch.
- **Primary subject:** {subject} featuring {obj_count} {obj_label}.
- **Exact symbolic object count:** `{obj_count}` ({obj_label}).
- **Placement of symbolic objects:** {placement}
- **Historical clothing:** {spec['clothing']}.
- **Architecture and environment:** {spec['setting']}.
- **Lighting:** {spec['lighting']}.
- **Color distribution:** {spec['colors']}.
- **Negative prompt:** text, letters, typography, Roman numerals, Arabic numerals, card border, watermark, neon, purple glow, glassmorphism, glossy CGI, modern clothing, crystal ball, anime, photorealistic photo.
- **Safe area:** Keep primary subject, face/hands, and all {obj_count} symbolic object(s) strictly within the inner 82% width x 84% height (9% horizontal / 8% vertical margins) for `TarotCardFrame` arch clearance.
- **Upright and reversed readability:** Strong vertical ink silhouette and balanced foreground/background contrast ensure clear visual readability both Upright (0 deg) and Reversed (180 deg).
"""


def main() -> None:
    cards = json.loads(CARDS_JSON.read_text(encoding="utf-8"))["cards"]
    prov_rows = {}
    if PROVENANCE_CSV.exists():
        with PROVENANCE_CSV.open("r", encoding="utf-8", newline="") as f:
            for row in csv.DictReader(f):
                prov_rows[row["card_id"]] = row

    manifest_cards = []
    created = 0

    for card in cards:
        cid = card["id"]
        arcana = card["arcana"]
        suit = card["suit"]
        num = int(card["card_number"])

        if arcana == "MAJOR":
            prov = prov_rows.get(cid, {})
            manifest_cards.append({
                "card_id": cid,
                "name_en": card["name_en"],
                "arcana": arcana,
                "suit": suit,
                "batch": "Batch 0-3 (Major Arcana)",
                "status": prov.get("status", "APPROVED"),
                "prompt_path": "docs/TAROT_ART_BIBLE.md",
                "full_asset_path": f"app/src/main/assets/{card['image_path']}",
                "thumb_asset_path": f"app/src/main/assets/{card['thumbnail_path']}",
                "sha256": prov.get("sha256", ""),
            })
        else:
            suit_dir = SUIT_SPEC[suit]["dir"]
            prompt_rel = f"branding/tarot-deck/prompts/{suit_dir}/{cid}.md"
            prompt_path = ROOT / prompt_rel
            prompt_path.parent.mkdir(parents=True, exist_ok=True)
            prompt_path.write_text(build_prompt_md(card), encoding="utf-8")
            created += 1
            batch = RANK_STORY[num][0]
            manifest_cards.append({
                "card_id": cid,
                "name_en": card["name_en"],
                "arcana": arcana,
                "suit": suit,
                "batch": batch,
                "status": "PROMPT_READY",
                "prompt_path": prompt_rel,
                "full_asset_path": f"app/src/main/assets/{card['image_path']}",
                "thumb_asset_path": f"app/src/main/assets/{card['thumbnail_path']}",
                "sha256": "",
            })

    manifest = {
        "schema_version": "1.0.0",
        "deck_id": "cartavia_renaissance_editorial_v1",
        "total_cards": len(manifest_cards),
        "approved_count": sum(1 for c in manifest_cards if c["status"] == "APPROVED"),
        "prompt_ready_count": sum(1 for c in manifest_cards if c["status"] == "PROMPT_READY"),
        "cards": manifest_cards,
    }
    MANIFEST_PATH.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Generated {created} Minor Arcana prompt files and updated {MANIFEST_PATH} ({len(manifest_cards)} cards).")


if __name__ == "__main__":
    main()
