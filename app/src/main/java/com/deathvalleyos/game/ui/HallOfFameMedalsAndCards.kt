package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.HonorMedalTier
import com.deathvalleyos.game.sim.MedalStatusItem
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
internal fun HistoricCampaignsLedgerCard(
    entries: List<ArchiveEntry>,
    onReplaySeed: (String) -> Unit,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hall_of_fame_records_list"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = palette.goldTrim, modifier = Modifier.size(20.dp))
                Text(
                    text = TagAr.HALL_OF_FAME_LEDGER_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (entries.isEmpty()) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hall_of_fame_empty_ledger"),
                ) {
                    Text(
                        text = TagAr.HALL_OF_FAME_EMPTY_LEDGER,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                entries.forEach { entry ->
                    val entryScore = HallOfFameData.resolveArchiveEntryScore(entry)
                    val entryMedals = HallOfFameData.resolveArchiveEntryMedals(entry)
                    val cardBorder = if (entry.wonCampaign) palette.goldGlow else palette.goldTrim.copy(alpha = 0.7f)
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hall_entry_${entry.id}"),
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
                                    text = if (entry.wonCampaign) {
                                        "عبور الستين شهراً — إرث مكتمل"
                                    } else {
                                        entry.ending?.titleAr ?: "نهاية المسار"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (entry.wonCampaign) palette.teal else palette.terracotta,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    color = palette.steelHeader,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.goldTrim),
                                ) {
                                    Text(
                                        text = "${TagAr.bidiIsolate(entryScore.toString())} نقطة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.goldGlow,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${entry.founderNameAr} • ${entry.founderTitleAr}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val avgPart = if (entry.averageGrade > 0) {
                                " • ${TagAr.ARCHIVE_AVG_GRADE_PREFIX} ${TagAr.bidiIsolate("${entry.averageGrade}%")}"
                            } else {
                                ""
                            }
                            Text(
                                text = "${entry.finalChapter.titleAr} • ${TagAr.formatMonthAr(entry.finalMonth, BalanceConfig.FULL_CAMPAIGN_MONTHS)} • أوسمة: ${TagAr.bidiIsolate(entryMedals.size.toString())}$avgPart",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                            Text(
                                text = entry.summaryAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                            OutlinedButton(
                                onClick = { onReplaySeed(entry.seedCode) },
                                border = BorderStroke(1.dp, palette.goldTrim),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("hall_replay_seed_${entry.id}"),
                            ) {
                                Text("${TagAr.ARCHIVE_REPLAY_SEED}: ${TagAr.bidiIsolate(entry.seedCode)}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MedalTrophyCard(
    item: MedalStatusItem,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val spec = item.spec
    val tierColor = Color(spec.tier.badgeHex)

    Surface(
        color = if (item.unlocked) palette.surfaceVariant else palette.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (item.unlocked) 1.6.dp else 1.dp,
            color = if (item.unlocked) tierColor else palette.hairline,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("medal_card_${spec.id}"),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MedalEmblemCanvas(
                tier = spec.tier,
                unlocked = item.unlocked,
                modifier = Modifier.size(46.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = spec.titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (item.unlocked) palette.ink else palette.inkMuted,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = if (item.unlocked) palette.steelHeader else palette.surface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (item.unlocked) palette.goldGlow else palette.hairline),
                    ) {
                        Text(
                            text = "+${TagAr.bidiIsolate(spec.bonusPoints.toString())}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.unlocked) palette.goldGlow else palette.inkMuted,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = spec.descriptionAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = spec.criteriaAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.unlocked) palette.teal else palette.inkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.testTag(
                            if (item.unlocked) "medal_unlocked_${spec.id}" else "medal_locked_${spec.id}",
                        ),
                    ) {
                        Icon(
                            imageVector = if (item.unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (item.unlocked) palette.teal else palette.inkMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (item.unlocked) TagAr.HALL_OF_FAME_MEDAL_UNLOCKED else TagAr.HALL_OF_FAME_MEDAL_LOCKED,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.unlocked) palette.teal else palette.inkMuted,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MedalEmblemCanvas(
    tier: HonorMedalTier,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val baseColor = if (unlocked) Color(tier.badgeHex) else palette.inkMuted.copy(alpha = 0.35f)
    val rimColor = if (unlocked) palette.goldGlow else palette.hairline

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = minOf(w, h) * 0.44f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(baseColor.copy(alpha = 0.95f), baseColor.copy(alpha = 0.65f)),
                center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                radius = r * 1.4f,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = rimColor,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.4f),
        )

        val star = Path().apply {
            moveTo(cx, cy - r * 0.54f)
            lineTo(cx + r * 0.20f, cy - r * 0.16f)
            lineTo(cx + r * 0.54f, cy)
            lineTo(cx + r * 0.20f, cy + r * 0.16f)
            lineTo(cx, cy + r * 0.54f)
            lineTo(cx - r * 0.20f, cy + r * 0.16f)
            lineTo(cx - r * 0.54f, cy)
            lineTo(cx - r * 0.20f, cy - r * 0.16f)
            close()
        }
        drawPath(
            path = star,
            color = if (unlocked) palette.onPrimary.copy(alpha = 0.88f) else palette.surface.copy(alpha = 0.5f),
        )
    }
}
