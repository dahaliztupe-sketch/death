package com.deathvalleyos.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The month loop is a chain of one-button screens: finish a ticket, read the grade, read the shift
 * report, stamp the receipt, choose an investment. Every one of those buttons used to sit at the end
 * of a long card, below the fold on a 360x640 phone, so the player's next step was never on screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MonthLoopScreensTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val rects = mutableListOf<String>()

    private fun evidence(activity: MainActivity, name: String, vararg tags: String) {
        val outDir = File("build/reports/tests/screenshots")
        outDir.mkdirs()
        val bitmap = composeRule.runOnUiThread {
            val view = activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                view.draw(Canvas(it))
            }
        }
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (tag in tags) {
            val bounds = composeRule.onNodeWithTag(tag).getBoundsInRoot()
            rects += "$name $tag $bounds"
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `the first action of the shift and every month-loop button are on screen`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var activity: MainActivity
            scenario.onActivity { activity = it }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            repeat(3) { index ->
                evidence(activity, "queue-$index", "open_next_ticket_button")
                composeRule.assertTappableHeight("open_next_ticket_button")
                composeRule.onNodeWithTag("open_next_ticket_button").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().performClick()
                composeRule.waitForIdle()
                NoteTestSupport.fillResolutionNote(composeRule)
                NoteTestSupport.scrollNoteIntoView(composeRule, "submit_resolution_button")
                composeRule.onNodeWithTag("submit_resolution_button").performClick()
                composeRule.waitForIdle()
                evidence(activity, "grade-$index", "grade_continue_button")
                composeRule.assertTappableHeight("grade_continue_button")
                composeRule.onNodeWithTag("grade_continue_button").performClick()
                composeRule.waitForIdle()
            }

            evidence(activity, "report", "result_continue_button")
            composeRule.assertTappableHeight("result_continue_button")
            composeRule.onNodeWithTag("result_continue_button").performClick()
            composeRule.waitForIdle()

            evidence(activity, "receipt", "stamp_receipt_button")
            composeRule.assertTappableHeight("stamp_receipt_button")
            composeRule.onNodeWithTag("stamp_receipt_button").performClick()
            composeRule.waitForIdle()

            evidence(activity, "investment", "skip_investment_button")
            composeRule.assertTappableHeight("skip_investment_button")
            throw AssertionError("PIXEL EVIDENCE: " + rects.joinToString(" | "))
        }
    }

    /**
     * A cascading ticket puts a crisis-stage banner above the console card, which is what pushed the
     * prompt and its run button back off screen the first time this was fixed.
     */
    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `a crisis-stage ticket keeps the console prompt and every tool reachable`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saveDir = File(ctx.filesDir, "dvos_saves")
        saveDir.deleteRecursively()
        saveDir.mkdirs()
        val crisisTicket = TicketData.findById("tkt_g_04_sync_and_share")!!
        val base = SimEngine.createNewRun("CRISIS-CONSOLE")
        val seeded = base.copy(
            month = 4,
            activeTicketId = crisisTicket.id,
            activeShift = base.activeShift?.copy(
                month = 4,
                queueTicketIds = listOf(crisisTicket.id, "tkt_g_07_vpn_desk", "tkt_g_08_finance_read"),
                activeTicket = crisisTicket,
            ),
        )
        check(SaveCodec.writeRunAtomic(File(saveDir, "run_v1.json"), seeded).isSuccess)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var activity: MainActivity
            scenario.onActivity { activity = it }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_card_${crisisTicket.id}").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()
            evidence(activity, "crisis-sheet", "open_resolve_note_button", "refuse_escalate_button")
            composeRule.assertTappableHeight("open_resolve_note_button")
            composeRule.assertTappableHeight("refuse_escalate_button")

            // The tool bar above the card carries every tool, so it is the way in a player would use.
            composeRule.onNodeWithTag("tool_tab_console").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("crisis_stage_banner").assertExists()
            evidence(activity, "crisis-console", "terminal_input", "terminal_run_button", "console_open_note_button", "console_back_button")
            composeRule.assertTappableHeight("terminal_input")
            composeRule.assertTappableHeight("terminal_run_button")
            composeRule.assertTappableHeight("console_open_note_button")
            composeRule.assertTappableHeight("console_back_button")

            composeRule.onNodeWithTag("tool_tab_firewall").performScrollTo().performClick()
            composeRule.waitForIdle()
            evidence(activity, "crisis-firewall", "fw_open_note_button", "fw_back_ticket_button")
            composeRule.assertTappableHeight("fw_open_note_button")
            composeRule.assertTappableHeight("fw_back_ticket_button")

            composeRule.onNodeWithTag("tool_tab_sop").performScrollTo().performClick()
            composeRule.waitForIdle()
            evidence(activity, "crisis-sop", "sop_open_console_button", "sop_back_button")
            composeRule.assertTappableHeight("sop_open_console_button")
            composeRule.assertTappableHeight("sop_back_button")

            composeRule.onNodeWithTag("tool_tab_note").performScrollTo().performClick()
            composeRule.waitForIdle()
            evidence(activity, "crisis-note", "submit_resolution_button")
            composeRule.assertTappableHeight("submit_resolution_button")
            throw AssertionError("PIXEL EVIDENCE: " + rects.joinToString(" | "))
        }
    }
}
