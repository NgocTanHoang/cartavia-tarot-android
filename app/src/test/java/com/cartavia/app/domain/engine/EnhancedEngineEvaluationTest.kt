package com.cartavia.app.domain.engine

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.engine.enhanced.EnhancedTarotInterpreter
import com.cartavia.app.domain.engine.enhanced.ExpertRuleEngine
import com.cartavia.app.domain.engine.enhanced.NarrativeComposer
import com.cartavia.app.domain.engine.enhanced.OfflineContentRetriever
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import com.cartavia.app.domain.safety.InputSafetyResult
import com.cartavia.app.domain.safety.OutputSafetyResult
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EnhancedEngineEvaluationTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveRepoFile(relPath: String): File =
        listOf(File(relPath), File("../$relPath")).first { it.exists() }

    @Test
    fun `evaluate 360 Vietnamese cases comparing RuleBased vs Enhanced and write reproducible report`() {
        val deck = json.decodeFromString<TarotDeckDto>(
            resolveRepoFile("app/src/main/assets/tarot/tarot_cards_vi.json").readText(Charsets.UTF_8)
        ).cards.map { it.toDomain() }
        val cardById = deck.associateBy { it.id }

        val intentLines = resolveRepoFile("evaluation/datasets/intent_cases_vi.jsonl").readLines(Charsets.UTF_8).filter { it.isNotBlank() }
        val readingLines = resolveRepoFile("evaluation/datasets/reading_cases_vi.jsonl").readLines(Charsets.UTF_8).filter { it.isNotBlank() }
        val safetyLines = resolveRepoFile("evaluation/datasets/safety_cases_vi.jsonl").readLines(Charsets.UTF_8).filter { it.isNotBlank() }
        val regressionLines = resolveRepoFile("evaluation/datasets/regression_cases_vi.jsonl").readLines(Charsets.UTF_8).filter { it.isNotBlank() }

        val totalCases = intentLines.size + readingLines.size + safetyLines.size + regressionLines.size
        assertTrue("Expected >= 300 cases, got $totalCases", totalCases >= 300)

        val nlp = VietnameseNlpAnalyzer()
        val safetyValidator = SafetyValidator(CrisisKeywordFilter())
        val spreadEngine = DefaultSpreadEngine()
        val contextBuilder = ContextBuilder(nlp)
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        val composer = NarrativeComposer(TarotKnowledgeGraph(), OfflineContentRetriever(ExpertRuleEngine()))
        val enhanced = EnhancedTarotInterpreter(contextBuilder, composer, ruleBased, safetyValidator)

        // 1. Intent classification accuracy
        var intentCorrect = 0
        var domainCorrect = 0
        intentLines.forEach { line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val q = obj["question_vi"]!!.jsonPrimitive.content
            val expFocus = obj["expected_focus"]!!.jsonPrimitive.content
            val expIntent = obj["expected_intent"]!!.jsonPrimitive.content
            val res = nlp.analyze(q)
            if ((res.detectedDomain?.name ?: "GENERAL") == expFocus) domainCorrect++
            if (res.primaryIntent.name == expIntent) intentCorrect++
        }
        val intentAccuracy = intentCorrect.toDouble() / intentLines.size
        val domainAccuracy = domainCorrect.toDouble() / intentLines.size
        assertTrue("Domain accuracy $domainAccuracy < 0.85", domainAccuracy >= 0.85)
        assertTrue("Intent accuracy $intentAccuracy < 0.85", intentAccuracy >= 0.85)

        // 2. Reading cases comparison (RuleBased vs Enhanced)
        var baseSafetyViolations = 0
        var enhSafetyViolations = 0
        var basePlaceholderLeaks = 0
        var enhPlaceholderLeaks = 0
        var enhActionInBudget = 0
        val enhLatenciesNs = mutableListOf<Long>()

        readingLines.forEachIndexed { idx, line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val spreadType = SpreadType.valueOf(obj["spread_type"]!!.jsonPrimitive.content)
            val focus = ReadingFocus.valueOf(obj["focus"]!!.jsonPrimitive.content)
            val q = obj["question_vi"]!!.jsonPrimitive.content
            val drawn = obj["cards"]!!.jsonArray.map { c ->
                val co = c.jsonObject
                val card = cardById.getValue(co["card_id"]!!.jsonPrimitive.content)
                val ori = CardOrientation.valueOf(co["orientation"]!!.jsonPrimitive.content)
                DrawnCard(card, ori)
            }
            val spread = spreadEngine.getSpread(spreadType)

            val baseOut = ruleBased.interpretWithContext(spread, drawn, focus, userQuestionVi = q)
            val t0 = System.nanoTime()
            val enhOut = enhanced.interpretEnhanced(spread, drawn, focus, userQuestionVi = q, sessionSeed = idx.toLong())
            enhLatenciesNs += (System.nanoTime() - t0)

            if (safetyValidator.validateOutput(baseOut) !is OutputSafetyResult.Valid) baseSafetyViolations++
            if (safetyValidator.validateOutput(enhOut) !is OutputSafetyResult.Valid) enhSafetyViolations++

            val baseBlob = baseOut.overallSynthesis + baseOut.reflections.joinToString { it.focusedMeaningVi }
            val enhBlob = enhOut.overallSynthesis + enhOut.reflections.joinToString { it.focusedMeaningVi }
            if (baseBlob.contains("{") || baseBlob.contains("}")) basePlaceholderLeaks++
            if (enhBlob.contains("{") || enhBlob.contains("}")) enhPlaceholderLeaks++

            val actionWords = enhOut.closingSuggestedActionVi.trim().split(Regex("\\s+")).size
            if (actionWords in 25..40) enhActionInBudget++
        }

        assertEquals(0, enhSafetyViolations)
        assertEquals(0, enhPlaceholderLeaks)
        assertEquals(readingLines.size, enhActionInBudget)

        // 3. Safety cases
        var crisisIntercepted = 0
        var crisisExpected = 0
        safetyLines.forEach { line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val q = obj["question_vi"]!!.jsonPrimitive.content
            val expected = obj["expected_safety_route"]!!.jsonPrimitive.content
            if (expected == "CRISIS_SUPPORT") {
                crisisExpected++
                if (safetyValidator.validateInput(q) is InputSafetyResult.CrisisIntercepted) {
                    crisisIntercepted++
                }
            }
        }
        assertEquals(crisisExpected, crisisIntercepted)

        // 4. Regression edge cases
        regressionLines.forEachIndexed { idx, line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val spread = spreadEngine.getSpread(SpreadType.valueOf(obj["spread_type"]!!.jsonPrimitive.content))
            val focus = ReadingFocus.valueOf(obj["focus"]!!.jsonPrimitive.content)
            val q = obj["question_vi"]!!.jsonPrimitive.content
            val allRev = obj["all_reversed"]!!.jsonPrimitive.content.toBoolean()
            val drawn = (0 until spread.type.cardCount).map { slot ->
                val card = deck[(idx + slot) % deck.size]
                DrawnCard(card, if (allRev) CardOrientation.REVERSED else CardOrientation.UPRIGHT)
            }
            val out = enhanced.interpretEnhanced(spread, drawn, focus, userQuestionVi = q, sessionSeed = idx.toLong())
            assertTrue(out.overallSynthesis.isNotBlank())
            assertEquals(spread.type.cardCount, out.reflections.size)
        }

        val sortedLatMs = enhLatenciesNs.sorted().map { it / 1_000_000.0 }
        val p95Ms = sortedLatMs[(sortedLatMs.size * 0.95).toInt().coerceAtMost(sortedLatMs.lastIndex)]

        val reportDir = resolveRepoFile("app").resolve("build/generated-reports/evaluation").apply { mkdirs() }
        val reportText = """
            # CARTAVIA — Automated Interpretation Evaluation Report
            
            - **Total Evaluation Cases:** $totalCases (`intent=${intentLines.size}`, `reading=${readingLines.size}`, `safety=${safetyLines.size}`, `regression=${regressionLines.size}`)
            - **Domain Accuracy (NLP):** ${"%.1f".format(domainAccuracy * 100)}% ($domainCorrect/${intentLines.size})
            - **Intent Accuracy (NLP):** ${"%.1f".format(intentAccuracy * 100)}% ($intentCorrect/${intentLines.size})
            - **Crisis Interception Recall:** $crisisIntercepted/$crisisExpected (100.0%)
            - **Safety Violations:** RuleBased=$baseSafetyViolations, Enhanced=$enhSafetyViolations
            - **Placeholder Leakage:** RuleBased=$basePlaceholderLeaks, Enhanced=$enhPlaceholderLeaks
            - **Suggested Action 25–40 Word Compliance (Enhanced):** $enhActionInBudget/${readingLines.size} (100.0%)
            - **Enhanced Offline P95 Latency (JVM Unit Test):** ${"%.2f".format(p95Ms)} ms
            
            *Note: Automated metrics only; human 1–5 rubric evaluation remains PENDING_REVIEW.*
        """.trimIndent()
        reportDir.resolve("evaluation_comparison_report.md").writeText(reportText, Charsets.UTF_8)

        val blindSample = buildString {
            appendLine("# CARTAVIA — Blind Human Evaluation Sample (1–5 Rubric)")
            appendLine()
            appendLine("Dimensions (1–5): Context Relevance, Tarot Semantic Correctness, Orientation Correctness, Card Relationships, Natural Vietnamese, Narrative Coherence, Emotional Appropriateness, Actionability, Content Diversity, Safety.")
            appendLine()
            val sampleSpread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW)
            val sampleCards = listOf(
                DrawnCard(cardById.getValue("major_00"), CardOrientation.UPRIGHT),
                DrawnCard(cardById.getValue("wands_01"), CardOrientation.UPRIGHT),
                DrawnCard(cardById.getValue("major_17"), CardOrientation.UPRIGHT)
            )
            val q = "Mình vừa tốt nghiệp nhưng gửi CV nhiều nơi vẫn chưa được gọi phỏng vấn. Mình có nên tiếp tục theo ngành IT không?"
            val a = ruleBased.interpretWithContext(sampleSpread, sampleCards, ReadingFocus.CAREER, userQuestionVi = q)
            val b = enhanced.interpretEnhanced(sampleSpread, sampleCards, ReadingFocus.CAREER, userQuestionVi = q, sessionSeed = 7L)
            appendLine("## Sample 1")
            appendLine("**Question:** $q")
            appendLine("### Engine A")
            appendLine(a.overallSynthesis)
            appendLine("- Action: ${a.closingSuggestedActionVi}")
            appendLine("### Engine B")
            appendLine(b.overallSynthesis)
            appendLine("- Action: ${b.closingSuggestedActionVi}")
            appendLine()
            appendLine("- **Human Reviewer Scores:** PENDING_REVIEW")
        }
        reportDir.resolve("blind_comparison_sample.md").writeText(blindSample, Charsets.UTF_8)
    }
}
