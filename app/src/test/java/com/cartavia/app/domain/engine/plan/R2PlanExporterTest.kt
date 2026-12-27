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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class R2PlanExporterTest {

    private val json = Json { ignoreUnknownKeys = true }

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
    fun `export 1680 synthetic semantic content plans for R2`() {
        val cards = loadDeck()
        val kb = loadKb()
        val spreadEngine = DefaultSpreadEngine()
        val nlp = VietnameseNlpAnalyzer()
        val kg = TarotKnowledgeGraph()
        val contextBuilder = ContextBuilder(nlp)
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val planBuilder = SemanticContentPlanBuilder(kg)
        val serializer = CompactPlanSerializer()

        // Synthetic question bank grouped by focus & scenario (disjoint from G4.10.3 evaluation prompts)
        val questionBank = listOf(
            Triple(ReadingFocus.GENERAL, null, "Hôm nay mình cần giữ nhịp độ ra sao để đầu óc nhẹ nhàng hơn?"),
            Triple(ReadingFocus.GENERAL, null, "Trong tuần mới này mình nên tập trung vào điểm tựa nào?"),
            Triple(ReadingFocus.GENERAL, null, "Có thói quen nhỏ nào mình cần quan sát lại ngay hôm nay?"),
            Triple(ReadingFocus.LOVE, "love_first_date", "Mình sắp gặp một người mới quen, cần lưu ý điều gì để giữ sự tự nhiên?"),
            Triple(ReadingFocus.LOVE, "love_long_distance", "Hai đứa ở xa nhau dạo này ít nói chuyện sâu, mình nên điều chỉnh thế nào?"),
            Triple(ReadingFocus.LOVE, "love_conflict", "Tụi mình vừa bất đồng về kế hoạch cuối tuần, làm sao để hạ nhiệt?"),
            Triple(ReadingFocus.LOVE, "love_breakup", "Mình đang học cách bước qua mối quan hệ cũ, tâm thế lúc này là gì?"),
            Triple(ReadingFocus.LOVE, "love_reconciliation", "Người cũ nhắn tin hỏi thăm lại, mình nên phản hồi ra sao cho tỉnh táo?"),
            Triple(ReadingFocus.LOVE, "love_proposal", "Cả hai đang tính chuyện gắn bó lâu dài, điều gì cần trò chuyện thêm?"),
            Triple(ReadingFocus.CAREER, "career_job_search", "Mình chuẩn bị nộp hồ sơ cho vị trí mới, cần chú tâm vào điểm nào?"),
            Triple(ReadingFocus.CAREER, "career_interview", "Trước buổi trao đổi tuyển dụng sắp tới, mình nên giữ tâm thế gì?"),
            Triple(ReadingFocus.CAREER, "career_promotion", "Mình đang cân nhắc nhận thêm trách nhiệm quản lý nhóm, có phù hợp lúc này?"),
            Triple(ReadingFocus.CAREER, "career_colleague_conflict", "Đồng nghiệp hay đổi ý phút chót khiến mình mệt mỏi, nên ứng xử sao?"),
            Triple(ReadingFocus.CAREER, "career_pivot", "Mình muốn chuyển sang mảng mới nhưng vẫn lo thiếu kinh nghiệm."),
            Triple(ReadingFocus.FAMILY, "family_disagreement", "Bố mẹ mong mình chọn đường an toàn nhưng mình muốn thử hướng khác."),
            Triple(ReadingFocus.FAMILY, "family_reconciliation", "Mình muốn nối lại không khí ấm áp với người thân sau hiểu lầm cũ."),
            Triple(ReadingFocus.FAMILY, "family_celebration", "Gia đình sắp có dịp sum họp lớn, mình nên hiện diện với tâm thế nào?"),
            Triple(ReadingFocus.FAMILY, "family_care_distance", "Mình vừa lo công việc vừa chăm người nhà nên khá căng sức."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_sadness", "Hôm nay tâm trạng mình hơi chùng xuống, cần tự nâng đỡ điều gì?"),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_lost_direction", "Mình thấy mọi thứ hơi chững lại và chưa rõ bước tiếp theo."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_overcoming", "Sau giai đoạn áp lực vừa qua, mình nên hồi phục sức lực từ đâu?"),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_new_beginning", "Mình muốn xây một thói quen học tập mới bền vững hơn.")
        )

        val difficultQuestions = listOf(
            "Liệu mình có nên không tiếp tục chờ đợi nữa hay dừng lại hẳn?",
            "Mình không chắc bản thân có đang tự lừa dối mình không?",
            "Nếu không chọn phương án an toàn thì mọi thứ có sụp đổ không?",
            "Sao mình cố mãi mà chẳng thấy có gì tiến triển cả?",
            "Có nên không nói ra suy nghĩ thật để giữ hòa khí không?",
            ""
        )

        val emotions = EmotionalProbeOption.entries.toList()

        // Exact distribution for 1,680 plans:
        // One Card: 504 (30%), Daily Draw: 168 (10%), PPF: 336 (20%), SCA: 336 (20%), MBS: 168 (10%), Difficult/Ambiguous: 168 (10%)
        val bucketSpecs = listOf(
            Triple("ONE_CARD", SpreadType.DAILY_REFLECTION, 504),
            Triple("DAILY_DRAW", SpreadType.DAILY_REFLECTION, 168),
            Triple("PPF", SpreadType.THREE_CARD_FLOW, 336),
            Triple("SCA", SpreadType.SITUATION_CHALLENGE_ADVICE, 336),
            Triple("MBS", SpreadType.MIND_BODY_SPIRIT, 168),
            Triple("DIFFICULT", SpreadType.SITUATION_CHALLENGE_ADVICE, 168)
        )

        val outFile = File(repoFile("research/cartavia-slm/README.md").parentFile, "generated/plans/r2_plans_1680_v110.jsonl")
        outFile.parentFile.mkdirs()

        val compactJson = Json { encodeDefaults = true }
        val lines = mutableListOf<String>()
        var globalIdx = 0

        for ((bucketName, baseSpread, count) in bucketSpecs) {
            for (k in 0 until count) {
                val spreadType = if (bucketName == "DIFFICULT") {
                    listOf(SpreadType.DAILY_REFLECTION, SpreadType.THREE_CARD_FLOW, SpreadType.SITUATION_CHALLENGE_ADVICE, SpreadType.MIND_BODY_SPIRIT)[k % 4]
                } else baseSpread
                val spreadDef = spreadEngine.getSpread(spreadType)

                val (focus, scenarioId, baseQ) = questionBank[(globalIdx + k) % questionBank.size]
                val question = when (bucketName) {
                    "DAILY_DRAW" -> ""
                    "DIFFICULT" -> difficultQuestions[k % difficultQuestions.size]
                    else -> baseQ
                }
                val finalFocus = if (bucketName == "DAILY_DRAW") ReadingFocus.GENERAL else focus
                val finalScenario = if (bucketName == "DAILY_DRAW") null else scenarioId?.let { id -> kb.scenarios.firstOrNull { it.id == id } }
                val emotion = emotions[globalIdx % emotions.size]

                val drawn = (0 until spreadDef.type.cardCount).map { slotIdx ->
                    val cardIdx = (globalIdx + slotIdx * 19 + (k / 78) * 3) % cards.size
                    val card = cards[cardIdx]
                    val orientation = when {
                        spreadDef.type.cardCount == 1 -> if ((globalIdx / 78) % 2 == 1 || k % 2 == 1) CardOrientation.REVERSED else CardOrientation.UPRIGHT
                        k % 4 == 0 -> CardOrientation.REVERSED
                        k % 3 == 0 && slotIdx == 1 -> CardOrientation.REVERSED
                        k % 5 == 0 && slotIdx == 2 -> CardOrientation.REVERSED
                        else -> CardOrientation.UPRIGHT
                    }
                    DrawnCard(card, orientation)
                }

                val packet = contextBuilder.build(
                    spread = spreadDef,
                    drawnCards = drawn,
                    userQuestionVi = question,
                    focus = finalFocus,
                    scenario = finalScenario,
                    emotionalProbe = emotion,
                    knowledgeBase = kb,
                    sessionSeed = (50_000 + globalIdx).toLong()
                )
                val interp = composer.compose(packet)
                val plan = planBuilder.build(packet, interp)
                val compactPrompt = serializer.toCompactPrompt(plan)
                val planObj = compactJson.decodeFromString<JsonObject>(serializer.toFullJson(plan))

                val row = buildJsonObject {
                    put("sample_id", "R2_PLAN_%04d".format(globalIdx + 1))
                    put("bucket", bucketName)
                    put("scenario_group", "${finalFocus.name}:${finalScenario?.id ?: "none"}:$bucketName")
                    put("compact_prompt", compactPrompt)
                    put("plan", planObj)
                }
                lines += compactJson.encodeToString(row)
                globalIdx++
            }
        }

        outFile.writeText(lines.joinToString("\n"), Charsets.UTF_8)
        assertEquals(1680, lines.size)
        assertTrue(outFile.exists())
    }
}
