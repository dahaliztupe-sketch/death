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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.office.PixelFounderPortraitCanvas
import com.deathvalleyos.game.ui.office.PixelPalette
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@Composable
fun ModernAgeDesertMapBackdrop(
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val pixel = PixelPalette.resolve(themeMode)
    val isDark = themeMode == ThemeMode.CHARCOAL
    val gridColor = if (isDark) {
        palette.primary.copy(alpha = 0.08f)
    } else {
        palette.hairline.copy(alpha = 0.45f)
    }
    val traceColor = if (isDark) {
        pixel.phosphorOk.copy(alpha = 0.14f)
    } else {
        palette.primary.copy(alpha = 0.12f)
    }

    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(palette.background, pixel.wallMid, palette.background)
                    } else {
                        listOf(palette.background, palette.worldFloor, palette.background)
                    },
                ),
            ),
    ) {
        val step = 36.dp.toPx().coerceAtLeast(24f)
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = gridColor,
                start = androidx.compose.ui.geometry.Offset(x, 0f),
                end = androidx.compose.ui.geometry.Offset(x, size.height),
                strokeWidth = 1f,
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = gridColor,
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += step
        }
        // Subtle enterprise NOC topology trace rings
        val center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.48f)
        drawCircle(
            color = traceColor,
            radius = minOf(size.width, size.height) * 0.36f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
        )
        drawCircle(
            color = traceColor.copy(alpha = traceColor.alpha * 0.65f),
            radius = minOf(size.width, size.height) * 0.54f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f),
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
    onToggleClockPause: () -> Unit = {},
    onCycleClockSpeed: () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val pixel = PixelPalette.resolve(uiState.settings.themeMode)
    val run = uiState.runState
    val world = run.toWorldViewState()
    val runway = run.runwayMonths()
    val shift = run.activeShift

    Surface(
        color = palette.steelHeader,
        shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp),
        border = BorderStroke(2.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .testTag("modern_age_top_hud"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val portraitRing = tierAccent(world.founderTier, pixel.phosphorOk, palette.goldGlow, palette.terracotta)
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
                                .clip(RoundedCornerShape(8.dp))
                                .border(2.dp, portraitRing, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            PixelFounderPortraitCanvas(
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
                        shape = RoundedCornerShape(4.dp),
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
                    val compactCash = if (isWide) {
                        TagAr.formatCurrencyAr(run.cash).replace(" وحدة", "")
                    } else {
                        compactHudCash(run.cash)
                    }
                    HudResourcePill(
                        compact = !isWide,
                        icon = Icons.Filled.MonetizationOn,
                        value = compactCash,
                        sub = when {
                            isWide -> TagAr.formatRunwayAr(runway)
                            kotlin.math.abs(run.cash) >= 1_000 -> "ألف · ${TagAr.bidiIsolate(runway.toString())}ش"
                            else -> "${TagAr.bidiIsolate(runway.toString())}ش"
                        },
                        tier = world.cashTier,
                        contentDesc = "${TagAr.METER_CASH}: ${TagAr.formatCurrencyAr(run.cash)}، ${TagAr.formatRunwayAr(runway)}",
                        textTag = "hud_cash_value",
                        modifier = Modifier
                            .weight(if (isWide) 1f else 1.15f)
                            .testTag("meter_cash"),
                    )
                    HudResourcePill(
                        compact = !isWide,
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        value = "${TagAr.bidiIsolate(run.productMarketFit.toString())}/${TagAr.bidiIsolate(run.techDebt.toString())}",
                        sub = if (isWide) TagAr.METER_MARKET else "سوق/دين",
                        tier = world.marketTier,
                        contentDesc = "${TagAr.METER_MARKET}: ${run.productMarketFit}، الدين التقني: ${run.techDebt}",
                        textTag = "hud_market_value",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meter_market"),
                    )
                    HudResourcePill(
                        compact = !isWide,
                        icon = Icons.Filled.Shield,
                        value = "${TagAr.bidiIsolate(run.founder.stability.toString())}%",
                        sub = if (isWide) "${TagAr.bidiIsolate(run.activeEmployees().size.toString())} فريق" else "ثبات",
                        tier = world.founderTier,
                        contentDesc = "${TagAr.METER_FOUNDER}: ${run.founder.stability}%",
                        textTag = "hud_founder_value",
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("meter_founder"),
                    )
                }

                Surface(
                    onClick = onChapterClick,
                    color = palette.steelHeaderLight,
                    shape = RoundedCornerShape(8.dp),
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

            val activeShift = shift
            if (activeShift != null &&
                uiState.activeDestination == com.deathvalleyos.game.state.AppDestination.COMMAND &&
                uiState.commandSurfaceMode == com.deathvalleyos.game.state.CommandSurfaceMode.ACTIVE_BEAT
            ) {
                val totalQ = activeShift.queueTicketIds.size
                val doneQ = activeShift.completedGrades.size
                val remainingQ = (totalQ - doneQ).coerceAtLeast(0)
                val avgGrade = if (activeShift.completedGrades.isEmpty()) {
                    null
                } else {
                    activeShift.completedGrades.sumOf { it.totalScore } / activeShift.completedGrades.size
                }
                val clockText = com.deathvalleyos.game.sim.SimEngine.formatWorkdayClock(activeShift.workdayMinute)
                val slaRemMin = (activeShift.slaSecondsRemaining / 60).coerceAtLeast(0)
                val slaRemSec = (activeShift.slaSecondsRemaining % 60).coerceAtLeast(0)
                val slaFormatted = "${slaRemMin.toString().padStart(2, '0')}:${slaRemSec.toString().padStart(2, '0')}"
                val monoStyle = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(pixel.monitorScreen)
                        .border(1.dp, palette.goldTrim.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("shift_status_bar"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val timerColor = when {
                        activeShift.slaSecondsRemaining <= 60 -> pixel.phosphorAlert
                        activeShift.clockPaused -> pixel.phosphorWarn
                        else -> palette.goldGlow
                    }
                    val queueText = TagAr.bidiIsolate("$remainingQ/$totalQ")
                    val dayText = TagAr.bidiIsolate("${activeShift.currentDayInMonth}/${activeShift.totalDaysInMonth}")
                    val gradeText = avgGrade?.let { TagAr.bidiIsolate("$it%") } ?: "--"
                    if (isWide) {
                        HudStatusText("${TagAr.SHIFT_QUEUE_BADGE}: $queueText • اليوم $dayText",
                            MaterialTheme.typography.labelMedium, pixel.phosphorOk, "hud_queue_depth")
                        HudStatusText("${TagAr.bidiIsolate(clockText)} | ${TagAr.bidiIsolate(slaFormatted)}",
                            monoStyle, timerColor, "hud_shift_clock")
                    } else {
                        Row(
                            modifier = Modifier.weight(1f).testTag("hud_shift_readouts"),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val compactStyle = MaterialTheme.typography.labelSmall
                            // One line, four short readouts: stacking them would make the HUD
                            // taller and push the first ticket row down at 360x640.
                            HudStatusText(dayText, compactStyle, pixel.phosphorOk, "hud_shift_day", "يوم $dayText")
                            HudStatusText(queueText, compactStyle, pixel.phosphorOk, "hud_queue_depth", "${TagAr.SHIFT_QUEUE_BADGE} $queueText")
                            HudStatusText(TagAr.bidiIsolate(clockText), monoStyle, palette.goldGlow, "hud_shift_clock", "الساعة $clockText")
                            HudStatusText(TagAr.bidiIsolate(slaFormatted), monoStyle, timerColor, "hud_shift_sla", "${TagAr.HELPDESK_SLA_PREFIX} $slaFormatted")
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            onClick = onToggleClockPause,
                            color = if (activeShift.clockPaused) palette.amber else palette.steelHeaderLight,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.goldTrim),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .testTag("clock_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Icon(
                                    imageVector = if (activeShift.clockPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (activeShift.clockPaused) "استئناف الساعة" else "إيقاف الساعة",
                                    tint = if (activeShift.clockPaused) palette.onPrimary else palette.goldGlow,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = onCycleClockSpeed,
                            color = palette.steelHeaderLight,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.goldTrim),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .then(if (isWide) Modifier.widthIn(min = 48.dp) else Modifier.width(52.dp))
                                .semantics { contentDescription = "سرعة الساعة: ${activeShift.clockSpeed} أضعاف" }
                                .testTag("clock_speed_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (isWide) 8.dp else 2.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (isWide) Icon(
                                    imageVector = Icons.Filled.Speed,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                HudStatusText(TagAr.bidiIsolate("${activeShift.clockSpeed}×"),
                                    monoStyle, palette.onSteel, "hud_clock_speed_value")
                            }
                        }
                        if (isWide) {
                            Text(
                                text = "${TagAr.SHIFT_GRADE_AVG_LABEL}: ${if (avgGrade != null) TagAr.bidiIsolate("$avgGrade%") else "--"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.goldGlow,
                                modifier = Modifier.testTag("hud_shift_grade_avg"),
                            )
                        }
                    }
                    if (!isWide) {
                        HudStatusText(gradeText, monoStyle, palette.goldGlow, "hud_shift_grade_avg",
                            "${TagAr.SHIFT_GRADE_AVG_LABEL}: $gradeText")
                    }
                }
            }
        }
    }
}

private fun compactHudCash(cash: Int): String {
    val absolute = kotlin.math.abs(cash.toLong())
    val sign = if (cash < 0) "-" else ""
    return when {
        absolute >= 1_000_000 -> {
            val tenths = absolute / 100_000
            TagAr.bidiIsolate("$sign${tenths / 10}.${tenths % 10}") + " م"
        }
        absolute >= 1_000 -> TagAr.bidiIsolate("$sign${absolute / 1_000}")
        else -> TagAr.bidiIsolate(cash.toString())
    }
}

@Composable
private fun HudStatusText(
    text: String,
    style: TextStyle,
    color: Color,
    tag: String,
    accessibleName: String? = null,
) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag(tag).then(if (accessibleName == null) Modifier else Modifier.semantics {
            contentDescription = accessibleName
        }),
    )
}

@Composable
private fun HudResourcePill(
    compact: Boolean,
    icon: ImageVector,
    value: String,
    sub: String,
    tier: MeterTier,
    contentDesc: String,
    textTag: String,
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
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(if (tier == MeterTier.HEALTHY) 1.dp else 1.5.dp, border),
        modifier = modifier
            // Two labelSmall lines plus padding need 48dp; 44dp clipped the value's line box.
            .heightIn(min = 48.dp)
            .semantics { contentDescription = contentDesc },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 4.dp else 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!compact) Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentSecondary,
                modifier = Modifier.size(16.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    modifier = Modifier.testTag(textTag),
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    color = contentPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = sub,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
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
