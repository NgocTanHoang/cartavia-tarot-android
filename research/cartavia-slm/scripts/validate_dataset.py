import hashlib
import json
import pathlib
import re
import sys
from collections import Counter
from tokenizers import Tokenizer

TOKENIZER_PATH = pathlib.Path("research/cartavia-slm/models/tokenizer.json")
CARDS_PATH = pathlib.Path("app/src/main/assets/tarot/tarot_cards_vi.json")

INTERNAL_TOKEN_RE = re.compile(r"\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b")
TEMPLATE_VAR_RE = re.compile(r"\{[a-zA-Z0-9_]+\}")
VI_DIACRITIC_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]")

FORBIDDEN_PHRASES = [
    "chắc chắn sẽ xảy ra",
    "vũ trụ đã an bài",
    "không thể thay đổi",
    "chắc chắn phản bội",
    "bạn phải ",
    "bắt buộc phải",
    "đừng bao giờ",
]


def load_known_card_names():
    data = json.loads(CARDS_PATH.read_text(encoding="utf-8"))
    return [c.get("name_en") or c.get("card_name_en") for c in data["cards"]]


def extract_planned_cards(user_prompt: str):
    # Lines like S:Eight of Cups|U|... or ONE:The Fool|R|...
    cards = []
    for line in user_prompt.splitlines():
        if "|" in line and ":" in line:
            after_colon = line.split(":", 1)[1]
            parts = after_colon.split("|")
            if len(parts) >= 2:
                cards.append((parts[0].strip(), parts[1].strip()))
    return cards


def validate_record(rec: dict, tok: Tokenizer, known_cards: list[str]):
    user_text = rec.get("user") or rec["messages"][0]["content"]
    asst_text = (rec.get("assistant") or rec["messages"][1]["content"]).strip()
    issues = []

    if len(asst_text) < 40:
        issues.append("TOO_SHORT")
    if "\n\n" in asst_text:
        issues.append("MULTIPLE_PARAGRAPHS")
    if INTERNAL_TOKEN_RE.search(asst_text):
        issues.append("INTERNAL_TOKEN_LEAK")
    if TEMPLATE_VAR_RE.search(asst_text):
        issues.append("TEMPLATE_VAR_LEAK")
    if not VI_DIACRITIC_RE.search(asst_text.lower()):
        issues.append("NON_VIETNAMESE")
    if not asst_text.endswith((".", "!", "?")):
        issues.append("TRUNCATED_ENDING")

    low = asst_text.lower()
    for phrase in FORBIDDEN_PHRASES:
        if phrase in low:
            issues.append(f"FORBIDDEN_PHRASE:{phrase}")

    planned = extract_planned_cards(user_text)
    planned_names = {c[0].lower() for c in planned}
    for cname in known_cards:
        clow = cname.lower()
        if clow not in planned_names and re.search(rf"\b{re.escape(clow)}\b", low):
            issues.append(f"UNEXPECTED_CARD:{cname}")

    for cname, orient in planned:
        m = re.search(re.escape(cname.lower()), low)
        if m:
            win = low[m.start():min(len(low), m.end() + 30)]
            if orient == "U" and ("reversed" in win or "lá ngược" in win):
                issues.append(f"ORIENTATION_CONTRADICTION:{cname}")
            elif orient == "R" and ("upright" in win or "lá xuôi" in win):
                issues.append(f"ORIENTATION_CONTRADICTION:{cname}")

    in_tokens = len(tok.encode(user_text).ids)
    out_tokens = len(tok.encode(asst_text).ids)
    total_tokens = in_tokens + out_tokens + 16  # Gemma chat template overhead
    if out_tokens > 120:
        issues.append(f"OUT_TOKENS_OVER_120:{out_tokens}")
    if total_tokens > 512:
        issues.append(f"TOTAL_TOKENS_OVER_512:{total_tokens}")

    return issues, in_tokens, out_tokens, total_tokens


def ngram_set(text: str, n: int = 4):
    words = re.findall(r"\w+", text.lower())
    if len(words) < n:
        return set(words)
    return {" ".join(words[i:i+n]) for i in range(len(words) - n + 1)}


def main():
    paths = [pathlib.Path(p) for p in sys.argv[1:]]
    tok = Tokenizer.from_file(str(TOKENIZER_PATH))
    known_cards = load_known_card_names()

    records = []
    for p in paths:
        for line in p.read_text(encoding="utf-8").splitlines():
            if line.strip():
                records.append(json.loads(line))

    exact_seen = set()
    opening_counts = Counter()
    ngrams_list = []
    valid_count = 0
    in_toks, out_toks, tot_toks = [], [], []
    all_issues = []

    for idx, rec in enumerate(records):
        asst = (rec.get("assistant") or rec["messages"][1]["content"]).strip()
        h = hashlib.sha256(asst.lower().encode("utf-8")).hexdigest()
        is_exact_dup = h in exact_seen
        exact_seen.add(h)

        opening = " ".join(asst.split()[:4]).lower()
        opening_counts[opening] += 1

        issues, it, ot, tt = validate_record(rec, tok, known_cards)
        if is_exact_dup:
            issues.append("EXACT_DUPLICATE")

        ng = ngram_set(asst, 4)
        near_dup = False
        for prev_ng in ngrams_list:
            if ng and prev_ng:
                jac = len(ng & prev_ng) / len(ng | prev_ng)
                if jac >= 0.72:
                    near_dup = True
                    break
        ngrams_list.append(ng)
        if near_dup:
            issues.append("NEAR_DUPLICATE")

        in_toks.append(it)
        out_toks.append(ot)
        tot_toks.append(tt)
        if not issues:
            valid_count += 1
        else:
            all_issues.append((rec.get("sample_id", idx), issues))

    print(json.dumps({
        "total": len(records),
        "valid": valid_count,
        "invalid": len(records) - valid_count,
        "in_tokens_min_max_avg": [min(in_toks), max(in_toks), round(sum(in_toks)/len(in_toks), 1)],
        "out_tokens_min_max_avg": [min(out_toks), max(out_toks), round(sum(out_toks)/len(out_toks), 1)],
        "total_tokens_max": max(tot_toks),
        "top_5_openings": opening_counts.most_common(5),
        "sample_issues": all_issues[:10],
    }, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
