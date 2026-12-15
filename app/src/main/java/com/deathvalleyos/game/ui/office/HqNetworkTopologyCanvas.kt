package com.deathvalleyos.game.ui.office

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun HqNetworkTopologyCanvas(
    runState: RunState,
    selectedZoneId: String,
    onSelectZone: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val shift = runState.activeShift
    val isolatedIds = shift?.isolatedRoomIds.orEmpty().toSet()
    val spreadEvents = shift?.spreadEventsAr.orEmpty()
    val zoneById = OfficeFloorData.hqZones.associateBy { it.id }

    val relativePositions = mapOf(
        "zone_noc_servers" to Offset(0.50f, 0.18f),
        "zone_helpdesk" to Offset(0.18f, 0.56f),
        "zone_reception" to Offset(0.24f, 0.86f),
        "zone_engineering" to Offset(0.82f, 0.56f),
        "zone_finance_hr" to Offset(0.76f, 0.86f),
    )

    Surface(
        color = palette.surfaceVariant.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("topology_board_card"),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Hub,
                        contentDescription = TagAr.TOPOLOGY_BOARD_TITLE,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = TagAr.TOPOLOGY_BOARD_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (isolatedIds.isNotEmpty()) {
                    Surface(
                        color = palette.amber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.amber),
                    ) {
                        Text(
                            text = "${TagAr.ISOLATION_BADGE}: ${TagAr.bidiIsolate(isolatedIds.size.toString())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.amber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (spreadEvents.isNotEmpty()) {
                Surface(
                    color = palette.terracotta.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.2.dp, palette.terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topology_spread_alert"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = TagAr.TOPOLOGY_SPREAD_ALERT_TITLE,
                            tint = palette.terracotta,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${TagAr.TOPOLOGY_SPREAD_ALERT_TITLE}: ${spreadEvents.last()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.terracotta,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Live Fiber & Subnet Topology Graph
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.steelHeader.copy(alpha = 0.92f)),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("topology_canvas")
                        .semantics { contentDescription = TagAr.TOPOLOGY_BOARD_TITLE },
                ) {
                    val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    OfficeFloorData.topologyEdges.forEach { edge ->
                        val fromRel = relativePositions[edge.fromRoomId] ?: return@forEach
                        val toRel = relativePositions[edge.toRoomId] ?: return@forEach
                        val p1 = Offset(size.width * fromRel.x, size.height * fromRel.y)
                        val p2 = Offset(size.width * toRel.x, size.height * toRel.y)

                        val fromZone = zoneById[edge.fromRoomId]
                        val toZone = zoneById[edge.toRoomId]
                        val fromTier = fromZone?.let { OfficeFloorData.zoneStatusTier(it, runState) } ?: MeterTier.HEALTHY
                        val toTier = toZone?.let { OfficeFloorData.zoneStatusTier(it, runState) } ?: MeterTier.HEALTHY
                        val eitherIsolated = edge.fromRoomId in isolatedIds || edge.toRoomId in isolatedIds
                        val threatLink = !eitherIsolated && (fromTier == MeterTier.DANGER || toTier == MeterTier.DANGER)

                        val linkColor = when {
                            eitherIsolated -> palette.amber.copy(alpha = 0.72f)
                            threatLink -> palette.terracotta
                            fromTier == MeterTier.WARNING || toTier == MeterTier.WARNING -> palette.amber
                            else -> palette.teal.copy(alpha = 0.85f)
                        }
                        drawLine(
                            color = linkColor,
                            start = p1,
                            end = p2,
                            strokeWidth = if (edge.isSpine) 4f else 2.5f,
                            pathEffect = if (eitherIsolated) dashed else null,
                        )
                    }

                    relativePositions.forEach { (zoneId, rel) ->
                        val center = Offset(size.width * rel.x, size.height * rel.y)
                        val zone = zoneById[zoneId]
                        val tier = zone?.let { OfficeFloorData.zoneStatusTier(it, runState) } ?: MeterTier.HEALTHY
                        val isIsolated = zoneId in isolatedIds
                        val isSelected = zoneId == selectedZoneId
                        val fill = when {
                            isIsolated -> palette.amber
                            tier == MeterTier.DANGER -> palette.terracotta
                            tier == MeterTier.WARNING -> palette.amber
                            else -> palette.teal
                        }
                        if (isSelected || isIsolated) {
                            drawCircle(
                                color = if (isIsolated) palette.amber else palette.goldGlow,
                                radius = 15f,
                                center = center,
                                alpha = 0.32f,
                            )
                        }
                        drawCircle(
                            color = fill,
                            radius = if (zoneId == "zone_noc_servers") 11f else 9f,
                            center = center,
                        )
                        if (isSelected) {
                            drawCircle(
                                color = palette.goldGlow,
                                radius = 5f,
                                center = center,
                            )
                        }
                    }
                }
            }

            // Accessible interactive nodes aligned with the topology graph
            val topNodes = listOf("zone_noc_servers", "zone_helpdesk", "zone_engineering")
            val bottomNodes = listOf("zone_reception", "zone_finance_hr")
            listOf(topNodes, bottomNodes).forEach { rowIds ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowIds.forEach { zoneId ->
                        val zone = zoneById[zoneId] ?: return@forEach
                        val isSelected = zoneId == selectedZoneId
                        val isIsolated = zoneId in isolatedIds
                        val tier = OfficeFloorData.zoneStatusTier(zone, runState)
                        val borderColor = when {
                            isSelected -> palette.goldGlow
                            isIsolated -> palette.amber
                            tier == MeterTier.DANGER -> palette.terracotta
                            tier == MeterTier.WARNING -> palette.amber
                            else -> palette.teal.copy(alpha = 0.7f)
                        }
                        Surface(
                            onClick = { onSelectZone(zoneId) },
                            color = if (isSelected) palette.steelHeader else palette.surface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("topology_node_$zoneId"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (isIsolated) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = TagAr.ISOLATION_BADGE,
                                        tint = palette.amber,
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(borderColor),
                                    )
                                }
                                Text(
                                    text = zone.titleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) palette.onSteel else palette.ink,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
