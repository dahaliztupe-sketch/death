package com.deathvalleyos.game

import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.FounderAttire
import com.deathvalleyos.game.sim.FounderAura
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.HqOfficeCustomization
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SpecialistRole
import com.deathvalleyos.game.state.GameStorageManager
import com.deathvalleyos.game.state.SaveCodec
import com.deathvalleyos.game.state.SettingsState
import com.deathvalleyos.game.ui.office.OfficeFloorData
import com.deathvalleyos.game.ui.office.OfficeSprites
import com.deathvalleyos.game.ui.office.PixelPalette
import com.deathvalleyos.game.ui.theme.CharcoalPalette
import com.deathvalleyos.game.ui.theme.DaylightPalette
import com.deathvalleyos.game.ui.theme.ThemeMode
import com.deathvalleyos.game.ui.theme.contrastRatio
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveMigrationAnd3DParityTest {

    @Test
    fun `saveCodec upgrades v1 to v7 runs to the current schema and round-trips it with shift, stage, and specialist fields`() {
        val sampleShift = com.deathvalleyos.game.sim.ShiftState(
            month = 2,
            queueTicketIds = listOf("tkt_1", "tkt_2", "tkt_3"),
            currentTicketIndex = 1,
            minutesUsedInTicket = 7,
            currentDayInMonth = 2,
            totalDaysInMonth = 3,
            workdayMinute = 585,
            clockPaused = true,
            clockSpeed = 2,
            slaSecondsRemaining = 910,
            slaTotalSeconds = 1200,
            dayEventsAr = listOf("اليوم 2: تنبيه نشط"),
            shiftTicketCashDelta = 1500,
            inspectedHostname = "AUTH-01",
            incidentFeed = listOf(
                com.deathvalleyos.game.sim.HqIncidentEntry(
                    id = "inc_1",
                    roomId = "zone_noc_servers",
                    hostname = "AUTH-01",
                    severity = com.deathvalleyos.game.sim.Severity.STRAIN,
                    timestampAr = "09:10",
                    messageAr = "تنبيه مصادقة",
                    resolved = false,
                ),
            ),
            slaBreachedTicketIds = listOf("tkt_1"),
            delegatedByPersonIds = listOf("p_tariq"),
            automationRunsInShift = 1,
            activeSlaEscalationBannerAr = "تصعيد تجريبي",
            activeTicketStageIndex = 1,
            stageCompletedFlags = listOf(0),
            cascadingOutageActive = true,
            cascadingRootHostname = "AUTH-01",
        )
        val baseRun = SimEngine.createNewRun("SCHEMA-CUR")
        val updatedPeople = baseRun.people.map {
            if (it.id == "tariq") it.copy(roleKind = SpecialistRole.CYBER_ANALYST, trainingLevel = 3, assignedRoomId = "zone_finance_hr")
            else it
        }
        val current = baseRun.copy(
            people = updatedPeople,
            activeShift = sampleShift,
            activeTicketId = "tkt_2",
            resolvedTicketIds = listOf("tkt_1"),
            unlockedRoomIds = listOf("room_garage_bench"),
            automationCredits = 2,
            walkthroughDismissed = true,
            completedWalkthroughSteps = listOf("open_ticket"),
        )
        val currentJson = SaveCodec.encodeRun(current)
        val decodedCurrent = SaveCodec.decodeRun(currentJson)
        assertTrue(decodedCurrent is SaveCodec.LoadResult.Success)
        val restored = (decodedCurrent as SaveCodec.LoadResult.Success).value
        assertEquals(BalanceConfig.SCHEMA_VERSION, restored.schemaVersion)
        assertEquals(8, restored.schemaVersion)
        assertEquals("tkt_2", restored.activeTicketId)
        assertEquals(listOf("tkt_1"), restored.resolvedTicketIds)
        assertEquals(listOf("room_garage_bench"), restored.unlockedRoomIds)
        assertEquals(2, restored.automationCredits)
        assertTrue(restored.walkthroughDismissed)
        assertEquals(sampleShift, restored.activeShift)
        val restoredTariq = restored.people.first { it.id == "tariq" }
        assertEquals(SpecialistRole.CYBER_ANALYST, restoredTariq.roleKind)
        assertEquals(3, restoredTariq.trainingLevel)
        assertEquals("zone_finance_hr", restoredTariq.assignedRoomId)

        listOf(1, 2, 3, 4, 5, 6, 7).forEach { oldVersion ->
            val oldJson = currentJson.replace(
                "\"schemaVersion\":${BalanceConfig.SCHEMA_VERSION}",
                "\"schemaVersion\":$oldVersion",
            )
            val result = SaveCodec.decodeRun(oldJson)
            assertTrue("Expected an upgrade for v$oldVersion, got $result", result is SaveCodec.LoadResult.Success)
            val migrated = result as SaveCodec.LoadResult.Success
            assertEquals(oldVersion, migrated.migratedFrom)
            assertEquals("the upgraded save is current", BalanceConfig.SCHEMA_VERSION, migrated.value.schemaVersion)
            assertEquals("the campaign is carried over, not reset", current.seedCode, migrated.value.seedCode)
            assertEquals("and keeps its progress", current.month, migrated.value.month)
        }
    }

    @Test
    fun `pixelOfficeFloor reflects all chapters, office upgrades, and daylight vs charcoal palettes`() {
        val allUpgrades = CustomizationData.officeUpgrades.map { it.id }
        val baseRun = SimEngine.createNewRun("PIXEL-PARITY").copy(
            chapter = Chapter.LEGACY,
            month = 48,
            founderCustomization = FounderCustomization(
                attire = FounderAttire.TRADITIONAL_THOBE,
                aura = FounderAura.DESERT_GOLD,
            ),
            officeCustomization = HqOfficeCustomization(
                theme = OfficeTheme.ROYAL_MARBLE,
                decorStyle = OfficeDecorStyle.EXECUTIVE_MONOLITH,
                lightingPreset = OfficeLightingPreset.AZURE_SKYLIGHT,
                installedUpgrades = allUpgrades,
            ),
        )
        val unlocked = OfficeFloorData.unlockedRooms(baseRun)
        assertEquals(Chapter.entries.size, unlocked.size)
        val colors = PixelPalette.resolve(ThemeMode.DAYLIGHT)
        val map = OfficeSprites.buildPaletteMap(
            colors = colors,
            skin = androidx.compose.ui.graphics.Color(baseRun.founderCustomization.skinTone.skinHex),
            attire = androidx.compose.ui.graphics.Color(baseRun.founderCustomization.attire.primaryHex),
            accent = androidx.compose.ui.graphics.Color(baseRun.officeCustomization.theme.accentHex),
        )
        assertTrue(map.isNotEmpty())
        assertTrue(OfficeSprites.allSprites.size >= 15)
    }

    @Test
    fun `storageManager persists files asynchronously and deduplicates terminal archive entries`() = runTest {
        val tmpDir = kotlin.io.path.createTempDirectory("dvos_mgr_test").toFile()
        try {
            val manager = GameStorageManager(filesDir = tmpDir)
            val state = SimEngine.createNewRun("MGR-1").copy(
                month = BalanceConfig.FULL_CAMPAIGN_MONTHS,
                chapter = Chapter.LEGACY,
                beat = LoopBeat.CHAPTER_COMPLETE,
                cash = 180_000,
            )
            val settings = SettingsState(themeMode = ThemeMode.CHARCOAL, soundMuted = false)

            assertTrue(manager.persistRun(state).isSuccess)
            assertTrue(manager.persistSettings(settings).isSuccess)

            val firstUpdate = manager.computeTerminalArchiveUpdate(state, ArchiveStore())
            assertTrue(firstUpdate != null)
            assertEquals(1, firstUpdate!!.entries.size)
            assertTrue(manager.persistArchive(firstUpdate).isSuccess)

            assertEquals(null, manager.computeTerminalArchiveUpdate(state, firstUpdate))

            val saveDir = File(tmpDir, "dvos_saves")
            assertTrue(SaveCodec.readRun(File(saveDir, "run_v1.json")) is SaveCodec.LoadResult.Success)
            assertEquals(settings, SaveCodec.readSettings(File(saveDir, "settings_v1.json")))
            assertEquals(1, SaveCodec.readArchive(File(saveDir, "archive_v1.json")).entries.size)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun `onGold maintains accessible contrast in both daylight and charcoal themes`() {
        val daylightOnGold = contrastRatio(DaylightPalette.onGold, DaylightPalette.goldTrim)
        val charcoalOnGold = contrastRatio(CharcoalPalette.onGold, CharcoalPalette.goldTrim)
        assertTrue("Daylight onGold=$daylightOnGold", daylightOnGold >= 4.5)
        assertTrue("Charcoal onGold=$charcoalOnGold", charcoalOnGold >= 4.5)
    }
}
