package com.cartavia.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.presentation.reading.CardRevealContent
import com.cartavia.app.presentation.safety.CrisisSupportScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UxAuditResponsiveVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleDrawnCards(): List<DrawnCard> = listOf(
        DrawnCard(
            card = TarotCard(
                id = "major_17",
                cardNumber = 17,
                romanNumeral = "XVII",
                nameEn = "The Star",
                nameVi = "Ngôi Sao",
                arcana = Arcana.MAJOR,
                suit = Suit.NONE,
                element = "Air",
                imagePath = "tarot/full/major_17.webp",
                thumbnailPath = "tarot/thumbnails/major_17.webp",
                valence = CardValence(0.8f, -0.2f),
                keywords = CardKeywords(listOf("Hy vọng"), listOf("Mất kết nối")),
                symbolism = "Ngôi sao",
                upright = CardMeaningSet("Hy vọng", "Tình cảm", "Sự nghiệp", "Gợi ý", "Câu hỏi"),
                reversed = CardMeaningSet("Chững lại", "Tình cảm", "Sự nghiệp", "Gợi ý", "Câu hỏi")
            ),
            orientation = CardOrientation.UPRIGHT
        )
    )

    private fun verifyCrisisAt(widthDp: Int, fontScale: Float, darkTheme: Boolean) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = fontScale)
            ) {
                CartaviaTheme(darkTheme = darkTheme) {
                    Box(modifier = Modifier.width(widthDp.dp)) {
                        CrisisSupportScreen(onReturnHome = {})
                    }
                }
            }
        }
        composeRule.onNodeWithText("Bạn không đơn độc lúc này").assertIsDisplayed()
    }

    @Test
    fun crisisScreen_320dp_font2x_dark() = verifyCrisisAt(320, 2.0f, true)

    @Test
    fun crisisScreen_360dp_font13x_light() = verifyCrisisAt(360, 1.3f, false)

    @Test
    fun crisisScreen_393dp_font15x_dark() = verifyCrisisAt(393, 1.5f, true)

    @Test
    fun crisisScreen_412dp_font1x_light() = verifyCrisisAt(412, 1.0f, false)

    @Test
    fun crisisScreen_600dp_font15x_dark() = verifyCrisisAt(600, 1.5f, true)

    @Test
    fun cardReveal_320dp_font2x_light() {
        val spread = DefaultSpreadEngine().getSpread(SpreadType.DAILY_REFLECTION)
        val drawn = sampleDrawnCards()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)
            ) {
                CartaviaTheme(darkTheme = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        CardRevealContent(
                            draws = drawn,
                            positions = spread.positions,
                            revealedSlotIndices = setOf(0),
                            areAllCardsRevealed = true,
                            reduceMotion = true,
                            onRevealSlot = {},
                            onRevealAll = {},
                            onViewResult = {}
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText("Xem luận giải").assertIsDisplayed()
    }
}
