package com.deathvalleyos.game.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.EconomicShockCategory
import com.deathvalleyos.game.sim.EconomicShockEvent
import com.deathvalleyos.game.sim.EconomicShockOption
import com.deathvalleyos.game.sim.EdgeRescueCard
import com.deathvalleyos.game.sim.FounderTrait
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import kotlinx.coroutines.delay

@Composable
fun EdgeRescueCardView(
    rescue: EdgeRescueCard,
    onResolve: (CardOption) -> Unit,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val pulseAlpha = if (reducedMotion) {
        1f
    } else {
        val infinite = rememberInfiniteTransition(label = "edgeRescueAura")
        infinite.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "edgeBorderAlpha",
        ).value
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.5.dp, palette.terracotta.copy(alpha = pulseAlpha)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("edge_rescue_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = palette.terracotta,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldGlow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${TagAr.EDGE_RESCUE_BADGE} — ${rescue.meterNameAr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = rescue.threatRuleAr,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
            )
            RescueOptionButton(
                option = rescue.optionA,
                isPrimary = true,
                onClick = { onResolve(rescue.optionA) },
                modifier = Modifier.testTag("edge_option_a"),
            )
            RescueOptionButton(
                option = rescue.optionB,
                isPrimary = false,
                onClick = { onResolve(rescue.optionB) },
                modifier = Modifier.testTag("edge_option_b"),
            )
        }
    }
}

@Composable
private fun RescueOptionButton(
    option: CardOption,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        onClick = onClick,
        color = if (isPrimary) palette.steelHeader else palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, if (isPrimary) palette.goldTrim else palette.steelHeaderLight),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = option.labelAr,
                style = MaterialTheme.typography.titleSmall,
                color = if (isPrimary) palette.onSteel else palette.ink,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = option.effectSummaryAr,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isPrimary) palette.goldGlow else palette.inkMuted,
            )
        }
    }
}

@Composable
fun EconomicShockCardView(
    shock: EconomicShockEvent,
    reducedMotion: Boolean,
    hasSolarUpgrade: Boolean,
    founderTrait: FounderTrait,
    onResolve: (EconomicShockOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val totalSeconds = 20
    var secondsLeft by remember(shock.id) { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(shock.id, reducedMotion) {
        if (!reducedMotion) {
            secondsLeft = totalSeconds
            while (secondsLeft > 0) {
                delay(1_000L)
                secondsLeft -= 1
            }
            val fallback = shock.options[shock.timeoutFallbackIndex.coerceIn(0, shock.options.lastIndex)]
            onResolve(fallback)
        }
    }

    val shockPulse = if (reducedMotion) {
        1f
    } else {
        val infinite = rememberInfiniteTransition(label = "economicShockAura")
        infinite.animateFloat(
            initialValue = 0.52f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "shockBorderAlpha",
        ).value
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.5.dp, palette.terracotta.copy(alpha = shockPulse)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("economic_shock_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = palette.terracotta,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldGlow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = palette.goldGlow,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${TagAr.ECONOMIC_SHOCK_BADGE} (${shock.category.labelAr})",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (!reducedMotion) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = TagAr.ECONOMIC_SHOCK_TIMER_PREFIX,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.terracotta,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${TagAr.bidiIsolate(secondsLeft.toString())} ثانية",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.terracotta,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("economic_shock_timer"),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (secondsLeft.toFloat() / totalSeconds).coerceIn(0f, 1f) },
                        color = if (secondsLeft <= 6) palette.terracotta else palette.amber,
                        trackColor = palette.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            } else {
                Text(
                    text = TagAr.ECONOMIC_SHOCK_REDUCED_TIMER,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.terracotta,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = shock.titleAr,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = shock.descriptionAr,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
            )
            Text(
                text = shock.urgencyNoteAr,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.amber,
                fontWeight = FontWeight.SemiBold,
            )

            if (hasSolarUpgrade && shock.category == EconomicShockCategory.ENERGY) {
                Surface(
                    color = palette.teal,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "منظومة الطاقة الشمسية بالمقر تخفّض الكلفة النقدية لهذه الأزمة بنسبة 50%.",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (founderTrait != FounderTrait.BALANCED) {
                Text(
                    text = "سمة القائد (${founderTrait.labelAr}): ${founderTrait.benefitAr}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                )
            }

            shock.options.forEachIndexed { idx, opt ->
                val accentBorder = when (opt.severity) {
                    Severity.CALM -> palette.teal
                    Severity.STRAIN -> palette.goldTrim
                    Severity.CRITICAL -> palette.terracotta
                }
                Surface(
                    onClick = { onResolve(opt) },
                    color = if (idx == 0) palette.steelHeader else palette.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, accentBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("shock_option_$idx"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = opt.labelAr,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (idx == 0) palette.onSteel else palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = opt.effectSummaryAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (idx == 0) palette.goldGlow else palette.inkMuted,
                        )
                    }
                }
            }
        }
    }
}
