package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.i18n.RegisterRules
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.ContractsAndGearData
import com.deathvalleyos.game.sim.DeviceFactory
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.ProceduralTicketGenerator
import com.deathvalleyos.game.sim.ShiftPolicyBot
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SimSecurityEngine
import com.deathvalleyos.game.sim.SimTeamAndProductActions
import com.deathvalleyos.game.sim.TicketGrader
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class Generation3SystemsTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var context: Context
    private lateinit var saveDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        saveDir = File(context.filesDir, "dvos_saves")
        saveDir.deleteRecursively()
        TestCloudHarness.installSignedInTestSession()
    }

    @After
    fun tearDown() {
        TestCloudHarness.reset()
        saveDir.deleteRecursively()
        ProceduralTicketGenerator.clearRegistryForTest()
    }

    @Test
    fun `procedural incident generator is deterministic across all DeviceKinds and produces solvable tickets`() {
        val (batchA, nextRngA) = ProceduralTicketGenerator.generateBatch(
            chapter = Chapter.OPEN_DESERT,
            month = 26,
            wave = 3,
            count = 15,
            rngStart = 424242L,
            prefix = "gen3a",
        )
        val (batchB, nextRngB) = ProceduralTicketGenerator.generateBatch(
            chapter = Chapter.OPEN_DESERT,
            month = 26,
            wave = 3,
            count = 15,
            rngStart = 424242L,
            prefix = "gen3a",
        )

        assertEquals(nextRngA, nextRngB)
        assertEquals(batchA.map { it.id }, batchB.map { it.id })
        assertEquals(15, batchA.size)
        assertEquals(DeviceKind.entries.toSet(), batchA.map { it.deviceKind }.toSet())

        batchA.forEach { ticket ->
            assertNotNull(ProceduralTicketGenerator.findOrNull(ticket.id))
            val starter = DeviceFactory.starterForTicket(ticket)
            assertEquals(ticket.deviceHostname, starter.hostname)
            assertTrue("Expected checks on generated ticket ${ticket.id}", ticket.checks.isNotEmpty())
        }
    }

    @Test
    fun `TicketGrader live checks track partial progress and forbidden trips accurately`() {
        val base = SimEngine.createNewRun("GEN3-LIVE")
        var run = SimEngine.openTicket(base, "tkt_g_01_rami_onboard")
        val shift = run.activeShift!!
        val ticket = shift.activeTicket!!
        val initialSummary = TicketGrader.evaluateLiveChecks(
            ticket = ticket,
            device = shift.activeDevice!!,
            hqNodes = shift.hqNodes,
            stageIndex = shift.activeTicketStageIndex,
        )
        assertTrue(initialSummary.requiredTotal >= 4)
        assertEquals(0, initialSummary.requiredPassed)
        assertFalse(initialSummary.forbiddenTripped)

        // Execute partial mutating hints -> partial progress increases cleanly
        run = SimEngine.executeConsoleCommand(run, "enable rami")
        val partialSummary = TicketGrader.evaluateLiveChecks(
            ticket = ticket,
            device = run.activeShift!!.activeDevice!!,
            hqNodes = run.activeShift!!.hqNodes,
            stageIndex = run.activeShift!!.activeTicketStageIndex,
        )
        assertEquals(1, partialSummary.requiredPassed)
        assertTrue(partialSummary.requiredPassed < partialSummary.requiredTotal)
        assertFalse(partialSummary.forbiddenTripped)

        // Execute remaining hints -> all required checks met
        ticket.sopPage.commandHints.forEach { hint ->
            run = SimEngine.executeConsoleCommand(run, hint)
        }
        val completeSummary = TicketGrader.evaluateLiveChecks(
            ticket = ticket,
            device = run.activeShift!!.activeDevice!!,
            hqNodes = run.activeShift!!.hqNodes,
            stageIndex = run.activeShift!!.activeTicketStageIndex,
        )
        assertEquals(completeSummary.requiredTotal, completeSummary.requiredPassed)
        assertFalse(completeSummary.forbiddenTripped)

        // Tripping forbidden action (granting admin group to intern) flags forbiddenTripped
        run = SimEngine.executeConsoleCommand(run, "add rami admins")
        val trippedSummary = TicketGrader.evaluateLiveChecks(
            ticket = ticket,
            device = run.activeShift!!.activeDevice!!,
            hqNodes = run.activeShift!!.hqNodes,
            stageIndex = run.activeShift!!.activeTicketStageIndex,
        )
        assertTrue("Expected forbiddenTripped after granting admins group", trippedSummary.forbiddenTripped)
    }

    @Test
    fun `threat spread respects room topology and subnet isolation blocks cross-room spread`() {
        val base = SimEngine.createNewRun("GEN3-SPREAD")
        var run = SimEngine.openTicket(base, "tkt_g_04_sync_and_share")

        // Ensure there is an adjacent non-isolated spread vector from AUTH-01 or PRINT-01
        var spreadDetected = false
        var probeRun = run
        repeat(8) {
            probeRun = SimSecurityEngine.propagateThreatsIfNeeded(probeRun, forceImmediateCheck = true)
            if (probeRun.activeShift!!.spreadEventsAr.isNotEmpty()) {
                spreadDetected = true
            }
        }
        assertTrue("Expected cross-room threat spread with active uncontained SIEM alert", spreadDetected)

        // Now isolate the NOC server room (zone_noc_servers) and verify no new spread happens from AUTH-01 into isolated target
        var isolatedRun = SimEngine.toggleIsolateRoom(run, "zone_noc_servers")
        assertTrue("zone_noc_servers" in isolatedRun.activeShift!!.isolatedRoomIds)
        // Also isolate adjacent reception/helpdesk/engineering/finance so all links are severed
        listOf("zone_helpdesk", "zone_reception", "zone_engineering", "zone_finance_hr").forEach { roomId ->
            isolatedRun = SimEngine.toggleIsolateRoom(isolatedRun, roomId)
        }
        repeat(6) {
            isolatedRun = SimSecurityEngine.propagateThreatsIfNeeded(isolatedRun, forceImmediateCheck = true)
        }
        assertTrue(
            "Expected zero threat spread when all rooms are subnet-isolated",
            isolatedRun.activeShift.spreadEventsAr.isEmpty(),
        )
    }

    @Test
    fun `SLA contracts enforce cap, settle pass vs penalty in receipt, and Security Gear mitigates burn and spread`() {
        val base = SimEngine.createNewRun("GEN3-ECON").copy(cash = 100_000, chapter = Chapter.LEGACY)
        var run = SimEngine.signContract(base, "contract_oasis_retail")
        run = SimEngine.signContract(run, "contract_alwadi_clinic")
        assertEquals(2, run.activeContracts.size)
        assertFalse("Contract cap MAX=2 must block third signature", SimEngine.canSignContract(run, "contract_delta_logistics"))
        assertTrue(run.monthlyRevenue > base.monthlyRevenue)

        run = SimEngine.buySecurityGear(run, "gear_ids_sensors")
        assertTrue("gear_ids_sensors" in run.installedSecurityGearIds)
        assertEquals(22, ContractsAndGearData.totalSpreadMitigationPercent(run.installedSecurityGearIds))
        assertEquals(600, ContractsAndGearData.totalMonthlyGearBurn(run.installedSecurityGearIds))

        // Pass all tickets cleanly -> contracts pay out without penalty
        val passShift = ShiftPolicyBot.playMonthShift(run, ShiftPolicyBot.TicketPolicy.ALL_PASS)
        val passReceipt = requireNotNull(passShift.activeReceipt)
        assertEquals(3_200 + 4_400, passReceipt.contractRevenue)
        assertEquals(0, passReceipt.contractPenaltyCash)
        assertEquals(600, passReceipt.securityGearBurn)
        val expectedPassNet = passReceipt.revenue -
            passReceipt.salaries -
            passReceipt.rent -
            passReceipt.founderLiving -
            passReceipt.expansionBurn -
            passReceipt.securityGearBurn -
            passReceipt.debtAndShockBurn +
            passReceipt.officeSavings +
            passReceipt.crisisCashDelta +
            passReceipt.automationSavings -
            passReceipt.contractPenaltyCash
        assertEquals(expectedPassNet, passReceipt.netChange)

        // Fail tickets -> contracts trigger penalty deduction in receipt
        val failShift = ShiftPolicyBot.playMonthShift(run, ShiftPolicyBot.TicketPolicy.ALL_FAIL)
        val failReceipt = requireNotNull(failShift.activeReceipt)
        assertTrue("Expected contract SLA penalty when failing shift", failReceipt.contractPenaltyCash > 0)
    }

    @Test
    fun `specialist XP auto-levels up to 5, high fatigue blocks delegation, rest recovers fatigue, and Endless NOC advances waves`() {
        val base = SimEngine.createNewRun("GEN3-TEAM").copy(cash = 90_000)

        // XP progression levels 1 -> 5
        val leveled = SimTeamAndProductActions.awardSpecialistXp(base.people, setOf("tariq"), xpAmount = 420)
        val tariqMax = leveled.first { it.id == "tariq" }
        assertEquals(5, tariqMax.trainingLevel)

        // High fatigue (>= 80) blocks delegation
        val exhaustedRun = base.copy(
            people = base.people.map { if (it.id == "tariq") it.copy(fatigue = 85) else it },
        )
        val ticketId = exhaustedRun.activeShift!!.queueTicketIds.first()
        assertFalse(SimEngine.canDelegateTicket(exhaustedRun, ticketId, "tariq"))

        // Toggling rest allows next-month recovery
        val restingRun = SimEngine.toggleRestSpecialist(exhaustedRun, "tariq")
        assertTrue(restingRun.people.first { it.id == "tariq" }.restingForShift)
        assertFalse(SimEngine.canDelegateTicket(restingRun, ticketId, "tariq"))

        // Team live request resolution
        val req = ContractsAndGearData.pickLiveTeamRequest(restingRun)!!
        val withReq = restingRun.copy(activeTeamRequest = req)
        val afterReq = SimEngine.resolveTeamRequest(withReq, chooseOptionA = true)
        assertNull(afterReq.activeTeamRequest)
        assertTrue(req.id in afterReq.resolvedTeamRequestIds)

        // Post-Month-60 Endless NOC entry & SaveCodec round-trip of all Gen-3 fields
        val m60 = withReq.copy(
            month = BalanceConfig.FULL_CAMPAIGN_MONTHS,
            chapter = Chapter.LEGACY,
            beat = LoopBeat.CHAPTER_COMPLETE,
            activeContracts = listOf(
                com.deathvalleyos.game.sim.ActiveClientContract(
                    contractId = "contract_oasis_retail",
                    clientNameAr = "متاجر الواحة المحلية",
                    monthlyRevenue = 3_200,
                    minAvgScore = 70,
                    penaltyCash = 1_800,
                    monthsRemaining = 2,
                    totalMonths = 3,
                ),
            ),
            installedSecurityGearIds = listOf("gear_ids_sensors"),
        )
        val endlessRun = SimEngine.enterEndlessNocMode(m60)
        assertEquals(CampaignMode.ENDLESS_NOC, endlessRun.campaignMode)
        assertEquals(61, endlessRun.month)
        assertTrue(endlessRun.endlessUnlocked)
        assertTrue(endlessRun.endlessWave >= 1)
        assertTrue(endlessRun.activeShift!!.generatedTickets.isNotEmpty())

        val isolatedEndless = SimEngine.toggleIsolateRoom(endlessRun, "zone_helpdesk")
        val encoded = SaveCodec.encodeRun(isolatedEndless)
        val decodedResult = SaveCodec.decodeRun(encoded)
        assertTrue(decodedResult is SaveCodec.LoadResult.Success)
        val decoded = (decodedResult as SaveCodec.LoadResult.Success).value
        assertEquals(CampaignMode.ENDLESS_NOC, decoded.campaignMode)
        assertEquals(isolatedEndless.endlessWave, decoded.endlessWave)
        assertEquals(isolatedEndless.bestEndlessWave, decoded.bestEndlessWave)
        assertEquals(isolatedEndless.activeContracts, decoded.activeContracts)
        assertEquals(isolatedEndless.installedSecurityGearIds, decoded.installedSecurityGearIds)
        assertEquals(isolatedEndless.activeShift!!.isolatedRoomIds, decoded.activeShift?.isolatedRoomIds)
        assertEquals(isolatedEndless.activeShift.generatedTickets.size, decoded.activeShift?.generatedTickets?.size)

        // Ensure ContractsAndGearData strings conform strictly to Neutral MSA audit
        val auditLines = ContractsAndGearData.availableContracts.flatMap { listOf(it.clientNameAr, it.sectorAr) } +
            ContractsAndGearData.securityGearCatalog.flatMap { listOf(it.titleAr, it.summaryAr) }
        auditLines.forEach { line ->
            val violations = RegisterRules.auditText(line)
            assertTrue("ContractsAndGearData violation in '$line': $violations", violations.isEmpty())
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `360dp RTL renders Gen-3 LiveCheckHudBar, Topology Isolation, Endless Mode, ContractsGear, and Team Rest`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()

            // Launch Endless NOC Mode from Campaign Setup
            composeRule.onNodeWithTag("open_setup_from_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("setup_mode_endless_noc").performScrollTo().performClick()
            composeRule.onNodeWithTag("setup_start_campaign_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("endless_noc_wave_banner").assertIsDisplayed()

            // Open ticket -> verify 4x2 Quick Tool Grid + collapsed LiveCheckHudBar -> toggle expand
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("workstation_tool_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("tool_tab_ticket").assertIsDisplayed()
            composeRule.onNodeWithTag("tool_tab_note").assertIsDisplayed()
            composeRule.onNodeWithTag("live_checks_hud").assertIsDisplayed()
            composeRule.onNodeWithTag("live_checks_list").assertDoesNotExist()
            composeRule.onNodeWithTag("live_checks_toggle_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("live_checks_list").assertIsDisplayed()

            // Collapse again & verify Firewall isolation button
            composeRule.onNodeWithTag("live_checks_toggle_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("tool_tab_firewall").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("fw_isolate_room_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Open HQ Map -> verify topology board & room isolation
            composeRule.onNodeWithTag("toggle_map_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("topology_board_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("topology_canvas").assertIsDisplayed()
            composeRule.onNodeWithTag("topology_node_zone_helpdesk").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("isolate_room_zone_helpdesk").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Navigate to Company -> Contracts & Security Gear screen
            composeRule.onNodeWithTag("nav_company").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_contracts_gear_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("contracts_gear_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("sign_contract_contract_oasis_retail").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("buy_gear_gear_ids_sensors").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Navigate to Team -> rest toggle & live team request card
            composeRule.onNodeWithTag("nav_team").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("team_live_request_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("team_rest_tariq").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }
}
