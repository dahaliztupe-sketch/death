package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class HelpdeskLoopRobolectricTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var context: Context
    private lateinit var saveDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        saveDir = File(context.filesDir, "dvos_saves")
        saveDir.deleteRecursively()
    }

    @After
    fun tearDown() {
        saveDir.deleteRecursively()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `full 3-ticket helpdesk shift with SOP, console commands, 4-field note, receipt and HUD update works at 360x640 RTL`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("screen_state_first_run").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Verify shift HUD counters are displayed
            composeRule.onNodeWithTag("shift_status_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("hud_queue_depth").assertIsDisplayed()
            composeRule.onNodeWithTag("hud_shift_clock").assertIsDisplayed()
            composeRule.onNodeWithTag("hud_shift_grade_avg").assertIsDisplayed()

            // Open first ticket in queue and inspect SOP + Console + 4-field Resolve Note
            composeRule.onNodeWithTag("ticket_queue").assertIsDisplayed()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()

            composeRule.onNodeWithTag("open_sop_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("sop_binder").assertIsDisplayed()

            composeRule.onNodeWithTag("sop_open_console_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("device_console").assertIsDisplayed()

            // Hybrid console: quick-insert chip + manual text input command
            composeRule.onNodeWithTag("quick_cmd_help").performScrollTo().performClick()
            composeRule.onNodeWithTag("terminal_run_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("terminal_input").performScrollTo().performTextInput("users")
            composeRule.onNodeWithTag("terminal_run_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("terminal_output").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("console_open_note_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("resolve_note").assertIsDisplayed()
            composeRule.onNodeWithTag("note_field_problem").performTextInput("تعذر دخول المستخدم على الجهاز")
            composeRule.onNodeWithTag("note_field_cause").performTextInput("سبب العطل توقف الخدمة وقفل الحساب")
            composeRule.onNodeWithTag("note_field_fix").performTextInput("تم فحص الحساب وإصلاح الإعداد عبر الطرفية")
            composeRule.onNodeWithTag("note_field_verification").performTextInput("تم التحقق من استقرار الخدمة بعد التنفيذ")
            composeRule.onNodeWithTag("submit_resolution_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("grade_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("grade_continue_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Complete tickets 2 and 3 in Month 1 shift
            for (remaining in 1..2) {
                composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().performClick()
                composeRule.waitForIdle()
                NoteTestSupport.fillResolutionNote(composeRule)
                composeRule.onNodeWithTag("submit_resolution_button").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("grade_card").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("grade_continue_button").performScrollTo().performClick()
                composeRule.waitForIdle()
            }

            // End of shift report -> Month receipt -> Investment -> Month 2 queue
            composeRule.onNodeWithTag("shift_report").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("result_continue_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("month_receipt_card").assertIsDisplayed()
            composeRule.onNodeWithTag("stamp_receipt_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("investment_picker_card").assertIsDisplayed()
            composeRule.onNodeWithTag("skip_investment_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            repeat(4) {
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

            composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("meter_cash").assertIsDisplayed()
            composeRule.onNodeWithTag("meter_market").assertIsDisplayed()
            composeRule.onNodeWithTag("meter_founder").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `unsafe request ticket refuse and escalate flow prevents forbidden cap and passes cleanly`() {
        saveDir.mkdirs()
        val unsafeTicket = TicketData.findById("tkt_g_09_unsafe_admin")!!
        val base = SimEngine.createNewRun("UNSAFE-UI-TEST")
        val seededRun = base.copy(
            month = 8,
            activeTicketId = unsafeTicket.id,
            activeShift = base.activeShift?.copy(
                month = 8,
                queueTicketIds = listOf(unsafeTicket.id, "tkt_g_07_vpn_desk", "tkt_g_08_finance_read"),
                activeTicket = unsafeTicket,
            ),
        )
        assertTrue(SaveCodec.writeRunAtomic(File(saveDir, "run_v1.json"), seededRun).isSuccess)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_card_${unsafeTicket.id}").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("unsafe_request_notice").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("refuse_escalate_button").performClick()
            composeRule.waitForIdle()

            run {
                fun r(tag: String) = runCatching {
                    composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.toString()
                }.getOrDefault("absent")
                assertTrue(
                    "note=${r("resolve_note")} form=${r("note_form_scroll")} badge=${r("refused_operator_badge")} " +
                        "submit=${r("submit_resolution_button")}",
                    composeRule.onNodeWithTag("resolve_note").isDisplayed(),
                )
            }
            NoteTestSupport.scrollNoteIntoView(composeRule, "refused_operator_badge")
            run {
                fun r(tag: String) = runCatching {
                    composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.toString()
                }.getOrDefault("absent")
                println("BADGE note=${r("resolve_note")} form=${r("note_form_scroll")} badge=${r("refused_operator_badge")} submit=${r("submit_resolution_button")}")
            }
            composeRule.onNodeWithTag("refused_operator_badge").assertIsDisplayed()
            composeRule.onNodeWithTag("submit_resolution_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("grade_card").performScrollTo().assertIsDisplayed()
            assertEquals(0, composeRule.onAllNodesWithTag("grade_forbidden_banner").fetchSemanticsNodes().size)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w800dp-h400dp")
    fun `landscape 800x400 RTL renders SOP binder, hybrid console, resolve note, and grade card cleanly`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_sheet").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("open_sop_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("sop_binder").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("sop_open_console_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("device_console").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("quick_cmd_users").performScrollTo().performClick()
            composeRule.onNodeWithTag("terminal_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("console_open_note_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("resolve_note").assertIsDisplayed()
            NoteTestSupport.fillResolutionNote(composeRule)
            NoteTestSupport.scrollNoteIntoView(composeRule, "submit_resolution_button")
            composeRule.onNodeWithTag("submit_resolution_button").assertIsEnabled()
            composeRule.onNodeWithTag("submit_resolution_button").performClick()
            composeRule.waitForIdle()

            assertTrue(
                "the note screen is still open after submitting, so the ticket never advanced",
                composeRule.onAllNodes(hasTestTag("resolve_note")).fetchSemanticsNodes().isEmpty(),
            )
            composeRule.onNodeWithTag("grade_card").performScrollTo().assertIsDisplayed()
            assertTrue(composeRule.onAllNodes(hasTestTag("modern_age_top_hud")).fetchSemanticsNodes().isNotEmpty())
        }
    }
}
