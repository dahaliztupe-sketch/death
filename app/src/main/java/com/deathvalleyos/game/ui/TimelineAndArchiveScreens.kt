package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.FailureEnding
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineScreen(
    uiState: GameUiState,
    onSelectSubDestination: (AppDestination) -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.TIMELINE] ?: ScreenState.EMPTY
    var selectedChapter by remember { mutableStateOf<Chapter?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("timeline_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(TagAr.NAV_TIMELINE, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
        Text(TagAr.TIMELINE_SUBTITLE, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)

        if (screenState == ScreenState.ERROR || screenState == ScreenState.DISABLED) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else if (screenState == ScreenState.EMPTY || run.decisionLog.isEmpty()) {
            ScreenStateCard(state = ScreenState.EMPTY)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedChapter == null,
                    onClick = { selectedChapter = null },
                    label = { Text(TagAr.TIMELINE_FILTER_ALL, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_filter_all"),
                )
                Chapter.entries.forEach { chapter ->
                    FilterChip(
                        selected = selectedChapter == chapter,
                        onClick = { selectedChapter = chapter },
                        label = { Text(chapter.titleAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("timeline_filter_${chapter.name.lowercase()}"),
                    )
                }
            }

            if (run.historyMarks.isNotEmpty()) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("الآثار الدائمة المسجلة", style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                        run.historyMarks.forEach { mark ->
                            Text("• ${historyMarkLabel(mark)}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        }
                    }
                }
            }

            val filtered = run.decisionLog
                .filter { entry -> selectedChapter == null || chapterForMonth(entry.month) == selectedChapter }
                .asReversed()

            if (filtered.isEmpty()) {
                ScreenStateCard(state = ScreenState.EMPTY)
            } else {
                filtered.forEach { entry ->
                    val ch = chapterForMonth(entry.month)
                    val accent = when (entry.severity) {
                        Severity.CALM -> palette.teal
                        Severity.STRAIN -> palette.amber
                        Severity.CRITICAL -> palette.terracotta
                    }
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                val pillBg = if (entry.severity == Severity.CRITICAL) palette.terracotta else palette.steelHeader
                                val pillFg = if (entry.severity == Severity.CRITICAL) palette.onPrimary else palette.goldGlow
                                Surface(
                                    color = pillBg,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.goldTrim),
                                ) {
                                    Text(
                                        text = "${ch.titleAr} • ${TagAr.formatMonthAr(entry.month, BalanceConfig.FULL_CAMPAIGN_MONTHS)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pillFg,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = TagAr.formatCurrencyAr(entry.cashAfter),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(entry.chosenLabelAr, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                            Text(entry.causeLineAr, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                            Text(
                                text = "البديل المتاح: ${entry.alternativeLabelAr}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { onSelectSubDestination(AppDestination.SETTINGS) },
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("back_to_settings_button"),
        ) {
            Text(TagAr.ACTION_BACK_TO_SETTINGS, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun ArchiveScreen(
    uiState: GameUiState,
    onSelectSubDestination: (AppDestination) -> Unit,
    onReplaySeed: (String) -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val screenState = uiState.tabStates[AppDestination.ARCHIVE] ?: ScreenState.EMPTY
    val entries = uiState.archive.entries
    val unlockedEndings = entries.mapNotNull { it.ending }.toSet()
    val legacyWon = entries.any { it.wonCampaign }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("archive_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(TagAr.NAV_ARCHIVE, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
        Text(TagAr.ARCHIVE_SUBTITLE, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("archive_endings_compendium"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(TagAr.ARCHIVE_ENDINGS_TITLE, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = palette.goldTrim.copy(alpha = 0.5f))
                EndingStatusRow(
                    title = "عبور الستين شهراً — الإرث",
                    unlocked = legacyWon,
                    highlightPositive = true,
                )
                FailureEnding.entries.forEach { ending ->
                    EndingStatusRow(
                        title = ending.titleAr,
                        unlocked = ending in unlockedEndings,
                        highlightPositive = false,
                    )
                }
            }
        }

        if (screenState == ScreenState.ERROR || screenState == ScreenState.DISABLED) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else if (entries.isEmpty()) {
            ScreenStateCard(state = ScreenState.EMPTY)
        } else {
            Text(TagAr.ARCHIVE_RUNS_TITLE, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
            entries.forEach { entry ->
                val badgeColor = if (entry.wonCampaign) palette.teal else palette.terracotta
                val outcomeLabel = entry.ending?.titleAr ?: "عبور الستين شهراً"
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archive_entry_${entry.id}"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = outcomeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold,
                            )
                            Surface(
                                color = palette.steelHeader,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, palette.goldTrim),
                            ) {
                                Text(
                                    text = "${entry.finalChapter.titleAr} • ${TagAr.formatMonthAr(entry.finalMonth, BalanceConfig.FULL_CAMPAIGN_MONTHS)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.goldGlow,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(entry.summaryAr, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                        Text(
                            text = "السيولة: ${TagAr.formatCurrencyAr(entry.finalCash)} | السوق: ${TagAr.bidiIsolate(entry.finalPmf.toString())} | الثبات: ${TagAr.bidiIsolate(entry.finalFounderStability.toString())}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                        if (entry.averageGrade > 0) {
                            Text(
                                text = "${TagAr.ARCHIVE_AVG_GRADE_PREFIX} ${TagAr.bidiIsolate("${entry.averageGrade}%")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.teal,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (entry.fatalChoiceAr.isNotBlank()) {
                            Text(
                                text = "${TagAr.ARCHIVE_CLOSING_EVENT_PREFIX} ${entry.fatalChoiceAr}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.terracotta,
                            )
                        }
                        OutlinedButton(
                            onClick = { onReplaySeed(entry.seedCode) },
                            border = BorderStroke(1.dp, palette.goldTrim),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("replay_seed_${entry.id}"),
                        ) {
                            Text("${TagAr.ARCHIVE_REPLAY_SEED}: ${TagAr.bidiIsolate(entry.seedCode)}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { onSelectSubDestination(AppDestination.HALL_OF_FAME) },
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("archive_open_hall_of_fame_button"),
        ) {
            Text(TagAr.COMPANY_OPEN_HALL_OF_FAME_CTA, style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = { onSelectSubDestination(AppDestination.SETTINGS) },
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("back_to_settings_button"),
        ) {
            Text(TagAr.ACTION_BACK_TO_SETTINGS, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun EndingStatusRow(
    title: String,
    unlocked: Boolean,
    highlightPositive: Boolean,
) {
    val palette = LocalDvosPalette.current
    val statusColor = when {
        unlocked && highlightPositive -> palette.teal
        unlocked -> palette.amber
        else -> palette.inkMuted
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
        Text(
            text = if (unlocked) "تم كشفها" else "غير مكتشفة",
            style = MaterialTheme.typography.labelMedium,
            color = statusColor,
        )
    }
}

private fun chapterForMonth(month: Int): Chapter = when {
    month <= BalanceConfig.CHAPTER_1_MONTHS -> Chapter.GARAGE
    month <= BalanceConfig.CHAPTER_2_MONTHS -> Chapter.VALLEY
    month <= BalanceConfig.CHAPTER_3_MONTHS -> Chapter.OPEN_DESERT
    else -> Chapter.LEGACY
}
