package com.deathvalleyos.game.ui

import android.app.Application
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deathvalleyos.game.cloud.AuthGateRegistry
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameViewModel
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.account.AccountOnboardingScreen
import com.deathvalleyos.game.ui.account.AuthScreen
import com.deathvalleyos.game.ui.account.MergeProgressScreen
import com.deathvalleyos.game.ui.office.OfficeFloorOverlay
import com.deathvalleyos.game.ui.theme.DeathValleyTheme
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun DeathValleyApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authRepo = remember { AuthGateRegistry.authRepository() }
    val session by remember(authRepo) {
        authRepo.sessionFlow()
    }.collectAsStateWithLifecycle(initialValue = authRepo.currentSession())

    val activeSession = session
    if (activeSession == null) {
        DeathValleyTheme(themeMode = ThemeMode.CHARCOAL) {
            AuthScreen(
                authRepository = authRepo,
                themeMode = ThemeMode.CHARCOAL,
                onAuthenticated = { },
            )
        }
        return
    }

    key(activeSession.uid) {
        val gameViewModel: GameViewModel = viewModel(
            key = activeSession.uid,
            factory = GameViewModel.factory(
                application = context.applicationContext as Application,
                currentUserId = activeSession.uid,
            ),
        )
        AuthenticatedDeathValleyShell(
            gameViewModel = gameViewModel,
            googleDisplayName = activeSession.googleDisplayName,
            onSignOut = {
                scope.launch { authRepo.signOut(context) }
            },
        )
    }
}

@Composable
private fun AuthenticatedDeathValleyShell(
    gameViewModel: GameViewModel,
    googleDisplayName: String?,
    onSignOut: () -> Unit,
) {
    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    DeathValleyTheme(themeMode = uiState.settings.themeMode) {
        if (uiState.isProfileLoading && uiState.userProfile == null) {
            AuthProfileLoadingScreen(themeMode = uiState.settings.themeMode)
            return@DeathValleyTheme
        }
        if (uiState.profileErrorAr != null && uiState.userProfile == null) {
            AuthProfileErrorScreen(
                themeMode = uiState.settings.themeMode,
                errorMessage = uiState.profileErrorAr.orEmpty(),
                onRetry = gameViewModel::retryCloudProfileSync,
                onSignOut = onSignOut,
            )
            return@DeathValleyTheme
        }
        if (uiState.userProfile == null) {
            val safeArabicPrefill = googleDisplayName
                ?.trim()
                ?.takeIf { name -> name.length >= 2 && !Regex("[A-Za-z]{2,}").containsMatchIn(name) }
                .orEmpty()
            AccountOnboardingScreen(
                themeMode = uiState.settings.themeMode,
                initialDisplayName = safeArabicPrefill,
                initialCompanyName = "",
                isSubmitting = uiState.isProfileLoading,
                errorMessageAr = uiState.profileErrorAr,
                onSubmitProfile = gameViewModel::submitOnboardingProfile,
                onSignOut = onSignOut,
            )
            return@DeathValleyTheme
        }
        val mergeBundle = uiState.mergePromptBundle
        if (mergeBundle != null) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideMerge = maxWidth >= 600.dp || maxWidth > maxHeight
                MergeProgressScreen(
                    bundle = mergeBundle,
                    themeMode = uiState.settings.themeMode,
                    isWide = isWideMerge,
                    isSyncing = uiState.isCloudSyncing,
                    onResolveMerge = gameViewModel::resolveMerge,
                )
            }
            return@DeathValleyTheme
        }
        val isBackEnabled = uiState.activeDestination != AppDestination.COMMAND ||
            uiState.commandSurfaceMode != CommandSurfaceMode.ACTIVE_BEAT

        BackHandler(enabled = isBackEnabled) {
            when {
                uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode != CommandSurfaceMode.ACTIVE_BEAT -> {
                    gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                }
                uiState.activeDestination == AppDestination.TIMELINE ||
                    uiState.activeDestination == AppDestination.ARCHIVE ||
                    uiState.activeDestination == AppDestination.SAVE_SLOTS ||
                    uiState.activeDestination == AppDestination.CAREER_PROFILE ||
                    uiState.activeDestination == AppDestination.LEADERBOARD -> {
                    gameViewModel.selectDestination(AppDestination.SETTINGS)
                }
                uiState.activeDestination == AppDestination.CAMPAIGN_SETUP ||
                    uiState.activeDestination == AppDestination.GUIDE -> {
                    gameViewModel.navigateBackFromSubFlow()
                }
                uiState.activeDestination == AppDestination.ANALYTICS ||
                    uiState.activeDestination == AppDestination.MISSIONS ||
                    uiState.activeDestination == AppDestination.HQ_STUDIO ||
                    uiState.activeDestination == AppDestination.BOARDROOM ||
                    uiState.activeDestination == AppDestination.HALL_OF_FAME ||
                    uiState.activeDestination == AppDestination.PRODUCT_TECH ||
                    uiState.activeDestination == AppDestination.MARKET_RIVALS ||
                    uiState.activeDestination == AppDestination.CONTRACTS_GEAR -> {
                    gameViewModel.selectDestination(AppDestination.COMPANY)
                }
                else -> gameViewModel.selectDestination(AppDestination.COMMAND)
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp || maxWidth > maxHeight
            val palette = LocalDvosPalette.current

            // The shift's work screens need a body tall enough to hold a card's controls. On an
            // 800x400 phone the body is 59dp and the ticket sheet's finishing actions measure
            // 0,0,0,0, so the shift is portrait-only on a short window and says so rather than
            // opening a screen whose way forward cannot be tapped.
            // Only the work screens: the queue and the grade card still read fine sideways, and a
            // shift that has not started must not be replaced by the notice.
            val shiftWorkBeat = uiState.runState.beat in setOf(
                LoopBeat.TICKET_OPEN,
                LoopBeat.SOP_BINDER,
                LoopBeat.DEVICE_CONSOLE,
                LoopBeat.REMOTE_DESKTOP,
                LoopBeat.ADUC_PANEL,
                LoopBeat.EMPLOYEE_CHAT,
                LoopBeat.FIREWALL_SIEM,
                LoopBeat.RESOLVE_NOTE,
            )
            if (shiftWorkBeat && uiState.runState.activeShift?.activeTicket != null &&
                uiState.activeDestination == AppDestination.COMMAND && maxHeight < 480.dp
            ) {
                ShiftNeedsPortraitNotice()
                return@BoxWithConstraints
            }

            ModernAgeDesertMapBackdrop(themeMode = uiState.settings.themeMode)

            Column(modifier = Modifier.fillMaxSize()) {
                ModernAgeTopHudBar(
                    uiState = uiState,
                    isWide = isWide,
                    onPortraitClick = { gameViewModel.selectDestination(AppDestination.TEAM) },
                    onChapterClick = { gameViewModel.toggleDepartmentHub() },
                    onToggleClockPause = gameViewModel::toggleClockPaused,
                    onCycleClockSpeed = gameViewModel::cycleClockSpeed,
                )

                val migrationNotice = uiState.migrationNoticeAr
                if (migrationNotice != null) {
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("migration_notice_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = migrationNotice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = gameViewModel::dismissMigrationNotice,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("migration_notice_dismiss_button"),
                            ) {
                                Text(
                                    text = TagAr.MIGRATION_DISMISS_CTA,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primary,
                                )
                            }
                        }
                    }
                }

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
                        OfficeFloorOverlay(
                            uiState = uiState,
                            isWide = isWide,
                            onResumeDecision = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT) },
                            onOpenDepartments = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.DEPARTMENT_HUB) },
                            onOpenCompany = { gameViewModel.selectDestination(AppDestination.COMPANY) },
                            onOpenTeam = { gameViewModel.selectDestination(AppDestination.TEAM) },
                            onOpenRemoteDesktop = {
                                gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                                gameViewModel.openRemoteDesktop()
                            },
                            onOpenAduc = {
                                gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                                gameViewModel.openAducPanel()
                            },
                            onOpenTerminal = {
                                gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                                gameViewModel.openDeviceConsole()
                            },
                            onOpenFirewall = {
                                gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT)
                                gameViewModel.openFirewallSiem()
                            },
                            onInspectRoom = gameViewModel::inspectRoomFromMap,
                            onToggleIsolateRoom = gameViewModel::toggleIsolateRoom,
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
                            AppDestination.PRODUCT_TECH -> TagAr.PRODUCT_TECH_TITLE
                            AppDestination.MARKET_RIVALS -> TagAr.MARKET_RIVALS_TITLE
                            AppDestination.CONTRACTS_GEAR -> TagAr.CONTRACTS_GEAR_TITLE
                            AppDestination.CAMPAIGN_SETUP -> TagAr.SETUP_TITLE
                            AppDestination.GUIDE -> TagAr.GUIDE_TITLE
                            AppDestination.SAVE_SLOTS -> TagAr.SAVE_SLOTS_TITLE
                            AppDestination.CAREER_PROFILE -> TagAr.CAREER_PROFILE_TITLE
                            AppDestination.LEADERBOARD -> TagAr.LEADERBOARD_TITLE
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

                        val hideModalQuickTabsForTicketWork = shiftWorkBeat &&
                            uiState.runState.activeShift?.activeTicket != null &&
                            uiState.activeDestination == AppDestination.COMMAND &&
                            uiState.commandSurfaceMode == CommandSurfaceMode.ACTIVE_BEAT
                        FramedParchmentWindow(
                            titleAr = windowTitle,
                            onShowMap = { gameViewModel.toggleMapOverview() },
                            bottomTabsContent = {
                                if (!hideModalQuickTabsForTicketWork) {
                                    ModalQuickSwitchBar(
                                        uiState = uiState,
                                        onOpenDecision = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.ACTIVE_BEAT) },
                                        onOpenHub = { gameViewModel.setCommandSurfaceMode(CommandSurfaceMode.DEPARTMENT_HUB) },
                                        onSelectDestination = gameViewModel::selectDestination,
                                    )
                                }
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
                                DeathValleyDestinationContent(
                                    dest = dest,
                                    uiState = uiState,
                                    isWide = isWide,
                                    gameViewModel = gameViewModel,
                                    context = context,
                                    onSignOut = onSignOut,
                                )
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

@Composable
private fun ShiftNeedsPortraitNotice() {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = Modifier
            .fillMaxSize()
            .testTag("shift_portrait_only_notice"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.ScreenRotation,
                contentDescription = null,
                tint = palette.goldGlow,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = TagAr.SHIFT_PORTRAIT_ONLY_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = TagAr.SHIFT_PORTRAIT_ONLY_BODY,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AuthProfileLoadingScreen(themeMode: ThemeMode) {
    val palette = LocalDvosPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("auth_profile_loading_card"),
        contentAlignment = Alignment.Center,
    ) {
        ModernAgeDesertMapBackdrop(themeMode = themeMode)
        Surface(
            color = palette.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.padding(24.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(color = palette.primary)
                Text(
                    text = TagAr.AUTH_SIGNING_IN_LABEL,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                )
            }
        }
    }
}

@Composable
private fun AuthProfileErrorScreen(
    themeMode: ThemeMode,
    errorMessage: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("auth_profile_error_card"),
        contentAlignment = Alignment.Center,
    ) {
        ModernAgeDesertMapBackdrop(themeMode = themeMode)
        Surface(
            color = palette.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.terracotta),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(24.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.terracotta,
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("إعادة المحاولة", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.2.dp, palette.terracotta),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(TagAr.AUTH_SIGN_OUT_CTA, style = MaterialTheme.typography.labelLarge, color = palette.terracotta)
                }
            }
        }
    }
}
