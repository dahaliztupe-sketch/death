package com.deathvalleyos.game.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.cloud.LocalSlotMeta
import com.deathvalleyos.game.cloud.SaveSlotIds
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.InfoPair
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun SaveSlotsScreen(
    uiState: GameUiState,
    onSwitchSlot: (String) -> Unit,
    onNewCampaignInSlot: (String) -> Unit,
    onSyncSlotNow: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onBackToCommand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val slots = if (uiState.saveSlots.isNotEmpty()) {
        uiState.saveSlots
    } else {
        SaveSlotIds.ALL.mapIndexed { idx, slotId ->
            LocalSlotMeta(slotId = slotId, slotNumber = idx + 1, hasRun = slotId == uiState.activeSlotId)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("save_slots_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = TagAr.SAVE_SLOTS_TITLE,
                tint = palette.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(TagAr.SAVE_SLOTS_TITLE, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
                Text(TagAr.SAVE_SLOTS_SUBTITLE, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
        }

        if (uiState.cloudSyncNoticeAr != null) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, palette.teal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_slots_notice_banner"),
            ) {
                Text(
                    text = uiState.cloudSyncNoticeAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.teal,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        slots.forEach { slot ->
            val isActive = slot.slotId == uiState.activeSlotId
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(if (isActive) 2.dp else 1.5.dp, if (isActive) palette.goldGlow else palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("slot_card_${slot.slotId}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "الخانة ${TagAr.bidiIsolate(slot.slotNumber.toString())}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isActive) {
                                Surface(
                                    color = palette.steelHeader,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.goldGlow),
                                ) {
                                    Text(
                                        text = TagAr.SAVE_SLOT_ACTIVE_BADGE,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.goldGlow,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (slot.hasRun) {
                                Icon(
                                    imageVector = if (slot.syncedToCloud) Icons.Filled.CloudDone else Icons.Filled.CloudUpload,
                                    contentDescription = if (slot.syncedToCloud) TagAr.SAVE_SLOT_SYNCED_BADGE else TagAr.SAVE_SLOT_LOCAL_PENDING_BADGE,
                                    tint = if (slot.syncedToCloud) palette.teal else palette.amber,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    if (!slot.hasRun) {
                        Text(
                            text = TagAr.SAVE_SLOT_EMPTY_LABEL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    } else {
                        InfoPair("الشركة", slot.companyNameAr.ifBlank { TagAr.APP_TITLE })
                        InfoPair(
                            "المسار",
                            if (slot.campaignMode == CampaignMode.ENDLESS_NOC) {
                                "${TagAr.ENDLESS_WAVE_PREFIX} ${TagAr.bidiIsolate(slot.endlessWave.toString())}"
                            } else {
                                TagAr.formatMonthAr(slot.month)
                            },
                        )
                        InfoPair("السيولة", TagAr.formatCurrencyAr(slot.cash))
                        InfoPair("ملاءمة السوق", "${TagAr.bidiIsolate(slot.pmf.toString())}%")
                        InfoPair(
                            "حالة المزامنة",
                            if (slot.syncedToCloud) TagAr.SAVE_SLOT_SYNCED_BADGE else TagAr.SAVE_SLOT_LOCAL_PENDING_BADGE,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (slot.hasRun) {
                            Button(
                                onClick = { onSwitchSlot(slot.slotId) },
                                enabled = !uiState.isCloudSyncing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.steelHeader,
                                    contentColor = palette.onSteel,
                                ),
                                border = BorderStroke(1.2.dp, palette.goldGlow),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("slot_load_${slot.slotId}"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(TagAr.SAVE_SLOT_LOAD_CTA, style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = { onNewCampaignInSlot(slot.slotId) },
                                enabled = !uiState.isCloudSyncing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.steelHeader,
                                    contentColor = palette.onSteel,
                                ),
                                border = BorderStroke(1.2.dp, palette.goldGlow),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("slot_new_${slot.slotId}"),
                            ) {
                                Text(TagAr.SAVE_SLOT_NEW_CTA, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (slot.hasRun) {
                            OutlinedButton(
                                onClick = { onSyncSlotNow(slot.slotId) },
                                enabled = !uiState.isCloudSyncing,
                                border = BorderStroke(1.2.dp, palette.teal),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("slot_sync_${slot.slotId}"),
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = TagAr.SAVE_SLOT_SYNC_CTA, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(TagAr.SAVE_SLOT_SYNC_CTA, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onDeleteSlot(slot.slotId) },
                                enabled = !uiState.isCloudSyncing,
                                border = BorderStroke(1.2.dp, palette.terracotta),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("slot_delete_${slot.slotId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = TagAr.SAVE_SLOT_DELETE_CTA,
                                    tint = palette.terracotta,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    if (slot.hasRun) {
                        OutlinedButton(
                            onClick = { onNewCampaignInSlot(slot.slotId) },
                            enabled = !uiState.isCloudSyncing,
                            border = BorderStroke(1.dp, palette.goldTrim),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("slot_new_${slot.slotId}"),
                        ) {
                            Text(TagAr.SAVE_SLOT_NEW_CTA, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onBackToCommand,
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("save_slots_back_button"),
        ) {
            Text(TagAr.ACTION_BACK, style = MaterialTheme.typography.labelLarge)
        }
    }
}
