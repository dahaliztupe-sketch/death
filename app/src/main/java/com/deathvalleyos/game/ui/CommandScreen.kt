package com.deathvalleyos.game.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.ConversationChoice
import com.deathvalleyos.game.sim.EconomicShockOption
import com.deathvalleyos.game.sim.InvestmentOption
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun CommandScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onStartFirstRun: () -> Unit,
    onRetryError: () -> Unit,
    onFrameMeasured: (Double) -> Unit,
    onChooseOption: (CardOption) -> Unit,
    onToggleFreeText: (Boolean) -> Unit,
    onUpdateFreeText: (String) -> Unit,
    onCommitFreeText: () -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("command_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WorldHost(
            runState = run,
            worldQuality = uiState.worldQuality,
            themeMode = uiState.settings.themeMode,
            reducedMotion = uiState.settings.reducedMotion,
            autoDegradedNotice = uiState.autoDegradedNotice,
            onFrameMeasured = onFrameMeasured,
        )

        ForecastThreatBanner(forecastLineAr = run.forecastLineAr)

        val onboardingHint = when (run.month) {
            1 -> TagAr.ONBOARDING_HINT_M1
            2 -> TagAr.ONBOARDING_HINT_M2
            3 -> TagAr.ONBOARDING_HINT_M3
            else -> null
        }
        if (onboardingHint != null && run.beat == LoopBeat.DECISION && screenState == ScreenState.SUCCESS) {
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
                AnimatedContent(
                    targetState = run.beat to run.month,
                    transitionSpec = {
                        if (uiState.settings.reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(tween(240)) + slideInVertically(tween(250)) { it / 12 } + scaleIn(initialScale = 0.98f)) togetherWith
                                fadeOut(tween(180))
                        }
                    },
                    label = "loopBeatTransition",
                ) { (beat, _) ->
                    when (beat) {
                        LoopBeat.DECISION -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val card = run.activeCard
                                if (card != null) {
                                    DilemmaCardView(
                                        card = card,
                                        loopMode = uiState.settings.loopMode,
                                        canOfferFreeText = run.month >= 3 || uiState.settings.loopMode == LoopMode.FREE_TEXT_FIRST,
                                        showFreeTextComposer = uiState.showFreeTextComposer,
                                        freeTextDraft = uiState.freeTextDraft,
                                        freeTextPreview = uiState.freeTextPreview,
                                        onChooseOption = onChooseOption,
                                        onToggleFreeText = onToggleFreeText,
                                        onUpdateFreeText = onUpdateFreeText,
                                        onCommitFreeText = onCommitFreeText,
                                        isWide = isWide,
                                    )
                                }
                                val claimableCount = SimEngine.claimableMissions(run).size
                                val claimedCount = run.claimedMissionIds.distinct().size
                                val totalMissions = MissionsData.allMissions.size
                                Surface(
                                    onClick = { onSelectDestination(AppDestination.MISSIONS) },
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
                        }
                        LoopBeat.RESULT_PAUSE, LoopBeat.RESULT_REVEALED -> ResultRevealCard(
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
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
