package com.deathvalleyos.game

import com.deathvalleyos.game.i18n.RegisterRules
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.BoardAndReportsData
import com.deathvalleyos.game.sim.BoardVerdict
import com.deathvalleyos.game.sim.CampaignChaptersData
import com.deathvalleyos.game.sim.CampaignDifficulty
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.EconomicShocksData
import com.deathvalleyos.game.sim.FounderAccessory
import com.deathvalleyos.game.sim.FounderAttire
import com.deathvalleyos.game.sim.FounderAura
import com.deathvalleyos.game.sim.FounderSkinTone
import com.deathvalleyos.game.sim.FounderTrait
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.LateChaptersExpansionData
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.ProductSprintType
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.ShiftPolicyBot
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMapData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FourChapterAccountingAndAuditTest {

    @Test
    fun `full 60-month 4-chapter simulation maintains exact receipt, crisis, burn, and history accounting across all difficulties`() {
        CampaignDifficulty.entries.forEach { difficulty ->
            var state = SimEngine.createNewRun(
                seedCode = "AUDIT-60-${difficulty.id}",
                difficulty = difficulty,
            )
            // Verify initial RunState revenue/burn alignment at Month 1
            assertEquals(
                SimEngine.computeMonthlyRevenue(state.productMarketFit, state.techDebt, state.activeEmployees().size),
                state.monthlyRevenue,
            )
            assertEquals(state.cash, state.metricsHistory.last().cash)
            assertEquals(state.monthlyBurn, state.metricsHistory.last().burn)
            assertEquals(state.monthlyRevenue, state.metricsHistory.last().revenue)
            assertTrue(state.goalsInPlay.isNotEmpty())

            var completedMonths = 0
            val chaptersVisited = mutableSetOf<Chapter>()

            while (!state.gameOver && completedMonths < BalanceConfig.FULL_CAMPAIGN_MONTHS) {
                chaptersVisited += state.chapter

                when (state.beat) {
                    LoopBeat.ECONOMIC_SHOCK -> {
                        val shock = requireNotNull(state.activeEconomicShock)
                        val safest = shock.options.maxByOrNull { it.delta.cash + it.delta.pmf * 250 } ?: shock.options.first()
                        state = SimEngine.resolveEconomicShock(state, safest)
                    }
                    LoopBeat.TICKET_QUEUE,
                    LoopBeat.TICKET_OPEN,
                    LoopBeat.SOP_BINDER,
                    LoopBeat.DEVICE_CONSOLE,
                    LoopBeat.REMOTE_DESKTOP,
                    LoopBeat.ADUC_PANEL,
                    LoopBeat.EMPLOYEE_CHAT,
                    LoopBeat.FIREWALL_SIEM,
                    LoopBeat.RESOLVE_NOTE,
                    LoopBeat.TICKET_GRADE -> {
                        val beforeMonth = state.month
                        var current = state
                        var prePayrollCash = current.cash
                        while (!current.gameOver && current.beat != LoopBeat.RESULT_REVEALED) {
                            val remaining = (current.activeShift?.queueTicketIds?.size ?: 0) -
                                (current.activeShift?.completedGrades?.size ?: 0)
                            current = ShiftPolicyBot.resolveTicketToGrade(current, shouldPass = true)
                            if (remaining <= 1) {
                                prePayrollCash = current.cash
                            }
                            if (current.gameOver) break
                            current = SimEngine.advanceAfterTicketGrade(current)
                        }
                        val cashBeforeTick = prePayrollCash
                        state = current
                        if (state.gameOver) {
                            // Even on game-over month, receipt & metricsHistory must reconcile
                            val receipt = requireNotNull(state.activeReceipt)
                            assertEquals(beforeMonth, receipt.month)
                            assertEquals(state.cash, receipt.cashAfter)
                            assertEquals(state.cash, state.metricsHistory.last().cash)
                            break
                        }

                        val receipt = requireNotNull(state.activeReceipt)
                        assertEquals("Month mismatch in receipt for $difficulty", beforeMonth, receipt.month)
                        assertEquals("Chapter mismatch in receipt at m$beforeMonth", state.chapter, receipt.chapter)
                        val itemizedNet = receipt.revenue -
                            receipt.salaries -
                            receipt.rent -
                            receipt.founderLiving -
                            receipt.expansionBurn -
                            receipt.debtAndShockBurn +
                            receipt.officeSavings +
                            receipt.crisisCashDelta +
                            receipt.automationSavings
                        assertEquals(
                            "Itemized net mismatch at $difficulty m$beforeMonth",
                            receipt.netChange,
                            itemizedNet,
                        )
                        assertEquals(
                            "Closing cash mismatch with pre-payroll + netChange at $difficulty m$beforeMonth",
                            cashBeforeTick + receipt.netChange,
                            receipt.cashAfter,
                        )
                        assertEquals(
                            "Receipt cashAfter != RunState.cash at $difficulty m$beforeMonth",
                            state.cash,
                            receipt.cashAfter,
                        )
                        val latestPoint = state.metricsHistory.last()
                        assertEquals(beforeMonth, latestPoint.month)
                        assertEquals(state.cash, latestPoint.cash)
                        assertEquals(receipt.revenue, latestPoint.revenue)
                        assertEquals(state.monthlyBurn, latestPoint.burn)
                        assertEquals(receipt.revenue - state.monthlyBurn, latestPoint.netProfit)
                        completedMonths++
                    }
                    LoopBeat.RESULT_PAUSE, LoopBeat.RESULT_REVEALED -> {
                        state = SimEngine.proceedAfterResult(state)
                    }
                    LoopBeat.CONVERSATION -> {
                        val conv = requireNotNull(state.activeConversation)
                        val choice = conv.exchanges[state.conversationStepIndex].choices.first()
                        state = SimEngine.answerConversation(state, choice)
                    }
                    LoopBeat.RECEIPT -> {
                        state = SimEngine.stampReceipt(state)
                    }
                    LoopBeat.INVESTMENT -> {
                        val affordable = state.activeInvestments.firstOrNull { state.cash >= it.costCash + 15_000 }
                        state = SimEngine.chooseInvestment(state, affordable)
                        assertEquals(state.cash, state.metricsHistory.last().cash)
                    }
                    LoopBeat.EDGE_RESCUE -> {
                        val rescue = requireNotNull(state.activeEdgeRescue)
                        state = SimEngine.resolveEdgeRescue(state, rescue.optionA)
                    }
                    LoopBeat.BOARD_MEETING -> {
                        val session = requireNotNull(state.activeBoardMeeting)
                        val report = session.report
                        assertEquals(state.cash, report.endingCash)
                        val qMetrics = state.metricsHistory.filter { it.month in report.startMonth..report.endMonth }
                        assertEquals(qMetrics.sumOf { it.revenue }, report.totalRevenue)
                        assertEquals(qMetrics.sumOf { it.burn }, report.totalBurn)
                        assertEquals(report.totalRevenue - report.totalBurn, report.netProfit)

                        val stance = if (state.cash < 75_000 && SimEngine.canUseEquityRound(state)) {
                            NegotiationStance.FAIR_ROUND
                        } else {
                            NegotiationStance.BOOTSTRAP_HOLD
                        }
                        state = SimEngine.negotiateBoardProposal(state, stance, session.quarterNumber)
                    }
                    LoopBeat.CHAPTER_COMPLETE -> {
                        if (state.chapter == Chapter.LEGACY) break
                        state = SimEngine.continueToNextChapter(state)
                        assertEquals(state.chapter.startMonth, state.month)
                        assertEquals(state.cash, state.metricsHistory.last().cash)
                    }
                    LoopBeat.GAME_OVER -> break
                }
            }

            // Standard & Generous difficulties with balanced play must complete all 4 chapters cleanly
            if (difficulty != CampaignDifficulty.BOOTSTRAPPED_STRICT) {
                assertFalse("Unexpected gameOver in $difficulty at m${state.month}: ${state.ending}", state.gameOver)
                assertEquals(Chapter.values().toSet(), chaptersVisited)
                assertEquals(BalanceConfig.FULL_CAMPAIGN_MONTHS, state.month)
                assertEquals(BalanceConfig.FULL_CAMPAIGN_MONTHS, state.metricsHistory.size)
            } else {
                assertTrue("Expected at least Chapter 1+ progression", completedMonths >= 12)
            }
        }
    }

    @Test
    fun `venture debt and economic shock burn deltas persist across months and itemize cleanly in receipt`() {
        val base = SimEngine.createNewRun("BURN-ACC").copy(month = 3, cash = 80_000, productMarketFit = 35)
        val withDebt = SimEngine.negotiateBoardProposal(base, NegotiationStance.VENTURE_DEBT, 1)
        assertTrue("Expected ventureDebtBurnDelta > 0", withDebt.ventureDebtBurnDelta > 0)

        val afterDecision = ShiftPolicyBot.playMonthShift(withDebt, ShiftPolicyBot.TicketPolicy.ALL_PASS)
        val receipt = requireNotNull(afterDecision.activeReceipt)
        assertEquals(withDebt.ventureDebtBurnDelta + withDebt.ongoingOperationalBurnDelta, receipt.debtAndShockBurn)
        val computedNet = receipt.revenue -
            receipt.salaries -
            receipt.rent -
            receipt.founderLiving -
            receipt.expansionBurn -
            receipt.debtAndShockBurn +
            receipt.officeSavings +
            receipt.crisisCashDelta +
            receipt.automationSavings
        assertEquals(receipt.netChange, computedNet)
        assertEquals(afterDecision.cash, receipt.cashAfter)
    }

    @Test
    fun `post-action mutations sync metricsHistory snapshot, quarterly report, and difficulty starts`() {
        val generous = SimEngine.createNewRun("DIFF-GEN", difficulty = CampaignDifficulty.GENEROUS_SEED)
        val strict = SimEngine.createNewRun("DIFF-STR", difficulty = CampaignDifficulty.BOOTSTRAPPED_STRICT)
        assertTrue(generous.cash > strict.cash)
        assertTrue(generous.techDebt < strict.techDebt)

        // Ensure quarterly report updates immediately when post-action mutations occur in Month 3
        val qReady = generous.copy(cash = 90_000, techDebt = 25, month = 3)
        val withQuarterReport = qReady.copy(quarterlyReports = listOf(SimEngine.buildQuarterlyReport(qReady, 1)))
        val afterSprint = SimEngine.runProductSprint(withQuarterReport, ProductSprintType.REFACTOR_SPRINT)
        assertEquals(afterSprint.cash, afterSprint.metricsHistory.last().cash)
        assertEquals(afterSprint.techDebt, afterSprint.metricsHistory.last().techDebt)
        assertEquals(afterSprint.cash, afterSprint.quarterlyReports.first().endingCash)

        val afterUpgrade = SimEngine.installOfficeUpgrade(afterSprint, "upgrade_ergonomic_desks")
        assertEquals(afterUpgrade.cash, afterUpgrade.metricsHistory.last().cash)

        val afterCounter = SimEngine.executeRivalCounterMove(afterUpgrade, RivalCounterMoveType.CUSTOMER_RETENTION)
        assertEquals(afterCounter.cash, afterCounter.metricsHistory.last().cash)
        assertEquals(afterCounter.rivals.first().marketShare, afterCounter.metricsHistory.last().rivalShare)

        val afterLocation = SimEngine.expandToStrategicLocation(
            afterCounter.copy(month = 6, productMarketFit = 32, techDebt = 12, cash = 120_000),
            "loc_logistics_corridor",
        )
        assertEquals(afterLocation.cash, afterLocation.metricsHistory.last().cash)
    }

    @Test
    fun `promise fulfillment, chapter check-ins, and monthly product sprints enforce bounds and cooldowns`() {
        var run = SimEngine.createNewRun("TEAM-SPR").copy(cash = 70_000, techDebt = 30)
        run = run.copy(
            people = run.people.map {
                if (it.id == "tariq") {
                    it.copy(memory = it.memory.copy(unkeptPromises = listOf("تخصيص أسبوع لإصلاح البنية")))
                } else it
            },
        )
        assertTrue(SimEngine.canFulfillPromise(run, "tariq", "تخصيص أسبوع لإصلاح البنية"))
        val afterPromise = SimEngine.fulfillPromise(run, "tariq", "تخصيص أسبوع لإصلاح البنية")
        val updatedTariq = afterPromise.people.first { it.id == "tariq" }
        assertTrue("تخصيص أسبوع لإصلاح البنية" in updatedTariq.memory.keptPromises)
        assertFalse("تخصيص أسبوع لإصلاح البنية" in updatedTariq.memory.unkeptPromises)
        assertEquals(22, afterPromise.techDebt)

        assertFalse(SimEngine.canHoldTeamCheckIn(afterPromise, "salma"))
        assertTrue(SimEngine.canHoldTeamCheckIn(afterPromise, "tariq"))
        val afterCheckIn = SimEngine.holdTeamCheckIn(afterPromise, "tariq")
        assertTrue(SimEngine.hasHeldCheckInThisChapter(afterCheckIn, "tariq"))
        assertFalse(SimEngine.canHoldTeamCheckIn(afterCheckIn, "tariq"))

        assertTrue(SimEngine.canRunProductSprint(afterCheckIn, ProductSprintType.QA_HARDENING))
        val afterSprint = SimEngine.runProductSprint(afterCheckIn, ProductSprintType.QA_HARDENING)
        assertTrue(SimEngine.hasRunProductSprintThisMonth(afterSprint))
        assertFalse(SimEngine.canRunProductSprint(afterSprint, ProductSprintType.REFACTOR_SPRINT))
    }

    @Test
    fun `chapters 2 to 4 conversations, cards, and investments have distinct scaled content`() {
        val ch1Inv = CampaignChaptersData.investmentsForChapter(Chapter.GARAGE).map { it.id }.toSet()
        val ch2Inv = CampaignChaptersData.investmentsForChapter(Chapter.VALLEY).map { it.id }.toSet()
        val ch3Inv = CampaignChaptersData.investmentsForChapter(Chapter.OPEN_DESERT).map { it.id }.toSet()
        val ch4Inv = CampaignChaptersData.investmentsForChapter(Chapter.LEGACY).map { it.id }.toSet()
        assertNotEquals(ch1Inv, ch2Inv)
        assertNotEquals(ch2Inv, ch3Inv)
        assertNotEquals(ch3Inv, ch4Inv)

        val m46 = SimEngine.createNewRun("CH4-CONV").copy(
            month = 46,
            chapter = Chapter.LEGACY,
            beat = LoopBeat.RESULT_REVEALED,
        )
        val convBeat = SimEngine.proceedAfterResult(m46)
        assertEquals(LoopBeat.CONVERSATION, convBeat.beat)
        assertEquals("conv_legacy_kareem", convBeat.activeConversation?.id)
    }

    @Test
    fun `comprehensive Arabic register and western-digits audit passes across all chapters, setup, guide, and reports`() {
        val allText = mutableListOf<String>()
        CampaignChaptersData.allCards.forEach { card ->
            allText += listOf(
                card.titleAr,
                card.bodyAr,
                card.forecastTagAr,
                card.optionA.labelAr,
                card.optionA.effectSummaryAr,
                card.optionA.outcomeLineAr,
                card.optionB.labelAr,
                card.optionB.effectSummaryAr,
                card.optionB.outcomeLineAr,
            )
        }
        CampaignChaptersData.allScenes.forEach { scene ->
            allText += listOf(scene.titleAr, scene.lineAr)
        }
        CampaignChaptersData.allConversations.forEach { conv ->
            allText += conv.skipCostNoteAr
            conv.exchanges.forEach { ex ->
                allText += ex.speakerLineAr
                ex.choices.forEach { c ->
                    allText += listOf(c.lineAr, c.costNoteAr, c.replyAr)
                }
            }
        }
        (LateChaptersExpansionData.valleyInvestments + LateChaptersExpansionData.desertInvestments + LateChaptersExpansionData.legacyInvestments).forEach {
            allText += listOf(it.categoryAr, it.titleAr, it.effectWordsAr)
        }
        (LateChaptersExpansionData.lateMarketCrises + LateChaptersExpansionData.lateCashCrises + LateChaptersExpansionData.lateTeamCrises).forEach {
            allText += it.first
        }
        CampaignDifficulty.entries.forEach { allText += listOf(it.labelAr, it.summaryAr, it.postureBadgeAr) }
        ProductSprintType.entries.forEach { allText += listOf(it.titleAr, it.summaryAr) }
        BoardVerdict.entries.forEach { allText += it.labelAr }
        NegotiationStance.entries.forEach { allText += listOf(it.labelAr, it.descriptionAr) }
        EconomicShocksData.allShocks.forEach { shock ->
            allText += listOf(shock.category.labelAr, shock.titleAr, shock.descriptionAr, shock.urgencyNoteAr)
            shock.options.forEach { opt -> allText += listOf(opt.labelAr, opt.effectSummaryAr, opt.outcomeLineAr) }
        }
        StrategicMapData.locations.forEach { loc ->
            allText += listOf(loc.nameAr, loc.shortNameAr, loc.regionTypeAr, loc.strategicRoleAr, loc.expansionBenefitAr)
        }
        MissionsData.allMissions.forEach { m ->
            allText += listOf(m.titleAr, m.descriptionAr, m.reward.summaryAr)
        }
        CustomizationData.officeUpgrades.forEach { u ->
            allText += listOf(u.titleAr, u.descriptionAr, u.benefitAr)
        }
        HallOfFameData.allMedals.forEach { medal ->
            allText += listOf(medal.titleAr, medal.descriptionAr, medal.criteriaAr)
        }
        HallOfFameData.ranks.forEach { rank ->
            allText += listOf(rank.titleAr, rank.subtitleAr)
        }
        FounderSkinTone.entries.forEach { allText += it.labelAr }
        FounderAttire.entries.forEach { allText += it.labelAr }
        FounderAccessory.entries.forEach { allText += it.labelAr }
        FounderTrait.entries.forEach { allText += listOf(it.labelAr, it.benefitAr) }
        FounderAura.entries.forEach { allText += it.labelAr }
        OfficeTheme.entries.forEach { allText += it.labelAr }
        OfficeDecorStyle.entries.forEach { allText += listOf(it.labelAr, it.detailAr) }
        OfficeLightingPreset.entries.forEach { allText += it.labelAr }
        allText += SimEngine.buildShareCardText(SimEngine.createNewRun())

        // Audit every TagAr string property via reflection so none are missed
        TagAr::class.java.declaredFields
            .filter { it.type == String::class.java }
            .forEach { field ->
                field.isAccessible = true
                val value = field.get(TagAr) as? String
                if (value != null) allText += value
            }

        val easternDigitsRegex = Regex("[\u0660-\u0669\u06F0-\u06F9]")
        allText.forEach { line ->
            val violations = RegisterRules.auditText(line, isExpositionTagged = false)
            assertTrue("Arabic register violation in '$line': $violations", violations.isEmpty())
            assertFalse("Eastern Arabic numeral found in '$line'", easternDigitsRegex.containsMatchIn(line))
        }
    }
}
