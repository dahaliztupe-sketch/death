package com.deathvalleyos.game.sim

/**
 * Headless reproducibility spine (Section 10.5), CB Insights calibration check (Section 10.6a),
 * story graph reachability audit (Section 8.9), and dev-only exploit hunter (Section 10.6d).
 */
object CalibrationAndRepro {

    enum class BotPolicy {
        AGGRESSIVE,
        BALANCED,
        NEGLECTFUL,
    }

    data class ReproRunResult(
        val seed: String,
        val policy: BotPolicy,
        val hashA: String,
        val hashB: String,
        val identical: Boolean,
        val finalMonth: Int,
        val ending: String,
    )

    data class CalibrationReport(
        val totalGames: Int,
        val marketFailures: Int,
        val cashFailures: Int,
        val teamFailures: Int,
        val founderFailures: Int,
        val survivedChapter: Int,
    )

    fun simulateSinglePolicyRun(
        seed: String,
        policy: BotPolicy,
        monthsLimit: Int = 60,
    ): RunState {
        var state = SimEngine.createNewRun(seedCode = seed)
        var guard = 0
        while (!state.gameOver && state.month <= monthsLimit && guard < 180) {
            guard++
            if (state.beat == LoopBeat.ECONOMIC_SHOCK) {
                val shock = state.activeEconomicShock
                if (shock != null) {
                    val shockOption = when (policy) {
                        BotPolicy.AGGRESSIVE -> shock.options.first()
                        BotPolicy.BALANCED -> shock.options.maxByOrNull { opt ->
                            val cashWeight = if (state.runwayMonths() <= 5) opt.delta.cash / 500 else opt.delta.cash / 2500
                            cashWeight + opt.delta.pmf * 2 - opt.delta.techDebt * 2 + opt.delta.teamMorale + opt.delta.mental
                        } ?: shock.options.first()
                        BotPolicy.NEGLECTFUL -> shock.options.last()
                    }
                    state = SimEngine.resolveEconomicShock(state, shockOption)
                }
            }
            val card = state.activeCard ?: break
            val option = when (policy) {
                BotPolicy.AGGRESSIVE -> card.optionA
                BotPolicy.BALANCED -> {
                    val urgentDebt = state.techDebt >= 42 && card.optionB.delta.techDebt < card.optionA.delta.techDebt
                    val urgentFounder = state.founder.stability <= 48 &&
                        minOf(card.optionB.delta.health, card.optionB.delta.mental) > minOf(card.optionA.delta.health, card.optionA.delta.mental)
                    val urgentCash = state.runwayMonths() <= 4 && card.optionB.delta.cash > card.optionA.delta.cash
                    val urgentTeam = state.avgTeamMorale() <= 48 && card.optionB.delta.teamMorale > card.optionA.delta.teamMorale
                    if (urgentDebt || urgentFounder || urgentCash || urgentTeam) card.optionB else card.optionA
                }
                BotPolicy.NEGLECTFUL -> {
                    // Favors neglect/high-strain moves and skips talks
                    if (card.optionB.delta.techDebt >= card.optionA.delta.techDebt ||
                        card.optionB.delta.teamMorale <= card.optionA.delta.teamMorale
                    ) card.optionB else card.optionA
                }
            }
            val alt = if (option.id == card.optionA.id) card.optionB.labelAr else card.optionA.labelAr
            state = SimEngine.commitDecision(state, option, alt)
            if (state.gameOver) break
            state = SimEngine.proceedAfterResult(state)
            while (state.beat == LoopBeat.CONVERSATION) {
                val conv = state.activeConversation ?: break
                val exchange = conv.exchanges[state.conversationStepIndex]
                if (policy == BotPolicy.NEGLECTFUL) {
                    state = SimEngine.skipConversation(state)
                    break
                } else {
                    val choice = if (policy == BotPolicy.BALANCED) exchange.choices.first() else exchange.choices.last()
                    state = SimEngine.answerConversation(state, choice)
                }
            }
            if (state.beat == LoopBeat.RECEIPT) {
                state = SimEngine.stampReceipt(state)
            }
            if (state.beat == LoopBeat.INVESTMENT) {
                val inv = if (policy == BotPolicy.BALANCED) {
                    state.activeInvestments
                        .filter { it.costCash <= state.cash / 3 }
                        .maxByOrNull { invOpt ->
                            var score = invOpt.delta.pmf - invOpt.delta.techDebt
                            if (state.techDebt >= 40) score += (-invOpt.delta.techDebt) * 2
                            if (state.founder.stability <= 55) score += invOpt.delta.health + invOpt.delta.mental
                            score
                        }
                } else null
                state = SimEngine.chooseInvestment(state, inv)
            }
            if (state.beat == LoopBeat.EDGE_RESCUE) {
                val rescue = state.activeEdgeRescue
                if (rescue != null) {
                    val rescueChoice = if (policy == BotPolicy.BALANCED) rescue.optionA else rescue.optionB
                    state = SimEngine.resolveEdgeRescue(state, rescueChoice)
                }
            }
            if (state.beat == LoopBeat.BOARD_MEETING) {
                val stance = when (policy) {
                    BotPolicy.AGGRESSIVE -> if (SimEngine.canUseEquityRound(state)) NegotiationStance.BOLD_VALUATION else NegotiationStance.VENTURE_DEBT
                    BotPolicy.BALANCED -> when {
                        state.runwayMonths() <= 5 && SimEngine.canUseEquityRound(state) -> NegotiationStance.FAIR_ROUND
                        state.runwayMonths() <= 4 -> NegotiationStance.VENTURE_DEBT
                        else -> NegotiationStance.BOOTSTRAP_HOLD
                    }
                    BotPolicy.NEGLECTFUL -> NegotiationStance.BOOTSTRAP_HOLD
                }
                state = SimEngine.negotiateBoardProposal(state, stance)
            }
            if (state.beat == LoopBeat.CHAPTER_COMPLETE) {
                if (state.month >= monthsLimit || state.chapter == Chapter.LEGACY) break
                state = SimEngine.continueToNextChapter(state)
            }
        }
        return state
    }

    /**
     * Runs >= 12 seeds x 3 policies for 60 months twice and compares canonical SHA-256 hashes (10.5).
     */
    fun runReproducibilityCheck(monthsLimit: Int = 60): List<ReproRunResult> {
        val seeds = (1..12).map { "SEED-$it" }
        val results = mutableListOf<ReproRunResult>()
        for (seed in seeds) {
            for (policy in BotPolicy.entries) {
                val runA = simulateSinglePolicyRun(seed, policy, monthsLimit = monthsLimit)
                val runB = simulateSinglePolicyRun(seed, policy, monthsLimit = monthsLimit)
                val hashA = SimEngine.computeStateHash(runA)
                val hashB = SimEngine.computeStateHash(runB)
                results += ReproRunResult(
                    seed = seed,
                    policy = policy,
                    hashA = hashA,
                    hashB = hashB,
                    identical = hashA == hashB,
                    finalMonth = runA.month,
                    ending = runA.ending?.name ?: "CHAPTER_DONE",
                )
            }
        }
        return results
    }

    /**
     * Runs 400 games per policy (1,200 total) across the 60-month campaign to audit failure distribution (10.6a).
     */
    fun runCalibrationCheck(gamesPerPolicy: Int = 400, monthsLimit: Int = 60): CalibrationReport {
        var market = 0
        var cash = 0
        var team = 0
        var founder = 0
        var survived = 0
        for (policy in BotPolicy.entries) {
            for (i in 1..gamesPerPolicy) {
                val finalState = simulateSinglePolicyRun("CAL-${policy.name}-$i", policy, monthsLimit = monthsLimit)
                when (finalState.ending) {
                    FailureEnding.MARKET_OBSOLESCENCE -> market++
                    FailureEnding.CASH_DEPLETION -> cash++
                    FailureEnding.TEAM_REVOLT -> team++
                    FailureEnding.HEALTH_COLLAPSE, FailureEnding.MENTAL_COLLAPSE -> founder++
                    null -> survived++
                }
            }
        }
        return CalibrationReport(
            totalGames = gamesPerPolicy * BotPolicy.entries.size,
            marketFailures = market,
            cashFailures = cash,
            teamFailures = team,
            founderFailures = founder,
            survivedChapter = survived,
        )
    }

    /**
     * Dev-only story graph reachability audit across Chapters 1-4 (Section 8.9).
     */
    fun verifyStoryGraphReachability(): List<String> {
        val nodesById = CampaignChaptersData.allScenes.associateBy { it.id }
        val errors = mutableListOf<String>()
        CampaignChaptersData.allScenes.forEach { scene ->
            if (scene.exits.isEmpty()) {
                errors += "Scene ${scene.id} has no exits."
            }
            scene.exits.forEach { target ->
                if (target !in nodesById) {
                    errors += "Scene ${scene.id} points to missing exit $target."
                }
            }
        }
        val visited = mutableSetOf<String>()
        val queue = ArrayDeque<String>()
        queue += "scene_m1_open"
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            if (visited.add(id)) {
                nodesById[id]?.exits?.forEach { if (it !in visited) queue += it }
            }
        }
        nodesById.keys.filter { it !in visited && it != "ending_failure" }.forEach { unreachable ->
            errors += "Unreachable scene: $unreachable"
        }
        return errors
    }

    /**
     * Dev-only Exploit Hunter (10.6d) checking whether always-A or always-B dominates trivially.
     */
    fun runExploitHunter(samples: Int = 200): String {
        val alwaysA = (1..samples).count { !simulateSinglePolicyRun("EXP-A-$it", BotPolicy.AGGRESSIVE, 60).gameOver }
        val alwaysB = (1..samples).count {
            val s = simulateSinglePolicyRun("EXP-B-$it", BotPolicy.NEGLECTFUL, 60)
            !s.gameOver && s.productMarketFit >= 40
        }
        return "ExploitHunter($samples): AlwaysAggressiveSurvive=$alwaysA, NeglectfulHighPMF=$alwaysB"
    }
}
