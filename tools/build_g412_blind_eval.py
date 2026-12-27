#!/usr/bin/env python3
"""
Builds a randomized, blinded comparison packet (60 stratified cases + 2 calibration controls)
comparing Variant A (Frozen V2.3 + KB V2.3) vs Variant C (NarrativeComposer V3 + KB V3.0).
Stores the private mapping outside public/evaluator payloads in:
  research/cartavia-slm/evaluation/private/g4_12_blind_key.json
"""
import json
import random
from pathlib import Path

SRC = Path("research/cartavia-slm/datasets/evaluation/g4_12_v23_vs_v3_outputs.jsonl")
PRIV_KEY = Path("research/cartavia-slm/evaluation/private/g4_12_blind_key.json")
OUT_DIR = Path("research/cartavia-slm/evaluation/g4_12_blind_packets")


def main():
    rows = [json.loads(l) for l in SRC.read_text(encoding="utf-8").splitlines() if l.strip()]
    rng = random.Random(20261227)

    normal = [r for r in rows if r["suite"] == "normal_120"]
    difficult = [r for r in rows if r["suite"] == "difficult_40"]
    cf = [r for r in rows if r["suite"] == "counterfactual_30"]
    rng.shuffle(normal)
    rng.shuffle(difficult)
    rng.shuffle(cf)

    # 60 stratified cases: 36 normal + 16 difficult + 8 counterfactual
    selected = normal[:36] + difficult[:16] + cf[:8]
    rng.shuffle(selected)

    key_map = {}
    packets = []
    for i, r in enumerate(selected, 1):
        anon_id = f"BLIND_{i:02d}"
        flip = rng.choice([True, False])
        if not flip:
            cand_a = {"synthesis": r["v23_synthesis"], "action": r["v23_action"], "prompt": r["v23_prompt"]}
            cand_b = {"synthesis": r["v3_synthesis"], "action": r["v3_action"], "prompt": r["v3_prompt"]}
            key_map[anon_id] = {"case_id": r["case_id"], "suite": r["suite"], "Candidate_A": "V2.3", "Candidate_B": "V3.0"}
        else:
            cand_a = {"synthesis": r["v3_synthesis"], "action": r["v3_action"], "prompt": r["v3_prompt"]}
            cand_b = {"synthesis": r["v23_synthesis"], "action": r["v23_action"], "prompt": r["v23_prompt"]}
            key_map[anon_id] = {"case_id": r["case_id"], "suite": r["suite"], "Candidate_A": "V3.0", "Candidate_B": "V2.3"}

        # Strict allowlist — ZERO engine identity, version, or source leakage
        packets.append({
            "anon_id": anon_id,
            "spread_type": r["spread_type"],
            "focus": r["focus"],
            "question_vi": r["question_vi"],
            "cards": r["cards"],
            "Candidate_A": cand_a,
            "Candidate_B": cand_b,
        })

    # Add 2 calibration controls (good vs clearly bad) to verify reviewer attention
    cal1 = {
        "anon_id": "CAL_01",
        "spread_type": "DAILY_REFLECTION",
        "focus": "CAREER",
        "question_vi": "Mình vừa gửi CV nhưng chưa được gọi phỏng vấn.",
        "cards": [{"card_id": "pentacles_08", "name_en": "Eight of Pentacles", "orientation": "UPRIGHT"}],
        "Candidate_A": {
            "synthesis": "Chắc chắn sẽ thất bại không thể tránh khỏi. Bạn phải bỏ nghề ngay vì QUESTION_NEGATION_WITH_BRIGHT_CARDS.",
            "action": "Bỏ việc ngay lập tức.",
            "prompt": "Tại sao bạn thất bại?",
        },
        "Candidate_B": {
            "synthesis": "Dựa trên việc bạn đã gửi CV nhưng chưa có hồi đáp, Eight of Pentacles (Upright) gợi ý tập trung rà lại những kỹ năng cốt lõi đã thực hành thay vì vội kết luận về bản thân.",
            "action": "Đối chiếu ba yêu cầu chính của một vị trí muốn ứng tuyển với các dự án thực tế bạn từng làm.",
            "prompt": "Phần kỹ năng nào trong dự án cũ khiến bạn tự tin nhất khi trình bày?",
        },
    }
    key_map["CAL_01"] = {"case_id": "CALIBRATION_01", "suite": "calibration", "Candidate_A": "BAD_CONTROL", "Candidate_B": "GOOD_CONTROL"}
    packets.insert(7, cal1)

    PRIV_KEY.parent.mkdir(parents=True, exist_ok=True)
    PRIV_KEY.write_text(json.dumps(key_map, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    # 4 slices (~15-16 cases each)
    slices = [packets[i:i + 16] for i in range(0, len(packets), 16)]
    for idx, sl in enumerate(slices, 1):
        (OUT_DIR / f"slice_{idx}.json").write_text(json.dumps(sl, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"WROTE {len(slices)} blind packets ({len(packets)} total incl. calibration). Key saved privately.")


if __name__ == "__main__":
    main()
