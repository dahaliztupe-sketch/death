package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun TicketSheetView(
    ticket: SupportTicket,
    minutesUsed: Int,
    onOpenSopBinder: () -> Unit,
    onOpenDeviceConsole: () -> Unit,
    onOpenResolveNote: () -> Unit,
    onRefuseAndEscalate: () -> Unit,
    modifier: Modifier = Modifier,
    dayEventsAr: List<String> = emptyList(),
    slaSecondsRemaining: Int = ticket.slaMinutes * 60,
    slaTotalSeconds: Int = ticket.slaMinutes * 60,
    onOpenRemoteDesktop: () -> Unit = {},
    onOpenAducPanel: () -> Unit = {},
    onOpenEmployeeChat: () -> Unit = {},
    onOpenFirewallSiem: () -> Unit = {},
    activeStageIndex: Int = 0,
    cascadingOutageActive: Boolean = false,
    stageContext: @Composable () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val slaProgress = if (slaTotalSeconds <= 0) 0f else (slaSecondsRemaining.toFloat() / slaTotalSeconds.toFloat()).coerceIn(0f, 1f)
    val slaRemMin = (slaSecondsRemaining / 60).coerceAtLeast(0)
    val slaRemSec = (slaSecondsRemaining % 60).coerceAtLeast(0)
    val slaRemClock = "${slaRemMin.toString().padStart(2, '0')}:${slaRemSec.toString().padStart(2, '0')}"

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ticket_sheet"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // The ticket is a management decision before it is a task: what closing it does to the
            // company is the first thing on the sheet, not a reward discovered afterwards.
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ticket_company_impact"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "أثر إغلاق التذكرة على الشركة",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ImpactCell("السيولة", signedDelta(ticket.rewardDelta.cash), palette)
                        ImpactCell("السوق", signedDelta(ticket.rewardDelta.pmf), palette)
                        ImpactCell("السمعة", signedDelta(ticket.rewardDelta.reputation), palette)
                        ImpactCell("الدين التقني", signedDelta(ticket.rewardDelta.techDebt), palette)
                    }
                }
            }

            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${TagAr.HELPDESK_RANK_PREFIX} ${ticket.rank.titleAr} · ${ticket.titleAr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "الوقت المستهلك",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (minutesUsed > ticket.slaMinutes) palette.terracotta else palette.onSteel,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = TagAr.bidiIsolate("$minutesUsed"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (minutesUsed > ticket.slaMinutes) palette.terracotta else palette.onSteel,
                                )
                                Text(
                                    text = "من",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.onSteel,
                                )
                                Text(
                                    text = TagAr.bidiIsolate("${ticket.slaMinutes}"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = palette.onSteel,
                                )
                            }
                            Text(
                                text = "دقيقة",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = slaRemClock,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (slaSecondsRemaining <= 60) palette.terracotta else palette.goldGlow,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenResolveNote,
                    border = BorderStroke(1.2.dp, palette.primary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_resolve_note_button"),
                ) {
                    Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(TagAr.HELPDESK_OPEN_NOTE_CTA, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onRefuseAndEscalate,
                    border = BorderStroke(1.5.dp, palette.terracotta),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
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
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.terracotta,
                    )
                }
            }

            stageContext()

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
                    Text(
                        text = "${TagAr.HELPDESK_REQUESTER_LABEL} ${ticket.requesterNameAr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = TagAr.HELPDESK_DEVICE_LABEL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = ticket.deviceHostname,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.primary,
                            )
                        }
                    }
                    Text(
                        text = "${TagAr.HELPDESK_PRIORITY_PREFIX} ${ticket.priority.titleAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                    )
                }
            }

            if (dayEventsAr.isNotEmpty()) {
                Surface(
                    color = palette.steelHeaderLight,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ticket_day_events_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        dayEventsAr.forEach { ev ->
                            Text(
                                text = "• $ev",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                        }
                    }
                }
            }

            Text(
                text = ticket.descriptionAr,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
            )

            if (ticket.stages.size > 1 || ticket.upstreamHostname.isNotBlank()) {
                val stageIdx = activeStageIndex.coerceIn(0, (ticket.stages.size - 1).coerceAtLeast(0))
                val currentStage = ticket.stages.getOrNull(stageIdx)
                Surface(
                    color = if (cascadingOutageActive) palette.terracotta.copy(alpha = 0.12f) else palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.2.dp, if (cascadingOutageActive) palette.terracotta else palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ticket_stage_info"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (ticket.stages.size > 1 && currentStage != null) {
                            Text(
                                text = "${TagAr.CRISIS_STAGE_BADGE_PREFIX} ${TagAr.bidiIsolate("${stageIdx + 1}/${ticket.stages.size}")} • ${currentStage.titleAr}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = currentStage.descriptionAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                        }
                        if (ticket.upstreamHostname.isNotBlank()) {
                            Text(
                                text = "${TagAr.CASCADE_OUTAGE_BADGE}: ${TagAr.bidiIsolate(ticket.upstreamHostname)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (cascadingOutageActive) palette.terracotta else palette.teal,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (ticket.isUnsafeRequest) {
                Surface(
                    color = palette.terracotta.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.2.dp, palette.terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unsafe_request_notice"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = TagAr.HELPDESK_TICKET_UNSAFE_BADGE,
                            tint = palette.terracotta,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = TagAr.HELPDESK_UNSAFE_HINT,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.terracotta,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Workstation Tools Row (Remote Desktop, ADUC, Employee Chat, Firewall/SIEM)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenRemoteDesktop,
                    border = BorderStroke(1.2.dp, palette.primary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_remote_button"),
                ) {
                    Icon(Icons.Filled.DesktopWindows, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("عن بعد", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenAducPanel,
                    border = BorderStroke(1.2.dp, palette.primary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_aduc_button"),
                ) {
                    Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("الهوية", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenEmployeeChat,
                    border = BorderStroke(1.2.dp, palette.teal),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_chat_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("الموظف", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = onOpenFirewallSiem,
                border = BorderStroke(1.2.dp, palette.amber),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_firewall_button"),
            ) {
                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(TagAr.FIREWALL_PANEL_TITLE, style = MaterialTheme.typography.labelMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenSopBinder,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_sop_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(TagAr.HELPDESK_OPEN_SOP_CTA, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenDeviceConsole,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldGlow),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_console_button"),
                ) {
                    Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(TagAr.HELPDESK_OPEN_CONSOLE_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }

        }
    }
}

private fun signedDelta(value: Int): String = if (value > 0) "+$value" else "$value"

@Composable
private fun androidx.compose.foundation.layout.RowScope.ImpactCell(
    label: String,
    value: String,
    palette: com.deathvalleyos.game.ui.theme.DvosPalette,
) {
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, palette.steelHeader),
        modifier = Modifier.weight(1f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                text = TagAr.bidiIsolate(value),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = if (value.startsWith("+")) palette.teal else palette.terracotta,
                maxLines = 1,
            )
        }
    }
}
