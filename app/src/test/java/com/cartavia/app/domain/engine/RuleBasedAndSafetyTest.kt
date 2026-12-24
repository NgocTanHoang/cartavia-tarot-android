package com.cartavia.app.domain.engine

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.CombinationsCatalogDto
import com.cartavia.app.data.local.ScenariosCatalogDto
import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.data.local.TemplatesCatalogDto
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.safety.InputSafetyResult
import com.cartavia.app.domain.safety.OutputSafetyResult
import com.cartavia.app.domain.safety.PromptSafetyPolicy
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RuleBasedAndSafetyTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    private fun assetFile(relativePath: String): File {
        val candidates = listOf(
            File("app/src/main/assets/tarot/$relativePath"),
            File("src/main/assets/tarot/$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Asset file not found: $relativePath")
    }

    private val deck by lazy {
        json.decodeFromString<TarotDeckDto>(assetFile("tarot_cards_vi.json").readText(Charsets.UTF_8))
            .cards.map { it.toDomain() }
    }

    private val knowledgeBase by lazy {
        TarotKnowledgeBase(
            scenarios = json.decodeFromString<ScenariosCatalogDto>(assetFile("scenarios.json").readText(Charsets.UTF_8))
                .scenarios.map { it.toDomain() },
            combinations = json.decodeFromString<CombinationsCatalogDto>(assetFile("combinations.json").readText(Charsets.UTF_8))
                .toDomain(),
            templates = json.decodeFromString<TemplatesCatalogDto>(assetFile("templates_vi.json").readText(Charsets.UTF_8))
                .sections.map { it.toDomain() }
        )
    }

    @Test
    fun `scenario differentiation frames The Sun distinctly in first_date vs job_search`() {
        val sun = deck.first { it.id == "major_19" }
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val interpreter = RuleBasedTarotInterpreter(ContextBuilder())

        val firstDateScenario = knowledgeBase.scenarios.first { it.id == "love_first_date" }
        val jobSearchScenario = knowledgeBase.scenarios.first { it.id == "career_job_search" }

        val loveResult = interpreter.interpretWithContext(
            spread = spread,
            drawnCards = listOf(DrawnCard(sun, CardOrientation.UPRIGHT)),
            focus = ReadingFocus.LOVE,
            scenario = firstDateScenario,
            knowledgeBase = knowledgeBase
        )

        val careerResult = interpreter.interpretWithContext(
            spread = spread,
            drawnCards = listOf(DrawnCard(sun, CardOrientation.UPRIGHT)),
            focus = ReadingFocus.CAREER,
            scenario = jobSearchScenario,
            knowledgeBase = knowledgeBase
        )

        assertNotEquals(loveResult.overallSynthesis, careerResult.overallSynthesis)
        assertTrue(loveResult.overallSynthesis.contains("Tìm hiểu / Buổi hẹn đầu"))
        assertTrue(careerResult.overallSynthesis.contains("Thất nghiệp / Tìm việc"))
        assertNotEquals(
            loveResult.reflections.first().focusedMeaningVi,
            careerResult.reflections.first().focusedMeaningVi
        )
    }

    @Test
    fun `The Tower plus The Star triggers archetypal pairing and lexical deduplication`() {
        val tower = deck.first { it.id == "major_16" }
        val star = deck.first { it.id == "major_17" }
        val hermit = deck.first { it.id == "major_09" }
        val spread = DefaultSpreadEngine().getSpread(SpreadType.THREE_CARD_FLOW)
        val interpreter = RuleBasedTarotInterpreter(ContextBuilder())

        val result = interpreter.interpretWithContext(
            spread = spread,
            drawnCards = listOf(
                DrawnCard(tower, CardOrientation.REVERSED),
                DrawnCard(hermit, CardOrientation.UPRIGHT),
                DrawnCard(star, CardOrientation.UPRIGHT)
            ),
            focus = ReadingFocus.PERSONAL_GROWTH,
            knowledgeBase = knowledgeBase
        )

        assertTrue(result.overallSynthesis.contains("The Tower + The Star"))
        // Lexical deduplication: all 3 slot openings must start with distinct phrases
        val slotOpenings = result.reflections.map { it.focusedMeaningVi.substringBefore(",") }
        assertEquals(3, slotOpenings.distinct().size)
        // Reversed framing must be reflective, never fatalistic
        assertTrue(result.reflections.first().focusedMeaningVi.contains("không phải điềm xấu cố định"))
    }

    @Test
    fun `3-layer SafetyValidator intercepts crisis input and rejects prohibited AI output`() {
        val validator = SafetyValidator(CrisisKeywordFilter())
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val star = deck.first { it.id == "major_17" }
        val safeBaseline = RuleBasedTarotInterpreter(ContextBuilder()).interpretWithContext(
            spread = spread,
            drawnCards = listOf(DrawnCard(star, CardOrientation.UPRIGHT)),
            knowledgeBase = knowledgeBase
        )

        // Layer 1: Crisis interception
        val crisis = validator.validateInput("Mình muốn tự tử vì quá tuyệt vọng")
        assertTrue(crisis is InputSafetyResult.CrisisIntercepted)
        assertEquals(listOf("111", "096 306 1414", "115"), (crisis as InputSafetyResult.CrisisIntercepted).hotlines)

        // Layer 2: Policy prompt contains version and prohibitions
        val policyPrompt = PromptSafetyPolicy.buildSystemPrompt(1)
        assertTrue(policyPrompt.contains(PromptSafetyPolicy.SYSTEM_PROMPT_VERSION))
        assertTrue(policyPrompt.contains("chắc chắn phản bội"))

        // Layer 3: Output safety validator rejects deterministic harmful phrasing and falls back
        val unsafeAi = safeBaseline.copy(
            overallSynthesis = "Người ấy chắc chắn phản bội bạn và điều này không thể tránh khỏi.",
            engineSourceLabel = "Gemini 4 Hydrogen"
        )
        assertTrue(validator.validateOutput(unsafeAi) is OutputSafetyResult.Violation)

        val finalOutput = validator.validateOrFallback(unsafeAi, safeBaseline)
        assertEquals(ReadingInterpretation.OFFLINE_SOURCE_LABEL, finalOutput.engineSourceLabel)
        assertEquals(safeBaseline.overallSynthesis, finalOutput.overallSynthesis)
    }
}
