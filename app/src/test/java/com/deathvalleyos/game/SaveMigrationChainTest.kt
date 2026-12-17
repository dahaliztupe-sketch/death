package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.SimShiftKernel
import com.deathvalleyos.game.sim.SimTickKernel
import com.deathvalleyos.game.state.SaveCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A campaign is hours of a player's time, so an older save is upgraded rather than thrown away.
 * Each fixture is a real save document from one older schema; the test proves it comes back as a
 * current campaign that is still the same campaign, and that it keeps playing afterwards.
 */
class SaveMigrationChainTest {

    private fun fixture(version: Int): String =
        javaClass.classLoader!!.getResource("saves/v$version.json")!!.readText(Charsets.UTF_8)

    private fun migrated(version: Int): com.deathvalleyos.game.sim.RunState {
        val result = SaveCodec.decodeRun(fixture(version))
        assertTrue("v$version must upgrade, not be refused: $result", result is SaveCodec.LoadResult.Success)
        return (result as SaveCodec.LoadResult.Success).value
    }

    @Test
    fun `every older schema upgrades to the current one and keeps the campaign`() {
        (1..7).forEach { version ->
            val result = SaveCodec.decodeRun(fixture(version))
            assertTrue("v$version must upgrade, not be refused: $result", result is SaveCodec.LoadResult.Success)
            val success = result as SaveCodec.LoadResult.Success

            assertEquals("the player is told which schema their save came from", version, success.migratedFrom)
            val state = success.value
            assertEquals(BalanceConfig.SCHEMA_VERSION, state.schemaVersion)
            assertEquals("FIXTURE-V$version", state.seedCode)
            assertEquals("the campaign stays on the month it was saved in", version + 3, state.month)
            assertEquals("and keeps its money", 100_000 + version, state.cash)
            assertEquals("and its market position", 30, state.productMarketFit)
        }
    }

    @Test
    fun `an upgraded campaign keeps playing`() {
        (1..7).forEach { version ->
            val state = migrated(version)

            val snapshot = runCatching { SimTickKernel.tickSnapshot(state) }
            assertTrue("v$version: the month tick must run after an upgrade: ${snapshot.exceptionOrNull()}", snapshot.isSuccess)

            val opened = runCatching { SimShiftKernel.openTicket(state) }
            assertTrue("v$version: the shift must open after an upgrade: ${opened.exceptionOrNull()}", opened.isSuccess)
        }
    }

    @Test
    fun `a save from before the shift existed is not left staring at a shift screen`() {
        val state = migrated(5)
        assertNull("there is no shift to resume", state.activeShift)
        assertEquals(
            "a shift-only screen with no shift behind it is not a place to resume",
            LoopBeat.TICKET_QUEUE,
            state.beat,
        )
    }

    @Test
    fun `a save from before the stage walkthrough keeps its ticket and drops the half-finished stages`() {
        val state = migrated(7)
        val shift = state.activeShift

        assertTrue("the shift survives the upgrade", shift != null)
        assertEquals("the queued ticket survives", "tkt_fixture_1", shift?.activeTicketIdOrQueueFirst())
        assertEquals("the stage walk starts over rather than resuming a stage the build no longer has", 0, shift?.activeTicketStageIndex)
        assertTrue("no stage is marked done", shift?.stageCompletedFlags?.isEmpty() ?: false)
        assertEquals(
            "the active ticket id still points at the shift's own ticket",
            shift?.activeTicket?.id,
            state.activeTicketId,
        )
    }

    @Test
    fun `an upgraded save is written back as a current save and reloads cleanly`() {
        (1..7).forEach { version ->
            val upgraded = migrated(version)
            val written = SaveCodec.encodeRun(upgraded)
            val reloaded = SaveCodec.decodeRun(written)

            assertTrue("v$version: the upgraded save must reload: $reloaded", reloaded is SaveCodec.LoadResult.Success)
            val success = reloaded as SaveCodec.LoadResult.Success
            assertNull("a reloaded current save is not a migration again", success.migratedFrom)
            assertEquals("nothing drifts on the way back in", upgraded, success.value)
        }
    }

    @Test
    fun `a save from a newer build is still refused`() {
        val newer = fixture(7).replace("\"schemaVersion\": 7", "\"schemaVersion\": ${BalanceConfig.SCHEMA_VERSION + 1}")
        assertTrue(SaveCodec.decodeRun(newer) is SaveCodec.LoadResult.Corrupt)
    }

    @Test
    fun `a version below the migratable floor is refused instead of half-upgraded`() {
        val ancient = fixture(1).replace("\"schemaVersion\": 1", "\"schemaVersion\": 0")
        assertTrue(
            "an un-upgradable save must be refused, not guessed at",
            SaveCodec.decodeRun(ancient) is SaveCodec.LoadResult.LegacyMigrated,
        )
    }

    private fun com.deathvalleyos.game.sim.ShiftState.activeTicketIdOrQueueFirst(): String? =
        activeTicket?.id ?: queueTicketIds.firstOrNull()

    @Test
    fun `the chain never skips or repeats a version`() {
        val oldest = migrated(1).copy(schemaVersion = com.deathvalleyos.game.state.SaveMigrations.MIN_MIGRATABLE_VERSION)
        var current = oldest
        while (current.schemaVersion < BalanceConfig.SCHEMA_VERSION) {
            val before = current.schemaVersion
            current = com.deathvalleyos.game.state.SaveMigrations.stepOnce(current)
            assertEquals("a step must move exactly one version forward", before + 1, current.schemaVersion)
        }
        assertEquals("the walk lands exactly on the current schema", BalanceConfig.SCHEMA_VERSION, current.schemaVersion)
    }

    @Test
    fun `an upgraded campaign survives a full month with its money and its people intact`() {
        (1..7).forEach { version ->
            val state = migrated(version)
            val burned = SimTickKernel.tickPayrollAndBurn(state)
            val ticked = SimTickKernel.tickSnapshot(burned)

            assertEquals(
                "v$version: cash moves by revenue minus burn, nothing else",
                state.cash + burned.monthlyRevenue - burned.monthlyBurn,
                burned.cash,
            )
            assertTrue(
                "v$version: runway stays on its scale, was ${ticked.runwayMonths()}",
                ticked.runwayMonths() in 0..99,
            )
            assertEquals(
                "v$version: headcount counts only people still at the company",
                ticked.people.count { it.isEmployee && !it.memory.leftCompany },
                ticked.activeEmployees().size,
            )
            val staffIds = ticked.people.map { it.id }.toSet()
            val delegated = ticked.activeShift?.delegatedByPersonIds.orEmpty()
            assertTrue(
                "v$version: nobody is delegated to a person who is not in the save: ${delegated - staffIds}",
                staffIds.containsAll(delegated),
            )
        }
    }

    @Test
    fun `a fixture exists for every schema version this build can still upgrade`() {
        (com.deathvalleyos.game.state.SaveMigrations.MIN_MIGRATABLE_VERSION until BalanceConfig.SCHEMA_VERSION).forEach { version ->
            val resource = javaClass.classLoader!!.getResource("saves/v$version.json")
            assertTrue(
                "schema v$version has no fixture; freeze a real snapshot of it before bumping the schema",
                resource != null,
            )
        }
    }
}
