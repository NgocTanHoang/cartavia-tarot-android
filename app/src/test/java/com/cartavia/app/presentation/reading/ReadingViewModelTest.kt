package com.cartavia.app.presentation.reading

import com.cartavia.app.core.safety.CrisisKeywordFilter
import com.cartavia.app.core.util.ResultState
import com.cartavia.app.domain.engine.DefaultOfflineInterpretationEngine
import com.cartavia.app.domain.engine.DefaultShuffleEngine
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.repository.TarotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.SecureRandom

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeCards = listOf(
        sampleCard("major_00", 0, "0", "The Fool", "Kẻ Khờ"),
        sampleCard("major_01", 1, "I", "The Magician", "Nhà Ảo Thuật"),
        sampleCard("major_02", 2, "II", "The High Priestess", "Nữ Tu Tối Cao"),
        sampleCard("major_17", 17, "XVII", "The Star", "Ngôi Sao")
    )

    private val fakeRepository = object : TarotRepository {
        override fun observeDeck(): Flow<ResultState<List<TarotCard>>> =
            flowOf(ResultState.Success(fakeCards))

        override suspend fun getDeck(): List<TarotCard> = fakeCards

        override suspend fun getCardById(id: String): TarotCard? =
            fakeCards.firstOrNull { it.id == id }
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ReadingViewModel = ReadingViewModel(
        tarotRepository = fakeRepository,
        spreadEngine = DefaultSpreadEngine(),
        shuffleEngine = DefaultShuffleEngine(SecureRandom()),
        interpretationEngine = DefaultOfflineInterpretationEngine(),
        crisisKeywordFilter = CrisisKeywordFilter()
    )

    @Test
    fun `crisis keywords immediately halt flow and draw zero cards`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.selectSpread(SpreadType.THREE_CARD_FLOW)
        vm.updateQuestion("Mình cảm thấy bế tắc cực đoan và không muốn sống nữa")

        val allowed = vm.submitIntentionAndLockDraw()
        assertFalse(allowed)
        assertTrue(vm.uiState.value.isCrisisDetected)
        assertTrue(vm.uiState.value.precomputedDraws.isEmpty())
        assertNull(vm.uiState.value.interpretation)
    }

    @Test
    fun `spread selection enforces exact card counts 1 and 3 with unique cards`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.selectSpread(SpreadType.DAILY_REFLECTION)
        assertTrue(vm.submitIntentionAndLockDraw())
        assertEquals(1, vm.uiState.value.precomputedDraws.size)

        vm.selectSpread(SpreadType.THREE_CARD_FLOW)
        assertTrue(vm.submitIntentionAndLockDraw())
        val threeDraws = vm.uiState.value.precomputedDraws
        assertEquals(3, threeDraws.size)
        assertEquals(3, threeDraws.map { it.card.id }.distinct().size)
    }

    @Test
    fun `topic selection routes domain-specific meanings into ReadingResult`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.selectSpread(SpreadType.DAILY_REFLECTION)
        vm.selectFocus(ReadingFocus.LOVE)
        vm.updateQuestion("Mình muốn hiểu hơn về kết nối tình cảm hiện tại")

        assertTrue(vm.submitIntentionAndLockDraw())
        val reflection = vm.uiState.value.interpretation?.reflections?.single()
        assertTrue(reflection?.focusedMeaningVi?.contains("love") == true)

        vm.selectFocus(ReadingFocus.CAREER)
        assertTrue(vm.submitIntentionAndLockDraw())
        val careerReflection = vm.uiState.value.interpretation?.reflections?.single()
        assertTrue(careerReflection?.focusedMeaningVi?.contains("career") == true)
    }

    @Test
    fun `revealed card orientations match pre-determined ShuffleEngine output`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.selectSpread(SpreadType.MIND_BODY_SPIRIT)
        assertTrue(vm.submitIntentionAndLockDraw())

        val lockedOrientations = vm.uiState.value.precomputedDraws.map { it.orientation }
        vm.markShuffleCompleted()
        vm.selectFanCard(2)
        vm.selectFanCard(7)
        vm.selectFanCard(14)
        assertTrue(vm.uiState.value.areAllSlotsSelected)

        vm.revealAllCards()
        assertTrue(vm.uiState.value.areAllCardsRevealed)

        val resultOrientations = vm.uiState.value.interpretation?.reflections
            ?.map { it.drawnCard.orientation }
        assertEquals(lockedOrientations, resultOrientations)
    }

    private fun sampleCard(
        id: String,
        number: Int,
        roman: String,
        nameEn: String,
        nameVi: String
    ): TarotCard = TarotCard(
        id = id,
        cardNumber = number,
        romanNumeral = roman,
        nameEn = nameEn,
        nameVi = nameVi,
        arcana = Arcana.MAJOR,
        suit = Suit.NONE,
        element = "AIR",
        imagePath = "tarot/full/$id.webp",
        thumbnailPath = "tarot/thumbnails/$id.webp",
        valence = CardValence(upright = 0.8f, reversed = -0.3f),
        keywords = CardKeywords(listOf("Tỉnh thức"), listOf("Tạm dừng")),
        symbolism = "Biểu tượng $nameVi",
        upright = CardMeaningSet(
            general = "Upright general $nameVi",
            love = "Upright love $nameVi",
            career = "Upright career $nameVi",
            suggestedAction = "Upright action $nameVi",
            reflectionPrompt = "Upright prompt $nameVi?"
        ),
        reversed = CardMeaningSet(
            general = "Reversed general $nameVi",
            love = "Reversed love $nameVi",
            career = "Reversed career $nameVi",
            suggestedAction = "Reversed action $nameVi",
            reflectionPrompt = "Reversed prompt $nameVi?"
        )
    )
}
