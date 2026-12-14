package com.deathvalleyos.game.state

import com.deathvalleyos.game.i18n.TagAr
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
                showFreeTextComposer = settingsUsed.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.TICKET_QUEUE,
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
                showFreeTextComposer = settingsUsed.loopMode == LoopMode.FREE_TEXT_FIRST && next.beat == LoopBeat.TICKET_QUEUE,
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

    fun openTicket(ticketId: String? = null) = mutateShiftWithCue(GameAudioAndHaptics.Cue.CARD_SNAP) {
        SimEngine.openTicket(it, ticketId)
    }

    fun openSopBinder() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.openSopBinder(it)
    }

    fun openDeviceConsole() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.openDeviceConsole(it)
    }

    fun openRemoteDesktop() = mutateShiftWithCue(GameAudioAndHaptics.Cue.RDP_CONNECT) {
        SimEngine.openRemoteDesktop(it)
    }

    fun openAducPanel() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.openAducPanel(it)
    }

    fun openEmployeeChat() = mutateShiftWithCue(GameAudioAndHaptics.Cue.CHAT_REPLY) {
        SimEngine.openEmployeeChat(it)
    }

    fun openFirewallSiem() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.openFirewallSiem(it)
    }

    fun toggleClockPaused() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.toggleClockPaused(it)
    }

    fun cycleClockSpeed() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.cycleClockSpeed(it)
    }

    fun inspectHqNode(hostname: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.MAP_PIN_SELECT) {
        SimEngine.inspectHqNode(it, hostname)
    }

    fun inspectRoomFromMap(roomId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val withTicket = if (current.runState.activeShift?.activeTicket == null) {
                SimEngine.openTicket(current.runState, null)
            } else {
                current.runState
            }
            val next = SimEngine.inspectRoomNode(withTicket, roomId, openRemoteIfActive = true)
            nextRun = next
            current.copy(
                runState = next,
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = CommandSurfaceMode.ACTIVE_BEAT,
            )
        }
        audio.playCue(GameAudioAndHaptics.Cue.RDP_CONNECT, settingsUsed)
        nextRun?.let(enqueuePersistRun)
    }

    fun dismissWalkthrough() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.dismissWalkthrough(it)
    }

    fun delegateTicket(ticketId: String, personId: String) {
        audio.unlockOnFirstGesture()
        val prevMarketSize = uiState.value.runState.marketLog.size
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.delegateTicket(current.runState, ticketId, personId)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = withActiveProgressTabs(current.tabStates),
            )
        }
        val resolved = nextRun ?: return
        if (resolved.beat == LoopBeat.RESULT_REVEALED || resolved.gameOver) {
            playResultFeedback(resolved, prevMarketSize, settingsUsed)
        } else {
            audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, settingsUsed)
        }
        enqueuePersistRun(resolved)
    }

    fun runAutomationRunbook() = mutateShiftWithCue(GameAudioAndHaptics.Cue.DECISION_CALM) {
        SimEngine.runAutomationRunbook(it)
    }

    fun tickWorkdayClockIfActive() {
        val current = uiState.value
        val shift = current.runState.activeShift ?: return
        if (current.activeDestination != AppDestination.COMMAND ||
            current.commandSurfaceMode != CommandSurfaceMode.ACTIVE_BEAT ||
            current.runState.gameOver ||
            shift.clockPaused
        ) {
            return
        }
        val prevSla = shift.slaSecondsRemaining
        var nextSla = prevSla
        var escalatedRun: RunState? = null
        uiState.update { state ->
            val ticked = SimEngine.tickWorkdayClock(state.runState, elapsedSteps = 1)
            val tickedShift = ticked.activeShift
            nextSla = tickedShift?.slaSecondsRemaining ?: prevSla
            val didEscalate = prevSla > 0 && nextSla == 0 && tickedShift != null
            val finalRun = if (didEscalate && state.settings.autoPauseOnEscalation) {
                ticked.copy(activeShift = tickedShift!!.copy(clockPaused = true))
            } else {
                ticked
            }
            if (didEscalate) escalatedRun = finalRun
            state.copy(runState = finalRun)
        }
        if (prevSla > 60 && nextSla in 1..60) {
            audio.playCue(GameAudioAndHaptics.Cue.SLA_TICK_WARNING, current.settings)
        }
        escalatedRun?.let { escalated ->
            audio.playCue(GameAudioAndHaptics.Cue.DANGER_ALERT, current.settings)
            audio.vibrateDanger(current.settings.reducedMotion)
            emitCinematicMoment(
                CinematicEventKind.FATEFUL_DECISION,
                "تصعيد إداري فوري",
                escalated.activeShift?.activeSlaEscalationBannerAr ?: "انتهت مهلة الخدمة مع بقاء التذكرة مفتوحة.",
                "${TagAr.bidiIsolate("-3")} سمعة",
                true,
            )
            enqueuePersistRun(escalated)
        }
    }

    fun rdpToggleVpn() = mutateShiftWithCue(GameAudioAndHaptics.Cue.RDP_CONNECT) {
        SimEngine.rdpToggleVpn(it)
    }

    fun rdpFixDnsAndClearProxy() = mutateShiftWithCue(GameAudioAndHaptics.Cue.RDP_CONNECT) {
        SimEngine.rdpFixDnsAndClearProxy(it)
    }

    fun rdpKillRogueProcess() = mutateShiftWithCue(GameAudioAndHaptics.Cue.DECISION_CALM) {
        SimEngine.rdpKillRogueProcess(it)
    }

    fun rdpClearPrintJob(jobId: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.METER_TICK) {
        SimEngine.rdpClearPrintJob(it, jobId)
    }

    fun rdpQuarantineSuspiciousEmail() = mutateShiftWithCue(GameAudioAndHaptics.Cue.DECISION_STRAIN) {
        SimEngine.rdpQuarantineSuspiciousEmail(it)
    }

    fun rdpToggleService(serviceName: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.METER_TICK) {
        SimEngine.rdpToggleService(it, serviceName)
    }

    fun aducToggleEnabled(username: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.ADUC_MUTATION) {
        SimEngine.aducToggleEnabled(it, username)
    }

    fun aducUnlockUser(username: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.ADUC_MUTATION) {
        SimEngine.aducUnlockUser(it, username)
    }

    fun aducResetPassword(username: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.ADUC_MUTATION) {
        SimEngine.aducResetPassword(it, username)
    }

    fun aducToggleMfa(username: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.ADUC_MUTATION) {
        SimEngine.aducToggleMfa(it, username)
    }

    fun aducToggleMailForward(username: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.ADUC_MUTATION) {
        SimEngine.aducToggleMailForward(it, username)
    }

    fun aducToggleGroup(username: String, group: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.ADUC_MUTATION) {
        SimEngine.aducToggleGroup(it, username, group)
    }

    fun askEmployeeChatQuestion(topicId: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.CHAT_REPLY) {
        SimEngine.askEmployeeChatQuestion(it, topicId)
    }

    fun toggleFirewallRule(ruleId: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.ADUC_MUTATION) {
        SimEngine.toggleFirewallRule(it, ruleId)
    }

    fun blockSuspiciousIp(ip: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.DECISION_STRAIN) {
        SimEngine.blockSuspiciousIp(it, ip)
    }

    fun containSiemEntry(entryId: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.DECISION_CALM) {
        SimEngine.containSiemEntry(it, entryId)
    }

    fun restoreUpstreamNode(targetHostname: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.RDP_CONNECT) {
        SimEngine.restoreUpstreamNode(it, targetHostname)
    }

    fun advanceTicketStage() = mutateShiftWithCue(GameAudioAndHaptics.Cue.CARD_SNAP) {
        SimEngine.advanceTicketStage(it)
    }

    fun returnToTicketSheet() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.returnToTicketSheet(it)
    }

    fun openResolveNote() = mutateShiftWithCue(GameAudioAndHaptics.Cue.UI_TAP) {
        SimEngine.openResolveNote(it)
    }

    fun executeConsoleCommand(command: String) = mutateShiftWithCue(GameAudioAndHaptics.Cue.METER_TICK) {
        SimEngine.executeConsoleCommand(it, command)
    }

    fun updateResolveNoteDraft(draft: com.deathvalleyos.game.sim.ResolveNoteDraft) {
        uiState.update { current ->
            current.copy(runState = SimEngine.updateResolveNoteDraft(current.runState, draft))
        }
    }

    fun refuseAndEscalateTicket() = mutateShiftWithCue(GameAudioAndHaptics.Cue.DECISION_STRAIN) {
        SimEngine.prepareRefusalAndEscalate(it)
    }

    fun submitTicketResolution() {
        audio.unlockOnFirstGesture()
        var gradedRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.submitTicketResolution(current.runState)
            gradedRun = next
            current.copy(
                runState = next,
                tabStates = withActiveProgressTabs(current.tabStates),
            )
        }
        val resolved = gradedRun ?: return
        val grade = resolved.activeShift?.completedGrades?.lastOrNull()
        val cue = when {
            grade?.forbiddenTripped == true || (grade?.totalScore ?: 100) < 60 -> GameAudioAndHaptics.Cue.DECISION_CRITICAL
            (grade?.totalScore ?: 0) >= 85 -> GameAudioAndHaptics.Cue.DECISION_CALM
            else -> GameAudioAndHaptics.Cue.DECISION_STRAIN
        }
        audio.playCue(cue, settingsUsed)
        enqueuePersistRun(resolved)
    }

    fun advanceAfterTicketGrade() {
        audio.unlockOnFirstGesture()
        val prevMarketSize = uiState.value.runState.marketLog.size
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.advanceAfterTicketGrade(current.runState)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = withActiveProgressTabs(current.tabStates),
            )
        }
        val resolved = nextRun ?: return
        if (resolved.beat == LoopBeat.RESULT_REVEALED || resolved.gameOver) {
            playResultFeedback(resolved, prevMarketSize, settingsUsed)
        } else {
            audio.playCue(GameAudioAndHaptics.Cue.WORKDAY_END, settingsUsed)
        }
        enqueuePersistRun(resolved)
    }

    private fun mutateShiftWithCue(
        cue: GameAudioAndHaptics.Cue,
        transform: (RunState) -> RunState,
    ) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = transform(current.runState)
            nextRun = next
            current.copy(runState = next)
        }
        audio.playCue(cue, settingsUsed)
        nextRun?.let(enqueuePersistRun)
    }
}
