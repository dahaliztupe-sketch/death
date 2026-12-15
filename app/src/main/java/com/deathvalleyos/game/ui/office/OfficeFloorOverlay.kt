package com.deathvalleyos.game.ui.office

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.ForecastThreatBanner
import com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

private data class OfficeSectorPinSpec(
    val tag: String,
    val titleAr: String,
    val statusAr: String,
    val icon: ImageVector,
    val isAlert: Boolean,
    val onClick: () -> Unit,
)

/**
 * Interactive Multi-Room Corporate HQ Map & Live Department Telemetry Overlay.
 */
@Composable
fun OfficeFloorOverlay(
    uiState: GameUiState,
    isWide: Boolean,
    onResumeDecision: () -> Unit,
    onOpenDepartments: () -> Unit,
    onOpenCompany: () -> Unit,
    onOpenTeam: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRemoteDesktop: () -> Unit = onResumeDecision,
    onOpenAduc: () -> Unit = onResumeDecision,
    onOpenTerminal: () -> Unit = onResumeDecision,
    onOpenFirewall: () -> Unit = onResumeDecision,
    onInspectRoom: (String) -> Unit = { _ -> onOpenRemoteDesktop() },
    onToggleIsolateRoom: (String) -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val world = run.toWorldViewState()
    val rival = run.rivals.firstOrNull()
    val unlockedIds = OfficeFloorData.unlockedRooms(run).map { it.id }.toSet()
    val activeZoneDefault = run.activeShift?.activeTicket?.deviceKind?.let(OfficeFloorData::zoneIdForDevice)
        ?: "zone_helpdesk"
    var selectedZoneId by remember(activeZoneDefault) { mutableStateOf(activeZoneDefault) }
    val selectedZone = OfficeFloorData.hqZones.firstOrNull { it.id == selectedZoneId }
        ?: OfficeFloorData.hqZones.first()

    val pins = listOf(
        OfficeSectorPinSpec(
            tag = "map_pin_hq",
            titleAr = TagAr.MAP_PIN_HQ,
            statusAr = "سوق ${TagAr.bidiIsolate(run.productMarketFit.toString())} / دين ${TagAr.bidiIsolate(run.techDebt.toString())}",
            icon = Icons.Filled.Computer,
            isAlert = world.marketTier == MeterTier.DANGER,
            onClick = onResumeDecision,
        ),
        OfficeSectorPinSpec(
            tag = "map_pin_treasury",
            titleAr = TagAr.MAP_PIN_TREASURY,
            statusAr = TagAr.formatRunwayAr(run.runwayMonths()),
            icon = Icons.Filled.AccountBalance,
            isAlert = world.cashTier == MeterTier.DANGER,
            onClick = onOpenCompany,
        ),
        OfficeSectorPinSpec(
            tag = "map_pin_rival",
            titleAr = TagAr.MAP_PIN_RIVAL,
            statusAr = if (rival != null) "${rival.companyNameAr} (${TagAr.bidiIsolate(rival.marketShare.toString())}%)" else "متابعة السوق",
            icon = Icons.Filled.Campaign,
            isAlert = (rival?.marketShare ?: 0) >= 30,
            onClick = onOpenCompany,
        ),
        OfficeSectorPinSpec(
            tag = "map_pin_team",
            titleAr = TagAr.MAP_PIN_TEAM,
            statusAr = "${TagAr.bidiIsolate(run.activeEmployees().size.toString())} • ثبات ${TagAr.bidiIsolate(run.founder.stability.toString())}%",
            icon = Icons.Filled.Groups,
            isAlert = world.founderTier == MeterTier.DANGER,
            onClick = onOpenTeam,
        ),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("map_overview_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = palette.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, palette.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("office_floor_grid"),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "خريطة مقر الشركة متعدد الغرف (${run.chapter.titleAr})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Filled.Hub,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.2.dp, palette.goldTrim, RoundedCornerShape(10.dp)),
                ) {
                    PixelOfficeCanvas(
                        runState = run,
                        themeMode = uiState.settings.themeMode,
                        reducedMotion = uiState.settings.reducedMotion,
                        highlightedZoneId = selectedZone.id,
                        onZoneClick = { zoneId -> selectedZoneId = zoneId },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                HqNetworkTopologyCanvas(
                    runState = run,
                    selectedZoneId = selectedZone.id,
                    onSelectZone = { zoneId -> selectedZoneId = zoneId },
                )

                // Interactive 5 Corporate HQ Zones Grid
                val zoneCols = if (isWide) 3 else 2
                OfficeFloorData.hqZones.chunked(zoneCols).forEach { rowZones ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowZones.forEach { zone ->
                            val unlocked = OfficeFloorData.isZoneUnlocked(zone, run)
                            val tier = OfficeFloorData.zoneStatusTier(zone, run)
                            val isSelected = zone.id == selectedZone.id
                            val tierColor = when {
                                !unlocked -> palette.inkMuted
                                tier == MeterTier.DANGER -> palette.terracotta
                                tier == MeterTier.WARNING -> palette.amber
                                else -> palette.teal
                            }
                            Surface(
                                onClick = { selectedZoneId = zone.id },
                                color = if (isSelected) palette.steelHeader else palette.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) palette.primary else tierColor.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 64.dp)
                                    .testTag("hq_zone_${zone.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = zone.titleAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) palette.goldGlow else palette.ink,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(tierColor),
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = zone.subnetCidr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = if (isSelected) palette.onSteel else palette.inkMuted,
                                            maxLines = 1,
                                        )
                                    }
                                    val zoneOpenIncidents = run.activeShift?.incidentFeed?.count { inc ->
                                        !inc.resolved && (inc.roomId == zone.id || (zone.id == "zone_noc_servers" && inc.hostname.startsWith("AUTH")))
                                    } ?: 0
                                    val zoneNodes = run.activeShift?.hqNodes?.values?.filter { node ->
                                        OfficeFloorData.zoneIdForDevice(node.kind) == zone.id
                                    }.orEmpty()
                                    val nodeBadge = zoneNodes.joinToString(" • ") { it.hostname }
                                    val isIsolated = run.activeShift != null && zone.id in run.activeShift.isolatedRoomIds
                                    Text(
                                        text = when {
                                            !unlocked -> "يُفتح في ${zone.unlockChapter.titleAr}"
                                            isIsolated -> "${TagAr.ISOLATION_BADGE}${if (zoneOpenIncidents > 0) " • حوادث (${TagAr.bidiIsolate(zoneOpenIncidents.toString())})" else ""}"
                                            zoneOpenIncidents > 0 -> "حوادث نشطة (${TagAr.bidiIsolate(zoneOpenIncidents.toString())}) ${if (nodeBadge.isNotBlank()) "• $nodeBadge" else ""}"
                                            nodeBadge.isNotBlank() -> nodeBadge
                                            tier == MeterTier.DANGER -> "عطل / تذكرة نشطة"
                                            tier == MeterTier.WARNING -> "تنبيه شبكة أو طباعة"
                                            else -> "يعمل باستقرار"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            isIsolated -> palette.amber
                                            zoneOpenIncidents > 0 -> palette.terracotta
                                            else -> tierColor
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Selected HQ Room Inspector & Quick Tool Launchers
                val selectedTier = OfficeFloorData.zoneStatusTier(selectedZone, run)
                val selectedUnlocked = OfficeFloorData.isZoneUnlocked(selectedZone, run)
                val selectedZoneNodes = run.activeShift?.hqNodes?.values?.filter {
                    OfficeFloorData.zoneIdForDevice(it.kind) == selectedZone.id
                }.orEmpty()
                val selectedZoneIncidents = run.activeShift?.incidentFeed?.count {
                    !it.resolved && (it.roomId == selectedZone.id || (selectedZone.id == "zone_noc_servers" && it.hostname.startsWith("AUTH")))
                } ?: 0
                val zoneSpecialists = run.activeEmployees().filter { it.assignedRoomId == selectedZone.id }
                Surface(
                    color = palette.steelHeaderLight.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, palette.goldTrim.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hq_zone_detail_card"),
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
                                text = "${selectedZone.titleAr} • ${if (selectedUnlocked) "متصل بالشبكة" else "قيد التجهيز"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.goldGlow,
                                fontWeight = FontWeight.Bold,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${selectedZone.switchHostname} (${selectedZone.subnetCidr})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = palette.onSteel,
                                )
                            }
                        }
                        Text(
                            text = selectedZone.roleAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSteel,
                        )
                        val nodeListLabel = if (selectedZoneNodes.isNotEmpty()) {
                            selectedZoneNodes.joinToString("، ") { "${it.hostname} (${OfficeFloorData.deviceLabelAr(it.kind)})" }
                        } else {
                            selectedZone.devices.joinToString("، ") { OfficeFloorData.deviceLabelAr(it) }
                        }
                        Text(
                            text = "الأجهزة المربوطة: $nodeListLabel • حوادث مفتوحة: ${TagAr.bidiIsolate(selectedZoneIncidents.toString())}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedTier == MeterTier.DANGER || selectedZoneIncidents > 0) palette.amber else palette.inkMuted,
                        )
                        val staffSummary = if (zoneSpecialists.isNotEmpty()) {
                            zoneSpecialists.joinToString("، ") { "${it.nameAr} (${it.roleKind.titleAr})" }
                        } else {
                            "لا يوجد مختص مفرّغ لهذه الغرفة حالياً"
                        }
                        Text(
                            text = "الفريق المعين: $staffSummary",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSteel.copy(alpha = 0.9f),
                        )
                        if (selectedUnlocked && run.activeShift != null) {
                            val selectedIsolated = selectedZone.id in run.activeShift.isolatedRoomIds
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HqQuickToolButton(
                                    label = "فحص العقدة مباشرة",
                                    icon = Icons.Filled.DesktopWindows,
                                    onClick = { onInspectRoom(selectedZone.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hq_inspect_room_button"),
                                )
                                HqQuickToolButton(
                                    label = if (selectedIsolated) TagAr.RELEASE_ISOLATION_CTA else TagAr.ISOLATE_ROOM_CTA,
                                    icon = Icons.Filled.Security,
                                    onClick = { onToggleIsolateRoom(selectedZone.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("isolate_room_${selectedZone.id}"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HqQuickToolButton(
                                    label = "عن بعد",
                                    icon = Icons.Filled.DesktopWindows,
                                    onClick = onOpenRemoteDesktop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hq_open_rdp_button"),
                                )
                                HqQuickToolButton(
                                    label = "الهوية",
                                    icon = Icons.Filled.Badge,
                                    onClick = onOpenAduc,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hq_open_aduc_button"),
                                )
                                HqQuickToolButton(
                                    label = "الطرفية",
                                    icon = Icons.Filled.Terminal,
                                    onClick = onOpenTerminal,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hq_open_terminal_button"),
                                )
                                HqQuickToolButton(
                                    label = TagAr.TOOL_TAB_FIREWALL,
                                    icon = Icons.Filled.Security,
                                    onClick = onOpenFirewall,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hq_open_firewall_button"),
                                )
                            }
                        }
                    }
                }

                // Chapter Expansion Milestones (Preserving office_room_<id> tags)
                val roomCols = if (isWide) 2 else 1
                OfficeFloorData.rooms.chunked(roomCols).forEach { rowRooms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowRooms.forEach { room ->
                            val isUnlocked = room.id in unlockedIds
                            val isCurrent = room.chapter == run.chapter
                            Surface(
                                color = if (isCurrent) palette.steelHeader else palette.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isUnlocked) palette.goldTrim else palette.hairline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("office_room_${room.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "${room.titleAr} • ${room.chapter.titleAr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCurrent) palette.goldGlow else palette.ink,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = room.roleAr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isCurrent) palette.onSteel else palette.inkMuted,
                                    )
                                    Text(
                                        text = if (isUnlocked) {
                                            "مفتوحة • أجهزة: ${room.devices.joinToString("، ") { OfficeFloorData.deviceLabelAr(it) }}"
                                        } else {
                                            "تُفتح في ${room.chapter.titleAr}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCurrent) palette.onSteel.copy(alpha = 0.88f) else palette.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = palette.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, palette.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("map_sectors_board"),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${TagAr.MAP_VIEW_LABEL} • ${run.chapter.titleAr}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                val columns = if (isWide) 4 else 2
                pins.chunked(columns).forEach { rowPins ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPins.forEach { pin ->
                            OfficeSectorPinCard(
                                spec = pin,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = palette.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ForecastThreatBanner(forecastLineAr = run.forecastLineAr)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onResumeDecision,
                        color = palette.steelHeader,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("map_resume_decision_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                            Text(
                                text = TagAr.DEPT_DECISION,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onSteel,
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenDepartments,
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("map_open_hub_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                            Text(
                                text = TagAr.ACTION_OPEN_HUB,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HqQuickToolButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        onClick = onClick,
        color = palette.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.65f)),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = " $label",
                style = MaterialTheme.typography.labelMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OfficeSectorPinCard(
    spec: OfficeSectorPinSpec,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val borderColor = if (spec.isAlert) palette.terracotta else palette.hairline
    val medallionBg = if (spec.isAlert) palette.terracotta else palette.steelHeader

    Surface(
        onClick = spec.onClick,
        color = palette.surfaceVariant.copy(alpha = 0.94f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .heightIn(min = 66.dp)
            .testTag(spec.tag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(medallionBg)
                    .border(1.2.dp, palette.goldGlow, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.titleAr,
                    tint = palette.goldGlow,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = spec.titleAr,
                style = MaterialTheme.typography.labelMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = spec.statusAr,
                style = MaterialTheme.typography.labelMedium,
                color = if (spec.isAlert) palette.terracotta else palette.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
