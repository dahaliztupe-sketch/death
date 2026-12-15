package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr
import kotlin.math.roundToInt

/**
 * Interactive Team (promise fulfillment & chapter check-ins) and Product/Tech Debt sprint mechanics.
 */
internal object SimTeamAndProductActions {

    fun checkInFlag(personId: String, chapter: Chapter): String =
        "checkin_${personId}_${chapter.name}"

    fun promiseCashCost(personId: String): Int = when (personId) {
        "tariq" -> 4_000
        "layla" -> 0
        else -> 3_500
    }

    fun promiseCostSummaryAr(personId: String): String = when (personId) {
        "tariq" -> "كلفة التنفيذ: ${TagAr.formatCurrencyAr(4_000)} • يخفض الدين التقني (-8) ويرفع الثقة (+12)"
        "layla" -> "تخصيص وقت عائلي (-2 سوق مؤقتاً) • يرفع الصحة (+8) والثبات (+10) والثقة (+14)"
        else -> "كلفة التنفيذ: ${TagAr.formatCurrencyAr(3_500)} • يرفع السوق (+2) والسمعة (+3) والثقة (+12)"
    }

    fun canFulfillPromise(state: RunState, personId: String, promiseTitle: String): Boolean {
        if (state.gameOver) return false
        val person = state.people.firstOrNull { it.id == personId } ?: return false
        if (person.memory.leftCompany || promiseTitle !in person.memory.unkeptPromises) return false
        val cost = promiseCashCost(personId)
        return state.cash >= cost
    }

    fun fulfillPromise(state: RunState, personId: String, promiseTitle: String): RunState {
        if (!canFulfillPromise(state, personId, promiseTitle)) return state
        val cost = promiseCashCost(personId)
        val debtDelta = if (personId == "tariq") -8 else 0
        val pmfDelta = when (personId) {
            "layla" -> -2
            "tariq" -> 0
            else -> 2
        }
        val healthDelta = if (personId == "layla") 8 else 0
        val mentalDelta = if (personId == "layla") 10 else 3
        val repDelta = if (personId != "layla" && personId != "tariq") 3 else 2
        val stanceDelta = if (personId == "layla") 14 else 12
        val moraleDelta = if (personId == "layla") 0 else 10

        val updatedPeople = state.people.map { p ->
            if (p.id == personId) {
                val idx = p.memory.unkeptPromises.indexOf(promiseTitle)
                val remaining = p.memory.unkeptPromises.toMutableList().apply {
                    if (idx >= 0) removeAt(idx)
                }
                p.copy(
                    morale = (p.morale + moraleDelta).coerceIn(0, 100),
                    relationshipToFounder = (p.relationshipToFounder + stanceDelta).coerceIn(0, 100),
                    memory = p.memory.copy(
                        unkeptPromises = remaining,
                        keptPromises = p.memory.keptPromises + promiseTitle,
                        whatWasGiven = p.memory.whatWasGiven + "الوفاء بوعد: $promiseTitle",
                        stance = (p.memory.stance + stanceDelta).coerceIn(0, 100),
                        lastSpokenLineAr = "تقدير واضح بعد تنفيذ الوعد: $promiseTitle.",
                    ),
                )
            } else {
                p
            }
        }

        val updatedMarks = if (personId == "tariq") {
            (state.historyMarks + HistoryMark.SERVER_PATCH).distinct()
        } else {
            state.historyMarks
        }

        val next = state.copy(
            cash = state.cash - cost,
            productMarketFit = (state.productMarketFit + pmfDelta).coerceIn(0, 100),
            techDebt = (state.techDebt + debtDelta).coerceIn(0, 100),
            founder = state.founder.copy(
                health = (state.founder.health + healthDelta).coerceIn(0, 100),
                mental = (state.founder.mental + mentalDelta).coerceIn(0, 100),
                reputation = (state.founder.reputation + repDelta).coerceIn(0, 100),
            ),
            people = updatedPeople,
            historyMarks = updatedMarks,
            marketLog = (state.marketLog + "الوفاء بوعد ($promiseTitle) في الشهر ${state.month}.").takeLast(24),
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(next)
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, SimTickKernel.pickCardForMonth(next)))
    }

    fun hasHeldCheckInThisChapter(state: RunState, personId: String): Boolean =
        checkInFlag(personId, state.chapter) in state.flags

    fun canHoldTeamCheckIn(state: RunState, personId: String): Boolean {
        if (state.gameOver || hasHeldCheckInThisChapter(state, personId)) return false
        val person = state.people.firstOrNull { it.id == personId } ?: return false
        if (person.memory.leftCompany || personId == "salma") return false
        return state.cash >= 1_500
    }

    fun holdTeamCheckIn(state: RunState, personId: String): RunState {
        if (!canHoldTeamCheckIn(state, personId)) return state
        val personName = state.people.firstOrNull { it.id == personId }?.nameAr ?: "عضو الفريق"
        val updatedPeople = state.people.map { p ->
            if (p.id == personId) {
                p.copy(
                    morale = (p.morale + if (p.isEmployee) 12 else 8).coerceIn(0, 100),
                    relationshipToFounder = (p.relationshipToFounder + 10).coerceIn(0, 100),
                    memory = p.memory.copy(
                        stance = (p.memory.stance + 10).coerceIn(0, 100),
                        whatWasGiven = p.memory.whatWasGiven + "جلسة دعم ثنائية (${state.chapter.titleAr})",
                        lastSpokenLineAr = "حديث صريح ومباشر أعاد ترتيب الأولويات والثقة في الفصل.",
                    ),
                )
            } else {
                p
            }
        }
        val next = state.copy(
            cash = state.cash - 1_500,
            founder = state.founder.copy(
                mental = (state.founder.mental - 2).coerceIn(0, 100),
            ),
            people = updatedPeople,
            flags = state.flags + checkInFlag(personId, state.chapter),
            marketLog = (state.marketLog + "جلسة دعم ثنائية مع $personName في الشهر ${state.month}.").takeLast(24),
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(next)
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, SimTickKernel.pickCardForMonth(next)))
    }

    fun hasRunProductSprintThisMonth(state: RunState): Boolean =
        state.lastProductSprintMonth >= state.month

    fun canRunProductSprint(state: RunState, sprintType: ProductSprintType): Boolean {
        if (state.gameOver || hasRunProductSprintThisMonth(state)) return false
        if (state.cash < sprintType.cashCost) return false
        if (sprintType.stabilityDelta < 0 && state.founder.stability < 18) return false
        return true
    }

    fun runProductSprint(state: RunState, sprintType: ProductSprintType): RunState {
        if (!canRunProductSprint(state, sprintType)) return state
        val updatedPeople = state.people.map { p ->
            if (p.isEmployee && sprintType.moraleDelta != 0) {
                p.copy(morale = (p.morale + sprintType.moraleDelta).coerceIn(0, 100))
            } else {
                p
            }
        }
        val updatedMarks = if (sprintType == ProductSprintType.REFACTOR_SPRINT) {
            (state.historyMarks + HistoryMark.SERVER_PATCH).distinct()
        } else {
            state.historyMarks
        }
        val earnedCredits = if (sprintType == ProductSprintType.AUTOMATION_RUNBOOK) 2 else 1
        val next = state.copy(
            cash = state.cash - sprintType.cashCost,
            techDebt = (state.techDebt + sprintType.debtDelta).coerceIn(0, 100),
            productMarketFit = (state.productMarketFit + sprintType.pmfDelta).coerceIn(0, 100),
            featuresShipped = state.featuresShipped + 1,
            lastProductSprintMonth = state.month,
            automationCredits = state.automationCredits + earnedCredits,
            founder = state.founder.copy(
                health = (state.founder.health + sprintType.stabilityDelta).coerceIn(0, 100),
                mental = (state.founder.mental + sprintType.stabilityDelta).coerceIn(0, 100),
            ),
            people = updatedPeople,
            historyMarks = updatedMarks,
            marketLog = (state.marketLog + "عمل هندسي (${sprintType.titleAr}) في الشهر ${state.month} (+${TagAr.bidiIsolate(earnedCredits.toString())} رصيد أتمتة).").takeLast(24),
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(next)
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, SimTickKernel.pickCardForMonth(next)))
    }

    fun techDebtRevenueDragPercent(techDebt: Int): Int {
        val drag = 1.0 + (techDebt.coerceIn(0, 100) * BalanceConfig.TECH_DEBT_PENALTY_FACTOR)
        val lostFraction = 1.0 - (1.0 / drag)
        return (lostFraction * 100.0).roundToInt().coerceIn(0, 80)
    }

    fun availableSpecialistCandidates(state: RunState): List<PersonRecord> {
        val existingIds = state.people.map { it.id }.toSet()
        return SpecialistRecruitmentData.specialistPool().filter { it.id !in existingIds }
    }

    fun canHireSpecialist(state: RunState, candidateId: String): Boolean {
        if (state.gameOver) return false
        if (state.cash < BalanceConfig.SPECIALIST_HIRE_BONUS_COST) return false
        return availableSpecialistCandidates(state).any { it.id == candidateId }
    }

    fun hireSpecialist(state: RunState, candidateId: String): RunState {
        if (!canHireSpecialist(state, candidateId)) return state
        val candidate = availableSpecialistCandidates(state).firstOrNull { it.id == candidateId } ?: return state
        val hired = candidate.copy(
            isEmployee = true,
            morale = 80,
            relationshipToFounder = 72,
            memory = candidate.memory.copy(
                stance = 72,
                whatWasGiven = listOf("تعيين رسمي في مقر الشركة"),
            ),
        )
        val updatedPeople = state.people + hired
        val activeEmps = updatedPeople.filter { it.isEmployee && !it.memory.leftCompany }
        val rent = when (state.chapter) {
            Chapter.GARAGE -> BalanceConfig.BASE_RENT_GARAGE
            Chapter.VALLEY -> BalanceConfig.BASE_RENT_VALLEY
            Chapter.OPEN_DESERT -> BalanceConfig.BASE_RENT_DESERT
            Chapter.LEGACY -> BalanceConfig.BASE_RENT_LEGACY
        }
        val officeSavings = CustomizationData.totalMonthlyBurnReduction(state.officeCustomization.installedUpgrades)
        val expansionBurn = StrategicMapData.totalMonthlyBurnCost(state.expandedLocationIds)
        val expansionRev = StrategicMapData.totalMonthlyRevenueBonus(state.expandedLocationIds)
        val gearBurn = ContractsAndGearData.totalMonthlyGearBurn(state.installedSecurityGearIds)
        val contractRev = state.activeContracts.sumOf { it.monthlyRevenue }
        val debtShock = (state.ventureDebtBurnDelta + state.ongoingOperationalBurnDelta).coerceAtLeast(0)
        val nextBurn = (
            activeEmps.sumOf { it.salary } +
                rent +
                BalanceConfig.FOUNDER_LIVING_DRAW +
                expansionBurn +
                gearBurn +
                debtShock -
                officeSavings
            ).coerceAtLeast(3_000)
        val nextRevenue = SimTickKernel.computeMonthlyRevenue(
            pmf = state.productMarketFit,
            techDebt = state.techDebt,
            activeEmployeeCount = activeEmps.size,
        ) + expansionRev + contractRev
        val next = state.copy(
            cash = state.cash - BalanceConfig.SPECIALIST_HIRE_BONUS_COST,
            monthlyBurn = nextBurn,
            monthlyRevenue = nextRevenue,
            people = updatedPeople,
            marketLog = (state.marketLog + "توظيف المختص ${hired.nameAr} (${hired.roleKind.titleAr}) وتوزيعه على ${SpecialistRecruitmentData.roomTitleAr(hired.assignedRoomId)}.").takeLast(24),
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(next)
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, SimTickKernel.pickCardForMonth(next)))
    }

    fun canTrainSpecialist(state: RunState, personId: String): Boolean {
        if (state.gameOver) return false
        if (state.cash < BalanceConfig.SPECIALIST_TRAINING_COST) return false
        val person = state.people.firstOrNull { it.id == personId } ?: return false
        return person.isEmployee && !person.memory.leftCompany && person.trainingLevel < 3
    }

    fun trainSpecialist(state: RunState, personId: String): RunState {
        if (!canTrainSpecialist(state, personId)) return state
        var trainedName = ""
        var nextLevel = 1
        val updatedPeople = state.people.map { p ->
            if (p.id == personId) {
                nextLevel = (p.trainingLevel + 1).coerceAtMost(3)
                trainedName = p.nameAr
                p.copy(
                    trainingLevel = nextLevel,
                    skill = (p.skill + 8).coerceAtMost(100),
                    morale = (p.morale + 5).coerceAtMost(100),
                    relationshipToFounder = (p.relationshipToFounder + 6).coerceAtMost(100),
                    memory = p.memory.copy(
                        stance = (p.memory.stance + 6).coerceAtMost(100),
                        whatWasGiven = p.memory.whatWasGiven + "ترقية تدريبية للمستوى ${TagAr.bidiIsolate(nextLevel.toString())}",
                        lastSpokenLineAr = "التدريب المتقدم رفع جاهزيتي لمعالجة الحوادث المعقدة.",
                    ),
                )
            } else {
                p
            }
        }
        val next = state.copy(
            cash = state.cash - BalanceConfig.SPECIALIST_TRAINING_COST,
            people = updatedPeople,
            marketLog = (state.marketLog + "ترقية تدريب $trainedName إلى المستوى ${TagAr.bidiIsolate(nextLevel.toString())}.").takeLast(24),
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(next)
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, SimTickKernel.pickCardForMonth(next)))
    }

    fun assignSpecialistToRoom(state: RunState, personId: String, roomId: String): RunState {
        if (state.gameOver || roomId !in SpecialistRecruitmentData.validRoomIds) return state
        val person = state.people.firstOrNull { it.id == personId } ?: return state
        if (!person.isEmployee || person.memory.leftCompany || person.assignedRoomId == roomId) return state
        val roomLabel = SpecialistRecruitmentData.roomTitleAr(roomId)
        val updatedPeople = state.people.map { p ->
            if (p.id == personId) {
                p.copy(
                    assignedRoomId = roomId,
                    memory = p.memory.copy(
                        lastSpokenLineAr = "تم التمركز في $roomLabel لدعم العمليات المباشرة.",
                    ),
                )
            } else {
                p
            }
        }
        return state.copy(
            people = updatedPeople,
            marketLog = (state.marketLog + "إسناد ${person.nameAr} للعمل في $roomLabel.").takeLast(24),
        )
    }

    fun awardSpecialistXp(
        people: List<PersonRecord>,
        targetIds: Set<String>,
        xpAmount: Int,
    ): List<PersonRecord> {
        if (targetIds.isEmpty() || xpAmount <= 0) return people
        return people.map { p ->
            if (!p.isEmployee || p.memory.leftCompany || p.id !in targetIds) {
                p
            } else {
                var lvl = p.trainingLevel.coerceIn(1, 5)
                var curXp = p.xp + xpAmount
                var curSkill = p.skill
                var curMorale = p.morale
                while (lvl < 5 && curXp >= 100) {
                    curXp -= 100
                    lvl += 1
                    curSkill = (curSkill + 4).coerceAtMost(100)
                    curMorale = (curMorale + 4).coerceAtMost(100)
                }
                if (lvl >= 5) curXp = curXp.coerceAtMost(100)
                p.copy(
                    xp = curXp,
                    trainingLevel = lvl,
                    skill = curSkill,
                    morale = curMorale,
                )
            }
        }
    }

    fun toggleRestSpecialist(state: RunState, personId: String): RunState {
        if (state.gameOver) return state
        val person = state.people.firstOrNull { it.id == personId } ?: return state
        if (!person.isEmployee || person.memory.leftCompany) return state
        val nextRest = !person.restingForShift
        val updated = state.people.map { p ->
            if (p.id == personId) p.copy(restingForShift = nextRest) else p
        }
        val msg = if (nextRest) {
            "منح ${person.nameAr} إجازة استشفاء لهذه الوردية."
        } else {
            "إلغاء إجازة الاستشفاء وإعادة ${person.nameAr} للوردية."
        }
        return state.copy(
            people = updated,
            marketLog = (state.marketLog + msg).takeLast(24),
        )
    }

    fun canResolveTeamRequestOption(state: RunState, chooseOptionA: Boolean): Boolean {
        if (state.gameOver) return false
        val req = state.activeTeamRequest ?: return false
        val cost = if (chooseOptionA) req.optionACashCost else req.optionBCashCost
        return state.cash >= cost
    }

    fun resolveTeamRequest(state: RunState, chooseOptionA: Boolean): RunState {
        if (!canResolveTeamRequestOption(state, chooseOptionA)) return state
        val req = state.activeTeamRequest ?: return state
        val cost = if (chooseOptionA) req.optionACashCost else req.optionBCashCost
        val fatigueDelta = if (chooseOptionA) req.optionAFatigueDelta else req.optionBFatigueDelta
        val moraleDelta = if (chooseOptionA) req.optionAMoraleDelta else req.optionBMoraleDelta
        val xpBonus = if (chooseOptionA) req.optionAXpBonus else req.optionBXpBonus
        val adjusted = state.people.map { p ->
            if (p.id == req.personId && p.isEmployee && !p.memory.leftCompany) {
                p.copy(
                    fatigue = (p.fatigue + fatigueDelta).coerceIn(0, 100),
                    morale = (p.morale + moraleDelta).coerceIn(0, 100),
                )
            } else {
                p
            }
        }
        val withXp = awardSpecialistXp(adjusted, setOf(req.personId), xpBonus)
        val choiceLabel = if (chooseOptionA) req.optionALabelAr else req.optionBLabelAr
        val next = state.copy(
            cash = state.cash - cost,
            people = withXp,
            activeTeamRequest = null,
            resolvedTeamRequestIds = (state.resolvedTeamRequestIds + req.id).distinct(),
            marketLog = (state.marketLog + "استجابة لطلب ${req.personNameAr}: $choiceLabel.").takeLast(24),
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(next)
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, SimTickKernel.pickCardForMonth(next)))
    }
}
