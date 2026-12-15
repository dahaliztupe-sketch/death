package com.deathvalleyos.game.ui

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.GameViewModel
import com.deathvalleyos.game.ui.account.CareerProfileScreen
import com.deathvalleyos.game.ui.account.GlobalLeaderboardScreen
import com.deathvalleyos.game.ui.account.SaveSlotsScreen

@Composable
internal fun DeathValleyDestinationContent(
    dest: AppDestination,
    uiState: GameUiState,
    isWide: Boolean,
    gameViewModel: GameViewModel,
    context: Context,
    onSignOut: () -> Unit = {},
) {
    when (dest) {
        AppDestination.COMMAND -> CommandScreen(
            uiState = uiState,
            isWide = isWide,
            onStartFirstRun = gameViewModel::startFirstRun,
            onRetryError = gameViewModel::retryStorageRecovery,
            onOpenTicket = gameViewModel::openTicket,
            onOpenSopBinder = gameViewModel::openSopBinder,
            onOpenDeviceConsole = gameViewModel::openDeviceConsole,
            onReturnToTicketSheet = gameViewModel::returnToTicketSheet,
            onOpenResolveNote = gameViewModel::openResolveNote,
            onExecuteConsoleCommand = gameViewModel::executeConsoleCommand,
            onUpdateResolveNoteDraft = gameViewModel::updateResolveNoteDraft,
            onRefuseAndEscalate = gameViewModel::refuseAndEscalateTicket,
            onSubmitTicketResolution = gameViewModel::submitTicketResolution,
            onAdvanceAfterGrade = gameViewModel::advanceAfterTicketGrade,
            onContinueAfterResult = gameViewModel::proceedAfterResult,
            onAnswerConversation = gameViewModel::answerConversation,
            onSkipConversation = gameViewModel::skipConversation,
            onStampReceipt = gameViewModel::stampReceipt,
            onChooseInvestment = gameViewModel::chooseInvestment,
            onResolveEdgeRescue = gameViewModel::resolveEdgeRescue,
            onResolveEconomicShock = gameViewModel::resolveEconomicShock,
            onNegotiateBoard = { stance -> gameViewModel.negotiateBoardProposal(stance) },
            onShareCard = {
                val shareText = SimEngine.buildShareCardText(uiState.runState)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "${TagAr.APP_TITLE} — ${TagAr.SHARE_CARD_TITLE}")
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(sendIntent, TagAr.SHARE_CARD_CTA))
                }
                gameViewModel.markShareCardPrepared()
            },
            onContinueNextChapter = gameViewModel::continueToNextChapter,
            onRetryChapter = gameViewModel::retryChapter,
            onNewRun = { gameViewModel.selectDestination(AppDestination.CAMPAIGN_SETUP) },
            onSelectDestination = gameViewModel::selectDestination,
            onOpenDecision = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT) },
            onOpenHallOfFame = { gameViewModel.selectDestination(AppDestination.HALL_OF_FAME) },
            onOpenRemoteDesktop = gameViewModel::openRemoteDesktop,
            onOpenAducPanel = gameViewModel::openAducPanel,
            onOpenEmployeeChat = gameViewModel::openEmployeeChat,
            onRdpToggleVpn = gameViewModel::rdpToggleVpn,
            onRdpFixDnsAndProxy = gameViewModel::rdpFixDnsAndClearProxy,
            onRdpKillRogueProcess = gameViewModel::rdpKillRogueProcess,
            onRdpClearPrintJob = gameViewModel::rdpClearPrintJob,
            onRdpQuarantineMail = gameViewModel::rdpQuarantineSuspiciousEmail,
            onRdpToggleService = gameViewModel::rdpToggleService,
            onAducToggleEnabled = gameViewModel::aducToggleEnabled,
            onAducUnlockUser = gameViewModel::aducUnlockUser,
            onAducResetPassword = gameViewModel::aducResetPassword,
            onAducToggleMfa = gameViewModel::aducToggleMfa,
            onAducToggleMailForward = gameViewModel::aducToggleMailForward,
            onAducToggleGroup = gameViewModel::aducToggleGroup,
            onAskEmployeeChat = gameViewModel::askEmployeeChatQuestion,
            onInspectHqNode = gameViewModel::inspectHqNode,
            onDismissWalkthrough = gameViewModel::dismissWalkthrough,
            onDelegateTicket = gameViewModel::delegateTicket,
            onRunAutomation = gameViewModel::runAutomationRunbook,
            onOpenFirewallSiem = gameViewModel::openFirewallSiem,
            onToggleFirewallRule = gameViewModel::toggleFirewallRule,
            onBlockSuspiciousIp = gameViewModel::blockSuspiciousIp,
            onContainSiemEntry = gameViewModel::containSiemEntry,
            onRestoreUpstreamNode = gameViewModel::restoreUpstreamNode,
            onAdvanceTicketStage = gameViewModel::advanceTicketStage,
            onInspectRoomFromMap = gameViewModel::inspectRoomFromMap,
            onToggleIsolateRoom = gameViewModel::toggleIsolateRoom,
            onEnterEndlessNoc = gameViewModel::enterEndlessNocMode,
            onLiveChecksExpanded = gameViewModel::markLiveChecksExpandedOnce,
            onSkipFirstShiftTutorial = gameViewModel::skipFirstShiftTutorial,
        )
        AppDestination.COMPANY -> CompanyScreen(
            uiState = uiState,
            onRetryError = gameViewModel::retryStorageRecovery,
            onExecuteRivalCounterMove = gameViewModel::executeRivalCounterMove,
            onOpenExpansionMap = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.MAP_ONLY) },
            onOpenAnalytics = { gameViewModel.selectDestination(AppDestination.ANALYTICS) },
            onOpenMissions = { gameViewModel.selectDestination(AppDestination.MISSIONS) },
            onOpenHqStudio = { gameViewModel.selectDestination(AppDestination.HQ_STUDIO) },
            onOpenBoardroom = { gameViewModel.selectDestination(AppDestination.BOARDROOM) },
            onOpenHallOfFame = { gameViewModel.selectDestination(AppDestination.HALL_OF_FAME) },
            onOpenProductTech = { gameViewModel.selectDestination(AppDestination.PRODUCT_TECH) },
            onOpenMarketRivals = { gameViewModel.selectDestination(AppDestination.MARKET_RIVALS) },
            onOpenContractsGear = { gameViewModel.selectDestination(AppDestination.CONTRACTS_GEAR) },
        )
        AppDestination.TEAM -> TeamScreen(
            uiState = uiState,
            onFulfillPromise = gameViewModel::fulfillPromise,
            onHoldCheckIn = gameViewModel::holdTeamCheckIn,
            onHireSpecialist = gameViewModel::hireSpecialist,
            onTrainSpecialist = gameViewModel::trainSpecialist,
            onAssignRoom = gameViewModel::assignSpecialistToRoom,
            onToggleRest = gameViewModel::toggleRestSpecialist,
            onResolveTeamRequest = gameViewModel::resolveTeamRequest,
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.TIMELINE -> TimelineScreen(
            uiState = uiState,
            onSelectSubDestination = gameViewModel::selectDestination,
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.ARCHIVE -> ArchiveScreen(
            uiState = uiState,
            onSelectSubDestination = gameViewModel::selectDestination,
            onReplaySeed = { seed -> gameViewModel.startFreshCampaign(seedCode = seed, switchToCommand = true) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.ANALYTICS -> AnalyticsScreen(
            uiState = uiState,
            onOpenMissions = { gameViewModel.selectDestination(AppDestination.MISSIONS) },
            onBackToCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.MISSIONS -> MissionsScreen(
            uiState = uiState,
            onClaimMission = gameViewModel::claimMission,
            onOpenAnalytics = { gameViewModel.selectDestination(AppDestination.ANALYTICS) },
            onBackToCommand = { gameViewModel.selectDestination(AppDestination.COMMAND) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.HQ_STUDIO -> HqStudioScreen(
            uiState = uiState,
            isWide = isWide,
            onUpdateFounder = gameViewModel::updateFounderCustomization,
            onSelectOfficeTheme = gameViewModel::selectOfficeTheme,
            onSelectOfficeDecorStyle = gameViewModel::selectOfficeDecorStyle,
            onSelectOfficeLighting = gameViewModel::selectOfficeLighting,
            onInstallUpgrade = gameViewModel::installOfficeUpgrade,
            onBackToCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.BOARDROOM -> BoardroomScreen(
            uiState = uiState,
            isWide = isWide,
            onNegotiateProposal = gameViewModel::negotiateBoardProposal,
            onBackToCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.HALL_OF_FAME -> HallOfFameScreen(
            uiState = uiState,
            isWide = isWide,
            onReplaySeed = { seed -> gameViewModel.startFreshCampaign(seedCode = seed, switchToCommand = true) },
            onOpenHqStudio = { gameViewModel.selectDestination(AppDestination.HQ_STUDIO) },
            onBackToCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
            onRetryError = gameViewModel::retryStorageRecovery,
            onOpenLeaderboard = { gameViewModel.selectDestination(AppDestination.LEADERBOARD) },
            onOpenCareerProfile = { gameViewModel.selectDestination(AppDestination.CAREER_PROFILE) },
        )
        AppDestination.PRODUCT_TECH -> ProductAndTechScreen(
            uiState = uiState,
            onRunSprint = gameViewModel::runProductSprint,
            onOpenTeam = { gameViewModel.selectDestination(AppDestination.TEAM) },
            onBackToCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.MARKET_RIVALS -> MarketAndRivalsScreen(
            uiState = uiState,
            onExecuteRivalCounterMove = gameViewModel::executeRivalCounterMove,
            onOpenExpansionMap = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.MAP_ONLY) },
            onBackToCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.CONTRACTS_GEAR -> ContractsAndGearScreen(
            uiState = uiState,
            onSignContract = gameViewModel::signContract,
            onCancelContract = gameViewModel::cancelContract,
            onBuySecurityGear = gameViewModel::buySecurityGear,
            onBackToCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
            onRetryError = gameViewModel::retryStorageRecovery,
        )
        AppDestination.CAMPAIGN_SETUP -> CampaignSetupScreen(
            uiState = uiState,
            suggestedRandomSeed = gameViewModel::suggestedRandomSeed,
            onStartCampaign = { seed, difficulty, campaignMode ->
                gameViewModel.startFreshCampaign(
                    seedCode = seed,
                    switchToCommand = true,
                    difficulty = difficulty,
                    campaignMode = campaignMode,
                )
            },
            onOpenGuide = { gameViewModel.selectDestination(AppDestination.GUIDE) },
            onBack = gameViewModel::navigateBackFromSubFlow,
            onSetAutoPauseOnEscalation = gameViewModel::setAutoPauseOnEscalation,
        )
        AppDestination.GUIDE -> FounderGuideScreen(
            onOpenCampaignSetup = { gameViewModel.selectDestination(AppDestination.CAMPAIGN_SETUP) },
            onBack = gameViewModel::navigateBackFromSubFlow,
        )
        AppDestination.SAVE_SLOTS -> SaveSlotsScreen(
            uiState = uiState,
            onSwitchSlot = gameViewModel::switchSaveSlot,
            onNewCampaignInSlot = { slotId ->
                gameViewModel.startFreshCampaign(targetSlotId = slotId, switchToCommand = true)
            },
            onSyncSlotNow = gameViewModel::syncSlotNow,
            onDeleteSlot = gameViewModel::deleteSaveSlot,
            onBackToCommand = { gameViewModel.selectDestination(AppDestination.COMMAND) },
        )
        AppDestination.CAREER_PROFILE -> CareerProfileScreen(
            uiState = uiState,
            isWide = isWide,
            onUpdateProfileMetadata = gameViewModel::updateProfileMetadata,
            onOpenSaveSlots = { gameViewModel.selectDestination(AppDestination.SAVE_SLOTS) },
            onOpenLeaderboard = { gameViewModel.selectDestination(AppDestination.LEADERBOARD) },
            onReplayTutorial = gameViewModel::replayFirstShiftTutorial,
            onSignOut = onSignOut,
        )
        AppDestination.LEADERBOARD -> GlobalLeaderboardScreen(
            uiState = uiState,
            onSelectOrderByWave = gameViewModel::observeLeaderboard,
            onRetryLoad = { gameViewModel.observeLeaderboard(uiState.leaderboardOrderByWave) },
            onBack = { gameViewModel.selectDestination(AppDestination.SETTINGS) },
        )
        AppDestination.SETTINGS -> MoreAndSettingsScreen(
            uiState = uiState,
            onSelectSubDestination = gameViewModel::selectDestination,
            onSetTheme = gameViewModel::setThemeMode,
            onSetReducedMotion = gameViewModel::setReducedMotion,
            onSetSoundMuted = gameViewModel::setSoundMuted,
            onSetSfxDecisions = gameViewModel::setSfxDecisionsEnabled,
            onSetSfxEvents = gameViewModel::setSfxEventsEnabled,
            onSetSfxNotifications = gameViewModel::setSfxNotificationsEnabled,
            onPreviewCue = gameViewModel::previewSoundCue,
            onExportLog = gameViewModel::exportLocalSessionLog,
            onPreviewScreenState = gameViewModel::setPreviewScreenState,
            onNewRun = { gameViewModel.selectDestination(AppDestination.CAMPAIGN_SETUP) },
            onSetAutoPauseOnEscalation = gameViewModel::setAutoPauseOnEscalation,
            onReplayTutorial = gameViewModel::replayFirstShiftTutorial,
            onSignOut = onSignOut,
        )
    }
}
