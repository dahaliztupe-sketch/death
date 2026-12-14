package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.HqIncidentEntry
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.office.OfficeFloorData
import com.deathvalleyos.game.ui.office.PixelPalette
import com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemoteDesktopView(
    ticket: SupportTicket,
    device: SimDeviceState,
    themeMode: ThemeMode,
    onToggleVpn: () -> Unit,
    onFixDnsAndProxy: () -> Unit,
    onKillRogueProcess: () -> Unit,
    onClearPrintJob: (String) -> Unit,
    onQuarantineMail: () -> Unit,
    onToggleService: (String) -> Unit,
    onOpenResolveNote: () -> Unit,
    onBackToTicket: () -> Unit,
    modifier: Modifier = Modifier,
    hqNodes: Map<String, SimDeviceState> = emptyMap(),
    incidentFeed: List<HqIncidentEntry> = emptyList(),
    automationCredits: Int = 0,
    onInspectNode: (String) -> Unit = {},
    onRunAutomation: () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val pixel = PixelPalette.resolve(themeMode)

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("remote_desktop_view"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Remote Desktop Window Chrome
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(pixel.phosphorOk),
                        )
                        Icon(
                            imageVector = Icons.Filled.DesktopWindows,
                            contentDescription = "سطح المكتب البعيد",
                            tint = palette.goldGlow,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "جلسة سطح المكتب البعيد",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onSteel,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${device.hostname} • ${device.ipAddress}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.goldGlow,
                        )
                    }
                }
            }

            if (hqNodes.size > 1) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rdp_node_switcher"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "شبكة عُقَد المقر المترابطة",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            hqNodes.values.forEach { node ->
                                FilterChip(
                                    selected = node.hostname == device.hostname,
                                    onClick = { onInspectNode(node.hostname) },
                                    label = {
                                        Text(
                                            text = "${TagAr.bidiIsolate(node.hostname)} • ${OfficeFloorData.deviceLabelAr(node.kind)}",
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("rdp_node_${node.hostname}"),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = palette.steelHeaderLight.copy(alpha = 0.25f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (automationCredits > 0) palette.teal else palette.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rdp_automation_card"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${TagAr.AUTOMATION_CREDITS_LABEL} ${TagAr.bidiIsolate(automationCredits.toString())}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (automationCredits > 0) {
                                if (ticket.isUnsafeRequest) "فحص أمني آلي قبل التصعيد" else "إصلاح الحزمة القياسية خلال دقيقة واحدة"
                            } else {
                                TagAr.AUTOMATION_EARN_HINT
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                    Button(
                        onClick = onRunAutomation,
                        enabled = automationCredits > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.teal, contentColor = palette.onPrimary),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rdp_run_automation_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(TagAr.AUTOMATION_RUN_CTA, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Network & DNS Card
            Surface(
                color = pixel.monitorScreen,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Lan, contentDescription = null, tint = palette.primary, modifier = Modifier.size(17.dp))
                        Text(
                            text = "لوحة الشبكة ونظام الأسماء والبروكسي",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onSteel,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "VPN: ${if (device.vpnConnected) "CONNECTED" else "DISCONNECTED"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (device.vpnConnected) pixel.phosphorOk else pixel.phosphorAlert,
                            )
                            Text(
                                text = "DNS: ${if (device.autoDnsEnabled) "AUTO" else "BROKEN"} | Proxy: ${device.rogueProxyHost.ifBlank { "NONE" }}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (device.autoDnsEnabled && device.rogueProxyHost.isBlank()) pixel.phosphorOk else pixel.phosphorWarn,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onToggleVpn,
                            border = BorderStroke(1.2.dp, if (device.vpnConnected) palette.teal else palette.amber),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("rdp_toggle_vpn_button"),
                        ) {
                            Text(
                                text = if (device.vpnConnected) "فصل النفق المشفر" else "توصيل النفق المشفر",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                        }
                        OutlinedButton(
                            onClick = onFixDnsAndProxy,
                            border = BorderStroke(1.2.dp, palette.primary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("rdp_fix_dns_button"),
                        ) {
                            Text(
                                text = "إصلاح الأسماء والبروكسي",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.goldGlow,
                            )
                        }
                    }
                }
            }

            // Task Manager / Runaway Process
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (device.highCpuProcess.isNotBlank()) palette.terracotta else palette.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = if (device.highCpuProcess.isNotBlank()) palette.terracotta else palette.teal,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "مدير العمليات والمعالج",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.ink,
                                fontWeight = FontWeight.Bold,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = device.highCpuProcess.ifBlank { "CPU load nominal (<18%)" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (device.highCpuProcess.isNotBlank()) palette.terracotta else palette.teal,
                                )
                            }
                        }
                    }
                    if (device.highCpuProcess.isNotBlank()) {
                        Button(
                            onClick = onKillRogueProcess,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.terracotta, contentColor = palette.onPrimary),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("rdp_kill_proc_button"),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إنهاء العملية", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // System Services Grid
            if (device.services.isNotEmpty()) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "خدمات النظام التفاعلية",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.ink,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                device.services.entries.forEach { (svc, isRunning) ->
                                    Surface(
                                        onClick = { onToggleService(svc) },
                                        color = if (isRunning) palette.steelHeader else palette.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.2.dp, if (isRunning) palette.teal else palette.terracotta),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("rdp_svc_$svc"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isRunning) palette.teal else palette.terracotta),
                                            )
                                            Text(
                                                text = "$svc (${if (isRunning) "ON" else "OFF"})",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                color = if (isRunning) palette.goldGlow else palette.ink,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Print Spooler Jobs (when jobs exist)
            if (device.printJobs.isNotEmpty()) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.amber),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, tint = palette.amber, modifier = Modifier.size(16.dp))
                            Text(
                                text = "مهام الطباعة العالقة",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.ink,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                device.printJobs.forEach { jobId ->
                                    OutlinedButton(
                                        onClick = { onClearPrintJob(jobId) },
                                        border = BorderStroke(1.2.dp, palette.amber),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("rdp_clear_job_$jobId"),
                                    ) {
                                        Text(
                                            text = "Clear $jobId",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Suspicious Mail Quarantine Inspector
            if (device.suspiciousEmailSubject.isNotBlank()) {
                Surface(
                    color = if (device.suspiciousEmailQuarantined) palette.teal.copy(alpha = 0.12f) else palette.terracotta.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.2.dp, if (device.suspiciousEmailQuarantined) palette.teal else palette.terracotta),
                    modifier = Modifier.fillMaxWidth(),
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
                                imageVector = Icons.Filled.Email,
                                contentDescription = null,
                                tint = if (device.suspiciousEmailQuarantined) palette.teal else palette.terracotta,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "فحص رسالة واردة على محطة المستخدم",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.ink,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = device.suspiciousEmailSubject,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.ink,
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "From: ${device.suspiciousEmailSender}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.inkMuted,
                            )
                        }
                        if (!device.suspiciousEmailQuarantined) {
                            OutlinedButton(
                                onClick = onQuarantineMail,
                                border = BorderStroke(1.2.dp, palette.terracotta),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("rdp_quarantine_mail_button"),
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = palette.terracotta, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("عزل الرسالة المشبوهة وإحالتها للفحص", color = palette.terracotta, style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Text(
                                text = "تم عزل الرسالة بنجاح في الحجر الأمني.",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.teal,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (incidentFeed.isNotEmpty()) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rdp_incident_feed"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "سجل الحوادث المشترك بين الغرف",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        incidentFeed.takeLast(4).reversed().forEach { entry ->
                            val badgeColor = when {
                                entry.resolved -> palette.teal
                                entry.severity == Severity.CRITICAL -> palette.terracotta
                                else -> palette.amber
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${TagAr.bidiIsolate(entry.timestampAr)} • ${entry.messageAr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (entry.resolved) "مُعالج" else "نشط",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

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
                        .testTag("rdp_back_button"),
                ) {
                    Text(TagAr.SOP_BACK_TO_TICKET_CTA, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenResolveNote,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("rdp_open_note_button"),
                ) {
                    Text(TagAr.HELPDESK_OPEN_NOTE_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
