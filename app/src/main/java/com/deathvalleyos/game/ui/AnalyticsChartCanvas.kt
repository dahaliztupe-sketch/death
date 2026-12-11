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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal enum class AnalyticsChartMode(val labelAr: String) {
    RESOURCES(TagAr.ANALYTICS_MODE_RESOURCES),
    MARKET(TagAr.ANALYTICS_MODE_MARKET),
    PROFIT_BARS(TagAr.ANALYTICS_MODE_PROFIT_BARS),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChartLegendRow(mode: AnalyticsChartMode) {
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
internal fun InteractiveTimelineChart(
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
            val activePoint = points[selectedIndex.coerceIn(0, points.lastIndex)]
            val chartDescription = "رسم بياني تفاعلي (${mode.labelAr}): الشهر ${TagAr.bidiIsolate(activePoint.month.toString())}، السيولة ${TagAr.formatCurrencyAr(activePoint.cash)}، الإيراد ${TagAr.formatCurrencyAr(activePoint.revenue)}"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .semantics { contentDescription = chartDescription },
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

                    for (step in 0..4) {
                        val y = padV + plotH * (step / 4f)
                        drawLine(
                            color = palette.hairline.copy(alpha = 0.45f),
                            start = Offset(padH, y),
                            end = Offset(padH + plotW, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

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

                            drawSeriesLineWithProjection(points, { it.cash }, ::xForIndex, ::yFor, palette.teal, true, padV + plotH)
                            drawSeriesLineWithProjection(points, { it.revenue }, ::xForIndex, ::yFor, palette.primary, false, padV + plotH)
                            drawSeriesLineWithProjection(points, { it.burn }, ::xForIndex, ::yFor, palette.terracotta, false, padV + plotH)

                            drawSelectionIndicator(
                                selX = xForIndex(selectedIndex),
                                selY = yFor(points[selectedIndex].cash),
                                topY = padV,
                                bottomY = padV + plotH,
                                ringColor = palette.goldTrim,
                                dotColor = palette.teal,
                                lineColor = palette.ink.copy(alpha = 0.4f),
                            )
                        }
                        AnalyticsChartMode.MARKET -> {
                            fun yFor(v: Int): Float = padV + plotH - (v.coerceIn(0, 100) / 100f) * plotH
                            drawSeriesLineWithProjection(points, { it.pmf }, ::xForIndex, ::yFor, palette.teal, true, padV + plotH)
                            drawSeriesLineWithProjection(points, { it.techDebt }, ::xForIndex, ::yFor, palette.terracotta, false, padV + plotH)
                            drawSeriesLineWithProjection(points, { it.founderStability }, ::xForIndex, ::yFor, palette.amber, false, padV + plotH)

                            drawSelectionIndicator(
                                selX = xForIndex(selectedIndex),
                                selY = yFor(points[selectedIndex].pmf),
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
                Text("ش${TagAr.bidiIsolate(firstMonth.toString())}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                if (lastMonth > 15) Text("ش${TagAr.bidiIsolate("12")}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                if (lastMonth > 30) Text("ش${TagAr.bidiIsolate("24")}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                if (lastMonth > 46) Text("ش${TagAr.bidiIsolate("42")}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                Text("ش${TagAr.bidiIsolate(lastMonth.toString())}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
            }
        }
    }
}

private fun DrawScope.drawSeriesLineWithProjection(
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
        drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(xForIndex(0), yForValue(valueSelector(points[0]))))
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
                brush = Brush.verticalGradient(colors = listOf(color.copy(alpha = 0.24f), color.copy(alpha = 0.02f))),
            )
        }
        drawPath(path = solidPath, color = color, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
    }

    if (recordedEndIdx < points.lastIndex) {
        val dashPath = Path()
        for (i in recordedEndIdx..points.lastIndex) {
            val x = xForIndex(i)
            val y = yForValue(valueSelector(points[i]))
            if (i == recordedEndIdx) dashPath.moveTo(x, y) else dashPath.lineTo(x, y)
        }
        drawPath(
            path = dashPath,
            color = color.copy(alpha = 0.72f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)),
        )
    }
}

private fun DrawScope.drawSelectionIndicator(
    selX: Float,
    selY: Float,
    topY: Float,
    bottomY: Float,
    ringColor: Color,
    dotColor: Color,
    lineColor: Color,
) {
    drawLine(color = lineColor, start = Offset(selX, topY), end = Offset(selX, bottomY), strokeWidth = 1.4.dp.toPx())
    drawCircle(color = ringColor, radius = 7.dp.toPx(), center = Offset(selX, selY))
    drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = Offset(selX, selY))
}

@Composable
internal fun AnalyticsScrubTooltipCard(point: SimEngine.TimelineChartPoint) {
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
                Text("السيولة: ${TagAr.formatCurrencyAr(point.cash)}", style = MaterialTheme.typography.bodyMedium, color = palette.ink, modifier = Modifier.weight(1f))
                Text(
                    text = "صافي الربح: ${TagAr.formatCurrencyAr(point.netProfit)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (point.netProfit >= 0) palette.teal else palette.terracotta,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الإيراد: ${TagAr.formatCurrencyAr(point.revenue)}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.weight(1f))
                Text("الحرق: ${TagAr.formatCurrencyAr(point.burn)}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("السوق: ${TagAr.bidiIsolate(point.pmf.toString())} | الدين: ${TagAr.bidiIsolate(point.techDebt.toString())}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.weight(1f))
                Text("ثبات المؤسّس: ${TagAr.bidiIsolate(point.founderStability.toString())}%", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.weight(1f))
            }
        }
    }
}
