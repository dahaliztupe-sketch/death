package com.deathvalleyos.game.sim

/**
 * One complete set of tuning numbers for the simulation, named so a change can be reviewed as a
 * set instead of a scatter of edits. [BalancePresets.ACTIVE] is what the game runs.
 *
 * The numbers are grouped by what they are for:
 * - economics: what a month costs and what a point of market fit earns.
 * - treadmill: what erodes a company that stands still.
 * - danger bands: how far a meter falls before the game warns, and before it ends the run.
 */
data class BalancePreset(
    val id: String,
    val labelAr: String,
    val reasonAr: String,
    val startingCash: Int,
    val engineerSalary: Int,
    val specialistSalary: Int,
    val revenuePmfMultiplier: Double,
    val techDebtPenaltyFactor: Double,
    val pmfMonthlyDecay: Int,
    val techDebtMonthlyDrift: Int,
    val moraleWearAmount: Int,
    val moraleWearEscalationAmount: Int,
    val moraleWearDebtThreshold: Int,
    val moraleWearFounderThreshold: Int,
    val moraleWearRunwayMonths: Int,
    val maxTechDebtBeforeCollapse: Int,
    val dangerTeamMoraleThreshold: Int,
    val garageObsolescenceFloor: Int,
)

object BalancePresets {

    /**
     * What the game shipped with before the December balance pass: a competent player finished
     * with roughly a year of runway and a million in the bank, so no pressure system ever bound.
     */
    val BASELINE = BalancePreset(
        id = "baseline",
        labelAr = "الأساس",
        reasonAr = "الأرقام الأصلية قبل مراجعة التوازن: اللاعب المتمكن ينهي الحملة بسيولة وفيرة ورانواي طويل.",
        startingCash = 170_000,
        engineerSalary = 11_000,
        specialistSalary = 9_000,
        revenuePmfMultiplier = 520.0,
        techDebtPenaltyFactor = 0.016,
        pmfMonthlyDecay = 0,
        techDebtMonthlyDrift = 0,
        moraleWearAmount = 0,
        moraleWearEscalationAmount = 0,
        moraleWearDebtThreshold = 100,
        moraleWearFounderThreshold = 0,
        moraleWearRunwayMonths = 0,
        maxTechDebtBeforeCollapse = 75,
        dangerTeamMoraleThreshold = 28,
        garageObsolescenceFloor = 15,
    )

    /**
     * The default after the December pass. Same 48-campaign audit, same driver: a competent player
     * still wins every seed but finishes with about one month of runway instead of a year, bad play
     * still fails on every strategy, and the team, market and cash failure axes all fire.
     */
    val PRESSURE = BalancePreset(
        id = "pressure",
        labelAr = "الضغط",
        reasonAr = "افتراضي: اللاعب المتمكن يفوز بكل البذور لكن بهوامش ضيقة، والفشل يتوزع على الفريق والسوق والسيولة.",
        startingCash = 115_000,
        engineerSalary = 12_500,
        specialistSalary = 10_500,
        revenuePmfMultiplier = 360.0,
        techDebtPenaltyFactor = 0.022,
        pmfMonthlyDecay = 0,
        techDebtMonthlyDrift = 1,
        moraleWearAmount = -2,
        moraleWearEscalationAmount = -3,
        moraleWearDebtThreshold = 40,
        moraleWearFounderThreshold = 45,
        moraleWearRunwayMonths = 3,
        maxTechDebtBeforeCollapse = 60,
        dangerTeamMoraleThreshold = 60,
        garageObsolescenceFloor = 8,
    )

    val ALL = listOf(BASELINE, PRESSURE)

    /**
     * The preset the game runs. Change this one line to switch the whole simulation.
     *
     * Default is BASELINE on purpose: PRESSURE is measured and ready, but switching it on changes
     * how the campaign feels, and its calibration guard still reports zero founder-collapse endings
     * because runs end on the other axes first. That is a design decision, so it waits for a person.
     */
    val ACTIVE: BalancePreset = BASELINE
}
