package com.deathvalleyos.game.sim

import java.security.MessageDigest
import com.deathvalleyos.game.i18n.TagAr

/**
 * Pure deterministic simulation kernel (Section 10).
 * Monthly tick strictly follows:
 * 1. Resolve Decision
 * 2. Payroll & Burn
 * 3. Market Movement
 * 4. Rival Actions
 * 5. Goals
 * 6. Crisis & Events
 * 7. Snapshot
 */
object SimEngine {

    fun createNewRun(
        seedCode: String = "بذرة-01",
        loopMode: LoopMode = LoopMode.CARD_FIRST,
        retryCount: Int = 0,
        carriedPeople: List<PersonRecord>? = null,
    ): RunState {
        val initialRng = Mulberry32.seedFromCode(seedCode)
        val people = carriedPeople?.map { p ->
            p.copy(
                morale = 74,
                memory = p.memory.copy(leftCompany = false, retryAcknowledged = retryCount > 0),
            )
        } ?: Chapter1Data.initialPeople()

        val baseState = RunState(
            seedCode = seedCode,
            rngState = initialRng,
            month = 1,
            chapter = Chapter.GARAGE,
            loopMode = loopMode,
            beat = LoopBeat.DECISION,
            people = people,
            rivals = Chapter1Data.initialRivals(),
            goalsInPlay = listOf(
                "العبور بالسيولة حتى الشهر 12",
                "رفع ملاءمة السوق فوق 40 نقطة",
            ),
            retryCount = retryCount,
            seenSceneIds = listOf("scene_m1_open"),
        )
        val initialPoint = MonthlyMetricPoint(
            month = 1,
            chapter = Chapter.GARAGE,
            cash = baseState.cash,
            revenue = baseState.monthlyRevenue,
            burn = baseState.monthlyBurn,
            netProfit = baseState.monthlyRevenue - baseState.monthlyBurn,
            pmf = baseState.productMarketFit,
            techDebt = baseState.techDebt,
            founderStability = baseState.founder.stability,
            teamMorale = baseState.avgTeamMorale(),
            rivalShare = baseState.rivals.firstOrNull()?.marketShare ?: 18,
        )
        return prepareMonthStart(baseState.copy(metricsHistory = listOf(initialPoint)))
    }

    fun prepareMonthStart(state: RunState): RunState {
        val card = pickCardForMonth(state)
        val nextForecast = computeForecast(state, card)
        return state.copy(
            beat = LoopBeat.DECISION,
            activeCard = card,
            forecastLineAr = nextForecast,
            activeInvestments = pickInvestments(state),
        )
    }

    fun pickCardForMonth(state: RunState): DilemmaCard {
        val month = state.month
        val exact = Chapter1Data.cards.firstOrNull {
            it.minMonth == month && it.maxMonth == month && it.id !in state.seenCardIds
        }
        if (exact != null) return exact

        val eligible = Chapter1Data.cards.filter {
            month in it.minMonth..it.maxMonth && (!it.once || it.id !in state.seenCardIds)
        }
        if (eligible.isNotEmpty()) {
            val pick = Mulberry32.nextInt(state.rngState, eligible.size)
            return eligible[pick.value]
        }
        return Chapter1Data.cards[(month - 1) % Chapter1Data.cards.size]
    }

    private fun pickInvestments(state: RunState): List<InvestmentOption> {
        val pool = Chapter1Data.investments.filter { inv ->
            inv.hiresEmployeeId == null || state.people.none { it.id == inv.hiresEmployeeId && it.isEmployee && !it.memory.leftCompany }
        }
        val r = Mulberry32.nextInt(state.rngState, pool.size.coerceAtLeast(1))
        val rotated = pool.drop(r.value) + pool.take(r.value)
        return rotated.take(3)
    }

    fun computeForecast(state: RunState, card: DilemmaCard?): String {
        val runway = state.runwayMonths()
        return when {
            runway <= BalanceConfig.DANGER_RUNWAY_MONTHS ->
                "${TagAr.FORECAST_PREFIX} خطر نفاد السيولة خلال ${TagAr.formatRunwayAr(runway)}."
            state.founder.stability <= BalanceConfig.DANGER_STAT_THRESHOLD ->
                "${TagAr.FORECAST_PREFIX} إجهاد المؤسِّس يقترب من نقطة التوقف في غضون شهرين."
            state.avgTeamMorale() <= BalanceConfig.DANGER_TEAM_MORALE_THRESHOLD ->
                "${TagAr.FORECAST_PREFIX} معنويات الفريق حرجة واحتمال الاستقالة مرتفع."
            state.techDebt >= 60 ->
                "${TagAr.FORECAST_PREFIX} الدين التقني المرتفع يهدد بأعطال واسعة في الشهر القادم."
            card != null -> "${TagAr.FORECAST_PREFIX} ${card.forecastTagAr}"
            else -> "${TagAr.FORECAST_PREFIX} مراجعة الأداء الشهري."
        }
    }

    // --- 7-Step Monthly Tick (each function pure & testable alone per 10.2) ---

    fun tickResolveDecision(
        state: RunState,
        option: CardOption,
        cardId: String,
        alternativeLabelAr: String,
        wasFreeText: Boolean,
    ): RunState {
        val d = option.delta
        val newCash = state.cash + d.cash
        val newPmf = (state.productMarketFit + d.pmf).coerceIn(0, 100)
        val newDebt = (state.techDebt + d.techDebt).coerceIn(0, 100)
        val newFounder = state.founder.copy(
            health = (state.founder.health + d.health).coerceIn(0, 100),
            mental = (state.founder.mental + d.mental).coerceIn(0, 100),
            reputation = (state.founder.reputation + d.reputation).coerceIn(0, 100),
        )
        val updatedPeople = state.people.map { person ->
            val moraleBoost = if (person.isEmployee) d.teamMorale else 0
            val isTarget = person.id == option.targetPersonId
            val promiseTitle = option.promiseTitleAr?.takeIf { it.isNotBlank() }
            val newMem = person.memory.copy(
                stance = (person.memory.stance + if (isTarget) option.stanceDelta else 0).coerceIn(0, 100),
                unkeptPromises = if (person.id == option.promiseToPersonId && promiseTitle != null) {
                    person.memory.unkeptPromises + promiseTitle
                } else {
                    person.memory.unkeptPromises
                },
                whatWasGiven = if (option.stanceDelta > 0 && isTarget) person.memory.whatWasGiven + option.labelAr else person.memory.whatWasGiven,
                whatWasTaken = if (option.stanceDelta < 0 && isTarget) person.memory.whatWasTaken + option.labelAr else person.memory.whatWasTaken,
                lastSpokenLineAr = if (isTarget) option.outcomeLineAr else person.memory.lastSpokenLineAr,
            )
            person.copy(
                morale = (person.morale + moraleBoost).coerceIn(0, 100),
                relationshipToFounder = (person.relationshipToFounder + if (isTarget) option.stanceDelta else 0).coerceIn(0, 100),
                memory = newMem,
            )
        }
        val marks = if (option.addsMark != null) (state.historyMarks + option.addsMark).distinct() else state.historyMarks
        val flags = if (option.setsFlag != null) state.flags + option.setsFlag else state.flags
        val entry = DecisionLogEntry(
            month = state.month,
            cardId = cardId,
            chosenOptionId = option.id,
            chosenLabelAr = option.labelAr,
            alternativeLabelAr = alternativeLabelAr,
            causeLineAr = option.outcomeLineAr,
            severity = option.severity,
            cashAfter = newCash,
            wasFreeText = wasFreeText,
        )

        val speaker = updatedPeople.firstOrNull { it.id == option.targetPersonId }
            ?: updatedPeople.first()
        val dominantDelta = listOf(
            "السيولة" to d.cash,
            "ملاءمة السوق" to d.pmf,
            "الدين التقني" to d.techDebt,
            "ثبات المؤسِّس" to minOf(d.health, d.mental),
        ).maxByOrNull { kotlin.math.abs(it.second) } ?: ("السيولة" to d.cash)

        val resultSummary = LastResultSummary(
            headlineNumberLabelAr = dominantDelta.first,
            numericDelta = dominantDelta.second,
            causeLineAr = option.outcomeLineAr,
            humanSpeakerNameAr = speaker.nameAr,
            humanLineAr = buildHumanComment(speaker, option.severity),
            severity = option.severity,
        )

        return state.copy(
            cash = newCash,
            productMarketFit = newPmf,
            techDebt = newDebt,
            founder = newFounder,
            people = updatedPeople,
            historyMarks = marks,
            flags = flags,
            seenCardIds = (state.seenCardIds + cardId).distinct(),
            decisionLog = state.decisionLog + entry,
            activeResult = resultSummary,
        )
    }

    private fun buildHumanComment(person: PersonRecord, severity: Severity): String = when (person.id) {
        "tariq" -> if (severity == Severity.CRITICAL) {
            "طارق المنصور: هذا الثمن التقني سيظهر في الفاتورة القادمة خلال أسبوعين."
        } else {
            "طارق المنصور: الخادم مستقر الآن، لنواصل البناء بخطوات مضبوطة."
        }
        "kareem" -> "كريم الدسوقي: راقب أثر هذه الخطوة على أشهر السيولة المتبقية."
        "salma" -> "سلمى الشاذلي: خطوة مثيرة للاهتمام، ونحن ما زلنا نراقب سرعة السوق."
        "nada" -> "ندى فؤاد: العملاء يلتقطون هذا التغيير فوراً في تعاملهم اليومي."
        "layla" -> "ليلى حسن: تذكّر أن الوقت الذي يمر خارج الشاشة لا يعود."
        else -> "${person.nameAr}: تم تسجيل هذا التحول في سجل الشركة."
    }

    fun tickPayrollAndBurn(state: RunState): RunState {
        val salaries = state.activeEmployees().sumOf { it.salary }
        val rent = when (state.chapter) {
            Chapter.GARAGE -> BalanceConfig.BASE_RENT_GARAGE
            Chapter.VALLEY -> BalanceConfig.BASE_RENT_VALLEY
            Chapter.OPEN_DESERT -> BalanceConfig.BASE_RENT_DESERT
            Chapter.LEGACY -> BalanceConfig.BASE_RENT_LEGACY
        }
        val expansionBurn = StrategicMapData.totalMonthlyBurnCost(state.expandedLocationIds)
        val expansionRevenue = StrategicMapData.totalMonthlyRevenueBonus(state.expandedLocationIds)
        val officeBurnReduction = CustomizationData.totalMonthlyBurnReduction(state.officeCustomization.installedUpgrades)
        val living = BalanceConfig.FOUNDER_LIVING_DRAW
        val totalBurn = (salaries + rent + living + expansionBurn - officeBurnReduction).coerceAtLeast(3_000)
        val revenue = computeMonthlyRevenue(state.productMarketFit, state.techDebt, state.activeEmployees().size) + expansionRevenue
        val net = revenue - totalBurn
        val cashAfter = state.cash + net
        val receipt = MonthReceipt(
            month = state.month,
            revenue = revenue,
            salaries = salaries,
            rent = rent,
            founderLiving = living,
            netChange = net,
            cashAfter = cashAfter,
        )
        // Operational wear when technical debt or chapter scale runs high
        val debtWear = if (state.techDebt >= 52) -2 else 0
        val moraleWear = if (state.techDebt >= 58 || state.founder.stability <= 35) -2 else 0
        val updatedPeople = if (moraleWear != 0) {
            state.people.map { if (it.isEmployee) it.copy(morale = (it.morale + moraleWear).coerceIn(0, 100)) else it }
        } else state.people
        return state.copy(
            cash = cashAfter,
            monthlyBurn = totalBurn,
            monthlyRevenue = revenue,
            activeReceipt = receipt,
            founder = state.founder.copy(
                health = (state.founder.health + debtWear).coerceIn(0, 100),
                mental = (state.founder.mental + debtWear).coerceIn(0, 100),
            ),
            people = updatedPeople,
        )
    }

    fun computeMonthlyRevenue(pmf: Int, techDebt: Int, activeEmployeeCount: Int): Int {
        val base = pmf * BalanceConfig.REVENUE_PMF_MULTIPLIER
        val debtDrag = 1.0 + (techDebt * BalanceConfig.TECH_DEBT_PENALTY_FACTOR)
        val teamBonus = 1.0 + (activeEmployeeCount * 0.14)
        return ((base / debtDrag) * teamBonus).toInt().coerceAtLeast(0)
    }

    fun tickMarketMovement(state: RunState): RunState {
        val r = Mulberry32.nextInt(state.rngState, 5)
        val organicDrift = r.value - 2 // -2..+2 deterministic
        val debtPenalty = when {
            state.techDebt >= 70 -> -4
            state.techDebt >= 50 -> -2
            else -> 0
        }
        val newPmf = (state.productMarketFit + organicDrift + debtPenalty).coerceIn(0, 100)
        val newLog = (state.marketLog + "الشهر ${state.month}: ملاءمة السوق $newPmf، الدين ${state.techDebt}").takeLast(24)
        return state.copy(
            rngState = r.nextState,
            productMarketFit = newPmf,
            marketLog = newLog,
        )
    }

    fun tickRivalActions(state: RunState): RunState {
        val r = Mulberry32.nextInt(state.rngState, 100)
        val chapterAggressionBoost = when (state.chapter) {
            Chapter.GARAGE -> 0
            Chapter.VALLEY -> 6
            Chapter.OPEN_DESERT -> 12
            Chapter.LEGACY -> 10
        }
        val updatedRivals = state.rivals.map { rival ->
            val aggressiveMove = r.value < (rival.aggression + chapterAggressionBoost)
            val newShare = (rival.marketShare + if (aggressiveMove) 2 else -1).coerceIn(5, 70)
            val moveText = if (aggressiveMove) {
                "قدّمت منصة مدار عرضاً تنافسياً جديداً في الشهر ${state.month}."
            } else {
                "اكتفت منصة مدار بصيانة عملائها الحاليين."
            }
            rival.copy(marketShare = newShare, lastMoveAr = moveText)
        }
        val pmfPressure = when {
            r.value < 35 && state.techDebt >= 45 -> -2
            r.value < 35 -> -1
            else -> 0
        }
        return state.copy(
            rngState = r.nextState,
            rivals = updatedRivals,
            productMarketFit = (state.productMarketFit + pmfPressure).coerceIn(0, 100),
        )
    }

    fun tickGoals(state: RunState): RunState {
        val shippedInc = if (state.productMarketFit >= 28 && state.month % 2 == 0) 1 else 0
        val targetEnd = chapterEndMonth(state.chapter)
        val targetPmf = when (state.chapter) {
            Chapter.GARAGE -> 35
            Chapter.VALLEY -> 48
            Chapter.OPEN_DESERT -> 58
            Chapter.LEGACY -> 68
        }
        val updatedGoals = listOf(
            "السيولة المتبقية: ${TagAr.formatRunwayAr(state.runwayMonths())}",
            "هدف ${state.chapter.titleAr}: عبور الشهر $targetEnd بملاءمة سوق $targetPmf+ (الحالي: ${state.productMarketFit})",
        )
        return state.copy(
            featuresShipped = state.featuresShipped + shippedInc,
            goalsInPlay = updatedGoals,
        )
    }

    /**
     * Calibrated crisis sampler aligned to CB Insights failure proportions (10.6a).
     */
    fun tickCrisisAndEvents(state: RunState): RunState {
        val roll = Mulberry32.nextUnit(state.rngState)
        var nextState = state.copy(rngState = roll.nextState)
        val crisisProb = when (nextState.chapter) {
            Chapter.GARAGE -> 0.38
            Chapter.VALLEY -> 0.44
            Chapter.OPEN_DESERT -> 0.48
            Chapter.LEGACY -> 0.42
        }
        if (nextState.month >= 3 && roll.value < crisisProb) {
            val catRoll = Mulberry32.nextUnit(nextState.rngState)
            nextState = nextState.copy(rngState = catRoll.nextState)
            val p = catRoll.value
            val (line, delta) = when {
                p < BalanceConfig.WEIGHT_MARKET_CRISIS -> {
                    val idx = Mulberry32.nextInt(nextState.rngState, Chapter1Data.marketCrises.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    Chapter1Data.marketCrises[idx.value]
                }
                p < BalanceConfig.WEIGHT_MARKET_CRISIS + BalanceConfig.WEIGHT_CASH_CRISIS -> {
                    val idx = Mulberry32.nextInt(nextState.rngState, Chapter1Data.cashCrises.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    Chapter1Data.cashCrises[idx.value]
                }
                p < BalanceConfig.WEIGHT_MARKET_CRISIS + BalanceConfig.WEIGHT_CASH_CRISIS + BalanceConfig.WEIGHT_TEAM_CRISIS -> {
                    val idx = Mulberry32.nextInt(nextState.rngState, Chapter1Data.teamCrises.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    Chapter1Data.teamCrises[idx.value]
                }
                else -> {
                    val idx = Mulberry32.nextInt(nextState.rngState, Chapter1Data.founderCrises.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    Chapter1Data.founderCrises[idx.value]
                }
            }
            nextState = nextState.copy(
                cash = nextState.cash + delta.cash,
                productMarketFit = (nextState.productMarketFit + delta.pmf).coerceIn(0, 100),
                techDebt = (nextState.techDebt + delta.techDebt).coerceIn(0, 100),
                founder = nextState.founder.copy(
                    health = (nextState.founder.health + delta.health).coerceIn(0, 100),
                    mental = (nextState.founder.mental + delta.mental).coerceIn(0, 100),
                ),
                people = nextState.people.map {
                    if (it.isEmployee) it.copy(morale = (it.morale + delta.teamMorale).coerceIn(0, 100)) else it
                },
                marketLog = (nextState.marketLog + "أزمة الشهر ${nextState.month}: $line").takeLast(24),
            )
        }
        return nextState
    }

    fun tickSnapshot(state: RunState): RunState {
        val runway = state.runwayMonths()
        val newCashEdge = if (state.cash <= 0 || runway <= BalanceConfig.DANGER_RUNWAY_MONTHS) state.cashEdgeMonths + 1 else 0
        val newHealthEdge = if (state.founder.health <= BalanceConfig.DANGER_STAT_THRESHOLD) state.healthEdgeMonths + 1 else 0
        val newMentalEdge = if (state.founder.mental <= BalanceConfig.DANGER_STAT_THRESHOLD) state.mentalEdgeMonths + 1 else 0
        val newTeamEdge = if (state.avgTeamMorale() <= BalanceConfig.DANGER_TEAM_MORALE_THRESHOLD) state.teamEdgeMonths + 1 else 0
        val marketDanger = state.techDebt >= BalanceConfig.MAX_TECH_DEBT_BEFORE_COLLAPSE ||
            state.productMarketFit <= BalanceConfig.MIN_PMF_BEFORE_OBSOLESCENCE
        val newMarketEdge = if (marketDanger) state.marketEdgeMonths + 1 else 0

        val cashHardFloor = if (state.chapter == Chapter.GARAGE) -15_000 else -20_000
        val failureEnding = when {
            state.founder.health <= 0 || newHealthEdge >= BalanceConfig.EDGE_WARNING_MONTHS -> FailureEnding.HEALTH_COLLAPSE
            state.founder.mental <= 0 || newMentalEdge >= BalanceConfig.EDGE_WARNING_MONTHS -> FailureEnding.MENTAL_COLLAPSE
            state.avgTeamMorale() <= 0 || newTeamEdge >= BalanceConfig.EDGE_WARNING_MONTHS -> FailureEnding.TEAM_REVOLT
            (state.techDebt >= 92 && state.productMarketFit <= 15) || newMarketEdge >= BalanceConfig.EDGE_WARNING_MONTHS ->
                FailureEnding.MARKET_OBSOLESCENCE
            (state.cash <= 0 && newCashEdge >= BalanceConfig.EDGE_WARNING_MONTHS) || state.cash <= cashHardFloor ->
                FailureEnding.CASH_DEPLETION
            else -> null
        }

        val point = MonthlyMetricPoint(
            month = state.month,
            chapter = state.chapter,
            cash = state.cash,
            revenue = state.activeReceipt?.revenue ?: state.monthlyRevenue,
            burn = state.monthlyBurn,
            netProfit = (state.activeReceipt?.revenue ?: state.monthlyRevenue) - state.monthlyBurn,
            pmf = state.productMarketFit,
            techDebt = state.techDebt,
            founderStability = state.founder.stability,
            teamMorale = state.avgTeamMorale(),
            rivalShare = state.rivals.firstOrNull()?.marketShare ?: 0,
        )
        val updatedMetrics = (state.metricsHistory.filterNot { it.month == state.month } + point)
            .sortedBy { it.month }

        if (failureEnding != null) {
            val fatalEntry = state.decisionLog.lastOrNull()
            val postMortem = PostMortemReport(
                ending = failureEnding,
                month = state.month,
                summaryAr = "توقفت الشركة في الشهر ${TagAr.bidiIsolate(state.month.toString())} (${state.chapter.titleAr}) بسبب ${failureEnding.titleAr}.",
                fatalCardId = fatalEntry?.cardId ?: "none",
                fatalChoiceLabelAr = fatalEntry?.chosenLabelAr ?: "غياب قرار وقائي",
                availableAlternativeLabelAr = fatalEntry?.alternativeLabelAr ?: "حماية المورد الحرج مبكراً",
                chapterStartSnapshotMonth = state.chapter.startMonth,
            )
            return state.copy(
                cashEdgeMonths = newCashEdge,
                healthEdgeMonths = newHealthEdge,
                mentalEdgeMonths = newMentalEdge,
                teamEdgeMonths = newTeamEdge,
                marketEdgeMonths = newMarketEdge,
                metricsHistory = updatedMetrics,
                gameOver = true,
                ending = failureEnding,
                endedMonth = state.month,
                beat = LoopBeat.GAME_OVER,
                postMortem = postMortem,
                epilogueLinesAr = assembleEpilogue(state, failureEnding),
            )
        }

        // Edge rescue triggers if any meter is in danger and we haven't ended
        val edgeCategory = when {
            newCashEdge in 1..2 && state.cash < 30_000 -> FailureEnding.CASH_DEPLETION
            newHealthEdge in 1..2 -> FailureEnding.HEALTH_COLLAPSE
            newMentalEdge in 1..2 -> FailureEnding.MENTAL_COLLAPSE
            newTeamEdge in 1..2 -> FailureEnding.TEAM_REVOLT
            newMarketEdge in 1..2 -> FailureEnding.MARKET_OBSOLESCENCE
            else -> null
        }

        val updatedMarks = buildList {
            addAll(state.historyMarks)
            if (state.founder.stability <= 40) add(HistoryMark.COFFEE_CLUTTER)
            if (state.activeEmployees().isEmpty() && state.flags.contains("employee_left")) add(HistoryMark.EMPTY_CHAIR)
        }.distinct()

        return state.copy(
            cashEdgeMonths = newCashEdge,
            healthEdgeMonths = newHealthEdge,
            mentalEdgeMonths = newMentalEdge,
            teamEdgeMonths = newTeamEdge,
            marketEdgeMonths = newMarketEdge,
            historyMarks = updatedMarks,
            metricsHistory = updatedMetrics,
            activeEdgeRescue = edgeCategory?.let { Chapter1Data.edgeRescueFor(it, state) },
        )
    }

    // --- Interactive Loop Transitions ---

    fun commitDecision(
        state: RunState,
        option: CardOption,
        alternativeLabelAr: String,
        wasFreeText: Boolean = false,
    ): RunState {
        val cardId = state.activeCard?.id ?: "free_text_m${state.month}"
        var next = tickResolveDecision(state, option, cardId, alternativeLabelAr, wasFreeText)
        next = tickPayrollAndBurn(next)
        next = tickMarketMovement(next)
        next = tickRivalActions(next)
        next = tickGoals(next)
        next = tickCrisisAndEvents(next)
        next = tickSnapshot(next)
        if (next.gameOver) return next
        return next.copy(beat = LoopBeat.RESULT_REVEALED)
    }

    fun proceedAfterResult(state: RunState): RunState {
        if (state.gameOver) return state.copy(beat = LoopBeat.GAME_OVER)
        val conv = pickConversationForMonth(state)
        return if (conv != null && state.month >= 3 && "conv_${conv.id}_m${state.month}" !in state.flags) {
            state.copy(
                beat = LoopBeat.CONVERSATION,
                activeConversation = conv,
                conversationStepIndex = 0,
            )
        } else {
            state.copy(beat = LoopBeat.RECEIPT)
        }
    }

    private fun pickConversationForMonth(state: RunState): ConversationBeat? = when (state.month) {
        4 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_tariq_debt" }
        6 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_kareem_runway" }
        8 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_layla_hours" }
        16 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_valley_nada" }
        28 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_desert_tariq" }
        46 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_kareem_runway" }
        else -> null
    }

    fun answerConversation(state: RunState, choice: ConversationChoice): RunState {
        val conv = state.activeConversation ?: return state.copy(beat = LoopBeat.RECEIPT)
        val updatedPeople = state.people.map { p ->
            if (p.id == conv.personId) {
                val newMem = p.memory.copy(
                    stance = (p.memory.stance + choice.stanceDelta).coerceIn(0, 100),
                    lastSpokenLineAr = choice.replyAr,
                    unkeptPromises = if (choice.setsPromise != null) p.memory.unkeptPromises + choice.setsPromise else p.memory.unkeptPromises,
                    whatWasGiven = if (choice.stanceDelta > 0) p.memory.whatWasGiven + choice.lineAr else p.memory.whatWasGiven,
                )
                p.copy(
                    morale = (p.morale + choice.moraleDelta).coerceIn(0, 100),
                    relationshipToFounder = (p.relationshipToFounder + choice.stanceDelta).coerceIn(0, 100),
                    memory = newMem,
                )
            } else p
        }
        val nextIndex = state.conversationStepIndex + 1
        val finished = nextIndex >= conv.exchanges.size
        return state.copy(
            people = updatedPeople,
            conversationStepIndex = if (finished) 0 else nextIndex,
            activeConversation = if (finished) null else conv,
            beat = if (finished) LoopBeat.RECEIPT else LoopBeat.CONVERSATION,
            flags = state.flags + "conv_${conv.id}_m${state.month}",
        )
    }

    fun skipConversation(state: RunState): RunState {
        val conv = state.activeConversation ?: return state.copy(beat = LoopBeat.RECEIPT)
        val updatedPeople = state.people.map { p ->
            if (p.id == conv.personId) {
                p.copy(
                    morale = (p.morale + BalanceConfig.CONVERSATION_SKIP_MORALE_PENALTY).coerceIn(0, 100),
                    relationshipToFounder = (p.relationshipToFounder + BalanceConfig.CONVERSATION_SKIP_STANCE_PENALTY).coerceIn(0, 100),
                    memory = p.memory.copy(
                        stance = (p.memory.stance + BalanceConfig.CONVERSATION_SKIP_STANCE_PENALTY).coerceIn(0, 100),
                        whatWasTaken = p.memory.whatWasTaken + "تجاوز حوار الشهر ${state.month}",
                        lastSpokenLineAr = "تم تأجيل هذا الحديث مرة أخرى.",
                    ),
                )
            } else p
        }
        return state.copy(
            people = updatedPeople,
            founder = state.founder.copy(mental = (state.founder.mental - 5).coerceIn(0, 100)),
            activeConversation = null,
            conversationStepIndex = 0,
            beat = LoopBeat.RECEIPT,
            flags = state.flags + "conv_${conv.id}_m${state.month}" + "skipped_${conv.id}",
        )
    }

    fun stampReceipt(state: RunState): RunState =
        state.copy(beat = LoopBeat.INVESTMENT)

    fun chooseInvestment(state: RunState, inv: InvestmentOption?): RunState {
        var next = state
        if (inv != null && next.cash >= inv.costCash) {
            val d = inv.delta
            val updatedPeople = next.people.map { p ->
                if (inv.hiresEmployeeId != null && p.id == inv.hiresEmployeeId) {
                    p.copy(isEmployee = true, morale = 80)
                } else {
                    p
                }
            }
            next = next.copy(
                cash = next.cash - inv.costCash,
                productMarketFit = (next.productMarketFit + d.pmf).coerceIn(0, 100),
                techDebt = (next.techDebt + d.techDebt).coerceIn(0, 100),
                founder = next.founder.copy(
                    health = (next.founder.health + d.health).coerceIn(0, 100),
                    mental = (next.founder.mental + d.mental).coerceIn(0, 100),
                    reputation = (next.founder.reputation + d.reputation).coerceIn(0, 100),
                ),
                people = updatedPeople,
                historyMarks = if (inv.addsMark != null) (next.historyMarks + inv.addsMark).distinct() else next.historyMarks,
            )
        }
        return if (next.activeEdgeRescue != null) {
            next.copy(beat = LoopBeat.EDGE_RESCUE)
        } else {
            advanceToNextMonth(next)
        }
    }

    fun resolveEdgeRescue(state: RunState, option: CardOption): RunState {
        val d = option.delta
        val after = state.copy(
            cash = state.cash + d.cash,
            productMarketFit = (state.productMarketFit + d.pmf).coerceIn(0, 100),
            techDebt = (state.techDebt + d.techDebt).coerceIn(0, 100),
            founder = state.founder.copy(
                health = (state.founder.health + d.health).coerceIn(0, 100),
                mental = (state.founder.mental + d.mental).coerceIn(0, 100),
                reputation = (state.founder.reputation + d.reputation).coerceIn(0, 100),
            ),
            people = state.people.map {
                if (it.isEmployee) it.copy(morale = (it.morale + d.teamMorale).coerceIn(0, 100)) else it
            },
            activeEdgeRescue = null,
        )
        return advanceToNextMonth(after)
    }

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
        val bonus = roll.value // 0..2 deterministic market momentum
        val flag = rivalCounterFlagFor(state.chapter)
        return when (moveType) {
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
        return state.copy(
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
        return state.copy(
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
        )
    }

    fun resolveEconomicShock(state: RunState, option: EconomicShockOption): RunState {
        val shock = state.activeEconomicShock ?: return state.copy(beat = LoopBeat.DECISION)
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
        val next = state.copy(
            cash = newCash,
            monthlyBurn = (state.monthlyBurn + option.burnDelta).coerceAtLeast(3_000),
            productMarketFit = newPmf,
            techDebt = newDebt,
            founder = newFounder,
            people = updatedPeople,
            activeEconomicShock = null,
            lastShockId = shock.id,
            resolvedShockCount = state.resolvedShockCount + 1,
            beat = LoopBeat.DECISION,
            marketLog = (state.marketLog + "صدمة ${shock.category.labelAr}: ${option.labelAr}$logSuffix.").takeLast(24),
        )
        return next.copy(forecastLineAr = computeForecast(next, next.activeCard))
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
        state.copy(
            officeCustomization = state.officeCustomization.copy(theme = theme),
        )

    fun selectOfficeDecorStyle(state: RunState, style: OfficeDecorStyle): RunState =
        state.copy(
            officeCustomization = state.officeCustomization.copy(decorStyle = style),
        )

    fun selectOfficeLighting(state: RunState, preset: OfficeLightingPreset): RunState =
        state.copy(
            officeCustomization = state.officeCustomization.copy(lightingPreset = preset),
        )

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
        val retried = state.copy(
            cash = state.cash - spec.costCash,
            monthlyBurn = (state.monthlyBurn - spec.monthlyBurnReduction).coerceAtLeast(3_000),
            productMarketFit = (state.productMarketFit + spec.pmfBonus).coerceIn(0, 100),
            techDebt = (state.techDebt + spec.debtDelta).coerceIn(0, 100),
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
        )
        return retried
    }

    // --- Quarterly Financial Reports & Investor Boardroom ---

    fun computeCompanyValuation(state: RunState): Int {
        val raw = state.monthlyRevenue * 18 +
            state.productMarketFit * 2_400 +
            state.founder.reputation * 750 +
            state.expandedLocationIds.size * 15_000 +
            state.officeCustomization.installedUpgrades.size * 12_000 -
            state.techDebt * 900 +
            state.cash / 2
        return (raw.coerceAtLeast(45_000) / 500) * 500
    }

    fun computeInvestorConfidence(state: RunState): Int {
        val runway = state.runwayMonths()
        var score = 52
        score += ((state.productMarketFit - 20) / 2)
        score += ((state.founder.reputation - 45) / 2)
        score += when {
            runway >= 7 -> 9
            runway >= 4 -> 3
            else -> -12
        }
        score -= ((state.techDebt - 30).coerceAtLeast(0) / 3)
        if (state.founderCustomization.trait == FounderTrait.NEGOTIATOR) score += 8
        if (state.founderCustomization.trait == FounderTrait.FINANCIER) score += 6
        if ("upgrade_executive_lounge" in state.officeCustomization.installedUpgrades) score += 7
        if ("upgrade_legacy_monument" in state.officeCustomization.installedUpgrades) score += 8
        return score.coerceIn(14, 98)
    }

    fun buildQuarterlyReport(state: RunState, quarterNumber: Int): QuarterlyFinancialReport {
        val q = quarterNumber.coerceIn(1, 20)
        val startMonth = (q - 1) * 3 + 1
        val endMonth = q * 3
        val qMetrics = state.metricsHistory.filter { it.month in startMonth..endMonth }
        val totalRev = if (qMetrics.isNotEmpty()) qMetrics.sumOf { it.revenue } else state.monthlyRevenue * 3
        val totalBurn = if (qMetrics.isNotEmpty()) qMetrics.sumOf { it.burn } else state.monthlyBurn * 3
        val netProfit = totalRev - totalBurn
        val valuation = computeCompanyValuation(state)
        val confidence = computeInvestorConfidence(state)
        val verdict = when {
            confidence >= 74 && netProfit >= 0 -> BoardVerdict.EXCEPTIONAL
            confidence >= 55 && state.runwayMonths() >= 4 -> BoardVerdict.SOLID
            confidence >= 38 -> BoardVerdict.CAUTIOUS
            else -> BoardVerdict.AT_RISK
        }
        val summaryAr = when (verdict) {
            BoardVerdict.EXCEPTIONAL -> "أرقام رباعية قوية بنمو إيراد متسارع وتقييم داعم للتوسّع."
            BoardVerdict.SOLID -> "أداء متوازن يحافظ على مسار النمو مع ضرورة ضبط الحرق التشغيلي."
            BoardVerdict.CAUTIOUS -> "المجلس يطلب وضوحاً أكبر في الإيراد قبل الالتزام بحصة تمويل كبيرة."
            BoardVerdict.AT_RISK -> "تراجع عمر السيولة أو تصاعد الدين التقني يستدعي خطة إنقاذ فورية."
        }
        val existing = state.quarterlyReports.firstOrNull { it.quarterNumber == q }
        return QuarterlyFinancialReport(
            quarterNumber = q,
            startMonth = startMonth,
            endMonth = endMonth,
            chapter = state.chapter,
            totalRevenue = totalRev,
            totalBurn = totalBurn,
            netProfit = netProfit,
            endingCash = state.cash,
            pmfAtClose = state.productMarketFit,
            techDebtAtClose = state.techDebt,
            founderStability = state.founder.stability,
            valuationEstimate = valuation,
            investorConfidence = confidence,
            verdict = verdict,
            boardSummaryAr = summaryAr,
            negotiationCompleted = existing?.negotiationCompleted ?: false,
            chosenStanceId = existing?.chosenStanceId,
            capitalRaised = existing?.capitalRaised ?: 0,
            equityDilutedPercent = existing?.equityDilutedPercent ?: 0,
            negotiationOutcomeAr = existing?.negotiationOutcomeAr ?: "",
        )
    }

    fun buildBoardMeetingSession(
        state: RunState,
        quarterNumber: Int = BoardAndReportsData.quarterForMonth(state.month),
    ): BoardMeetingSession {
        val report = buildQuarterlyReport(state, quarterNumber)
        val conf = report.investorConfidence
        val runway = state.runwayMonths()
        val investors = listOf(
            InvestorProfile(
                id = "inv_kareem",
                nameAr = "كريم الدسوقي",
                firmAr = "صندوق الواحة الجريء",
                focusAr = "يركّز على عمر السيولة وانضباط الحرق الشهري",
                confidence = (conf + if (runway >= 5) 6 else -8).coerceIn(10, 99),
                stanceNoteAr = if (runway >= 5) {
                    "عمر السيولة مطمئن، ونحن مستعدون لدعم التوسّع المنضبط."
                } else {
                    "عمر السيولة ضيّق؛ التفاوض يتطلّب شروطاً أكثر تحفّظاً."
                },
            ),
            InvestorProfile(
                id = "inv_rawan",
                nameAr = "روان العتيبي",
                firmAr = "شركة المدار للتمويل",
                focusAr = "تقيس ملاءمة السوق وسرعة نمو الإيراد",
                confidence = (conf + (state.productMarketFit - 30) / 4).coerceIn(10, 99),
                stanceNoteAr = if (state.productMarketFit >= 35) {
                    "تجاوب السوق واضح، مما يرفع جاذبية التقييم."
                } else {
                    "نحتاج إشارات أقوى لملاءمة السوق قبل مضاعفة التقييم."
                },
            ),
            InvestorProfile(
                id = "inv_mansour",
                nameAr = "منصور الحارثي",
                firmAr = "تحالف رواد الخليج",
                focusAr = "يقيّم استقرار البنية التقنية وسمعة القيادة",
                confidence = (conf - (state.techDebt - 30).coerceAtLeast(0) / 4 + (state.founder.reputation - 50) / 4).coerceIn(10, 99),
                stanceNoteAr = if (state.techDebt <= 38) {
                    "البنية الهندسية متماسكة وتمنحنا ثقة بالالتزام التنفيذي."
                } else {
                    "تراكم الدين التقني يضغط على التقييم النهائي للجولة."
                },
            ),
        )

        val chapterBase = when (state.chapter) {
            Chapter.GARAGE -> 18_000
            Chapter.VALLEY -> 26_000
            Chapter.OPEN_DESERT -> 34_000
            Chapter.LEGACY -> 44_000
        }
        val confidenceFactor = 0.8 + (conf / 200.0)
        val fairRaise = (((chapterBase * confidenceFactor).toInt()) / 500) * 500
        val fairDilution = (10 - ((conf - 50) / 14)).coerceIn(5, 11)
        val boldRaise = (((fairRaise * 1.35).toInt()) / 500) * 500
        val boldDilution = (fairDilution - 3).coerceIn(3, 7)

        var boldChance = conf - 10 + ((state.founder.reputation - 50) / 3)
        if (state.founderCustomization.trait == FounderTrait.NEGOTIATOR) boldChance += 12
        if (state.founderCustomization.trait == FounderTrait.FINANCIER) boldChance += 9
        if ("upgrade_executive_lounge" in state.officeCustomization.installedUpgrades) boldChance += 8

        val bridgeCash = (((fairRaise * 0.82).toInt()) / 500) * 500
        val bridgeBurnDelta = when (state.chapter) {
            Chapter.GARAGE -> 750
            Chapter.VALLEY -> 950
            Chapter.OPEN_DESERT -> 1_150
            Chapter.LEGACY -> 1_350
        }

        return BoardMeetingSession(
            quarterNumber = report.quarterNumber,
            report = report,
            investors = investors,
            recommendedRaiseCash = fairRaise,
            fairDilutionPercent = fairDilution,
            boldRaiseCash = boldRaise,
            boldDilutionPercent = boldDilution,
            boldSuccessChancePercent = boldChance.coerceIn(28, 92),
            bridgeCash = bridgeCash,
            bridgeMonthlyBurnDelta = bridgeBurnDelta,
        )
    }

    fun canUseEquityRound(state: RunState): Boolean =
        state.investorEquityPercent < BoardAndReportsData.MAX_INVESTOR_EQUITY_PERCENT

    fun canNegotiateQuarter(
        state: RunState,
        quarterNumber: Int = BoardAndReportsData.quarterForMonth(state.month),
    ): Boolean = !state.gameOver && quarterNumber !in state.completedBoardQuarters

    fun negotiateBoardProposal(
        state: RunState,
        stance: NegotiationStance,
        quarterNumber: Int = state.activeBoardMeeting?.quarterNumber ?: BoardAndReportsData.quarterForMonth(state.month),
    ): RunState {
        if (state.gameOver) return state
        if (quarterNumber in state.completedBoardQuarters) {
            return if (state.beat == LoopBeat.BOARD_MEETING) {
                proceedIntoNextMonthCore(state.copy(activeBoardMeeting = null))
            } else {
                state
            }
        }
        val session = if (state.activeBoardMeeting?.quarterNumber == quarterNumber) {
            state.activeBoardMeeting
        } else {
            buildBoardMeetingSession(state, quarterNumber)
        }

        if ((stance == NegotiationStance.FAIR_ROUND || stance == NegotiationStance.BOLD_VALUATION) &&
            !canUseEquityRound(state)
        ) {
            return state
        }

        val maxRoom = (BoardAndReportsData.MAX_INVESTOR_EQUITY_PERCENT - state.investorEquityPercent).coerceAtLeast(0)
        var nextRng = state.rngState
        var cashDelta = 0
        var dilutionDelta = 0
        var burnDelta = 0
        var repDelta = 0
        var mentalDelta = 0
        var moraleDelta = 0
        var outcomeAr = ""

        when (stance) {
            NegotiationStance.FAIR_ROUND -> {
                cashDelta = session.recommendedRaiseCash
                dilutionDelta = session.fairDilutionPercent.coerceAtMost(maxRoom)
                repDelta = 2
                outcomeAr = "وافق المجلس على ضخ ${TagAr.formatCurrencyAr(cashDelta)} مقابل ${TagAr.bidiIsolate("$dilutionDelta%")} من الحصص."
            }
            NegotiationStance.BOLD_VALUATION -> {
                val roll = Mulberry32.nextInt(nextRng, 100)
                nextRng = roll.nextState
                if (roll.value < session.boldSuccessChancePercent) {
                    cashDelta = session.boldRaiseCash
                    dilutionDelta = session.boldDilutionPercent.coerceAtMost(maxRoom)
                    repDelta = 4
                    mentalDelta = 3
                    outcomeAr = "نجح التفاوض القيادي! تم تأمين ${TagAr.formatCurrencyAr(cashDelta)} مقابل ${TagAr.bidiIsolate("$dilutionDelta%")} فقط."
                } else {
                    cashDelta = (session.recommendedRaiseCash / 3 / 500) * 500
                    dilutionDelta = 2.coerceAtMost(maxRoom)
                    repDelta = -2
                    mentalDelta = -3
                    outcomeAr = "تحفّظ المجلس على التقييم المرتفع واكتفى بتمويل محدود قدره ${TagAr.formatCurrencyAr(cashDelta)}."
                }
            }
            NegotiationStance.VENTURE_DEBT -> {
                cashDelta = session.bridgeCash
                burnDelta = session.bridgeMonthlyBurnDelta
                repDelta = 1
                outcomeAr = "تم توقيع تسهيل ائتماني بقيمة ${TagAr.formatCurrencyAr(cashDelta)} دون بيع حصص، مع زيادة ${TagAr.formatCurrencyAr(burnDelta)} في الحرق الشهري."
            }
            NegotiationStance.BOOTSTRAP_HOLD -> {
                repDelta = 3
                moraleDelta = 3
                outcomeAr = "احتفظت الشركة بكامل ملكيتها الحالية واعتمدت على تدفقها التشغيلي الذاتي."
            }
        }

        val finalizedReport = session.report.copy(
            endingCash = state.cash + cashDelta,
            negotiationCompleted = true,
            chosenStanceId = stance.id,
            capitalRaised = cashDelta,
            equityDilutedPercent = dilutionDelta,
            negotiationOutcomeAr = outcomeAr,
        )
        val updatedReports = (state.quarterlyReports.filterNot { it.quarterNumber == finalizedReport.quarterNumber } + finalizedReport)
            .sortedBy { it.quarterNumber }

        val updatedMarks = if (cashDelta >= 20_000) {
            (state.historyMarks + HistoryMark.FRAMED_MILESTONE).distinct()
        } else {
            state.historyMarks
        }

        val updatedState = state.copy(
            rngState = nextRng,
            cash = state.cash + cashDelta,
            monthlyBurn = (state.monthlyBurn + burnDelta).coerceAtLeast(3_000),
            investorEquityPercent = (state.investorEquityPercent + dilutionDelta).coerceIn(0, BoardAndReportsData.MAX_INVESTOR_EQUITY_PERCENT),
            founder = state.founder.copy(
                mental = (state.founder.mental + mentalDelta).coerceIn(0, 100),
                reputation = (state.founder.reputation + repDelta).coerceIn(0, 100),
            ),
            people = state.people.map { p ->
                if (p.isEmployee && moraleDelta != 0) {
                    p.copy(morale = (p.morale + moraleDelta).coerceIn(0, 100))
                } else {
                    p
                }
            },
            historyMarks = updatedMarks,
            quarterlyReports = updatedReports,
            completedBoardQuarters = (state.completedBoardQuarters + finalizedReport.quarterNumber).distinct().sorted(),
            activeBoardMeeting = null,
            marketLog = (state.marketLog + "المجلس (${BoardAndReportsData.quarterTitleAr(finalizedReport.quarterNumber)}): $outcomeAr").takeLast(24),
        )

        return if (state.beat == LoopBeat.BOARD_MEETING) {
            proceedIntoNextMonthCore(updatedState)
        } else {
            updatedState.copy(forecastLineAr = computeForecast(updatedState, updatedState.activeCard))
        }
    }

    data class TimelineChartPoint(
        val month: Int,
        val chapter: Chapter,
        val cash: Int,
        val revenue: Int,
        val burn: Int,
        val netProfit: Int,
        val pmf: Int,
        val techDebt: Int,
        val founderStability: Int,
        val isProjected: Boolean,
    )

    fun buildAnalyticsTimeline(state: RunState, projectTo60: Boolean): List<TimelineChartPoint> {
        val baseHistory = if (state.metricsHistory.isNotEmpty()) {
            state.metricsHistory.sortedBy { it.month }
        } else {
            listOf(
                MonthlyMetricPoint(
                    month = state.month.coerceAtLeast(1),
                    chapter = state.chapter,
                    cash = state.cash,
                    revenue = state.monthlyRevenue,
                    burn = state.monthlyBurn,
                    netProfit = state.monthlyRevenue - state.monthlyBurn,
                    pmf = state.productMarketFit,
                    techDebt = state.techDebt,
                    founderStability = state.founder.stability,
                    teamMorale = state.avgTeamMorale(),
                    rivalShare = state.rivals.firstOrNull()?.marketShare ?: 0,
                ),
            )
        }
        val recorded = baseHistory.map {
            TimelineChartPoint(
                month = it.month,
                chapter = it.chapter,
                cash = it.cash,
                revenue = it.revenue,
                burn = it.burn,
                netProfit = it.netProfit,
                pmf = it.pmf,
                techDebt = it.techDebt,
                founderStability = it.founderStability,
                isProjected = false,
            )
        }
        if (!projectTo60) return recorded
        val last = recorded.last()
        if (last.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS) return recorded

        val out = recorded.toMutableList()
        var projCash = last.cash
        var projPmf = last.pmf
        var projDebt = last.techDebt
        var projStab = last.founderStability
        val expansionBonus = StrategicMapData.totalMonthlyRevenueBonus(state.expandedLocationIds)
        val expansionBurn = StrategicMapData.totalMonthlyBurnCost(state.expandedLocationIds)
        val officeBurnReduction = CustomizationData.totalMonthlyBurnReduction(state.officeCustomization.installedUpgrades)
        val employeeCount = state.activeEmployees().size
        val salaries = state.activeEmployees().sumOf { it.salary }

        for (m in (last.month + 1)..BalanceConfig.FULL_CAMPAIGN_MONTHS) {
            val ch = when {
                m <= BalanceConfig.CHAPTER_1_MONTHS -> Chapter.GARAGE
                m <= BalanceConfig.CHAPTER_2_MONTHS -> Chapter.VALLEY
                m <= BalanceConfig.CHAPTER_3_MONTHS -> Chapter.OPEN_DESERT
                else -> Chapter.LEGACY
            }
            val rent = when (ch) {
                Chapter.GARAGE -> BalanceConfig.BASE_RENT_GARAGE
                Chapter.VALLEY -> BalanceConfig.BASE_RENT_VALLEY
                Chapter.OPEN_DESERT -> BalanceConfig.BASE_RENT_DESERT
                Chapter.LEGACY -> BalanceConfig.BASE_RENT_LEGACY
            }
            projPmf = (projPmf + 1).coerceIn(0, 88)
            projDebt = (projDebt + if (m % 3 == 0) 1 else 0).coerceIn(0, 75)
            projStab = (projStab - if (projDebt > 55) 1 else 0).coerceIn(25, 95)
            val rev = computeMonthlyRevenue(projPmf, projDebt, employeeCount) + expansionBonus
            val burn = (salaries + rent + BalanceConfig.FOUNDER_LIVING_DRAW + expansionBurn - officeBurnReduction).coerceAtLeast(3_000)
            val net = rev - burn
            projCash += net
            out += TimelineChartPoint(
                month = m,
                chapter = ch,
                cash = projCash,
                revenue = rev,
                burn = burn,
                netProfit = net,
                pmf = projPmf,
                techDebt = projDebt,
                founderStability = projStab,
                isProjected = true,
            )
        }
        return out
    }

    fun chapterEndMonth(chapter: Chapter): Int = chapter.endMonth

    fun nextChapterAfter(chapter: Chapter): Chapter? = when (chapter) {
        Chapter.GARAGE -> Chapter.VALLEY
        Chapter.VALLEY -> Chapter.OPEN_DESERT
        Chapter.OPEN_DESERT -> Chapter.LEGACY
        Chapter.LEGACY -> null
    }

    private fun advanceToNextMonth(state: RunState): RunState {
        val currentQuarter = BoardAndReportsData.quarterForMonth(state.month)
        if (state.month >= state.chapter.endMonth) {
            val sceneId = when (state.chapter) {
                Chapter.GARAGE -> "ending_chapter_1"
                Chapter.VALLEY -> "scene_c2_gate_out"
                Chapter.OPEN_DESERT -> "scene_c3_migration"
                Chapter.LEGACY -> "ending_campaign_legacy"
            }
            val finalQuarterReport = buildQuarterlyReport(state, currentQuarter)
            val updatedReports = (state.quarterlyReports.filterNot { it.quarterNumber == currentQuarter } + finalQuarterReport)
                .sortedBy { it.quarterNumber }
            return state.copy(
                beat = LoopBeat.CHAPTER_COMPLETE,
                lastCompletedChapter = state.chapter,
                seenSceneIds = (state.seenSceneIds + sceneId).distinct(),
                quarterlyReports = updatedReports,
                epilogueLinesAr = assembleEpilogue(state, null),
            )
        }
        if (state.month % 3 == 0 && currentQuarter !in state.completedBoardQuarters) {
            val session = buildBoardMeetingSession(state, currentQuarter)
            val updatedReports = (state.quarterlyReports.filterNot { it.quarterNumber == currentQuarter } + session.report)
                .sortedBy { it.quarterNumber }
            return state.copy(
                beat = LoopBeat.BOARD_MEETING,
                activeBoardMeeting = session,
                quarterlyReports = updatedReports,
            )
        }
        return proceedIntoNextMonthCore(state)
    }

    private fun proceedIntoNextMonthCore(state: RunState): RunState {
        val nextMonth = state.month + 1
        val matchingScene = CampaignChaptersData.allScenes.firstOrNull { scene ->
            scene.chapter == state.chapter &&
                nextMonth in scene.minMonth..scene.maxMonth &&
                (!scene.once || scene.id !in state.seenSceneIds) &&
                (scene.requiredFlag == null || scene.requiredFlag in state.flags) &&
                scene.cardId != null
        }
        val updated = state.copy(
            month = nextMonth,
            seenSceneIds = if (matchingScene != null) (state.seenSceneIds + matchingScene.id).distinct() else state.seenSceneIds,
        )
        val prepared = prepareMonthStart(updated)
        return maybeTriggerEconomicShock(prepared)
    }

    private fun maybeTriggerEconomicShock(state: RunState): RunState {
        if (state.month < 2 || state.gameOver) return state
        val roll = Mulberry32.nextUnit(state.rngState)
        val shouldTrigger = roll.value < 0.22 || (state.month == 3 && state.resolvedShockCount == 0)
        if (!shouldTrigger) {
            return state.copy(rngState = roll.nextState)
        }
        val pool = EconomicShocksData.allShocks.filter { it.id != state.lastShockId }.ifEmpty { EconomicShocksData.allShocks }
        val pick = Mulberry32.nextInt(roll.nextState, pool.size)
        val shock = pool[pick.value]
        return state.copy(
            rngState = pick.nextState,
            beat = LoopBeat.ECONOMIC_SHOCK,
            activeEconomicShock = shock,
        )
    }

    fun continueToNextChapter(state: RunState): RunState {
        val nextChapter = nextChapterAfter(state.chapter) ?: return state
        val nextMonth = nextChapter.startMonth
        val entrySnapshot = ChapterSnapshot(
            chapter = nextChapter,
            month = nextMonth,
            rngState = state.rngState,
            cash = state.cash,
            monthlyBurn = state.monthlyBurn,
            monthlyRevenue = state.monthlyRevenue,
            productMarketFit = state.productMarketFit,
            techDebt = state.techDebt,
            founder = state.founder,
            rivals = state.rivals,
            historyMarks = state.historyMarks,
            flags = state.flags,
            seenSceneIds = state.seenSceneIds,
            seenCardIds = state.seenCardIds,
            decisionLog = state.decisionLog,
            marketLog = state.marketLog,
            expandedLocationIds = state.expandedLocationIds,
            metricsHistory = state.metricsHistory,
            claimedMissionIds = state.claimedMissionIds,
            founderCustomization = state.founderCustomization,
            officeCustomization = state.officeCustomization,
            investorEquityPercent = state.investorEquityPercent,
            quarterlyReports = state.quarterlyReports,
            completedBoardQuarters = state.completedBoardQuarters,
        )
        val transitioned = state.copy(
            month = nextMonth,
            chapter = nextChapter,
            lastCompletedChapter = null,
            chapterSnapshot = entrySnapshot,
            cashEdgeMonths = 0,
            healthEdgeMonths = 0,
            mentalEdgeMonths = 0,
            teamEdgeMonths = 0,
            marketEdgeMonths = 0,
            activeEdgeRescue = null,
            activeEconomicShock = null,
            activeBoardMeeting = null,
            activeResult = null,
            activeReceipt = null,
            activeConversation = null,
            marketLog = (state.marketLog + "ترقية المقر تلقائياً: ${CustomizationData.chapterOfficeStageTitleAr(nextChapter)}.").takeLast(24),
        )
        return prepareMonthStart(transitioned)
    }

    fun retryChapterStart(state: RunState): RunState {
        val snap = state.chapterSnapshot
        if (snap != null && snap.chapter == state.chapter && snap.chapter != Chapter.GARAGE) {
            val restoredPeople = state.people.map { p ->
                p.copy(
                    morale = p.morale.coerceAtLeast(62),
                    memory = p.memory.copy(leftCompany = false, retryAcknowledged = true),
                )
            }
            val restored = state.copy(
                month = snap.month,
                chapter = snap.chapter,
                rngState = snap.rngState,
                cash = snap.cash.coerceAtLeast(55_000),
                monthlyBurn = snap.monthlyBurn,
                monthlyRevenue = snap.monthlyRevenue,
                productMarketFit = snap.productMarketFit.coerceAtLeast(22),
                techDebt = snap.techDebt.coerceAtMost(55),
                founder = snap.founder.copy(
                    health = snap.founder.health.coerceAtLeast(52),
                    mental = snap.founder.mental.coerceAtLeast(52),
                ),
                people = restoredPeople,
                rivals = snap.rivals,
                historyMarks = snap.historyMarks,
                flags = snap.flags,
                seenSceneIds = snap.seenSceneIds,
                seenCardIds = snap.seenCardIds,
                decisionLog = snap.decisionLog,
                marketLog = snap.marketLog,
                expandedLocationIds = snap.expandedLocationIds,
                metricsHistory = snap.metricsHistory,
                claimedMissionIds = snap.claimedMissionIds,
                founderCustomization = snap.founderCustomization,
                officeCustomization = snap.officeCustomization,
                investorEquityPercent = snap.investorEquityPercent,
                quarterlyReports = snap.quarterlyReports,
                completedBoardQuarters = snap.completedBoardQuarters,
                cashEdgeMonths = 0,
                healthEdgeMonths = 0,
                mentalEdgeMonths = 0,
                teamEdgeMonths = 0,
                marketEdgeMonths = 0,
                retryCount = state.retryCount + 1,
                gameOver = false,
                ending = null,
                endedMonth = null,
                postMortem = null,
                epilogueLinesAr = emptyList(),
                activeEdgeRescue = null,
                activeEconomicShock = null,
                activeBoardMeeting = null,
                activeResult = null,
                activeReceipt = null,
                activeConversation = null,
            )
            return prepareMonthStart(restored)
        }
        return createNewRun(
            seedCode = state.seedCode,
            loopMode = state.loopMode,
            retryCount = state.retryCount + 1,
            carriedPeople = state.people,
        )
    }

    /**
     * Assembles individualized epilogue from each character's MemoryRecord + ending + company summary (Section 8.6).
     */
    fun assembleEpilogue(state: RunState, failureEnding: FailureEnding?): List<String> {
        val lines = mutableListOf<String>()
        val companyLine = if (failureEnding == null) {
            "عبرت الشركة فصل ${state.chapter.titleAr} برصيد ${TagAr.formatCurrencyAr(state.cash)} وملاءمة سوق بلغت ${TagAr.bidiIsolate(state.productMarketFit.toString())} نقطة."
        } else {
            "تعثرت الشركة في الشهر ${TagAr.bidiIsolate(state.month.toString())} (${state.chapter.titleAr}) بسبب ${failureEnding.titleAr} بعد ${TagAr.bidiIsolate(state.decisionLog.size.toString())} قراراً موثقاً."
        }
        lines += companyLine

        state.people.forEach { person ->
            val mem = person.memory
            val personLine = when {
                mem.leftCompany -> "${person.nameAr}: غادر الشركة مسبقاً بسبب ${mem.leftReasonAr.ifBlank { "فقدان الثقة" }}."
                mem.unkeptPromises.isNotEmpty() ->
                    "${person.nameAr}: ما زال يذكر الوعود المؤجلة (${mem.unkeptPromises.first()})، وبقي موقفه عند ${TagAr.bidiIsolate(mem.stance.toString())} من أصل 100."
                mem.stance >= 75 ->
                    "${person.nameAr}: خرج من هذه المرحلة بثقة عالية (${TagAr.bidiIsolate(mem.stance.toString())}) واستعداد لمواصلة الرحلة."
                mem.stance <= 35 ->
                    "${person.nameAr}: تراجعت ثقته إلى ${TagAr.bidiIsolate(mem.stance.toString())} بفعل القرارات المتوترة خلال الفصل."
                else ->
                    "${person.nameAr}: بقي على مسافة حذرة (${TagAr.bidiIsolate(mem.stance.toString())}) يراقب خطوة الفصل التالي."
            }
            lines += personLine
        }
        return lines
    }

    fun buildShareCardText(state: RunState): String {
        val verdict = when {
            state.ending != null -> "النهاية: ${state.ending.titleAr}"
            state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS -> "الإنجاز: عبور الستين شهراً وإتمام الإرث"
            else -> "العبور: إتمام فصل ${state.chapter.titleAr}"
        }
        val turning = state.decisionLog.lastOrNull()?.chosenLabelAr ?: "بداية المسار"
        return buildString {
            appendLine("${TagAr.APP_TITLE} — ${TagAr.SHARE_CARD_TITLE}")
            appendLine(verdict)
            appendLine("المرحلة: ${state.chapter.titleAr} | ${TagAr.formatMonthAr(state.month)}")
            appendLine("السيولة: ${TagAr.formatCurrencyAr(state.cash)} | السوق: ${TagAr.bidiIsolate(state.productMarketFit.toString())} | ثبات المؤسس: ${TagAr.bidiIsolate(state.founder.stability.toString())}%")
            appendLine("محطة التحول: $turning")
            append("رمز البذرة: ${TagAr.bidiIsolate(state.seedCode)}")
        }
    }

    /**
     * Canonical SHA-256 hash over ending, month count, decision log, governing meters, and PRNG state (Section 10.5).
     */
    fun computeStateHash(state: RunState): String {
        val payload = buildString {
            append(state.schemaVersion).append('|')
            append(state.seedCode).append('|')
            append(state.rngState).append('|')
            append(state.month).append('|')
            append(state.chapter.name).append('|')
            append(state.cash).append('|')
            append(state.productMarketFit).append('|')
            append(state.techDebt).append('|')
            append(state.founder.health).append('|')
            append(state.founder.mental).append('|')
            append(state.founder.reputation).append('|')
            append(state.ending?.name ?: "ALIVE").append('|')
            state.decisionLog.forEach { entry ->
                append(entry.month).append(':').append(entry.cardId).append(':').append(entry.chosenOptionId).append(';')
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
