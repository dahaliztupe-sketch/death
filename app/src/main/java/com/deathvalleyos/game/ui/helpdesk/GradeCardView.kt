package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.TicketGrade
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun GradeCardView(
    grade: TicketGrade,
    hasRemainingTickets: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val accent = when {
        grade.forbiddenTripped || grade.totalScore < 60 -> palette.terracotta
        grade.totalScore >= 85 -> palette.teal
        else -> palette.amber
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.8.dp, accent),
        modifier = modifier
            .fillMaxWidth()
            .testTag("grade_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = if (grade.forbiddenTripped) palette.terracotta else palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (grade.forbiddenTripped) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                            contentDescription = TagAr.GRADE_CARD_TITLE,
                            tint = if (grade.forbiddenTripped) palette.onPrimary else palette.goldGlow,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = TagAr.GRADE_CARD_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (grade.forbiddenTripped) palette.onPrimary else palette.onSteel,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${grade.letterAr} • ${TagAr.bidiIsolate("${grade.totalScore}%")}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (grade.forbiddenTripped) palette.onPrimary else palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // One button on this screen, and it was the last thing on a long card: a player who
            // had just finished a ticket saw their grade and nothing to do next.
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.2.dp, palette.goldGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("grade_continue_button"),
            ) {
                Text(
                    text = if (hasRemainingTickets) TagAr.GRADE_NEXT_TICKET_CTA else TagAr.GRADE_FINISH_SHIFT_CTA,
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (grade.forbiddenTripped) {
                Surface(
                    color = palette.terracotta.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grade_forbidden_banner"),
                ) {
                    Text(
                        text = TagAr.GRADE_FORBIDDEN_ALERT,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.terracotta,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (grade.slaEscalated) {
                Surface(
                    color = palette.terracotta.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grade_sla_escalated_banner"),
                ) {
                    Text(
                        text = TagAr.GRADE_SLA_ESCALATED_BADGE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.terracotta,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (grade.delegatedToNameAr.isNotBlank() || grade.automationUsedCount > 0) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grade_metadata_row"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (grade.delegatedToNameAr.isNotBlank()) {
                            Text(
                                text = "${TagAr.GRADE_DELEGATED_PREFIX} ${grade.delegatedToNameAr}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (grade.automationUsedCount > 0) {
                            Text(
                                text = "${TagAr.GRADE_AUTOMATION_USED_PREFIX} ${TagAr.bidiIsolate(grade.automationUsedCount.toString())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.teal,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ScorePill(label = TagAr.GRADE_CHECKS_LABEL, score = grade.checksScore, modifier = Modifier.weight(1f))
                ScorePill(label = TagAr.GRADE_NOTE_LABEL, score = grade.noteScore, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ScorePill(label = TagAr.GRADE_SAFETY_LABEL, score = grade.safetyScore, modifier = Modifier.weight(1f))
                ScorePill(label = TagAr.GRADE_TIME_LABEL, score = grade.timeScore, modifier = Modifier.weight(1f))
            }

            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    grade.feedbackAr.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.ink,
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun ScorePill(
    label: String,
    score: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.goldTrim),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
            Text(
                text = TagAr.bidiIsolate("$score%"),
                style = MaterialTheme.typography.titleSmall,
                color = if (score < 60) palette.terracotta else palette.ink,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
