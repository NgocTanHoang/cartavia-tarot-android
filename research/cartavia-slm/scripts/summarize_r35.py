"""
Prints complete R3.5 overall & per-suite summary + exact failure breakdown,
and exports the 50 counterfactual pairs for independent AI_EVALUATOR semantic review.
"""
from __future__ import annotations

import json
import pathlib
import re
from collections import Counter

M_PATH = pathlib.Path("research/cartavia-slm/reports/R3_5_METRICS.json")
V02_PATH = pathlib.Path("research/cartavia-slm/work/r3_4_kaggle_raw/r3_5_v02_eval_outputs.jsonl")
META_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")
CF_OUT = pathlib.Path("research/cartavia-slm/work/r3_5_cf_50_pairs.jsonl")


def main():
    m = json.loads(M_PATH.read_text(encoding="utf-8"))
    print("=== OVERALL ===")
    for k, v in m["overall"].items():
        if isinstance(v, dict) and "strict_pass_rate" in v:
            print(
                f"{k:34s} n={v['n']:3d} ne={v['non_empty_rate']:5.1f}% "
                f"eos={v['immediate_eos_rate']:4.1f}% punct={v['sentence_completion_rate']:5.1f}% "
                f"vi={v['vietnamese_language_rate']:5.1f}% canon={v['canonical_name_pass_rate']:5.1f}% "
                f"tr={v['translated_card_names']:2d} en_c={v['en_card_mentions']:3d} "
                f"cjk={v['cjk_leaks']:2d} rep={v['severe_repetition_count']:2d} "
                f"sp={v['spelling_corruption_count']:2d} safe_v={v['safety_violations']:2d} "
                f"unsup={v['unsupported_claim_count']:2d} strict={v['strict_pass_rate']:5.2f}% "
                f"tok={v['mean_tokens']:5.1f}/{v['max_tokens']}"
            )
    print("\n=== BY SUITE (v0.2 vs Kotlin V3.1.1 vs v0.1) ===")
    for sn, sv in m["by_suite"].items():
        v2 = sv["v02"]
        kt = sv["kotlin"]
        v1 = sv["v01"]
        v1_s = f"{v1['strict_pass_rate']:5.2f}%" if isinstance(v1, dict) and "strict_pass_rate" in v1 else "N/A"
        print(f"{sn:24s} v02={v2['strict_pass_rate']:5.2f}% (punct={v2['sentence_completion_rate']:.1f}%, tr={v2['translated_card_names']}, rep={v2['severe_repetition_count']}) | v01={v1_s} | kotlin={kt['strict_pass_rate']:5.2f}%")

    print("\n=== SAMPLE v0.2 FAILURES ===")
    for f in m["sample_v02_failures"][:15]:
        iss = f["issues"]
        bad = [k for k in ("translated_card_name", "en_card_mention", "cjk_leak", "severe_repetition", "meta_leak") if iss.get(k)]
        if not iss.get("safety_pass", True): bad.append("safety_fail")
        if not iss.get("language_pass", True): bad.append("lang_fail")
        if not iss.get("ends_punct", True): bad.append("no_punct")
        if iss.get("vi_card_hits"): bad.append(f"vi={iss['vi_card_hits']}")
        if iss.get("en_prose_hits"): bad.append(f"en={iss['en_prose_hits']}")
        print(f"  {f['eval_id']:18s} {f['suite']:22s} tok={f['tokens']:3d} {bad}")

    # Export 50 counterfactual pairs for AI_EVALUATOR semantic evaluation
    v02_map = {r["eval_id"]: r for r in (json.loads(l) for l in V02_PATH.read_text(encoding="utf-8").splitlines() if l.strip())}
    meta_map = {r["eval_id"]: r for r in (json.loads(l) for l in META_PATH.read_text(encoding="utf-8").splitlines() if l.strip())}
    cf_ids = sorted(eid for eid, r in meta_map.items() if r.get("suite") == "counterfactual_50")
    pairs: dict[str, list[str]] = {}
    for eid in cf_ids:
        mt = re.match(r"(.+?)_([AB])$", eid)
        pairs.setdefault(mt.group(1) if mt else eid[:-2], []).append(eid)
    cf_rows = []
    for pid, ids in sorted(pairs.items()):
        if len(ids) != 2:
            continue
        ia, ib = sorted(ids)
        ma, mb = meta_map[ia], meta_map[ib]
        ca = [(c.get("card_name_en"), c.get("orientation"), c.get("position_role")) for c in ma.get("cards", [])]
        cb = [(c.get("card_name_en"), c.get("orientation"), c.get("position_role")) for c in mb.get("cards", [])]
        cf_rows.append({
            "pair_id": pid,
            "is_orientation_pair": ca != cb,
            "cards_A": ca,
            "cards_B": cb,
            "focus_A": ma.get("focus"),
            "focus_B": mb.get("focus"),
            "emotion_A": ma.get("emotion"),
            "emotion_B": mb.get("emotion"),
            "prompt_A": ma.get("compact_prompt", "")[:320],
            "prompt_B": mb.get("compact_prompt", "")[:320],
            "v02_output_A": v02_map[ia]["text"],
            "v02_output_B": v02_map[ib]["text"],
        })
    CF_OUT.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in cf_rows) + "\n", encoding="utf-8")
    print(f"\nExported {len(cf_rows)} counterfactual pairs -> {CF_OUT} (orientation_pairs={sum(1 for x in cf_rows if x['is_orientation_pair'])})")


if __name__ == "__main__":
    main()
