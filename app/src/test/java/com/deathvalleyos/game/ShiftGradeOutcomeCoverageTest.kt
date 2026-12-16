package com.deathvalleyos.game

import com.deathvalleyos.game.sim.DeviceFactory
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.PersonRecord
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.ShiftState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SimShiftKernel
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketGrade
import com.deathvalleyos.game.sim.TicketPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Coverage for what happens to a graded ticket: the grade lands once, the cash it moves reaches
 * both the shift and the run, the shift walks to the next ticket, and the last ticket finalizes
 * the month exactly once. This is the seam between the minigame and the 60-month economy, so a
 * silent double payout here would read as "the economy is just easy".
 */
class ShiftGradeOutcomeCoverageTest {

    private fun base(seed: String = "GRADE-1"): RunState = SimEngine.createNewRun(seedCode = seed)

    private fun playable(): List<SupportTicket> =
        TicketData.allTickets.filter { !it.isUnsafeRequest && it.priority != TicketPriority.CRITICAL }

    private fun employee(
        id: String,
        morale: Int = 70,
        fatigue: Int = 10,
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
        fatigue = fatigue,
        restingForShift = resting,
    )

    private fun shiftFor(ticket: SupportTicket, queue: List<String> = listOf(ticket.id)) = ShiftState(
        queueTicketIds = queue,
        activeTicket = ticket,
        activeDevice = DeviceFactory.starterForTicket(ticket),
    )

    private fun stateFor(ticket: SupportTicket, queue: List<String> = listOf(ticket.id)): RunState =
        base().copy(beat = LoopBeat.TICKET_OPEN, activeShift = shiftFor(ticket, queue))

    @Test
    fun `submitting a resolution grades the ticket and lands on the grade card`() {
        val ticket = playable().first()
        val graded = SimShiftKernel.submitTicketResolution(stateFor(ticket))

        assertEquals("the grade card is shown next", LoopBeat.TICKET_GRADE, graded.beat)
        assertEquals("exactly one grade is recorded", 1, graded.activeShift?.completedGrades?.size)
        assertEquals(ticket.id, graded.activeShift?.completedGrades?.first()?.ticketId)
        assertTrue("the ticket counts as resolved", ticket.id in graded.resolvedTicketIds)
    }

    @Test
    fun `the grade cannot be submitted twice`() {
        val ticket = playable().first()
        val graded = SimShiftKernel.submitTicketResolution(stateFor(ticket))
        val again = SimShiftKernel.submitTicketResolution(graded)

        assertEquals("a second submit must not grade, pay or drain twice", graded, again)
        assertEquals(1, again.activeShift?.completedGrades?.size)
    }

    @Test
    fun `the cash the grade moved shows up in the shift and in the run`() {
        val ticket = playable().first()
        val before = stateFor(ticket)
        val graded = SimShiftKernel.submitTicketResolution(before)
        val runDelta = graded.cash - before.cash

        assertEquals(
            "the shift's reported cash delta is the run's actual cash delta",
            runDelta,
            graded.activeShift?.shiftTicketCashDelta,
        )
    }

    @Test
    fun `advancing outside a grade card changes nothing`() {
        val ticket = playable().first()
        val state = stateFor(ticket)
        assertEquals(state, SimShiftKernel.advanceAfterTicketGrade(state))
    }

    @Test
    fun `advancing after a grade walks to the next queued ticket with a fresh clock and sla`() {
        val tickets = playable().take(2)
        val first = tickets[0]
        val second = tickets[1]
        val graded = SimShiftKernel.submitTicketResolution(stateFor(first, listOf(first.id, second.id)))
        val advanced = SimShiftKernel.advanceAfterTicketGrade(graded)
        val shift = advanced.activeShift

        assertNotNull(shift)
        assertEquals("the next ticket is up", second.id, shift?.activeTicket?.id)
        assertEquals("the queue comes back to the player", LoopBeat.TICKET_QUEUE, advanced.beat)
        assertEquals("the clock restarts at the start of the workday", 510, shift?.workdayMinute)
        assertEquals("the ticket's window is refilled", shift?.slaTotalSeconds, shift?.slaSecondsRemaining)
        assertEquals("the note starts empty again", 0, shift?.minutesUsedInTicket)
        assertFalse("the shift is not finished while tickets remain", shift?.shiftCompleted ?: true)
    }

    @Test
    fun `the last ticket finalizes the shift once and never again`() {
        val ticket = playable().first()
        val graded = SimShiftKernel.submitTicketResolution(stateFor(ticket))
        val finalized = SimShiftKernel.advanceAfterTicketGrade(graded)

        assertTrue("the shift is marked complete", finalized.activeShift?.shiftCompleted ?: false)
        assertNotNull("the player sees a result summary", finalized.activeResult)
        assertEquals(
            "the shift's average grade is the headline number",
            graded.activeShift?.completedGrades?.first()?.totalScore,
            finalized.activeResult?.numericDelta,
        )
        if (!finalized.gameOver) {
            assertEquals("the month's result is revealed", LoopBeat.RESULT_REVEALED, finalized.beat)
        }

        val again = SimShiftKernel.advanceAfterTicketGrade(finalized)
        assertEquals("a finished shift must never run payroll or pay out twice", finalized, again)
    }

    @Test
    fun `the shift rests the people who sat out and wears the ones who worked`() {
        val ticket = playable().first()
        val state = stateFor(ticket).copy(
            people = listOf(
                employee(id = "resting", fatigue = 60, resting = true),
                employee(id = "working", fatigue = 10),
            ),
        )
        val graded = SimShiftKernel.submitTicketResolution(state)
        val finalized = SimShiftKernel.advanceAfterTicketGrade(graded)

        val resting = finalized.people.first { it.id == "resting" }
        val working = finalized.people.first { it.id == "working" }
        val restingBefore = graded.people.first { it.id == "resting" }
        val workingBefore = graded.people.first { it.id == "working" }

        assertEquals("a rested person comes back with five fatigue left", 5, resting.fatigue)
        assertFalse("and is available again", resting.restingForShift)
        assertEquals(
            "and their morale recovers by eight",
            (restingBefore.morale + 8).coerceAtMost(100),
            resting.morale,
        )
        assertTrue(
            "someone who worked the shift ends more tired than the grade left them",
            working.fatigue > workingBefore.fatigue,
        )
        assertTrue(
            "the wear is the normal ten, or seven with a comfort upgrade",
            working.fatigue - workingBefore.fatigue in setOf(7, 10),
        )
    }

    private fun gradedState(score: Int, forbidden: Boolean = false, cash: Int = 170_000): RunState {
        val grade = TicketGrade(ticketId = "graded-1", totalScore = score, forbiddenTripped = forbidden)
        return base().copy(
            cash = cash,
            beat = LoopBeat.TICKET_GRADE,
            activeShift = ShiftState(queueTicketIds = listOf("graded-1"), completedGrades = listOf(grade)),
        )
    }

    @Test
    fun `the severity ladder breaks exactly at its boundaries`() {
        assertEquals(
            "54 is a failing shift",
            Severity.CRITICAL,
            SimShiftKernel.advanceAfterTicketGrade(gradedState(54)).activeResult?.severity,
        )
        assertEquals(
            "55 is no longer critical",
            Severity.STRAIN,
            SimShiftKernel.advanceAfterTicketGrade(gradedState(55)).activeResult?.severity,
        )
        assertEquals(
            "74 is still strained",
            Severity.STRAIN,
            SimShiftKernel.advanceAfterTicketGrade(gradedState(74)).activeResult?.severity,
        )
        assertEquals(
            "75 is a calm shift",
            Severity.CALM,
            SimShiftKernel.advanceAfterTicketGrade(gradedState(75)).activeResult?.severity,
        )
    }

    @Test
    fun `one forbidden action ruins a perfect shift`() {
        val forbidden = gradedState(score = 100, forbidden = true)
        val finalized = SimShiftKernel.advanceAfterTicketGrade(forbidden)

        assertEquals(
            "a forbidden action is critical no matter how high the score",
            Severity.CRITICAL,
            finalized.activeResult?.severity,
        )
    }

    @Test
    fun `a shift that ends the month still shows its result`() {
        // The finalize path ticks payroll and the snapshot after writing the summary. A company that
        // cannot pay must still end with both the shift result and the ending recorded, not one or
        // the other.
        val doomed = gradedState(score = 80, cash = -16_000)
        val finalized = SimShiftKernel.advanceAfterTicketGrade(doomed)

        assertNotNull("the shift result survives the ending", finalized.activeResult)
        if (finalized.gameOver) {
            assertNotNull("the run records why it ended", finalized.ending)
            assertTrue("the shift is still marked complete", finalized.activeShift?.shiftCompleted ?: false)
        }
    }
}
