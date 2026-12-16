package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SimShiftKernel
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The save file is the one place a bug is unrecoverable: a player who loses a campaign does not
 * come back. The existing migration test covers the happy round trip and the old-schema notice.
 * These cases cover the file that is not happy: too new, empty, garbage, missing a field, written
 * twice, and read back.
 */
class SaveCodecIntegrityCoverageTest {

    private fun sampleJson(): String = SaveCodec.encodeRun(SimEngine.createNewRun(seedCode = "SAVE-1"))

    private fun tempDir(): File = File.createTempFile("dvos-save", "").let { file ->
        file.delete()
        file.mkdirs()
        file
    }

    @Test
    fun `a save written by a newer build is refused instead of half-read`() {
        val futureVersion = BalanceConfig.SCHEMA_VERSION + 1
        val futureJson = sampleJson().replace(
            "\"schemaVersion\":${BalanceConfig.SCHEMA_VERSION}",
            "\"schemaVersion\":$futureVersion",
        )
        val result = SaveCodec.decodeRun(futureJson)

        assertTrue("a newer save must not be treated as current", result is SaveCodec.LoadResult.Corrupt)
        val corrupt = result as SaveCodec.LoadResult.Corrupt
        assertTrue(
            "the player is told the save is from a newer build, not that it is broken: ${corrupt.reasonAr}",
            corrupt.reasonAr.contains("أحدث"),
        )
    }

    @Test
    fun `an empty or broken file is corrupt and never throws`() {
        assertTrue(SaveCodec.decodeRun("") is SaveCodec.LoadResult.Corrupt)
        assertTrue(SaveCodec.decodeRun("   ") is SaveCodec.LoadResult.Corrupt)
        assertTrue(SaveCodec.decodeRun("{ this is not json") is SaveCodec.LoadResult.Corrupt)
        assertTrue(SaveCodec.decodeRun("[]") is SaveCodec.LoadResult.Corrupt)
    }

    @Test
    fun `a missing file reads as missing rather than corrupt`() {
        val dir = tempDir()
        val absent = File(dir, "slot_1.json")
        assertTrue(SaveCodec.readRun(absent) is SaveCodec.LoadResult.Missing)
        assertFalse("reading must not create the file", absent.exists())
    }

    @Test
    fun `a garbage file on disk reads as corrupt`() {
        val dir = tempDir()
        val broken = File(dir, "slot_1.json")
        broken.writeText("not a save at all", Charsets.UTF_8)
        assertTrue(SaveCodec.readRun(broken) is SaveCodec.LoadResult.Corrupt)
    }

    @Test
    fun `a save missing a field falls back to the field's default`() {
        val json = sampleJson()
        assertTrue("the fixture must actually contain the field", json.contains("\"automationCredits\""))
        val trimmed = json.replace(Regex("\"automationCredits\":\\d+,?"), "")

        val result = SaveCodec.decodeRun(trimmed)
        assertTrue("a field added in a later build must not kill an older save: $result", result is SaveCodec.LoadResult.Success)
        val restored = (result as SaveCodec.LoadResult.Success).value
        assertEquals("the missing field comes back as its default", 0, restored.automationCredits)
        assertEquals("the rest of the campaign survives", "SAVE-1", restored.seedCode)
    }

    @Test
    fun `encoding a save twice produces the same bytes`() {
        val first = sampleJson()
        val decoded = SaveCodec.decodeRun(first)
        assertTrue(decoded is SaveCodec.LoadResult.Success)
        val reencoded = SaveCodec.encodeRun((decoded as SaveCodec.LoadResult.Success).value)

        assertEquals("a save must not drift every time it is loaded and stored", first, reencoded)
    }

    @Test
    fun `an atomic write leaves a readable save and no temp file behind`() {
        val dir = tempDir()
        val target = File(dir, "slot_1.json")
        val state = SimEngine.createNewRun(seedCode = "SAVE-2")

        val written = SaveCodec.writeRunAtomic(target, state)
        assertTrue("the write reports success", written.isSuccess)

        val read = SaveCodec.readRun(target)
        assertTrue(read is SaveCodec.LoadResult.Success)
        assertEquals(state.seedCode, (read as SaveCodec.LoadResult.Success).value.seedCode)

        val leftovers = dir.listFiles().orEmpty().filter { it.name.endsWith(".tmp") }
        assertTrue("a temp file left behind is a corrupted save waiting to happen: ${leftovers.map { it.name }}", leftovers.isEmpty())
    }

    @Test
    fun `a first save into a folder that does not exist yet still lands`() {
        val root = tempDir()
        val nested = File(File(root, "dvos_saves"), "slot_1.json")
        val state = SimEngine.createNewRun(seedCode = "SAVE-3")

        assertTrue("first launch has no save folder, and that is not an error", SaveCodec.writeRunAtomic(nested, state).isSuccess)
        val read = SaveCodec.readRun(nested)
        assertTrue(read is SaveCodec.LoadResult.Success)
        assertEquals("SAVE-3", (read as SaveCodec.LoadResult.Success).value.seedCode)
    }

    @Test
    fun `a save whose ticket no longer exists does not crash the resume path`() {
        // Content updates rename and delete tickets. The JSON stays valid and the schema matches, so
        // the decoder has nothing to complain about; the question is whether resuming blows up.
        val json = sampleJson()
            .replace(Regex("\"activeTicketId\":\"[^\"]*\""), "\"activeTicketId\":\"tkt_that_was_removed\"")
            .replace(Regex("\"queueTicketIds\":\\[[^\\]]*\\]"), "\"queueTicketIds\":[\"tkt_that_was_removed\"]")

        val decoded = SaveCodec.decodeRun(json)
        assertTrue("the decoder cannot see this class of problem: $decoded", decoded is SaveCodec.LoadResult.Success)
        val stale = (decoded as SaveCodec.LoadResult.Success).value

        val resumed = runCatching { SimShiftKernel.openTicket(stale) }
        assertTrue("resuming a campaign with a missing ticket must not throw: ${resumed.exceptionOrNull()}", resumed.isSuccess)
    }
}
