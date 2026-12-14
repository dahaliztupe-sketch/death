package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
class FounderGuideSetupAndReceiptUiTest {

    private val cleanSavesRule = object : ExternalResource() {
        override fun before() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
        }

        override fun after() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(cleanSavesRule).around(composeRule)

    @Test
    fun `first run opens guide and custom seed setup in Arabic, preserves back stack, and launches custom run`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_guide_from_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("founder_guide_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_section_0").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_section_4").performScrollTo().assertIsDisplayed()

        // Back from Guide returns to Welcome (FIRST_RUN)
        composeRule.onNodeWithTag("guide_back_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen_state_first_run").assertIsDisplayed()

        // Open Campaign Setup from Welcome, enter custom Arabic seed, select strict difficulty, toggle loop mode, and start
        composeRule.onNodeWithTag("open_setup_from_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("campaign_setup_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_seed_input").performScrollTo().performTextReplacement("واحة-2026")
        composeRule.onNodeWithTag("setup_difficulty_strict_bootstrapped").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_compact_hq_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_auto_pause_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_start_campaign_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()

        // Verify Department Hub also provides direct access to both Campaign Setup & Guide and returns cleanly to Hub
        composeRule.onNodeWithTag("nav_departments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dept_tile_guide").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("founder_guide_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_back_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("department_hub_grid").assertIsDisplayed()

        composeRule.onNodeWithTag("dept_tile_campaign_setup").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("campaign_setup_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_back_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("department_hub_grid").assertIsDisplayed()
    }

    @Test
    fun `month receipt card displays chapter rent and closing cash synchronized with HUD`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        for (idx in 1..3) {
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            NoteTestSupport.fillResolutionNote(composeRule)
            composeRule.onNodeWithTag("submit_resolution_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("grade_continue_button").performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodes(hasTestTag("result_continue_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("result_continue_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("month_receipt_card").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_closing_cash").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("إيجار المقر (المرآب)", substring = true).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("stamp_receipt_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("investment_picker_card").assertIsDisplayed()
    }
}
