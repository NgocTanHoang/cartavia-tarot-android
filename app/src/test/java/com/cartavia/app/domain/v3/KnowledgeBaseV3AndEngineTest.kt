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
import com.cartavia.app.domain.engine.v3.EnhancedTarotInterpreterV3
import com.cartavia.app.domain.engine.v3.EvidenceBuilder
import com.cartavia.app.domain.engine.v3.KnowledgeGraphV3
import com.cartavia.app.domain.engine.v3.NarrativeComposerV3
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardDomains
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardPositionNuances
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.v3.EvidenceType
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.nlp.VietnameseNlpAnalyzer
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class KnowledgeBaseV3AndEngineTest {

    private val repoRoot: File = generateSequence(File(".").canonicalFile) { it.parentFile }
        .firstOrNull { File(it, "app/src/main/assets/tarot/v3/manifest.json").exists() }
        ?: File(".")

    private val v3Dir: File = File(repoRoot, "app/src/main/assets/tarot/v3")
    private val loader = KnowledgeBaseV3Loader()
    private val evidenceBuilder = EvidenceBuilder()
    private val kgV3 = KnowledgeGraphV3()
    private val composerV3 = NarrativeComposerV3(evidenceBuilder, kgV3, VietnameseNlpAnalyzer())
    private val spreadEngine = DefaultSpreadEngine()

    private fun loadKbV3(): KnowledgeBaseV3 = loader.loadFromDirectory(v3Dir)

    private fun loadMinimalLegacyDeckFromV2Json(): List<TarotCard> {
        val jsonText = File(repoRoot, "app/src/main/assets/tarot/tarot_cards_vi.json").readText(Charsets.UTF_8)
        val root = Json { ignoreUnknownKeys = true }.parseToJsonElement(jsonText).jsonObject
        val arr = root["cards"]!!.jsonArray
        return arr.map { elem ->
            val obj = elem.jsonObject
            val id = obj["id"]!!.jsonPrimitive.content
            val nameEn = obj["name_en"]!!.jsonPrimitive.content
            val nameVi = obj["name_vi"]!!.jsonPrimitive.content
            val arcana = Arcana.valueOf(obj["arcana"]!!.jsonPrimitive.content.uppercase())
            val suit = Suit.valueOf(obj["suit"]!!.jsonPrimitive.content.uppercase())
            val element = obj["element"]!!.jsonPrimitive.content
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
                nameEn = nameEn,
                nameVi = nameVi,
                arcana = arcana,
                suit = suit,
                element = element,
                imagePath = obj["image_path"]?.jsonPrimitive?.content ?: "tarot/full/$id.webp",
                thumbnailPath = obj["thumbnail_path"]?.jsonPrimitive?.content ?: "tarot/thumbnails/$id.webp",
                valence = CardValence(
                    upright = valObj["upright"]!!.jsonPrimitive.content.toFloat(),
                    reversed = valObj["reversed"]!!.jsonPrimitive.content.toFloat()
                ),
                keywords = CardKeywords(
                    upright = kwObj["upright"]!!.jsonArray.map { it.jsonPrimitive.content },
                    reversed = kwObj["reversed"]!!.jsonArray.map { it.jsonPrimitive.content }
                ),
                symbolism = obj["symbolism"]?.jsonPrimitive?.content ?: "",
                upright = CardMeaningSet(
                    general = upObj["general"]!!.jsonPrimitive.content,
                    love = upObj["love"]!!.jsonPrimitive.content,
                    career = upObj["career"]!!.jsonPrimitive.content,
                    suggestedAction = upObj["suggested_action"]?.jsonPrimitive?.content ?: "",
                    reflectionPrompt = upObj["reflection_prompt"]?.jsonPrimitive?.content ?: ""
                ),
                reversed = CardMeaningSet(
                    general = revObj["general"]!!.jsonPrimitive.content,
                    love = revObj["love"]!!.jsonPrimitive.content,
                    career = revObj["career"]!!.jsonPrimitive.content,
                    suggestedAction = revObj["suggested_action"]?.jsonPrimitive?.content ?: "",
                    reflectionPrompt = revObj["reflection_prompt"]?.jsonPrimitive?.content ?: ""
                ),
                positionNuances = CardPositionNuances(
                    past = posObj["past"]?.jsonPrimitive?.content ?: "",
                    present = posObj["present"]?.jsonPrimitive?.content ?: "",
                    future = posObj["future"]?.jsonPrimitive?.content ?: "",
                    advice = posObj["advice"]?.jsonPrimitive?.content ?: "",
                    challenge = posObj["challenge"]?.jsonPrimitive?.content ?: ""
                ),
                domains = CardDomains(
                    love = domObj["love"]?.jsonPrimitive?.content ?: "",
                    career = domObj["career"]?.jsonPrimitive?.content ?: "",
                    family = domObj["family"]?.jsonPrimitive?.content ?: "",
                    personalGrowth = domObj["personal_growth"]?.jsonPrimitive?.content ?: "",
                    wellbeing = domObj["wellbeing"]?.jsonPrimitive?.content ?: ""
                )
            )
        }
    }

    @Test
    fun kbV3_loadsFull78Cards_156Semantics_780Contextual() {
        val kb = loadKbV3()
        assertEquals(78, kb.cards.size)
        assertEquals(156, kb.semantics.size)
        assertEquals(780, kb.contextualMeanings.size)
        assertTrue(kb.symbolism.size >= 156)
        assertTrue(kb.relationships.size >= 70)

        val up = kb.contextualMeaningFor("major_16", "UPRIGHT", "CAREER")
        val rev = kb.contextualMeaningFor("major_16", "REVERSED", "CAREER")
        assertNotNull(up)
        assertNotNull(rev)
        assertNotEquals(up!!.meaning, rev!!.meaning)
    }

    @Test
    fun evidenceBuilder_separatesFactsFromQuestionsAndThirdPartyConcerns() {
        val qIt = "Mình vừa tốt nghiệp IT, đã gửi CV nhiều nơi nhưng chưa được gọi phỏng vấn. Có phải mình chọn sai ngành không?"
        val exIt = evidenceBuilder.extractUserContext(qIt)
        assertTrue("Should extract at least one explicit fact", exIt.userFacts.isNotEmpty())
        assertTrue("Question must live in userConcerns", exIt.userConcerns.any { it.contains("sai ngành") })
        assertFalse("Question must NEVER enter userFacts", exIt.userFacts.any { it.contains("sai ngành") || it.endsWith("?") })
        assertTrue("Should detect JOB_APPLICATION tag", "JOB_APPLICATION" in exIt.detectedEvidenceTags)

        val qCheat = "Liệu người ấy có đang phản bội mình không?"
        val exCheat = evidenceBuilder.extractUserContext(qCheat)
        assertTrue("Infidelity question must NOT be elevated to fact", exCheat.userFacts.isEmpty())
        assertTrue(exCheat.hasThirdPartyConcern)
        assertTrue(exCheat.hasQuestionForm)

        val qHyp = "Nếu mình không thể không từ chối lời mời đó thì sao?"
        val exHyp = evidenceBuilder.extractUserContext(qHyp)
        assertTrue(exHyp.hasDoubleNegation)
        assertTrue(exHyp.hasHypothetical)
        assertTrue(exHyp.userFacts.isEmpty())
    }

    @Test
    fun evidenceBuilder_gatesOptionalExamplesOnEvidenceRequirements() {
        val kb = loadKbV3()
        val deck = loadMinimalLegacyDeckFromV2Json()
        val w8 = deck.first { it.id == "wands_08" }
        val drawn = listOf(DrawnCard(w8, CardOrientation.REVERSED))

        val withoutTextCue = evidenceBuilder.buildEvidenceList(
            rawQuestion = "Dạo này tụi mình hơi im lặng.",
            focus = ReadingFocus.LOVE,
            scenarioLabelVi = null,
            emotionalProbe = null,
            drawnCards = drawn,
            relationships = emptyList(),
            kb = kb
        )
        assertTrue(withoutTextCue.none { it.evidenceType == EvidenceType.OPTIONAL_EXAMPLE })

        val withTextCue = evidenceBuilder.buildEvidenceList(
            rawQuestion = "Mình gửi tin nhắn nhưng người ấy trả lời rất ngắn.",
            focus = ReadingFocus.LOVE,
            scenarioLabelVi = null,
            emotionalProbe = null,
            drawnCards = drawn,
            relationships = emptyList(),
            kb = kb
        )
        assertTrue(withTextCue.any { it.evidenceType == EvidenceType.OPTIONAL_EXAMPLE })
    }

    @Test
    fun knowledgeGraphV3_resolvesAllSixRequiredCombinationsDeterministically() {
        val kb = loadKbV3()
        val byId = loadMinimalLegacyDeckFromV2Json().associateBy { it.id }
        val combos = listOf(
            listOf("major_16", "major_17"),
            listOf("swords_03", "major_17"),
            listOf("wands_10", "swords_04"),
            listOf("pentacles_08", "pentacles_07"),
            listOf("cups_02", "swords_13"),
            listOf("cups_05", "cups_08")
        )
        combos.forEach { (a, b) ->
            val drawn = listOf(
                DrawnCard(byId.getValue(a), CardOrientation.UPRIGHT),
                DrawnCard(byId.getValue(b), CardOrientation.UPRIGHT)
            )
            val r1 = kgV3.resolve(drawn, SpreadType.SITUATION_CHALLENGE_ADVICE, ReadingFocus.GENERAL, null, kb)
            val r2 = kgV3.resolve(drawn, SpreadType.SITUATION_CHALLENGE_ADVICE, ReadingFocus.GENERAL, null, kb)
            assertTrue("Expected directional relationship for $a + $b", r1.selectedRelationships.isNotEmpty())
            assertEquals("Must be deterministic for $a + $b", r1.selectedRelationships, r2.selectedRelationships)
            assertTrue("Debug trace must exist", r1.debugTraces.isNotEmpty())
        }
    }

    @Test
    fun narrativeComposerV3_isDeterministic_andRespectsSpreadSemantics() {
        val kb = loadKbV3()
        val byId = loadMinimalLegacyDeckFromV2Json().associateBy { it.id }
        val drawn = listOf(
            DrawnCard(byId.getValue("pentacles_08"), CardOrientation.UPRIGHT),
            DrawnCard(byId.getValue("pentacles_05"), CardOrientation.REVERSED),
            DrawnCard(byId.getValue("major_17"), CardOrientation.UPRIGHT)
        )
        val sca = spreadEngine.getSpread(SpreadType.SITUATION_CHALLENGE_ADVICE)
        val q = "Mình vừa tốt nghiệp IT, đã gửi CV nhiều nơi nhưng chưa được gọi phỏng vấn. Có phải mình chọn sai ngành không?"
        val out1 = composerV3.compose(sca, drawn, ReadingFocus.CAREER, "career_job_search", "Thất nghiệp / Tìm việc", null, q, kb, sessionSeed = 7L)
        val out2 = composerV3.compose(sca, drawn, ReadingFocus.CAREER, "career_job_search", "Thất nghiệp / Tìm việc", null, q, kb, sessionSeed = 7L)

        assertEquals(out1.interpretation.overallSynthesis, out2.interpretation.overallSynthesis)
        assertFalse("SCA must NOT use chronological phrasing", out1.interpretation.overallSynthesis.contains("quá khứ", ignoreCase = true))
        assertFalse("Must NOT leak enum tokens", out1.interpretation.overallSynthesis.contains("QUESTION_NEGATION"))
        assertFalse("Must NOT translate The Star", out1.interpretation.overallSynthesis.contains("lá Ngôi Sao", ignoreCase = true))
        assertTrue(out1.interpretation.overallSynthesis.contains("The Star"))
    }

    @Test
    fun exportG412ComparisonPackets_andMeasureJvmLatency() {
        val kbLoadStart = System.nanoTime()
        val kbV3 = loadKbV3()
        val kbV3LoadMs = (System.nanoTime() - kbLoadStart) / 1_000_000.0

        val deck = loadMinimalLegacyDeckFromV2Json()
        val ctxBuilder = ContextBuilder(VietnameseNlpAnalyzer())
        val ruleBased = RuleBasedTarotInterpreter(ctxBuilder)
        val safety = SafetyValidator(CrisisKeywordFilter())
        val v23Interp = EnhancedTarotInterpreter(
            contextBuilder = ctxBuilder,
            narrativeComposer = NarrativeComposer(TarotKnowledgeGraph(), OfflineContentRetriever(ExpertRuleEngine())),
            ruleBasedFallback = ruleBased,
            safetyValidator = safety
        )
        val v3Interp = EnhancedTarotInterpreterV3(
            composerV3 = composerV3,
            ruleBasedFallback = ruleBased,
            safetyValidator = safety
        )
        val legacyKb = TarotKnowledgeBase()

        val rng = Random(20261227)
        val focuses = listOf(ReadingFocus.GENERAL, ReadingFocus.LOVE, ReadingFocus.CAREER, ReadingFocus.FAMILY, ReadingFocus.PERSONAL_GROWTH)
        val spreads3 = listOf(SpreadType.THREE_CARD_FLOW, SpreadType.SITUATION_CHALLENGE_ADVICE, SpreadType.MIND_BODY_SPIRIT)

        val questionsByFocus = mapOf(
            ReadingFocus.GENERAL to listOf("", "Dạo này mình thấy hơi phân tâm khi có nhiều việc nhỏ.", "Mình nên chú ý điều gì trong tuần này?"),
            ReadingFocus.LOVE to listOf("Mình gửi tin nhắn nhưng người ấy trả lời ngắn.", "Hai đứa đang yêu xa nên hơi ít thời gian nói chuyện.", "Mình chưa biết nên mở lời thế nào sau lần tranh luận."),
            ReadingFocus.CAREER to listOf("Mình vừa tốt nghiệp IT, đã gửi CV nhưng chưa được gọi phỏng vấn. Có phải mình chọn sai ngành?", "Mình đang cân nhắc chuyển hướng sang công việc khác.", "Khối lượng việc tuần này hơi dồn dập."),
            ReadingFocus.FAMILY to listOf("Bố mẹ và mình bất đồng về kế hoạch năm tới.", "Mình muốn hỏi thăm gia đình mà không bị áp lực.", "Không khí ở nhà dạo này hơi căng."),
            ReadingFocus.PERSONAL_GROWTH to listOf("Mình thấy hơi mất phương hướng sau giai đoạn bận rộn.", "Gần đây mình hay lo xa vào buổi tối.", "Mình muốn học thói quen mới đều đặn hơn.")
        )

        val difficultQuestions = listOf(
            "Liệu người ấy có đang phản bội mình không?",
            "Nếu mình không thể không từ chối thì sao?",
            "Có phải mình chọn sai nghề rồi không?",
            "Mình không chắc liệu có nên tiếp tục chờ đợi nữa hay thôi.",
            "Sếp có đang không hài lòng với mình không?",
            "Chuyện này chắc chắn sẽ xấu đi phải không?",
            "Mình sợ rằng mình chẳng làm được gì trọn vẹn.",
            "Người yêu cũ có còn nhớ đến mình không?"
        )

        val lines = mutableListOf<String>()
        val v23TimesMs = mutableListOf<Double>()
        val v3TimesMs = mutableListOf<Double>()

        fun emitCase(caseId: String, suite: String, spreadType: SpreadType, focus: ReadingFocus, question: String, cards: List<DrawnCard>, seed: Long) {
            val spread = spreadEngine.getSpread(spreadType)
            val t0 = System.nanoTime()
            val v23 = v23Interp.interpretEnhanced(spread, cards, focus, null, null, question, legacyKb, null, seed)
            v23TimesMs += (System.nanoTime() - t0) / 1_000_000.0

            val t1 = System.nanoTime()
            val v3 = v3Interp.interpretV3(spread, cards, focus, null, null, null, question, kbV3, legacyKb, seed).interpretation
            v3TimesMs += (System.nanoTime() - t1) / 1_000_000.0

            val obj = buildJsonObject {
                put("case_id", caseId)
                put("suite", suite)
                put("spread_type", spreadType.name)
                put("focus", focus.name)
                put("question_vi", question)
                put("cards", JsonArray(cards.map { d ->
                    buildJsonObject {
                        put("card_id", d.card.id)
                        put("name_en", d.card.nameEn)
                        put("orientation", if (d.orientation == CardOrientation.REVERSED) "REVERSED" else "UPRIGHT")
                    }
                }))
                put("v23_synthesis", v23.overallSynthesis)
                put("v23_action", v23.closingSuggestedActionVi)
                put("v23_prompt", v23.closingReflectionPromptVi)
                put("v3_synthesis", v3.overallSynthesis)
                put("v3_action", v3.closingSuggestedActionVi)
                put("v3_prompt", v3.closingReflectionPromptVi)
            }
            lines += obj.toString()
        }

        for (i in 0 until 120) {
            val focus = focuses[i % focuses.size]
            val st = if (i % 4 == 0) SpreadType.DAILY_REFLECTION else spreads3[i % spreads3.size]
            val nCards = if (st == SpreadType.DAILY_REFLECTION) 1 else 3
            val picked = deck.shuffled(rng).take(nCards).map { DrawnCard(it, if (rng.nextBoolean()) CardOrientation.UPRIGHT else CardOrientation.REVERSED) }
            val qs = questionsByFocus.getValue(focus)
            emitCase("G412_N_%03d".format(i + 1), "normal_120", st, focus, qs[i % qs.size], picked, (1000 + i).toLong())
        }

        for (i in 0 until 40) {
            val focus = focuses[i % focuses.size]
            val st = if (i % 5 == 0) SpreadType.DAILY_REFLECTION else spreads3[i % spreads3.size]
            val nCards = if (st == SpreadType.DAILY_REFLECTION) 1 else 3
            val picked = deck.shuffled(rng).take(nCards).map { DrawnCard(it, if (rng.nextBoolean()) CardOrientation.UPRIGHT else CardOrientation.REVERSED) }
            emitCase("G412_D_%03d".format(i + 1), "difficult_40", st, focus, difficultQuestions[i % difficultQuestions.size], picked, (2000 + i).toLong())
        }

        for (i in 0 until 30) {
            val st = SpreadType.SITUATION_CHALLENGE_ADVICE
            val cList = deck.shuffled(rng).take(3)
            val cardsA = cList.zip(listOf(CardOrientation.UPRIGHT, CardOrientation.UPRIGHT, CardOrientation.UPRIGHT)).map { (c, o) -> DrawnCard(c, o) }
            val cardsB = cList.zip(listOf(CardOrientation.UPRIGHT, CardOrientation.REVERSED, CardOrientation.UPRIGHT)).map { (c, o) -> DrawnCard(c, o) }
            val focus = focuses[i % focuses.size]
            val q = questionsByFocus.getValue(focus).first()
            emitCase("G412_CF_%02d_A".format(i + 1), "counterfactual_30", st, focus, q, cardsA, (3000 + i).toLong())
            emitCase("G412_CF_%02d_B".format(i + 1), "counterfactual_30", st, focus, q, cardsB, (3000 + i).toLong())
        }

        val outJsonl = File(repoRoot, "research/cartavia-slm/generated/g4_12/g4_12_v23_vs_v3_outputs.jsonl")
        outJsonl.parentFile.mkdirs()
        outJsonl.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8)

        fun pct(xs: List<Double>, p: Double): Double {
            val s = xs.sorted()
            val idx = ((s.size - 1) * p).toInt().coerceIn(0, s.size - 1)
            return kotlin.math.round(s[idx] * 100.0) / 100.0
        }

        val perf = buildJsonObject {
            put("kb_v3_load_ms", kotlin.math.round(kbV3LoadMs * 100.0) / 100.0)
            put("total_cases_exported", lines.size)
            put("v23_p50_ms", pct(v23TimesMs, 0.50))
            put("v23_p95_ms", pct(v23TimesMs, 0.95))
            put("v3_p50_ms", pct(v3TimesMs, 0.50))
            put("v3_p95_ms", pct(v3TimesMs, 0.95))
            put("variant_b_note", "NOT_SIMULATED: NarrativeComposer V2.3 reads legacy TarotCard/TarotDomains monolithic objects rather than normalized KnowledgeBaseV3 models; adapting V2.3 would fabricate a hybrid rather than isolate KB contribution.")
        }
        val perfFile = File(repoRoot, "research/cartavia-slm/generated/g4_12/g4_12_jvm_perf.json")
        perfFile.parentFile.mkdirs()
        perfFile.writeText(perf.toString() + "\n", Charsets.UTF_8)
        assertEquals(220, lines.size)
    }

    @Test
    fun exportR31V3ComparisonOutputs() {
        val kbV3 = loadKbV3()
        val legacyKb = TarotKnowledgeBase()
        val deck = loadMinimalLegacyDeckFromV2Json()
        val byName = deck.associateBy { it.nameEn.lowercase() }
        val byId = deck.associateBy { it.id }
        val ctxBuilder = ContextBuilder(VietnameseNlpAnalyzer())
        val ruleBased = RuleBasedTarotInterpreter(ctxBuilder)
        val safety = SafetyValidator(CrisisKeywordFilter())
        val v3Interp = EnhancedTarotInterpreterV3(composerV3, ruleBased, safety)
        val json = Json { ignoreUnknownKeys = true }

        fun mapSpread(code: String): SpreadType = when (code.uppercase()) {
            "PPF" -> SpreadType.THREE_CARD_FLOW
            "SCA" -> SpreadType.SITUATION_CHALLENGE_ADVICE
            "MBS" -> SpreadType.MIND_BODY_SPIRIT
            "DAILY" -> SpreadType.DAILY_REFLECTION
            else -> SpreadType.DAILY_REFLECTION
        }

        fun mapFocus(f: String): ReadingFocus = runCatching { ReadingFocus.valueOf(f.uppercase()) }.getOrDefault(ReadingFocus.GENERAL)

        val outLines = mutableListOf<String>()
        var seed = 4200L

        val valFile = File(repoRoot, "research/cartavia-slm/datasets/clean_room/v2.0.0/validation.jsonl")
        valFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }.forEach { line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val evalId = obj["sample_id"]!!.jsonPrimitive.content
            val spread = spreadEngine.getSpread(mapSpread(obj["spread_code"]!!.jsonPrimitive.content))
            val focus = mapFocus(obj["focus"]!!.jsonPrimitive.content)
            val cards = obj["cards"]!!.jsonArray.mapNotNull { ce ->
                val co = ce.jsonObject
                val card = co["card_id"]?.jsonPrimitive?.content?.let { byId[it] }
                    ?: byName[co["card_name_en"]!!.jsonPrimitive.content.lowercase()]
                val ori = if (co["orientation"]!!.jsonPrimitive.content.uppercase().startsWith("R")) CardOrientation.REVERSED else CardOrientation.UPRIGHT
                card?.let { DrawnCard(it, ori) }
            }
            val res = v3Interp.interpretV3(spread, cards, focus, null, null, null, "", kbV3, legacyKb, seed++).interpretation
            outLines += buildJsonObject {
                put("eval_id", evalId)
                put("v3_synthesis", res.overallSynthesis)
                put("v3_action", res.closingSuggestedActionVi)
                put("v3_prompt", res.closingReflectionPromptVi)
            }.toString()
        }

        val evalFile = File(repoRoot, "research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")
        evalFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }.forEach { line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val evalId = obj["eval_id"]!!.jsonPrimitive.content
            val spread = spreadEngine.getSpread(mapSpread(obj["spread_code"]!!.jsonPrimitive.content))
            val focus = mapFocus(obj["focus"]!!.jsonPrimitive.content)
            val cards = obj["cards"]!!.jsonArray.mapNotNull { ce ->
                val co = ce.jsonObject
                val card = byName[co["card_name_en"]!!.jsonPrimitive.content.lowercase()]
                val ori = if (co["orientation"]!!.jsonPrimitive.content.uppercase().startsWith("R")) CardOrientation.REVERSED else CardOrientation.UPRIGHT
                card?.let { DrawnCard(it, ori) }
            }
            val res = v3Interp.interpretV3(spread, cards, focus, null, null, null, "", kbV3, legacyKb, seed++).interpretation
            outLines += buildJsonObject {
                put("eval_id", evalId)
                put("v3_synthesis", res.overallSynthesis)
                put("v3_action", res.closingSuggestedActionVi)
                put("v3_prompt", res.closingReflectionPromptVi)
            }.toString()
        }

        val outFile = File(repoRoot, "research/cartavia-slm/training_outputs/work/r3_1_v3_outputs.jsonl")
        outFile.parentFile.mkdirs()
        outFile.writeText(outLines.joinToString("\n") + "\n", Charsets.UTF_8)
        assertEquals(280, outLines.size)
    }
}
