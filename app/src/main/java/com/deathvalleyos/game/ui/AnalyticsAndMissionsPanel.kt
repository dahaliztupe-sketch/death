package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.MissionCadence
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMissionSpec
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class AnalyticsChartMode(val labelAr: String) {
    RESOURCES(TagAr.ANALYTICS_MODE_RESOURCES),
    MARKET(TagAr.ANALYTICS_MODE_MARKET),
    PROFIT_BARS(TagAr.ANALYTICS_MODE_PROFIT_BARS),
}

private enum class MissionFilter(val labelAr: String) {
    ALL(TagAr.MISSIONS_FILTER_ALL),
    MONTHLY(TagAr.MISSIONS_FILTER_MONTHLY),
    ANNUAL(TagAr.MISSIONS_FILTER_ANNUAL),
}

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

    val recordedPoints = remember(run.metricsHistory, run.month, run.cash, run.monthlyRevenue, run.monthlyBurn, run.productMarketFit, run.techDebt, run.founder.health, run.founder.mental) {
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

            // Horizon Toggle (Recorded vs Projected to 60 months)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = !projectTo60,
                    onClick = { projectTo60 = false },
                    label = { Text(TagAr.ANALYTICS_HORIZON_RECORDED, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("analytics_horizon_recorded"),
                )
                FilterChip(
                    selected = projectTo60,
                    onClick = { projectTo60 = true },
                    label = { Text(TagAr.ANALYTICS_HORIZON_PROJECTED, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("analytics_horizon_projected"),
                )
            }

            // Series / Chart Mode Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = chartMode == AnalyticsChartMode.RESOURCES,
                    onClick = { chartMode = AnalyticsChartMode.RESOURCES },
                    label = { Text(AnalyticsChartMode.RESOURCES.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("analytics_mode_resources"),
                )
                FilterChip(
                    selected = chartMode == AnalyticsChartMode.MARKET,
                    onClick = { chartMode = AnalyticsChartMode.MARKET },
                    label = { Text(AnalyticsChartMode.MARKET.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("analytics_mode_market"),
                )
                FilterChip(
                    selected = chartMode == AnalyticsChartMode.PROFIT_BARS,
                    onClick = { chartMode = AnalyticsChartMode.PROFIT_BARS },
                    label = { Text(AnalyticsChartMode.PROFIT_BARS.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("analytics_mode_profit_bars"),
                )
            }

            // Interactive Chart Panel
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

            // Selected Month Scrubbing Detail Card
            val activePoint = points[selectedIdx.coerceIn(0, points.lastIndex)]
            AnalyticsScrubTooltipCard(point = activePoint)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartLegendRow(mode: AnalyticsChartMode) {
    val palette = LocalDvosPalette.current
    val items = when (mode) {
        AnalyticsChartMode.RESOURCES -> listOf(
            "السيولة" to palette.teal,
            "الإيراد الشهري" to palette.primary,
            "الحرق الشهري" to palette.terracotta,
        )
        AnalyticsChartMode.MARKET -> listOf(
            "ملاءمة السوق" to palette.teal,
            "الدين التقني" to palette.terracotta,
            "ثبات المؤسّس" to palette.amber,
        )
        AnalyticsChartMode.PROFIT_BARS -> listOf(
            "ربح موجب" to palette.teal,
            "عجز شهري" to palette.terracotta,
        )
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (label, color) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = color,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.size(10.dp),
                ) {}
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.ink,
                )
            }
        }
    }
}

@Composable
private fun InteractiveTimelineChart(
    points: List<SimEngine.TimelineChartPoint>,
    mode: AnalyticsChartMode,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
) {
    val palette = LocalDvosPalette.current
    val firstMonth = points.first().month
    val lastMonth = points.last().month

    fun updateSelection(xPos: Float, widthPx: Float) {
        if (points.size <= 1 || widthPx <= 0f) {
            onSelectIndex(0)
            return
        }
        val ratio = (xPos / widthPx).coerceIn(0f, 1f)
        val idx = (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
        onSelectIndex(idx)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("analytics_chart_canvas")
                        .pointerInput(points.size) {
                            detectTapGestures { offset ->
                                updateSelection(offset.x, size.width.toFloat())
                            }
                        }
                        .pointerInput(points.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                updateSelection(change.position.x, size.width.toFloat())
                            }
                        },
                ) {
                    val padH = 14.dp.toPx()
                    val padV = 14.dp.toPx()
                    val plotW = (size.width - padH * 2).coerceAtLeast(10f)
                    val plotH = (size.height - padV * 2).coerceAtLeast(10f)

                    // Horizontal grid guides
                    for (step in 0..4) {
                        val y = padV + plotH * (step / 4f)
                        drawLine(
                            color = palette.hairline.copy(alpha = 0.45f),
                            start = Offset(padH, y),
                            end = Offset(padH + plotW, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    // Chapter boundary vertical guides (Months 12, 24, 42)
                    if (points.size > 1) {
                        listOf(
                            BalanceConfig.CHAPTER_1_MONTHS,
                            BalanceConfig.CHAPTER_2_MONTHS,
                            BalanceConfig.CHAPTER_3_MONTHS,
                        ).forEach { boundary ->
                            val idx = points.indexOfFirst { it.month >= boundary }
                            if (idx > 0 && points[idx].month == boundary) {
                                val x = padH + plotW * (idx.toFloat() / (points.size - 1))
                                drawLine(
                                    color = palette.goldTrim.copy(alpha = 0.55f),
                                    start = Offset(x, padV),
                                    end = Offset(x, padV + plotH),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                                )
                            }
                        }
                    }

                    fun xForIndex(i: Int): Float = if (points.size <= 1) {
                        padH + plotW * 0.5f
                    } else {
                        padH + plotW * (i.toFloat() / (points.size - 1))
                    }

                    when (mode) {
                        AnalyticsChartMode.RESOURCES -> {
                            val allValues = points.flatMap { listOf(it.cash, it.revenue, it.burn) }
                            val minVal = min(0, allValues.minOrNull() ?: 0)
                            val maxVal = max(10_000, allValues.maxOrNull() ?: 100_000)
                            val span = (maxVal - minVal).coerceAtLeast(1)
                            fun yFor(v: Int): Float = padV + plotH - ((v - minVal).toFloat() / span) * plotH

                            drawSeriesLineWithProjection(
                                points = points,
                                valueSelector = { it.cash },
                                xForIndex = ::xForIndex,
                                yForValue = ::yFor,
                                color = palette.teal,
                                fillArea = true,
                                plotBottom = padV + plotH,
                            )
                            drawSeriesLineWithProjection(
                                points = points,
                                valueSelector = { it.revenue },
                                xForIndex = ::xForIndex,
                                yForValue = ::yFor,
                                color = palette.primary,
                                fillArea = false,
                                plotBottom = padV + plotH,
                            )
                            drawSeriesLineWithProjection(
                                points = points,
                                valueSelector = { it.burn },
                                xForIndex = ::xForIndex,
                                yForValue = ::yFor,
                                color = palette.terracotta,
                                fillArea = false,
                                plotBottom = padV + plotH,
                            )

                            val selX = xForIndex(selectedIndex)
                            val selY = yFor(points[selectedIndex].cash)
                            drawSelectionIndicator(
                                selX = selX,
                                selY = selY,
                                topY = padV,
                                bottomY = padV + plotH,
                                ringColor = palette.goldTrim,
                                dotColor = palette.teal,
                                lineColor = palette.ink.copy(alpha = 0.4f),
                            )
                        }
                        AnalyticsChartMode.MARKET -> {
                            fun yFor(v: Int): Float = padV + plotH - (v.coerceIn(0, 100) / 100f) * plotH
                            drawSeriesLineWithProjection(
                                points = points,
                                valueSelector = { it.pmf },
                                xForIndex = ::xForIndex,
                                yForValue = ::yFor,
                                color = palette.teal,
                                fillArea = true,
                                plotBottom = padV + plotH,
                            )
                            drawSeriesLineWithProjection(
                                points = points,
                                valueSelector = { it.techDebt },
                                xForIndex = ::xForIndex,
                                yForValue = ::yFor,
                                color = palette.terracotta,
                                fillArea = false,
                                plotBottom = padV + plotH,
                            )
                            drawSeriesLineWithProjection(
                                points = points,
                                valueSelector = { it.founderStability },
                                xForIndex = ::xForIndex,
                                yForValue = ::yFor,
                                color = palette.amber,
                                fillArea = false,
                                plotBottom = padV + plotH,
                            )

                            val selX = xForIndex(selectedIndex)
                            val selY = yFor(points[selectedIndex].pmf)
                            drawSelectionIndicator(
                                selX = selX,
                                selY = selY,
                                topY = padV,
                                bottomY = padV + plotH,
                                ringColor = palette.goldTrim,
                                dotColor = palette.teal,
                                lineColor = palette.ink.copy(alpha = 0.4f),
                            )
                        }
                        AnalyticsChartMode.PROFIT_BARS -> {
                            val minNet = min(0, points.minOfOrNull { it.netProfit } ?: 0)
                            val maxNet = max(0, points.maxOfOrNull { it.netProfit } ?: 5_000)
                            val maxAbs = max(2_000, max(abs(minNet), abs(maxNet)))
                            val span = (maxNet - minNet).coerceAtLeast(maxAbs)
                            val zeroY = padV + plotH * (maxNet.toFloat() / span.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)

                            // Zero baseline
                            drawLine(
                                color = palette.inkMuted,
                                start = Offset(padH, zeroY),
                                end = Offset(padH + plotW, zeroY),
                                strokeWidth = 1.5.dp.toPx(),
                            )

                            val stepW = plotW / points.size.coerceAtLeast(1)
                            val barW = (stepW * 0.66f).coerceIn(4.dp.toPx(), 24.dp.toPx())
                            points.forEachIndexed { idx, pt ->
                                val cx = if (points.size == 1) padH + plotW * 0.5f else padH + stepW * (idx + 0.5f)
                                val topOrBottomY = zeroY - (pt.netProfit.toFloat() / span) * plotH
                                val barTop = min(zeroY, topOrBottomY)
                                val barHeight = abs(zeroY - topOrBottomY).coerceAtLeast(3.dp.toPx())
                                val baseColor = if (pt.netProfit >= 0) palette.teal else palette.terracotta
                                val fillColor = if (pt.isProjected) baseColor.copy(alpha = 0.48f) else baseColor
                                drawRoundRect(
                                    color = fillColor,
                                    topLeft = Offset(cx - barW / 2f, barTop),
                                    size = Size(barW, barHeight),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                )
                                if (idx == selectedIndex) {
                                    drawRoundRect(
                                        color = palette.goldTrim,
                                        topLeft = Offset(cx - barW / 2f - 1.dp.toPx(), barTop - 1.dp.toPx()),
                                        size = Size(barW + 2.dp.toPx(), barHeight + 2.dp.toPx()),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "ش${TagAr.bidiIsolate(firstMonth.toString())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                )
                if (lastMonth > 15) {
                    Text(
                        text = "ش${TagAr.bidiIsolate("12")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                    )
                }
                if (lastMonth > 30) {
                    Text(
                        text = "ش${TagAr.bidiIsolate("24")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                    )
                }
                if (lastMonth > 46) {
                    Text(
                        text = "ش${TagAr.bidiIsolate("42")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                    )
                }
                Text(
                    text = "ش${TagAr.bidiIsolate(lastMonth.toString())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSeriesLineWithProjection(
    points: List<SimEngine.TimelineChartPoint>,
    valueSelector: (SimEngine.TimelineChartPoint) -> Int,
    xForIndex: (Int) -> Float,
    yForValue: (Int) -> Float,
    color: Color,
    fillArea: Boolean,
    plotBottom: Float,
) {
    if (points.isEmpty()) return
    val recordedEndIdx = points.indexOfLast { !it.isProjected }.coerceAtLeast(0)

    if (recordedEndIdx == 0) {
        val cx = xForIndex(0)
        val cy = yForValue(valueSelector(points[0]))
        drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(cx, cy))
    } else {
        val solidPath = Path()
        val areaPath = Path()
        for (i in 0..recordedEndIdx) {
            val x = xForIndex(i)
            val y = yForValue(valueSelector(points[i]))
            if (i == 0) {
                solidPath.moveTo(x, y)
                areaPath.moveTo(x, plotBottom)
                areaPath.lineTo(x, y)
            } else {
                solidPath.lineTo(x, y)
                areaPath.lineTo(x, y)
            }
        }
        if (fillArea) {
            areaPath.lineTo(xForIndex(recordedEndIdx), plotBottom)
            areaPath.close()
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(color.copy(alpha = 0.24f), color.copy(alpha = 0.02f)),
                ),
            )
        }
        drawPath(
            path = solidPath,
            color = color,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    if (recordedEndIdx < points.lastIndex) {
        val dashPath = Path()
        for (i in recordedEndIdx..points.lastIndex) {
            val x = xForIndex(i)
            val y = yForValue(valueSelector(points[i]))
            if (i == recordedEndIdx) {
                dashPath.moveTo(x, y)
            } else {
                dashPath.lineTo(x, y)
            }
        }
        drawPath(
            path = dashPath,
            color = color.copy(alpha = 0.72f),
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            ),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSelectionIndicator(
    selX: Float,
    selY: Float,
    topY: Float,
    bottomY: Float,
    ringColor: Color,
    dotColor: Color,
    lineColor: Color,
) {
    drawLine(
        color = lineColor,
        start = Offset(selX, topY),
        end = Offset(selX, bottomY),
        strokeWidth = 1.4.dp.toPx(),
    )
    drawCircle(
        color = ringColor,
        radius = 7.dp.toPx(),
        center = Offset(selX, selY),
    )
    drawCircle(
        color = dotColor,
        radius = 4.5.dp.toPx(),
        center = Offset(selX, selY),
    )
}

@Composable
private fun AnalyticsScrubTooltipCard(point: SimEngine.TimelineChartPoint) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.steelHeader),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_scrub_tooltip"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${point.chapter.titleAr} • ${TagAr.formatMonthAr(point.month, BalanceConfig.FULL_CAMPAIGN_MONTHS)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = if (point.isProjected) palette.steelHeader else palette.teal,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = if (point.isProjected) "توقّع المسار" else "سجل فعلي",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (point.isProjected) palette.goldGlow else palette.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            HorizontalDivider(color = palette.hairline.copy(alpha = 0.5f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "السيولة: ${TagAr.formatCurrencyAr(point.cash)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "صافي الربح: ${TagAr.formatCurrencyAr(point.netProfit)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (point.netProfit >= 0) palette.teal else palette.terracotta,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الإيراد: ${TagAr.formatCurrencyAr(point.revenue)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "الحرق: ${TagAr.formatCurrencyAr(point.burn)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "السوق: ${TagAr.bidiIsolate(point.pmf.toString())} | الدين: ${TagAr.bidiIsolate(point.techDebt.toString())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "ثبات المؤسّس: ${TagAr.bidiIsolate(point.founderStability.toString())}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionsScreen(
    uiState: GameUiState,
    onClaimMission: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onBackToCommand: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.MISSIONS] ?: ScreenState.SUCCESS
    var activeFilter by remember { mutableStateOf(MissionFilter.ALL) }

    val allMissions = MissionsData.allMissions
    val claimedCount = run.claimedMissionIds.distinct().size
    val claimableCount = SimEngine.claimableMissions(run).size
    val filteredMissions = when (activeFilter) {
        MissionFilter.ALL -> allMissions
        MissionFilter.MONTHLY -> allMissions.filter { it.cadence == MissionCadence.MONTHLY }
        MissionFilter.ANNUAL -> allMissions.filter { it.cadence == MissionCadence.ANNUAL }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("missions_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = palette.amber,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.MISSIONS_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.MISSIONS_SUBTITLE,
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
        } else {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("missions_summary_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "المنجز: ${TagAr.bidiIsolate(claimedCount.toString())} / ${TagAr.bidiIsolate(allMissions.size.toString())}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "المرحلة: ${run.chapter.titleAr} • ${TagAr.formatMonthAr(run.month, BalanceConfig.FULL_CAMPAIGN_MONTHS)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                    Surface(
                        color = if (claimableCount > 0) palette.teal else palette.steelHeader,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.goldTrim),
                    ) {
                        Text(
                            text = if (claimableCount > 0) {
                                "${TagAr.bidiIsolate(claimableCount.toString())} ${TagAr.MISSIONS_STATUS_READY}"
                            } else {
                                TagAr.MISSIONS_STATUS_IN_PROGRESS
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (claimableCount > 0) palette.onPrimary else palette.goldGlow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = activeFilter == MissionFilter.ALL,
                    onClick = { activeFilter = MissionFilter.ALL },
                    label = { Text(MissionFilter.ALL.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("missions_filter_all"),
                )
                FilterChip(
                    selected = activeFilter == MissionFilter.MONTHLY,
                    onClick = { activeFilter = MissionFilter.MONTHLY },
                    label = { Text(MissionFilter.MONTHLY.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("missions_filter_monthly"),
                )
                FilterChip(
                    selected = activeFilter == MissionFilter.ANNUAL,
                    onClick = { activeFilter = MissionFilter.ANNUAL },
                    label = { Text(MissionFilter.ANNUAL.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("missions_filter_annual"),
                )
            }

            filteredMissions.forEach { spec ->
                val isClaimed = spec.id in run.claimedMissionIds
                val canClaim = SimEngine.canClaimMission(run, spec.id)
                MissionSpecCard(
                    spec = spec,
                    progress = MissionsData.progressFraction(run, spec),
                    progressLabel = MissionsData.progressLabelAr(run, spec),
                    isClaimed = isClaimed,
                    canClaim = canClaim,
                    onClaim = { onClaimMission(spec.id) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenAnalytics,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("missions_open_analytics_button"),
            ) {
                Text(TagAr.NAV_ANALYTICS, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBackToCommand,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("missions_back_button"),
            ) {
                Text("العودة إلى القيادة", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MissionSpecCard(
    spec: StrategicMissionSpec,
    progress: Float,
    progressLabel: String,
    isClaimed: Boolean,
    canClaim: Boolean,
    onClaim: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    val statusBg = when {
        isClaimed -> palette.steelHeader
        canClaim -> palette.teal
        else -> palette.surfaceVariant
    }
    val statusFg = when {
        isClaimed -> palette.goldGlow
        canClaim -> palette.onPrimary
        else -> palette.ink
    }
    val statusText = when {
        isClaimed -> TagAr.MISSIONS_STATUS_CLAIMED
        canClaim -> TagAr.MISSIONS_STATUS_READY
        else -> TagAr.MISSIONS_STATUS_IN_PROGRESS
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (canClaim) 2.dp else 1.4.dp,
            color = if (canClaim) palette.teal else palette.goldTrim,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mission_card_${spec.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = spec.cadence.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.ink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = spec.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = spec.descriptionAr,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
            Text(
                text = spec.periodLabelAr,
                style = MaterialTheme.typography.labelMedium,
                color = palette.primary,
            )

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = if (isClaimed || canClaim) palette.teal else palette.amber,
                trackColor = palette.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "المكافأة: ${spec.reward.summaryAr}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.teal,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (isClaimed) {
                Surface(
                    color = palette.steelHeader,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mission_claimed_${spec.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = palette.goldGlow,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = TagAr.MISSIONS_CLAIMED_BADGE,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.goldGlow,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else if (canClaim) {
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.steelHeader,
                        contentColor = palette.onSteel,
                    ),
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("claim_mission_${spec.id}"),
                ) {
                    Text(
                        text = TagAr.MISSIONS_CLAIM_CTA,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
