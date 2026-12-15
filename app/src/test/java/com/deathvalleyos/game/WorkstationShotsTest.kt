package com.deathvalleyos.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Throwaway evidence harness: draws the console and firewall as a player sees them at 360x640 and
 * prints the measured rect of every forward control, then fails on purpose so the reports artifact
 * carries the images. Not for merging.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WorkstationShotsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val outDir = File("build/reports/tests/screenshots")

    private fun shot(name: String) {
        composeRule.waitForIdle()
        val view = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread { view.draw(Canvas(bitmap)) }
        outDir.mkdirs()
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun rect(tag: String): String {
        val nodes = composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes()
        if (nodes.isEmpty()) return "$tag=absent"
        val b = nodes.first().boundsInRoot
        val d = composeRule.density.density
        fun dp(v: Float) = (v / d).toInt()
        return "$tag=(${dp(b.left)},${dp(b.top)})-(${dp(b.right)},${dp(b.bottom)})"
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `console and firewall as the player sees them`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_console_button").performScrollTo().performClick()
        shot("01-console-360x640")
        val console = listOf("terminal_input", "terminal_run_button", "console_open_note_button", "console_back_button").joinToString(" ") { rect(it) }

        composeRule.onNodeWithTag("console_back_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_firewall_button").performScrollTo().performClick()
        shot("02-firewall-360x640")
        val firewall = listOf("fw_open_note_button", "fw_back_ticket_button").joinToString(" ") { rect(it) }

        throw AssertionError("console: $console | firewall: $firewall")
    }
}
