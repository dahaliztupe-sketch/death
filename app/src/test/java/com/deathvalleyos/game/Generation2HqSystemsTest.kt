package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CheckKind
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.NoteGrader
import com.deathvalleyos.game.sim.NoteQuickDraftFactory
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketGrader
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class Generation2HqSystemsTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun useReducedMotion() = NoteTestSupport.enableReducedMotion()

    private lateinit var context: Context
    private lateinit var saveDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        saveDir = File(context.filesDir, "dvos_saves")
        saveDir.deleteRecursively()
    }

    @After
    fun tearDown() {
        saveDir.deleteRecursively()
    }

    @Test
    fun `cascading outage, firewall rules, SIEM containment, and multi-stage tickets resolve end-to-end via UI actions and FakeShell`() {
        val cascadeTicket = TicketData.findById("tkt_g_04_sync_and_share")!!
        val baseRun = SimEngine.createNewRun("GEN2-SEC").let { r ->
            r.copy(month = 3, activeShift = r.activeShift!!.copy(queueTicketIds = listOf(cascadeTicket.id)))
        }
        var run = SimEngine.openTicket(baseRun, cascadeTicket.id)
        val initialShift = run.activeShift!!

        assertTrue("Expected cascading outage active initially", initialShift.cascadingOutageActive)
        assertEquals("AUTH-01", initialShift.cascadingRootHostname)
        assertEquals(0, initialShift.activeTicketStageIndex)
        assertEquals(2, cascadeTicket.stages.size)

        // Stage 1: Fix file shares & services on FILE-03 -> auto-advances to Stage 2 targeting AUTH-01!
        run = SimEngine.executeConsoleCommand(run, "start smb_share")
        run = SimEngine.executeConsoleCommand(run, "start backup_daemon")
        run = SimEngine.executeConsoleCommand(run, "grant media_drop layla read")

        assertEquals(1, run.activeShift!!.activeTicketStageIndex)
        assertTrue(0 in run.activeShift!!.stageCompletedFlags)
        assertEquals("AUTH-01", run.activeShift!!.inspectedHostname)

        // Stage 2: Open Firewall/SIEM panel, block IP, contain SIEM alert, deny risky port, and restore upstream AUTH-01
        run = SimEngine.openFirewallSiem(run)
        assertEquals(LoopBeat.FIREWALL_SIEM, run.beat)
        run = SimEngine.blockSuspiciousIp(run, "198.51.100.77")
        run = SimEngine.containSiemEntry(run, "siem_ext_brute")
        run = SimEngine.executeConsoleCommand(run, "fw deny fw_ldap_389")
        run = SimEngine.executeConsoleCommand(run, "restore AUTH-01")

        val shiftAfter = run.activeShift!!
        assertFalse("Expected cascading outage cleared after restoring AUTH-01", shiftAfter.cascadingOutageActive)
        assertTrue(
            cascadeTicket.checks.filter { !it.forbidden }.all {
                TicketGrader.evaluateCheck(it, shiftAfter.activeDevice!!, shiftAfter.hqNodes)
            },
        )
    }

    @Test
    fun `note quick-draft chips score high with diagnostic selections and low with distractors`() {
        TicketData.allTickets.forEach { ticket ->
            val device = com.deathvalleyos.game.sim.DeviceFactory.starterForTicket(ticket)
            val chips = NoteQuickDraftFactory.chipsFor(ticket, device)
            val goodNote = ResolveNoteDraft(
                problem = chips.problemChips.first(),
                cause = chips.causeChips.first(),
                fix = chips.fixChips.first(),
                verification = chips.verificationChips.first(),
            )
            val goodScore = NoteGrader.score(goodNote, ticket)
            assertTrue("Expected >= 85 for quick-draft chips on ${ticket.id}, got $goodScore", goodScore >= 85)

            val distractorNote = ResolveNoteDraft(
                problem = chips.problemChips.last(),
                cause = chips.causeChips.last(),
                fix = chips.fixChips.last(),
                verification = chips.verificationChips.last(),
            )
            val distractorScore = NoteGrader.score(distractorNote, ticket)
            assertTrue(
                "Expected distractor score ($distractorScore) significantly below good score ($goodScore) on ${ticket.id}",
                distractorScore <= 55,
            )
        }
    }

    @Test
    fun `specialist hiring, training levels 1 to 3, and room assignment grant measurable SLA and delegation buffs`() {
        val base = SimEngine.createNewRun("GEN2-TEAM").copy(cash = 90_000)
        val candidates = SimEngine.availableSpecialistCandidates(base)
        assertTrue(candidates.size >= 4)

        val hana = candidates.first { it.id == "spec_hana" }
        assertTrue(SimEngine.canHireSpecialist(base, hana.id))
        var run = SimEngine.hireSpecialist(base, hana.id)
        assertEquals(base.cash - BalanceConfig.SPECIALIST_HIRE_BONUS_COST, run.cash)
        assertTrue(run.activeEmployees().any { it.id == "spec_hana" })

        // Train Hana 1 -> 2 -> 3
        run = SimEngine.trainSpecialist(run, "spec_hana")
        run = SimEngine.trainSpecialist(run, "spec_hana")
        val hanaTrained = run.activeEmployees().first { it.id == "spec_hana" }
        assertEquals(3, hanaTrained.trainingLevel)
        assertFalse(SimEngine.canTrainSpecialist(run, "spec_hana"))

        // Reassign Tariq to reception & check printer ticket SLA / delegation score boost
        val printerTicket = TicketData.findById("tkt_g_02_print_jam")!!
        val beforeRoomShift = SimEngine.openTicket(base, printerTicket.id).activeShift!!.slaTotalSeconds
        run = SimEngine.assignSpecialistToRoom(run, "tariq", "zone_reception")
        val afterRoomShift = SimEngine.openTicket(run, printerTicket.id).activeShift!!.slaTotalSeconds
        assertTrue("Expected SLA bonus from Helpdesk Lead + room assignment ($afterRoomShift > $beforeRoomShift)", afterRoomShift > beforeRoomShift)

        val delegated = SimEngine.delegateTicket(run, printerTicket.id, "tariq")
        val grade = delegated.activeShift!!.completedGrades.last()
        assertTrue("Expected strong delegation score with matching room + architect, got ${grade.totalScore}", grade.totalScore >= 76)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `360dp RTL renders FirewallSiem tab, ResolveNote quick chips, Team specialist recruitment, and HQ map buttons`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Open ticket -> Firewall/SIEM tab -> ResolveNote quick chips -> Submit
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("tool_tab_firewall").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("firewall_siem_view").assertIsDisplayed()

            composeRule.onNodeWithTag("fw_open_note_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("resolve_note").assertIsDisplayed()
            NoteTestSupport.awaitNoteReady(composeRule)
            composeRule.onNodeWithTag("note_chip_problem_0").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("note_field_cause").performScrollTo()
                .performTextInput("سبب العطل توقف الخدمة وقفل الحساب")
            composeRule.onNodeWithTag("note_field_fix").performScrollTo()
                .performTextInput("تم فحص الحساب وإصلاح الإعداد عبر الطرفية")
            composeRule.onNodeWithTag("note_field_verification").performScrollTo()
                .performTextInput("تم التحقق من استقرار الخدمة بعد التنفيذ")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("submit_resolution_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("grade_card").performScrollTo().assertIsDisplayed()

            // Check Corporate HQ Map quick firewall launcher
            composeRule.onNodeWithTag("toggle_map_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("pixel_office_canvas").assertIsDisplayed()
            composeRule.onNodeWithTag("hq_open_firewall_button").performScrollTo().assertIsDisplayed()

            // Navigate to Team tab -> hire specialist & train & assign room
            composeRule.onNodeWithTag("nav_team").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("team_recruitment_section").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("hire_specialist_spec_nour").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("team_person_card_spec_nour").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("team_train_tariq").performScrollTo().performClick()
            composeRule.onNodeWithTag("assign_room_tariq_zone_helpdesk").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w900dp-h600dp")
    fun `900x600 tablet RTL renders FirewallSiem and ResolveNote chips beside HQ summary pane`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("tool_tab_firewall").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodes(hasTestTag("tablet_split_pane")).fetchSemanticsNodes().isNotEmpty())
            composeRule.onNodeWithTag("firewall_siem_view").performScrollTo().assertIsDisplayed()
        }
    }
}
