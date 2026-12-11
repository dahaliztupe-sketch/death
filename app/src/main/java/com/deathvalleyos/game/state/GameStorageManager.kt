package com.deathvalleyos.game.state

import android.app.ActivityManager
import android.content.Context
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.world.WorldQualityPolicy
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Serialized local storage manager wrapping atomic file reads/writes off the main thread.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GameStorageManager(
    filesDir: File,
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) {
    private val saveDir = File(filesDir, "dvos_saves")
    private val runFile = File(saveDir, "run_v1.json")
    private val settingsFile = File(saveDir, "settings_v1.json")
    private val archiveFile = File(saveDir, "archive_v1.json")
    private val ioMutex = Mutex()

    data class InitialLoadBundle(
        val uiState: GameUiState,
        val shouldPersistFreshRun: Boolean,
    )

    fun loadInitialBundle(context: Context): InitialLoadBundle {
        val settings = SaveCodec.readSettings(settingsFile)
        val archive = SaveCodec.readArchive(archiveFile)
        val hasGles20 = checkHasGles20(context)
        val quality = WorldQualityPolicy.resolveInitialQuality(
            hasGles20 = hasGles20,
            reducedMotion = settings.reducedMotion,
            force2D = settings.worldQualityPref == WorldQualityPreference.FORCE_2D,
        )
        return when (val loaded = SaveCodec.readRun(runFile)) {
            is SaveCodec.LoadResult.Success -> {
                val restored = loaded.value.copy(loopMode = settings.loopMode)
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = restored,
                        settings = settings,
                        archive = archive,
                        tabStates = defaultTabStates(
                            firstRun = false,
                            hasDecisions = restored.decisionLog.isNotEmpty(),
                            hasArchive = archive.entries.isNotEmpty(),
                        ),
                        showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST &&
                            restored.beat == LoopBeat.DECISION,
                        worldQuality = quality,
                    ),
                    shouldPersistFreshRun = false,
                )
            }
            is SaveCodec.LoadResult.LegacyMigrated -> {
                val fresh = SimEngine.createNewRun(loopMode = settings.loopMode)
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = fresh,
                        settings = settings,
                        archive = archive,
                        tabStates = defaultTabStates(
                            firstRun = false,
                            hasDecisions = false,
                            hasArchive = archive.entries.isNotEmpty(),
                        ),
                        showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST,
                        worldQuality = quality,
                        migrationNoticeAr = loaded.noticeAr,
                    ),
                    shouldPersistFreshRun = true,
                )
            }
            is SaveCodec.LoadResult.Missing -> {
                val fresh = SimEngine.createNewRun(loopMode = settings.loopMode)
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = fresh,
                        settings = settings,
                        archive = archive,
                        tabStates = defaultTabStates(
                            firstRun = true,
                            hasDecisions = false,
                            hasArchive = archive.entries.isNotEmpty(),
                        ),
                        showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST,
                        worldQuality = quality,
                    ),
                    shouldPersistFreshRun = false,
                )
            }
            is SaveCodec.LoadResult.Corrupt -> {
                val fresh = SimEngine.createNewRun(loopMode = settings.loopMode)
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = fresh,
                        settings = settings,
                        archive = archive,
                        tabStates = defaultTabStates(
                            firstRun = true,
                            hasDecisions = false,
                            hasArchive = archive.entries.isNotEmpty(),
                        ) + (AppDestination.COMMAND to ScreenState.ERROR),
                        worldQuality = quality,
                        storageErrorMessageAr = loaded.reasonAr,
                    ),
                    shouldPersistFreshRun = false,
                )
            }
        }
    }

    suspend fun persistRun(state: RunState): Result<Unit> = withContext(ioDispatcher) {
        ioMutex.withLock {
            SaveCodec.writeRunAtomic(runFile, state)
        }
    }

    suspend fun persistSettings(settings: SettingsState): Result<Unit> = withContext(ioDispatcher) {
        ioMutex.withLock {
            SaveCodec.writeSettingsAtomic(settingsFile, settings)
        }
    }

    suspend fun persistArchive(store: ArchiveStore): Result<Unit> = withContext(ioDispatcher) {
        ioMutex.withLock {
            SaveCodec.writeArchiveAtomic(archiveFile, store)
        }
    }

    fun computeTerminalArchiveUpdate(state: RunState, currentArchive: ArchiveStore): ArchiveStore? {
        val isLegacyWin = state.beat == LoopBeat.CHAPTER_COMPLETE && state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS
        if (!state.gameOver && !isLegacyWin) return null
        val entryId = HallOfFameData.terminalArchiveIdFor(state)
        if (currentArchive.entries.any { it.id == entryId }) return null
        val medalsEarned = HallOfFameData.evaluateRunMedals(state)
        val runScore = HallOfFameData.computeRunLegacyScore(state)
        val entry = ArchiveEntry(
            id = entryId,
            seedCode = state.seedCode,
            finalMonth = state.month,
            finalChapter = state.chapter,
            ending = state.ending,
            wonCampaign = isLegacyWin,
            finalCash = state.cash,
            finalPmf = state.productMarketFit,
            finalFounderStability = state.founder.stability,
            summaryAr = state.epilogueLinesAr.firstOrNull() ?: "نهاية المسار في الشهر ${state.month}.",
            fatalChoiceAr = state.postMortem?.fatalChoiceLabelAr ?: "",
            legacyScore = runScore,
            founderNameAr = state.founderCustomization.displayNameAr,
            founderTitleAr = state.founderCustomization.titleAr,
            medalsEarned = medalsEarned,
            expandedLocationsCount = state.expandedLocationIds.distinct().size,
            completedMissionsCount = state.claimedMissionIds.distinct().size,
            unlockedUpgradesCount = state.officeCustomization.installedUpgrades.distinct().size,
        )
        val mergedMedals = (currentArchive.unlockedMedals + medalsEarned).distinct()
        return currentArchive.copy(
            entries = (listOf(entry) + currentArchive.entries).take(30),
            unlockedMedals = mergedMedals,
        )
    }

    fun checkHasGles20(context: Context): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x20000
        }.getOrDefault(false)
    }
}
