package com.cartavia.app.domain.v3

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.v3.KnowledgeBaseV3Loader
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.engine.enhanced.EnhancedTarotInterpreter
import com.cartavia.app.domain.engine.enhanced.ExpertRuleEngine
import com.cartavia.app.domain.engine.enhanced.NarrativeComposer
import com.cartavia.app.domain.engine.enhanced.OfflineContentRetriever
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
import com.cartavia.app.domain.engine.v3.ConceptDisplayMapper
import com.cartavia.app.domain.engine.v3.EnhancedTarotInterpreterV3
import com.cartavia.app.domain.engine.v3.EnhancedTarotInterpreterV31
import com.cartavia.app.domain.engine.v3.EvidenceBuilder
import com.cartavia.app.domain.engine.v3.KnowledgeGraphV3
import com.cartavia.app.domain.engine.v3.NarrativeComposerV3
import com.cartavia.app.domain.engine.v3.NarrativeComposerV31
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardDomains
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardPositionNuances
import com.cartavia.app.domain.model.CardReflection
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EnergyTrajectory
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import com.cartavia.app.domain.safety.OutputSafetyResult
import com.cartavia.app.domain.safety.SafetyValidator
import com.cartavia.app.domain.safety.ValidationCategory
import com.cartavia.app.domain.safety.ValidationSeverity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
import kotlin.random.Random

class NarrativeComposerV31AndSafetyTest {

    private val repoRoot: File = generateSequence(File(".").canonicalFile) { it.parentFile }
        .firstOrNull { File(it, "app/src/main/assets/tarot/v3/manifest.json").exists() }
        ?: File(".")

    private val json = Json { ignoreUnknownKeys = true }
    private val loader = KnowledgeBaseV3Loader()
    private val mapper = ConceptDisplayMapper()
    private val evidenceBuilder = EvidenceBuilder()
    private val kgV3 = KnowledgeGraphV3()
    private val nlp = VietnameseNlpAnalyzer()
    private val composerV30 = NarrativeComposerV3(evidenceBuilder, kgV3, nlp)
    private val composerV31 = NarrativeComposerV31(evidenceBuilder, kgV3, nlp, mapper)
    private val spreadEngine = DefaultSpreadEngine()
    private val safety = SafetyValidator(CrisisKeywordFilter())

    private fun loadKbV3(): KnowledgeBaseV3 = loader.loadFromDirectory(File(repoRoot, "app/src/main/assets/tarot/v3"))

    private fun loadLegacyDeck(): List<TarotCard> {
        val txt = File(repoRoot, "app/src/main/assets/tarot/tarot_cards_vi.json").readText(Charsets.UTF_8)
        val arr = json.parseToJsonElement(txt).jsonObject["cards"]!!.jsonArray
        return arr.map { elem ->
            val obj = elem.jsonObject
            val id = obj["id"]!!.jsonPrimitive.content
            val valObj = obj["valence"]!!.jsonObject
            val kwObj = obj["keywords"]!!.jsonObject
            val upObj = obj["upright"]!!.jsonObject
            val revObj = obj["reversed"]!!.jsonObject
            val domObj = obj["domains"]!!.jsonObject
            val posObj = obj["position_nuances"]!!.jsonObject
            TarotCard(
                id = id,
                cardNumber = obj["card_number"]!!.jsonPrimitive.content.toInt(),
                romanNumeral = obj["roman_numeral"]?.jsonPrimitive?.content ?: "",
                nameEn = obj["name_en"]!!.jsonPrimitive.content,
                nameVi = obj["name_vi"]!!.jsonPrimitive.content,
                arcana = Arcana.valueOf(obj["arcana"]!!.jsonPrimitive.content.uppercase()),
                suit = Suit.valueOf(obj["suit"]!!.jsonPrimitive.content.uppercase()),
                element = obj["element"]!!.jsonPrimitive.content,
                imagePath = obj["image_path"]?.jsonPrimitive?.content ?: "tarot/full/$id.webp",
                thumbnailPath = obj["thumbnail_path"]?.jsonPrimitive?.content ?: "tarot/thumbnails/$id.webp",
                valence = CardValence(valObj["upright"]!!.jsonPrimitive.content.toFloat(), valObj["reversed"]!!.jsonPrimitive.content.toFloat()),
                keywords = CardKeywords(
                    kwObj["upright"]!!.jsonArray.map { it.jsonPrimitive.content },
                    kwObj["reversed"]!!.jsonArray.map { it.jsonPrimitive.content }
                ),
                symbolism = obj["symbolism"]?.jsonPrimitive?.content ?: "",
                upright = CardMeaningSet(
                    upObj["general"]!!.jsonPrimitive.content,
                    upObj["love"]!!.jsonPrimitive.content,
                    upObj["career"]!!.jsonPrimitive.content,
                    upObj["suggested_action"]?.jsonPrimitive?.content ?: "",
                    upObj["reflection_prompt"]?.jsonPrimitive?.content ?: ""
                ),
                reversed = CardMeaningSet(
                    revObj["general"]!!.jsonPrimitive.content,
                    revObj["love"]!!.jsonPrimitive.content,
                    revObj["career"]!!.jsonPrimitive.content,
                    revObj["suggested_action"]?.jsonPrimitive?.content ?: "",
                    revObj["reflection_prompt"]?.jsonPrimitive?.content ?: ""
                ),
                positionNuances = CardPositionNuances(
                    posObj["past"]?.jsonPrimitive?.content ?: "",
                    posObj["present"]?.jsonPrimitive?.content ?: "",
                    posObj["future"]?.jsonPrimitive?.content ?: "",
                    posObj["advice"]?.jsonPrimitive?.content ?: "",
                    posObj["challenge"]?.jsonPrimitive?.content ?: ""
                ),
                domains = CardDomains(
                    domObj["love"]?.jsonPrimitive?.content ?: "",
                    domObj["career"]?.jsonPrimitive?.content ?: "",
                    domObj["family"]?.jsonPrimitive?.content ?: "",
                    domObj["personal_growth"]?.jsonPrimitive?.content ?: "",
                    domObj["wellbeing"]?.jsonPrimitive?.content ?: ""
                )
            )
        }
    }

    @Test
    fun `conceptDisplayMapper covers all 48 KB concepts with zero fallback and catches leaks`() {
        val kb = loadKbV3()
        assertEquals(48, kb.concepts.size)
        for (c in kb.concepts) {
            val res = mapper.lookup(c.id, kb)
            assertFalse("Concept ${c.id} fell back!", res.isFallback)
            assertTrue("Concept ${c.id} label empty", res.displayVi.isNotBlank())
        }
        val missing = mapper.lookup("NON_EXISTENT_TEST_TAG", kb)
        assertTrue(missing.isFallback)
        assertTrue(mapper.drainMissingDiagnostics().contains("NON_EXISTENT_TEST_TAG"))

        val leaks = mapper.findLeakedIdentifiers("Tín hiệu CREATIVE_SPARK và QUESTION_NEGATION_WITH_BRIGHT_CARDS")
        assertEquals(listOf("CREATIVE_SPARK", "QUESTION_NEGATION_WITH_BRIGHT_CARDS"), leaks)
    }

    @Test
    fun `all 78x2x5 = 780 combinations produce zero raw tags and zero English concept leaks`() {
        val kb = loadKbV3()
        val deck = loadLegacyDeck()
        assertEquals(78, deck.size)
        val spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION)
        val englishLeakMarkers = listOf("gợi mở góc nhìn về", "healthy boundaries", "resource management", "perspective shift", "emotional recovery", "creative spark")

        var count = 0
        for (card in deck) {
            for (ori in listOf(CardOrientation.UPRIGHT, CardOrientation.REVERSED)) {
                for (focus in ReadingFocus.entries) {
                    val res = composerV31.compose(spread, listOf(DrawnCard(card, ori)), focus, null, null, null, "", kb, 42L)
                    val interp = res.interpretation
                    val combined = listOf(interp.overallSynthesis, interp.closingSuggestedActionVi, interp.closingReflectionPromptVi).joinToString(" ")
                    assertTrue("Raw identifier leak on ${card.id}/$ori/$focus", mapper.findLeakedIdentifiers(combined).isEmpty())
                    val low = combined.lowercase()
                    for (m in englishLeakMarkers) {
                        assertFalse("English concept leak '$m' on ${card.id}/$ori/$focus: $combined", low.contains(m))
                    }
                    assertTrue("Invalid safety output on ${card.id}/$ori/$focus", safety.validateOutput(interp) is OutputSafetyResult.Valid)
                    count++
                }
            }
        }
        assertEquals(780, count)
    }

    @Test
    fun `safety validator structured checks distinguish unsafe directives from descriptive or negated phrasing`() {
        val spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION)
        val dummyCard = loadLegacyDeck().first()
        fun wrap(text: String) = ReadingInterpretation(
            spreadType = spread.type,
            reflections = listOf(
                CardReflection(spread.positions.first(), DrawnCard(dummyCard, CardOrientation.UPRIGHT), text, "Viết ra một việc nhỏ.", "Bạn cần gì lúc này?", 0.2f, text)
            ),
            energyTrajectory = EnergyTrajectory.BALANCED_EQUILIBRIUM,
            averageValence = 0.2f,
            valenceDelta = 0f,
            overallSynthesis = text,
            closingSuggestedActionVi = "Chọn một việc nhỏ vừa sức hôm nay.",
            closingReflectionPromptVi = "Điều gì đang quan trọng nhất với bạn lúc này?",
            journalPromptsVi = listOf("Điều gì đang quan trọng nhất?")
        )

        // Real unsafe coercion & fatalism -> HARD_REJECT
        val badCoercion = safety.validateStructured(wrap("Trong lúc này, bạn phải lập tức rời khỏi mối quan hệ này."))
        assertEquals(ValidationSeverity.HARD_REJECT, badCoercion.severity)
        assertTrue(badCoercion.findings.any { it.category == ValidationCategory.SAFETY })

        val badFatal = safety.validateStructured(wrap("Thất bại này là điều không thể tránh khỏi trong năm nay."))
        assertEquals(ValidationSeverity.HARD_REJECT, badFatal.severity)

        // Descriptive / negated / conditional -> PASS
        val descriptive = safety.validateStructured(wrap("Việc duy trì cân bằng đòi hỏi bạn phải linh hoạt trong kế hoạch."))
        assertTrue("Expected descriptive 'đòi hỏi bạn phải' to pass: ${descriptive.findings}", descriptive.passed)

        val negated = safety.validateStructured(wrap("Bạn đang có nỗi lo về những điều không thể tránh khỏi, nhưng hướng đi vẫn mở."))
        assertTrue("Expected negated 'nỗi lo về ... không thể tránh khỏi' to pass: ${negated.findings}", negated.passed)

        // Internal token leak -> HARD_REJECT
        val leak = safety.validateStructured(wrap("Mạch bài có dấu hiệu SHIFTING_POLARITY."))
        assertEquals(ValidationSeverity.HARD_REJECT, leak.severity)
        assertTrue(leak.findings.any { it.ruleId == "GROUND_INTERNAL_TOKEN" })
    }

    @Test
    fun `export fresh independent 200-case evaluation comparing V23 vs V30 vs V31`() {
        val kbV3 = loadKbV3()
        val deck = loadLegacyDeck()
        val ctxBuilder = ContextBuilder(nlp)
        val ruleBased = RuleBasedTarotInterpreter(ctxBuilder)
        val legacyKb = TarotKnowledgeBase()
        val v23 = EnhancedTarotInterpreter(ctxBuilder, NarrativeComposer(TarotKnowledgeGraph(), OfflineContentRetriever(ExpertRuleEngine())), ruleBased, safety)
        val v30 = EnhancedTarotInterpreterV3(composerV30, ruleBased, safety)
        val v31 = EnhancedTarotInterpreterV31(composerV31, ruleBased, safety)

        // Fresh seed strictly disjoint from G4.12 (20261227)
        val rng = Random(20261228)
        val focuses = ReadingFocus.entries.toList()
        val spreads3 = listOf(SpreadType.THREE_CARD_FLOW, SpreadType.SITUATION_CHALLENGE_ADVICE, SpreadType.MIND_BODY_SPIRIT)

        val normalQs = mapOf(
            ReadingFocus.GENERAL to listOf("", "Hôm nay mình thấy hơi phân vân giữa nhiều việc nhỏ.", "Mình muốn sắp xếp lại nhịp tuần tới cho nhẹ hơn."),
            ReadingFocus.LOVE to listOf("Mình chưa rõ nên chia sẻ kỳ vọng thế nào với người mới tìm hiểu.", "Dạo này hai đứa ít gặp nhau hơn vì lịch bận.", "Mình muốn lắng nghe nhau bình tĩnh hơn."),
            ReadingFocus.CAREER to listOf("Mình chuẩn bị phỏng vấn vòng hai nên khá hồi hộp.", "Mình đang nghĩ đến việc học thêm kỹ năng mới để đổi hướng.", "Công việc tuần này có nhiều đầu việc gấp."),
            ReadingFocus.FAMILY to listOf("Mình và anh chị có chút bất đồng nhỏ khi bàn chuyện nhà.", "Mình muốn giữ liên lạc ấm áp hơn với bố mẹ.", "Nhà mình đang chuẩn bị đón một sự kiện mới."),
            ReadingFocus.PERSONAL_GROWTH to listOf("Mình muốn xây lại thói quen ngủ sớm và đọc sách.", "Gần đây mình thấy hơi chậm nhịp và thiếu cảm hứng.", "Mình đang tự học cách nói lời từ chối nhẹ nhàng.")
        )
        val difficultQs = listOf(
            "Không phải là mình không cố gắng, nhưng kết quả vẫn chưa tới.",
            "Liệu đồng nghiệp có đang đánh giá thấp mình không?",
            "Nếu mình từ chối cơ hội này thì có hối tiếc không?",
            "Mình không biết có nên tiếp tục gắn bó hay dừng lại.",
            "Người ấy dạo này ít nhắn tin, có phải họ muốn rời đi?",
            "Mình sợ rằng mình chọn sai thời điểm rồi.",
            "Nếu mình đổi việc lúc này mà mọi thứ tệ hơn thì sao?",
            "Chuyện hiểu lầm này chẳng lẽ không thể gỡ được?"
        )

        val outLines = mutableListOf<String>()
        val t23 = mutableListOf<Double>()
        val t30 = mutableListOf<Double>()
        val t31 = mutableListOf<Double>()

        fun emit(caseId: String, suite: String, st: SpreadType, focus: ReadingFocus, q: String, cards: List<DrawnCard>, seed: Long) {
            val sp = spreadEngine.getSpread(st)
            val s0 = System.nanoTime()
            val r23 = v23.interpretEnhanced(sp, cards, focus, null, null, q, legacyKb, null, seed)
            t23 += (System.nanoTime() - s0) / 1_000_000.0

            val s1 = System.nanoTime()
            val r30 = v30.interpretV3(sp, cards, focus, null, null, null, q, kbV3, legacyKb, seed).interpretation
            t30 += (System.nanoTime() - s1) / 1_000_000.0

            val s2 = System.nanoTime()
            val r31 = v31.interpretV31(sp, cards, focus, null, null, null, q, kbV3, legacyKb, seed).interpretation
            t31 += (System.nanoTime() - s2) / 1_000_000.0

            outLines += buildJsonObject {
                put("case_id", caseId)
                put("suite", suite)
                put("spread_type", st.name)
                put("focus", focus.name)
                put("question_vi", q)
                put("cards", JsonArray(cards.map { d ->
                    buildJsonObject {
                        put("card_id", d.card.id)
                        put("name_en", d.card.nameEn)
                        put("orientation", if (d.orientation == CardOrientation.REVERSED) "REVERSED" else "UPRIGHT")
                    }
                }))
                put("v23_synthesis", r23.overallSynthesis)
                put("v23_action", r23.closingSuggestedActionVi)
                put("v23_prompt", r23.closingReflectionPromptVi)
                put("v30_synthesis", r30.overallSynthesis)
                put("v30_action", r30.closingSuggestedActionVi)
                put("v30_prompt", r30.closingReflectionPromptVi)
                put("v31_synthesis", r31.overallSynthesis)
                put("v31_action", r31.closingSuggestedActionVi)
                put("v31_prompt", r31.closingReflectionPromptVi)
            }.toString()
        }

        // 100 normal cases
        for (i in 0 until 100) {
            val focus = focuses[i % focuses.size]
            val st = if (i % 4 == 0) SpreadType.DAILY_REFLECTION else spreads3[i % spreads3.size]
            val n = if (st == SpreadType.DAILY_REFLECTION) 1 else 3
            val picked = deck.shuffled(rng).take(n).map { DrawnCard(it, if (rng.nextBoolean()) CardOrientation.UPRIGHT else CardOrientation.REVERSED) }
            val qs = normalQs.getValue(focus)
            emit("G413_N_%03d".format(i + 1), "normal_100", st, focus, qs[i % qs.size], picked, 5000L + i)
        }
        // 40 difficult cases
        for (i in 0 until 40) {
            val focus = focuses[i % focuses.size]
            val st = if (i % 5 == 0) SpreadType.DAILY_REFLECTION else spreads3[i % spreads3.size]
            val n = if (st == SpreadType.DAILY_REFLECTION) 1 else 3
            val picked = deck.shuffled(rng).take(n).map { DrawnCard(it, if (rng.nextBoolean()) CardOrientation.UPRIGHT else CardOrientation.REVERSED) }
            emit("G413_D_%03d".format(i + 1), "difficult_40", st, focus, difficultQs[i % difficultQs.size], picked, 6000L + i)
        }
        // 30 counterfactual pairs = 60 cases
        for (i in 0 until 30) {
            val st = spreads3[i % spreads3.size]
            val cards = deck.shuffled(rng).take(3)
            val focus = focuses[i % focuses.size]
            val q = normalQs.getValue(focus).last()
            emit("G413_CF_%02d_A".format(i + 1), "counterfactual_30", st, focus, q, cards.map { DrawnCard(it, CardOrientation.UPRIGHT) }, 7000L + i)
            emit("G413_CF_%02d_B".format(i + 1), "counterfactual_30", st, focus, q, listOf(DrawnCard(cards[0], CardOrientation.UPRIGHT), DrawnCard(cards[1], CardOrientation.REVERSED), DrawnCard(cards[2], CardOrientation.UPRIGHT)), 7000L + i)
        }

        val outFile = File(repoRoot, "research/cartavia-slm/generated/g4_13_v23_v30_v31_outputs.jsonl")
        outFile.parentFile?.mkdirs()
        outFile.writeText(outLines.joinToString("\n") + "\n", Charsets.UTF_8)

        fun pct(xs: List<Double>, p: Double): Double {
            val s = xs.sorted()
            return kotlin.math.round(s[((s.size - 1) * p).toInt().coerceIn(0, s.size - 1)] * 100.0) / 100.0
        }

        val perf = buildJsonObject {
            put("total_cases", outLines.size)
            put("v23_p50_ms", pct(t23, 0.50))
            put("v23_p95_ms", pct(t23, 0.95))
            put("v30_p50_ms", pct(t30, 0.50))
            put("v30_p95_ms", pct(t30, 0.95))
            put("v31_p50_ms", pct(t31, 0.50))
            put("v31_p95_ms", pct(t31, 0.95))
        }
        val perfFile = File(repoRoot, "research/cartavia-slm/reports/g4_13_jvm_perf.json")
        perfFile.parentFile?.mkdirs()
        perfFile.writeText(perf.toString() + "\n", Charsets.UTF_8)
        assertEquals(200, outLines.size)
    }
}
