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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.MeterTier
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
                            colorFilter = portraitFilter,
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

private fun tierAccent(tier: MeterTier, healthy: Color, warning: Color, danger: Color): Color =
    when (tier) {
        MeterTier.HEALTHY -> healthy
        MeterTier.WARNING -> warning
        MeterTier.DANGER -> danger
    }
