---
name: cartavia-offline-engine
description: Enforces CARTAVIA's Offline-First & Privacy-First G0–G3 architecture, SecureRandom Fisher-Yates shuffle with pre-animation orientation, 4GB RAM Coil image constraints, and deterministic contextual synthesis.
---

# CARTAVIA Offline Engine Governance (STRICT)

## 1. Offline-First & Privacy-First Boundary (G0–G3)
- Gates **G0–G3** MUST operate 100% offline with local Room persistence only.
- **FORBIDDEN in G0–G3:** Retrofit, OkHttp, Ktor, backend APIs, Google Sign-In, Firebase Auth, Google Play Billing, or local LLM / embedding models on device.
- Backend, Auth, and `Reading Credits` billing are strictly deferred to **G4–G5**.

## 2. Card Drawing & Safety Integrity (NON-NEGOTIABLE)
- **Safety Check:** Run `CrisisKeywordFilter.containsCrisisIndicators(question)` locally **before** shuffling cards. If triggered, HALT immediately.
- **RNG:** MUST use `java.security.SecureRandom` with the Fisher–Yates shuffle algorithm.
- **Orientation:** `Upright` vs `Reversed` MUST be calculated independently using `SecureRandom` **before** any UI animation starts.
- **Rule:** UI animation MUST NEVER determine or alter the drawn card or its orientation.

## 3. 4GB RAM Optimization Rules
- **NEVER** load all 78 WebP card images into memory simultaneously.
- **MUST** use Coil with thumbnail caching and strict downsampling (`size(...)` / `MemoryCache` limits) sized to the rendered card viewport (`70:120` aspect ratio).
- **NO** local LLM or embedding models on device.

## 4. Deterministic Contextual Synthesis
Offline interpretation (`OfflineInterpretationEngine`) MUST deterministically combine:
1. **Card-specific meanings:** `general`, `love`, `career`, `suggested_action`, `reflection_prompt` (in Vietnamese).
2. **Spread Position meaning:** Contextual role of each slot in the selected spread.
3. **Card Synergy rules:** Suit dominance, reversal ratios, and overall energy trajectory across drawn cards.
