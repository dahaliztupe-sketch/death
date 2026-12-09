package com.deathvalleyos.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArabicClassifier
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.ConversationBeat
import com.deathvalleyos.game.sim.ConversationChoice
import com.deathvalleyos.game.sim.DilemmaCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.deathvalleyos.game.sim.EconomicShockCategory
import com.deathvalleyos.game.sim.EconomicShockEvent
import com.deathvalleyos.game.sim.EconomicShockOption
import com.deathvalleyos.game.sim.EdgeRescueCard
import com.deathvalleyos.game.sim.FounderTrait
import com.deathvalleyos.game.sim.InvestmentOption
import com.deathvalleyos.game.sim.LastResultSummary
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.MonthReceipt
import com.deathvalleyos.game.sim.PostMortemReport
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import kotlinx.coroutines.delay

@Composable
fun DilemmaCardView(
    card: DilemmaCard,
    loopMode: LoopMode,
    canOfferFreeText: Boolean,
    showFreeTextComposer: Boolean,
    freeTextDraft: String,
    freeTextPreview: ArabicClassifier.ClassificationResult?,
    onChooseOption: (CardOption) -> Unit,
    onToggleFreeText: (Boolean) -> Unit,
    onUpdateFreeText: (String) -> Unit,
    onCommitFreeText: () -> Unit,
    isWide: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dilemma_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showFreeTextComposer) {
                Text(
                    text = TagAr.FREE_TEXT_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                )
                OutlinedTextField(
                    value = freeTextDraft,
                    onValueChange = onUpdateFreeText,
                    placeholder = {
                        Text(
                            text = TagAr.FREE_TEXT_PLACEHOLDER,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("free_text_input"),
                )
                if (freeTextPreview != null) {
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("free_text_preview"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${TagAr.FREE_TEXT_PREVIEW_PREFIX} ${freeTextPreview.bucket.labelAr}",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.primary,
                            )
                            Text(
                                text = "${freeTextPreview.confidenceLabelAr} — ${freeTextPreview.option.effectSummaryAr}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }
                Button(
                    onClick = onCommitFreeText,
                    enabled = freeTextDraft.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("free_text_commit_button"),
                ) {
                    Text(TagAr.FREE_TEXT_COMMIT, style = MaterialTheme.typography.labelLarge)
                }
                if (loopMode == LoopMode.CARD_FIRST || canOfferFreeText) {
                    TextButton(
                        onClick = { onToggleFreeText(false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("back_to_card_options_button"),
                    ) {
                        Text(TagAr.CARD_BACK_TO_OPTIONS, style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Text(
                    text = card.titleAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                )
                Text(
                    text = card.bodyAr,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.ink,
                )

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OptionButton(
                            option = card.optionA,
                            isPrimary = true,
                            verticalIllustrated = true,
                            onClick = { onChooseOption(card.optionA) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("option_a_button"),
                        )
                        OptionButton(
                            option = card.optionB,
                            isPrimary = false,
                            verticalIllustrated = true,
                            onClick = { onChooseOption(card.optionB) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("option_b_button"),
                        )
                    }
                } else {
                    OptionButton(
                        option = card.optionA,
                        isPrimary = true,
                        verticalIllustrated = false,
                        onClick = { onChooseOption(card.optionA) },
                        modifier = Modifier.testTag("option_a_button"),
                    )
                    OptionButton(
                        option = card.optionB,
                        isPrimary = false,
                        verticalIllustrated = false,
                        onClick = { onChooseOption(card.optionB) },
                        modifier = Modifier.testTag("option_b_button"),
                    )
                }

                if (canOfferFreeText) {
                    TextButton(
                        onClick = { onToggleFreeText(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_freetext_button"),
                    ) {
                        Text(TagAr.FREE_TEXT_TOGGLE, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun selectOptionArtwork(option: CardOption): Int = when {
    option.severity == Severity.CRITICAL || option.delta.techDebt >= 10 -> R.drawable.img_card_crisis_1796562024637
    option.delta.pmf >= 5 || option.delta.cash > 0 -> R.drawable.img_card_growth_1796562023566
    else -> R.drawable.img_card_stability_1796562024035
}

@Composable
private fun OptionButton(
    option: CardOption,
    isPrimary: Boolean,
    verticalIllustrated: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val artRes = selectOptionArtwork(option)
    val frameBorder = if (isPrimary) palette.goldTrim else palette.steelHeaderLight
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "optionPressScale",
    )

    if (verticalIllustrated) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            color = palette.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(2.dp, palette.steelHeader),
            modifier = modifier
                .graphicsLayer(scaleX = pressScale, scaleY = pressScale)
                .border(1.dp, frameBorder, RoundedCornerShape(10.dp))
                .heightIn(min = 178.dp),
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.steelHeader)
                        .border(1.dp, palette.goldGlow, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Image(
                    painter = painterResource(id = artRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, palette.goldTrim, RoundedCornerShape(6.dp)),
                )
                Text(
                    text = option.labelAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = option.effectSummaryAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            color = if (isPrimary) palette.steelHeader else palette.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, frameBorder),
            modifier = modifier
                .graphicsLayer(scaleX = pressScale, scaleY = pressScale)
                .fillMaxWidth()
                .heightIn(min = 68.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(contentAlignment = Alignment.TopCenter) {
                    Image(
                        painter = painterResource(id = artRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 48.dp, height = 62.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, palette.goldGlow, RoundedCornerShape(6.dp)),
                    )
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier
                            .size(14.dp)
                            .background(palette.steelHeader, CircleShape),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.labelAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isPrimary) palette.onSteel else palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = option.effectSummaryAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isPrimary) palette.goldGlow else palette.inkMuted,
                    )
                }
            }
        }
    }
}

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

@Composable
fun MonthReceiptCard(
    receipt: MonthReceipt,
    onStamp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("month_receipt_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${TagAr.RECEIPT_TITLE} — ${TagAr.formatMonthAr(receipt.month)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.45f))
            ReceiptRow(TagAr.RECEIPT_REVENUE, TagAr.formatCurrencyAr(receipt.revenue), palette.teal)
            ReceiptRow(TagAr.RECEIPT_SALARIES, TagAr.formatCurrencyAr(-receipt.salaries), palette.ink)
            ReceiptRow(TagAr.RECEIPT_RENT, TagAr.formatCurrencyAr(-receipt.rent), palette.ink)
            ReceiptRow(TagAr.RECEIPT_LIVING, TagAr.formatCurrencyAr(-receipt.founderLiving), palette.ink)
            HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.45f))
            ReceiptRow(
                TagAr.RECEIPT_NET,
                TagAr.formatCurrencyAr(receipt.netChange),
                if (receipt.netChange >= 0) palette.teal else palette.terracotta,
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onStamp,
                colors = ButtonDefaults.buttonColors(containerColor = palette.stampTint, contentColor = palette.onPrimary),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("stamp_receipt_button"),
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(TagAr.RECEIPT_STAMP_CTA, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, amount: String, valueColor: androidx.compose.ui.graphics.Color) {
    val palette = LocalDvosPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        Text(text = amount, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@Composable
fun InvestmentPickerCard(
    investments: List<InvestmentOption>,
    availableCash: Int,
    onChoose: (InvestmentOption?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("investment_picker_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = TagAr.INVESTMENT_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            investments.forEachIndexed { idx, inv ->
                val affordable = availableCash >= inv.costCash
                Surface(
                    onClick = { if (affordable) onChoose(inv) },
                    enabled = affordable,
                    color = if (affordable) palette.surfaceVariant else palette.background,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (affordable) palette.goldTrim else palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("investment_option_$idx"),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${inv.categoryAr}: ${inv.titleAr} (${TagAr.formatCurrencyAr(inv.costCash)})",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (affordable) palette.ink else palette.inkMuted,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = inv.effectWordsAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { onChoose(null) },
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("skip_investment_button"),
            ) {
                Text("الاحتفاظ بالسيولة دون استثمار هذا الشهر", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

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
            OptionButton(
                option = rescue.optionA,
                isPrimary = true,
                onClick = { onResolve(rescue.optionA) },
                modifier = Modifier.testTag("edge_option_a"),
            )
            OptionButton(
                option = rescue.optionB,
                isPrimary = false,
                onClick = { onResolve(rescue.optionB) },
                modifier = Modifier.testTag("edge_option_b"),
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

            // Countdown urgency bar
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

@Composable
fun ShareCardView(
    runState: RunState,
    shareNoticeAr: String?,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val turningDecision = runState.decisionLog.lastOrNull()?.chosenLabelAr ?: "بداية المسار"
    val verdictLine = when {
        runState.ending != null -> "النهاية: ${runState.ending.titleAr}"
        runState.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS -> "الإنجاز: عبور الستين شهراً وإتمام الإرث"
        else -> "إتمام فصل ${runState.chapter.titleAr}"
    }

    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("share_card_box"),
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
                    text = TagAr.SHARE_CARD_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = palette.steelHeader,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = "${runState.chapter.titleAr} • ${TagAr.formatMonthAr(runState.month, BalanceConfig.FULL_CAMPAIGN_MONTHS)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(text = verdictLine, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
            Text(
                text = "السيولة: ${TagAr.formatCurrencyAr(runState.cash)} | السوق: ${TagAr.bidiIsolate(runState.productMarketFit.toString())} | الثبات: ${TagAr.bidiIsolate(runState.founder.stability.toString())}%",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
            Text(
                text = "محطة التحول: $turningDecision",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink,
            )
            Text(
                text = "رمز البذرة: ${TagAr.bidiIsolate(runState.seedCode)}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted,
            )
            OutlinedButton(
                onClick = onShareClick,
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("share_card_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(TagAr.SHARE_CARD_CTA, style = MaterialTheme.typography.labelLarge)
            }
            if (shareNoticeAr != null) {
                Text(
                    text = shareNoticeAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.teal,
                    modifier = Modifier.testTag("share_card_notice"),
                )
            }
        }
    }
}

@Composable
fun PostMortemView(
    runState: RunState,
    report: PostMortemReport,
    epilogueLines: List<String>,
    shareNoticeAr: String?,
    onShareCard: () -> Unit,
    onRetryChapter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, palette.terracotta),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, palette.goldTrim, RoundedCornerShape(14.dp))
            .testTag("post_mortem_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = palette.goldGlow, modifier = Modifier.size(18.dp))
                    Text(
                        text = TagAr.POST_MORTEM_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(text = report.summaryAr, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(TagAr.POST_MORTEM_FATAL_DECISION, style = MaterialTheme.typography.labelMedium, color = palette.terracotta)
                    Text(report.fatalChoiceLabelAr, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(TagAr.POST_MORTEM_ALT_AVAILABLE, style = MaterialTheme.typography.labelMedium, color = palette.teal)
                    Text(report.availableAlternativeLabelAr, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                }
            }
            epilogueLines.forEach { line ->
                Text(text = "• $line", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
            ShareCardView(
                runState = runState,
                shareNoticeAr = shareNoticeAr,
                onShareClick = onShareCard,
            )
            Button(
                onClick = onRetryChapter,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("retry_chapter_button"),
            ) {
                Text(TagAr.POST_MORTEM_RETRY_CHAPTER, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ChapterEpilogueView(
    runState: RunState,
    nextChapter: Chapter?,
    epilogueLines: List<String>,
    shareNoticeAr: String?,
    onShareCard: () -> Unit,
    onContinueNextChapter: () -> Unit,
    onNewRun: () -> Unit,
    onOpenHallOfFame: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val heading = if (nextChapter == null) {
        TagAr.EPILOGUE_LEGACY_TITLE
    } else {
        "${TagAr.EPILOGUE_TITLE}: ${runState.chapter.titleAr}"
    }
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chapter_epilogue_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    Icon(Icons.Filled.Star, contentDescription = null, tint = palette.goldGlow, modifier = Modifier.size(18.dp))
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            epilogueLines.forEach { line ->
                Text(text = line, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
            }
            ShareCardView(
                runState = runState,
                shareNoticeAr = shareNoticeAr,
                onShareClick = onShareCard,
            )
            if (nextChapter != null) {
                Button(
                    onClick = onContinueNextChapter,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("continue_next_chapter_button"),
                ) {
                    Text("${TagAr.EPILOGUE_CONTINUE_CHAPTER}: ${nextChapter.titleAr}", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenHallOfFame,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_hall_of_fame_from_epilogue"),
                ) {
                    Text(TagAr.EPILOGUE_OPEN_HALL_OF_FAME_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onNewRun,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("new_run_button"),
                ) {
                    Text(TagAr.EPILOGUE_NEW_RUN, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onOpenHallOfFame,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.5.dp, palette.goldGlow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_hall_of_fame_from_epilogue"),
                ) {
                    Text(TagAr.EPILOGUE_OPEN_HALL_OF_FAME_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onNewRun,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("new_run_button"),
                ) {
                    Text(TagAr.EPILOGUE_NEW_RUN, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
