package com.deathvalleyos.game

import com.deathvalleyos.game.sim.*
import java.io.File
import org.junit.Test

class InvestmentCatalogAuditTest {
    @Test fun comparePurchaseWithSkipAtSameState() {
        val rows = mutableListOf("chapter,investment,cost,expected_pmf,observed_pmf,expected_debt,observed_debt,expected_health,observed_health,expected_mental,observed_mental,expected_rep,observed_rep,expected_morale,observed_existing_morale,active_employee_delta,marks_added,cash_delta,one_month_revenue_delta,one_month_payroll_delta,operating_margin_delta")
        for (chapter in Chapter.entries) for (inv in CampaignChaptersData.investmentsForChapter(chapter)) {
            val base = SimEngine.createNewRun("INVEST-CONTROL").copy(
                chapter = chapter, month = chapter.endMonth, beat = LoopBeat.INVESTMENT,
                cash = 500_000, productMarketFit = 55, techDebt = 35,
                activeInvestments = listOf(inv),
            )
            val b = base.copy(people = base.people.map { it.copy(morale = 60) },
                founder = base.founder.copy(health = 60, mental = 60, reputation = 60))
            val skipped = SimEngine.chooseInvestment(b, null)
            val after = SimEngine.chooseInvestment(b, inv)
            val payrollSkip = requireNotNull(SimEngine.tickPayrollAndBurn(skipped).activeReceipt)
            val payrollBuy = requireNotNull(SimEngine.tickPayrollAndBurn(after).activeReceipt)
            val moraleDelta = after.people.first { it.id == "tariq" }.morale - skipped.people.first { it.id == "tariq" }.morale
            rows += listOf(chapter, inv.id, inv.costCash, inv.delta.pmf, after.productMarketFit-skipped.productMarketFit,
                inv.delta.techDebt,after.techDebt-skipped.techDebt,inv.delta.health,after.founder.health-skipped.founder.health,
                inv.delta.mental,after.founder.mental-skipped.founder.mental,inv.delta.reputation,after.founder.reputation-skipped.founder.reputation,
                inv.delta.teamMorale,moraleDelta,after.activeEmployees().size-skipped.activeEmployees().size,
                (after.historyMarks-skipped.historyMarks.toSet()).joinToString("+"),after.cash-skipped.cash,
                payrollBuy.revenue-payrollSkip.revenue,payrollBuy.salaries-payrollSkip.salaries,payrollBuy.netChange-payrollSkip.netChange).joinToString(",")
        }
        val dir = File("build/reports/tests/campaign-audit").apply { mkdirs() }
        dir.resolve("investment-catalog.csv").writeText(rows.joinToString("\n", postfix = "\n"))
        throw AssertionError("INVESTMENT AUDIT EXPORT: ${rows.size - 1} catalog options")
    }
}
