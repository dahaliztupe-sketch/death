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
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, next.activeCard))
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
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, next.activeCard))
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
        val next = state.copy(
            cash = state.cash - sprintType.cashCost,
            techDebt = (state.techDebt + sprintType.debtDelta).coerceIn(0, 100),
            productMarketFit = (state.productMarketFit + sprintType.pmfDelta).coerceIn(0, 100),
            featuresShipped = state.featuresShipped + 1,
            lastProductSprintMonth = state.month,
            founder = state.founder.copy(
                health = (state.founder.health + sprintType.stabilityDelta).coerceIn(0, 100),
                mental = (state.founder.mental + sprintType.stabilityDelta).coerceIn(0, 100),
            ),
            people = updatedPeople,
            historyMarks = updatedMarks,
            marketLog = (state.marketLog + "عمل هندسي (${sprintType.titleAr}) في الشهر ${state.month}.").takeLast(24),
        )
        return SimTickKernel.syncCurrentMonthMetricSnapshot(next)
            .copy(forecastLineAr = SimTickKernel.computeForecast(next, next.activeCard))
    }

    fun techDebtRevenueDragPercent(techDebt: Int): Int {
        val drag = 1.0 + (techDebt.coerceIn(0, 100) * BalanceConfig.TECH_DEBT_PENALTY_FACTOR)
        val lostFraction = 1.0 - (1.0 / drag)
        return (lostFraction * 100.0).roundToInt().coerceIn(0, 80)
    }
}
