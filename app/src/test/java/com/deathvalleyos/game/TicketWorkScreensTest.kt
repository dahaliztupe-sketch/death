package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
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

/**
 * Every ticket screen is reached from the sheet inside the same shift, so this walks the whole
 * workstation on a 360x640 phone and asks one question of each screen: is the control that moves the
 * player forward actually big enough to tap, or is it a sliver at the bottom edge of the card?
 *
 * Before the HQ strip and the forecast and SLA banners stepped aside while a ticket is open, the
 * body was 299dp tall and each card started at y=405, so the SOP console button, the terminal input,
 * the run button and the firewall note button all measured 0,0,0,0.
 */
@RunWith(RobolectricTestRunner::class)
class TicketWorkScreensTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @org.junit.Before
    fun setUp() {
        TestCloudHarness.installSignedInTestSession()
    }

    @org.junit.After
    fun tearDown() {
        TestCloudHarness.reset()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `every workstation screen keeps its forward control tappable on a 360x640 phone`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // The sheet: both ways to finish a ticket.
            composeRule.assertTappableHeight("open_resolve_note_button")
            composeRule.assertTappableHeight("refuse_escalate_button")

            // SOP binder: the step-by-step copy is read here and the console is opened from here.
            composeRule.onNodeWithTag("open_sop_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.assertTappableHeight("sop_open_console_button")
            composeRule.assertTappableHeight("sop_back_button")

            // Console: the prompt and its run button sit under the two ways off the screen.
            composeRule.onNodeWithTag("sop_open_console_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.assertTappableHeight("terminal_input")
            composeRule.assertTappableHeight("terminal_run_button")
            composeRule.assertTappableHeight("console_open_note_button")
            composeRule.assertTappableHeight("console_back_button")

            // Firewall: the cascade and the SIEM log run past the body, so the way off leads it.
            composeRule.onNodeWithTag("console_back_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_firewall_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.assertTappableHeight("fw_open_note_button")
            composeRule.assertTappableHeight("fw_back_ticket_button")
        }
    }
}
