import json
import pathlib
import re
import subprocess

ADB_TARGET = "192.168.1.3:37805"
REMOTE_DIR = "/data/local/tmp/cartavia-slm"
MODEL_PATH = f"{REMOTE_DIR}/gemma-3-270m-it-Q4_K_M.gguf"
COMPLETION_BIN = f"{REMOTE_DIR}/llama-completion"
SAMPLES_PATH = pathlib.Path("research/cartavia-slm/samples/semantic_plans_r1_90.json")
OUT_JSON = pathlib.Path("research/cartavia-slm/samples/zero_shot_r1_10.json")


def run_adb(args, timeout=90):
    cmd = ["adb", "-s", ADB_TARGET] + args
    res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if res.returncode != 0 and "not found" in (res.stderr + res.stdout).lower():
        subprocess.run(["adb", "connect", ADB_TARGET], capture_output=True, timeout=15)
        res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if res.returncode != 0:
        raise RuntimeError(f"ADB failed: {' '.join(cmd)}\n{res.stderr}\n{res.stdout}")
    return res.stdout


def main():
    subprocess.run(["adb", "connect", ADB_TARGET], capture_output=True)
    data = json.loads(SAMPLES_PATH.read_text(encoding="utf-8"))
    # Select 10 diverse representative plans across spreads, focuses, orientations, and negation
    selected_indices = [0, 1, 2, 3, 6, 13, 21, 34, 49, 70]
    results = []

    for idx in selected_indices:
        item = data["samples"][idx]
        compact = item["compact_prompt"]
        prompt = (
            f"{compact}\n"
            "Hãy chuyển kế hoạch nội dung Tarot trên thành đúng một đoạn tổng hợp ngắn (3-4 câu) bằng tiếng Việt tự nhiên, "
            "giữ đúng tên lá bài và chiều Upright/Reversed, không đoán định mệnh."
        )
        run_adb(["shell", f"cat << 'EOF' > {REMOTE_DIR}/zs_prompt.txt\n{prompt}\nEOF"])
        raw_out = run_adb([
            "shell",
            f"{COMPLETION_BIN} -m {MODEL_PATH} -c 512 -b 64 -ub 32 -t 4 -ngl 0 "
            f"-n 120 --temp 0.3 --no-conversation --no-display-prompt --jinja -f {REMOTE_DIR}/zs_prompt.txt < /dev/null 2> {REMOTE_DIR}/zs_err.txt"
        ])
        err = run_adb(["shell", f"cat {REMOTE_DIR}/zs_err.txt"])
        eval_m = re.search(r"eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*runs.*?([\d.]+)\s*tokens per second", err)
        pp_m = re.search(r"prompt eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*tokens", err)

        cleaned_out = raw_out.replace("<end_of_turn>", "").strip()
        v23_fallback = item["plan"]["internal_metadata"]["fallback_synthesis_vi"]

        results.append({
            "sample_id": item["sample_id"],
            "spread_type": item["plan"]["spread_type"],
            "focus": item["plan"]["focus"],
            "cards": [f"{c['card_name_en']} ({c['orientation']})" for c in item["plan"]["cards"]],
            "compact_prompt": compact,
            "prompt_tokens": int(pp_m.group(2)) if pp_m else None,
            "prompt_eval_ms": float(pp_m.group(1)) if pp_m else None,
            "generated_tokens": int(eval_m.group(2)) if eval_m else None,
            "gen_tok_s": float(eval_m.group(3)) if eval_m else None,
            "gemma3_270m_zero_shot_output": cleaned_out,
            "v23_reference_synthesis": v23_fallback,
        })
        print(f"Done {item['sample_id']} ({item['plan']['spread_type']}): gen_tokens={results[-1]['generated_tokens']}", flush=True)

    OUT_JSON.write_text(json.dumps({"results": results}, ensure_ascii=False, indent=2), encoding="utf-8")
    print("Saved 10 zero-shot samples to", OUT_JSON)


if __name__ == "__main__":
    main()
