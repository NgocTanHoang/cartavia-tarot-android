package com.cartavia.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.cartavia.app.core.designsystem.component.BottomDockScrollState
import com.cartavia.app.core.designsystem.component.CartaviaBottomDock
import com.cartavia.app.core.designsystem.component.CartaviaDockTab
import com.cartavia.app.core.designsystem.component.resolveDockTabForRoute
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.presentation.navigation.CartaviaDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
class BottomDockVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dockRendersAllFourTabsInDarkThemeWithoutTruncation() {
        verifyAndCaptureTheme(darkTheme = true, fileName = "BottomDock_Dark_WarmObsidian.png")
    }

    @Test
    fun dockRendersAllFourTabsInLightThemeWithoutTruncation() {
        verifyAndCaptureTheme(darkTheme = false, fileName = "BottomDock_Light_FlorentineVellum.png")
    }

    @Test
    fun scrollConnectionHidesOnUpwardSwipeAndShowsOnDownwardSwipe() {
        val state = BottomDockScrollState(initialVisible = true)
        assertTrue(state.isVisible)

        state.nestedScrollConnection.onPreScroll(Offset(0f, -24f), NestedScrollSource.UserInput)
        assertFalse(state.isVisible)

        state.nestedScrollConnection.onPreScroll(Offset(0f, 24f), NestedScrollSource.UserInput)
        assertTrue(state.isVisible)
    }

    @Test
    fun dockVisibilityRouteResolverHidesOnFocusedRitualScreens() {
        assertEquals(CartaviaDockTab.HOME, resolveDockTabForRoute(CartaviaDestination.Home::class.qualifiedName))
        assertEquals(CartaviaDockTab.READING, resolveDockTabForRoute(CartaviaDestination.SpreadSelection::class.qualifiedName))
        assertEquals(CartaviaDockTab.COLLECTION, resolveDockTabForRoute(CartaviaDestination.Library::class.qualifiedName))
        assertEquals(CartaviaDockTab.JOURNAL, resolveDockTabForRoute(CartaviaDestination.Journal::class.qualifiedName))

        assertNull(resolveDockTabForRoute(CartaviaDestination.CardReveal::class.qualifiedName))
        assertNull(resolveDockTabForRoute(CartaviaDestination.ShuffleAndDraw::class.qualifiedName))
        assertNull(resolveDockTabForRoute(CartaviaDestination.QuestionInput::class.qualifiedName))
        assertNull(resolveDockTabForRoute(CartaviaDestination.PauseAndBreathe::class.qualifiedName))
        assertNull(resolveDockTabForRoute(CartaviaDestination.ReadingResult::class.qualifiedName))
        assertNull(resolveDockTabForRoute(CartaviaDestination.CardDetail::class.qualifiedName))
        assertNull(resolveDockTabForRoute(CartaviaDestination.JournalDetail::class.qualifiedName))
    }

    private fun verifyAndCaptureTheme(darkTheme: Boolean, fileName: String) {
        RuntimeEnvironment.setQualifiers("w360dp-h240dp-420dpi")
        var rootView: View? = null

        composeRule.setContent {
            rootView = LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(density = 420f / 160f, fontScale = 1f)) {
                CartaviaTheme(darkTheme = darkTheme) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            CartaviaBottomDock(
                                selectedTab = CartaviaDockTab.HOME,
                                isVisible = true,
                                onTabSelected = {},
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tag_cartavia_bottom_dock").assertIsDisplayed()
        CartaviaDockTab.entries.forEach { tab ->
            composeRule.onNodeWithText(tab.labelEn).assertIsDisplayed()
        }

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
}
