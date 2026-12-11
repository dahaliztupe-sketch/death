package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BoardAndReportsData
import com.deathvalleyos.game.sim.BoardVerdict
import com.deathvalleyos.game.sim.InvestorProfile
import com.deathvalleyos.game.sim.QuarterlyFinancialReport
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
internal fun ReportKpiRow(
    label: String,
    value: String,
    valueColor: Color,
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
