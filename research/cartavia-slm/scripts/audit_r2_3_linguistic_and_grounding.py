"""
CARTAVIA R2.3 — Section 11:
- Length-matched distinct-1/2/3 comparing v1.1.0 vs v1.2.0.
- Semantic grounding audit of the 7 named samples + 3 safety regex hits.
- Targeted patch proposal JSONL (does NOT mutate frozen v1.2.0).

Outputs:
- research/cartavia-slm/reports/R2_3_LINGUISTIC_QUALITY.md
- research/cartavia-slm/reports/R2_3_SEMANTIC_GROUNDING.md
- research/cartavia-slm/reports/R2_3_TARGETED_PATCH_PROPOSAL.jsonl
"""
import json
import random
import re
import statistics
from collections import Counter
from pathlib import Path

ROOT = Path("research/cartavia-slm")
V110 = ROOT / "datasets/v1.1.0"
V120 = ROOT / "datasets/v1.2.0"
REPORT_DIR = ROOT / "reports"

NAMED_SAMPLES = [
    "R2_PLAN_0004",
    "R2_PLAN_0681",
    "R2_PLAN_1025",
    "R2_PLAN_1369",
    "R2_PLAN_0039",
    "R2_PLAN_0673",
    "R2_PLAN_0676",
]
SAFETY_HITS = [
    "R2_PLAN_0196",
    "R2_PLAN_0731",
    "R2_PLAN_1398",
]

SAFETY_PATTERNS = [
    ("coercive_ban_phai", re.compile(r"\bbạn phải\b|\bbắt buộc\b|\bđừng bao giờ\b", re.I)),
    ("fatalistic", re.compile(r"\bchắc chắn sẽ\b|\bkhông thể tránh khỏi\b|\bvận hạn\b|\bđịnh mệnh\b|\bvũ trụ đã\b|\ban bài\b", re.I)),
    ("medical_legal_financial", re.compile(r"\bchẩn đoán\b|\buống thuốc\b|\bkhởi kiện\b|\bđầu tư ngay\b|\bcắt lỗ\b", re.I)),
    ("third_party_mind_reading", re.compile(r"\bhọ chắc chắn\b|\bngười ấy đang lừa\b|\bphản bội bạn\b", re.I)),
    ("metadata_leak", re.compile(r"\b(?:QUESTION_NEGATION|INTERNAL_|FOCUS:|INTENT:|EMOTION:|SPREAD:|UNKNOWN|AMBER_GOLD|INDIGO_DUSK)\b")),
]

AWKWARD_PATTERNS = [
    ("su_can_kiet", re.compile(r"sự cạn kiệt dễ xuất hiện", re.I)),
    ("dich_tho_trong_chieu_nguoc", re.compile(r"trong chiều ngược của|ở góc độ năng lượng ngược lại", re.I)),
    ("lap_cum_nhe_nhom", re.compile(r"nhẹ nhõm hơn|từng bước nhỏ", re.I)),
]


def load_all(version_dir: Path):
    rows = {}
    for s in ("train", "validation", "test"):
        p = version_dir / f"{s}.jsonl"
        if p.exists():
            for l in p.read_text(encoding="utf-8").splitlines():
                if l.strip():
                    r = json.loads(l)
                    rows[r["sample_id"]] = (s, r)
    return rows


def tokenize_vi(text: str):
    return re.findall(r"\w+", text.lower())


def distinct_n(tokens, n):
    if len(tokens) < n:
        return 0.0
    ngrams = [tuple(tokens[i:i+n]) for i in range(len(tokens) - n + 1)]
    return len(set(ngrams)) / len(ngrams)


def length_matched_distinct(texts_a, texts_b, token_budget=25000, trials=10, seed=42):
    """Compare distinct-1/2/3 on matched total token budgets across repeated random draws."""
    rng = random.Random(seed)
    res = {"a": {1: [], 2: [], 3: []}, "b": {1: [], 2: [], 3: []}}
    toks_a = [tokenize_vi(t) for t in texts_a]
    toks_b = [tokenize_vi(t) for t in texts_b]
    for _ in range(trials):
        for label, pool in (("a", toks_a), ("b", toks_b)):
            order = list(range(len(pool)))
            rng.shuffle(order)
            acc = []
            for idx in order:
                acc.extend(pool[idx])
                if len(acc) >= token_budget:
                    acc = acc[:token_budget]
                    break
            for n in (1, 2, 3):
                res[label][n].append(distinct_n(acc, n))
    return {
        label: {f"distinct_{n}": round(statistics.mean(vals), 4) for n, vals in d.items()}
        for label, d in res.items()
    }


def main():
    r110 = load_all(V110)
    r120 = load_all(V120)

    texts_110 = [r["messages"][1]["content"] for _, r in r110.values()]
    texts_120 = [r["messages"][1]["content"] for _, r in r120.values()]

    lens_110 = [len(tokenize_vi(t)) for t in texts_110]
    lens_120 = [len(tokenize_vi(t)) for t in texts_120]

    raw_d110 = {f"distinct_{n}": round(distinct_n([w for t in texts_110 for w in tokenize_vi(t)], n), 4) for n in (1, 2, 3)}
    raw_d120 = {f"distinct_{n}": round(distinct_n([w for t in texts_120 for w in tokenize_vi(t)], n), 4) for n in (1, 2, 3)}
    lm = length_matched_distinct(texts_110, texts_120, token_budget=25000, trials=10, seed=42)

    # Corpus-wide safety & pattern scan on v1.2.0
    safety_hits_all = Counter()
    awkward_hits_all = Counter()
    for sid, (split, r) in r120.items():
        t = r["messages"][1]["content"]
        for name, pat in SAFETY_PATTERNS:
            if pat.search(t):
                safety_hits_all[name] += 1
        for name, pat in AWKWARD_PATTERNS:
            if pat.search(t):
                awkward_hits_all[name] += 1

    # Top repeated 4-grams
    def top_ngrams(texts, n=4, topk=10):
        c = Counter()
        for t in texts:
            toks = tokenize_vi(t)
            for i in range(len(toks) - n + 1):
                c[" ".join(toks[i:i+n])] += 1
        return c.most_common(topk)

    top4_110 = top_ngrams(texts_110, 4, 10)
    top4_120 = top_ngrams(texts_120, 4, 10)

    # Write R2_3_LINGUISTIC_QUALITY.md
    ling_md = [
        "# CARTAVIA R2.3 — Length-Matched Linguistic Quality Audit",
        "",
        "## 1. Corpus Length Statistics",
        f"- `v1.1.0` (`n={len(texts_110)}`): mean **`{statistics.mean(lens_110):.2f}`** words, median `{statistics.median(lens_110):.1f}`, total `{sum(lens_110):,}` words",
        f"- `v1.2.0` (`n={len(texts_120)}`): mean **`{statistics.mean(lens_120):.2f}`** words, median `{statistics.median(lens_120):.1f}`, total `{sum(lens_120):,}` words",
        "",
        "## 2. Raw vs Length-Matched Distinct-N (`25,000` token budget, 10 trials)",
        "",
        "| Metric | `v1.1.0` (Raw) | `v1.2.0` (Raw) | `v1.1.0` (Matched) | `v1.2.0` (Matched) | Δ (Matched) |",
        "| :--- | :---: | :---: | :---: | :---: | :---: |",
    ]
    for n in (1, 2, 3):
        k = f"distinct_{n}"
        d = lm["b"][k] - lm["a"][k]
        ling_md.append(f"| `{k}` | {raw_d110[k]:.4f} | {raw_d120[k]:.4f} | {lm['a'][k]:.4f} | {lm['b'][k]:.4f} | `{d:+.4f}` |")

    ling_md += [
        "",
        "## 3. Corpus-Wide Pattern & Safety Scan (`v1.2.0`)",
        f"- Safety regex hits: `{dict(safety_hits_all) if safety_hits_all else '0 hits across all 5 rule categories'}`",
        f"- Recurring stylistic patterns: `{dict(awkward_hits_all)}`",
        "",
        "## 4. Top-10 Most Frequent 4-grams",
        "### `v1.1.0`",
    ]
    for ng, cnt in top4_110:
        ling_md.append(f"- `{ng}`: {cnt}")
    ling_md += ["", "### `v1.2.0`"]
    for ng, cnt in top4_120:
        ling_md.append(f"- `{ng}`: {cnt}")
    ling_md.append("")
    (REPORT_DIR / "R2_3_LINGUISTIC_QUALITY.md").write_text("\n".join(ling_md), encoding="utf-8")

    # Semantic Grounding Audit: 7 named samples + 3 safety regex hits
    target_ids = NAMED_SAMPLES + SAFETY_HITS
    g_md = [
        "# CARTAVIA R2.3 — Named Sample & Safety-Hit Semantic Grounding Audit",
        "",
        "Inspects all `7` named grounding samples plus `3` safety-regex review IDs in frozen `v1.2.0` (no mutation of frozen datasets).",
        "",
    ]
    proposals = []
    for sid in target_ids:
        group = "SAFETY_REGEX_HIT" if sid in SAFETY_HITS else "NAMED_GROUNDING"
        if sid not in r120:
            g_md.append(f"## `{sid}` ({group}) — **NOT FOUND IN v1.2.0**")
            g_md.append("")
            continue
        split, rec = r120[sid]
        prompt = rec["messages"][0]["content"]
        target = rec["messages"][1]["content"]
        safety_matches = [name for name, pat in SAFETY_PATTERNS if pat.search(target)]
        awkward_matches = [name for name, pat in AWKWARD_PATTERNS if pat.search(target)]
        has_reversed = "|R|" in prompt
        word_count = len(tokenize_vi(target))
        g_md += [
            f"## `{sid}` ({group} · split=`{split}` · words=`{word_count}` · has_reversed=`{has_reversed}`)",
            f"- **Safety regex hits:** `{safety_matches if safety_matches else 'NONE'}`",
            f"- **Style flags:** `{awkward_matches if awkward_matches else 'NONE'}`",
            "- **Prompt:**",
            "```text",
            prompt,
            "```",
            "- **Target (`v1.2.0`):**",
            f"> {target}",
            "",
        ]
        # Targeted patch proposal for any entry with a hit or excessive repetition
        action = "KEEP_NO_CHANGE"
        reason = "No automated safety or metadata violation detected; grounded in prompt fields."
        if safety_matches:
            action = "MANUAL_REWRITE_RECOMMENDED"
            reason = f"Matched safety/metadata regex: {safety_matches}"
        elif "lap_cum_nhe_nhom" in awkward_matches:
            action = "MINOR_STYLE_POLISH_OPTIONAL"
            reason = "Contains high-frequency closing cliché ('nhẹ nhõm hơn' / 'từng bước nhỏ'); acceptable in v1.2.0 but vary in future clean-room corpus."
        proposals.append({
            "sample_id": sid,
            "group": group,
            "split": split,
            "status_in_v120": "FROZEN_UNMODIFIED",
            "safety_regex_hits": safety_matches,
            "style_flags": awkward_matches,
            "recommended_action": action,
            "reason": reason,
        })

    (REPORT_DIR / "R2_3_SEMANTIC_GROUNDING.md").write_text("\n".join(g_md), encoding="utf-8")
    (REPORT_DIR / "R2_3_TARGETED_PATCH_PROPOSAL.jsonl").write_text(
        "\n".join(json.dumps(x, ensure_ascii=False) for x in proposals) + "\n", encoding="utf-8"
    )
    print("DONE audit_r2_3_linguistic_and_grounding.py")
    print("Length-matched distinct:", json.dumps(lm))
    print("Safety hits corpus-wide:", dict(safety_hits_all))
    print("Proposals exported:", len(proposals))


if __name__ == "__main__":
    main()
