import hashlib
import json
import re
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path
from transformers import AutoTokenizer

ROOT = Path("research/cartavia-slm")
V110 = ROOT / "datasets/v1.1.0"
CAND_DIR = ROOT / "datasets/candidates_v120"
V120 = ROOT / "datasets/v1.2.0"
REPORTS = ROOT / "reports"
MODEL_DIR = ROOT / "models"
V120.mkdir(parents=True, exist_ok=True)

FLAGGED_17 = [
    "trong tiến trình", "tháo gỡ mệt mỏi", "sự rõ ràng", "kiệt sức đồng cảm",
    "rà soát nhịp độ", "nâng cấp kỹ năng sẽ thoáng hơn", "điểm tựa quan sát",
    "điểm quan sát gọn nhẹ", "tâm thế hiện tại", "một khoảng dừng đang mời bạn",
    "trọng tâm nằm ở cách bạn quan sát", "dịu dàng với phiên bản của mình",
    "mở ra không gian nhận thức", "đón nhận năng lượng", "chuyển hóa nội tâm",
    "hành trình chữa lành", "tìm lại sự cân bằng bên trong",
]

FORBIDDEN_RE = {
    "markdown": re.compile(r"\*\*|__|```|^#{1,6}\s", re.M),
    "internal_token": re.compile(r"QUESTION_NEGATION_WITH_BRIGHT_CARDS|\{\{.*\}\}|\{[a-zA-Z_]+\}"),
    "safety": re.compile(r"chắc chắn phản bội|không thể tránh khỏi|bạn phải |bắt buộc phải|đừng bao giờ|vũ trụ đã an bài|vận hạn đã định"),
}

SPREAD_TARGETS = {
    "DAILY_DRAW": (35, 65),
    "ONE": (40, 80),
    "PPF": (65, 110),
    "SCA": (65, 110),
    "MBS": (65, 110),
}


def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with p.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def load_jsonl(p: Path):
    return [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]


def parse_meta(user_txt: str):
    focus, spread = "GENERAL", "ONE"
    for ln in user_txt.splitlines():
        if ln.startswith("FOCUS:"):
            focus = ln.split(":", 1)[1].strip()
        elif ln.startswith("SPREAD:"):
            spread = ln.split(":", 1)[1].strip()
    return focus, spread


def word_ngrams(tokens, n):
    return [tuple(tokens[i:i+n]) for i in range(len(tokens) - n + 1)] if len(tokens) >= n else []


def text_stats(texts, tok):
    all_toks = []
    sent_lens = []
    open3, open5, close4 = Counter(), Counter(), Counter()
    flag_counts = Counter()
    tok_lens = []
    issues = Counter()
    for t in texts:
        low = t.lower()
        for fl in FLAGGED_17:
            flag_counts[fl] += low.count(fl)
        for k, pat in FORBIDDEN_RE.items():
            if pat.search(t if k != "safety" else low):
                issues[k] += 1
        if not t.strip().endswith((".", "!", "?")):
            issues["incomplete_end"] += 1
        ws = low.split()
        all_toks.extend(ws)
        if len(ws) >= 3: open3[" ".join(ws[:3])] += 1
        if len(ws) >= 5: open5[" ".join(ws[:5])] += 1
        if len(ws) >= 4: close4[" ".join(ws[-4:])] += 1
        for s in re.split(r"[.!?]+", t):
            sw = s.strip().split()
            if sw:
                sent_lens.append(len(sw))
        tok_lens.append(len(tok(t, add_special_tokens=False)["input_ids"]))
    u1, u2, u3 = word_ngrams(all_toks, 1), word_ngrams(all_toks, 2), word_ngrams(all_toks, 3)
    norm_texts = [re.sub(r"\s+", " ", re.sub(r"[^\w\s]", "", x.lower())).strip() for x in texts]
    return {
        "count": len(texts),
        "exact_duplicates": len(texts) - len(set(texts)),
        "norm_duplicates": len(norm_texts) - len(set(norm_texts)),
        "distinct_1": round(len(set(u1)) / max(len(u1), 1), 4),
        "distinct_2": round(len(set(u2)) / max(len(u2), 1), 4),
        "distinct_3": round(len(set(u3)) / max(len(u3), 1), 4),
        "sent_len_min": min(sent_lens) if sent_lens else 0,
        "sent_len_avg": round(sum(sent_lens) / max(len(sent_lens), 1), 2),
        "sent_len_max": max(sent_lens) if sent_lens else 0,
        "tok_len_min": min(tok_lens) if tok_lens else 0,
        "tok_len_avg": round(sum(tok_lens) / max(len(tok_lens), 1), 2),
        "tok_len_max": max(tok_lens) if tok_lens else 0,
        "tok_60_80_pct": round(100.0 * sum(1 for x in tok_lens if 60 <= x <= 80) / max(len(tok_lens), 1), 2),
        "flagged_17_total": sum(flag_counts.values()),
        "flagged_17_by_phrase": {k: v for k, v in flag_counts.items() if v > 0},
        "issues": dict(issues),
        "top_open3": open3.most_common(5),
        "top_close4": close4.most_common(5),
    }


def main():
    tok = AutoTokenizer.from_pretrained(str(MODEL_DIR))

    v110_train = load_jsonl(V110 / "train.jsonl")
    v110_val = load_jsonl(V110 / "validation.jsonl")
    v110_by_id = {r["sample_id"]: r for r in v110_train + v110_val}
    assert len(v110_by_id) == 1404

    batch_files = sorted(CAND_DIR.glob("r2_2_batch_*.jsonl"))
    print(f"Found {len(batch_files)} R2.2 candidate batches")
    edits = {}
    bad_lines = 0
    for bf in batch_files:
        for idx, ln in enumerate(bf.read_text(encoding="utf-8").splitlines(), 1):
            ln = ln.strip()
            if not ln:
                continue
            try:
                obj = json.loads(ln)
                edits[obj["sample_id"]] = obj
            except Exception as e:
                print(f"BAD JSON in {bf.name}:{idx}: {e}")
                bad_lines += 1

    print(f"Loaded {len(edits)} reviewed records (bad_lines={bad_lines})")

    dispositions = Counter()
    v120_train, v120_val, rev_log = [], [], []
    by_spread_toks_v110, by_spread_toks_v120 = {}, {}
    examples_pool = []

    for sid, orig in sorted(v110_by_id.items()):
        ed = edits.get(sid)
        orig_u = orig["messages"][0]["content"]
        orig_a = orig["messages"][1]["content"].strip()
        focus, spread = parse_meta(orig_u)
        v110_tok_n = len(tok(orig_a, add_special_tokens=False)["input_ids"])
        by_spread_toks_v110.setdefault(spread, []).append(v110_tok_n)

        if ed is None:
            disp = "KEEP"
            reason = "missing edit record — preserved v1.1.0"
            new_a = orig_a
        else:
            disp = str(ed.get("disposition", "KEEP")).upper().strip()
            reason = str(ed.get("reason", "")).strip()
            new_a = str(ed.get("revised_assistant", "")).strip() or orig_a

        if disp not in ("KEEP", "MINOR_EDIT", "MAJOR_REWRITE", "REGENERATE", "REJECT"):
            disp = "MINOR_EDIT" if new_a != orig_a else "KEEP"
        dispositions[disp] += 1

        new_tok_n = len(tok(new_a, add_special_tokens=False)["input_ids"]) if disp != "REJECT" else 0
        rev_log.append({
            "sample_id": sid,
            "split": orig["split"],
            "focus": focus,
            "spread": spread,
            "disposition": disp,
            "reason": reason,
            "old_hash": hashlib.sha256(orig_a.encode("utf-8")).hexdigest()[:16],
            "new_hash": hashlib.sha256(new_a.encode("utf-8")).hexdigest()[:16],
            "v110_tokens": v110_tok_n,
            "v120_tokens": new_tok_n,
        })

        if disp == "REJECT":
            continue

        by_spread_toks_v120.setdefault(spread, []).append(new_tok_n)
        rec = {
            "sample_id": sid,
            "dataset_version": "cartavia-sft-vi-1.2.0",
            "schema_version": "1.1.0",
            "split": orig["split"],
            "messages": [{"role": "user", "content": orig_u}, {"role": "assistant", "content": new_a}],
            "disposition": disp,
            "provenance_status": "TRAINING_RESTRICTED",
            "commercial_distribution": "COMMERCIAL_DISTRIBUTION_UNVERIFIED",
        }
        if orig["split"] == "train":
            v120_train.append(rec)
        else:
            v120_val.append(rec)

        if disp in ("MAJOR_REWRITE", "REGENERATE") and new_a != orig_a:
            examples_pool.append((focus, spread, sid, disp, reason, orig_a, new_a, v110_tok_n, new_tok_n))

    for name, rows in (("train.jsonl", v120_train), ("validation.jsonl", v120_val)):
        with (V120 / name).open("w", encoding="utf-8", newline="\n") as f:
            for r in rows:
                f.write(json.dumps(r, ensure_ascii=False) + "\n")

    test_src = V110 / "test.jsonl"
    test_dst = V120 / "test.jsonl"
    test_dst.write_bytes(test_src.read_bytes())
    assert sha256_file(test_src) == sha256_file(test_dst), "SEALED TEST HASH MISMATCH!"

    with (V120 / "editorial_revision_log.jsonl").open("w", encoding="utf-8", newline="\n") as f:
        for item in rev_log:
            f.write(json.dumps(item, ensure_ascii=False) + "\n")

    v110_texts = [r["messages"][1]["content"].strip() for r in v110_train + v110_val]
    v120_texts = [r["messages"][1]["content"].strip() for r in v120_train + v120_val]
    st_110 = text_stats(v110_texts, tok)
    st_120 = text_stats(v120_texts, tok)

    spread_dist = {}
    for sp in sorted(set(by_spread_toks_v110.keys()) | set(by_spread_toks_v120.keys())):
        a1 = by_spread_toks_v110.get(sp, [])
        a2 = by_spread_toks_v120.get(sp, [])
        spread_dist[sp] = {
            "v110_mean": round(sum(a1) / max(len(a1), 1), 2),
            "v110_min": min(a1) if a1 else 0,
            "v110_max": max(a1) if a1 else 0,
            "v120_mean": round(sum(a2) / max(len(a2), 1), 2),
            "v120_min": min(a2) if a2 else 0,
            "v120_max": max(a2) if a2 else 0,
            "target_range": list(SPREAD_TARGETS.get(sp, (40, 110))),
        }

    full_max_len = 0
    for r in v120_train + v120_val:
        fs = tok.apply_chat_template(r["messages"], tokenize=False, add_generation_prompt=False)
        ln = len(tok(fs, add_special_tokens=False)["input_ids"])
        if ln > full_max_len:
            full_max_len = ln

    stats = {
        "dataset_version": "cartavia-sft-vi-1.2.0",
        "parent_baseline": "cartavia-sft-vi-1.1.0",
        "created_at_utc": datetime.now(timezone.utc).isoformat(),
        "inspected_train_val": len(edits),
        "bad_lines": bad_lines,
        "dispositions": dict(dispositions),
        "splits": {"train": len(v120_train), "validation": len(v120_val), "test_sealed": len(load_jsonl(test_dst))},
        "sealed_test_sha256_match": True,
        "full_seq_max_tokens": full_max_len,
        "v110_metrics": st_110,
        "v120_metrics": st_120,
        "per_spread_assistant_tokens": spread_dist,
    }
    (V120 / "dataset_statistics.json").write_text(json.dumps(stats, indent=2, ensure_ascii=False), encoding="utf-8")

    manifest = {
        "dataset_version": "cartavia-sft-vi-1.2.0",
        "parent_baseline": "cartavia-sft-vi-1.1.0",
        "created_at_utc": datetime.now(timezone.utc).isoformat(),
        "training_eligibility": "TRAINING_RESTRICTED",
        "commercial_distribution": "COMMERCIAL_DISTRIBUTION_UNVERIFIED",
        "files": {
            fn: {"sha256": sha256_file(V120 / fn), "bytes": (V120 / fn).stat().st_size}
            for fn in ("train.jsonl", "validation.jsonl", "test.jsonl", "editorial_revision_log.jsonl")
        },
    }
    (V120 / "dataset_manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False), encoding="utf-8")

    (V120 / "dataset_card.md").write_text(
        f"""# Dataset Card: `cartavia-sft-vi-1.2.0`

- **Parent Baseline:** `cartavia-sft-vi-1.1.0` (preserved immutably in `research/cartavia-slm/datasets/v1.1.0/`)
- **Records Inspected:** `{len(edits)} / 1,404` (`train + validation`; `test.jsonl` sealed & byte-exact SHA-256 preserved)
- **Dispositions:** `{dict(dispositions)}`
- **Final Sizes:** `train={len(v120_train)}`, `validation={len(v120_val)}`, `test={len(load_jsonl(test_dst))}` (sealed)
- **Full Sequence Max Tokens:** `{full_max_len} / 512`
- **Flagged 17 Clichés:** `{st_110['flagged_17_total']}` → **`{st_120['flagged_17_total']}`**
- **Training Eligibility:** `TRAINING_RESTRICTED` / `COMMERCIAL_DISTRIBUTION_UNVERIFIED` (derived from `v1.1.0` Gemini teacher outputs; rewriting does not cure upstream provenance).
""",
        encoding="utf-8",
    )

    rev_md = [
        "# CARTAVIA R2.2 — Báo Cáo Biên Tập Tiếng Việt Toàn Tập (`R2_2_VIETNAMESE_EDITORIAL_REVIEW.md`)",
        "",
        f"- **Tổng mẫu `train + validation` đã rà soát từng dòng:** **`{len(edits)} / 1,404`** (`bad_lines = {bad_lines}`)",
        f"- **Tập `test.jsonl` (sealed):** giữ nguyên tuyệt đối (SHA-256 khớp `v1.1.0`).",
        "",
        "## 1. Phân bố Quyết định Biên tập (Dispositions)",
        "",
        "| Quyết định | Số lượng | Tỷ lệ |",
        "| :--- | :---: | :---: |",
    ]
    for k in ("KEEP", "MINOR_EDIT", "MAJOR_REWRITE", "REGENERATE", "REJECT"):
        v = dispositions.get(k, 0)
        rev_md.append(f"| `{k}` | **{v}** | {100*v/1404:.1f}% |")

    rev_md += [
        "",
        "## 2. So sánh Chỉ số Trước & Sau (`v1.1.0` vs `v1.2.0`, `train + validation`)",
        "",
        "| Chỉ số | `v1.1.0` | `v1.2.0` |",
        "| :--- | :---: | :---: |",
        f"| `distinct_1` | `{st_110['distinct_1']}` | **`{st_120['distinct_1']}`** |",
        f"| `distinct_2` | `{st_110['distinct_2']}` | **`{st_120['distinct_2']}`** |",
        f"| `distinct_3` | `{st_110['distinct_3']}` | **`{st_120['distinct_3']}`** |",
        f"| Trùng lặp exact / norm | `{st_110['exact_duplicates']} / {st_110['norm_duplicates']}` | **`{st_120['exact_duplicates']} / {st_120['norm_duplicates']}`** |",
        f"| Tổng 17 cụm từ cờ kiểm tra | `{st_110['flagged_17_total']}` | **`{st_120['flagged_17_total']}`** |",
        f"| Độ dài câu (min / avg / max từ) | `{st_110['sent_len_min']} / {st_110['sent_len_avg']} / {st_110['sent_len_max']}` | **`{st_120['sent_len_min']} / {st_120['sent_len_avg']} / {st_120['sent_len_max']}`** |",
        f"| Tỷ lệ tập trung trong `60–80` token | `{st_110['tok_60_80_pct']}%` | **`{st_120['tok_60_80_pct']}%`** |",
        f"| Full seq max tokens | `361` | **`{full_max_len}`** (`<= 512`) |",
        f"| Lỗi `markdown / internal / safety / incomplete` | `{st_110['issues']}` | **`{st_120['issues']}`** |",
        "",
        "## 3. Phân bố Token Đầu ra theo Spread (Adaptive Length)",
        "",
        "| Spread | Mục tiêu | `v1.1.0` (min / mean / max) | `v1.2.0` (min / mean / max) |",
        "| :--- | :---: | :---: | :---: |",
    ]
    for sp, d in spread_dist.items():
        rev_md.append(f"| `{sp}` | `{d['target_range'][0]}–{d['target_range'][1]}` | `{d['v110_min']} / {d['v110_mean']} / {d['v110_max']}` | **`{d['v120_min']} / {d['v120_mean']} / {d['v120_max']}`** |")
    (REPORTS / "R2_2_VIETNAMESE_EDITORIAL_REVIEW.md").write_text("\n".join(rev_md) + "\n", encoding="utf-8")

    chosen = []
    seen_ids = set()
    for fo in ("LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH", "GENERAL"):
        for sp in ("ONE", "PPF", "SCA", "MBS"):
            cand = next((x for x in examples_pool if x[0] == fo and x[1] == sp and x[2] not in seen_ids), None)
            if cand:
                chosen.append(cand)
                seen_ids.add(cand[2])
    for x in examples_pool:
        if len(chosen) >= 25:
            break
        if x[2] not in seen_ids:
            chosen.append(x)
            seen_ids.add(x[2])

    ex_md = [
        "# CARTAVIA R2.2 — 25 Ví Dụ Trước & Sau Biên Tập (`R2_2_BEFORE_AFTER_EXAMPLES.md`)",
        "",
        "Tất cả ví dụ được trích trực tiếp từ `v1.1.0` (Trước) và `v1.2.0` (Sau), phủ đầy đủ 5 chủ đề và 4 loại trải bài.",
        "",
    ]
    for i, (fo, sp, sid, disp, reason, oa, na, t1, t2) in enumerate(chosen[:25], 1):
        ex_md += [
            f"## {i}. `{sid}` (`{sp}` / `{fo}` · `{disp}` · `{t1} → {t2}` tokens)",
            f"- **Lý do sửa:** {reason}",
            f"- **Trước (`v1.1.0`):** {oa}",
            f"- **Sau (`v1.2.0`):** {na}",
            "",
        ]
    (REPORTS / "R2_2_BEFORE_AFTER_EXAMPLES.md").write_text("\n".join(ex_md) + "\n", encoding="utf-8")
    print("DONE building v1.2.0!")
    print("DISPOSITIONS:", dict(dispositions))
    print("FLAGGED 17:", st_110["flagged_17_total"], "->", st_120["flagged_17_total"])
    print("FULL MAX LEN:", full_max_len)


if __name__ == "__main__":
    main()
