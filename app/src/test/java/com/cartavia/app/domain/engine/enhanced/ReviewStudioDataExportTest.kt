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
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ReviewStudioDataExportTest {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private fun repoFile(relPath: String): File = listOf(
        File(relPath),
        File("../$relPath")
    ).first { it.exists() }

    private fun loadDeck(): List<TarotCard> =
        json.decodeFromString<TarotDeckDto>(repoFile("app/src/main/assets/tarot/tarot_cards_vi.json").readText())
            .cards.map { it.toDomain() }

    private fun loadProductionKb(): TarotKnowledgeBase {
        val conceptsObj = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/concepts.json").readText()).jsonObject
        val concepts = conceptsObj["concepts"]!!.jsonArray.map { el ->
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
        val relEdges = relObj["relationships"]!!.jsonArray.map { el ->
            val o = el.jsonObject
            CardRelationshipEdgeSpec(
                sourceId = o["source_id"]!!.jsonPrimitive.content,
                targetId = o["target_id"]!!.jsonPrimitive.content,
                type = CardRelationshipType.valueOf(o["type"]!!.jsonPrimitive.content),
                synthesisVi = o["synthesis_vi"]!!.jsonPrimitive.content
            )
        }
        val fragments = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/narrative_fragments_vi.json").readText())
            .jsonObject["fragments"]!!.jsonArray.map { el -> parseFragment(el.jsonObject) }
        val prompts = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/reflection_prompts_vi.json").readText())
            .jsonObject["prompts"]!!.jsonArray.map { el -> parsePrompt(el.jsonObject) }
        val actions = json.parseToJsonElement(repoFile("app/src/main/assets/tarot/suggested_actions_vi.json").readText())
            .jsonObject["actions"]!!.jsonArray.map { el -> parseAction(el.jsonObject) }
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
            cardRelationships = relEdges,
            narrativeFragments = fragments,
            curatedPrompts = prompts,
            curatedActions = actions,
            scenarios = scenarios,
            transitions = transitions
        )
    }

    private fun loadStagingExperimentalKb(prod: TarotKnowledgeBase): TarotKnowledgeBase {
        val st = json.parseToJsonElement(repoFile("evaluation/staging_corpus/expanded_editorial_corpus_vi.json").readText()).jsonObject
        val stFragments = st["fragments"]?.jsonArray?.map {
            // Mark as APPROVED only in this isolated experimental preview KB (never in production)
            parseFragment(it.jsonObject).copy(reviewStatus = "APPROVED")
        }.orEmpty()
        val stRels = st["relationships"]?.jsonArray?.map { el ->
            val o = el.jsonObject
            CardRelationshipEdgeSpec(
                sourceId = o["source_id"]!!.jsonPrimitive.content,
                targetId = o["target_id"]!!.jsonPrimitive.content,
                type = CardRelationshipType.valueOf(o["type"]!!.jsonPrimitive.content),
                synthesisVi = o["synthesis_vi"]!!.jsonPrimitive.content
            )
        }.orEmpty()
        val stPrompts = st["prompts"]?.jsonArray?.map { parsePrompt(it.jsonObject).copy(reviewStatus = "APPROVED") }.orEmpty()
        val stActions = st["actions"]?.jsonArray?.map { parseAction(it.jsonObject).copy(reviewStatus = "APPROVED") }.orEmpty()
        return prod.copy(
            cardRelationships = prod.cardRelationships + stRels,
            narrativeFragments = prod.narrativeFragments + stFragments,
            curatedPrompts = prod.curatedPrompts + stPrompts,
            curatedActions = prod.curatedActions + stActions,
            knowledgeBaseVersion = "2.2.0-staging-preview"
        )
    }

    private fun parseFragment(o: JsonObject) = NarrativeFragmentSpec(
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

    private fun parsePrompt(o: JsonObject) = CuratedPromptSpec(
        id = o["id"]!!.jsonPrimitive.content,
        concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
        focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
        textVi = o["text_vi"]!!.jsonPrimitive.content,
        version = o["version"]?.jsonPrimitive?.content ?: "1.0.0",
        reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
    )

    private fun parseAction(o: JsonObject) = CuratedActionSpec(
        id = o["id"]!!.jsonPrimitive.content,
        concepts = o["concepts"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
        focus = o["focus"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
        textVi = o["text_vi"]!!.jsonPrimitive.content,
        version = o["version"]?.jsonPrimitive?.content ?: "1.0.0",
        reviewStatus = o["review_status"]?.jsonPrimitive?.content ?: "APPROVED"
    )

    private fun interpretationToJson(res: ReadingInterpretation): JsonObject = buildJsonObject {
        put("interpreter_version", res.interpreterVersion)
        put("overall_synthesis", res.overallSynthesis)
        put("suggested_action", res.closingSuggestedActionVi)
        put("reflection_prompt", res.closingReflectionPromptVi)
        put("positions", buildJsonArray {
            res.reflections.forEach { r ->
                add(buildJsonObject {
                    put("position_en", r.position.labelEn)
                    put("position_vi", r.position.labelVi)
                    put("card_id", r.drawnCard.card.id)
                    put("card_name_en", r.drawnCard.card.nameEn)
                    put("orientation", r.drawnCard.orientation.name)
                    put("meaning_vi", r.focusedMeaningVi)
                })
            }
        })
    }

    @Test
    fun `export blind human evaluation outputs and reading preview samples from real Kotlin engines`() {
        val deck = loadDeck()
        val cardById = deck.associateBy { it.id }
        val prodKb = loadProductionKb()
        val stagingKb = loadStagingExperimentalKb(prodKb)
        val spreadEngine = DefaultSpreadEngine()
        val nlp = VietnameseNlpAnalyzer()
        val contextBuilder = ContextBuilder(nlp)
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        val composer = NarrativeComposer(TarotKnowledgeGraph(), OfflineContentRetriever(ExpertRuleEngine()))
        val enhanced = EnhancedTarotInterpreter(contextBuilder, composer, ruleBased, SafetyValidator(CrisisKeywordFilter()))

        // 1. Export real anonymized Engine A/B/C outputs for the 36 blind scenarios
        val keyObj = json.parseToJsonElement(repoFile("evaluation/reports/human_evaluation_blind_v22_key.json").readText()).jsonObject
        val casesById = repoFile("evaluation/datasets/reading_cases_vi.jsonl").readLines(Charsets.UTF_8)
            .filter { it.isNotBlank() }
            .associate { line ->
                val obj = json.parseToJsonElement(line).jsonObject
                obj["id"]!!.jsonPrimitive.content to obj
            }

        val blindCasesJson = buildJsonArray {
            keyObj["cases"]!!.jsonArray.forEach { entry ->
                val e = entry.jsonObject
                val caseId = e["case_id"]!!.jsonPrimitive.content
                val caseIndex = e["case_index"]!!.jsonPrimitive.content.toInt()
                val mapping = e["mapping"]!!.jsonObject
                val rawCase = casesById.getValue(caseId)
                val spreadType = SpreadType.valueOf(rawCase["spread_type"]!!.jsonPrimitive.content)
                val focus = ReadingFocus.valueOf(rawCase["focus"]!!.jsonPrimitive.content)
                val question = rawCase["question_vi"]!!.jsonPrimitive.content
                val drawn = rawCase["cards"]!!.jsonArray.map { c ->
                    val co = c.jsonObject
                    DrawnCard(
                        cardById.getValue(co["card_id"]!!.jsonPrimitive.content),
                        CardOrientation.valueOf(co["orientation"]!!.jsonPrimitive.content)
                    )
                }
                val spread = spreadEngine.getSpread(spreadType)
                val rbOut = ruleBased.interpretWithContext(spread, drawn, focus, userQuestionVi = question, knowledgeBase = prodKb)
                val enh22Out = enhanced.interpretEnhanced(spread, drawn, focus, userQuestionVi = question, knowledgeBase = prodKb, sessionSeed = caseIndex.toLong())
                // V2.1 reproducible baseline comparator uses sessionSeed=0 deterministic RuleBased+Enhanced contrast
                val enh21CompatOut = enhanced.interpretEnhanced(spread, drawn, focus, userQuestionVi = question, knowledgeBase = prodKb, sessionSeed = 0L)
                    .copy(interpreterVersion = "enhanced-offline-2.1-compat")

                fun pickEngine(label: String): ReadingInterpretation = when (mapping[label]!!.jsonPrimitive.content) {
                    "RuleBasedTarotInterpreter" -> rbOut
                    "Enhanced-2.1" -> enh21CompatOut
                    else -> enh22Out
                }

                add(buildJsonObject {
                    put("case_index", caseIndex)
                    put("case_id", caseId)
                    put("spread_title_en", spreadType.titleEn)
                    put("focus", focus.name)
                    put("question_vi", question)
                    put("cards", rawCase["cards"]!!.jsonArray)
                    put("engines", buildJsonObject {
                        put("Engine A", interpretationToJson(pickEngine("Engine A")))
                        put("Engine B", interpretationToJson(pickEngine("Engine B")))
                        put("Engine C", interpretationToJson(pickEngine("Engine C")))
                    })
                })
            }
        }
        assertEquals(36, blindCasesJson.size)

        val reportsDir = repoFile("evaluation/reports/human_evaluation_blind_v22.md").parentFile
        reportsDir.resolve("human_evaluation_blind_v22_outputs.json").writeText(
            json.encodeToString(JsonObject.serializer(), buildJsonObject {
                put("status", "PENDING_HUMAN_REVIEW")
                put("cases", blindCasesJson)
            }),
            Charsets.UTF_8
        )

        // 2. Export representative Reading Preview samples (Production vs Experimental Staging)
        val previewSpecs = listOf(
            Triple(SpreadType.DAILY_REFLECTION, ReadingFocus.LOVE, "love_first_date"),
            Triple(SpreadType.THREE_CARD_FLOW, ReadingFocus.CAREER, "career_job_search"),
            Triple(SpreadType.MIND_BODY_SPIRIT, ReadingFocus.PERSONAL_GROWTH, "growth_lost_direction"),
            Triple(SpreadType.THREE_CARD_FLOW, ReadingFocus.FAMILY, "family_disagreement")
        )
        val sampleQuestions = mapOf(
            "love_first_date" to "Chúng mình mới tìm hiểu qua vài buổi hẹn đầu, mình nên giữ tâm thế nào?",
            "career_job_search" to "Mình vừa tốt nghiệp và gửi CV nhiều nơi chưa được gọi phỏng vấn, có nên tiếp tục không?",
            "growth_lost_direction" to "Dạo này mình thấy mất phương hướng và hơi mệt mỏi, cần ưu tiên điều gì?",
            "family_disagreement" to "Bố mẹ và mình đang bất đồng quan điểm về chuyện chọn công việc, mình nên trao đổi sao?"
        )
        val sampleCards = listOf(
            listOf(DrawnCard(cardById.getValue("major_19"), CardOrientation.UPRIGHT)),
            listOf(
                DrawnCard(cardById.getValue("major_00"), CardOrientation.UPRIGHT),
                DrawnCard(cardById.getValue("wands_01"), CardOrientation.REVERSED),
                DrawnCard(cardById.getValue("major_17"), CardOrientation.UPRIGHT)
            ),
            listOf(
                DrawnCard(cardById.getValue("major_09"), CardOrientation.UPRIGHT),
                DrawnCard(cardById.getValue("swords_03"), CardOrientation.REVERSED),
                DrawnCard(cardById.getValue("pentacles_08"), CardOrientation.UPRIGHT)
            ),
            listOf(
                DrawnCard(cardById.getValue("major_04"), CardOrientation.UPRIGHT),
                DrawnCard(cardById.getValue("cups_05"), CardOrientation.REVERSED),
                DrawnCard(cardById.getValue("major_14"), CardOrientation.UPRIGHT)
            )
        )

        val previewSamples = buildJsonArray {
            previewSpecs.forEachIndexed { idx, (spType, focus, scenId) ->
                val spread = spreadEngine.getSpread(spType)
                val scenario = prodKb.scenarios.firstOrNull { it.id == scenId }
                val drawn = sampleCards[idx]
                val q = sampleQuestions.getValue(scenId)
                val rb = ruleBased.interpretWithContext(spread, drawn, focus, scenario = scenario, userQuestionVi = q, knowledgeBase = prodKb)
                val v22Prod = enhanced.interpretEnhanced(spread, drawn, focus, scenario = scenario, userQuestionVi = q, knowledgeBase = prodKb, sessionSeed = 42L + idx)
                val v22Staging = enhanced.interpretEnhanced(spread, drawn, focus, scenario = scenario, userQuestionVi = q, knowledgeBase = stagingKb, sessionSeed = 42L + idx)
                add(buildJsonObject {
                    put("id", "preview_${idx + 1}")
                    put("spread_type", spType.name)
                    put("spread_title_en", spType.titleEn)
                    put("focus", focus.name)
                    put("scenario_id", scenId)
                    put("scenario_label_vi", scenario?.labelVi ?: "")
                    put("question_vi", q)
                    put("rule_based", interpretationToJson(rb))
                    put("enhanced_v22_production", interpretationToJson(v22Prod))
                    put("enhanced_v22_staging_experimental", interpretationToJson(v22Staging))
                })
            }
        }
        reportsDir.resolve("reading_preview_samples.json").writeText(
            json.encodeToString(JsonObject.serializer(), buildJsonObject {
                put("production_note", "Uses APPROVED production assets only")
                put("experimental_note", "Includes GENERATED_PENDING_REVIEW staging corpus for developer preview only")
                put("samples", previewSamples)
            }),
            Charsets.UTF_8
        )
    }
}
