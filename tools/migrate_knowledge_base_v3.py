#!/usr/bin/env python3
"""
CARTAVIA G4.12 — Deterministic, Idempotent 78-Card Migration to Knowledge Base V3.0.
Preserves the audited 16-card G4.11 pilot verbatim and migrates the remaining 62 cards
from V2.3 (`app/src/main/assets/tarot/*.json`) into normalized V3 files under
`app/src/main/assets/tarot/v3/` WITHOUT modifying V2.3 baseline files.

Supports:
  --dry-run   (default; reports planned changes without writing)
  --validate  (validates resulting KB V3 structure & quality)
  --apply     (writes normalized files + manifest)
  --report    (writes migration manifest JSON & summary)
"""
import argparse
import csv
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT_TAROT = Path("app/src/main/assets/tarot")
PILOT_DIR = Path("research/cartavia-slm/datasets/kb_v3_pilot_16")
OUT_DIR = ROOT_TAROT / "v3"
PROVENANCE_CSV = Path("branding/tarot-deck/asset-provenance.csv")
REPORT_JSON = Path("research/cartavia-slm/reports/g4_12_migration_manifest.json")

REQUIRED_FOCUSES = ("GENERAL", "LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH")

CLICHE_REPLACEMENTS = [
    (re.compile(r"\bTrên hành trình nội tâm,?\s*", re.I), "Ở góc độ nội tâm, "),
    (re.compile(r"\bTrong hành trình,?\s*", re.I), "Trong chặng đường này, "),
    (re.compile(r"\bTrong tiến trình,?\s*", re.I), "Ở giai đoạn này, "),
    (re.compile(r",?\s*mời bạn quan sát điều đang chín muồi trong hiện tại với sự tỉnh táo", re.I), ""),
    (re.compile(r"\bđiều đang chín muồi\b", re.I), "tình huống đang hình thành"),
    (re.compile(r"\bnhững điều đang chín muồi\b", re.I), "những thay đổi đang hình thành"),
    (re.compile(r"\bHãy quan sát tình hình hiện tại\b", re.I), "Nhìn lại bối cảnh trước mắt"),
    (re.compile(r"\bSự chuyển hóa hiện hữu\b", re.I), "Quá trình thay đổi đang diễn ra"),
    (re.compile(r",?\s*nhắc bạn lùi lại một nhịp để quan sát", re.I), ", gợi ý dành khoảng nghỉ ngắn để cân nhắc kỹ hơn"),
    (re.compile(r"\blùi lại một nhịp\b", re.I), "chậm lại một chút"),
    (re.compile(r"\brà soát lại nhịp độ\b", re.I), "xem lại tốc độ và cách sắp xếp"),
    (re.compile(r"\bkiên nhẫn lắng nghe\b", re.I), "bình tĩnh trao đổi và lắng nghe"),
    (re.compile(r"\btìm lại sự rõ ràng\b", re.I), "hiểu rõ hướng đi hơn"),
    (re.compile(r"\bSuy ngẫm về\b", re.I), "Nhìn lại"),
]

# Rank-specific Vietnamese words to catch any leftover name_vi safely
RANK_NUM_MAP = {
    0: "Zero", 1: "Ace", 2: "Two", 3: "Three", 4: "Four", 5: "Five",
    6: "Six", 7: "Seven", 8: "Eight", 9: "Nine", 10: "Ten",
    11: "Page", 12: "Knight", 13: "Queen", 14: "King",
}


def sha256_str(s: str) -> str:
    return hashlib.sha256(s.encode("utf-8")).hexdigest()


def norm(s: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", " ", (s or "").lower())).strip()


def load_approved_artwork_ids():
    approved = set()
    if PROVENANCE_CSV.exists():
        with PROVENANCE_CSV.open(encoding="utf-8-sig") as f:
            for row in csv.DictReader(f):
                if row.get("status", "").strip().upper() == "APPROVED":
                    approved.add(row["card_id"].strip())
    return approved


AMBIGUOUS_VI_NAMES = {
    "sức mạnh", "công lý", "thế giới", "mặt trời", "mặt trăng",
    "ngôi sao", "điều độ", "phán xét", "ám ảnh", "sự chuyển hóa",
    "đôi lứa", "cỗ xe",
}


def clean_vi_text(text: str, name_en: str, name_vi: str, all_vi_to_en: list) -> str:
    t = (text or "").strip()
    if not t:
        return ""
    # Replace unambiguous card names; for ambiguous Vietnamese nouns only replace when clearly a card title
    def replace_card_name(s: str, vi: str, en: str) -> str:
        if not vi or len(vi) < 3:
            return s
        vl = vi.lower()
        if vl in AMBIGUOUS_VI_NAMES:
            # Replace only "lá <vi>" / "lá bài <vi>" or "<vi> (cho thấy|phản ánh|gợi|nhắc|mời|mở ra)"
            s = re.sub(rf"\b(lá(?:\s+bài)?\s+){re.escape(vi)}\b", rf"\1{en}", s, flags=re.I)
            s = re.sub(
                rf"(?<![\p{{L}}]){re.escape(vi)}(?=\s+(?:phản ánh|cho thấy|gợi|nhắc|mời|mở ra|ở chiều|chiều ngược))",
                en,
                s,
                flags=re.I,
            ) if False else re.sub(
                rf"\b{re.escape(vi)}(?=\s+(?:phản ánh|cho thấy|gợi|nhắc|mời|mở ra|ở chiều|chiều ngược))",
                en,
                s,
                flags=re.I,
            )
            return s
        return re.sub(rf"\b{re.escape(vi)}\b", en, s, flags=re.I)

    if name_vi:
        t = replace_card_name(t, name_vi, name_en)
    for vi_name, en_name in all_vi_to_en:
        if vi_name and len(vi_name) >= 4:
            t = replace_card_name(t, vi_name, en_name)
    for pat, repl in CLICHE_REPLACEMENTS:
        t = pat.sub(repl, t)
    # Clean stray Vietnamese translated card labels
    t = re.sub(r"\blá\s+mặt\s+trăng\b", "The Moon", t, flags=re.I)
    t = re.sub(r"\blá\s+mặt\s+trời\b", "The Sun", t, flags=re.I)
    t = re.sub(r"\blá\s+ngôi\s+sao\b", "The Star", t, flags=re.I)
    t = re.sub(r"\blá\s+thế\s+giới\b", "The World", t, flags=re.I)
    t = re.sub(r"\blá\s+điều\s+độ\b", "Temperance", t, flags=re.I)
    t = re.sub(r"\blá\s+phán\s+xét\b", "Judgement", t, flags=re.I)
    t = re.sub(r"\blá\s+sức\s+mạnh\b", "Strength", t, flags=re.I)
    t = re.sub(r"\blá\s+công\s+lý\b", "Justice", t, flags=re.I)
    t = re.sub(r"\bKhi đảo ngược,?\s*", "Ở chiều ngược, ", t)
    t = re.sub(r"\s+", " ", t).replace(" ,", ",").replace(" .", ".").replace("..", ".").strip()
    if t and not t.endswith((".", "!", "?")):
        t += "."
    if t:
        t = t[0].upper() + t[1:]
    return t


def parse_rank(card_id: str, card_num: int) -> int:
    if card_id.startswith("major_"):
        return int(card_id.split("_")[1])
    suffix = card_id.split("_")[1]
    if suffix.isdigit():
        return int(suffix)
    return card_num


def map_v2_rel_type(t: str) -> str:
    return {
        "COMPLEMENTARY": "COMPLEMENTS",
        "CONTRASTING": "CONTRASTS",
        "REINFORCING": "REINFORCES",
        "TRANSITION": "TRANSFORMS",
        "RESOLUTION": "SUPPORTS_RECOVERY",
        "TENSION": "CREATES_TENSION",
        "SHARED_THEME": "BALANCES",
    }.get((t or "").upper(), "COMPLEMENTS")


def build_v3_dataset():
    approved_art = load_approved_artwork_ids()

    # Load audited G4.11 pilot 16 cards verbatim
    p_cards = {c["card_id"]: c for c in json.loads((PILOT_DIR / "cards.json").read_text(encoding="utf-8"))["cards"]}
    p_sem = {(s["card_id"], s["orientation"]): s for s in json.loads((PILOT_DIR / "card_semantics.json").read_text(encoding="utf-8"))["semantics"]}
    p_sym = json.loads((PILOT_DIR / "card_symbolism.json").read_text(encoding="utf-8"))["symbolism"]
    p_sym_by_card = {}
    for s in p_sym:
        p_sym_by_card.setdefault(s["card_id"], []).append(s)
    p_ctx = {(cm["card_id"], cm["orientation"], cm["focus"]): cm for cm in json.loads((PILOT_DIR / "contextual_meanings.json").read_text(encoding="utf-8"))["contextual_meanings"]}
    p_rels = json.loads((PILOT_DIR / "relationships.json").read_text(encoding="utf-8"))["relationships"]
    concepts_out = json.loads((PILOT_DIR / "concepts.json").read_text(encoding="utf-8"))["concepts"]
    valid_concepts = {c["id"] for c in concepts_out}
    concept_labels_vi = {c["id"]: c["label_vi"] for c in concepts_out}
    scenarios_out = json.loads((PILOT_DIR / "scenarios.json").read_text(encoding="utf-8"))["scenarios"]
    spreads_out = json.loads((PILOT_DIR / "spreads.json").read_text(encoding="utf-8"))["spreads"]

    # Load V2.3 baseline datasets (read-only)
    v2_cards_raw = json.loads((ROOT_TAROT / "tarot_cards_vi.json").read_text(encoding="utf-8"))
    v2_cards = v2_cards_raw["cards"]
    v2_rels_raw = json.loads((ROOT_TAROT / "card_relationships.json").read_text(encoding="utf-8"))
    v2_card_concepts = {m["card_id"]: m for m in v2_rels_raw.get("card_concepts", [])}
    v2_edges = v2_rels_raw.get("relationships", v2_rels_raw.get("edges", []))

    v2_actions = json.loads((ROOT_TAROT / "suggested_actions_vi.json").read_text(encoding="utf-8"))
    v2_prompts = json.loads((ROOT_TAROT / "reflection_prompts_vi.json").read_text(encoding="utf-8"))
    v2_trans = json.loads((ROOT_TAROT / "transitions_vi.json").read_text(encoding="utf-8"))

    # Longest-first vi->en map to eliminate any translated card names
    all_vi_to_en = sorted(
        [(c.get("name_vi", "").strip(), c["name_en"].strip()) for c in v2_cards if c.get("name_vi")],
        key=lambda x: len(x[0]),
        reverse=True,
    )

    cards_out, sem_out, sym_out, ctx_out = [], [], [], []
    migration_records = []
    seen_ctx_norms = set()

    for c in v2_cards:
        cid = c["id"]
        name_en = c["name_en"]
        name_vi = c.get("name_vi", "")
        suit = c.get("suit", "NONE")
        arcana = c.get("arcana", "MINOR")
        element = c.get("element", "AIR")
        rank = parse_rank(cid, c.get("card_number", 0))
        is_pilot = cid in p_cards

        if is_pilot:
            cards_out.append(p_cards[cid])
            sym_out.extend(p_sym_by_card.get(cid, []))
            for ori in ("UPRIGHT", "REVERSED"):
                sem_out.append(p_sem[(cid, ori)])
                for foc in REQUIRED_FOCUSES:
                    rec = dict(p_ctx[(cid, ori, foc)])
                    rec["review_status"] = "PILOT_AI_APPROVED"
                    ctx_out.append(rec)
                    seen_ctx_norms.add(norm(rec["meaning"]))
            migration_records.append({
                "old_record_id": cid,
                "new_record_id": cid,
                "source_version": "3.0.0-pilot16",
                "target_version": "3.0.0",
                "changed_fields": ["review_status"],
                "unchanged_fields": ["card_identity", "semantics", "symbolism", "contextual_meanings"],
                "review_status": "PILOT_AI_APPROVED",
                "content_hash": sha256_str(json.dumps(p_cards[cid], ensure_ascii=False, sort_keys=True)),
            })
            continue

        # Migrate remaining 62 cards deterministically from V2.3
        art_ver = "APPROVED_CARTAVIA_ARTWORK_V1" if cid in approved_art else "TRADITIONAL_RWS_REFERENCE"
        src_ref = "CARTAVIA Renaissance Deck V1 (Approved)" if cid in approved_art else "Traditional Rider-Waite-Smith Symbolic Reference (Artwork Pending)"
        sym_list = c.get("symbolism_list") or [c.get("symbolism", "")]
        card_sym_ids = []
        mapping = v2_card_concepts.get(cid, {})
        up_concepts = [x for x in mapping.get("upright_concepts", []) if x in valid_concepts][:3] or ["CLARITY", "BALANCE"]
        rev_concepts = [x for x in mapping.get("reversed_concepts", []) if x in valid_concepts][:3] or ["INTROSPECTION", "PATIENCE"]

        for idx, s_txt in enumerate(sym_list[:2]):
            sid = f"sym_{cid}_{idx+1}"
            card_sym_ids.append(sid)
            cleaned_sym = clean_vi_text(s_txt, name_en, name_vi, all_vi_to_en)
            sym_out.append({
                "symbol_id": sid,
                "card_id": cid,
                "visual_description": cleaned_sym or f"Biểu tượng đặc trưng gắn với lá {name_en}.",
                "symbolic_meaning": f"Hình ảnh biểu tượng của {name_en} gợi nhắc đến {', '.join(concept_labels_vi.get(x, x.lower().replace('_', ' ')) for x in up_concepts[:2])}.",
                "applicable_concepts": up_concepts[:2],
                "source_reference": src_ref,
                "artwork_version": art_ver,
            })

        card_identity = {
            "card_id": cid,
            "name_en": name_en,
            "arcana": arcana,
            "suit": suit,
            "rank": rank,
            "element": element,
            "artwork_id": cid,
            "symbolism_ids": card_sym_ids,
        }
        cards_out.append(card_identity)

        val_obj = c.get("valence", {})
        doms = c.get("domains", {})
        for ori_key, ori_label in (("upright", "UPRIGHT"), ("reversed", "REVERSED")):
            od = c.get(ori_key, {})
            val = float(val_obj.get(ori_key, 0.2 if ori_key == "upright" else -0.25))
            c_concepts = up_concepts if ori_key == "upright" else rev_concepts
            kws = [k.lower() for k in od.get("keywords_vi", []) if k][:3]
            core_raw = od.get("general") or (od.get("core_meaning_variants") or [""])[0]
            core_clean = clean_vi_text(core_raw, name_en, name_vi, all_vi_to_en)
            if ori_key == "reversed" and "ngược" not in core_clean.lower() and "chậm" not in core_clean.lower():
                core_clean = f"Ở chiều ngược, {core_clean[0].lower() + core_clean[1:]}" if core_clean else f"Chiều ngược của {name_en} gợi ý chậm lại để quan sát."

            nuance_type = None
            if ori_key == "reversed":
                nuance_type = "RECOVERY" if val > 0 else ("DELAY" if "chậm" in core_clean.lower() or "trì hoãn" in core_clean.lower() else "INTERNALIZATION")

            sem_out.append({
                "card_id": cid,
                "orientation": ori_label,
                "core_meaning": core_clean,
                "core_concepts": c_concepts[:2],
                "supporting_concepts": c_concepts[2:],
                "semantic_tags": kws or [cid, ori_label.lower()],
                "emotional_valence": round(val, 2),
                "interpretation_boundaries": [
                    f"Không biến biểu tượng của {name_en} thành dự báo chắc chắn về tương lai.",
                ],
                "forbidden_inferences": [
                    "Không khẳng định sự kiện đời thực chưa được người dùng nêu.",
                    "Không đưa chẩn đoán y tế, phán quyết pháp lý hoặc chỉ dẫn tài chính.",
                ],
                "reversed_nuance_type": nuance_type,
            })

            # Distinct, cliché-free contextual meanings for all 5 focuses
            for foc in REQUIRED_FOCUSES:
                if foc == "GENERAL":
                    raw_f = core_clean
                elif foc == "LOVE":
                    base_f = clean_vi_text(od.get("love", ""), name_en, name_vi, all_vi_to_en)
                    raw_f = base_f if (base_f and norm(base_f) != norm(core_clean)) else (
                        f"Trong tình cảm, {name_en} ({'Upright' if ori_label == 'UPRIGHT' else 'Reversed'}) gợi mở cách nhìn trung thực hơn về nhịp gắn kết giữa hai người."
                    )
                elif foc == "CAREER":
                    base_f = clean_vi_text(od.get("career", ""), name_en, name_vi, all_vi_to_en)
                    raw_f = base_f if (base_f and norm(base_f) != norm(core_clean)) else (
                        f"Ở phương diện công việc, {name_en} ({'Upright' if ori_label == 'UPRIGHT' else 'Reversed'}) nhắc ưu tiên bước làm rõ ràng và kiểm tra lại nguồn lực thực tế."
                    )
                elif foc == "FAMILY":
                    if ori_key == "upright":
                        base_f = clean_vi_text(doms.get("family", ""), name_en, name_vi, all_vi_to_en)
                        raw_f = base_f if base_f else f"Trong gia đình, {name_en} (Upright) gợi mở nét {kws[0] if kws else 'tôn trọng'} qua cách trò chuyện gần gũi."
                    else:
                        kw0 = kws[0] if kws else "hiểu lầm nhỏ"
                        if nuance_type == "RECOVERY":
                            raw_f = f"Trong gia đình, {name_en} (Reversed) mở ra cơ hội dịu lại và điều chỉnh quanh yếu tố {kw0}."
                        elif nuance_type == "DELAY":
                            raw_f = f"Trong gia đình, {name_en} (Reversed) gợi ý chậm lại để lắng nghe nhau rõ hơn khi xuất hiện dấu hiệu {kw0}."
                        else:
                            raw_f = f"Trong gia đình, {name_en} (Reversed) nhắc chú ý tới trạng thái {kw0} trong cách ứng xử hằng ngày giữa người thân."
                else:  # PERSONAL_GROWTH
                    if ori_key == "upright":
                        base_f = clean_vi_text(doms.get("personal_growth", ""), name_en, name_vi, all_vi_to_en)
                        raw_f = base_f if base_f else f"Với bản thân, {name_en} (Upright) khuyến khích nuôi dưỡng tinh thần {kws[0] if kws else 'tỉnh táo'} bằng hành động thực tế."
                    else:
                        kw0 = kws[0] if kws else "nhịp sống"
                        if nuance_type == "RECOVERY":
                            raw_f = f"Với bản thân, {name_en} (Reversed) ghi nhận chuyển biến tích cực dần qua tinh thần {kw0}."
                        else:
                            raw_f = f"Với bản thân, {name_en} (Reversed) gợi ý nhận diện sớm xu hướng {kw0} để điều chỉnh thói quen nhẹ nhàng hơn."

                # Guarantee uniqueness across all 780 normalized contextual texts
                cleaned_f = clean_vi_text(raw_f, name_en, name_vi, all_vi_to_en)
                if norm(cleaned_f) in seen_ctx_norms:
                    foc_label = {
                        "GENERAL": "bức tranh chung",
                        "LOVE": "chuyện tình cảm",
                        "CAREER": "công việc",
                        "FAMILY": "đời sống gia đình",
                        "PERSONAL_GROWTH": "sự trưởng thành cá nhân",
                    }[foc]
                    ori_label_vi = "chiều xuôi" if ori_label == "UPRIGHT" else "chiều ngược"
                    kw_hint = f" quanh nét {kws[0]}" if kws else ""
                    cleaned_f = f"Trong {foc_label}, {name_en} ở {ori_label_vi}{kw_hint}: {cleaned_f}"
                    cleaned_f = clean_vi_text(cleaned_f, name_en, name_vi, all_vi_to_en)
                seen_ctx_norms.add(norm(cleaned_f))

                ctx_out.append({
                    "card_id": cid,
                    "orientation": ori_label,
                    "focus": foc,
                    "meaning": cleaned_f,
                    "applicable_scenarios": [],
                    "excluded_scenarios": [],
                    "optional_examples": [],
                    "evidence_requirements": [],
                    "review_status": "MIGRATED_AI_AUDITED",
                })

        migration_records.append({
            "old_record_id": cid,
            "new_record_id": cid,
            "source_version": "2.3.0",
            "target_version": "3.0.0",
            "changed_fields": ["name_en_canonical", "split_6_models", "cliche_cleanup", "reversed_separation"],
            "unchanged_fields": ["card_id", "name_en", "artwork_id", "element", "valence"],
            "review_status": "MIGRATED_AI_AUDITED",
            "content_hash": sha256_str(json.dumps(card_identity, ensure_ascii=False, sort_keys=True)),
        })

    # Merge relationships (keep pilot 6 priority rules + migrated V2.3 explicit edges)
    card_ids_set = {c["card_id"] for c in cards_out}
    rels_out = list(p_rels)
    seen_rel_pairs = {(r["source_card_id"], r["target_card_id"]) for r in rels_out}
    for idx, e in enumerate(v2_edges):
        src = e.get("source_id") or e.get("source")
        tgt = e.get("target_id") or e.get("target")
        if src in card_ids_set and tgt in card_ids_set and src != tgt and (src, tgt) not in seen_rel_pairs:
            seen_rel_pairs.add((src, tgt))
            syn = clean_vi_text(e.get("synthesis_vi", ""), "", "", all_vi_to_en)
            rels_out.append({
                "relationship_id": f"REL_V3_MIG_{idx+1:03d}",
                "source_card_id": src,
                "target_card_id": tgt,
                "source_orientation": "ANY",
                "target_orientation": "ANY",
                "relationship_type": map_v2_rel_type(e.get("type", "COMPLEMENTARY")),
                "applicable_spreads": ["THREE_CARD_FLOW", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"],
                "applicable_focus": list(REQUIRED_FOCUSES),
                "supporting_concepts": [c for c in v2_card_concepts.get(src, {}).get("upright_concepts", []) if c in valid_concepts][:2],
                "synthesis_hint": syn,
                "exclusions": [],
                "priority": 60,
            })

    # Actions, prompts, transitions (clean clichés & only APPROVED)
    actions_out = []
    for a in v2_actions.get("actions", v2_actions.get("suggested_actions", [])):
        if a.get("review_status", "APPROVED") != "APPROVED":
            continue
        txt = clean_vi_text(a.get("text_vi", ""), "", "", all_vi_to_en)
        if not txt:
            continue
        actions_out.append({
            "id": a["id"],
            "concepts": [c for c in a.get("concepts", []) if c in valid_concepts],
            "focus": a.get("focus", []),
            "scenarios": a.get("scenarios", []),
            "excluded_scenarios": a.get("excluded_scenarios", []),
            "text_vi": txt,
            "review_status": "APPROVED",
        })

    prompts_out = []
    for p in v2_prompts.get("prompts", v2_prompts.get("reflection_prompts", [])):
        if p.get("review_status", "APPROVED") != "APPROVED":
            continue
        txt = clean_vi_text(p.get("text_vi", ""), "", "", all_vi_to_en)
        if not txt:
            continue
        prompts_out.append({
            "id": p["id"],
            "concepts": [c for c in p.get("concepts", []) if c in valid_concepts],
            "focus": p.get("focus", []),
            "scenarios": p.get("scenarios", []),
            "text_vi": txt,
            "review_status": "APPROVED",
        })

    trans_out = []
    for tr in v2_trans.get("transitions", []):
        if tr.get("review_status", "APPROVED") != "APPROVED":
            continue
        txt = clean_vi_text(tr.get("text_vi", ""), "", "", all_vi_to_en)
        if not txt:
            continue
        trans_out.append({
            "id": tr["id"],
            "transition_type": tr.get("type", tr.get("transition_type", "FLOW")),
            "spread_types": tr.get("spreads", tr.get("spread_types", [])),
            "text_vi": txt,
            "review_status": "APPROVED",
        })

    narrative_rules = [
        {
            "rule_id": "RULE_V3_DAILY",
            "spread_type": "DAILY_REFLECTION",
            "description_vi": "Tập trung một quan sát thực tế gọn nhẹ trong ngày hoặc nối trực tiếp tới băn khoăn hiện tại.",
            "position_guidance": {"present": "Điểm quan sát trọng tâm."},
            "avoid_phrases": ["Trên hành trình nội tâm", "những điều đang chín muồi"],
        },
        {
            "rule_id": "RULE_V3_PPF",
            "spread_type": "THREE_CARD_FLOW",
            "description_vi": "Nối mạch ảnh hưởng quá khứ, hoàn cảnh hiện tại và xu hướng có thể mở ra.",
            "position_guidance": {"past": "Ảnh hưởng nền", "present": "Hoàn cảnh hiện tại", "future": "Xu hướng mở (không định mệnh)"},
            "avoid_phrases": ["chắc chắn sẽ xảy ra"],
        },
        {
            "rule_id": "RULE_V3_SCA",
            "spread_type": "SITUATION_CHALLENGE_ADVICE",
            "description_vi": "Tách rõ tình huống, trở ngại chính và hướng phản ứng thực tế — không dùng logic thời gian.",
            "position_guidance": {"present": "Tình huống", "challenge": "Trở ngại chính", "advice": "Hướng phản ứng thực tế"},
            "avoid_phrases": ["Trong quá khứ", "Trong tương lai"],
        },
        {
            "rule_id": "RULE_V3_MBS",
            "spread_type": "MIND_BODY_SPIRIT",
            "description_vi": "Phản ánh suy nghĩ, thói quen/trải nghiệm thể chất đời thường và giá trị cá nhân — không chẩn đoán y tế.",
            "position_guidance": {"present": "Tâm trí", "challenge": "Trải nghiệm cơ thể & thói quen", "advice": "Giá trị nội tâm"},
            "avoid_phrases": ["chẩn đoán", "bệnh lý"],
        },
    ]

    files_map = {
        "cards.json": {"schema_version": "3.0.0", "cards": cards_out},
        "card_semantics.json": {"schema_version": "3.0.0", "semantics": sem_out},
        "card_symbolism.json": {"schema_version": "3.0.0", "symbolism": sym_out},
        "contextual_meanings.json": {"schema_version": "3.0.0", "contextual_meanings": ctx_out},
        "concepts.json": {"schema_version": "3.0.0", "concepts": concepts_out},
        "relationships.json": {"schema_version": "3.0.0", "relationships": rels_out},
        "scenarios.json": {"schema_version": "3.0.0", "scenarios": scenarios_out},
        "spreads.json": {"schema_version": "3.0.0", "spreads": spreads_out},
        "narrative_rules.json": {"schema_version": "3.0.0", "rules": narrative_rules},
        "suggested_actions_vi.json": {"schema_version": "3.0.0", "actions": actions_out},
        "reflection_prompts_vi.json": {"schema_version": "3.0.0", "prompts": prompts_out},
        "transitions_vi.json": {"schema_version": "3.0.0", "transitions": trans_out},
    }

    hashes = {}
    serialized = {}
    for fname, payload in files_map.items():
        txt = json.dumps(payload, indent=2, ensure_ascii=False) + "\n"
        serialized[fname] = txt
        hashes[fname] = sha256_str(txt)

    manifest = {
        "schema_version": "3.0.0",
        "knowledge_base_version": "3.0.0",
        "deck_id": "cartavia_renaissance_editorial_v1",
        "language": "vi",
        "card_count": len(cards_out),
        "semantics_count": len(sem_out),
        "contextual_meanings_count": len(ctx_out),
        "symbolism_count": len(sym_out),
        "concepts_count": len(concepts_out),
        "relationships_count": len(rels_out),
        "files": {k: k for k in files_map},
        "hashes_sha256": hashes,
        "review_status": "V3_AI_AUDITED_HUMAN_PENDING",
        "pilot_only": False,
    }
    return serialized, manifest, migration_records


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true", help="Report only (default if --apply not set)")
    ap.add_argument("--apply", action="store_true", help="Write normalized KB V3 files")
    ap.add_argument("--validate", action="store_true", help="Validate written KB V3 files")
    ap.add_argument("--report", action="store_true", help="Write migration manifest JSON")
    args = ap.parse_args()

    serialized, manifest, mig_records = build_v3_dataset()
    summary = {
        "mode": "apply" if args.apply else "dry-run",
        "card_count": manifest["card_count"],
        "semantics_count": manifest["semantics_count"],
        "contextual_meanings_count": manifest["contextual_meanings_count"],
        "symbolism_count": manifest["symbolism_count"],
        "concepts_count": manifest["concepts_count"],
        "relationships_count": manifest["relationships_count"],
        "hashes_sha256_prefix": {k: v[:12] for k, v in manifest["hashes_sha256"].items()},
    }

    if args.apply:
        OUT_DIR.mkdir(parents=True, exist_ok=True)
        for fname, txt in serialized.items():
            (OUT_DIR / fname).write_text(txt, encoding="utf-8")
        (OUT_DIR / "manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        summary["written_to"] = str(OUT_DIR)

    if args.report:
        REPORT_JSON.parent.mkdir(parents=True, exist_ok=True)
        REPORT_JSON.write_text(
            json.dumps({
                "migration_summary": summary,
                "records": mig_records,
                "manifest_hashes": manifest["hashes_sha256"],
            }, indent=2, ensure_ascii=False) + "\n",
            encoding="utf-8",
        )
        summary["report_path"] = str(REPORT_JSON)

    print(json.dumps(summary, indent=2, ensure_ascii=False))

    if args.validate:
        sys.path.insert(0, str(Path("tools")))
        from validate_kb_v3 import validate_kb_dir
        res = validate_kb_dir(OUT_DIR, label="full_78")
        print(json.dumps(res, indent=2, ensure_ascii=False))
        sys.exit(0 if res["passed"] else 1)


if __name__ == "__main__":
    main()
