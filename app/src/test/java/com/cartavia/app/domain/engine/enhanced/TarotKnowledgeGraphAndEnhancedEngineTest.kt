package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultShuffleEngine
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.model.CardConceptMappingSpec
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardRelationshipEdgeSpec
import com.cartavia.app.domain.model.CardRelationshipType
import com.cartavia.app.domain.model.DeckScope
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.SecureRandom

class TarotKnowledgeGraphAndEnhancedEngineTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun loadDeckFromRepo(): List<TarotCard> {
        val file = listOf(
            File("app/src/main/assets/tarot/tarot_cards_vi.json"),
            File("../app/src/main/assets/tarot/tarot_cards_vi.json")
        ).first { it.exists() }
        return json.decodeFromString<TarotDeckDto>(file.readText(Charsets.UTF_8)).cards.map { it.toDomain() }
    }

    @Test
    fun `full 78-card deck including Minor Arcana shuffles safely and validates Knowledge Graph`() {
        val deck = loadDeckFromRepo()
        assertEquals(78, deck.size)

        val drawn = DefaultShuffleEngine(SecureRandom()).shuffleAndDraw(
            deck = deck,
            count = 5,
            deckScope = DeckScope.FULL_DECK
        )
        assertEquals(5, drawn.size)
        assertEquals(5, drawn.map { it.card.id }.distinct().size)

        val kg = TarotKnowledgeGraph()
        val mappings = deck.map { card ->
            CardConceptMappingSpec(
                cardId = card.id,
                uprightConcepts = listOf("BEGINNING", "CLARITY"),
                reversedConcepts = listOf("INTROSPECTION", "PATIENCE"),
                element = card.element
            )
        }
        val validKb = TarotKnowledgeBase(cardConceptMappings = mappings)
        val ok = kg.validate(deck, validKb)
        assertTrue(ok.isValid)
        assertEquals(78, ok.coveredCardCount)

        val invalidKb = validKb.copy(
            cardRelationships = listOf(
                CardRelationshipEdgeSpec("unknown_99", "major_00", CardRelationshipType.COMPLEMENTARY, "test")
            )
        )
        val bad = kg.validate(deck, invalidKb)
        assertFalse(bad.isValid)
        assertTrue("unknown_99" in bad.unknownCardReferences)
    }

    @Test
    fun `EnhancedTarotInterpreter produces deterministic 25-40 word actions and differs Upright vs Reversed`() {
        val deck = loadDeckFromRepo()
        val spread = DefaultSpreadEngine().getSpread(SpreadType.THREE_CARD_FLOW)
        val safety = SafetyValidator(CrisisKeywordFilter())
        val contextBuilder = ContextBuilder()
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        val kg = TarotKnowledgeGraph()
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val enhanced = EnhancedTarotInterpreter(contextBuilder, composer, ruleBased, safety)

        val cardsUpright = listOf(
            DrawnCard(deck.first { it.id == "major_00" }, CardOrientation.UPRIGHT),
            DrawnCard(deck.first { it.id == "wands_01" }, CardOrientation.UPRIGHT),
            DrawnCard(deck.first { it.id == "major_17" }, CardOrientation.UPRIGHT)
        )
        val cardsReversed = listOf(
            DrawnCard(deck.first { it.id == "major_00" }, CardOrientation.REVERSED),
            DrawnCard(deck.first { it.id == "wands_01" }, CardOrientation.REVERSED),
            DrawnCard(deck.first { it.id == "major_17" }, CardOrientation.REVERSED)
        )

        val r1 = enhanced.interpretEnhanced(
            spread = spread,
            drawnCards = cardsUpright,
            focus = ReadingFocus.CAREER,
            userQuestionVi = "Mình vừa tốt nghiệp và đang tìm việc IT, có nên tiếp tục không?",
            sessionSeed = 12345L
        )
        val r2 = enhanced.interpretEnhanced(
            spread = spread,
            drawnCards = cardsUpright,
            focus = ReadingFocus.CAREER,
            userQuestionVi = "Mình vừa tốt nghiệp và đang tìm việc IT, có nên tiếp tục không?",
            sessionSeed = 12345L
        )
        val rRev = enhanced.interpretEnhanced(
            spread = spread,
            drawnCards = cardsReversed,
            focus = ReadingFocus.CAREER,
            userQuestionVi = "Mình vừa tốt nghiệp và đang tìm việc IT, có nên tiếp tục không?",
            sessionSeed = 12345L
        )

        assertEquals(r1.overallSynthesis, r2.overallSynthesis)
        assertEquals(r1.closingSuggestedActionVi, r2.closingSuggestedActionVi)
        assertNotEquals(r1.reflections.first().focusedMeaningVi, rRev.reflections.first().focusedMeaningVi)

        val actionWords = r1.closingSuggestedActionVi.trim().split(Regex("\\s+")).size
        assertTrue("Expected 25-40 words, got $actionWords", actionWords in 25..40)
    }
}
