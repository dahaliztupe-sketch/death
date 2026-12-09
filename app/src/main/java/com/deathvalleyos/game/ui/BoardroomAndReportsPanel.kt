package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BoardAndReportsData
import com.deathvalleyos.game.sim.BoardMeetingSession
import com.deathvalleyos.game.sim.BoardVerdict
import com.deathvalleyos.game.sim.InvestorProfile
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.QuarterlyFinancialReport
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun QuarterlyReportCard(
    report: QuarterlyFinancialReport,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val verdictBg = when (report.verdict) {
        BoardVerdict.EXCEPTIONAL, BoardVerdict.SOLID -> palette.teal
        BoardVerdict.CAUTIOUS -> palette.steelHeader
        BoardVerdict.AT_RISK -> palette.terracotta
    }
    val verdictFg = when (report.verdict) {
        BoardVerdict.CAUTIOUS -> palette.goldGlow
        else -> palette.onPrimary
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${TagAr.BOARD_REPORT_TITLE} — ${BoardAndReportsData.quarterTitleAr(report.quarterNumber)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${BoardAndReportsData.quarterRangeAr(report.startMonth, report.endMonth)} • ${report.chapter.titleAr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )
                }
                Surface(
                    color = verdictBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = report.verdict.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = verdictFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.45f))

            ReportKpiRow(
                label = "إجمالي الإيراد الفصلي",
                value = TagAr.formatCurrencyAr(report.totalRevenue),
                valueColor = palette.teal,
            )
            ReportKpiRow(
                label = "إجمالي الحرق الفصلي",
                value = TagAr.formatCurrencyAr(report.totalBurn),
                valueColor = palette.ink,
            )
            ReportKpiRow(
                label = "صافي النتيجة الفصلية",
                value = TagAr.formatCurrencyAr(report.netProfit),
                valueColor = if (report.netProfit >= 0) palette.teal else palette.terracotta,
            )
            ReportKpiRow(
                label = TagAr.BOARD_VALUATION_LABEL,
                value = TagAr.formatCurrencyAr(report.valuationEstimate),
                valueColor = palette.primary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = TagAr.BOARD_CONFIDENCE_LABEL,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
                Text(
                    text = "${TagAr.bidiIsolate(report.investorConfidence.toString())}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
            }
            LinearProgressIndicator(
                progress = { (report.investorConfidence / 100f).coerceIn(0.05f, 1f) },
                color = if (report.investorConfidence >= 60) palette.teal else palette.terracotta,
                trackColor = palette.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )

            Text(
                text = "السوق ${TagAr.bidiIsolate(report.pmfAtClose.toString())} • الدين ${TagAr.bidiIsolate(report.techDebtAtClose.toString())} • الثبات ${TagAr.bidiIsolate(report.founderStability.toString())}%",
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted,
            )

            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = report.boardSummaryAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink,
                    modifier = Modifier.padding(10.dp),
                )
            }

            if (report.negotiationCompleted && report.negotiationOutcomeAr.isNotBlank()) {
                Surface(
                    color = palette.steelHeader,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldGlow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = report.negotiationOutcomeAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportKpiRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    val palette = LocalDvosPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun InvestorCouncilRow(
    investors: List<InvestorProfile>,
    isWide: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isWide) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            investors.forEachIndexed { idx, inv ->
                InvestorCouncilCard(
                    investor = inv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("investor_card_$idx"),
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            investors.forEachIndexed { idx, inv ->
                InvestorCouncilCard(
                    investor = inv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("investor_card_$idx"),
                )
            }
        }
    }
}

@Composable
private fun InvestorCouncilCard(
    investor: InvestorProfile,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, palette.goldTrim),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = investor.nameAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${TagAr.bidiIsolate(investor.confidence.toString())}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = investor.firmAr,
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted,
            )
            LinearProgressIndicator(
                progress = { (investor.confidence / 100f).coerceIn(0.08f, 1f) },
                color = if (investor.confidence >= 60) palette.teal else palette.terracotta,
                trackColor = palette.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
            )
            Text(
                text = investor.stanceNoteAr,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink,
            )
        }
    }
}

@Composable
fun BoardNegotiationProposals(
    session: BoardMeetingSession,
    canNegotiate: Boolean,
    canEquity: Boolean,
    equityPercent: Int,
    onNegotiate: (NegotiationStance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = TagAr.BOARD_NEGOTIATION_TITLE,
            style = MaterialTheme.typography.titleSmall,
            color = palette.ink,
            fontWeight = FontWeight.Bold,
        )

        if (!canNegotiate) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, palette.goldGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("board_quarter_settled_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = TagAr.BOARD_SETTLED_BADGE,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.goldGlow,
                            fontWeight = FontWeight.Bold,
                        )
                        if (session.report.negotiationOutcomeAr.isNotBlank()) {
                            Text(
                                text = session.report.negotiationOutcomeAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSteel,
                            )
                        }
                    }
                }
            }
        } else {
            if (!canEquity) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.terracotta),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${TagAr.BOARD_EQUITY_CAP_NOTE} (${TagAr.bidiIsolate("$equityPercent%")})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.terracotta,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            NegotiationProposalCard(
                stance = NegotiationStance.FAIR_ROUND,
                termsAr = "+${TagAr.formatCurrencyAr(session.recommendedRaiseCash)} مقابل تخفيف ${TagAr.bidiIsolate("${session.fairDilutionPercent}%")}",
                enabled = canEquity,
                isPrimary = true,
                onClick = { onNegotiate(NegotiationStance.FAIR_ROUND) },
                modifier = Modifier.testTag("board_option_fair"),
            )
            NegotiationProposalCard(
                stance = NegotiationStance.BOLD_VALUATION,
                termsAr = "+${TagAr.formatCurrencyAr(session.boldRaiseCash)} مقابل ${TagAr.bidiIsolate("${session.boldDilutionPercent}%")} • احتمال النجاح ${TagAr.bidiIsolate("${session.boldSuccessChancePercent}%")}",
                enabled = canEquity,
                isPrimary = false,
                onClick = { onNegotiate(NegotiationStance.BOLD_VALUATION) },
                modifier = Modifier.testTag("board_option_bold"),
            )
            NegotiationProposalCard(
                stance = NegotiationStance.VENTURE_DEBT,
                termsAr = "+${TagAr.formatCurrencyAr(session.bridgeCash)} دون بيع حصص • حرق إضافي ${TagAr.formatCurrencyAr(session.bridgeMonthlyBurnDelta)} شهرياً",
                enabled = true,
                isPrimary = false,
                onClick = { onNegotiate(NegotiationStance.VENTURE_DEBT) },
                modifier = Modifier.testTag("board_option_bridge"),
            )
            NegotiationProposalCard(
                stance = NegotiationStance.BOOTSTRAP_HOLD,
                termsAr = "دون بيع حصص • دعم معنويات الفريق وسمعة المؤسِّس",
                enabled = true,
                isPrimary = false,
                onClick = { onNegotiate(NegotiationStance.BOOTSTRAP_HOLD) },
                modifier = Modifier.testTag("board_option_bootstrap"),
            )
        }
    }
}

@Composable
private fun NegotiationProposalCard(
    stance: NegotiationStance,
    termsAr: String,
    enabled: Boolean,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val bgColor = when {
        !enabled -> palette.background
        isPrimary -> palette.steelHeader
        else -> palette.surfaceVariant
    }
    val titleColor = when {
        !enabled -> palette.inkMuted
        isPrimary -> palette.onSteel
        else -> palette.ink
    }
    val termsColor = when {
        !enabled -> palette.inkMuted
        isPrimary -> palette.goldGlow
        else -> palette.primary
    }

    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, if (enabled) palette.goldTrim else palette.hairline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stance.labelAr,
                style = MaterialTheme.typography.titleSmall,
                color = titleColor,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = termsAr,
                style = MaterialTheme.typography.labelLarge,
                color = termsColor,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stance.descriptionAr,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isPrimary && enabled) palette.onSteel.copy(alpha = 0.88f) else palette.inkMuted,
            )
        }
    }
}

@Composable
fun BoardMeetingCardView(
    session: BoardMeetingSession,
    canEquity: Boolean,
    equityPercent: Int,
    isWide: Boolean,
    onNegotiate: (NegotiationStance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("board_meeting_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldGlow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${TagAr.BOARD_MEETING_BADGE} — ${BoardAndReportsData.quarterTitleAr(session.quarterNumber)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            QuarterlyReportCard(report = session.report)
            InvestorCouncilRow(investors = session.investors, isWide = isWide)
            BoardNegotiationProposals(
                session = session,
                canNegotiate = true,
                canEquity = canEquity,
                equityPercent = equityPercent,
                onNegotiate = onNegotiate,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoardroomScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onNegotiateProposal: (NegotiationStance, Int) -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.BOARDROOM] ?: ScreenState.SUCCESS
    val currentQuarter = BoardAndReportsData.quarterForMonth(run.month)

    val sessionsByQuarter = remember(run.quarterlyReports, run.month, run.cash, run.productMarketFit, run.techDebt, run.investorEquityPercent) {
        val quarterNumbers = (run.quarterlyReports.map { it.quarterNumber } + currentQuarter).distinct().sorted()
        quarterNumbers.map { q ->
            val recorded = run.quarterlyReports.firstOrNull { it.quarterNumber == q }
            if (q == currentQuarter || recorded == null) {
                SimEngine.buildBoardMeetingSession(run, q)
            } else {
                SimEngine.buildBoardMeetingSession(run, q).copy(report = recorded)
            }
        }
    }
    var selectedQuarter by remember(currentQuarter) { mutableIntStateOf(currentQuarter) }
    val activeSession = sessionsByQuarter.firstOrNull { it.quarterNumber == selectedQuarter } ?: sessionsByQuarter.last()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("boardroom_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = TagAr.BOARDROOM_TITLE,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = TagAr.BOARDROOM_SUBTITLE,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.inkMuted,
        )

        if (screenState != ScreenState.SUCCESS && screenState != ScreenState.PARTIAL) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
            return
        }

        // Equity Ownership & Valuation Overview Card
        val founderEquity = (100 - run.investorEquityPercent).coerceIn(0, 100)
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("boardroom_equity_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${TagAr.BOARD_EQUITY_FOUNDER_LABEL}: ${TagAr.bidiIsolate("$founderEquity%")}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.teal,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${TagAr.BOARD_EQUITY_INVESTORS_LABEL}: ${TagAr.bidiIsolate("${run.investorEquityPercent}%")}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Dual-segment ownership bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, palette.goldTrim, RoundedCornerShape(6.dp)),
                ) {
                    if (founderEquity > 0) {
                        Box(
                            modifier = Modifier
                                .weight(founderEquity.toFloat())
                                .fillMaxHeight()
                                .background(palette.teal),
                        )
                    }
                    if (run.investorEquityPercent > 0) {
                        Box(
                            modifier = Modifier
                                .weight(run.investorEquityPercent.toFloat())
                                .fillMaxHeight()
                                .background(palette.amber),
                        )
                    }
                }

                ReportKpiRow(
                    label = TagAr.BOARD_VALUATION_LABEL,
                    value = TagAr.formatCurrencyAr(activeSession.report.valuationEstimate),
                    valueColor = palette.primary,
                )
            }
        }

        // Quarter selector chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            sessionsByQuarter.forEach { sess ->
                FilterChip(
                    selected = sess.quarterNumber == activeSession.quarterNumber,
                    onClick = { selectedQuarter = sess.quarterNumber },
                    label = {
                        Text(
                            text = BoardAndReportsData.quarterTitleAr(sess.quarterNumber),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    modifier = Modifier.testTag("quarter_chip_${sess.quarterNumber}"),
                )
            }
        }

        // Quarter-over-Quarter Revenue vs Burn Canvas Chart
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "مقارنة الإيراد والحرق الفصلي",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(palette.teal, RoundedCornerShape(2.dp)))
                            Text("الإيراد", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(palette.terracotta, RoundedCornerShape(2.dp)))
                            Text("الحرق", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .testTag("boardroom_report_chart"),
                ) {
                    val chartItems = sessionsByQuarter.takeLast(6)
                    val maxVal = chartItems.maxOfOrNull { maxOf(it.report.totalRevenue, it.report.totalBurn) }
                        ?.coerceAtLeast(1) ?: 1
                    val leftPad = 14.dp.toPx()
                    val rightPad = 14.dp.toPx()
                    val topPad = 12.dp.toPx()
                    val bottomPad = 18.dp.toPx()
                    val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal baseline gridlines
                    for (g in 0..2) {
                        val y = topPad + (usableH * g / 2f)
                        drawLine(
                            color = palette.hairline.copy(alpha = 0.55f),
                            start = Offset(leftPad, y),
                            end = Offset(size.width - rightPad, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    val groupW = usableW / chartItems.size.coerceAtLeast(1)
                    val barW = (groupW * 0.28f).coerceIn(10.dp.toPx(), 26.dp.toPx())
                    val gap = 4.dp.toPx()

                    chartItems.forEachIndexed { idx, sess ->
                        val groupCenter = leftPad + (idx + 0.5f) * groupW
                        val revH = (sess.report.totalRevenue.toFloat() / maxVal) * usableH
                        val burnH = (sess.report.totalBurn.toFloat() / maxVal) * usableH
                        val baseY = topPad + usableH

                        drawRoundRect(
                            color = palette.teal,
                            topLeft = Offset(groupCenter - barW - gap / 2f, baseY - revH),
                            size = Size(barW, revH.coerceAtLeast(3f)),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                        drawRoundRect(
                            color = palette.terracotta,
                            topLeft = Offset(groupCenter + gap / 2f, baseY - burnH),
                            size = Size(barW, burnH.coerceAtLeast(3f)),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                }
            }
        }

        QuarterlyReportCard(report = activeSession.report)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Groups, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
            Text(
                text = "أعضاء مجلس المستثمرين والممولين",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
        }
        InvestorCouncilRow(investors = activeSession.investors, isWide = isWide)

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("boardroom_negotiation_panel"),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                BoardNegotiationProposals(
                    session = activeSession,
                    canNegotiate = SimEngine.canNegotiateQuarter(run, activeSession.quarterNumber),
                    canEquity = SimEngine.canUseEquityRound(run),
                    equityPercent = run.investorEquityPercent,
                    onNegotiate = { stance -> onNegotiateProposal(stance, activeSession.quarterNumber) },
                )
            }
        }

        OutlinedButton(
            onClick = onBackToCompany,
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("boardroom_back_company_button"),
        ) {
            Text("العودة إلى ملف الشركة", style = MaterialTheme.typography.labelLarge)
        }
    }
}
