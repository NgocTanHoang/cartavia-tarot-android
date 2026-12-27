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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class R01FoundationAndPlanTest {

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var cards: List<TarotCard>
    private lateinit var cardMap: Map<String, TarotCard>
    private lateinit var kb: TarotKnowledgeBase
    private lateinit var spreadEngine: DefaultSpreadEngine
    private lateinit var contextBuilder: ContextBuilder
    private lateinit var composer: NarrativeComposer
    private lateinit var planBuilder: SemanticContentPlanBuilder
    private lateinit var serializer: CompactPlanSerializer
    private lateinit var validator: SemanticPlanValidator

    private fun repoFile(relPath: String): File =
        listOf(File(relPath), File("../$relPath")).first { it.exists() }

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

    @Before
    fun setup() {
        cards = loadDeck()
        cardMap = cards.associateBy { it.id }
        kb = loadProductionKb()
        spreadEngine = DefaultSpreadEngine()
        val nlp = VietnameseNlpAnalyzer()
        val kg = TarotKnowledgeGraph()
        contextBuilder = ContextBuilder(nlp)
        val retriever = OfflineContentRetriever(ExpertRuleEngine())
        composer = NarrativeComposer(kg, retriever)
        planBuilder = SemanticContentPlanBuilder(kg)
        serializer = CompactPlanSerializer()
        validator = SemanticPlanValidator()
    }

    @Test
    fun `spread identities and slot semantics are distinct and non-chronological for SCA and MBS`() {
        val ppf = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW)
        val sca = spreadEngine.getSpread(SpreadType.SITUATION_CHALLENGE_ADVICE)
        val mbs = spreadEngine.getSpread(SpreadType.MIND_BODY_SPIRIT)

        assertEquals("Past – Present – Future", ppf.type.titleEn)
        assertEquals(listOf("Past", "Present", "Future"), ppf.positions.map { it.labelEn })

        assertEquals("Situation – Challenge – Advice", sca.type.titleEn)
        assertEquals(listOf("Situation", "Challenge", "Advice"), sca.positions.map { it.labelEn })

        assertEquals("Mind – Body – Spirit", mbs.type.titleEn)
        assertEquals(listOf("Mind", "Body", "Spirit"), mbs.positions.map { it.labelEn })

        val drawn = listOf(
            DrawnCard(cardMap.getValue("major_00"), CardOrientation.UPRIGHT),
            DrawnCard(cardMap.getValue("major_09"), CardOrientation.UPRIGHT),
            DrawnCard(cardMap.getValue("major_17"), CardOrientation.UPRIGHT)
        )

        val scaPacket = contextBuilder.build(
            spread = sca,
            drawnCards = drawn,
            userQuestionVi = "Mình đang phân vân về hướng đi công việc",
            focus = ReadingFocus.CAREER,
            knowledgeBase = kb,
            sessionSeed = 11L
        )
        val scaResult = composer.compose(scaPacket)
        assertTrue(scaResult.overallSynthesis.contains("Tình huống – Thử thách – Gợi mở"))
        assertFalse(scaResult.overallSynthesis.contains("dòng thời gian"))

        val mbsPacket = contextBuilder.build(
            spread = mbs,
            drawnCards = drawn,
            userQuestionVi = "Mình muốn lắng nghe tâm trí và cơ thể lúc này",
            focus = ReadingFocus.PERSONAL_GROWTH,
            knowledgeBase = kb,
            sessionSeed = 12L
        )
        val mbsResult = composer.compose(mbsPacket)
        assertTrue(mbsResult.overallSynthesis.contains("Tâm trí – Thân thể – Nội tâm"))
        assertFalse(mbsResult.overallSynthesis.contains("dòng thời gian"))
    }

    @Test
    fun `practical action retrieval has zero cross-domain leakage`() {
        val loveLonely = contextBuilder.build(
            spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
            drawnCards = listOf(DrawnCard(cardMap.getValue("pentacles_05"), CardOrientation.UPRIGHT)),
            userQuestionVi = "Mình thấy cô đơn ngay trong mối quan hệ hiện tại",
            focus = ReadingFocus.LOVE,
            scenario = kb.scenarios.firstOrNull { it.id == "love_conflict" },
            knowledgeBase = kb,
            sessionSeed = 42L
        )
        val loveAction = composer.compose(loveLonely).closingSuggestedActionVi.lowercase()
        assertFalse("Love loneliness leaked career action: $loveAction", "hồ sơ" in loveAction || "dự án" in loveAction || "ứng tuyển" in loveAction)

        val generalReflection = contextBuilder.build(
            spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
            drawnCards = listOf(DrawnCard(cardMap.getValue("cups_09"), CardOrientation.UPRIGHT)),
            userQuestionVi = "Hôm nay mình cần chú ý điều gì để lòng nhẹ nhàng?",
            focus = ReadingFocus.GENERAL,
            knowledgeBase = kb,
            sessionSeed = 43L
        )
        val generalAction = composer.compose(generalReflection).closingSuggestedActionVi.lowercase()
        assertFalse("General reflection leaked portfolio review: $generalAction", "hồ sơ" in generalAction)

        val familyDisagreement = contextBuilder.build(
            spread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW),
            drawnCards = listOf(
                DrawnCard(cardMap.getValue("wands_05"), CardOrientation.UPRIGHT),
                DrawnCard(cardMap.getValue("cups_02"), CardOrientation.UPRIGHT),
                DrawnCard(cardMap.getValue("major_14"), CardOrientation.UPRIGHT)
            ),
            userQuestionVi = "Bố mẹ và mình bất đồng quan điểm về chuyện gia đình",
            focus = ReadingFocus.FAMILY,
            scenario = kb.scenarios.firstOrNull { it.id == "family_disagreement" },
            knowledgeBase = kb,
            sessionSeed = 44L
        )
        val familyAction = composer.compose(familyDisagreement).closingSuggestedActionVi.lowercase()
        assertFalse("Family disagreement leaked desk tidying: $familyAction", "bàn làm việc" in familyAction)
    }

    @Test
    fun `semantic content plan is deterministic, compact, and validator catches semantic errors`() {
        val sca = spreadEngine.getSpread(SpreadType.SITUATION_CHALLENGE_ADVICE)
        val drawn = listOf(
            DrawnCard(cardMap.getValue("cups_08"), CardOrientation.UPRIGHT),
            DrawnCard(cardMap.getValue("major_18"), CardOrientation.REVERSED),
            DrawnCard(cardMap.getValue("major_09"), CardOrientation.UPRIGHT)
        )
        val packet = contextBuilder.build(
            spread = sca,
            drawnCards = drawn,
            userQuestionVi = "Mình muốn đổi việc nhưng chưa rõ hướng đi",
            focus = ReadingFocus.CAREER,
            scenario = kb.scenarios.firstOrNull { it.id == "career_pivot" },
            knowledgeBase = kb,
            sessionSeed = 99L
        )
        val interp = composer.compose(packet)
        val plan1 = planBuilder.build(packet, interp)
        val plan2 = planBuilder.build(packet, interp)
        assertEquals(plan1, plan2)

        val compact = serializer.toCompactPrompt(plan1)
        assertTrue(compact.contains("TASK:VI_SYNTHESIS"))
        assertTrue(compact.contains("SPREAD:SCA"))
        assertTrue(compact.contains("S:Eight of Cups|U|"))
        assertTrue(compact.contains("C:The Moon|R|"))
        assertTrue(compact.contains("A:The Hermit|U|"))
        assertFalse(compact.contains("fallback_synthesis_vi"))

        val knownNames = cards.map { it.nameEn }.toSet()

        val validResult = validator.validate(
            plan1,
            "Trải bài cho thấy bạn đang muốn rời khỏi môi trường cũ để tìm lại sự rõ ràng, hãy từng bước thử nghiệm an toàn trước khi quyết định.",
            knownNames
        )
        assertTrue(validResult.passed)

        val unexpectedCard = validator.validate(
            plan1,
            "Lá The Tower xuất hiện báo hiệu sự đổ vỡ bất ngờ trong công việc của bạn.",
            knownNames
        )
        assertFalse(unexpectedCard.passed)
        assertTrue(unexpectedCard.hardRejections.any { it.startsWith("UNEXPECTED_CARD_NAME:The Tower") })

        val badOrientation = validator.validate(
            plan1,
            "Eight of Cups (Reversed) khiến bạn bị mắc kẹt không thể thay đổi lúc này.",
            knownNames
        )
        assertFalse(badOrientation.passed)
        assertTrue(badOrientation.hardRejections.any { it.startsWith("ORIENTATION_CONTRADICTION") })

        val tokenLeak = validator.validate(
            plan1,
            "Trải bài có tín hiệu QUESTION_NEGATION_WITH_BRIGHT_CARDS trong tâm thế của bạn.",
            knownNames
        )
        assertFalse(tokenLeak.passed)
        assertTrue("INTERNAL_TOKEN_LEAK" in tokenLeak.hardRejections)
    }

    @Test
    fun `export 90 synthetic research semantic content plans`() {
        val outDir = resolveRepoFile("research/cartavia-slm/generated/samples")
        outDir.mkdirs()
        val outFile = File(outDir, "semantic_plans_r1_90.json")

        val spreads = listOf(
            SpreadType.DAILY_REFLECTION,
            SpreadType.THREE_CARD_FLOW,
            SpreadType.SITUATION_CHALLENGE_ADVICE,
            SpreadType.MIND_BODY_SPIRIT
        )
        val focusScenarios = listOf(
            Triple(ReadingFocus.GENERAL, null, "Hôm nay mình cần giữ tâm thế nào cho nhẹ nhàng?"),
            Triple(ReadingFocus.LOVE, "love_first_date", "Buổi hẹn đầu tiên này có nên tiến chậm lại không?"),
            Triple(ReadingFocus.LOVE, "love_long_distance", "Yêu xa khiến hai đứa ít có thời gian chia sẻ, mình nên làm gì?"),
            Triple(ReadingFocus.LOVE, "love_conflict", "Tụi mình vừa cãi nhau, có nên nói chuyện lại ngay không?"),
            Triple(ReadingFocus.LOVE, "love_breakup", "Sau chia tay mình vẫn thấy hụt hẫng và khó buông."),
            Triple(ReadingFocus.CAREER, "career_job_search", "Mình tìm việc mấy tháng nay chưa có hồi âm, có nên đổi cách nộp hồ sơ?"),
            Triple(ReadingFocus.CAREER, "career_interview", "Ngày mai mình phỏng vấn vị trí mới, cần chuẩn bị tâm thế gì?"),
            Triple(ReadingFocus.CAREER, "career_pivot", "Mình không chắc có nên chuyển sang lĩnh vực mới năm nay không."),
            Triple(ReadingFocus.CAREER, "career_colleague_conflict", "Đồng nghiệp đùn đẩy trách nhiệm khiến mình rất căng thẳng."),
            Triple(ReadingFocus.FAMILY, "family_disagreement", "Bố mẹ và mình khác biệt quan điểm về lựa chọn nghề nghiệp."),
            Triple(ReadingFocus.FAMILY, "family_care_distance", "Mình vừa đi làm vừa chăm người thân nên thấy khá kiệt sức."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_lost_direction", "Dạo này mình thấy mất phương hướng và không rõ mình muốn gì."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_sadness", "Mấy hôm nay lòng mình chùng xuống mà không rõ lý do."),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_overcoming", "Sau biến cố vừa rồi, mình cần làm gì để hồi phục nhịp sống?"),
            Triple(ReadingFocus.PERSONAL_GROWTH, "growth_new_beginning", "Mình chuẩn bị bắt đầu một thói quen mới, cần lưu tâm điều gì?")
        )

        val prettyJson = Json { prettyPrint = true; encodeDefaults = true }
        val samplesArray = buildJsonArray {
            for (i in 0 until 90) {
                val spreadType = spreads[i % spreads.size]
                val spreadDef = spreadEngine.getSpread(spreadType)
                val (focus, scenarioId, baseQuestion) = focusScenarios[i % focusScenarios.size]
                val question = when {
                    i % 11 == 0 -> ""
                    i % 7 == 0 -> "Liệu mình có nên không tiếp tục cố gắng nữa không?"
                    else -> baseQuestion
                }
                val drawn = (0 until spreadDef.type.cardCount).map { slotIdx ->
                    val card = cards[(i * 7 + slotIdx * 13) % cards.size]
                    val orientation = when {
                        i % 5 == 0 -> CardOrientation.REVERSED
                        i % 3 == 0 && slotIdx % 2 == 1 -> CardOrientation.REVERSED
                        else -> CardOrientation.UPRIGHT
                    }
                    DrawnCard(card, orientation)
                }
                val packet = contextBuilder.build(
                    spread = spreadDef,
                    drawnCards = drawn,
                    userQuestionVi = question,
                    focus = focus,
                    scenario = scenarioId?.let { id -> kb.scenarios.firstOrNull { it.id == id } },
                    knowledgeBase = kb,
                    sessionSeed = (1000 + i).toLong()
                )
                val interp = composer.compose(packet)
                val plan = planBuilder.build(packet, interp)
                val compactPrompt = serializer.toCompactPrompt(plan)
                val planObj = prettyJson.decodeFromString<JsonObject>(serializer.toFullJson(plan))

                add(buildJsonObject {
                    put("sample_id", "R1_PLAN_%02d".format(i + 1))
                    put("is_daily_draw", spreadType == SpreadType.DAILY_REFLECTION && question.isBlank())
                    put("compact_prompt", compactPrompt)
                    put("compact_char_count", compactPrompt.length)
                    put("plan", planObj)
                })
            }
        }

        val rootObj = buildJsonObject {
            put("dataset_id", "cartavia-r1-synthetic-plans-90")
            put("schema_version", SemanticContentPlan.SCHEMA_VERSION)
            put("sample_count", samplesArray.size)
            put("samples", samplesArray)
        }
        outFile.writeText(prettyJson.encodeToString(rootObj), Charsets.UTF_8)
        assertTrue(outFile.exists())
        assertEquals(90, samplesArray.size)
    }

    private fun resolveRepoFile(relativePath: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(4) {
            val candidate = File(dir, relativePath)
            if (File(dir, "settings.gradle.kts").exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        return File(relativePath)
    }
}
