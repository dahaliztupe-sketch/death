package com.deathvalleyos.game

import com.deathvalleyos.game.sim.DeviceFactory
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.FakeShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeShellTest {

    @Test
    fun `read-only commands produce single line output without mutating device`() {
        val device = DeviceFactory.starterFor(DeviceKind.IDENTITY_NODE, "AUTH-01")
        listOf("help", "users", "groups", "whoami", "services", "queue", "mailboxes", "shares").forEach { cmd ->
            val res = FakeShell.execute(device, cmd)
            assertEquals("Read-only command $cmd mutated state", device, res.state)
            assertTrue("Empty output for $cmd", res.outputLine.isNotBlank())
            assertFalse("Multi-line output for $cmd", res.outputLine.contains('\n'))
        }
    }

    @Test
    fun `user account commands mutate targeted user purely`() {
        val start = DeviceFactory.starterFor(DeviceKind.WORKSTATION, "DESK-04")

        val enabled = FakeShell.execute(start, "enable rami")
        assertTrue(enabled.state.users.first { it.username == "rami" }.enabled)

        val disabled = FakeShell.execute(enabled.state, "disable rami")
        assertFalse(disabled.state.users.first { it.username == "rami" }.enabled)

        val unlocked = FakeShell.execute(disabled.state, "unlock mona")
        assertFalse(unlocked.state.users.first { it.username == "mona" }.locked)

        val reset = FakeShell.execute(unlocked.state, "reset mona")
        assertEquals(1, reset.state.users.first { it.username == "mona" }.passwordResetCount)

        val added = FakeShell.execute(reset.state, "add rami support")
        assertTrue("support" in added.state.users.first { it.username == "rami" }.groups)

        val removed = FakeShell.execute(added.state, "remove rami interns")
        assertFalse("interns" in removed.state.users.first { it.username == "rami" }.groups)
    }

    @Test
    fun `service print mail share and clear commands mutate expected fields`() {
        val printer = DeviceFactory.starterFor(DeviceKind.PRINTER, "PRINT-01")
        val startedSvc = FakeShell.execute(printer, "start spooler")
        assertTrue(startedSvc.state.services["spooler"] == true)

        val stoppedSvc = FakeShell.execute(startedSvc.state, "stop snmp_legacy")
        assertTrue(stoppedSvc.state.services["snmp_legacy"] == false)

        val clearedJob = FakeShell.execute(stoppedSvc.state, "clear job_201")
        assertFalse("job_201" in clearedJob.state.printJobs)
        assertTrue("job_201" in clearedJob.state.clearedPrintJobs)

        val withHistory = clearedJob.state.copy(consoleHistory = listOf("> help", "commands: ..."))
        val clearedConsole = FakeShell.execute(withHistory, "clear")
        assertTrue(clearedConsole.state.consoleHistory.isEmpty())

        val mail = DeviceFactory.starterFor(DeviceKind.MAIL_SERVER, "MAIL-02")
        val fwdOn = FakeShell.execute(mail, "forward nada on")
        assertTrue(fwdOn.state.users.first { it.username == "nada" }.mailboxForwardOn)
        val fwdOff = FakeShell.execute(fwdOn.state, "forward zayd off")
        assertFalse(fwdOff.state.users.first { it.username == "zayd" }.mailboxForwardOn)

        val files = DeviceFactory.starterFor(DeviceKind.FILE_SERVER, "FILE-03")
        val granted = FakeShell.execute(files, "grant team_shared kareem write")
        assertTrue(
            granted.state.shares.any {
                it.shareName == "team_shared" && it.username == "kareem" && it.level == "write"
            },
        )
    }

    @Test
    fun `unknown or invalid commands return unknown command without mutating state`() {
        val device = DeviceFactory.starterFor(DeviceKind.FILE_SERVER, "FILE-03")
        listOf(
            "",
            "rm -rf /",
            "ssh root@10.0.0.1",
            "enable unknown_user",
            "start missing_service",
            "clear missing_job",
            "grant missing_share kareem read",
            "grant team_shared unknown_user read",
            "forward nada invalid_toggle",
        ).forEach { bad ->
            val res = FakeShell.execute(device, bad)
            assertEquals("unknown command", res.outputLine)
            assertEquals("State mutated on invalid command: $bad", device, res.state)
        }
    }
}
