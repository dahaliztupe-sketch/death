package com.deathvalleyos.game

import com.deathvalleyos.game.sim.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InvestmentApplicationTest {
    private fun atInvestment(chapter: Chapter): RunState {
        val base = SimEngine.createNewRun("INVESTMENT-CONTRACT")
        return base.copy(
            chapter = chapter, month = chapter.endMonth, beat = LoopBeat.INVESTMENT,
            cash = 500_000, productMarketFit = 55, techDebt = 35,
            people = base.people.map { it.copy(morale = 60) },
            founder = base.founder.copy(health = 60, mental = 60, reputation = 60),
        )
    }

    @Test fun `the live investment path applies every catalog effect`() {
        for (chapter in Chapter.entries) for (inv in CampaignChaptersData.investmentsForChapter(chapter)) {
            val before = atInvestment(chapter).copy(activeInvestments = listOf(inv))
            val skipped = SimEngine.chooseInvestment(before, null)
            val bought = SimEngine.chooseInvestment(before, inv)
            val d = inv.delta
            assertEquals(inv.id, skipped.cash - inv.costCash, bought.cash)
            assertEquals(inv.id, skipped.productMarketFit + d.pmf, bought.productMarketFit)
            assertEquals(inv.id, skipped.techDebt + d.techDebt, bought.techDebt)
            assertEquals(inv.id, skipped.founder.health + d.health, bought.founder.health)
            assertEquals(inv.id, skipped.founder.mental + d.mental, bought.founder.mental)
            assertEquals(inv.id, skipped.founder.reputation + d.reputation, bought.founder.reputation)
            for (p in skipped.people) {
                val actual = bought.people.first { it.id == p.id }
                val expected = when {
                    p.id == inv.hiresEmployeeId -> 80 + d.teamMorale
                    p.isEmployee && !p.memory.leftCompany -> p.morale + d.teamMorale
                    else -> p.morale
                }
                assertEquals("${inv.id} morale for ${p.id}", expected, actual.morale)
            }
            inv.addsMark?.let { assertTrue("Missing mark on ${inv.id}", it in bought.historyMarks) }
            inv.hiresEmployeeId?.let { id ->
                val hire = bought.activeEmployees().single { it.id == id }
                val buyPayroll = requireNotNull(SimEngine.tickPayrollAndBurn(bought).activeReceipt).salaries
                val skipPayroll = requireNotNull(SimEngine.tickPayrollAndBurn(skipped).activeReceipt).salaries
                assertEquals(hire.salary, buyPayroll - skipPayroll)
            }
        }
    }

    @Test fun `returning hire is active and morale is bounded without changing departed staff`() {
        val inv = CampaignChaptersData.investmentsForChapter(Chapter.GARAGE).single { it.id == "inv_hire_nada" }
        val base = atInvestment(Chapter.GARAGE)
        val before = base.copy(activeInvestments = listOf(inv), people = base.people.map {
            when (it.id) {
                "tariq" -> it.copy(morale = 99)
                "nada", "kareem" -> it.copy(isEmployee = true, memory = it.memory.copy(leftCompany = true))
                else -> it
            }
        })
        val bought = SimEngine.chooseInvestment(before, inv)
        val nada = bought.activeEmployees().single { it.id == "nada" }
        assertFalse(nada.memory.leftCompany)
        assertEquals(85, nada.morale)
        assertEquals(100, bought.people.single { it.id == "tariq" }.morale)
        assertEquals(60, bought.people.single { it.id == "kareem" }.morale)
        assertTrue(bought.activeEmployees().none { it.id == "kareem" })
    }
}
