package com.deathvalleyos.game.sim

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MeterDelta(
    val cash: Int = 0,
    val pmf: Int = 0,
    val techDebt: Int = 0,
    val health: Int = 0,
    val mental: Int = 0,
    val reputation: Int = 0,
    val teamMorale: Int = 0,
)

@JsonClass(generateAdapter = true)
data class CardOption(
    val id: String,
    val labelAr: String,
    val effectSummaryAr: String,
    val delta: MeterDelta,
    val outcomeLineAr: String,
    val severity: Severity,
    val setsFlag: String? = null,
    val promiseToPersonId: String? = null,
    val promiseTitleAr: String? = null,
    val targetPersonId: String? = null,
    val stanceDelta: Int = 0,
    val addsMark: HistoryMark? = null,
)

@JsonClass(generateAdapter = true)
data class DilemmaCard(
    val id: String,
    val chapter: Chapter,
    val minMonth: Int,
    val maxMonth: Int,
    val speakerId: String,
    val titleAr: String,
    val bodyAr: String,
    val forecastTagAr: String,
    val optionA: CardOption,
    val optionB: CardOption,
    val once: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class MemoryRecord(
    val unkeptPromises: List<String> = emptyList(),
    val keptPromises: List<String> = emptyList(),
    val whatWasTaken: List<String> = emptyList(),
    val whatWasGiven: List<String> = emptyList(),
    val lastSpokenLineAr: String = "",
    val stance: Int = 50,
    val leftCompany: Boolean = false,
    val leftReasonAr: String = "",
    val retryAcknowledged: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class PersonRecord(
    val id: String,
    val nameAr: String,
    val roleAr: String,
    val isEmployee: Boolean,
    val salary: Int,
    val skill: Int,
    val morale: Int,
    val relationshipToFounder: Int,
    val memory: MemoryRecord = MemoryRecord(),
    val roleKind: SpecialistRole = SpecialistRole.NONE,
    val trainingLevel: Int = 1,
    val assignedRoomId: String = "zone_helpdesk",
    val xp: Int = 0,
    val fatigue: Int = 0,
    val restingForShift: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class ActiveClientContract(
    val contractId: String = "",
    val clientNameAr: String = "",
    val monthlyRevenue: Int = 0,
    val minAvgScore: Int = 70,
    val penaltyCash: Int = 0,
    val monthsRemaining: Int = 3,
    val totalMonths: Int = 3,
)

@JsonClass(generateAdapter = true)
data class TeamLiveRequest(
    val id: String = "",
    val personId: String = "",
    val personNameAr: String = "",
    val titleAr: String = "",
    val bodyAr: String = "",
    val optionALabelAr: String = "",
    val optionACashCost: Int = 0,
    val optionAFatigueDelta: Int = 0,
    val optionAMoraleDelta: Int = 0,
    val optionAXpBonus: Int = 0,
    val optionBLabelAr: String = "",
    val optionBCashCost: Int = 0,
    val optionBFatigueDelta: Int = 0,
    val optionBMoraleDelta: Int = 0,
    val optionBXpBonus: Int = 0,
)

@JsonClass(generateAdapter = true)
data class FounderState(
    val health: Int = BalanceConfig.FOUNDER_START_HEALTH,
    val mental: Int = BalanceConfig.FOUNDER_START_MENTAL,
    val reputation: Int = BalanceConfig.FOUNDER_START_REP,
    val burnoutScars: Int = 0,
) {
    val stability: Int get() = minOf(health, mental).coerceIn(0, 100)
}

@JsonClass(generateAdapter = true)
data class RivalRecord(
    val id: String,
    val nameAr: String,
    val companyNameAr: String,
    val aggression: Int,
    val marketShare: Int,
    val hostilityToPlayer: Int,
    val lastMoveAr: String,
)

@JsonClass(generateAdapter = true)
data class DecisionLogEntry(
    val month: Int,
    val cardId: String,
    val chosenOptionId: String,
    val chosenLabelAr: String,
    val alternativeLabelAr: String,
    val causeLineAr: String,
    val severity: Severity,
    val cashAfter: Int,
    val wasFreeText: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class MonthReceipt(
    val month: Int,
    val revenue: Int,
    val salaries: Int,
    val rent: Int,
    val founderLiving: Int,
    val expansionRevenue: Int = 0,
    val expansionBurn: Int = 0,
    val officeSavings: Int = 0,
    val debtAndShockBurn: Int = 0,
    val netChange: Int,
    val cashAfter: Int,
    val chapter: Chapter = Chapter.GARAGE,
    val crisisCashDelta: Int = 0,
    val helpdeskCashDelta: Int = 0,
    val slaPassedCount: Int = 0,
    val slaTotalCount: Int = 0,
    val daysWorked: Int = 3,
    val delegatedCount: Int = 0,
    val automationSavings: Int = 0,
    val slaPenaltyCash: Int = 0,
    val slaEscalatedCount: Int = 0,
    val contractRevenue: Int = 0,
    val contractPenaltyCash: Int = 0,
    val securityGearBurn: Int = 0,
)

@JsonClass(generateAdapter = true)
data class InvestmentOption(
    val id: String,
    val categoryAr: String,
    val titleAr: String,
    val costCash: Int,
    val effectWordsAr: String,
    val delta: MeterDelta,
    val hiresEmployeeId: String? = null,
    val addsMark: HistoryMark? = null,
)

@JsonClass(generateAdapter = true)
data class EdgeRescueCard(
    val meterNameAr: String,
    val threatRuleAr: String,
    val optionA: CardOption,
    val optionB: CardOption,
)

@JsonClass(generateAdapter = true)
data class ConversationChoice(
    val id: String,
    val lineAr: String,
    val costNoteAr: String,
    val replyAr: String,
    val stanceDelta: Int,
    val moraleDelta: Int = 0,
    val setsPromise: String? = null,
    val fulfillsPromise: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class ConversationExchange(
    val speakerLineAr: String,
    val choices: List<ConversationChoice>,
)

@JsonClass(generateAdapter = true)
data class ConversationBeat(
    val id: String,
    val personId: String,
    val personNameAr: String,
    val personRoleAr: String,
    val exchanges: List<ConversationExchange>,
    val skipCostNoteAr: String,
)

@JsonClass(generateAdapter = true)
data class LastResultSummary(
    val headlineNumberLabelAr: String,
    val numericDelta: Int,
    val causeLineAr: String,
    val humanSpeakerNameAr: String,
    val humanLineAr: String,
    val severity: Severity,
)

@JsonClass(generateAdapter = true)
data class PostMortemReport(
    val ending: FailureEnding,
    val month: Int,
    val summaryAr: String,
    val fatalCardId: String,
    val fatalChoiceLabelAr: String,
    val availableAlternativeLabelAr: String,
    val chapterStartSnapshotMonth: Int,
)

@JsonClass(generateAdapter = true)
data class StorySceneNode(
    val id: String,
    val chapter: Chapter,
    val minMonth: Int,
    val maxMonth: Int,
    val once: Boolean,
    val requiredFlag: String? = null,
    val minPmf: Int? = null,
    val maxCash: Int? = null,
    val peopleIds: List<String>,
    val titleAr: String,
    val lineAr: String,
    val exits: List<String>,
    val setsFlag: String? = null,
    val cardId: String? = null,
    val conversationId: String? = null,
)

@JsonClass(generateAdapter = true)
data class MonthlyMetricPoint(
    val month: Int,
    val chapter: Chapter,
    val cash: Int,
    val revenue: Int,
    val burn: Int,
    val netProfit: Int,
    val pmf: Int,
    val techDebt: Int,
    val founderStability: Int,
    val teamMorale: Int,
    val rivalShare: Int,
)

@JsonClass(generateAdapter = true)
data class ChapterSnapshot(
    val chapter: Chapter,
    val month: Int,
    val rngState: Long,
    val cash: Int,
    val monthlyBurn: Int,
    val monthlyRevenue: Int,
    val productMarketFit: Int,
    val techDebt: Int,
    val founder: FounderState,
    val rivals: List<RivalRecord>,
    val historyMarks: List<HistoryMark>,
    val flags: Set<String>,
    val seenSceneIds: List<String>,
    val seenCardIds: List<String>,
    val decisionLog: List<DecisionLogEntry>,
    val marketLog: List<String>,
    val expandedLocationIds: List<String> = listOf(StrategicMapData.STARTER_LOCATION_ID),
    val metricsHistory: List<MonthlyMetricPoint> = emptyList(),
    val claimedMissionIds: List<String> = emptyList(),
    val founderCustomization: FounderCustomization = FounderCustomization(),
    val officeCustomization: HqOfficeCustomization = HqOfficeCustomization(),
    val investorEquityPercent: Int = BoardAndReportsData.INITIAL_INVESTOR_EQUITY_PERCENT,
    val quarterlyReports: List<QuarterlyFinancialReport> = emptyList(),
    val completedBoardQuarters: List<Int> = emptyList(),
    val difficulty: CampaignDifficulty = CampaignDifficulty.STANDARD,
    val ventureDebtBurnDelta: Int = 0,
    val ongoingOperationalBurnDelta: Int = 0,
    val lastProductSprintMonth: Int = 0,
)

@JsonClass(generateAdapter = true)
data class ArchiveEntry(
    val id: String,
    val seedCode: String,
    val finalMonth: Int,
    val finalChapter: Chapter,
    val ending: FailureEnding? = null,
    val wonCampaign: Boolean = false,
    val finalCash: Int,
    val finalPmf: Int,
    val finalFounderStability: Int,
    val summaryAr: String,
    val fatalChoiceAr: String = "",
    val legacyScore: Int = 0,
    val founderNameAr: String = "القائد التنفيذي",
    val founderTitleAr: String = "المؤسِّس والمدير التنفيذي",
    val medalsEarned: List<String> = emptyList(),
    val expandedLocationsCount: Int = 1,
    val completedMissionsCount: Int = 0,
    val unlockedUpgradesCount: Int = 0,
    val averageGrade: Int = 0,
    val campaignMode: CampaignMode = CampaignMode.STORY,
    val endlessWaveReached: Int = 0,
)

@JsonClass(generateAdapter = true)
data class ArchiveStore(
    val schemaVersion: Int = BalanceConfig.SCHEMA_VERSION,
    val entries: List<ArchiveEntry> = emptyList(),
    val unlockedMedals: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class RunState(
    val schemaVersion: Int = BalanceConfig.SCHEMA_VERSION,
    val seedCode: String,
    val rngState: Long,
    val month: Int = 1,
    val chapter: Chapter = Chapter.GARAGE,
    val beat: LoopBeat = LoopBeat.TICKET_QUEUE,
    val cash: Int = BalanceConfig.STARTING_CASH,
    val monthlyBurn: Int = BalanceConfig.BASE_RENT_GARAGE + BalanceConfig.FOUNDER_LIVING_DRAW,
    val monthlyRevenue: Int = 0,
    val productMarketFit: Int = BalanceConfig.STARTING_PMF,
    val techDebt: Int = BalanceConfig.STARTING_TECH_DEBT,
    val founder: FounderState = FounderState(),
    val people: List<PersonRecord> = emptyList(),
    val rivals: List<RivalRecord> = emptyList(),
    val featuresShipped: Int = 0,
    val tasksInFlight: Int = 2,
    val seatsOpen: Int = 2,
    val goalsInPlay: List<String> = emptyList(),
    val marketLog: List<String> = emptyList(),
    val decisionLog: List<DecisionLogEntry> = emptyList(),
    val flags: Set<String> = emptySet(),
    val seenSceneIds: List<String> = emptyList(),
    val seenCardIds: List<String> = emptyList(),
    val historyMarks: List<HistoryMark> = emptyList(),
    val expandedLocationIds: List<String> = listOf(StrategicMapData.STARTER_LOCATION_ID),
    val metricsHistory: List<MonthlyMetricPoint> = emptyList(),
    val claimedMissionIds: List<String> = emptyList(),
    val founderCustomization: FounderCustomization = FounderCustomization(),
    val officeCustomization: HqOfficeCustomization = HqOfficeCustomization(),
    val investorEquityPercent: Int = BoardAndReportsData.INITIAL_INVESTOR_EQUITY_PERCENT,
    val quarterlyReports: List<QuarterlyFinancialReport> = emptyList(),
    val activeBoardMeeting: BoardMeetingSession? = null,
    val completedBoardQuarters: List<Int> = emptyList(),
    val cashEdgeMonths: Int = 0,
    val healthEdgeMonths: Int = 0,
    val mentalEdgeMonths: Int = 0,
    val teamEdgeMonths: Int = 0,
    val marketEdgeMonths: Int = 0,
    val retryCount: Int = 0,
    val lastCompletedChapter: Chapter? = null,
    val chapterSnapshot: ChapterSnapshot? = null,
    val forecastLineAr: String = "",
    val activeShift: ShiftState? = null,
    val activeTicketId: String? = null,
    val resolvedTicketIds: List<String> = emptyList(),
    val unlockedRoomIds: List<String> = emptyList(),
    val activeResult: LastResultSummary? = null,
    val activeConversation: ConversationBeat? = null,
    val conversationStepIndex: Int = 0,
    val activeReceipt: MonthReceipt? = null,
    val activeInvestments: List<InvestmentOption> = emptyList(),
    val activeEconomicShock: EconomicShockEvent? = null,
    val lastShockId: String? = null,
    val resolvedShockCount: Int = 0,
    val activeEdgeRescue: EdgeRescueCard? = null,
    val difficulty: CampaignDifficulty = CampaignDifficulty.STANDARD,
    val ventureDebtBurnDelta: Int = 0,
    val ongoingOperationalBurnDelta: Int = 0,
    val lastProductSprintMonth: Int = 0,
    val gameOver: Boolean = false,
    val ending: FailureEnding? = null,
    val endedMonth: Int? = null,
    val postMortem: PostMortemReport? = null,
    val epilogueLinesAr: List<String> = emptyList(),
    val walkthroughDismissed: Boolean = false,
    val completedWalkthroughSteps: List<String> = emptyList(),
    val automationCredits: Int = 0,
    val campaignMode: CampaignMode = CampaignMode.STORY,
    val endlessWave: Int = 0,
    val bestEndlessWave: Int = 0,
    val endlessUnlocked: Boolean = false,
    val activeContracts: List<ActiveClientContract> = emptyList(),
    val installedSecurityGearIds: List<String> = emptyList(),
    val activeTeamRequest: TeamLiveRequest? = null,
    val resolvedTeamRequestIds: List<String> = emptyList(),
) {
    /**
     * Runway in months is always computed from current cash & net burn, never stored twice.
     */
    fun runwayMonths(): Int {
        val netBurn = (monthlyBurn - monthlyRevenue)
        return if (netBurn <= 0) 99 else (cash / netBurn).coerceAtLeast(0)
    }

    fun activeEmployees(): List<PersonRecord> = people.filter { it.isEmployee && !it.memory.leftCompany }

    fun avgTeamMorale(): Int {
        val active = activeEmployees()
        return if (active.isEmpty()) 70 else active.sumOf { it.morale } / active.size
    }

    fun toWorldViewState(): WorldViewState {
        val runway = runwayMonths()
        val cashTier = when {
            runway <= BalanceConfig.DANGER_RUNWAY_MONTHS -> MeterTier.DANGER
            runway <= 5 -> MeterTier.WARNING
            else -> MeterTier.HEALTHY
        }
        val marketTier = when {
            techDebt > 68 || productMarketFit <= 10 -> MeterTier.DANGER
            techDebt > 44 || productMarketFit < 30 -> MeterTier.WARNING
            else -> MeterTier.HEALTHY
        }
        val stab = founder.stability
        val founderTier = when {
            stab <= BalanceConfig.DANGER_STAT_THRESHOLD -> MeterTier.DANGER
            stab <= 49 -> MeterTier.WARNING
            else -> MeterTier.HEALTHY
        }
        return WorldViewState(
            chapter = chapter,
            month = month,
            cashTier = cashTier,
            marketTier = marketTier,
            founderTier = founderTier,
            employeeCount = activeEmployees().size,
            historyMarks = historyMarks.distinct(),
            gameOver = gameOver,
            founderCustomization = founderCustomization,
            officeCustomization = officeCustomization,
        )
    }
}

data class WorldViewState(
    val chapter: Chapter,
    val month: Int,
    val cashTier: MeterTier,
    val marketTier: MeterTier,
    val founderTier: MeterTier,
    val employeeCount: Int,
    val historyMarks: List<HistoryMark>,
    val gameOver: Boolean,
    val founderCustomization: FounderCustomization = FounderCustomization(),
    val officeCustomization: HqOfficeCustomization = HqOfficeCustomization(),
)
