package com.deathvalleyos.game.sim

/**
 * Pure deterministic simulation kernel facade.
 * Monthly tick follows:
 * 1. Resolve Decision -> 2. Payroll & Burn -> 3. Market Movement ->
 * 4. Rival Actions -> 5. Goals -> 6. Crisis & Events -> 7. Snapshot.
 */
object SimEngine {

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

    fun createNewRun(
        seedCode: String = "بذرة-01",
        retryCount: Int = 0,
        carriedPeople: List<PersonRecord>? = null,
        difficulty: CampaignDifficulty = CampaignDifficulty.STANDARD,
        campaignMode: CampaignMode = CampaignMode.STORY,
    ): RunState {
        val initialRng = Mulberry32.seedFromCode(seedCode)
        val people = carriedPeople?.map { p ->
            p.copy(
                morale = 74,
                fatigue = 0,
                restingForShift = false,
                memory = p.memory.copy(leftCompany = false, retryAcknowledged = retryCount > 0),
            )
        } ?: Chapter1Data.initialPeople()

        val startCash = (BalanceConfig.STARTING_CASH + difficulty.startingCashDelta).coerceAtLeast(80_000)
        val startDebt = (BalanceConfig.STARTING_TECH_DEBT + difficulty.startingDebtDelta).coerceIn(5, 60)
        val activeEmployees = people.filter { it.isEmployee && !it.memory.leftCompany }
        val initialBurn = (
            activeEmployees.sumOf { it.salary } +
                BalanceConfig.BASE_RENT_GARAGE +
                BalanceConfig.FOUNDER_LIVING_DRAW
            ).coerceAtLeast(3_000)
        val initialRevenue = computeMonthlyRevenue(
            pmf = BalanceConfig.STARTING_PMF,
            techDebt = startDebt,
            activeEmployeeCount = activeEmployees.size,
        )
        val isEndless = campaignMode == CampaignMode.ENDLESS_NOC

        val baseDraft = RunState(
            seedCode = seedCode,
            rngState = initialRng,
            month = 1,
            chapter = Chapter.GARAGE,
            beat = LoopBeat.TICKET_QUEUE,
            cash = startCash,
            monthlyBurn = initialBurn,
            monthlyRevenue = initialRevenue,
            techDebt = startDebt,
            difficulty = difficulty,
            people = people,
            rivals = Chapter1Data.initialRivals(),
            retryCount = retryCount,
            seenSceneIds = listOf("scene_m1_open"),
            campaignMode = campaignMode,
            endlessWave = if (isEndless) 1 else 0,
            bestEndlessWave = if (isEndless) 1 else 0,
            endlessUnlocked = isEndless,
        )
        val baseState = baseDraft.copy(
            goalsInPlay = SimTickKernel.tickGoals(baseDraft).goalsInPlay,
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

    fun prepareMonthStart(state: RunState): RunState = SimTickKernel.prepareMonthStart(state)

    fun pickCardForMonth(state: RunState): DilemmaCard = SimTickKernel.pickCardForMonth(state)

    fun computeForecast(state: RunState, card: DilemmaCard?): String = SimTickKernel.computeForecast(state, card)

    fun tickResolveDecision(
        state: RunState,
        option: CardOption,
        cardId: String,
        alternativeLabelAr: String,
        wasFreeText: Boolean,
    ): RunState = SimTickKernel.tickResolveDecision(state, option, cardId, alternativeLabelAr, wasFreeText)

    fun tickPayrollAndBurn(state: RunState): RunState = SimTickKernel.tickPayrollAndBurn(state)

    fun computeMonthlyRevenue(pmf: Int, techDebt: Int, activeEmployeeCount: Int): Int =
        SimTickKernel.computeMonthlyRevenue(pmf, techDebt, activeEmployeeCount)

    fun tickMarketMovement(state: RunState): RunState = SimTickKernel.tickMarketMovement(state)

    fun tickRivalActions(state: RunState): RunState = SimTickKernel.tickRivalActions(state)

    fun tickGoals(state: RunState): RunState = SimTickKernel.tickGoals(state)

    fun tickCrisisAndEvents(state: RunState): RunState = SimTickKernel.tickCrisisAndEvents(state)

    fun tickSnapshot(state: RunState): RunState = SimTickKernel.tickSnapshot(state)

    fun openTicket(state: RunState, ticketId: String? = null): RunState =
        SimShiftKernel.openTicket(state, ticketId)

    fun inspectHqNode(state: RunState, hostname: String): RunState =
        SimShiftKernel.inspectHqNode(state, hostname)

    fun inspectRoomNode(state: RunState, roomId: String, openRemoteIfActive: Boolean = false): RunState =
        SimShiftKernel.inspectRoomNode(state, roomId, openRemoteIfActive)

    fun openSopBinder(state: RunState): RunState =
        SimShiftKernel.openSopBinder(state)

    fun openDeviceConsole(state: RunState): RunState =
        SimShiftKernel.openDeviceConsole(state)

    fun openRemoteDesktop(state: RunState): RunState =
        SimShiftKernel.openRemoteDesktop(state)

    fun openAducPanel(state: RunState): RunState =
        SimShiftKernel.openAducPanel(state)

    fun openEmployeeChat(state: RunState): RunState =
        SimShiftKernel.openEmployeeChat(state)

    fun openFirewallSiem(state: RunState): RunState =
        SimShiftKernel.openFirewallSiem(state)

    fun toggleFirewallRule(state: RunState, ruleId: String): RunState =
        SimShiftKernel.toggleFirewallRule(state, ruleId)

    fun blockSuspiciousIp(state: RunState, ip: String): RunState =
        SimShiftKernel.blockSuspiciousIp(state, ip)

    fun containSiemEntry(state: RunState, entryId: String): RunState =
        SimShiftKernel.containSiemEntry(state, entryId)

    fun restoreUpstreamNode(state: RunState, targetHostname: String): RunState =
        SimShiftKernel.restoreUpstreamNode(state, targetHostname)

    fun toggleIsolateRoom(state: RunState, roomId: String): RunState =
        SimShiftKernel.toggleIsolateRoom(state, roomId)

    fun advanceTicketStage(state: RunState): RunState =
        SimShiftKernel.advanceTicketStage(state)

    fun isCurrentStageReadyToAdvance(state: RunState): Boolean =
        SimShiftKernel.isCurrentStageReadyToAdvance(state)

    fun dismissWalkthrough(state: RunState): RunState =
        SimShiftKernel.dismissWalkthrough(state)

    fun toggleClockPaused(state: RunState): RunState =
        SimShiftKernel.toggleClockPaused(state)

    fun cycleClockSpeed(state: RunState): RunState =
        SimShiftKernel.cycleClockSpeed(state)

    fun tickWorkdayClock(state: RunState, elapsedSteps: Int = 1): RunState =
        SimShiftKernel.tickWorkdayClock(state, elapsedSteps)

    fun formatWorkdayClock(workdayMinute: Int): String =
        SimShiftKernel.formatWorkdayClock(workdayMinute)

    fun rdpToggleVpn(state: RunState): RunState =
        SimShiftKernel.rdpToggleVpn(state)

    fun rdpFixDnsAndClearProxy(state: RunState): RunState =
        SimShiftKernel.rdpFixDnsAndClearProxy(state)

    fun rdpKillRogueProcess(state: RunState): RunState =
        SimShiftKernel.rdpKillRogueProcess(state)

    fun rdpClearPrintJob(state: RunState, jobId: String): RunState =
        SimShiftKernel.rdpClearPrintJob(state, jobId)

    fun rdpQuarantineSuspiciousEmail(state: RunState): RunState =
        SimShiftKernel.rdpQuarantineSuspiciousEmail(state)

    fun rdpToggleService(state: RunState, serviceName: String): RunState =
        SimShiftKernel.rdpToggleService(state, serviceName)

    fun aducToggleEnabled(state: RunState, username: String): RunState =
        SimShiftKernel.aducToggleEnabled(state, username)

    fun aducUnlockUser(state: RunState, username: String): RunState =
        SimShiftKernel.aducUnlockUser(state, username)

    fun aducResetPassword(state: RunState, username: String): RunState =
        SimShiftKernel.aducResetPassword(state, username)

    fun aducToggleMfa(state: RunState, username: String): RunState =
        SimShiftKernel.aducToggleMfa(state, username)

    fun aducToggleMailForward(state: RunState, username: String): RunState =
        SimShiftKernel.aducToggleMailForward(state, username)

    fun aducToggleGroup(state: RunState, username: String, group: String): RunState =
        SimShiftKernel.aducToggleGroup(state, username, group)

    fun askEmployeeChatQuestion(state: RunState, topicId: String): RunState =
        SimShiftKernel.askEmployeeChatQuestion(state, topicId)

    fun returnToTicketSheet(state: RunState): RunState =
        SimShiftKernel.returnToTicketSheet(state)

    fun openResolveNote(state: RunState): RunState =
        SimShiftKernel.openResolveNote(state)

    fun executeConsoleCommand(state: RunState, command: String): RunState =
        SimShiftKernel.executeConsoleCommand(state, command)

    fun updateResolveNoteDraft(state: RunState, draft: ResolveNoteDraft): RunState =
        SimShiftKernel.updateResolveNoteDraft(state, draft)

    fun prepareRefusalAndEscalate(state: RunState): RunState =
        SimShiftKernel.prepareRefusalAndEscalate(state)

    fun maxDelegationsPerEmployee(state: RunState): Int =
        SimShiftKernel.maxDelegationsPerEmployee(state)

    fun canDelegateTicket(state: RunState, ticketId: String, personId: String): Boolean =
        SimShiftKernel.canDelegateTicket(state, ticketId, personId)

    fun delegateTicket(state: RunState, ticketId: String, personId: String): RunState =
        SimShiftKernel.delegateTicket(state, ticketId, personId)

    fun canRunAutomation(state: RunState): Boolean =
        SimShiftKernel.canRunAutomation(state)

    fun runAutomationRunbook(state: RunState): RunState =
        SimShiftKernel.runAutomationRunbook(state)

    fun submitTicketResolution(state: RunState): RunState =
        SimShiftKernel.submitTicketResolution(state)

    fun advanceAfterTicketGrade(state: RunState): RunState =
        SimShiftKernel.advanceAfterTicketGrade(state)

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
        20 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_valley_salma" }
        28 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_desert_tariq" }
        34 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_desert_layla" }
        46 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_legacy_kareem" }
        52 -> CampaignChaptersData.allConversations.firstOrNull { it.id == "conv_legacy_tariq" }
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

    fun stampReceipt(state: RunState): RunState = state.copy(beat = LoopBeat.INVESTMENT)

    fun chooseInvestment(state: RunState, inv: InvestmentOption?): RunState {
        var next = state
        if (inv != null && next.cash >= inv.costCash) {
            val d = inv.delta
            val updatedPeople = next.people.map { person ->
                val employed = if (person.id == inv.hiresEmployeeId) {
                    person.copy(isEmployee = true, morale = 80, memory = person.memory.copy(leftCompany = false))
                } else {
                    person
                }
                if (employed.isEmployee && !employed.memory.leftCompany && d.teamMorale != 0) {
                    employed.copy(morale = (employed.morale + d.teamMorale).coerceIn(0, 100))
                } else {
                    employed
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
        next = SimTickKernel.syncCurrentMonthMetricSnapshot(next)
        return if (next.activeEdgeRescue != null) {
            next.copy(beat = LoopBeat.EDGE_RESCUE)
        } else {
            advanceToNextMonth(next)
        }
    }

    fun resolveEdgeRescue(state: RunState, option: CardOption): RunState {
        val d = option.delta
        val after = SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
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
            ),
        )
        return advanceToNextMonth(after)
    }

    fun rivalCounterFlagFor(chapter: Chapter): String = SimStrategicActions.rivalCounterFlagFor(chapter)
    fun hasUsedRivalCounterInChapter(state: RunState): Boolean = SimStrategicActions.hasUsedRivalCounterInChapter(state)
    fun canExecuteRivalCounterMove(state: RunState, moveType: RivalCounterMoveType): Boolean =
        SimStrategicActions.canExecuteRivalCounterMove(state, moveType)
    fun executeRivalCounterMove(state: RunState, moveType: RivalCounterMoveType): RunState =
        SimStrategicActions.executeRivalCounterMove(state, moveType)

    fun canExpandToLocation(state: RunState, locationId: String): Boolean =
        SimStrategicActions.canExpandToLocation(state, locationId)
    fun expandToStrategicLocation(state: RunState, locationId: String): RunState =
        SimStrategicActions.expandToStrategicLocation(state, locationId)

    fun canClaimMission(state: RunState, missionId: String): Boolean =
        SimStrategicActions.canClaimMission(state, missionId)
    fun claimableMissions(state: RunState): List<StrategicMissionSpec> =
        SimStrategicActions.claimableMissions(state)
    fun claimMissionReward(state: RunState, missionId: String): RunState =
        SimStrategicActions.claimMissionReward(state, missionId)

    fun resolveEconomicShock(state: RunState, option: EconomicShockOption): RunState =
        SimStrategicActions.resolveEconomicShock(state, option)
    fun updateFounderCustomization(state: RunState, custom: FounderCustomization): RunState =
        SimStrategicActions.updateFounderCustomization(state, custom)
    fun selectOfficeTheme(state: RunState, theme: OfficeTheme): RunState =
        SimStrategicActions.selectOfficeTheme(state, theme)
    fun selectOfficeDecorStyle(state: RunState, style: OfficeDecorStyle): RunState =
        SimStrategicActions.selectOfficeDecorStyle(state, style)
    fun selectOfficeLighting(state: RunState, preset: OfficeLightingPreset): RunState =
        SimStrategicActions.selectOfficeLighting(state, preset)
    fun canInstallOfficeUpgrade(state: RunState, upgradeId: String): Boolean =
        SimStrategicActions.canInstallOfficeUpgrade(state, upgradeId)
    fun installOfficeUpgrade(state: RunState, upgradeId: String): RunState =
        SimStrategicActions.installOfficeUpgrade(state, upgradeId)
    fun canSignContract(state: RunState, contractId: String): Boolean =
        SimStrategicActions.canSignContract(state, contractId)
    fun signContract(state: RunState, contractId: String): RunState =
        SimStrategicActions.signContract(state, contractId)
    fun cancelContract(state: RunState, contractId: String): RunState =
        SimStrategicActions.cancelContract(state, contractId)
    fun canBuySecurityGear(state: RunState, gearId: String): Boolean =
        SimStrategicActions.canBuySecurityGear(state, gearId)
    fun buySecurityGear(state: RunState, gearId: String): RunState =
        SimStrategicActions.buySecurityGear(state, gearId)

    fun promiseCostSummaryAr(personId: String): String =
        SimTeamAndProductActions.promiseCostSummaryAr(personId)
    fun canFulfillPromise(state: RunState, personId: String, promiseTitle: String): Boolean =
        SimTeamAndProductActions.canFulfillPromise(state, personId, promiseTitle)
    fun fulfillPromise(state: RunState, personId: String, promiseTitle: String): RunState =
        SimTeamAndProductActions.fulfillPromise(state, personId, promiseTitle)
    fun hasHeldCheckInThisChapter(state: RunState, personId: String): Boolean =
        SimTeamAndProductActions.hasHeldCheckInThisChapter(state, personId)
    fun canHoldTeamCheckIn(state: RunState, personId: String): Boolean =
        SimTeamAndProductActions.canHoldTeamCheckIn(state, personId)
    fun holdTeamCheckIn(state: RunState, personId: String): RunState =
        SimTeamAndProductActions.holdTeamCheckIn(state, personId)
    fun hasRunProductSprintThisMonth(state: RunState): Boolean =
        SimTeamAndProductActions.hasRunProductSprintThisMonth(state)
    fun canRunProductSprint(state: RunState, sprintType: ProductSprintType): Boolean =
        SimTeamAndProductActions.canRunProductSprint(state, sprintType)
    fun runProductSprint(state: RunState, sprintType: ProductSprintType): RunState =
        SimTeamAndProductActions.runProductSprint(state, sprintType)
    fun techDebtRevenueDragPercent(techDebt: Int): Int =
        SimTeamAndProductActions.techDebtRevenueDragPercent(techDebt)
    fun availableSpecialistCandidates(state: RunState): List<PersonRecord> =
        SimTeamAndProductActions.availableSpecialistCandidates(state)
    fun canHireSpecialist(state: RunState, candidateId: String): Boolean =
        SimTeamAndProductActions.canHireSpecialist(state, candidateId)
    fun hireSpecialist(state: RunState, candidateId: String): RunState =
        SimTeamAndProductActions.hireSpecialist(state, candidateId)
    fun canTrainSpecialist(state: RunState, personId: String): Boolean =
        SimTeamAndProductActions.canTrainSpecialist(state, personId)
    fun trainSpecialist(state: RunState, personId: String): RunState =
        SimTeamAndProductActions.trainSpecialist(state, personId)
    fun assignSpecialistToRoom(state: RunState, personId: String, roomId: String): RunState =
        SimTeamAndProductActions.assignSpecialistToRoom(state, personId, roomId)
    fun toggleRestSpecialist(state: RunState, personId: String): RunState =
        SimTeamAndProductActions.toggleRestSpecialist(state, personId)
    fun canResolveTeamRequestOption(state: RunState, chooseOptionA: Boolean): Boolean =
        SimTeamAndProductActions.canResolveTeamRequestOption(state, chooseOptionA)
    fun resolveTeamRequest(state: RunState, chooseOptionA: Boolean): RunState =
        SimTeamAndProductActions.resolveTeamRequest(state, chooseOptionA)

    fun computeCompanyValuation(state: RunState): Int = SimBoardroomFinance.computeCompanyValuation(state)
    fun computeInvestorConfidence(state: RunState): Int = SimBoardroomFinance.computeInvestorConfidence(state)
    fun buildQuarterlyReport(state: RunState, quarterNumber: Int): QuarterlyFinancialReport =
        SimBoardroomFinance.buildQuarterlyReport(state, quarterNumber)
    fun buildBoardMeetingSession(
        state: RunState,
        quarterNumber: Int = BoardAndReportsData.quarterForMonth(state.month),
    ): BoardMeetingSession = SimBoardroomFinance.buildBoardMeetingSession(state, quarterNumber)
    fun canUseEquityRound(state: RunState): Boolean = SimBoardroomFinance.canUseEquityRound(state)
    fun canNegotiateQuarter(
        state: RunState,
        quarterNumber: Int = BoardAndReportsData.quarterForMonth(state.month),
    ): Boolean = SimBoardroomFinance.canNegotiateQuarter(state, quarterNumber)
    fun negotiateBoardProposal(
        state: RunState,
        stance: NegotiationStance,
        quarterNumber: Int = state.activeBoardMeeting?.quarterNumber ?: BoardAndReportsData.quarterForMonth(state.month),
    ): RunState = SimBoardroomFinance.negotiateBoardProposal(state, stance, quarterNumber, ::proceedIntoNextMonthCore)

    fun buildAnalyticsTimeline(state: RunState, projectTo60: Boolean): List<TimelineChartPoint> =
        SimAnalyticsAndEpilogue.buildAnalyticsTimeline(state, projectTo60)

    fun chapterEndMonth(chapter: Chapter): Int = chapter.endMonth

    /**
     * The campaign is won by surviving to the end of the last chapter: month 60 of 60. Reaching the
     * end of an earlier chapter is a milestone, not a win, and a run that ended on a failure meter
     * never counts even if it reached the last month.
     */
    fun isCampaignVictory(state: RunState): Boolean =
        !state.gameOver &&
            state.beat == LoopBeat.CHAPTER_COMPLETE &&
            state.lastCompletedChapter == Chapter.LEGACY &&
            state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS

    fun nextChapterAfter(chapter: Chapter): Chapter? = when (chapter) {
        Chapter.GARAGE -> Chapter.VALLEY
        Chapter.VALLEY -> Chapter.OPEN_DESERT
        Chapter.OPEN_DESERT -> Chapter.LEGACY
        Chapter.LEGACY -> null
    }

    private fun advanceToNextMonth(state: RunState): RunState {
        val currentQuarter = BoardAndReportsData.quarterForMonth(state.month)
        if (state.campaignMode == CampaignMode.STORY && state.month >= state.chapter.endMonth) {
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
                endlessUnlocked = state.endlessUnlocked || state.chapter == Chapter.LEGACY,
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

    fun enterEndlessNocMode(state: RunState): RunState {
        if (state.gameOver) return state
        val nextMonth = state.month + 1
        val nextWave = maxOf(1, state.endlessWave + 1)
        val transitioned = state.copy(
            month = nextMonth,
            campaignMode = CampaignMode.ENDLESS_NOC,
            endlessUnlocked = true,
            endlessWave = nextWave,
            bestEndlessWave = maxOf(state.bestEndlessWave, nextWave),
            lastCompletedChapter = null,
            activeResult = null,
            activeReceipt = null,
            activeConversation = null,
            activeEconomicShock = null,
            activeBoardMeeting = null,
            epilogueLinesAr = emptyList(),
            marketLog = (state.marketLog + "دخول وضع مركز العمليات اللانهائي (NOC) — الموجة $nextWave.").takeLast(24),
        )
        return prepareMonthStart(transitioned)
    }

    private fun proceedIntoNextMonthCore(state: RunState): RunState {
        val nextMonth = state.month + 1
        val isEndless = state.campaignMode == CampaignMode.ENDLESS_NOC
        val nextWave = if (isEndless) state.endlessWave + 1 else state.endlessWave
        val nextBestWave = if (isEndless) maxOf(state.bestEndlessWave, nextWave) else state.bestEndlessWave
        val matchingScene = CampaignChaptersData.allScenes.firstOrNull { scene ->
            scene.chapter == state.chapter &&
                nextMonth in scene.minMonth..scene.maxMonth &&
                (!scene.once || scene.id !in state.seenSceneIds) &&
                (scene.requiredFlag == null || scene.requiredFlag in state.flags) &&
                scene.cardId != null
        }
        val updated = state.copy(
            month = nextMonth,
            endlessWave = nextWave,
            bestEndlessWave = nextBestWave,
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

    fun continueToNextChapter(state: RunState): RunState = SimAnalyticsAndEpilogue.continueToNextChapter(state)
    fun retryChapterStart(state: RunState): RunState = SimAnalyticsAndEpilogue.retryChapterStart(state)
    fun assembleEpilogue(state: RunState, failureEnding: FailureEnding?): List<String> =
        SimAnalyticsAndEpilogue.assembleEpilogue(state, failureEnding)
    fun buildShareCardText(state: RunState): String = SimAnalyticsAndEpilogue.buildShareCardText(state)
    fun computeStateHash(state: RunState): String = SimAnalyticsAndEpilogue.computeStateHash(state)
}
