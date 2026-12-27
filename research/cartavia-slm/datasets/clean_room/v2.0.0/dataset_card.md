# Dataset Card — `cartavia-sft-vi-clean-2.0.0`

- **Training Eligibility:** `PERMITTED` (100% clean-room; zero restricted `v1.0.0–v1.2.0` targets)
- **Teacher:** `{'Qwen/Qwen2.5-7B-Instruct': 235}` (`{'apache-2.0': 235}`)
- **Counts:** Train=`205`, Validation=`30`, Rejected=`38`
- **Coverage:** Cards `78/78`, Card×Orientation `155/156`
- **Tokens (Gemma 3 270M tokenizer):** Input max=`275` (mean `211.32`), Output max=`120` (mean `76.76`), Total max=`377`
- **Leakage:** Train∩Val prompt=`0`, target=`0`
