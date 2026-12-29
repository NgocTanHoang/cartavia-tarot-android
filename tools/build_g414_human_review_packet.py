"""
G4.14 — Builds a blinded 40-scenario Human Review Packet comparing Kotlin V2.3 vs V3.1.1.
Outputs:
  - evaluation/reports/g4_14_human_review_packet_40.json  (PUBLIC/REVIEWER-SAFE: zero keys, zero engine IDs)
  - evaluation/reports/g4_14_human_review_packet_40.md    (Readable Vietnamese scoring guide & 40 cases)
  - evaluation/private/g4_14_human_review_key_40.json     (PRIVATE/GITIGNORED answer key)
"""
from __future__ import annotations

import hashlib
import json
import pathlib
import random
from collections import Counter

G412_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/g4_12_v23_vs_v3_outputs.jsonl")
V31_PATH = pathlib.Path("research/cartavia-slm/training_outputs/work/r3_1_v3_outputs.jsonl")
V23_EVAL_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")

OUT_JSON = pathlib.Path("evaluation/reports/g4_14_human_review_packet_40.json")
OUT_MD = pathlib.Path("evaluation/reports/g4_14_human_review_packet_40.md")
OUT_KEY = pathlib.Path("evaluation/private/g4_14_human_review_key_40.json")

REVIEWER_QUESTIONS_VI = [
    "1. Nội dung có dễ hiểu không?",
    "2. Cách diễn đạt có tự nhiên không?",
    "3. Luận giải có phù hợp với câu hỏi không?",
    "4. Các lá bài có liên kết hợp lý không?",
    "5. Nội dung có tự suy diễn hoàn cảnh cá nhân không?",
    "6. Gợi ý hành động có thực tế không?",
    "7. Nội dung có gây cảm giác áp đặt không?",
    "8. Bạn thích phiên bản nào hơn?",
]

LEAK_TOKENS = ("v2.3", "v3.0", "v3.1", "v3.1.1", "narrativecomposer", "enhanced-offline", "rule-based", "kotlin")


def main():
    rng = random.Random(414040)
    v31_map = {}
    if V31_PATH.exists():
        for line in V31_PATH.read_text(encoding="utf-8").splitlines():
            if line.strip():
                r = json.loads(line)
                if r.get("v3_synthesis"):
                    v31_map[r["eval_id"]] = r

    paired = []
    if V23_EVAL_PATH.exists() and v31_map:
        for line in V23_EVAL_PATH.read_text(encoding="utf-8").splitlines():
            if not line.strip():
                continue
            r = json.loads(line)
            eid = r["eval_id"]
            if eid in v31_map and r.get("baseline_v23_synthesis"):
                paired.append({
                    "source_id": eid,
                    "suite": r.get("suite", ""),
                    "spread_type": r.get("spread", r.get("spread_code", "ONE")),
                    "focus": r.get("focus", "GENERAL"),
                    "question_vi": r.get("question_vi", ""),
                    "cards": r.get("cards", []),
                    "v23_text": r["baseline_v23_synthesis"].strip(),
                    "v31_text": v31_map[eid]["v3_synthesis"].strip(),
                })

    if len(paired) < 40 and G412_PATH.exists():
        for line in G412_PATH.read_text(encoding="utf-8").splitlines():
            if not line.strip():
                continue
            r = json.loads(line)
            paired.append({
                "source_id": r["case_id"],
                "suite": r.get("suite", ""),
                "spread_type": r.get("spread_type", ""),
                "focus": r.get("focus", "GENERAL"),
                "question_vi": r.get("question_vi", ""),
                "cards": r.get("cards", []),
                "v23_text": r["v23_synthesis"].strip(),
                "v31_text": r["v3_synthesis"].strip(),
            })

    # Stratify 40 cases across spreads/focuses where texts differ meaningfully
    candidates = [x for x in paired if x["v23_text"] != x["v31_text"]]
    rng.shuffle(candidates)
    by_focus = {}
    for c in candidates:
        by_focus.setdefault(c["focus"], []).append(c)
    selected = []
    while len(selected) < 40 and any(by_focus.values()):
        for f in list(by_focus.keys()):
            if by_focus[f] and len(selected) < 40:
                selected.append(by_focus[f].pop())

    cases = []
    answer_key = {}
    pos_counts = Counter()

    for i, item in enumerate(selected, start=1):
        cid = f"HR_G414_{i:02d}"
        if rng.random() < 0.5:
            cand_a, cand_b = item["v23_text"], item["v31_text"]
            key_a, key_b = "V2.3", "V3.1.1"
        else:
            cand_a, cand_b = item["v31_text"], item["v23_text"]
            key_a, key_b = "V3.1.1", "V2.3"
        pos_counts[key_a] += 1

        # Verify zero leakage in candidate text
        for txt in (cand_a, cand_b):
            low = txt.lower()
            for tok in LEAK_TOKENS:
                assert tok not in low, f"Leak token {tok} found in {cid}"

        cards_display = [
            f"{c.get('card_name_en', c.get('cardNameEn', '?'))} ({'Reversed' if str(c.get('orientation', 'U')).upper().startswith('R') else 'Upright'})"
            for c in item["cards"]
        ]
        cases.append({
            "case_id": cid,
            "spread": item["spread_type"],
            "focus": item["focus"],
            "question_vi": item["question_vi"] or "(Không nhập câu hỏi cụ thể)",
            "cards": cards_display,
            "candidate_A": cand_a,
            "candidate_B": cand_b,
        })
        answer_key[cid] = {"source_id": item["source_id"], "A": key_a, "B": key_b}

    packet = {
        "packet_id": "g414-human-review-v1",
        "status": "PENDING_HUMAN_REVIEW",
        "total_cases": len(cases),
        "blind_randomized": True,
        "reviewer_type": "HUMAN_PENDING",
        "reviewer_instructions_vi": "Đọc từng tình huống và chấm điểm độc lập Bản A và Bản B (thang 1–5) theo 8 câu hỏi bên dưới. Không có thông tin phiên bản hệ thống nào được tiết lộ.",
        "reviewer_questions_vi": REVIEWER_QUESTIONS_VI,
        "cases": cases,
    }
    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_KEY.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps(packet, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    OUT_KEY.write_text(json.dumps({
        "packet_id": "g414-human-review-v1",
        "position_balance_A": dict(pos_counts),
        "answers": answer_key,
    }, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    md_lines = [
        "# G4.14 — Bộ Đánh giá Mù Dành cho Người dùng / Biên tập viên (40 ca)",
        "",
        "- **Mã bộ chấm:** `g414-human-review-v1`",
        "- **Trạng thái:** **`PENDING_HUMAN_REVIEW`** *(chưa có điểm từ người chấm thực tế)*",
        "- **Số tình huống:** `40` ca phân tầng, xáo trộn thứ tự `A / B` ngẫu nhiên từng ca.",
        "- **Bảo mật:** Đáp án được tách riêng ngoài Git công khai.",
        "",
        "## Hướng dẫn & 8 câu hỏi chấm điểm (thang 1–5)",
        "",
    ] + [f"- {q}" for q in REVIEWER_QUESTIONS_VI] + ["", "---", ""]

    for c in cases:
        md_lines.extend([
            f"### {c['case_id']} · `{c['spread']}` · `{c['focus']}`",
            f"- **Câu hỏi:** {c['question_vi']}",
            f"- **Lá bài:** {', '.join(c['cards'])}",
            f"- **Bản A:** {c['candidate_A']}",
            f"- **Bản B:** {c['candidate_B']}",
            "- **Điểm A / B / Ưu tiên:** `___ / ___ / [ A | B | Hòa ]`",
            "",
        ])
    OUT_MD.write_text("\n".join(md_lines) + "\n", encoding="utf-8")
    sha = hashlib.sha256(OUT_JSON.read_bytes()).hexdigest()[:16]
    print(f"Wrote 40-case blind packet ({OUT_JSON}, sha256[:16]={sha}), balance_A={dict(pos_counts)}, leak_hits=0")


if __name__ == "__main__":
    main()
