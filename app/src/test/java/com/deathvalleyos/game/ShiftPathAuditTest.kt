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

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `a full month of shifts can be played to the end`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        for (ticketNo in 1..3) {
            record("M1 t$ticketNo queue", "open_next_ticket_button")
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            record("M1 t$ticketNo sheet", "open_sop_button")
            record("M1 t$ticketNo sheet", "open_resolve_note_button")
            record("M1 t$ticketNo sheet", "open_firewall_button")

            // SOP -> console, type a command, run it, then back out.
            composeRule.onNodeWithTag("open_sop_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            record("M1 t$ticketNo sop", "sop_open_console_button")
            composeRule.onNodeWithTag("sop_open_console_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            record("M1 t$ticketNo console", "terminal_input")
            record("M1 t$ticketNo console", "terminal_run_button")
            record("M1 t$ticketNo console", "console_open_note_button")
            composeRule.onNodeWithTag("terminal_input").performTextInput("help")
            composeRule.onNodeWithTag("terminal_run_button").performClick()
            composeRule.waitForIdle()

            // The firewall is a detour: in and straight back out.
            composeRule.onNodeWithTag("console_back_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_firewall_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            record("M1 t$ticketNo firewall", "fw_open_note_button")
            record("M1 t$ticketNo firewall", "fw_back_ticket_button")
            composeRule.onNodeWithTag("fw_back_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Note, submit, grade, continue.
            composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            record("M1 t$ticketNo note", "note_field_problem")
            record("M1 t$ticketNo note", "submit_resolution_button")
            NoteTestSupport.fillResolutionNote(composeRule)
            composeRule.onNodeWithTag("submit_resolution_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            record("M1 t$ticketNo grade", "grade_continue_button")
            composeRule.onNodeWithTag("grade_continue_button").performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        record("M1 shift report", "result_continue_button")
        composeRule.onNodeWithTag("result_continue_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        record("M1 receipt", "stamp_receipt_button")
        composeRule.onNodeWithTag("stamp_receipt_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        record("M1 investment", "skip_investment_button")
        composeRule.onNodeWithTag("skip_investment_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        repeat(6) {
            when {
                composeRule.onAllNodes(hasTestTag("cinematic_dismiss_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("cinematic_dismiss_button").performClick()
                    composeRule.waitForIdle()
                }
                composeRule.onAllNodes(hasTestTag("edge_option_a")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("edge_option_a").performScrollTo().performClick()
                    composeRule.waitForIdle()
                }
                composeRule.onAllNodes(hasTestTag("shock_option_0")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("shock_option_0").performScrollTo().performClick()
                    composeRule.waitForIdle()
                }
            }
        }

        val month2 = composeRule.onAllNodes(hasTestTag("ticket_queue")).fetchSemanticsNodes().isNotEmpty()
        rows += "month 2 queue reached: $month2"

        throw AssertionError(rows.joinToString(" || "))
    }
}
