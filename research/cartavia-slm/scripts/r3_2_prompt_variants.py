"""
R3.2.3 — Card-Name-Free Compact Prompt Variants (P1 / P2 / P3)
Generates 3 strictly aligned prompt representations for identical semantic cases:
  P1: Existing CompactPlanSerializer output (contains card names)
  P2: Semantic-Only (card names stripped; retains focus/intent/emotion/spread/roles/core meanings)
  P3: Structured Narrative Plan (compact JSON pre-reasoned observation/context/tension/direction/tone)
"""
import json, pathlib, re

EVAL_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")
CARDS_PATH = pathlib.Path("app/src/main/assets/tarot/tarot_cards_vi.json")
OUT_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/r3_2_ablation_prompts_60.jsonl")

cards_raw = json.loads(CARDS_PATH.read_text(encoding="utf-8"))
cards_list = cards_raw.get("cards", cards_raw) if isinstance(cards_raw, dict) else cards_raw

strip_names = []
for c in cards_list:
    for k in ("name_en", "card_name_en", "name_vi", "card_name_vi"):
        v = (c.get(k) or "").strip()
        if v and len(v) >= 4:
            strip_names.append(v)
strip_names.extend(["Giáo Hoàng", "Nữ Tu Tối Cao", "Kẻ Khờ", "Người Treo Ngược", "Tòa Tháp", "Ẩn Sĩ", "Cỗ Xe", "Người Tình"])
strip_names = sorted(set(strip_names), key=len, reverse=True)
STRIP_RE = re.compile("|".join(rf"(?<!\w){re.escape(n)}(?!\w)" for n in strip_names), re.I)

def strip_card_names(text: str) -> str:
    cleaned = STRIP_RE.sub("lá bài này", text)
    return re.sub(r"\s+", " ", cleaned).strip()

def parse_p1(prompt: str) -> dict:
    out = {"slots": []}
    for line in prompt.splitlines():
        if ":" not in line:
            continue
        k, v = line.split(":", 1)
        k, v = k.strip(), v.strip()
        if k in ("ONE", "P", "N", "F", "S", "C", "A", "M", "B", "SP"):
            parts = v.split("|")
            if len(parts) >= 3:
                out["slots"].append({"role": k, "ori": parts[1].strip(), "meaning": strip_card_names(parts[2].strip())})
        else:
            out[k.lower()] = strip_card_names(v)
    return out

def to_p2_semantic_only(p1: str) -> str:
    parsed = parse_p1(p1)
    lines = [
        "TASK:VI_SYNTHESIS_NO_CARD_NAMES",
        f"FOCUS:{parsed.get('focus', 'GENERAL')}",
        f"INTENT:{parsed.get('intent', 'UNKNOWN')}",
        f"EMOTION:{parsed.get('emotion', 'CALM')}",
        f"SPREAD:{parsed.get('spread', 'ONE')}",
    ]
    for s in parsed["slots"]:
        ori_label = "REVERSED" if s["ori"].upper().startswith("R") else "UPRIGHT"
        lines.append(f"{s['role']}|{ori_label}|{s['meaning']}")
    if parsed.get("theme"):
        lines.append(f"THEME:{parsed['theme']}")
    lines.append("RULE:Pure Vietnamese; DO NOT mention any Tarot card names; non-fatalistic, supportive; no medical/legal/financial advice.")
    lines.append("OUTPUT:SHORT_VI_PARAGRAPH")
    return "\n".join(lines)

def to_p3_narrative_plan(p1: str) -> str:
    parsed = parse_p1(p1)
    slots = parsed["slots"]
    has_rev = any(s["ori"].upper().startswith("R") for s in slots)
    payload = {
        "focus": parsed.get("focus", "GENERAL"),
        "spread": parsed.get("spread", "ONE"),
        "emotion": parsed.get("emotion", "CALM"),
        "central_observation": slots[0]["meaning"] if slots else "",
        "tension": slots[1]["meaning"] if len(slots) >= 2 else ("Cần rà soát lại kỳ vọng và nhịp bên trong" if has_rev else ""),
        "possible_direction": slots[2]["meaning"] if len(slots) >= 3 else "Điều chỉnh vừa sức và giữ quan sát bình tĩnh",
        "tone": parsed.get("tone", "CALM"),
    }
    return json.dumps(payload, ensure_ascii=False)

def main():
    rows = [json.loads(l) for l in EVAL_PATH.read_text(encoding="utf-8").splitlines() if l.strip()]
    gen = [r for r in rows if r["suite"] == "generalization_150"][:40]
    cf = [r for r in rows if r["suite"] == "counterfactual_50"][:20]
    selected = gen + cf
    out = []
    for r in selected:
        p1 = r["compact_prompt"]
        p2 = to_p2_semantic_only(p1)
        p3 = to_p3_narrative_plan(p1)
        out.append({
            "eval_id": r["eval_id"],
            "suite": r["suite"],
            "cards": r.get("cards", []),
            "P1_existing": p1,
            "P2_semantic_only": p2,
            "P3_narrative_plan": p3,
            "p2_char_len": len(p2),
            "p3_char_len": len(p3),
        })
    OUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    OUT_PATH.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in out) + "\n", encoding="utf-8")
    print(f"Wrote {len(out)} stratified P1/P2/P3 ablation prompts to {OUT_PATH}")
    print(f"Max P2 chars={max(x['p2_char_len'] for x in out)}, Max P3 chars={max(x['p3_char_len'] for x in out)}")

if __name__ == "__main__":
    main()
