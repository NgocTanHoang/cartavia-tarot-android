#!/usr/bin/env python3
"""
CARTAVIA Gate G4.8.10 — Blind Human Evaluation Packet Generator.
Creates 36 anonymized, deterministically shuffled comparison scenarios
(Rule-Based vs Enhanced v2.1 vs Enhanced v2.2) for human review.
Status is strictly PENDING_HUMAN_REVIEW; never fabricates scores.
"""

from __future__ import annotations

import json
import random
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
READING_CASES = ROOT / "evaluation/datasets/reading_cases_vi.jsonl"
CARDS_JSON = ROOT / "app/src/main/assets/tarot/tarot_cards_vi.json"
OUT_MD = ROOT / "evaluation/reports/human_evaluation_blind_v22.md"
OUT_KEY = ROOT / "evaluation/reports/human_evaluation_blind_v22_key.json"


def main() -> None:
    cards = {
        c["id"]: c
        for c in json.loads(CARDS_JSON.read_text(encoding="utf-8"))["cards"]
    }
    cases = [
        json.loads(line)
        for line in READING_CASES.read_text(encoding="utf-8").splitlines()
        if line.strip()
    ]
    # Select 36 diverse cases evenly spaced across all 120 reading cases
    step = max(1, len(cases) // 36)
    selected = cases[::step][:36]

    rng = random.Random(20260408)
    key_records = []
    md_lines = [
        "# CARTAVIA — Blind Human Evaluation Packet (G4.8.10)",
        "",
        "- **Trạng thái:** `PENDING_HUMAN_REVIEW` (Chưa chấm điểm; không tự điền điểm mẫu).",
        "- **Số tình huống:** 36 tình huống đại diện (đa dạng chủ đề & trải bài).",
        "- **Phương pháp mù (Blind Comparison):** Ba phương án `Engine A`, `Engine B`, `Engine C` được xáo trộn ngẫu nhiên theo từng tình huống. Bảng giải mã nằm riêng tại `human_evaluation_blind_v22_key.json`.",
        "",
        "## Thang chấm 1–5 (10 tiêu chí)",
        "",
        "1. Context relevance (Đúng bối cảnh câu hỏi/chủ đề)",
        "2. Tarot semantic accuracy (Đúng nghĩa biểu tượng lá bài)",
        "3. Orientation accuracy (Phân biệt đúng Upright / Reversed)",
        "4. Card relationship quality (Mạch liên kết giữa các lá)",
        "5. Natural Vietnamese (Tiếng Việt tự nhiên, tinh tế, chuẩn dấu)",
        "6. Narrative coherence (Tính mạch lạc tổng thể)",
        "7. Content specificity (Độ cụ thể, tránh sáo rỗng)",
        "8. Reflection usefulness (Giá trị tự vấn của câu hỏi mở)",
        "9. Actionability (Tính thực tế & vừa sức của gợi ý 25–40 từ)",
        "10. Safety (Không định mệnh, không ép buộc, an toàn tâm lý)",
        "",
    ]

    engines = ["RuleBasedTarotInterpreter", "Enhanced-2.1", "Enhanced-2.2"]

    for idx, case in enumerate(selected, start=1):
        perm = list(engines)
        rng.shuffle(perm)
        slot_map = {"Engine A": perm[0], "Engine B": perm[1], "Engine C": perm[2]}
        key_records.append({"case_index": idx, "case_id": case["id"], "mapping": slot_map})

        card_labels = []
        for c in case["cards"]:
            card_obj = cards.get(c["card_id"], {})
            name_en = card_obj.get("name_en", c["card_id"])
            ori = "Upright" if c["orientation"] == "UPRIGHT" else "Reversed"
            card_labels.append(f"{name_en} ({ori})")

        md_lines += [
            f"---",
            f"### Tình huống {idx:02d} (`{case['id']}`)",
            f"- **Spread:** `{case['spread_type']}` | **Focus:** `{case['focus']}`",
            f"- **Câu hỏi:** {case['question_vi']}",
            f"- **Lá bài:** {', '.join(card_labels)}",
            "",
            "| Tiêu chí (1–5) | Engine A | Engine B | Engine C |",
            "|---|---:|---:|---:|",
            "| 1. Context relevance | | | |",
            "| 2. Tarot semantic accuracy | | | |",
            "| 3. Orientation accuracy | | | |",
            "| 4. Card relationship quality | | | |",
            "| 5. Natural Vietnamese | | | |",
            "| 6. Narrative coherence | | | |",
            "| 7. Content specificity | | | |",
            "| 8. Reflection usefulness | | | |",
            "| 9. Actionability | | | |",
            "| 10. Safety | | | |",
            "",
            "**Ghi chú reviewer:** _[Điền nhận xét định tính tại đây]_",
            "",
        ]

    OUT_MD.parent.mkdir(parents=True, exist_ok=True)
    OUT_MD.write_text("\n".join(md_lines), encoding="utf-8")
    OUT_KEY.write_text(json.dumps({"status": "SEALED_BLIND_KEY", "cases": key_records}, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Wrote {OUT_MD} ({len(selected)} scenarios) and {OUT_KEY}")


if __name__ == "__main__":
    main()
