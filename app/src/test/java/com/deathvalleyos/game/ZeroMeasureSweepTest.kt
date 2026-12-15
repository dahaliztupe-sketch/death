package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Read-only sweep: where does each screen put its primary action? A control that measures 0,0,0,0 is
 * entirely below the fold, and the player has to guess it is there.
 */
@RunWith(RobolectricTestRunner::class)
class ZeroMeasureSweepTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val report = StringBuilder()

    private fun rect(tag: String): String = runCatching {
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.toString()
    }.getOrDefault("absent")

    private fun record(screen: String, vararg tags: String) {
        report.append("SWEEP ").append(screen).append(' ')
        tags.forEach { report.append(it).append('=').append(rect(it)).append(' ') }
        report.append('\n')
    }

    private fun click(tag: String) {
        runCatching { composeRule.onNodeWithTag(tag).performScrollTo() }
        runCatching { composeRule.onNodeWithTag(tag).performClick() }
        composeRule.waitForIdle()
    }

    private fun sweep(rule: ComposeTestRule) {
        composeRule.waitForIdle()
        click("start_first_run_button")
        record("queue", "ticket_queue", "open_next_ticket_button", "queue_sort_toggle")
        click("open_next_ticket_button")
        record(
            "sheet",
            "ticket_sheet", "open_resolve_note_button", "refuse_escalate_button",
            "open_sop_button", "open_console_button", "open_firewall_button",
        )
        click("open_sop_button")
        record("sop", "sop_binder", "sop_open_console_button", "sop_back_button")
        click("sop_open_console_button")
        record(
            "console",
            "device_console", "terminal_input", "terminal_run_button",
            "console_open_note_button", "console_back_button",
        )
        click("console_back_button")
        click("open_firewall_button")
        record(
            "firewall",
            "firewall_siem_view", "fw_open_note_button", "fw_restore_upstream_button", "fw_back_ticket_button",
        )
        click("nav_team")
        record("team", "team_recruitment_section", "hire_specialist_spec_nour")
        click("nav_more")
        record("more", "more_settings_screen", "open_guide_tab", "open_archive_tab")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `sweep the screens for actions that measure zero at 360x640`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use {
            sweep(composeRule)
            assertTrue(report.toString(), false)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w800dp-h400dp")
    fun `sweep the screens for actions that measure zero at 800x400`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use {
            sweep(composeRule)
            assertTrue(report.toString(), false)
        }
    }
}
