package com.cartavia.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.Nero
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
class ReversedCardAlignmentVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun captureReversedAndUprightComparison() {
        RuntimeEnvironment.setQualifiers("w960dp-h720dp-240dpi")
        val cards = listOf(
            Triple("0", "The Fool", "tarot/full/major_00.webp"),
            Triple("I", "The Magician", "tarot/full/major_01.webp"),
            Triple("VII", "The Chariot", "tarot/full/major_07.webp"),
            Triple("XVII", "The Star", "tarot/full/major_17.webp")
        )

        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(density = 240f / 160f, fontScale = 1.0f)) {
                CartaviaTheme(darkTheme = true) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Nero) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("REVERSED (Alignment.BottomCenter + -4.dp shift + Ivory Arch)", color = Ivory)
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                cards.forEachIndexed { idx, (roman, title, path) ->
                                    TarotCardFrame(
                                        romanNumeral = roman,
                                        titleEn = title,
                                        assetPath = path,
                                        isReversed = true,
                                        useThumbnailBudget = false,
                                        slotIndex = idx,
                                        modifier = Modifier.width(180.dp)
                                    )
                                }
                            }
                            Text("UPRIGHT (Alignment.TopCenter + Ivory Arch)", color = Ivory)
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                cards.forEachIndexed { idx, (roman, title, path) ->
                                    TarotCardFrame(
                                        romanNumeral = roman,
                                        titleEn = title,
                                        assetPath = path,
                                        isReversed = false,
                                        useThumbnailBudget = false,
                                        slotIndex = idx + 10,
                                        modifier = Modifier.width(180.dp)
                                    )
                                }
                            }
                        }
                    }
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

        FileOutputStream(File(outDir, "Reversed_Alignment_Audit.png")).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
    }
}
