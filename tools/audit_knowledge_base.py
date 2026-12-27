#!/usr/bin/env python3
"""
CARTAVIA Gate G4.8.1 — Knowledge Base Coverage & Quality Audit Tool.

Audits all 14 JSON datasets under app/src/main/assets/tarot/ and outputs:
  - evaluation/reports/kb_coverage_audit.json
  - evaluation/reports/kb_coverage_audit.md

Does NOT inflate counts by multiplying shared generic items across 78 cards.
"""

from __future__ import annotations

import json
import re
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets" / "tarot"
REPORTS_DIR = ROOT / "evaluation" / "reports"
STAGING_FILE = ROOT / "evaluation" / "staging_corpus" / "expanded_editorial_corpus_vi.json"


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def normalize_vi(text: str) -> str:
    text = unicodedata.normalize("NFC", text.strip().lower())
    text = re.sub(r"\s+", " ", text)
    return text


def token_set(text: str) -> set[str]:
    norm = re.sub(r"[^\w\s]", " ", normalize_vi(text))
    return {t for t in norm.split() if len(t) > 1}


def jaccard(a: set[str], b: set[str]) -> float:
    if not a or not b:
        return 0.0
    return len(a & b) / len(a | b)


def find_duplicates(items: list[dict[str, Any]], text_key: str = "text_vi") -> tuple[list[dict], list[dict]]:
    seen_norm: dict[str, str] = {}
    lexical_dups: list[dict] = []
    semantic_dups: list[dict] = []

    tokens_cache: list[tuple[str, set[str], str]] = []
    for item in items:
        item_id = str(item.get("id", "<missing-id>"))
        raw_text = str(item.get(text_key, ""))
        norm = normalize_vi(raw_text)
        if norm in seen_norm:
            lexical_dups.append({"id_a": seen_norm[norm], "id_b": item_id, "text": raw_text})
        else:
            seen_norm[norm] = item_id
        tset = token_set(raw_text)
        for prev_id, prev_tset, prev_text in tokens_cache:
            sim = jaccard(tset, prev_tset)
            if sim >= 0.72 and normalize_vi(prev_text) != norm:
                semantic_dups.append({
                    "id_a": prev_id,
                    "id_b": item_id,
                    "similarity": round(sim, 3),
                    "text_a": prev_text,
                    "text_b": raw_text,
                })
        tokens_cache.append((item_id, tset, raw_text))
    return lexical_dups, semantic_dups


def main() -> None:
    REPORTS_DIR.mkdir(parents=True, exist_ok=True)

    cards_data = load_json(ASSETS_DIR / "tarot_cards_vi.json")
    cards: list[dict] = cards_data if isinstance(cards_data, list) else cards_data.get("cards", [])
    card_ids = {c["id"] for c in cards if "id" in c}

    spreads_data = load_json(ASSETS_DIR / "spreads.json")
    spreads = spreads_data.get("spreads", [])
    spread_positions = sorted({
        slot["slot_role"].upper()
        for sp in spreads
        for slot in sp.get("slots", [])
        if "slot_role" in slot
    })

    scenarios_data = load_json(ASSETS_DIR / "scenarios.json")
    scenarios = scenarios_data.get("scenarios", [])
    scenario_ids = {s["id"] for s in scenarios if "id" in s}

    combinations_data = load_json(ASSETS_DIR / "combinations.json")
    concepts_data = load_json(ASSETS_DIR / "concepts.json")
    concepts = concepts_data.get("concepts", [])
    concept_ids = {c["id"] for c in concepts if "id" in c}

    rel_data = load_json(ASSETS_DIR / "card_relationships.json")
    card_concepts = rel_data.get("card_concepts", [])
    explicit_rels = rel_data.get("explicit_relationships", rel_data.get("relationships", []))

    fragments_data = load_json(ASSETS_DIR / "narrative_fragments_vi.json")
    fragments = fragments_data.get("fragments", [])

    prompts_data = load_json(ASSETS_DIR / "reflection_prompts_vi.json")
    prompts = prompts_data.get("prompts", [])

    actions_data = load_json(ASSETS_DIR / "suggested_actions_vi.json")
    actions = actions_data.get("actions", [])

    transitions_data = load_json(ASSETS_DIR / "transitions_vi.json")
    templates_data = load_json(ASSETS_DIR / "templates_vi.json")

    intent_data = load_json(ASSETS_DIR / "intent_keywords_vi.json")
    emotion_data = load_json(ASSETS_DIR / "emotion_keywords_vi.json")
    question_data = load_json(ASSETS_DIR / "question_patterns_vi.json")

    intents = list(intent_data.get("intent_keywords", {}).keys())
    emotions = list(emotion_data.get("emotion_keywords", {}).keys())

    # 1 & 2. Card IDs + Upright/Reversed coverage
    cards_with_upright = 0
    cards_with_reversed = 0
    cards_missing_domains: list[str] = []
    cards_missing_positions: list[str] = []
    for c in cards:
        cid = c.get("id", "<unknown>")
        up = c.get("upright", {})
        rev = c.get("reversed", {})
        if up and up.get("core_meaning_variants"):
            cards_with_upright += 1
        if rev and rev.get("core_meaning_variants"):
            cards_with_reversed += 1
        if not c.get("domains"):
            cards_missing_domains.append(cid)
        if not c.get("position_nuances"):
            cards_missing_positions.append(cid)

    # Knowledge Graph validation
    kg_upright_covered: set[str] = set()
    kg_reversed_covered: set[str] = set()
    invalid_kg_refs: list[dict] = []

    for cc in card_concepts:
        cid = cc.get("card_id", "")
        if cid not in card_ids:
            invalid_kg_refs.append({"type": "unknown_card_in_card_concepts", "card_id": cid})
            continue
        up_c = cc.get("upright_concepts", [])
        rev_c = cc.get("reversed_concepts", [])
        if up_c:
            kg_upright_covered.add(cid)
        if rev_c:
            kg_reversed_covered.add(cid)
        for con in up_c + rev_c:
            if con not in concept_ids:
                invalid_kg_refs.append({"type": "unknown_concept_in_card_concepts", "card_id": cid, "concept": con})

    for rel in explicit_rels:
        a = rel.get("source_id") or rel.get("card_a") or rel.get("source_card_id") or ""
        b = rel.get("target_id") or rel.get("card_b") or rel.get("target_card_id") or ""
        if a not in card_ids or b not in card_ids:
            invalid_kg_refs.append({"type": "unknown_card_in_explicit_rel", "rel": rel})
        elif a == b:
            invalid_kg_refs.append({"type": "self_loop_in_explicit_rel", "rel": rel})

    for c in concepts:
        for r in c.get("related", []):
            if r not in concept_ids:
                invalid_kg_refs.append({"type": "unknown_related_concept", "concept": c["id"], "related": r})

    # 3-8. Coverage of fragments, prompts, actions
    focus_values = ["GENERAL", "LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH"]
    focus_coverage = {f: {"fragments": 0, "prompts": 0, "actions": 0} for f in focus_values}
    position_coverage = {p: 0 for p in spread_positions}
    intent_coverage = {i: 0 for i in intents}
    scenario_coverage = {s: 0 for s in scenario_ids}
    emotion_coverage = {e: 0 for e in emotions}

    missing_metadata: list[dict] = []
    unapproved_items: list[dict] = []
    review_status_counts = Counter()

    def inspect_corpus(items: list[dict], kind: str, required_keys: list[str]) -> None:
        for item in items:
            iid = item.get("id", "<missing>")
            for k in required_keys:
                if k not in item or item[k] in (None, "", []):
                    missing_metadata.append({"kind": kind, "id": iid, "missing_field": k})
            status = item.get("review_status", "MISSING_STATUS")
            review_status_counts[f"{kind}:{status}"] += 1
            if status != "APPROVED":
                unapproved_items.append({"kind": kind, "id": iid, "review_status": status})

    inspect_corpus(fragments, "fragment", ["id", "concepts", "focus", "position", "text_vi", "version", "review_status"])
    inspect_corpus(prompts, "prompt", ["id", "concepts", "focus", "text_vi"])
    inspect_corpus(actions, "action", ["id", "concepts", "focus", "text_vi"])

    for frag in fragments:
        for f in frag.get("focus", []):
            if f in focus_coverage:
                focus_coverage[f]["fragments"] += 1
        for p in frag.get("position", []):
            if p.upper() in position_coverage:
                position_coverage[p.upper()] += 1
        for i in frag.get("intent", []):
            if i in intent_coverage:
                intent_coverage[i] += 1
        for s in frag.get("scenarios", []):
            if s in scenario_coverage:
                scenario_coverage[s] += 1
        for e in frag.get("emotions", []):
            if e in emotion_coverage:
                emotion_coverage[e] += 1

    for pr in prompts:
        for f in pr.get("focus", []):
            if f in focus_coverage:
                focus_coverage[f]["prompts"] += 1

    for ac in actions:
        for f in ac.get("focus", []):
            if f in focus_coverage:
                focus_coverage[f]["actions"] += 1

    # 9 & 10. Duplicates
    frag_lex_dups, frag_sem_dups = find_duplicates(fragments)
    prm_lex_dups, prm_sem_dups = find_duplicates(prompts)
    act_lex_dups, act_sem_dups = find_duplicates(actions)

    # Transitions count (unique strings, not inflated)
    transition_count = sum(
        len(v) for k, v in transitions_data.items() if isinstance(v, list)
    )

    staging_summary = None
    if STAGING_FILE.exists():
        st = load_json(STAGING_FILE)
        staging_summary = {
            "fragments": len(st.get("fragments", [])),
            "prompts": len(st.get("prompts", [])),
            "actions": len(st.get("actions", [])),
            "review_statuses": dict(Counter(
                item.get("review_status", "MISSING")
                for grp in ("fragments", "prompts", "actions")
                for item in st.get(grp, [])
            )),
        }

    report = {
        "cards": {
            "total_cards": len(cards),
            "unique_card_ids": len(card_ids),
            "cards_with_upright_variants": cards_with_upright,
            "cards_with_reversed_variants": cards_with_reversed,
            "cards_missing_domains": cards_missing_domains,
            "cards_missing_position_nuances": cards_missing_positions,
        },
        "knowledge_graph": {
            "controlled_concepts_count": len(concepts),
            "kg_upright_cards_covered": len(kg_upright_covered),
            "kg_reversed_cards_covered": len(kg_reversed_covered),
            "explicit_card_relationships_count": len(explicit_rels),
            "invalid_references_count": len(invalid_kg_refs),
            "invalid_references": invalid_kg_refs,
        },
        "corpus_counts": {
            "spreads": len(spreads),
            "scenarios": len(scenarios),
            "intents": len(intents),
            "emotions": len(emotions),
            "narrative_fragments": len(fragments),
            "reflection_prompts": len(prompts),
            "suggested_actions": len(actions),
            "transitions_total": transition_count,
            "combination_rules": len(combinations_data.get("archetypal_pairings", [])) + len(combinations_data.get("elemental_interactions", [])),
        },
        "coverage": {
            "by_focus": focus_coverage,
            "by_spread_position_fragments": position_coverage,
            "by_intent_fragments": intent_coverage,
            "by_scenario_fragments": scenario_coverage,
            "by_emotion_fragments": emotion_coverage,
        },
        "quality_checks": {
            "lexical_duplicates": {
                "fragments": frag_lex_dups,
                "prompts": prm_lex_dups,
                "actions": act_lex_dups,
            },
            "semantic_near_duplicates": {
                "fragments": frag_sem_dups,
                "prompts": prm_sem_dups,
                "actions": act_sem_dups,
            },
            "missing_metadata_count": len(missing_metadata),
            "missing_metadata": missing_metadata[:50],
            "review_status_breakdown": dict(review_status_counts),
            "unapproved_in_production_count": len(unapproved_items),
        },
        "staging_corpus": staging_summary,
    }

    json_out = REPORTS_DIR / "kb_coverage_audit.json"
    json_out.write_text(json.dumps(report, ensure_ascii=False, indent=2, sort_keys=True), encoding="utf-8")

    # Markdown report
    md_lines = [
        "# CARTAVIA — Knowledge Base Coverage Audit (G4.8.1)",
        "",
        "## 1. Tổng quan Kho Tri thức Production (`app/src/main/assets/tarot/`)",
        "",
        f"- **Tổng số lá bài:** {len(cards)} (unique IDs: {len(card_ids)})",
        f"- **Upright variants:** {cards_with_upright}/78 | **Reversed variants:** {cards_with_reversed}/78",
        f"- **Controlled Concepts:** {len(concepts)}",
        f"- **Knowledge Graph Upright / Reversed:** {len(kg_upright_covered)}/78 | {len(kg_reversed_covered)}/78",
        f"- **Explicit Card Relationships:** {len(explicit_rels)}",
        f"- **Spreads:** {len(spreads)} | **Scenarios:** {len(scenarios)} | **Intents:** {len(intents)} | **Emotions:** {len(emotions)}",
        f"- **Narrative Fragments:** {len(fragments)}",
        f"- **Reflection Prompts:** {len(prompts)}",
        f"- **Suggested Actions:** {len(actions)}",
        f"- **Transitions:** {transition_count}",
        "",
        "## 2. Coverage theo ReadingFocus",
        "",
        "| ReadingFocus | Fragments | Reflection Prompts | Suggested Actions |",
        "|---|---:|---:|---:|",
    ]
    for f, counts in focus_coverage.items():
        md_lines.append(f"| `{f}` | {counts['fragments']} | {counts['prompts']} | {counts['actions']} |")

    md_lines += [
        "",
        "## 3. Coverage theo Spread Position (Fragments)",
        "",
        "| Position | Fragments |",
        "|---|---:|",
    ]
    for p, cnt in position_coverage.items():
        md_lines.append(f"| `{p}` | {cnt} |")

    md_lines += [
        "",
        "## 4. Coverage theo Intent & Scenario (Fragments)",
        "",
        f"- **Intents có fragment trực tiếp:** {sum(1 for v in intent_coverage.values() if v > 0)}/{len(intents)}",
        f"- **Scenarios có fragment trực tiếp:** {sum(1 for v in scenario_coverage.values() if v > 0)}/{len(scenarios)}",
        f"- **Emotions có fragment trực tiếp:** {sum(1 for v in emotion_coverage.values() if v > 0)}/{len(emotions)}",
        "",
        "## 5. Kiểm tra Chất lượng & Trùng lặp",
        "",
        f"- **Trùng lặp từ vựng (Lexical Duplicates):** fragments={len(frag_lex_dups)}, prompts={len(prm_lex_dups)}, actions={len(act_lex_dups)}",
        f"- **Trùng lặp ngữ nghĩa gần (Jaccard >= 0.72):** fragments={len(frag_sem_dups)}, prompts={len(prm_sem_dups)}, actions={len(act_sem_dups)}",
        f"- **Thiếu metadata bắt buộc:** {len(missing_metadata)}",
        f"- **Quan hệ tri thức không hợp lệ:** {len(invalid_kg_refs)}",
        f"- **Mục chưa gắn `review_status == APPROVED` trong production:** {len(unapproved_items)}",
    ]
    if staging_summary:
        md_lines += [
            "",
            "## 6. Staging Corpus (Chờ duyệt biên tập — Chưa đưa vào Production)",
            "",
            f"- **Fragments:** {staging_summary['fragments']} | **Prompts:** {staging_summary['prompts']} | **Actions:** {staging_summary['actions']}",
            f"- **Trạng thái:** `{staging_summary['review_statuses']}`",
        ]

    md_out = REPORTS_DIR / "kb_coverage_audit.md"
    md_out.write_text("\n".join(md_lines) + "\n", encoding="utf-8")
    print(f"Wrote {json_out} and {md_out}")
    print(json.dumps({
        "concepts": len(concepts),
        "explicit_rels": len(explicit_rels),
        "fragments": len(fragments),
        "prompts": len(prompts),
        "actions": len(actions),
        "transitions": transition_count,
        "invalid_kg_refs": len(invalid_kg_refs),
        "missing_metadata": len(missing_metadata),
        "unapproved_in_prod": len(unapproved_items),
    }, ensure_ascii=False))


if __name__ == "__main__":
    main()
