package com.deathvalleyos.game.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArabicClassifier
import com.deathvalleyos.game.sim.CardOption
import com.deathvalleyos.game.sim.DilemmaCard
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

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
            .then(if (showFreeTextComposer) Modifier.imePadding() else Modifier)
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
internal fun OptionButton(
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
