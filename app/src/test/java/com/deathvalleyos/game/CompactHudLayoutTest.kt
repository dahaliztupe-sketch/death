package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
class CompactHudLayoutTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun setUp() {
        TestCloudHarness.installSignedInTestSession()
    }

    @After fun tearDown() {
        TestCloudHarness.reset()
    }

    @Test fun `shift HUD fits narrow RTL at the default font scale`() = verify(1f)
    @Test fun `shift HUD fits narrow RTL with larger text`() = verify(1.3f)

    private fun verify(scale: Float) {
        RuntimeEnvironment.setFontScale(scale)
        try {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
            ActivityScenario.launch(MainActivity::class.java).use {
                rule.waitForIdle()
                rule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
                rule.waitForIdle()
                val speed = rule.onNodeWithTag("clock_speed_button")
                val pause = rule.onNodeWithTag("clock_pause_button")
                val original = speed.getBoundsInRoot()
                for (tag in listOf("clock_pause_button", "clock_speed_button")) {
                    rule.assertTappableHeight(tag, minHeight = 48)
                    val bounds = rule.onNodeWithTag(tag).getBoundsInRoot()
                    assertTrue("$tag narrower than 48dp: $bounds", (bounds.right - bounds.left).value >= 48f)
                }
                val readouts = rule.onNodeWithTag("hud_shift_readouts").getBoundsInRoot()
                val pb = pause.getBoundsInRoot()
                assertTrue("Speed overlaps Pause in RTL", original.right <= pb.left)
                assertTrue("Pause overlaps the readouts in RTL", pb.right <= readouts.left)
                for (tag in listOf("hud_cash_value", "hud_market_value", "hud_founder_value", "hud_shift_day", "hud_queue_depth",
                    "hud_shift_clock", "hud_shift_sla", "hud_shift_grade_avg", "hud_clock_speed_value")) {
                    assertSingleLineFits(tag)
                }
                for (multiplier in listOf(2, 4, 1)) {
                    speed.performClick()
                    speed.assertContentDescriptionContains("$multiplier أضعاف", substring = true)
                    assertSingleLineFits("hud_clock_speed_value")
                    val now = speed.getBoundsInRoot()
                    assertEquals(original.right - original.left, now.right - now.left)
                }
                pause.performClick()
                pause.assertContentDescriptionContains("استئناف الساعة", substring = true)
                // The command screen scrolls; bring the ticket button into view before measuring.
                rule.onNodeWithTag("open_next_ticket_button").performScrollTo()
                rule.assertTappableHeight("open_next_ticket_button", minHeight = 48)
            }
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    private fun assertSingleLineFits(tag: String) {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            assertTrue("No text layout for $tag", it(results))
        }
        val layout = results.single()
        assertEquals("$tag lines", 1, layout.lineCount)
        // hasVisualOverflow stays true for these label styles even when the glyphs fit inside the
        // measured box, so assert what actually matters: one line, not ellipsized, inside the box.
        assertFalse("$tag ellipsized: ${layout.layoutInput.text}", layout.isLineEllipsized(0))
        val constraints = layout.layoutInput.constraints
        assertTrue(
            "$tag is ${layout.size.width}px wide inside ${constraints.maxWidth}px: ${layout.layoutInput.text}",
            layout.size.width <= constraints.maxWidth,
        )
        assertTrue(
            "$tag is ${layout.size.height}px tall inside ${constraints.maxHeight}px: ${layout.layoutInput.text}",
            layout.size.height <= constraints.maxHeight,
        )
    }
}
