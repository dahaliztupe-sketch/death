package com.deathvalleyos.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ConversationBeat
import com.deathvalleyos.game.sim.ConversationChoice
import com.deathvalleyos.game.sim.LastResultSummary
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun ResultRevealCard(
    isPauseActive: Boolean,
    result: LastResultSummary?,
    reducedMotion: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, palette.steelHeader.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .testTag("result_reveal_card"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!reducedMotion && !isPauseActive && result != null) {
                val flashProgress = remember(result.headlineNumberLabelAr, result.numericDelta) { Animatable(0f) }
                LaunchedEffect(result.headlineNumberLabelAr, result.numericDelta) {
                    flashProgress.snapTo(0f)
                    flashProgress.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
                }
                val flashColor = when (result.severity) {
                    Severity.CALM -> palette.teal
                    Severity.STRAIN -> palette.goldGlow
                    Severity.CRITICAL -> palette.terracotta
                }
                Canvas(modifier = Modifier.matchParentSize()) {
                    val t = flashProgress.value
                    val alpha = ((1f - t) * 0.48f).coerceIn(0f, 1f)
                    if (alpha > 0.01f) {
                        val center = Offset(size.width * 0.5f, size.height * 0.25f)
                        drawCircle(
                            color = flashColor.copy(alpha = alpha),
                            radius = size.maxDimension * (0.12f + 0.58f * t),
                            center = center,
                            style = Stroke(width = 3.5.dp.toPx()),
                        )
                        val sweepX = size.width * (-0.3f + 1.6f * t)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    flashColor.copy(alpha = alpha * 0.45f),
                                    Color.Transparent,
                                ),
                                start = Offset(sweepX - 90.dp.toPx(), 0f),
                                end = Offset(sweepX + 90.dp.toPx(), size.height),
                            ),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isPauseActive || result == null) {
                    Text(
                        text = TagAr.RESULT_STILLNESS_LABEL,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.inkMuted,
                    )
                } else {
                    AnimatedVisibility(
                        visible = true,
                        enter = if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240))
                        },
                        exit = ExitTransition.None,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val animatedDelta by animateIntAsState(
                                targetValue = result.numericDelta,
                                animationSpec = tween(if (reducedMotion) 0 else 280),
                                label = "resultRoll",
                            )
                            val sign = if (animatedDelta > 0) "+" else ""
                            val badgeColor = when (result.severity) {
                                Severity.CALM -> palette.teal
                                Severity.STRAIN -> palette.amber
                                Severity.CRITICAL -> palette.terracotta
                            }

                            val headerBg = if (result.severity == Severity.CRITICAL) palette.terracotta else palette.steelHeader
                            val headerTitleColor = if (result.severity == Severity.CRITICAL) palette.onPrimary else palette.onSteel
                            val headerValueColor = if (result.severity == Severity.CRITICAL) palette.onPrimary else palette.goldGlow

                            Surface(
                                color = headerBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.goldTrim),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = result.headlineNumberLabelAr,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = headerTitleColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = TagAr.bidiIsolate("$sign$animatedDelta"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = headerValueColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            // The shift report's only action, above the explanation rather than
                            // under it.
                            Button(
                                onClick = onContinue,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                                border = BorderStroke(1.dp, palette.goldTrim),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("result_continue_button"),
                            ) {
                                Text(TagAr.RESULT_CONTINUE, style = MaterialTheme.typography.labelLarge)
                            }

                            Text(
                                text = result.causeLineAr,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.ink,
                            )
                            Surface(
                                color = palette.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = result.humanLineAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConversationSheetCard(
    conversation: ConversationBeat,
    stepIndex: Int,
    onChoose: (ConversationChoice) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val exchange = conversation.exchanges[stepIndex.coerceIn(0, conversation.exchanges.lastIndex)]

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("conversation_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mail,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${TagAr.CONVERSATION_TITLE}: ${conversation.personNameAr} (${conversation.personRoleAr})",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = exchange.speakerLineAr,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
            )

            exchange.choices.forEachIndexed { idx, choice ->
                Surface(
                    onClick = { onChoose(choice) },
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("conv_choice_$idx"),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = choice.lineAr, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                        Text(text = choice.costNoteAr, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    }
                }
            }

            HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.5f))
            Text(
                text = "${TagAr.CONVERSATION_SKIP_COST_PREFIX} ${conversation.skipCostNoteAr}",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.terracotta,
            )
            OutlinedButton(
                onClick = onSkip,
                border = BorderStroke(1.dp, palette.terracotta),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("conv_skip_button"),
            ) {
                Text(TagAr.CONVERSATION_SKIP, style = MaterialTheme.typography.labelLarge, color = palette.terracotta)
            }
        }
    }
}
