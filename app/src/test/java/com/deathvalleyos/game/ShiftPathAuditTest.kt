package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Throwaway path audit: plays a full shift the way a player would, and for every screen records
 * whether its forward control is on screen the moment the screen opens, before any scrolling.
 * Ends by failing with the table, so the report carries it. Not for merging.
 */
@RunWith(RobolectricTestRunner::class)
class ShiftPathAuditTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val rows = mutableListOf<String>()

    private fun record(screen: String, tag: String) {
        val nodes = composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes()
        if (nodes.isEmpty()) {
            rows += "$screen: $tag MISSING"
            return
        }
        val b = nodes.first().boundsInRoot
        val d = composeRule.density.density
        val h = ((b.bottom - b.top) / d).toInt()
        rows += "$screen: $tag ${if (h >= 40) "visible ${h}dp" else "NOT VISIBLE ${h}dp"}"
    }

    private fun click(tag: String) {
        // Some controls are pinned outside their scrolling parent, so there is nothing to scroll to.
        runCatching { composeRule.onNodeWithTag(tag).performScrollTo().performClick() }
            .recoverCatching { composeRule.onNodeWithTag(tag).performClick() }
            .getOrThrow()
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `a full month of shifts can be played to the end`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        composeRule.waitForIdle()
        click("start_first_run_button")

        for (ticketNo in 1..3) {
            record("M1 t$ticketNo queue", "open_next_ticket_button")
            click("open_next_ticket_button")

            record("M1 t$ticketNo sheet", "open_sop_button")
            record("M1 t$ticketNo sheet", "open_resolve_note_button")
            record("M1 t$ticketNo sheet", "open_firewall_button")

            // SOP -> console, type a command, run it, then back out.
            click("open_sop_button")
            record("M1 t$ticketNo sop", "sop_open_console_button")
            click("sop_open_console_button")
            record("M1 t$ticketNo console", "terminal_input")
            record("M1 t$ticketNo console", "terminal_run_button")
            record("M1 t$ticketNo console", "console_open_note_button")
            composeRule.onNodeWithTag("terminal_input").performTextInput("help")
            composeRule.onNodeWithTag("terminal_run_button").performClick()
            composeRule.waitForIdle()

            // The firewall is a detour: in and straight back out.
            click("console_back_button")
            click("open_firewall_button")
            record("M1 t$ticketNo firewall", "fw_open_note_button")
            record("M1 t$ticketNo firewall", "fw_back_ticket_button")
            click("fw_back_ticket_button")

            // Note, submit, grade, continue.
            click("open_resolve_note_button")
            record("M1 t$ticketNo note", "note_field_problem")
            record("M1 t$ticketNo note", "submit_resolution_button")
            NoteTestSupport.fillResolutionNote(composeRule)
            click("submit_resolution_button")
            record("M1 t$ticketNo grade", "grade_continue_button")
            click("grade_continue_button")
        }

        record("M1 shift report", "result_continue_button")
        click("result_continue_button")
        record("M1 receipt", "stamp_receipt_button")
        click("stamp_receipt_button")
        record("M1 investment", "skip_investment_button")
        click("skip_investment_button")

        repeat(6) {
            when {
                composeRule.onAllNodes(hasTestTag("cinematic_dismiss_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    click("cinematic_dismiss_button")
                }
                composeRule.onAllNodes(hasTestTag("edge_option_a")).fetchSemanticsNodes().isNotEmpty() -> {
                    click("edge_option_a")
                }
                composeRule.onAllNodes(hasTestTag("shock_option_0")).fetchSemanticsNodes().isNotEmpty() -> {
                    click("shock_option_0")
                }
            }
        }

        val month2 = composeRule.onAllNodes(hasTestTag("ticket_queue")).fetchSemanticsNodes().isNotEmpty()
        rows += "month 2 queue reached: $month2"

        throw AssertionError(rows.joinToString(" || "))
    }
}
