package com.deathvalleyos.game.sim

internal object SimStrategicActions {

    fun rivalCounterFlagFor(chapter: Chapter): String = "rival_counter_${chapter.name}"

    fun hasUsedRivalCounterInChapter(state: RunState): Boolean =
        rivalCounterFlagFor(state.chapter) in state.flags

    fun canExecuteRivalCounterMove(state: RunState, moveType: RivalCounterMoveType): Boolean {
        if (state.gameOver || hasUsedRivalCounterInChapter(state)) return false
        return when (moveType) {
            RivalCounterMoveType.CUSTOMER_RETENTION -> state.cash >= 12_000
            RivalCounterMoveType.QUALITY_SPRINT -> state.founder.stability >= 15
        }
    }

    fun executeRivalCounterMove(state: RunState, moveType: RivalCounterMoveType): RunState {
        if (!canExecuteRivalCounterMove(state, moveType)) return state
        val roll = Mulberry32.nextInt(state.rngState, 3)
        val bonus = roll.value
        val flag = rivalCounterFlagFor(state.chapter)
        val mutated = when (moveType) {
            RivalCounterMoveType.CUSTOMER_RETENTION -> {
                val updatedRivals = state.rivals.map { r ->
                    r.copy(
                        marketShare = (r.marketShare - (4 + bonus)).coerceIn(5, 70),
                        hostilityToPlayer = (r.hostilityToPlayer + 6).coerceIn(0, 100),
                        lastMoveAr = "واجهت منصة مدار حملة تثبيت العملاء في الشهر ${state.month} وتراجعت حصتها.",
                    )
                }
                state.copy(
                    rngState = roll.nextState,
                    cash = state.cash - 12_000,
                    productMarketFit = (state.productMarketFit + 5 + bonus).coerceIn(0, 100),
                    rivals = updatedRivals,
                    flags = state.flags + flag,
                    marketLog = (state.marketLog + "ردّ الفصل (${state.chapter.titleAr}): حملة تثبيت العملاء في الشهر ${state.month}.").takeLast(24),
                )
            }
            RivalCounterMoveType.QUALITY_SPRINT -> {
                val updatedRivals = state.rivals.map { r ->
                    r.copy(
                        marketShare = (r.marketShare - (3 + bonus)).coerceIn(5, 70),
                        hostilityToPlayer = (r.hostilityToPlayer + 4).coerceIn(0, 100),
                        lastMoveAr = "اضطرت منصة مدار لمجاراة سباق الجودة الجديد في الشهر ${state.month}.",
                    )
                }
                state.copy(
                    rngState = roll.nextState,
                    productMarketFit = (state.productMarketFit + 4 + bonus).coerceIn(0, 100),
                    techDebt = (state.techDebt - 5).coerceIn(0, 100),
                    founder = state.founder.copy(
                        health = (state.founder.health - 5).coerceIn(0, 100),
                        mental = (state.founder.mental - 5).coerceIn(0, 100),
                    ),
                    rivals = updatedRivals,
                    flags = state.flags + flag,
                    marketLog = (state.marketLog + "ردّ الفصل (${state.chapter.titleAr}): سباق الجودة وخفض الأعطال في الشهر ${state.month}.").takeLast(24),
                )
            }
        }
        return SimTickKernel.syncCurrentMonthMetricSnapshot(mutated)
    }

    fun canExpandToLocation(state: RunState, locationId: String): Boolean {
        if (state.gameOver) return false
        if (locationId in state.expandedLocationIds) return false
        val spec = StrategicMapData.findById(locationId) ?: return false
        return state.month >= spec.minMonth &&
            state.productMarketFit >= spec.minPmf &&
            state.cash >= spec.expansionCost
    }

    fun expandToStrategicLocation(state: RunState, locationId: String): RunState {
        if (!canExpandToLocation(state, locationId)) return state
        val spec = StrategicMapData.findById(locationId) ?: return state
        val nextExpanded = (state.expandedLocationIds + spec.id).distinct()
        val updatedRivals = if (spec.rivalShareDelta != 0) {
            state.rivals.map { r ->
                r.copy(
                    marketShare = (r.marketShare + spec.rivalShareDelta).coerceIn(5, 70),
                    lastMoveAr = "تقلّص نفوذ منصة مدار بعد توسعك إلى ${spec.shortNameAr} في الشهر ${state.month}.",
                )
            }
        } else {
            state.rivals
        }
        val updatedMarks = if (nextExpanded.size >= 2) {
            (state.historyMarks + HistoryMark.FRAMED_MILESTONE).distinct()
        } else {
            state.historyMarks
        }
        return SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                cash = state.cash - spec.expansionCost,
                monthlyBurn = state.monthlyBurn + spec.monthlyBurnCost,
                monthlyRevenue = state.monthlyRevenue + spec.monthlyRevenueBonus,
                productMarketFit = (state.productMarketFit + spec.immediatePmfDelta).coerceIn(0, 100),
                techDebt = (state.techDebt + spec.immediateDebtDelta).coerceIn(0, 100),
                founder = state.founder.copy(
                    reputation = (state.founder.reputation + spec.immediateRepDelta).coerceIn(0, 100),
                ),
                rivals = updatedRivals,
                historyMarks = updatedMarks,
                expandedLocationIds = nextExpanded,
                marketLog = (state.marketLog + "توسع استراتيجي (${spec.shortNameAr}) في الشهر ${state.month}.").takeLast(24),
            ),
        )
    }

    fun canClaimMission(state: RunState, missionId: String): Boolean {
        if (state.gameOver) return false
        if (missionId in state.claimedMissionIds) return false
        val spec = MissionsData.findById(missionId) ?: return false
        return MissionsData.isConditionMet(state, spec)
    }

    fun claimableMissions(state: RunState): List<StrategicMissionSpec> =
        MissionsData.allMissions.filter { canClaimMission(state, it.id) }

    fun claimMissionReward(state: RunState, missionId: String): RunState {
        if (!canClaimMission(state, missionId)) return state
        val spec = MissionsData.findById(missionId) ?: return state
        val r = spec.reward
        val updatedMarks = if (spec.cadence == MissionCadence.ANNUAL) {
            (state.historyMarks + HistoryMark.FRAMED_MILESTONE).distinct()
        } else {
            state.historyMarks
        }
        return SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                cash = state.cash + r.cash,
                productMarketFit = (state.productMarketFit + r.pmf).coerceIn(0, 100),
                techDebt = (state.techDebt + r.techDebt).coerceIn(0, 100),
                founder = state.founder.copy(
                    health = (state.founder.health + r.health).coerceIn(0, 100),
                    mental = (state.founder.mental + r.mental).coerceIn(0, 100),
                    reputation = (state.founder.reputation + r.reputation).coerceIn(0, 100),
                ),
                historyMarks = updatedMarks,
                claimedMissionIds = (state.claimedMissionIds + spec.id).distinct(),
                marketLog = (state.marketLog + "إنجاز ${spec.cadence.labelAr} (${spec.titleAr}): ${r.summaryAr}.").takeLast(24),
            ),
        )
    }

    fun resolveEconomicShock(state: RunState, option: EconomicShockOption): RunState {
        val shock = state.activeEconomicShock ?: return state.copy(beat = LoopBeat.TICKET_QUEUE)
        val d = option.delta
        val hasSolarMitigation = shock.category == EconomicShockCategory.ENERGY &&
            "upgrade_solar_microgrid" in state.officeCustomization.installedUpgrades
        val rawCashDelta = if (hasSolarMitigation && d.cash < 0) d.cash / 2 else d.cash

        val trait = state.founderCustomization.trait
        val traitCashBonus = if (trait == FounderTrait.FINANCIER &&
            shock.category in setOf(EconomicShockCategory.INFLATION, EconomicShockCategory.CREDIT, EconomicShockCategory.CURRENCY)
        ) 2_000 else 0
        val traitRepBonus = if (trait == FounderTrait.NEGOTIATOR && shock.category == EconomicShockCategory.REGULATION) 2 else 0
        val traitDebtDelta = if (trait == FounderTrait.ARCHITECT &&
            shock.category in setOf(EconomicShockCategory.ENERGY, EconomicShockCategory.SUPPLY_CHAIN)
        ) -2 else 0
        val traitPmfBonus = if (trait == FounderTrait.VISIONARY) 1 else 0

        val newCash = state.cash + rawCashDelta + traitCashBonus
        val newPmf = (state.productMarketFit + d.pmf + traitPmfBonus).coerceIn(0, 100)
        val newDebt = (state.techDebt + d.techDebt + traitDebtDelta).coerceIn(0, 100)
        val newFounder = state.founder.copy(
            health = (state.founder.health + d.health).coerceIn(0, 100),
            mental = (state.founder.mental + d.mental).coerceIn(0, 100),
            reputation = (state.founder.reputation + d.reputation + traitRepBonus).coerceIn(0, 100),
        )
        val updatedPeople = state.people.map { person ->
            if (person.isEmployee) {
                person.copy(morale = (person.morale + d.teamMorale).coerceIn(0, 100))
            } else {
                person
            }
        }
        val logSuffix = if (hasSolarMitigation && d.cash < 0) " (خفّضت الطاقة الشمسية الكلفة 50%)" else ""
        val next = SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                cash = newCash,
                monthlyBurn = (state.monthlyBurn + option.burnDelta).coerceAtLeast(3_000),
                ongoingOperationalBurnDelta = (state.ongoingOperationalBurnDelta + option.burnDelta).coerceAtLeast(0),
                productMarketFit = newPmf,
                techDebt = newDebt,
                founder = newFounder,
                people = updatedPeople,
                activeEconomicShock = null,
                lastShockId = shock.id,
                resolvedShockCount = state.resolvedShockCount + 1,
                beat = LoopBeat.TICKET_QUEUE,
                marketLog = (state.marketLog + "صدمة ${shock.category.labelAr}: ${option.labelAr}$logSuffix.").takeLast(24),
            ),
        )
        return next.copy(forecastLineAr = SimTickKernel.computeForecast(next, SimTickKernel.pickCardForMonth(next)))
    }

    fun updateFounderCustomization(state: RunState, custom: FounderCustomization): RunState {
        val cleanName = custom.displayNameAr.trim().ifBlank { "القائد التنفيذي" }
        val cleanTitle = custom.titleAr.trim().ifBlank { "المؤسِّس والمدير التنفيذي" }
        return state.copy(
            founderCustomization = custom.copy(
                displayNameAr = cleanName,
                titleAr = cleanTitle,
            ),
        )
    }

    fun selectOfficeTheme(state: RunState, theme: OfficeTheme): RunState =
        state.copy(officeCustomization = state.officeCustomization.copy(theme = theme))

    fun selectOfficeDecorStyle(state: RunState, style: OfficeDecorStyle): RunState =
        state.copy(officeCustomization = state.officeCustomization.copy(decorStyle = style))

    fun selectOfficeLighting(state: RunState, preset: OfficeLightingPreset): RunState =
        state.copy(officeCustomization = state.officeCustomization.copy(lightingPreset = preset))

    fun canInstallOfficeUpgrade(state: RunState, upgradeId: String): Boolean {
        if (state.gameOver) return false
        if (upgradeId in state.officeCustomization.installedUpgrades) return false
        val spec = CustomizationData.findUpgradeById(upgradeId) ?: return false
        return CustomizationData.chapterRank(state.chapter) >= CustomizationData.chapterRank(spec.requiredChapter) &&
            state.cash >= spec.costCash
    }

    fun installOfficeUpgrade(state: RunState, upgradeId: String): RunState {
        if (!canInstallOfficeUpgrade(state, upgradeId)) return state
        val spec = CustomizationData.findUpgradeById(upgradeId) ?: return state
        val updatedUpgrades = (state.officeCustomization.installedUpgrades + spec.id).distinct()
        val extraMarks = buildList {
            addAll(state.historyMarks)
            if (spec.id == "upgrade_rnd_lab") add(HistoryMark.SERVER_PATCH)
            if (updatedUpgrades.size >= 3 || spec.id == "upgrade_legacy_monument" || spec.id == "upgrade_trophy_gallery") {
                add(HistoryMark.FRAMED_MILESTONE)
            }
        }.distinct()
        val automationBonus = when (spec.id) {
            "upgrade_ergonomic_desks" -> 1
            "upgrade_rnd_lab", "upgrade_hologram_warroom" -> 2
            "upgrade_legacy_monument" -> 3
            else -> 0
        }
        return SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                cash = state.cash - spec.costCash,
                monthlyBurn = (state.monthlyBurn - spec.monthlyBurnReduction).coerceAtLeast(3_000),
                productMarketFit = (state.productMarketFit + spec.pmfBonus).coerceIn(0, 100),
                techDebt = (state.techDebt + spec.debtDelta).coerceIn(0, 100),
                automationCredits = state.automationCredits + automationBonus,
                founder = state.founder.copy(
                    health = (state.founder.health + spec.stabilityBonus).coerceIn(0, 100),
                    mental = (state.founder.mental + spec.stabilityBonus).coerceIn(0, 100),
                    reputation = (state.founder.reputation + spec.reputationBonus).coerceIn(0, 100),
                ),
                people = state.people.map { p ->
                    if (p.isEmployee && spec.moraleBonus != 0) {
                        p.copy(morale = (p.morale + spec.moraleBonus).coerceIn(0, 100))
                    } else {
                        p
                    }
                },
                historyMarks = extraMarks,
                officeCustomization = state.officeCustomization.copy(installedUpgrades = updatedUpgrades),
                marketLog = (state.marketLog + "تطوير المقر (${state.chapter.titleAr}): ${spec.titleAr}.").takeLast(24),
            ),
        )
    }

    fun canSignContract(state: RunState, contractId: String): Boolean {
        if (state.gameOver) return false
        if (state.activeContracts.size >= ContractsAndGearData.MAX_ACTIVE_CONTRACTS) return false
        if (state.activeContracts.any { it.contractId == contractId }) return false
        val spec = ContractsAndGearData.findContractById(contractId) ?: return false
        return state.chapter.ordinal >= spec.minChapter.ordinal
    }

    fun signContract(state: RunState, contractId: String): RunState {
        if (!canSignContract(state, contractId)) return state
        val spec = ContractsAndGearData.findContractById(contractId) ?: return state
        val active = ActiveClientContract(
            contractId = spec.id,
            clientNameAr = spec.clientNameAr,
            monthlyRevenue = spec.monthlyRevenue,
            minAvgScore = spec.minAvgScore,
            penaltyCash = spec.penaltyCash,
            monthsRemaining = spec.durationMonths,
            totalMonths = spec.durationMonths,
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                activeContracts = state.activeContracts + active,
                monthlyRevenue = state.monthlyRevenue + spec.monthlyRevenue,
                marketLog = (state.marketLog + "توقيع عقد SLA مع ${spec.clientNameAr} (${spec.durationMonths} أشهر).").takeLast(24),
            ),
        )
    }

    fun cancelContract(state: RunState, contractId: String): RunState {
        val existing = state.activeContracts.firstOrNull { it.contractId == contractId } ?: return state
        return SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                activeContracts = state.activeContracts.filterNot { it.contractId == contractId },
                monthlyRevenue = (state.monthlyRevenue - existing.monthlyRevenue).coerceAtLeast(0),
                marketLog = (state.marketLog + "إنهاء عقد ${existing.clientNameAr}.").takeLast(24),
            ),
        )
    }

    fun canBuySecurityGear(state: RunState, gearId: String): Boolean {
        if (state.gameOver) return false
        if (gearId in state.installedSecurityGearIds) return false
        val spec = ContractsAndGearData.findGearById(gearId) ?: return false
        return state.chapter.ordinal >= spec.minChapter.ordinal && state.cash >= spec.costCash
    }

    fun buySecurityGear(state: RunState, gearId: String): RunState {
        if (!canBuySecurityGear(state, gearId)) return state
        val spec = ContractsAndGearData.findGearById(gearId) ?: return state
        val nextGear = (state.installedSecurityGearIds + spec.id).distinct()
        return SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                cash = state.cash - spec.costCash,
                monthlyBurn = (state.monthlyBurn + spec.monthlyBurn).coerceAtLeast(3_000),
                automationCredits = state.automationCredits + spec.automationCreditBonus,
                installedSecurityGearIds = nextGear,
                marketLog = (state.marketLog + "تثبيت معدة أمنية: ${spec.titleAr}.").takeLast(24),
            ),
        )
    }
}
