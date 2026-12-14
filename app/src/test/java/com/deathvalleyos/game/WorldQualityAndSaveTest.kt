package com.deathvalleyos.game

import com.deathvalleyos.game.sim.EconomicShocksData
import com.deathvalleyos.game.sim.FounderAccessory
import com.deathvalleyos.game.sim.FounderAttire
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.FounderTrait
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.ShiftPolicyBot
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.state.GameAudioAndHaptics
import com.deathvalleyos.game.state.SaveCodec
import com.deathvalleyos.game.state.SettingsState
import com.deathvalleyos.game.ui.office.OfficeFloorData
import com.deathvalleyos.game.ui.office.OfficeSprites
import com.deathvalleyos.game.ui.office.PixelPalette
import com.deathvalleyos.game.ui.theme.CharcoalPalette
import com.deathvalleyos.game.ui.theme.DaylightPalette
import com.deathvalleyos.game.ui.theme.ThemeMode
import com.deathvalleyos.game.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldQualityAndSaveTest {

    // --- Pixel Office Sprites & Floor Layout Tests ---

    @Test
    fun `officeSprites have uniform 12x16 pixel grids across all 11 frames`() {
        assertTrue(OfficeSprites.allSprites.size >= 11)
        OfficeSprites.allSprites.forEach { (key, grid) ->
            assertEquals("Height mismatch for sprite $key", OfficeSprites.SPRITE_HEIGHT, grid.size)
            grid.forEachIndexed { rowIdx, row ->
                assertEquals("Width mismatch for $key row $rowIdx", OfficeSprites.SPRITE_WIDTH, row.length)
            }
        }
    }

    @Test
    fun `pixelPalette provides distinct daylight office and charcoal server-room colors`() {
        val day = PixelPalette.resolve(ThemeMode.DAYLIGHT)
        val night = PixelPalette.resolve(ThemeMode.CHARCOAL)
        assertTrue(day.wallMid != night.wallMid)
        assertTrue(day.floorA != night.floorA)
        assertTrue(day.windowSky != night.windowSky)
    }

    @Test
    fun `officeFloorData unlocks chapter rooms progressively across all 4 chapters`() {
        val garage = SimEngine.createNewRun("ROOM-CH1")
        assertEquals(1, OfficeFloorData.unlockedRooms(garage).size)
        val valley = garage.copy(chapter = com.deathvalleyos.game.sim.Chapter.VALLEY, unlockedRoomIds = listOf("room_garage_bench", "room_valley_desk"))
        assertEquals(2, OfficeFloorData.unlockedRooms(valley).size)
        val legacy = garage.copy(chapter = com.deathvalleyos.game.sim.Chapter.LEGACY)
        assertEquals(4, OfficeFloorData.unlockedRooms(legacy).size)
    }

    // --- SaveCodec mid-month & corruption tests ---

    @Test
    fun `saveCodec preserves exact mid-month beat, rngState, and character memory`() {
        var state = SimEngine.createNewRun("SAVE-MID")
        state = ShiftPolicyBot.playMonthShift(state, ShiftPolicyBot.TicketPolicy.ALL_PASS)
        state = SimEngine.proceedAfterResult(state)
        assertEquals(LoopBeat.RECEIPT, state.beat)

        val json = SaveCodec.encodeRun(state)
        val decoded = SaveCodec.decodeRun(json)
        assertTrue(decoded is SaveCodec.LoadResult.Success)
        val restored = (decoded as SaveCodec.LoadResult.Success).value
        assertEquals(state.rngState, restored.rngState)
        assertEquals(LoopBeat.RECEIPT, restored.beat)
        assertEquals(state.cash, restored.cash)
        assertEquals(SimEngine.computeStateHash(state), SimEngine.computeStateHash(restored))
    }

    @Test
    fun `saveCodec preserves rival counter flags and founder burnout scars`() {
        var state = SimEngine.createNewRun("SAVE-RIVAL").copy(cash = 60_000)
        state = state.copy(founder = state.founder.copy(burnoutScars = 2))
        state = SimEngine.executeRivalCounterMove(state, RivalCounterMoveType.CUSTOMER_RETENTION)

        val decoded = SaveCodec.decodeRun(SaveCodec.encodeRun(state))
        assertTrue(decoded is SaveCodec.LoadResult.Success)
        val restored = (decoded as SaveCodec.LoadResult.Success).value
        assertTrue(SimEngine.hasUsedRivalCounterInChapter(restored))
        assertEquals(2, restored.founder.burnoutScars)
        assertEquals(state.rivals.first().marketShare, restored.rivals.first().marketShare)
    }

    @Test
    fun `saveCodec preserves expandedLocationIds, metricsHistory, claimedMissionIds, and granular sfx settings`() {
        val ready = SimEngine.createNewRun("MAP-SAVE").copy(month = 6, productMarketFit = 30, techDebt = 14, cash = 80_000)
        val expanded = SimEngine.expandToStrategicLocation(ready, "loc_logistics_corridor")
        val withMission = SimEngine.claimMissionReward(expanded, "mission_m_lean_ops")
        val decoded = SaveCodec.decodeRun(SaveCodec.encodeRun(withMission))
        assertTrue(decoded is SaveCodec.LoadResult.Success)
        val restoredRun = (decoded as SaveCodec.LoadResult.Success).value
        assertEquals(withMission.expandedLocationIds, restoredRun.expandedLocationIds)
        assertEquals(withMission.metricsHistory, restoredRun.metricsHistory)
        assertEquals(withMission.claimedMissionIds, restoredRun.claimedMissionIds)
        assertEquals(StrategicMapData.totalMonthlyRevenueBonus(expanded.expandedLocationIds), 1_100)

        val tmpDir = kotlin.io.path.createTempDirectory("dvos_settings_test").toFile()
        try {
            val file = java.io.File(tmpDir, "settings_v1.json")
            val customSettings = SettingsState(
                soundMuted = false,
                sfxDecisionsEnabled = true,
                sfxEventsEnabled = false,
                sfxNotificationsEnabled = true,
            )
            assertTrue(SaveCodec.writeSettingsAtomic(file, customSettings).isSuccess)
            val loaded = SaveCodec.readSettings(file)
            assertEquals(customSettings, loaded)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun `saveCodec preserves founderCustomization, officeCustomization, activeEconomicShock, and resolvedShockCount`() {
        var state = SimEngine.createNewRun("SAVE-HQ-SHOCK").copy(cash = 70_000)
        state = SimEngine.updateFounderCustomization(
            state,
            FounderCustomization(
                displayNameAr = "مها السالم",
                attire = FounderAttire.TECH_JACKET,
                accessory = FounderAccessory.COMMAND_HEADSET,
                trait = FounderTrait.ARCHITECT,
            ),
        )
        state = SimEngine.selectOfficeTheme(state, OfficeTheme.STEEL_COMMAND)
        state = SimEngine.installOfficeUpgrade(state, "upgrade_ergonomic_desks")
        val shock = EconomicShocksData.allShocks.first()
        state = state.copy(
            beat = LoopBeat.ECONOMIC_SHOCK,
            activeEconomicShock = shock,
            resolvedShockCount = 2,
        )

        val decoded = SaveCodec.decodeRun(SaveCodec.encodeRun(state))
        assertTrue(decoded is SaveCodec.LoadResult.Success)
        val restored = (decoded as SaveCodec.LoadResult.Success).value
        assertEquals("مها السالم", restored.founderCustomization.displayNameAr)
        assertEquals(FounderAttire.TECH_JACKET, restored.founderCustomization.attire)
        assertEquals(FounderAccessory.COMMAND_HEADSET, restored.founderCustomization.accessory)
        assertEquals(FounderTrait.ARCHITECT, restored.founderCustomization.trait)
        assertEquals(OfficeTheme.STEEL_COMMAND, restored.officeCustomization.theme)
        assertEquals(listOf("upgrade_ergonomic_desks"), restored.officeCustomization.installedUpgrades)
        assertEquals(LoopBeat.ECONOMIC_SHOCK, restored.beat)
        assertEquals(shock.id, restored.activeEconomicShock?.id)
        assertEquals(2, restored.resolvedShockCount)
    }

    @Test
    fun `saveCodec preserves investorEquityPercent, quarterlyReports, activeBoardMeeting, and completedBoardQuarters`() {
        val base = SimEngine.createNewRun("SAVE-BOARD").copy(month = 3, cash = 75_000)
        val session = SimEngine.buildBoardMeetingSession(base, 1)
        val atMeeting = base.copy(
            beat = LoopBeat.BOARD_MEETING,
            activeBoardMeeting = session,
            quarterlyReports = listOf(session.report),
        )
        val decodedMeeting = SaveCodec.decodeRun(SaveCodec.encodeRun(atMeeting))
        assertTrue(decodedMeeting is SaveCodec.LoadResult.Success)
        val restoredMeeting = (decodedMeeting as SaveCodec.LoadResult.Success).value
        assertEquals(LoopBeat.BOARD_MEETING, restoredMeeting.beat)
        assertEquals(1, restoredMeeting.activeBoardMeeting?.quarterNumber)
        assertEquals(1, restoredMeeting.quarterlyReports.size)

        val settled = SimEngine.negotiateBoardProposal(atMeeting, NegotiationStance.FAIR_ROUND, 1)
        val decodedSettled = SaveCodec.decodeRun(SaveCodec.encodeRun(settled))
        assertTrue(decodedSettled is SaveCodec.LoadResult.Success)
        val restoredSettled = (decodedSettled as SaveCodec.LoadResult.Success).value
        assertEquals(settled.investorEquityPercent, restoredSettled.investorEquityPercent)
        assertEquals(listOf(1), restoredSettled.completedBoardQuarters)
        assertTrue(restoredSettled.quarterlyReports.first().negotiationCompleted)
    }

    @Test
    fun `saveCodec preserves expanded HQ decor, lighting presets, Hall of Fame archive fields, and decodes legacy JSON`() {
        var state = SimEngine.createNewRun("SAVE-HALL-HQ").copy(cash = 90_000)
        state = SimEngine.selectOfficeTheme(state, OfficeTheme.ROYAL_MARBLE)
        state = SimEngine.selectOfficeDecorStyle(state, OfficeDecorStyle.TECH_MODULAR)
        state = SimEngine.selectOfficeLighting(state, OfficeLightingPreset.AZURE_SKYLIGHT)

        val decoded = SaveCodec.decodeRun(SaveCodec.encodeRun(state))
        assertTrue(decoded is SaveCodec.LoadResult.Success)
        val restored = (decoded as SaveCodec.LoadResult.Success).value
        assertEquals(OfficeTheme.ROYAL_MARBLE, restored.officeCustomization.theme)
        assertEquals(OfficeDecorStyle.TECH_MODULAR, restored.officeCustomization.decorStyle)
        assertEquals(OfficeLightingPreset.AZURE_SKYLIGHT, restored.officeCustomization.lightingPreset)

        val tmpDir = kotlin.io.path.createTempDirectory("dvos_hall_archive_test").toFile()
        try {
            val archiveFile = java.io.File(tmpDir, "archive_v2.json")
            val store = com.deathvalleyos.game.sim.ArchiveStore(
                entries = listOf(
                    com.deathvalleyos.game.sim.ArchiveEntry(
                        id = "HALL1_m60_WIN",
                        seedCode = "HALL1",
                        finalMonth = 60,
                        finalChapter = com.deathvalleyos.game.sim.Chapter.LEGACY,
                        ending = null,
                        wonCampaign = true,
                        finalCash = 190_000,
                        finalPmf = 84,
                        finalFounderStability = 88,
                        summaryAr = "عبور الستين شهراً.",
                        legacyScore = 11_250,
                        founderNameAr = "ليلى السالم",
                        founderTitleAr = "رئيس مجلس الإدارة",
                        medalsEarned = listOf("medal_first_year", "medal_legacy_crown"),
                        expandedLocationsCount = 4,
                        completedMissionsCount = 5,
                        unlockedUpgradesCount = 4,
                    ),
                ),
                unlockedMedals = listOf("medal_first_year", "medal_legacy_crown"),
            )
            assertTrue(SaveCodec.writeArchiveAtomic(archiveFile, store).isSuccess)
            val loaded = SaveCodec.readArchive(archiveFile)
            assertEquals(11_250, loaded.entries.first().legacyScore)
            assertEquals("ليلى السالم", loaded.entries.first().founderNameAr)
            assertTrue("medal_legacy_crown" in loaded.unlockedMedals)

            // Legacy JSON without new optional fields must decode safely with defaults
            val legacyJson = """
                {
                  "entries": [
                    {
                      "id": "OLD_m12_CASH",
                      "seedCode": "OLD",
                      "finalMonth": 12,
                      "finalChapter": "GARAGE",
                      "wonCampaign": false,
                      "finalCash": 0,
                      "finalPmf": 22,
                      "finalFounderStability": 40,
                      "summaryAr": "سجل قديم."
                    }
                  ]
                }
            """.trimIndent()
            archiveFile.writeText(legacyJson)
            val legacyLoaded = SaveCodec.readArchive(archiveFile)
            assertEquals(1, legacyLoaded.entries.size)
            assertEquals(emptyList<String>(), legacyLoaded.unlockedMedals)
            assertTrue(com.deathvalleyos.game.sim.HallOfFameData.resolveArchiveEntryScore(legacyLoaded.entries.first()) >= 50)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun `audio engine synthesizes valid PCM waveforms for every cue and respects category mutes`() {
        // Validate pure synthesis works for all 14 cues without native hardware
        GameAudioAndHaptics.Cue.entries.forEach { cue ->
            val pcm = GameAudioAndHaptics.synthesizeCuePcm(cue)
            assertTrue("Empty PCM for $cue", pcm.isNotEmpty())
            assertTrue("Zero energy PCM for $cue", pcm.any { it.toInt() != 0 })
        }

        val sfxMutedMaster = SettingsState(soundMuted = true)
        val sfxNoEvents = SettingsState(soundMuted = false, sfxEventsEnabled = false)
        val sfxNoDecisions = SettingsState(soundMuted = false, sfxDecisionsEnabled = false)
        val sfxNoNotifications = SettingsState(soundMuted = false, sfxNotificationsEnabled = false)

        assertFalse(GameAudioAndHaptics.isCueAllowed(GameAudioAndHaptics.Cue.DECISION_CALM, sfxMutedMaster))
        assertFalse(GameAudioAndHaptics.isCueAllowed(GameAudioAndHaptics.Cue.EVENT_EXPANSION, sfxNoEvents))
        assertTrue(GameAudioAndHaptics.isCueAllowed(GameAudioAndHaptics.Cue.DECISION_CALM, sfxNoEvents))
        assertFalse(GameAudioAndHaptics.isCueAllowed(GameAudioAndHaptics.Cue.DECISION_CRITICAL, sfxNoDecisions))
        assertFalse(GameAudioAndHaptics.isCueAllowed(GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE, sfxNoNotifications))
    }

    @Test
    fun `saveCodec returns Corrupt safely on malformed json`() {
        val result = SaveCodec.decodeRun("{not_valid_json")
        assertTrue(result is SaveCodec.LoadResult.Corrupt)
    }

    @Test
    fun `saveCodec writes and reads archive entries atomically`() {
        val tmpDir = kotlin.io.path.createTempDirectory("dvos_archive_test").toFile()
        try {
            val archiveFile = java.io.File(tmpDir, "archive_v1.json")
            val store = com.deathvalleyos.game.sim.ArchiveStore(
                entries = listOf(
                    com.deathvalleyos.game.sim.ArchiveEntry(
                        id = "SEED1_m22_CASH",
                        seedCode = "SEED1",
                        finalMonth = 22,
                        finalChapter = com.deathvalleyos.game.sim.Chapter.VALLEY,
                        ending = com.deathvalleyos.game.sim.FailureEnding.CASH_DEPLETION,
                        wonCampaign = false,
                        finalCash = 0,
                        finalPmf = 38,
                        finalFounderStability = 44,
                        summaryAr = "نفدت السيولة في الفصل الثاني.",
                        fatalChoiceAr = "توسيع الفريق قبل الإيراد",
                    ),
                ),
            )
            assertTrue(SaveCodec.writeArchiveAtomic(archiveFile, store).isSuccess)
            val loaded = SaveCodec.readArchive(archiveFile)
            assertEquals(1, loaded.entries.size)
            assertEquals("SEED1", loaded.entries.first().seedCode)
            assertEquals(com.deathvalleyos.game.sim.Chapter.VALLEY, loaded.entries.first().finalChapter)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    // --- Measured WCAG >= 4.5:1 Contrast Verification (AC8 & AC12) ---

    @Test
    fun `daylight and charcoal themes both meet 4_5 to 1 body text contrast`() {
        val daylightInkOnBg = contrastRatio(DaylightPalette.ink, DaylightPalette.background)
        val daylightInkOnSurface = contrastRatio(DaylightPalette.ink, DaylightPalette.surface)
        val daylightMutedOnSurface = contrastRatio(DaylightPalette.inkMuted, DaylightPalette.surface)
        val daylightDangerOnSurface = contrastRatio(DaylightPalette.terracotta, DaylightPalette.surface)

        assertTrue("Daylight ink/bg contrast=$daylightInkOnBg", daylightInkOnBg >= 4.5)
        assertTrue("Daylight ink/surface contrast=$daylightInkOnSurface", daylightInkOnSurface >= 4.5)
        assertTrue("Daylight muted/surface contrast=$daylightMutedOnSurface", daylightMutedOnSurface >= 4.5)
        assertTrue("Daylight danger/surface contrast=$daylightDangerOnSurface", daylightDangerOnSurface >= 4.5)

        val charcoalInkOnBg = contrastRatio(CharcoalPalette.ink, CharcoalPalette.background)
        val charcoalInkOnSurface = contrastRatio(CharcoalPalette.ink, CharcoalPalette.surface)
        val charcoalMutedOnSurface = contrastRatio(CharcoalPalette.inkMuted, CharcoalPalette.surface)
        val charcoalDangerOnSurface = contrastRatio(CharcoalPalette.terracotta, CharcoalPalette.surface)

        assertTrue("Charcoal ink/bg contrast=$charcoalInkOnBg", charcoalInkOnBg >= 4.5)
        assertTrue("Charcoal ink/surface contrast=$charcoalInkOnSurface", charcoalInkOnSurface >= 4.5)
        assertTrue("Charcoal muted/surface contrast=$charcoalMutedOnSurface", charcoalMutedOnSurface >= 4.5)
        assertTrue("Charcoal danger/surface contrast=$charcoalDangerOnSurface", charcoalDangerOnSurface >= 4.5)
        val daylightOnSteel = contrastRatio(DaylightPalette.onSteel, DaylightPalette.steelHeader)
        val daylightGoldOnSteelLight = contrastRatio(DaylightPalette.goldGlow, DaylightPalette.steelHeaderLight)
        val daylightDangerPill = contrastRatio(DaylightPalette.onPrimary, DaylightPalette.terracotta)
        assertTrue("Daylight onSteel/steelHeader=$daylightOnSteel", daylightOnSteel >= 4.5)
        assertTrue("Daylight goldGlow/steelHeaderLight=$daylightGoldOnSteelLight", daylightGoldOnSteelLight >= 4.5)
        assertTrue("Daylight onPrimary/terracotta=$daylightDangerPill", daylightDangerPill >= 4.5)

        val charcoalOnSteel = contrastRatio(CharcoalPalette.onSteel, CharcoalPalette.steelHeader)
        val charcoalGoldOnSteelLight = contrastRatio(CharcoalPalette.goldGlow, CharcoalPalette.steelHeaderLight)
        val charcoalDangerPill = contrastRatio(CharcoalPalette.onPrimary, CharcoalPalette.terracotta)
        assertTrue("Charcoal onSteel/steelHeader=$charcoalOnSteel", charcoalOnSteel >= 4.5)
        assertTrue("Charcoal goldGlow/steelHeaderLight=$charcoalGoldOnSteelLight", charcoalGoldOnSteelLight >= 4.5)
        assertTrue("Charcoal onPrimary/terracotta=$charcoalDangerPill", charcoalDangerPill >= 4.5)

        println(
            "CONTRAST_OUTPUT: Daylight[ink/bg=%.2f, ink/surf=%.2f, muted/surf=%.2f, danger/surf=%.2f, gold/steelLight=%.2f] Charcoal[ink/bg=%.2f, ink/surf=%.2f, muted/surf=%.2f, danger/surf=%.2f, gold/steelLight=%.2f]"
                .format(
                    daylightInkOnBg,
                    daylightInkOnSurface,
                    daylightMutedOnSurface,
                    daylightDangerOnSurface,
                    daylightGoldOnSteelLight,
                    charcoalInkOnBg,
                    charcoalInkOnSurface,
                    charcoalMutedOnSurface,
                    charcoalDangerOnSurface,
                    charcoalGoldOnSteelLight,
                ),
        )
    }
}
