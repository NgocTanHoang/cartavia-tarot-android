package com.cartavia.app.data.local.slm

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.domain.engine.ContextBuilder
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.engine.RuleBasedTarotInterpreter
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalSlmAndBenchmarkTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    private fun createThemeRepo(scope: TestScope): ThemePreferencesRepository {
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("slm_prefs_${System.nanoTime()}.preferences_pb") }
        )
        return ThemePreferencesRepository(dataStore)
    }

    private val sampleSpread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
    private val sampleCard = TarotCard(
        id = "major_17",
        cardNumber = 17,
        romanNumeral = "XVII",
        nameEn = "The Star",
        nameVi = "Ngôi Sao",
        arcana = Arcana.MAJOR,
        suit = Suit.NONE,
        element = "AIR",
        imagePath = "tarot/full/major_17.webp",
        thumbnailPath = "tarot/thumbnails/major_17.webp",
        valence = CardValence(upright = 0.9f, reversed = -0.3f),
        keywords = CardKeywords(listOf("Hy vọng"), listOf("Chùng xuống")),
        symbolism = "Ánh sao dịu nhẹ",
        upright = CardMeaningSet(
            general = "Ánh sáng hy vọng mở ra.",
            love = "Kết nối chân thành.",
            career = "Định hướng sáng rõ.",
            suggestedAction = "Hãy dành năm phút hít thở sâu và ghi lại một điều bạn trân trọng nhất hôm nay.",
            reflectionPrompt = "Điều gì đang khơi lại niềm tin bên trong bạn?"
        ),
        reversed = CardMeaningSet(
            general = "Cần nghỉ ngơi để hồi phục.",
            love = "Lắng nghe cảm xúc nhẹ nhàng hơn.",
            career = "Tạm chậm lại để rà soát.",
            suggestedAction = "Hãy cho phép bản thân nghỉ ngơi sớm hơn một chút hôm nay.",
            reflectionPrompt = "Bạn cần buông bớt kỳ vọng nào lúc này?"
        )
    )
    private val sampleDrawn = listOf(DrawnCard(sampleCard, CardOrientation.UPRIGHT))

    @Test
    fun `SlmModelCatalog enforces adaptive 4GB and 8GB RAM profiles and 3 candidate models`() {
        assertEquals(2048, SlmModelCatalog.MAX_CONTEXT_TOKENS)
        assertEquals(550, SlmModelCatalog.MAX_OUTPUT_TOKENS)
        assertEquals(1650, SlmModelCatalog.HARD_PSS_CEILING_MB)
        assertEquals(3, SlmModelCatalog.candidates.size)
        assertTrue(SlmModelCatalog.candidates.any { it.id == "qwen3_0_6b_q4" })
        assertTrue(SlmModelCatalog.candidates.any { it.id == "qwen3_1_7b_q4" })
        assertTrue(SlmModelCatalog.candidates.any { it.id == "gemma3_1b_q4" })

        val lowRam = SlmModelCatalog.resolveRamProfile(4_096L)
        assertEquals(SlmRamTier.LOW_RAM, lowRam.tier)
        assertEquals(1536, lowRam.maxContextTokens)
        assertEquals(400, lowRam.maxOutputTokens)
        assertEquals(1100, lowRam.hardPssCeilingMb)
        assertFalse(lowRam.allowGpuDelegate)
        assertTrue(lowRam.isModelSupported("qwen3_0_6b_q4"))
        assertFalse(lowRam.isModelSupported("qwen3_1_7b_q4"))

        val highRam = SlmModelCatalog.resolveRamProfile(7_685L)
        assertEquals(SlmRamTier.HIGH_RAM, highRam.tier)
        assertEquals(2048, highRam.maxContextTokens)
        assertEquals(550, highRam.maxOutputTokens)
        assertEquals(1650, highRam.hardPssCeilingMb)
        assertTrue(highRam.allowGpuDelegate)
        assertTrue(highRam.isModelSupported("qwen3_0_6b_q4"))
        assertTrue(highRam.isModelSupported("qwen3_1_7b_q4"))
        assertTrue(highRam.isModelSupported("gemma3_1b_q4"))
    }

    @Test
    fun `LocalSlmInterpreter coerces 1_7B to 0_6B and forces CPU on Low-RAM profile`() = runTest {
        val themeRepo = createThemeRepo(this)
        themeRepo.setUseLocalSlm(true)
        themeRepo.setSelectedSlmModelId("qwen3_1_7b_q4")
        themeRepo.setSlmUseGpuBackend(true)

        var capturedModelId = ""
        var capturedGpu = true
        val lowRamRuntime = object : SlmRuntimeGateway {
            override fun ramProfile(): SlmRamProfile = SlmModelCatalog.resolveRamProfile(4_096L)
            override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = true
            override suspend fun generate(
                modelSpec: SlmModelSpec,
                useGpuBackend: Boolean,
                systemPrompt: String,
                userPrompt: String
            ): SlmGenerationResult {
                capturedModelId = modelSpec.id
                capturedGpu = useGpuBackend
                return SlmGenerationResult.Success(
                    rawText = """
                        {
                          "overallSynthesis": "The Star (Upright) mang lại khoảng lặng dịu êm để bạn hồi phục.",
                          "positionInterpretations": ["Thông điệp trọng tâm gợi mở sự bình tĩnh."],
                          "combinedGuidance": "Hãy dành năm phút hít thở chậm và viết ra một bước nhỏ khả thi nhất cho ngày hôm nay.",
                          "reflectionPrompt": "Điều gì giúp bạn cảm thấy nhẹ lòng hơn lúc này?"
                        }
                    """.trimIndent(),
                    coldLoadMs = 1200L,
                    ttftMs = 300L,
                    totalGenerateMs = 2100L,
                    estimatedOutputTokens = 80,
                    peakPssMb = 720
                )
            }
            override suspend fun unload() {}
            override fun onMemoryTrim(level: Int) {}
        }

        val interpreter = LocalSlmInterpreter(
            slmRuntime = lowRamRuntime,
            ruleBasedInterpreter = RuleBasedTarotInterpreter(ContextBuilder()),
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            themePreferencesRepository = themeRepo,
            json = json
        )

        val result = interpreter.interpretAsync(sampleSpread, sampleDrawn, ReadingFocus.GENERAL)
        assertEquals("qwen3_0_6b_q4", capturedModelId)
        assertFalse(capturedGpu)
        assertEquals("Offline SLM · Qwen3-0.6B (Q4)", result.engineSourceLabel)
    }

    @Test
    fun `LocalSlmInterpreter returns validated SLM output and falls back cleanly on memory guard`() = runTest {
        val themeRepo = createThemeRepo(this)
        themeRepo.setUseLocalSlm(true)
        themeRepo.setSelectedSlmModelId("qwen3_1_7b_q4")

        val successRuntime = object : SlmRuntimeGateway {
            override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = true
            override suspend fun generate(
                modelSpec: SlmModelSpec,
                useGpuBackend: Boolean,
                systemPrompt: String,
                userPrompt: String
            ): SlmGenerationResult = SlmGenerationResult.Success(
                rawText = """
                    {
                      "overallSynthesis": "The Star (Upright) mang lại khoảng lặng dịu êm để bạn hồi phục.",
                      "positionInterpretations": ["Thông điệp trọng tâm gợi mở sự bình tĩnh."],
                      "combinedGuidance": "Hãy dành năm phút hít thở chậm và viết ra một bước nhỏ khả thi nhất cho ngày hôm nay.",
                      "reflectionPrompt": "Điều gì giúp bạn cảm thấy nhẹ lòng hơn lúc này?"
                    }
                """.trimIndent(),
                coldLoadMs = 1800L,
                ttftMs = 450L,
                totalGenerateMs = 3200L,
                estimatedOutputTokens = 85,
                peakPssMb = 980
            )
            override suspend fun unload() {}
            override fun onMemoryTrim(level: Int) {}
        }

        val interpreter = LocalSlmInterpreter(
            slmRuntime = successRuntime,
            ruleBasedInterpreter = RuleBasedTarotInterpreter(ContextBuilder()),
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            themePreferencesRepository = themeRepo,
            json = json
        )

        val okResult = interpreter.interpretAsync(sampleSpread, sampleDrawn, ReadingFocus.GENERAL)
        assertEquals("Offline SLM · Qwen3-1.7B (Q4)", okResult.engineSourceLabel)
        assertTrue(okResult.overallSynthesis.contains("The Star (Upright)"))

        // Now simulate PSS > 1350 MB memory guard
        val oomGuardRuntime = object : SlmRuntimeGateway {
            override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = true
            override suspend fun generate(
                modelSpec: SlmModelSpec,
                useGpuBackend: Boolean,
                systemPrompt: String,
                userPrompt: String
            ): SlmGenerationResult = SlmGenerationResult.MemoryGuardTriggered(1420)
            override suspend fun unload() {}
            override fun onMemoryTrim(level: Int) {}
        }

        val guardedInterpreter = LocalSlmInterpreter(
            slmRuntime = oomGuardRuntime,
            ruleBasedInterpreter = RuleBasedTarotInterpreter(ContextBuilder()),
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            themePreferencesRepository = themeRepo,
            json = json
        )

        val fallbackResult = guardedInterpreter.interpretAsync(sampleSpread, sampleDrawn, ReadingFocus.GENERAL)
        assertEquals(ReadingInterpretation.OFFLINE_SOURCE_LABEL, fallbackResult.engineSourceLabel)
        assertFalse(themeRepo.useLocalSlm.first())
    }
}
