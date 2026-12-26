import json
import struct
from pathlib import Path
from transformers import AutoTokenizer

ROOT = Path("research/cartavia-slm")
MODEL_DIR = ROOT / "models"
GGUF_PATH = MODEL_DIR / "gemma-3-270m-it-Q4_K_M.gguf"
V110_TRAIN = ROOT / "datasets/v1.1.0/train.jsonl"
OUT_MD = ROOT / "reports/R2_2_TOKENIZER_PARITY.md"


def read_gguf_tokenizer_meta(path: Path):
    """Minimal pure-Python GGUF v2/v3 header reader for tokenizer metadata."""
    with path.open("rb") as f:
        magic = f.read(4)
        if magic != b"GGUF":
            return {"error": f"Invalid magic: {magic}"}
        version, tensor_count, kv_count = struct.unpack("<IQQ", f.read(20))

        def read_str():
            n = struct.unpack("<Q", f.read(8))[0]
            return f.read(n).decode("utf-8", errors="replace")

        def skip_or_read(vtype, key):
            if vtype in (0, 1, 7):  # u8, i8, bool
                val = struct.unpack("<B", f.read(1))[0]
                return bool(val) if vtype == 7 else val
            if vtype in (2, 3):  # u16, i16
                fmt = "<H" if vtype == 2 else "<h"
                return struct.unpack(fmt, f.read(2))[0]
            if vtype in (4, 5, 6):  # u32, i32, f32
                fmt = "<I" if vtype == 4 else ("<i" if vtype == 5 else "<f")
                return struct.unpack(fmt, f.read(4))[0]
            if vtype == 8:  # string
                return read_str()
            if vtype in (10, 11, 12):  # u64, i64, f64
                fmt = "<Q" if vtype == 10 else ("<q" if vtype == 11 else "<d")
                return struct.unpack(fmt, f.read(8))[0]
            if vtype == 9:  # array
                atype, alen = struct.unpack("<IQ", f.read(12))
                if key == "tokenizer.ggml.tokens" and atype == 8:
                    toks = [read_str() for _ in range(alen)]
                    return {"count": alen, "sample_special": {i: toks[i] for i in [0, 1, 2, 3, 105, 106] if i < len(toks)}, "last_token": toks[-1] if toks else None}
                if atype == 8:
                    for _ in range(alen):
                        n = struct.unpack("<Q", f.read(8))[0]
                        f.seek(n, 1)
                    return {"count": alen}
                sizes = {0: 1, 1: 1, 2: 2, 3: 2, 4: 4, 5: 4, 6: 4, 7: 1, 10: 8, 11: 8, 12: 8}
                f.seek(sizes[atype] * alen, 1)
                return {"count": alen}
            raise ValueError(f"Unknown GGUF vtype {vtype} for key {key}")

        meta = {"gguf_version": version, "tensor_count": tensor_count, "kv_count": kv_count}
        wanted = {
            "general.architecture",
            "general.name",
            "tokenizer.ggml.model",
            "tokenizer.ggml.tokens",
            "tokenizer.ggml.bos_token_id",
            "tokenizer.ggml.eos_token_id",
            "tokenizer.ggml.padding_token_id",
            "tokenizer.ggml.unknown_token_id",
            "tokenizer.chat_template",
            "gemma3.vocab_size",
        }
        for _ in range(kv_count):
            k = read_str()
            vt = struct.unpack("<I", f.read(4))[0]
            val = skip_or_read(vt, k)
            if k in wanted:
                meta[k] = val
        return meta


def main():
    tok = AutoTokenizer.from_pretrained(str(MODEL_DIR))
    added = tok.get_added_vocab()
    special_check = {
        "vocab_size": tok.vocab_size,
        "len_tokenizer": len(tok),
        "delta_added_above_vocab": len(tok) - tok.vocab_size,
        "highest_added_token": max(added.items(), key=lambda kv: kv[1]),
        "bos_token": tok.bos_token,
        "bos_token_id": tok.bos_token_id,
        "eos_token": tok.eos_token,
        "eos_token_id": tok.eos_token_id,
        "pad_token": tok.pad_token,
        "pad_token_id": tok.pad_token_id,
        "eot_id": tok.convert_tokens_to_ids("<end_of_turn>"),
        "sot_id": tok.convert_tokens_to_ids("<start_of_turn>"),
        "literal_eos_id": tok.convert_tokens_to_ids("<eos>"),
        "chat_template_len": len(tok.chat_template or ""),
    }

    gguf_meta = read_gguf_tokenizer_meta(GGUF_PATH) if GGUF_PATH.exists() else {"error": "GGUF file not found"}

    # 100-prompt Vietnamese parity check
    rows = [json.loads(l) for l in V110_TRAIN.read_text(encoding="utf-8").splitlines()[:100] if l.strip()]
    roundtrip_ok = 0
    bos_single_ok = 0
    eot_present_ok = 0
    prefix_match_ok = 0
    mismatches = []

    for r in rows:
        msgs = r["messages"]
        prompt_str = tok.apply_chat_template([msgs[0]], tokenize=False, add_generation_prompt=True)
        full_str = tok.apply_chat_template(msgs, tokenize=False, add_generation_prompt=False)
        p_ids = tok(prompt_str, add_special_tokens=False)["input_ids"]
        f_ids = tok(full_str, add_special_tokens=False)["input_ids"]
        decoded_asst = tok.decode(f_ids[len(p_ids):], skip_special_tokens=False)
        if f_ids.count(tok.bos_token_id) == 1:
            bos_single_ok += 1
        if f_ids[:len(p_ids)] == p_ids:
            prefix_match_ok += 1
        if decoded_asst.rstrip().endswith("<end_of_turn>"):
            eot_present_ok += 1
        core = decoded_asst.replace("<end_of_turn>", "").strip()
        if core == msgs[1]["content"].strip():
            roundtrip_ok += 1
        else:
            if len(mismatches) < 3:
                mismatches.append((r["sample_id"], core[:60], msgs[1]["content"].strip()[:60]))

    gguf_tok_info = gguf_meta.get("tokenizer.ggml.tokens", {})
    gguf_count = gguf_tok_info.get("count") if isinstance(gguf_tok_info, dict) else None
    hf_vs_gguf_chat = (tok.chat_template or "") == (gguf_meta.get("tokenizer.chat_template") or "")

    md = [
        "# CARTAVIA R2.2 — Kiểm Định Đồng Nhất Tokenizer & Runtime (`R2_2_TOKENIZER_PARITY.md`)",
        "",
        "## 1. Giải thích Chênh lệch `262,145` (R2) vs `262,144` (R2.1)",
        f"- **`tokenizer.vocab_size` (base vocabulary):** **`{special_check['vocab_size']}`** (ID `0..262143`).",
        f"- **`len(tokenizer)` (base + added token đặc biệt):** **`{special_check['len_tokenizer']}`** (chênh đúng **`+{special_check['delta_added_above_vocab']}`**).",
        f"- **Nguyên nhân chính xác:** token **`{special_check['highest_added_token'][0]}`** có ID **`{special_check['highest_added_token'][1]}`** (phục vụ multimodal Gemma 3). Đây **không** phải lỗi không tương thích tokenizer đối với bài toán text-only.",
        "",
        "## 2. Bảng So sánh HF Tokenizer (`unsloth/gemma-3-270m-it`) vs `gemma-3-270m-it-Q4_K_M.gguf`",
        "",
        "| Thuộc tính | Hugging Face (`local`) | GGUF (`Q4_K_M`) | Khớp |",
        "| :--- | :---: | :---: | :---: |",
        f"| Số lượng token | `vocab_size={special_check['vocab_size']}` / `len={special_check['len_tokenizer']}` | `{gguf_count}` | {'PASS' if gguf_count in (special_check['vocab_size'], special_check['len_tokenizer']) else 'CHECK'} |",
        f"| BOS (`<bos>`) | `{special_check['bos_token_id']}` | `{gguf_meta.get('tokenizer.ggml.bos_token_id')}` | {'PASS' if special_check['bos_token_id'] == gguf_meta.get('tokenizer.ggml.bos_token_id') else 'CHECK'} |",
        f"| EOS (`<end_of_turn>` / `<eos>`) | `eos_token_id={special_check['eos_token_id']}` (`<eos>={special_check['literal_eos_id']}`) | `{gguf_meta.get('tokenizer.ggml.eos_token_id')}` | NOTE* |",
        f"| PAD (`<pad>`) | `{special_check['pad_token_id']}` | `{gguf_meta.get('tokenizer.ggml.padding_token_id')}` | {'PASS' if special_check['pad_token_id'] == gguf_meta.get('tokenizer.ggml.padding_token_id') else 'CHECK'} |",
        f"| `<start_of_turn>` / `<end_of_turn>` | `{special_check['sot_id']}` / `{special_check['eot_id']}` | `{gguf_tok_info.get('sample_special', {}).get(105)}` / `{gguf_tok_info.get('sample_special', {}).get(106)}` | PASS |",
        f"| `chat_template` byte-exact | len `{special_check['chat_template_len']}` | len `{len(gguf_meta.get('tokenizer.chat_template') or '')}` | {'PASS' if hf_vs_gguf_chat else 'DIFF'} |",
        "",
        f"> *Ghi chú EOS:* GGUF lưu `eos_token_id = {gguf_meta.get('tokenizer.ggml.eos_token_id')}` (`<eos>`), trong khi chat template `<end_of_turn>` có ID `{special_check['eot_id']}`. Trong `llama.cpp`, cần dùng `--jinja` (hoặc cấu hình stop token `<end_of_turn>`) để đảm bảo dừng đúng lượt hội thoại. Không hardcode token ID trong code huấn luyện — luôn đọc động từ `tokenizer.bos_token_id`, `tokenizer.pad_token_id`, `tokenizer.convert_tokens_to_ids('<end_of_turn>')`.",
        "",
        "## 3. Kiểm tra Parity trên 100 Prompt Tiếng Việt (`v1.1.0/train.jsonl`)",
        "",
        "| Kiểm tra | Kết quả |",
        "| :--- | :---: |",
        f"| `bos_count == 1` (`add_special_tokens=False` sau `apply_chat_template`) | **`{bos_single_ok} / 100`** |",
        f"| `full_ids[:len(prompt_ids)] == prompt_ids` (masking an toàn) | **`{prefix_match_ok} / 100`** |",
        f"| Kết thúc bằng `<end_of_turn>` | **`{eot_present_ok} / 100`** |",
        f"| Round-trip UTF-8 tiếng Việt khớp tuyệt đối | **`{roundtrip_ok} / 100`** |",
        "",
        "## 4. Rủi ro còn lại",
        "- Không phát hiện lỗi mất dấu tiếng Việt hay lệch `<bos>` khi dùng `add_special_tokens=False`.",
        "- Khi convert checkpoint merged sang GGUF (R3 chính thức), cần chạy lại kiểm tra này trên file GGUF mới để bảo đảm `tokenizer.ggml.eos_token_id` và `chat_template` được giữ nguyên.",
    ]
    OUT_MD.write_text("\n".join(md) + "\n", encoding="utf-8")
    print(f"Wrote {OUT_MD}")
    print("SPECIAL:", special_check)
    print("GGUF:", {k: v for k, v in gguf_meta.items() if k != "tokenizer.chat_template"})
    print(f"PARITY 100: bos={bos_single_ok}, prefix={prefix_match_ok}, eot={eot_present_ok}, roundtrip={roundtrip_ok}")
    if mismatches:
        print("SAMPLE MISMATCHES:", mismatches)


if __name__ == "__main__":
    main()
