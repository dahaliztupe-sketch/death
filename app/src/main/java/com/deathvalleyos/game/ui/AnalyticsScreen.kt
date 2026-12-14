package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    uiState: GameUiState,
    onOpenMissions: () -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.ANALYTICS] ?: ScreenState.SUCCESS

    var projectTo60 by remember { mutableStateOf(false) }
    var chartMode by remember { mutableStateOf(AnalyticsChartMode.RESOURCES) }

    val recordedPoints = remember(
        run.metricsHistory,
        run.month,
        run.cash,
        run.monthlyRevenue,
        run.monthlyBurn,
        run.productMarketFit,
        run.techDebt,
        run.founder.health,
        run.founder.mental,
    ) {
        SimEngine.buildAnalyticsTimeline(run, projectTo60 = false)
    }
    val points = remember(run, projectTo60) {
        SimEngine.buildAnalyticsTimeline(run, projectTo60 = projectTo60)
    }

    val lastRecordedIdx = (recordedPoints.lastIndex).coerceAtLeast(0)
    var selectedIdx by remember { mutableIntStateOf(lastRecordedIdx) }
    LaunchedEffect(points.size, projectTo60) {
        selectedIdx = if (!projectTo60) {
            points.lastIndex.coerceAtLeast(0)
        } else {
            selectedIdx.coerceIn(0, points.lastIndex.coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("analytics_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Timeline,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.ANALYTICS_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.ANALYTICS_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }

        if (screenState == ScreenState.ERROR || screenState == ScreenState.DISABLED) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else if (screenState == ScreenState.EMPTY || points.isEmpty()) {
            ScreenStateCard(state = ScreenState.EMPTY)
        } else {
            val totalRevenue = recordedPoints.sumOf { it.revenue }
            val latestNetProfit = recordedPoints.lastOrNull()?.netProfit ?: (run.monthlyRevenue - run.monthlyBurn)
            val peakCash = recordedPoints.maxOfOrNull { it.cash } ?: run.cash

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalyticsKpiCard(
                    title = TagAr.ANALYTICS_KPI_TOTAL_REV,
                    value = TagAr.formatCurrencyAr(totalRevenue),
                    accent = palette.primary,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_total_rev"),
                )
                AnalyticsKpiCard(
                    title = TagAr.ANALYTICS_KPI_NET_PROFIT,
                    value = TagAr.formatCurrencyAr(latestNetProfit),
                    accent = if (latestNetProfit >= 0) palette.teal else palette.terracotta,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_net_profit"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalyticsKpiCard(
                    title = TagAr.ANALYTICS_KPI_PEAK_CASH,
                    value = TagAr.formatCurrencyAr(peakCash),
                    accent = palette.teal,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_peak_cash"),
                )
                AnalyticsKpiCard(
                    title = TagAr.ANALYTICS_KPI_MONTHS,
                    value = "${TagAr.bidiIsolate(recordedPoints.size.toString())} / ${TagAr.bidiIsolate(BalanceConfig.FULL_CAMPAIGN_MONTHS.toString())}",
                    accent = palette.amber,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_months"),
                )
            }

            val shiftGrades = run.activeShift?.completedGrades.orEmpty()
            val avgShiftScore = if (shiftGrades.isNotEmpty()) {
                "${TagAr.bidiIsolate((shiftGrades.sumOf { it.totalScore } / shiftGrades.size).toString())}%"
            } else {
                "--"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_helpdesk_kpi_card"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalyticsKpiCard(
                    title = TagAr.ANALYTICS_KPI_HELPDESK_AVG,
                    value = TagAr.bidiIsolate(run.resolvedTicketIds.size.toString()),
                    accent = palette.primary,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_resolved_tickets"),
                )
                AnalyticsKpiCard(
                    title = TagAr.ANALYTICS_KPI_SLA_SCORE,
                    value = avgShiftScore,
                    accent = palette.teal,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_shift_grade"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalyticsKpiCard(
                    title = TagAr.ANALYTICS_AUTOMATION_CREDITS_KPI,
                    value = TagAr.bidiIsolate(run.automationCredits.toString()),
                    accent = palette.teal,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_automation_credits"),
                )
                AnalyticsKpiCard(
                    title = TagAr.RECEIPT_DELEGATED_COUNT,
                    value = TagAr.bidiIsolate((run.activeShift?.delegatedRecords?.size ?: 0).toString()),
                    accent = palette.primary,
                    modifier = Modifier.weight(1f).testTag("analytics_kpi_delegated_tickets"),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = !projectTo60,
                    onClick = { projectTo60 = false },
                    label = { Text(TagAr.ANALYTICS_HORIZON_RECORDED, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_horizon_recorded"),
                )
                FilterChip(
                    selected = projectTo60,
                    onClick = { projectTo60 = true },
                    label = { Text(TagAr.ANALYTICS_HORIZON_PROJECTED, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_horizon_projected"),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = chartMode == AnalyticsChartMode.RESOURCES,
                    onClick = { chartMode = AnalyticsChartMode.RESOURCES },
                    label = { Text(AnalyticsChartMode.RESOURCES.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_mode_resources"),
                )
                FilterChip(
                    selected = chartMode == AnalyticsChartMode.MARKET,
                    onClick = { chartMode = AnalyticsChartMode.MARKET },
                    label = { Text(AnalyticsChartMode.MARKET.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_mode_market"),
                )
                FilterChip(
                    selected = chartMode == AnalyticsChartMode.PROFIT_BARS,
                    onClick = { chartMode = AnalyticsChartMode.PROFIT_BARS },
                    label = { Text(AnalyticsChartMode.PROFIT_BARS.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_mode_profit_bars"),
                )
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
                    ChartLegendRow(mode = chartMode)

                    InteractiveTimelineChart(
                        points = points,
                        mode = chartMode,
                        selectedIndex = selectedIdx.coerceIn(0, points.lastIndex),
                        onSelectIndex = { idx -> selectedIdx = idx },
                    )

                    Text(
                        text = TagAr.ANALYTICS_SCRUB_HINT,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                    )
                }
            }

            val clampedIdx = selectedIdx.coerceIn(0, points.lastIndex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_stepper_bar"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { if (clampedIdx > 0) selectedIdx = clampedIdx - 1 },
                    enabled = clampedIdx > 0,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("chart_prev_month_button"),
                ) {
                    Text(TagAr.CHART_PREV_MONTH_CTA, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { selectedIdx = lastRecordedIdx.coerceIn(0, points.lastIndex) },
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("chart_latest_month_button"),
                ) {
                    Text(TagAr.CHART_LATEST_MONTH_CTA, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { if (clampedIdx < points.lastIndex) selectedIdx = clampedIdx + 1 },
                    enabled = clampedIdx < points.lastIndex,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("chart_next_month_button"),
                ) {
                    Text(TagAr.CHART_NEXT_MONTH_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }

            val activePoint = points[clampedIdx]
            AnalyticsScrubTooltipCard(point = activePoint)

            val incidentFeed = run.activeShift?.incidentFeed.orEmpty()
            val delegatedRecords = run.activeShift?.delegatedRecords.orEmpty()
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_incident_log_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = TagAr.ANALYTICS_INCIDENT_LOG_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    if (incidentFeed.isEmpty() && delegatedRecords.isEmpty()) {
                        Text(
                            text = "لا توجد حوادث غرف أو تفويضات مسجلة في الوردية الجارية بعد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    } else {
                        incidentFeed.takeLast(6).reversed().forEach { inc ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${TagAr.bidiIsolate(inc.timestampAr)} • ${inc.messageAr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (inc.resolved) "مُعالج" else "نشط",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (inc.resolved) palette.teal else palette.terracotta,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        delegatedRecords.forEach { del ->
                            Text(
                                text = "• ${del.summaryAr}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primary,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onBackToCompany,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("analytics_back_button"),
            ) {
                Text("العودة إلى الشركة", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onOpenMissions,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("analytics_open_missions_button"),
            ) {
                Text(TagAr.NAV_MISSIONS, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, palette.goldTrim),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
