package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr

internal object SimBoardroomFinance {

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
        proceedNextMonth: (RunState) -> RunState,
    ): RunState {
        if (state.gameOver) return state
        if (quarterNumber in state.completedBoardQuarters) {
            return if (state.beat == LoopBeat.BOARD_MEETING) {
                proceedNextMonth(state.copy(activeBoardMeeting = null))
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

        val updatedState = SimTickKernel.syncCurrentMonthMetricSnapshot(
            state.copy(
                rngState = nextRng,
                cash = state.cash + cashDelta,
                monthlyBurn = (state.monthlyBurn + burnDelta).coerceAtLeast(3_000),
                ventureDebtBurnDelta = (state.ventureDebtBurnDelta + burnDelta).coerceAtLeast(0),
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
            ),
        )

        return if (state.beat == LoopBeat.BOARD_MEETING) {
            proceedNextMonth(updatedState)
        } else {
            updatedState.copy(forecastLineAr = SimTickKernel.computeForecast(updatedState, SimTickKernel.pickCardForMonth(updatedState)))
        }
    }
}
