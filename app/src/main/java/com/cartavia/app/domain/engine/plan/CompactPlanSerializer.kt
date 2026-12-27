package com.cartavia.app.domain.engine.plan

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CompactPlanSerializer @Inject constructor() {

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun toFullJson(plan: SemanticContentPlan): String = prettyJson.encodeToString(plan)

    /**
     * Compact model-facing prompt omitting internalMetadata and verbose descriptions.
     * Preserves card orientations, spread positions, and safety constraints deterministically.
     */
    fun toCompactPrompt(plan: SemanticContentPlan, maxBodyChars: Int = 950): String {
        val header = buildList {
            add("TASK:VI_SYNTHESIS")
            add("FOCUS:${plan.focus}")
            add("INTENT:${plan.intent}")
            add("EMOTION:${plan.emotion}")
            add("SPREAD:${plan.spreadCode}")
            if (!plan.scenarioLabelVi.isNullOrBlank()) {
                add("SCENARIO:${plan.scenarioLabelVi}")
            }
            if (plan.userFacts.isNotEmpty()) {
                add("FACTS:${plan.userFacts.first().take(120)}")
            }
        }

        val cardLines = plan.cards.map { card ->
            "${card.positionRole}:${card.cardNameEn}|${card.orientation}|${card.coreMeaningVi}"
        }

        val footer = listOf(
            "THEME:${plan.centralSynthesisVi}",
            "RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.",
            "TONE:${plan.tone}",
            "OUTPUT:SHORT_VI_PARAGRAPH"
        )

        val criticalLines = header + cardLines + footer
        val withRel = if (plan.relationshipsVi.isNotEmpty()) {
            header + cardLines + listOf("REL:${plan.relationshipsVi.first()}") + footer
        } else {
            criticalLines
        }

        val joined = withRel.joinToString("\n")
        return if (joined.length <= maxBodyChars) {
            joined
        } else {
            // Drop optional relationship line first before touching cards/orientations/rules
            criticalLines.joinToString("\n")
        }
    }
}
