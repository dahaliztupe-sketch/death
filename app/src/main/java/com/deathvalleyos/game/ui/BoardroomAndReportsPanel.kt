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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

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
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("quarter_chip_${sess.quarterNumber}"),
                )
            }
        }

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
