package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.MissionCadence
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMissionSpec
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

private enum class MissionFilter(val labelAr: String) {
    ALL(TagAr.MISSIONS_FILTER_ALL),
    MONTHLY(TagAr.MISSIONS_FILTER_MONTHLY),
    ANNUAL(TagAr.MISSIONS_FILTER_ANNUAL),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionsScreen(
    uiState: GameUiState,
    onClaimMission: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onBackToCommand: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.MISSIONS] ?: ScreenState.SUCCESS
    var activeFilter by remember { mutableStateOf(MissionFilter.ALL) }

    val allMissions = MissionsData.allMissions
    val claimedCount = run.claimedMissionIds.distinct().size
    val claimableCount = SimEngine.claimableMissions(run).size
    val filteredMissions = when (activeFilter) {
        MissionFilter.ALL -> allMissions
        MissionFilter.MONTHLY -> allMissions.filter { it.cadence == MissionCadence.MONTHLY }
        MissionFilter.ANNUAL -> allMissions.filter { it.cadence == MissionCadence.ANNUAL }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("missions_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = palette.amber,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.MISSIONS_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.MISSIONS_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }

        if (screenState == ScreenState.ERROR || screenState == ScreenState.DISABLED) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("missions_summary_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "المنجز: ${TagAr.bidiIsolate(claimedCount.toString())} / ${TagAr.bidiIsolate(allMissions.size.toString())}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "المرحلة: ${run.chapter.titleAr} • ${TagAr.formatMonthAr(run.month, BalanceConfig.FULL_CAMPAIGN_MONTHS)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                    Surface(
                        color = if (claimableCount > 0) palette.teal else palette.steelHeader,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.goldTrim),
                    ) {
                        Text(
                            text = if (claimableCount > 0) {
                                "${TagAr.bidiIsolate(claimableCount.toString())} ${TagAr.MISSIONS_STATUS_READY}"
                            } else {
                                TagAr.MISSIONS_STATUS_IN_PROGRESS
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (claimableCount > 0) palette.onPrimary else palette.goldGlow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = activeFilter == MissionFilter.ALL,
                    onClick = { activeFilter = MissionFilter.ALL },
                    label = { Text(MissionFilter.ALL.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("missions_filter_all"),
                )
                FilterChip(
                    selected = activeFilter == MissionFilter.MONTHLY,
                    onClick = { activeFilter = MissionFilter.MONTHLY },
                    label = { Text(MissionFilter.MONTHLY.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("missions_filter_monthly"),
                )
                FilterChip(
                    selected = activeFilter == MissionFilter.ANNUAL,
                    onClick = { activeFilter = MissionFilter.ANNUAL },
                    label = { Text(MissionFilter.ANNUAL.labelAr, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("missions_filter_annual"),
                )
            }

            filteredMissions.forEach { spec ->
                val isClaimed = spec.id in run.claimedMissionIds
                val canClaim = SimEngine.canClaimMission(run, spec.id)
                MissionSpecCard(
                    spec = spec,
                    progress = MissionsData.progressFraction(run, spec),
                    progressLabel = MissionsData.progressLabelAr(run, spec),
                    isClaimed = isClaimed,
                    canClaim = canClaim,
                    onClaim = { onClaimMission(spec.id) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenAnalytics,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("missions_open_analytics_button"),
            ) {
                Text(TagAr.NAV_ANALYTICS, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBackToCommand,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("missions_back_button"),
            ) {
                Text(TagAr.ACTION_BACK_TO_COMMAND, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MissionSpecCard(
    spec: StrategicMissionSpec,
    progress: Float,
    progressLabel: String,
    isClaimed: Boolean,
    canClaim: Boolean,
    onClaim: () -> Unit,
) {
    val palette = LocalDvosPalette.current
    val statusBg = when {
        isClaimed -> palette.steelHeader
        canClaim -> palette.teal
        else -> palette.surfaceVariant
    }
    val statusFg = when {
        isClaimed -> palette.goldGlow
        canClaim -> palette.onPrimary
        else -> palette.ink
    }
    val statusText = when {
        isClaimed -> TagAr.MISSIONS_STATUS_CLAIMED
        canClaim -> TagAr.MISSIONS_STATUS_READY
        else -> TagAr.MISSIONS_STATUS_IN_PROGRESS
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (canClaim) 2.dp else 1.4.dp,
            color = if (canClaim) palette.teal else palette.goldTrim,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mission_card_${spec.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = spec.cadence.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.ink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = spec.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = spec.descriptionAr,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
            Text(
                text = spec.periodLabelAr,
                style = MaterialTheme.typography.labelMedium,
                color = palette.primary,
            )

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = if (isClaimed || canClaim) palette.teal else palette.amber,
                trackColor = palette.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${TagAr.MISSIONS_REWARD_PREFIX} ${spec.reward.summaryAr}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.teal,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (isClaimed) {
                Surface(
                    color = palette.steelHeader,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mission_claimed_${spec.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = palette.goldGlow,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = TagAr.MISSIONS_CLAIMED_BADGE,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.goldGlow,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else if (canClaim) {
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.steelHeader,
                        contentColor = palette.onSteel,
                    ),
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("claim_mission_${spec.id}"),
                ) {
                    Text(
                        text = TagAr.MISSIONS_CLAIM_CTA,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
