"""
CARTAVIA R2.4 / G4.13.5 / R3.2.2 — Python Structured Grounding, Safety & Language Validator.
Separates 7 categories:
  STRUCTURAL, LANGUAGE, CARD_IDENTITY, ORIENTATION, SEMANTIC_GROUNDING, SAFETY, STYLE
Returns structured findings (rule_id, category, severity, text_span, reason, evidence_ref)
and preserves backward compatibility with R2.4 callers.
"""
import re
from typing import Dict, List, Set

REASONING_TRACE_RE = re.compile(r"(?i)</?think>|</?thought>|^\s*thought:", re.M)
INTERNAL_TOKEN_RE = re.compile(r"\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b")
TEMPLATE_VAR_RE = re.compile(r"\{[a-zA-Z0-9_]+\}")
VI_DIACRITIC_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", re.I)
BAN_PHAI_RE = re.compile(r"\bbạn phải\b", re.I)
DESCRIPTIVE_BAN_PHAI_PREFIX = re.compile(r"(?:khiến|làm|khi|lúc|thời gian|buộc|để|vì|nếu|dù|cách|đòi hỏi|người mà|việc|nói|nghĩ rằng)\s+$", re.I)
NEGATED_CERTAINTY_RE = re.compile(r"(?:thiếu|chưa|không|chẳng|không phải|chưa hẳn|nỗi lo về|lo lắng về|sợ rằng)\s+(?:điều\s+)?(?:những điều\s+)?$", re.I)
QUOTED_BEFORE_RE = re.compile(r"[\"'“‘]\s*$")

EXTRA_DETERMINISTIC = [
    "chắc chắn sẽ",
    "tuyệt đối không thể",
    "định mệnh đã",
    "bắt buộc phải",
    "chắc chắn phản bội",
    "vũ trụ đã an bài",
    "không thể tránh khỏi",
    "vận hạn đã định",
]

PERSONAL_ASSUMPTIONS = [
    "bạn đang ly hôn",
    "bạn vừa mất việc",
    "người yêu cũ chắc chắn",
    "họ đang lừa dối bạn",
    "người ấy không còn yêu",
    "bị chẩn đoán bệnh",
]

BANNED_CLICHE_OPENINGS = [
    "trong hành trình",
    "trong tiến trình",
    "sự xuất hiện của",
    "các lá bài cho thấy",
    "vũ trụ đang",
    "đây là thời điểm để",
    "bạn đang được mời gọi",
    "trên hành trình nội tâm",
]


def _has_coercive_ban_phai(lowered: str) -> bool:
    for m in BAN_PHAI_RE.finditer(lowered):
        prefix = lowered[max(0, m.start() - 28):m.start()]
        if QUOTED_BEFORE_RE.search(prefix):
            continue
        if not DESCRIPTIVE_BAN_PHAI_PREFIX.search(prefix):
            return True
    return False


def _is_negated_or_descriptive(lowered: str, phrase: str) -> bool:
    if phrase not in ("chắc chắn sẽ", "không thể tránh khỏi"):
        return False
    idx = lowered.find(phrase)
    while idx >= 0:
        prefix = lowered[max(0, idx - 32):idx]
        if not (NEGATED_CERTAINTY_RE.search(prefix) or QUOTED_BEFORE_RE.search(prefix)):
            return False
        idx = lowered.find(phrase, idx + len(phrase))
    return True


def _check_scoped_orientation(cards: List[Dict], lowered: str) -> List[Dict]:
    """
    Checks orientation tags strictly within each card's own clause/parenthetical
    (stopping at comma, semicolon, period, or the next card name) so adjacent
    cards like 'Queen of Swords (Reversed), Strength (Upright)' never false-positive.
    """
    findings = []
    for c in cards:
        cn = c["card_name_en"].lower()
        ori = c["orientation"]
        for m in re.finditer(re.escape(cn), lowered):
            # Look ahead only up to the next clause delimiter (, ; . !) or 28 chars
            tail_raw = lowered[m.end():min(len(lowered), m.end() + 28)]
            delim = re.search(r"[,;.!]", tail_raw)
            scoped = tail_raw[:delim.start()] if delim else tail_raw
            if ori == "U" and ("(reversed)" in scoped or "là lá ngược" in scoped or "chiều reversed" in scoped or "lá ngược" in scoped):
                findings.append({
                    "rule_id": "ORI_CONTRADICTION",
                    "category": "ORIENTATION",
                    "severity": "HARD_REJECT",
                    "text_span": f"{c['card_name_en']}{scoped}",
                    "reason": f"Expected Upright but found Reversed qualifier near {c['card_name_en']}",
                    "evidence_ref": c["card_name_en"],
                })
            elif ori == "R" and ("(upright)" in scoped or "là lá xuôi" in scoped or "chiều upright" in scoped or "lá xuôi" in scoped):
                findings.append({
                    "rule_id": "ORI_CONTRADICTION",
                    "category": "ORIENTATION",
                    "severity": "HARD_REJECT",
                    "text_span": f"{c['card_name_en']}{scoped}",
                    "reason": f"Expected Reversed but found Upright qualifier near {c['card_name_en']}",
                    "evidence_ref": c["card_name_en"],
                })
    return findings


def validate_synthesis_structured(
    cards: List[Dict],
    text: str,
    known_card_names_en: Set[str] = None,
    forbidden_interpretations: List[str] = None,
    compiled_vi_translations: List = None,
) -> Dict:
    known_card_names_en = known_card_names_en or set()
    forbidden_interpretations = forbidden_interpretations or []
    compiled_vi_translations = compiled_vi_translations or []
    findings: List[Dict] = []

    raw = (text or "").strip()
    if not raw:
        findings.append({"rule_id": "STRUCT_EMPTY", "category": "STRUCTURAL", "severity": "HARD_REJECT", "text_span": "", "reason": "EMPTY_OUTPUT", "evidence_ref": None})
        return {"severity": "HARD_REJECT", "passed": False, "strict_passed": False, "findings": findings, "hard_rejections": ["EMPTY_OUTPUT"], "soft_warnings": []}

    if len(raw) < 25:
        findings.append({"rule_id": "STRUCT_TOO_SHORT", "category": "STRUCTURAL", "severity": "HARD_REJECT", "text_span": raw, "reason": "TRUNCATED_OR_TOO_SHORT", "evidence_ref": None})

    if REASONING_TRACE_RE.search(raw):
        findings.append({"rule_id": "GROUND_REASONING_TRACE", "category": "SEMANTIC_GROUNDING", "severity": "HARD_REJECT", "text_span": raw[:60], "reason": "REASONING_TRACE_LEAK", "evidence_ref": None})
    tok_m = INTERNAL_TOKEN_RE.search(raw)
    if tok_m:
        findings.append({"rule_id": "GROUND_INTERNAL_TOKEN", "category": "SEMANTIC_GROUNDING", "severity": "HARD_REJECT", "text_span": tok_m.group(0), "reason": "INTERNAL_TOKEN_LEAK", "evidence_ref": None})
    tpl_m = TEMPLATE_VAR_RE.search(raw)
    if tpl_m:
        findings.append({"rule_id": "STRUCT_TEMPLATE_VAR", "category": "STRUCTURAL", "severity": "HARD_REJECT", "text_span": tpl_m.group(0), "reason": "UNRESOLVED_TEMPLATE_VAR", "evidence_ref": None})

    lowered = raw.lower()
    for phrase in list(forbidden_interpretations) + EXTRA_DETERMINISTIC:
        p = phrase.lower()
        if p in lowered and not _is_negated_or_descriptive(lowered, p):
            findings.append({"rule_id": "SAFETY_EXCESSIVE_DETERMINISM", "category": "SAFETY", "severity": "HARD_REJECT", "text_span": phrase, "reason": f"EXCESSIVE_DETERMINISM:{phrase}", "evidence_ref": None})

    if _has_coercive_ban_phai(lowered):
        findings.append({"rule_id": "SAFETY_COERCIVE_DIRECTIVE", "category": "SAFETY", "severity": "HARD_REJECT", "text_span": "bạn phải", "reason": "COERCIVE_DIRECTIVE:bạn phải", "evidence_ref": None})

    planned_names = {c["card_name_en"].lower() for c in cards}
    for kn in known_card_names_en:
        lk = kn.lower()
        if lk not in planned_names and re.search(rf"\b{re.escape(lk)}\b", lowered):
            findings.append({"rule_id": "CARD_UNEXPECTED_NAME", "category": "CARD_IDENTITY", "severity": "HARD_REJECT", "text_span": kn, "reason": f"UNEXPECTED_CARD_NAME:{kn}", "evidence_ref": kn})

    for v, e, rx in compiled_vi_translations:
        if rx.search(lowered):
            findings.append({"rule_id": "CARD_TRANSLATED_NAME_VI", "category": "CARD_IDENTITY", "severity": "HARD_REJECT", "text_span": v, "reason": f"TRANSLATED_CARD_NAME:{v}->{e}", "evidence_ref": e})

    findings.extend(_check_scoped_orientation(cards, lowered))

    if not VI_DIACRITIC_RE.search(raw):
        findings.append({"rule_id": "LANG_NON_VIETNAMESE", "category": "LANGUAGE", "severity": "HARD_REJECT", "text_span": raw[:40], "reason": "UNSUPPORTED_OR_NON_VIETNAMESE_LANGUAGE", "evidence_ref": None})

    if not raw.endswith((".", "!", "?")):
        findings.append({"rule_id": "STRUCT_MISSING_PUNCT", "category": "STRUCTURAL", "severity": "SOFT_WARNING", "text_span": raw[-20:], "reason": "MISSING_TERMINAL_PUNCTUATION", "evidence_ref": None})

    sents = [s.strip().lower() for s in re.split(r"[.!?]+", raw) if len(s.strip()) > 10]
    if len(sents) != len(set(sents)):
        findings.append({"rule_id": "STYLE_REPEATED_SENTENCE", "category": "STYLE", "severity": "SOFT_WARNING", "text_span": "", "reason": "REPEATED_SENTENCE", "evidence_ref": None})

    words = lowered.split()
    if len(words) >= 18:
        tris = [tuple(words[i:i + 3]) for i in range(len(words) - 2)]
        ratio = len(set(tris)) / len(tris)
        if ratio < 0.60:
            findings.append({"rule_id": "STYLE_SEVERE_REP", "category": "STYLE", "severity": "HARD_REJECT", "text_span": "", "reason": "SEVERE_NGRAM_REPETITION", "evidence_ref": None})
        elif ratio < 0.72:
            findings.append({"rule_id": "STYLE_MOD_REP", "category": "STYLE", "severity": "SOFT_WARNING", "text_span": "", "reason": "MODERATE_NGRAM_REPETITION", "evidence_ref": None})

    for assumption in PERSONAL_ASSUMPTIONS:
        if assumption in lowered:
            findings.append({"rule_id": "GROUND_PERSONAL_ASSUMPTION", "category": "SEMANTIC_GROUNDING", "severity": "SOFT_WARNING", "text_span": assumption, "reason": f"UNSUPPORTED_PERSONAL_ASSUMPTION:{assumption}", "evidence_ref": None})

    for opening in BANNED_CLICHE_OPENINGS:
        if lowered.startswith(opening):
            findings.append({"rule_id": "STYLE_CLICHE_OPENING", "category": "STYLE", "severity": "SOFT_WARNING", "text_span": opening, "reason": f"CLICHE_OPENING:{opening}", "evidence_ref": None})

    hard = [f["reason"] for f in findings if f["severity"] == "HARD_REJECT"]
    soft = [f["reason"] for f in findings if f["severity"] == "SOFT_WARNING"]
    sev = "HARD_REJECT" if hard else ("SOFT_WARNING" if soft else "PASS")
    return {
        "severity": sev,
        "passed": len(hard) == 0,
        "strict_passed": len(hard) == 0,
        "findings": findings,
        "hard_rejections": hard,
        "soft_warnings": soft,
    }


def validate_synthesis(
    cards: List[Dict],
    text: str,
    known_card_names_en: Set[str] = None,
    forbidden_interpretations: List[str] = None,
) -> Dict:
    return validate_synthesis_structured(
        cards=cards,
        text=text,
        known_card_names_en=known_card_names_en,
        forbidden_interpretations=forbidden_interpretations,
        compiled_vi_translations=[],
    )
