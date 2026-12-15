package com.deathvalleyos.game.ui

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Security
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
import com.deathvalleyos.game.sim.ContractsAndGearData
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun ContractsAndGearScreen(
    uiState: GameUiState,
    onSignContract: (String) -> Unit,
    onCancelContract: (String) -> Unit,
    onBuySecurityGear: (String) -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.CONTRACTS_GEAR] ?: ScreenState.SUCCESS

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("contracts_gear_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.CONTRACTS_GEAR_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = TagAr.CONTRACTS_GEAR_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
            OutlinedButton(
                onClick = onBackToCompany,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("contracts_gear_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = TagAr.ACTION_BACK, modifier = Modifier.size(18.dp))
                Text(" ${TagAr.ACTION_BACK}", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (screenState != ScreenState.SUCCESS && screenState != ScreenState.PARTIAL) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
            return
        }

        val mitigation = ContractsAndGearData.totalSpreadMitigationPercent(run.installedSecurityGearIds)
        val totalGearBurn = ContractsAndGearData.totalMonthlyGearBurn(run.installedSecurityGearIds)
        val totalContractRev = run.activeContracts.sumOf { it.monthlyRevenue }

        Surface(
            color = palette.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                InfoPair(
                    label = "العقود النشطة",
                    value = "${TagAr.bidiIsolate("${run.activeContracts.size}/${ContractsAndGearData.MAX_ACTIVE_CONTRACTS}")} (+${TagAr.formatCurrencyAr(totalContractRev)})",
                )
                InfoPair(
                    label = "حماية خفض انتشار التهديدات",
                    value = "${TagAr.bidiIsolate(mitigation.toString())}%",
                )
                InfoPair(
                    label = TagAr.RECEIPT_SECURITY_GEAR_BURN,
                    value = TagAr.formatCurrencyAr(totalGearBurn),
                )
            }
        }

        // Client SLA Contracts Section
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Assignment, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
            Text(
                text = TagAr.CONTRACTS_SECTION_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
        }

        ContractsAndGearData.availableContracts.forEach { spec ->
            val active = run.activeContracts.firstOrNull { it.contractId == spec.id }
            val unlocked = spec.minChapter.ordinal <= run.chapter.ordinal
            val canSign = SimEngine.canSignContract(run, spec.id)

            Surface(
                color = if (active != null) palette.steelHeader else palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, if (active != null) palette.goldGlow else palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contract_card_${spec.id}"),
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
                            text = spec.clientNameAr,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (active != null) palette.goldGlow else palette.ink,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = spec.sectorAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active != null) palette.onSteel else palette.inkMuted,
                        )
                    }
                    Text(
                        text = "عائد شهري: +${TagAr.formatCurrencyAr(spec.monthlyRevenue)} • الحد الأدنى للتقييم: ${TagAr.bidiIsolate("${spec.minAvgScore}%")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (active != null) palette.onSteel else palette.ink,
                    )
                    Text(
                        text = "شرط جزائي عند الإخلال: ${TagAr.formatCurrencyAr(spec.penaltyCash)} • المدة: ${TagAr.bidiIsolate("${active?.monthsRemaining ?: spec.durationMonths}/${spec.durationMonths}")} أشهر",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active != null) palette.onSteel.copy(alpha = 0.85f) else palette.inkMuted,
                    )
                    if (active != null) {
                        OutlinedButton(
                            onClick = { onCancelContract(spec.id) },
                            enabled = !run.gameOver,
                            border = BorderStroke(1.2.dp, palette.terracotta),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("cancel_contract_${spec.id}"),
                        ) {
                            Text(TagAr.CONTRACT_CANCEL_CTA, color = palette.terracotta, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Button(
                            onClick = { onSignContract(spec.id) },
                            enabled = canSign,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.steelHeader,
                                contentColor = palette.onSteel,
                            ),
                            border = BorderStroke(1.2.dp, if (canSign) palette.goldGlow else palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sign_contract_${spec.id}"),
                        ) {
                            Text(
                                text = if (!unlocked) "${TagAr.HQ_UPGRADE_LOCKED_PREFIX} ${spec.minChapter.titleAr}" else TagAr.CONTRACT_SIGN_CTA,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

        // Security Gear Market Section
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = palette.teal, modifier = Modifier.size(20.dp))
            Text(
                text = TagAr.SECURITY_GEAR_SECTION_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
        }

        ContractsAndGearData.securityGearCatalog.forEach { gear ->
            val installed = gear.id in run.installedSecurityGearIds
            val unlocked = gear.minChapter.ordinal <= run.chapter.ordinal
            val canBuy = SimEngine.canBuySecurityGear(run, gear.id)

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, if (installed) palette.teal else palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("security_gear_card_${gear.id}"),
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
                            text = gear.titleAr,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (installed) palette.teal else palette.ink,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "-${TagAr.bidiIsolate(gear.spreadMitigationPercent.toString())}% انتشار",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = gear.summaryAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )
                    Text(
                        text = "التكلفة: ${TagAr.formatCurrencyAr(gear.costCash)} • الصيانة الشهرية: ${TagAr.formatCurrencyAr(gear.monthlyBurn)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.ink,
                    )
                    if (installed) {
                        Surface(
                            color = palette.teal.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.teal),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = TagAr.GEAR_INSTALLED_BADGE,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.teal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    } else {
                        Button(
                            onClick = { onBuySecurityGear(gear.id) },
                            enabled = canBuy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.steelHeader,
                                contentColor = palette.onSteel,
                            ),
                            border = BorderStroke(1.2.dp, if (canBuy) palette.goldGlow else palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("buy_gear_${gear.id}"),
                        ) {
                            Text(
                                text = if (!unlocked) {
                                    "${TagAr.HQ_UPGRADE_LOCKED_PREFIX} ${gear.minChapter.titleAr}"
                                } else {
                                    "${TagAr.GEAR_BUY_CTA} (${TagAr.formatCurrencyAr(gear.costCash)})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}
