package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
 * At 800x400 the game body is 59dp tall (y 219 to 278) and the ticket sheet's finishing actions
 * measure 0,0,0,0. A sideways shift where the way forward cannot be tapped is worse than not
 * offering it, so a short window asks the player to rotate instead of opening the shift.
 */
@RunWith(RobolectricTestRunner::class)
class ShiftPortraitOnlyTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w800dp-h400dp")
    fun `opening a ticket on a short landscape window asks for portrait`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("action_step_medallion").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("shift_portrait_only_notice").assertIsDisplayed()
            composeRule.onAllNodesWithTag("ticket_sheet").assertCountEquals(0)
        }
    }
}
