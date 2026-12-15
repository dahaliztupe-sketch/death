package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.sim.CheckKind
import com.deathvalleyos.game.sim.DeviceFactory
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.ProductSprintType
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketGrader
import com.deathvalleyos.game.sim.TicketPriority
import com.deathvalleyos.game.ui.office.OfficeFloorData
import com.deathvalleyos.game.ui.office.OfficeSprites
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WorkstationAndHqExpansionTest {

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
    }

    @Test
    fun `workday clock pause, speed cycling 1x 2x 4x, and SLA countdown behave deterministically`() {
        val run0 = SimEngine.createNewRun("CLOCK-DET-1")
        val opened = SimEngine.openTicket(run0)
        val initialShift = opened.activeShift!!
        assertEquals(1, initialShift.currentDayInMonth)
        assertEquals(3, initialShift.totalDaysInMonth)
        assertFalse(initialShift.clockPaused)
        assertEquals(1, initialShift.clockSpeed)
        assertEquals("08:30", SimEngine.formatWorkdayClock(510))

        val ticked1x = SimEngine.tickWorkdayClock(opened, elapsedSteps = 1)
        assertEquals(initialShift.workdayMinute + 1, ticked1x.activeShift!!.workdayMinute)
        assertEquals(initialShift.slaSecondsRemaining - 15, ticked1x.activeShift!!.slaSecondsRemaining)

        val paused = SimEngine.toggleClockPaused(ticked1x)
        assertTrue(paused.activeShift!!.clockPaused)
        val tickedPaused = SimEngine.tickWorkdayClock(paused, elapsedSteps = 3)
        assertEquals(ticked1x.activeShift!!.workdayMinute, tickedPaused.activeShift!!.workdayMinute)
        assertEquals(ticked1x.activeShift!!.slaSecondsRemaining, tickedPaused.activeShift!!.slaSecondsRemaining)

        val speed2x = SimEngine.cycleClockSpeed(paused)
        assertEquals(2, speed2x.activeShift!!.clockSpeed)
        assertFalse(speed2x.activeShift!!.clockPaused)

        val speed4x = SimEngine.cycleClockSpeed(speed2x)
        assertEquals(4, speed4x.activeShift!!.clockSpeed)
        val ticked4x = SimEngine.tickWorkdayClock(speed4x, elapsedSteps = 1)
        assertEquals(speed4x.activeShift!!.workdayMinute + 4, ticked4x.activeShift!!.workdayMinute)
        assertEquals(speed4x.activeShift!!.slaSecondsRemaining - 60, ticked4x.activeShift!!.slaSecondsRemaining)
    }

    @Test
    fun `team morale and techDebt coupling adjusts SLA duration and populates dayEventsAr`() {
        val ticket = TicketData.allTickets.first()
        val base = SimEngine.createNewRun("COUPLING-TEST")
        val highMoraleLowDebt = base.copy(
            techDebt = 15,
            people = base.people.map { if (it.isEmployee) it.copy(morale = 88) else it },
        )
        val lowMoraleHighDebt = base.copy(
            techDebt = 78,
            people = base.people.map { if (it.isEmployee) it.copy(morale = 30) else it },
        )

        val openedHealthy = SimEngine.openTicket(highMoraleLowDebt, ticket.id)
        val openedStrained = SimEngine.openTicket(lowMoraleHighDebt, ticket.id)
        assertTrue(
            openedHealthy.activeShift!!.slaTotalSeconds > openedStrained.activeShift!!.slaTotalSeconds,
        )
        assertTrue(openedStrained.activeShift!!.dayEventsAr.size >= 2)
    }

    @Test
    fun `RDP, ADUC, LiveChat, and FakeShell mutate the unified SimDeviceState consistently`() {
        val tkt = TicketData.findById("tkt_g_01_rami_onboard")!!
        var run = SimEngine.openTicket(SimEngine.createNewRun("UNIFIED-TOOLS"), tkt.id)

        // Execute fixes using ADUC GUI + RDP GUI instead of FakeShell commands
        run = SimEngine.openAducPanel(run)
        assertEquals(LoopBeat.ADUC_PANEL, run.beat)
        run = SimEngine.aducToggleEnabled(run, "rami")
        run = SimEngine.aducUnlockUser(run, "rami")
        run = SimEngine.aducResetPassword(run, "rami")
        run = SimEngine.aducToggleGroup(run, "rami", "support")

        val deviceAfterAduc = run.activeShift!!.activeDevice!!
        val rami = deviceAfterAduc.users.first { it.username == "rami" }
        assertTrue(rami.enabled)
        assertFalse(rami.locked)
        assertEquals(1, rami.passwordResetCount)
        assertTrue("support" in rami.groups)

        // All required technical checks for the ticket should now evaluate true
        assertTrue(
            tkt.checks.filter { !it.forbidden }.all { TicketGrader.evaluateCheck(it, deviceAfterAduc) },
        )

        // RDP toggle VPN & Kill process & DNS fix reflect directly in FakeShell ipconfig/ps
        run = SimEngine.openRemoteDesktop(run)
        assertEquals(LoopBeat.REMOTE_DESKTOP, run.beat)
        run = SimEngine.rdpToggleVpn(run)
        run = SimEngine.rdpFixDnsAndClearProxy(run)
        run = SimEngine.rdpKillRogueProcess(run)
        run = SimEngine.executeConsoleCommand(run, "ipconfig")
        val lastLine = run.activeShift!!.activeDevice!!.consoleHistory.last()
        assertTrue("Expected vpn=up & auto DNS in ipconfig: $lastLine", lastLine.contains("vpn=up") && lastLine.contains("proxy=none"))

        // Employee Chat diagnostic answers react dynamically to ticket state
        run = SimEngine.openEmployeeChat(run)
        assertEquals(LoopBeat.EMPLOYEE_CHAT, run.beat)
        run = SimEngine.askEmployeeChatQuestion(run, "verify")
        val reply = run.activeShift!!.activeDevice!!.chatMessages.last()
        assertTrue(reply.isFromEmployee)
        assertTrue(reply.bodyAr.contains("استقر"))

        // Unsafe ticket chat security check reveals bypass flag
        val unsafeTkt = TicketData.findById("tkt_g_09_unsafe_admin")!!
        var unsafeRun = SimEngine.openTicket(SimEngine.createNewRun("UNSAFE-CHAT").copy(month = 8), unsafeTkt.id)
        unsafeRun = SimEngine.askEmployeeChatQuestion(unsafeRun, "security")
        assertTrue(unsafeRun.activeShift!!.activeDevice!!.chatMessages.last().bodyAr.contains("خارجي"))
    }

    @Test
    fun `hqZones and OfficeSprites integrity verified across all 5 corporate rooms`() {
        assertEquals(5, OfficeFloorData.hqZones.size)
        assertEquals(15, OfficeSprites.allSprites.size)
        OfficeSprites.allSprites.forEach { (_, rows) ->
            assertEquals(16, rows.size)
            rows.forEach { row -> assertEquals(12, row.length) }
        }
        DeviceKind.entries.forEach { kind ->
            val zoneId = OfficeFloorData.zoneIdForDevice(kind)
            assertNotEquals("", zoneId)
            assertTrue(OfficeFloorData.hqZones.any { it.id == zoneId })
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `workstation RDP, ADUC, EmployeeChat, Clock Controls, and Corporate HQ Map work cleanly at 360x640 RTL`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Toggle clock speed & pause
            composeRule.onNodeWithTag("clock_speed_button").performClick()
            composeRule.onNodeWithTag("clock_pause_button").performClick()
            composeRule.waitForIdle()

            // Open Ticket -> Employee Chat -> ADUC -> Remote Desktop
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()

            composeRule.onNodeWithTag("open_chat_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("employee_chat_view").assertIsDisplayed()
            composeRule.onNodeWithTag("chat_ask_symptom").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("tool_tab_aduc").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("aduc_panel_view").assertIsDisplayed()

            composeRule.onNodeWithTag("tool_tab_rdp").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("remote_desktop_view").assertIsDisplayed()
            composeRule.onNodeWithTag("rdp_toggle_vpn_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Open Corporate HQ Map and click NOC zone + quick launch terminal
            composeRule.onNodeWithTag("toggle_map_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("map_overview_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("hq_zone_zone_noc_servers").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("hq_zone_detail_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("hq_open_terminal_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("device_console").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w900dp-h600dp")
    fun `tablet 900x600 RTL displays split-pane HQ workstation alongside active shift queue`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            assertTrue(composeRule.onAllNodes(hasTestTag("tablet_split_pane")).fetchSemanticsNodes().isNotEmpty())
            composeRule.onNodeWithTag("tablet_split_pane").assertIsDisplayed()
            composeRule.onNodeWithTag("ticket_queue").assertIsDisplayed()
        }
    }

    @Test
    fun `interconnected HQ nodes, terminal network commands, and cross-room incident logs synchronize cleanly`() {
        val tkt = TicketData.findById("tkt_g_01_rami_onboard")!!
        var run = SimEngine.openTicket(SimEngine.createNewRun("HQ-NET-1"), tkt.id)
        val shift = run.activeShift!!
        assertTrue(shift.hqNodes.size >= 3)
        assertTrue("AUTH-01" in shift.hqNodes.keys)
        assertTrue(shift.incidentFeed.isNotEmpty())

        run = SimEngine.executeConsoleCommand(run, "nodes")
        val nodesOut = run.activeShift!!.currentInspectedDevice()!!.consoleHistory.last()
        assertTrue("Expected AUTH-01 in nodes output: $nodesOut", nodesOut.contains("AUTH-01"))

        run = SimEngine.executeConsoleCommand(run, "traceroute AUTH-01")
        val traceOut = run.activeShift!!.currentInspectedDevice()!!.consoleHistory.last()
        assertTrue("Expected sw-noc-spine in traceroute: $traceOut", traceOut.contains("sw-noc-spine"))

        run = SimEngine.executeConsoleCommand(run, "connect AUTH-01")
        assertEquals("AUTH-01", run.activeShift!!.inspectedHostname)

        run = SimEngine.executeConsoleCommand(run, "events")
        val eventsOut = run.activeShift!!.currentInspectedDevice()!!.consoleHistory.last()
        assertTrue("Expected events output: $eventsOut", eventsOut.contains("alert") || eventsOut.contains("ok"))
    }

    @Test
    fun `employee delegation respects capacity and safety, and automation sprint grants runbook credits`() {
        val base = SimEngine.createNewRun("DEL-AUTO-1").copy(cash = 95_000)
        val firstNonCritical = base.activeShift!!.queueTicketIds
            .mapNotNull { TicketData.findById(it) }
            .first { !it.isUnsafeRequest && it.priority != TicketPriority.CRITICAL }
        val emp = base.activeEmployees().first()

        assertTrue(SimEngine.canDelegateTicket(base, firstNonCritical.id, emp.id))
        val afterDelegate = SimEngine.delegateTicket(base, firstNonCritical.id, emp.id)
        assertTrue(afterDelegate.activeShift!!.completedGrades.any {
            it.ticketId == firstNonCritical.id && it.delegatedToNameAr == emp.nameAr
        })
        assertFalse(SimEngine.canDelegateTicket(afterDelegate, firstNonCritical.id, emp.id))

        val unsafeTkt = TicketData.findById("tkt_g_09_unsafe_admin")!!
        assertFalse(SimEngine.canDelegateTicket(base, unsafeTkt.id, emp.id))

        // Automation sprint & HQ upgrades grant credits (ergonomic desks in Garage, R&D lab in Valley)
        val afterSprint = SimEngine.runProductSprint(base, ProductSprintType.AUTOMATION_RUNBOOK)
        assertEquals(base.automationCredits + 2, afterSprint.automationCredits)
        val afterDesks = SimEngine.installOfficeUpgrade(afterSprint, "upgrade_ergonomic_desks")
        assertEquals(afterSprint.automationCredits + 1, afterDesks.automationCredits)
        val afterLab = SimEngine.installOfficeUpgrade(
            afterDesks.copy(chapter = com.deathvalleyos.game.sim.Chapter.VALLEY),
            "upgrade_rnd_lab",
        )
        assertEquals(afterDesks.automationCredits + 2, afterLab.automationCredits)

        // Running automation resolves non-forbidden checks cleanly
        val opened = SimEngine.openTicket(afterLab, firstNonCritical.id)
        val automated = SimEngine.runAutomationRunbook(opened)
        assertEquals(afterLab.automationCredits - 1, automated.automationCredits)
        val dev = automated.activeShift!!.activeDevice!!
        assertTrue(firstNonCritical.checks.filter { !it.forbidden }.all { TicketGrader.evaluateCheck(it, dev) })
    }

    @Test
    fun `immediate SLA escalation deducts reputation and cash while leaving ticket open and solvable`() {
        val tkt = TicketData.findById("tkt_g_01_rami_onboard")!!
        var run = SimEngine.openTicket(SimEngine.createNewRun("SLA-ESC-1"), tkt.id)
        val cashBefore = run.cash
        val repBefore = run.founder.reputation
        val shift = run.activeShift!!
        // Bring SLA down to 10s so 1 tick hits 0 and triggers immediate escalation
        run = run.copy(activeShift = shift.copy(slaSecondsRemaining = 10))

        val escalated = SimEngine.tickWorkdayClock(run, elapsedSteps = 1)
        assertEquals(0, escalated.activeShift!!.slaSecondsRemaining)
        assertEquals(cashBefore - 2_000, escalated.cash)
        assertEquals((repBefore - 3).coerceIn(0, 100), escalated.founder.reputation)
        assertTrue(tkt.id in escalated.activeShift!!.slaBreachedTicketIds)
        assertTrue(escalated.activeShift!!.activeSlaEscalationBannerAr.isNotBlank())
        assertEquals(LoopBeat.TICKET_OPEN, escalated.beat)

        // Player can still resolve and submit the ticket with SLA grade penalty
        val noted = SimEngine.updateResolveNoteDraft(
            escalated,
            ResolveNoteDraft(
                problem = "تعطل دخول الحساب",
                cause = "حساب مقفل وكلمة مرور منتهية",
                fix = "تم التمكين وفك القفل وإعادة التعيين",
                verification = "تم تسجيل الدخول بنجاح",
            ),
        )
        val graded = SimEngine.submitTicketResolution(noted)
        val lastGrade = graded.activeShift!!.completedGrades.last()
        assertTrue(lastGrade.slaEscalated)
        assertTrue(lastGrade.timeScore <= 85)
        assertEquals(
            "One breach must be counted once, not once by the clock and again at submit",
            1,
            graded.activeShift!!.slaExpiredCount,
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
    fun `queue filters, Shift 1 walkthrough, compact WorldHost, HQ inspect node, and analytics log render cleanly`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Walkthrough visible on Shift 1 queue along with filters and sort
            composeRule.onNodeWithTag("shift_walkthrough_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("queue_filter_priority").performScrollTo().performClick()
            composeRule.onNodeWithTag("queue_sort_toggle").performScrollTo().performClick()
            composeRule.onNodeWithTag("queue_filter_all").performScrollTo().performClick()

            // Opening a ticket hands the window to the work screen: the HQ strip steps aside so the
            // sheet's own controls are not pushed below the fold on a 360x640 phone.
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onAllNodesWithTag("world_host").assertCountEquals(0)
            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()

            // HQ Map direct room node inspection opens Remote Desktop with node switcher & incident feed
            composeRule.onNodeWithTag("toggle_map_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("hq_zone_zone_noc_servers").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("hq_inspect_room_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("remote_desktop_view").assertIsDisplayed()
            composeRule.onNodeWithTag("rdp_node_switcher").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("rdp_incident_feed").performScrollTo().assertIsDisplayed()

            // Check Analytics cross-room incident & SLA audit card
            composeRule.onNodeWithTag("nav_more").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("toggle_auto_pause_escalation").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open_analytics_tab").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("analytics_incident_log_card").performScrollTo().assertIsDisplayed()
        }
    }
}
