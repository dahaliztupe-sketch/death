package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.FirstShiftTutorialState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun FirstShiftTutorialBanner(
    tutorial: FirstShiftTutorialState,
    compact: Boolean,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.steelHeader.copy(alpha = 0.96f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, palette.goldGlow),
        modifier = modifier
            .fillMaxWidth()
            .testTag("first_shift_tutorial_banner"),
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${TagAr.bidiIsolate("${tutorial.currentStep.stepNumber}/${tutorial.totalSteps}")} ${tutorial.currentStep.titleAr}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tutorial.currentStep.instructionAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSteel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tutorial_skip_button"),
                ) {
                    Text(
                        text = TagAr.TUTORIAL_SKIP_CTA,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${TagAr.TUTORIAL_HEADER} (${TagAr.bidiIsolate("${tutorial.currentStep.stepNumber}/${tutorial.totalSteps}")})",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_skip_button"),
                    ) {
                        Text(
                            text = TagAr.TUTORIAL_SKIP_CTA,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSteel,
                        )
                    }
                }
                Text(
                    text = "${tutorial.currentStep.titleAr}: ${tutorial.currentStep.instructionAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSteel,
                )
            }
        }
    }
}
