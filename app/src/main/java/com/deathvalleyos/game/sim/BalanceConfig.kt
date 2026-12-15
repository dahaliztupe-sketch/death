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
    const val STARTING_CASH = 115_000
    const val BASE_RENT_GARAGE = 6_000
    const val BASE_RENT_VALLEY = 14_000
    const val BASE_RENT_DESERT = 22_000
    const val BASE_RENT_LEGACY = 30_000
    const val FOUNDER_LIVING_DRAW = 5_000
    const val BASE_ENGINEER_SALARY = 12_500
    const val BASE_SPECIALIST_SALARY = 10_500
    const val SPECIALIST_HIRE_BONUS_COST = 6_500
    const val SPECIALIST_TRAINING_COST = 3_500

    // Market Dial (PMF vs Technical Debt)
    const val STARTING_PMF = 20
    const val STARTING_TECH_DEBT = 22
    const val REVENUE_PMF_MULTIPLIER = 360.0
    const val TECH_DEBT_PENALTY_FACTOR = 0.022
    const val MAX_TECH_DEBT_BEFORE_COLLAPSE = 60
    const val MIN_PMF_BEFORE_OBSOLESCENCE = 15

    fun minPmfBeforeObsolescence(chapter: Chapter): Int = when (chapter) {
        // The first chapter starts at 20 PMF, so a floor of 15 ended bad runs of the market axis
        // in three months and no other failure axis could ever fire.
        Chapter.GARAGE -> 8
        Chapter.VALLEY -> 20
        Chapter.OPEN_DESERT -> 24
        Chapter.LEGACY -> 28
    }

    // Pressure that keeps the treadmill moving: market fit decays every month, technical debt
    // creeps up on its own, and a heavy debt load or a fragile founder wears the team down.
    const val PMF_MONTHLY_DECAY = 0
    const val TECH_DEBT_MONTHLY_DRIFT = 1
    const val MORALE_WEAR_DEBT_THRESHOLD = 40
    const val MORALE_WEAR_FOUNDER_THRESHOLD = 45
    const val MORALE_WEAR_AMOUNT = -2
    // A company that cannot pay its next three months is a stressed team, and stress is what
    // actually breaks a team apart, so a short runway wears morale the same way heavy debt does.
    const val MORALE_WEAR_RUNWAY_MONTHS = 3
    // Missed deadlines are what actually drains a support team, so each escalated SLA in a month
    // costs morale on top of the standing pressure.
    const val MORALE_WEAR_ESCALATION_AMOUNT = -3

    // Founder
    const val FOUNDER_START_HEALTH = 72
    const val FOUNDER_START_MENTAL = 70
    const val FOUNDER_START_REP = 50

    // Danger & Edge Windows (3 months of visible edge before failure per Section 8.4)
    const val DANGER_RUNWAY_MONTHS = 3
    const val DANGER_STAT_THRESHOLD = 28
    // A team under sustained pressure starts looking for the door well before morale hits zero,
    // so the danger band opens earlier than the founder's.
    const val DANGER_TEAM_MORALE_THRESHOLD = 60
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
