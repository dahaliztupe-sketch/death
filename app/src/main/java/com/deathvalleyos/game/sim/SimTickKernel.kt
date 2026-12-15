package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr

internal object SimTickKernel {

    fun prepareMonthStart(state: RunState): RunState {
        val (tickets, nextRng) = drawShiftTickets(
            chapter = state.chapter,
            month = state.month,
            resolvedIds = state.resolvedTicketIds,
            rngStart = state.rngState,
            campaignMode = state.campaignMode,
            endlessWave = state.endlessWave,
        )
        val generatedInShift = tickets.filter { ProceduralTicketGenerator.findOrNull(it.id) != null }
        val firstTicket = tickets.firstOrNull()
        val hqNodes = firstTicket?.let { DeviceFactory.buildHqNodesForTicket(it, state.techDebt) }.orEmpty()
        val firstDevice = firstTicket?.let { hqNodes[it.deviceHostname] ?: DeviceFactory.starterForTicket(it) }
        val slaTotal = firstTicket?.let { SimShiftKernel.computeEffectiveSlaSeconds(it, state) } ?: 1200
        val initialIncidents = firstTicket?.let { DeviceFactory.buildInitialIncidentsForTicket(it, state.techDebt) }.orEmpty()
        val upstreamHost = firstTicket?.let { SimSecurityEngine.upstreamHostFor(it, firstDevice) }.orEmpty()
        val cascadeActive = SimSecurityEngine.isUpstreamOutageActive(firstTicket, hqNodes)
        val shift = ShiftState(
            month = state.month,
            queueTicketIds = tickets.map { it.id },
            currentTicketIndex = 0,
            activeTicket = firstTicket,
            activeDevice = firstDevice,
            minutesUsedInTicket = 0,
            draftNote = ResolveNoteDraft(),
            completedGrades = emptyList(),
            shiftCompleted = false,
            currentDayInMonth = 1,
            totalDaysInMonth = tickets.size.coerceAtLeast(1),
            workdayMinute = 510,
            clockPaused = false,
            clockSpeed = 1,
            slaSecondsRemaining = slaTotal,
            slaTotalSeconds = slaTotal,
            dayEventsAr = SimShiftKernel.prepareDayEvents(state, 1, firstTicket),
            hqNodes = hqNodes,
            inspectedHostname = firstTicket?.deviceHostname.orEmpty(),
            incidentFeed = initialIncidents,
            activeTicketStageIndex = 0,
            stageCompletedFlags = emptyList(),
            cascadingOutageActive = cascadeActive,
            cascadingRootHostname = upstreamHost,
            generatedTickets = generatedInShift,
        )
        val updatedRooms = (state.unlockedRoomIds + defaultRoomForChapter(state.chapter)).distinct()
        val gearAutoBonus = ContractsAndGearData.totalMonthlyAutomationBonus(state.installedSecurityGearIds)
        val drafted = state.copy(
            rngState = nextRng,
            beat = LoopBeat.TICKET_QUEUE,
            activeShift = shift,
            activeTicketId = firstTicket?.id,
            unlockedRoomIds = updatedRooms,
            automationCredits = state.automationCredits + gearAutoBonus,
            activeInvestments = pickInvestments(state),
        )
        val liveReq = ContractsAndGearData.pickLiveTeamRequest(drafted)
        return drafted.copy(
            activeTeamRequest = liveReq,
            forecastLineAr = computeForecast(drafted, firstTicket),
        )
    }

    fun defaultRoomForChapter(chapter: Chapter): String = when (chapter) {
        Chapter.GARAGE -> "room_garage_bench"
        Chapter.VALLEY -> "room_valley_desk"
        Chapter.OPEN_DESERT -> "room_desert_ops"
        Chapter.LEGACY -> "room_legacy_noc"
    }

    private fun drawShiftTickets(
        chapter: Chapter,
        month: Int,
        resolvedIds: List<String>,
        rngStart: Long,
        campaignMode: CampaignMode = CampaignMode.STORY,
        endlessWave: Int = 0,
    ): Pair<List<SupportTicket>, Long> {
        if (campaignMode == CampaignMode.ENDLESS_NOC) {
            val wave = endlessWave.coerceAtLeast(1)
            val count = if (wave >= 3) 4 else 3
            return ProceduralTicketGenerator.generateBatch(
                chapter = chapter,
                month = month,
                wave = wave,
                count = count,
                rngStart = rngStart,
                prefix = "endless",
            )
        }

        val pool = TicketData.ticketsForChapter(chapter)
        val freshWindow = pool.filter { month in it.minMonth..it.maxMonth && it.id !in resolvedIds }
        val inWindow = pool.filter { month in it.minMonth..it.maxMonth }
        val candidatePool = mutableListOf<SupportTicket>().apply {
            addAll(freshWindow)
            inWindow.forEach { if (it !in this) add(it) }
            pool.forEach { if (it !in this) add(it) }
        }
        var rng = rngStart
        val remaining = candidatePool.toMutableList()
        val chosen = mutableListOf<SupportTicket>()
        // Prioritize freshWindow first; in Chapters 2..4 supplement shortages procedurally before recycling old tickets.
        val buckets = if (month >= 13) {
            listOf(freshWindow)
        } else {
            listOf(freshWindow, inWindow.filter { it !in freshWindow }, pool.filter { it !in inWindow })
        }
        for (bucket in buckets) {
            val local = bucket.filter { it in remaining }.toMutableList()
            while (chosen.size < 3 && local.isNotEmpty()) {
                val pick = Mulberry32.nextInt(rng, local.size)
                rng = pick.nextState
                val ticket = local.removeAt(pick.value)
                chosen += ticket
                remaining.remove(ticket)
            }
            if (chosen.size >= 3) break
        }
        if (chosen.size < 3) {
            val (generated, nextRng) = ProceduralTicketGenerator.generateBatch(
                chapter = chapter,
                month = month,
                wave = 0,
                count = 3 - chosen.size,
                rngStart = rng,
                prefix = "proc",
            )
            chosen += generated
            rng = nextRng
        }
        return chosen.take(3) to rng
    }

    fun pickCardForMonth(state: RunState): DilemmaCard {
        val month = state.month
        val chapterCards = CampaignChaptersData.cardsForChapter(state.chapter)
        val exact = chapterCards.firstOrNull {
            it.minMonth == month && it.maxMonth == month && it.id !in state.seenCardIds
        }
        if (exact != null) return exact

        val eligible = chapterCards.filter {
            month in it.minMonth..it.maxMonth && (!it.once || it.id !in state.seenCardIds)
        }
        if (eligible.isNotEmpty()) {
            val pick = Mulberry32.nextInt(state.rngState, eligible.size)
            return eligible[pick.value]
        }
        return chapterCards[(month - 1) % chapterCards.size]
    }

    private fun pickInvestments(state: RunState): List<InvestmentOption> {
        val pool = CampaignChaptersData.investmentsForChapter(state.chapter).filter { inv ->
            inv.hiresEmployeeId == null || state.people.none { it.id == inv.hiresEmployeeId && it.isEmployee && !it.memory.leftCompany }
        }
        val r = Mulberry32.nextInt(state.rngState, pool.size.coerceAtLeast(1))
        val rotated = pool.drop(r.value) + pool.take(r.value)
        return rotated.take(3)
    }

    fun computeForecast(state: RunState, ticket: SupportTicket? = state.activeShift?.activeTicket): String {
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
            ticket != null -> "${TagAr.FORECAST_PREFIX} وردية ${state.chapter.titleAr}: ${ticket.titleAr}"
            else -> "${TagAr.FORECAST_PREFIX} مراجعة الأداء الشهري."
        }
    }

    fun computeForecast(state: RunState, card: DilemmaCard?): String {
        val ticket = state.activeShift?.activeTicket
        if (ticket != null) return computeForecast(state, ticket)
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
        val newDebt = (state.techDebt + d.techDebt + BalanceConfig.TECH_DEBT_MONTHLY_DRIFT).coerceIn(0, 100)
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
        val securityGearBurn = ContractsAndGearData.totalMonthlyGearBurn(state.installedSecurityGearIds)
        val officeBurnReduction = CustomizationData.totalMonthlyBurnReduction(state.officeCustomization.installedUpgrades)
        val living = BalanceConfig.FOUNDER_LIVING_DRAW
        val debtAndShockBurn = (state.ventureDebtBurnDelta + state.ongoingOperationalBurnDelta).coerceAtLeast(0)
        val activeShift = state.activeShift
        // Automation runbook runs cut the month's operating burn the same way office upgrades do, so the
        // saving printed on the receipt is real money and monthlyBurn/netProfit stay in step with cash.
        val automationSavings = (activeShift?.automationRunsInShift ?: 0) * 900
        val totalBurn = (
            salaries + rent + living + expansionBurn + securityGearBurn + debtAndShockBurn - officeBurnReduction - automationSavings
            ).coerceAtLeast(3_000)

        val grades = activeShift?.completedGrades.orEmpty()
        val avgShiftScore = if (grades.isEmpty()) 0 else grades.sumOf { it.totalScore } / grades.size
        var contractRevenue = 0
        var contractPenaltyCash = 0
        val updatedContracts = state.activeContracts.mapNotNull { contract ->
            if (avgShiftScore >= contract.minAvgScore) {
                contractRevenue += contract.monthlyRevenue
            } else {
                contractPenaltyCash += contract.penaltyCash
            }
            val nextRem = contract.monthsRemaining - 1
            if (nextRem > 0) contract.copy(monthsRemaining = nextRem) else null
        }

        val revenue = computeMonthlyRevenue(state.productMarketFit, state.techDebt, state.activeEmployees().size) +
            expansionRevenue +
            contractRevenue
        val net = revenue - totalBurn - contractPenaltyCash
        val cashAfter = state.cash + net
        val slaTotalCount = grades.size
        val slaPassedCount = grades.count { !it.slaEscalated && it.timeScore >= 100 && !it.forbiddenTripped }
        val delegatedCount = activeShift?.delegatedRecords?.size ?: 0
        val slaEscalatedCount = activeShift?.slaBreachedTicketIds?.size ?: 0
        val slaPenaltyCash = slaEscalatedCount * 2_000
        val receipt = MonthReceipt(
            month = state.month,
            revenue = revenue,
            salaries = salaries,
            rent = rent,
            founderLiving = living,
            expansionRevenue = expansionRevenue,
            expansionBurn = expansionBurn,
            officeSavings = officeBurnReduction,
            debtAndShockBurn = debtAndShockBurn,
            netChange = net,
            cashAfter = cashAfter,
            chapter = state.chapter,
            crisisCashDelta = 0,
            helpdeskCashDelta = activeShift?.shiftTicketCashDelta ?: 0,
            slaPassedCount = slaPassedCount,
            slaTotalCount = slaTotalCount,
            daysWorked = activeShift?.totalDaysInMonth ?: 3,
            delegatedCount = delegatedCount,
            automationSavings = automationSavings,
            slaPenaltyCash = slaPenaltyCash,
            slaEscalatedCount = slaEscalatedCount,
            contractRevenue = contractRevenue,
            contractPenaltyCash = contractPenaltyCash,
            securityGearBurn = securityGearBurn,
        )
        val debtWear = if (state.techDebt >= 52) -2 else 0
        val pressureWear = if (
            state.techDebt >= BalanceConfig.MORALE_WEAR_DEBT_THRESHOLD ||
            state.founder.stability <= BalanceConfig.MORALE_WEAR_FOUNDER_THRESHOLD ||
            state.runwayMonths() <= BalanceConfig.MORALE_WEAR_RUNWAY_MONTHS
        ) {
            BalanceConfig.MORALE_WEAR_AMOUNT
        } else {
            0
        }
        val escalationWear = if (slaEscalatedCount > 0) {
            BalanceConfig.MORALE_WEAR_ESCALATION_AMOUNT * minOf(slaEscalatedCount, 2)
        } else {
            0
        }
        val moraleWear = pressureWear + escalationWear
        val updatedPeople = if (moraleWear != 0) {
            state.people.map { if (it.isEmployee) it.copy(morale = (it.morale + moraleWear).coerceIn(0, 100)) else it }
        } else state.people
        return state.copy(
            cash = cashAfter,
            monthlyBurn = totalBurn,
            monthlyRevenue = revenue,
            activeContracts = updatedContracts,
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
        val organicDrift = r.value - 2 - BalanceConfig.PMF_MONTHLY_DECAY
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
        val topShare = updatedRivals.maxOfOrNull { it.marketShare } ?: 0
        val rivalOverhang = if (state.chapter != Chapter.GARAGE && topShare >= 42) -1 else 0
        val pmfPressure = when {
            r.value < 35 && state.techDebt >= 45 -> -2 + rivalOverhang
            r.value < 35 -> -1 + rivalOverhang
            else -> rivalOverhang
        }
        return state.copy(
            rngState = r.nextState,
            rivals = updatedRivals,
            productMarketFit = (state.productMarketFit + pmfPressure).coerceIn(0, 100),
        )
    }

    fun tickGoals(state: RunState): RunState {
        val shippedInc = if (state.productMarketFit >= 28 && state.month % 2 == 0) 1 else 0
        val targetEnd = state.chapter.endMonth
        val targetPmf = when (state.chapter) {
            Chapter.GARAGE -> 32
            Chapter.VALLEY -> 44
            Chapter.OPEN_DESERT -> 54
            Chapter.LEGACY -> 64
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
            val isLate = nextState.chapter != Chapter.GARAGE
            val (line, delta) = when {
                p < BalanceConfig.WEIGHT_MARKET_CRISIS -> {
                    val pool = if (isLate) Chapter1Data.marketCrises + LateChaptersExpansionData.lateMarketCrises else Chapter1Data.marketCrises
                    val idx = Mulberry32.nextInt(nextState.rngState, pool.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    pool[idx.value]
                }
                p < BalanceConfig.WEIGHT_MARKET_CRISIS + BalanceConfig.WEIGHT_CASH_CRISIS -> {
                    val pool = if (isLate) Chapter1Data.cashCrises + LateChaptersExpansionData.lateCashCrises else Chapter1Data.cashCrises
                    val idx = Mulberry32.nextInt(nextState.rngState, pool.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    pool[idx.value]
                }
                p < BalanceConfig.WEIGHT_MARKET_CRISIS + BalanceConfig.WEIGHT_CASH_CRISIS + BalanceConfig.WEIGHT_TEAM_CRISIS -> {
                    val pool = if (isLate) Chapter1Data.teamCrises + LateChaptersExpansionData.lateTeamCrises else Chapter1Data.teamCrises
                    val idx = Mulberry32.nextInt(nextState.rngState, pool.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    pool[idx.value]
                }
                else -> {
                    val idx = Mulberry32.nextInt(nextState.rngState, Chapter1Data.founderCrises.size)
                    nextState = nextState.copy(rngState = idx.nextState)
                    Chapter1Data.founderCrises[idx.value]
                }
            }
            val crisisCash = delta.cash
            val cashAfterCrisis = nextState.cash + crisisCash
            val updatedReceipt = nextState.activeReceipt?.let { rec ->
                rec.copy(
                    crisisCashDelta = rec.crisisCashDelta + crisisCash,
                    netChange = rec.netChange + crisisCash,
                    cashAfter = cashAfterCrisis,
                )
            }
            nextState = nextState.copy(
                cash = cashAfterCrisis,
                activeReceipt = updatedReceipt,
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
        val minPmfFloor = BalanceConfig.minPmfBeforeObsolescence(state.chapter)
        val marketDanger = state.techDebt >= BalanceConfig.MAX_TECH_DEBT_BEFORE_COLLAPSE ||
            state.productMarketFit <= minPmfFloor
        val newMarketEdge = if (marketDanger) state.marketEdgeMonths + 1 else 0

        val cashHardFloor = if (state.chapter == Chapter.GARAGE) -16_000 else -22_000
        val failureEnding = when {
            state.founder.health <= 0 || newHealthEdge >= BalanceConfig.EDGE_WARNING_MONTHS -> FailureEnding.HEALTH_COLLAPSE
            state.founder.mental <= 0 || newMentalEdge >= BalanceConfig.EDGE_WARNING_MONTHS -> FailureEnding.MENTAL_COLLAPSE
            state.avgTeamMorale() <= 0 || newTeamEdge >= BalanceConfig.EDGE_WARNING_MONTHS -> FailureEnding.TEAM_REVOLT
            (state.techDebt >= 88 && state.productMarketFit <= minPmfFloor + 2) || newMarketEdge >= BalanceConfig.EDGE_WARNING_MONTHS ->
                FailureEnding.MARKET_OBSOLESCENCE
            (state.cash <= 0 && newCashEdge >= BalanceConfig.EDGE_WARNING_MONTHS) || state.cash <= cashHardFloor ->
                FailureEnding.CASH_DEPLETION
            else -> null
        }

        val updatedMetrics = updatedMetricsHistoryForCurrentMonth(state)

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
                epilogueLinesAr = SimAnalyticsAndEpilogue.assembleEpilogue(state, failureEnding),
            )
        }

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

    fun syncCurrentMonthMetricSnapshot(state: RunState): RunState {
        val updatedMetrics = updatedMetricsHistoryForCurrentMonth(state)
        val currentQuarter = BoardAndReportsData.quarterForMonth(state.month)
        val updatedReports = if (state.quarterlyReports.any { it.quarterNumber == currentQuarter }) {
            val refreshed = SimBoardroomFinance.buildQuarterlyReport(
                state.copy(metricsHistory = updatedMetrics),
                currentQuarter,
            )
            (state.quarterlyReports.filterNot { it.quarterNumber == currentQuarter } + refreshed)
                .sortedBy { it.quarterNumber }
        } else {
            state.quarterlyReports
        }
        return state.copy(
            metricsHistory = updatedMetrics,
            quarterlyReports = updatedReports,
        )
    }

    private fun updatedMetricsHistoryForCurrentMonth(state: RunState): List<MonthlyMetricPoint> {
        val rev = state.activeReceipt?.revenue ?: state.monthlyRevenue
        val point = MonthlyMetricPoint(
            month = state.month,
            chapter = state.chapter,
            cash = state.cash,
            revenue = rev,
            burn = state.monthlyBurn,
            netProfit = rev - state.monthlyBurn,
            pmf = state.productMarketFit,
            techDebt = state.techDebt,
            founderStability = state.founder.stability,
            teamMorale = state.avgTeamMorale(),
            rivalShare = state.rivals.firstOrNull()?.marketShare ?: 0,
        )
        return (state.metricsHistory.filterNot { it.month == state.month } + point)
            .sortedBy { it.month }
    }
}
