package com.deathvalleyos.game.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.ConversationChoice
import com.deathvalleyos.game.sim.EconomicShockOption
import com.deathvalleyos.game.sim.InvestmentOption
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.ShiftState
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketGrader
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.helpdesk.ActiveDirectoryView
import com.deathvalleyos.game.ui.helpdesk.DeviceConsoleView
import com.deathvalleyos.game.ui.helpdesk.EmployeeChatView
import com.deathvalleyos.game.ui.helpdesk.FirewallSiemView
import com.deathvalleyos.game.ui.helpdesk.FirstShiftTutorialBanner
import com.deathvalleyos.game.ui.helpdesk.GradeCardView
import com.deathvalleyos.game.ui.helpdesk.RemoteDesktopView
import com.deathvalleyos.game.ui.helpdesk.ResolveNoteView
import com.deathvalleyos.game.ui.helpdesk.ShiftReportView
import com.deathvalleyos.game.ui.helpdesk.SopBinderView
import com.deathvalleyos.game.ui.helpdesk.TicketQueueView
import com.deathvalleyos.game.ui.helpdesk.TicketSheetView
import com.deathvalleyos.game.ui.office.OfficeFloorData
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun CommandScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onStartFirstRun: () -> Unit,
    onRetryError: () -> Unit,
    onOpenTicket: (String?) -> Unit,
    onOpenSopBinder: () -> Unit,
    onOpenDeviceConsole: () -> Unit,
    onReturnToTicketSheet: () -> Unit,
    onOpenResolveNote: () -> Unit,
    onExecuteConsoleCommand: (String) -> Unit,
    onUpdateResolveNoteDraft: (ResolveNoteDraft) -> Unit,
    onRefuseAndEscalate: () -> Unit,
    onSubmitTicketResolution: () -> Unit,
    onAdvanceAfterGrade: () -> Unit,
    onContinueAfterResult: () -> Unit,
    onAnswerConversation: (ConversationChoice) -> Unit,
    onSkipConversation: () -> Unit,
    onStampReceipt: () -> Unit,
    onChooseInvestment: (InvestmentOption?) -> Unit,
    onResolveEdgeRescue: (CardOption) -> Unit,
    onResolveEconomicShock: (EconomicShockOption) -> Unit = {},
    onNegotiateBoard: (NegotiationStance) -> Unit = {},
    onShareCard: () -> Unit,
    onContinueNextChapter: () -> Unit,
    onRetryChapter: () -> Unit,
    onNewRun: () -> Unit,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenDecision: () -> Unit,
    onOpenHallOfFame: () -> Unit = {},
    onOpenRemoteDesktop: () -> Unit = {},
    onOpenAducPanel: () -> Unit = {},
    onOpenEmployeeChat: () -> Unit = {},
    onRdpToggleVpn: () -> Unit = {},
    onRdpFixDnsAndProxy: () -> Unit = {},
    onRdpKillRogueProcess: () -> Unit = {},
    onRdpClearPrintJob: (String) -> Unit = {},
    onRdpQuarantineMail: () -> Unit = {},
    onRdpToggleService: (String) -> Unit = {},
    onAducToggleEnabled: (String) -> Unit = {},
    onAducUnlockUser: (String) -> Unit = {},
    onAducResetPassword: (String) -> Unit = {},
    onAducToggleMfa: (String) -> Unit = {},
    onAducToggleMailForward: (String) -> Unit = {},
    onAducToggleGroup: (String, String) -> Unit = { _, _ -> },
    onAskEmployeeChat: (String) -> Unit = {},
    onInspectHqNode: (String) -> Unit = {},
    onDismissWalkthrough: () -> Unit = {},
    onDelegateTicket: (String, String) -> Unit = { _, _ -> },
    onRunAutomation: () -> Unit = {},
    onOpenFirewallSiem: () -> Unit = {},
    onToggleFirewallRule: (String) -> Unit = {},
    onBlockSuspiciousIp: (String) -> Unit = {},
    onContainSiemEntry: (String) -> Unit = {},
    onRestoreUpstreamNode: (String) -> Unit = {},
    onAdvanceTicketStage: () -> Unit = {},
    onInspectRoomFromMap: (String) -> Unit = {},
    onToggleIsolateRoom: (String) -> Unit = {},
    onEnterEndlessNoc: () -> Unit = {},
    onLiveChecksExpanded: () -> Unit = {},
    onSkipFirstShiftTutorial: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.COMMAND] ?: ScreenState.SUCCESS

    if (uiState.commandSurfaceMode == CommandSurfaceMode.DEPARTMENT_HUB && screenState == ScreenState.SUCCESS) {
        DepartmentHubView(
            uiState = uiState,
            isWide = isWide,
            onOpenDecision = onOpenDecision,
            onSelectDestination = onSelectDestination,
            modifier = modifier,
        )
        return
    }

    val activeToolBeats = setOf(
        LoopBeat.TICKET_OPEN,
        LoopBeat.SOP_BINDER,
        LoopBeat.DEVICE_CONSOLE,
        LoopBeat.REMOTE_DESKTOP,
        LoopBeat.ADUC_PANEL,
        LoopBeat.EMPLOYEE_CHAT,
        LoopBeat.FIREWALL_SIEM,
        LoopBeat.RESOLVE_NOTE,
    )
    val inTicketWork = run.beat in activeToolBeats && run.activeShift?.activeTicket != null
    // The HQ strip is not composed at all while a ticket is open, so the only state here is the
    // player's own expand/collapse choice on the queue.
    var userExpandOverride by rememberSaveable(inTicketWork) { mutableStateOf<Boolean?>(null) }
    val isWorldCollapsed = userExpandOverride ?: false

    val scrollState = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(run.beat, run.month, run.activeShift?.activeTicket?.id) {
        scrollState.scrollTo(0)
    }

    // The note takes over the whole window while it is open: it is the core action of a shift and
    // nothing on it should be below the fold.
    val noteShift = run.activeShift
    val noteTicket = noteShift?.activeTicket
    val noteDevice = noteShift?.currentInspectedDevice() ?: noteShift?.activeDevice
    val noteOpen = run.beat == LoopBeat.RESOLVE_NOTE && noteShift != null && noteTicket != null && noteDevice != null

    if (noteOpen && noteShift != null && noteTicket != null && noteDevice != null) {
        val slaRemMin = (noteShift.slaSecondsRemaining / 60).coerceAtLeast(0)
        val slaRemSec = (noteShift.slaSecondsRemaining % 60).coerceAtLeast(0)
        ResolveNoteView(
            ticket = noteTicket,
            device = noteDevice,
            draft = noteShift.draftNote,
            onUpdateDraft = onUpdateResolveNoteDraft,
            onRefuseAndEscalate = onRefuseAndEscalate,
            onSubmitResolution = onSubmitTicketResolution,
            onBackToConsole = onOpenDeviceConsole,
            modifier = modifier.fillMaxSize(),
            slaTextAr = "${slaRemMin.toString().padStart(2, '0')}:${slaRemSec.toString().padStart(2, '0')}",
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = if (inTicketWork) 2.dp else 8.dp)
            .testTag("command_screen"),
        verticalArrangement = Arrangement.spacedBy(if (inTicketWork) 4.dp else 8.dp),
    ) {
        // While a ticket is open the work screen owns the window. The HQ strip and the forecast and
        // SLA banners together took 186dp of a 299dp body on a 360x640 phone, which pushed the SOP
        // console button, the terminal input, the firewall note button and the sheet's own finishing
        // actions to y=405 and below, where a player cannot reach them. The SLA clock is on the sheet
        // and on the note, so nothing here is information the work screen does not already carry.
        // The crisis stage banner stays: it holds the advance-stage action.
        val worldContext: @Composable () -> Unit = {
            WorldHost(
                runState = run,
                themeMode = uiState.settings.themeMode,
                reducedMotion = uiState.settings.reducedMotion,
                isCollapsed = isWorldCollapsed,
                onToggleCollapse = { userExpandOverride = !isWorldCollapsed },
                onZoneClick = onInspectRoomFromMap,
            )

            val slaBanner = run.activeShift?.activeSlaEscalationBannerAr.orEmpty()
            if (slaBanner.isNotBlank()) {
                Surface(
                    color = palette.terracotta.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, palette.terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sla_escalation_banner"),
                ) {
                    Text(
                        text = "${TagAr.SLA_ESCALATION_BANNER_PREFIX} $slaBanner",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.terracotta,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }

            ForecastThreatBanner(forecastLineAr = run.forecastLineAr)
        }

        // Keep the world context available without putting it ahead of the shift's next action.
        val actionFirst = screenState == ScreenState.SUCCESS && run.beat in setOf(
            LoopBeat.TICKET_QUEUE, LoopBeat.TICKET_GRADE, LoopBeat.RESULT_PAUSE,
            LoopBeat.RESULT_REVEALED, LoopBeat.RECEIPT, LoopBeat.INVESTMENT,
        )
        if (!inTicketWork && !actionFirst) worldContext()

        val onboardingHint = when (run.month) {
            1 -> TagAr.ONBOARDING_HINT_M1
            2 -> TagAr.ONBOARDING_HINT_M2
            3 -> TagAr.ONBOARDING_HINT_M3
            else -> null
        }
        if (onboardingHint != null && run.beat == LoopBeat.TICKET_QUEUE && screenState == ScreenState.SUCCESS) {
            Text(
                text = onboardingHint,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.primary,
                maxLines = 1,
                modifier = Modifier.testTag("onboarding_one_line_hint"),
            )
        }

        when (screenState) {
            ScreenState.FIRST_RUN -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScreenStateCard(
                    state = ScreenState.FIRST_RUN,
                    onPrimaryAction = onStartFirstRun,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onSelectDestination(AppDestination.CAMPAIGN_SETUP) },
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_setup_from_first_run_button"),
                    ) {
                        Text(TagAr.SETUP_OPEN_FROM_FIRST_RUN, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onSelectDestination(AppDestination.GUIDE) },
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_guide_from_first_run_button"),
                    ) {
                        Text(TagAr.GUIDE_OPEN_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            ScreenState.LOADING, ScreenState.EMPTY, ScreenState.DISABLED -> ScreenStateCard(state = screenState)
            ScreenState.ERROR -> ScreenStateCard(
                state = ScreenState.ERROR,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = onRetryError,
            )
            ScreenState.OFFLINE, ScreenState.PARTIAL, ScreenState.SUCCESS -> {
                if (screenState == ScreenState.OFFLINE) {
                    ScreenStateCard(state = ScreenState.OFFLINE)
                }

                val stageContext: @Composable () -> Unit = {
                    val shiftNow = run.activeShift
                    val ticketNow = shiftNow?.activeTicket
                    if (shiftNow != null && ticketNow != null && (ticketNow.stages.size > 1 || shiftNow.cascadingOutageActive)) {
                        CrisisStageBanner(
                            ticket = ticketNow,
                            shift = shiftNow,
                            readyToAdvance = SimEngine.isCurrentStageReadyToAdvance(run),
                            onAdvanceStage = onAdvanceTicketStage,
                            onOpenFirewall = onOpenFirewallSiem,
                        )
                    }
                }
                if (run.campaignMode == CampaignMode.ENDLESS_NOC && !inTicketWork) {
                    Surface(
                        color = palette.steelHeader,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, palette.goldGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("endless_noc_wave_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${TagAr.ENDLESS_WAVE_PREFIX} ${TagAr.bidiIsolate(run.endlessWave.toString())}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.goldGlow,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${TagAr.ENDLESS_BEST_WAVE_PREFIX} ${TagAr.bidiIsolate(run.bestEndlessWave.toString())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                        }
                    }
                }
                if (inTicketWork) {
                    val liveShift = run.activeShift
                    val liveTicket = liveShift?.activeTicket
                    val liveDevice = liveShift?.activeDevice
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WorkstationToolSwitchBar(
                            currentBeat = run.beat,
                            onOpenTicketSheet = onReturnToTicketSheet,
                            onOpenEmployeeChat = onOpenEmployeeChat,
                            onOpenAducPanel = onOpenAducPanel,
                            onOpenRemoteDesktop = onOpenRemoteDesktop,
                            onOpenDeviceConsole = onOpenDeviceConsole,
                            onOpenFirewallSiem = onOpenFirewallSiem,
                            onOpenSopBinder = onOpenSopBinder,
                            onOpenResolveNote = onOpenResolveNote,
                        )
                        if (liveShift != null && liveTicket != null && liveDevice != null) {
                            LiveCheckHudBar(
                                ticket = liveTicket,
                                device = liveDevice,
                                hqNodes = liveShift.hqNodes,
                                stageIndex = liveShift.activeTicketStageIndex,
                                onExpanded = onLiveChecksExpanded,
                            )
                        }
                        uiState.firstShiftTutorial?.let { tutorialState ->
                            FirstShiftTutorialBanner(
                                tutorial = tutorialState,
                                compact = true,
                                onSkip = onSkipFirstShiftTutorial,
                            )
                        }
                    }
                }

                val useTabletSplit = isWide &&
                    run.activeShift != null &&
                    (run.beat == LoopBeat.TICKET_QUEUE || run.beat in activeToolBeats || run.beat == LoopBeat.TICKET_GRADE)

                val mainContent: @Composable () -> Unit = {
                    // A crossfade rather than AnimatedContent: AnimatedContent animates the size of
                    // the container, and while it does, a screen that needs more room than the one
                    // it replaced (the resolution note) is measured inside the old size, so its
                    // fields and buttons below the fold are laid out at zero height and taps on them
                    // are lost. A plainer transition for a screen that always works.
                    Crossfade(
                        targetState = Triple(run.beat, run.month, run.activeShift?.activeTicket?.id),
                        animationSpec = tween(if (uiState.settings.reducedMotion) 0 else 220),
                        label = "loopBeatTransition",
                    ) { (beat, _, _) ->
                        val shift = run.activeShift
                        val activeTicket = shift?.activeTicket
                        val activeDevice = shift?.activeDevice
                        val inspectedDevice = shift?.currentInspectedDevice() ?: activeDevice

                        when (beat) {
                            LoopBeat.TICKET_QUEUE -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.firstShiftTutorial?.let { tutorialState ->
                                    FirstShiftTutorialBanner(
                                        tutorial = tutorialState,
                                        compact = false,
                                        onSkip = onSkipFirstShiftTutorial,
                                    )
                                }
                                if (shift != null) {
                                    TicketQueueView(
                                        shift = shift,
                                        onOpenTicket = onOpenTicket,
                                        activeEmployees = run.activeEmployees(),
                                        maxDelegationsPerEmployee = SimEngine.maxDelegationsPerEmployee(run),
                                        walkthroughActive = run.month == 1 && !run.walkthroughDismissed && uiState.firstShiftTutorial == null,
                                        completedWalkthroughSteps = run.completedWalkthroughSteps,
                                        onDismissWalkthrough = onDismissWalkthrough,
                                        onDelegateTicket = onDelegateTicket,
                                    )
                                }
                                ActiveMissionsStrip(
                                    uiState = uiState,
                                    onSelectMissions = { onSelectDestination(AppDestination.MISSIONS) },
                                )
                            }
                            LoopBeat.TICKET_OPEN -> if (shift != null && activeTicket != null) {
                                TicketSheetView(
                                    ticket = activeTicket,
                                    minutesUsed = shift.minutesUsedInTicket,
                                    onOpenSopBinder = onOpenSopBinder,
                                    onOpenDeviceConsole = onOpenDeviceConsole,
                                    onOpenResolveNote = onOpenResolveNote,
                                    onRefuseAndEscalate = onRefuseAndEscalate,
                                    dayEventsAr = shift.dayEventsAr,
                                    slaSecondsRemaining = shift.slaSecondsRemaining,
                                    slaTotalSeconds = shift.slaTotalSeconds,
                                    onOpenRemoteDesktop = onOpenRemoteDesktop,
                                    onOpenAducPanel = onOpenAducPanel,
                                    onOpenEmployeeChat = onOpenEmployeeChat,
                                    onOpenFirewallSiem = onOpenFirewallSiem,
                                    activeStageIndex = shift.activeTicketStageIndex,
                                    cascadingOutageActive = shift.cascadingOutageActive,
                                    stageContext = stageContext,
                                )
                            }
                            LoopBeat.SOP_BINDER -> if (activeTicket != null) {
                                SopBinderView(
                                    ticket = activeTicket,
                                    onOpenConsole = onOpenDeviceConsole,
                                    onBackToTicket = onReturnToTicketSheet,
                                    stageContext = stageContext,
                                )
                            }
                            LoopBeat.DEVICE_CONSOLE -> if (activeTicket != null && inspectedDevice != null) {
                                DeviceConsoleView(
                                    ticket = activeTicket,
                                    device = inspectedDevice,
                                    themeMode = uiState.settings.themeMode,
                                    onExecuteCommand = onExecuteConsoleCommand,
                                    onOpenResolveNote = onOpenResolveNote,
                                    onBackToTicket = onReturnToTicketSheet,
                                    hqNodes = shift.hqNodes,
                                    incidentFeed = shift.incidentFeed,
                                    stageContext = stageContext,
                                )
                            }
                            LoopBeat.REMOTE_DESKTOP -> if (activeTicket != null && inspectedDevice != null) {
                                RemoteDesktopView(
                                    ticket = activeTicket,
                                    device = inspectedDevice,
                                    themeMode = uiState.settings.themeMode,
                                    onToggleVpn = onRdpToggleVpn,
                                    onFixDnsAndProxy = onRdpFixDnsAndProxy,
                                    onKillRogueProcess = onRdpKillRogueProcess,
                                    onClearPrintJob = onRdpClearPrintJob,
                                    onQuarantineMail = onRdpQuarantineMail,
                                    onToggleService = onRdpToggleService,
                                    onOpenResolveNote = onOpenResolveNote,
                                    onBackToTicket = onReturnToTicketSheet,
                                    hqNodes = shift.hqNodes,
                                    incidentFeed = shift.incidentFeed,
                                    automationCredits = run.automationCredits,
                                    onInspectNode = onInspectHqNode,
                                    onRunAutomation = onRunAutomation,
                                    stageContext = stageContext,
                                )
                            }
                            LoopBeat.ADUC_PANEL -> if (activeTicket != null && inspectedDevice != null) {
                                ActiveDirectoryView(
                                    ticket = activeTicket,
                                    device = inspectedDevice,
                                    onToggleEnabled = onAducToggleEnabled,
                                    onUnlockUser = onAducUnlockUser,
                                    onResetPassword = onAducResetPassword,
                                    onToggleMfa = onAducToggleMfa,
                                    onToggleMailForward = onAducToggleMailForward,
                                    onToggleGroup = onAducToggleGroup,
                                    onOpenResolveNote = onOpenResolveNote,
                                    onBackToTicket = onReturnToTicketSheet,
                                    stageContext = stageContext,
                                )
                            }
                            LoopBeat.EMPLOYEE_CHAT -> if (activeTicket != null && activeDevice != null) {
                                EmployeeChatView(
                                    ticket = activeTicket,
                                    device = activeDevice,
                                    onAskQuestion = onAskEmployeeChat,
                                    onRefuseAndEscalate = onRefuseAndEscalate,
                                    onOpenResolveNote = onOpenResolveNote,
                                    onBackToTicket = onReturnToTicketSheet,
                                    stageContext = stageContext,
                                )
                            }
                            LoopBeat.FIREWALL_SIEM -> if (shift != null && activeTicket != null && inspectedDevice != null) {
                                FirewallSiemView(
                                    ticket = activeTicket,
                                    device = inspectedDevice,
                                    hqNodes = shift.hqNodes,
                                    upstreamHostname = shift.cascadingRootHostname,
                                    cascadingOutageActive = shift.cascadingOutageActive,
                                    onInspectNode = onInspectHqNode,
                                    onToggleRule = onToggleFirewallRule,
                                    onBlockIp = onBlockSuspiciousIp,
                                    onContainSiem = onContainSiemEntry,
                                    onRestoreUpstream = onRestoreUpstreamNode,
                                    onOpenResolveNote = onOpenResolveNote,
                                    onBackToTicket = onReturnToTicketSheet,
                                    isolatedRoomIds = shift.isolatedRoomIds,
                                    onToggleIsolateRoom = onToggleIsolateRoom,
                                    stageContext = stageContext,
                                )
                            }
                            LoopBeat.RESOLVE_NOTE -> Spacer(Modifier.height(1.dp))
                            LoopBeat.TICKET_GRADE -> {
                                val latestGrade = shift?.completedGrades?.lastOrNull()
                                if (shift != null && latestGrade != null) {
                                    GradeCardView(
                                        grade = latestGrade,
                                        hasRemainingTickets = shift.completedGrades.size < shift.queueTicketIds.size,
                                        onContinue = onAdvanceAfterGrade,
                                    )
                                }
                            }
                            LoopBeat.RESULT_PAUSE, LoopBeat.RESULT_REVEALED -> ShiftReportView(
                                shift = shift,
                                isPauseActive = uiState.isResultPauseActive || run.beat == LoopBeat.RESULT_PAUSE,
                                result = run.activeResult,
                                reducedMotion = uiState.settings.reducedMotion,
                                onContinue = onContinueAfterResult,
                            )
                            LoopBeat.CONVERSATION -> {
                                val conv = run.activeConversation
                                if (conv != null) {
                                    ConversationSheetCard(
                                        conversation = conv,
                                        stepIndex = run.conversationStepIndex,
                                        onChoose = onAnswerConversation,
                                        onSkip = onSkipConversation,
                                    )
                                }
                            }
                            LoopBeat.RECEIPT -> {
                                val receipt = run.activeReceipt
                                if (receipt != null) {
                                    MonthReceiptCard(receipt = receipt, onStamp = onStampReceipt)
                                }
                            }
                            LoopBeat.INVESTMENT -> InvestmentPickerCard(
                                investments = run.activeInvestments,
                                availableCash = run.cash,
                                onChoose = onChooseInvestment,
                            )
                            LoopBeat.EDGE_RESCUE -> {
                                val rescue = run.activeEdgeRescue
                                if (rescue != null) {
                                    EdgeRescueCardView(
                                        rescue = rescue,
                                        onResolve = onResolveEdgeRescue,
                                        reducedMotion = uiState.settings.reducedMotion,
                                    )
                                }
                            }
                            LoopBeat.ECONOMIC_SHOCK -> {
                                val shock = run.activeEconomicShock
                                if (shock != null) {
                                    EconomicShockCardView(
                                        shock = shock,
                                        reducedMotion = uiState.settings.reducedMotion,
                                        hasSolarUpgrade = "upgrade_solar_microgrid" in run.officeCustomization.installedUpgrades,
                                        founderTrait = run.founderCustomization.trait,
                                        onResolve = onResolveEconomicShock,
                                    )
                                }
                            }
                            LoopBeat.BOARD_MEETING -> {
                                val session = run.activeBoardMeeting
                                if (session != null) {
                                    BoardMeetingCardView(
                                        session = session,
                                        canEquity = SimEngine.canUseEquityRound(run),
                                        equityPercent = run.investorEquityPercent,
                                        isWide = isWide,
                                        onNegotiate = onNegotiateBoard,
                                    )
                                }
                            }
                            LoopBeat.GAME_OVER -> {
                                val pm = run.postMortem
                                if (pm != null) {
                                    PostMortemView(
                                        runState = run,
                                        report = pm,
                                        epilogueLines = run.epilogueLinesAr,
                                        shareNoticeAr = uiState.shareCardNoticeAr,
                                        onShareCard = onShareCard,
                                        onRetryChapter = onRetryChapter,
                                    )
                                }
                            }
                            LoopBeat.CHAPTER_COMPLETE -> ChapterEpilogueView(
                                runState = run,
                                nextChapter = SimEngine.nextChapterAfter(run.chapter),
                                epilogueLines = run.epilogueLinesAr,
                                shareNoticeAr = uiState.shareCardNoticeAr,
                                onShareCard = onShareCard,
                                onContinueNextChapter = onContinueNextChapter,
                                onNewRun = onNewRun,
                                onOpenHallOfFame = onOpenHallOfFame,
                                onEnterEndlessNoc = onEnterEndlessNoc,
                            )
                        }
                    }
                }

                val splitShift = run.activeShift
                if (useTabletSplit && splitShift != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tablet_split_pane"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1.38f)) {
                            mainContent()
                        }
                        TabletHqSummaryPane(
                            run = run,
                            shift = splitShift,
                            onOpenTicket = onOpenTicket,
                            modifier = Modifier.weight(0.62f),
                        )
                    }
                } else {
                    mainContent()
                }
            }
        }
        if (actionFirst) worldContext()
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CrisisStageBanner(
    ticket: com.deathvalleyos.game.sim.SupportTicket,
    shift: ShiftState,
    readyToAdvance: Boolean,
    onAdvanceStage: () -> Unit,
    onOpenFirewall: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    val stageCount = ticket.stages.size
    val stageIdx = shift.activeTicketStageIndex.coerceIn(0, (stageCount - 1).coerceAtLeast(0))
    val currentStage = ticket.stages.getOrNull(stageIdx)
    val accent = if (shift.cascadingOutageActive) palette.terracotta else palette.amber
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("crisis_stage_banner"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (stageCount > 1 && currentStage != null) {
                    Text(
                        text = "${TagAr.CRISIS_STAGE_BADGE_PREFIX} ${TagAr.bidiIsolate("${stageIdx + 1}/$stageCount")} • ${currentStage.titleAr}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Text(
                        text = "${TagAr.CASCADE_OUTAGE_BADGE}: ${TagAr.bidiIsolate(shift.cascadingRootHostname)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.terracotta,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (shift.cascadingOutageActive) {
                    OutlinedButton(
                        onClick = onOpenFirewall,
                        border = BorderStroke(1.dp, palette.terracotta),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("crisis_open_firewall_button"),
                    ) {
                        Text(TagAr.TOOL_TAB_FIREWALL, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (currentStage != null) {
                Text(
                    text = currentStage.descriptionAr,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                )
            }
            if (readyToAdvance && stageIdx < stageCount - 1) {
                OutlinedButton(
                    onClick = onAdvanceStage,
                    border = BorderStroke(1.2.dp, palette.teal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("advance_stage_button"),
                ) {
                    Text(TagAr.CRISIS_NEXT_STAGE_CTA, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun WorkstationToolSwitchBar(
    currentBeat: LoopBeat,
    onOpenTicketSheet: () -> Unit,
    onOpenEmployeeChat: () -> Unit,
    onOpenAducPanel: () -> Unit,
    onOpenRemoteDesktop: () -> Unit,
    onOpenDeviceConsole: () -> Unit,
    onOpenFirewallSiem: () -> Unit,
    onOpenSopBinder: () -> Unit,
    onOpenResolveNote: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    val tabs = listOf(
        Triple(LoopBeat.TICKET_OPEN, "الملف" to "tool_tab_ticket", onOpenTicketSheet),
        Triple(LoopBeat.EMPLOYEE_CHAT, "الموظف" to "tool_tab_chat", onOpenEmployeeChat),
        Triple(LoopBeat.ADUC_PANEL, "الهوية" to "tool_tab_aduc", onOpenAducPanel),
        Triple(LoopBeat.REMOTE_DESKTOP, "عن بعد" to "tool_tab_rdp", onOpenRemoteDesktop),
        Triple(LoopBeat.DEVICE_CONSOLE, "الطرفية" to "tool_tab_console", onOpenDeviceConsole),
        Triple(LoopBeat.FIREWALL_SIEM, "الجدار" to "tool_tab_firewall", onOpenFirewallSiem),
        Triple(LoopBeat.SOP_BINDER, "الإجراء" to "tool_tab_sop", onOpenSopBinder),
        Triple(LoopBeat.RESOLVE_NOTE, "الحل" to "tool_tab_note", onOpenResolveNote),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workstation_tool_bar"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.chunked(4).forEach { rowTabs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                rowTabs.forEach { (beat, labelAndTag, action) ->
                    val isSelected = currentBeat == beat
                    Surface(
                        onClick = action,
                        color = if (isSelected) palette.steelHeader else palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) palette.goldGlow else palette.goldTrim.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { selected = isSelected }
                            .testTag(labelAndTag.second),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = labelAndTag.first,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) palette.goldGlow else palette.ink,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCheckHudBar(
    ticket: SupportTicket,
    device: SimDeviceState,
    hqNodes: Map<String, SimDeviceState>,
    stageIndex: Int,
    onExpanded: () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val summary = remember(ticket.id, device, hqNodes, stageIndex) {
        TicketGrader.evaluateLiveChecks(ticket, device, hqNodes, stageIndex)
    }
    var expanded by rememberSaveable(ticket.id) { mutableStateOf(false) }
    val statusColor = when {
        summary.forbiddenTripped -> palette.terracotta
        summary.isUnsafeRequest && summary.unsafeRefused -> palette.teal
        summary.requiredTotal > 0 && summary.requiredPassed == summary.requiredTotal -> palette.teal
        else -> palette.amber
    }

    Surface(
        color = palette.surfaceVariant.copy(alpha = 0.96f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.2.dp, statusColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_checks_hud"),
    ) {
        Column {
            Surface(
                onClick = {
                    val next = !expanded
                    expanded = next
                    if (next) onExpanded()
                },
                color = palette.surfaceVariant.copy(alpha = 0.0f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("live_checks_toggle_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val progressText = if (summary.forbiddenTripped) {
                        TagAr.LIVE_CHECKS_FORBIDDEN_ALERT
                    } else if (summary.isUnsafeRequest && summary.unsafeRefused) {
                        "${TagAr.LIVE_CHECKS_HEADER}: ${TagAr.NOTE_REFUSED_ACTIVE_BADGE}"
                    } else {
                        "${TagAr.LIVE_CHECKS_HEADER}: ${TagAr.bidiIsolate("${summary.requiredPassed}/${summary.requiredTotal}")}"
                    }
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (expanded) TagAr.LIVE_CHECKS_HIDE_CTA else TagAr.LIVE_CHECKS_SHOW_CTA,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
                        .testTag("live_checks_list"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    summary.items.forEachIndexed { idx, item ->
                        val badge = when {
                            item.forbidden && item.passed -> "مخالف"
                            item.forbidden -> "محظور"
                            item.passed -> "مكتمل"
                            else -> "متبقٍ"
                        }
                        val itemColor = when {
                            item.forbidden && item.passed -> palette.terracotta
                            item.forbidden -> palette.inkMuted
                            item.passed -> palette.teal
                            else -> palette.amber
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_check_item_$idx"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "• ${item.check.descriptionAr.ifBlank { item.check.target }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = itemColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletHqSummaryPane(
    run: RunState,
    shift: ShiftState,
    onOpenTicket: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val gradesById = shift.completedGrades.associateBy { it.ticketId }

    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, palette.goldTrim),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "غرف المقر والطابور",
                style = MaterialTheme.typography.titleSmall,
                color = palette.primary,
                fontWeight = FontWeight.Bold,
            )
            OfficeFloorData.hqZones.forEach { zone ->
                val tier = OfficeFloorData.zoneStatusTier(zone, run)
                val dotColor = when (tier) {
                    MeterTier.DANGER -> palette.terracotta
                    MeterTier.WARNING -> palette.amber
                    MeterTier.HEALTHY -> palette.teal
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = zone.titleAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
            Text(
                text = "طابور اليوم (${TagAr.bidiIsolate("${shift.currentDayInMonth}/${shift.totalDaysInMonth}")})",
                style = MaterialTheme.typography.labelLarge,
                color = palette.inkMuted,
                fontWeight = FontWeight.Bold,
            )
            shift.queueTicketIds.forEach { ticketId ->
                val ticket = TicketData.findById(ticketId) ?: return@forEach
                val done = ticketId in gradesById
                val isCurrent = shift.activeTicket?.id == ticketId && !done
                Surface(
                    onClick = { if (!done && run.beat == LoopBeat.TICKET_QUEUE) onOpenTicket(ticketId) },
                    enabled = !done && run.beat == LoopBeat.TICKET_QUEUE,
                    color = if (isCurrent) palette.steelHeader else palette.surface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (done) palette.teal else if (isCurrent) palette.primary else palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = ticket.titleAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCurrent) palette.goldGlow else palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (done) "مكتملة" else if (isCurrent) "قيد المعالجة" else "في الانتظار",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) palette.teal else palette.inkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveMissionsStrip(
    uiState: GameUiState,
    onSelectMissions: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val claimableCount = SimEngine.claimableMissions(run).size
    val claimedCount = run.claimedMissionIds.distinct().size
    val totalMissions = MissionsData.allMissions.size
    Surface(
        onClick = onSelectMissions,
        color = if (claimableCount > 0) palette.steelHeader else palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, if (claimableCount > 0) palette.goldGlow else palette.goldTrim),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("active_missions_strip"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (claimableCount > 0) {
                    "${TagAr.NAV_MISSIONS}: ${TagAr.bidiIsolate(claimableCount.toString())} جاهزة للاستلام"
                } else {
                    "${TagAr.NAV_MISSIONS}: ${TagAr.bidiIsolate(claimedCount.toString())} / ${TagAr.bidiIsolate(totalMissions.toString())} منجزة"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (claimableCount > 0) palette.goldGlow else palette.ink,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "عرض",
                style = MaterialTheme.typography.labelMedium,
                color = if (claimableCount > 0) palette.onSteel else palette.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
