package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.deathvalleyos.game.sim.LastResultSummary
import com.deathvalleyos.game.sim.ShiftState
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.ui.ResultRevealCard
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun ShiftReportView(
    shift: ShiftState?,
    isPauseActive: Boolean,
    result: LastResultSummary?,
    reducedMotion: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shift_report"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ResultRevealCard(
            isPauseActive = isPauseActive,
            result = result,
            reducedMotion = reducedMotion,
            onContinue = onContinue,
        )

        if (shift != null && shift.completedGrades.isNotEmpty() && !isPauseActive) {
            val avg = shift.completedGrades.sumOf { it.totalScore } / shift.completedGrades.size
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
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
                            text = TagAr.SHIFT_REPORT_TITLE,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${TagAr.SHIFT_REPORT_AVG_LABEL} ${TagAr.bidiIsolate("$avg%")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    shift.completedGrades.forEachIndexed { idx, g ->
                        val ticketTitle = TicketData.findById(g.ticketId)?.titleAr ?: "${TagAr.SHIFT_REPORT_TICKET_PREFIX} ${TagAr.bidiIsolate((idx + 1).toString())}"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = ticketTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${g.letterAr} (${TagAr.bidiIsolate("${g.totalScore}%")})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (g.totalScore >= 75 && !g.forbiddenTripped) palette.teal else palette.terracotta,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }


    }
}
