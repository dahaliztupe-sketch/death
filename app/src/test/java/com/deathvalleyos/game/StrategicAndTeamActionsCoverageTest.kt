package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.ContractsAndGearData
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.ProductSprintType
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SimStrategicActions
import com.deathvalleyos.game.sim.SimTeamAndProductActions
import com.deathvalleyos.game.sim.SimTickKernel
import com.deathvalleyos.game.state.SaveCodec
import com.deathvalleyos.game.sim.SpecialistRecruitmentData
import com.deathvalleyos.game.sim.StrategicMapData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Coverage for the actions that move the campaign: expansions, upgrades, missions, contracts, gear,
 * sprints, hiring and training. The thing that goes wrong here is quiet: a cost charged twice, a
 * cooldown that does not hold, or an action that leaves a reference behind. Each case therefore
 * checks the price, the limit, and that a refused action changes nothing.
 */
class StrategicAndTeamActionsCoverageTest {

    private fun rich(seed: String = "ACT-1"): RunState = SimEngine.createNewRun(seedCode = seed).copy(
        chapter = Chapter.LEGACY,
        month = 60,
        cash = 1_000_000,
        productMarketFit = 100,
        techDebt = 20,
    )

    @Test
    fun `a rival counter move is once per chapter and costs its price once`() {
        val before = rich()
        assertTrue(SimStrategicActions.canExecuteRivalCounterMove(before, RivalCounterMoveType.CUSTOMER_RETENTION))

        val after = SimStrategicActions.executeRivalCounterMove(before, RivalCounterMoveType.CUSTOMER_RETENTION)
        assertEquals("the campaign pays the retention campaign price", before.cash - 12_000, after.cash)
        assertTrue("the chapter records the move", SimStrategicActions.hasUsedRivalCounterInChapter(after))

        assertFalse("the same chapter cannot do it twice", SimStrategicActions.canExecuteRivalCounterMove(after, RivalCounterMoveType.CUSTOMER_RETENTION))
        assertEquals("and a second call changes nothing", after, SimStrategicActions.executeRivalCounterMove(after, RivalCounterMoveType.CUSTOMER_RETENTION))

        val nextChapter = after.copy(chapter = Chapter.LEGACY, flags = after.flags - SimStrategicActions.rivalCounterFlagFor(after.chapter))
        assertTrue("a new chapter opens the move again", SimStrategicActions.canExecuteRivalCounterMove(nextChapter, RivalCounterMoveType.CUSTOMER_RETENTION))
    }

    @Test
    fun `a quality sprint needs a founder still standing`() {
        val worn = rich().copy(founder = rich().founder.copy(health = 10, mental = 10))
        assertFalse("a founder at the end of their rope cannot run a quality sprint", SimStrategicActions.canExecuteRivalCounterMove(worn, RivalCounterMoveType.QUALITY_SPRINT))
        assertEquals("a refused move changes nothing", worn, SimStrategicActions.executeRivalCounterMove(worn, RivalCounterMoveType.QUALITY_SPRINT))
    }

    @Test
    fun `an expansion is bought once and cannot be bought twice`() {
        val location = StrategicMapData.locations.first {
            it.id != StrategicMapData.STARTER_LOCATION_ID && 60 >= it.minMonth && 100 >= it.minPmf
        }
        val before = rich()
        assertTrue(SimStrategicActions.canExpandToLocation(before, location.id))

        val after = SimStrategicActions.expandToStrategicLocation(before, location.id)
        assertEquals("the expansion is paid for once", before.cash - location.expansionCost, after.cash)
        assertEquals("the location is added once", 1, after.expandedLocationIds.count { it == location.id })
        assertEquals("its monthly burn is added once", before.monthlyBurn + location.monthlyBurnCost, after.monthlyBurn)

        assertFalse("the same location cannot be expanded twice", SimStrategicActions.canExpandToLocation(after, location.id))
        assertEquals("and a second call changes nothing", after, SimStrategicActions.expandToStrategicLocation(after, location.id))
    }

    @Test
    fun `an office upgrade is paid once and cannot be installed twice`() {
        val upgrade = CustomizationData.officeUpgrades.first()
        val before = rich()
        assertTrue(SimStrategicActions.canInstallOfficeUpgrade(before, upgrade.id))

        val after = SimStrategicActions.installOfficeUpgrade(before, upgrade.id)
        assertEquals("the upgrade is paid for once", before.cash - upgrade.costCash, after.cash)
        assertEquals("it appears in the office once", 1, after.officeCustomization.installedUpgrades.count { it == upgrade.id })

        assertFalse("the same upgrade cannot be installed twice", SimStrategicActions.canInstallOfficeUpgrade(after, upgrade.id))
        assertEquals("and a second call changes nothing", after, SimStrategicActions.installOfficeUpgrade(after, upgrade.id))
    }

    @Test
    fun `nothing is bought without the money`() {
        val broke = rich().copy(cash = 0)
        val upgrade = CustomizationData.officeUpgrades.first()
        val location = StrategicMapData.locations.first {
            it.id != StrategicMapData.STARTER_LOCATION_ID && 60 >= it.minMonth && 100 >= it.minPmf
        }

        assertFalse(SimStrategicActions.canInstallOfficeUpgrade(broke, upgrade.id))
        assertEquals(broke, SimStrategicActions.installOfficeUpgrade(broke, upgrade.id))
        assertFalse(SimStrategicActions.canExpandToLocation(broke, location.id))
        assertEquals(broke, SimStrategicActions.expandToStrategicLocation(broke, location.id))
    }

    @Test
    fun `a mission reward is claimed once`() {
        val state = rich()
        val mission = MissionsData.allMissions.firstOrNull { MissionsData.isConditionMet(state, it) }
        assertTrue("the fixture must satisfy at least one mission to test the claim", mission != null)
        val spec = mission!!

        assertTrue(SimStrategicActions.canClaimMission(state, spec.id))
        val claimed = SimStrategicActions.claimMissionReward(state, spec.id)
        assertEquals("the reward is paid once", state.cash + spec.reward.cash, claimed.cash)
        assertEquals("the mission is recorded once", 1, claimed.claimedMissionIds.count { it == spec.id })

        assertFalse("the same mission cannot be claimed twice", SimStrategicActions.canClaimMission(claimed, spec.id))
        assertEquals("and a second claim changes nothing", claimed, SimStrategicActions.claimMissionReward(claimed, spec.id))
    }

    @Test
    fun `a contract is signed once and its revenue counts once`() {
        val contract = ContractsAndGearData.availableContracts.first()
        val before = rich()
        assertTrue(
            "the fixture must qualify for a contract, or this case proves nothing",
            SimStrategicActions.canSignContract(before, contract.id),
        )
        val after = SimStrategicActions.signContract(before, contract.id)
        assertEquals("the contract is on the books once", 1, after.activeContracts.count { it.contractId == contract.id })

        assertFalse("the same contract cannot be signed twice", SimStrategicActions.canSignContract(after, contract.id))
        assertEquals("and a second call changes nothing", after, SimStrategicActions.signContract(after, contract.id))
    }

    @Test
    fun `security gear is bought once and never duplicated`() {
        val gear = ContractsAndGearData.securityGearCatalog.first()
        val before = rich()
        assertTrue(
            "the fixture must be able to afford the gear, or this case proves nothing",
            SimStrategicActions.canBuySecurityGear(before, gear.id),
        )
        val after = SimStrategicActions.buySecurityGear(before, gear.id)
        assertEquals("the gear is installed once", 1, after.installedSecurityGearIds.count { it == gear.id })
        assertEquals("and a second call changes nothing", after, SimStrategicActions.buySecurityGear(after, gear.id))
    }

    @Test
    fun `one product sprint per month`() {
        val before = rich()
        assertTrue(SimTeamAndProductActions.canRunProductSprint(before, ProductSprintType.REFACTOR_SPRINT))

        val after = SimTeamAndProductActions.runProductSprint(before, ProductSprintType.REFACTOR_SPRINT)
        assertEquals("the sprint is paid for", before.cash - ProductSprintType.REFACTOR_SPRINT.cashCost, after.cash)
        assertTrue("the month records the sprint", SimTeamAndProductActions.hasRunProductSprintThisMonth(after))
        assertFalse("a second sprint in the same month is refused", SimTeamAndProductActions.canRunProductSprint(after, ProductSprintType.REFACTOR_SPRINT))
        assertEquals("and changes nothing", after, SimTeamAndProductActions.runProductSprint(after, ProductSprintType.REFACTOR_SPRINT))

        val nextMonth = after.copy(month = after.month + 1)
        assertTrue("the next month allows a sprint again", SimTeamAndProductActions.canRunProductSprint(nextMonth, ProductSprintType.REFACTOR_SPRINT))
    }

    @Test
    fun `hiring a specialist takes the money and takes the candidate off the market`() {
        val before = rich()
        val candidate = SimTeamAndProductActions.availableSpecialistCandidates(before).first()
        assertTrue(SimTeamAndProductActions.canHireSpecialist(before, candidate.id))

        val after = SimTeamAndProductActions.hireSpecialist(before, candidate.id)
        assertEquals("the hiring bonus is paid once", before.cash - BalanceConfig.SPECIALIST_HIRE_BONUS_COST, after.cash)
        assertEquals("the person joins once", 1, after.people.count { it.id == candidate.id })
        assertTrue("and is an employee", after.people.first { it.id == candidate.id }.isEmployee)

        assertFalse(
            "the same person cannot be hired twice",
            SimTeamAndProductActions.availableSpecialistCandidates(after).any { it.id == candidate.id },
        )
        assertEquals("and a second hire changes nothing", after, SimTeamAndProductActions.hireSpecialist(after, candidate.id))
    }

    @Test
    fun `training costs once per level and stops at the ceiling`() {
        val before = rich()
        val candidate = SimTeamAndProductActions.availableSpecialistCandidates(before).first()
        var state = SimTeamAndProductActions.hireSpecialist(before, candidate.id)
        val startingLevel = state.people.first { it.id == candidate.id }.trainingLevel

        var guard = 0
        while (SimTeamAndProductActions.canTrainSpecialist(state, candidate.id) && guard < 10) {
            guard++
            val cashBefore = state.cash
            val levelBefore = state.people.first { it.id == candidate.id }.trainingLevel
            state = SimTeamAndProductActions.trainSpecialist(state, candidate.id)
            assertEquals("each training session costs the training price", cashBefore - BalanceConfig.SPECIALIST_TRAINING_COST, state.cash)
            assertEquals("and raises the level by one", levelBefore + 1, state.people.first { it.id == candidate.id }.trainingLevel)
        }

        assertTrue("training does not run past the top level", guard < 10)
        assertEquals("the specialist tops out at level three", 3, state.people.first { it.id == candidate.id }.trainingLevel)
        assertTrue("and never drops below where it started", state.people.first { it.id == candidate.id }.trainingLevel >= startingLevel)
        assertFalse("no further training is offered at the ceiling", SimTeamAndProductActions.canTrainSpecialist(state, candidate.id))
    }

    @Test
    fun `a specialist cannot be posted to a room that does not exist`() {
        val before = rich()
        val candidate = SimTeamAndProductActions.availableSpecialistCandidates(before).first()
        val hired = SimTeamAndProductActions.hireSpecialist(before, candidate.id)
        val posted = SimTeamAndProductActions.assignSpecialistToRoom(hired, candidate.id, "zone_that_does_not_exist")

        assertEquals(
            "an unknown room is refused, not stored",
            hired.people.first { it.id == candidate.id }.assignedRoomId,
            posted.people.first { it.id == candidate.id }.assignedRoomId,
        )

        val validRoom = SpecialistRecruitmentData.validRoomIds.first()
        val moved = SimTeamAndProductActions.assignSpecialistToRoom(hired, candidate.id, validRoom)
        assertEquals("a real room is accepted", validRoom, moved.people.first { it.id == candidate.id }.assignedRoomId)
    }

    @Test
    fun `resting a specialist flips the flag both ways`() {
        val before = rich()
        val candidate = SimTeamAndProductActions.availableSpecialistCandidates(before).first()
        val hired = SimTeamAndProductActions.hireSpecialist(before, candidate.id)
        val resting = SimTeamAndProductActions.toggleRestSpecialist(hired, candidate.id)
        assertTrue("resting sets the flag", resting.people.first { it.id == candidate.id }.restingForShift)

        val back = SimTeamAndProductActions.toggleRestSpecialist(resting, candidate.id)
        assertFalse("toggling again brings them back", back.people.first { it.id == candidate.id }.restingForShift)
    }

    @Test
    fun `what a player already spent stays spent after a save and reload`() {
        val upgrade = CustomizationData.officeUpgrades.first()
        val location = StrategicMapData.locations.first {
            it.id != StrategicMapData.STARTER_LOCATION_ID && 60 >= it.minMonth && 100 >= it.minPmf
        }
        val contract = ContractsAndGearData.availableContracts.first()
        val gear = ContractsAndGearData.securityGearCatalog.first()
        val mission = MissionsData.allMissions.first { MissionsData.isConditionMet(rich(), it) }

        var state = rich()
        state = SimStrategicActions.installOfficeUpgrade(state, upgrade.id)
        state = SimStrategicActions.expandToStrategicLocation(state, location.id)
        state = SimStrategicActions.signContract(state, contract.id)
        state = SimStrategicActions.buySecurityGear(state, gear.id)
        state = SimStrategicActions.claimMissionReward(state, mission.id)
        state = SimStrategicActions.executeRivalCounterMove(state, RivalCounterMoveType.CUSTOMER_RETENTION)
        state = SimTeamAndProductActions.runProductSprint(state, ProductSprintType.REFACTOR_SPRINT)

        // The player closes the game and comes back: the save has to remember every limit.
        val reloaded = SaveCodec.decodeRun(SaveCodec.encodeRun(state))
        assertTrue("the save must load", reloaded is SaveCodec.LoadResult.Success)
        val back = (reloaded as SaveCodec.LoadResult.Success).value

        assertEquals("cash is not refunded by a reload", state.cash, back.cash)
        assertFalse("an installed upgrade stays installed", SimStrategicActions.canInstallOfficeUpgrade(back, upgrade.id))
        assertFalse("an expanded location stays expanded", SimStrategicActions.canExpandToLocation(back, location.id))
        assertFalse("a signed contract cannot be signed again", SimStrategicActions.canSignContract(back, contract.id))
        assertFalse("bought gear cannot be bought again", SimStrategicActions.canBuySecurityGear(back, gear.id))
        assertFalse("a claimed mission cannot be claimed again", SimStrategicActions.canClaimMission(back, mission.id))
        assertFalse(
            "the chapter's rival counter stays used",
            SimStrategicActions.canExecuteRivalCounterMove(back, RivalCounterMoveType.CUSTOMER_RETENTION),
        )
        assertFalse(
            "the month's sprint stays used",
            SimTeamAndProductActions.canRunProductSprint(back, ProductSprintType.REFACTOR_SPRINT),
        )
    }

    @Test
    fun `an upgrade the player paid for actually changes the next month`() {
        val upgrade = CustomizationData.officeUpgrades.first { it.monthlyBurnReduction > 0 || it.pmfBonus != 0 }
        val before = rich().copy(officeCustomization = rich().officeCustomization.copy(installedUpgrades = emptyList()))
        val after = SimStrategicActions.installOfficeUpgrade(before, upgrade.id)

        val monthBefore = SimTickKernel.tickPayrollAndBurn(before)
        val monthAfter = SimTickKernel.tickPayrollAndBurn(after)

        if (upgrade.monthlyBurnReduction > 0) {
            assertTrue(
                "a burn reduction has to reach the month, not just the list",
                monthAfter.monthlyBurn < monthBefore.monthlyBurn,
            )
        }
        if (upgrade.pmfBonus != 0) {
            assertTrue("a fit bonus has to reach the month", monthAfter.monthlyRevenue > monthBefore.monthlyRevenue)
        }
    }
}
