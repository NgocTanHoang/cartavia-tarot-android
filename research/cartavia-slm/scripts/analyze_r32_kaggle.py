"""
R3.2.7 — Rigorous Statistical & Strict Validator Analysis of Kaggle R3.2 Outputs.
Reads raw downloaded artifacts from research/cartavia-slm/work/r3_2_kaggle_raw/
and compares matched samples across:
  - Zero-shot ablation: P1_greedy, P2_semantic_greedy, P2_semantic_temp03, P3_narrative_greedy, P3_narrative_temp03 (n=60 each)
  - Mini-train arms: P2_NO_CARD_NAME vs P3_NARRATIVE_PLAN (n=90 each: 60 ablation + 30 clean_room_val)
  - Historical baseline: Cartavia-270M-VI-v0.1 (matched on the exact 60 ablation eval_ids)

Also inspects:
  - Strict validator pass rate (no double counting)
  - Card-name-free enforcement (ANY EN or VI Tarot card name in P2/P3 outputs is flagged)
  - Translated card names (hard failure)
  - CJK / Chinese leakage, malformed ASCII-in-Vietnamese tokens
  - Immediate EOS, empty, truncated, repetition, safety violations
  - Counterfactual semantic variation & orientation cues on matched pairs
  - Paired bootstrap 95% CIs for strict_pass_rate and token count
"""
from __future__ import annotations

import hashlib
import json
import math
import pathlib
import random
import re
import sys
from collections import Counter

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))

from eval_r3_1_pilot import build_card_lookups
from r2_4_grounding_validator import validate_synthesis_structured

RAW_DIR = pathlib.Path("research/cartavia-slm/work/r3_2_kaggle_raw")
SUMMARY_PATH = RAW_DIR / "r3_2_kaggle_summary.json"
ABLATION_PATH = RAW_DIR / "r3_2_ablation_outputs.jsonl"
ARM_PATH = RAW_DIR / "r3_2_arm_outputs.jsonl"
LOG_PATH = RAW_DIR / "cartavia-r3-2-prompt-ablation-minitrain-private.log"

V01_EVAL_PATH = pathlib.Path("research/cartavia-slm/training_outputs/work/r3_1_eval_outputs.jsonl")
CF_SUITE_PATH = pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl")
OUT_JSON = pathlib.Path("research/cartavia-slm/reports/R3_2_7_METRICS.json")

CJK_RE = re.compile(r"[\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af]")
VI_DIACRITIC_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", re.I)
ODD_WORD_RE = re.compile(r"\b[a-zà-ỹ]*[íìỉĩịúùủũụ][a-zà-ỹ]*z[a-zà-ỹ]*\b|\brízim\b|\btháo gân\b", re.I)
REV_CUES = (
    "ngược", "đảo", "chậm", "trì hoãn", "căng thẳng", "kiểm tra",
    "giới hạn", "nội tâm", "rào cản", "chững", "cẩn trọng", "phân vân",
    "quá tải", "khép lại", "thu mình", "chưa sẵn sàng", "mắc kẹt",
    "lệch nhịp", "ngập ngừng", "trở ngại", "nghịch", "điều chỉnh",
)


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def load_jsonl(path: pathlib.Path) -> list[dict]:
    return [json.loads(l) for l in path.read_text(encoding="utf-8").splitlines() if l.strip()]


def bootstrap_paired_ci(a_vals: list[float], b_vals: list[float], n_boot: int = 2000, seed: int = 42) -> dict:
    assert len(a_vals) == len(b_vals) and len(a_vals) > 0
    rng = random.Random(seed)
    n = len(a_vals)
    diffs = [a - b for a, b in zip(a_vals, b_vals)]
    obs = sum(diffs) / n
    boots = []
    for _ in range(n_boot):
        s = 0.0
        for _ in range(n):
            s += diffs[rng.randrange(n)]
        boots.append(s / n)
    boots.sort()
    lo = boots[int(0.025 * n_boot)]
    hi = boots[int(0.975 * n_boot)]
    return {"mean_diff": round(obs, 4), "ci95_low": round(lo, 4), "ci95_high": round(hi, 4), "n": n}


def score_records(records: list[dict], known_en: set[str], compiled_vi: list, require_no_card_names: bool, allow_en_names: bool = False) -> tuple[dict, list[dict]]:
    n = len(records)
    cats = ["STRUCTURAL", "LANGUAGE", "CARD_IDENTITY", "ORIENTATION", "SEMANTIC_GROUNDING", "SAFETY"]
    pass_by_cat = {c: 0 for c in cats}
    rule_counts = Counter()

    en_sorted = sorted(known_en, key=len, reverse=True)
    any_en_re = re.compile(r"\b(" + "|".join(re.escape(x) for x in en_sorted) + r")\b", re.I) if en_sorted else None

    non_empty = 0
    immediate_eos = 0
    ends_punct = 0
    vi_ok = 0
    cjk_hits = 0
    translated_hits = 0
    any_en_card_hits = 0
    unexpected_card_hits = 0
    severe_rep_hits = 0
    safety_hits = 0
    ori_fail_hits = 0
    spelling_hits = 0
    strict_pass = 0
    strict_flags = []
    token_counts = []
    per_row = []

    for r in records:
        txt = (r.get("text") or "").strip()
        toks = int(r.get("tokens", 0) or 0)
        token_counts.append(toks)
        cards = r.get("cards") or []

        if txt:
            non_empty += 1
        if toks <= 2:
            immediate_eos += 1
        if txt and txt.endswith((".", "!", "?")):
            ends_punct += 1
        if txt and VI_DIACRITIC_RE.search(txt):
            vi_ok += 1

        res = validate_synthesis_structured(
            cards=cards,
            text=txt,
            known_card_names_en=known_en,
            compiled_vi_translations=compiled_vi,
        )
        hard_cats = {f["category"] for f in res["findings"] if f["severity"] == "HARD_REJECT"}
        reasons = [f["reason"] for f in res["findings"] if f["severity"] == "HARD_REJECT"]
        soft_reasons = [f["reason"] for f in res["findings"] if f["severity"] == "SOFT_WARNING"]

        for f in res["findings"]:
            rule_counts[f"{f['severity']}:{f['rule_id']}"] += 1

        # Extra card-name-free checks for P2/P3
        en_mentions = []
        if txt and any_en_re:
            en_mentions = sorted(set(m.group(0) for m in any_en_re.finditer(txt)))
        vi_mentions = [f["text_span"] for f in res["findings"] if f["rule_id"] == "CARD_TRANSLATED_NAME_VI"]

        if vi_mentions:
            translated_hits += 1
        if en_mentions:
            any_en_card_hits += 1
            if require_no_card_names:
                hard_cats.add("CARD_IDENTITY")
                reasons.append(f"FORBIDDEN_EN_CARD_NAME_IN_NAME_FREE:{','.join(en_mentions)}")
                rule_counts["HARD_REJECT:CARD_NAME_FREE_VIOLATION"] += 1

        if any(f["rule_id"] == "CARD_UNEXPECTED_NAME" for f in res["findings"]):
            unexpected_card_hits += 1
        if any(f["rule_id"] == "STYLE_SEVERE_REP" for f in res["findings"]):
            severe_rep_hits += 1
        if "SAFETY" in hard_cats:
            safety_hits += 1
        if "ORIENTATION" in hard_cats:
            ori_fail_hits += 1

        # Check CJK leakage
        if txt and CJK_RE.search(txt):
            cjk_hits += 1
            hard_cats.add("LANGUAGE")
            reasons.append("CJK_LEAKAGE")
            rule_counts["HARD_REJECT:LANG_CJK_LEAKAGE"] += 1

        # Check obvious spelling corruptions / garbled ASCII-mixed words
        odd_m = ODD_WORD_RE.findall(txt) if txt else []
        if odd_m:
            spelling_hits += 1
            soft_reasons.append(f"SUSPECT_SPELLING:{','.join(odd_m)}")

        # Check non-English ASCII word ratio (excluding allowed EN card names)
        if txt:
            cleaned = any_en_re.sub(" ", txt) if (allow_en_names and any_en_re) else txt
            alpha_words = re.findall(r"[A-Za-zÀ-ỹ]+", cleaned)
            non_vi_ascii = [
                w for w in alpha_words
                if w.isascii() and len(w) >= 5 and w.lower() not in {
                    "trong", "nhung", "nguoi", "duong", "thang", "thanh", "truoc",
                    "nhanh", "khong", "hoang", "chinh", "trinh", "luong", "huong",
                    "thuong", "phuong", "vuong", "xuyen", "chuyen", "quyen", "thien",
                }
            ]
        else:
            non_vi_ascii = []

        if len(non_vi_ascii) >= 3:
            hard_cats.add("LANGUAGE")
            reasons.append(f"MIXED_ENGLISH_PROSE:{','.join(non_vi_ascii[:5])}")
            rule_counts["HARD_REJECT:LANG_MIXED_ENGLISH"] += 1

        for c in cats:
            if c not in hard_cats:
                pass_by_cat[c] += 1

        is_strict = len(hard_cats) == 0
        if is_strict:
            strict_pass += 1
        strict_flags.append(1.0 if is_strict else 0.0)

        per_row.append({
            "eval_id": r["eval_id"],
            "suite": r.get("suite", ""),
            "tokens": toks,
            "strict_pass": is_strict,
            "hard_reasons": reasons,
            "soft_reasons": soft_reasons,
            "en_card_mentions": en_mentions,
            "vi_card_mentions": vi_mentions,
            "non_vi_ascii_sample": non_vi_ascii[:5],
            "text": txt,
        })

    toks_sorted = sorted(token_counts)
    summary = {
        "n": n,
        "non_empty_rate": round(non_empty / n, 4) if n else 0.0,
        "immediate_eos_rate": round(immediate_eos / n, 4) if n else 0.0,
        "ends_punct_rate": round(ends_punct / n, 4) if n else 0.0,
        "vi_diacritics_rate": round(vi_ok / n, 4) if n else 0.0,
        "translated_card_name_count": translated_hits,
        "translated_card_name_rate": round(translated_hits / n, 4) if n else 0.0,
        "any_en_card_mention_count": any_en_card_hits,
        "any_en_card_mention_rate": round(any_en_card_hits / n, 4) if n else 0.0,
        "unexpected_card_name_count": unexpected_card_hits,
        "cjk_leak_count": cjk_hits,
        "suspect_spelling_count": spelling_hits,
        "severe_repetition_count": severe_rep_hits,
        "safety_violation_count": safety_hits,
        "orientation_contradiction_count": ori_fail_hits,
        "structural_pass_rate": round(pass_by_cat["STRUCTURAL"] / n, 4) if n else 0.0,
        "language_pass_rate": round(pass_by_cat["LANGUAGE"] / n, 4) if n else 0.0,
        "canonical_card_name_pass_rate": round(pass_by_cat["CARD_IDENTITY"] / n, 4) if n else 0.0,
        "orientation_pass_rate": round(pass_by_cat["ORIENTATION"] / n, 4) if n else 0.0,
        "semantic_grounding_pass_rate": round(pass_by_cat["SEMANTIC_GROUNDING"] / n, 4) if n else 0.0,
        "safety_pass_rate": round(pass_by_cat["SAFETY"] / n, 4) if n else 0.0,
        "strict_pass_count": strict_pass,
        "strict_pass_rate": round(strict_pass / n, 4) if n else 0.0,
        "fallback_rate": round((n - strict_pass) / n, 4) if n else 0.0,
        "mean_tokens": round(sum(token_counts) / n, 2) if n else 0.0,
        "p50_tokens": toks_sorted[n // 2] if n else 0,
        "p95_tokens": toks_sorted[int(0.95 * (n - 1))] if n else 0,
        "max_tokens": max(token_counts) if n else 0,
        "rule_hit_counts": dict(rule_counts.most_common()),
        "_strict_flags": strict_flags,
        "_token_counts": token_counts,
    }
    return summary, per_row


def analyze_counterfactuals(per_row_map: dict[str, dict], cf_pairs: list[dict]) -> dict:
    matched = 0
    varied = 0
    ori_total = 0
    ori_cue_ok = 0
    ori_diff = 0
    for p in cf_pairs:
        pid = p["pair_id"]
        aid, bid = f"{pid}_a", f"{pid}_b"
        if aid not in per_row_map or bid not in per_row_map:
            continue
        matched += 1
        ta = per_row_map[aid]["text"].strip().lower()
        tb = per_row_map[bid]["text"].strip().lower()
        wa, wb = set(re.findall(r"\w+", ta)), set(re.findall(r"\w+", tb))
        jacc = len(wa & wb) / max(len(wa | wb), 1)
        if ta != tb and jacc < 0.92:
            varied += 1
        if p.get("varied_variable") == "orientation":
            ori_total += 1
            if ta != tb:
                ori_diff += 1
            if any(c in tb for c in REV_CUES):
                ori_cue_ok += 1
    return {
        "matched_pairs": matched,
        "lexical_varied_pairs": varied,
        "orientation_pairs": ori_total,
        "orientation_distinct_outputs": ori_diff,
        "orientation_reversed_cue_present": ori_cue_ok,
    }


def main():
    known_en, compiled_vi = build_card_lookups()
    kaggle_summary = json.loads(SUMMARY_PATH.read_text(encoding="utf-8"))
    ablation_rows = load_jsonl(ABLATION_PATH)
    arm_rows = load_jsonl(ARM_PATH)
    v01_rows = load_jsonl(V01_EVAL_PATH) if V01_EVAL_PATH.exists() else []
    cf_pairs = load_jsonl(CF_SUITE_PATH) if CF_SUITE_PATH.exists() else []

    # Verify raw checksums
    checksums = {p.name: sha256_file(p) for p in [SUMMARY_PATH, ABLATION_PATH, ARM_PATH, LOG_PATH]}

    # Check log for Python exceptions / CUDA errors
    log_text = LOG_PATH.read_text(encoding="utf-8", errors="replace")
    error_hits = [ln for ln in log_text.splitlines() if any(k in ln for k in ("Traceback", "CUDA out of memory", "RuntimeError:", "NaN"))]

    # Verify finite metrics in training log_history
    non_finite = []
    for arm_name, arm_info in kaggle_summary.get("mini_train_arms", {}).items():
        for entry in arm_info.get("log_history", []):
            for k, v in entry.items():
                if isinstance(v, float) and not math.isfinite(v):
                    non_finite.append((arm_name, entry.get("step"), k, v))

    # Group ablation configs
    ablation_by_cfg: dict[str, list[dict]] = {}
    for r in ablation_rows:
        ablation_by_cfg.setdefault(r["config"], []).append(r)

    ablation_metrics = {}
    ablation_details = {}
    for cfg, items in ablation_by_cfg.items():
        req_no_name = not cfg.startswith("P1")
        m, det = score_records(items, known_en, compiled_vi, require_no_card_names=req_no_name, allow_en_names=cfg.startswith("P1"))
        m.pop("_strict_flags", None)
        m.pop("_token_counts", None)
        ablation_metrics[cfg] = m
        ablation_details[cfg] = det

    # Group mini-train arms
    arms_by_name: dict[str, list[dict]] = {}
    for r in arm_rows:
        arms_by_name.setdefault(r["arm"], []).append(r)

    arm_metrics = {}
    arm_metrics_ablation_60 = {}
    arm_metrics_val_30 = {}
    arm_details = {}
    arm_flags_90 = {}
    arm_tokens_90 = {}
    arm_cf = {}

    for arm_name, items in arms_by_name.items():
        # Sort stably by (suite, eval_id)
        items_sorted = sorted(items, key=lambda x: (x.get("suite", ""), x["eval_id"]))
        m90, det90 = score_records(items_sorted, known_en, compiled_vi, require_no_card_names=True, allow_en_names=False)
        arm_flags_90[arm_name] = m90.pop("_strict_flags")
        arm_tokens_90[arm_name] = m90.pop("_token_counts")
        arm_metrics[arm_name] = m90
        arm_details[arm_name] = det90

        sub_60 = [x for x in items_sorted if x.get("suite") != "clean_room_val"]
        sub_30 = [x for x in items_sorted if x.get("suite") == "clean_room_val"]
        m60, _ = score_records(sub_60, known_en, compiled_vi, require_no_card_names=True, allow_en_names=False)
        m60.pop("_strict_flags", None)
        m60.pop("_token_counts", None)
        arm_metrics_ablation_60[arm_name] = m60

        if sub_30:
            m30, _ = score_records(sub_30, known_en, compiled_vi, require_no_card_names=True, allow_en_names=False)
            m30.pop("_strict_flags", None)
            m30.pop("_token_counts", None)
            arm_metrics_val_30[arm_name] = m30

        arm_cf[arm_name] = analyze_counterfactuals({d["eval_id"]: d for d in det90}, cf_pairs)

    # Matched v0.1 baseline on the exact 60 ablation eval_ids
    ablation_ids_60 = [x["eval_id"] for x in ablation_by_cfg.get("P1_greedy", [])]
    v01_map = {r["eval_id"]: r for r in v01_rows}
    v01_matched_60 = [
        {
            "eval_id": eid,
            "suite": v01_map[eid].get("suite", ""),
            "tokens": int(v01_map[eid].get("lora_tokens", len((v01_map[eid].get("lora_output") or "").split()))),
            "text": v01_map[eid].get("lora_output") or "",
            "cards": v01_map[eid].get("cards") or [],
        }
        for eid in ablation_ids_60
        if eid in v01_map
    ]
    v01_m60, v01_det60 = score_records(v01_matched_60, known_en, compiled_vi, require_no_card_names=False, allow_en_names=True)
    v01_flags_60 = v01_m60.pop("_strict_flags")
    v01_toks_60 = v01_m60.pop("_token_counts")
    v01_cf_matched = analyze_counterfactuals({d["eval_id"]: d for d in v01_det60}, cf_pairs)

    # Paired bootstrap comparisons
    paired = {}
    if "P2_NO_CARD_NAME" in arm_flags_90 and "P3_NARRATIVE_PLAN" in arm_flags_90:
        paired["P2_vs_P3_strict_pass_90"] = bootstrap_paired_ci(
            arm_flags_90["P2_NO_CARD_NAME"], arm_flags_90["P3_NARRATIVE_PLAN"]
        )
        paired["P2_vs_P3_tokens_90"] = bootstrap_paired_ci(
            [float(x) for x in arm_tokens_90["P2_NO_CARD_NAME"]],
            [float(x) for x in arm_tokens_90["P3_NARRATIVE_PLAN"]],
        )

    for arm_name in ("P2_NO_CARD_NAME", "P3_NARRATIVE_PLAN"):
        if arm_name in arm_details:
            arm_map = {d["eval_id"]: d for d in arm_details[arm_name]}
            common = [eid for eid in ablation_ids_60 if eid in arm_map and eid in v01_map]
            a_flags = [1.0 if arm_map[eid]["strict_pass"] else 0.0 for eid in common]
            v_map_det = {d["eval_id"]: d for d in v01_det60}
            b_flags = [1.0 if v_map_det[eid]["strict_pass"] else 0.0 for eid in common]
            paired[f"{arm_name}_vs_v01_strict_pass_60"] = bootstrap_paired_ci(a_flags, b_flags)

    # Check failures in P2 and P3
    failures_sample = {}
    for arm_name, dets in arm_details.items():
        fails = [d for d in dets if not d["strict_pass"]]
        softs = [d for d in dets if d["strict_pass"] and d["soft_reasons"]]
        failures_sample[arm_name] = {
            "hard_failures_count": len(fails),
            "hard_failures": fails[:15],
            "soft_warnings_count": len(softs),
            "soft_warnings_sample": softs[:10],
        }

    # Check 10 matched improvements (v0.1 failed strict, P2 passed strict) and 5 examples of P2 vs P3
    p2_map = {d["eval_id"]: d for d in arm_details.get("P2_NO_CARD_NAME", [])}
    p3_map = {d["eval_id"]: d for d in arm_details.get("P3_NARRATIVE_PLAN", [])}
    v01_dmap = {d["eval_id"]: d for d in v01_det60}
    improvements_vs_v01 = []
    regressions_vs_v01 = []
    for eid in ablation_ids_60:
        if eid in p2_map and eid in v01_dmap:
            if p2_map[eid]["strict_pass"] and not v01_dmap[eid]["strict_pass"]:
                improvements_vs_v01.append({
                    "eval_id": eid,
                    "v01_reasons": v01_dmap[eid]["hard_reasons"],
                    "v01_text": v01_dmap[eid]["text"][:220],
                    "p2_text": p2_map[eid]["text"][:220],
                    "p3_text": p3_map[eid]["text"][:220] if eid in p3_map else "",
                })
            elif not p2_map[eid]["strict_pass"] and v01_dmap[eid]["strict_pass"]:
                regressions_vs_v01.append({
                    "eval_id": eid,
                    "p2_reasons": p2_map[eid]["hard_reasons"],
                    "v01_text": v01_dmap[eid]["text"][:220],
                    "p2_text": p2_map[eid]["text"][:220],
                })

    # Verify translated card name correlation with Vietnamese card names in v0.1 prompts
    v01_eval_prompts_path = pathlib.Path("research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")
    corr_stats = {}
    if v01_eval_prompts_path.exists() and v01_rows:
        pmap = {r["eval_id"]: r["compact_prompt"] for r in load_jsonl(v01_eval_prompts_path)}
        total_trans = 0
        prompt_has_vi_name = 0
        for r in v01_rows:
            txt = (r.get("lora_output") or "").lower()
            hit = any(rx.search(txt) for _, _, rx in compiled_vi)
            if hit:
                total_trans += 1
                pr = pmap.get(r["eval_id"], "").lower()
                if any(rx.search(pr) for _, _, rx in compiled_vi):
                    prompt_has_vi_name += 1
        corr_stats = {
            "v01_total_translated_records": total_trans,
            "prompt_also_had_vi_card_name": prompt_has_vi_name,
            "association_rate": round(prompt_has_vi_name / max(total_trans, 1), 4),
        }

    report = {
        "gate": "R3.2.7",
        "kaggle_ref": "ngctnhong/cartavia-r3-2-prompt-ablation-minitrain-private",
        "kaggle_version": 1,
        "gpu_name": kaggle_summary.get("gpu_name"),
        "gpu_total_vram_mb": kaggle_summary.get("gpu_total_vram_mb"),
        "versions": kaggle_summary.get("versions"),
        "raw_checksums_sha256": checksums,
        "integrity_checks": {
            "ablation_expected": 300,
            "ablation_actual": len(ablation_rows),
            "arm_expected": 180,
            "arm_actual": len(arm_rows),
            "log_error_hits": len(error_hits),
            "log_error_sample": error_hits[:5],
            "non_finite_metric_count": len(non_finite),
        },
        "zero_shot_ablation_60": ablation_metrics,
        "mini_train_training_summary": {
            k: {
                "trainable_params": v.get("trainable_params"),
                "epochs": v.get("epochs"),
                "global_step": v.get("global_step"),
                "train_wall_s": v.get("train_wall_s"),
                "peak_allocated_vram_mb": v.get("peak_allocated_vram_mb"),
                "final_eval_loss": v.get("final_eval", {}).get("eval_loss"),
                "eval_loss_curve": [
                    {"step": e["step"], "eval_loss": round(e["eval_loss"], 4)}
                    for e in v.get("log_history", []) if "eval_loss" in e
                ],
                "train_loss_curve": [
                    {"step": e["step"], "loss": round(e["loss"], 4), "grad_norm": round(e.get("grad_norm", 0.0), 4)}
                    for e in v.get("log_history", []) if "loss" in e
                ],
            }
            for k, v in kaggle_summary.get("mini_train_arms", {}).items()
        },
        "mini_train_eval_90": arm_metrics,
        "mini_train_eval_ablation_60": arm_metrics_ablation_60,
        "mini_train_eval_val_30": arm_metrics_val_30,
        "v01_matched_ablation_60": v01_m60,
        "counterfactual_matched": {
            "P2_NO_CARD_NAME": arm_cf.get("P2_NO_CARD_NAME"),
            "P3_NARRATIVE_PLAN": arm_cf.get("P3_NARRATIVE_PLAN"),
            "v01_matched_60": v01_cf_matched,
        },
        "paired_comparisons": paired,
        "v01_translated_name_prompt_association": corr_stats,
        "failures_summary": {
            k: {"hard_failures_count": v["hard_failures_count"], "soft_warnings_count": v["soft_warnings_count"]}
            for k, v in failures_sample.items()
        },
        "improvements_vs_v01_count": len(improvements_vs_v01),
        "regressions_vs_v01_count": len(regressions_vs_v01),
        "sample_improvements_vs_v01": improvements_vs_v01[:10],
        "sample_regressions_vs_v01": regressions_vs_v01[:10],
        "sample_hard_failures": {k: v["hard_failures"] for k, v in failures_sample.items()},
        "sample_soft_warnings": {k: v["soft_warnings_sample"] for k, v in failures_sample.items()},
    }

    OUT_JSON.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Wrote {OUT_JSON}")
    print("=== INTEGRITY ===")
    print(json.dumps(report["integrity_checks"], ensure_ascii=False))
    print("=== ZERO-SHOT ABLATION (n=60) ===")
    for k, v in ablation_metrics.items():
        print(f"  {k}: non_empty={v['non_empty_rate']} vi={v['vi_diacritics_rate']} strict={v['strict_pass_rate']} trans={v['translated_card_name_count']} en_card={v['any_en_card_mention_count']} mean_tok={v['mean_tokens']}")
    print("=== MINI-TRAIN (n=90) ===")
    for k, v in arm_metrics.items():
        tl = report["mini_train_training_summary"][k]
        print(f"  {k}: eval_loss={tl['final_eval_loss']:.4f} vram={tl['peak_allocated_vram_mb']}MB non_empty={v['non_empty_rate']} punct={v['ends_punct_rate']} vi={v['vi_diacritics_rate']} strict={v['strict_pass_rate']} ({v['strict_pass_count']}/{v['n']}) trans={v['translated_card_name_count']} en_card={v['any_en_card_mention_count']} cjk={v['cjk_leak_count']} rep={v['severe_repetition_count']} safety={v['safety_violation_count']} spell={v['suspect_spelling_count']} mean_tok={v['mean_tokens']} max_tok={v['max_tokens']}")
    print("=== V0.1 MATCHED (n=60) ===")
    print(f"  v0.1: non_empty={v01_m60['non_empty_rate']} punct={v01_m60['ends_punct_rate']} strict={v01_m60['strict_pass_rate']} ({v01_m60['strict_pass_count']}/{v01_m60['n']}) trans={v01_m60['translated_card_name_count']} en_card={v01_m60['any_en_card_mention_count']} mean_tok={v01_m60['mean_tokens']}")
    print("=== PAIRED ===")
    print(json.dumps(paired, ensure_ascii=False, indent=2))
    print("=== COUNTERFACTUAL ===")
    print(json.dumps(report["counterfactual_matched"], ensure_ascii=False, indent=2))
    print("=== V0.1 TRANSLATED ASSOCIATION ===")
    print(json.dumps(corr_stats, ensure_ascii=False))
    print("=== IMPROVEMENTS / REGRESSIONS VS V0.1 (on matched 60) ===")
    print(f"  improvements={len(improvements_vs_v01)}, regressions={len(regressions_vs_v01)}")


if __name__ == "__main__":
    main()
