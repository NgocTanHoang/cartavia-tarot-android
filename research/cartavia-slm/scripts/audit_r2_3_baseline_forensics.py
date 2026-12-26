import json
from collections import Counter
from pathlib import Path

ROOT = Path("research/cartavia-slm")
RAW_BLIND = ROOT / "reports/raw_blind_eval_r22.json"
PLANS = ROOT / "datasets/plans/r2_plans_1680_v110.jsonl"
SECRET = Path(r"C:\Users\Ngoc Tan\.gemini\antigravity\brain\421ff7ed-c5e3-47cf-9797-105f759ff48e\scratch\r2_2_blind\secret_key.json")
OUT_JSON = ROOT / "reports/R2_3_BASELINE_FORENSIC_AUDIT.json"
OUT_MD = ROOT / "reports/R2_3_BASELINE_FORENSIC_AUDIT.md"
OUT_CASES = ROOT / "reports/R2_3_BASELINE_REJECTED_CASES.jsonl"


def main():
    raw = json.loads(RAW_BLIND.read_text(encoding="utf-8"))
    key = json.loads(SECRET.read_text(encoding="utf-8"))
    plans_by_id = {}
    for line in PLANS.read_text(encoding="utf-8").splitlines():
        if line.strip():
            r = json.loads(line)
            plans_by_id[r["sample_id"]] = r

    rejected_cases = []
    cats = Counter()
    all_v23_scores = []

    for item in raw["main_evals"]:
        cid = item["case_id"]
        meta = key.get(cid)
        if not meta or meta.get("is_decoy"):
            continue
        sid = meta["sample_id"]
        rev_mp = {v: k for k, v in meta["mapping"].items()}
        lb23 = rev_mp["narrative_v23"]
        sc23 = item["scores"][lb23]
        all_v23_scores.append(0 if sc23.get("rejected") else sc23.get("total", 0))

        pl = plans_by_id.get(sid, {})
        fb = ((pl.get("plan") or {}).get("internal_metadata") or {}).get("fallback_synthesis_vi") or ""
        reason = sc23.get("reason", "")
        rlow = reason.lower()

        if sc23.get("rejected") or sc23.get("total", 0) < 40:
            # Root-cause classification (A..H)
            if "it" in rlow or "tag" in rlow or "leak" in rlow or "metadata" in rlow:
                cat = "C_D_UPSTREAM_METADATA_LEAK"
            elif "wrong orientation" in rlow or "contradict" in rlow:
                cat = "E_RUBRIC_MISMATCH_AND_A_BOILERPLATE"
            elif "template" in rlow or "boilerplate" in rlow or "ignoring card" in rlow or "omits" in rlow:
                cat = "E_SCOPE_MISMATCH_OVERALL_VS_FULL"
            else:
                cat = "A_ACTUAL_BOILERPLATE_QUALITY"
            cats[cat] += 1
            rejected_cases.append({
                "case_id": cid,
                "sample_id": sid,
                "focus": meta["focus"],
                "spread": meta["spread"],
                "original_score": sc23.get("total", 0),
                "rejected": bool(sc23.get("rejected")),
                "rejection_reason": reason,
                "root_cause_category": cat,
                "fallback_synthesis_vi": fb,
                "compact_prompt": pl.get("compact_prompt", ""),
            })

    # Write ALL rejected/low cases (120 > 30 required!)
    with OUT_CASES.open("w", encoding="utf-8", newline="\n") as f:
        for rc in rejected_cases:
            f.write(json.dumps(rc, ensure_ascii=False) + "\n")

    summary = {
        "total_v23_evaluated": len(all_v23_scores),
        "v23_rejected_count": sum(1 for rc in rejected_cases if rc["rejected"]),
        "v23_low_score_exported": len(rejected_cases),
        "v23_mean_score": round(sum(all_v23_scores) / max(len(all_v23_scores), 1), 2),
        "root_cause_counts": dict(cats),
        "key_finding": "R2.2 extracted only `overallSynthesis` (1-sentence framing boilerplate from NarrativeComposer V2.3) and compared it directly against full multi-card synthesis paragraphs (`v1.1.0`/`v1.2.0`), triggering harsh `REJECT=0` penalties. G4.10.3 (`4.438/5`) scored the COMPLETE 6-section reading (individual card meanings + relationships + suggested action + reflection prompt).",
        "secondary_upstream_defect": "Upstream NLP entity leak e.g. `(xoay quanh IT)` appears inside `fallback_synthesis_vi` when `userQuestionVi` mentions Vietnamese word `ít` or ambiguous tokens.",
    }
    OUT_JSON.write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")

    md = [
        "# CARTAVIA R2.3 — Điều Tra Pháp Y Bất Thường Điểm Baseline `NarrativeComposer V2.3` (`R2_3_BASELINE_FORENSIC_AUDIT.md`)",
        "",
        "## 1. Giải thích Chênh lệch **`4.438 / 5` (G4.10.3)** vs **`3.42 / 100` (R2.2)**",
        "- **`G4.10.3 (4.438/5)`** chấm **toàn bộ bài trải 6 phần** (ý nghĩa từng lá + liên kết + hành động gợi ý + câu hỏi tự vấn).",
        "- **`R2.2 (3.42/100, 101/120 REJECT)`** chỉ trích duy nhất trường **`overallSynthesis`** (`internal_metadata.fallback_synthesis_vi`) — vốn chỉ là **1 câu khung định hướng mẫu** (`\"Đặt <Card> cạnh băn khoăn về <Focus>, trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.\"`), rồi đem so trực diện với đoạn tổng hợp đầy đủ ý nghĩa từng lá của `v1.1.0`/`v1.2.0` dưới rubric `REJECT = 0`.",
        "- Do đó **không được so sánh trực tiếp** hai con số `4.438/5` và `3.42/100`.",
        "",
        "## 2. Phân loại Gốc rễ (`120` case điểm thấp / `101` `REJECT` đã xuất tại `R2_3_BASELINE_REJECTED_CASES.jsonl`)",
        "",
        "| Nhóm nguyên nhân | Số case | Tỷ lệ |",
        "| :--- | :---: | :---: |",
    ]
    for k, v in cats.most_common():
        md.append(f"| `{k}` | **{v}** | {100*v/len(rejected_cases):.1f}% |")

    md += [
        "",
        "## 3. Lỗi Dữ liệu Nguồn Thực tế Phát hiện Thêm",
        "- Một số bản ghi `fallback_synthesis_vi` chứa rò rỉ nhãn thực thể **`(xoay quanh IT)`** hoặc **`(...)`** sao chép trực tiếp mô tả `scenario` từ `scenarios.json` (ví dụ `R2_PLAN_0003`: *\"Đặt The High Priestess (Upright) cạnh băn khoăn về Tình cảm (xoay quanh IT) trong bối cảnh Yêu xa (Soi chiếu cách duy trì...)\"*).",
        "- **Hệ quả:** Trường `overallSynthesis` hiện tại **không** phù hợp làm target clean-room đứng độc lập cho SLM; ở R2.3, cần tách **Track A** (chỉ tổng hợp) và **Track B** (ghép vào bài đọc 6 phần đầy đủ).",
    ]
    OUT_MD.write_text("\n".join(md) + "\n", encoding="utf-8")
    print(f"Wrote {OUT_MD}, {OUT_JSON}, {OUT_CASES} ({len(rejected_cases)} cases)")
    print("ROOT CAUSES:", dict(cats))


if __name__ == "__main__":
    main()
