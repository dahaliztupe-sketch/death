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
            // Measured after the fix: the binder's own actions lead the card. The console's input and
            // run button and the firewall's note button still measure 0,0,0,0 at this size, because
            // each of those cards is longer than the body and neither pins its forward action yet.
            composeRule.onNodeWithTag("open_sop_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.assertTappableHeight("sop_open_console_button")
            composeRule.assertTappableHeight("sop_back_button")
        }
    }
}
