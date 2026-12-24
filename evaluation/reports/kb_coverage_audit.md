# CARTAVIA — Knowledge Base Coverage Audit (G4.8.1)

## 1. Tổng quan Kho Tri thức Production (`app/src/main/assets/tarot/`)

- **Tổng số lá bài:** 78 (unique IDs: 78)
- **Upright variants:** 78/78 | **Reversed variants:** 78/78
- **Controlled Concepts:** 48
- **Knowledge Graph Upright / Reversed:** 78/78 | 78/78
- **Explicit Card Relationships:** 16
- **Spreads:** 4 | **Scenarios:** 19 | **Intents:** 7 | **Emotions:** 8
- **Narrative Fragments:** 10
- **Reflection Prompts:** 6
- **Suggested Actions:** 6
- **Transitions:** 11

## 2. Coverage theo ReadingFocus

| ReadingFocus | Fragments | Reflection Prompts | Suggested Actions |
|---|---:|---:|---:|
| `GENERAL` | 8 | 3 | 4 |
| `LOVE` | 5 | 2 | 2 |
| `CAREER` | 7 | 4 | 4 |
| `FAMILY` | 4 | 2 | 2 |
| `PERSONAL_GROWTH` | 4 | 2 | 3 |

## 3. Coverage theo Spread Position (Fragments)

| Position | Fragments |
|---|---:|
| `ADVICE` | 7 |
| `CHALLENGE` | 2 |
| `FUTURE` | 4 |
| `PAST` | 2 |
| `PRESENT` | 7 |

## 4. Coverage theo Intent & Scenario (Fragments)

- **Intents có fragment trực tiếp:** 7/7
- **Scenarios có fragment trực tiếp:** 12/19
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
