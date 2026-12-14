package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.ui.office.PixelOfficeCanvas
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@Composable
fun WorldHost(
    runState: RunState,
    themeMode: ThemeMode,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    isCollapsed: Boolean = false,
    onToggleCollapse: (() -> Unit)? = null,
    onZoneClick: ((String) -> Unit)? = null,
) {
    val palette = LocalDvosPalette.current
    val lighting = com.deathvalleyos.game.sim.CustomizationData.lightingProfileFor(
        runState.chapter,
        runState.officeCustomization.lightingPreset,
    )
    val activeZone = runState.activeShift?.activeTicket?.deviceKind?.let(
        com.deathvalleyos.game.ui.office.OfficeFloorData::zoneIdForDevice,
    )
    val activeZoneTitle = com.deathvalleyos.game.ui.office.OfficeFloorData.hqZones
        .firstOrNull { it.id == activeZone }?.titleAr
    val suffix = if (activeZoneTitle != null) " • $activeZoneTitle" else ""
    val headerText = "${runState.chapter.titleAr} • ${TagAr.formatMonthAr(runState.month, com.deathvalleyos.game.sim.BalanceConfig.FULL_CAMPAIGN_MONTHS)}$suffix"

    Column(modifier = modifier.fillMaxWidth()) {
        if (isCollapsed) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("world_host_collapsed"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (onToggleCollapse != null) {
                        androidx.compose.material3.TextButton(
                            onClick = onToggleCollapse,
                            modifier = Modifier.testTag("toggle_world_collapse_button"),
                        ) {
                            Text(
                                text = TagAr.WORLD_EXPAND_CTA,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(BorderStroke(1.2.dp, palette.goldTrim), RoundedCornerShape(10.dp))
                    .background(palette.worldFloor)
                    .testTag("world_host"),
            ) {
                PixelOfficeCanvas(
                    runState = runState,
                    themeMode = themeMode,
                    reducedMotion = reducedMotion,
                    onZoneClick = onZoneClick,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    Color(lighting.primaryBeamHex).copy(alpha = lighting.beamOpacity * 0.24f),
                                    Color.Transparent,
                                    Color(lighting.secondaryGlowHex).copy(alpha = lighting.beamOpacity * 0.16f),
                                ),
                            ),
                        ),
                )

                Surface(
                    color = palette.steelHeader.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .testTag("world_chapter_month_badge"),
                ) {
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                if (onToggleCollapse != null) {
                    Surface(
                        onClick = onToggleCollapse,
                        color = palette.steelHeader.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .testTag("toggle_world_collapse_button"),
                    ) {
                        Text(
                            text = TagAr.WORLD_COLLAPSE_CTA,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSteel,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GoverningMetersBar(
    runState: RunState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val world = runState.toWorldViewState()
    val runway = runState.runwayMonths()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("governing_meters_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MeterTile(
            label = TagAr.METER_CASH,
            valueText = TagAr.formatCurrencyAr(runState.cash),
            subText = TagAr.formatRunwayAr(runway),
            progress = (runway / 12f).coerceIn(0.05f, 1f),
            tier = world.cashTier,
            modifier = Modifier
                .weight(1f)
                .testTag("meter_cash"),
        )
        MeterTile(
            label = TagAr.METER_MARKET,
            valueText = "سوق ${TagAr.bidiIsolate(runState.productMarketFit.toString())}",
            subText = "دين ${TagAr.bidiIsolate(runState.techDebt.toString())}",
            progress = (runState.productMarketFit / 100f).coerceIn(0.05f, 1f),
            tier = world.marketTier,
            modifier = Modifier
                .weight(1f)
                .testTag("meter_market"),
        )
        MeterTile(
            label = TagAr.METER_FOUNDER,
            valueText = "${TagAr.bidiIsolate(runState.founder.stability.toString())}%",
            subText = tierLabelAr(world.founderTier),
            progress = (runState.founder.stability / 100f).coerceIn(0.05f, 1f),
            tier = world.founderTier,
            modifier = Modifier
                .weight(1f)
                .testTag("meter_founder"),
        )
    }
}

@Composable
private fun MeterTile(
    label: String,
    valueText: String,
    subText: String,
    progress: Float,
    tier: MeterTier,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val accent = when (tier) {
        MeterTier.HEALTHY -> palette.teal
        MeterTier.WARNING -> palette.amber
        MeterTier.DANGER -> palette.terracotta
    }
    val icon = when (tier) {
        MeterTier.HEALTHY -> Icons.Filled.CheckCircle
        MeterTier.WARNING -> Icons.Filled.Warning
        MeterTier.DANGER -> Icons.Filled.Error
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (tier == MeterTier.DANGER) palette.terracotta else palette.hairline),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = tierLabelAr(tier),
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.bodyMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = palette.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
fun ForecastThreatBanner(
    forecastLineAr: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("forecast_banner"),
    ) {
        Text(
            text = forecastLineAr,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.ink,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

private fun tierLabelAr(tier: MeterTier): String = when (tier) {
    MeterTier.HEALTHY -> TagAr.TIER_HEALTHY
    MeterTier.WARNING -> TagAr.TIER_WARNING
    MeterTier.DANGER -> TagAr.TIER_DANGER
}
