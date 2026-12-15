package com.deathvalleyos.game

import com.deathvalleyos.game.sim.*
import java.io.File
import org.junit.Test

/** Test-only run of the real game simulation. No direct edits to money, tickets, grades or clocks. */
class CampaignBalanceAuditTest {
    private enum class Strategy { RESPONSIVE, SKIP_INVESTMENT, RIGID, MISS_ONE_IN_SIX, MISS_ONE_IN_NINE }

    @Test fun compareFixedSeeds() {
        val dir = File("build/reports/tests/campaign-audit").apply { mkdirs() }
        val summary = mutableListOf("seed,strategy,result,months_completed,ending_month,chapter,cash,pmf,tech_debt,runway,tickets,mean,min,below_75,at_least_90,ordinary_faults_left_unfixed,investment_spend,investment_count,payroll_total,revenue_total")
        val grades = mutableListOf("seed,strategy,month,ticket,score,checks,note,safety,time,forbidden,sla_escalated,ordinary_fault_left_unfixed")
        val months = mutableListOf("seed,strategy,month,chapter,cash,pmf,tech_debt,runway,beat,ending")
        val purchases = mutableListOf("seed,strategy,month,investment,cost,pmf_before,tech_debt_before,mean_morale_before,pmf_after,tech_debt_after,mean_morale_after")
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
                months += "$seed,$strategy,${state.month},${state.chapter},${state.cash},${state.productMarketFit},${state.techDebt},${state.runwayMonths()},${state.beat},${state.ending ?: ""}"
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
                            when (strategy) {
                                Strategy.MISS_ONE_IN_SIX -> ordinary % 6 == 0
                                Strategy.MISS_ONE_IN_NINE -> ordinary % 9 == 0
                                else -> false
                            }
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
                        val choice = if (strategy == Strategy.RIGID) shock.options.last() else shock.options.maxByOrNull {
                            it.delta.cash + it.delta.pmf * 300 - it.delta.techDebt * 300
                        }!!
                        action("shock", shock.options.indexOf(choice).toString(), SimEngine.resolveEconomicShock(state, choice))
                    }
                    LoopBeat.RESULT_PAUSE, LoopBeat.RESULT_REVEALED -> state = SimEngine.proceedAfterResult(state)
                    LoopBeat.CONVERSATION -> {
                        val choices = requireNotNull(state.activeConversation).exchanges[state.conversationStepIndex].choices
                        if (strategy == Strategy.RIGID) action("conversation", "skip", SimEngine.skipConversation(state))
                        else action("conversation", "0", SimEngine.answerConversation(state, choices.first()))
                    }
                    LoopBeat.RECEIPT -> state = SimEngine.stampReceipt(state)
                    LoopBeat.INVESTMENT -> {
                        val inv = if (strategy != Strategy.RIGID && strategy != Strategy.SKIP_INVESTMENT) state.activeInvestments.filter { it.costCash <= state.cash / 3 }
                            .maxByOrNull { it.delta.pmf - it.delta.techDebt + it.delta.health + it.delta.mental } else null
                        val next = SimEngine.chooseInvestment(state, inv)
                        if (inv != null) {
                            spend += inv.costCash
                            purchaseCount++
                            purchases += "$seed,$strategy,${state.month},${inv.id},${inv.costCash},${state.productMarketFit},${state.techDebt},${state.avgTeamMorale()},${next.productMarketFit},${next.techDebt},${next.avgTeamMorale()}"
                        }
                        action("investment", inv?.id ?: "skip", next)
                    }
                    LoopBeat.EDGE_RESCUE -> {
                        val rescue = requireNotNull(state.activeEdgeRescue)
                        val opt = if (strategy == Strategy.RIGID) rescue.optionB else rescue.optionA
                        action("rescue", if (strategy == Strategy.RIGID) "B" else "A", SimEngine.resolveEdgeRescue(state, opt))
                    }
                    LoopBeat.BOARD_MEETING -> {
                        val stance = when {
                            strategy == Strategy.RIGID -> NegotiationStance.BOOTSTRAP_HOLD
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
