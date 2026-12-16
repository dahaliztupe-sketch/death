package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.cloud.AuthSession
import com.deathvalleyos.game.cloud.FirestoreValueCodec
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.FounderSpecialization
import com.deathvalleyos.game.cloud.GlobalLeaderboardEntry
import com.deathvalleyos.game.cloud.SaveSlotIds
import com.deathvalleyos.game.cloud.UserAccountProfile
import com.deathvalleyos.game.i18n.RegisterRules
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CampaignDifficulty
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.sim.CareerAchievementsCatalog
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.DecisionLogEntry
import com.deathvalleyos.game.sim.FailureEnding
import com.deathvalleyos.game.sim.FirstShiftTutorialEngine
import com.deathvalleyos.game.sim.FirstShiftTutorialStep
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketGrade
import com.deathvalleyos.game.state.GameStorageManager
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Scratch diagnostic: runs the multi-slot flow repeatedly in one class so a flaky failure shows up
 * with its exact line, and prints a pass/fail line per iteration.
 */
@RunWith(RobolectricTestRunner::class)
class HubFlakeProbeTest {

    private class RepeatRule(private val times: Int) : TestRule {
        override fun apply(base: Statement, description: Description): Statement = object : Statement() {
            override fun evaluate() {
                var failures = 0
                for (i in 1..times) {
                    try {
                        base.evaluate()
                        println("REPEAT|" + i + "|PASS")
                    } catch (t: Throwable) {
                        failures++
                        val where = t.stackTrace.firstOrNull { it.className.contains("HubFlakeProbeTest") }
                        println(
                            "REPEAT|" + i + "|FAIL|" + t.javaClass.simpleName + "|line=" + where?.lineNumber +
                                "|" + t.message?.replace('\n', ' ')?.take(160),
                        )
                    }
                }
                println("REPEAT_SUMMARY|runs=" + times + "|failures=" + failures)
                Assert.assertTrue(failures.toString() + " of " + times + " iterations failed", failures == 0)
            }
        }
    }

    @get:Rule
    private val repeatRule: RepeatRule = RepeatRule(20)

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `probe multi-slot flow once`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        File(ctx.filesDir, "dvos_saves").deleteRecursively()
        val (_, gateway) = TestCloudHarness.installSignedInTestSession(tutorialCompleted = true)
        gateway.seedLeaderboardEntry(
            GlobalLeaderboardEntry(
                id = "rival_global_01",
                userId = "rival_global_01",
                visibility = "PUBLIC",
                displayNameAr = "ليان السحابية",
                companyNameAr = "منظومة النخيل",
                emblemId = FounderEmblem.CROWN.id,
                specializationId = FounderSpecialization.OPS_DIRECTOR.id,
                bestCampaignScore = 6200L,
                bestEndlessWave = 14L,
                achievementCount = 9L,
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // 1. Open Save Slots via Hub
            composeRule.onNodeWithTag("nav_departments").performClick()
            composeRule.waitForIdle()
            // Hub tiles come from the loaded cloud profile, so wait for the tile itself instead of
            // assuming it is composed on the first frame.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithTag("dept_tile_save_slots").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("dept_tile_save_slots").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("save_slots_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("slot_card_slot_1").assertExists()
            composeRule.onNodeWithTag("slot_card_slot_2").assertExists()
            composeRule.onNodeWithTag("slot_card_slot_3").assertExists()

            // Start new campaign in slot 2
            composeRule.onNodeWithTag("slot_new_slot_2").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_queue").assertIsDisplayed()

            // Return to Save Slots, switch back to slot 1, and delete slot 2
            composeRule.onNodeWithTag("nav_departments").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dept_tile_save_slots").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("slot_load_slot_1").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_departments").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dept_tile_save_slots").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("slot_delete_slot_2").performScrollTo().performClick()
            composeRule.waitForIdle()

            // 2. Open Global Leaderboard and switch tabs
            composeRule.onNodeWithTag("nav_departments").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dept_tile_leaderboard").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("leaderboard_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("leaderboard_my_rank_card").assertExists()
            composeRule.onNodeWithTag("leaderboard_row_rival_global_01").assertExists()
            composeRule.onNodeWithTag("leaderboard_tab_endless").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("leaderboard_tab_campaign").performClick()
            composeRule.waitForIdle()

            // 3. Open Career Profile, inspect achievements, edit founder metadata, and sign out
            composeRule.onNodeWithTag("nav_departments").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dept_tile_career_profile").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("career_profile_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("career_achievements_section").performScrollTo().assertExists()
            composeRule.onNodeWithTag("career_achievement_ach_first_ticket").performScrollTo().assertExists()

            composeRule.onNodeWithTag("edit_profile_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("edit_display_name_input").performScrollTo().apply {
                performTextClearance()
                performTextInput("فيصل القائد")
            }
            composeRule.onNodeWithTag("save_profile_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("فيصل القائد", substring = true).assertExists()

            // Sign out returns to Google Auth gate
            composeRule.onNodeWithTag("sign_out_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("auth_gate_screen").assertIsDisplayed()
        }
    }
}
