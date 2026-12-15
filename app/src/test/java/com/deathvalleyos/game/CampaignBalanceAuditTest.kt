package com.deathvalleyos.game

import com.deathvalleyos.game.sim.*
import java.io.File
import org.junit.Test

/** Test-only run of the real game simulation. No direct edits to money, tickets, grades or clocks. */
class CampaignBalanceAuditTest {
    private enum class Purchase { EVERY_MONTH, SKIP, SELECTIVE }
    private enum class Strategy(val purchase: Purchase, val missEveryNinth: Boolean) {
        PERFECT_EVERY_MONTH(Purchase.EVERY_MONTH, false), PERFECT_SKIP(Purchase.SKIP, false), PERFECT_SELECTIVE(Purchase.SELECTIVE, false),
        MISS9_EVERY_MONTH(Purchase.EVERY_MONTH, true), MISS9_SKIP(Purchase.SKIP, true), MISS9_SELECTIVE(Purchase.SELECTIVE, true),
    }

    private data class Pick(val investment: InvestmentOption, val reason: String, val rank: Int)

    private fun selective(state: RunState): Pick? {
        val employees = state.activeEmployees()
        val currentSalary = employees.sumOf { it.salary }
        val currentRevenue = SimEngine.computeMonthlyRevenue(state.productMarketFit, state.techDebt, employees.size)
        val reserveFloor = 22_000
        return state.activeInvestments.mapNotNull { inv ->
            if (inv.costCash > state.cash / 3) return@mapNotNull null
            val d = inv.delta
            val pmf = (state.productMarketFit + d.pmf).coerceIn(0, 100)
            val debt = (state.techDebt + d.techDebt).coerceIn(0, 100)
            val newHire = inv.hiresEmployeeId?.let { id -> state.people.firstOrNull { it.id == id && it !in employees } }
            val newRevenue = SimEngine.computeMonthlyRevenue(pmf, debt, employees.size + if (newHire == null) 0 else 1)
            val salaryDelta = newHire?.salary ?: 0
            val monthlyMargin = newRevenue - currentRevenue - salaryDelta
            val estimatedNetBurn = (state.monthlyBurn - state.monthlyRevenue - monthlyMargin).coerceAtLeast(0)
            if (state.cash - inv.costCash < maxOf(reserveFloor, 3 * estimatedNetBurn)) return@mapNotNull null
            val founderRisk = (state.founder.health <= 45 && d.health >= 5) || (state.founder.mental <= 45 && d.mental >= 5)
            val teamRisk = state.avgTeamMorale() <= 45 && d.teamMorale >= 5 && employees.isNotEmpty()
            val debtRisk = state.techDebt >= 50 && state.techDebt - debt >= 5
            val marketRisk = state.productMarketFit <= BalanceConfig.minPmfBeforeObsolescence(state.chapter) + 5 && pmf - state.productMarketFit >= 4
            val marginPayback = monthlyMargin > 0 && monthlyMargin * 3 >= inv.costCash
            val remainingMonths = BalanceConfig.FULL_CAMPAIGN_MONTHS - state.month
            when {
                remainingMonths == 0 -> null
                founderRisk || teamRisk -> Pick(inv, "founder_or_team_risk", 300_000 + (d.health + d.mental + d.teamMorale) * 100 - inv.costCash / 10)
                marketRisk || debtRisk -> Pick(inv, "market_or_debt_risk", 200_000 + (pmf-state.productMarketFit + state.techDebt-debt) * 100 - inv.costCash / 10)
                marginPayback && monthlyMargin * remainingMonths.coerceAtMost(3) >= inv.costCash -> Pick(inv, "three_month_margin", monthlyMargin * 3 - inv.costCash)
                else -> null
            }
        }.maxByOrNull { it.rank }
    }

    @Test fun compareFixedSeeds() {
        val dir = File("build/reports/tests/campaign-audit").apply { mkdirs() }
        val summary = mutableListOf("seed,strategy,result,months_completed,ending_month,chapter,cash,pmf,tech_debt,runway,tickets,mean,min,below_75,at_least_90,ordinary_faults_left_unfixed,investment_spend,investment_count,payroll_total,revenue_total")
        val grades = mutableListOf("seed,strategy,month,ticket,score,checks,note,safety,time,forbidden,sla_escalated,ordinary_fault_left_unfixed")
        val months = mutableListOf("seed,strategy,month,chapter,cash,pmf,tech_debt,runway,founder_health,founder_mental,team_morale,beat,ending")
        val purchases = mutableListOf("seed,strategy,month,investment,cost,pmf_before,tech_debt_before,mean_morale_before,pmf_after,tech_debt_after,mean_morale_after,rule_reason")
        val actions = mutableListOf<String>()
        val seeds = listOf("DV-ALPHA-01", "DV-BRAVO-02", "DV-CHARLIE-03", "DV-DELTA-04", "DV-ECHO-05", "DV-FOXTROT-06", "DV-GOLF-07", "DV-HOTEL-08")
        for (seed in seeds) for (strategy in Strategy.entries) {
            val scores = mutableListOf<Int>()
            val finished = mutableSetOf<Int>()
            var state = SimEngine.createNewRun(seedCode = seed, difficulty = CampaignDifficulty.STANDARD)
            var steps = 0
            var ordinary = 0
            var unfixed = 0
            var spend = 0
            var purchaseCount = 0
            var payroll = 0
            var revenue = 0
            fun snapshot() {
                months += "$seed,$strategy,${state.month},${state.chapter},${state.cash},${state.productMarketFit},${state.techDebt},${state.runwayMonths()},${state.founder.health},${state.founder.mental},${state.avgTeamMorale()},${state.beat},${state.ending ?: ""}"
            }
            fun action(kind: String, choice: String, next: com.deathvalleyos.game.sim.RunState) {
                actions += "$seed $strategy month=${state.month} $kind=$choice cash=${state.cash}->${next.cash} pmf=${state.productMarketFit}->${next.productMarketFit} debt=${state.techDebt}->${next.techDebt} beat=${next.beat} ending=${next.ending}"
                state = next
            }
            while (!state.gameOver && steps++ < 1200) {
                if (state.beat == LoopBeat.CHAPTER_COMPLETE && state.chapter == Chapter.LEGACY && state.month == 60) break
                when (state.beat) {
                    LoopBeat.TICKET_QUEUE -> {
                        val opened = SimEngine.openTicket(state)
                        val ticket = opened.activeShift?.activeTicket
                        val miss = if (ticket == null || ticket.isUnsafeRequest) false else {
                            ordinary++
                            strategy.missEveryNinth && ordinary % 9 == 0
                        }
                        val graded = if (!miss) ShiftPolicyBot.resolveTicketToGrade(state, shouldPass = true) else {
                            unfixed++
                            val note = ResolveNoteDraft(
                                problem = "تم تسجيل بلاغ الموظف عن مشكلة في الجهاز",
                                cause = "لم يتم تحديد السبب لأن فحص العطل لم يكتمل",
                                fix = "لم يطبّق أي إصلاح وبقيت المشكلة دون حل",
                                verification = "لم يتم اختبار الجهاز أو التأكد من نجاح الإصلاح",
                            )
                            SimEngine.submitTicketResolution(SimEngine.updateResolveNoteDraft(SimEngine.openResolveNote(opened), note))
                        }
                        val grade = graded.activeShift?.completedGrades?.lastOrNull()
                        if (grade == null || graded == state || graded.activeShift?.completedGrades?.size == state.activeShift?.completedGrades?.size) {
                            action("stalled_ticket", "no_new_grade", graded)
                            break
                        }
                        scores += grade.totalScore
                        grades += "$seed,$strategy,${graded.month},${grade.ticketId},${grade.totalScore},${grade.checksScore},${grade.noteScore},${grade.safetyScore},${grade.timeScore},${grade.forbiddenTripped},${grade.slaEscalated},$miss"
                        state = if (graded.gameOver) graded else SimEngine.advanceAfterTicketGrade(graded)
                        if (state.activeShift?.shiftCompleted == true || grade == graded.activeShift?.completedGrades?.getOrNull(2)) {
                            if (finished.add(graded.month)) {
                                state.activeReceipt?.takeIf { it.month == graded.month }?.let { receipt ->
                                    payroll += receipt.salaries
                                    revenue += receipt.revenue
                                }
                            }
                            snapshot()
                        }
                    }
                    LoopBeat.ECONOMIC_SHOCK -> {
                        val shock = requireNotNull(state.activeEconomicShock)
                        val choice = shock.options.maxByOrNull {
                            it.delta.cash + it.delta.pmf * 300 - it.delta.techDebt * 300
                        }!!
                        action("shock", shock.options.indexOf(choice).toString(), SimEngine.resolveEconomicShock(state, choice))
                    }
                    LoopBeat.RESULT_PAUSE, LoopBeat.RESULT_REVEALED -> state = SimEngine.proceedAfterResult(state)
                    LoopBeat.CONVERSATION -> {
                        val choices = requireNotNull(state.activeConversation).exchanges[state.conversationStepIndex].choices
                        action("conversation", "0", SimEngine.answerConversation(state, choices.first()))
                    }
                    LoopBeat.RECEIPT -> state = SimEngine.stampReceipt(state)
                    LoopBeat.INVESTMENT -> {
                        val pick = if (strategy.purchase == Purchase.SELECTIVE) selective(state) else null
                        val inv = when (strategy.purchase) {
                            Purchase.SELECTIVE -> pick?.investment
                            Purchase.SKIP -> null
                            Purchase.EVERY_MONTH -> state.activeInvestments.filter { it.costCash <= state.cash / 3 }
                                .maxByOrNull { it.delta.pmf - it.delta.techDebt + it.delta.health + it.delta.mental }
                        }
                        val next = SimEngine.chooseInvestment(state, inv)
                        if (inv != null) {
                            spend += inv.costCash
                            purchaseCount++
                            purchases += "$seed,$strategy,${state.month},${inv.id},${inv.costCash},${state.productMarketFit},${state.techDebt},${state.avgTeamMorale()},${next.productMarketFit},${next.techDebt},${next.avgTeamMorale()},${pick?.reason ?: "every_month"}"
                        }
                        action("investment", inv?.id ?: "skip", next)
                    }
                    LoopBeat.EDGE_RESCUE -> {
                        val rescue = requireNotNull(state.activeEdgeRescue)
                        action("rescue", "A", SimEngine.resolveEdgeRescue(state, rescue.optionA))
                    }
                    LoopBeat.BOARD_MEETING -> {
                        val stance = when {
                            state.runwayMonths() <= 6 && SimEngine.canUseEquityRound(state) -> NegotiationStance.FAIR_ROUND
                            state.runwayMonths() <= 4 -> NegotiationStance.VENTURE_DEBT
                            else -> NegotiationStance.BOOTSTRAP_HOLD
                        }
                        action("board", stance.name, SimEngine.negotiateBoardProposal(state, stance))
                    }
                    LoopBeat.CHAPTER_COMPLETE -> state = SimEngine.continueToNextChapter(state)
                    else -> break
                }
            }
            val result = if (state.gameOver) state.ending?.name ?: "GAME_OVER" else if (state.month == 60 && state.beat == LoopBeat.CHAPTER_COMPLETE) "WIN" else "STALLED_${state.beat}"
            snapshot()
            summary += "$seed,$strategy,$result,${finished.size},${state.month},${state.chapter},${state.cash},${state.productMarketFit},${state.techDebt},${state.runwayMonths()},${scores.size},${scores.average()},${scores.minOrNull() ?: ""},${scores.count { it < 75 }},${scores.count { it >= 90 }},$unfixed,$spend,$purchaseCount,$payroll,$revenue"
        }
        dir.resolve("campaign-summary.csv").writeText(summary.joinToString("\n", postfix = "\n"))
        dir.resolve("ticket-grades.csv").writeText(grades.joinToString("\n", postfix = "\n"))
        dir.resolve("month-end.csv").writeText(months.joinToString("\n", postfix = "\n"))
        dir.resolve("investment-purchases.csv").writeText(purchases.joinToString("\n", postfix = "\n"))
        dir.resolve("strategy-choices.txt").writeText(actions.joinToString("\n", postfix = "\n"))
        throw AssertionError("CAMPAIGN AUDIT EXPORT: ${summary.size - 1} runs, ${grades.size - 1} graded tickets")
    }
}
