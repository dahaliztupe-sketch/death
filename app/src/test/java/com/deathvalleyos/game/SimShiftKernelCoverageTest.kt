package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.PersonRecord
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.ShiftState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SimShiftKernel
import com.deathvalleyos.game.sim.SpecialistRecruitmentData
import com.deathvalleyos.game.sim.SpecialistRole
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Coverage for the shift kernel's rules: the clock the player watches, the SLA they race, and the
 * delegation and automation guards. These are the pieces a player feels every shift, and until now
 * only a full UI walkthrough reached them.
 */
class SimShiftKernelCoverageTest {

    private fun base(seed: String = "SHIFT-1"): RunState = SimEngine.createNewRun(seedCode = seed)

    private fun employee(
        id: String = "emp_1",
        morale: Int = 70,
        roleKind: SpecialistRole = SpecialistRole.NONE,
        room: String = "zone_helpdesk",
        trainingLevel: Int = 1,
        fatigue: Int = 0,
        resting: Boolean = false,
    ) = PersonRecord(
        id = id,
        nameAr = "موظف اختبار",
        roleAr = "مهندس",
        isEmployee = true,
        salary = 11_000,
        skill = 50,
        morale = morale,
        relationshipToFounder = 50,
        roleKind = roleKind,
        trainingLevel = trainingLevel,
        assignedRoomId = room,
        fatigue = fatigue,
        restingForShift = resting,
    )

    private fun ticket(slaMinutes: Int = 20, deviceKind: DeviceKind = DeviceKind.WORKSTATION) =
        SupportTicket(id = "t1", deviceKind = deviceKind, slaMinutes = slaMinutes)

    /** A company with nobody on staff, so the SLA cases measure one effect at a time. */
    private fun bare(): RunState = base().copy(people = emptyList(), techDebt = BalanceConfig.STARTING_TECH_DEBT)

    @Test
    fun `the workday clock reads as a real time and never leaves the working day`() {
        assertEquals("08:30", SimShiftKernel.formatWorkdayClock(510))
        assertEquals("12:05", SimShiftKernel.formatWorkdayClock(725))
        assertEquals("17:00", SimShiftKernel.formatWorkdayClock(1020))
        assertEquals("a minute before the day starts still reads as the start", "08:30", SimShiftKernel.formatWorkdayClock(0))
        assertEquals("past closing still reads as closing", "17:00", SimShiftKernel.formatWorkdayClock(5_000))
    }

    @Test
    fun `every device kind lands in a real room and the ticket devices share the lead's room`() {
        DeviceKind.values().forEach { kind ->
            val room = SimShiftKernel.roomIdForDeviceKind(kind)
            assertTrue(
                "$kind must resolve to a room that exists in the office",
                room in SpecialistRecruitmentData.validRoomIds,
            )
        }
        assertEquals(
            "a workstation ticket sits in the helpdesk room, where the lead bonus applies",
            "zone_helpdesk",
            SimShiftKernel.roomIdForDeviceKind(DeviceKind.WORKSTATION),
        )
        assertEquals(
            "the mapping does not collapse two device kinds into one room",
            DeviceKind.values().size,
            DeviceKind.values().map { SimShiftKernel.roomIdForDeviceKind(it) }.distinct().size,
        )
    }

    @Test
    fun `the starting shift's sla is what the player actually sees on day one`() {
        // Not a formula check: the roster the game hands a new player already carries morale and
        // room placement, and this pins the number that ends up on the ticket sheet.
        val starting = base()
        assertEquals(
            1_380,
            SimShiftKernel.computeEffectiveSlaSeconds(ticket(slaMinutes = 20), starting),
        )
    }

    @Test
    fun `the sla is the ticket's own minutes when nothing moves it`() {
        assertEquals(1_200, SimShiftKernel.computeEffectiveSlaSeconds(ticket(slaMinutes = 20), bare()))
    }

    @Test
    fun `team morale stretches or shrinks the sla`() {
        val happy = bare().copy(people = listOf(employee(morale = 90, room = "zone_offsite")))
        assertEquals("a happy team buys three extra minutes", 1_380, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), happy))

        val worn = bare().copy(people = listOf(employee(morale = 20, room = "zone_offsite")))
        assertEquals("a worn team loses four minutes", 960, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), worn))
    }

    @Test
    fun `tech debt eats the sla in two steps`() {
        val heavy = bare().copy(techDebt = 70)
        assertEquals(960, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), heavy))

        val moderate = bare().copy(techDebt = 60)
        assertEquals(1_020, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), moderate))

        val clean = bare().copy(techDebt = 40)
        assertEquals("debt below the first step costs nothing", 1_200, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), clean))
    }

    @Test
    fun `office upgrades and a helpdesk lead add time`() {
        val withDesks = bare().let {
            it.copy(officeCustomization = it.officeCustomization.copy(
                installedUpgrades = it.officeCustomization.installedUpgrades + "upgrade_ergonomic_desks",
            ))
        }
        assertEquals(1_320, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), withDesks))

        val workstationRoom = SimShiftKernel.roomIdForDeviceKind(DeviceKind.WORKSTATION)
        val withLead = bare().copy(
            people = listOf(employee(roleKind = SpecialistRole.HELPDESK_LEAD, room = workstationRoom, trainingLevel = 2)),
        )
        assertEquals("a trained lead in the right room doubles down", 1_560, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), withLead))
    }

    @Test
    fun `the specialist bonus is capped and the sla has a floor`() {
        val workstationRoom = SimShiftKernel.roomIdForDeviceKind(DeviceKind.WORKSTATION)
        val crowd = bare().copy(
            people = listOf(
                employee(id = "a", roleKind = SpecialistRole.HELPDESK_LEAD, room = workstationRoom, trainingLevel = 2),
                employee(id = "b", roleKind = SpecialistRole.HELPDESK_LEAD, room = workstationRoom, trainingLevel = 2),
                employee(id = "c", roleKind = SpecialistRole.HELPDESK_LEAD, room = workstationRoom, trainingLevel = 2),
            ),
        )
        assertEquals("the room bonus cannot run away", 1_920, SimShiftKernel.computeEffectiveSlaSeconds(ticket(), crowd))
        assertEquals("a one-minute ticket still gets a working window", 300, SimShiftKernel.computeEffectiveSlaSeconds(ticket(slaMinutes = 1), bare()))
    }

    @Test
    fun `delegation allows one ticket per person and a second only with the upgrade`() {
        val candidate = TicketData.allTickets.first { !it.isUnsafeRequest && it.priority != TicketPriority.CRITICAL }
        val shift = ShiftState(queueTicketIds = listOf(candidate.id))
        val state = base().copy(activeShift = shift, beat = LoopBeat.TICKET_QUEUE, people = listOf(employee()))

        assertTrue("a rested employee can take the ticket", SimShiftKernel.canDelegateTicket(state, candidate.id, "emp_1"))
        assertEquals(1, SimShiftKernel.maxDelegationsPerEmployee(state))

        val spent = state.copy(activeShift = shift.copy(delegatedByPersonIds = listOf("emp_1")))
        assertFalse("the quota is spent", SimShiftKernel.canDelegateTicket(spent, candidate.id, "emp_1"))

        val upgraded = spent.let {
            it.copy(officeCustomization = it.officeCustomization.copy(
                installedUpgrades = it.officeCustomization.installedUpgrades + "upgrade_ergonomic_desks",
            ))
        }
        assertEquals(2, SimShiftKernel.maxDelegationsPerEmployee(upgraded))
        assertTrue("the upgrade buys a second ticket", SimShiftKernel.canDelegateTicket(upgraded, candidate.id, "emp_1"))
    }

    @Test
    fun `delegation is refused when the person is worn out, resting, unknown or the ticket is not queued`() {
        val candidate = TicketData.allTickets.first { !it.isUnsafeRequest && it.priority != TicketPriority.CRITICAL }
        val shift = ShiftState(queueTicketIds = listOf(candidate.id))
        val healthy = base().copy(activeShift = shift, beat = LoopBeat.TICKET_QUEUE, people = listOf(employee()))

        assertFalse(
            "someone resting for the shift cannot take work",
            SimShiftKernel.canDelegateTicket(healthy.copy(people = listOf(employee(resting = true))), candidate.id, "emp_1"),
        )
        assertFalse(
            "someone at the end of their rope cannot take work",
            SimShiftKernel.canDelegateTicket(healthy.copy(people = listOf(employee(fatigue = 85))), candidate.id, "emp_1"),
        )
        assertFalse(
            "a stranger is not staff",
            SimShiftKernel.canDelegateTicket(healthy, candidate.id, "nobody"),
        )
        assertFalse(
            "a ticket that is not in this shift's queue cannot be delegated",
            SimShiftKernel.canDelegateTicket(healthy, "not-a-queued-ticket", "emp_1"),
        )
        assertFalse(
            "no shift, no delegation",
            SimShiftKernel.canDelegateTicket(healthy.copy(activeShift = null), candidate.id, "emp_1"),
        )
    }

    @Test
    fun `a refused delegation leaves the state exactly as it was`() {
        val candidate = TicketData.allTickets.first { !it.isUnsafeRequest && it.priority != TicketPriority.CRITICAL }
        val resting = base().copy(
            activeShift = ShiftState(queueTicketIds = listOf(candidate.id)),
            beat = LoopBeat.TICKET_QUEUE,
            people = listOf(employee(resting = true)),
        )
        assertEquals("a rejected action must not half-apply", resting, SimShiftKernel.delegateTicket(resting, candidate.id, "emp_1"))
    }

    @Test
    fun `automation needs credits and an open ticket`() {
        assertFalse("no shift at all", SimShiftKernel.canRunAutomation(base()))
        assertFalse(
            "a shift with nothing open",
            SimShiftKernel.canRunAutomation(base().copy(activeShift = ShiftState(), automationCredits = 5)),
        )
        assertFalse(
            "no credits, no automation",
            SimShiftKernel.canRunAutomation(base().copy(activeShift = ShiftState(activeTicket = ticket()), automationCredits = 0)),
        )
    }

    @Test
    fun `the workday clock advances by speed and stops at closing`() {
        val running = base().copy(
            beat = LoopBeat.TICKET_QUEUE,
            activeShift = ShiftState(workdayMinute = 510, clockSpeed = 1),
        )
        assertEquals(511, SimShiftKernel.tickWorkdayClock(running).activeShift?.workdayMinute)

        val fast = running.copy(activeShift = running.activeShift!!.copy(clockSpeed = 3))
        assertEquals(513, SimShiftKernel.tickWorkdayClock(fast).activeShift?.workdayMinute)

        val closing = running.copy(activeShift = running.activeShift!!.copy(workdayMinute = 1_020, clockSpeed = 4))
        assertEquals(1_020, SimShiftKernel.tickWorkdayClock(closing).activeShift?.workdayMinute)
    }

    @Test
    fun `a paused clock does not move`() {
        val paused = base().copy(
            beat = LoopBeat.TICKET_QUEUE,
            activeShift = ShiftState(workdayMinute = 510, clockPaused = true),
        )
        assertEquals(paused, SimShiftKernel.tickWorkdayClock(paused))
    }

    @Test
    fun `a console command with no device to run on changes nothing`() {
        val empty = base().copy(activeShift = ShiftState(activeDevice = null, hqNodes = emptyMap()))
        assertEquals(empty, SimShiftKernel.executeConsoleCommand(empty, "ipconfig /flushdns"))
    }
}
