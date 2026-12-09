package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicLocationSpec
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode
import kotlin.math.roundToInt

@Composable
fun StrategicMapExpansionSection(
    uiState: GameUiState,
    isWide: Boolean,
    onSelectLocation: (String) -> Unit,
    onExpandLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedSpec = StrategicMapData.findById(uiState.selectedStrategicLocationId)
        ?: StrategicMapData.locations.first()

    if (isWide) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            StrategicDesertMapBoard(
                uiState = uiState,
                isWide = true,
                selectedId = selectedSpec.id,
                onSelectLocation = onSelectLocation,
                modifier = Modifier.weight(1.05f),
            )
            StrategicExpansionDetailCard(
                uiState = uiState,
                spec = selectedSpec,
                onExpandLocation = onExpandLocation,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StrategicDesertMapBoard(
                uiState = uiState,
                isWide = false,
                selectedId = selectedSpec.id,
                onSelectLocation = onSelectLocation,
                modifier = Modifier.fillMaxWidth(),
            )
            StrategicExpansionDetailCard(
                uiState = uiState,
                spec = selectedSpec,
                onExpandLocation = onExpandLocation,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StrategicDesertMapBoard(
    uiState: GameUiState,
    isWide: Boolean,
    selectedId: String,
    onSelectLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val footprint = StrategicMapData.summarizeFootprint(run.expandedLocationIds)
    val hq = StrategicMapData.findById(StrategicMapData.STARTER_LOCATION_ID)
        ?: StrategicMapData.locations.first()

    Surface(
        color = palette.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier.testTag("map_strategic_canvas"),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.steelHeader)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = TagAr.MAP_STRATEGIC_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.onSteel,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    color = palette.steelHeaderLight,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = "${TagAr.bidiIsolate("${footprint.activeCount}/${footprint.totalCount}")} مواقع",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(palette.goldTrim),
            )

            // Keep map pin coordinate frame in LTR while internal labels keep native Arabic layout
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWide) 244.dp else 222.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_modern_desert_map_1796562022840),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (uiState.settings.themeMode == ThemeMode.CHARCOAL) {
                                    palette.background.copy(alpha = 0.60f)
                                } else {
                                    palette.background.copy(alpha = 0.22f)
                                },
                            ),
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val hqPt = Offset(size.width * hq.xFraction, size.height * hq.yFraction)
                        StrategicMapData.locations.filter { it.id != hq.id }.forEach { loc ->
                            val targetPt = Offset(size.width * loc.xFraction, size.height * loc.yFraction)
                            val expanded = loc.id in run.expandedLocationIds
                            val ready = SimEngine.canExpandToLocation(run, loc.id)
                            when {
                                expanded -> drawLine(
                                    color = palette.teal,
                                    start = hqPt,
                                    end = targetPt,
                                    strokeWidth = 3.5.dp.toPx(),
                                )
                                ready -> drawLine(
                                    color = palette.goldGlow,
                                    start = hqPt,
                                    end = targetPt,
                                    strokeWidth = 2.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                                )
                                else -> drawLine(
                                    color = palette.steelHeaderLight.copy(alpha = 0.6f),
                                    start = hqPt,
                                    end = targetPt,
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f),
                                )
                            }
                        }
                    }

                    val density = LocalDensity.current
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }
                    val nodeWidthPx = with(density) { 94.dp.toPx() }
                    val nodeHeightPx = with(density) { 58.dp.toPx() }
                    val padPx = with(density) { 6.dp.toPx() }

                    StrategicMapData.locations.forEach { loc ->
                        val isExpanded = loc.id in run.expandedLocationIds
                        val isReady = !isExpanded && SimEngine.canExpandToLocation(run, loc.id)
                        val isSelected = loc.id == selectedId
                        val rawX = (widthPx * loc.xFraction) - (nodeWidthPx / 2f)
                        val rawY = (heightPx * loc.yFraction) - (nodeHeightPx / 2f)
                        val clampedX = rawX.coerceIn(padPx, (widthPx - nodeWidthPx - padPx).coerceAtLeast(padPx)).roundToInt()
                        val clampedY = rawY.coerceIn(padPx, (heightPx - nodeHeightPx - padPx).coerceAtLeast(padPx)).roundToInt()

                        StrategicLocationPin(
                            spec = loc,
                            isExpanded = isExpanded,
                            isReady = isReady,
                            isSelected = isSelected,
                            onClick = { onSelectLocation(loc.id) },
                            modifier = Modifier.offset { IntOffset(clampedX, clampedY) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrategicLocationPin(
    spec: StrategicLocationSpec,
    isExpanded: Boolean,
    isReady: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val badgeBg = when {
        isExpanded -> palette.teal
        isReady -> palette.steelHeader
        else -> palette.steelHeaderLight
    }
    val ringColor = when {
        isSelected -> palette.goldGlow
        isExpanded -> palette.teal
        isReady -> palette.goldTrim
        else -> palette.hairline
    }
    val statusIcon: ImageVector = when (spec.id) {
        StrategicMapData.STARTER_LOCATION_ID -> Icons.Filled.Factory
        "loc_logistics_corridor" -> Icons.Filled.LocalShipping
        "loc_cloud_oasis" -> Icons.Filled.Dns
        "loc_capital_financial" -> Icons.Filled.AccountBalance
        "loc_desert_foundry" -> Icons.Filled.PrecisionManufacturing
        else -> Icons.Filled.Public
    }

    Column(
        modifier = modifier
            .widthIn(min = 84.dp, max = 104.dp)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("map_location_${spec.id}")
            .semantics { contentDescription = spec.nameAr },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(if (isSelected) 2.5.dp else 1.5.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = if (isExpanded) palette.onPrimary else palette.goldGlow,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (isExpanded) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = palette.goldGlow,
                    modifier = Modifier
                        .size(13.dp)
                        .background(palette.steelHeader, CircleShape),
                )
            } else if (!isReady) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = palette.onSteel,
                    modifier = Modifier
                        .size(13.dp)
                        .background(palette.steelHeader, CircleShape),
                )
            }
        }
        Surface(
            color = if (isSelected) palette.steelHeader else palette.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, if (isSelected) palette.goldGlow else palette.goldTrim),
        ) {
            Text(
                text = spec.shortNameAr,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) palette.onSteel else palette.ink,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun StrategicExpansionDetailCard(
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
            // Company expansion footprint summary header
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

            // Selected site title & region/status pills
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
    valueColor: androidx.compose.ui.graphics.Color,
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
