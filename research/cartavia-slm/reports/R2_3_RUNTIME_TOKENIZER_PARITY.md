# CARTAVIA R2.3 — Runtime Tokenizer Parity Report

- **Overall Status:** `PARTIAL — HF VERIFIED / LIVE C++ GGUF RUNTIME PENDING`
- **HF Source:** `unsloth/gemma-3-270m-it` (mirror of `google/gemma-3-270m-it`)

## 1. Hugging Face Tokenizer Parity (`VERIFIED`)
- `tokenizer.vocab_size = 262,144`, `len(tokenizer) = 262,145` (`+1` is `<image_soft_token>` at ID `262144`).
- `BOS = 2`, `PAD = 0`, `<start_of_turn> = 105`, `<end_of_turn> = 106`.
- `bos_count == 1` (`add_special_tokens=False` after `apply_chat_template`): **`100/100`**.
- Exact prefix masking (`full_ids[:len(prompt_ids)] == prompt_ids`): **`100/100`**.
- Vietnamese UTF-8 diacritics round-trip: **`100/100`**.

## 2. Live `llama.cpp` C++ GGUF Runtime Token-ID Execution (`PENDING`)
- `llama_cpp` and `gguf` Python bindings: **`NOT_INSTALLED`** in local environment.
- Connected Android ADB device: **`NONE`** during this run.
- Therefore, exact live C++ token-ID comparison against the exported GGUF `Q4_K_M` binary is explicitly marked **`PENDING`** (not claimed as `PASS`).

## 3. Required Gate Check Before Production / R3.2 Release
1. Convert the merged checkpoint to `GGUF Q4_K_M`.
2. Execute `llama-tokenize` on 100 Vietnamese `SemanticContentPlan` prompts.
3. Assert 100/100 token-ID array parity vs Hugging Face `AutoTokenizer`.
4. Confirm `<end_of_turn>` (ID `106`) terminates generation cleanly with zero `<start_of_turn>` leakage.
