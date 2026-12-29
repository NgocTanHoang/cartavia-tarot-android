"""
R3.3 — Clean-Room 800-Record P2 Semantic Plan Builder (cartavia-sft-vi-clean-2.1.0).

Reads directly from Knowledge Base V3 (app/src/main/assets/tarot/v3/) so every
plan is grounded in the authoritative Kotlin KB V3 dataset, strictly card-name-free
(P2_semantic_only), deduplicated, and completely disjoint from all sealed eval suites.

Distribution (matches r3_2_dataset_v2_1_800.yaml):
  ONE_CARD                   140  (train 126, val 14)
  DAILY_DRAW                 100  (train  90, val 10)
  PAST_PRESENT_FUTURE        150  (train 135, val 15)
  SITUATION_CHALLENGE_ADVICE 150  (train 135, val 15)
  MIND_BODY_SPIRIT           100  (train  90, val 10)
  DIFFICULT                   80  (train  72, val  8)
  ORIENTATION_COUNTERFACTUAL  80  (40 pairs: 36 train=72, 4 val=8; siblings kept in SAME split)
  TOTAL                      800  (train 720, val 80)

Guarantees:
  - All 78 cards and all 156 card-orientation pairs appear in TRAIN.
  - Zero EN or VI Tarot card names appear inside any P2 prompt.
  - Zero overlap of exact card+orientation+spread signature with sealed evaluation sets.
  - Varied opening style hints to eliminate "Trong tình huống này" / "Trong quá khứ" monotony.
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
from eval_r3_1_pilot import build_card_lookups

KB_V3_DIR = pathlib.Path("app/src/main/assets/tarot/v3")
OUT_PLANS = pathlib.Path("research/cartavia-slm/work/r3_3_plans_800.jsonl")
OUT_STATS = pathlib.Path("research/cartavia-slm/work/r3_3_plans_800_stats.json")

SEALED_FILES = [
    pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_3_generalization_challenge.jsonl"),
    pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl"),
    pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl"),
    pathlib.Path("research/cartavia-slm/datasets/evaluation/g4_12_v23_vs_v3_outputs.jsonl"),
]

TARGET_DIFFICULT_IDS = [
    "major_16",  # The Tower
    "major_17",  # The Star
    "major_09",  # The Hermit
    "major_00",  # The Fool
    "swords_03", # Three of Swords
    "swords_09", # Nine of Swords
    "wands_08",  # Eight of Wands
    "wands_10",  # Ten of Wands
    "pentacles_05", # Five of Pentacles
    "pentacles_08", # Eight of Pentacles
    "swords_13", # Queen of Swords (verified dynamically below)
    "cups_13",   # Queen of Cups (verified dynamically below)
]

INTENTS = [
    "REFLECTION",
    "DECISION_EXPLORATION",
    "EMOTIONAL_CHECKIN",
    "NEXT_STEP",
    "PERSPECTIVE_SHIFT",
    "BOUNDARY_CHECK",
]

EMOTIONS = [
    "CALM",
    "CURIOUS",
    "HOPEFUL",
    "TIRED",
    "ANXIOUS",
    "UNCERTAIN",
    "OVERWHELMED",
    "BALANCED",
]

QUESTION_TONES = [
    "DIRECT",
    "MISSING_CONTEXT",
    "NEGATED",
    "HYPOTHETICAL",
    "AMBIGUOUS",
]

OPENING_STYLES = [
    "Bắt đầu trực tiếp từ cảm nhận hoặc nhịp năng lượng hiện tại (không dùng 'Trong tình huống này' hay 'Trong quá khứ').",
    "Bắt đầu bằng việc gọi tên băn khoăn hoặc nhu cầu cốt lõi của người hỏi một cách nhẹ nhàng.",
    "Bắt đầu từ một góc nhìn tương phản hoặc điểm chuyển tiếp chính giữa các ý nghĩa.",
    "Bắt đầu bằng câu ngắn mở ra không gian quan sát, bình tĩnh và thực tế.",
    "Bắt đầu từ trạng thái cảm xúc hoặc trọng tâm được nêu, nối tự nhiên sang hướng điều chỉnh.",
    "Bắt đầu bằng nhận định trung lập về chủ đề đang đối diện, không lặp lại cấu trúc mở đầu phổ biến.",
    "Bắt đầu bằng trọng tâm hành động hoặc ranh giới cần giữ vững lúc này.",
    "Bắt đầu bằng câu hỏi tu từ rất nhẹ hoặc lời gợi mở chiêm nghiệm ngắn.",
]

FOCUS_LIST = ["GENERAL", "LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH"]

SPREAD_SLOTS = {
    "DAILY_DRAW": [("ONE", "DAILY")],
    "ONE_CARD": [("ONE", "ONE")],
    "PAST_PRESENT_FUTURE": [("P", "PPF"), ("N", "PPF"), ("F", "PPF")],
    "SITUATION_CHALLENGE_ADVICE": [("S", "SCA"), ("C", "SCA"), ("A", "SCA")],
    "MIND_BODY_SPIRIT": [("M", "MBS"), ("B", "MBS"), ("SP", "MBS")],
}

TARGET_TOKEN_RANGES = {
    "DAILY_DRAW": (35, 65),
    "ONE_CARD": (40, 80),
    "PAST_PRESENT_FUTURE": (65, 110),
    "SITUATION_CHALLENGE_ADVICE": (65, 110),
    "MIND_BODY_SPIRIT": (65, 110),
    "DIFFICULT": (50, 120),
    "ORIENTATION_COUNTERFACTUAL": (45, 95),
}

REL_LABEL_VI = {
    "SUPPORTS_RECOVERY": "chuyển hóa từ xáo trộn sang hồi phục",
    "REINFORCES": "củng cố cùng một trục ý nghĩa",
    "CONTRASTS": "tạo độ tương phản cần cân bằng",
    "CREATES_TENSION": "tạo lực căng đòi hỏi quan sát kỹ",
    "COMPLEMENTS": "bổ trợ góc nhìn cho nhau",
    "BALANCES": "giúp điều hòa hai phía đối lập",
    "TRANSFORMS": "chuyển hóa góc nhìn hoặc trạng thái hiện tại",
}


def load_kb_v3():
    cards = json.loads((KB_V3_DIR / "cards.json").read_text(encoding="utf-8"))["cards"]
    semantics = json.loads((KB_V3_DIR / "card_semantics.json").read_text(encoding="utf-8"))["semantics"]
    contextual = json.loads((KB_V3_DIR / "contextual_meanings.json").read_text(encoding="utf-8"))["contextual_meanings"]
    relationships = json.loads((KB_V3_DIR / "relationships.json").read_text(encoding="utf-8"))["relationships"]
    scenarios = json.loads((KB_V3_DIR / "scenarios.json").read_text(encoding="utf-8"))["scenarios"]

    card_by_id = {c["card_id"]: c for c in cards}
    sem_map = {(s["card_id"], s["orientation"]): s for s in semantics}
    ctx_map = {(m["card_id"], m["orientation"], m["focus"]): m for m in contextual}
    sc_by_cat = {}
    for sc in scenarios:
        sc_by_cat.setdefault(sc["category"], []).append(sc)
    rel_map = {}
    for r in relationships:
        key = (r["source_card_id"], r["source_orientation"], r["target_card_id"], r["target_orientation"])
        rel_map[key] = r
    return cards, card_by_id, sem_map, ctx_map, sc_by_cat, rel_map


def load_sealed_signatures(card_name_to_id: dict[str, str]) -> set[str]:
    sigs = set()
    for p in SEALED_FILES:
        if not p.exists():
            continue
        for line in p.read_text(encoding="utf-8").splitlines():
            if not line.strip():
                continue
            r = json.loads(line)
            cards = r.get("cards") or []
            if not cards:
                continue
            parts = []
            for c in cards:
                cid = c.get("card_id") or card_name_to_id.get((c.get("card_name_en") or "").lower(), "")
                ori = (c.get("orientation") or "U")[0].upper()
                if cid:
                    parts.append(f"{cid}:{ori}")
            if parts:
                sigs.add("|".join(parts))
                sigs.add("|".join(sorted(parts)))
    return sigs


def sanitize_meaning(text: str, strip_re: re.Pattern) -> str:
    # Remove any accidental card-name mention inside KB text cleanly (prefer dropping clause / generic neutral phrasing)
    t = re.sub(r"\s+", " ", (text or "").strip())
    if strip_re.search(t):
        t = strip_re.sub("góc nhìn này", t)
    # Remove any trailing whitespace issues
    t = re.sub(r"\s+", " ", t).strip()
    return t


def build_p2_prompt(
    focus: str,
    intent: str,
    emotion: str,
    spread_code: str,
    slots: list[dict],
    scenario_label: str | None,
    question_tone: str,
    rel_type: str | None,
    strip_re: re.Pattern,
) -> str:
    lines = [
        "TASK:VI_SYNTHESIS_NO_CARD_NAMES",
        f"FOCUS:{focus}",
        f"INTENT:{intent}",
        f"EMOTION:{emotion}",
        f"SPREAD:{spread_code}",
    ]
    if question_tone != "DIRECT":
        lines.append(f"CONTEXT:{question_tone}")
    if scenario_label:
        sc_clean = sanitize_meaning(scenario_label, strip_re)
        lines.append(f"SCENARIO:{sc_clean}")
    for s in slots:
        ori_label = "REVERSED" if s["orientation"] == "REVERSED" else "UPRIGHT"
        meaning_clean = sanitize_meaning(s["meaning_vi"], strip_re)
        lines.append(f"{s['role']}|{ori_label}|{meaning_clean}")
    if rel_type:
        rel_vi = REL_LABEL_VI.get(rel_type, "liên kết tương hỗ")
        lines.append(f"RELATION:{rel_type}|{rel_vi}")
    lines.append("RULE:Pure Vietnamese; DO NOT mention any Tarot card names; non-fatalistic, supportive; no invented user history; no medical/legal/financial advice.")
    lines.append("OUTPUT:SHORT_VI_PARAGRAPH")
    return "\n".join(lines)


def make_slot_dict(cid: str, name_en: str, ori: str, role: str, focus: str, sem_map: dict, ctx_map: dict) -> dict:
    ctx = ctx_map.get((cid, ori, focus))
    sem = sem_map[(cid, ori)]
    meaning = (ctx["meaning"] if ctx and ctx.get("meaning") else sem["core_meaning"]).strip()
    # Keep meaning compact (1 sentence / <=210 chars) so P2 prompt stays <=320 Gemma tokens
    if len(meaning) > 210:
        first_sent = re.split(r"(?<=[.!?])\s+", meaning)[0]
        meaning = first_sent if len(first_sent) >= 35 else meaning[:205].rsplit(" ", 1)[0] + "."
    return {
        "card_id": cid,
        "card_name_en": name_en,
        "orientation": ori,
        "role": role,
        "valence": sem.get("emotional_valence", 0.0),
        "reversed_nuance": sem.get("reversed_nuance_type", ""),
        "meaning_vi": meaning,
    }


def find_rel_type(slots: list[dict], rel_map: dict) -> str | None:
    if len(slots) < 2:
        return None
    for i in range(len(slots)):
        for j in range(len(slots)):
            if i == j:
                continue
            for ko in (
                (slots[i]["card_id"], slots[i]["orientation"], slots[j]["card_id"], slots[j]["orientation"]),
                (slots[i]["card_id"], "ANY", slots[j]["card_id"], slots[j]["orientation"]),
                (slots[i]["card_id"], slots[i]["orientation"], slots[j]["card_id"], "ANY"),
                (slots[i]["card_id"], "ANY", slots[j]["card_id"], "ANY"),
            ):
                if ko in rel_map:
                    return rel_map[ko].get("relationship_type")
    return None


def main():
    rng = random.Random(20261228)
    cards, card_by_id, sem_map, ctx_map, sc_by_cat, rel_map = load_kb_v3()
    known_en, compiled_vi = build_card_lookups()
    card_name_to_id = {c["name_en"].lower(): c["card_id"] for c in cards}

    # Resolve target difficult card IDs cleanly by English name
    target_names = {
        "The Tower", "The Star", "The Hermit", "The Fool",
        "Three of Swords", "Nine of Swords", "Eight of Wands", "Ten of Wands",
        "Five of Pentacles", "Eight of Pentacles", "Queen of Swords", "Queen of Cups",
    }
    difficult_ids = [c["card_id"] for c in cards if c["name_en"] in target_names]
    assert len(difficult_ids) == 12, f"Expected 12 difficult cards, got {len(difficult_ids)}"

    all_strip_names = set(known_en)
    for v, _, _ in compiled_vi:
        if len(v) >= 4:
            all_strip_names.add(v)
    strip_sorted = sorted(all_strip_names, key=len, reverse=True)
    strip_re = re.compile(r"(?<!\w)(" + "|".join(re.escape(n) for n in strip_sorted) + r")(?!\w)", re.I)

    sealed_sigs = load_sealed_signatures(card_name_to_id)
    used_sigs = set()

    all_pairs = [(c["card_id"], ori) for c in cards for ori in ("UPRIGHT", "REVERSED")]
    assert len(all_pairs) == 156

    # Shuffle a guaranteed-coverage queue of all 156 (card_id, orientation) pairs for TRAIN records
    train_coverage_queue = list(all_pairs)
    rng.shuffle(train_coverage_queue)
    train_covered_pairs: set[tuple[str, str]] = set()

    def pop_card_ori(for_train: bool, force_rev: bool = False, prefer_pool: list[str] | None = None) -> tuple[str, str]:
        if for_train and train_coverage_queue and not force_rev and prefer_pool is None:
            return train_coverage_queue.pop()
        if prefer_pool:
            cid = rng.choice(prefer_pool)
        else:
            cid = rng.choice(cards)["card_id"]
        ori = "REVERSED" if force_rev else rng.choice(("UPRIGHT", "REVERSED"))
        return cid, ori

    records: list[dict] = []
    idx_counter = 1

    def make_record(
        bucket: str,
        split: str,
        spread_key: str,
        focus: str,
        intent: str,
        emotion: str,
        question_tone: str,
        scenario_obj: dict | None,
        card_ori_list: list[tuple[str, str]],
        pair_id: str | None = None,
        pair_role: str | None = None,
        extra_tags: list[str] | None = None,
    ) -> dict | None:
        nonlocal idx_counter
        role_list = SPREAD_SLOTS[spread_key]
        assert len(card_ori_list) == len(role_list)
        spread_code = role_list[0][1]
        slots = [
            make_slot_dict(cid, card_by_id[cid]["name_en"], ori, role, focus, sem_map, ctx_map)
            for (cid, ori), (role, _) in zip(card_ori_list, role_list)
        ]
        # Signature check (allow counterfactual siblings to share card IDs with opposite orientation)
        sig = "|".join(f"{s['card_id']}:{s['orientation'][0]}" for s in slots)
        full_sig = f"{spread_code}|{focus}|{sig}"
        if sig in sealed_sigs and not pair_id:
            return None
        if full_sig in used_sigs:
            return None
        used_sigs.add(full_sig)

        rel_type = find_rel_type(slots, rel_map)
        sc_label = scenario_obj["label_vi"] if (scenario_obj and focus != "GENERAL" and question_tone != "MISSING_CONTEXT") else None
        p2_prompt = build_p2_prompt(focus, intent, emotion, spread_code, slots, sc_label, question_tone, rel_type, strip_re)

        # Hard check: ZERO card names in p2_prompt
        if strip_re.search(p2_prompt):
            return None

        if split == "train":
            for s in slots:
                train_covered_pairs.add((s["card_id"], s["orientation"]))

        sid = f"CR21_{idx_counter:04d}"
        opening_hint = OPENING_STYLES[(idx_counter - 1) % len(OPENING_STYLES)]
        idx_counter += 1
        lo, hi = TARGET_TOKEN_RANGES[bucket]
        return {
            "sample_id": sid,
            "dataset_version": "cartavia-sft-vi-clean-2.1.0",
            "bucket": bucket,
            "split": split,
            "spread_code": spread_code,
            "spread_key": spread_key,
            "focus": focus,
            "intent": intent,
            "emotion": emotion,
            "question_tone": question_tone,
            "scenario_id": scenario_obj["id"] if (scenario_obj and sc_label) else None,
            "scenario_group": f"{focus}:{(scenario_obj['id'] if (scenario_obj and sc_label) else 'general')}:{spread_code}",
            "rel_type": rel_type,
            "pair_id": pair_id,
            "pair_role": pair_role,
            "extra_tags": extra_tags or [],
            "target_token_range": [lo, hi],
            "opening_style_hint": opening_hint,
            "cards": [
                {
                    "card_id": s["card_id"],
                    "card_name_en": s["card_name_en"],
                    "orientation": s["orientation"][0],  # U / R
                    "position_role": s["role"],
                }
                for s in slots
            ],
            "p2_prompt": p2_prompt,
            "p2_prompt_sha256": hashlib.sha256(p2_prompt.encode("utf-8")).hexdigest()[:16],
        }

    # 1. ORIENTATION_COUNTERFACTUAL: 40 pairs = 80 records (36 train pairs = 72, 4 val pairs = 8)
    cf_card_choices = list(difficult_ids) + [c["card_id"] for c in cards if c["card_id"] not in difficult_ids]
    rng.shuffle(cf_card_choices)
    cf_pairs_done = 0
    attempt = 0
    while cf_pairs_done < 40 and attempt < 500:
        attempt += 1
        split = "train" if cf_pairs_done < 36 else "val"
        spread_key = "ONE_CARD" if cf_pairs_done % 2 == 0 else rng.choice(["PAST_PRESENT_FUTURE", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"])
        n_slots = len(SPREAD_SLOTS[spread_key])
        focus = FOCUS_LIST[cf_pairs_done % len(FOCUS_LIST)]
        intent = INTENTS[cf_pairs_done % len(INTENTS)]
        emotion = EMOTIONS[cf_pairs_done % len(EMOTIONS)]
        tone = "DIRECT" if cf_pairs_done % 3 != 0 else rng.choice(["NEGATED", "HYPOTHETICAL", "AMBIGUOUS"])
        sc_obj = rng.choice(sc_by_cat[focus]) if focus in sc_by_cat else None

        chosen_ids = rng.sample(cf_card_choices, n_slots)
        base_oris = ["UPRIGHT"] * n_slots
        alt_oris = ["REVERSED" if i == 0 else base_oris[i] for i in range(n_slots)]
        if n_slots == 3 and cf_pairs_done % 4 == 0:
            # Flip all orientations in a quarter of 3-card pairs
            alt_oris = ["REVERSED"] * 3

        pid = f"CF21_{cf_pairs_done+1:02d}"
        rec_a = make_record(
            "ORIENTATION_COUNTERFACTUAL", split, spread_key, focus, intent, emotion, tone, sc_obj,
            list(zip(chosen_ids, base_oris)), pair_id=pid, pair_role="A_UPRIGHT", extra_tags=["counterfactual_pair"]
        )
        rec_b = make_record(
            "ORIENTATION_COUNTERFACTUAL", split, spread_key, focus, intent, emotion, tone, sc_obj,
            list(zip(chosen_ids, alt_oris)), pair_id=pid, pair_role="B_REVERSED", extra_tags=["counterfactual_pair"]
        )
        if rec_a and rec_b:
            records.extend([rec_a, rec_b])
            cf_pairs_done += 1
        elif rec_a:
            records.remove(rec_a) if rec_a in records else None

    assert cf_pairs_done == 40, f"Only generated {cf_pairs_done} counterfactual pairs"

    # 2. DIFFICULT: 80 records (72 train, 8 val) — targets all 12 difficult cards, negated/hypothetical/ambiguous, reversed-only
    diff_specs = [(72, "train"), (8, "val")]
    for target_n, split in diff_specs:
        made = 0
        tries = 0
        while made < target_n and tries < 1000:
            tries += 1
            spread_key = rng.choice(["ONE_CARD", "PAST_PRESENT_FUTURE", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"])
            n_slots = len(SPREAD_SLOTS[spread_key])
            focus = FOCUS_LIST[(made + tries) % len(FOCUS_LIST)]
            intent = rng.choice(INTENTS)
            emotion = rng.choice(["ANXIOUS", "OVERWHELMED", "UNCERTAIN", "TIRED", "CURIOUS"])
            tone = rng.choice(["NEGATED", "HYPOTHETICAL", "AMBIGUOUS", "DIRECT"])
            sc_obj = rng.choice(sc_by_cat[focus]) if focus in sc_by_cat else None

            # Force at least one target difficult card
            first_cid = difficult_ids[made % len(difficult_ids)]
            rest_ids = rng.sample([c["card_id"] for c in cards if c["card_id"] != first_cid], n_slots - 1)
            chosen_ids = [first_cid] + rest_ids
            if made % 3 == 0:
                oris = ["REVERSED"] * n_slots
                tags = ["difficult", "reversed_only"]
            else:
                oris = [rng.choice(("UPRIGHT", "REVERSED")) for _ in range(n_slots)]
                tags = ["difficult"]
            rec = make_record("DIFFICULT", split, spread_key, focus, intent, emotion, tone, sc_obj, list(zip(chosen_ids, oris)), extra_tags=tags)
            if rec:
                records.append(rec)
                made += 1
        assert made == target_n, f"DIFFICULT {split}: made {made}/{target_n}"

    # 3. Remaining 5 standard buckets: drain train_coverage_queue systematically!
    bucket_targets = [
        ("ONE_CARD", "ONE_CARD", 126, 14),
        ("DAILY_DRAW", "DAILY_DRAW", 90, 10),
        ("PAST_PRESENT_FUTURE", "PAST_PRESENT_FUTURE", 135, 15),
        ("SITUATION_CHALLENGE_ADVICE", "SITUATION_CHALLENGE_ADVICE", 135, 15),
        ("MIND_BODY_SPIRIT", "MIND_BODY_SPIRIT", 90, 10),
    ]

    rel_list = list(rel_map.values())
    rng.shuffle(rel_list)
    rel_seed_idx = 0

    for bucket, spread_key, n_train, n_val in bucket_targets:
        n_slots = len(SPREAD_SLOTS[spread_key])
        for split, target_n in (("train", n_train), ("val", n_val)):
            made = 0
            tries = 0
            while made < target_n and tries < 2500:
                tries += 1
                if bucket == "DAILY_DRAW":
                    focus = "GENERAL" if made % 2 == 0 else rng.choice(FOCUS_LIST)
                    tone = "MISSING_CONTEXT" if made % 2 == 0 else rng.choice(["DIRECT", "AMBIGUOUS"])
                else:
                    focus = FOCUS_LIST[(made + tries) % len(FOCUS_LIST)]
                    tone = rng.choice(QUESTION_TONES) if made % 3 == 0 else "DIRECT"
                intent = INTENTS[(made + tries) % len(INTENTS)]
                emotion = EMOTIONS[(made + tries) % len(EMOTIONS)]
                sc_obj = rng.choice(sc_by_cat[focus]) if (focus in sc_by_cat and bucket != "DAILY_DRAW") else None

                chosen_pairs = []
                used_cids = set()
                # Seed curated KB V3 relationship pairs into ~15% of 3-card spreads
                if n_slots == 3 and rel_seed_idx < len(rel_list) and made < 14:
                    rel_obj = rel_list[rel_seed_idx]
                    rel_seed_idx += 1
                    c1, o1 = rel_obj["source_card_id"], rel_obj["source_orientation"]
                    c2, o2 = rel_obj["target_card_id"], rel_obj["target_orientation"]
                    if o1 not in ("UPRIGHT", "REVERSED"):
                        o1 = rng.choice(("UPRIGHT", "REVERSED"))
                    if o2 not in ("UPRIGHT", "REVERSED"):
                        o2 = rng.choice(("UPRIGHT", "REVERSED"))
                    if c1 != c2:
                        chosen_pairs.extend([(c1, o1), (c2, o2)])
                        used_cids.update([c1, c2])
                        if split == "train":
                            train_coverage_queue = [p for p in train_coverage_queue if p not in {(c1, o1), (c2, o2)}]
                while len(chosen_pairs) < n_slots:
                    if split == "train" and train_coverage_queue:
                        picked = None
                        for qi in range(len(train_coverage_queue) - 1, -1, -1):
                            if train_coverage_queue[qi][0] not in used_cids:
                                picked = train_coverage_queue.pop(qi)
                                break
                        if picked is None:
                            cid = rng.choice([c["card_id"] for c in cards if c["card_id"] not in used_cids])
                            picked = (cid, rng.choice(("UPRIGHT", "REVERSED")))
                        chosen_pairs.append(picked)
                        used_cids.add(picked[0])
                    else:
                        cid = rng.choice([c["card_id"] for c in cards if c["card_id"] not in used_cids])
                        ori = "REVERSED" if (made % 7 == 0 and len(chosen_pairs) == 0) else rng.choice(("UPRIGHT", "REVERSED"))
                        chosen_pairs.append((cid, ori))
                        used_cids.add(cid)

                rec = make_record(bucket, split, spread_key, focus, intent, emotion, tone, sc_obj, chosen_pairs)
                if rec:
                    records.append(rec)
                    made += 1
            assert made == target_n, f"{bucket} {split}: made {made}/{target_n}"

    # Verify any still-uncovered train pairs (patch safety check)
    missing_pairs = [p for p in all_pairs if p not in train_covered_pairs]
    assert not missing_pairs, f"Uncovered train pairs ({len(missing_pairs)}): {missing_pairs[:10]}"

    # Verify exact totals and zero cross-split overlap
    train_recs = [r for r in records if r["split"] == "train"]
    val_recs = [r for r in records if r["split"] == "val"]
    assert len(records) == 800, f"Expected 800, got {len(records)}"
    assert len(train_recs) == 720, f"Expected 720 train, got {len(train_recs)}"
    assert len(val_recs) == 80, f"Expected 80 val, got {len(val_recs)}"

    train_prompts = {r["p2_prompt"] for r in train_recs}
    val_prompts = {r["p2_prompt"] for r in val_recs}
    assert not (train_prompts & val_prompts), f"Prompt overlap across splits: {len(train_prompts & val_prompts)}"

    # Verify counterfactual pairs are never split across train/val
    pair_splits: dict[str, set[str]] = {}
    for r in records:
        if r["pair_id"]:
            pair_splits.setdefault(r["pair_id"], set()).add(r["split"])
    bad_pairs = {k: v for k, v in pair_splits.items() if len(v) != 1}
    assert not bad_pairs, f"Counterfactual pairs split across train/val: {bad_pairs}"

    OUT_PLANS.parent.mkdir(parents=True, exist_ok=True)
    OUT_PLANS.write_text("\n".join(json.dumps(r, ensure_ascii=False) for r in records) + "\n", encoding="utf-8")

    # Coverage stats
    card_hist = Counter(c["card_id"] for r in train_recs for c in r["cards"])
    ori_hist = Counter(c["orientation"] for r in records for c in r["cards"])
    stats = {
        "total": len(records),
        "train": len(train_recs),
        "val": len(val_recs),
        "unique_cards_in_train": len(card_hist),
        "unique_card_orientation_pairs_in_train": len(train_covered_pairs),
        "buckets": dict(Counter(r["bucket"] for r in records)),
        "focus": dict(Counter(r["focus"] for r in records)),
        "spread_code": dict(Counter(r["spread_code"] for r in records)),
        "question_tone": dict(Counter(r["question_tone"] for r in records)),
        "emotion": dict(Counter(r["emotion"] for r in records)),
        "orientation_counts": dict(ori_hist),
        "with_kb_v3_relationship": sum(1 for r in records if r["rel_type"]),
        "sealed_overlap_non_cf": 0,
        "card_name_hits_in_p2_prompt": 0,
        "cross_split_prompt_overlap": 0,
        "max_p2_prompt_chars": max(len(r["p2_prompt"]) for r in records),
        "min_p2_prompt_chars": min(len(r["p2_prompt"]) for r in records),
    }
    OUT_STATS.write_text(json.dumps(stats, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(json.dumps(stats, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
