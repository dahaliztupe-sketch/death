package com.deathvalleyos.game.ui

import android.app.Application
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameViewModel
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.DeathValleyTheme

@Composable
fun DeathValleyApp(
    gameViewModel: GameViewModel = viewModel(
        factory = GameViewModel.factory(LocalContext.current.applicationContext as Application),
    ),
) {
    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    DeathValleyTheme(themeMode = uiState.settings.themeMode) {
        val isBackEnabled = uiState.activeDestination != AppDestination.COMMAND ||
            uiState.commandSurfaceMode != CommandSurfaceMode.ACTIVE_BEAT

        BackHandler(enabled = isBackEnabled) {
            when {
                uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode != CommandSurfaceMode.ACTIVE_BEAT -> {
                    gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                }
                uiState.activeDestination == AppDestination.TIMELINE ||
                    uiState.activeDestination == AppDestination.ARCHIVE -> {
                    gameViewModel.selectDestination(AppDestination.SETTINGS)
                }
                uiState.activeDestination == AppDestination.ANALYTICS ||
                    uiState.activeDestination == AppDestination.MISSIONS ||
                    uiState.activeDestination == AppDestination.HQ_STUDIO ||
                    uiState.activeDestination == AppDestination.BOARDROOM ||
                    uiState.activeDestination == AppDestination.HALL_OF_FAME -> {
                    gameViewModel.selectDestination(AppDestination.COMPANY)
                }
                else -> gameViewModel.selectDestination(AppDestination.COMMAND)
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp || maxWidth > maxHeight

            ModernAgeDesertMapBackdrop(themeMode = uiState.settings.themeMode)

            Column(modifier = Modifier.fillMaxSize()) {
                ModernAgeTopHudBar(
                    uiState = uiState,
                    isWide = isWide,
                    onPortraitClick = { gameViewModel.selectDestination(AppDestination.TEAM) },
                    onChapterClick = { gameViewModel.toggleDepartmentHub() },
                )

                val isMapMode = uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode == CommandSurfaceMode.MAP_ONLY

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (isWide) 6.dp else 4.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isWide || isMapMode) {
                        ModernAgeSideAlertsBar(
                            uiState = uiState,
                            onOpenTeamOrConversation = {
                                if (uiState.runState.beat == LoopBeat.CONVERSATION) {
                                    gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                                } else {
                                    gameViewModel.selectDestination(AppDestination.TEAM)
                                }
                            },
                            onOpenThreatOrRival = {
                                if (uiState.runState.activeEdgeRescue != null ||
                                    uiState.runState.beat == LoopBeat.EDGE_RESCUE ||
                                    uiState.runState.activeEconomicShock != null ||
                                    uiState.runState.beat == LoopBeat.ECONOMIC_SHOCK
                                ) {
                                    gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                                } else {
                                    gameViewModel.selectDestination(AppDestination.COMPANY)
                                }
                            },
                        )
                    }

                    val contentPaddingModifier = when {
                        isWide -> Modifier.padding(horizontal = 64.dp)
                        isMapMode -> Modifier.padding(top = 60.dp)
                        else -> Modifier.padding(horizontal = 4.dp)
                    }

                    if (isMapMode) {
                        MapOverviewOverlay(
                            uiState = uiState,
                            isWide = isWide,
                            onFrameMeasured = gameViewModel::reportWorldFrameMs,
                            onResumeDecision = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT) },
                            onOpenDepartments = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.DEPARTMENT_HUB) },
                            onOpenCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
                            onOpenTeam = { gameViewModel.selectDestination(AppDestination.TEAM) },
                            onSelectLocation = gameViewModel::selectStrategicLocation,
                            onExpandLocation = gameViewModel::expandToStrategicLocation,
                            modifier = contentPaddingModifier.widthIn(max = if (isWide) 840.dp else 560.dp),
                        )
                    } else {
                        val windowTitle = when (uiState.activeDestination) {
                            AppDestination.COMMAND -> when (uiState.commandSurfaceMode) {
                                CommandSurfaceMode.DEPARTMENT_HUB -> TagAr.HUB_TITLE
                                else -> "${uiState.runState.chapter.titleAr} • ${TagAr.DEPT_DECISION}"
                            }
                            AppDestination.COMPANY -> "${TagAr.NAV_COMPANY} • ${uiState.runState.chapter.titleAr}"
                            AppDestination.TEAM -> TagAr.NAV_TEAM
                            AppDestination.TIMELINE -> TagAr.NAV_TIMELINE
                            AppDestination.ARCHIVE -> TagAr.NAV_ARCHIVE
                            AppDestination.ANALYTICS -> TagAr.ANALYTICS_TITLE
                            AppDestination.MISSIONS -> TagAr.MISSIONS_TITLE
                            AppDestination.HQ_STUDIO -> TagAr.HQ_STUDIO_TITLE
                            AppDestination.BOARDROOM -> TagAr.BOARDROOM_TITLE
                            AppDestination.HALL_OF_FAME -> TagAr.HALL_OF_FAME_TITLE
                            AppDestination.SETTINGS -> TagAr.NAV_SETTINGS
                        }

                        val impulseX = remember { Animatable(0f) }
                        val impulseScale = remember { Animatable(1f) }
                        val density = LocalDensity.current
                        val moment = uiState.activeCinematicMoment
                        LaunchedEffect(moment?.id, uiState.settings.reducedMotion) {
                            if (moment != null && !uiState.settings.reducedMotion) {
                                if (moment.isCritical) {
                                    val px = with(density) { 5.dp.toPx() }
                                    impulseX.snapTo(px)
                                    impulseX.animateTo(-px * 0.7f, tween(55))
                                    impulseX.animateTo(px * 0.45f, tween(55))
                                    impulseX.animateTo(-px * 0.25f, tween(55))
                                    impulseX.animateTo(0f, tween(70))
                                } else {
                                    impulseScale.snapTo(1f)
                                    impulseScale.animateTo(1.014f, tween(130, easing = FastOutSlowInEasing))
                                    impulseScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                }
                            } else {
                                impulseX.snapTo(0f)
                                impulseScale.snapTo(1f)
                            }
                        }

                        FramedParchmentWindow(
                            titleAr = windowTitle,
                            onShowMap = { gameViewModel.toggleMapOverview() },
                            bottomTabsContent = {
                                ModalQuickSwitchBar(
                                    uiState = uiState,
                                    onOpenDecision = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT) },
                                    onOpenHub = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.DEPARTMENT_HUB) },
                                    onSelectDestination = gameViewModel::selectDestination,
                                )
                            },
                            modifier = contentPaddingModifier
                                .widthIn(max = if (isWide) 820.dp else 600.dp)
                                .graphicsLayer(
                                    translationX = impulseX.value,
                                    scaleX = impulseScale.value,
                                    scaleY = impulseScale.value,
                                ),
                        ) {
                            AnimatedContent(
                                targetState = uiState.activeDestination,
                                transitionSpec = {
                                    if (uiState.settings.reducedMotion) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        (
                                            fadeIn(tween(220)) +
                                                slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 16 } +
                                                scaleIn(initialScale = 0.985f, animationSpec = tween(220))
                                            ) togetherWith fadeOut(tween(150))
                                    }
                                },
                                label = "destinationTransition",
                            ) { dest ->
                                when (dest) {
                                    AppDestination.COMMAND -> CommandScreen(
                                        uiState = uiState,
                                        isWide = isWide,
                                        onStartFirstRun = gameViewModel::startFirstRun,
                                        onRetryError = gameViewModel::retryStorageRecovery,
                                        onFrameMeasured = gameViewModel::reportWorldFrameMs,
                                        onChooseOption = gameViewModel::chooseCardOption,
                                        onToggleFreeText = gameViewModel::toggleFreeTextComposer,
                                        onUpdateFreeText = gameViewModel::updateFreeTextDraft,
                                        onCommitFreeText = gameViewModel::commitFreeTextDecision,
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
                                        onNewRun = { gameViewModel.startFreshCampaign() },
                                        onSelectDestination = gameViewModel::selectDestination,
                                        onOpenDecision = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT) },
                                        onOpenHallOfFame = { gameViewModel.selectDestination(AppDestination.HALL_OF_FAME) },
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
                                    )
                                    AppDestination.TEAM -> TeamScreen(
                                        uiState = uiState,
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
                                        onSetLoopMode = gameViewModel::setLoopMode,
                                        onSetWorldPref = gameViewModel::setWorldQualityPref,
                                        onExportLog = gameViewModel::exportLocalSessionLog,
                                        onPreviewScreenState = gameViewModel::setPreviewScreenState,
                                        onNewRun = { gameViewModel.startFreshCampaign() },
                                    )
                                }
                            }
                        }
                    }
                }

                ModernAgeBottomMedallionsBar(
                    uiState = uiState,
                    isWide = isWide,
                    onSelectDestination = gameViewModel::selectDestination,
                    onToggleHub = gameViewModel::toggleDepartmentHub,
                    onToggleMap = gameViewModel::toggleMapOverview,
                    onStepAction = {
                        if (uiState.tabStates[AppDestination.COMMAND] == ScreenState.FIRST_RUN) {
                            gameViewModel.startFirstRun()
                        } else {
                            gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                        }
                    },
                )
            }

            CinematicEffectsOverlay(
                moment = uiState.activeCinematicMoment,
                reducedMotion = uiState.settings.reducedMotion,
                onDismiss = gameViewModel::dismissCinematicMoment,
            )
        }
    }
}
