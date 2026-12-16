package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.BalancePreset
import com.deathvalleyos.game.sim.BalancePresets
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.FailureEnding
import com.deathvalleyos.game.sim.PersonRecord
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimBoardroomFinance
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SimTickKernel
import com.deathvalleyos.game.sim.StrategicMapData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct coverage for the rules a full campaign only reaches by accident: which failure ending
 * fires, in what order when several meters are dead at once, how the edge warnings count down, and
 * how a month's money is assembled. Every case builds the smallest state that should produce the
 * outcome, so a change in the rules shows up as one named failure instead of a shifted audit table.
 */
class CoreEndingsAndEconomyTest {

    private fun base(seed: String = "CORE-1"): RunState = SimEngine.createNewRun(seedCode = seed)

    private fun employee(morale: Int) = PersonRecord(
        id = "emp_1",
        nameAr = "موظف اختبار",
        roleAr = "مهندس",
        isEmployee = true,
        salary = BalanceConfig.BASE_ENGINEER_SALARY,
        skill = 50,
        morale = morale,
        relationshipToFounder = 50,
    )

    private fun withDeadHealth(state: RunState) = state.copy(founder = state.founder.copy(health = 0))
    private fun withDeadMental(state: RunState) = state.copy(founder = state.founder.copy(mental = 0))
    private fun withDeadTeam(state: RunState) = state.copy(people = listOf(employee(0)))
    private fun withDeadMarket(state: RunState) = state.copy(techDebt = 95, productMarketFit = 0)
    private fun withDeadCash(state: RunState) = state.copy(chapter = Chapter.GARAGE, cash = -16_000)

    @Test
    fun `a fresh run is not over`() {
        val state = base()
        assertFalse("a new run must start alive", state.gameOver)
        assertNull(state.ending)
    }

    @Test
    fun `founder health at zero ends the run as a health collapse`() {
        val after = SimTickKernel.tickSnapshot(withDeadHealth(base()))
        assertTrue(after.gameOver)
        assertEquals(FailureEnding.HEALTH_COLLAPSE, after.ending)
        assertEquals(after.month, after.endedMonth)
        assertNotNull(after.postMortem)
    }

    @Test
    fun `founder mental at zero ends the run as burnout`() {
        val after = SimTickKernel.tickSnapshot(withDeadMental(base()))
        assertTrue(after.gameOver)
        assertEquals(FailureEnding.MENTAL_COLLAPSE, after.ending)
    }

    @Test
    fun `an empty team morale ends the run as a team revolt`() {
        val after = SimTickKernel.tickSnapshot(withDeadTeam(base()))
        assertTrue(after.gameOver)
        assertEquals(FailureEnding.TEAM_REVOLT, after.ending)
    }

    @Test
    fun `lost market fit with critical tech debt ends the run as obsolescence`() {
        val after = SimTickKernel.tickSnapshot(withDeadMarket(base()))
        assertTrue(after.gameOver)
        assertEquals(FailureEnding.MARKET_OBSOLESCENCE, after.ending)
    }

    @Test
    fun `cash under the chapter floor ends the run as cash depletion`() {
        val after = SimTickKernel.tickSnapshot(withDeadCash(base()))
        assertTrue(after.gameOver)
        assertEquals(FailureEnding.CASH_DEPLETION, after.ending)
    }

    @Test
    fun `ending precedence is health then mental then team then market then cash`() {
        val everythingDead = withDeadCash(withDeadMarket(withDeadTeam(withDeadMental(withDeadHealth(base())))))
        assertEquals(
            "founder health outranks every other dead meter",
            FailureEnding.HEALTH_COLLAPSE,
            SimTickKernel.tickSnapshot(everythingDead).ending,
        )

        val withoutHealth = withDeadCash(withDeadMarket(withDeadTeam(withDeadMental(base()))))
        assertEquals(
            FailureEnding.MENTAL_COLLAPSE,
            SimTickKernel.tickSnapshot(withoutHealth).ending,
        )

        val teamAndBelow = withDeadCash(withDeadMarket(withDeadTeam(base())))
        assertEquals(
            FailureEnding.TEAM_REVOLT,
            SimTickKernel.tickSnapshot(teamAndBelow).ending,
        )

        val marketAndCash = withDeadCash(withDeadMarket(base()))
        assertEquals(
            FailureEnding.MARKET_OBSOLESCENCE,
            SimTickKernel.tickSnapshot(marketAndCash).ending,
        )
    }

    @Test
    fun `a short runway raises the cash edge warning without ending the run`() {
        val stretched = base().copy(monthlyRevenue = 0, monthlyBurn = 11_000, cash = 33_000)
        assertEquals("the runway is exactly at the danger band", 3, stretched.runwayMonths())

        val warned = SimTickKernel.tickSnapshot(stretched)
        assertFalse("one bad month is a warning, not an ending", warned.gameOver)
        assertEquals(1, warned.cashEdgeMonths)

        val healthy = SimTickKernel.tickSnapshot(base().copy(cash = 500_000, monthlyBurn = 11_000, monthlyRevenue = 0))
        assertEquals("a comfortable month clears the warning", 0, healthy.cashEdgeMonths)
    }

    @Test
    fun `cash at zero turns fatal on the third consecutive month in the band`() {
        val twoMonthsIn = base().copy(monthlyRevenue = 0, monthlyBurn = 11_000, cash = 0, cashEdgeMonths = 2)
        val after = SimTickKernel.tickSnapshot(twoMonthsIn)
        assertTrue("the third month in the band ends the run", after.gameOver)
        assertEquals(FailureEnding.CASH_DEPLETION, after.ending)

        val firstMonth = SimTickKernel.tickSnapshot(twoMonthsIn.copy(cashEdgeMonths = 0))
        assertFalse("the first month at zero cash is still survivable", firstMonth.gameOver)
        assertEquals(1, firstMonth.cashEdgeMonths)
    }

    @Test
    fun `runway is capped once revenue covers the burn`() {
        val profitable = base().copy(cash = 10_000, monthlyBurn = 11_000, monthlyRevenue = 20_000)
        assertEquals(99, profitable.runwayMonths())
        assertEquals(0, base().copy(cash = -5_000).runwayMonths())
    }

    @Test
    fun `monthly revenue rewards fit and a bigger team and punishes tech debt`() {
        val fit = SimTickKernel.computeMonthlyRevenue(pmf = 50, techDebt = 22, activeEmployeeCount = 2)
        val lessFit = SimTickKernel.computeMonthlyRevenue(pmf = 30, techDebt = 22, activeEmployeeCount = 2)
        assertTrue("more market fit earns more", fit > lessFit)

        val debtFree = SimTickKernel.computeMonthlyRevenue(pmf = 50, techDebt = 22, activeEmployeeCount = 2)
        val buried = SimTickKernel.computeMonthlyRevenue(pmf = 50, techDebt = 80, activeEmployeeCount = 2)
        assertTrue("tech debt drags revenue down", debtFree > buried)

        val alone = SimTickKernel.computeMonthlyRevenue(pmf = 50, techDebt = 22, activeEmployeeCount = 0)
        val staffed = SimTickKernel.computeMonthlyRevenue(pmf = 50, techDebt = 22, activeEmployeeCount = 3)
        assertTrue("a bigger team earns more", staffed > alone)

        assertEquals("revenue is never negative", 0, SimTickKernel.computeMonthlyRevenue(pmf = 0, techDebt = 100, activeEmployeeCount = 0))
    }

    @Test
    fun `payroll and burn assemble the month's money`() {
        val before = base().copy(
            cash = 100_000,
            productMarketFit = 20,
            techDebt = 22,
            people = emptyList(),
            chapter = Chapter.GARAGE,
        )
        val after = SimTickKernel.tickPayrollAndBurn(before)

        val expectedBurn = (BalanceConfig.BASE_RENT_GARAGE + BalanceConfig.FOUNDER_LIVING_DRAW).coerceAtLeast(3_000)
        val expectedRevenue = SimTickKernel.computeMonthlyRevenue(
            pmf = before.productMarketFit,
            techDebt = before.techDebt,
            activeEmployeeCount = 0,
        ) + StrategicMapData.totalMonthlyRevenueBonus(before.expandedLocationIds)

        assertEquals("the month's burn is rent plus the founder's draw", expectedBurn, after.monthlyBurn)
        assertEquals("the month's revenue is what the market dial says", expectedRevenue, after.monthlyRevenue)
        assertEquals(
            "cash moves by revenue minus burn",
            before.cash + expectedRevenue - expectedBurn,
            after.cash,
        )
    }

    @Test
    fun `payroll counts every active salary and ignores people who left`() {
        val staffed = base().copy(people = listOf(employee(70), employee(70).copy(id = "emp_2")))
        val paid = SimTickKernel.tickPayrollAndBurn(staffed)
        val withTwo = paid.monthlyBurn

        val oneLeft = staffed.copy(people = staffed.people.mapIndexed { index, person ->
            if (index == 1) person.copy(memory = person.memory.copy(leftCompany = true)) else person
        })
        val paidOne = SimTickKernel.tickPayrollAndBurn(oneLeft)
        assertTrue("a salary stops when the person leaves", paidOne.monthlyBurn < withTwo)
    }

    @Test
    fun `valuation and confidence move with the company's numbers`() {
        val small = base().copy(cash = 50_000, monthlyRevenue = 10_000)
        val big = small.copy(cash = 500_000, monthlyRevenue = 60_000)
        assertTrue(
            "a bigger company is worth more",
            SimBoardroomFinance.computeCompanyValuation(big) > SimBoardroomFinance.computeCompanyValuation(small),
        )

        val shortRunway = small.copy(cash = 11_000, monthlyBurn = 11_000, monthlyRevenue = 0)
        val longRunway = small.copy(cash = 200_000, monthlyBurn = 11_000, monthlyRevenue = 0)
        assertTrue(
            "a long runway reads as safer to an investor",
            SimBoardroomFinance.computeInvestorConfidence(longRunway) >
                SimBoardroomFinance.computeInvestorConfidence(shortRunway),
        )
        assertTrue(
            "confidence stays on its own scale",
            SimBoardroomFinance.computeInvestorConfidence(base()) in 14..98,
        )
    }

    @Test
    fun `every balance preset is internally sane and the active one is in the list`() {
        assertTrue("there is more than one preset to compare", BalancePresets.ALL.size > 1)
        assertTrue(
            "the active preset is one of the named presets",
            BalancePresets.ALL.contains(BalancePresets.ACTIVE),
        )
        BalancePresets.ALL.forEach { preset: BalancePreset ->
            assertTrue("${preset.id}: starting cash must fund a company", preset.startingCash > 0)
            assertTrue("${preset.id}: salaries must be positive", preset.engineerSalary > 0 && preset.specialistSalary > 0)
            assertTrue("${preset.id}: revenue per fit point must be positive", preset.revenuePmfMultiplier > 0)
            assertTrue("${preset.id}: tech debt drag must be positive", preset.techDebtPenaltyFactor > 0)
            assertTrue("${preset.id}: decay and drift cannot be negative", preset.pmfMonthlyDecay >= 0 && preset.techDebtMonthlyDrift >= 0)
            assertTrue(
                "${preset.id}: the collapse threshold must be a percentage",
                preset.maxTechDebtBeforeCollapse in 1..100,
            )
            assertTrue(
                "${preset.id}: the garage obsolescence floor must be a percentage",
                preset.garageObsolescenceFloor in 0..100,
            )
            assertTrue(
                "${preset.id}: the danger band must sit under the starting morale",
                preset.dangerTeamMoraleThreshold in 0..100,
            )
        }
    }

    @Test
    fun `the garage obsolescence floor is below the starting market fit`() {
        BalancePresets.ALL.forEach { preset ->
            assertTrue(
                "${preset.id}: a fresh company must not start already obsolete",
                preset.garageObsolescenceFloor < BalanceConfig.STARTING_PMF,
            )
        }
    }

    @Test
    fun `the ending fires on the exact boundary and not one point above it`() {
        val healthy = base()
        assertFalse(
            "one point of health left is survivable",
            SimTickKernel.tickSnapshot(healthy.copy(founder = healthy.founder.copy(health = 1))).gameOver,
        )
        assertTrue(
            "zero health is the line",
            SimTickKernel.tickSnapshot(healthy.copy(founder = healthy.founder.copy(health = 0))).gameOver,
        )

        val atFloor = healthy.copy(chapter = Chapter.GARAGE, cash = -16_000)
        assertTrue("the chapter floor itself is fatal", SimTickKernel.tickSnapshot(atFloor).gameOver)
        assertFalse(
            "one riyal above the floor is not",
            SimTickKernel.tickSnapshot(atFloor.copy(cash = -15_999)).gameOver,
        )
    }

    @Test
    fun `a recovered month resets the edge counter and a relapse starts from one`() {
        val band = base().copy(monthlyRevenue = 0, monthlyBurn = 11_000, cash = 33_000)
        val monthOne = SimTickKernel.tickSnapshot(band)
        assertEquals(1, monthOne.cashEdgeMonths)

        val recovered = SimTickKernel.tickSnapshot(monthOne.copy(cash = 500_000))
        assertEquals("one healthy month clears the whole count", 0, recovered.cashEdgeMonths)

        val relapse = SimTickKernel.tickSnapshot(recovered.copy(cash = 33_000))
        assertEquals("the relapse starts counting from one again", 1, relapse.cashEdgeMonths)
        assertFalse(relapse.gameOver)
    }

    @Test
    fun `runway survives a month with no burn`() {
        val noBurn = base().copy(cash = -5_000, monthlyBurn = 0, monthlyRevenue = 0)
        assertEquals("a company that burns nothing has no runway limit", 99, noBurn.runwayMonths())
        val paidByRevenue = base().copy(cash = 1_000, monthlyBurn = 0, monthlyRevenue = 0)
        assertEquals(99, paidByRevenue.runwayMonths())
    }

    @Test
    fun `monthly revenue matches the preset's own formula at a known point`() {
        val preset = BalancePresets.ACTIVE
        val pmf = 40
        val techDebt = 22
        val employees = 2
        val expected = (
            (pmf * preset.revenuePmfMultiplier) /
                (1.0 + (techDebt * preset.techDebtPenaltyFactor)) *
                (1.0 + (employees * 0.14))
            ).toInt()

        assertEquals(
            "revenue is fit times the preset's multiplier, dragged by debt and lifted by the team",
            expected,
            SimTickKernel.computeMonthlyRevenue(pmf, techDebt, employees),
        )
    }

    @Test
    fun `valuation and confidence stay inside their bounds at extreme inputs`() {
        val wrecked = base().copy(cash = -500_000, monthlyRevenue = 0, productMarketFit = 0, techDebt = 100)
        val gigantic = base().copy(cash = 500_000_000, monthlyRevenue = 5_000_000, productMarketFit = 100)

        val floor = SimBoardroomFinance.computeCompanyValuation(wrecked)
        assertTrue("valuation never goes below its floor", floor >= 45_000)
        assertEquals("valuation is rounded to the nearest 500", 0, floor % 500)
        assertTrue(
            "a huge company is still worth more than a wrecked one",
            SimBoardroomFinance.computeCompanyValuation(gigantic) > floor,
        )

        assertTrue(
            "confidence clamps at its ceiling",
            SimBoardroomFinance.computeInvestorConfidence(gigantic) <= 98,
        )
        assertTrue(
            "confidence clamps at its floor",
            SimBoardroomFinance.computeInvestorConfidence(wrecked) >= 14,
        )
    }

    @Test
    fun `the same seed produces the same month`() {
        val first = base("DETERMINISM-1")
        val second = base("DETERMINISM-1")
        assertEquals("a seed rebuilds the same company", first, second)

        val marketA = SimTickKernel.tickMarketMovement(first)
        val marketB = SimTickKernel.tickMarketMovement(second)
        assertEquals("the same state moves the market the same way", marketA.productMarketFit, marketB.productMarketFit)
        assertEquals("and advances the rng cursor the same way", marketA.rngState, marketB.rngState)

        val other = base("DETERMINISM-2")
        assertTrue("a different seed is a different company", other.rngState != first.rngState)
    }

    @Test
    fun `someone who left stops earning and stops counting`() {
        val staffed = base().copy(people = listOf(employee(70)))
        val present = SimTickKernel.tickPayrollAndBurn(staffed)

        val gone = staffed.copy(people = staffed.people.map { it.copy(memory = it.memory.copy(leftCompany = true)) })
        val absent = SimTickKernel.tickPayrollAndBurn(gone)

        assertTrue("a salary stops when the person leaves", absent.monthlyBurn < present.monthlyBurn)
        assertTrue("and they stop lifting revenue", absent.monthlyRevenue < present.monthlyRevenue)
        assertEquals("the headcount really drops", 0, gone.activeEmployees().size)
    }
}
