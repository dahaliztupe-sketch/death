package com.deathvalleyos.game.state

import android.app.Application
import android.content.Context
import android.opengl.GLES20
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deathvalleyos.game.sim.ArabicClassifier
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.ConversationChoice
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.EconomicShockOption
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.InvestmentOption
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.ui.theme.ThemeMode
import com.deathvalleyos.game.world.FrameTimeProbe
import com.deathvalleyos.game.world.WorldQuality
import com.deathvalleyos.game.world.WorldQualityPolicy
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameUiState(
    val runState: RunState,
    val settings: SettingsState,
    val archive: ArchiveStore = ArchiveStore(),
    val activeDestination: AppDestination = AppDestination.COMMAND,
    val commandSurfaceMode: CommandSurfaceMode = CommandSurfaceMode.ACTIVE_BEAT,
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
    val selectedStrategicLocationId: String = StrategicMapData.STARTER_LOCATION_ID,
    val sfxNoticeAr: String? = null,
    val activeCinematicMoment: CinematicMoment? = null,
) {
    val activeScreenState: ScreenState
        get() = tabStates[activeDestination] ?: ScreenState.SUCCESS
}

private fun defaultTabStates(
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
    AppDestination.SETTINGS to ScreenState.OFFLINE,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val saveDir = File(application.filesDir, "dvos_saves")
    private val runFile = File(saveDir, "run_v1.json")
    private val settingsFile = File(saveDir, "settings_v1.json")
    private val archiveFile = File(saveDir, "archive_v1.json")
    private val audio = GameAudioAndHaptics(application)
    private val frameProbe = FrameTimeProbe()
    private var nextCinematicId = 1L

    private val _uiState = MutableStateFlow(loadInitialState(application))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun dismissCinematicMoment() {
        _uiState.update { it.copy(activeCinematicMoment = null) }
    }

    private fun emitCinematicMoment(
        kind: CinematicEventKind,
        titleAr: String,
        subtitleAr: String,
        impactBadgeAr: String? = null,
        isCritical: Boolean = false,
    ) {
        val moment = CinematicMoment(
            id = nextCinematicId++,
            kind = kind,
            titleAr = titleAr,
            subtitleAr = subtitleAr,
            impactBadgeAr = impactBadgeAr,
            isCritical = isCritical,
        )
        _uiState.update { it.copy(activeCinematicMoment = moment) }
        viewModelScope.launch {
            delay(2_600L)
            _uiState.update { current ->
                if (current.activeCinematicMoment?.id == moment.id) {
                    current.copy(activeCinematicMoment = null)
                } else {
                    current
                }
            }
        }
    }

    private fun loadInitialState(context: Context): GameUiState {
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
                val r = loaded.value.copy(loopMode = settings.loopMode)
                GameUiState(
                    runState = r,
                    settings = settings,
                    archive = archive,
                    tabStates = defaultTabStates(
                        firstRun = false,
                        hasDecisions = r.decisionLog.isNotEmpty(),
                        hasArchive = archive.entries.isNotEmpty(),
                    ),
                    showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST && r.beat == LoopBeat.DECISION,
                    worldQuality = quality,
                )
            }
            is SaveCodec.LoadResult.Missing -> {
                val fresh = SimEngine.createNewRun(loopMode = settings.loopMode)
                GameUiState(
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
                )
            }
            is SaveCodec.LoadResult.Corrupt -> {
                val fresh = SimEngine.createNewRun(loopMode = settings.loopMode)
                GameUiState(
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
                )
            }
        }
    }

    private fun checkHasGles20(context: Context): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x20000
        }.getOrDefault(false)
    }

    private fun persistRun(state: RunState) {
        val result = SaveCodec.writeRunAtomic(runFile, state)
        if (result.isFailure) {
            _uiState.update {
                it.copy(
                    tabStates = it.tabStates + (it.activeDestination to ScreenState.ERROR),
                    storageErrorMessageAr = "تعذّر حفظ ملف الجولة على الذاكرة الداخلية.",
                )
            }
        } else {
            recordRunToArchiveIfTerminal(state)
        }
    }

    private fun recordRunToArchiveIfTerminal(state: RunState) {
        val isLegacyWin = state.beat == LoopBeat.CHAPTER_COMPLETE && state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS
        if (!state.gameOver && !isLegacyWin) return
        val entryId = HallOfFameData.terminalArchiveIdFor(state)
        val currentArchive = _uiState.value.archive
        if (currentArchive.entries.any { it.id == entryId }) return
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
        val updated = currentArchive.copy(
            entries = (listOf(entry) + currentArchive.entries).take(30),
            unlockedMedals = mergedMedals,
        )
        SaveCodec.writeArchiveAtomic(archiveFile, updated)
        _uiState.update {
            it.copy(
                archive = updated,
                tabStates = it.tabStates +
                    (AppDestination.ARCHIVE to ScreenState.SUCCESS) +
                    (AppDestination.HALL_OF_FAME to ScreenState.SUCCESS),
            )
        }
    }

    fun startFirstRun() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, _uiState.value.settings)
        _uiState.update { current ->
            val fresh = current.runState
            persistRun(fresh)
            current.copy(
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = CommandSurfaceMode.ACTIVE_BEAT,
                tabStates = defaultTabStates(
                    firstRun = false,
                    hasDecisions = fresh.decisionLog.isNotEmpty(),
                    hasArchive = current.archive.entries.isNotEmpty(),
                ),
                showFreeTextComposer = current.settings.loopMode == LoopMode.FREE_TEXT_FIRST,
                storageErrorMessageAr = null,
            )
        }
    }

    fun selectDestination(dest: AppDestination) {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
        _uiState.update {
            it.copy(
                activeDestination = dest,
                commandSurfaceMode = if (dest == AppDestination.COMMAND) CommandSurfaceMode.ACTIVE_BEAT else it.commandSurfaceMode,
            )
        }
    }

    fun setCommandSurfaceMode(mode: CommandSurfaceMode) {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
        _uiState.update {
            it.copy(
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = mode,
            )
        }
    }

    fun toggleDepartmentHub() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
        _uiState.update { current ->
            val nextMode = if (
                current.activeDestination == AppDestination.COMMAND &&
                current.commandSurfaceMode == CommandSurfaceMode.DEPARTMENT_HUB
            ) {
                CommandSurfaceMode.ACTIVE_BEAT
            } else {
                CommandSurfaceMode.DEPARTMENT_HUB
            }
            current.copy(
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = nextMode,
            )
        }
    }

    fun toggleMapOverview() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.MAP_PIN_SELECT, _uiState.value.settings)
        _uiState.update { current ->
            val nextMode = if (
                current.activeDestination == AppDestination.COMMAND &&
                current.commandSurfaceMode == CommandSurfaceMode.MAP_ONLY
            ) {
                CommandSurfaceMode.ACTIVE_BEAT
            } else {
                CommandSurfaceMode.MAP_ONLY
            }
            current.copy(
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = nextMode,
            )
        }
    }

    private fun decisionCueFor(severity: Severity): GameAudioAndHaptics.Cue = when (severity) {
        Severity.CALM -> GameAudioAndHaptics.Cue.DECISION_CALM
        Severity.STRAIN -> GameAudioAndHaptics.Cue.DECISION_STRAIN
        Severity.CRITICAL -> GameAudioAndHaptics.Cue.DECISION_CRITICAL
    }

    fun chooseCardOption(option: CardOption) {
        audio.unlockOnFirstGesture()
        val stateBefore = _uiState.value
        val card = stateBefore.runState.activeCard ?: return
        val altLabel = if (option.id == card.optionA.id) card.optionB.labelAr else card.optionA.labelAr

        audio.playCue(decisionCueFor(option.severity), stateBefore.settings)
        audio.vibrateCommit(stateBefore.settings.reducedMotion)

        val prevMarketSize = stateBefore.runState.marketLog.size
        val nextRun = SimEngine.commitDecision(stateBefore.runState, option, altLabel, wasFreeText = false)
        commitWithPause(nextRun, prevMarketSize)
    }

    fun toggleFreeTextComposer(open: Boolean) {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
        _uiState.update {
            it.copy(
                showFreeTextComposer = open,
                freeTextPreview = if (open && it.freeTextDraft.isNotBlank()) {
                    ArabicClassifier.classify(it.freeTextDraft, it.runState)
                } else null,
            )
        }
    }

    fun updateFreeTextDraft(text: String) {
        _uiState.update {
            val preview = if (text.trim().length >= 3) ArabicClassifier.classify(text, it.runState) else null
            it.copy(freeTextDraft = text, freeTextPreview = preview)
        }
    }

    fun commitFreeTextDecision() {
        audio.unlockOnFirstGesture()
        val current = _uiState.value
        val classification = ArabicClassifier.classify(current.freeTextDraft, current.runState)
        val altLabel = current.runState.activeCard?.optionA?.labelAr ?: "الالتزام بالخطة التحفظية"
        audio.playCue(decisionCueFor(classification.option.severity), current.settings)
        audio.vibrateCommit(current.settings.reducedMotion)

        val prevMarketSize = current.runState.marketLog.size
        val nextRun = SimEngine.commitDecision(
            state = current.runState,
            option = classification.option,
            alternativeLabelAr = altLabel,
            wasFreeText = true,
        )
        _uiState.update { it.copy(freeTextDraft = "", freeTextPreview = null, showFreeTextComposer = false) }
        commitWithPause(nextRun, prevMarketSize)
    }

    private fun commitWithPause(nextRun: RunState, prevMarketLogSize: Int) {
        val reduced = _uiState.value.settings.reducedMotion
        val pauseMs = if (reduced) 0L else 280L

        if (pauseMs > 0L && !nextRun.gameOver) {
            _uiState.update {
                it.copy(
                    runState = nextRun.copy(beat = LoopBeat.RESULT_PAUSE),
                    isResultPauseActive = true,
                    tabStates = it.tabStates +
                        (AppDestination.COMMAND to ScreenState.SUCCESS) +
                        (AppDestination.COMPANY to ScreenState.SUCCESS) +
                        (AppDestination.TEAM to ScreenState.SUCCESS) +
                        (AppDestination.TIMELINE to ScreenState.SUCCESS) +
                        (AppDestination.ANALYTICS to ScreenState.SUCCESS) +
                        (AppDestination.MISSIONS to ScreenState.SUCCESS) +
                        (AppDestination.HQ_STUDIO to ScreenState.SUCCESS) +
                        (AppDestination.BOARDROOM to ScreenState.SUCCESS),
                )
            }
            viewModelScope.launch {
                delay(pauseMs)
                _uiState.update { current ->
                    val revealed = nextRun.copy(beat = LoopBeat.RESULT_REVEALED)
                    persistRun(revealed)
                    playResultFeedback(revealed, prevMarketLogSize, current.settings)
                    current.copy(runState = revealed, isResultPauseActive = false)
                }
                maybeEmitFatefulDecisionMoment(nextRun)
            }
        } else {
            persistRun(nextRun)
            playResultFeedback(nextRun, prevMarketLogSize, _uiState.value.settings)
            _uiState.update {
                it.copy(
                    runState = nextRun,
                    isResultPauseActive = false,
                    tabStates = it.tabStates +
                        (AppDestination.COMMAND to ScreenState.SUCCESS) +
                        (AppDestination.COMPANY to ScreenState.SUCCESS) +
                        (AppDestination.TEAM to ScreenState.SUCCESS) +
                        (AppDestination.TIMELINE to ScreenState.SUCCESS) +
                        (AppDestination.ANALYTICS to ScreenState.SUCCESS) +
                        (AppDestination.MISSIONS to ScreenState.SUCCESS) +
                        (AppDestination.HQ_STUDIO to ScreenState.SUCCESS) +
                        (AppDestination.BOARDROOM to ScreenState.SUCCESS),
                )
            }
            maybeEmitFatefulDecisionMoment(nextRun)
        }
    }

    private fun maybeEmitFatefulDecisionMoment(run: RunState) {
        if (run.gameOver) return
        val res = run.activeResult ?: return
        if (res.severity == Severity.CRITICAL || kotlin.math.abs(res.numericDelta) >= 6_000) {
            val sign = if (res.numericDelta > 0) "+" else ""
            emitCinematicMoment(
                kind = CinematicEventKind.FATEFUL_DECISION,
                titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_FATEFUL_TITLE,
                subtitleAr = res.causeLineAr,
                impactBadgeAr = "${res.headlineNumberLabelAr}: ${com.deathvalleyos.game.i18n.TagAr.bidiIsolate("$sign${res.numericDelta}")}",
                isCritical = res.severity == Severity.CRITICAL,
            )
        }
    }

    private fun playResultFeedback(run: RunState, prevMarketLogSize: Int, settings: SettingsState) {
        val crisisTriggered = run.marketLog.size > prevMarketLogSize &&
            run.marketLog.lastOrNull()?.contains("أزمة") == true
        val isDanger = run.gameOver ||
            run.activeResult?.severity == Severity.CRITICAL ||
            run.activeEdgeRescue != null
        val hasClaimableMission = SimEngine.claimableMissions(run).isNotEmpty()
        when {
            isDanger -> {
                audio.playCue(GameAudioAndHaptics.Cue.DANGER_ALERT, settings)
                audio.vibrateDanger(settings.reducedMotion)
            }
            crisisTriggered -> {
                audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_URGENT, settings)
            }
            hasClaimableMission -> {
                audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE, settings)
            }
            else -> {
                audio.playCue(GameAudioAndHaptics.Cue.COUNTER_STOP, settings)
            }
        }
    }

    fun proceedAfterResult() {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        _uiState.update { current ->
            val next = SimEngine.proceedAfterResult(current.runState)
            val cue = if (next.beat == LoopBeat.CONVERSATION) {
                GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE
            } else {
                GameAudioAndHaptics.Cue.METER_TICK
            }
            audio.playCue(cue, settings)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun answerConversation(choice: ConversationChoice) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        _uiState.update { current ->
            val next = SimEngine.answerConversation(current.runState, choice)
            val cue = if (next.beat == LoopBeat.RECEIPT) {
                GameAudioAndHaptics.Cue.COUNTER_STOP
            } else {
                GameAudioAndHaptics.Cue.METER_TICK
            }
            audio.playCue(cue, settings)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun skipConversation() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.DANGER_ALERT, _uiState.value.settings)
        audio.vibrateDanger(_uiState.value.settings.reducedMotion)
        _uiState.update { current ->
            val next = SimEngine.skipConversation(current.runState)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun stampReceipt() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.RECEIPT_STAMP, _uiState.value.settings)
        audio.vibrateCommit(_uiState.value.settings.reducedMotion)
        _uiState.update { current ->
            val next = SimEngine.stampReceipt(current.runState)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun chooseInvestment(inv: InvestmentOption?) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        _uiState.update { current ->
            val next = SimEngine.chooseInvestment(current.runState, inv)
            val cue = when {
                next.beat == LoopBeat.ECONOMIC_SHOCK -> GameAudioAndHaptics.Cue.NOTIFICATION_URGENT
                next.beat == LoopBeat.BOARD_MEETING -> GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE
                next.beat == LoopBeat.CHAPTER_COMPLETE -> GameAudioAndHaptics.Cue.CHAPTER_CLOSE
                inv != null -> GameAudioAndHaptics.Cue.DECISION_CALM
                else -> GameAudioAndHaptics.Cue.METER_TICK
            }
            audio.playCue(cue, settings)
            if (next.beat == LoopBeat.ECONOMIC_SHOCK) {
                audio.vibrateDanger(settings.reducedMotion)
            }
            persistRun(next)
            current.copy(
                runState = next,
                showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.DECISION,
            )
        }
        val latestRun = _uiState.value.runState
        if (latestRun.beat == LoopBeat.CHAPTER_COMPLETE) {
            val isLegacy = latestRun.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS
            emitCinematicMoment(
                kind = CinematicEventKind.MILESTONE_ACHIEVED,
                titleAr = if (isLegacy) {
                    com.deathvalleyos.game.i18n.TagAr.CINEMATIC_LEGACY_VICTORY_TITLE
                } else {
                    com.deathvalleyos.game.i18n.TagAr.CINEMATIC_MILESTONE_TITLE
                },
                subtitleAr = "اكتمل ${latestRun.chapter.titleAr} بنجاح واستعداد للمرحلة المقبلة.",
                impactBadgeAr = com.deathvalleyos.game.i18n.TagAr.formatCurrencyAr(latestRun.cash),
            )
        }
    }

    fun resolveEdgeRescue(option: CardOption) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        _uiState.update { current ->
            val next = SimEngine.resolveEdgeRescue(current.runState, option)
            if (next.beat == LoopBeat.ECONOMIC_SHOCK) {
                audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_URGENT, settings)
                audio.vibrateDanger(settings.reducedMotion)
            } else {
                audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, settings)
            }
            persistRun(next)
            current.copy(
                runState = next,
                showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.DECISION,
            )
        }
        if (!_uiState.value.runState.gameOver) {
            emitCinematicMoment(
                kind = CinematicEventKind.CRISIS_AVERTED,
                titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_CRISIS_AVERTED_TITLE,
                subtitleAr = option.outcomeLineAr,
                impactBadgeAr = option.effectSummaryAr,
                isCritical = false,
            )
        }
    }

    fun resolveEconomicShock(option: EconomicShockOption) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        audio.playCue(decisionCueFor(option.severity), settings)
        audio.vibrateCommit(settings.reducedMotion)
        _uiState.update { current ->
            val next = SimEngine.resolveEconomicShock(current.runState, option)
            persistRun(next)
            current.copy(
                runState = next,
                showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.DECISION,
            )
        }
        emitCinematicMoment(
            kind = CinematicEventKind.ECONOMIC_SHOCK_RESOLVED,
            titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_SHOCK_CLEARED_TITLE,
            subtitleAr = option.outcomeLineAr,
            impactBadgeAr = option.effectSummaryAr,
            isCritical = option.severity == Severity.CRITICAL,
        )
    }

    fun negotiateBoardProposal(stance: NegotiationStance, quarterNumber: Int? = null) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        val beforeCash = _uiState.value.runState.cash
        _uiState.update { current ->
            val targetQuarter = quarterNumber
                ?: current.runState.activeBoardMeeting?.quarterNumber
                ?: com.deathvalleyos.game.sim.BoardAndReportsData.quarterForMonth(current.runState.month)
            if (!SimEngine.canNegotiateQuarter(current.runState, targetQuarter)) return@update current
            val next = SimEngine.negotiateBoardProposal(current.runState, stance, targetQuarter)
            val cue = when {
                next.beat == LoopBeat.ECONOMIC_SHOCK -> GameAudioAndHaptics.Cue.NOTIFICATION_URGENT
                next.cash > current.runState.cash -> GameAudioAndHaptics.Cue.EVENT_EXPANSION
                else -> GameAudioAndHaptics.Cue.DECISION_CALM
            }
            audio.playCue(cue, settings)
            audio.vibrateCommit(settings.reducedMotion)
            persistRun(next)
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.BOARDROOM to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
                showFreeTextComposer = settings.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.DECISION,
            )
        }
        val afterCash = _uiState.value.runState.cash
        val raised = afterCash - beforeCash
        if (raised > 0) {
            emitCinematicMoment(
                kind = CinematicEventKind.BOARD_CAPITAL_RAISED,
                titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_BOARD_RAISE_TITLE,
                subtitleAr = "تم تأمين ${com.deathvalleyos.game.i18n.TagAr.formatCurrencyAr(raised)} لتعزيز رأس مال الشركة.",
                impactBadgeAr = "+${com.deathvalleyos.game.i18n.TagAr.formatCurrencyAr(raised)}",
            )
        } else {
            emitCinematicMoment(
                kind = CinematicEventKind.MILESTONE_ACHIEVED,
                titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_MILESTONE_TITLE,
                subtitleAr = stance.labelAr,
                impactBadgeAr = "حفظ الملكية",
            )
        }
    }

    fun updateFounderCustomization(custom: FounderCustomization) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, settings)
        _uiState.update { current ->
            val next = SimEngine.updateFounderCustomization(current.runState, custom)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun selectOfficeTheme(theme: OfficeTheme) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, settings)
        _uiState.update { current ->
            val next = SimEngine.selectOfficeTheme(current.runState, theme)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun selectOfficeDecorStyle(style: OfficeDecorStyle) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, settings)
        _uiState.update { current ->
            val next = SimEngine.selectOfficeDecorStyle(current.runState, style)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun selectOfficeLighting(preset: OfficeLightingPreset) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, settings)
        _uiState.update { current ->
            val next = SimEngine.selectOfficeLighting(current.runState, preset)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun installOfficeUpgrade(upgradeId: String) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        var installedUpgrade: com.deathvalleyos.game.sim.OfficeUpgradeSpec? = null
        _uiState.update { current ->
            if (!SimEngine.canInstallOfficeUpgrade(current.runState, upgradeId)) return@update current
            installedUpgrade = CustomizationData.findUpgradeById(upgradeId)
            audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settings)
            audio.vibrateCommit(settings.reducedMotion)
            val next = SimEngine.installOfficeUpgrade(current.runState, upgradeId)
            persistRun(next)
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.HQ_STUDIO to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        installedUpgrade?.let { up ->
            emitCinematicMoment(
                kind = CinematicEventKind.MILESTONE_ACHIEVED,
                titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_MILESTONE_TITLE,
                subtitleAr = "تم تجهيز المقر: ${up.titleAr}",
                impactBadgeAr = up.benefitAr,
            )
        }
    }

    fun executeRivalCounterMove(moveType: RivalCounterMoveType) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        _uiState.update { current ->
            if (!SimEngine.canExecuteRivalCounterMove(current.runState, moveType)) return@update current
            audio.playCue(GameAudioAndHaptics.Cue.EVENT_RIVAL_COUNTER, settings)
            audio.vibrateCommit(settings.reducedMotion)
            val next = SimEngine.executeRivalCounterMove(current.runState, moveType)
            persistRun(next)
            current.copy(runState = next)
        }
    }

    fun selectStrategicLocation(locationId: String) {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.MAP_PIN_SELECT, _uiState.value.settings)
        _uiState.update { it.copy(selectedStrategicLocationId = locationId) }
    }

    fun expandToStrategicLocation(locationId: String) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        var expandedLoc: com.deathvalleyos.game.sim.StrategicLocationSpec? = null
        _uiState.update { current ->
            if (!SimEngine.canExpandToLocation(current.runState, locationId)) return@update current
            expandedLoc = StrategicMapData.findById(locationId)
            audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settings)
            audio.vibrateCommit(settings.reducedMotion)
            val next = SimEngine.expandToStrategicLocation(current.runState, locationId)
            persistRun(next)
            current.copy(
                runState = next,
                selectedStrategicLocationId = locationId,
                tabStates = current.tabStates + (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        expandedLoc?.let { loc ->
            emitCinematicMoment(
                kind = CinematicEventKind.MILESTONE_ACHIEVED,
                titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_MILESTONE_TITLE,
                subtitleAr = "تم التوسع إلى ${loc.nameAr}",
                impactBadgeAr = "+${com.deathvalleyos.game.i18n.TagAr.formatCurrencyAr(loc.monthlyRevenueBonus)} شهرياً",
            )
        }
    }

    fun claimMission(missionId: String) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        var claimedMission: com.deathvalleyos.game.sim.StrategicMissionSpec? = null
        _uiState.update { current ->
            if (!SimEngine.canClaimMission(current.runState, missionId)) return@update current
            claimedMission = MissionsData.allMissions.firstOrNull { it.id == missionId }
            audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settings)
            audio.vibrateCommit(settings.reducedMotion)
            val next = SimEngine.claimMissionReward(current.runState, missionId)
            persistRun(next)
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.MISSIONS to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS) +
                    (AppDestination.ANALYTICS to ScreenState.SUCCESS),
            )
        }
        claimedMission?.let { m ->
            emitCinematicMoment(
                kind = CinematicEventKind.MILESTONE_ACHIEVED,
                titleAr = com.deathvalleyos.game.i18n.TagAr.CINEMATIC_MILESTONE_TITLE,
                subtitleAr = "إنجاز المهمة: ${m.titleAr}",
                impactBadgeAr = m.reward.summaryAr,
            )
        }
    }

    fun continueToNextChapter() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.CARD_SNAP, _uiState.value.settings.soundMuted)
        _uiState.update { current ->
            val next = SimEngine.continueToNextChapter(current.runState)
            persistRun(next)
            current.copy(
                runState = next,
                shareCardNoticeAr = null,
                showFreeTextComposer = current.settings.loopMode == LoopMode.FREE_TEXT_FIRST,
            )
        }
    }

    fun retryChapter() {
        audio.unlockOnFirstGesture()
        _uiState.update { current ->
            val next = SimEngine.retryChapterStart(current.runState)
            persistRun(next)
            current.copy(
                runState = next,
                shareCardNoticeAr = null,
                showFreeTextComposer = current.settings.loopMode == LoopMode.FREE_TEXT_FIRST,
            )
        }
    }

    fun startFreshCampaign(seedCode: String = "بذرة-01", switchToCommand: Boolean = true) {
        audio.unlockOnFirstGesture()
        _uiState.update { current ->
            val next = SimEngine.createNewRun(seedCode = seedCode, loopMode = current.settings.loopMode)
            persistRun(next)
            current.copy(
                runState = next,
                activeDestination = if (switchToCommand) AppDestination.COMMAND else current.activeDestination,
                commandSurfaceMode = if (switchToCommand) CommandSurfaceMode.ACTIVE_BEAT else current.commandSurfaceMode,
                tabStates = defaultTabStates(
                    firstRun = false,
                    hasDecisions = false,
                    hasArchive = current.archive.entries.isNotEmpty(),
                ),
                shareCardNoticeAr = null,
                showFreeTextComposer = current.settings.loopMode == LoopMode.FREE_TEXT_FIRST,
            )
        }
    }

    // --- Settings & Quality ---

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }

    fun setReducedMotion(enabled: Boolean) = updateSettings { it.copy(reducedMotion = enabled) }

    fun setSoundMuted(muted: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(soundMuted = muted) }
        if (!muted) {
            audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
            _uiState.update { it.copy(sfxNoticeAr = null) }
        }
    }

    fun setSfxDecisionsEnabled(enabled: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(sfxDecisionsEnabled = enabled) }
        if (enabled) audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, _uiState.value.settings)
    }

    fun setSfxEventsEnabled(enabled: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(sfxEventsEnabled = enabled) }
        if (enabled) audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, _uiState.value.settings)
    }

    fun setSfxNotificationsEnabled(enabled: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(sfxNotificationsEnabled = enabled) }
        if (enabled) audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE, _uiState.value.settings)
    }

    fun previewSoundCue(cue: GameAudioAndHaptics.Cue) {
        audio.unlockOnFirstGesture()
        val settings = _uiState.value.settings
        if (settings.soundMuted) {
            _uiState.update { it.copy(sfxNoticeAr = com.deathvalleyos.game.i18n.TagAr.SETTINGS_SFX_MUTED_NOTE) }
            return
        }
        audio.playCue(cue, muted = false)
        _uiState.update { it.copy(sfxNoticeAr = null) }
    }

    fun setLoopMode(mode: LoopMode) {
        updateSettings { it.copy(loopMode = mode) }
        _uiState.update { current ->
            val updatedRun = current.runState.copy(loopMode = mode)
            persistRun(updatedRun)
            current.copy(
                runState = updatedRun,
                showFreeTextComposer = mode == LoopMode.FREE_TEXT_FIRST && updatedRun.beat == LoopBeat.DECISION,
            )
        }
    }

    fun setWorldQualityPref(pref: WorldQualityPreference) {
        frameProbe.reset()
        updateSettings { it.copy(worldQualityPref = pref) }
    }

    private fun updateSettings(transform: (SettingsState) -> SettingsState) {
        _uiState.update { current ->
            val nextSettings = transform(current.settings)
            SaveCodec.writeSettingsAtomic(settingsFile, nextSettings)
            val resolvedQuality = WorldQualityPolicy.resolveInitialQuality(
                hasGles20 = checkHasGles20(getApplication()),
                reducedMotion = nextSettings.reducedMotion,
                force2D = nextSettings.worldQualityPref == WorldQualityPreference.FORCE_2D,
            )
            current.copy(
                settings = nextSettings,
                worldQuality = resolvedQuality,
                autoDegradedNotice = false,
            )
        }
    }

    fun reportWorldFrameMs(frameMs: Double) {
        val currentQuality = _uiState.value.worldQuality
        if (currentQuality != WorldQuality.HIGH) return
        val result = frameProbe.recordFrameMs(frameMs) ?: return
        if (result == WorldQuality.OFF) {
            _uiState.update {
                it.copy(
                    worldQuality = WorldQuality.OFF,
                    autoDegradedNotice = true,
                    lastMeasuredMedianMs = frameProbe.lastMedianMs,
                )
            }
        } else {
            _uiState.update { it.copy(lastMeasuredMedianMs = frameProbe.lastMedianMs) }
        }
    }

    fun setPreviewScreenState(dest: AppDestination, state: ScreenState) {
        _uiState.update {
            it.copy(tabStates = it.tabStates + (dest to state))
        }
    }

    fun retryStorageRecovery() {
        _uiState.update {
            persistRun(it.runState)
            it.copy(
                tabStates = it.tabStates + (it.activeDestination to ScreenState.SUCCESS),
                storageErrorMessageAr = null,
            )
        }
    }

    fun exportLocalSessionLog() {
        val json = SaveCodec.encodeRun(_uiState.value.runState)
        _uiState.update { it.copy(exportedSessionLog = json) }
    }

    fun markShareCardPrepared() {
        _uiState.update { it.copy(shareCardNoticeAr = com.deathvalleyos.game.i18n.TagAr.SHARE_CARD_COPIED) }
    }

    fun lastPlayedCueForTest(): GameAudioAndHaptics.Cue? = audio.lastPlayedCue

    fun playedCueHistoryForTest(): List<GameAudioAndHaptics.Cue> = audio.playedCueSnapshot()

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GameViewModel(application) as T
            }
        }
    }
}
