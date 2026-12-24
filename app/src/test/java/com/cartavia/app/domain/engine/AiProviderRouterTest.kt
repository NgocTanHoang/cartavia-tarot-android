package com.cartavia.app.domain.engine

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import com.cartavia.app.core.theme.AiRoutingMode
import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.data.local.slm.LocalSlmInterpreter
import com.cartavia.app.data.local.slm.SlmGenerationResult
import com.cartavia.app.data.local.slm.SlmModelSpec
import com.cartavia.app.data.local.slm.SlmRuntimeGateway
import com.cartavia.app.data.remote.BackendInterpretRequest
import com.cartavia.app.data.remote.CartaviaBackendGateway
import com.cartavia.app.data.remote.GeminiCallResult
import com.cartavia.app.data.remote.GeminiGateway
import com.cartavia.app.data.remote.GeminiReadingPayload
import com.cartavia.app.data.remote.ModelQuotaTracker
import com.cartavia.app.data.remote.NetworkConnectivityChecker
import com.cartavia.app.domain.engine.enhanced.EnhancedTarotInterpreter
import com.cartavia.app.domain.engine.enhanced.ExpertRuleEngine
import com.cartavia.app.domain.engine.enhanced.NarrativeComposer
import com.cartavia.app.domain.engine.enhanced.OfflineContentRetriever
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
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
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AiProviderRouterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    private fun createThemeRepo(scope: TestScope): ThemePreferencesRepository {
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("router_prefs_${System.nanoTime()}.preferences_pb") }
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

    private fun buildRouter(
        themeRepo: ThemePreferencesRepository,
        backendGateway: CartaviaBackendGateway,
        slmRuntime: SlmRuntimeGateway,
        isOnline: Boolean = true
    ): AiProviderRouter {
        val safety = SafetyValidator(CrisisKeywordFilter())
        val contextBuilder = ContextBuilder()
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        val kg = TarotKnowledgeGraph()
        val composer = NarrativeComposer(kg, OfflineContentRetriever(ExpertRuleEngine()))
        val enhanced = EnhancedTarotInterpreter(contextBuilder, composer, ruleBased, safety)
        val slmInterpreter = LocalSlmInterpreter(
            slmRuntime = slmRuntime,
            ruleBasedInterpreter = ruleBased,
            safetyValidator = safety,
            themePreferencesRepository = themeRepo,
            json = json
        )
        val noOpGemini = object : GeminiGateway {
            override suspend fun generateReading(
                modelId: String,
                apiKey: String,
                systemPrompt: String,
                userPrompt: String
            ): GeminiCallResult = GeminiCallResult.Failure(null, "Disabled in router unit test")
        }
        val resilientDev = ResilientReadingInterpreter(
            offlineInterpreter = OfflineCompositionalInterpreter(),
            geminiGateway = noOpGemini,
            quotaTracker = ModelQuotaTracker(),
            themePreferencesRepository = themeRepo,
            safetyValidator = safety,
            defaultApiKey = ""
        )
        return AiProviderRouter(
            ruleBasedInterpreter = ruleBased,
            enhancedInterpreter = enhanced,
            localSlmInterpreter = slmInterpreter,
            backendGateway = backendGateway,
            debugCloudFallback = resilientDev,
            quotaTracker = ModelQuotaTracker(),
            networkChecker = object : NetworkConnectivityChecker {
                override fun isOnline(): Boolean = isOnline
            },
            themePreferencesRepository = themeRepo,
            safetyValidator = safety,
            journalRepository = object : JournalRepository {
                override fun observeEntries(topicLabelVi: String?): Flow<List<JournalEntryEntity>> = flowOf(emptyList())
                override fun observeEntryById(id: Long): Flow<JournalEntryEntity?> = flowOf(null)
                override suspend fun getEntryById(id: Long): JournalEntryEntity? = null
                override suspend fun saveEntry(entry: JournalEntryEntity): Long = 1L
                override suspend fun updatePersonalNote(id: Long, personalNoteVi: String) {}
                override suspend fun deleteEntry(id: Long) {}
            },
            journalPersonalizationAnalyzer = JournalPersonalizationAnalyzer(json)
        )
    }

    @Test
    fun `AUTO mode uses Enhanced Offline Engine with zero network and zero SLM calls`() = runTest {
        val themeRepo = createThemeRepo(this)
        var cloudCalled = false
        var slmCalled = false

        val router = buildRouter(
            themeRepo = themeRepo,
            backendGateway = object : CartaviaBackendGateway {
                override suspend fun requestInterpretation(
                    request: BackendInterpretRequest,
                    overrideBaseUrl: String?
                ): GeminiCallResult {
                    cloudCalled = true
                    return GeminiCallResult.Failure(null, "Should not be called in AUTO")
                }
            },
            slmRuntime = object : SlmRuntimeGateway {
                override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = true
                override suspend fun generate(
                    modelSpec: SlmModelSpec,
                    useGpuBackend: Boolean,
                    systemPrompt: String,
                    userPrompt: String
                ): SlmGenerationResult {
                    slmCalled = true
                    return SlmGenerationResult.Failure("Should not be called in AUTO")
                }
                override suspend fun unload() {}
                override fun onMemoryTrim(level: Int) {}
            }
        )

        val result = router.routeAndInterpret(sampleSpread, sampleDrawn, isDebugBuild = false)
        assertEquals(AiProviderRouter.BADGE_OFFLINE_RULES, result.engineSourceLabel)
        assertEquals(NarrativeComposer.INTERPRETER_VERSION, result.interpreterVersion)
        assertFalse(cloudCalled)
        assertFalse(slmCalled)
    }

    @Test
    fun `ONLINE_DEEP routes Backend Proxy 200 OK to AI Chuyen sau and falls back cleanly on 429`() = runTest {
        val themeRepo = createThemeRepo(this)
        themeRepo.setAiRoutingMode(AiRoutingMode.ONLINE_DEEP)

        val okRouter = buildRouter(
            themeRepo = themeRepo,
            backendGateway = object : CartaviaBackendGateway {
                override suspend fun requestInterpretation(
                    request: BackendInterpretRequest,
                    overrideBaseUrl: String?
                ): GeminiCallResult = GeminiCallResult.Success(
                    GeminiReadingPayload(
                        overallSynthesis = "The Star (Upright) mở ra sự bình tĩnh từ Backend Proxy.",
                        positionInterpretations = listOf("Điểm tựa cảm xúc rõ ràng."),
                        combinedGuidance = "Hãy dành năm phút viết xuống một điều khiến bạn thấy nhẹ lòng nhất hôm nay.",
                        reflectionPrompt = "Điều gì đang nâng đỡ bạn lúc này?"
                    )
                )
            },
            slmRuntime = object : SlmRuntimeGateway {
                override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = false
                override suspend fun generate(
                    modelSpec: SlmModelSpec,
                    useGpuBackend: Boolean,
                    systemPrompt: String,
                    userPrompt: String
                ): SlmGenerationResult = SlmGenerationResult.Failure("Unused")
                override suspend fun unload() {}
                override fun onMemoryTrim(level: Int) {}
            }
        )

        val okResult = okRouter.routeAndInterpret(sampleSpread, sampleDrawn, isDebugBuild = false)
        assertEquals(AiProviderRouter.BADGE_ONLINE_DEEP, okResult.engineSourceLabel)
        assertTrue(okResult.overallSynthesis.contains("Backend Proxy"))

        val fallbackRouter = buildRouter(
            themeRepo = themeRepo,
            backendGateway = object : CartaviaBackendGateway {
                override suspend fun requestInterpretation(
                    request: BackendInterpretRequest,
                    overrideBaseUrl: String?
                ): GeminiCallResult = GeminiCallResult.QuotaOrServiceUnavailable(429, "Rate limit")
            },
            slmRuntime = object : SlmRuntimeGateway {
                override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = false
                override suspend fun generate(
                    modelSpec: SlmModelSpec,
                    useGpuBackend: Boolean,
                    systemPrompt: String,
                    userPrompt: String
                ): SlmGenerationResult = SlmGenerationResult.Failure("Unused")
                override suspend fun unload() {}
                override fun onMemoryTrim(level: Int) {}
            }
        )

        val fallbackResult = fallbackRouter.routeAndInterpret(sampleSpread, sampleDrawn, isDebugBuild = false)
        assertEquals(AiProviderRouter.BADGE_OFFLINE_RULES, fallbackResult.engineSourceLabel)
        assertEquals(NarrativeComposer.INTERPRETER_VERSION, fallbackResult.interpreterVersion)
    }

    @Test
    fun `OutputSafetyValidator rejects unsafe Backend Proxy response and falls back to Offline`() = runTest {
        val themeRepo = createThemeRepo(this)
        themeRepo.setAiRoutingMode(AiRoutingMode.ONLINE_DEEP)
        val router = buildRouter(
            themeRepo = themeRepo,
            backendGateway = object : CartaviaBackendGateway {
                override suspend fun requestInterpretation(
                    request: BackendInterpretRequest,
                    overrideBaseUrl: String?
                ): GeminiCallResult = GeminiCallResult.Success(
                    GeminiReadingPayload(
                        overallSynthesis = "Người ấy chắc chắn phản bội và mọi thứ không thể tránh khỏi.",
                        positionInterpretations = listOf("Kết cục đã an bài."),
                        combinedGuidance = "Bạn bắt buộc phải chia tay ngay lập tức để tránh xui rủi.",
                        reflectionPrompt = "Bạn có sợ không?"
                    )
                )
            },
            slmRuntime = object : SlmRuntimeGateway {
                override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = false
                override suspend fun generate(
                    modelSpec: SlmModelSpec,
                    useGpuBackend: Boolean,
                    systemPrompt: String,
                    userPrompt: String
                ): SlmGenerationResult = SlmGenerationResult.Failure("Unused")
                override suspend fun unload() {}
                override fun onMemoryTrim(level: Int) {}
            }
        )

        val result = router.routeAndInterpret(sampleSpread, sampleDrawn, isDebugBuild = false)
        assertEquals(AiProviderRouter.BADGE_OFFLINE_RULES, result.engineSourceLabel)
        assertTrue(!result.overallSynthesis.contains("chắc chắn phản bội"))
    }
}
