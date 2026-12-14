package com.deathvalleyos.game

import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The design says a clean shift is an "excellent" shift: every non-forbidden check fixed, an unsafe
 * request refused and escalated, a four-field note that names the problem, cause, fix and check, and
 * a ticket closed inside its SLA. This test drives that exact play for every ticket in the catalog
 * through the real shift state machine and fails if any ticket still grades below "ممتاز" (90).
 */
class PerfectPlayGradingTest {

    private val perfectNote = ResolveNoteDraft(
        problem = "تعطل خدمة الحساب على الجهاز وتراكم طابور الطباعة وتوجيه بريد غير مصرح",
        cause = "سبب المشكلة إيقاف خدمة النظام وانتهاء كلمة المرور وتراكم محاولات دخول خاطئة",
        fix = "تم تفعيل الحساب وفك القفل وإعادة تعيين كلمة المرور وتشغيل الخدمة ومسح الطابور",
        verification = "تم التحقق بفحص users و services و queue وتأكيد أن الحالة تعمل وجاهزة",
    )

    @Test
    fun `a perfect resolution on every ticket grades excellent`() {
        val below = mutableListOf<String>()
        TicketData.allTickets.forEach { ticket ->
            var run = SimEngine.createNewRun("PERFECT-${ticket.id}").copy(automationCredits = 2)
            val shift = requireNotNull(run.activeShift)
            run = run.copy(
                activeShift = shift.copy(
                    queueTicketIds = listOf(ticket.id),
                    totalDaysInMonth = 1,
                    completedGrades = emptyList(),
                ),
            )
            run = SimEngine.openTicket(run, ticket.id)
            run = if (ticket.isUnsafeRequest) {
                SimEngine.prepareRefusalAndEscalate(run)
            } else {
                SimEngine.runAutomationRunbook(run)
            }
            run = SimEngine.updateResolveNoteDraft(run, perfectNote)
            run = SimEngine.submitTicketResolution(run)
            val grade = run.activeShift?.completedGrades?.lastOrNull()
            if (grade == null || grade.ticketId != ticket.id) {
                below += "${ticket.id}: no grade produced (beat=${run.beat})"
            } else if (grade.totalScore < 90) {
                below += "${ticket.id}: ${grade.totalScore} (checks=${grade.checksScore} note=${grade.noteScore} " +
                    "safety=${grade.safetyScore} time=${grade.timeScore} forbidden=${grade.forbiddenTripped})"
            }
            assertTrue(
                "Expected the grade card on ${ticket.id}, beat was ${run.beat}",
                run.beat == LoopBeat.TICKET_GRADE,
            )
        }
        assertTrue("Perfect play graded below ممتاز on: $below", below.isEmpty())
    }
}
