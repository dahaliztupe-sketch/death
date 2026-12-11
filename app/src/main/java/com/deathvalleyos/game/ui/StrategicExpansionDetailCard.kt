package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicLocationSpec
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
internal fun StrategicExpansionDetailCard(
    uiState: GameUiState,
    spec: StrategicLocationSpec,
    onExpandLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val isExpanded = spec.id in run.expandedLocationIds
    val canExpand = SimEngine.canExpandToLocation(run, spec.id)
    val footprint = StrategicMapData.summarizeFootprint(run.expandedLocationIds)

    val statusText = when {
        isExpanded -> TagAr.MAP_LOCATION_ACTIVE
        canExpand -> TagAr.MAP_LOCATION_READY
        else -> TagAr.MAP_LOCATION_LOCKED
    }
    val statusBg = when {
        isExpanded -> palette.teal
        canExpand -> palette.steelHeader
        else -> palette.terracotta
    }
    val statusFg = when {
        isExpanded -> palette.onPrimary
        canExpand -> palette.goldGlow
        else -> palette.onPrimary
    }

    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier.testTag("map_expansion_detail_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${TagAr.MAP_EXPANSION_FOOTPRINT}: ${TagAr.bidiIsolate("${footprint.activeCount}/${footprint.totalCount}")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "صافي: ${TagAr.formatCurrencyAr(footprint.netMonthlyImpact)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (footprint.netMonthlyImpact >= 0) palette.teal else palette.terracotta,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${spec.regionTypeAr} • ${spec.chapter.titleAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                    )
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = spec.strategicRoleAr,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink,
            )
            Text(
                text = spec.expansionBenefitAr,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )

            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ExpansionMetricRow(
                        label = TagAr.MAP_COST_LABEL,
                        value = if (spec.expansionCost == 0) "مفعَّل منذ التأسيس" else TagAr.formatCurrencyAr(spec.expansionCost),
                        valueColor = if (run.cash >= spec.expansionCost || isExpanded) palette.ink else palette.terracotta,
                    )
                    ExpansionMetricRow(
                        label = "الأثر الفوري",
                        value = StrategicMapData.formatImmediateImpactAr(spec),
                        valueColor = palette.ink,
                    )
                    ExpansionMetricRow(
                        label = TagAr.MAP_MONTHLY_REV_BONUS,
                        value = "+${TagAr.formatCurrencyAr(spec.monthlyRevenueBonus)}",
                        valueColor = palette.teal,
                    )
                    ExpansionMetricRow(
                        label = TagAr.MAP_MONTHLY_BURN_COST,
                        value = TagAr.formatCurrencyAr(spec.monthlyBurnCost),
                        valueColor = palette.inkMuted,
                    )
                    HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.35f))
                    val reqMet = run.month >= spec.minMonth && run.productMarketFit >= spec.minPmf
                    ExpansionMetricRow(
                        label = TagAr.MAP_REQUIREMENTS_LABEL,
                        value = "الشهر ${TagAr.bidiIsolate(spec.minMonth.toString())}+ • السوق ${TagAr.bidiIsolate(spec.minPmf.toString())}+",
                        valueColor = if (reqMet || isExpanded) palette.teal else palette.terracotta,
                    )
                }
            }

            if (isExpanded) {
                Surface(
                    color = palette.steelHeader,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_expanded_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = palette.goldGlow,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = TagAr.MAP_EXPANDED_BADGE,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.onSteel,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                Button(
                    onClick = { onExpandLocation(spec.id) },
                    enabled = canExpand,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.steelHeader,
                        contentColor = palette.onSteel,
                    ),
                    border = BorderStroke(1.5.dp, if (canExpand) palette.goldTrim else palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("expand_location_button"),
                ) {
                    Text(
                        text = "${TagAr.MAP_EXPAND_CTA} (${TagAr.formatCurrencyAr(spec.expansionCost)})",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpansionMetricRow(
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
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
