package com.cartavia.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DualThemeVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun captureWarmObsidianDarkTheme() {
        captureSpread(darkTheme = true, fileName = "DualTheme_Dark_WarmObsidian_3Card.png")
    }

    @Test
    fun captureFlorentineVellumLightTheme() {
        captureSpread(darkTheme = false, fileName = "DualTheme_Light_FlorentineVellum_3Card.png")
    }

    private fun captureSpread(darkTheme: Boolean, fileName: String) {
        RuntimeEnvironment.setQualifiers("w412dp-h915dp-420dpi")
        val spread = DefaultSpreadEngine().getSpread(SpreadType.THREE_CARD_FLOW)
        val draws = listOf(
            DrawnCard(sampleCard("major_03", 3, "III", "The Empress"), CardOrientation.UPRIGHT),
            DrawnCard(sampleCard("major_19", 19, "XIX", "The Sun"), CardOrientation.UPRIGHT),
            DrawnCard(sampleCard("major_13", 13, "XIII", "Death"), CardOrientation.REVERSED)
        )
        var rootView: View? = null

        composeRule.setContent {
            rootView = LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(density = 420f / 160f, fontScale = 1f)) {
                CartaviaTheme(darkTheme = darkTheme) {
                    CardRevealContent(
                        draws = draws,
                        positions = spread.positions,
                        revealedSlotIndices = setOf(0, 1, 2),
                        areAllCardsRevealed = true,
                        reduceMotion = true,
                        onRevealSlot = {},
                        onRevealAll = {},
                        onViewResult = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val view = checkNotNull(rootView)
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1),
            view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        view.draw(AndroidCanvas(bitmap))

        val outDir = if (File("build").exists() || File("src/main/AndroidManifest.xml").exists()) {
            File("build/reports/ui-audit/screenshots")
        } else {
            File("app/build/reports/ui-audit/screenshots")
        }.apply { mkdirs() }

        FileOutputStream(File(outDir, fileName)).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
    }

    private fun sampleCard(id: String, number: Int, roman: String, nameEn: String): TarotCard = TarotCard(
        id = id,
        cardNumber = number,
        romanNumeral = roman,
        nameEn = nameEn,
        nameVi = nameEn,
        arcana = Arcana.MAJOR,
        suit = Suit.NONE,
        element = "AIR",
        imagePath = "tarot/full/$id.webp",
        thumbnailPath = "tarot/thumbnails/$id.webp",
        valence = CardValence(0.6f, -0.3f),
        keywords = CardKeywords(listOf("Insight"), listOf("Pause")),
        symbolism = "Symbolism",
        upright = CardMeaningSet("G", "L", "C", "A", "P"),
        reversed = CardMeaningSet("G", "L", "C", "A", "P")
    )
}
