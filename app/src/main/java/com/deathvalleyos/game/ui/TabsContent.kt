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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.BuildConfig
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.HistoryMark
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.PersonRecord
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameAudioAndHaptics
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.state.WorldQualityPreference
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@Composable
fun CommandScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onStartFirstRun: () -> Unit,
    onRetryError: () -> Unit,
    onFrameMeasured: (Double) -> Unit,
    onChooseOption: (com.deathvalleyos.game.sim.CardOption) -> Unit,
    onToggleFreeText: (Boolean) -> Unit,
    onUpdateFreeText: (String) -> Unit,
    onCommitFreeText: () -> Unit,
    onContinueAfterResult: () -> Unit,
    onAnswerConversation: (com.deathvalleyos.game.sim.ConversationChoice) -> Unit,
    onSkipConversation: () -> Unit,
    onStampReceipt: () -> Unit,
    onChooseInvestment: (com.deathvalleyos.game.sim.InvestmentOption?) -> Unit,
    onResolveEdgeRescue: (com.deathvalleyos.game.sim.CardOption) -> Unit,
    onResolveEconomicShock: (com.deathvalleyos.game.sim.EconomicShockOption) -> Unit = {},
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

        // Single-line onboarding guidance during Months 1-3 (Section 8.3)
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
            ScreenState.FIRST_RUN -> ScreenStateCard(
                state = ScreenState.FIRST_RUN,
                onPrimaryAction = onStartFirstRun,
            )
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
                                val totalMissions = com.deathvalleyos.game.sim.MissionsData.allMissions.size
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

@Composable
fun CompanyScreen(
    uiState: GameUiState,
    onRetryError: () -> Unit,
    onExecuteRivalCounterMove: (RivalCounterMoveType) -> Unit = {},
    onOpenExpansionMap: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenMissions: () -> Unit = {},
    onOpenHqStudio: () -> Unit = {},
    onOpenBoardroom: () -> Unit = {},
    onOpenHallOfFame: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.COMPANY] ?: ScreenState.PARTIAL
    val footprint = StrategicMapData.summarizeFootprint(run.expandedLocationIds)
    val hallSummary = HallOfFameData.buildHallOfFameSummary(run, uiState.archive)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("company_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "ملف الشركة • ${run.chapter.titleAr}",
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
        )

        if (screenState != ScreenState.SUCCESS && screenState != ScreenState.PARTIAL) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else {
            if (screenState == ScreenState.PARTIAL) {
                ScreenStateCard(state = ScreenState.PARTIAL)
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الملخص المالي", style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                    InfoPair("السيولة الحالية", TagAr.formatCurrencyAr(run.cash))
                    InfoPair("الإيراد الشهري", TagAr.formatCurrencyAr(run.monthlyRevenue))
                    InfoPair("الحرق الشهري", TagAr.formatCurrencyAr(run.monthlyBurn))
                    InfoPair("عمر السيولة", TagAr.formatRunwayAr(run.runwayMonths()))
                    InfoPair("ملاءمة السوق", "${TagAr.bidiIsolate(run.productMarketFit.toString())} / 100")
                    InfoPair("الدين التقني", "${TagAr.bidiIsolate(run.techDebt.toString())} / 100")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenAnalytics,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_analytics_button"),
                ) {
                    Text(TagAr.COMPANY_OPEN_ANALYTICS_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenMissions,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_missions_button"),
                ) {
                    Text(TagAr.COMPANY_OPEN_MISSIONS_CTA, style = MaterialTheme.typography.labelLarge)
                }
            }

            // Founder & 4-Chapter HQ Evolution Summary Card
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_hq_studio_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.NAV_HQ_STUDIO,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair(TagAr.FOUNDER_CUSTOM_TITLE, "${run.founderCustomization.displayNameAr} (${run.founderCustomization.trait.labelAr})")
                    InfoPair(TagAr.HQ_OFFICE_EVOLUTION_TITLE, com.deathvalleyos.game.sim.CustomizationData.chapterOfficeStageTitleAr(run.chapter))
                    InfoPair(TagAr.HQ_UPGRADES_TITLE, "${TagAr.bidiIsolate(run.officeCustomization.installedUpgrades.size.toString())} / ${TagAr.bidiIsolate(com.deathvalleyos.game.sim.CustomizationData.officeUpgrades.size.toString())}")
                    OutlinedButton(
                        onClick = onOpenHqStudio,
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_hq_studio_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_HQ_STUDIO_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Quarterly Financial Reports & Investor Boardroom Summary Card
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_boardroom_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.NAV_BOARDROOM,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair(TagAr.BOARD_VALUATION_LABEL, TagAr.formatCurrencyAr(SimEngine.computeCompanyValuation(run)))
                    InfoPair(TagAr.BOARD_CONFIDENCE_LABEL, "${TagAr.bidiIsolate(SimEngine.computeInvestorConfidence(run).toString())}%")
                    InfoPair(TagAr.BOARD_EQUITY_INVESTORS_LABEL, "${TagAr.bidiIsolate(run.investorEquityPercent.toString())}%")
                    Button(
                        onClick = onOpenBoardroom,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_boardroom_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_BOARDROOM_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Grand Hall of Fame & Legacy Summary Card
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_hall_of_fame_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.NAV_HALL_OF_FAME,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair("الرتبة القيادية", hallSummary.rank.titleAr)
                    InfoPair(TagAr.HALL_OF_FAME_CUMULATIVE_LABEL, TagAr.bidiIsolate(hallSummary.cumulativePoints.toString()))
                    InfoPair(
                        TagAr.HALL_OF_FAME_MEDALS_TITLE,
                        "${TagAr.bidiIsolate(hallSummary.unlockedMedalIds.size.toString())} / ${TagAr.bidiIsolate(hallSummary.medals.size.toString())}",
                    )
                    Button(
                        onClick = onOpenHallOfFame,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                        border = BorderStroke(1.2.dp, palette.goldGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_hall_of_fame_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_HALL_OF_FAME_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Company Geographic Expansion Footprint Summary
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_expansion_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.COMPANY_EXPANSION_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair(
                        TagAr.MAP_EXPANSION_FOOTPRINT,
                        "${TagAr.bidiIsolate("${footprint.activeCount}/${footprint.totalCount}")} (${TagAr.bidiIsolate(footprint.coveragePercent.toString())}%)",
                    )
                    InfoPair(TagAr.MAP_MONTHLY_REV_BONUS, "+${TagAr.formatCurrencyAr(footprint.totalMonthlyRevenueBonus)}")
                    InfoPair(TagAr.MAP_MONTHLY_BURN_COST, TagAr.formatCurrencyAr(footprint.totalMonthlyBurnCost))
                    val activeNames = run.expandedLocationIds.mapNotNull { StrategicMapData.findById(it)?.shortNameAr }
                    if (activeNames.isNotEmpty()) {
                        Text(
                            text = "المواقع النشطة: ${activeNames.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenExpansionMap,
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_expansion_map_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_MAP_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            run.rivals.forEach { rival ->
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("المنافس المباشر: ${rival.companyNameAr} (${rival.nameAr})", style = MaterialTheme.typography.titleSmall, color = palette.terracotta, fontWeight = FontWeight.Bold)
                        Text("الحصة السوقية المقدّرة: ${TagAr.bidiIsolate(rival.marketShare.toString())}%", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                        Text(rival.lastMoveAr, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    }
                }
            }

            // Tactical Rival Counter-Moves (once per chapter)
            if (run.rivals.isNotEmpty() && !run.gameOver) {
                val usedInChapter = SimEngine.hasUsedRivalCounterInChapter(run)
                val canRetention = SimEngine.canExecuteRivalCounterMove(run, RivalCounterMoveType.CUSTOMER_RETENTION)
                val canQuality = SimEngine.canExecuteRivalCounterMove(run, RivalCounterMoveType.QUALITY_SPRINT)

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.steelHeader),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rival_counter_panel"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = TagAr.RIVAL_COUNTER_TITLE,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        if (usedInChapter) {
                            Surface(
                                color = palette.steelHeader,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.goldTrim),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rival_counter_used_badge"),
                            ) {
                                Text(
                                    text = TagAr.RIVAL_COUNTER_DONE_BADGE,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.goldGlow,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        } else {
                            Surface(
                                onClick = { if (canRetention) onExecuteRivalCounterMove(RivalCounterMoveType.CUSTOMER_RETENTION) },
                                enabled = canRetention,
                                color = if (canRetention) palette.steelHeader else palette.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, if (canRetention) palette.goldTrim else palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("rival_move_retention_button"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = TagAr.RIVAL_MOVE_RETENTION_LABEL,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (canRetention) palette.onSteel else palette.inkMuted,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = TagAr.RIVAL_MOVE_RETENTION_DESC,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (canRetention) palette.goldGlow else palette.inkMuted,
                                    )
                                }
                            }
                            Surface(
                                onClick = { if (canQuality) onExecuteRivalCounterMove(RivalCounterMoveType.QUALITY_SPRINT) },
                                enabled = canQuality,
                                color = if (canQuality) palette.surface else palette.background,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, if (canQuality) palette.goldTrim else palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("rival_move_quality_button"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = TagAr.RIVAL_MOVE_QUALITY_LABEL,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (canQuality) palette.ink else palette.inkMuted,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = TagAr.RIVAL_MOVE_QUALITY_DESC,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.inkMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (run.historyMarks.isNotEmpty()) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("الآثار الدائمة في الشركة", style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                        run.historyMarks.forEach { mark ->
                            Text("• ${historyMarkLabel(mark)}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        }
                    }
                }
            }

            if (run.marketLog.isNotEmpty()) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("سجل السوق والأزمات", style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                        run.marketLog.asReversed().take(6).forEach { log ->
                            Text("• $log", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeamScreen(
    uiState: GameUiState,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.TEAM] ?: ScreenState.SUCCESS

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("team_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("الأشخاص والذاكرة المتراكمة", style = MaterialTheme.typography.headlineSmall, color = palette.ink)

        if (screenState != ScreenState.SUCCESS && screenState != ScreenState.PARTIAL) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else {
            run.people.forEach { person ->
                PersonMemoryCard(person = person)
            }
        }
    }
}

@Composable
private fun PersonMemoryCard(person: PersonRecord) {
    val palette = LocalDvosPalette.current
    val stanceColor = when {
        person.memory.stance >= 60 -> palette.teal
        person.memory.stance >= 35 -> palette.amber
        else -> palette.terracotta
    }
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, if (person.memory.leftCompany) palette.terracotta else palette.goldTrim),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(person.nameAr, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                Surface(
                    color = if (person.isEmployee) palette.steelHeader else palette.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = if (person.isEmployee) "موظف" else "طرف مؤثّر",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (person.isEmployee) palette.goldGlow else palette.ink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(person.roleAr, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            InfoPair("الموقف والثقة", "${TagAr.bidiIsolate(person.memory.stance.toString())} / 100")
            LinearProgressIndicator(
                progress = { (person.memory.stance / 100f).coerceIn(0.05f, 1f) },
                color = stanceColor,
                trackColor = palette.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            if (person.isEmployee) {
                InfoPair("الراتب الشهري", TagAr.formatCurrencyAr(person.salary))
                InfoPair("المعنويات", "${TagAr.bidiIsolate(person.morale.toString())} / 100")
            }
            if (person.memory.unkeptPromises.isNotEmpty()) {
                Text(
                    text = "وعود معلّقة: ${person.memory.unkeptPromises.joinToString("، ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.terracotta,
                )
            }
            if (person.memory.lastSpokenLineAr.isNotBlank()) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "آخر ما قاله: «${person.memory.lastSpokenLineAr}»",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.ink,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreAndSettingsScreen(
    uiState: GameUiState,
    onSelectSubDestination: (AppDestination) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetSoundMuted: (Boolean) -> Unit,
    onSetSfxDecisions: (Boolean) -> Unit,
    onSetSfxEvents: (Boolean) -> Unit,
    onSetSfxNotifications: (Boolean) -> Unit,
    onPreviewCue: (GameAudioAndHaptics.Cue) -> Unit,
    onSetLoopMode: (LoopMode) -> Unit,
    onSetWorldPref: (WorldQualityPreference) -> Unit,
    onExportLog: () -> Unit,
    onPreviewScreenState: (AppDestination, ScreenState) -> Unit,
    onNewRun: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val settings = uiState.settings

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("more_settings_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(TagAr.NAV_SETTINGS, style = MaterialTheme.typography.headlineSmall, color = palette.ink)

        ScreenStateCard(state = ScreenState.OFFLINE)

        // Sub-tabs for Timeline & Archive destinations
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.TIMELINE) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_timeline_tab"),
            ) {
                Text(TagAr.NAV_TIMELINE, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.ARCHIVE) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_archive_tab"),
            ) {
                Text(TagAr.NAV_ARCHIVE, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.ANALYTICS) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_analytics_tab"),
            ) {
                Text(TagAr.NAV_ANALYTICS, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.MISSIONS) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_missions_tab"),
            ) {
                Text(TagAr.NAV_MISSIONS, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.HQ_STUDIO) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_hq_studio_tab"),
            ) {
                Text(TagAr.NAV_HQ_STUDIO, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.BOARDROOM) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_boardroom_tab"),
            ) {
                Text(TagAr.NAV_BOARDROOM, style = MaterialTheme.typography.labelLarge)
            }
        }
        OutlinedButton(
            onClick = { onSelectSubDestination(AppDestination.HALL_OF_FAME) },
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_hall_of_fame_tab"),
        ) {
            Text(TagAr.NAV_HALL_OF_FAME, style = MaterialTheme.typography.labelLarge)
        }

        // Preferences
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingToggleRow(
                    title = TagAr.SETTINGS_THEME_CHARCOAL,
                    checked = settings.themeMode == ThemeMode.CHARCOAL,
                    onCheckedChange = { onSetTheme(if (it) ThemeMode.CHARCOAL else ThemeMode.DAYLIGHT) },
                    tag = "toggle_theme",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_REDUCED_MOTION,
                    checked = settings.reducedMotion,
                    onCheckedChange = onSetReducedMotion,
                    tag = "toggle_reduced_motion",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SOUND_MUTE,
                    checked = settings.soundMuted,
                    onCheckedChange = onSetSoundMuted,
                    tag = "toggle_sound_mute",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SFX_DECISIONS,
                    checked = settings.sfxDecisionsEnabled,
                    onCheckedChange = onSetSfxDecisions,
                    tag = "toggle_sfx_decisions",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SFX_EVENTS,
                    checked = settings.sfxEventsEnabled,
                    onCheckedChange = onSetSfxEvents,
                    tag = "toggle_sfx_events",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SFX_NOTIFICATIONS,
                    checked = settings.sfxNotificationsEnabled,
                    onCheckedChange = onSetSfxNotifications,
                    tag = "toggle_sfx_notifications",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_LOOP_TEXT_FIRST,
                    checked = settings.loopMode == LoopMode.FREE_TEXT_FIRST,
                    onCheckedChange = { onSetLoopMode(if (it) LoopMode.FREE_TEXT_FIRST else LoopMode.CARD_FIRST) },
                    tag = "toggle_loop_mode",
                )
                SettingToggleRow(
                    title = "فرض العرض ثنائي الأبعاد (${TagAr.WORLD_MODE_2D})",
                    checked = settings.worldQualityPref == WorldQualityPreference.FORCE_2D,
                    onCheckedChange = { onSetWorldPref(if (it) WorldQualityPreference.FORCE_2D else WorldQualityPreference.AUTO) },
                    tag = "toggle_world_2d",
                )

                Text(
                    text = TagAr.SETTINGS_SFX_PREVIEW_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { onPreviewCue(GameAudioAndHaptics.Cue.DECISION_CALM) },
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sfx_preview_decision"),
                    ) {
                        Text(TagAr.SETTINGS_SFX_PREVIEW_DECISION, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onPreviewCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION) },
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sfx_preview_event"),
                    ) {
                        Text(TagAr.SETTINGS_SFX_PREVIEW_EVENT, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onPreviewCue(GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE) },
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sfx_preview_notification"),
                    ) {
                        Text(TagAr.SETTINGS_SFX_PREVIEW_NOTIFICATION, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (uiState.sfxNoticeAr != null) {
                    Text(
                        text = uiState.sfxNoticeAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.terracotta,
                        modifier = Modifier.testTag("sfx_muted_notice"),
                    )
                }
            }
        }

        // Local Session Export & Reset
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportLog,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_log_button"),
            ) {
                Text(TagAr.SETTINGS_EXPORT_LOG, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onNewRun,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reset_run_button"),
            ) {
                Text("جولة جديدة", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (uiState.exportedSessionLog != null) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "تم تجهيز سجل الجلسة محلياً (${TagAr.bidiIsolate(uiState.exportedSessionLog.length.toString())} حرفاً) دون أي إرسال شبكي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        // 5-Question Playtest Sheet (AC10)
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth().testTag("playtest_sheet"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(TagAr.PLAYTEST_SHEET_TITLE, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                val questions = listOf(
                    "١. هل فهمت قاعدة اللعب الأساسية خلال أول 30 ثانية دون قراءة دليل؟",
                    "٢. هل شعرت أن كل خيار في البطاقة يكلفك مورداً مقابل آخر؟",
                    "٣. قبل انتهاء الجولة أو الخسارة، هل توقّعت سبب الخطر قبل حدوثه بثلاثة أشهر؟",
                    "٤. هل بدت النصوص العربية والأرقام واضحة في ضوء النهار على شاشة 360 بكسل؟",
                    "٥. هل تذكر قراراً واحداً ترويه عن شخصيات الشركة بعد انتهاء الفصل الأول؟",
                )
                questions.forEach { q ->
                    Text(q, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                }
            }
        }

        // QA 8-State Inspector Strip restricted strictly to BuildConfig.DEBUG
        if (BuildConfig.DEBUG) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth().testTag("qa_state_inspector"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("معاينة حالات الشاشة الثماني (لشاشة القيادة)", style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScreenState.entries.forEach { state ->
                            FilterChip(
                                selected = uiState.tabStates[AppDestination.COMMAND] == state,
                                onClick = { onPreviewScreenState(AppDestination.COMMAND, state) },
                                label = { Text(state.labelAr, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    val palette = LocalDvosPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.ink,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
    HorizontalDivider(color = palette.hairline.copy(alpha = 0.5f))
}

@Composable
private fun InfoPair(label: String, value: String) {
    val palette = LocalDvosPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.SemiBold)
    }
}

internal fun historyMarkLabel(mark: HistoryMark): String = when (mark) {
    HistoryMark.EMPTY_CHAIR -> "مقعد شاغر بعد توتر الفريق"
    HistoryMark.FRAMED_MILESTONE -> "شهادة إنجاز معلّقة على الجدار"
    HistoryMark.RIVAL_BILLBOARD -> "لوحة المنافِسة مدار المقابلة للنافذة"
    HistoryMark.COFFEE_CLUTTER -> "أكواب قهوة متراكمة من ليالي السهر"
    HistoryMark.SERVER_PATCH -> "وحدة خادم منظَّمة بعد إصلاح الدين التقني"
}
