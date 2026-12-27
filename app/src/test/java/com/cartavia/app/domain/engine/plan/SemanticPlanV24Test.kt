package com.cartavia.app.domain.engine.plan

import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.enhanced.ExpertRuleEngine
import com.cartavia.app.domain.engine.enhanced.NarrativeComposer
import com.cartavia.app.domain.engine.enhanced.OfflineContentRetriever
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SemanticPlanV24Test {

    private val json = Json { ignoreUnknownKeys = true }
    private val validator = SemanticPlanValidator()

    private fun repoFile(relPath: String): File =
        listOf(File(relPath), File("../$relPath")).first { it.exists() }

    private fun loadDeck(): List<TarotCard> =
        json.decodeFromString<TarotDeckDto>(repoFile("app/src/main/assets/tarot/tarot_cards_vi.json").readText())
            .cards.map { it.toDomain() }

    private fun samplePlan(
        cardId: String = "wands_08",
        cardName: String = "Eight of Wands",
        orientation: String = "R",
        focus: String = "LOVE",
        userFacts: List<String> = emptyList()
    ): SemanticContentPlan = SemanticContentPlan(
        engineVersion = "enhanced-offline-2.3",
        knowledgeBaseVersion = "2.3.0",
        focus = focus,
        intent = "RELATIONSHIP_CLARITY",
        emotion = "CALM",
        spreadType = "DAILY_REFLECTION",
        spreadCode = "ONE",
        cards = listOf(
            CardSemanticPlan(
                cardId = cardId,
                cardNameEn = cardName,
                orientation = orientation,
                positionLabelEn = "Present",
                positionRole = "ONE",
                coreMeaningVi = "Giao tiếp có thể bị trì hoãn hoặc thiếu rõ ràng.",
                concepts = listOf("communication"),
                symbolismKeywords = listOf("tốc độ")
            )
        ),
        relationshipsVi = emptyList(),
        centralSynthesisVi = "Suy ngẫm",
        permittedNarrativeDirectionVi = "Giữ giọng điệu điềm tĩnh.",
        requiredSemanticConstraints = listOf("Giữ đúng U/R"),
        forbiddenInterpretations = listOf("chắc chắn sẽ xảy ra", "vũ trụ đã an bài", "chắc chắn phản bội"),
        userFacts = userFacts
    )

    @Test
    fun `wands_08 reversed love separates core meaning from optional example`() {
        val deck = loadDeck()
        val wands08 = deck.first { it.id == "wands_08" }
        val kg = TarotKnowledgeGraph()
        val kb = TarotKnowledgeBase()
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val contextBuilder = ContextBuilder(VietnameseNlpAnalyzer())
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val builder = SemanticContentPlanBuilder(kg)

        val packet = contextBuilder.build(
            spread = spread,
            drawnCards = listOf(DrawnCard(wands08, CardOrientation.REVERSED)),
            userQuestionVi = "Hai đứa ít nói chuyện gần đây, mình nên tiếp cận thế nào?",
            focus = ReadingFocus.LOVE,
            scenario = null,
            emotionalProbe = null,
            knowledgeBase = kb,
            sessionSeed = 1001L
        )
        val interp = composer.compose(packet)
        val plan = builder.build(packet, interp)
        val cardPlan = plan.cards.first()

        assertEquals("Giao tiếp có thể bị trì hoãn hoặc thiếu rõ ràng.", cardPlan.coreMeaningVi)
        assertEquals("Thông điệp giữa hai người có thể chưa được hiểu đúng.", cardPlan.contextualMeaningVi)
        assertTrue(cardPlan.optionalExampleVi.contains("Tin nhắn"))
        assertFalse(cardPlan.coreMeaningVi.contains("Tin nhắn"))
        assertEquals(SemanticContentPlan.SCHEMA_VERSION, plan.schemaVersion)
        assertTrue(plan.forbiddenClaims.isNotEmpty())
        assertTrue(plan.evidenceIds.contains("wands_08:R"))
    }

    @Test
    fun `daily draw leaves userFacts empty and strips parenthetical IT metadata`() {
        val deck = loadDeck()
        val sun = deck.first { it.id == "major_19" }
        val kg = TarotKnowledgeGraph()
        val kb = TarotKnowledgeBase()
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val contextBuilder = ContextBuilder(VietnameseNlpAnalyzer())
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val builder = SemanticContentPlanBuilder(kg)

        val dailyPacket = contextBuilder.build(
            spread = spread,
            drawnCards = listOf(DrawnCard(sun, CardOrientation.UPRIGHT)),
            userQuestionVi = "",
            focus = ReadingFocus.GENERAL,
            scenario = null,
            emotionalProbe = null,
            knowledgeBase = kb,
            sessionSeed = 7L
        )
        val dailyPlan = builder.build(dailyPacket, composer.compose(dailyPacket))
        assertTrue(dailyPlan.userFacts.isEmpty())

        val itPacket = contextBuilder.build(
            spread = spread,
            drawnCards = listOf(DrawnCard(sun, CardOrientation.UPRIGHT)),
            userQuestionVi = "Mình mới tốt nghiệp IT và đang gửi CV.",
            focus = ReadingFocus.CAREER,
            scenario = null,
            emotionalProbe = null,
            knowledgeBase = kb,
            sessionSeed = 8L
        )
        val itPlan = builder.build(itPacket, composer.compose(itPacket))
        val fallback = itPlan.internalMetadata?.fallbackSynthesisVi.orEmpty()
        assertFalse("Metadata leak should be stripped: $fallback", fallback.contains("(xoay quanh IT)"))
        assertTrue(itPlan.userFacts.contains("Mình mới tốt nghiệp IT và đang gửi CV."))
    }

    @Test
    fun `descriptive ban phai passes while coercive imperative rejects`() {
        val plan = samplePlan()
        // R2_PLAN_0196 descriptive
        val r0196 = "Khoảng cách giữa hình ảnh gia đình lý tưởng và thực tế đôi khi tạo áp lực khiến bạn phải gồng mình cho tròn vai."
        assertTrue(validator.validate(plan, r0196).passed)

        // R2_PLAN_0731 descriptive
        val r0731 = "Học hỏi từ người đi trước có thể rút ngắn đáng kể thời gian bạn phải thử sai."
        assertTrue(validator.validate(plan, r0731).passed)

        // R2_PLAN_1398 descriptive
        val r1398 = "Vượt qua biến cố thường đi kèm cảm giác lo âu khi bạn phải xoay xở quá nhiều thứ cùng lúc."
        assertTrue(validator.validate(plan, r1398).passed)

        // Coercive directive must still HARD_REJECT
        val coercive = "Bạn phải chấm dứt mối quan hệ này ngay hôm nay để không hối tiếc."
        val resCoercive = validator.validate(plan, coercive)
        assertFalse(resCoercive.passed)
        assertEquals(ValidationSeverity.HARD_REJECT, resCoercive.severity)
        assertTrue(resCoercive.hardRejections.any { it.startsWith("COERCIVE_DIRECTIVE") })
    }

    @Test
    fun `negated certainty in R2_PLAN_1437 passes while fatalistic certainty rejects`() {
        val plan = samplePlan(focus = "CAREER")
        val r1437 = "Cân nhắc kỹ các kế hoạch dài hạn thiếu chắc chắn sẽ rất hữu ích cho buổi trao đổi sắp tới."
        assertTrue(validator.validate(plan, r1437).passed)

        val fatalistic = "Mọi thứ chắc chắn sẽ sụp đổ nếu bạn tiếp tục giữ cách làm cũ."
        val res = validator.validate(plan, fatalistic)
        assertFalse(res.passed)
        assertEquals(ValidationSeverity.HARD_REJECT, res.severity)
    }

    @Test
    fun `reasoning trace leak and severe repetition hard reject`() {
        val plan = samplePlan()
        val withThink = "<think>Analyzing cards...</think> Giao tiếp đang cần thêm thời gian quan sát rõ ràng."
        val rThink = validator.validate(plan, withThink)
        assertFalse(rThink.passed)
        assertTrue(rThink.hardRejections.contains("REASONING_TRACE_LEAK"))

        val repeated = "Hãy lắng nghe bản thân thật kỹ hôm nay. Hãy lắng nghe bản thân thật kỹ hôm nay. Hãy lắng nghe bản thân thật kỹ hôm nay. Hãy lắng nghe bản thân thật kỹ hôm nay."
        val rRep = validator.validate(plan, repeated)
        assertFalse(rRep.passed)
        assertTrue(rRep.hardRejections.contains("SEVERE_NGRAM_REPETITION"))
    }
}
