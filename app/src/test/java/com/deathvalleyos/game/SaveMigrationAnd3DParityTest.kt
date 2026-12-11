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
import com.deathvalleyos.game.state.GameStorageManager
import com.deathvalleyos.game.state.SaveCodec
import com.deathvalleyos.game.state.SettingsState
import com.deathvalleyos.game.ui.theme.CharcoalPalette
import com.deathvalleyos.game.ui.theme.DaylightPalette
import com.deathvalleyos.game.ui.theme.ThemeMode
import com.deathvalleyos.game.ui.theme.contrastRatio
import com.deathvalleyos.game.world.World3DSceneLayout
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveMigrationAnd3DParityTest {

    @Test
    fun `saveCodec flags v1, v2, and v3 runs as LegacyMigrated and round-trips schemaVersion 4`() {
        val current = SimEngine.createNewRun("SCHEMA-CUR")
        val currentJson = SaveCodec.encodeRun(current)
        val decodedCurrent = SaveCodec.decodeRun(currentJson)
        assertTrue(decodedCurrent is SaveCodec.LoadResult.Success)
        assertEquals(
            BalanceConfig.SCHEMA_VERSION,
            (decodedCurrent as SaveCodec.LoadResult.Success).value.schemaVersion,
        )

        listOf(1, 2, 3).forEach { oldVersion ->
            val oldJson = currentJson.replace(
                "\"schemaVersion\":${BalanceConfig.SCHEMA_VERSION}",
                "\"schemaVersion\":$oldVersion",
            )
            val result = SaveCodec.decodeRun(oldJson)
            assertTrue("Expected LegacyMigrated for v$oldVersion, got $result", result is SaveCodec.LoadResult.LegacyMigrated)
            val migrated = result as SaveCodec.LoadResult.LegacyMigrated
            assertEquals(oldVersion, migrated.fromSchemaVersion)
            assertTrue(migrated.noticeAr.isNotBlank())
        }
    }

    @Test
    fun `world3DSceneLayout reflects office themes, chapter lighting, founder customization, and all 7 upgrades`() {
        val allUpgrades = CustomizationData.officeUpgrades.map { it.id }
        val baseRun = SimEngine.createNewRun("3D-PARITY").copy(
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
        val scene = World3DSceneLayout.buildScene(baseRun.toWorldViewState(), dark = false)
        val tags = scene.prisms.map { it.tag }.toSet()
        allUpgrades.forEach { upgradeId ->
            assertTrue("Missing 3D prism for $upgradeId", upgradeId in tags)
        }
        assertTrue("founder_aura" in tags)
        assertTrue("decor_inlay" in tags)

        val defaultScene = World3DSceneLayout.buildScene(SimEngine.createNewRun("3D-DEF").toWorldViewState(), dark = false)
        assertFalse(scene.lightTintRgb.contentEquals(defaultScene.lightTintRgb))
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
