package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@Composable
fun ModernAgeDesertMapBackdrop(
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Box(modifier = modifier.fillMaxSize()) {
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
                    if (themeMode == ThemeMode.CHARCOAL) {
                        palette.background.copy(alpha = 0.72f)
                    } else {
                        palette.background.copy(alpha = 0.16f)
                    },
                ),
        )
    }
}

@Composable
fun ModernAgeTopHudBar(
    uiState: GameUiState,
    isWide: Boolean,
    onPortraitClick: () -> Unit,
    onChapterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val world = run.toWorldViewState()
    val runway = run.runwayMonths()

    Surface(
        color = palette.steelHeader,
        shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .testTag("modern_age_top_hud"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Dynamic Founder Portrait Medallion synced with stability & burnoutScars
            val portraitRing = tierAccent(world.founderTier, palette.teal, palette.goldGlow, palette.terracotta)
            val founderMoodLabel = when (world.founderTier) {
                MeterTier.HEALTHY -> TagAr.FOUNDER_MOOD_STEADY
                MeterTier.WARNING -> TagAr.FOUNDER_MOOD_STRAINED
                MeterTier.DANGER -> TagAr.FOUNDER_MOOD_CRITICAL
            }
            val portraitSaturation = when (world.founderTier) {
                MeterTier.HEALTHY -> 1f
                MeterTier.WARNING -> 0.72f
                MeterTier.DANGER -> 0.35f
            }
            val portraitFilter = if (portraitSaturation < 1f) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(portraitSaturation) })
            } else {
                null
            }

            Column(
                modifier = Modifier.padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    contentAlignment = Alignment.TopEnd,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onPortraitClick)
                        .testTag("hud_founder_portrait")
                        .semantics {
                            contentDescription = "${TagAr.METER_FOUNDER}: ${run.founder.stability}% — $founderMoodLabel"
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(2.5.dp, portraitRing, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        FounderAvatarCanvas(
                            customization = run.founderCustomization,
                            tier = world.founderTier,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (run.founder.burnoutScars > 0 || run.retryCount > 0) {
                        val badgeCount = maxOf(run.founder.burnoutScars, run.retryCount)
                        Box(
                            modifier = Modifier
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(palette.terracotta)
                                .border(1.dp, palette.goldGlow, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = TagAr.bidiIsolate(badgeCount.toString()),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                val moodBg = if (world.founderTier == MeterTier.DANGER) palette.terracotta else palette.steelHeaderLight
                val moodText = if (world.founderTier == MeterTier.DANGER) palette.onPrimary else palette.goldGlow
                Surface(
                    color = moodBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, portraitRing),
                    modifier = Modifier.testTag("hud_founder_mood_badge"),
                ) {
                    Text(
                        text = founderMoodLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = moodText,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }

            // Governing Resource Strip (Cash, Market vs Debt, Founder Stability)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .testTag("governing_meters_bar"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val compactCash = if (!isWide && kotlin.math.abs(run.cash) >= 1_000) {
                    "${TagAr.bidiIsolate((run.cash / 1_000).toString())} ألف"
                } else {
                    TagAr.formatCurrencyAr(run.cash).replace(" وحدة", "")
                }
                HudResourcePill(
                    icon = Icons.Filled.MonetizationOn,
                    value = compactCash,
                    sub = if (isWide) TagAr.formatRunwayAr(runway) else "${TagAr.bidiIsolate(runway.toString())}ش",
                    tier = world.cashTier,
                    contentDesc = "${TagAr.METER_CASH}: ${TagAr.formatCurrencyAr(run.cash)}",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("meter_cash"),
                )
                HudResourcePill(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    value = "${TagAr.bidiIsolate(run.productMarketFit.toString())}/${TagAr.bidiIsolate(run.techDebt.toString())}",
                    sub = if (isWide) TagAr.METER_MARKET else "سوق/دين",
                    tier = world.marketTier,
                    contentDesc = "${TagAr.METER_MARKET}: ${run.productMarketFit}",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("meter_market"),
                )
                HudResourcePill(
                    icon = Icons.Filled.Shield,
                    value = "${TagAr.bidiIsolate(run.founder.stability.toString())}%",
                    sub = if (isWide) "${TagAr.bidiIsolate(run.activeEmployees().size.toString())} فريق" else "ثبات",
                    tier = world.founderTier,
                    contentDesc = "${TagAr.METER_FOUNDER}: ${run.founder.stability}%",
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("meter_founder"),
                )
            }

            // Chapter & Month Emblem Medallion (top-end)
            Surface(
                onClick = onChapterClick,
                color = palette.steelHeaderLight,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("hud_chapter_badge"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = run.chapter.titleAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = "${TagAr.bidiIsolate(run.month.toString())}/${TagAr.bidiIsolate(BalanceConfig.FULL_CAMPAIGN_MONTHS.toString())}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSteel,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HudResourcePill(
    icon: ImageVector,
    value: String,
    sub: String,
    tier: MeterTier,
    contentDesc: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val tierBg = when (tier) {
        MeterTier.HEALTHY -> palette.steelHeaderLight.copy(alpha = 0.94f)
        MeterTier.WARNING -> palette.steelHeaderLight.copy(alpha = 0.94f)
        MeterTier.DANGER -> palette.terracotta
    }
    val contentPrimary = if (tier == MeterTier.DANGER) palette.onPrimary else palette.onSteel
    val contentSecondary = if (tier == MeterTier.DANGER) palette.onPrimary else palette.goldGlow
    val border = when (tier) {
        MeterTier.HEALTHY -> palette.goldTrim.copy(alpha = 0.75f)
        MeterTier.WARNING -> palette.goldGlow
        MeterTier.DANGER -> palette.goldGlow
    }

    Surface(
        color = tierBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (tier == MeterTier.HEALTHY) 1.dp else 1.5.dp, border),
        modifier = modifier
            .heightIn(min = 44.dp)
            .semantics { contentDescription = contentDesc },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentSecondary,
                modifier = Modifier.size(16.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ModernAgeSideAlertsBar(
    uiState: GameUiState,
    onOpenTeamOrConversation: () -> Unit,
    onOpenThreatOrRival: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val world = run.toWorldViewState()
    val hasConversationOrPromises = run.beat == LoopBeat.CONVERSATION ||
        run.people.any { it.memory.unkeptPromises.isNotEmpty() }
    val hasThreatOrEdge = run.activeEdgeRescue != null ||
        run.activeEconomicShock != null ||
        run.beat == LoopBeat.ECONOMIC_SHOCK ||
        world.cashTier != MeterTier.HEALTHY ||
        world.marketTier == MeterTier.DANGER ||
        world.founderTier == MeterTier.DANGER

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        // Start corner medallion: team / messages
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                GoldMedallionButton(
                    icon = Icons.Filled.Mail,
                    label = if (hasConversationOrPromises) TagAr.ALERT_PROMISE_PENDING else TagAr.ALERT_CONVERSATION_BADGE,
                    selected = hasConversationOrPromises,
                    onClick = onOpenTeamOrConversation,
                    modifier = Modifier.testTag("side_alert_messages"),
                )
                if (hasConversationOrPromises) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(palette.amber)
                            .border(1.dp, palette.goldGlow, CircleShape),
                    )
                }
            }
        }

        // End corner medallion: threat / rival alert
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                GoldMedallionButton(
                    icon = if (hasThreatOrEdge) Icons.Filled.Warning else Icons.Filled.Campaign,
                    label = if (hasThreatOrEdge) TagAr.ALERT_EDGE_BADGE else TagAr.ALERT_RIVAL_PRESSURE,
                    selected = hasThreatOrEdge,
                    highlightPrimary = hasThreatOrEdge,
                    onClick = onOpenThreatOrRival,
                    modifier = Modifier.testTag("side_alert_threats"),
                )
                if (hasThreatOrEdge) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(palette.terracotta)
                            .border(1.dp, palette.goldGlow, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
fun ModernAgeBottomMedallionsBar(
    uiState: GameUiState,
    isWide: Boolean,
    onSelectDestination: (AppDestination) -> Unit,
    onToggleHub: () -> Unit,
    onToggleMap: () -> Unit,
    onStepAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("bottom_nav_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Bottom-Start Executive Medallions (Settings, Departments, Company, Team, Command)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GoldMedallionButton(
                icon = Icons.Filled.Menu,
                label = TagAr.NAV_MORE,
                selected = uiState.activeDestination == AppDestination.SETTINGS,
                onClick = { onSelectDestination(AppDestination.SETTINGS) },
                modifier = Modifier.testTag("nav_more"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.Apps,
                label = TagAr.ACTION_OPEN_HUB,
                selected = uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode == CommandSurfaceMode.DEPARTMENT_HUB,
                onClick = onToggleHub,
                modifier = Modifier.testTag("nav_departments"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.AccountBalance,
                label = TagAr.NAV_COMPANY,
                selected = uiState.activeDestination == AppDestination.COMPANY,
                onClick = { onSelectDestination(AppDestination.COMPANY) },
                modifier = Modifier.testTag("nav_company"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.Groups,
                label = TagAr.NAV_TEAM,
                selected = uiState.activeDestination == AppDestination.TEAM,
                onClick = { onSelectDestination(AppDestination.TEAM) },
                modifier = Modifier.testTag("nav_team"),
            )
            if (isWide) {
                GoldMedallionButton(
                    icon = Icons.Filled.History,
                    label = TagAr.NAV_TIMELINE,
                    selected = uiState.activeDestination == AppDestination.TIMELINE,
                    onClick = { onSelectDestination(AppDestination.TIMELINE) },
                    modifier = Modifier.testTag("nav_timeline"),
                )
            }
            GoldMedallionButton(
                icon = Icons.Filled.Dashboard,
                label = TagAr.NAV_COMMAND,
                selected = uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode == CommandSurfaceMode.ACTIVE_BEAT,
                onClick = { onSelectDestination(AppDestination.COMMAND) },
                modifier = Modifier.testTag("nav_command"),
            )
        }

        // Bottom-End Time / Map / Play Medallions
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isWide) {
                Surface(
                    color = palette.steelHeader.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                ) {
                    Text(
                        text = TagAr.formatMonthAr(run.month, BalanceConfig.FULL_CAMPAIGN_MONTHS),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSteel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            GoldMedallionButton(
                icon = Icons.Filled.Public,
                label = TagAr.ACTION_TOGGLE_MAP,
                selected = uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode == CommandSurfaceMode.MAP_ONLY,
                onClick = onToggleMap,
                modifier = Modifier.testTag("toggle_map_button"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.PlayArrow,
                label = TagAr.ACTION_STEP_MONTH,
                selected = false,
                highlightPrimary = true,
                onClick = onStepAction,
                modifier = Modifier.testTag("action_step_medallion"),
            )
        }
    }
}

@Composable
fun GoldMedallionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightPrimary: Boolean = false,
) {
    val palette = LocalDvosPalette.current
    val fillBrush = when {
        highlightPrimary -> Brush.verticalGradient(listOf(palette.goldGlow, palette.goldTrim))
        selected -> Brush.verticalGradient(listOf(palette.steelHeaderLight, palette.steelHeader))
        else -> Brush.verticalGradient(listOf(palette.surface, palette.surfaceVariant))
    }
    val iconTint = when {
        highlightPrimary -> Color(0xFF1A1816)
        selected -> palette.goldGlow
        else -> palette.steelHeader
    }
    val ringColor = if (selected || highlightPrimary) palette.goldGlow else palette.goldTrim

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(brush = fillBrush, shape = CircleShape)
            .border(width = if (selected) 2.5.dp else 1.5.dp, color = ringColor, shape = CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun FramedParchmentWindow(
    titleAr: String,
    onShowMap: () -> Unit,
    bottomTabsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    bodyContent: @Composable () -> Unit,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface.copy(alpha = 0.97f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, palette.steelHeader),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxSize()
            .border(1.dp, palette.goldTrim, RoundedCornerShape(14.dp))
            .testTag("parchment_modal_window"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Navy-steel & gold window header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.steelHeader)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Business,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = onShowMap,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("window_show_map_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = TagAr.ACTION_TOGGLE_MAP,
                        tint = palette.goldGlow,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(palette.goldTrim),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                bodyContent()
            }
            bottomTabsContent()
        }
    }
}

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
        // Strategic Geographic Locations Map & Company Expansion Details
        StrategicMapExpansionSection(
            uiState = uiState,
            isWide = isWide,
            onSelectLocation = onSelectLocation,
            onExpandLocation = onExpandLocation,
        )

        // Interactive Tactical Sector Pins positioned over the desert map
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

        // Compact live tactical world viewport & immediate dispatch controls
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

private fun tierAccent(tier: MeterTier, healthy: Color, warning: Color, danger: Color): Color =
    when (tier) {
        MeterTier.HEALTHY -> healthy
        MeterTier.WARNING -> warning
        MeterTier.DANGER -> danger
    }

