import json, pathlib

m = json.loads(pathlib.Path("research/cartavia-slm/reports/R3_5_METRICS.json").read_text(encoding="utf-8"))
kt = {r["eval_id"]: r for r in (json.loads(l) for l in pathlib.Path("research/cartavia-slm/generated/r3_5/r3_5_kotlin_v311_holdout_60.jsonl").read_text(encoding="utf-8").splitlines() if l.strip())}
v2 = {r["eval_id"]: r for r in (json.loads(l) for l in pathlib.Path("research/cartavia-slm/work/r3_4_kaggle_raw/r3_5_v02_eval_outputs.jsonl").read_text(encoding="utf-8").splitlines() if l.strip())}

lines = [
    "# R3.5 — So sánh 4 biến thể (`Gemma 3 270M Zero-Shot`, `v0.1`, `v0.2`, `Kotlin V3.1.1`)",
    "",
    "## 1. Bảng tổng hợp tự động (Model-Only & Fallback-Assisted)",
    "| Biến thể | `n` | Non-empty | Immediate EOS | Sentence Compl. | VI Lang | Canon Pass | Dịch tên lá | EN card leak | CJK | Rep. | Spell | Safety viol. | Strict Pass | Mean tok |",
    "|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|",
]
o = m["overall"]
fa = m["fallback_assisted_v02_310"]
rows = [
    ("Gemma 3 270M Zero-Shot (P2)", o["gemma3_270m_zero_shot_p2_310"]),
    ("Gemma 3 270M Zero-Shot (P1 hist)", o["gemma3_270m_zero_shot_p1_hist_250"]),
    ("Cartavia-270M-VI-v0.1 (matched)", o["cartavia_v01_matched_250"]),
    ("Cartavia-270M-VI-v0.2 (model-only)", o["cartavia_v02_model_only_310"]),
    ("Cartavia-270M-VI-v0.2 (+ fallback)", fa),
    ("Kotlin NarrativeComposer V3.1.1", o["kotlin_v311_310"]),
]
for label, v in rows:
    tok_s = f"{v['mean_tokens']:.1f}" if "word_count" not in v.get("length_unit", "") else f"{v.get('mean_word_count',0):.1f}w"
    lines.append(
        f"| {label} | {v['n']} | {v['non_empty_rate']:.1f}% | {v['immediate_eos_rate']:.1f}% | "
        f"{v['sentence_completion_rate']:.1f}% | {v['vietnamese_language_rate']:.1f}% | {v['canonical_name_pass_rate']:.1f}% | "
        f"{v['translated_card_names']} | {v['en_card_mentions']} | {v['cjk_leaks']} | {v['severe_repetition_count']} | "
        f"{v['spelling_corruption_count']} | {v['safety_violations']} | **{v['strict_pass_rate']:.2f}%** | {tok_s} |"
    )

lines.extend([
    "",
    "> *Lưu ý:* `Cartavia-270M-VI-v0.1` không có `.safetensors` cục bộ nên tập `independent_holdout_60` được đánh dấu `ADAPTER_NOT_STORED_LOCALLY`. Độ dài Kotlin V3.1.1 đo bằng số từ (`word_count`), không phải Gemma token.",
    "",
    "## 2. Kết quả theo từng Suite (`v0.2` vs `v0.1` vs `Kotlin V3.1.1`)",
    "| Suite | `v0.2` Strict | `v0.1` Strict | `Kotlin V3.1.1` Strict | Ghi chú |",
    "|---|---:|---:|---:|---|",
    "| `generalization_150` | 76.00% | 82.00% | 99.33% | Prompt cũ chứa `chiều xuôi`/`chiều ngược` → `v0.2` lặp lại |",
    "| `counterfactual_50` | 92.00% | 86.00% | 100.00% | `v0.2` +6.0% so với `v0.1`, 0 dịch tên lá |",
    "| `independent_holdout_60` | **91.67%** | `ADAPTER_NOT_STORED_LOCALLY` | 100.00% | Tập xác nhận mới nhất: `0` dịch, `0` EN, `0` safety viol., `0` rep. |",
    "",
    "## 3. Phân tích Counterfactual 50 cặp (`AI_EVALUATOR`)",
    "- **10 cặp Orientation (U vs R):** `expected_change = 100.0% (10/10)`, `correctness = 90.0% (9/10)`, `invariant_preservation = 100.0% (10/10)`, `unsupported_claim = 0.0% (0/10)`.",
    "- **Toàn bộ 50 cặp:** `expected_change = 40.0% (20/50)`, `correctness = 66.0% (33/50)`, `invariant_preservation = 70.0% (35/50)`, `unsupported_claim = 6.0% (3/50)`, `emotion_appropriate = 98.0% (49/50)`.",
    "  - *Nguyên nhân `expected_change` thấp trên các cặp không phải orientation:* một số cặp emotion trong file lịch sử `r2_4_eval_prompts_and_v23.jsonl` dùng cùng một prompt `EMOTION:CALM`.",
    "",
    "## 4. Đánh giá mù 2 Reviewer độc lập (`AI_EVALUATOR`, KHÔNG phải người thật, `n=110` + `6/6` controls)",
    "- **Độ đồng thuận giữa 2 reviewer:** `exact_winner_agreement = 88.18%`, **`Cohen's kappa = 0.789`**.",
    "- **Kiểm định hiệu chuẩn (Calibration Controls):** Reviewer 1 (`Track A`): **`6/6`**, Reviewer 2 (`Track B`): **`6/6`**.",
    "- **Tỷ lệ thắng/hòa/thua (`v0.2` vs `Kotlin V3.1.1`):**",
    "  - **Overall (`n=110`):** Kotlin thắng **`75 (68.18%)`**, `v0.2` thắng **`19 (17.27%)`**, Hòa **`16 (14.55%)`**.",
    "  - **`independent_holdout_60` (`n=60`):** Kotlin thắng **`42 (70.00%)`**, `v0.2` thắng **`10 (16.67%)`**, Hòa **`8 (13.33%)`**.",
    "  - **Track A (`n=110`, synthesis only):** Kotlin thắng `84 (76.36%)`, `v0.2` thắng `21 (19.09%)`, Hòa `5 (4.55%)`.",
    "  - **Track B (`n=110`, complete reading):** Kotlin thắng `75 (68.18%)`, `v0.2` thắng `24 (21.82%)`, Hòa `11 (10.00%)`.",
    "",
    "| Tiêu chí (1–5) | `v0.2` Mean | `Kotlin V3.1.1` Mean | `Δ (v0.2 - Kotlin)` | 95% Bootstrap CI |",
    "|---|---:|---:|---:|---:|",
])

b = json.loads(pathlib.Path("research/cartavia-slm/reports/R3_5_BLIND_RESULTS.json").read_text(encoding="utf-8"))
for d in b["dimension_means"]["v02"]:
    v2m = b["dimension_means"]["v02"][d]
    ktm = b["dimension_means"]["kotlin_v311"][d]
    pd = b["paired_diff_v02_minus_kotlin"][d]
    lines.append(f"| `{d}` | {v2m:.3f} | {ktm:.3f} | {pd['mean_diff']:+.3f} | `[{pd['ci95'][0]:+.3f}, {pd['ci95'][1]:+.3f}]` |")

lines.extend([
    "",
    "## 5. Đối chiếu 22 đầu ra thực tế (12 cặp Holdout-60 + 10 ca lỗi `v0.2`)",
    "",
])
for eid in sorted(kt.keys())[:12]:
    lines.append(f"### `{eid}` (`independent_holdout_60`, `v0.2` tok={v2[eid]['tokens']})")
    lines.append(f"- **v0.2:** {v2[eid]['text']}")
    lines.append(f"- **Kotlin V3.1.1:** {kt[eid]['text']}")
    lines.append("")
for f in m["sample_v02_failures"][:10]:
    lines.append(f"### `{f['eval_id']}` (FAILURE, `{f['suite']}`, tok={f['tokens']})")
    lines.append(f"- **v0.2:** {f['text']}")
    lines.append("")

pathlib.Path("research/cartavia-slm/reports/R3_5_MODEL_COMPARISON.md").write_text("\n".join(lines), encoding="utf-8")
print("Wrote R3_5_MODEL_COMPARISON.md successfully!")
