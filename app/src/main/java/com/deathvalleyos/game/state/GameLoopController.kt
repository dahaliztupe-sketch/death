package com.deathvalleyos.game.state

import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArabicClassifier
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.ConversationChoice
import com.deathvalleyos.game.sim.InvestmentOption
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.SimEngine
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class GameLoopController(
    private val scope: CoroutineScope,
    private val audio: GameAudioAndHaptics,
    private val uiState: MutableStateFlow<GameUiState>,
    private val enqueuePersistRun: (RunState) -> Unit,
    private val decisionCueFor: (Severity) -> GameAudioAndHaptics.Cue,
    private val emitCinematicMoment: (
        kind: CinematicEventKind,
        titleAr: String,
        subtitleAr: String,
        impactBadgeAr: String?,
        isCritical: Boolean,
    ) -> Unit,
) {

    fun chooseCardOption(option: CardOption) {
        audio.unlockOnFirstGesture()
        val stateBefore = uiState.value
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
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, uiState.value.settings)
        uiState.update {
            it.copy(
                showFreeTextComposer = open,
                freeTextPreview = if (open && it.freeTextDraft.isNotBlank()) {
                    ArabicClassifier.classify(it.freeTextDraft, it.runState)
                } else null,
            )
        }
    }

    fun updateFreeTextDraft(text: String) {
        uiState.update {
            val preview = if (text.trim().length >= 3) ArabicClassifier.classify(text, it.runState) else null
            it.copy(freeTextDraft = text, freeTextPreview = preview)
        }
    }

    fun commitFreeTextDecision() {
        audio.unlockOnFirstGesture()
        val current = uiState.value
        val classification = ArabicClassifier.classify(current.freeTextDraft, current.runState)
        val altLabel = current.runState.activeCard?.optionA?.labelAr ?: TagAr.CONSERVATIVE_PLAN_FALLBACK
        audio.playCue(decisionCueFor(classification.option.severity), current.settings)
        audio.vibrateCommit(current.settings.reducedMotion)

        val prevMarketSize = current.runState.marketLog.size
        val nextRun = SimEngine.commitDecision(
            state = current.runState,
            option = classification.option,
            alternativeLabelAr = altLabel,
            wasFreeText = true,
        )
        uiState.update { it.copy(freeTextDraft = "", freeTextPreview = null, showFreeTextComposer = false) }
        commitWithPause(nextRun, prevMarketSize)
    }

    private fun commitWithPause(nextRun: RunState, prevMarketLogSize: Int) {
        val reduced = uiState.value.settings.reducedMotion
        val pauseMs = if (reduced) 0L else 280L

        if (pauseMs > 0L && !nextRun.gameOver) {
            uiState.update {
                it.copy(
                    runState = nextRun.copy(beat = LoopBeat.RESULT_PAUSE),
                    isResultPauseActive = true,
                    tabStates = withActiveProgressTabs(it.tabStates),
                )
            }
            scope.launch {
                delay(pauseMs)
                var revealedRun = nextRun
                var settingsUsed = uiState.value.settings
                uiState.update { current ->
                    revealedRun = nextRun.copy(beat = LoopBeat.RESULT_REVEALED)
                    settingsUsed = current.settings
                    current.copy(runState = revealedRun, isResultPauseActive = false)
                }
                enqueuePersistRun(revealedRun)
                playResultFeedback(revealedRun, prevMarketLogSize, settingsUsed)
                maybeEmitFatefulDecisionMoment(nextRun)
            }
        } else {
            val settingsUsed = uiState.value.settings
            uiState.update {
                it.copy(
                    runState = nextRun,
                    isResultPauseActive = false,
                    tabStates = withActiveProgressTabs(it.tabStates),
                )
            }
            enqueuePersistRun(nextRun)
            playResultFeedback(nextRun, prevMarketLogSize, settingsUsed)
            maybeEmitFatefulDecisionMoment(nextRun)
        }
    }

    private fun withActiveProgressTabs(existing: Map<AppDestination, ScreenState>): Map<AppDestination, ScreenState> =
        existing +
            (AppDestination.COMMAND to ScreenState.SUCCESS) +
            (AppDestination.COMPANY to ScreenState.SUCCESS) +
            (AppDestination.TEAM to ScreenState.SUCCESS) +
            (AppDestination.TIMELINE to ScreenState.SUCCESS) +
            (AppDestination.ANALYTICS to ScreenState.SUCCESS) +
            (AppDestination.MISSIONS to ScreenState.SUCCESS) +
            (AppDestination.HQ_STUDIO to ScreenState.SUCCESS) +
            (AppDestination.BOARDROOM to ScreenState.SUCCESS) +
            (AppDestination.PRODUCT_TECH to ScreenState.SUCCESS) +
            (AppDestination.MARKET_RIVALS to ScreenState.SUCCESS)

    private fun maybeEmitFatefulDecisionMoment(run: RunState) {
        if (run.gameOver) return
        val res = run.activeResult ?: return
        if (res.severity == Severity.CRITICAL || abs(res.numericDelta) >= 6_000) {
            val sign = if (res.numericDelta > 0) "+" else ""
            emitCinematicMoment(
                CinematicEventKind.FATEFUL_DECISION,
                TagAr.CINEMATIC_FATEFUL_TITLE,
                res.causeLineAr,
                "${res.headlineNumberLabelAr}: ${TagAr.bidiIsolate("$sign${res.numericDelta}")}",
                res.severity == Severity.CRITICAL,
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
            crisisTriggered -> audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_URGENT, settings)
            hasClaimableMission -> audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE, settings)
            else -> audio.playCue(GameAudioAndHaptics.Cue.COUNTER_STOP, settings)
        }
    }

    fun proceedAfterResult() {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        var settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.proceedAfterResult(current.runState)
            nextRun = next
            settingsUsed = current.settings
            current.copy(runState = next)
        }
        nextRun?.let { next ->
            val cue = if (next.beat == LoopBeat.CONVERSATION) {
                GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE
            } else {
                GameAudioAndHaptics.Cue.METER_TICK
            }
            audio.playCue(cue, settingsUsed)
            enqueuePersistRun(next)
        }
    }

    fun answerConversation(choice: ConversationChoice) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        var settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.answerConversation(current.runState, choice)
            nextRun = next
            settingsUsed = current.settings
            current.copy(runState = next)
        }
        nextRun?.let { next ->
            val cue = if (next.beat == LoopBeat.RECEIPT) {
                GameAudioAndHaptics.Cue.COUNTER_STOP
            } else {
                GameAudioAndHaptics.Cue.METER_TICK
            }
            audio.playCue(cue, settingsUsed)
            enqueuePersistRun(next)
        }
    }

    fun skipConversation() {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.skipConversation(current.runState)
            nextRun = next
            current.copy(runState = next)
        }
        audio.playCue(GameAudioAndHaptics.Cue.DANGER_ALERT, settingsUsed)
        audio.vibrateDanger(settingsUsed.reducedMotion)
        nextRun?.let(enqueuePersistRun)
    }

    fun stampReceipt() {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.stampReceipt(current.runState)
            nextRun = next
            current.copy(runState = next)
        }
        audio.playCue(GameAudioAndHaptics.Cue.RECEIPT_STAMP, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        nextRun?.let(enqueuePersistRun)
    }

    fun chooseInvestment(inv: InvestmentOption?) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        var settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.chooseInvestment(current.runState, inv)
            nextRun = next
            settingsUsed = current.settings
            current.copy(
                runState = next,
                showFreeTextComposer = settingsUsed.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.DECISION,
            )
        }
        val resolved = nextRun ?: return
        val cue = when {
            resolved.beat == LoopBeat.ECONOMIC_SHOCK -> GameAudioAndHaptics.Cue.NOTIFICATION_URGENT
            resolved.beat == LoopBeat.BOARD_MEETING -> GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE
            resolved.beat == LoopBeat.CHAPTER_COMPLETE -> GameAudioAndHaptics.Cue.CHAPTER_CLOSE
            inv != null -> GameAudioAndHaptics.Cue.DECISION_CALM
            else -> GameAudioAndHaptics.Cue.METER_TICK
        }
        audio.playCue(cue, settingsUsed)
        if (resolved.beat == LoopBeat.ECONOMIC_SHOCK) {
            audio.vibrateDanger(settingsUsed.reducedMotion)
        }
        enqueuePersistRun(resolved)
        if (resolved.beat == LoopBeat.CHAPTER_COMPLETE) {
            val isLegacy = resolved.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS
            emitCinematicMoment(
                CinematicEventKind.MILESTONE_ACHIEVED,
                if (isLegacy) TagAr.CINEMATIC_LEGACY_VICTORY_TITLE else TagAr.CINEMATIC_MILESTONE_TITLE,
                "اكتمل ${resolved.chapter.titleAr} بنجاح واستعداد للمرحلة المقبلة.",
                TagAr.formatCurrencyAr(resolved.cash),
                false,
            )
        }
    }

    fun resolveEdgeRescue(option: CardOption) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        var settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.resolveEdgeRescue(current.runState, option)
            nextRun = next
            settingsUsed = current.settings
            current.copy(
                runState = next,
                showFreeTextComposer = settingsUsed.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.DECISION,
            )
        }
        val resolved = nextRun ?: return
        if (resolved.beat == LoopBeat.ECONOMIC_SHOCK) {
            audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_URGENT, settingsUsed)
            audio.vibrateDanger(settingsUsed.reducedMotion)
        } else {
            audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, settingsUsed)
        }
        enqueuePersistRun(resolved)
        if (!resolved.gameOver) {
            emitCinematicMoment(
                CinematicEventKind.CRISIS_AVERTED,
                TagAr.CINEMATIC_CRISIS_AVERTED_TITLE,
                option.outcomeLineAr,
                option.effectSummaryAr,
                false,
            )
        }
    }
}
