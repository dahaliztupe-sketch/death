package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveDirectoryView(
    ticket: SupportTicket,
    device: SimDeviceState,
    onToggleEnabled: (String) -> Unit,
    onUnlockUser: (String) -> Unit,
    onResetPassword: (String) -> Unit,
    onToggleMfa: (String) -> Unit,
    onToggleMailForward: (String) -> Unit,
    onToggleGroup: (String, String) -> Unit,
    onOpenResolveNote: () -> Unit,
    onBackToTicket: () -> Unit,
    modifier: Modifier = Modifier,
    stageContext: @Composable () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    var searchQuery by rememberSaveable(ticket.id) { mutableStateOf("") }
    var selectedOu by rememberSaveable(ticket.id) { mutableStateOf("ALL") }

    val availableOus = remember(device.users) {
        listOf("ALL") + device.users.map { it.departmentOu }.distinct()
    }
    val filteredUsers = remember(device.users, searchQuery, selectedOu) {
        val q = searchQuery.trim().lowercase()
        device.users.filter { user ->
            val ouOk = selectedOu == "ALL" || user.departmentOu == selectedOu
            val qOk = q.isEmpty() ||
                user.username.lowercase().contains(q) ||
                user.displayNameAr.contains(q) ||
                user.departmentOu.lowercase().contains(q)
            ouOk && qOk
        }
    }
    val managedGroups = listOf("ops", "finance", "vpn", "admins")

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("aduc_panel_view"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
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
                        .testTag("aduc_back_button"),
                ) {
                    Text(TagAr.SOP_BACK_TO_TICKET_CTA, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenResolveNote,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("aduc_open_note_button"),
                ) {
                    Text(TagAr.HELPDESK_OPEN_NOTE_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("ابحث بالاسم أو المعرّف أو الوحدة التنظيمية...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("aduc_search_input"),
            )

            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Badge, contentDescription = null, tint = palette.goldGlow, modifier = Modifier.size(18.dp))
                        Text(
                            text = "دليل المستخدمين والصلاحيات",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onSteel,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = device.hostname,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.goldGlow,
                        )
                    }
                }
            }

            stageContext()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    availableOus.forEach { ou ->
                        val shortOu = if (ou == "ALL") "ALL" else ou.removePrefix("OU=")
                        FilterChip(
                            selected = selectedOu == ou,
                            onClick = { selectedOu = ou },
                            label = {
                                Text(
                                    text = shortOu,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("aduc_ou_$shortOu"),
                        )
                    }
                }
            }

            if (filteredUsers.isEmpty()) {
                Text(
                    text = "لا توجد حسابات مطابقة لعامل التصفية الحالي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            } else {
                filteredUsers.forEach { user ->
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (!user.enabled || user.locked) palette.amber else palette.goldTrim.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aduc_user_card_${user.username}"),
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
                                    text = user.displayNameAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.ink,
                                    fontWeight = FontWeight.Bold,
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${user.username} • ${user.departmentOu}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = palette.primary,
                                    )
                                }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StatusTagBadge(
                                        label = if (user.enabled) "ENABLED" else "DISABLED",
                                        positive = user.enabled,
                                    )
                                    StatusTagBadge(
                                        label = if (user.locked) "LOCKED" else "UNLOCKED",
                                        positive = !user.locked,
                                    )
                                    StatusTagBadge(
                                        label = if (user.mfaEnabled) "MFA:ON" else "MFA:OFF",
                                        positive = user.mfaEnabled,
                                    )
                                    StatusTagBadge(
                                        label = "RST:${user.passwordResetCount}",
                                        positive = true,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleEnabled(user.username) },
                                    border = BorderStroke(1.dp, palette.goldTrim),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("aduc_toggle_enable_${user.username}"),
                                ) {
                                    Text(if (user.enabled) "تعطيل" else "تفعيل", style = MaterialTheme.typography.labelMedium)
                                }
                                if (user.locked) {
                                    OutlinedButton(
                                        onClick = { onUnlockUser(user.username) },
                                        border = BorderStroke(1.dp, palette.amber),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("aduc_unlock_${user.username}"),
                                    ) {
                                        Text("فك القفل", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onResetPassword(user.username) },
                                    border = BorderStroke(1.dp, palette.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("aduc_reset_${user.username}"),
                                ) {
                                    Text("تعيين كلمة السر", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleMfa(user.username) },
                                    border = BorderStroke(1.dp, if (user.mfaEnabled) palette.teal else palette.amber),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("aduc_mfa_${user.username}"),
                                ) {
                                    Text(if (user.mfaEnabled) "إيقاف التحقق" else "تفعيل التحقق", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onToggleMailForward(user.username) },
                                    border = BorderStroke(1.dp, palette.goldTrim),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("aduc_forward_${user.username}"),
                                ) {
                                    Text(if (user.mailboxForwardOn) "إيقاف التحويل" else "تفعيل التحويل", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    managedGroups.forEach { group ->
                                        val isMember = group in user.groups
                                        FilterChip(
                                            selected = isMember,
                                            onClick = { onToggleGroup(user.username, group) },
                                            label = {
                                                Text(
                                                    text = if (isMember) "✓ $group" else "+ $group",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                )
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("aduc_group_${user.username}_$group"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (device.adAuditLog.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.steelHeader)
                        .padding(8.dp)
                        .testTag("aduc_audit_log"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "سجل التغييرات المباشر",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                    )
                    device.adAuditLog.takeLast(3).forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSteel,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusTagBadge(
    label: String,
    positive: Boolean,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = if (positive) palette.teal.copy(alpha = 0.14f) else palette.terracotta.copy(alpha = 0.16f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, if (positive) palette.teal else palette.terracotta),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = if (positive) palette.teal else palette.terracotta,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
