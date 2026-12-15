package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.InvestmentOption
import com.deathvalleyos.game.sim.MonthReceipt
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun MonthReceiptCard(
    receipt: MonthReceipt,
    onStamp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("month_receipt_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                        text = "${TagAr.RECEIPT_TITLE} — ${TagAr.formatMonthAr(receipt.month)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            // The month cannot advance until this is stamped, so the stamp sits under the title
            // instead of at the end of the ledger.
            Button(
                onClick = onStamp,
                colors = ButtonDefaults.buttonColors(containerColor = palette.stampTint, contentColor = palette.onPrimary),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("stamp_receipt_button"),
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(TagAr.RECEIPT_STAMP_CTA, style = MaterialTheme.typography.labelLarge)
            }
            HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.45f))
            if (receipt.expansionRevenue > 0) {
                ReceiptRow(
                    TagAr.RECEIPT_BASE_REVENUE,
                    TagAr.formatCurrencyAr(receipt.revenue - receipt.expansionRevenue),
                    palette.teal,
                )
                ReceiptRow(
                    TagAr.RECEIPT_EXPANSION_REVENUE,
                    "+${TagAr.formatCurrencyAr(receipt.expansionRevenue)}",
                    palette.teal,
                )
            } else {
                ReceiptRow(TagAr.RECEIPT_REVENUE, TagAr.formatCurrencyAr(receipt.revenue), palette.teal)
            }
            if (receipt.contractRevenue > 0) {
                ReceiptRow(
                    TagAr.RECEIPT_CONTRACT_REVENUE,
                    "+${TagAr.formatCurrencyAr(receipt.contractRevenue)}",
                    palette.teal,
                    valueModifier = Modifier.testTag("receipt_contract_revenue"),
                )
            }
            ReceiptRow(TagAr.RECEIPT_SALARIES, TagAr.formatCurrencyAr(-receipt.salaries), palette.ink)
            ReceiptRow(
                "${TagAr.RECEIPT_RENT} (${receipt.chapter.titleAr})",
                TagAr.formatCurrencyAr(-receipt.rent),
                palette.ink,
            )
            ReceiptRow(TagAr.RECEIPT_LIVING, TagAr.formatCurrencyAr(-receipt.founderLiving), palette.ink)
            if (receipt.expansionBurn > 0) {
                ReceiptRow(TagAr.RECEIPT_EXPANSION_BURN, TagAr.formatCurrencyAr(-receipt.expansionBurn), palette.ink)
            }
            if (receipt.securityGearBurn > 0) {
                ReceiptRow(
                    TagAr.RECEIPT_SECURITY_GEAR_BURN,
                    TagAr.formatCurrencyAr(-receipt.securityGearBurn),
                    palette.ink,
                    valueModifier = Modifier.testTag("receipt_security_gear_burn"),
                )
            }
            if (receipt.contractPenaltyCash > 0) {
                ReceiptRow(
                    TagAr.RECEIPT_CONTRACT_PENALTY,
                    TagAr.formatCurrencyAr(-receipt.contractPenaltyCash),
                    palette.terracotta,
                    valueModifier = Modifier.testTag("receipt_contract_penalty"),
                )
            }
            if (receipt.debtAndShockBurn > 0) {
                ReceiptRow(TagAr.RECEIPT_DEBT_SHOCK_BURN, TagAr.formatCurrencyAr(-receipt.debtAndShockBurn), palette.terracotta)
            }
            if (receipt.officeSavings > 0) {
                ReceiptRow(TagAr.RECEIPT_OFFICE_SAVINGS, "+${TagAr.formatCurrencyAr(receipt.officeSavings)}", palette.teal)
            }
            if (receipt.crisisCashDelta != 0) {
                val crisisSign = if (receipt.crisisCashDelta > 0) "+" else ""
                ReceiptRow(
                    TagAr.RECEIPT_CRISIS_IMPACT,
                    "$crisisSign${TagAr.formatCurrencyAr(receipt.crisisCashDelta)}",
                    if (receipt.crisisCashDelta >= 0) palette.teal else palette.terracotta,
                )
            }
            if (receipt.daysWorked > 0 || receipt.slaTotalCount > 0 || receipt.helpdeskCashDelta != 0 ||
                receipt.delegatedCount > 0 || receipt.automationSavings > 0 || receipt.slaPenaltyCash > 0
            ) {
                HorizontalDivider(color = palette.hairline.copy(alpha = 0.45f))
                if (receipt.daysWorked > 0) {
                    ReceiptRow(
                        TagAr.RECEIPT_DAYS_WORKED,
                        "${TagAr.bidiIsolate(receipt.daysWorked.toString())} أيام",
                        palette.primary,
                    )
                }
                if (receipt.slaTotalCount > 0) {
                    ReceiptRow(
                        TagAr.RECEIPT_SLA_SUMMARY,
                        TagAr.bidiIsolate("${receipt.slaPassedCount}/${receipt.slaTotalCount}"),
                        if (receipt.slaPassedCount == receipt.slaTotalCount) palette.teal else palette.amber,
                    )
                }
                if (receipt.delegatedCount > 0) {
                    ReceiptRow(
                        TagAr.RECEIPT_DELEGATED_COUNT,
                        "${TagAr.bidiIsolate(receipt.delegatedCount.toString())} تذاكر",
                        palette.primary,
                        valueModifier = Modifier.testTag("receipt_delegated_count"),
                    )
                }
                if (receipt.automationSavings > 0) {
                    ReceiptRow(
                        TagAr.RECEIPT_AUTOMATION_SAVINGS,
                        "+${TagAr.formatCurrencyAr(receipt.automationSavings)}",
                        palette.teal,
                        valueModifier = Modifier.testTag("receipt_automation_savings"),
                    )
                }
                if (receipt.slaPenaltyCash > 0) {
                    ReceiptRow(
                        TagAr.RECEIPT_SLA_PENALTY,
                        "${TagAr.formatCurrencyAr(-receipt.slaPenaltyCash)} (${TagAr.bidiIsolate(receipt.slaEscalatedCount.toString())})",
                        palette.terracotta,
                        valueModifier = Modifier.testTag("receipt_sla_penalty"),
                    )
                }
                if (receipt.helpdeskCashDelta != 0) {
                    val hdSign = if (receipt.helpdeskCashDelta > 0) "+" else ""
                    ReceiptRow(
                        TagAr.RECEIPT_HELPDESK_DELTA,
                        "$hdSign${TagAr.formatCurrencyAr(receipt.helpdeskCashDelta)}",
                        if (receipt.helpdeskCashDelta >= 0) palette.teal else palette.terracotta,
                    )
                }
            }
            HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.45f))
            ReceiptRow(
                TagAr.RECEIPT_NET,
                TagAr.formatCurrencyAr(receipt.netChange),
                if (receipt.netChange >= 0) palette.teal else palette.terracotta,
            )
            ReceiptRow(
                TagAr.RECEIPT_CASH_AFTER,
                TagAr.formatCurrencyAr(receipt.cashAfter),
                if (receipt.cashAfter > 0) palette.ink else palette.terracotta,
                valueModifier = Modifier.testTag("receipt_closing_cash"),
            )
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    amount: String,
    valueColor: Color,
    valueModifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        Text(text = amount, style = MaterialTheme.typography.titleSmall, color = valueColor, modifier = valueModifier)
    }
}

@Composable
fun InvestmentPickerCard(
    investments: List<InvestmentOption>,
    availableCash: Int,
    onChoose: (InvestmentOption?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("investment_picker_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = TagAr.INVESTMENT_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            // Declining is a real choice, not a footnote under the list.
            OutlinedButton(
                onClick = { onChoose(null) },
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("skip_investment_button"),
            ) {
                Text("الاحتفاظ بالسيولة دون استثمار هذا الشهر", style = MaterialTheme.typography.labelLarge)
            }
            investments.forEachIndexed { idx, inv ->
                val affordable = availableCash >= inv.costCash
                Surface(
                    onClick = { if (affordable) onChoose(inv) },
                    enabled = affordable,
                    color = if (affordable) palette.surfaceVariant else palette.background,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (affordable) palette.goldTrim else palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("investment_option_$idx"),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${inv.categoryAr}: ${inv.titleAr} (${TagAr.formatCurrencyAr(inv.costCash)})",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (affordable) palette.ink else palette.inkMuted,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = inv.effectWordsAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                }
            }
        }
    }
}
