package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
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
 * The ticket sheet is where a player spends the shift. Both actions that finish a ticket have to be
 * on screen when the sheet opens, not below the fold with nothing saying so.
 */
@RunWith(RobolectricTestRunner::class)
class TicketSheetLayoutTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `the sheet shows both finishing actions without scrolling`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()
            composeRule.onNodeWithTag("open_resolve_note_button").assertIsDisplayed()
            composeRule.onNodeWithTag("refuse_escalate_button").assertIsDisplayed()
        }
    }
}
