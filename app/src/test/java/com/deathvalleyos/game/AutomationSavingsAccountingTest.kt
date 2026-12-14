package com.deathvalleyos.game

import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketPriority
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression: the monthly receipt printed "وفورات الأتمتة المطوّرة" as a positive cash line for every
 * automation runbook run, but the amount was never taken off the month's operating burn, so the
 * receipt and the balance disagreed and the automation credit bought nothing but time.
 */
class AutomationSavingsAccountingTest {

    @Test
    fun `automation runbook savings reach cash and reconcile with the monthly receipt`() {
        val base = SimEngine.createNewRun("AUTO-SAVE-1").copy(cash = 95_000, automationCredits = 2)
        val ticket = base.activeShift!!.queueTicketIds
            .mapNotNull { TicketData.findById(it) }
            .first { !it.isUnsafeRequest && it.priority != TicketPriority.CRITICAL }

        val opened = SimEngine.openTicket(base, ticket.id)
        val automated = SimEngine.runAutomationRunbook(opened)
        assertEquals(1, automated.activeShift!!.automationRunsInShift)
        assertEquals(1, automated.automationCredits)

        val withoutAutomation = SimEngine.tickPayrollAndBurn(opened)
        val withAutomation = SimEngine.tickPayrollAndBurn(automated)

        val plainReceipt = requireNotNull(withoutAutomation.activeReceipt)
        val receipt = requireNotNull(withAutomation.activeReceipt)
        assertEquals(0, plainReceipt.automationSavings)
        assertEquals(900, receipt.automationSavings)

        // The saving must show up as a real reduction of the month's burn ...
        assertEquals(
            "Automation savings must reduce the month's burn",
            900,
            withoutAutomation.monthlyBurn - withAutomation.monthlyBurn,
        )
        // ... and therefore in the money the player actually keeps.
        assertEquals(
            "Automation savings must increase the month's net cash flow",
            900,
            withAutomation.cash - withoutAutomation.cash,
        )
        assertEquals(withAutomation.cash, receipt.cashAfter)

        val itemizedNet = receipt.revenue -
            receipt.salaries -
            receipt.rent -
            receipt.founderLiving -
            receipt.expansionBurn -
            receipt.debtAndShockBurn +
            receipt.officeSavings +
            receipt.crisisCashDelta +
            receipt.automationSavings
        assertEquals("Receipt rows must add up to the net movement", itemizedNet, receipt.netChange)
        assertEquals(
            "Closing balance must equal the opening balance plus the net movement",
            automated.cash + receipt.netChange,
            receipt.cashAfter,
        )
    }
}
