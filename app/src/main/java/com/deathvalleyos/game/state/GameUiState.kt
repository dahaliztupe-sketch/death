package com.deathvalleyos.game.state

import com.deathvalleyos.game.sim.ArabicClassifier
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.world.WorldQuality

data class GameUiState(
    val runState: RunState,
    val settings: SettingsState,
    val archive: ArchiveStore = ArchiveStore(),
    val activeDestination: AppDestination = AppDestination.COMMAND,
    val commandSurfaceMode: CommandSurfaceMode = CommandSurfaceMode.ACTIVE_BEAT,
    val returnDestinationAfterSubFlow: AppDestination = AppDestination.SETTINGS,
    val returnCommandSurfaceAfterSubFlow: CommandSurfaceMode = CommandSurfaceMode.ACTIVE_BEAT,
    val tabStates: Map<AppDestination, ScreenState> = defaultTabStates(firstRun = true, hasDecisions = false, hasArchive = false),
    val showFreeTextComposer: Boolean = false,
    val freeTextDraft: String = "",
    val freeTextPreview: ArabicClassifier.ClassificationResult? = null,
    val isResultPauseActive: Boolean = false,
    val worldQuality: WorldQuality = WorldQuality.HIGH,
    val autoDegradedNotice: Boolean = false,
    val lastMeasuredMedianMs: Double = 0.0,
    val exportedSessionLog: String? = null,
    val shareCardNoticeAr: String? = null,
    val storageErrorMessageAr: String? = null,
    val migrationNoticeAr: String? = null,
    val selectedStrategicLocationId: String = StrategicMapData.STARTER_LOCATION_ID,
    val sfxNoticeAr: String? = null,
    val activeCinematicMoment: CinematicMoment? = null,
) {
    val activeScreenState: ScreenState
        get() = tabStates[activeDestination] ?: ScreenState.SUCCESS
}

internal fun defaultTabStates(
    firstRun: Boolean,
    hasDecisions: Boolean,
    hasArchive: Boolean,
): Map<AppDestination, ScreenState> = mapOf(
    AppDestination.COMMAND to if (firstRun) ScreenState.FIRST_RUN else ScreenState.SUCCESS,
    AppDestination.COMPANY to if (firstRun) ScreenState.EMPTY else ScreenState.SUCCESS,
    AppDestination.TEAM to if (firstRun) ScreenState.EMPTY else ScreenState.SUCCESS,
    AppDestination.TIMELINE to if (hasDecisions) ScreenState.SUCCESS else ScreenState.EMPTY,
    AppDestination.ARCHIVE to if (hasArchive) ScreenState.SUCCESS else ScreenState.EMPTY,
    AppDestination.ANALYTICS to if (firstRun) ScreenState.EMPTY else ScreenState.SUCCESS,
    AppDestination.MISSIONS to ScreenState.SUCCESS,
    AppDestination.HQ_STUDIO to ScreenState.SUCCESS,
    AppDestination.BOARDROOM to ScreenState.SUCCESS,
    AppDestination.HALL_OF_FAME to ScreenState.SUCCESS,
    AppDestination.PRODUCT_TECH to if (firstRun) ScreenState.EMPTY else ScreenState.SUCCESS,
    AppDestination.MARKET_RIVALS to if (firstRun) ScreenState.EMPTY else ScreenState.SUCCESS,
    AppDestination.CAMPAIGN_SETUP to ScreenState.SUCCESS,
    AppDestination.GUIDE to ScreenState.SUCCESS,
    AppDestination.SETTINGS to ScreenState.OFFLINE,
)
