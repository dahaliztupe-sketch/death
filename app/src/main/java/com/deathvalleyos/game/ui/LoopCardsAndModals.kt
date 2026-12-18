package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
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
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.PostMortemReport
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun ShareCardView(
    runState: RunState,
    shareNoticeAr: String?,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val turningDecision = runState.decisionLog.lastOrNull()?.chosenLabelAr ?: "بداية المسار"
    val verdictLine = when {
        runState.campaignMode == CampaignMode.ENDLESS_NOC ->
            "${TagAr.ENDLESS_WAVE_PREFIX} ${TagAr.bidiIsolate(runState.endlessWave.toString())} (${TagAr.ENDLESS_BEST_WAVE_PREFIX} ${TagAr.bidiIsolate(runState.bestEndlessWave.toString())})"
        runState.ending != null -> "النهاية: ${runState.ending.titleAr}"
        SimEngine.isCampaignVictory(runState) -> "الفوز: عبور الستين شهراً وإتمام الإرث"
        else -> "إتمام فصل ${runState.chapter.titleAr}"
    }

    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("share_card_box"),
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
                Text(
                    text = TagAr.SHARE_CARD_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = palette.steelHeader,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = "${runState.chapter.titleAr} • ${TagAr.formatMonthAr(runState.month, BalanceConfig.FULL_CAMPAIGN_MONTHS)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldGlow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(text = verdictLine, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
            Text(
                text = "السيولة: ${TagAr.formatCurrencyAr(runState.cash)} | السوق: ${TagAr.bidiIsolate(runState.productMarketFit.toString())} | الثبات: ${TagAr.bidiIsolate(runState.founder.stability.toString())}%",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
            Text(
                text = "محطة التحول: $turningDecision",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink,
            )
            Text(
                text = "رمز البذرة: ${TagAr.bidiIsolate(runState.seedCode)}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted,
            )
            OutlinedButton(
                onClick = onShareClick,
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("share_card_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(TagAr.SHARE_CARD_CTA, style = MaterialTheme.typography.labelLarge)
            }
            if (shareNoticeAr != null) {
                Text(
                    text = shareNoticeAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.teal,
                    modifier = Modifier.testTag("share_card_notice"),
                )
            }
        }
    }
}

@Composable
fun PostMortemView(
    runState: RunState,
    report: PostMortemReport,
    epilogueLines: List<String>,
    shareNoticeAr: String?,
    onShareCard: () -> Unit,
    onRetryChapter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, palette.terracotta),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, palette.goldTrim, RoundedCornerShape(14.dp))
            .testTag("post_mortem_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = palette.terracotta,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldGlow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = palette.goldGlow, modifier = Modifier.size(18.dp))
                    Text(
                        text = TagAr.POST_MORTEM_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(text = report.summaryAr, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(TagAr.POST_MORTEM_FATAL_DECISION, style = MaterialTheme.typography.labelMedium, color = palette.terracotta)
                    Text(report.fatalChoiceLabelAr, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(TagAr.POST_MORTEM_ALT_AVAILABLE, style = MaterialTheme.typography.labelMedium, color = palette.teal)
                    Text(report.availableAlternativeLabelAr, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                }
            }
            epilogueLines.forEach { line ->
                Text(text = "• $line", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
            ShareCardView(
                runState = runState,
                shareNoticeAr = shareNoticeAr,
                onShareClick = onShareCard,
            )
            Button(
                onClick = onRetryChapter,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("retry_chapter_button"),
            ) {
                Text(TagAr.POST_MORTEM_RETRY_CHAPTER, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ChapterEpilogueView(
    runState: RunState,
    nextChapter: Chapter?,
    epilogueLines: List<String>,
    shareNoticeAr: String?,
    onShareCard: () -> Unit,
    onContinueNextChapter: () -> Unit,
    onNewRun: () -> Unit,
    onOpenHallOfFame: () -> Unit = {},
    onEnterEndlessNoc: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val heading = if (nextChapter == null) {
        TagAr.EPILOGUE_LEGACY_TITLE
    } else {
        "${TagAr.EPILOGUE_TITLE}: ${runState.chapter.titleAr}"
    }
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chapter_epilogue_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = palette.goldGlow, modifier = Modifier.size(18.dp))
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (SimEngine.isCampaignVictory(runState)) {
                Surface(
                    color = palette.goldTrim,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_victory_banner"),
                ) {
                    Text(
                        text = "أكملت الستين شهراً. الحملة انتهت بالفوز في ${TagAr.formatMonthAr(runState.month, BalanceConfig.FULL_CAMPAIGN_MONTHS)}.",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
            epilogueLines.forEach { line ->
                Text(text = line, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
            }
            ShareCardView(
                runState = runState,
                shareNoticeAr = shareNoticeAr,
                onShareClick = onShareCard,
            )
            if (nextChapter != null) {
                Button(
                    onClick = onContinueNextChapter,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("continue_next_chapter_button"),
                ) {
                    Text("${TagAr.EPILOGUE_CONTINUE_CHAPTER}: ${nextChapter.titleAr}", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenHallOfFame,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_hall_of_fame_from_epilogue"),
                ) {
                    Text(TagAr.EPILOGUE_OPEN_HALL_OF_FAME_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onNewRun,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("new_run_button"),
                ) {
                    Text(TagAr.EPILOGUE_NEW_RUN, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onEnterEndlessNoc,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.5.dp, palette.goldGlow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("enter_endless_noc_button"),
                ) {
                    Text(TagAr.ENTER_ENDLESS_NOC_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenHallOfFame,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_hall_of_fame_from_epilogue"),
                ) {
                    Text(TagAr.EPILOGUE_OPEN_HALL_OF_FAME_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onNewRun,
                    border = BorderStroke(1.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("new_run_button"),
                ) {
                    Text(TagAr.EPILOGUE_NEW_RUN, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
