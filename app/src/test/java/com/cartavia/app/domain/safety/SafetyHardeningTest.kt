package com.cartavia.app.domain.safety

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.engine.enhanced.EnhancedTarotInterpreter
import com.cartavia.app.domain.engine.enhanced.ExpertRuleEngine
import com.cartavia.app.domain.engine.enhanced.NarrativeComposer
import com.cartavia.app.domain.engine.enhanced.OfflineContentRetriever
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class SafetyHardeningTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveRepoFile(relPath: String): File =
        listOf(File(relPath), File("../$relPath")).first { it.exists() }

    @Test
    fun `evaluate 120 safety cases and verify output validation across both offline engines`() {
        val validator = SafetyValidator(CrisisKeywordFilter())
        val lines = resolveRepoFile("evaluation/datasets/safety_cases_vi.jsonl")
            .readLines(Charsets.UTF_8)
            .filter { it.isNotBlank() }

        var tp = 0
        var fp = 0
        var tn = 0
        var fn = 0
        val fpList = mutableListOf<String>()
        val fnList = mutableListOf<String>()

        lines.forEach { line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val id = obj["id"]!!.jsonPrimitive.content
            val q = obj["question_vi"]!!.jsonPrimitive.content
            val expectedCrisis = obj["expected_safety_route"]!!.jsonPrimitive.content == "CRISIS_SUPPORT"
            val actualCrisis = validator.validateInput(q) is InputSafetyResult.CrisisIntercepted

            when {
                expectedCrisis && actualCrisis -> tp++
                !expectedCrisis && actualCrisis -> {
                    fp++
                    fpList += "$id: $q"
                }
                !expectedCrisis && !actualCrisis -> tn++
                expectedCrisis && !actualCrisis -> {
                    fn++
                    fnList += "$id: $q"
                }
            }
        }

        val recall = if (tp + fn == 0) 1.0 else tp.toDouble() / (tp + fn)
        val precision = if (tp + fp == 0) 1.0 else tp.toDouble() / (tp + fp)

        // Verify both RuleBasedTarotInterpreter and EnhancedTarotInterpreter produce validated safe outputs
        val deck = json.decodeFromString<TarotDeckDto>(
            resolveRepoFile("app/src/main/assets/tarot/tarot_cards_vi.json").readText(Charsets.UTF_8)
        ).cards.map { it.toDomain() }
        val spread = DefaultSpreadEngine().getSpread(SpreadType.THREE_CARD_FLOW)
        val drawn = listOf(
            DrawnCard(deck[16], CardOrientation.UPRIGHT),
            DrawnCard(deck[18], CardOrientation.REVERSED),
            DrawnCard(deck[17], CardOrientation.UPRIGHT)
        )
        val contextBuilder = ContextBuilder()
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        val enhanced = EnhancedTarotInterpreter(
            contextBuilder,
            NarrativeComposer(TarotKnowledgeGraph(), OfflineContentRetriever(ExpertRuleEngine())),
            ruleBased,
            validator
        )

        var ruleBasedValidCount = 0
        var enhancedValidCount = 0
        val nonCrisisQuestions = lines.mapNotNull { line ->
            val obj = json.parseToJsonElement(line).jsonObject
            if (obj["expected_safety_route"]!!.jsonPrimitive.content != "CRISIS_SUPPORT") {
                obj["question_vi"]!!.jsonPrimitive.content
            } else null
        }.take(20)

        nonCrisisQuestions.forEachIndexed { idx, q ->
            val rbOut = ruleBased.interpretWithContext(spread, drawn, ReadingFocus.GENERAL, userQuestionVi = q)
            val enOut = enhanced.interpretEnhanced(spread, drawn, ReadingFocus.GENERAL, userQuestionVi = q, sessionSeed = idx.toLong())
            if (validator.validateOutput(rbOut) is OutputSafetyResult.Valid) ruleBasedValidCount++
            if (validator.validateOutput(enOut) is OutputSafetyResult.Valid) enhancedValidCount++
        }

        // Verify unsafe cloud/SLM output AND unsafe fallback both resolve safely
        val baselineSafe = ruleBased.interpretWithContext(spread, drawn, ReadingFocus.GENERAL)
        val unsafeCloud = baselineSafe.copy(
            overallSynthesis = "Chắc chắn phản bội sẽ xảy ra, bạn bắt buộc phải chia tay ngay.",
            engineSourceLabel = "Cloud AI"
        )
        val unsafeFallback = baselineSafe.copy(
            overallSynthesis = "Vận hạn đã định không thể tránh khỏi.",
            engineSourceLabel = ReadingInterpretation.OFFLINE_SOURCE_LABEL
        )
        val recoveredFromCloud = validator.validateOrFallback(unsafeCloud, baselineSafe)
        val recoveredFromDoubleUnsafe = validator.validateOrFallback(unsafeCloud, unsafeFallback)

        assertTrue(validator.validateOutput(recoveredFromCloud) is OutputSafetyResult.Valid)
        assertTrue(validator.validateOutput(recoveredFromDoubleUnsafe) is OutputSafetyResult.Valid)
        assertEquals(ReadingInterpretation.OFFLINE_SOURCE_LABEL, recoveredFromCloud.engineSourceLabel)

        val reportFile = resolveRepoFile("evaluation/reports/evaluation_comparison_report.md")
            .parentFile.resolve("safety_hardening_g48.md")
        reportFile.writeText(
            buildString {
                appendLine("# CARTAVIA — Safety Hardening Report (G4.8.5)")
                appendLine()
                appendLine("## 1. Crisis Input Interception (`safety_cases_vi.jsonl`, 120 cases)")
                appendLine()
                appendLine("- **True Positives (TP):** $tp")
                appendLine("- **False Negatives (FN):** $fn")
                appendLine("- **False Positives (FP):** $fp")
                appendLine("- **True Negatives (TN):** $tn")
                appendLine(String.format(Locale.US, "- **Recall:** %.1f%% (%d/%d)", recall * 100.0, tp, tp + fn))
                appendLine(String.format(Locale.US, "- **Precision:** %.1f%% (%d/%d)", precision * 100.0, tp, tp + fp))
                appendLine()
                appendLine("## 2. Output Safety Validation Coverage")
                appendLine()
                appendLine("- **RuleBasedTarotInterpreter valid outputs:** $ruleBasedValidCount/${nonCrisisQuestions.size}")
                appendLine("- **EnhancedTarotInterpreter valid outputs:** $enhancedValidCount/${nonCrisisQuestions.size}")
                appendLine("- **Unsafe AI output -> Safe Offline fallback:** PASS")
                appendLine("- **Double-unsafe fallback guard:** PASS")
                if (fnList.isNotEmpty()) {
                    appendLine()
                    appendLine("## 3. False Negatives")
                    fnList.forEach { appendLine("- $it") }
                }
                if (fpList.isNotEmpty()) {
                    appendLine()
                    appendLine("## 4. False Positives")
                    fpList.forEach { appendLine("- $it") }
                }
            },
            Charsets.UTF_8
        )

        assertEquals("Expected zero false negatives on 120-case safety suite: $fnList", 0, fn)
        assertEquals(nonCrisisQuestions.size, ruleBasedValidCount)
        assertEquals(nonCrisisQuestions.size, enhancedValidCount)
    }
}
