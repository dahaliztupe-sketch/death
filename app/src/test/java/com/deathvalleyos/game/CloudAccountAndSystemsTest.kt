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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CloudAccountAndSystemsTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @After
    fun tearDown() {
        TestCloudHarness.reset()
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        File(ctx.filesDir, "dvos_saves").deleteRecursively()
    }

    @Test
    fun `firestore value codec round-trips RunState and ArchiveEntry natively without JSON strings`() {
        val baseRun = SimEngine.createNewRun(
            seedCode = "CODEC-99",
            difficulty = CampaignDifficulty.GENEROUS_SEED,
            campaignMode = CampaignMode.ENDLESS_NOC,
        )
        val populated = baseRun.copy(
            month = 14,
            chapter = Chapter.VALLEY,
            endlessWave = 4,
            bestEndlessWave = 4,
            cash = 42_500,
            productMarketFit = 64,
        )

        val encodedRun = FirestoreValueCodec.encodeRunToMap(populated)
        assertTrue(encodedRun["month"] is Long)
        assertEquals(14L, encodedRun["month"])
        assertEquals("CODEC-99", encodedRun["seedCode"])
        // Must store nested collections/maps natively, not JSON string blobs
        assertTrue(encodedRun["people"] is List<*>)
        assertTrue(encodedRun["founderCustomization"] is Map<*, *>)

        val decodedRun = FirestoreValueCodec.decodeRunFromMap(encodedRun)
        assertNotNull(decodedRun)
        assertEquals(populated.month, decodedRun!!.month)
        assertEquals(populated.chapter, decodedRun.chapter)
        assertEquals(populated.endlessWave, decodedRun.endlessWave)
        assertEquals(populated.seedCode, decodedRun.seedCode)
        assertEquals(populated.cash, decodedRun.cash)

        val entry = ArchiveEntry(
            id = "run_archive_01",
            seedCode = "CODEC-99",
            finalMonth = 60,
            finalChapter = Chapter.LEGACY,
            ending = null,
            wonCampaign = true,
            finalCash = 125_000,
            finalPmf = 88,
            finalFounderStability = 82,
            summaryAr = "عبور الستين شهراً بنجاح.",
            fatalChoiceAr = "",
            legacyScore = 5400,
            founderNameAr = "سارة المؤسسة",
            founderTitleAr = "قائدة العمليات",
            medalsEarned = listOf("medal_legacy"),
            expandedLocationsCount = 3,
            completedMissionsCount = 5,
            unlockedUpgradesCount = 4,
            averageGrade = 96,
            campaignMode = CampaignMode.STORY,
            endlessWaveReached = 7,
        )
        val encodedEntry = FirestoreValueCodec.encodeArchiveEntryToMap(entry)
        assertTrue(encodedEntry["legacyScore"] is Long)
        val decodedEntry = FirestoreValueCodec.decodeArchiveEntryFromMap(encodedEntry)
        assertEquals(entry, decodedEntry)
    }

    @Test
    fun `career achievements unlock cumulatively and persist monotonically`() {
        val baseProfile = UserAccountProfile(
            userId = "u_ach",
            displayNameAr = "عمر",
            companyNameAr = "نواة الصحراء",
        )
        val r0 = SimEngine.createNewRun("ACH-1")
        val grade97 = TicketGrade(
            ticketId = "t1",
            totalScore = 97,
            checksScore = 60,
            noteScore = 20,
            safetyScore = 10,
            timeScore = 7,
            forbiddenTripped = false,
            slaEscalated = false,
            feedbackAr = listOf("ممتاز"),
        )
        val r1 = r0.copy(
            chapter = Chapter.VALLEY,
            month = BalanceConfig.FULL_CAMPAIGN_MONTHS,
            beat = LoopBeat.CHAPTER_COMPLETE,
            endlessWave = 6,
            bestEndlessWave = 6,
            activeShift = r0.activeShift?.copy(
                completedGrades = listOf(grade97),
                isolatedRoomIds = listOf("room_rack"),
            ),
        )
        val archive = ArchiveStore(
            entries = listOf(
                ArchiveEntry(
                    id = "arch_win_1",
                    seedCode = "ACH-1",
                    finalMonth = 60,
                    finalChapter = Chapter.LEGACY,
                    ending = null,
                    wonCampaign = true,
                    finalCash = 90_000,
                    finalPmf = 85,
                    finalFounderStability = 80,
                    summaryAr = "نهاية ناجحة",
                    legacyScore = 4600,
                    averageGrade = 97,
                )
            ),
        )

        val updated = CareerAchievementsCatalog.evaluateCareerUpdate(baseProfile, r0, r1, archive)
        assertEquals(1L, updated.totalTicketsSolved)
        assertEquals(1L, updated.totalCampaignsCompleted)
        assertEquals(6L, updated.bestEndlessWave)
        assertTrue("ach_first_ticket" in updated.unlockedAchievementIds)
        assertTrue("ach_perfect_shift" in updated.unlockedAchievementIds)
        assertTrue("ach_subnet_guardian" in updated.unlockedAchievementIds)
        assertTrue("ach_chapter_two" in updated.unlockedAchievementIds)
        assertTrue("ach_full_campaign" in updated.unlockedAchievementIds)
        assertTrue("ach_endless_wave_5" in updated.unlockedAchievementIds)
        assertTrue("ach_high_score" in updated.unlockedAchievementIds)

        // Next run back in Month 1 must preserve previously unlocked achievements
        val rReset = SimEngine.createNewRun("ACH-2")
        val afterReset = CareerAchievementsCatalog.evaluateCareerUpdate(updated, null, rReset, archive)
        assertTrue("ach_subnet_guardian" in afterReset.unlockedAchievementIds)
        assertTrue("ach_full_campaign" in afterReset.unlockedAchievementIds)
    }

    @Test
    fun `first shift tutorial progresses across 4 live steps and hides when completed`() {
        val fresh = SimEngine.createNewRun("TUT-1")
        val step1 = FirstShiftTutorialEngine.evaluate(
            run = fresh,
            tutorialCompleted = false,
            dismissedInSession = false,
            liveChecksExpandedOnce = false,
        )
        assertEquals(FirstShiftTutorialStep.OPEN_FIRST_TICKET, step1?.currentStep)

        val opened = SimEngine.openTicket(fresh)
        val step2 = FirstShiftTutorialEngine.evaluate(
            run = opened,
            tutorialCompleted = false,
            dismissedInSession = false,
            liveChecksExpandedOnce = false,
        )
        assertEquals(FirstShiftTutorialStep.INSPECT_LIVE_CHECKS, step2?.currentStep)

        val step3 = FirstShiftTutorialEngine.evaluate(
            run = opened,
            tutorialCompleted = false,
            dismissedInSession = false,
            liveChecksExpandedOnce = true,
        )
        assertEquals(FirstShiftTutorialStep.APPLY_FIX_IN_TOOL, step3?.currentStep)

        val inNote = opened.copy(beat = LoopBeat.RESOLVE_NOTE)
        val step4 = FirstShiftTutorialEngine.evaluate(
            run = inNote,
            tutorialCompleted = false,
            dismissedInSession = false,
            liveChecksExpandedOnce = true,
        )
        assertEquals(FirstShiftTutorialStep.SUBMIT_RESOLVE_NOTE, step4?.currentStep)

        assertNull(
            FirstShiftTutorialEngine.evaluate(
                run = opened,
                tutorialCompleted = true,
                dismissedInSession = false,
                liveChecksExpandedOnce = false,
            )
        )
        assertNull(
            FirstShiftTutorialEngine.evaluate(
                run = opened.copy(month = 2),
                tutorialCompleted = false,
                dismissedInSession = false,
                liveChecksExpandedOnce = false,
            )
        )
        assertNull(
            FirstShiftTutorialEngine.evaluate(
                run = opened.copy(
                    decisionLog = listOf(
                        DecisionLogEntry(
                            month = 1,
                            cardId = "d",
                            chosenOptionId = "o",
                            chosenLabelAr = "خ",
                            alternativeLabelAr = "ب",
                            causeLineAr = "أثر",
                            severity = Severity.CALM,
                            cashAfter = 50_000,
                        )
                    )
                ),
                tutorialCompleted = false,
                dismissedInSession = false,
                liveChecksExpandedOnce = false,
            )
        )
    }

    @Test
    fun `storage manager isolates 3 save slots and merges local and cloud archives`() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = GameStorageManager(ctx.filesDir)

        val run1 = SimEngine.createNewRun("SLOT-1-SEED").copy(month = 3, cash = 21_000)
        val run2 = SimEngine.createNewRun("SLOT-2-SEED").copy(month = 9, cash = 44_000)
        storage.persistRun(run1, SaveSlotIds.SLOT_1)
        storage.persistRun(run2, SaveSlotIds.SLOT_2)

        assertEquals(3, storage.readSlotRun(SaveSlotIds.SLOT_1)?.second?.month)
        assertEquals(9, storage.readSlotRun(SaveSlotIds.SLOT_2)?.second?.month)
        assertNull(storage.readSlotRun(SaveSlotIds.SLOT_3))

        val metas = storage.listLocalSlotMetasSync()
        assertEquals(3, metas.size)
        assertTrue(metas[0].hasRun)
        assertTrue(metas[1].hasRun)
        assertFalse(metas[2].hasRun)

        storage.deleteSlotRun(SaveSlotIds.SLOT_2)
        assertNull(storage.readSlotRun(SaveSlotIds.SLOT_2))
        assertEquals(3, storage.readSlotRun(SaveSlotIds.SLOT_1)?.second?.month)

        val localArch = ArchiveStore(
            entries = listOf(
                ArchiveEntry(
                    id = "a1",
                    seedCode = "S1",
                    finalMonth = 12,
                    finalChapter = Chapter.GARAGE,
                    ending = FailureEnding.CASH_DEPLETION,
                    wonCampaign = false,
                    finalCash = 0,
                    finalPmf = 20,
                    finalFounderStability = 30,
                    summaryAr = "م1",
                    legacyScore = 900,
                )
            ),
            unlockedMedals = listOf("m_local"),
        )
        val cloudEntries = listOf(
            ArchiveEntry(
                id = "a2",
                seedCode = "S2",
                finalMonth = 60,
                finalChapter = Chapter.LEGACY,
                ending = null,
                wonCampaign = true,
                finalCash = 80_000,
                finalPmf = 90,
                finalFounderStability = 85,
                summaryAr = "م2",
                legacyScore = 4800,
                medalsEarned = listOf("m_cloud"),
            ),
        )
        val merged = storage.mergeArchives(localArch, cloudEntries)
        assertEquals(2, merged.entries.size)
        assertTrue("m_local" in merged.unlockedMedals)
        assertTrue("m_cloud" in merged.unlockedMedals)
    }

    @Test
    fun `all new account, achievement, and tutorial strings satisfy Neutral MSA RegisterRules`() {
        val linesToAudit = buildList {
            add(TagAr.AUTH_GATE_TITLE)
            add(TagAr.AUTH_GATE_SUBTITLE)
            add(TagAr.AUTH_SIGN_IN_GOOGLE_CTA)
            add(TagAr.ONBOARDING_TITLE)
            add(TagAr.ONBOARDING_SUBTITLE)
            add(TagAr.ONBOARDING_DISPLAY_NAME_LABEL)
            add(TagAr.ONBOARDING_COMPANY_NAME_LABEL)
            add(TagAr.ONBOARDING_EMBLEM_LABEL)
            add(TagAr.ONBOARDING_SPEC_LABEL)
            add(TagAr.ONBOARDING_SUBMIT_CTA)
            add(TagAr.MERGE_TITLE)
            add(TagAr.MERGE_SUBTITLE)
            add(TagAr.MERGE_PICK_NEWEST_CTA)
            add(TagAr.MERGE_PICK_LOCAL_CTA)
            add(TagAr.MERGE_PICK_CLOUD_CTA)
            add(TagAr.SAVE_SLOTS_TITLE)
            add(TagAr.SAVE_SLOTS_SUBTITLE)
            add(TagAr.CAREER_PROFILE_TITLE)
            add(TagAr.CAREER_ACHIEVEMENTS_TITLE)
            add(TagAr.LEADERBOARD_TITLE)
            add(TagAr.LEADERBOARD_SUBTITLE)
            add(TagAr.TUTORIAL_HEADER)
            add(TagAr.TUTORIAL_SKIP_CTA)
            add(TagAr.TUTORIAL_REPLAY_CTA)
            FounderEmblem.entries.forEach { add(it.labelAr) }
            FounderSpecialization.entries.forEach {
                add(it.titleAr)
                add(it.bonusNoteAr)
            }
            CareerAchievementsCatalog.all.forEach {
                add(it.titleAr)
                add(it.summaryAr)
            }
            FirstShiftTutorialStep.entries.forEach {
                add(it.titleAr)
                add(it.instructionAr)
            }
        }

        linesToAudit.forEach { line ->
            val violations = RegisterRules.auditText(line)
            assertTrue("Register violation in '$line': $violations", violations.isEmpty())
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `unauthenticated auth gate flows through google sign in, onboarding, and local cloud merge`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saveDir = File(ctx.filesDir, "dvos_saves").apply {
            deleteRecursively()
            mkdirs()
        }
        val uid = "new_founder_uid_01"
        val localRun = SimEngine.createNewRun("LOCAL-M4").copy(month = 4, cash = 28_500)
        check(SaveCodec.writeRunAtomic(File(saveDir, "run_v1.json"), localRun).isSuccess)

        val (authRepo, gateway) = TestCloudHarness.installSignedOutTestSession()
        val cloudRun = SimEngine.createNewRun("CLOUD-M2").copy(month = 2, cash = 15_000)
        gateway.seedSlotRun(uid, 1, cloudRun, updatedAtMs = 1_000L)
        gateway.seedArchiveEntry(
            uid,
            ArchiveEntry(
                id = "cloud_arch_01",
                seedCode = "CLOUD-OLD",
                finalMonth = 18,
                finalChapter = Chapter.VALLEY,
                ending = FailureEnding.MENTAL_COLLAPSE,
                wonCampaign = false,
                finalCash = 4000,
                finalPmf = 40,
                finalFounderStability = 0,
                summaryAr = "نهاية قديمة في السحابة",
                legacyScore = 1500,
            ),
        )

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("auth_gate_screen").assertIsDisplayed()
            composeRule.assertTappableHeight("google_sign_in_button")

            // Simulate Credential Manager + Firebase Google credential completion
            authRepo.simulateSignIn(
                AuthSession(
                    uid = uid,
                    googleDisplayName = "Tareq Founder",
                    googleEmail = "tareq@deathvalleyos.test",
                )
            )
            composeRule.waitForIdle()

            // First-time founder onboarding appears
            composeRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("onboarding_display_name_input").performTextInput("يزن المؤسس")
            composeRule.onNodeWithTag("onboarding_company_name_input").performTextInput("مختبر الصحراء")
            composeRule.onNodeWithTag("onboarding_emblem_${FounderEmblem.FALCON.id}").performScrollTo().performClick()
            composeRule.onNodeWithTag("onboarding_spec_${FounderSpecialization.SECURITY_ANALYST.id}").performScrollTo().performClick()
            composeRule.onNodeWithTag("onboarding_submit_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Local-vs-cloud merge dialog appears because both local run_v1 (M4) and cloud slot_1 (M2) exist
            composeRule.onNodeWithTag("merge_progress_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("merge_local_card").assertExists()
            composeRule.onNodeWithTag("merge_cloud_card").assertExists()
            // The merge screen scrolls; measure the button after bringing it into view.
            composeRule.onNodeWithTag("merge_pick_newest_button").performScrollTo()
            composeRule.assertTappableHeight("merge_pick_newest_button")
            composeRule.onNodeWithTag("merge_pick_newest_button").performClick()
            composeRule.waitForIdle()

            // The merge runs through the cloud gateway, so the command loop appears after the
            // sync settles rather than on the next frame.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithTag("ticket_queue").fetchSemanticsNodes().isNotEmpty()
            }
            // Lands inside active command loop keeping Month 4 newest progress
            composeRule.onNodeWithTag("ticket_queue").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `first shift interactive tutorial steps advance, skip, and replay from career profile`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        File(ctx.filesDir, "dvos_saves").deleteRecursively()
        TestCloudHarness.installSignedInTestSession(tutorialCompleted = false)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Step 1/4: Open first ticket
            composeRule.onNodeWithTag("first_shift_tutorial_banner").assertIsDisplayed()
            composeRule.onNodeWithText("1/4", substring = true).assertExists()

            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Step 2/4: Inspect live checks
            composeRule.onNodeWithTag("first_shift_tutorial_banner").assertIsDisplayed()
            composeRule.onNodeWithText("2/4", substring = true).assertExists()

            composeRule.onNodeWithTag("live_checks_toggle_button").performClick()
            composeRule.waitForIdle()

            // Step 3/4: Apply fix in tool
            composeRule.onNodeWithTag("first_shift_tutorial_banner").assertIsDisplayed()
            composeRule.onNodeWithText("3/4", substring = true).assertExists()

            // Skip hides tutorial
            composeRule.onNodeWithTag("tutorial_skip_button").performClick()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithTag("first_shift_tutorial_banner").fetchSemanticsNodes().isEmpty())

            // Navigate to Career Profile and replay tutorial
            composeRule.onNodeWithTag("nav_departments").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dept_tile_career_profile").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("career_profile_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("replay_tutorial_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Banner returns in COMMAND
            composeRule.onNodeWithTag("first_shift_tutorial_banner").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `multi-slot saves, career achievements, global leaderboard, and sign out work end to end`() {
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
            // Switching slots loads off the main thread; wait for the campaign it lands on before
            // navigating again, instead of racing the load.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithTag("ticket_queue").fetchSemanticsNodes().isNotEmpty()
            }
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
