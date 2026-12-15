package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.office.PixelFounderPortraitCanvas
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

private enum class MedalFilterMode(val labelAr: String) {
    ALL("كل الأوسمة"),
    UNLOCKED("المُحرَزة"),
    LOCKED("قيد الإنجاز"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HallOfFameScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onReplaySeed: (String) -> Unit,
    onOpenHqStudio: () -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLeaderboard: () -> Unit = {},
    onOpenCareerProfile: () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.HALL_OF_FAME] ?: ScreenState.SUCCESS
    val summary = remember(run, uiState.archive) {
        HallOfFameData.buildHallOfFameSummary(run, uiState.archive)
    }
    var medalFilter by remember { mutableStateOf(MedalFilterMode.ALL) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("hall_of_fame_screen"),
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
                tint = palette.goldTrim,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.HALL_OF_FAME_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.HALL_OF_FAME_SUBTITLE,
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
            return
        }

        Surface(
            color = palette.steelHeader,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(2.dp, palette.goldGlow),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hall_of_fame_summary_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PixelFounderPortraitCanvas(
                        customization = run.founderCustomization,
                        tier = run.toWorldViewState().founderTier,
                        modifier = Modifier.size(66.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = run.founderCustomization.displayNameAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onSteel,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = summary.rank.titleAr,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.goldGlow,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = summary.rank.subtitleAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSteel.copy(alpha = 0.88f),
                        )
                    }
                    Surface(
                        color = palette.steelHeaderLight,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, palette.goldGlow),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = TagAr.HALL_OF_FAME_CUMULATIVE_LABEL,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                            Text(
                                text = TagAr.bidiIsolate(summary.cumulativePoints.toString()),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.goldGlow,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("hall_of_fame_total_points"),
                            )
                        }
                    }
                }

                val nextRank = summary.nextRank
                if (nextRank != null) {
                    val span = (nextRank.minPoints - summary.rank.minPoints).coerceAtLeast(1)
                    val progress = ((summary.cumulativePoints - summary.rank.minPoints).toFloat() / span).coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "الرتبة التالية: ${nextRank.titleAr}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                            Text(
                                text = "${TagAr.bidiIsolate(summary.cumulativePoints.toString())} / ${TagAr.bidiIsolate(nextRank.minPoints.toString())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.goldGlow,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = palette.goldGlow,
                            trackColor = palette.steelHeaderLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                    }
                } else {
                    Text(
                        text = "بلغت أعلى مرتبة قيادية في صالة العرض الكبرى.",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.goldGlow,
                        fontWeight = FontWeight.Bold,
                    )
                }

                HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.45f))

                val kpis = listOf(
                    TagAr.HALL_OF_FAME_CURRENT_RUN_LABEL to TagAr.bidiIsolate(summary.currentRunProjectedPoints.toString()),
                    TagAr.HALL_OF_FAME_VICTORIES_LABEL to TagAr.bidiIsolate(summary.legacyVictoriesCount.toString()),
                    TagAr.HALL_OF_FAME_BEST_SCORE_LABEL to TagAr.bidiIsolate(summary.highestRunScore.toString()),
                    TagAr.HALL_OF_FAME_PEAK_CASH_LABEL to TagAr.formatCurrencyAr(summary.peakCashRecorded),
                )
                val cols = if (isWide) 4 else 2
                kpis.chunked(cols).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { (label, valText) ->
                            Surface(
                                color = palette.steelHeaderLight,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.onSteel.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = valText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.goldGlow,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hall_of_fame_medals_section"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = palette.goldTrim, modifier = Modifier.size(20.dp))
                        Text(
                            text = TagAr.HALL_OF_FAME_MEDALS_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${TagAr.bidiIsolate(summary.unlockedMedalIds.size.toString())} / ${TagAr.bidiIsolate(summary.medals.size.toString())}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.teal,
                        fontWeight = FontWeight.Bold,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MedalFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = medalFilter == mode,
                            onClick = { medalFilter = mode },
                            label = { Text(mode.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("medal_filter_${mode.name.lowercase()}"),
                        )
                    }
                }

                val filteredMedals = when (medalFilter) {
                    MedalFilterMode.ALL -> summary.medals
                    MedalFilterMode.UNLOCKED -> summary.medals.filter { it.unlocked }
                    MedalFilterMode.LOCKED -> summary.medals.filter { !it.unlocked }
                }

                if (filteredMedals.isEmpty()) {
                    Text(
                        text = if (medalFilter == MedalFilterMode.UNLOCKED) {
                            "لم تُفتح أوسمة بعد؛ واصل التقدّم في الفصول أو المهام لفتح أول وسام."
                        } else {
                            "أحرزت جميع الأوسمة المتاحة في صالة العرض الكبرى!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )
                } else {
                    val medalCols = if (isWide) 2 else 1
                    filteredMedals.chunked(medalCols).forEach { rowMedals ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowMedals.forEach { item ->
                                MedalTrophyCard(
                                    item = item,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowMedals.size < medalCols) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        HistoricCampaignsLedgerCard(
            entries = uiState.archive.entries,
            onReplaySeed = onReplaySeed,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onOpenHqStudio,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("hall_open_hq_studio_button"),
            ) {
                Icon(Icons.Filled.Apartment, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(TagAr.NAV_HQ_STUDIO, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBackToCompany,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("hall_back_company_button"),
            ) {
                Text(TagAr.NAV_COMPANY, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenLeaderboard,
                border = BorderStroke(1.2.dp, palette.goldGlow),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("hall_open_leaderboard_button"),
            ) {
                Text(TagAr.NAV_LEADERBOARD, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenCareerProfile,
                border = BorderStroke(1.2.dp, palette.teal),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("hall_open_career_profile_button"),
            ) {
                Text(TagAr.NAV_CAREER_PROFILE, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
