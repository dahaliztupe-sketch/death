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
 * Where the ticket sheet's two finishing actions sit on a 360x640 phone. Both of them end a ticket,
 * so they should be reachable without hunting for them.
 */
@RunWith(RobolectricTestRunner::class)
class TicketSheetReachTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `report where the ticket sheet's finishing actions sit`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            fun rect(tag: String) = runCatching {
                composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.toString()
            }.getOrDefault("absent")
            org.junit.Assert.assertTrue(
                "SHEET screen=${rect("command_screen")} sheet=${rect("ticket_sheet")} " +
                    "sop=${rect("open_sop_button")} note=${rect("open_resolve_note_button")} " +
                    "refuse=${rect("refuse_escalate_button")}",
                false,
            )
        }
    }
}
