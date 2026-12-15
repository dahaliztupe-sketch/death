package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.NoteQuickDraftFactory
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

/**
 * The resolution note, as its own screen.
 *
 * Writing the note is the core action of a shift, so the screen is built around it: the ticket it
 * belongs to and the time left stay pinned at the top, the four fields and their quick-draft chips
 * scroll together in the middle, and the reason the note cannot be submitted yet plus the submit
 * button stay pinned at the bottom where a thumb is. Nothing the player needs is ever below the
 * fold.
 */
@Composable
fun ResolveNoteView(
    ticket: SupportTicket,
    device: SimDeviceState,
    draft: ResolveNoteDraft,
    onUpdateDraft: (ResolveNoteDraft) -> Unit,
    onRefuseAndEscalate: () -> Unit,
    onSubmitResolution: () -> Unit,
    onBackToConsole: () -> Unit,
    modifier: Modifier = Modifier,
    slaTextAr: String = "",
) {
    val palette = LocalDvosPalette.current
    val quickChips = remember(ticket.id, device.hostname) {
        NoteQuickDraftFactory.chipsFor(ticket, device)
    }
    val noteComplete = draft.problem.isNotBlank() &&
        draft.cause.isNotBlank() &&
        draft.fix.isNotBlank() &&
        draft.verification.isNotBlank()

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("resolve_note"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Pinned context: which ticket, which machine, how long is left.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onBackToConsole,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("note_back_console_button"),
                ) {
                    Text(TagAr.NOTE_BACK_TO_CONSOLE, style = MaterialTheme.typography.labelMedium)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ticket.titleAr,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = device.hostname,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (slaTextAr.isNotBlank()) {
                    Text(
                        text = slaTextAr,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.terracotta,
                        modifier = Modifier.testTag("note_sla_clock"),
                    )
                }
            }

            // The form itself scrolls; the header and the submit stay put.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .testTag("note_form_scroll"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EditNote,
                        contentDescription = TagAr.NOTE_TITLE,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = TagAr.NOTE_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = TagAr.NOTE_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )

                if (device.refusedByOperator) {
                    Surface(
                        color = palette.teal.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, palette.teal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("refused_operator_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = TagAr.NOTE_REFUSED_ACTIVE_BADGE,
                                tint = palette.teal,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = TagAr.NOTE_REFUSED_ACTIVE_BADGE,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.teal,
                            )
                        }
                    }
                }

                Text(
                    text = TagAr.NOTE_QUICK_CHIPS_TITLE,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primary,
                    fontWeight = FontWeight.SemiBold,
                )

                OutlinedTextField(
                    value = draft.problem,
                    onValueChange = { onUpdateDraft(draft.copy(problem = it)) },
                    label = { Text(TagAr.NOTE_PROBLEM_LABEL) },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_field_problem"),
                )
                QuickDraftChipRow(
                    options = quickChips.problemChips,
                    selectedValue = draft.problem,
                    tagPrefix = "note_chip_problem_",
                    onSelect = { onUpdateDraft(draft.copy(problem = it)) },
                )

                OutlinedTextField(
                    value = draft.cause,
                    onValueChange = { onUpdateDraft(draft.copy(cause = it)) },
                    label = { Text(TagAr.NOTE_CAUSE_LABEL) },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_field_cause"),
                )
                QuickDraftChipRow(
                    options = quickChips.causeChips,
                    selectedValue = draft.cause,
                    tagPrefix = "note_chip_cause_",
                    onSelect = { onUpdateDraft(draft.copy(cause = it)) },
                )

                OutlinedTextField(
                    value = draft.fix,
                    onValueChange = { onUpdateDraft(draft.copy(fix = it)) },
                    label = { Text(TagAr.NOTE_FIX_LABEL) },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_field_fix"),
                )
                QuickDraftChipRow(
                    options = quickChips.fixChips,
                    selectedValue = draft.fix,
                    tagPrefix = "note_chip_fix_",
                    onSelect = { onUpdateDraft(draft.copy(fix = it)) },
                )

                OutlinedTextField(
                    value = draft.verification,
                    onValueChange = { onUpdateDraft(draft.copy(verification = it)) },
                    label = { Text(TagAr.NOTE_VERIFICATION_LABEL) },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_field_verification"),
                )
                QuickDraftChipRow(
                    options = quickChips.verificationChips,
                    selectedValue = draft.verification,
                    tagPrefix = "note_chip_verification_",
                    onSelect = { onUpdateDraft(draft.copy(verification = it)) },
                )
            }

            // Pinned footer: why the note cannot be submitted yet, then the two actions.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onRefuseAndEscalate,
                    border = BorderStroke(
                        width = if (ticket.isUnsafeRequest) 1.8.dp else 1.2.dp,
                        color = palette.terracotta,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("refuse_escalate_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReportProblem,
                        contentDescription = null,
                        tint = palette.terracotta,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = TagAr.HELPDESK_REFUSE_ESCALATE_CTA,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.terracotta,
                    )
                }

                if (!noteComplete) {
                    Text(
                        text = TagAr.NOTE_SUBMIT_BLOCKED_HINT,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.terracotta,
                        modifier = Modifier.testTag("note_submit_blocked_hint"),
                    )
                }

                Button(
                    onClick = onSubmitResolution,
                    enabled = noteComplete,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldGlow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("submit_resolution_button"),
                ) {
                    Text(TagAr.NOTE_SUBMIT_CTA, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun QuickDraftChipRow(
    options: List<String>,
    selectedValue: String,
    tagPrefix: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("${tagPrefix}row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEachIndexed { idx, phrase ->
            FilterChip(
                selected = selectedValue == phrase,
                onClick = { onSelect(phrase) },
                label = {
                    Text(
                        text = phrase,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("$tagPrefix$idx"),
            )
        }
    }
}
