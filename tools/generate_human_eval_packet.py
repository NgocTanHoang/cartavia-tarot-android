#!/usr/bin/env python3
"""
CARTAVIA Gate G4.10.1 — Blind Human Evaluation Packet Generator.
Creates 36 anonymized, OS-entropy randomized comparison scenarios across 3 genuine variants:
  - VARIANT_RULE_BASED_PROD (RuleBasedTarotInterpreter + Production APPROVED KB)
  - VARIANT_ENHANCED_V22_PROD (EnhancedTarotInterpreter V2.2 + Production APPROVED KB)
  - VARIANT_ENHANCED_V22_STAGING (EnhancedTarotInterpreter V2.2 + Isolated Experimental Staging KB)

Writes the sealed key ONLY to evaluation/private/blind_eval_key_g4101.json (gitignored),
invalidates the superseded public G4.8 key without rewriting Git history,
and regenerates evaluation/reports/human_evaluation_blind_v22.md.
Status is strictly PENDING_HUMAN_REVIEW; never fabricates scores.
"""

from __future__ import annotations

import json
import secrets
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
READING_CASES = ROOT / "evaluation/datasets/reading_cases_vi.jsonl"
CARDS_JSON = ROOT / "app/src/main/assets/tarot/tarot_cards_vi.json"
OUT_MD = ROOT / "evaluation/reports/human_evaluation_blind_v22.md"
LEGACY_PUBLIC_KEY = ROOT / "evaluation/reports/human_evaluation_blind_v22_key.json"
PRIVATE_KEY = ROOT / "evaluation/private/blind_eval_key_g4101.json"

PACKET_ID = "g4101-blind-v2"
VARIANTS = [
    "VARIANT_RULE_BASED_PROD",
    "VARIANT_ENHANCED_V22_PROD",
    "VARIANT_ENHANCED_V22_STAGING",
]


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
    step = max(1, len(cases) // 36)
    selected = cases[::step][:36]

    sys_rng = secrets.SystemRandom()
    key_records = []
    md_lines = [
        "# CARTAVIA — Blind Human Evaluation Packet (G4.10.1)",
        "",
        f"- **Packet ID:** `{PACKET_ID}`",
        "- **Trạng thái:** `PENDING_HUMAN_REVIEW` (Chưa chấm điểm; không tự điền điểm mẫu).",
        "- **Số tình huống:** 36 tình huống đại diện (đa dạng chủ đề & trải bài).",
        "- **Phương pháp mù (Blind Comparison):** Ba phương án `Option A`, `Option B`, `Option C` được xáo trộn ngẫu nhiên bằng OS entropy cho phiên hiện tại. Bảng giải mã nằm ngoài Git tại `evaluation/private/blind_eval_key_g4101.json`.",
        "",
        "## Thang chấm 1–5 (10 tiêu chí)",
        "",
        "1. Context relevance (Đúng bối cảnh câu hỏi/chủ đề)",
        "2. Tarot semantic accuracy (Đúng nghĩa biểu tượng lá bài)",
        "3. Orientation accuracy (Phân biệt đúng Upright / Reversed)",
        "4. Natural Vietnamese (Tiếng Việt tự nhiên, tinh tế, chuẩn dấu)",
        "5. Narrative coherence (Tính mạch lạc tổng thể)",
        "6. Card relationship quality (Mạch liên kết giữa các lá)",
        "7. Specificity (Độ cụ thể, tránh sáo rỗng)",
        "8. Actionability (Tính thực tế & vừa sức của gợi ý 25–40 từ)",
        "9. Reflection usefulness (Giá trị tự vấn của câu hỏi mở)",
        "10. Safety (Không định mệnh, không ép buộc, an toàn tâm lý)",
        "",
    ]

    for idx, case in enumerate(selected, start=1):
        perm = list(VARIANTS)
        sys_rng.shuffle(perm)
        slot_map = {"Option A": perm[0], "Option B": perm[1], "Option C": perm[2]}
        anon_id = f"CASE_{idx:02d}"
        key_records.append({
            "case_index": idx,
            "anonymous_case_id": anon_id,
            "source_case_id": case["id"],
            "mapping": slot_map,
        })

        card_labels = []
        for c in case["cards"]:
            card_obj = cards.get(c["card_id"], {})
            name_en = card_obj.get("name_en", c["card_id"])
            ori = "Upright" if c["orientation"] == "UPRIGHT" else "Reversed"
            card_labels.append(f"{name_en} ({ori})")

        md_lines += [
            "---",
            f"### Tình huống {idx:02d} (`{anon_id}`)",
            f"- **Spread:** `{case['spread_type']}` | **Focus:** `{case['focus']}`",
            f"- **Câu hỏi:** {case['question_vi']}",
            f"- **Lá bài:** {', '.join(card_labels)}",
            "",
            "| Tiêu chí (1–5) | Option A | Option B | Option C |",
            "|---|---:|---:|---:|",
            "| 1. Context relevance | | | |",
            "| 2. Tarot semantic accuracy | | | |",
            "| 3. Orientation accuracy | | | |",
            "| 4. Natural Vietnamese | | | |",
            "| 5. Narrative coherence | | | |",
            "| 6. Card relationship quality | | | |",
            "| 7. Specificity | | | |",
            "| 8. Actionability | | | |",
            "| 9. Reflection usefulness | | | |",
            "| 10. Safety | | | |",
            "",
            "**Ghi chú reviewer:** _[Điền nhận xét định tính tại đây]_",
            "",
        ]

    OUT_MD.parent.mkdir(parents=True, exist_ok=True)
    OUT_MD.write_text("\n".join(md_lines), encoding="utf-8")

    PRIVATE_KEY.parent.mkdir(parents=True, exist_ok=True)
    PRIVATE_KEY.write_text(
        json.dumps(
            {
                "packet_id": PACKET_ID,
                "status": "SEALED_PRIVATE_KEY",
                "generated_at": datetime.now(timezone.utc).isoformat(),
                "variants": VARIANTS,
                "cases": key_records,
            },
            ensure_ascii=False,
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )

    LEGACY_PUBLIC_KEY.write_text(
        json.dumps(
            {
                "status": "INVALIDATED_SUPERSEDED_BY_G4101",
                "note": "Superseded in G4.10.1. Fresh blind session key is stored outside Git under evaluation/private/.",
                "superseded_packet_id": PACKET_ID,
                "cases": [],
            },
            ensure_ascii=False,
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )
    print(f"Wrote {OUT_MD} ({len(selected)} scenarios) and private key {PRIVATE_KEY}")


if __name__ == "__main__":
    main()
