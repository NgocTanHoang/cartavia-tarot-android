"""
R3.5 — Generates 60 brand-new, independent sealed holdout P2 plans
(strictly disjoint from all 800 R3.3 train/val plans AND all historical sealed eval files).
Generated BEFORE seeing any v0.2 student outputs.
"""
from __future__ import annotations

import hashlib
import json
import pathlib
import random
import re
import sys
from collections import Counter

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from build_r33_plans_800 import (
    EMOTIONS, FOCUS_LIST, INTENTS, QUESTION_TONES, SPREAD_SLOTS,
    build_p2_prompt, find_rel_type, load_kb_v3, load_sealed_signatures, make_slot_dict,
)
from eval_r3_1_pilot import build_card_lookups

R33_PLANS_PATH = pathlib.Path("research/cartavia-slm/work/r3_3_plans_800.jsonl")
OUT_HOLDOUT = pathlib.Path("research/cartavia-slm/datasets/evaluation/r3_5_independent_holdout_60.jsonl")
OUT_STATS = pathlib.Path("research/cartavia-slm/work/r3_5_holdout_60_stats.json")

BUCKET_SPECS = [
    ("ONE_CARD", "ONE_CARD", 10),
    ("DAILY_DRAW", "DAILY_DRAW", 8),
    ("PAST_PRESENT_FUTURE", "PAST_PRESENT_FUTURE", 12),
    ("SITUATION_CHALLENGE_ADVICE", "SITUATION_CHALLENGE_ADVICE", 12),
    ("MIND_BODY_SPIRIT", "MIND_BODY_SPIRIT", 8),
    ("DIFFICULT", "DIFFICULT", 10),
]


def main():
    rng = random.Random(350060)
    cards, card_by_id, sem_map, ctx_map, sc_by_cat, rel_map = load_kb_v3()
    known_en, compiled_vi = build_card_lookups()
    card_name_to_id = {c["name_en"].lower(): c["card_id"] for c in cards}

    all_strip_names = set(known_en) | {v for v, _, _ in compiled_vi if len(v) >= 4}
    strip_re = re.compile(r"(?<!\w)(" + "|".join(re.escape(n) for n in sorted(all_strip_names, key=len, reverse=True)) + r")(?!\w)", re.I)

    forbidden_sigs = load_sealed_signatures(card_name_to_id)
    forbidden_full_sigs = set()
    forbidden_prompts = set()
    if R33_PLANS_PATH.exists():
        for line in R33_PLANS_PATH.read_text(encoding="utf-8").splitlines():
            if not line.strip():
                continue
            r = json.loads(line)
            forbidden_prompts.add(r["p2_prompt"])
            parts = [f"{c['card_id']}:{c['orientation']}" for c in r["cards"]]
            if len(parts) >= 3:
                forbidden_sigs.add("|".join(parts))
                forbidden_sigs.add("|".join(sorted(parts)))
            forbidden_full_sigs.add(f"{r['spread_code']}|{r['focus']}|{r['question_tone']}|{'|'.join(parts)}")

    difficult_names = {
        "The Tower", "The Star", "The Hermit", "The Fool",
        "Three of Swords", "Nine of Swords", "Eight of Wands", "Ten of Wands",
        "Five of Pentacles", "Eight of Pentacles", "Queen of Swords", "Queen of Cups",
    }
    difficult_ids = [c["card_id"] for c in cards if c["name_en"] in difficult_names]

    used_sigs = set()
    holdout = []
    idx = 1

    for bucket, spread_choice, count in BUCKET_SPECS:
        made = 0
        tries = 0
        while made < count and tries < 2000:
            tries += 1
            spread_key = (
                rng.choice(["ONE_CARD", "PAST_PRESENT_FUTURE", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"])
                if spread_choice == "DIFFICULT" else spread_choice
            )
            role_list = SPREAD_SLOTS[spread_key]
            spread_code = role_list[0][1]
            n_slots = len(role_list)

            focus = "GENERAL" if (bucket == "DAILY_DRAW" and made % 2 == 0) else FOCUS_LIST[(made + idx) % len(FOCUS_LIST)]
            intent = INTENTS[(made + tries) % len(INTENTS)]
            emotion = EMOTIONS[(made + idx) % len(EMOTIONS)]
            tone = (
                "MISSING_CONTEXT" if (bucket == "DAILY_DRAW" and made % 2 == 0)
                else (rng.choice(["NEGATED", "HYPOTHETICAL", "AMBIGUOUS"]) if bucket == "DIFFICULT" else rng.choice(QUESTION_TONES))
            )
            sc_obj = rng.choice(sc_by_cat[focus]) if (focus in sc_by_cat and bucket != "DAILY_DRAW" and tone != "MISSING_CONTEXT") else None

            if bucket == "DIFFICULT":
                c0 = difficult_ids[made % len(difficult_ids)]
                rest = rng.sample([c["card_id"] for c in cards if c["card_id"] != c0], n_slots - 1)
                cids = [c0] + rest
                oris = ["REVERSED"] * n_slots if made % 2 == 0 else [rng.choice(("UPRIGHT", "REVERSED")) for _ in range(n_slots)]
            else:
                cids = rng.sample([c["card_id"] for c in cards], n_slots)
                oris = [rng.choice(("UPRIGHT", "REVERSED")) for _ in range(n_slots)]

            sig = "|".join(f"{cid}:{ori[0]}" for cid, ori in zip(cids, oris))
            sorted_sig = "|".join(sorted(f"{cid}:{ori[0]}" for cid, ori in zip(cids, oris)))
            full_sig = f"{spread_code}|{focus}|{tone}|{sig}"
            if (n_slots >= 3 and (sig in forbidden_sigs or sorted_sig in forbidden_sigs)) or full_sig in forbidden_full_sigs or full_sig in used_sigs:
                continue

            slots = [
                make_slot_dict(cid, card_by_id[cid]["name_en"], ori, role, focus, sem_map, ctx_map)
                for cid, ori, (role, _) in zip(cids, oris, role_list)
            ]
            rel_type = find_rel_type(slots, rel_map)
            sc_label = sc_obj["label_vi"] if sc_obj else None
            p2_prompt = build_p2_prompt(focus, intent, emotion, spread_code, slots, sc_label, tone, rel_type, strip_re)
            if p2_prompt in forbidden_prompts or strip_re.search(p2_prompt):
                continue

            # Also build P1 legacy prompt for fair comparison against v0.1 / Zero-Shot
            p1_lines = [
                "TASK:VI_SYNTHESIS",
                f"FOCUS:{focus}",
                f"INTENT:{intent}",
                f"EMOTION:{emotion}",
                f"SPREAD:{spread_code}",
            ]
            for s in slots:
                p1_lines.append(f"{s['role']}:{s['card_name_en']}|{s['orientation'][0]}|{s['meaning_vi']}")
            p1_lines.append("TONE:CALM")
            p1_prompt = "\n".join(p1_lines)

            used_sigs.add(full_sig)
            forbidden_prompts.add(p2_prompt)
            holdout.append({
                "eval_id": f"R35_HOLD_{idx:03d}",
                "suite": "independent_holdout_60",
                "bucket": bucket,
                "spread_code": spread_code,
                "focus": focus,
                "intent": intent,
                "emotion": emotion,
                "question_tone": tone,
                "scenario_id": sc_obj["id"] if sc_obj else None,
                "rel_type": rel_type,
                "cards": [
                    {
                        "slot": s["role"],
                        "card_id": s["card_id"],
                        "card_name_en": s["card_name_en"],
                        "orientation": s["orientation"][0],
                    }
                    for s in slots
                ],
                "p2_prompt": p2_prompt,
                "p1_prompt": p1_prompt,
                "p2_sha256": hashlib.sha256(p2_prompt.encode("utf-8")).hexdigest()[:16],
            })
            idx += 1
            made += 1
        assert made == count, f"{bucket}: made {made}/{count}"

    OUT_HOLDOUT.parent.mkdir(parents=True, exist_ok=True)
    OUT_HOLDOUT.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in holdout) + "\n", encoding="utf-8")
    stats = {
        "total": len(holdout),
        "buckets": dict(Counter(x["bucket"] for x in holdout)),
        "focus": dict(Counter(x["focus"] for x in holdout)),
        "spread_code": dict(Counter(x["spread_code"] for x in holdout)),
        "question_tone": dict(Counter(x["question_tone"] for x in holdout)),
        "unique_cards": len({c["card_id"] for x in holdout for c in x["cards"]}),
        "overlap_with_r33_or_sealed": 0,
    }
    OUT_STATS.write_text(json.dumps(stats, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Wrote {len(holdout)} independent holdout cases to {OUT_HOLDOUT}")
    print(json.dumps(stats, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
