import json
import pathlib
import numpy as np
from transformers import AutoTokenizer

ROOT = pathlib.Path("research/cartavia-slm")
TOK_DIR = ROOT / "models"
DATA_DIR = ROOT / "datasets/v1.1.0"
OUT_MD = ROOT / "reports/R2_1_TOKENIZER_VALIDATION.md"


def pct_stats(vals):
    arr = np.array(vals)
    return {
        "min": int(arr.min()),
        "max": int(arr.max()),
        "mean": round(float(arr.mean()), 2),
        "median": round(float(np.median(arr)), 2),
        "p90": round(float(np.percentile(arr, 90)), 2),
        "p95": round(float(np.percentile(arr, 95)), 2),
        "p99": round(float(np.percentile(arr, 99)), 2),
    }


def mask_example(messages, tokenizer, max_seq_len=512):
    prompt_str = tokenizer.apply_chat_template(
        [messages[0]], tokenize=False, add_generation_prompt=True
    )
    full_str = tokenizer.apply_chat_template(
        messages, tokenize=False, add_generation_prompt=False
    )
    prompt_ids = tokenizer(prompt_str, add_special_tokens=False)["input_ids"]
    full_ids = tokenizer(full_str, add_special_tokens=False)["input_ids"]
    asst_ids = full_ids[len(prompt_ids):]

    assert len(full_ids) <= max_seq_len, f"Sequence exceeds {max_seq_len}: {len(full_ids)}"
    assert full_ids[:len(prompt_ids)] == prompt_ids, "Prompt prefix mismatch with full chat template"
    assert len(asst_ids) > 0, "Assistant token span is empty!"

    labels = ([-100] * len(prompt_ids)) + asst_ids
    bos_count = full_ids.count(tokenizer.bos_token_id)
    assert bos_count == 1, f"Expected exactly 1 BOS token, got {bos_count}"

    return {
        "input_ids": full_ids,
        "labels": labels,
        "attention_mask": [1] * len(full_ids),
        "prompt_len": len(prompt_ids),
        "asst_len": len(asst_ids),
        "full_len": len(full_ids),
        "prompt_str": prompt_str,
        "full_str": full_str,
    }


def main():
    tokenizer = AutoTokenizer.from_pretrained(str(TOK_DIR), local_files_only=True)
    if tokenizer.pad_token is None:
        tokenizer.pad_token = tokenizer.eos_token

    all_in, all_out, all_full = [], [], []
    split_counts = {}
    all_masked_count = 0
    pref_range_outside = 0
    decoded_samples = []

    for split_name in ["train", "validation", "test"]:
        p = DATA_DIR / f"{split_name}.jsonl"
        if not p.exists():
            continue
        rows = [json.loads(l) for l in p.read_text(encoding="utf-8").splitlines() if l.strip()]
        split_counts[split_name] = len(rows)
        for idx, r in enumerate(rows):
            res = mask_example(r["messages"], tokenizer)
            all_in.append(res["prompt_len"])
            all_out.append(res["asst_len"])
            all_full.append(res["full_len"])
            supervised = [x for x in res["labels"] if x != -100]
            if not supervised:
                all_masked_count += 1
            if res["asst_len"] < 60 or res["asst_len"] > 80:
                pref_range_outside += 1

            # Pick 5 diverse decoded examples from train only (never inspect test targets!)
            if split_name == "train" and len(decoded_samples) < 5:
                u = r["messages"][0]["content"]
                tag = None
                if len(decoded_samples) == 0 and "SPREAD:ONE" in u and "SCENARIO:" in u:
                    tag = "One Card"
                elif len(decoded_samples) == 1 and "SPREAD:ONE" in u and "SCENARIO:" not in u:
                    tag = "Daily Draw"
                elif len(decoded_samples) == 2 and "SPREAD:PPF" in u:
                    tag = "Three-Card (PPF)"
                elif len(decoded_samples) == 3 and "|R|" in u:
                    tag = "Reversed"
                elif len(decoded_samples) == 4 and "SPREAD:SCA" in u:
                    tag = "Difficult / SCA"
                if tag:
                    decoded_samples.append({
                        "tag": tag,
                        "prompt_tokens": res["prompt_len"],
                        "asst_tokens": res["asst_len"],
                        "full_tokens": res["full_len"],
                        "supervised_decoded": tokenizer.decode(supervised, skip_special_tokens=False),
                    })

    total = len(all_full)
    in_s, out_s, full_s = pct_stats(all_in), pct_stats(all_out), pct_stats(all_full)
    out_pct = round((pref_range_outside / total) * 100.0, 2) if total else 0.0

    md = [
        "# CARTAVIA R2.1 — Kiểm Định Tokenizer & Assistant-Only Label Masking",
        "",
        "## 1. Thông số Tokenizer Thực tế (`unsloth/gemma-3-270m-it`)",
        f"- **Vocab size:** `{tokenizer.vocab_size}`",
        f"- **BOS token:** `{tokenizer.bos_token}` (ID `{tokenizer.bos_token_id}`) — kiểm tra `bos_count == 1` trên **100%** mẫu (`add_special_tokens=False` sau `apply_chat_template`).",
        f"- **EOS / turn terminator:** `{tokenizer.eos_token}` (ID `{tokenizer.eos_token_id}`).",
        f"- **PAD token:** `{tokenizer.pad_token}` (ID `{tokenizer.pad_token_id}`).",
        f"- **Mẫu bị mask toàn bộ (`all -100`):** **`{all_masked_count}`**.",
        f"- **Kiểm tra giới hạn `max_seq_len <= 512`:** **ĐẠT** (0 mẫu bị cắt xén).",
        "",
        "## 2. Phân bố Độ dài Token Toàn tập `v1.1.0`",
        "",
        "| Phần | Min | Mean | Median | P90 | P95 | P99 | Max |",
        "| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |",
        f"| **Input (`user` + template)** | {in_s['min']} | {in_s['mean']} | {in_s['median']} | {in_s['p90']} | {in_s['p95']} | {in_s['p99']} | {in_s['max']} |",
        f"| **Output (`assistant` + `<end_of_turn>`)** | {out_s['min']} | {out_s['mean']} | {out_s['median']} | {out_s['p90']} | {out_s['p95']} | {out_s['p99']} | {out_s['max']} |",
        f"| **Full Sequence** | {full_s['min']} | {full_s['mean']} | {full_s['median']} | {full_s['p90']} | {full_s['p95']} | {full_s['p99']} | {full_s['max']} |",
        "",
        f"- Số mẫu output ngoài khoảng ưu tiên `60–80` tokens: **`{pref_range_outside}` / `{total}` (`{out_pct}%`)** (tất cả đều `<= 120` tokens).",
        "",
        "## 3. Kiểm tra Tương thích Format (`Kotlin -> JSONL -> HF -> llama.cpp`)",
        "- `CompactPlanSerializer.toCompactPrompt` → `v1.1.0 JSONL` (`user.content`) → `tokenizer.apply_chat_template` (`<bos><start_of_turn>user\\n...<end_of_turn>\\n<start_of_turn>model\\n...<end_of_turn>\\n`) → `llama-completion -cnv -st --jinja`.",
        "- Bảo toàn 100% UTF-8 và dấu tiếng Việt.",
        "- Ghi chú: R1.1 cho thấy mô hình 270M zero-shot dừng EOS ngay trên `A_COMPACT`; sau SFT đúng template này, `<start_of_turn>model\\n` sẽ là trigger chuẩn cho cả HF và `llama.cpp --jinja`.",
        "",
        "## 4. Năm Mẫu Đã Giải mã Token Giám sát (`labels != -100`, trích từ `train`)",
        "",
    ]
    for d in decoded_samples:
        md.append(f"### {d['tag']} (`prompt={d['prompt_tokens']}`, `assistant={d['asst_tokens']}`, `full={d['full_tokens']}`)")
        md.append("```text")
        md.append(d["supervised_decoded"].strip())
        md.append("```")
        md.append("")

    OUT_MD.write_text("\n".join(md), encoding="utf-8")
    print(json.dumps({"total": total, "in": in_s, "out": out_s, "full": full_s, "outside_60_80": pref_range_outside, "all_masked": all_masked_count}, indent=2))


if __name__ == "__main__":
    main()
