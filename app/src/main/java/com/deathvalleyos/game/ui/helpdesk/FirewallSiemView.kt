package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun FirewallSiemView(
    ticket: SupportTicket,
    device: SimDeviceState,
    hqNodes: Map<String, SimDeviceState>,
    upstreamHostname: String,
    cascadingOutageActive: Boolean,
    onInspectNode: (String) -> Unit,
    onToggleRule: (String) -> Unit,
    onBlockIp: (String) -> Unit,
    onContainSiem: (String) -> Unit,
    onRestoreUpstream: (String) -> Unit,
    onOpenResolveNote: () -> Unit,
    onBackToTicket: () -> Unit,
    modifier: Modifier = Modifier,
    isolatedRoomIds: List<String> = emptyList(),
    onToggleIsolateRoom: (String) -> Unit = {},
    stageContext: @Composable () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val effectiveUpstream = upstreamHostname.ifBlank { ticket.upstreamHostname.ifBlank { device.upstreamHostname } }
    val isRoomIsolated = device.roomId in isolatedRoomIds

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("firewall_siem_view"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // The way off this screen leads the card: the cascade, the rules and the SIEM log run
            // past a 360x640 body, and the note button was the last thing on it.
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
                        .testTag("fw_back_ticket_button"),
                ) {
                    Text(TagAr.SOP_BACK_TO_TICKET_CTA, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenResolveNote,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldGlow),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("fw_open_note_button"),
                ) {
                    Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(TagAr.HELPDESK_OPEN_NOTE_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }

            stageContext()

            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = TagAr.FIREWALL_PANEL_TITLE,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = TagAr.FIREWALL_PANEL_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = device.hostname,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.onSteel,
                        )
                    }
                }
            }

            if (hqNodes.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    hqNodes.values.forEach { node ->
                        FilterChip(
                            selected = node.hostname == device.hostname,
                            onClick = { onInspectNode(node.hostname) },
                            label = {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = node.hostname,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    )
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fw_node_${node.hostname}"),
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { onToggleIsolateRoom(device.roomId) },
                border = BorderStroke(1.2.dp, if (isRoomIsolated) palette.amber else palette.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("fw_isolate_room_button"),
            ) {
                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isRoomIsolated) {
                        "${TagAr.RELEASE_ISOLATION_CTA} (${TagAr.ISOLATION_BADGE})"
                    } else {
                        TagAr.ISOLATE_ROOM_CTA
                    },
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            if (effectiveUpstream.isNotBlank()) {
                val borderColor = if (cascadingOutageActive) palette.terracotta else palette.teal
                Surface(
                    color = borderColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.2.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fw_cascade_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (cascadingOutageActive) Icons.Filled.Warning else Icons.Filled.VerifiedUser,
                                contentDescription = TagAr.CASCADE_OUTAGE_BADGE,
                                tint = borderColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (cascadingOutageActive) {
                                    "${TagAr.CASCADE_OUTAGE_BADGE}: ${TagAr.bidiIsolate(effectiveUpstream)}"
                                } else {
                                    "عقدة المنبع ${TagAr.bidiIsolate(effectiveUpstream)} مستقرة ومتصلة"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = borderColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (cascadingOutageActive) {
                            Button(
                                onClick = { onRestoreUpstream(effectiveUpstream) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.terracotta,
                                    contentColor = palette.onSteel,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("fw_restore_upstream_button"),
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "استعادة عقدة المنبع ${TagAr.bidiIsolate(effectiveUpstream)}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            // Firewall Rules List
            Text(
                text = TagAr.FIREWALL_RULES_HEADER,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            if (device.firewallRules.isEmpty()) {
                Text(
                    text = "لا توجد قواعد منافذ مخصصة على هذه العقدة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            } else {
                device.firewallRules.forEach { rule ->
                    val isDeny = rule.action.equals("DENY", ignoreCase = true)
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isDeny) palette.teal else palette.amber),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${rule.portOrService} • ${rule.sourceIp} [${rule.action}]",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (isDeny) palette.teal else palette.terracotta,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = rule.descriptionAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkMuted,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { onToggleRule(rule.id) },
                                border = BorderStroke(1.2.dp, if (isDeny) palette.amber else palette.terracotta),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fw_rule_toggle_${rule.id}"),
                            ) {
                                Text(
                                    text = if (isDeny) TagAr.FIREWALL_TOGGLE_ALLOW else TagAr.FIREWALL_TOGGLE_DENY,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }

            // Correlated SIEM Logs + Suspicious IP Blocking
            Text(
                text = TagAr.FIREWALL_SIEM_HEADER,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            if (device.siemLogs.isEmpty()) {
                Text(
                    text = "السجل الأمني نظيف دون تنبيهات مفتوحة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.teal,
                )
            } else {
                device.siemLogs.forEach { entry ->
                    val ipBlocked = entry.sourceIp in device.blockedIps
                    val statusColor = when {
                        entry.contained -> palette.teal
                        entry.severity == Severity.CRITICAL -> palette.terracotta
                        else -> palette.amber
                    }
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, statusColor),
                        modifier = Modifier.fillMaxWidth(),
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
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${entry.sourceIp} -> ${entry.targetHostname} (${entry.timestampAr})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                val severityLabelAr = when {
                                    entry.contained -> "محتوى"
                                    entry.severity == Severity.CRITICAL -> "حرج"
                                    entry.severity == Severity.STRAIN -> "تنبيه"
                                    else -> "مستقر"
                                }
                                Text(
                                    text = severityLabelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                )
                            }
                            Text(
                                text = entry.summaryAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onBlockIp(entry.sourceIp) },
                                    enabled = !ipBlocked && entry.sourceIp.isNotBlank(),
                                    border = BorderStroke(1.2.dp, if (ipBlocked) palette.teal else palette.terracotta),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("fw_block_ip_${entry.sourceIp}"),
                                ) {
                                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (ipBlocked) "تم الحجب" else TagAr.FIREWALL_BLOCK_IP_CTA,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                Button(
                                    onClick = { onContainSiem(entry.id) },
                                    enabled = !entry.contained,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.steelHeader,
                                        contentColor = palette.onSteel,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("siem_contain_${entry.id}"),
                                ) {
                                    Text(
                                        text = if (entry.contained) "تم الاحتواء" else TagAr.FIREWALL_CONTAIN_CTA,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (device.blockedIps.isNotEmpty()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "Blocked IPs: ${device.blockedIps.joinToString(", ")}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.teal,
                        modifier = Modifier.testTag("fw_blocked_ips_summary"),
                    )
                }
            }

        }
    }
}
