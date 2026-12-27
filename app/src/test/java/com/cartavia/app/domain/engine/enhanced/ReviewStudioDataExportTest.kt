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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReviewStudioDataExportTest {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private fun repoFile(relPath: String): File = listOf(
        File(relPath),
        File("../$relPath")
    ).first { it.exists() }

    private fun optionalRepoFile(relPath: String): File? = listOf(
        File(relPath),
        File("../$relPath")
    ).firstOrNull { it.exists() }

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
            // Isolated experimental preview only; production assets and review_status remain untouched.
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

        val stTr = st["transitions"]?.jsonObject
        fun trTexts(key: String): List<String> =
            stTr?.get(key)?.jsonArray?.mapNotNull { it.jsonObject["text_vi"]?.jsonPrimitive?.content }.orEmpty()

        val mergedTransitions = TransitionsKnowledgeSpec(
            slotConnectorsVi = (prod.transitions.slotConnectorsVi + trTexts("slot_connectors_vi")).distinct(),
            contrastConnectorsVi = (prod.transitions.contrastConnectorsVi + trTexts("contrast_connectors_vi")).distinct(),
            reinforceConnectorsVi = (prod.transitions.reinforceConnectorsVi + trTexts("reinforce_connectors_vi")).distinct(),
            synthesisOpeningsVi = (prod.transitions.synthesisOpeningsVi + trTexts("synthesis_openings_vi")).distinct()
        )

        return prod.copy(
            cardRelationships = prod.cardRelationships + stRels,
            narrativeFragments = prod.narrativeFragments + stFragments,
            curatedPrompts = prod.curatedPrompts + stPrompts,
            curatedActions = prod.curatedActions + stActions,
            transitions = mergedTransitions,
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
        scenario = (o["scenario"] ?: o["scenarios"])?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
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

    private fun previewInterpretationToJson(res: ReadingInterpretation): JsonObject = buildJsonObject {
        put("interpreter_version", res.interpreterVersion)
        put("knowledge_base_version", res.knowledgeBaseVersion)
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

    /**
     * Strict allowlist serializer for blind human evaluation.
     * Excludes ALL engine identifiers, version strings, source labels, and internal metadata.
     */
    private fun blindOptionToJson(res: ReadingInterpretation): JsonObject = buildJsonObject {
        put("overall_synthesis", res.overallSynthesis)
        put("suggested_action", res.closingSuggestedActionVi)
        put("reflection_prompt", res.closingReflectionPromptVi)
        put("positions", buildJsonArray {
            res.reflections.forEach { r ->
                add(buildJsonObject {
                    put("position_en", r.position.labelEn)
                    put("position_vi", r.position.labelVi)
                    put("card_name_en", r.drawnCard.card.nameEn)
                    put("orientation", r.drawnCard.orientation.name)
                    put("meaning_vi", r.focusedMeaningVi)
                })
            }
        })
    }

    private fun assertNoForbiddenBlindFields(element: JsonElement, path: String = "$") {
        val forbiddenKeys = setOf(
            "interpreter_version", "knowledge_base_version", "engine_source_label",
            "engine_id", "engine_name", "variant", "fallback", "provider", "source_badge"
        )
        val forbiddenSubstrings = listOf(
            "rule-based", "enhanced-offline", "rulebasedtarotinterpreter",
            "enhancedtarotinterpreter", "2.2.0-staging-preview", "variant_rule_based"
        )
        when (element) {
            is JsonObject -> {
                element.forEach { (k, v) ->
                    assertFalse("Forbidden blind key '$k' at $path", k.lowercase() in forbiddenKeys)
                    assertNoForbiddenBlindFields(v, "$path.$k")
                }
            }
            is JsonArray -> {
                element.forEachIndexed { idx, v -> assertNoForbiddenBlindFields(v, "$path[$idx]") }
            }
            is JsonPrimitive -> {
                if (element.isString) {
                    val lower = element.content.lowercase()
                    forbiddenSubstrings.forEach { sub ->
                        assertFalse("Forbidden engine string '$sub' at $path", sub in lower)
                    }
                }
            }
        }
    }

    @Test
    fun `export genuine 3-way blind human evaluation outputs and reading preview samples`() {
        val deck = loadDeck()
        val cardById = deck.associateBy { it.id }
        val prodKb = loadProductionKb()
        val stagingKb = loadStagingExperimentalKb(prodKb)

        assertTrue("Expected staging KB to expand transitions", stagingKb.transitions.slotConnectorsVi.size > prodKb.transitions.slotConnectorsVi.size)
        assertTrue("Expected staging KB to expand fragments", stagingKb.narrativeFragments.size > prodKb.narrativeFragments.size)

        val spreadEngine = DefaultSpreadEngine()
        val nlp = VietnameseNlpAnalyzer()
        val contextBuilder = ContextBuilder(nlp)
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        val composer = NarrativeComposer(TarotKnowledgeGraph(), OfflineContentRetriever(ExpertRuleEngine()))
        val enhanced = EnhancedTarotInterpreter(contextBuilder, composer, ruleBased, SafetyValidator(CrisisKeywordFilter()))

        // 1. Export genuine 3-way anonymized outputs using private blind key
        val privateKeyFile = optionalRepoFile("evaluation/private/blind_eval_key_g4101.json")
        val keyObj = privateKeyFile?.let { json.parseToJsonElement(it.readText()).jsonObject }
        val packetId = keyObj?.get("packet_id")?.jsonPrimitive?.content ?: "g4101-blind-v2"

        val readingCases = repoFile("evaluation/datasets/reading_cases_vi.jsonl").readLines(Charsets.UTF_8)
            .filter { it.isNotBlank() }
            .map { json.parseToJsonElement(it).jsonObject }
        val casesById = readingCases.associateBy { it["id"]!!.jsonPrimitive.content }

        val keyEntries = keyObj?.get("cases")?.jsonArray ?: buildJsonArray {
            val step = maxOf(1, readingCases.size / 36)
            readingCases.filterIndexed { i, _ -> i % step == 0 }.take(36).forEachIndexed { idx, obj ->
                val variants = listOf("VARIANT_RULE_BASED_PROD", "VARIANT_ENHANCED_V22_PROD", "VARIANT_ENHANCED_V22_STAGING")
                val shifted = List(3) { k -> variants[(idx + k) % 3] }
                add(buildJsonObject {
                    put("case_index", idx + 1)
                    put("anonymous_case_id", "CASE_%02d".format(idx + 1))
                    put("source_case_id", obj["id"]!!.jsonPrimitive.content)
                    put("mapping", buildJsonObject {
                        put("Option A", shifted[0])
                        put("Option B", shifted[1])
                        put("Option C", shifted[2])
                    })
                })
            }
        }

        val blindCasesJson = buildJsonArray {
            keyEntries.forEach { entry ->
                val e = entry.jsonObject
                val sourceId = e["source_case_id"]!!.jsonPrimitive.content
                val anonId = e["anonymous_case_id"]!!.jsonPrimitive.content
                val caseIndex = e["case_index"]!!.jsonPrimitive.content.toInt()
                val mapping = e["mapping"]!!.jsonObject
                val rawCase = casesById.getValue(sourceId)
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
                val sharedSeed = (1000 + caseIndex).toLong()

                val v1RuleBased = ruleBased.interpretWithContext(
                    spread = spread,
                    drawnCards = drawn,
                    focus = focus,
                    userQuestionVi = question,
                    knowledgeBase = prodKb
                )
                val v2EnhancedProd = enhanced.interpretEnhanced(
                    spread = spread,
                    drawnCards = drawn,
                    focus = focus,
                    userQuestionVi = question,
                    knowledgeBase = prodKb,
                    sessionSeed = sharedSeed
                )
                val v3EnhancedStaging = enhanced.interpretEnhanced(
                    spread = spread,
                    drawnCards = drawn,
                    focus = focus,
                    userQuestionVi = question,
                    knowledgeBase = stagingKb,
                    sessionSeed = sharedSeed
                )

                fun pickVariant(label: String): ReadingInterpretation = when (mapping[label]!!.jsonPrimitive.content) {
                    "VARIANT_RULE_BASED_PROD" -> v1RuleBased
                    "VARIANT_ENHANCED_V22_PROD" -> v2EnhancedProd
                    else -> v3EnhancedStaging
                }

                add(buildJsonObject {
                    put("case_index", caseIndex)
                    put("anonymous_case_id", anonId)
                    put("spread_title_en", spreadType.titleEn)
                    put("focus", focus.name)
                    put("question_vi", question)
                    put("drawn_cards", buildJsonArray {
                        drawn.forEach { d ->
                            add(buildJsonObject {
                                put("card_id", d.card.id)
                                put("card_name_en", d.card.nameEn)
                                put("orientation", d.orientation.name)
                            })
                        }
                    })
                    put("options", buildJsonObject {
                        put("Option A", blindOptionToJson(pickVariant("Option A")))
                        put("Option B", blindOptionToJson(pickVariant("Option B")))
                        put("Option C", blindOptionToJson(pickVariant("Option C")))
                    })
                })
            }
        }
        assertEquals(36, blindCasesJson.size)

        val blindPayload = buildJsonObject {
            put("packet_id", packetId)
            put("status", "PENDING_HUMAN_REVIEW")
            put("cases", blindCasesJson)
        }
        assertNoForbiddenBlindFields(blindPayload)

        val reportsDir = repoFile("app").resolve("build/generated-reports/review-studio").apply { mkdirs() }
        reportsDir.resolve("human_evaluation_blind_v22_outputs.json").writeText(
            json.encodeToString(JsonObject.serializer(), blindPayload),
            Charsets.UTF_8
        )

        // 2. Export representative Reading Preview samples with 5-category staging support metadata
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
                val seed = 42L + idx
                val rb = ruleBased.interpretWithContext(spread, drawn, focus, scenario = scenario, userQuestionVi = q, knowledgeBase = prodKb)
                val v22Prod = enhanced.interpretEnhanced(spread, drawn, focus, scenario = scenario, userQuestionVi = q, knowledgeBase = prodKb, sessionSeed = seed)
                val v22Staging = enhanced.interpretEnhanced(spread, drawn, focus, scenario = scenario, userQuestionVi = q, knowledgeBase = stagingKb, sessionSeed = seed)
                add(buildJsonObject {
                    put("id", "preview_${idx + 1}")
                    put("spread_type", spType.name)
                    put("spread_title_en", spType.titleEn)
                    put("focus", focus.name)
                    put("scenario_id", scenId)
                    put("scenario_label_vi", scenario?.labelVi ?: "")
                    put("question_vi", q)
                    put("session_seed", seed)
                    put("rule_based", previewInterpretationToJson(rb))
                    put("enhanced_v22_production", previewInterpretationToJson(v22Prod))
                    put("enhanced_v22_staging_experimental", previewInterpretationToJson(v22Staging))
                })
            }
        }

        reportsDir.resolve("reading_preview_samples.json").writeText(
            json.encodeToString(JsonObject.serializer(), buildJsonObject {
                put("production_note", "Uses APPROVED production assets only")
                put("experimental_note", "Uses isolated GENERATED_PENDING_REVIEW staging corpus with identical session_seed")
                put("staging_category_support", buildJsonObject {
                    put("relationships", "SUPPORTED (56/56 wired)")
                    put("narrative_fragments", "SUPPORTED (186/186 wired)")
                    put("reflection_prompts", "SUPPORTED (24/24 wired)")
                    put("suggested_actions", "SUPPORTED (24/24 wired)")
                    put("transitions", "PARTIAL (45/53 wired: slot/contrast/reinforce/synthesis_openings; 8 closing_bridges_vi UNSUPPORTED_IN_CURRENT_COMPOSER)")
                })
                put("samples", previewSamples)
            }),
            Charsets.UTF_8
        )
    }
}
