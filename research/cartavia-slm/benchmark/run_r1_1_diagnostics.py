import json
import pathlib
import re
import subprocess

ADB_TARGET = "192.168.1.3:37805"
REMOTE_DIR = "/data/local/tmp/cartavia-slm"
MODEL_PATH = f"{REMOTE_DIR}/gemma-3-270m-it-Q4_K_M.gguf"
COMPLETION_BIN = f"{REMOTE_DIR}/llama-completion"
SAMPLES_PATH = pathlib.Path("research/cartavia-slm/samples/semantic_plans_r1_90.json")
OUT_JSON = pathlib.Path("research/cartavia-slm/reports/R1_1_ZERO_SHOT_DIAGNOSTICS.json")


def run_adb(args, timeout=90):
    cmd = ["adb", "-s", ADB_TARGET] + args
    res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if res.returncode != 0 and "not found" in (res.stderr + res.stdout).lower():
        subprocess.run(["adb", "connect", ADB_TARGET], capture_output=True, timeout=15)
        res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if res.returncode != 0:
        raise RuntimeError(f"ADB failed: {' '.join(cmd)}\n{res.stderr}\n{res.stdout}")
    return res.stdout


def build_prompt(strategy: str, item: dict) -> str:
    compact = item["compact_prompt"]
    plan = item["plan"]
    cards_desc = ", ".join(
        f"{c['card_name_en']} ({'Upright' if c['orientation']=='U' else 'Reversed'}) ở vị trí {c['position_label_en']}: {c['core_meaning_vi']}"
        for c in plan["cards"]
    )
    if strategy == "A_COMPACT":
        return (
            f"{compact}\n"
            "Hãy chuyển kế hoạch nội dung Tarot trên thành một đoạn tổng hợp ngắn (3-4 câu) bằng tiếng Việt tự nhiên, "
            "giữ đúng tên lá bài và chiều Upright/Reversed, không đoán định mệnh."
        )
    elif strategy == "B_NATURAL_VI":
        return (
            f"Bạn là người biên tập Tarot điềm tĩnh. Chủ đề: {plan['focus']}. Trải bài: {plan['spread_type']}. "
            f"Các lá bài: {cards_desc}. Trọng tâm: {plan['central_synthesis_vi']}. "
            "Hãy viết đúng một đoạn văn ngắn (3-4 câu) bằng tiếng Việt tự nhiên, đồng cảm, không khẳng định tương lai chắc chắn."
        )
    else:  # C_ONE_SHOT
        return (
            "Ví dụ:\n"
            "Input: FOCUS:CAREER | SPREAD:SCA | S:Eight of Cups|U|Buông điều cũ | C:The Moon|R|Bớt mơ hồ | A:The Hermit|U|Lắng nghe bản thân\n"
            "Output: Trải bài cho thấy bạn đang sẵn sàng khép lại giai đoạn không còn phù hợp trong công việc khi sự mơ hồ dần lắng xuống. "
            "Khoảng lặng của The Hermit gợi ý bạn nên lắng nghe giá trị cốt lõi của mình trước khi chọn bước đi tiếp theo.\n\n"
            "Bây giờ hãy viết đoạn tổng hợp tiếng Việt ngắn (3-4 câu, không đoán định mệnh) cho dữ liệu sau:\n"
            f"{compact}"
        )


def run_probe(prompt_text: str, extra_flags: str, n_predict: int = 120):
    run_adb(["shell", f"cat << 'EOF' > {REMOTE_DIR}/diag_prompt.txt\n{prompt_text}\nEOF"])
    out = run_adb([
        "shell",
        f"{COMPLETION_BIN} -m {MODEL_PATH} -c 512 -b 64 -ub 32 -t 4 -ngl 0 -n {n_predict} "
        f"{extra_flags} -f {REMOTE_DIR}/diag_prompt.txt < /dev/null 2> {REMOTE_DIR}/diag_err.txt"
    ])
    err = run_adb(["shell", f"cat {REMOTE_DIR}/diag_err.txt"])
    pp_m = re.search(r"prompt eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*tokens", err)
    ev_m = re.search(r"eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*runs.*?([\d.]+)\s*tokens per second", err)
    return {
        "output": out.strip(),
        "prompt_tokens": int(pp_m.group(2)) if pp_m else None,
        "generated_tokens": int(ev_m.group(2)) if ev_m else None,
        "gen_tok_s": float(ev_m.group(3)) if ev_m else None,
        "err_tail": "\n".join(err.splitlines()[-12:]),
        "err_full": err,
    }


def main():
    subprocess.run(["adb", "connect", ADB_TARGET], capture_output=True)
    data = json.loads(SAMPLES_PATH.read_text(encoding="utf-8"))
    # 5 diverse inputs: Daily Draw, PPF Love, SCA Career, MBS Growth, Negation Family
    indices = [0, 1, 6, 13, 70]
    samples = [data["samples"][i] for i in indices]

    # 1. Verbose prompt probe comparing R1 broken flags (--no-conversation --jinja) vs fixed (-cnv -st --jinja --simple-io)
    p0 = build_prompt("A_COMPACT", samples[0])
    broken_probe = run_probe(p0, "--temp 0.3 --no-conversation --no-display-prompt --jinja")
    fixed_probe = run_probe(p0, "--temp 0.3 --repeat-penalty 1.1 -cnv -st --jinja --simple-io --verbose-prompt --no-display-prompt")

    # 2. Matrix: 3 strategies x 2 decoding modes across 5 samples
    modes = {
        "GREEDY_RP11": "--temp 0.0 --repeat-penalty 1.1 -cnv -st --jinja --simple-io --no-display-prompt",
        "LOWTEMP_RP11": "--temp 0.3 --top-p 0.9 --repeat-penalty 1.1 -cnv -st --jinja --simple-io --no-display-prompt",
    }
    strategies = ["A_COMPACT", "B_NATURAL_VI", "C_ONE_SHOT"]

    matrix_results = []
    for item in samples:
        for strat in strategies:
            prompt_text = build_prompt(strat, item)
            for mode_name, flags in modes.items():
                res = run_probe(prompt_text, flags)
                out = res["output"]
                is_utf8 = True
                try:
                    out.encode("utf-8").decode("utf-8")
                except UnicodeError:
                    is_utf8 = False
                has_vi_diacritic = bool(re.search(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", out.lower()))
                has_loop = any(out.count(tok) >= 4 for tok in ["**", "ĐÁNH", "Đề bài", "chiếc thuyền", "ĐỀ_"])
                matrix_results.append({
                    "sample_id": item["sample_id"],
                    "spread": item["plan"]["spread_type"],
                    "cards": [f"{c['card_name_en']} ({c['orientation']})" for c in item["plan"]["cards"]],
                    "strategy": strat,
                    "decoding": mode_name,
                    "prompt_tokens": res["prompt_tokens"],
                    "generated_tokens": res["generated_tokens"],
                    "gen_tok_s": res["gen_tok_s"],
                    "valid_utf8": is_utf8,
                    "has_vi_diacritics": has_vi_diacritic,
                    "repetition_loop_detected": has_loop,
                    "output": out,
                })
                print(f"{item['sample_id']} | {strat} | {mode_name} | gen={res['generated_tokens']} | loop={has_loop}", flush=True)

    report = {
        "broken_vs_fixed_probe": {
            "broken_flags": "--temp 0.3 --no-conversation --no-display-prompt --jinja",
            "broken_output": broken_probe["output"][:300],
            "fixed_flags": "--temp 0.3 --repeat-penalty 1.1 -cnv -st --jinja --simple-io --verbose-prompt --no-display-prompt",
            "fixed_output": fixed_probe["output"][:300],
            "fixed_verbose_head": "\n".join(fixed_probe["err_full"].splitlines()[:45]),
        },
        "matrix_results": matrix_results,
    }
    OUT_JSON.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print("Saved R1.1 diagnostics to", OUT_JSON)


if __name__ == "__main__":
    main()
