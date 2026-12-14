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
import androidx.compose.material.icons.filled.Build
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
import com.deathvalleyos.game.sim.ProductSprintType
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun ProductAndTechScreen(
    uiState: GameUiState,
    onRunSprint: (ProductSprintType) -> Unit,
    onOpenTeam: () -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.PRODUCT_TECH] ?: ScreenState.SUCCESS
    val revenueDrag = SimEngine.techDebtRevenueDragPercent(run.techDebt)
    val sprintDoneThisMonth = SimEngine.hasRunProductSprintThisMonth(run)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("product_tech_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Build,
                contentDescription = TagAr.PRODUCT_TECH_TITLE,
                tint = palette.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.PRODUCT_TECH_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.PRODUCT_TECH_SUBTITLE,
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
                        TagAr.PRODUCT_PMF_LABEL,
                        "${TagAr.bidiIsolate(run.productMarketFit.toString())} / 100",
                    )
                    LinearProgressIndicator(
                        progress = { (run.productMarketFit / 100f).coerceIn(0.04f, 1f) },
                        color = palette.teal,
                        trackColor = palette.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    InfoPair(
                        TagAr.PRODUCT_DEBT_LABEL,
                        "${TagAr.bidiIsolate(run.techDebt.toString())} / 100",
                    )
                    LinearProgressIndicator(
                        progress = { (run.techDebt / 100f).coerceIn(0.04f, 1f) },
                        color = if (run.techDebt >= 52) palette.terracotta else palette.amber,
                        trackColor = palette.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    InfoPair(TagAr.PRODUCT_FEATURES_LABEL, TagAr.bidiIsolate(run.featuresShipped.toString()))
                    InfoPair(
                        TagAr.PRODUCT_REVENUE_DRAG_LABEL,
                        "-${TagAr.bidiIsolate(revenueDrag.toString())}%",
                    )
                    InfoPair(
                        TagAr.ANALYTICS_AUTOMATION_CREDITS_KPI,
                        TagAr.bidiIsolate(run.automationCredits.toString()),
                    )
                }
            }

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
                        text = TagAr.PRODUCT_SPRINTS_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    if (sprintDoneThisMonth) {
                        Surface(
                            color = palette.steelHeader,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.goldTrim),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_sprint_done_badge"),
                        ) {
                            Text(
                                text = TagAr.PRODUCT_SPRINT_DONE_BADGE,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.goldGlow,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                    ProductSprintType.entries.forEach { sprint ->
                        val canRun = SimEngine.canRunProductSprint(run, sprint)
                        val costLabel = if (sprint.cashCost > 0) {
                            TagAr.formatCurrencyAr(sprint.cashCost)
                        } else {
                            "جهد القيادة (${TagAr.bidiIsolate(sprint.stabilityDelta.toString())} ثبات)"
                        }
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, if (canRun) palette.goldTrim else palette.hairline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = sprint.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.ink,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = sprint.summaryAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkMuted,
                                )
                                InfoPair("التكلفة", costLabel)
                                InfoPair(
                                    "الأثر المباشر",
                                    "دين ${TagAr.bidiIsolate(sprint.debtDelta.toString())} | سوق +${TagAr.bidiIsolate(sprint.pmfDelta.toString())} | معنويات +${TagAr.bidiIsolate(sprint.moraleDelta.toString())}",
                                )
                                Button(
                                    onClick = { onRunSprint(sprint) },
                                    enabled = canRun,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.steelHeader,
                                        contentColor = palette.onSteel,
                                    ),
                                    border = BorderStroke(1.dp, if (canRun) palette.goldTrim else palette.hairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("product_sprint_button_${sprint.id}"),
                                ) {
                                    Text(TagAr.PRODUCT_SPRINT_RUN_CTA, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onBackToCompany,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("product_back_company_button"),
            ) {
                Text("العودة إلى الشركة", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenTeam,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("product_open_team_button"),
            ) {
                Text(TagAr.NAV_TEAM, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
