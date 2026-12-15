package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ContractsAndGearData
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun CompanyScreen(
    uiState: GameUiState,
    onRetryError: () -> Unit,
    onExecuteRivalCounterMove: (RivalCounterMoveType) -> Unit = {},
    onOpenExpansionMap: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenMissions: () -> Unit = {},
    onOpenHqStudio: () -> Unit = {},
    onOpenBoardroom: () -> Unit = {},
    onOpenHallOfFame: () -> Unit = {},
    onOpenProductTech: () -> Unit = {},
    onOpenMarketRivals: () -> Unit = {},
    onOpenContractsGear: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.COMPANY] ?: ScreenState.PARTIAL
    val footprint = StrategicMapData.summarizeFootprint(run.expandedLocationIds)
    val hallSummary = HallOfFameData.buildHallOfFameSummary(run, uiState.archive)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("company_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "ملف الشركة • ${run.chapter.titleAr}",
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
        )

        if (screenState != ScreenState.SUCCESS && screenState != ScreenState.PARTIAL) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else {
            if (screenState == ScreenState.PARTIAL) {
                ScreenStateCard(state = ScreenState.PARTIAL)
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الملخص المالي", style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                    InfoPair("السيولة الحالية", TagAr.formatCurrencyAr(run.cash))
                    InfoPair("الإيراد الشهري", TagAr.formatCurrencyAr(run.monthlyRevenue))
                    InfoPair("الحرق الشهري", TagAr.formatCurrencyAr(run.monthlyBurn))
                    InfoPair("عمر السيولة", TagAr.formatRunwayAr(run.runwayMonths()))
                    InfoPair("ملاءمة السوق", "${TagAr.bidiIsolate(run.productMarketFit.toString())} / 100")
                    InfoPair("الدين التقني", "${TagAr.bidiIsolate(run.techDebt.toString())} / 100")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenAnalytics,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_analytics_button"),
                ) {
                    Text(TagAr.COMPANY_OPEN_ANALYTICS_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenMissions,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_missions_button"),
                ) {
                    Text(TagAr.COMPANY_OPEN_MISSIONS_CTA, style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenProductTech,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_product_tech_button"),
                ) {
                    Text(TagAr.COMPANY_OPEN_PRODUCT_TECH_CTA, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenMarketRivals,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_market_rivals_button"),
                ) {
                    Text(TagAr.COMPANY_OPEN_MARKET_RIVALS_CTA, style = MaterialTheme.typography.labelLarge)
                }
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_contracts_gear_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.CONTRACTS_GEAR_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair(
                        "عقود العملاء النشطة",
                        "${TagAr.bidiIsolate(run.activeContracts.size.toString())} / ${TagAr.bidiIsolate(ContractsAndGearData.MAX_ACTIVE_CONTRACTS.toString())}",
                    )
                    InfoPair(
                        TagAr.SECURITY_GEAR_SECTION_TITLE,
                        "${TagAr.bidiIsolate(run.installedSecurityGearIds.size.toString())} / ${TagAr.bidiIsolate(ContractsAndGearData.securityGearCatalog.size.toString())}",
                    )
                    Button(
                        onClick = onOpenContractsGear,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_contracts_gear_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_CONTRACTS_GEAR_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_hq_studio_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.NAV_HQ_STUDIO,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair(TagAr.FOUNDER_CUSTOM_TITLE, "${run.founderCustomization.displayNameAr} (${run.founderCustomization.trait.labelAr})")
                    InfoPair(TagAr.HQ_OFFICE_EVOLUTION_TITLE, CustomizationData.chapterOfficeStageTitleAr(run.chapter))
                    InfoPair(
                        TagAr.HQ_UPGRADES_TITLE,
                        "${TagAr.bidiIsolate(run.officeCustomization.installedUpgrades.size.toString())} / ${TagAr.bidiIsolate(CustomizationData.officeUpgrades.size.toString())}",
                    )
                    OutlinedButton(
                        onClick = onOpenHqStudio,
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_hq_studio_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_HQ_STUDIO_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_boardroom_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.NAV_BOARDROOM,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair(TagAr.BOARD_VALUATION_LABEL, TagAr.formatCurrencyAr(SimEngine.computeCompanyValuation(run)))
                    InfoPair(TagAr.BOARD_CONFIDENCE_LABEL, "${TagAr.bidiIsolate(SimEngine.computeInvestorConfidence(run).toString())}%")
                    InfoPair(TagAr.BOARD_EQUITY_INVESTORS_LABEL, "${TagAr.bidiIsolate(run.investorEquityPercent.toString())}%")
                    Button(
                        onClick = onOpenBoardroom,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_boardroom_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_BOARDROOM_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_hall_of_fame_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.NAV_HALL_OF_FAME,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair("الرتبة القيادية", hallSummary.rank.titleAr)
                    InfoPair(TagAr.HALL_OF_FAME_CUMULATIVE_LABEL, TagAr.bidiIsolate(hallSummary.cumulativePoints.toString()))
                    InfoPair(
                        TagAr.HALL_OF_FAME_MEDALS_TITLE,
                        "${TagAr.bidiIsolate(hallSummary.unlockedMedalIds.size.toString())} / ${TagAr.bidiIsolate(hallSummary.medals.size.toString())}",
                    )
                    Button(
                        onClick = onOpenHallOfFame,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                        border = BorderStroke(1.2.dp, palette.goldGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_hall_of_fame_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_HALL_OF_FAME_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("company_expansion_summary"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = TagAr.COMPANY_EXPANSION_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    InfoPair(
                        TagAr.MAP_EXPANSION_FOOTPRINT,
                        "${TagAr.bidiIsolate("${footprint.activeCount}/${footprint.totalCount}")} (${TagAr.bidiIsolate(footprint.coveragePercent.toString())}%)",
                    )
                    InfoPair(TagAr.MAP_MONTHLY_REV_BONUS, "+${TagAr.formatCurrencyAr(footprint.totalMonthlyRevenueBonus)}")
                    InfoPair(TagAr.MAP_MONTHLY_BURN_COST, TagAr.formatCurrencyAr(footprint.totalMonthlyBurnCost))
                    val activeNames = run.expandedLocationIds.mapNotNull { StrategicMapData.findById(it)?.shortNameAr }
                    if (activeNames.isNotEmpty()) {
                        Text(
                            text = "المواقع النشطة: ${activeNames.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenExpansionMap,
                        border = BorderStroke(1.2.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_expansion_map_button"),
                    ) {
                        Text(TagAr.COMPANY_OPEN_MAP_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            run.rivals.forEach { rival ->
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("المنافس المباشر: ${rival.companyNameAr} (${rival.nameAr})", style = MaterialTheme.typography.titleSmall, color = palette.terracotta, fontWeight = FontWeight.Bold)
                        Text("الحصة السوقية المقدّرة: ${TagAr.bidiIsolate(rival.marketShare.toString())}%", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                        Text(rival.lastMoveAr, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rival_counter_panel"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rival_counter_used_badge"),
                            ) {
                                Text(
                                    text = TagAr.RIVAL_COUNTER_DONE_BADGE,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.goldGlow,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        } else {
                            Surface(
                                onClick = { if (canRetention) onExecuteRivalCounterMove(RivalCounterMoveType.CUSTOMER_RETENTION) },
                                enabled = canRetention,
                                color = if (canRetention) palette.steelHeader else palette.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, if (canRetention) palette.goldTrim else palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("rival_move_retention_button"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = TagAr.RIVAL_MOVE_RETENTION_LABEL,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (canRetention) palette.onSteel else palette.inkMuted,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = TagAr.RIVAL_MOVE_RETENTION_DESC,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (canRetention) palette.goldGlow else palette.inkMuted,
                                    )
                                }
                            }
                            Surface(
                                onClick = { if (canQuality) onExecuteRivalCounterMove(RivalCounterMoveType.QUALITY_SPRINT) },
                                enabled = canQuality,
                                color = if (canQuality) palette.surface else palette.background,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, if (canQuality) palette.goldTrim else palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("rival_move_quality_button"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = TagAr.RIVAL_MOVE_QUALITY_LABEL,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (canQuality) palette.ink else palette.inkMuted,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = TagAr.RIVAL_MOVE_QUALITY_DESC,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.inkMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (run.historyMarks.isNotEmpty()) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("الآثار الدائمة في الشركة", style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                        run.historyMarks.forEach { mark ->
                            Text("• ${historyMarkLabel(mark)}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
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
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("سجل السوق والأزمات", style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                        run.marketLog.asReversed().take(6).forEach { log ->
                            Text("• $log", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        }
                    }
                }
            }
        }
    }
}
