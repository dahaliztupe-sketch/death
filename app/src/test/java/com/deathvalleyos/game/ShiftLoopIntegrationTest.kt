package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.ShiftPolicyBot
import com.deathvalleyos.game.sim.SimEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShiftLoopIntegrationTest {

    private fun runShiftCampaign(seed: String, policy: ShiftPolicyBot.TicketPolicy) = run {
        var state = SimEngine.createNewRun(seedCode = seed)
        var guard = 0
        while (!state.gameOver && guard < 400) {
            guard++
            when (state.beat) {
                LoopBeat.ECONOMIC_SHOCK -> {
                    val shock = requireNotNull(state.activeEconomicShock)
                    val opt = if (policy == ShiftPolicyBot.TicketPolicy.ALL_FAIL) {
                        shock.options.last()
                    } else {
                        shock.options.maxByOrNull { it.delta.cash + it.delta.pmf * 300 - it.delta.techDebt * 300 }
                            ?: shock.options.first()
                    }
                    state = SimEngine.resolveEconomicShock(state, opt)
                }
                LoopBeat.TICKET_QUEUE -> {
                    state = ShiftPolicyBot.playMonthShift(state, policy)
                }
                LoopBeat.TICKET_OPEN,
                LoopBeat.SOP_BINDER,
                LoopBeat.DEVICE_CONSOLE,
                LoopBeat.REMOTE_DESKTOP,
                LoopBeat.ADUC_PANEL,
                LoopBeat.EMPLOYEE_CHAT,
                LoopBeat.FIREWALL_SIEM,
                LoopBeat.RESOLVE_NOTE,
                LoopBeat.TICKET_GRADE -> {
                    state = ShiftPolicyBot.solveActiveTicket(
                        state,
                        shouldPass = policy == ShiftPolicyBot.TicketPolicy.ALL_PASS,
                    )
                }
                LoopBeat.RESULT_PAUSE, LoopBeat.RESULT_REVEALED -> {
                    state = SimEngine.proceedAfterResult(state)
                }
                LoopBeat.CONVERSATION -> {
                    val conv = requireNotNull(state.activeConversation)
                    val choice = if (policy == ShiftPolicyBot.TicketPolicy.ALL_FAIL) {
                        state = SimEngine.skipConversation(state)
                        null
                    } else {
                        conv.exchanges[state.conversationStepIndex].choices.first()
                    }
                    if (choice != null) {
                        state = SimEngine.answerConversation(state, choice)
                    }
                }
                LoopBeat.RECEIPT -> {
                    state = SimEngine.stampReceipt(state)
                }
                LoopBeat.INVESTMENT -> {
                    val inv = if (policy == ShiftPolicyBot.TicketPolicy.ALL_PASS) {
                        state.activeInvestments
                            .filter { it.costCash <= state.cash / 3 }
                            .maxByOrNull { it.delta.pmf - it.delta.techDebt + it.delta.health + it.delta.mental }
                    } else null
                    state = SimEngine.chooseInvestment(state, inv)
                }
                LoopBeat.EDGE_RESCUE -> {
                    val rescue = requireNotNull(state.activeEdgeRescue)
                    val opt = if (policy == ShiftPolicyBot.TicketPolicy.ALL_PASS) rescue.optionA else rescue.optionB
                    state = SimEngine.resolveEdgeRescue(state, opt)
                }
                LoopBeat.BOARD_MEETING -> {
                    val stance = when {
                        policy == ShiftPolicyBot.TicketPolicy.ALL_FAIL -> NegotiationStance.BOOTSTRAP_HOLD
                        state.runwayMonths() <= 6 && SimEngine.canUseEquityRound(state) -> NegotiationStance.FAIR_ROUND
                        state.runwayMonths() <= 4 -> NegotiationStance.VENTURE_DEBT
                        else -> NegotiationStance.BOOTSTRAP_HOLD
                    }
                    state = SimEngine.negotiateBoardProposal(state, stance)
                }
                LoopBeat.CHAPTER_COMPLETE -> {
                    if (state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS || state.chapter == Chapter.LEGACY) {
                        break
                    }
                    state = SimEngine.continueToNextChapter(state)
                }
                LoopBeat.GAME_OVER -> break
            }
        }
        state
    }

    @Test
    fun `60 months of all-pass shifts completes all 4 chapters cleanly with 180 graded tickets`() {
        val finalState = runShiftCampaign("SHIFT-WIN-60", ShiftPolicyBot.TicketPolicy.ALL_PASS)
        assertFalse("Unexpected failure: ${finalState.ending} at m${finalState.month}", finalState.gameOver)
        assertEquals(Chapter.LEGACY, finalState.chapter)
        assertEquals(BalanceConfig.FULL_CAMPAIGN_MONTHS, finalState.month)
        assertEquals(LoopBeat.CHAPTER_COMPLETE, finalState.beat)
        assertEquals(180, finalState.decisionLog.size)
        assertTrue(finalState.activeShift?.completedGrades?.size == 3)
        assertTrue(finalState.activeShift?.completedGrades?.all { it.totalScore >= 90 } == true)
    }

    @Test
    fun `all-fail shift policy drives campaign into an existing failure ending`() {
        val failed = runShiftCampaign("SHIFT-FAIL-60", ShiftPolicyBot.TicketPolicy.ALL_FAIL)
        assertTrue("Expected all-fail policy to end in GameOver", failed.gameOver)
        assertEquals(LoopBeat.GAME_OVER, failed.beat)
        assertNotNull(failed.ending)
        assertNotNull(failed.postMortem)
    }
}
