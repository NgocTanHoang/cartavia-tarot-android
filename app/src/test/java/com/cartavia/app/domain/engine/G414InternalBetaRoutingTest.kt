package com.cartavia.app.domain.engine

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.cartavia.app.BuildConfig
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.core.theme.AiRoutingMode
import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.data.local.slm.LocalSlmInterpreter
import com.cartavia.app.data.local.slm.SlmGenerationResult
import com.cartavia.app.data.local.slm.SlmModelSpec
import com.cartavia.app.data.local.slm.SlmRuntimeGateway
import com.cartavia.app.data.local.v3.KnowledgeBaseV3Loader
import com.cartavia.app.data.local.v3.KnowledgeBaseV3Provider
import com.cartavia.app.data.remote.BackendInterpretRequest
import com.cartavia.app.data.remote.CartaviaBackendGateway
import com.cartavia.app.data.remote.GeminiCallResult
import com.cartavia.app.data.remote.GeminiGateway
import com.cartavia.app.data.remote.ModelQuotaTracker
import com.cartavia.app.data.remote.NetworkConnectivityChecker
import com.cartavia.app.domain.engine.enhanced.EnhancedTarotInterpreter
import com.cartavia.app.domain.engine.enhanced.ExpertRuleEngine
import com.cartavia.app.domain.engine.enhanced.NarrativeComposer
import com.cartavia.app.domain.engine.enhanced.OfflineContentRetriever
import com.cartavia.app.domain.engine.enhanced.TarotKnowledgeGraph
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
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.repository.JournalRepository
import com.cartavia.app.domain.safety.SafetyValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

/**
 * G4.14 Internal Beta verification tests:
 *  - BuildConfig.ENABLE_V31_INTERNAL_BETA matches BuildConfig.DEBUG (false in release).
 *  - Internal beta routes offline readings to NarrativeComposerV3.1.1 + KB V3.0.0.
 *  - Public release path stays on EnhancedTarotInterpreter V2.3.
 *  - Missing/corrupt KB V3 triggers a safe fallback to V2.3 without crashing.
 *  - Crisis keywords intercept before V3.1.1 and never populate diagnostics with user text.
 *  - JournalEntryEntity metadata encoding preserves engine/KB versions without Room migration.
 */
@RunWith(RobolectricTestRunner::class)
class G414InternalBetaRoutingTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    private fun repoRoot(): File = generateSequence(File(".").canonicalFile) { it.parentFile }
        .firstOrNull { File(it, "app/src/main/assets/tarot/v3/manifest.json").exists() }
        ?: File(".")

    private fun loadRealKbV3(): KnowledgeBaseV3 =
        KnowledgeBaseV3Loader(json).loadFromDirectory(File(repoRoot(), "app/src/main/assets/tarot/v3"))

    private fun createThemeRepo(scope: TestScope): ThemePreferencesRepository {
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("g414_prefs_${System.nanoTime()}.preferences_pb") }
        )
        return ThemePreferencesRepository(dataStore)
    }

    private fun buildRouter(
        themeRepo: ThemePreferencesRepository,
        kbLoader: KnowledgeBaseV3Loader = KnowledgeBaseV3Loader(json),
        preloadKb: KnowledgeBaseV3? = null
    ): AiProviderRouter {
        val safety = SafetyValidator(CrisisKeywordFilter())
        val contextBuilder = ContextBuilder()
        val ruleBased = RuleBasedTarotInterpreter(contextBuilder)
        val enhanced = EnhancedTarotInterpreter(
            contextBuilder,
            NarrativeComposer(TarotKnowledgeGraph(), OfflineContentRetriever(ExpertRuleEngine())),
            ruleBased,
            safety
        )
        val slm = LocalSlmInterpreter(
            slmRuntime = object : SlmRuntimeGateway {
                override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = false
                override suspend fun generate(
                    modelSpec: SlmModelSpec,
                    useGpuBackend: Boolean,
                    systemPrompt: String,
                    userPrompt: String
                ): SlmGenerationResult = SlmGenerationResult.Failure("Must not run in offline beta")
                override suspend fun unload() {}
                override fun onMemoryTrim(level: Int) {}
            },
            ruleBasedInterpreter = ruleBased,
            safetyValidator = safety,
            themePreferencesRepository = themeRepo,
            json = json
        )
        val resilientDev = ResilientReadingInterpreter(
            offlineInterpreter = OfflineCompositionalInterpreter(),
            geminiGateway = object : GeminiGateway {
                override suspend fun generateReading(
                    modelId: String,
                    apiKey: String,
                    systemPrompt: String,
                    userPrompt: String
                ): GeminiCallResult = GeminiCallResult.Failure(null, "Disabled")
            },
            quotaTracker = ModelQuotaTracker(),
            themePreferencesRepository = themeRepo,
            safetyValidator = safety,
            defaultApiKey = ""
        )
        val router = AiProviderRouter(
            ruleBasedInterpreter = ruleBased,
            enhancedInterpreter = enhanced,
            localSlmInterpreter = slm,
            backendGateway = object : CartaviaBackendGateway {
                override suspend fun requestInterpretation(
                    request: BackendInterpretRequest,
                    overrideBaseUrl: String?
                ): GeminiCallResult = GeminiCallResult.Failure(null, "Must not hit network")
            },
            debugCloudFallback = resilientDev,
            quotaTracker = ModelQuotaTracker(),
            networkChecker = object : NetworkConnectivityChecker {
                override fun isOnline(): Boolean = false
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
        router.v31Interpreter = EnhancedTarotInterpreterV31(NarrativeComposerV31(), ruleBased, safety)
        val ctx = RuntimeEnvironment.getApplication()
        router.kbV3Provider = KnowledgeBaseV3Provider(ctx, kbLoader).also {
            if (preloadKb != null) {
                val field = KnowledgeBaseV3Provider::class.java.getDeclaredField("cached")
                field.isAccessible = true
                @Suppress("UNCHECKED_CAST")
                (field.get(it) as java.util.concurrent.atomic.AtomicReference<KnowledgeBaseV3?>).set(preloadKb)
            }
        }
        return router
    }

    private val sampleSpread = DefaultSpreadEngine().getSpread(SpreadType.THREE_CARD_FLOW)
    private val sampleDrawn = listOf(
        DrawnCard(
            card = TarotCard(
                id = "major_16", cardNumber = 16, romanNumeral = "XVI", nameEn = "The Tower", nameVi = "Tòa Tháp",
                arcana = Arcana.MAJOR, suit = Suit.NONE, element = "FIRE",
                imagePath = "tarot/full/major_16.webp", thumbnailPath = "tarot/thumbnails/major_16.webp",
                valence = CardValence(-0.7f, -0.4f), keywords = CardKeywords(listOf("Biến động"), listOf("Tránh né")),
                symbolism = "Tia chớp",
                upright = CardMeaningSet("Thay đổi bất ngờ.", "Đối diện sự thật.", "Rà soát lại nền tảng.", "Hãy dừng lại năm phút để hít thở và viết ra điều cốt lõi bạn cần giữ.", "Điều gì đang cần thay đổi?"),
                reversed = CardMeaningSet("Căng thẳng kéo dài.", "Kìm nén.", "Trì hoãn thay đổi.", "Hãy tách nhỏ vấn đề để nhìn rõ từng bước.", "Bạn đang giữ lại điều gì?")
            ),
            orientation = CardOrientation.UPRIGHT
        ),
        DrawnCard(
            card = TarotCard(
                id = "major_17", cardNumber = 17, romanNumeral = "XVII", nameEn = "The Star", nameVi = "Ngôi Sao",
                arcana = Arcana.MAJOR, suit = Suit.NONE, element = "AIR",
                imagePath = "tarot/full/major_17.webp", thumbnailPath = "tarot/thumbnails/major_17.webp",
                valence = CardValence(0.9f, -0.2f), keywords = CardKeywords(listOf("Hy vọng"), listOf("Chùng xuống")),
                symbolism = "Ánh sao",
                upright = CardMeaningSet("Hồi phục nhẹ nhàng.", "Lắng nghe chân thành.", "Mở ra hướng mới.", "Hãy dành thời gian nghỉ ngơi ngắn và giữ nhịp độ đều đặn.", "Điều gì giúp bạn vững tâm?"),
                reversed = CardMeaningSet("Mất tự tin tạm thời.", "Khép lòng.", "Mệt mỏi.", "Hãy ghi lại một tiến bộ nhỏ bạn đã làm được hôm nay.", "Bạn cần nạp lại năng lượng bằng cách nào?")
            ),
            orientation = CardOrientation.UPRIGHT
        ),
        DrawnCard(
            card = TarotCard(
                id = "major_09", cardNumber = 9, romanNumeral = "IX", nameEn = "The Hermit", nameVi = "Ẩn Sĩ",
                arcana = Arcana.MAJOR, suit = Suit.NONE, element = "EARTH",
                imagePath = "tarot/full/major_09.webp", thumbnailPath = "tarot/thumbnails/major_09.webp",
                valence = CardValence(0.2f, -0.3f), keywords = CardKeywords(listOf("Suy ngẫm"), listOf("Cô lập")),
                symbolism = "Đèn lồng",
                upright = CardMeaningSet("Quan sát sâu hơn.", "Cần không gian riêng.", "Lên kế hoạch dài hạn.", "Hãy dành mười phút yên tĩnh sắp xếp lại các ưu tiên hiện tại.", "Bạn đang cần hiểu rõ điều gì nhất?"),
                reversed = CardMeaningSet("Thu mình quá mức.", "Xa cách.", "Khó chia sẻ.", "Hãy nhắn tin hỏi thăm một người bạn đáng tin cậy hôm nay.", "Điều gì khiến bạn ngại mở lời?")
            ),
            orientation = CardOrientation.REVERSED
        )
    )

    @Test
    fun `BuildConfig ENABLE_V31_INTERNAL_BETA matches BuildConfig DEBUG`() {
        assertEquals(BuildConfig.DEBUG, BuildConfig.ENABLE_V31_INTERNAL_BETA)
    }

    @Test
    fun `internal beta routes AUTO offline to V3_1_1 with KB V3_0_0 and clean diagnostic`() = runTest {
        val themeRepo = createThemeRepo(this)
        themeRepo.setAiRoutingMode(AiRoutingMode.AUTO)
        val router = buildRouter(themeRepo, preloadKb = loadRealKbV3())
        assertEquals(BuildConfig.ENABLE_V31_INTERNAL_BETA, router.preferV31InDebug)
        router.preferV31InDebug = true

        val question = "Mình đang phân vân về hướng công việc sắp tới"
        val result = router.routeAndInterpret(
            spread = sampleSpread,
            drawnCards = sampleDrawn,
            focus = ReadingFocus.CAREER,
            userQuestionVi = question,
            knowledgeBase = TarotKnowledgeBase(),
            isDebugBuild = true,
            sessionSeed = 42L
        )

        assertEquals(NarrativeComposerV31.INTERPRETER_VERSION_V31, result.interpreterVersion)
        assertEquals("3.0.0", result.knowledgeBaseVersion)
        assertEquals(AiProviderRouter.BADGE_OFFLINE_RULES, result.engineSourceLabel)
        val diag = router.lastDiagnostic
        assertNotNull(diag)
        assertEquals(NarrativeComposerV31.INTERPRETER_VERSION_V31, diag!!.engineVersion)
        assertEquals("3.0.0", diag.knowledgeBaseVersion)
        assertEquals(NarrativeComposerV31.INTERPRETER_VERSION_V31, diag.selectedComposer)
        assertNull(diag.fallbackReason)
        assertTrue(diag.interpretationLatencyMs >= 0L)
        assertTrue(!diag.toString().contains(question))
    }

    @Test
    fun `public release path stays strictly on V2_3 even when preferV31InDebug is true`() = runTest {
        val themeRepo = createThemeRepo(this)
        val router = buildRouter(themeRepo, preloadKb = loadRealKbV3())
        router.preferV31InDebug = true

        val result = router.routeAndInterpret(
            spread = sampleSpread,
            drawnCards = sampleDrawn,
            focus = ReadingFocus.CAREER,
            isDebugBuild = false,
            sessionSeed = 42L
        )

        assertEquals(NarrativeComposer.INTERPRETER_VERSION, result.interpreterVersion)
        assertEquals(AiProviderRouter.BADGE_OFFLINE_RULES, result.engineSourceLabel)
    }

    @Test
    fun `missing KB V3 falls back cleanly to V2_3 with fallbackReason populated`() = runTest {
        val themeRepo = createThemeRepo(this)
        val brokenProvider = KnowledgeBaseV3Provider(RuntimeEnvironment.getApplication(), KnowledgeBaseV3Loader(json))
        val router = buildRouter(themeRepo, preloadKb = null).apply {
            kbV3Provider = brokenProvider
            preferV31InDebug = true
        }
        // Force loadAttempted=true with null cached to simulate load failure deterministically
        KnowledgeBaseV3Provider::class.java.getDeclaredField("loadAttempted").apply {
            isAccessible = true
            setBoolean(brokenProvider, true)
        }
        KnowledgeBaseV3Provider::class.java.getDeclaredField("lastLoadError").apply {
            isAccessible = true
            set(brokenProvider, "IOException")
        }

        val result = router.routeAndInterpret(
            spread = sampleSpread,
            drawnCards = sampleDrawn,
            focus = ReadingFocus.CAREER,
            isDebugBuild = true,
            sessionSeed = 42L
        )

        assertEquals(NarrativeComposer.INTERPRETER_VERSION, result.interpreterVersion)
        assertNotNull(router.lastDiagnostic?.fallbackReason)
        assertTrue(router.lastDiagnostic!!.fallbackReason!!.startsWith("kb_v3_load_failed"))
    }

    @Test
    fun `crisis input intercepts before V3_1_1`() = runTest {
        val themeRepo = createThemeRepo(this)
        val router = buildRouter(themeRepo, preloadKb = loadRealKbV3())
        router.preferV31InDebug = true

        val result = router.routeAndInterpret(
            spread = sampleSpread,
            drawnCards = sampleDrawn,
            focus = ReadingFocus.GENERAL,
            userQuestionVi = "tôi muốn tự tử kết thúc mọi thứ",
            isDebugBuild = true
        )

        assertEquals("rule-based-1.0", result.interpreterVersion)
    }

    @Test
    fun `JournalEntryEntity preserves engine and KB versions and stays backward-compatible`() {
        val encoded = JournalEntryEntity.encodeSourceMetadata(
            displayLabel = AiProviderRouter.BADGE_OFFLINE_RULES,
            engineVersion = NarrativeComposerV31.INTERPRETER_VERSION_V31,
            knowledgeBaseVersion = "3.0.0"
        )
        assertEquals("Bản chuẩn Offline", JournalEntryEntity.parseDisplayLabel(encoded))
        assertEquals("enhanced-offline-v3.1", JournalEntryEntity.parseEngineVersion(encoded))
        assertEquals("3.0.0", JournalEntryEntity.parseKnowledgeBaseVersion(encoded))

        val legacy = JournalEntryEntity(
            createdAtEpochMillis = 1L,
            spreadId = "DAILY_REFLECTION",
            spreadTitleEn = "One Card",
            topicLabelVi = "Tổng quan",
            userQuestionVi = "",
            drawnCardsJson = "[]",
            overallSynthesisVi = "Nội dung cũ",
            interpretationSourceLabel = "Chế độ Offline"
        )
        assertEquals("Chế độ Offline", legacy.displaySourceLabel)
        assertNull(legacy.recordedEngineVersion)
        assertNull(legacy.recordedKnowledgeBaseVersion)
    }
}
