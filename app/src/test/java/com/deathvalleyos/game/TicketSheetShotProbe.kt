package com.deathvalleyos.game

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Scratch: renders the ticket sheet on a 360x640 Arabic phone so a human can look at it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TicketSheetShotProbe {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @org.junit.Before
    fun setUp() {
        TestCloudHarness.installSignedInTestSession()
    }

    @org.junit.After
    fun tearDown() {
        TestCloudHarness.reset()
    }

    private fun shoot(name: String) {
        // The CI uploads app/build/reports/tests on failure, so the shots live there.
        val dir = File("build/reports/tests/shots").apply { mkdirs() }
        var width = 0
        var height = 0
        scenario!!.onActivity { activity ->
            val view = activity.window.decorView
            val bitmap = Bitmap.createBitmap(
                view.width.coerceAtLeast(1),
                view.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            view.draw(android.graphics.Canvas(bitmap))
            width = bitmap.width
            height = bitmap.height
            File(dir, "$name.png").outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        println("SHOT|$name|${width}x${height}")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `capture the ticket sheet`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use { launched ->
            scenario = launched
            composeRule.waitForIdle()
            shoot("01-start")
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            shoot("03-ticket-sheet-360x640")
        }
        // Fail on purpose so the reports directory (and these PNGs) is uploaded as an artifact.
        org.junit.Assert.fail("screenshots captured")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w800dp-h400dp")
    fun `capture the ticket sheet wide`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use { launched ->
            scenario = launched
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            shoot("04-ticket-sheet-800x400")
        }
        org.junit.Assert.fail("screenshots captured")
    }
}
