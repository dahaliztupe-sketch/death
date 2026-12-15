package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.ShiftPolicyBot
import com.deathvalleyos.game.sim.SimEngine
import org.junit.Test

/**
 * Headless campaign audit: 8 seeds x 6 strategies, printed as a table so numbers can be compared
 * before and after a balance change. It asserts nothing about the outcome on purpose; the table in
 * the CI log is the evidence.
 */
class BalanceAuditTest {

    private data class Campaign(
        val seed: String,
        val strategy: String,
        val win: Boolean,
        val months: Int,
        val endCash: Int,
        val minRunway: Int,
        val maxDebt: Int,
        val endPmf: Int,
        val ending: String,
        val rescues: Int,
        val shocks: Int,
    )

    private val seeds = listOf("DV-A1", "DV-A2", "DV-B1", "DV-B2", "DV-C1", "DV-C2", "DV-D1", "DV-D2")

    private fun runCampaign(seed: String, policy: ShiftPolicyBot.TicketPolicy, invest: Boolean): Campaign {
        var state = SimEngine.createNewRun(seedCode = seed)
        var guard = 0
        var minRunway = Int.MAX_VALUE
        var maxDebt = 0
        var rescues = 0
        var shocks = 0
        while (!state.gameOver && guard < 600) {
            guard++
            minRunway = minOf(minRunway, state.runwayMonths())
            maxDebt = maxOf(maxDebt, state.techDebt)
            when (state.beat) {
                LoopBeat.ECONOMIC_SHOCK -> {
                    shocks++
                    val shock = requireNotNull(state.activeEconomicShock)
                    val opt = shock.options.maxByOrNull {
                        it.delta.cash + it.delta.pmf * 300 - it.delta.techDebt * 300
                    } ?: shock.options.first()
                    state = SimEngine.resolveEconomicShock(state, opt)
                }
                LoopBeat.TICKET_QUEUE -> state = ShiftPolicyBot.playMonthShift(state, policy)
                LoopBeat.TICKET_OPEN, LoopBeat.SOP_BINDER, LoopBeat.DEVICE_CONSOLE,
                LoopBeat.REMOTE_DESKTOP, LoopBeat.ADUC_PANEL, LoopBeat.EMPLOYEE_CHAT,
                LoopBeat.FIREWALL_SIEM, LoopBeat.RESOLVE_NOTE, LoopBeat.TICKET_GRADE ->
                    state = ShiftPolicyBot.solveActiveTicket(
                        state,
                        shouldPass = policy != ShiftPolicyBot.TicketPolicy.ALL_FAIL,
                    )
                LoopBeat.RESULT_PAUSE, LoopBeat.RESULT_REVEALED -> state = SimEngine.proceedAfterResult(state)
                LoopBeat.CONVERSATION -> {
                    val conv = requireNotNull(state.activeConversation)
                    val choice = conv.exchanges[state.conversationStepIndex].choices.firstOrNull()
                    state = if (choice == null) {
                        SimEngine.skipConversation(state)
                    } else {
                        SimEngine.answerConversation(state, choice)
                    }
                }
                LoopBeat.RECEIPT -> state = SimEngine.stampReceipt(state)
                LoopBeat.INVESTMENT -> {
                    val pick = if (!invest) {
                        null
                    } else {
                        state.activeInvestments
                            .filter { it.costCash <= state.cash / 3 }
                            .maxByOrNull { it.delta.pmf - it.delta.techDebt + it.delta.health + it.delta.mental }
                    }
                    state = SimEngine.chooseInvestment(state, pick)
                }
                LoopBeat.EDGE_RESCUE -> {
                    rescues++
                    val rescue = requireNotNull(state.activeEdgeRescue)
                    state = SimEngine.resolveEdgeRescue(state, rescue.optionA)
                }
                LoopBeat.BOARD_MEETING -> {
                    val stance = when {
                        state.runwayMonths() <= 6 && SimEngine.canUseEquityRound(state) -> NegotiationStance.FAIR_ROUND
                        state.runwayMonths() <= 4 -> NegotiationStance.VENTURE_DEBT
                        else -> NegotiationStance.BOOTSTRAP_HOLD
                    }
                    state = SimEngine.negotiateBoardProposal(state, stance)
                }
                LoopBeat.CHAPTER_COMPLETE -> {
                    if (state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS || state.chapter == Chapter.LEGACY) break
                    state = SimEngine.continueToNextChapter(state)
                }
                else -> if (state.gameOver) break
            }
        }
        val win = !state.gameOver && state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS
        return Campaign(
            seed = seed,
            strategy = "",
            win = win,
            months = state.month,
            endCash = state.cash,
            minRunway = if (minRunway == Int.MAX_VALUE) 0 else minRunway,
            maxDebt = maxDebt,
            endPmf = state.productMarketFit,
            ending = state.ending?.name ?: "-",
            rescues = rescues,
            shocks = shocks,
        )
    }

    @Test
    fun `a stressed team actually collapses`() {
        // Bad play with no investment is the stress scenario: the team must be able to break,
        // otherwise the team axis of failure is decorative.
        val endings = seeds.map { runCampaign(it, ShiftPolicyBot.TicketPolicy.ALL_FAIL, invest = false).ending }
        println("TEAM_AXIS|endings=$endings")
        org.junit.Assert.assertTrue(
            "No campaign ended in a team collapse: $endings",
            endings.any { it == "TEAM_REVOLT" },
        )
    }

    @Test
    fun `print the 48 campaign balance table`() {
        val strategies = listOf(
            Triple("PASS_BUY", ShiftPolicyBot.TicketPolicy.ALL_PASS, true),
            Triple("PASS_SKIP", ShiftPolicyBot.TicketPolicy.ALL_PASS, false),
            Triple("MIX_BUY", ShiftPolicyBot.TicketPolicy.MIXED, true),
            Triple("MIX_SKIP", ShiftPolicyBot.TicketPolicy.MIXED, false),
            Triple("FAIL_BUY", ShiftPolicyBot.TicketPolicy.ALL_FAIL, true),
            Triple("FAIL_SKIP", ShiftPolicyBot.TicketPolicy.ALL_FAIL, false),
        )
        val rows = mutableListOf<Campaign>()
        strategies.forEach { (name, policy, invest) ->
            seeds.forEach { seed ->
                val c = runCampaign(seed, policy, invest).copy(strategy = name)
                rows += c
                println(
                    "AUDIT|${c.seed}|$name|win=${c.win}|months=${c.months}|cash=${c.endCash}|" +
                        "minRunway=${c.minRunway}|maxDebt=${c.maxDebt}|endPmf=${c.endPmf}|" +
                        "rescues=${c.rescues}|shocks=${c.shocks}|ending=${c.ending}",
                )
            }
        }
        val wins = rows.count { it.win }
        val runways = rows.map { it.minRunway }.sorted()
        val debts = rows.map { it.maxDebt }.sorted()
        val pmfs = rows.map { it.endPmf }.sorted()
        println(
            "AUDIT_SUMMARY|campaigns=${rows.size}|wins=$wins|winRate=${(wins * 100) / rows.size}%|" +
                "minRunway=${runways.first()}|medianMinRunway=${runways[runways.size / 2]}|" +
                "debtP50=${debts[debts.size / 2]}|debtP90=${debts[(debts.size * 9) / 10]}|" +
                "pmfP10=${pmfs[pmfs.size / 10]}|pmfP50=${pmfs[pmfs.size / 2]}|" +
                "rescues=${rows.sumOf { it.rescues }}|shocks=${rows.sumOf { it.shocks }}",
        )
    }
}
