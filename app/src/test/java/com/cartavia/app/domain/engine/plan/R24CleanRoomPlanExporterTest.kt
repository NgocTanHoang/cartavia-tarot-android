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
import com.cartavia.app.domain.model.CuratedActionSpec
import com.cartavia.app.domain.model.CuratedPromptSpec
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.NarrativeFragmentSpec
import com.cartavia.app.domain.model.ScenarioCategory
import com.cartavia.app.domain.model.ScenarioDefinition
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.TransitionsKnowledgeSpec
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Exports:
 * 1. 280 clean-room SemanticContentPlan input fixtures (250 target + 30 buffer) covering
 *    all 78 cards & both orientations with fresh synthetic questions disjoint from v1.0.0–v1.2.0.
 * 2. Compact prompts + NarrativeComposer V2.3 baseline outputs for the independent R2.3
 *    evaluation challenge (150 cases) and counterfactual suite (50 pairs = 100 prompts).
 */
class R24CleanRoomPlanExporterTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val compactJson = Json { encodeDefaults = true }

    private fun repoFile(relPath: String): File =
        listOf(File(relPath), File("../$relPath")).first { it.exists() }

    private fun loadDeck(): List<TarotCard> =
        json.decodeFromString<TarotDeckDto>(repoFile("app/src/main/assets/tarot/tarot_cards_vi.json").readText())
            .cards.map { it.toDomain() }

    private fun loadKb(): TarotKnowledgeBase {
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
                    scenarios = o["scenarios"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    intents = o["intents"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    applicableCards = o["applicable_cards"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    textVi = o["text_vi"]!!.jsonPrimitive.content,
                    version = o["version"]?.jsonPrimitive?.content ?: "2.4.0",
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
                    scenarios = o["scenarios"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    intents = o["intents"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    applicableCards = o["applicable_cards"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                    textVi = o["text_vi"]!!.jsonPrimitive.content,
                    version = o["version"]?.jsonPrimitive?.content ?: "2.4.0",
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
            transitions = transitions,
            curatedPrompts = prompts,
            curatedActions = actions,
            scenarios = scenarios
        )
    }

    @Test
    fun `export 280 clean room v2 input plans and evaluation prompts`() {
        val cards = loadDeck()
        val cardsByName = cards.associateBy { it.nameEn }
        val kb = loadKb()
        val spreadEngine = DefaultSpreadEngine()
        val nlp = VietnameseNlpAnalyzer()
        val kg = TarotKnowledgeGraph()
        val contextBuilder = ContextBuilder(nlp)
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val planBuilder = SemanticContentPlanBuilder(kg)
        val serializer = CompactPlanSerializer()

        // Fresh clean-room question bank (distinct from v1.0.0–v1.2.0)
        val cleanQuestions = listOf(
            Triple(ReadingFocus.GENERAL, null, "Tuần này mình muốn sắp xếp lại sinh hoạt để đỡ mệt mỏi."),
            Triple(ReadingFocus.GENERAL, null, "Điều nhỏ nào mình nên lưu ý trong các cuộc trò chuyện sắp tới?"),
            Triple(ReadingFocus.LOVE, "love_first_date", "Mình chuẩn bị trò chuyện sâu hơn với một người mới quen."),
            Triple(ReadingFocus.LOVE, "love_long_distance", "Hai đứa bận lịch khác nhau nên ít thời gian hỏi thăm kỹ."),
            Triple(ReadingFocus.LOVE, "love_conflict", "Sau một cuộc tranh luận nhỏ, mình muốn mở lời nhẹ nhàng hơn."),
            Triple(ReadingFocus.LOVE, "love_breakup", "Mình đang tập quen lại với nhịp sống một mình."),
            Triple(ReadingFocus.LOVE, "love_reconciliation", "Mình phân vân giữa việc giữ khoảng cách hay thử kết nối lại."),
            Triple(ReadingFocus.CAREER, "career_job_search", "Mình đã gửi vài hồ sơ mới nhưng vẫn đang chờ phản hồi."),
            Triple(ReadingFocus.CAREER, "career_interview", "Mình muốn giữ bình tĩnh trước buổi trao đổi chuyên môn sắp tới."),
            Triple(ReadingFocus.CAREER, "career_promotion", "Mình được đề xuất đảm nhận thêm phần việc mới trong nhóm."),
            Triple(ReadingFocus.CAREER, "career_colleague_conflict", "Cách phối hợp trong dự án chung đang hơi lệch nhịp."),
            Triple(ReadingFocus.CAREER, "career_pivot", "Mình cân nhắc học thêm kỹ năng trước khi rẽ sang hướng khác."),
            Triple(ReadingFocus.FAMILY, "family_disagreement", "Gia đình có góc nhìn khác mình về kế hoạch vài tháng tới."),
            Triple(ReadingFocus.FAMILY, "family_reconciliation", "Mình muốn hạ bớt sự căng thẳng khi về thăm nhà dịp cuối tuần."),
            Triple(ReadingFocus.FAMILY, "family_care_distance", "Mình muốn cân đối tốt hơn giữa công việc và việc phụ giúp gia đình."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_sadness", "Dạo này mình hay thấy chùng lòng dù không có sự việc quá lớn."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_lost_direction", "Mình đang muốn tìm lại ưu tiên rõ ràng cho ba tháng tới."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_overcoming", "Sau đợt việc dồn dập, mình cần học cách nghỉ ngơi đúng nghĩa."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_new_beginning", "Mình định bắt đầu một dự án cá nhân nhỏ vào buổi tối.")
        )

        val difficultQuestions = listOf(
            "Mình không biết nên tiếp tục kiên trì hay dừng lại nghỉ một thời gian?",
            "Nếu thay đổi kế hoạch lúc này thì liệu có bỏ lỡ cơ hội trước đó không?",
            "Mình sợ bản thân đang vội vàng vì áp lực xung quanh.",
            "Làm sao để vừa thành thật với cảm xúc vừa giữ sự điềm tĩnh?",
            "Có nên nói thẳng điều mình còn vướng mắc ngay lúc này không?"
        )

        val emotions = EmotionalProbeOption.entries.toList()

        // 280 total = 250 target + 30 buffer (scaled proportionally)
        val bucketSpecs = listOf(
            Triple("ONE_CARD", SpreadType.DAILY_REFLECTION, 68),
            Triple("DAILY_DRAW", SpreadType.DAILY_REFLECTION, 34),
            Triple("PAST_PRESENT_FUTURE", SpreadType.THREE_CARD_FLOW, 56),
            Triple("SITUATION_CHALLENGE_ADVICE", SpreadType.SITUATION_CHALLENGE_ADVICE, 56),
            Triple("MIND_BODY_SPIRIT", SpreadType.MIND_BODY_SPIRIT, 33),
            Triple("DIFFICULT", SpreadType.SITUATION_CHALLENGE_ADVICE, 33)
        )

        val outDir = File(repoFile("research/cartavia-slm/README.md").parentFile, "datasets/clean_room/v2.0.0")
        outDir.mkdirs()
        val outPlans = File(outDir, "input_plans_280.jsonl")

        val lines = mutableListOf<String>()
        val coveredCards = mutableSetOf<String>()
        var idx = 0

        for ((bucket, baseSpread, count) in bucketSpecs) {
            for (k in 0 until count) {
                val spreadType = if (bucket == "DIFFICULT") {
                    listOf(SpreadType.DAILY_REFLECTION, SpreadType.THREE_CARD_FLOW, SpreadType.SITUATION_CHALLENGE_ADVICE, SpreadType.MIND_BODY_SPIRIT)[k % 4]
                } else baseSpread
                val spreadDef = spreadEngine.getSpread(spreadType)
                val (rawFocus, scenId, rawQ) = cleanQuestions[(idx + k * 3) % cleanQuestions.size]
                val focus = if (bucket == "DAILY_DRAW") ReadingFocus.GENERAL else rawFocus
                val question = when (bucket) {
                    "DAILY_DRAW" -> ""
                    "DIFFICULT" -> difficultQuestions[k % difficultQuestions.size]
                    else -> rawQ
                }
                val scenario = if (bucket == "DAILY_DRAW") null else scenId?.let { id -> kb.scenarios.firstOrNull { it.id == id } }
                val emotion = emotions[idx % emotions.size]

                val drawn = (0 until spreadDef.type.cardCount).map { slotIdx ->
                    val card = cards[(idx * 7 + slotIdx * 23) % cards.size]
                    coveredCards += card.id
                    val ori = when {
                        spreadDef.type.cardCount == 1 -> if (k % 2 == 1) CardOrientation.REVERSED else CardOrientation.UPRIGHT
                        (idx + slotIdx) % 3 == 0 -> CardOrientation.REVERSED
                        else -> CardOrientation.UPRIGHT
                    }
                    DrawnCard(card, ori)
                }

                val packet = contextBuilder.build(
                    spread = spreadDef,
                    drawnCards = drawn,
                    userQuestionVi = question,
                    focus = focus,
                    scenario = scenario,
                    emotionalProbe = emotion,
                    knowledgeBase = kb,
                    sessionSeed = (90_000 + idx).toLong()
                )
                val interp = composer.compose(packet)
                val plan = planBuilder.build(packet, interp)
                val compactPrompt = serializer.toCompactPrompt(plan)

                val row = buildJsonObject {
                    put("plan_id", "CR_V2_%03d".format(idx + 1))
                    put("bucket", bucket)
                    put("spread_code", plan.spreadCode)
                    put("focus", plan.focus)
                    put("scenario_group", "${plan.focus}:${plan.scenarioId ?: "none"}:$bucket")
                    put("user_question_vi", question)
                    put("compact_prompt", compactPrompt)
                    put("baseline_v23_synthesis", plan.internalMetadata?.fallbackSynthesisVi.orEmpty())
                    put("cards", buildJsonArray {
                        plan.cards.forEach { c ->
                            add(buildJsonObject {
                                put("card_id", c.cardId)
                                put("card_name_en", c.cardNameEn)
                                put("orientation", c.orientation)
                                put("position_role", c.positionRole)
                                put("core_meaning_vi", c.coreMeaningVi)
                                put("contextual_meaning_vi", c.contextualMeaningVi)
                            })
                        }
                    })
                    put("forbidden_interpretations", buildJsonArray {
                        plan.forbiddenInterpretations.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) }
                    })
                }
                lines += compactJson.encodeToString(row)
                idx++
            }
        }
        outPlans.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8)
        assertEquals(280, lines.size)
        assertTrue("Expected broad card coverage, got ${coveredCards.size}/78", coveredCards.size >= 70)

        // Export evaluation challenge (150) + counterfactual pairs (50 x 2 = 100) with identical compact prompts + V2.3 baseline
        val chalFile = repoFile("research/cartavia-slm/datasets/evaluation/r2_3_generalization_challenge.jsonl")
        val cfFile = repoFile("research/cartavia-slm/datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl")
        val evalOut = File(repoFile("research/cartavia-slm/README.md").parentFile, "datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")
        val evalLines = mutableListOf<String>()

        fun spreadTypeFromCode(code: String): SpreadType = when (code) {
            "ONE", "DAILY" -> SpreadType.DAILY_REFLECTION
            "PPF", "DIFFICULT" -> SpreadType.THREE_CARD_FLOW
            "SCA" -> SpreadType.SITUATION_CHALLENGE_ADVICE
            "MBS" -> SpreadType.MIND_BODY_SPIRIT
            else -> SpreadType.DAILY_REFLECTION
        }

        fun focusFromString(f: String): ReadingFocus = runCatching { ReadingFocus.valueOf(f) }.getOrDefault(ReadingFocus.GENERAL)

        fun buildEvalRow(evalId: String, suite: String, spreadCode: String, focusStr: String, emotionStr: String, cardsArr: kotlinx.serialization.json.JsonArray): String {
            val sp = spreadEngine.getSpread(spreadTypeFromCode(spreadCode))
            val drawn = cardsArr.map { el ->
                val o = el.jsonObject
                val name = o["card_name_en"]!!.jsonPrimitive.content
                val ori = if (o["orientation"]!!.jsonPrimitive.content == "R") CardOrientation.REVERSED else CardOrientation.UPRIGHT
                DrawnCard(cardsByName.getValue(name), ori)
            }.take(sp.type.cardCount)
            val focus = focusFromString(focusStr)
            val pkt = contextBuilder.build(
                spread = sp,
                drawnCards = drawn,
                userQuestionVi = "",
                focus = focus,
                scenario = null,
                emotionalProbe = EmotionalProbeOption.OBSERVING,
                knowledgeBase = kb,
                sessionSeed = evalId.hashCode().toLong()
            )
            val interp = composer.compose(pkt)
            val plan = planBuilder.build(pkt, interp)
            return compactJson.encodeToString(buildJsonObject {
                put("eval_id", evalId)
                put("suite", suite)
                put("spread_code", spreadCode)
                put("focus", focusStr)
                put("emotion", emotionStr)
                put("compact_prompt", serializer.toCompactPrompt(plan))
                put("baseline_v23_synthesis", plan.internalMetadata?.fallbackSynthesisVi.orEmpty())
                put("baseline_v23_full_note", interp.reflections.joinToString(" ") { it.focusedMeaningVi })
                put("cards", cardsArr)
            })
        }

        chalFile.readLines().filter { it.isNotBlank() }.forEach { line ->
            val o = json.parseToJsonElement(line).jsonObject
            evalLines += buildEvalRow(
                evalId = o["challenge_id"]!!.jsonPrimitive.content,
                suite = "generalization_150",
                spreadCode = o["spread_code"]!!.jsonPrimitive.content,
                focusStr = o["focus"]!!.jsonPrimitive.content,
                emotionStr = o["emotion"]!!.jsonPrimitive.content,
                cardsArr = o["cards"]!!.jsonArray
            )
        }
        cfFile.readLines().filter { it.isNotBlank() }.forEach { line ->
            val o = json.parseToJsonElement(line).jsonObject
            val pairId = o["pair_id"]!!.jsonPrimitive.content
            for (side in listOf("a", "b")) {
                val sObj = o[side]!!.jsonObject
                evalLines += buildEvalRow(
                    evalId = "${pairId}_$side",
                    suite = "counterfactual_50",
                    spreadCode = sObj["spread_code"]!!.jsonPrimitive.content,
                    focusStr = sObj["focus"]!!.jsonPrimitive.content,
                    emotionStr = sObj["emotion"]!!.jsonPrimitive.content,
                    cardsArr = sObj["cards"]!!.jsonArray
                )
            }
        }
        evalOut.writeText(evalLines.joinToString("\n") + "\n", Charsets.UTF_8)
        assertEquals(250, evalLines.size)
    }
}
