package com.cartavia.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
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
import org.junit.AfterClass
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SpreadLayoutVerificationTest(
    private val profile: DeviceProfile,
    private val spreadCount: Int
) {
    data class DeviceProfile(
        val name: String,
        val category: String,
        val widthDp: Int,
        val heightDp: Int,
        val dpi: Int,
        val fontScale: Float = 1.0f
    )

    data class AuditRecord(
        val profile: DeviceProfile,
        val spreadCount: Int,
        val screenshotRelPath: String,
        val passed: Boolean,
        val summary: String
    )

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun verifySpreadLayoutAndCaptureScreenshot() {
        RuntimeEnvironment.setQualifiers("w${profile.widthDp}dp-h${profile.heightDp}dp-${profile.dpi}dpi")

        val spreadEngine = DefaultSpreadEngine()
        val spread = when (spreadCount) {
            1 -> spreadEngine.getSpread(SpreadType.DAILY_REFLECTION)
            3 -> spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW)
            else -> spreadEngine.getSpread(SpreadType.FIVE_CARD_CROSS)
        }
        val draws = stressTestCards.take(spreadCount)
        val revealedIndices = (0 until spreadCount).toSet()
        var rootView: View? = null

        composeRule.setContent {
            rootView = LocalView.current
            val customDensity = Density(
                density = profile.dpi / 160f,
                fontScale = profile.fontScale
            )
            CompositionLocalProvider(LocalDensity provides customDensity) {
                CartaviaTheme(darkTheme = true) {
                    CardRevealContent(
                        draws = draws,
                        positions = spread.positions,
                        revealedSlotIndices = revealedIndices,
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

        val rootBounds = composeRule.onRoot().getUnclippedBoundsInRoot()
        val viewportRect = Rect(
            left = 0f,
            top = 0f,
            right = profile.widthDp.toFloat(),
            bottom = profile.heightDp.toFloat()
        )

        val borderRects = mutableListOf<Rect>()
        val metricNotes = mutableListOf<String>()
        var allPassed = true

        try {
            for (i in 0 until spreadCount) {
                val borderNode = composeRule.onNodeWithTag("tag_outer_gold_border_$i", useUnmergedTree = true)
                val archNode = composeRule.onNodeWithTag("tag_card_arch_$i", useUnmergedTree = true)
                val dividerNode = composeRule.onNodeWithTag("tag_gold_divider_$i", useUnmergedTree = true)
                val romanNode = composeRule.onNodeWithTag("tag_roman_numeral_$i", useUnmergedTree = true)
                val titleNode = composeRule.onNodeWithTag("tag_card_title_$i", useUnmergedTree = true)
                val slotLabelNode = composeRule.onNodeWithTag("tag_slot_label_$i", useUnmergedTree = true)

                archNode.assertExists()
                romanNode.assertExists()
                slotLabelNode.assertExists()

                val border = borderNode.getUnclippedBoundsInRoot()
                val divider = dividerNode.getUnclippedBoundsInRoot()
                val title = titleNode.getUnclippedBoundsInRoot()

                assertTrue(
                    "${profile.name} ${spreadCount}-card slot $i: title.top (${title.top}) < divider.bottom (${divider.bottom})",
                    title.top >= divider.bottom - 0.5.dp
                )
                assertTrue(
                    "${profile.name} ${spreadCount}-card slot $i: title.bottom (${title.bottom}) > border.bottom (${border.bottom})",
                    title.bottom <= border.bottom + 0.5.dp
                )
                assertTrue(
                    "${profile.name} ${spreadCount}-card slot $i: title.left (${title.left}) < border.left (${border.left})",
                    title.left >= border.left - 0.5.dp
                )
                assertTrue(
                    "${profile.name} ${spreadCount}-card slot $i: title.right (${title.right}) > border.right (${border.right})",
                    title.right <= border.right + 0.5.dp
                )

                val borderRect = Rect(
                    left = border.left.value,
                    top = border.top.value,
                    right = border.right.value,
                    bottom = border.bottom.value
                )
                assertTrue(
                    "${profile.name} ${spreadCount}-card slot $i outside viewport: $borderRect vs $viewportRect",
                    borderRect.left >= -1f && borderRect.right <= viewportRect.right + 1f
                )
                borderRects.add(borderRect)
                metricNotes.add("Slot $i: ${(borderRect.width).toInt()}x${(borderRect.height).toInt()}dp")
            }

            for (i in borderRects.indices) {
                for (j in i + 1 until borderRects.size) {
                    assertFalse(
                        "${profile.name} ${spreadCount}-card overlap between slot $i and $j",
                        borderRects[i].overlaps(borderRects[j])
                    )
                }
            }
        } catch (t: Throwable) {
            allPassed = false
            throw t
        } finally {
            val outDir = resolveAuditDir()
            val screenshotsDir = File(outDir, "screenshots").apply { mkdirs() }
            val fileName = "${profile.name}_${spreadCount}Card.png"
            val outFile = File(screenshotsDir, fileName)

            val view = checkNotNull(rootView) { "Root view was not captured" }
            val bmpWidth = view.width.coerceAtLeast(1)
            val bmpHeight = view.height.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bitmap)
            view.draw(canvas)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }

            auditRecords.add(
                AuditRecord(
                    profile = profile,
                    spreadCount = spreadCount,
                    screenshotRelPath = "screenshots/$fileName",
                    passed = allPassed,
                    summary = "${metricNotes.joinToString(" | ")} (root ${(rootBounds.right - rootBounds.left).value.toInt()}x${(rootBounds.bottom - rootBounds.top).value.toInt()}dp)"
                )
            )
        }
    }

    companion object {
        private val auditRecords = mutableListOf<AuditRecord>()

        private val stressTestCards: List<DrawnCard> = listOf(
            DrawnCard(
                card = dummyMajor("major_02", 2, "II", "The High Priestess"),
                orientation = CardOrientation.UPRIGHT
            ),
            DrawnCard(
                card = dummyMajor("major_10", 10, "X", "Wheel of Fortune"),
                orientation = CardOrientation.REVERSED
            ),
            DrawnCard(
                card = dummyMajor("major_12", 12, "XII", "The Hanged Man"),
                orientation = CardOrientation.UPRIGHT
            ),
            DrawnCard(
                card = dummyMajor("major_18", 18, "XVIII", "The Moon"),
                orientation = CardOrientation.REVERSED
            ),
            DrawnCard(
                card = dummyMajor("major_20", 20, "XX", "Judgement"),
                orientation = CardOrientation.UPRIGHT
            )
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}Card")
        fun data(): Collection<Array<Any>> {
            val profiles = listOf(
                DeviceProfile("Phone_Compact", "Smartphone", 360, 800, 420, 1.0f),
                DeviceProfile("Phone_Standard", "Smartphone", 360, 812, 440, 1.0f),
                DeviceProfile("Phone_Tall_Narrow", "Smartphone", 340, 840, 420, 1.0f),
                DeviceProfile("Phone_Large", "Smartphone", 412, 915, 420, 1.0f),
                DeviceProfile("Phone_LargeFont_Accessibility", "Smartphone", 360, 800, 420, 1.3f),
                DeviceProfile("Tablet_8Inch_Portrait", "Tablet", 600, 960, 240, 1.0f),
                DeviceProfile("Tablet_10Inch_Portrait", "Tablet", 800, 1280, 240, 1.0f),
                DeviceProfile("Tablet_11Inch_Landscape", "Tablet", 1200, 750, 280, 1.0f),
                DeviceProfile("Tablet_12Inch_Landscape", "Tablet", 1366, 1024, 264, 1.0f),
                DeviceProfile("Tablet_SplitScreen_Pane", "Tablet", 540, 960, 240, 1.0f)
            )
            val spreads = listOf(1, 3, 5)
            return profiles.flatMap { p -> spreads.map { s -> arrayOf<Any>(p, s) } }
        }

        private fun resolveAuditDir(): File {
            val appBuild = File("build")
            return if (appBuild.exists() || File("src/main/AndroidManifest.xml").exists()) {
                File("build/reports/ui-audit")
            } else {
                File("app/build/reports/ui-audit")
            }
        }

        @JvmStatic
        @AfterClass
        fun generateHtmlReport() {
            val outDir = resolveAuditDir().apply { mkdirs() }
            val htmlFile = File(outDir, "index.html")
            val passedCount = auditRecords.count { it.passed }
            val totalCount = auditRecords.size

            val sb = StringBuilder()
            sb.append(
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>CARTAVIA · Multi-Device UI Audit Gallery</title>
                  <style>
                    :root {
                      --nero: #252522;
                      --nero-soft: #302F2A;
                      --ivory: #F5F0E6;
                      --gold: #B18A4A;
                      --gold-light: #D0B77D;
                      --bordeaux: #702F3B;
                      --olive: #747B65;
                      --divider: #45433D;
                    }
                    body {
                      margin: 0;
                      padding: 32px;
                      background: var(--nero);
                      color: var(--ivory);
                      font-family: 'Segoe UI', system-ui, sans-serif;
                    }
                    h1, h2 { font-family: Georgia, serif; font-weight: 500; letter-spacing: 1px; }
                    .header {
                      border-bottom: 1px solid var(--gold);
                      padding-bottom: 16px;
                      margin-bottom: 28px;
                      display: flex;
                      justify-content: space-between;
                      align-items: baseline;
                      flex-wrap: wrap;
                      gap: 12px;
                    }
                    .badge {
                      background: var(--bordeaux);
                      border: 1px solid var(--gold);
                      color: var(--ivory);
                      padding: 6px 14px;
                      border-radius: 4px;
                      font-size: 13px;
                      letter-spacing: 1px;
                    }
                    .section-title {
                      color: var(--gold-light);
                      margin: 32px 0 16px;
                      padding-bottom: 8px;
                      border-bottom: 1px solid var(--divider);
                    }
                    .grid {
                      display: grid;
                      grid-template-columns: repeat(auto-fill, minmax(290px, 1fr));
                      gap: 20px;
                    }
                    .card {
                      background: var(--nero-soft);
                      border: 1px solid var(--divider);
                      border-radius: 8px;
                      padding: 14px;
                      display: flex;
                      flex-direction: column;
                      gap: 10px;
                    }
                    .card-head {
                      display: flex;
                      justify-content: space-between;
                      align-items: center;
                      font-size: 13px;
                    }
                    .status-pass { color: #9BB89F; font-weight: 600; }
                    .status-fail { color: #E57373; font-weight: 600; }
                    .meta { font-size: 12px; color: #AFA496; }
                    img {
                      width: 100%;
                      max-height: 440px;
                      object-fit: contain;
                      border: 1px solid var(--divider);
                      border-radius: 4px;
                      background: #1A1A18;
                    }
                  </style>
                </head>
                <body>
                  <div class="header">
                    <div>
                      <h1>CARTAVIA · Multi-Device UI Audit Gallery</h1>
                      <div class="meta">5 Smartphones × 5 Tablets × 1 / 3 / 5-Card Spreads (Cormorant Garamond + Antique Gold Bounds)</div>
                    </div>
                    <div class="badge">PASSED: $passedCount / $totalCount</div>
                  </div>
                """.trimIndent()
            )

            for (category in listOf("Smartphone", "Tablet")) {
                sb.append("<h2 class=\"section-title\">$category Profiles</h2>\n<div class=\"grid\">\n")
                auditRecords
                    .filter { it.profile.category == category }
                    .sortedWith(compareBy({ it.profile.name }, { it.spreadCount }))
                    .forEach { rec ->
                        val statusClass = if (rec.passed) "status-pass" else "status-fail"
                        val statusText = if (rec.passed) "PASS" else "FAIL"
                        sb.append(
                            """
                            <div class="card">
                              <div class="card-head">
                                <strong>${rec.profile.name} · ${rec.spreadCount}-Card</strong>
                                <span class="$statusClass">$statusText</span>
                              </div>
                              <div class="meta">${rec.profile.widthDp}×${rec.profile.heightDp}dp @ ${rec.profile.dpi}dpi (fontScale=${rec.profile.fontScale})</div>
                              <img src="${rec.screenshotRelPath}" alt="${rec.profile.name} ${rec.spreadCount}-Card" loading="lazy" />
                              <div class="meta">${rec.summary}</div>
                            </div>
                            """.trimIndent()
                        )
                    }
                sb.append("</div>\n")
            }

            sb.append("</body></html>\n")
            htmlFile.writeText(sb.toString(), Charsets.UTF_8)
        }

        private fun dummyMajor(
            id: String,
            number: Int,
            roman: String,
            nameEn: String
        ): TarotCard = TarotCard(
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
}
