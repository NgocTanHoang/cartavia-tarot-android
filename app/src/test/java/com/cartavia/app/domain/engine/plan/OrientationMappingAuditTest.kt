package com.cartavia.app.domain.engine.plan

import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.enhanced.ExpertRuleEngine
import com.cartavia.app.domain.engine.enhanced.NarrativeComposer
import com.cartavia.app.domain.engine.enhanced.OfflineContentRetriever
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
import com.cartavia.app.domain.model.CardConceptMappingSpec
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardRelationshipEdgeSpec
import com.cartavia.app.domain.model.CardRelationshipType
import com.cartavia.app.domain.model.ConceptNodeSpec
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OrientationMappingAuditTest {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val uiMetaphors = setOf(
        "MIST_IVORY", "DEEP_BORDEAUX", "QUIET_OLIVE", "AMBER_GOLD",
        "HALF_OPEN_DOOR", "LANTERN_IN_MIST", "HIDDEN_STREAM", "WIND_TOWER"
    )

    private fun repoFile(relPath: String): File =
        listOf(File(relPath), File("../$relPath")).first { it.exists() }

    private fun loadDeck(): List<TarotCard> =
        json.decodeFromString<TarotDeckDto>(repoFile("app/src/main/assets/tarot/tarot_cards_vi.json").readText())
            .cards.map { it.toDomain() }

    private fun loadMinimalKb(): TarotKnowledgeBase {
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
        return TarotKnowledgeBase(concepts = concepts, cardConceptMappings = mappings, cardRelationships = edges)
    }

    @Test
    fun `audit all 78 cards x 2 orientations x 5 focuses and verify no leaks`() {
        val cards = loadDeck()
        assertEquals(78, cards.size)
        val kb = loadMinimalKb()
        val spreadEngine = DefaultSpreadEngine()
        val spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION)
        val kg = TarotKnowledgeGraph()
        val ctxBuilder = ContextBuilder(VietnameseNlpAnalyzer())
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val planBuilder = SemanticContentPlanBuilder(kg)

        var totalChecks = 0
        var orientationDiffCount = 0
        var identicalPairs = 0
        var emotionLeaks = 0
        var reversedConceptOk = 0

        val checksJson = buildJsonArray {
            for (card in cards) {
                for (focus in ReadingFocus.entries) {
                    val upDrawn = DrawnCard(card, CardOrientation.UPRIGHT)
                    val revDrawn = DrawnCard(card, CardOrientation.REVERSED)

                    val upPacket = ctxBuilder.build(
                        spread = spread,
                        drawnCards = listOf(upDrawn),
                        userQuestionVi = "",
                        focus = focus,
                        emotionalProbe = EmotionalProbeOption.AMBER_GOLD,
                        knowledgeBase = kb,
                        sessionSeed = 7L
                    )
                    val revPacket = ctxBuilder.build(
                        spread = spread,
                        drawnCards = listOf(revDrawn),
                        userQuestionVi = "",
                        focus = focus,
                        emotionalProbe = EmotionalProbeOption.WIND_TOWER,
                        knowledgeBase = kb,
                        sessionSeed = 7L
                    )
                    val upPlan = planBuilder.build(upPacket, composer.compose(upPacket))
                    val revPlan = planBuilder.build(revPacket, composer.compose(revPacket))

                    val upMeaning = upPlan.cards.first().coreMeaningVi
                    val revMeaning = revPlan.cards.first().coreMeaningVi
                    val distinct = upMeaning != revMeaning
                    if (distinct) orientationDiffCount++ else identicalPairs++
                    totalChecks += 2

                    if (upPlan.emotion in uiMetaphors) emotionLeaks++
                    if (revPlan.emotion in uiMetaphors) emotionLeaks++

                    val expectedRevConcepts = kb.cardConceptMappings.firstOrNull { it.cardId == card.id }?.reversedConcepts.orEmpty()
                    val actualRevConcepts = kg.resolveConceptsForCard(revDrawn, kb)
                    if (expectedRevConcepts.isEmpty() || actualRevConcepts.containsAll(expectedRevConcepts)) {
                        reversedConceptOk++
                    }

                    add(buildJsonObject {
                        put("card_id", card.id)
                        put("card_name_en", card.nameEn)
                        put("focus", focus.name)
                        put("upright_meaning", upMeaning)
                        put("reversed_meaning", revMeaning)
                        put("orientation_distinct", distinct)
                        put("upright_emotion", upPlan.emotion)
                        put("reversed_emotion", revPlan.emotion)
                    })
                }
            }
        }

        val outObj = buildJsonObject {
            put("schema_version", SemanticContentPlan.SCHEMA_VERSION)
            put("cards_audited", cards.size)
            put("total_combinations_audited", totalChecks)
            put("orientation_pairs_checked", cards.size * ReadingFocus.entries.size)
            put("orientation_pairs_distinct", orientationDiffCount)
            put("orientation_pairs_identical", identicalPairs)
            put("emotion_ui_metaphor_leaks", emotionLeaks)
            put("reversed_concept_mappings_verified", reversedConceptOk)
            put("checks", checksJson)
        }

        val outFile = File(repoFile("research/cartavia-slm/README.md").parentFile, "generated/R2_1_ORIENTATION_AUDIT.json")
        outFile.parentFile.mkdirs()
        outFile.writeText(json.encodeToString(outObj), Charsets.UTF_8)

        assertEquals("Expected zero UI metaphor leaks in EMOTION", 0, emotionLeaks)
        assertEquals("Expected all 78x5 pairs to have distinct U vs R meanings", 0, identicalPairs)
        assertTrue("All 390 reversed concept mappings must match", reversedConceptOk == cards.size * ReadingFocus.entries.size)
        // Spot-check pentacles_09 FAMILY specifically
        val p9 = cards.first { it.id == "pentacles_09" }
        val p9Up = planBuilder.build(
            ctxBuilder.build(spread, listOf(DrawnCard(p9, CardOrientation.UPRIGHT)), focus = ReadingFocus.FAMILY, knowledgeBase = kb),
            composer.compose(ctxBuilder.build(spread, listOf(DrawnCard(p9, CardOrientation.UPRIGHT)), focus = ReadingFocus.FAMILY, knowledgeBase = kb))
        )
        val p9Rev = planBuilder.build(
            ctxBuilder.build(spread, listOf(DrawnCard(p9, CardOrientation.REVERSED)), focus = ReadingFocus.FAMILY, knowledgeBase = kb),
            composer.compose(ctxBuilder.build(spread, listOf(DrawnCard(p9, CardOrientation.REVERSED)), focus = ReadingFocus.FAMILY, knowledgeBase = kb))
        )
        assertNotEquals(p9Up.cards.first().coreMeaningVi, p9Rev.cards.first().coreMeaningVi)
        assertFalse(p9Rev.cards.first().coreMeaningVi.contains("Độc lập vững vàng giúp bạn hỗ trợ gia đình"))
    }
}
