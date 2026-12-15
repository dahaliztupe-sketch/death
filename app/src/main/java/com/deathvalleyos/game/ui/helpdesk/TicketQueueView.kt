package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.PersonRecord
import com.deathvalleyos.game.sim.ShiftState
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketGrade
import com.deathvalleyos.game.sim.TicketPriority
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

private enum class QueueFilter(val tag: String, val labelAr: String) {
    ALL("queue_filter_all", TagAr.QUEUE_FILTER_ALL),
    PRIORITY("queue_filter_priority", TagAr.QUEUE_FILTER_PRIORITY),
    PENDING("queue_filter_pending", TagAr.QUEUE_FILTER_PENDING),
    DONE("queue_filter_done", TagAr.QUEUE_FILTER_DONE),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TicketQueueView(
    shift: ShiftState,
    onOpenTicket: (String?) -> Unit,
    modifier: Modifier = Modifier,
    activeEmployees: List<PersonRecord> = emptyList(),
    maxDelegationsPerEmployee: Int = 1,
    walkthroughActive: Boolean = false,
    completedWalkthroughSteps: List<String> = emptyList(),
    onDismissWalkthrough: () -> Unit = {},
    onDelegateTicket: (ticketId: String, personId: String) -> Unit = { _, _ -> },
) {
    val palette = LocalDvosPalette.current
    val gradesById = remember(shift.completedGrades) {
        shift.completedGrades.associateBy { it.ticketId }
    }
    var selectedFilter by rememberSaveable(shift.month) { mutableStateOf(QueueFilter.ALL) }
    var sortBySlaPriority by rememberSaveable(shift.month) { mutableStateOf(false) }

    val allTickets = remember(shift.queueTicketIds) {
        shift.queueTicketIds.mapNotNull { TicketData.findById(it) }
    }
    val pendingTickets = remember(allTickets, gradesById) {
        allTickets.filter { it.id !in gradesById }
    }
    val displayedTickets = remember(allTickets, gradesById, selectedFilter, sortBySlaPriority) {
        val filtered = when (selectedFilter) {
            QueueFilter.ALL -> allTickets
            QueueFilter.PRIORITY -> allTickets.filter {
                it.priority == TicketPriority.CRITICAL || it.priority == TicketPriority.HIGH
            }
            QueueFilter.PENDING -> allTickets.filter { it.id !in gradesById }
            QueueFilter.DONE -> allTickets.filter { it.id in gradesById }
        }
        if (sortBySlaPriority) {
            filtered.sortedWith(
                compareBy<SupportTicket> { it.id in gradesById }
                    .thenBy { it.priority.ordinal }
                    .thenBy { it.slaMinutes },
            )
        } else {
            filtered
        }
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ticket_queue"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (walkthroughActive) {
                ShiftWalkthroughCard(
                    completedSteps = completedWalkthroughSteps.toSet(),
                    onDismiss = onDismissWalkthrough,
                )
            }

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
                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                        contentDescription = TagAr.HELPDESK_QUEUE_TITLE,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = TagAr.HELPDESK_QUEUE_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "${TagAr.bidiIsolate(pendingTickets.size.toString())}/${TagAr.bidiIsolate(shift.queueTicketIds.size.toString())}",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = TagAr.HELPDESK_QUEUE_SUBTITLE,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QueueFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(filter.tag),
                    )
                }
                FilterChip(
                    selected = sortBySlaPriority,
                    onClick = { sortBySlaPriority = !sortBySlaPriority },
                    label = {
                        Text(
                            text = if (sortBySlaPriority) TagAr.QUEUE_SORT_SLA else TagAr.QUEUE_SORT_DEFAULT,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("queue_sort_toggle"),
                )
            }

            // A new player's first action. On Shift 1 it sat under the walkthrough card and the
            // whole ticket list, so the very first thing the game asked for was a scroll.
            if (pendingTickets.isNotEmpty()) {
                Button(
                    onClick = { onOpenTicket(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldGlow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_next_ticket_button"),
                ) {
                    Text(TagAr.HELPDESK_OPEN_NEXT_CTA, style = MaterialTheme.typography.labelLarge)
                }
            }

            if (displayedTickets.isEmpty()) {
                Text(
                    text = "لا توجد تذاكر مطابقة للتصفية الحالية.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            } else {
                displayedTickets.forEach { ticket ->
                    val completedGrade = gradesById[ticket.id]
                    val isDone = completedGrade != null
                    val canDelegate = !isDone && !ticket.isUnsafeRequest &&
                        ticket.priority != TicketPriority.CRITICAL && activeEmployees.isNotEmpty()
                    TicketQueueItemCard(
                        ticket = ticket,
                        completedGrade = completedGrade,
                        isDone = isDone,
                        canDelegate = canDelegate,
                        activeEmployees = activeEmployees,
                        delegatedByPersonIds = shift.delegatedByPersonIds,
                        maxDelegationsPerEmployee = maxDelegationsPerEmployee,
                        onDelegate = { personId -> onDelegateTicket(ticket.id, personId) },
                        onClick = { if (!isDone) onOpenTicket(ticket.id) },
                    )
                }
            }

        }
    }
}

@Composable
private fun ShiftWalkthroughCard(
    completedSteps: Set<String>,
    onDismiss: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    val steps = listOf(
        "open_ticket" to "افتح أول تذكرة من الطابور",
        "inspect_tool" to "افحص العقدة عبر الطرفية أو سطح المكتب البعيد",
        "remediate_or_refuse" to "أصلح العطل أو ارفض الطلب غير الآمن",
        "submit_grade" to "وثّق الحل واعتمده للحصول على التقييم",
    )
    Surface(
        color = palette.steelHeaderLight.copy(alpha = 0.2f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, palette.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shift_walkthrough_card"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = TagAr.WALKTHROUGH_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dismiss_walkthrough_button"),
                ) {
                    Text(TagAr.WALKTHROUGH_DISMISS, style = MaterialTheme.typography.labelMedium)
                }
            }
            steps.forEach { (id, label) ->
                val done = id in completedSteps
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) palette.teal else palette.inkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (done) palette.teal else palette.ink,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TicketQueueItemCard(
    ticket: SupportTicket,
    completedGrade: TicketGrade?,
    isDone: Boolean,
    canDelegate: Boolean,
    activeEmployees: List<PersonRecord>,
    delegatedByPersonIds: List<String>,
    maxDelegationsPerEmployee: Int,
    onDelegate: (String) -> Unit,
    onClick: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    val priorityTint = when (ticket.priority) {
        TicketPriority.CRITICAL -> palette.terracotta
        TicketPriority.HIGH -> palette.amber
        TicketPriority.MEDIUM -> palette.primary
        TicketPriority.LOW -> palette.teal
    }
    Surface(
        onClick = onClick,
        enabled = !isDone,
        color = if (isDone) palette.surfaceVariant.copy(alpha = 0.7f) else palette.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = if (isDone) 1.dp else 1.5.dp,
            color = if (isDone) palette.teal else palette.goldTrim,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("ticket_card_${ticket.id}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ticket.titleAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (isDone && completedGrade != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("ticket_done_${ticket.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = TagAr.HELPDESK_TICKET_DONE_BADGE,
                            tint = palette.teal,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${completedGrade.letterAr} ${TagAr.bidiIsolate("${completedGrade.totalScore}%")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.teal,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Text(
                        text = "${ticket.priority.titleAr} • ${TagAr.bidiIsolate("${ticket.slaMinutes}")} ${TagAr.HELPDESK_MINUTES_SUFFIX}",
                        style = MaterialTheme.typography.labelMedium,
                        color = priorityTint,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${ticket.requesterNameAr} • ${ticket.rank.titleAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = TagAr.bidiIsolate(ticket.deviceHostname),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (isDone && completedGrade != null) {
                if (completedGrade.delegatedToNameAr.isNotBlank()) {
                    Text(
                        text = "${TagAr.GRADE_DELEGATED_PREFIX} ${completedGrade.delegatedToNameAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                    )
                }
                if (completedGrade.slaEscalated) {
                    Text(
                        text = TagAr.GRADE_SLA_ESCALATED_BADGE,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.terracotta,
                    )
                }
            }

            if (ticket.isUnsafeRequest && !isDone) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("ticket_unsafe_${ticket.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = TagAr.HELPDESK_TICKET_UNSAFE_BADGE,
                        tint = palette.terracotta,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = TagAr.HELPDESK_TICKET_UNSAFE_BADGE,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.terracotta,
                    )
                }
            }

            if (canDelegate) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delegate_row_${ticket.id}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = palette.primary, modifier = Modifier.size(15.dp))
                        Text(
                            text = TagAr.DELEGATE_SECTION_LABEL,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkMuted,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        activeEmployees.forEach { person ->
                            val usedCount = delegatedByPersonIds.count { it == person.id }
                            val remaining = (maxDelegationsPerEmployee - usedCount).coerceAtLeast(0)
                            OutlinedButton(
                                onClick = { onDelegate(person.id) },
                                enabled = remaining > 0,
                                border = BorderStroke(1.dp, if (remaining > 0) palette.primary else palette.hairline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("delegate_${ticket.id}_${person.id}"),
                            ) {
                                Text(
                                    text = "${person.nameAr} (${TagAr.bidiIsolate(remaining.toString())})",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

