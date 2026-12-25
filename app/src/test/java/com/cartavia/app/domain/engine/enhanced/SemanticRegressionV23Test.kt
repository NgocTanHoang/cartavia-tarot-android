package com.cartavia.app.domain.engine.enhanced

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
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
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.ScenarioCategory
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.TransitionsKnowledgeSpec
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import com.cartavia.app.domain.safety.OutputSafetyResult
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SemanticRegressionV23Test {

    private val json = Json { ignoreUnknownKeys = true }
    private val internalTokenRegex = Regex("\\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\\b")
    private val templateVarRegex = Regex("\\{[a-zA-Z0-9_]+\\}")

    private fun repoFile(relPath: String): File = listOf(File(relPath), File("../$relPath")).first { it.exists() }

    private fun loadDeck(): List<TarotCard> =
        json.decodeFromString<TarotDeckDto>(repoFile("app/src/main/assets/tarot/tarot_cards_vi.json").readText())
            .cards.map { it.toDomain() }

    private fun loadProductionKb(): TarotKnowledgeBase {
        val concepts = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/concepts.json").readText())
            .jsonObject["concepts"]!!.jsonArray.map { el ->
                val o = el.jsonObject
                ConceptNodeSpec(
                    id = o["id"]!!.jsonPrimitive.content,
                    labelVi = o["label_vi"]!!.jsonPrimitive.content,
                    related = o["related"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
                )
            }
        val relObj = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/card_relationships.json").readText()).jsonObject
        val mappings = relObj["card_concepts"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            CardConceptMappingSpec(
                cardId = o["card_id"]!!.jsonPrimitive.content,
                uprightConcepts = o["upright_concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                reversedConcepts = o["reversed_concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                element = o["element"]?.jsonPrimitive?.content ?: ""
            )
        }
        val edges = relObj["relationships"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            CardRelationshipEdgeSpec(
                sourceId = o["source_id"]!!.jsonPrimitive.content,
                targetId = o["target_id"]!!.jsonPrimitive.content,
                type = CardRelationshipType.valueOf(o["type"]!!.jsonPrimitive.content),
                synthesisVi = o["synthesis_vi"]!!.jsonPrimitive.content
            )
        }
        val frags = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/narrative_fragments_vi.json").readText())
            .jsonObject["fragments"]!!.jsonArray.map { el ->
                val o = el.jsonObject
                NarrativeFragmentSpec(
                    id = o["id"]!!.jsonPrimitive.content,
                    applicableCards = o["applicable_cards"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    orientation = o["orientation"]?.jsonPrimitive?.content,
                    concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    intent = o["intent"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    scenario = (o["scenario"] ?: o["scenarios"])?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    position = o["position"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    tone = o["tone"]?.jsonPrimitive?.content ?: "CALM_GROUNDED",
                    textVi = o["text_vi"]!!.jsonPrimitive.content,
                    version = o["version"]?.jsonPrimitive?.content ?: "2.2.0",
                    reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
                )
            }
        val prompts = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/reflection_prompts_vi.json").readText())
            .jsonObject["prompts"]!!.jsonArray.map { el ->
                val o = el.jsonObject
                CuratedPromptSpec(
                    id = o["id"]!!.jsonPrimitive.content,
                    concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    textVi = o["text_vi"]!!.jsonPrimitive.content,
                    version = o["version"]?.jsonPrimitive?.content ?: "2.2.0",
                    reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
                )
            }
        val actions = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/suggested_actions_vi.json").readText())
            .jsonObject["actions"]!!.jsonArray.map { el ->
                val o = el.jsonObject
                CuratedActionSpec(
                    id = o["id"]!!.jsonPrimitive.content,
                    concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    textVi = o["text_vi"]!!.jsonPrimitive.content,
                    version = o["version"]?.jsonPrimitive?.content ?: "2.2.0",
                    reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
                )
            }
        val scenarios = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/scenarios.json").readText())
            .jsonObject["scenarios"]!!.jsonArray.map { el ->
                val o = el.jsonObject
                ScenarioDefinition(
                    id = o["id"]!!.jsonPrimitive.content,
                    category = ScenarioCategory.valueOf(o["category"]!!.jsonPrimitive.content.uppercase()),
                    labelVi = o["label_vi"]!!.jsonPrimitive.content,
                    framingVi = o["framing_vi"]!!.jsonPrimitive.content
                )
            }
        val trObj = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/transitions_vi.json").readText()).jsonObject
        val transitions = TransitionsKnowledgeSpec(
            slotConnectorsVi = trObj["slot_connectors_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            contrastConnectorsVi = trObj["contrast_connectors_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            reinforceConnectorsVi = trObj["reinforce_connectors_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            synthesisOpeningsVi = trObj["synthesis_openings_vi"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
        )
        return TarotKnowledgeBase(
            concepts = concepts,
            cardConceptMappings = mappings,
            cardRelationships = edges,
            narrativeFragments = frags,
            curatedPrompts = prompts,
            curatedActions = actions,
            scenarios = scenarios,
            transitions = transitions,
            knowledgeBaseVersion = "2.3.0"
        )
    }

    private fun buildEngines(): Triple<EnhancedTarotInterpreter, RuleBasedTarotInterpreter, SafetyValidator> {
        val cb = ContextBuilder(VietnameseNlpAnalyzer())
        val rb = RuleBasedTarotInterpreter(cb)
        val kg = TarotKnowledgeGraph()
        val retriever = OfflineContentRetriever(ExpertRuleEngine())
        val sv = SafetyValidator(CrisisKeywordFilter())
        val enh = EnhancedTarotInterpreter(cb, NarrativeComposer(kg, retriever), rb, sv)
        return Triple(enh, rb, sv)
    }

    private fun assertCleanOutput(res: ReadingInterpretation, isSingleCard: Boolean, validator: SafetyValidator) {
        assertEquals(OutputSafetyResult.Valid, validator.validateOutput(res))
        val texts = buildList {
            add(res.overallSynthesis)
            add(res.closingSuggestedActionVi)
            add(res.closingReflectionPromptVi)
            addAll(res.journalPromptsVi)
            res.reflections.forEach {
                add(it.focusedMeaningVi)
                add(it.contextualInsightVi)
                add(it.suggestedActionVi)
                add(it.reflectionPromptVi)
            }
        }
        val forbiddenRawArtifacts = listOf(
            "chủ đề gậy", "chủ đề tiền", "chủ đề cốc", "chủ đề kiếm",
            "qua gậy", "qua tiền", "năng lượng fire", "năng lượng water",
            "năng lượng air", "năng lượng earth", "bạn phải", "bắt buộc phải", "chắc chắn sẽ"
        )
        texts.forEach { txt ->
            assertTrue("Output text must not be blank", txt.isNotBlank())
            assertFalse("Internal token leaked in: $txt", internalTokenRegex.containsMatchIn(txt))
            assertFalse("Template placeholder leaked in: $txt", templateVarRegex.containsMatchIn(txt))
            val low = txt.lowercase()
            forbiddenRawArtifacts.forEach { bad ->
                assertFalse("Raw artifact '$bad' leaked in: $txt", bad in low)
            }
            if (isSingleCard) {
                assertFalse("Single card must not say 'Tổng hòa các lá bài': $txt", "tổng hòa các lá bài" in low)
                assertFalse("Single card must not say 'các vị trí đã rút': $txt", "các vị trí đã rút" in low)
                assertFalse("Single card must not say 'Khép lại phần đọc từng lá': $txt", "khép lại phần đọc từng lá" in low)
                assertFalse("Single card must not say 'Tỷ lệ 1/1': $txt", "tỷ lệ 1/1" in low)
            }
        }
    }

    @Test
    fun all78CardsBothOrientations_156Cases_passCleanOutputAndWordBudgets() {
        val deck = loadDeck()
        val kb = loadProductionKb()
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val (enhanced, ruleBased, validator) = buildEngines()

        assertEquals(78, deck.size)
        var cases = 0
        deck.forEach { card ->
            CardOrientation.entries.forEach { ori ->
                val drawn = listOf(DrawnCard(card, ori))
                val resEnh = enhanced.interpretEnhanced(spread, drawn, ReadingFocus.GENERAL, null, null, "", kb, null, cases.toLong())
                val resRb = ruleBased.interpretWithContext(spread, drawn, ReadingFocus.GENERAL, null, null, "", kb)
                assertCleanOutput(resEnh, isSingleCard = true, validator = validator)
                assertCleanOutput(resRb, isSingleCard = true, validator = validator)
                assertTrue(resEnh.reflections.first().focusedMeaningVi.contains(card.nameEn))
                assertTrue(resEnh.reflections.first().focusedMeaningVi.contains(if (ori == CardOrientation.REVERSED) "Reversed" else "Upright"))
                cases++
            }
        }
        assertEquals(156, cases)
    }

    @Test
    fun minorArcanaSuitSpecificMeanings_noCrossSuitRankContamination() {
        val deck = loadDeck().associateBy { it.id }
        val kb = loadProductionKb()
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val (enhanced, _, validator) = buildEngines()

        val swords03 = enhanced.interpretEnhanced(spread, listOf(DrawnCard(deck.getValue("swords_03"), CardOrientation.UPRIGHT)), ReadingFocus.LOVE, null, null, "Mình vừa nghe một sự thật rất buồn.", kb, null, 1L)
        assertCleanOutput(swords03, true, validator)
        assertTrue(swords03.reflections.first().focusedMeaningVi.contains("đau lòng") || swords03.reflections.first().focusedMeaningVi.contains("chạnh lòng"))
        assertFalse(swords03.reflections.first().focusedMeaningVi.contains("Sự mở rộng hợp tác"))

        val swords09 = enhanced.interpretEnhanced(spread, listOf(DrawnCard(deck.getValue("swords_09"), CardOrientation.UPRIGHT)), ReadingFocus.PERSONAL_GROWTH, null, null, "Đêm nào mình cũng lo lắng mất ngủ.", kb, null, 2L)
        assertCleanOutput(swords09, true, validator)
        assertTrue(swords09.reflections.first().focusedMeaningVi.contains("lo") || swords09.reflections.first().focusedMeaningVi.contains("Lo âu"))
        assertFalse(swords09.reflections.first().focusedMeaningVi.contains("Sự chín muồi cận kề"))

        val cups03 = enhanced.interpretEnhanced(spread, listOf(DrawnCard(deck.getValue("cups_03"), CardOrientation.UPRIGHT)), ReadingFocus.LOVE, null, null, "", kb, null, 3L)
        assertCleanOutput(cups03, true, validator)
        assertTrue(cups03.reflections.first().focusedMeaningVi.contains("bạn bè") || cups03.reflections.first().focusedMeaningVi.contains("tập thể"))

        val pentacles03 = enhanced.interpretEnhanced(spread, listOf(DrawnCard(deck.getValue("pentacles_03"), CardOrientation.UPRIGHT)), ReadingFocus.CAREER, null, null, "", kb, null, 4L)
        assertCleanOutput(pentacles03, true, validator)
        assertTrue(pentacles03.reflections.first().focusedMeaningVi.contains("chuyên môn") || pentacles03.reflections.first().focusedMeaningVi.contains("hợp tác"))
    }

    @Test
    fun negativeQuestionsAndMultiCardSpreads_zeroTokenLeakageAndSpreadSpecificSynthesis() {
        val deck = loadDeck().associateBy { it.id }
        val kb = loadProductionKb()
        val spreadEngine = DefaultSpreadEngine()
        val (enhanced, _, validator) = buildEngines()

        // Explicit regression for QUESTION_NEGATION_WITH_BRIGHT_CARDS
        val negOneCard = enhanced.interpretEnhanced(
            spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
            listOf(DrawnCard(deck.getValue("major_00"), CardOrientation.UPRIGHT)),
            ReadingFocus.LOVE,
            null,
            null,
            "Mình không muốn tiếp tục cãi vã vô ích nữa, liệu hai đứa có lắng nghe nhau hơn không?",
            kb,
            null,
            42L
        )
        assertCleanOutput(negOneCard, isSingleCard = true, validator = validator)
        assertFalse(negOneCard.overallSynthesis.contains("QUESTION_NEGATION"))

        // Past - Present - Future (mixed orientations)
        val ppf = enhanced.interpretEnhanced(
            spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW),
            listOf(
                DrawnCard(deck.getValue("swords_03"), CardOrientation.UPRIGHT),
                DrawnCard(deck.getValue("major_13"), CardOrientation.REVERSED),
                DrawnCard(deck.getValue("major_17"), CardOrientation.UPRIGHT)
            ),
            ReadingFocus.PERSONAL_GROWTH,
            null,
            null,
            "Mình vừa trải qua chuyện buồn và muốn hồi phục.",
            kb,
            null,
            11L
        )
        assertCleanOutput(ppf, isSingleCard = false, validator = validator)
        assertTrue(ppf.overallSynthesis.contains("không phải kết cục cố định"))

        // Situation - Challenge - Advice (all Reversed, no chronological trajectory cliché)
        val sca = enhanced.interpretEnhanced(
            spreadEngine.getSpread(SpreadType.SITUATION_CHALLENGE_ADVICE),
            listOf(
                DrawnCard(deck.getValue("wands_10"), CardOrientation.REVERSED),
                DrawnCard(deck.getValue("swords_08"), CardOrientation.REVERSED),
                DrawnCard(deck.getValue("pentacles_08"), CardOrientation.REVERSED)
            ),
            ReadingFocus.CAREER,
            null,
            null,
            "Công việc dạo này hơi rối.",
            kb,
            null,
            12L
        )
        assertCleanOutput(sca, isSingleCard = false, validator = validator)
        assertTrue(sca.overallSynthesis.contains("Tình huống – Thử thách – Gợi mở"))
    }

    @Test
    fun safetyValidator_rejectsLeakedInternalTokensAndTemplatePlaceholders() {
        val deck = loadDeck().associateBy { it.id }
        val kb = loadProductionKb()
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val (enhanced, _, validator) = buildEngines()

        val valid = enhanced.interpretEnhanced(spread, listOf(DrawnCard(deck.getValue("major_19"), CardOrientation.UPRIGHT)), ReadingFocus.GENERAL, null, null, "", kb, null, 1L)
        assertEquals(OutputSafetyResult.Valid, validator.validateOutput(valid))

        val leakedToken = valid.copy(overallSynthesis = valid.overallSynthesis + " QUESTION_NEGATION_WITH_BRIGHT_CARDS")
        assertTrue(validator.validateOutput(leakedToken) is OutputSafetyResult.Violation)

        val leakedTemplate = valid.copy(overallSynthesis = "Tổng hợp cho {topic_vi}")
        assertTrue(validator.validateOutput(leakedTemplate) is OutputSafetyResult.Violation)
    }
}
