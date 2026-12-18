package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
 * The ticket sheet is where the two halves of the game meet. It has to say what closing the ticket
 * does to the company before it asks the player to work it, and its timer has to read the way an
 * Arabic reader reads a number, not mirrored.
 */
@RunWith(RobolectricTestRunner::class)
class TicketSheetImpactTest {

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

    private fun openTicketSheet() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `the company impact of the ticket is on the sheet before the ticket itself`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openTicketSheet()
            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()
            composeRule.onNodeWithTag("ticket_company_impact").assertIsDisplayed()
            composeRule.onNodeWithText("أثر الإغلاق", substring = true).assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `the time on the sheet is labelled in words, not a mirrored pair of numbers`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openTicketSheet()
            composeRule.onNodeWithText("الوقت المستهلك").assertIsDisplayed()
            composeRule.onNodeWithText("دقيقة", substring = true).assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w800dp-h400dp")
    fun `the impact strip and both finishing actions survive a wide short screen`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openTicketSheet()
            // On a short landscape window the sheet may need a scroll, but nothing may disappear.
            composeRule.onNodeWithTag("ticket_company_impact").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("refuse_escalate_button").performScrollTo().assertIsDisplayed()
        }
    }
}
