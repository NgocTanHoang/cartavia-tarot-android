# CARTAVIA Review Studio (Development-Only)

Local-only dashboard for reviewing:
1. **Artwork Review (G4.9.2):** All 78 Tarot cards, Warm Obsidian / Florentine Vellum backgrounds, Upright / Reversed toggle, Full / Thumbnail toggle, side-by-side Major Arcana comparison, and review decisions saved to `branding/tarot-deck/review-decisions.json`.
2. **Editorial Review (G4.9.4):** All 343 staged entries (`expanded_editorial_corpus_vi.json`), automated quality/safety/duplicate audit flags, draft editing, and decisions saved to `evaluation/staging_corpus/editorial-review-decisions.json`.
3. **Reading Preview (G4.9.5):** Real Kotlin engine comparisons (`RuleBasedTarotInterpreter`, `Enhanced V2.2 Production`, `Enhanced V2.2 + Staging Experimental`).
4. **Blind Human Evaluation (G4.9.5):** 36-scenario blind `Engine A / B / C` scoring (`1–5` across 10 criteria), partial-session persistence, and JSON/CSV export (engine key stays sealed on disk).

## Startup

```bash
node tools/cartavia-review-studio/server.mjs
```

Open `http://127.0.0.1:4173` in your browser. Zero external services; excluded from Android APK/AAB.

## Explicit Promotion Commands

```bash
# Dry-run artwork promotion
python tools/promote_reviewed_assets.py --dry-run

# Dry-run editorial promotion
python tools/promote_editorial_corpus.py --dry-run
```
