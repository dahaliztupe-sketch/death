package com.deathvalleyos.game.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.CampaignDifficulty
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.ConversationChoice
import com.deathvalleyos.game.sim.EconomicShockOption
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.InvestmentOption
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.ProductSprintType
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel @JvmOverloads constructor(
    application: Application,
    val currentUserId: String = "",
) : AndroidViewModel(application) {

    private val storage = GameStorageManager(application.filesDir)
    private val audio = GameAudioAndHaptics(application)
    private val cloudGateway = com.deathvalleyos.game.cloud.AuthGateRegistry.cloudGateway(application)
    private var nextCinematicId = 1L

    private val initialBundle = storage.loadInitialBundle(application)
    private val _uiState = MutableStateFlow(initialBundle.uiState.copy(currentUserId = currentUserId))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val cloudSync = CloudSyncCoordinator(
        uid = currentUserId,
        scope = viewModelScope,
        storage = storage,
        cloud = cloudGateway,
        uiState = _uiState,
    )

    private val settingsController = GameSettingsController(
        application = application,
        storage = storage,
        audio = audio,
        uiState = _uiState,
        enqueuePersistSettings = ::enqueuePersistSettings,
        enqueuePersistRun = ::enqueuePersistRun,
    )

    private val strategicActions = GameStrategicActions(
        audio = audio,
        uiState = _uiState,
        enqueuePersistRun = ::enqueuePersistRun,
        decisionCueFor = ::decisionCueFor,
        emitCinematicMoment = ::emitCinematicMoment,
    )

    private val teamProductActions = GameTeamProductActions(
        audio = audio,
        uiState = _uiState,
        enqueuePersistRun = ::enqueuePersistRun,
        emitCinematicMoment = ::emitCinematicMoment,
    )

    private val loopController = GameLoopController(
        scope = viewModelScope,
        audio = audio,
        uiState = _uiState,
        enqueuePersistRun = ::enqueuePersistRun,
        decisionCueFor = ::decisionCueFor,
        emitCinematicMoment = ::emitCinematicMoment,
    )

    init {
        cloudSync.startIfAuthenticated()
        if (initialBundle.shouldPersistFreshRun) {
            enqueuePersistRun(initialBundle.uiState.runState)
        }
        viewModelScope.launch {
            while (true) {
                delay(1_200L)
                loopController.tickWorkdayClockIfActive()
            }
        }
    }

    fun dismissCinematicMoment() {
        _uiState.update { it.copy(activeCinematicMoment = null) }
    }

    fun dismissMigrationNotice() {
        _uiState.update { it.copy(migrationNoticeAr = null) }
    }

    fun dismissCloudSyncNotice() {
        _uiState.update { it.copy(cloudSyncNoticeAr = null) }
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

    private fun enqueuePersistRun(state: RunState) {
        viewModelScope.launch {
            val activeSlot = _uiState.value.activeSlotId
            val result = storage.persistRun(state, activeSlot)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        tabStates = it.tabStates + (it.activeDestination to ScreenState.ERROR),
                        storageErrorMessageAr = TagAr.STORAGE_SAVE_FAILED,
                    )
                }
                return@launch
            }
            val currentArchive = _uiState.value.archive
            val updatedArchive = storage.computeTerminalArchiveUpdate(state, currentArchive)
            if (updatedArchive != null) {
                storage.persistArchive(updatedArchive)
                _uiState.update {
                    it.copy(
                        archive = updatedArchive,
                        tabStates = it.tabStates +
                            (AppDestination.ARCHIVE to ScreenState.SUCCESS) +
                            (AppDestination.HALL_OF_FAME to ScreenState.SUCCESS),
                    )
                }
            }
            cloudSync.onRunPersisted(state, updatedArchive)
        }
    }

    private fun enqueuePersistSettings(settings: SettingsState) {
        viewModelScope.launch {
            val result = storage.persistSettings(settings)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(storageErrorMessageAr = TagAr.STORAGE_SAVE_FAILED)
                }
            }
        }
    }

    fun startFirstRun() {
        audio.unlockOnFirstGesture()
        var savedRun: RunState? = null
        var settingsUsed = _uiState.value.settings
        _uiState.update { current ->
            val fresh = current.runState
            savedRun = fresh
            settingsUsed = current.settings
            current.copy(
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = CommandSurfaceMode.ACTIVE_BEAT,
                tabStates = defaultTabStates(
                    firstRun = false,
                    hasDecisions = fresh.decisionLog.isNotEmpty(),
                    hasArchive = current.archive.entries.isNotEmpty(),
                ),
                storageErrorMessageAr = null,
            )
        }
        audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, settingsUsed)
        savedRun?.let(::enqueuePersistRun)
    }

    fun selectDestination(dest: AppDestination) {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
        _uiState.update { current ->
            val isEnteringSubFlow = dest == AppDestination.CAMPAIGN_SETUP || dest == AppDestination.GUIDE
            val wasInSubFlow = current.activeDestination == AppDestination.CAMPAIGN_SETUP ||
                current.activeDestination == AppDestination.GUIDE
            val returnDest = if (isEnteringSubFlow && !wasInSubFlow) {
                current.activeDestination
            } else {
                current.returnDestinationAfterSubFlow
            }
            val returnSurface = if (isEnteringSubFlow && !wasInSubFlow) {
                current.commandSurfaceMode
            } else {
                current.returnCommandSurfaceAfterSubFlow
            }
            current.copy(
                activeDestination = dest,
                commandSurfaceMode = if (dest == AppDestination.COMMAND) CommandSurfaceMode.ACTIVE_BEAT else current.commandSurfaceMode,
                returnDestinationAfterSubFlow = returnDest,
                returnCommandSurfaceAfterSubFlow = returnSurface,
            )
        }
        if (dest == AppDestination.LEADERBOARD) {
            cloudSync.observeLeaderboard(_uiState.value.leaderboardOrderByWave)
        } else if (dest == AppDestination.SAVE_SLOTS) {
            cloudSync.refreshSlotMetas()
        }
    }

    fun navigateBackFromSubFlow() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
        _uiState.update { current ->
            val targetDest = if (
                current.returnDestinationAfterSubFlow == AppDestination.CAMPAIGN_SETUP ||
                current.returnDestinationAfterSubFlow == AppDestination.GUIDE
            ) {
                AppDestination.COMMAND
            } else {
                current.returnDestinationAfterSubFlow
            }
            current.copy(
                activeDestination = targetDest,
                commandSurfaceMode = if (targetDest == AppDestination.COMMAND) {
                    current.returnCommandSurfaceAfterSubFlow
                } else {
                    current.commandSurfaceMode
                },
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

    /**
     * The bottom medallion is labelled as opening the hub, and the hub has its own close control,
     * so opening must not depend on the current mode: toggling it shut left the tiles unreachable.
     */
    fun openDepartmentHub() {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, _uiState.value.settings)
        _uiState.update { current ->
            current.copy(
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = CommandSurfaceMode.DEPARTMENT_HUB,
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

    fun openTicket(ticketId: String? = null) = loopController.openTicket(ticketId)
    fun openSopBinder() = loopController.openSopBinder()
    fun openDeviceConsole() = loopController.openDeviceConsole()
    fun openRemoteDesktop() = loopController.openRemoteDesktop()
    fun openAducPanel() = loopController.openAducPanel()
    fun openEmployeeChat() = loopController.openEmployeeChat()
    fun openFirewallSiem() = loopController.openFirewallSiem()
    fun toggleClockPaused() = loopController.toggleClockPaused()
    fun cycleClockSpeed() = loopController.cycleClockSpeed()
    fun rdpToggleVpn() = loopController.rdpToggleVpn()
    fun rdpFixDnsAndClearProxy() = loopController.rdpFixDnsAndClearProxy()
    fun rdpKillRogueProcess() = loopController.rdpKillRogueProcess()
    fun rdpClearPrintJob(jobId: String) = loopController.rdpClearPrintJob(jobId)
    fun rdpQuarantineSuspiciousEmail() = loopController.rdpQuarantineSuspiciousEmail()
    fun rdpToggleService(serviceName: String) = loopController.rdpToggleService(serviceName)
    fun aducToggleEnabled(username: String) = loopController.aducToggleEnabled(username)
    fun aducUnlockUser(username: String) = loopController.aducUnlockUser(username)
    fun aducResetPassword(username: String) = loopController.aducResetPassword(username)
    fun aducToggleMfa(username: String) = loopController.aducToggleMfa(username)
    fun aducToggleMailForward(username: String) = loopController.aducToggleMailForward(username)
    fun aducToggleGroup(username: String, group: String) = loopController.aducToggleGroup(username, group)
    fun askEmployeeChatQuestion(topicId: String) = loopController.askEmployeeChatQuestion(topicId)
    fun toggleFirewallRule(ruleId: String) = loopController.toggleFirewallRule(ruleId)
    fun blockSuspiciousIp(ip: String) = loopController.blockSuspiciousIp(ip)
    fun containSiemEntry(entryId: String) = loopController.containSiemEntry(entryId)
    fun restoreUpstreamNode(targetHostname: String) = loopController.restoreUpstreamNode(targetHostname)
    fun toggleIsolateRoom(roomId: String) = loopController.toggleIsolateRoom(roomId)
    fun advanceTicketStage() = loopController.advanceTicketStage()
    fun returnToTicketSheet() = loopController.returnToTicketSheet()
    fun openResolveNote() = loopController.openResolveNote()
    fun executeConsoleCommand(command: String) = loopController.executeConsoleCommand(command)
    fun updateResolveNoteDraft(draft: com.deathvalleyos.game.sim.ResolveNoteDraft) =
        loopController.updateResolveNoteDraft(draft)
    fun inspectHqNode(hostname: String) = loopController.inspectHqNode(hostname)
    fun inspectRoomFromMap(roomId: String) = loopController.inspectRoomFromMap(roomId)
    fun dismissWalkthrough() = loopController.dismissWalkthrough()
    fun delegateTicket(ticketId: String, personId: String) = loopController.delegateTicket(ticketId, personId)
    fun runAutomationRunbook() = loopController.runAutomationRunbook()
    fun refuseAndEscalateTicket() = loopController.refuseAndEscalateTicket()
    fun submitTicketResolution() = loopController.submitTicketResolution()
    fun advanceAfterTicketGrade() = loopController.advanceAfterTicketGrade()
    fun proceedAfterResult() = loopController.proceedAfterResult()
    fun answerConversation(choice: ConversationChoice) = loopController.answerConversation(choice)
    fun skipConversation() = loopController.skipConversation()
    fun stampReceipt() = loopController.stampReceipt()
    fun chooseInvestment(inv: InvestmentOption?) = loopController.chooseInvestment(inv)
    fun resolveEdgeRescue(option: CardOption) = loopController.resolveEdgeRescue(option)

    fun resolveEconomicShock(option: EconomicShockOption) = strategicActions.resolveEconomicShock(option)
    fun negotiateBoardProposal(stance: NegotiationStance, quarterNumber: Int? = null) =
        strategicActions.negotiateBoardProposal(stance, quarterNumber)
    fun updateFounderCustomization(custom: FounderCustomization) = strategicActions.updateFounderCustomization(custom)
    fun selectOfficeTheme(theme: OfficeTheme) = strategicActions.selectOfficeTheme(theme)
    fun selectOfficeDecorStyle(style: OfficeDecorStyle) = strategicActions.selectOfficeDecorStyle(style)
    fun selectOfficeLighting(preset: OfficeLightingPreset) = strategicActions.selectOfficeLighting(preset)
    fun installOfficeUpgrade(upgradeId: String) = strategicActions.installOfficeUpgrade(upgradeId)
    fun executeRivalCounterMove(moveType: RivalCounterMoveType) = strategicActions.executeRivalCounterMove(moveType)
    fun selectStrategicLocation(locationId: String) = strategicActions.selectStrategicLocation(locationId)
    fun expandToStrategicLocation(locationId: String) = strategicActions.expandToStrategicLocation(locationId)
    fun claimMission(missionId: String) = strategicActions.claimMission(missionId)
    fun signContract(contractId: String) = strategicActions.signContract(contractId)
    fun cancelContract(contractId: String) = strategicActions.cancelContract(contractId)
    fun buySecurityGear(gearId: String) = strategicActions.buySecurityGear(gearId)

    fun fulfillPromise(personId: String, promiseTitle: String) =
        teamProductActions.fulfillPromise(personId, promiseTitle)
    fun holdTeamCheckIn(personId: String) = teamProductActions.holdTeamCheckIn(personId)
    fun runProductSprint(sprintType: ProductSprintType) = teamProductActions.runProductSprint(sprintType)
    fun hireSpecialist(candidateId: String) = teamProductActions.hireSpecialist(candidateId)
    fun trainSpecialist(personId: String) = teamProductActions.trainSpecialist(personId)
    fun assignSpecialistToRoom(personId: String, roomId: String) = teamProductActions.assignSpecialistToRoom(personId, roomId)
    fun toggleRestSpecialist(personId: String) = teamProductActions.toggleRestSpecialist(personId)
    fun resolveTeamRequest(chooseOptionA: Boolean) = teamProductActions.resolveTeamRequest(chooseOptionA)

    fun suggestedRandomSeed(): String = "بذرة-${(101..999).random()}"

    fun continueToNextChapter() {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = _uiState.value.settings
        _uiState.update { current ->
            val next = SimEngine.continueToNextChapter(current.runState)
            nextRun = next
            current.copy(
                runState = next,
                shareCardNoticeAr = null,
            )
        }
        audio.playCue(GameAudioAndHaptics.Cue.CARD_SNAP, settingsUsed)
        nextRun?.let(::enqueuePersistRun)
    }

    fun retryChapter() {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        _uiState.update { current ->
            val next = SimEngine.retryChapterStart(current.runState)
            nextRun = next
            current.copy(
                runState = next,
                shareCardNoticeAr = null,
            )
        }
        nextRun?.let(::enqueuePersistRun)
    }

    fun enterEndlessNocMode() {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = _uiState.value.settings
        _uiState.update { current ->
            val next = SimEngine.enterEndlessNocMode(current.runState)
            nextRun = next
            current.copy(
                runState = next,
                activeDestination = AppDestination.COMMAND,
                commandSurfaceMode = CommandSurfaceMode.ACTIVE_BEAT,
                shareCardNoticeAr = null,
            )
        }
        audio.playCue(GameAudioAndHaptics.Cue.CARD_SNAP, settingsUsed)
        nextRun?.let(::enqueuePersistRun)
    }

    fun startFreshCampaign(
        seedCode: String = "بذرة-01",
        switchToCommand: Boolean = true,
        difficulty: CampaignDifficulty = CampaignDifficulty.STANDARD,
        campaignMode: CampaignMode = CampaignMode.STORY,
        targetSlotId: String = _uiState.value.activeSlotId,
    ) {
        val cleanSeed = seedCode.trim().ifBlank { "بذرة-01" }
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        _uiState.update { current ->
            val baseNext = SimEngine.createNewRun(
                seedCode = cleanSeed,
                difficulty = difficulty,
                campaignMode = campaignMode,
            )
            val profile = current.userProfile
            val next = if (profile != null) {
                baseNext.copy(
                    founderCustomization = baseNext.founderCustomization.copy(
                        displayNameAr = profile.displayNameAr,
                    )
                )
            } else baseNext
            nextRun = next
            current.copy(
                runState = next,
                activeSlotId = targetSlotId,
                activeDestination = if (switchToCommand) AppDestination.COMMAND else current.activeDestination,
                commandSurfaceMode = if (switchToCommand) CommandSurfaceMode.ACTIVE_BEAT else current.commandSurfaceMode,
                tabStates = defaultTabStates(
                    firstRun = false,
                    hasDecisions = false,
                    hasArchive = current.archive.entries.isNotEmpty(),
                ),
                shareCardNoticeAr = null,
                migrationNoticeAr = null,
            )
        }
        nextRun?.let(::enqueuePersistRun)
    }

    fun submitOnboardingProfile(
        displayNameAr: String,
        companyNameAr: String,
        emblem: com.deathvalleyos.game.cloud.FounderEmblem,
        specialization: com.deathvalleyos.game.cloud.FounderSpecialization,
    ) = cloudSync.submitOnboardingProfile(displayNameAr, companyNameAr, emblem, specialization)

    fun retryCloudProfileSync() = cloudSync.startIfAuthenticated()

    fun resolveMerge(choice: com.deathvalleyos.game.cloud.MergeChoice) = cloudSync.resolveMerge(choice)
    fun switchSaveSlot(slotId: String) {
        cloudSync.switchToSlot(slotId) { loadedRun ->
            _uiState.update { current ->
                current.copy(
                    runState = loadedRun,
                    tabStates = defaultTabStates(
                        firstRun = false,
                        hasDecisions = loadedRun.decisionLog.isNotEmpty(),
                        hasArchive = current.archive.entries.isNotEmpty(),
                    ),
                )
            }
        }
    }

    fun syncSlotNow(slotId: String) = cloudSync.syncSlotNow(slotId)
    fun deleteSaveSlot(slotId: String) = cloudSync.deleteSlot(slotId)
    fun observeLeaderboard(orderByWave: Boolean) = cloudSync.observeLeaderboard(orderByWave)
    fun updateProfileMetadata(
        displayNameAr: String,
        companyNameAr: String,
        emblem: com.deathvalleyos.game.cloud.FounderEmblem,
        specialization: com.deathvalleyos.game.cloud.FounderSpecialization,
    ) = cloudSync.updateProfileMetadata(displayNameAr, companyNameAr, emblem, specialization)

    fun markLiveChecksExpandedOnce() {
        _uiState.update { it.copy(liveChecksExpandedOnce = true) }
    }

    fun skipFirstShiftTutorial() {
        _uiState.update { it.copy(tutorialDismissedInSession = true) }
        cloudSync.markTutorialCompleted(true)
    }

    fun replayFirstShiftTutorial() {
        _uiState.update { it.copy(tutorialDismissedInSession = false, liveChecksExpandedOnce = false) }
        cloudSync.markTutorialCompleted(false)
        selectDestination(AppDestination.COMMAND)
    }

    fun setThemeMode(mode: ThemeMode) = settingsController.setThemeMode(mode)
    fun setReducedMotion(enabled: Boolean) = settingsController.setReducedMotion(enabled)
    fun setSoundMuted(muted: Boolean) = settingsController.setSoundMuted(muted)
    fun setSfxDecisionsEnabled(enabled: Boolean) = settingsController.setSfxDecisionsEnabled(enabled)
    fun setSfxEventsEnabled(enabled: Boolean) = settingsController.setSfxEventsEnabled(enabled)
    fun setSfxNotificationsEnabled(enabled: Boolean) = settingsController.setSfxNotificationsEnabled(enabled)
    fun previewSoundCue(cue: GameAudioAndHaptics.Cue) = settingsController.previewSoundCue(cue)
    fun setAutoPauseOnEscalation(enabled: Boolean) = settingsController.setAutoPauseOnEscalation(enabled)

    fun setPreviewScreenState(dest: AppDestination, state: ScreenState) {
        _uiState.update { it.copy(tabStates = it.tabStates + (dest to state)) }
    }

    fun retryStorageRecovery() {
        var runToPersist: RunState? = null
        _uiState.update {
            runToPersist = it.runState
            it.copy(
                tabStates = it.tabStates + (it.activeDestination to ScreenState.SUCCESS),
                storageErrorMessageAr = null,
            )
        }
        runToPersist?.let(::enqueuePersistRun)
    }

    fun exportLocalSessionLog() {
        val json = SaveCodec.encodeRun(_uiState.value.runState)
        _uiState.update { it.copy(exportedSessionLog = json) }
    }

    fun markShareCardPrepared() {
        _uiState.update { it.copy(shareCardNoticeAr = TagAr.SHARE_CARD_COPIED) }
    }

    fun lastPlayedCueForTest(): GameAudioAndHaptics.Cue? = audio.lastPlayedCue
    fun playedCueHistoryForTest(): List<GameAudioAndHaptics.Cue> = audio.playedCueSnapshot()

    override fun onCleared() {
        super.onCleared()
        cloudSync.dispose()
        audio.release()
    }

    companion object {
        fun factory(application: Application, currentUserId: String = ""): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(application, currentUserId) as T
                }
            }
    }
}
