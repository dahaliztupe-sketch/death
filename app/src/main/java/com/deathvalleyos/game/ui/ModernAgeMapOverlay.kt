package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

private data class MapSectorPinSpec(
    val tag: String,
    val titleAr: String,
    val statusAr: String,
    val icon: ImageVector,
    val isAlert: Boolean,
    val onClick: () -> Unit,
)

@Composable
fun MapOverviewOverlay(
    uiState: GameUiState,
    isWide: Boolean,
    onFrameMeasured: (Double) -> Unit,
    onResumeDecision: () -> Unit,
    onOpenDepartments: () -> Unit,
    onOpenCompany: () -> Unit,
    onOpenTeam: () -> Unit,
    onSelectLocation: (String) -> Unit,
    onExpandLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val world = run.toWorldViewState()
    val rival = run.rivals.firstOrNull()

    val pins = listOf(
        MapSectorPinSpec(
            tag = "map_pin_hq",
            titleAr = TagAr.MAP_PIN_HQ,
            statusAr = "سوق ${TagAr.bidiIsolate(run.productMarketFit.toString())} / دين ${TagAr.bidiIsolate(run.techDebt.toString())}",
            icon = Icons.Filled.Factory,
            isAlert = world.marketTier == MeterTier.DANGER,
            onClick = onResumeDecision,
        ),
        MapSectorPinSpec(
            tag = "map_pin_treasury",
            titleAr = TagAr.MAP_PIN_TREASURY,
            statusAr = TagAr.formatRunwayAr(run.runwayMonths()),
            icon = Icons.Filled.AccountBalance,
            isAlert = world.cashTier == MeterTier.DANGER,
            onClick = onOpenCompany,
        ),
        MapSectorPinSpec(
            tag = "map_pin_rival",
            titleAr = TagAr.MAP_PIN_RIVAL,
            statusAr = if (rival != null) "${rival.companyNameAr} (${TagAr.bidiIsolate(rival.marketShare.toString())}%)" else "متابعة السوق",
            icon = Icons.Filled.Campaign,
            isAlert = (rival?.marketShare ?: 0) >= 30,
            onClick = onOpenCompany,
        ),
        MapSectorPinSpec(
            tag = "map_pin_team",
            titleAr = TagAr.MAP_PIN_TEAM,
            statusAr = "${TagAr.bidiIsolate(run.activeEmployees().size.toString())} • ثبات ${TagAr.bidiIsolate(run.founder.stability.toString())}%",
            icon = Icons.Filled.Groups,
            isAlert = world.founderTier == MeterTier.DANGER,
            onClick = onOpenTeam,
        ),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("map_overview_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StrategicMapExpansionSection(
            uiState = uiState,
            isWide = isWide,
            onSelectLocation = onSelectLocation,
            onExpandLocation = onExpandLocation,
        )

        Surface(
            color = palette.surface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("map_sectors_board"),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${TagAr.MAP_VIEW_LABEL} • ${run.chapter.titleAr}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                val columns = if (isWide) 4 else 2
                pins.chunked(columns).forEach { rowPins ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPins.forEach { pin ->
                            MapSectorPinCard(
                                spec = pin,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = palette.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WorldHost(
                    runState = run,
                    worldQuality = uiState.worldQuality,
                    themeMode = uiState.settings.themeMode,
                    reducedMotion = uiState.settings.reducedMotion,
                    autoDegradedNotice = uiState.autoDegradedNotice,
                    onFrameMeasured = onFrameMeasured,
                )
                ForecastThreatBanner(forecastLineAr = run.forecastLineAr)
                if (rival != null) {
                    Text(
                        text = "${rival.companyNameAr} (${TagAr.bidiIsolate(rival.marketShare.toString())}%): ${rival.lastMoveAr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.terracotta,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onResumeDecision,
                        color = palette.steelHeader,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, palette.goldTrim),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("map_resume_decision_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                            Text(
                                text = TagAr.DEPT_DECISION,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onSteel,
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenDepartments,
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, palette.goldTrim),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("map_open_hub_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                            Text(
                                text = TagAr.ACTION_OPEN_HUB,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapSectorPinCard(
    spec: MapSectorPinSpec,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val borderColor = if (spec.isAlert) palette.terracotta else palette.goldTrim
    val medallionBg = if (spec.isAlert) palette.terracotta else palette.steelHeader

    Surface(
        onClick = spec.onClick,
        color = palette.surfaceVariant.copy(alpha = 0.94f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .heightIn(min = 66.dp)
            .testTag(spec.tag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(medallionBg)
                    .border(1.5.dp, palette.goldGlow, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.titleAr,
                    tint = palette.goldGlow,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = spec.titleAr,
                style = MaterialTheme.typography.labelMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = spec.statusAr,
                style = MaterialTheme.typography.labelMedium,
                color = if (spec.isAlert) palette.terracotta else palette.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
