package com.deathvalleyos.game

import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `restore <host>` on a hostname that is not one of the HQ nodes used to fall through to the local
 * restore, so a typo printed "restored upstream services on <typo>" and reported success while the
 * node the player meant was untouched. The terminal must say the host is unknown instead.
 */
class RestoreUnknownHostTest {

    @Test
    fun `restore on an unknown host reports the host instead of a false success`() {
        val base = SimEngine.createNewRun("RESTORE-GHOST")
        val ticket = base.activeShift!!.queueTicketIds
            .mapNotNull { TicketData.findById(it) }
            .first()
        val opened = SimEngine.openTicket(base, ticket.id)
        val deviceBefore = opened.activeShift!!.activeDevice!!

        val after = SimEngine.executeConsoleCommand(opened, "restore GHOST-01")
        val output = after.activeShift!!.currentInspectedDevice()!!.consoleHistory.last()

        assertTrue("Expected the terminal to name the unknown host, got: $output", output.contains("unknown host"))
        assertFalse("Must not claim a restore happened, got: $output", output.contains("restored"))
        assertEquals(
            "State must not change for a host that does not exist",
            deviceBefore.services,
            after.activeShift!!.activeDevice!!.services,
        )
    }

    @Test
    fun `restore on a real node still restores it`() {
        val base = SimEngine.createNewRun("RESTORE-REAL")
        val ticket = base.activeShift!!.queueTicketIds
            .mapNotNull { TicketData.findById(it) }
            .first { !it.isUnsafeRequest }
        val opened = SimEngine.openTicket(base, ticket.id)
        val upstream = opened.activeShift!!.cascadingRootHostname.ifBlank { "AUTH-01" }

        val after = SimEngine.executeConsoleCommand(opened, "restore $upstream")
        val output = after.activeShift!!.currentInspectedDevice()!!.consoleHistory.last()
        val node = after.activeShift!!.hqNodes[upstream] ?: after.activeShift!!.activeDevice!!

        assertTrue("Expected a restore confirmation, got: $output", output.contains("restored"))
        assertTrue("dir_sync must be up after restore", node.services["dir_sync"] == true || "dir_sync" !in node.services)
    }
}
