package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.sp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.HqIncidentEntry
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.office.PixelPalette
import com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceConsoleView(
    ticket: SupportTicket,
    device: SimDeviceState,
    themeMode: ThemeMode,
    onExecuteCommand: (String) -> Unit,
    onOpenResolveNote: () -> Unit,
    onBackToTicket: () -> Unit,
    modifier: Modifier = Modifier,
    hqNodes: Map<String, SimDeviceState> = emptyMap(),
    incidentFeed: List<HqIncidentEntry> = emptyList(),
    stageContext: @Composable () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val pixel = PixelPalette.resolve(themeMode)
    var inputText by rememberSaveable(ticket.id) { mutableStateOf("") }

    val quickCommands = buildList {
        add("help")
        add("nodes")
        add("connect")
        add("traceroute")
        add("events")
        add("users")
        addAll(listOf("ipconfig", "netstat", "ps", "tail"))
        when (ticket.deviceKind) {
            DeviceKind.WORKSTATION -> addAll(listOf("enable", "disable", "unlock", "reset", "services", "start", "kill"))
            DeviceKind.PRINTER -> addAll(listOf("queue", "clear", "services", "start", "stop", "kill"))
            DeviceKind.MAIL_SERVER -> addAll(listOf("mailboxes", "forward", "services", "start", "nslookup"))
            DeviceKind.FILE_SERVER -> addAll(listOf("shares", "grant", "groups", "add", "remove", "kill"))
            DeviceKind.IDENTITY_NODE -> addAll(listOf("groups", "add", "remove", "enable", "disable", "unlock", "reset", "nslookup"))
        }
    }.distinct()

    val quickTargets = buildList {
        hqNodes.keys.forEach { add(it) }
        device.users.forEach { add(it.username) }
        device.services.keys.forEach { add(it) }
        device.printJobs.forEach { add(it) }
        device.shares.map { it.shareName }.distinct().forEach { add(it) }
        if (ticket.deviceKind == DeviceKind.MAIL_SERVER) {
            add("on")
            add("off")
        }
        if (ticket.deviceKind == DeviceKind.FILE_SERVER) {
            add("read")
            add("write")
        }
        if (ticket.deviceKind == DeviceKind.IDENTITY_NODE || ticket.deviceKind == DeviceKind.FILE_SERVER) {
            addAll(listOf("ops", "finance", "vpn", "admins"))
        }
    }.distinct().take(14)

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .testTag("device_console"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // The two ways off this screen lead the card, and the prompt sits directly under them:
            // the console is taller than a 360x640 body, so anything below the output pane was a
            // control the player had to scroll to find. The output log and the quick-command chips
            // come after them.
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
                        .testTag("console_back_button"),
                ) {
                    Text(TagAr.SOP_BACK_TO_TICKET_CTA, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenResolveNote,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("console_open_note_button"),
                ) {
                    Text(TagAr.HELPDESK_OPEN_NOTE_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }
            // The prompt and its run button come second, above the header and the output pane: on a
            // cascading ticket a crisis-stage banner sits above this card, and anything that drifted
            // below the banner went back off screen.
            // Hybrid keyboard terminal input + Execute button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = TagAr.CONSOLE_INPUT_HINT,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("terminal_input"),
                    )
                }
                Button(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onExecuteCommand(inputText)
                            inputText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldGlow),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("terminal_run_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(TagAr.CONSOLE_RUN_CTA, style = MaterialTheme.typography.labelLarge)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = TagAr.CONSOLE_TITLE,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = TagAr.CONSOLE_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = TagAr.bidiIsolate(device.hostname),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFamily,
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (hqNodes.isNotEmpty() || incidentFeed.isNotEmpty()) {
                Text(
                    text = "عُقَد المقر المتصلة: ${TagAr.bidiIsolate(hqNodes.size.coerceAtLeast(1).toString())} • حوادث مفتوحة: ${TagAr.bidiIsolate(incidentFeed.count { !it.resolved }.toString())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                )
            }

            // Retro CRT console output surface
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 112.dp, max = 200.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(pixel.monitorScreen)
                    .border(1.5.dp, palette.goldTrim, RoundedCornerShape(8.dp))
                    .padding(10.dp)
                    .testTag("terminal_output"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (device.consoleHistory.isEmpty()) {
                    Text(
                        text = TagAr.CONSOLE_READY_LINE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = pixel.phosphorOk,
                    )
                } else {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            device.consoleHistory.takeLast(8).forEach { line ->
                                Text(
                                    text = line,
                                    color = if (line == "unknown command") pixel.phosphorAlert else pixel.phosphorOk,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }
                }
            }


            // Suggested command hints (when present) + quick command chips
            Text(
                text = TagAr.CONSOLE_QUICK_COMMANDS,
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted,
                fontWeight = FontWeight.Bold,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ticket.sopPage.commandHints.forEachIndexed { idx, hint ->
                        QuickTokenChip(
                            label = hint,
                            highlighted = true,
                            onClick = { inputText = hint },
                            modifier = Modifier.testTag("hint_cmd_$idx"),
                        )
                    }
                    quickCommands.forEach { cmd ->
                        val noArg = cmd in setOf(
                            "help", "nodes", "events", "users", "groups", "services", "queue",
                            "mailboxes", "shares", "ipconfig", "netstat", "ps", "tail",
                        )
                        QuickTokenChip(
                            label = cmd,
                            highlighted = false,
                            onClick = { inputText = if (noArg) cmd else "$cmd " },
                            modifier = Modifier.testTag("quick_cmd_$cmd"),
                        )
                    }
                }
            }

            if (quickTargets.isNotEmpty()) {
                Text(
                    text = TagAr.CONSOLE_QUICK_TARGETS,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                    fontWeight = FontWeight.Bold,
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        quickTargets.forEach { target ->
                            QuickTokenChip(
                                label = target,
                                highlighted = false,
                                onClick = {
                                    val prefix = inputText.trimEnd()
                                    inputText = if (prefix.isEmpty()) "$target " else "$prefix $target "
                                },
                                modifier = Modifier.testTag("quick_target_$target"),
                            )
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun QuickTokenChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        onClick = onClick,
        color = if (highlighted) palette.steelHeader else palette.surfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (highlighted) palette.goldGlow else palette.goldTrim),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFamily,
            color = if (highlighted) palette.goldGlow else palette.ink,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        )
    }
}
