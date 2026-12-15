package com.deathvalleyos.game.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.FounderSpecialization
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun GlobalLeaderboardScreen(
    uiState: GameUiState,
    onSelectOrderByWave: (Boolean) -> Unit,
    onRetryLoad: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val entries = uiState.leaderboardEntries
    val myUid = uiState.currentUserId
    val myRankIdx = entries.indexOfFirst { it.userId == myUid }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("leaderboard_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = TagAr.LEADERBOARD_TITLE,
                tint = palette.goldTrim,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(TagAr.LEADERBOARD_TITLE, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
                Text(TagAr.LEADERBOARD_SUBTITLE, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !uiState.leaderboardOrderByWave,
                onClick = { onSelectOrderByWave(false) },
                label = { Text(TagAr.LEADERBOARD_TAB_CAMPAIGN, style = MaterialTheme.typography.labelMedium) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("leaderboard_tab_campaign"),
            )
            FilterChip(
                selected = uiState.leaderboardOrderByWave,
                onClick = { onSelectOrderByWave(true) },
                label = { Text(TagAr.LEADERBOARD_TAB_ENDLESS, style = MaterialTheme.typography.labelMedium) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("leaderboard_tab_endless"),
            )
        }

        uiState.userProfile?.let { profile ->
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("leaderboard_my_rank_card"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = TagAr.LEADERBOARD_MY_RANK_LABEL,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldGlow,
                        )
                        Text(
                            text = "${profile.displayNameAr} • ${profile.companyNameAr}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onSteel,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (myRankIdx >= 0) "#${TagAr.bidiIsolate((myRankIdx + 1).toString())}" else "--",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.goldGlow,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (uiState.leaderboardOrderByWave) {
                                "${TagAr.ENDLESS_WAVE_PREFIX} ${TagAr.bidiIsolate(profile.bestEndlessWave.toString())}"
                            } else {
                                "${TagAr.bidiIsolate(profile.bestCampaignScore.toString())} نقطة"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSteel,
                        )
                    }
                }
            }
        }

        when {
            uiState.isLeaderboardLoading && entries.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = palette.primary)
                }
            }
            uiState.leaderboardErrorAr != null && entries.isEmpty() -> {
                Surface(
                    color = palette.terracotta.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, palette.terracotta),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = uiState.leaderboardErrorAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.terracotta,
                        )
                        Button(
                            onClick = onRetryLoad,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("leaderboard_retry_button"),
                        ) {
                            Text("إعادة المحاولة", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            entries.isEmpty() -> {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = TagAr.LEADERBOARD_EMPTY_LABEL,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
            else -> {
                entries.forEachIndexed { index, entry ->
                    val isMe = entry.userId == myUid
                    val emblem = FounderEmblem.fromId(entry.emblemId)
                    val spec = FounderSpecialization.fromId(entry.specializationId)
                    Surface(
                        color = if (isMe) palette.surfaceVariant else palette.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (isMe) 1.8.dp else 1.2.dp, if (isMe) palette.goldGlow else palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leaderboard_row_${entry.userId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = TagAr.bidiIsolate("${index + 1}"),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (index < 3) palette.goldTrim else palette.inkMuted,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = emblemIcon(emblem),
                                contentDescription = emblem.labelAr,
                                tint = palette.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.displayNameAr} • ${entry.companyNameAr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.ink,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${spec.titleAr} • أوسمة ${TagAr.bidiIsolate(entry.achievementCount.toString())}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (uiState.leaderboardOrderByWave) {
                                    "موجة ${TagAr.bidiIsolate(entry.bestEndlessWave.toString())}"
                                } else {
                                    "${TagAr.bidiIsolate(entry.bestCampaignScore.toString())} نقطة"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.teal,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onBack,
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("leaderboard_back_button"),
        ) {
            Text(TagAr.ACTION_BACK, style = MaterialTheme.typography.labelLarge)
        }
    }
}
