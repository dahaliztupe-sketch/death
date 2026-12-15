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
 * The ticket sheet is where a player spends the shift, and both actions that finish a ticket used to
 * sit entirely below the fold on a 360x640 phone. They belong where they can be seen and tapped the
 * moment the sheet opens.
 */
@RunWith(RobolectricTestRunner::class)
class TicketSheetLayoutTest {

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
    fun `the sheet shows both finishing actions without scrolling`() {
        File(ApplicationProvider.getApplicationContext<Context>().filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()
            composeRule.assertTappableHeight("open_resolve_note_button")
            composeRule.assertTappableHeight("refuse_escalate_button")
        }
    }
}
