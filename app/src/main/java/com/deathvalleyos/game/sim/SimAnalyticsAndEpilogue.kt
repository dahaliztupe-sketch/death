package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr
import java.security.MessageDigest

internal object SimAnalyticsAndEpilogue {

    fun buildAnalyticsTimeline(state: RunState, projectTo60: Boolean): List<SimEngine.TimelineChartPoint> {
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
            SimEngine.TimelineChartPoint(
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
            val debtAndShockBurn = (state.ventureDebtBurnDelta + state.ongoingOperationalBurnDelta).coerceAtLeast(0)
            val rev = SimTickKernel.computeMonthlyRevenue(projPmf, projDebt, employeeCount) + expansionBonus
            val burn = (salaries + rent + BalanceConfig.FOUNDER_LIVING_DRAW + expansionBurn + debtAndShockBurn - officeBurnReduction).coerceAtLeast(3_000)
            val net = rev - burn
            projCash += net
            out += SimEngine.TimelineChartPoint(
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

    fun continueToNextChapter(state: RunState): RunState {
        val nextChapter = SimEngine.nextChapterAfter(state.chapter) ?: return state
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
            difficulty = state.difficulty,
            ventureDebtBurnDelta = state.ventureDebtBurnDelta,
            ongoingOperationalBurnDelta = state.ongoingOperationalBurnDelta,
            lastProductSprintMonth = state.lastProductSprintMonth,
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
        return SimTickKernel.prepareMonthStart(transitioned)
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
                difficulty = snap.difficulty,
                ventureDebtBurnDelta = snap.ventureDebtBurnDelta,
                ongoingOperationalBurnDelta = snap.ongoingOperationalBurnDelta,
                lastProductSprintMonth = snap.lastProductSprintMonth,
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
            return SimTickKernel.prepareMonthStart(restored)
        }
        return SimEngine.createNewRun(
            seedCode = state.seedCode,
            retryCount = state.retryCount + 1,
            carriedPeople = state.people,
            difficulty = state.difficulty,
            campaignMode = state.campaignMode,
        )
    }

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
            state.campaignMode == CampaignMode.ENDLESS_NOC -> "مركز العمليات اللانهائي: الموجة ${TagAr.bidiIsolate(state.endlessWave.toString())}"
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
