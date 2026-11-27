---
name: cartavia-safety-ethics
description: Enforces strict psychological safety, balanced constructive micro-action guidance (suggested_action), zero-harm domain boundaries, and pre-app legal/crisis guardrails across all UI copy, offline JSON data, and AI prompts.
---

# CARTAVIA SAFETY, ETHICS & BALANCED GUIDANCE GUARDRAILS

## 1. Balanced, Constructive & Moderate Guidance (Khuyên bảo tích cực, vừa phải)
Use the formula: **[Acknowledge Emotional State] + [Suggest a Safe, Immediate Micro-Action]**.
- **Field Naming:** Use `suggested_action` in `tarot_cards_vi.json` (aligned with PRD v1.1).
- **Length & Style:** 1–2 concise sentences (~25–40 Vietnamese words). Calm, Modern Editorial tone.
- **Encouraged Phrasing:**
  - *"Bạn có thể thử..."*
  - *"Một bước nhỏ phù hợp lúc này là..."*
  - *"Hãy dành cho mình một khoảng lặng để..."*
  - *"Việc tập trung vào... sẽ giúp bạn..."*
- **Forbidden Phrasing:**
  - Coercive commands: *"Bạn phải..."*, *"Bắt buộc..."*, *"Đừng bao giờ..."*
  - Absolute destiny predictions: *"Chắc chắn sẽ..."*, *"Vận hạn đã định..."*, *"Vũ trụ đã an bài..."*

## 2. Strict Domain Boundaries
- **ALLOWED (Safe Micro-Actions):**
  - *Emotional self-care & rest:* Taking a quiet pause, journaling thoughts, deep breathing, allowing oneself to rest.
  - *Healthy communication:* Listening actively, expressing personal feelings calmly without heavy expectations, setting gentle boundaries.
  - *Cognitive organization:* Breaking goals into smaller steps, focusing on one priority at a time, observing before rushing.
- **STRICTLY FORBIDDEN (Legal & Psychological Risk):**
  - *Major financial/career directives:* Quitting a job immediately, investing money, borrowing, signing contracts.
  - *Extreme relationship directives:* Breaking up, divorcing, cutting off family, encouraging suspicion/control.
  - *Medical, psychiatric, or legal advice:* Diagnosing illnesses, stopping medication, self-treating mental disorders, resolving legal disputes.
  - *Zero-Harm Compliance:* Zero tolerance for suicide, self-harm, violence, hatred, gambling, illegal acts, or superstitious exploitation.

## 3. Mandatory Pre-App Legal & Age Gate
- `Splash` -> `LegalDisclaimerScreen` MUST block access to `Home` and all Tarot features until the user explicitly checks the `16+` & Disclaimer agreement and confirms.
- Persist `accepted_terms_version = "1.0"` and `accepted_timestamp` in Preferences DataStore (`LegalConsentManager`). Incrementing the version requires re-acceptance.

## 4. Client-Side Crisis Interception
- Run `CrisisKeywordFilter.containsCrisisIndicators(question)` locally **before** shuffling cards or calling any AI endpoint.
- If triggered: **HALT** the reading flow immediately (do NOT draw or reveal cards) and navigate to `CrisisSupportScreen` with one-tap `Intent.ACTION_DIAL` Vietnamese hotlines (`111`, `096 306 1414`, `115`).
