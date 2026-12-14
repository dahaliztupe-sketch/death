package com.deathvalleyos.game

import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.ShiftPolicyBot
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression: the shift state machine accepted the same intent twice. submitTicketResolution graded
 * a ticket again (cash, PMF, debt, founder stats, morale, grade and log entry all applied twice) and
 * advanceAfterTicketGrade re-finalized a finished shift (a second month of salaries, rent and ticks).
 */
class ShiftGuardIdempotencyTest {

    private val note = ResolveNoteDraft(
        problem = "تعطل دخول الحساب",
        cause = "حساب مقفل وكلمة مرور منتهية",
        fix = "تم التمكين وفك القفل وإعادة التعيين",
        verification = "تم تسجيل الدخول بنجاح",
    )

    private fun firstSafeTicket(state: com.deathvalleyos.game.sim.RunState) = state.activeShift!!.queueTicketIds
        .mapNotNull { TicketData.findById(it) }
        .first { !it.isUnsafeRequest && it.priority != TicketPriority.CRITICAL }

    @Test
    fun `submitting the same ticket twice grades and charges it once`() {
        val base = SimEngine.createNewRun("GUARD-SUBMIT").copy(cash = 60_000)
        var run = SimEngine.openTicket(base, firstSafeTicket(base).id)
        run = SimEngine.openResolveNote(run)
        run = SimEngine.updateResolveNoteDraft(run, note)

        val once = SimEngine.submitTicketResolution(run)
        assertEquals(1, once.activeShift!!.completedGrades.size)
        assertEquals(LoopBeat.TICKET_GRADE, once.beat)

        val twice = SimEngine.submitTicketResolution(once)
        assertEquals("A second submit must not grade the ticket again", 1, twice.activeShift!!.completedGrades.size)
        assertEquals("A second submit must not move cash again", once.cash, twice.cash)
        assertEquals("A second submit must not log a second decision", once.decisionLog.size, twice.decisionLog.size)
        assertEquals(once.productMarketFit, twice.productMarketFit)
        assertEquals(once.techDebt, twice.techDebt)
        assertEquals(once.founder, twice.founder)
    }

    @Test
    fun `finishing the same shift twice runs the month's payroll once`() {
        var run = SimEngine.createNewRun("GUARD-FINALIZE").copy(cash = 80_000)
        run = ShiftPolicyBot.resolveTicketToGrade(run, shouldPass = true)
        while (run.activeShift!!.completedGrades.size < run.activeShift!!.queueTicketIds.size) {
            run = SimEngine.advanceAfterTicketGrade(run)
            run = ShiftPolicyBot.resolveTicketToGrade(run, shouldPass = true)
        }
        assertEquals(LoopBeat.TICKET_GRADE, run.beat)

        val finalized = SimEngine.advanceAfterTicketGrade(run)
        assertTrue(finalized.activeShift!!.shiftCompleted)
        val receipt = requireNotNull(finalized.activeReceipt)
        val snapshotCount = finalized.metricsHistory.size
        assertFalse(finalized.gameOver)

        val again = SimEngine.advanceAfterTicketGrade(finalized)
        assertEquals("A second finalize must not charge another month of payroll", finalized.cash, again.cash)
        assertEquals(finalized.monthlyBurn, again.monthlyBurn)
        assertEquals(finalized.monthlyRevenue, again.monthlyRevenue)
        assertEquals(receipt, again.activeReceipt)
        assertEquals("A second finalize must not append a second monthly snapshot", snapshotCount, again.metricsHistory.size)
        assertEquals(finalized.decisionLog.size, again.decisionLog.size)
        assertEquals(LoopBeat.RESULT_REVEALED, again.beat)
    }

    @Test
    fun `advancing outside the grade card changes nothing`() {
        val queued = SimEngine.createNewRun("GUARD-BEAT")
        assertEquals(LoopBeat.TICKET_QUEUE, queued.beat)
        assertEquals(queued, SimEngine.advanceAfterTicketGrade(queued))
    }
}
