package com.cartavia.app.domain.v3

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.data.local.v3.KnowledgeBaseV3Loader
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.engine.v3.EnhancedTarotInterpreterV31
import com.cartavia.app.domain.engine.v3.NarrativeComposerV31
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * R3.5 — Exports authoritative Kotlin NarrativeComposer V3.1.1 outputs on:
 *   1. All 60 independent holdout cases (r3_5_independent_holdout_60.jsonl)
 *   2. All 250 matched eval cases (generalization_150 + counterfactual_50)
 * Outputs strictly to gitignored research/cartavia-slm/generated/r3_5/.
 */
class R35HoldoutExporterTest {

    private val repoRoot: File = generateSequence(File(".").canonicalFile) { it.parentFile }
        .firstOrNull { File(it, "app/src/main/assets/tarot/v3/manifest.json").exists() }
        ?: File(".")

    private val json = Json { ignoreUnknownKeys = true }
    private val spreadEngine = DefaultSpreadEngine()

    private fun loadDeck(): Map<String, TarotCard> {
        val text = File(repoRoot, "app/src/main/assets/tarot/tarot_cards_vi.json").readText(Charsets.UTF_8)
        val arr = json.parseToJsonElement(text).jsonObject["cards"]!!.jsonArray
        return arr.associate { elem ->
            val o = elem.jsonObject
            val id = o["id"]!!.jsonPrimitive.content
            val up = o["upright"]!!.jsonObject
            val rev = o["reversed"]!!.jsonObject
            val valObj = o["valence"]!!.jsonObject
            val kwObj = o["keywords"]!!.jsonObject
            val card = TarotCard(
                id = id,
                cardNumber = o["card_number"]!!.jsonPrimitive.content.toInt(),
                romanNumeral = o["roman_numeral"]?.jsonPrimitive?.content ?: "",
                nameEn = o["name_en"]!!.jsonPrimitive.content,
                nameVi = o["name_vi"]!!.jsonPrimitive.content,
                arcana = Arcana.valueOf(o["arcana"]!!.jsonPrimitive.content.uppercase()),
                suit = Suit.valueOf(o["suit"]!!.jsonPrimitive.content.uppercase()),
                element = o["element"]!!.jsonPrimitive.content,
                imagePath = o["image_path"]?.jsonPrimitive?.content ?: "",
                thumbnailPath = o["thumbnail_path"]?.jsonPrimitive?.content ?: "",
                valence = CardValence(
                    upright = valObj["upright"]!!.jsonPrimitive.content.toFloat(),
                    reversed = valObj["reversed"]!!.jsonPrimitive.content.toFloat()
                ),
                keywords = CardKeywords(
                    upright = kwObj["upright"]!!.jsonArray.map { it.jsonPrimitive.content },
                    reversed = kwObj["reversed"]!!.jsonArray.map { it.jsonPrimitive.content }
                ),
                symbolism = o["symbolism"]?.jsonPrimitive?.content ?: "",
                upright = CardMeaningSet(
                    general = up["general"]!!.jsonPrimitive.content,
                    love = up["love"]!!.jsonPrimitive.content,
                    career = up["career"]!!.jsonPrimitive.content,
                    suggestedAction = up["suggested_action"]!!.jsonPrimitive.content,
                    reflectionPrompt = up["reflection_prompt"]!!.jsonPrimitive.content
                ),
                reversed = CardMeaningSet(
                    general = rev["general"]!!.jsonPrimitive.content,
                    love = rev["love"]!!.jsonPrimitive.content,
                    career = rev["career"]!!.jsonPrimitive.content,
                    suggestedAction = rev["suggested_action"]!!.jsonPrimitive.content,
                    reflectionPrompt = rev["reflection_prompt"]!!.jsonPrimitive.content
                )
            )
            id to card
        }
    }

    private fun mapSpread(code: String): SpreadType = when (code.uppercase()) {
        "PPF", "PAST_PRESENT_FUTURE", "THREE_CARD_FLOW" -> SpreadType.THREE_CARD_FLOW
        "SCA", "SITUATION_CHALLENGE_ADVICE" -> SpreadType.SITUATION_CHALLENGE_ADVICE
        "MBS", "MIND_BODY_SPIRIT" -> SpreadType.MIND_BODY_SPIRIT
        else -> SpreadType.DAILY_REFLECTION
    }

    private fun mapFocus(f: String): ReadingFocus = runCatching {
        ReadingFocus.valueOf(f.uppercase())
    }.getOrDefault(ReadingFocus.GENERAL)

    @Test
    fun `export Kotlin V3_1_1 outputs for R3_5 holdout 60 and eval 250`() {
        val kbV3 = KnowledgeBaseV3Loader(json).loadFromDirectory(File(repoRoot, "app/src/main/assets/tarot/v3"))
        val deckById = loadDeck()
        val deckByName = deckById.values.associateBy { it.nameEn.lowercase() }
        val safety = SafetyValidator(CrisisKeywordFilter())
        val ruleBased = RuleBasedTarotInterpreter(ContextBuilder())
        val interpreter = EnhancedTarotInterpreterV31(NarrativeComposerV31(), ruleBased, safety)

        val outDir = File(repoRoot, "research/cartavia-slm/generated/r3_5").apply { mkdirs() }

        // 1. Export independent_holdout_60
        val holdoutFile = File(repoRoot, "research/cartavia-slm/datasets/evaluation/r3_5_independent_holdout_60.jsonl")
        val holdoutLines = holdoutFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }
        val holdoutOut = holdoutLines.mapIndexed { idx, line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val eid = obj["eval_id"]!!.jsonPrimitive.content
            val spreadCode = obj["spread_code"]!!.jsonPrimitive.content
            val focus = mapFocus(obj["focus"]!!.jsonPrimitive.content)
            val scId = obj["scenario_id"]?.jsonPrimitive?.content?.takeIf { it != "null" }
            val drawn = obj["cards"]!!.jsonArray.map { ce ->
                val co = ce.jsonObject
                val cid = co["card_id"]!!.jsonPrimitive.content
                val card = deckById[cid] ?: error("Missing card_id $cid")
                val ori = if (co["orientation"]!!.jsonPrimitive.content.uppercase().startsWith("R")) CardOrientation.REVERSED else CardOrientation.UPRIGHT
                DrawnCard(card = card, orientation = ori)
            }
            val spread = spreadEngine.getSpread(mapSpread(spreadCode))
            val res = interpreter.interpretV31(
                spread = spread,
                drawnCards = drawn,
                focus = focus,
                scenarioId = scId,
                kbV3 = kbV3,
                sessionSeed = (idx + 1).toLong()
            ).interpretation
            buildJsonObject {
                put("eval_id", eid)
                put("suite", "independent_holdout_60")
                put("model", "Kotlin_V3.1.1")
                put("interpreter_version", res.interpreterVersion)
                put("kb_version", res.knowledgeBaseVersion)
                put("text", res.overallSynthesis)
                put("suggested_action", res.closingSuggestedActionVi)
                put("reflection_prompt", res.closingReflectionPromptVi)
                put("cards", obj["cards"]!!)
            }.toString()
        }
        assertEquals(60, holdoutOut.size)
        File(outDir, "r3_5_kotlin_v311_holdout_60.jsonl").writeText(holdoutOut.joinToString("\n") + "\n", Charsets.UTF_8)

        // 2. Export matched eval_250 (generalization_150 + counterfactual_50)
        val evalFile = File(repoRoot, "research/cartavia-slm/datasets/evaluation/r2_4_eval_prompts_and_v23.jsonl")
        val evalLines = evalFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }.map { json.parseToJsonElement(it).jsonObject }
            .filter { it["suite"]?.jsonPrimitive?.content in setOf("generalization_150", "counterfactual_50") }
        val evalOut = evalLines.mapIndexed { idx, obj ->
            val eid = obj["eval_id"]!!.jsonPrimitive.content
            val suite = obj["suite"]!!.jsonPrimitive.content
            val spreadCode = obj["spread_code"]?.jsonPrimitive?.content
                ?: obj["spread"]?.jsonPrimitive?.content
                ?: if (obj["cards"]!!.jsonArray.size == 1) "ONE" else "PPF"
            val focus = mapFocus(obj["focus"]?.jsonPrimitive?.content ?: "GENERAL")
            val qVi = obj["question_vi"]?.jsonPrimitive?.content ?: ""
            val drawn = obj["cards"]!!.jsonArray.map { ce ->
                val co = ce.jsonObject
                val cname = co["card_name_en"]!!.jsonPrimitive.content
                val card = deckByName[cname.lowercase()] ?: error("Missing card_name_en $cname")
                val ori = if (co["orientation"]!!.jsonPrimitive.content.uppercase().startsWith("R")) CardOrientation.REVERSED else CardOrientation.UPRIGHT
                DrawnCard(card = card, orientation = ori)
            }
            val spread = spreadEngine.getSpread(mapSpread(spreadCode))
            val res = interpreter.interpretV31(
                spread = spread,
                drawnCards = drawn,
                focus = focus,
                userQuestionVi = qVi,
                kbV3 = kbV3,
                sessionSeed = (idx + 101).toLong()
            ).interpretation
            buildJsonObject {
                put("eval_id", eid)
                put("suite", suite)
                put("model", "Kotlin_V3.1.1")
                put("interpreter_version", res.interpreterVersion)
                put("kb_version", res.knowledgeBaseVersion)
                put("text", res.overallSynthesis)
                put("suggested_action", res.closingSuggestedActionVi)
                put("reflection_prompt", res.closingReflectionPromptVi)
                put("cards", obj["cards"]!!)
            }.toString()
        }
        assertEquals(250, evalOut.size)
        File(outDir, "r3_5_kotlin_v311_eval_250.jsonl").writeText(evalOut.joinToString("\n") + "\n", Charsets.UTF_8)
    }
}
