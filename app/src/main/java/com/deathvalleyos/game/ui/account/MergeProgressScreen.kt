package com.deathvalleyos.game.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.deathvalleyos.game.cloud.MergeChoice
import com.deathvalleyos.game.cloud.MergePreviewBundle
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.ui.InfoPair
import com.deathvalleyos.game.ui.ModernAgeDesertMapBackdrop
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@Composable
fun MergeProgressScreen(
    bundle: MergePreviewBundle,
    themeMode: ThemeMode,
    isWide: Boolean,
    isSyncing: Boolean,
    onResolveMerge: (MergeChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("merge_progress_screen"),
    ) {
        ModernAgeDesertMapBackdrop(themeMode = themeMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = TagAr.MERGE_TITLE,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = TagAr.MERGE_SUBTITLE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MergeSourceCard(
                                titleAr = TagAr.MERGE_LOCAL_CARD_TITLE,
                                run = bundle.localRun,
                                archiveCount = bundle.localArchive.entries.size,
                                recommended = bundle.recommendLocal,
                                tag = "merge_local_card",
                                modifier = Modifier.weight(1f),
                            )
                            bundle.cloudRun?.let { cloudRun ->
                                MergeSourceCard(
                                    titleAr = TagAr.MERGE_CLOUD_CARD_TITLE,
                                    run = cloudRun,
                                    archiveCount = bundle.cloudArchiveEntriesCount,
                                    recommended = !bundle.recommendLocal,
                                    tag = "merge_cloud_card",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        MergeSourceCard(
                            titleAr = TagAr.MERGE_LOCAL_CARD_TITLE,
                            run = bundle.localRun,
                            archiveCount = bundle.localArchive.entries.size,
                            recommended = bundle.recommendLocal,
                            tag = "merge_local_card",
                        )
                        bundle.cloudRun?.let { cloudRun ->
                            MergeSourceCard(
                                titleAr = TagAr.MERGE_CLOUD_CARD_TITLE,
                                run = cloudRun,
                                archiveCount = bundle.cloudArchiveEntriesCount,
                                recommended = !bundle.recommendLocal,
                                tag = "merge_cloud_card",
                            )
                        }
                    }

                    Button(
                        onClick = { onResolveMerge(MergeChoice.PICK_NEWEST) },
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.steelHeader,
                            contentColor = palette.onSteel,
                        ),
                        border = BorderStroke(1.5.dp, palette.goldGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("merge_pick_newest_button"),
                    ) {
                        Text(TagAr.MERGE_PICK_NEWEST_CTA, style = MaterialTheme.typography.labelLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onResolveMerge(MergeChoice.PICK_LOCAL) },
                            enabled = !isSyncing,
                            border = BorderStroke(1.2.dp, palette.goldTrim),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("merge_pick_local_button"),
                        ) {
                            Text(TagAr.MERGE_PICK_LOCAL_CTA, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { onResolveMerge(MergeChoice.PICK_CLOUD) },
                            enabled = !isSyncing && bundle.cloudRun != null,
                            border = BorderStroke(1.2.dp, palette.goldTrim),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("merge_pick_cloud_button"),
                        ) {
                            Text(TagAr.MERGE_PICK_CLOUD_CTA, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MergeSourceCard(
    titleAr: String,
    run: RunState,
    archiveCount: Int,
    recommended: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, if (recommended) palette.goldGlow else palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag),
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
                    text = titleAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                if (recommended) {
                    Surface(
                        color = palette.steelHeader,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.goldGlow),
                    ) {
                        Text(
                            text = "الأحدث",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            InfoPair("المؤسس", run.founderCustomization.displayNameAr)
            InfoPair("التقدم", TagAr.formatMonthAr(run.month))
            InfoPair("السيولة", TagAr.formatCurrencyAr(run.cash))
            InfoPair("البذرة", TagAr.bidiIsolate(run.seedCode))
            InfoPair("جولات الأرشيف", TagAr.bidiIsolate(archiveCount.toString()))
        }
    }
}
