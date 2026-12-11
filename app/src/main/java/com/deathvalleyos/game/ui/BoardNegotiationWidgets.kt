package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BoardAndReportsData
import com.deathvalleyos.game.sim.BoardMeetingSession
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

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
