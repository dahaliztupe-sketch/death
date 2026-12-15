package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.SupportRank
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SopBinderView(
    ticket: SupportTicket,
    onOpenConsole: () -> Unit,
    onBackToTicket: () -> Unit,
    modifier: Modifier = Modifier,
    stageContext: @Composable () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val sop = ticket.sopPage
    val isIntern = ticket.rank == SupportRank.INTERN
    val visibleSteps = if (isIntern) sop.stepsAr else sop.stepsAr.take(2)

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sop_binder"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // The two actions that leave this screen lead the card, not trail it: the binder's own
            // copy is long enough to push them below the fold on a 360x640 phone, and a player who
            // has to scroll to find the way forward is a player looking at a dead end.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onBackToTicket,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sop_back_button"),
                ) {
                    Text(TagAr.SOP_BACK_TO_TICKET_CTA, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenConsole,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldGlow),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sop_open_console_button"),
                ) {
                    Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(TagAr.HELPDESK_OPEN_CONSOLE_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }

            stageContext()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = TagAr.SOP_BINDER_TITLE,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = sop.titleAr.ifBlank { TagAr.SOP_BINDER_TITLE },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier.testTag(if (isIntern) "sop_detail_mode_intern" else "sop_detail_mode_concise"),
                ) {
                    Text(
                        text = if (isIntern) TagAr.SOP_LEVEL_DETAILED else TagAr.SOP_LEVEL_CONCISE,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = sop.overviewAr,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
            )

            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = TagAr.SOP_STEPS_HEADER,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    visibleSteps.forEachIndexed { idx, step ->
                        Text(
                            text = "${TagAr.bidiIsolate("${idx + 1}.")} $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.ink,
                        )
                    }
                }
            }

            if (isIntern && sop.commandHints.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = TagAr.SOP_COMMANDS_HEADER,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            sop.commandHints.forEach { hint ->
                                Surface(
                                    color = palette.steelHeader,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.goldTrim),
                                ) {
                                    Text(
                                        text = hint,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.goldGlow,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (sop.safetyWarningAr.isNotBlank()) {
                Surface(
                    color = palette.terracotta.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.terracotta),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = TagAr.SOP_SAFETY_HEADER,
                            tint = palette.terracotta,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = TagAr.SOP_SAFETY_HEADER,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.terracotta,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = sop.safetyWarningAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                            )
                        }
                    }
                }
            }

        }
    }
}
