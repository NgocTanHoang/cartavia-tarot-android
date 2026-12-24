package com.cartavia.app.domain.engine

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.core.util.ResultState
import com.cartavia.app.data.remote.GeminiCallResult
import com.cartavia.app.data.remote.GeminiGateway
import com.cartavia.app.data.remote.GeminiReadingPayload
import com.cartavia.app.data.remote.ModelQuotaTracker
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
import com.cartavia.app.domain.repository.JournalRepository
import com.cartavia.app.domain.repository.TarotRepository
import com.cartavia.app.domain.safety.SafetyValidator
import com.cartavia.app.presentation.reading.ReadingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.SecureRandom

@OptIn(ExperimentalCoroutinesApi::class)
class ResilientReadingInterpreterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createThemeRepo(scope: TestScope): ThemePreferencesRepository {
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb") }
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
        keywords = CardKeywords(listOf("Hy vọng", "Tĩnh tại"), listOf("Chùng xuống")),
        symbolism = "Ánh sao dịu nhẹ",
        upright = CardMeaningSet(
            general = "Ánh sáng hy vọng mở ra.",
            love = "Kết nối chân thành.",
            career = "Định hướng sáng rõ.",
            suggestedAction = "Hãy dành năm phút hít thở sâu và ghi lại một điều bạn trân trọng nhất trong ngày hôm nay.",
            reflectionPrompt = "Điều gì đang khơi lại niềm tin bên trong bạn?"
        ),
        reversed = CardMeaningSet(
            general = "Cần nghỉ ngơi để hồi phục.",
            love = "Lắng nghe cảm xúc nhẹ nhàng hơn.",
            career = "Tạm chậm lại để rà soát.",
            suggestedAction = "Hãy cho phép bản thân nghỉ ngơi sớm hơn một chút và tránh tự tạo thêm áp lực không cần thiết.",
            reflectionPrompt = "Bạn cần buông bớt kỳ vọng nào lúc này?"
        )
    )
    private val sampleDrawn = listOf(DrawnCard(sampleCard, CardOrientation.UPRIGHT))

    @Test
    fun `primary model Gemini 4 Hydrogen succeeds on 200 OK valid JSON`() = runTest {
        val themeRepo = createThemeRepo(this)
        val calledModels = mutableListOf<String>()
        val gateway = object : GeminiGateway {
            override suspend fun generateReading(
                modelId: String,
                apiKey: String,
                systemPrompt: String,
                userPrompt: String
            ): GeminiCallResult {
                calledModels += modelId
                return GeminiCallResult.Success(
                    GeminiReadingPayload(
                        overallSynthesis = "The Star (Upright) mở ra một khoảng lặng sáng rõ cho tâm trí.",
                        positionInterpretations = listOf("Ở vị trí trung tâm, lá bài gợi nhắc sự bình tĩnh."),
                        combinedGuidance = "Hãy dành mười phút buổi tối viết ra ba điều khiến bạn cảm thấy an yên và chọn một bước nhỏ thực tế cho ngày mai.",
                        reflectionPrompt = "Khoảnh khắc nào gần đây khiến bạn thấy lòng mình dịu lại?"
                    )
                )
            }
        }

        val interpreter = ResilientReadingInterpreter(
            offlineInterpreter = OfflineCompositionalInterpreter(),
            geminiGateway = gateway,
            quotaTracker = ModelQuotaTracker(),
            themePreferencesRepository = themeRepo,
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            defaultApiKey = "AIzaSyTestKey"
        )

        val result = interpreter.interpretAsync(
            spread = sampleSpread,
            drawnCards = sampleDrawn,
            focus = ReadingFocus.GENERAL,
            userQuestionVi = "Hôm nay mình nên giữ tâm thế gì?"
        )

        assertEquals(listOf("gemini-4-hydrogen"), calledModels)
        assertEquals("Gemini 4 Hydrogen", result.engineSourceLabel)
        assertTrue(result.overallSynthesis.contains("The Star (Upright)"))
        assertEquals("Ở vị trí trung tâm, lá bài gợi nhắc sự bình tĩnh.", result.reflections.first().focusedMeaningVi)
    }

    @Test
    fun `cascade falls back through 429 and 503 with 60s cooldown skipping exhausted models`() = runTest {
        val themeRepo = createThemeRepo(this)
        var nowMs = 1_000_000L
        val quotaTracker = ModelQuotaTracker(clock = { nowMs }, cooldownMillis = 60_000L)
        val attemptedModels = mutableListOf<String>()

        val gateway = object : GeminiGateway {
            override suspend fun generateReading(
                modelId: String,
                apiKey: String,
                systemPrompt: String,
                userPrompt: String
            ): GeminiCallResult {
                attemptedModels += modelId
                return when (modelId) {
                    "gemini-4-hydrogen" -> GeminiCallResult.QuotaOrServiceUnavailable(429, "Rate limit")
                    "gemini-3.8-flash" -> GeminiCallResult.QuotaOrServiceUnavailable(503, "Overloaded")
                    "gemini-3.6-flash" -> GeminiCallResult.Success(
                        GeminiReadingPayload(
                            overallSynthesis = "Luận giải từ tầng dự phòng Gemini 3.6 Flash.",
                            positionInterpretations = listOf("Góc nhìn cân bằng và điềm tĩnh."),
                            combinedGuidance = "Hãy hít thở chậm trong ba nhịp và ưu tiên hoàn thành một việc nhỏ gọn nhất trước khi nghỉ ngơi.",
                            reflectionPrompt = "Điều gì đang cần sự kiên nhẫn của bạn?"
                        )
                    )
                    else -> GeminiCallResult.Failure(500, "Unexpected")
                }
            }
        }

        val interpreter = ResilientReadingInterpreter(
            offlineInterpreter = OfflineCompositionalInterpreter(),
            geminiGateway = gateway,
            quotaTracker = quotaTracker,
            themePreferencesRepository = themeRepo,
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            defaultApiKey = "AIzaSyTestKey"
        )

        val first = interpreter.interpretAsync(sampleSpread, sampleDrawn)
        assertEquals(listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash"), attemptedModels)
        assertEquals("Gemini 3.6 Flash", first.engineSourceLabel)

        // Second call within 60s must skip gemini-4-hydrogen and gemini-3.8-flash directly
        attemptedModels.clear()
        nowMs += 15_000L
        val second = interpreter.interpretAsync(sampleSpread, sampleDrawn)
        assertEquals(listOf("gemini-3.6-flash"), attemptedModels)
        assertEquals("Gemini 3.6 Flash", second.engineSourceLabel)
    }

    @Test
    fun `gracefully falls back to OfflineCompositionalInterpreter when all models fail or key is empty`() = runTest {
        val themeRepo = createThemeRepo(this)
        val failingGateway = object : GeminiGateway {
            override suspend fun generateReading(
                modelId: String,
                apiKey: String,
                systemPrompt: String,
                userPrompt: String
            ): GeminiCallResult = GeminiCallResult.Failure(null, "No internet")
        }

        val interpreterAllFail = ResilientReadingInterpreter(
            offlineInterpreter = OfflineCompositionalInterpreter(),
            geminiGateway = failingGateway,
            quotaTracker = ModelQuotaTracker(),
            themePreferencesRepository = themeRepo,
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            defaultApiKey = "AIzaSyTestKey"
        )

        val failFallback = interpreterAllFail.interpretAsync(sampleSpread, sampleDrawn)
        assertEquals(ReadingInterpretation.OFFLINE_SOURCE_LABEL, failFallback.engineSourceLabel)
        assertTrue(failFallback.overallSynthesis.isNotBlank())

        var gatewayCalls = 0
        val countingGateway = object : GeminiGateway {
            override suspend fun generateReading(
                modelId: String,
                apiKey: String,
                systemPrompt: String,
                userPrompt: String
            ): GeminiCallResult {
                gatewayCalls++
                return GeminiCallResult.Failure(401, "Unauthorized")
            }
        }
        val interpreterNoKey = ResilientReadingInterpreter(
            offlineInterpreter = OfflineCompositionalInterpreter(),
            geminiGateway = countingGateway,
            quotaTracker = ModelQuotaTracker(),
            themePreferencesRepository = themeRepo,
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            defaultApiKey = ""
        )
        val noKeyFallback = interpreterNoKey.interpretAsync(sampleSpread, sampleDrawn)
        assertEquals(0, gatewayCalls)
        assertEquals(ReadingInterpretation.OFFLINE_SOURCE_LABEL, noKeyFallback.engineSourceLabel)
    }

    @Test
    fun `CrisisKeywordFilter intercepts crisis text before ResilientReadingInterpreter calls Gemini`() = runTest {
        val themeRepo = createThemeRepo(this)
        var gatewayCalls = 0
        val spyGateway = object : GeminiGateway {
            override suspend fun generateReading(
                modelId: String,
                apiKey: String,
                systemPrompt: String,
                userPrompt: String
            ): GeminiCallResult {
                gatewayCalls++
                return GeminiCallResult.Failure(500, "Should never be called")
            }
        }
        val resilient = ResilientReadingInterpreter(
            offlineInterpreter = OfflineCompositionalInterpreter(),
            geminiGateway = spyGateway,
            quotaTracker = ModelQuotaTracker(),
            themePreferencesRepository = themeRepo,
            safetyValidator = SafetyValidator(CrisisKeywordFilter()),
            defaultApiKey = "AIzaSyTestKey"
        )
        val fakeTarotRepo = object : TarotRepository {
            override fun observeDeck(): Flow<ResultState<List<TarotCard>>> = flowOf(ResultState.Success(listOf(sampleCard)))
            override suspend fun getDeck(): List<TarotCard> = listOf(sampleCard)
            override suspend fun getCardById(id: String): TarotCard? = sampleCard
        }
        val fakeJournalRepo = object : JournalRepository {
            override fun observeEntries(topicLabelVi: String?): Flow<List<JournalEntryEntity>> = flowOf(emptyList())
            override fun observeEntryById(id: Long): Flow<JournalEntryEntity?> = flowOf(null)
            override suspend fun getEntryById(id: Long): JournalEntryEntity? = null
            override suspend fun saveEntry(entry: JournalEntryEntity): Long = 1L
            override suspend fun updatePersonalNote(id: Long, personalNoteVi: String) {}
            override suspend fun deleteEntry(id: Long) {}
        }

        val vm = ReadingViewModel(
            tarotRepository = fakeTarotRepo,
            journalRepository = fakeJournalRepo,
            spreadEngine = DefaultSpreadEngine(),
            shuffleEngine = DefaultShuffleEngine(SecureRandom()),
            interpretationEngine = resilient,
            crisisKeywordFilter = CrisisKeywordFilter()
        )
        advanceUntilIdle()

        vm.updateQuestion("Mình không muốn sống nữa, mọi thứ quá bế tắc")
        val allowed = vm.submitIntentionAndLockDraw()
        advanceUntilIdle()

        assertFalse(allowed)
        assertTrue(vm.uiState.value.isCrisisDetected)
        assertEquals(0, gatewayCalls)
    }
}
