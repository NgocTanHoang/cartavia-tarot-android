package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.PersonalizationContext
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.model.CardConceptMappingSpec
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardRelationshipEdgeSpec
import com.cartavia.app.domain.model.CardRelationshipType
import com.cartavia.app.domain.model.ConceptNodeSpec
import com.cartavia.app.domain.model.CuratedActionSpec
import com.cartavia.app.domain.model.CuratedPromptSpec
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.NarrativeFragmentSpec
import com.cartavia.app.domain.model.ScenarioCategory
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.TransitionsKnowledgeSpec
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentExhaustionAndDiversityTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun assetFile(name: String): File = listOf(
        File("app/src/main/assets/tarot/$name"),
        File("../app/src/main/assets/tarot/$name")
    ).first { it.exists() }

    private fun loadDeck(): List<TarotCard> =
        json.decodeFromString<TarotDeckDto>(assetFile("tarot_cards_vi.json").readText()).cards.map { it.toDomain() }

    private fun loadFullKb(): TarotKnowledgeBase {
        val conceptsObj = json.parseToJsonElement(assetFile("concepts.json").readText()).jsonObject
        val concepts = conceptsObj["concepts"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            ConceptNodeSpec(
                id = o["id"]!!.jsonPrimitive.content,
                labelVi = o["label_vi"]!!.jsonPrimitive.content,
                related = o["related"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
            )
        }

        val relObj = json.parseToJsonElement(assetFile("card_relationships.json").readText()).jsonObject
        val mappings = relObj["card_concepts"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            CardConceptMappingSpec(
                cardId = o["card_id"]!!.jsonPrimitive.content,
                uprightConcepts = o["upright_concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                reversedConcepts = o["reversed_concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                element = o["element"]?.jsonPrimitive?.content ?: ""
            )
        }
        val relEdges = relObj["relationships"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            CardRelationshipEdgeSpec(
                sourceId = o["source_id"]!!.jsonPrimitive.content,
                targetId = o["target_id"]!!.jsonPrimitive.content,
                type = CardRelationshipType.valueOf(o["type"]!!.jsonPrimitive.content),
                synthesisVi = o["synthesis_vi"]!!.jsonPrimitive.content
            )
        }

        val fragObj = json.parseToJsonElement(assetFile("narrative_fragments_vi.json").readText()).jsonObject
        val fragments = fragObj["fragments"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            NarrativeFragmentSpec(
                id = o["id"]!!.jsonPrimitive.content,
                applicableCards = o["applicable_cards"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                orientation = o["orientation"]?.jsonPrimitive?.content,
                concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                intent = o["intent"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                scenario = o["scenario"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                position = o["position"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                tone = o["tone"]?.jsonPrimitive?.content ?: "CALM_GROUNDED",
                textVi = o["text_vi"]!!.jsonPrimitive.content,
                version = o["version"]?.jsonPrimitive?.content ?: "1.0.0",
                reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
            )
        }

        val prmObj = json.parseToJsonElement(assetFile("reflection_prompts_vi.json").readText()).jsonObject
        val prompts = prmObj["prompts"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            CuratedPromptSpec(
                id = o["id"]!!.jsonPrimitive.content,
                concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                textVi = o["text_vi"]!!.jsonPrimitive.content,
                version = o["version"]?.jsonPrimitive?.content ?: "1.0.0",
                reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
            )
        }

        val actObj = json.parseToJsonElement(assetFile("suggested_actions_vi.json").readText()).jsonObject
        val actions = actObj["actions"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            CuratedActionSpec(
                id = o["id"]!!.jsonPrimitive.content,
                concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                textVi = o["text_vi"]!!.jsonPrimitive.content,
                version = o["version"]?.jsonPrimitive?.content ?: "1.0.0",
                reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
            )
        }

        val scenObj = json.parseToJsonElement(assetFile("scenarios.json").readText()).jsonObject
        val scenarios = scenObj["scenarios"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            ScenarioDefinition(
                id = o["id"]!!.jsonPrimitive.content,
                category = ScenarioCategory.valueOf(o["category"]!!.jsonPrimitive.content.uppercase()),
                labelVi = o["label_vi"]!!.jsonPrimitive.content,
                framingVi = o["framing_vi"]!!.jsonPrimitive.content
            )
        }

        val trObj = json.parseToJsonElement(assetFile("transitions_vi.json").readText()).jsonObject
        val transitions = TransitionsKnowledgeSpec(
            slotConnectorsVi = trObj["slot_connectors_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            contrastConnectorsVi = trObj["contrast_connectors_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            reinforceConnectorsVi = trObj["reinforce_connectors_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            synthesisOpeningsVi = trObj["synthesis_openings_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
        )

        return TarotKnowledgeBase(
            concepts = concepts,
            cardConceptMappings = mappings,
            cardRelationships = relEdges,
            narrativeFragments = fragments,
            curatedPrompts = prompts,
            curatedActions = actions,
            scenarios = scenarios,
            transitions = transitions
        )
    }

    private fun buildInterpreter(): EnhancedTarotInterpreter {
        val contextBuilder = ContextBuilder()
        val kg = TarotKnowledgeGraph()
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val safety = SafetyValidator(CrisisKeywordFilter())
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        return EnhancedTarotInterpreter(contextBuilder, composer, ruleBased, safety)
    }

    @Test
    fun `enhanced interpreter v22 produces distinct readings across topics, scenarios, spreads and seeds`() {
        val deck = loadDeck()
        val kb = loadFullKb()
        val interpreter = buildInterpreter()
        val spreadEngine = DefaultSpreadEngine()

        val sun = deck.first { it.id == "major_19" }
        val tower = deck.first { it.id == "major_16" }
        val star = deck.first { it.id == "major_17" }
        val threeCards = listOf(
            DrawnCard(tower, CardOrientation.UPRIGHT),
            DrawnCard(sun, CardOrientation.REVERSED),
            DrawnCard(star, CardOrientation.UPRIGHT)
        )

        // 1. Same card, different topics
        val loveRes = interpreter.interpretEnhanced(
            spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
            drawnCards = listOf(DrawnCard(sun, CardOrientation.UPRIGHT)),
            focus = ReadingFocus.LOVE,
            userQuestionVi = "Mối quan hệ của mình hiện tại thế nào?",
            knowledgeBase = kb,
            sessionSeed = 101L
        )
        val careerRes = interpreter.interpretEnhanced(
            spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
            drawnCards = listOf(DrawnCard(sun, CardOrientation.UPRIGHT)),
            focus = ReadingFocus.CAREER,
            userQuestionVi = "Công việc sắp tới của mình thế nào?",
            knowledgeBase = kb,
            sessionSeed = 101L
        )
        assertEquals(NarrativeComposer.INTERPRETER_VERSION, loveRes.interpreterVersion)
        assertNotEquals(loveRes.reflections.first().focusedMeaningVi, careerRes.reflections.first().focusedMeaningVi)

        // 2. Same cards, different scenarios
        val scenA = kb.scenarios.first { it.id == "love_first_date" }
        val scenB = kb.scenarios.first { it.id == "career_job_search" }
        val resScenA = interpreter.interpretEnhanced(
            spread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW),
            drawnCards = threeCards,
            focus = ReadingFocus.LOVE,
            scenario = scenA,
            knowledgeBase = kb,
            sessionSeed = 202L
        )
        val resScenB = interpreter.interpretEnhanced(
            spread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW),
            drawnCards = threeCards,
            focus = ReadingFocus.CAREER,
            scenario = scenB,
            knowledgeBase = kb,
            sessionSeed = 202L
        )
        assertNotEquals(resScenA.overallSynthesis, resScenB.overallSynthesis)

        // 3. Same question, different spreads
        val flowRes = interpreter.interpretEnhanced(
            spread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW),
            drawnCards = threeCards,
            focus = ReadingFocus.CAREER,
            userQuestionVi = "Mình có nên chuyển hướng công việc lúc này không?",
            knowledgeBase = kb,
            sessionSeed = 303L
        )
        val adviceRes = interpreter.interpretEnhanced(
            spread = spreadEngine.getSpread(SpreadType.MIND_BODY_SPIRIT),
            drawnCards = threeCards,
            focus = ReadingFocus.CAREER,
            userQuestionVi = "Mình có nên chuyển hướng công việc lúc này không?",
            knowledgeBase = kb,
            sessionSeed = 303L
        )
        assertNotEquals(flowRes.reflections.map { it.focusedMeaningVi }, adviceRes.reflections.map { it.focusedMeaningVi })

        // 4. Determinism for same sessionSeed
        val flowResAgain = interpreter.interpretEnhanced(
            spread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW),
            drawnCards = threeCards,
            focus = ReadingFocus.CAREER,
            userQuestionVi = "Mình có nên chuyển hướng công việc lúc này không?",
            knowledgeBase = kb,
            sessionSeed = 303L
        )
        assertEquals(flowRes.overallSynthesis, flowResAgain.overallSynthesis)
        assertEquals(flowRes.reflections.map { it.focusedMeaningVi }, flowResAgain.reflections.map { it.focusedMeaningVi })

        // 5. Content exhaustion & anti-cliche across 12 consecutive sessions
        val synthesizedOutputs = (1..12).map { idx ->
            val cardSlice = listOf(
                DrawnCard(deck[idx], CardOrientation.UPRIGHT),
                DrawnCard(deck[(idx * 3) % 78], CardOrientation.REVERSED),
                DrawnCard(deck[(idx * 5 + 1) % 78], CardOrientation.UPRIGHT)
            )
            interpreter.interpretEnhanced(
                spread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW),
                drawnCards = cardSlice,
                focus = ReadingFocus.CAREER,
                knowledgeBase = kb,
                personalizationContext = PersonalizationContext(
                    recentReadingCount7Days = 4,
                    recentTopics = listOf("Sự nghiệp", "Sự nghiệp"),
                    recentActionTexts = emptyList(),
                    recentPromptTexts = emptyList()
                ),
                sessionSeed = 1000L + idx
            )
        }
        val uniqueSyntheses = synthesizedOutputs.map { it.overallSynthesis }.distinct().size
        assertTrue("Expected high synthesis diversity across 12 sessions, got $uniqueSyntheses", uniqueSyntheses >= 10)
        synthesizedOutputs.forEach { res ->
            val fullText = (res.reflections.map { it.focusedMeaningVi } + res.overallSynthesis).joinToString(" ").lowercase()
            assertFalse("Avoid fatalistic cliche 'vũ trụ'", "vũ trụ" in fullText)
            val actionWords = res.closingSuggestedActionVi.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
            assertTrue("Action word budget 25..40 violated: $actionWords", actionWords in 25..40)
        }
    }

    @Test
    fun `unapproved fragments prompts and actions are strictly excluded from retrieval`() {
        val deck = loadDeck()
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val drawn = DrawnCard(deck.first { it.id == "major_00" }, CardOrientation.UPRIGHT)
        val nonApprovedStatuses = listOf("DRAFT", "GENERATED_PENDING_REVIEW", "REJECTED", "DEPRECATED")

        val unapprovedKb = TarotKnowledgeBase(
            narrativeFragments = nonApprovedStatuses.mapIndexed { idx, st ->
                NarrativeFragmentSpec(
                    id = "unapproved_frag_$idx",
                    applicableCards = listOf("major_00"),
                    focus = listOf("GENERAL"),
                    position = listOf("PRESENT"),
                    textVi = "Nội dung chưa duyệt $st",
                    reviewStatus = st
                )
            },
            curatedPrompts = nonApprovedStatuses.mapIndexed { idx, st ->
                CuratedPromptSpec(
                    id = "unapproved_prm_$idx",
                    focus = listOf("GENERAL"),
                    textVi = "Câu hỏi chưa duyệt $st",
                    reviewStatus = st
                )
            },
            curatedActions = nonApprovedStatuses.mapIndexed { idx, st ->
                CuratedActionSpec(
                    id = "unapproved_act_$idx",
                    focus = listOf("GENERAL"),
                    textVi = "Hành động chưa duyệt $st",
                    reviewStatus = st
                )
            }
        )

        val packet = ContextBuilder().build(
            spread = spread,
            drawnCards = listOf(drawn),
            focus = ReadingFocus.GENERAL,
            knowledgeBase = unapprovedKb,
            sessionSeed = 77L
        )
        val retriever = OfflineContentRetriever(ExpertRuleEngine())
        assertNull(retriever.retrieveBestFragment(drawn, spread.positions.first(), emptyList(), packet, emptySet()))
        assertEquals("FALLBACK_ACT", retriever.retrieveBestAction(emptyList(), packet, "FALLBACK_ACT"))
        assertEquals("FALLBACK_PRM", retriever.retrieveBestPrompt(emptyList(), packet, "FALLBACK_PRM"))
    }
}
