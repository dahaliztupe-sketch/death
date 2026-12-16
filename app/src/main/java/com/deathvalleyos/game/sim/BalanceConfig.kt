package com.deathvalleyos.game.sim

/**
 * All simulation constants recorded in Section 5.2.3B under Calibration, Reproducibility, and Record gates.
 */
object BalanceConfig {
    const val SCHEMA_VERSION = 8
    const val CHAPTER_1_MONTHS = 12
    const val CHAPTER_2_MONTHS = 24
    const val CHAPTER_3_MONTHS = 42
    const val FULL_CAMPAIGN_MONTHS = 60

    // Cash & Burn
    val STARTING_CASH: Int get() = BalancePresets.ACTIVE.startingCash
    const val BASE_RENT_GARAGE = 6_000
    const val BASE_RENT_VALLEY = 14_000
    const val BASE_RENT_DESERT = 22_000
    const val BASE_RENT_LEGACY = 30_000
    const val FOUNDER_LIVING_DRAW = 5_000
    val BASE_ENGINEER_SALARY: Int get() = BalancePresets.ACTIVE.engineerSalary
    val BASE_SPECIALIST_SALARY: Int get() = BalancePresets.ACTIVE.specialistSalary
    const val SPECIALIST_HIRE_BONUS_COST = 6_500
    const val SPECIALIST_TRAINING_COST = 3_500

    // Market Dial (PMF vs Technical Debt)
    const val STARTING_PMF = 20
    const val STARTING_TECH_DEBT = 22
    val REVENUE_PMF_MULTIPLIER: Double get() = BalancePresets.ACTIVE.revenuePmfMultiplier
    val TECH_DEBT_PENALTY_FACTOR: Double get() = BalancePresets.ACTIVE.techDebtPenaltyFactor
    val MAX_TECH_DEBT_BEFORE_COLLAPSE: Int get() = BalancePresets.ACTIVE.maxTechDebtBeforeCollapse
    const val MIN_PMF_BEFORE_OBSOLESCENCE = 15

    fun minPmfBeforeObsolescence(chapter: Chapter): Int = when (chapter) {
        Chapter.GARAGE -> BalancePresets.ACTIVE.garageObsolescenceFloor
        Chapter.VALLEY -> 20
        Chapter.OPEN_DESERT -> 24
        Chapter.LEGACY -> 28
    }

    // Treadmill: what erodes a company that stands still. Market fit can decay, technical debt
    // creeps up on its own, and a heavy debt load, a fragile founder or a short runway wears the
    // team down. A missed deadline costs morale on top of that.
    val PMF_MONTHLY_DECAY: Int get() = BalancePresets.ACTIVE.pmfMonthlyDecay
    val TECH_DEBT_MONTHLY_DRIFT: Int get() = BalancePresets.ACTIVE.techDebtMonthlyDrift
    val MORALE_WEAR_DEBT_THRESHOLD: Int get() = BalancePresets.ACTIVE.moraleWearDebtThreshold
    val MORALE_WEAR_FOUNDER_THRESHOLD: Int get() = BalancePresets.ACTIVE.moraleWearFounderThreshold
    val MORALE_WEAR_AMOUNT: Int get() = BalancePresets.ACTIVE.moraleWearAmount
    val MORALE_WEAR_RUNWAY_MONTHS: Int get() = BalancePresets.ACTIVE.moraleWearRunwayMonths
    val MORALE_WEAR_ESCALATION_AMOUNT: Int get() = BalancePresets.ACTIVE.moraleWearEscalationAmount

    // Founder
    const val FOUNDER_START_HEALTH = 72
    const val FOUNDER_START_MENTAL = 70
    const val FOUNDER_START_REP = 50

    // Danger & Edge Windows (3 months of visible edge before failure per Section 8.4)
    const val DANGER_RUNWAY_MONTHS = 3
    const val DANGER_STAT_THRESHOLD = 28
    val DANGER_TEAM_MORALE_THRESHOLD: Int get() = BalancePresets.ACTIVE.dangerTeamMoraleThreshold
    const val EDGE_WARNING_MONTHS = 3

    // Conversation skip penalty (visible cost before skip confirm)
    const val CONVERSATION_SKIP_STANCE_PENALTY = -12
    const val CONVERSATION_SKIP_MORALE_PENALTY = -10

    // Calibrated CB Insights Crisis Base Weights (Section 10.6a)
    // 42% No Market Need/Product, 29% Cash/Runway, 23% Team/Co-founder, 6% Founder Ops/Burnout
    const val WEIGHT_MARKET_CRISIS = 0.42
    const val WEIGHT_CASH_CRISIS = 0.29
    const val WEIGHT_TEAM_CRISIS = 0.23
    const val WEIGHT_FOUNDER_CRISIS = 0.06
}
