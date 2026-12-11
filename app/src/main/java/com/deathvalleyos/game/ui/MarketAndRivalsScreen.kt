package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun MarketAndRivalsScreen(
    uiState: GameUiState,
    onExecuteRivalCounterMove: (RivalCounterMoveType) -> Unit,
    onOpenExpansionMap: () -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.MARKET_RIVALS] ?: ScreenState.SUCCESS
    val footprint = StrategicMapData.summarizeFootprint(run.expandedLocationIds)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("market_rivals_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                contentDescription = TagAr.MARKET_RIVALS_TITLE,
                tint = palette.terracotta,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.MARKET_RIVALS_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.MARKET_RIVALS_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }

        if (screenState != ScreenState.SUCCESS && screenState != ScreenState.PARTIAL) {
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
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InfoPair(
                        TagAr.MARKET_PLAYER_SHARE_LABEL,
                        "${TagAr.bidiIsolate(run.productMarketFit.toString())} / 100",
                    )
                    InfoPair(
                        TagAr.MAP_EXPANSION_FOOTPRINT,
                        "${TagAr.bidiIsolate("${footprint.activeCount}/${footprint.totalCount}")} (${TagAr.bidiIsolate(footprint.coveragePercent.toString())}%)",
                    )
                    InfoPair(
                        TagAr.MAP_MONTHLY_REV_BONUS,
                        "+${TagAr.formatCurrencyAr(footprint.totalMonthlyRevenueBonus)}",
                    )
                    OutlinedButton(
                        onClick = onOpenExpansionMap,
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("market_open_expansion_map_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_MAP_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            run.rivals.forEach { rival ->
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.terracotta.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${rival.companyNameAr} (${rival.nameAr})",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.terracotta,
                            fontWeight = FontWeight.Bold,
                        )
                        InfoPair(
                            TagAr.MARKET_RIVAL_SHARE_LABEL,
                            "${TagAr.bidiIsolate(rival.marketShare.toString())}%",
                        )
                        LinearProgressIndicator(
                            progress = { (rival.marketShare / 100f).coerceIn(0.05f, 1f) },
                            color = palette.terracotta,
                            trackColor = palette.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        InfoPair(
                            TagAr.MARKET_RIVAL_HOSTILITY_LABEL,
                            "${TagAr.bidiIsolate(rival.hostilityToPlayer.toString())} / 100",
                        )
                        Text(
                            text = rival.lastMoveAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                }
            }

            if (run.rivals.isNotEmpty() && !run.gameOver) {
                val usedInChapter = SimEngine.hasUsedRivalCounterInChapter(run)
                val canRetention = SimEngine.canExecuteRivalCounterMove(run, RivalCounterMoveType.CUSTOMER_RETENTION)
                val canQuality = SimEngine.canExecuteRivalCounterMove(run, RivalCounterMoveType.QUALITY_SPRINT)

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.steelHeader),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = TagAr.RIVAL_COUNTER_TITLE,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        if (usedInChapter) {
                            Surface(
                                color = palette.steelHeader,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.goldTrim),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = TagAr.RIVAL_COUNTER_DONE_BADGE,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.goldGlow,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        } else {
                            Button(
                                onClick = { onExecuteRivalCounterMove(RivalCounterMoveType.CUSTOMER_RETENTION) },
                                enabled = canRetention,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.steelHeader,
                                    contentColor = palette.onSteel,
                                ),
                                border = BorderStroke(1.dp, if (canRetention) palette.goldTrim else palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("market_rival_retention_button"),
                            ) {
                                Text(TagAr.RIVAL_MOVE_RETENTION_LABEL, style = MaterialTheme.typography.labelLarge)
                            }
                            Text(
                                text = TagAr.RIVAL_MOVE_RETENTION_DESC,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                            OutlinedButton(
                                onClick = { onExecuteRivalCounterMove(RivalCounterMoveType.QUALITY_SPRINT) },
                                enabled = canQuality,
                                border = BorderStroke(1.2.dp, if (canQuality) palette.goldTrim else palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("market_rival_quality_button"),
                            ) {
                                Text(TagAr.RIVAL_MOVE_QUALITY_LABEL, style = MaterialTheme.typography.labelLarge)
                            }
                            Text(
                                text = TagAr.RIVAL_MOVE_QUALITY_DESC,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }
            }

            if (run.marketLog.isNotEmpty()) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = TagAr.MARKET_LOG_TITLE,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                        run.marketLog.asReversed().take(12).forEach { entry ->
                            Text("• $entry", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onBackToCompany,
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("market_back_company_button"),
        ) {
            Text("العودة إلى الشركة", style = MaterialTheme.typography.labelLarge)
        }
    }
}
