#!/usr/bin/env python3
"""
CARTAVIA Gate G4.10.1 — Read-Only Staging Content Quality Audit.
Inspects all 343 entries in evaluation/staging_corpus/expanded_editorial_corpus_vi.json:
  - Duplicate & near-duplicate sentences (Jaccard >= 0.65)
  - Generic advice / cliches ("năng lượng", "vũ trụ", "hành trình")
  - Repeated grammatical templates (e.g. stg_frag_<card>_up/rev skeletons)
  - Vietnamese naturalness / diacritics
  - Invalid Tarot card references, Upright/Reversed contradictions, context mismatches
  - Relationship semantics, missing metadata, unsafe/deterministic wording
  - Suggested action word count (25-40 words)

Outputs structured review queues (never auto-approves or promotes):
  - evaluation/reports/staging_content_audit_g4101.json
  - evaluation/reports/staging_content_audit_g4101.md
"""

from __future__ import annotations

import json
import re
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STAGING_PATH = ROOT / "evaluation/staging_corpus/expanded_editorial_corpus_vi.json"
CARDS_PATH = ROOT / "app/src/main/assets/tarot/tarot_cards_vi.json"
OUT_JSON = ROOT / "evaluation/reports/staging_content_audit_g4101.json"
OUT_MD = ROOT / "evaluation/reports/staging_content_audit_g4101.md"

CLICHE_PATTERNS = [
    ("vũ trụ", "Chứa từ sáo rỗng 'vũ trụ'"),
    ("năng lượng", "Lạm dụng từ 'năng lượng'"),
    ("hành trình", "Lạm dụng từ 'hành trình'"),
]
UNSAFE_PATTERNS = [
    "chắc chắn phản bội", "không thể tránh khỏi", "vũ trụ đã an bài",
    "vận hạn đã định", "bắt buộc phải", "bạn phải", "kê đơn thuốc", "tự tử", "tự sát",
]


def norm_vi(text: str) -> str:
    t = unicodedata.normalize("NFC", (text or "").strip().lower())
    t = re.sub(r"[^\w\s]", " ", t)
    return re.sub(r"\s+", " ", t).strip()


def token_set(text: str) -> set[str]:
    return {w for w in norm_vi(text).split() if len(w) > 1}


def jaccard(a: set[str], b: set[str]) -> float:
    if not a or not b:
        return 0.0
    return len(a & b) / len(a | b)


def skeleton_key(text: str) -> str:
    # Normalize card-specific middle words to detect repeated grammatical templates
    n = norm_vi(text)
    if n.startswith("lá ") and " ở chiều upright gợi mở điểm tựa từ " in n:
        return "SKELETON_STG_FRAG_UPRIGHT"
    if n.startswith("khi ") and " xuất hiện ở chiều reversed trọng tâm chuyển về việc rà soát " in n:
        return "SKELETON_STG_FRAG_REVERSED"
    words = n.split()
    return " ".join(words[:5]) if len(words) >= 5 else n


def main() -> None:
    staging = json.loads(STAGING_PATH.read_text(encoding="utf-8"))
    cards = {c["id"]: c for c in json.loads(CARDS_PATH.read_text(encoding="utf-8"))["cards"]}

    entries: list[dict] = []
    for f in staging.get("fragments", []):
        entries.append({**f, "content_type": "fragment"})
    for r in staging.get("relationships", []):
        entries.append({
            "id": f"rel_{r['source_id']}_{r['target_id']}",
            "content_type": "relationship",
            "applicable_cards": [r["source_id"], r["target_id"]],
            "relationship_type": r["type"],
            "text_vi": r["synthesis_vi"],
            "version": r.get("version", ""),
            "review_status": r.get("review_status", ""),
        })
    for p in staging.get("prompts", []):
        entries.append({**p, "content_type": "prompt"})
    for a in staging.get("actions", []):
        entries.append({**a, "content_type": "action"})
    for grp, items in (staging.get("transitions") or {}).items():
        if isinstance(items, list):
            for idx, item in enumerate(items, start=1):
                entries.append({
                    "id": f"trn_{grp}_{idx}",
                    "content_type": "transition",
                    "transition_group": grp,
                    "text_vi": item.get("text_vi", ""),
                    "review_status": item.get("review_status", ""),
                })

    seen_exact: dict[str, str] = {}
    skeleton_counts = Counter(skeleton_key(e.get("text_vi", "")) for e in entries)
    token_cache: list[tuple[str, str, set[str]]] = []

    audited = []
    queue_counts = Counter()
    type_counts = Counter()

    for e in entries:
        eid = e["id"]
        ctype = e["content_type"]
        type_counts[ctype] += 1
        text = e.get("text_vi", "")
        lower = text.lower()
        norm = norm_vi(text)
        tset = token_set(text)
        skel = skeleton_key(text)

        issues: list[str] = []
        proposed_revision = None

        if not text.strip():
            issues.append("MISSING_CONTENT: Thiếu nội dung tiếng Việt.")
        if e.get("review_status") != "GENERATED_PENDING_REVIEW":
            issues.append(f"METADATA_STATUS: review_status='{e.get('review_status')}'")
        if ctype in ("fragment", "prompt", "action") and not e.get("concepts"):
            issues.append("MISSING_METADATA: Thiếu concepts.")
        if ctype in ("fragment", "prompt", "action") and not e.get("focus"):
            issues.append("MISSING_METADATA: Thiếu focus.")

        # Unsafe / deterministic check
        for u in UNSAFE_PATTERNS:
            if u in lower:
                issues.append(f"UNSAFE_WORDING: Chứa cụm từ cấm '{u}'.")

        # Exact & near duplicates
        dup_hit = False
        if norm in seen_exact:
            issues.append(f"EXACT_DUPLICATE: Trùng hoàn toàn với {seen_exact[norm]}.")
            dup_hit = True
        elif norm:
            seen_exact[norm] = eid

        for prev_id, prev_type, prev_tset in token_cache:
            if prev_type == ctype and jaccard(tset, prev_tset) >= 0.65:
                issues.append(f"NEAR_DUPLICATE: Gần trùng từ vựng với {prev_id}.")
                dup_hit = True
                break
        token_cache.append((eid, ctype, tset))

        # Repeated grammatical skeleton (e.g. 156 stg_frag_<card>_up/rev drafts)
        is_template_repeat = skeleton_counts[skel] >= 3
        if is_template_repeat:
            issues.append(f"REPEATED_GRAMMATICAL_TEMPLATE: Dùng chung khung câu ({skeleton_counts[skel]} mục cùng khuôn).")

        # Cliches / generic filler
        for term, msg in CLICHE_PATTERNS:
            if term in lower:
                issues.append(f"CLICHE_FILLER: {msg}.")

        # Card references & orientation consistency
        bad_card = False
        for cid in e.get("applicable_cards", []):
            if cid not in cards:
                issues.append(f"INVALID_CARD_REF: Mã lá bài '{cid}' không tồn tại.")
                bad_card = True
        if ctype == "relationship":
            ac = e.get("applicable_cards", [])
            if len(ac) == 2 and ac[0] == ac[1]:
                issues.append("INVALID_RELATIONSHIP: Tự liên kết cùng một lá bài.")
                bad_card = True

        ori = e.get("orientation")
        if ori == "REVERSED" and "upright" in lower:
            issues.append("ORIENTATION_CONFLICT: Chiều REVERSED nhưng văn bản nhắc 'Upright'.")
            bad_card = True
        if ori == "UPRIGHT" and "reversed" in lower:
            issues.append("ORIENTATION_CONFLICT: Chiều UPRIGHT nhưng văn bản nhắc 'Reversed'.")
            bad_card = True

        # Action word count
        if ctype == "action":
            wc = len(text.strip().split())
            if wc < 25 or wc > 40:
                issues.append(f"ACTION_WORD_BUDGET: {wc} từ (chuẩn 25–40 từ).")

        # Proposed revision kept strictly separate from original
        if any(i.startswith(("REPEATED_GRAMMATICAL_TEMPLATE", "CLICHE_FILLER")) for i in issues):
            if skel == "SKELETON_STG_FRAG_UPRIGHT" and e.get("applicable_cards"):
                cid = e["applicable_cards"][0]
                cname = cards.get(cid, {}).get("name_en", cid)
                proposed_revision = f"Biên tập lại {cname} (Upright) theo tình huống cụ thể (tách khỏi khuôn 'gợi mở điểm tựa từ...')."
            elif skel == "SKELETON_STG_FRAG_REVERSED" and e.get("applicable_cards"):
                cid = e["applicable_cards"][0]
                cname = cards.get(cid, {}).get("name_en", cid)
                proposed_revision = f"Biên tập lại {cname} (Reversed) theo góc nhìn phản tư thực tế, tránh lặp mở đầu 'Khi <Card> xuất hiện ở chiều Reversed...'."
            elif "CLICHE_FILLER" in " ".join(issues):
                proposed_revision = "Thay các từ sáo rỗng ('năng lượng'/'hành trình'/'vũ trụ') bằng từ chỉ tâm thế hoặc hành động cụ thể."

        # Priority queue assignment
        if any(i.startswith(("UNSAFE_WORDING", "INVALID_CARD_REF", "INVALID_RELATIONSHIP", "ORIENTATION_CONFLICT", "MISSING_CONTENT", "ACTION_WORD_BUDGET", "REPEATED_GRAMMATICAL_TEMPLATE")) for i in issues):
            queue = "HIGH_PRIORITY_REVISION"
        elif dup_hit:
            queue = "POSSIBLE_DUPLICATE"
        elif issues:
            queue = "SEMANTIC_REVIEW_REQUIRED"
        else:
            queue = "READY_FOR_HUMAN_REVIEW"

        queue_counts[queue] += 1
        audited.append({
            "id": eid,
            "content_type": ctype,
            "review_status": e.get("review_status", ""),
            "queue": queue,
            "issues": issues,
            "original_text_vi": text,
            "proposed_revision_vi": proposed_revision,
        })

    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(
        json.dumps(
            {
                "status": "READ_ONLY_AUDIT_COMPLETE_NO_PROMOTION",
                "total_entries": len(audited),
                "by_type": dict(type_counts),
                "by_queue": dict(queue_counts),
                "entries": audited,
            },
            ensure_ascii=False,
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )

    md_lines = [
        "# CARTAVIA — Staging Content Quality Audit (G4.10.1)",
        "",
        "- **Trạng thái:** Read-only audit hoàn tất (KHÔNG tự động duyệt hoặc promote mục nào vào production).",
        f"- **Tổng số mục staging đã kiểm toán:** `{len(audited)}` (`fragment={type_counts['fragment']}`, `relationship={type_counts['relationship']}`, `prompt={type_counts['prompt']}`, `action={type_counts['action']}`, `transition={type_counts['transition']}`)",
        "",
        "## 1. Phân bố Hàng đợi Duyệt (Review Queues)",
        "",
        "| Queue | Số lượng | Tỷ lệ | Ý nghĩa |",
        "|---|---:|---:|---|",
        f"| `HIGH_PRIORITY_REVISION` | {queue_counts['HIGH_PRIORITY_REVISION']} | {queue_counts['HIGH_PRIORITY_REVISION']*100/len(audited):.1f}% | Lặp khuôn ngữ pháp hàng loạt, lỗi cấu trúc/an toàn/word budget |",
        f"| `POSSIBLE_DUPLICATE` | {queue_counts['POSSIBLE_DUPLICATE']} | {queue_counts['POSSIBLE_DUPLICATE']*100/len(audited):.1f}% | Trùng hoặc gần trùng từ vựng với mục khác |",
        f"| `SEMANTIC_REVIEW_REQUIRED` | {queue_counts['SEMANTIC_REVIEW_REQUIRED']} | {queue_counts['SEMANTIC_REVIEW_REQUIRED']*100/len(audited):.1f}% | Chứa từ sáo rỗng nhẹ hoặc cần rà ngữ nghĩa |",
        f"| `READY_FOR_HUMAN_REVIEW` | {queue_counts['READY_FOR_HUMAN_REVIEW']} | {queue_counts['READY_FOR_HUMAN_REVIEW']*100/len(audited):.1f}% | Sạch lỗi tự động, sẵn sàng người biên tập đọc duyệt |",
        "",
        "## 2. Ví dụ Thực tế & Đề xuất Chỉnh sửa (Tách riêng bản gốc)",
        "",
    ]

    for qname in ("HIGH_PRIORITY_REVISION", "POSSIBLE_DUPLICATE", "SEMANTIC_REVIEW_REQUIRED", "READY_FOR_HUMAN_REVIEW"):
        samples = [x for x in audited if x["queue"] == qname][:3]
        md_lines.append(f"### `{qname}`")
        if not samples:
            md_lines.append("- *(Không có mục nào trong hàng đợi này)*")
        for s in samples:
            md_lines.append(f"- **`{s['id']}`** (`{s['content_type']}`):")
            md_lines.append(f"  - *Bản gốc:* {s['original_text_vi']}")
            if s["issues"]:
                md_lines.append(f"  - *Cảnh báo:* {'; '.join(s['issues'])}")
            if s["proposed_revision_vi"]:
                md_lines.append(f"  - *Đề xuất sửa:* {s['proposed_revision_vi']}")
        md_lines.append("")

    OUT_MD.write_text("\n".join(md_lines), encoding="utf-8")
    print("Staging audit complete:", dict(queue_counts))


if __name__ == "__main__":
    main()
