package com.deathvalleyos.game.state

import android.app.ActivityManager
import android.content.Context
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.ProceduralTicketGenerator
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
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
    private val activeSlotFile = File(saveDir, "active_slot_v1.txt")
    private val linkedUidFile = File(saveDir, "linked_uid_v1.txt")
    private val ioMutex = Mutex()

    private fun slotFile(slotId: String): File {
        val safeId = if (slotId in com.deathvalleyos.game.cloud.SaveSlotIds.ALL) slotId else com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1
        return File(saveDir, "${safeId}.json")
    }

    data class InitialLoadBundle(
        val uiState: GameUiState,
        val shouldPersistFreshRun: Boolean,
    )

    fun readActiveSlotId(): String {
        val raw = runCatching { activeSlotFile.readText(Charsets.UTF_8).trim() }.getOrDefault("")
        return if (raw in com.deathvalleyos.game.cloud.SaveSlotIds.ALL) raw else com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1
    }

    fun writeActiveSlotIdSync(slotId: String) {
        val safeId = if (slotId in com.deathvalleyos.game.cloud.SaveSlotIds.ALL) slotId else com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1
        saveDir.mkdirs()
        activeSlotFile.writeText(safeId, Charsets.UTF_8)
    }

    fun readLinkedUid(): String? = runCatching {
        if (!linkedUidFile.exists()) null else linkedUidFile.readText(Charsets.UTF_8).trim().ifBlank { null }
    }.getOrNull()

    fun markLinkedUidSync(uid: String) {
        saveDir.mkdirs()
        linkedUidFile.writeText(uid, Charsets.UTF_8)
    }

    fun hasMeaningfulLocalProgress(run: RunState, archive: ArchiveStore): Boolean =
        run.month > 1 ||
            run.decisionLog.isNotEmpty() ||
            (run.activeShift?.completedGrades?.isNotEmpty() == true) ||
            archive.entries.isNotEmpty()

    fun loadInitialBundle(context: Context): InitialLoadBundle {
        val settings = SaveCodec.readSettings(settingsFile)
        val archive = SaveCodec.readArchive(archiveFile)
        val activeSlotId = readActiveSlotId()
        val targetSlotFile = slotFile(activeSlotId)
        val loaded = when {
            targetSlotFile.exists() -> SaveCodec.readRun(targetSlotFile)
            activeSlotId == com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1 && runFile.exists() -> SaveCodec.readRun(runFile)
            else -> SaveCodec.LoadResult.Missing
        }
        val slotMetas = listLocalSlotMetasSync()
        return when (loaded) {
            is SaveCodec.LoadResult.Success -> {
                val restored = loaded.value
                if (loaded.migratedFrom != null) {
                    // Write the upgraded campaign back as a current save, so the next launch opens a
                    // current file instead of migrating again and repeating the notice.
                    runCatching { SaveCodec.writeRunAtomic(targetSlotFile, restored) }
                }
                restored.activeShift?.generatedTickets?.let {
                    ProceduralTicketGenerator.registerAll(it)
                }
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = restored,
                        settings = settings,
                        archive = archive,
                        activeSlotId = activeSlotId,
                        saveSlots = slotMetas,
                        tabStates = defaultTabStates(
                            firstRun = false,
                            hasDecisions = restored.decisionLog.isNotEmpty(),
                            hasArchive = archive.entries.isNotEmpty(),
                        ),
                        migrationNoticeAr = loaded.migratedFrom?.let { SaveMigrations.noticeAr(it) },
                    ),
                    shouldPersistFreshRun = false,
                )
            }
            is SaveCodec.LoadResult.LegacyMigrated -> {
                val fresh = SimEngine.createNewRun()
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = fresh,
                        settings = settings,
                        archive = archive,
                        activeSlotId = activeSlotId,
                        saveSlots = slotMetas,
                        tabStates = defaultTabStates(
                            firstRun = false,
                            hasDecisions = false,
                            hasArchive = archive.entries.isNotEmpty(),
                        ),
                        migrationNoticeAr = loaded.noticeAr,
                    ),
                    shouldPersistFreshRun = true,
                )
            }
            is SaveCodec.LoadResult.Missing -> {
                val fresh = SimEngine.createNewRun()
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = fresh,
                        settings = settings,
                        archive = archive,
                        activeSlotId = activeSlotId,
                        saveSlots = slotMetas,
                        tabStates = defaultTabStates(
                            firstRun = true,
                            hasDecisions = false,
                            hasArchive = archive.entries.isNotEmpty(),
                        ),
                    ),
                    shouldPersistFreshRun = false,
                )
            }
            is SaveCodec.LoadResult.Corrupt -> {
                val fresh = SimEngine.createNewRun()
                InitialLoadBundle(
                    uiState = GameUiState(
                        runState = fresh,
                        settings = settings,
                        archive = archive,
                        activeSlotId = activeSlotId,
                        saveSlots = slotMetas,
                        tabStates = defaultTabStates(
                            firstRun = true,
                            hasDecisions = false,
                            hasArchive = archive.entries.isNotEmpty(),
                        ) + (AppDestination.COMMAND to ScreenState.ERROR),
                        storageErrorMessageAr = loaded.reasonAr,
                    ),
                    shouldPersistFreshRun = false,
                )
            }
        }
    }

    fun listLocalSlotMetasSync(): List<com.deathvalleyos.game.cloud.LocalSlotMeta> {
        return com.deathvalleyos.game.cloud.SaveSlotIds.ALL.map { slotId ->
            val file = slotFile(slotId)
            val sourceFile = when {
                file.exists() -> file
                slotId == com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1 && runFile.exists() -> runFile
                else -> null
            }
            val loaded = sourceFile?.let { SaveCodec.readRun(it) }
            if (loaded is SaveCodec.LoadResult.Success) {
                val r = loaded.value
                com.deathvalleyos.game.cloud.LocalSlotMeta(
                    slotId = slotId,
                    slotNumber = com.deathvalleyos.game.cloud.SaveSlotIds.slotNumber(slotId),
                    hasRun = true,
                    companyNameAr = r.founderCustomization.displayNameAr.ifBlank { r.chapter.titleAr },
                    seedCode = r.seedCode,
                    campaignMode = r.campaignMode,
                    difficulty = r.difficulty,
                    month = r.month,
                    endlessWave = r.endlessWave,
                    cash = r.cash,
                    pmf = r.productMarketFit,
                    localUpdatedAtMs = sourceFile.lastModified(),
                )
            } else {
                com.deathvalleyos.game.cloud.LocalSlotMeta(
                    slotId = slotId,
                    slotNumber = com.deathvalleyos.game.cloud.SaveSlotIds.slotNumber(slotId),
                    hasRun = false,
                )
            }
        }
    }

    suspend fun persistRun(
        state: RunState,
        slotId: String = readActiveSlotId(),
    ): Result<Unit> = withContext(ioDispatcher) {
        ioMutex.withLock {
            writeActiveSlotIdSync(slotId)
            val res = SaveCodec.writeRunAtomic(slotFile(slotId), state)
            if (res.isSuccess && slotId == com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1) {
                SaveCodec.writeRunAtomic(runFile, state)
            }
            res
        }
    }

    suspend fun readSlotRun(slotId: String): Pair<Long, RunState>? = withContext(ioDispatcher) {
        ioMutex.withLock {
            val file = slotFile(slotId)
            val source = when {
                file.exists() -> file
                slotId == com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1 && runFile.exists() -> runFile
                else -> null
            } ?: return@withLock null
            val res = SaveCodec.readRun(source)
            if (res is SaveCodec.LoadResult.Success) source.lastModified() to res.value else null
        }
    }

    suspend fun deleteSlotRun(slotId: String) = withContext(ioDispatcher) {
        ioMutex.withLock {
            slotFile(slotId).delete()
            if (slotId == com.deathvalleyos.game.cloud.SaveSlotIds.SLOT_1) {
                runFile.delete()
            }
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

    fun mergeArchives(local: ArchiveStore, cloudEntries: List<ArchiveEntry>): ArchiveStore {
        val byId = linkedMapOf<String, ArchiveEntry>()
        (local.entries + cloudEntries).forEach { entry ->
            byId[entry.id] = entry
        }
        val mergedEntries = byId.values.sortedByDescending { it.finalMonth * 10_000 + it.legacyScore }.take(30)
        val mergedMedals = (local.unlockedMedals + cloudEntries.flatMap { it.medalsEarned }).distinct()
        return ArchiveStore(
            entries = mergedEntries,
            unlockedMedals = mergedMedals,
        )
    }

    fun computeTerminalArchiveUpdate(state: RunState, currentArchive: ArchiveStore): ArchiveStore? {
        val isLegacyWin = state.beat == LoopBeat.CHAPTER_COMPLETE && state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS
        if (!state.gameOver && !isLegacyWin) return null
        val entryId = HallOfFameData.terminalArchiveIdFor(state)
        if (currentArchive.entries.any { it.id == entryId }) return null
        val medalsEarned = HallOfFameData.evaluateRunMedals(state)
        val runScore = HallOfFameData.computeRunLegacyScore(state)
        val ticketScores = state.decisionLog
            .mapNotNull { it.chosenOptionId.removePrefix("grade_").takeIf { _ -> it.chosenOptionId.startsWith("grade_") }?.toIntOrNull() }
            .ifEmpty { state.activeShift?.completedGrades?.map { it.totalScore }.orEmpty() }
        val avgGrade = if (ticketScores.isEmpty()) 0 else ticketScores.sum() / ticketScores.size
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
            averageGrade = avgGrade,
            campaignMode = state.campaignMode,
            endlessWaveReached = state.bestEndlessWave.coerceAtLeast(state.endlessWave),
        )
        val mergedMedals = (currentArchive.unlockedMedals + medalsEarned).distinct()
        return currentArchive.copy(
            entries = (listOf(entry) + currentArchive.entries).take(30),
            unlockedMedals = mergedMedals,
        )
    }

}
