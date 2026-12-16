package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.BalancePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The presets are only useful if BalanceConfig actually reads the active one. */
class BalancePresetWiringTest {

    @Test
    fun `balance config follows the active preset`() {
        val active = BalancePresets.ACTIVE
        assertEquals(active.startingCash, BalanceConfig.STARTING_CASH)
        assertEquals(active.engineerSalary, BalanceConfig.BASE_ENGINEER_SALARY)
        assertEquals(active.specialistSalary, BalanceConfig.BASE_SPECIALIST_SALARY)
        assertEquals(active.revenuePmfMultiplier, BalanceConfig.REVENUE_PMF_MULTIPLIER, 0.0)
        assertEquals(active.techDebtPenaltyFactor, BalanceConfig.TECH_DEBT_PENALTY_FACTOR, 0.0)
        assertEquals(active.maxTechDebtBeforeCollapse, BalanceConfig.MAX_TECH_DEBT_BEFORE_COLLAPSE)
        assertEquals(active.dangerTeamMoraleThreshold, BalanceConfig.DANGER_TEAM_MORALE_THRESHOLD)
        assertEquals(active.moraleWearAmount, BalanceConfig.MORALE_WEAR_AMOUNT)
        assertEquals(active.techDebtMonthlyDrift, BalanceConfig.TECH_DEBT_MONTHLY_DRIFT)
    }

    @Test
    fun `the two presets are different and both complete`() {
        assertNotEquals(BalancePresets.BASELINE.id, BalancePresets.PRESSURE.id)
        assertTrue(BalancePresets.ALL.size >= 2)
        assertTrue(
            "the pressure preset must be tighter than the baseline",
            BalancePresets.PRESSURE.revenuePmfMultiplier < BalancePresets.BASELINE.revenuePmfMultiplier,
        )
        assertTrue(
            "the pressure preset must cost more per head",
            BalancePresets.PRESSURE.engineerSalary > BalancePresets.BASELINE.engineerSalary,
        )
        BalancePresets.ALL.forEach {
            assertTrue(it.labelAr.isNotBlank())
            assertTrue(it.reasonAr.isNotBlank())
        }
    }
}
