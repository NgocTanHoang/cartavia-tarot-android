# CARTAVIA — Knowledge Base Coverage Audit (G4.8.1)

## 1. Tổng quan Kho Tri thức Production (`app/src/main/assets/tarot/`)

- **Tổng số lá bài:** 78 (unique IDs: 78)
- **Upright variants:** 78/78 | **Reversed variants:** 78/78
- **Controlled Concepts:** 48
- **Knowledge Graph Upright / Reversed:** 78/78 | 78/78
- **Explicit Card Relationships:** 72
- **Spreads:** 5 | **Scenarios:** 19 | **Intents:** 7 | **Emotions:** 8
- **Narrative Fragments:** 196
- **Reflection Prompts:** 62
- **Suggested Actions:** 90
- **Transitions:** 56

## 2. Coverage theo ReadingFocus

| ReadingFocus | Fragments | Reflection Prompts | Suggested Actions |
|---|---:|---:|---:|
| `GENERAL` | 180 | 21 | 18 |
| `LOVE` | 175 | 18 | 28 |
| `CAREER` | 179 | 23 | 30 |
| `FAMILY` | 174 | 13 | 23 |
| `PERSONAL_GROWTH` | 176 | 16 | 25 |

## 3. Coverage theo Spread Position (Fragments)

| Position | Fragments |
|---|---:|
| `ADVICE` | 180 |
| `CHALLENGE` | 90 |
| `FUTURE` | 15 |
| `PAST` | 7 |
| `PRESENT` | 103 |

## 4. Coverage theo Intent & Scenario (Fragments)

- **Intents có fragment trực tiếp:** 7/7
- **Scenarios có fragment trực tiếp:** 15/19
- **Emotions có fragment trực tiếp:** 0/8

## 5. Kiểm tra Chất lượng & Trùng lặp

- **Trùng lặp từ vựng (Lexical Duplicates):** fragments=0, prompts=0, actions=0
- **Trùng lặp ngữ nghĩa gần (Jaccard >= 0.72):** fragments=0, prompts=0, actions=0
- **Thiếu metadata bắt buộc:** 0
- **Quan hệ tri thức không hợp lệ:** 0
- **Mục chưa gắn `review_status == APPROVED` trong production:** 0

## 6. Staging Corpus (Chờ duyệt biên tập — Chưa đưa vào Production)

- **Fragments:** 186 | **Prompts:** 24 | **Actions:** 24
- **Trạng thái:** `{'GENERATED_PENDING_REVIEW': 234}`
