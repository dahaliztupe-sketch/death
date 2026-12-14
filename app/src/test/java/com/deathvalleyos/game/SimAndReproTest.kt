package com.deathvalleyos.game

import com.deathvalleyos.game.i18n.RegisterRules
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArabicClassifier
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.BoardAndReportsData
import com.deathvalleyos.game.sim.BoardVerdict
import com.deathvalleyos.game.sim.CalibrationAndRepro
import com.deathvalleyos.game.sim.CampaignChaptersData
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.Chapter1Data
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.EconomicShockCategory
import com.deathvalleyos.game.sim.EconomicShocksData
import com.deathvalleyos.game.sim.FailureEnding
import com.deathvalleyos.game.sim.FounderAccessory
import com.deathvalleyos.game.sim.FounderAttire
import com.deathvalleyos.game.sim.FounderAura
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.FounderSkinTone
import com.deathvalleyos.game.sim.FounderTrait
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.HistoryMark
import com.deathvalleyos.game.sim.HonorMedalTier
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.Mulberry32
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.ShiftPolicyBot
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicMapData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimAndReproTest {

    @Test
    fun `reproducibility 12 seeds x 3 policies x 60 months produce identical hashes`() {
        val results = CalibrationAndRepro.runReproducibilityCheck()
        assertEquals(36, results.size)
        results.forEach { r ->
            assertTrue("Hash mismatch for ${r.seed} / ${r.policy}", r.identical)
            assertTrue(r.hashA.length == 64)
        }
        println("REPRO_OUTPUT: ${results.count { it.identical }}/${results.size} identical SHA-256 hashes (sample=${results.first().seed}/${results.first().policy}=${results.first().hashA.take(16)})")
    }

    @Test
    fun `mulberry32 produces identical sequence for identical seed`() {
        val s0 = Mulberry32.seedFromCode("CAIRO-2026")
        val a1 = Mulberry32.nextInt(s0, 100)
        val a2 = Mulberry32.nextInt(a1.nextState, 100)
        val b1 = Mulberry32.nextInt(s0, 100)
        val b2 = Mulberry32.nextInt(b1.nextState, 100)
        assertEquals(a1, b1)
        assertEquals(a2, b2)
    }

    @Test
    fun `individual 7 monthly tick phases execute purely`() {
        val start = SimEngine.createNewRun("TICK-UNIT")
        val card = SimEngine.pickCardForMonth(start)
        val s1 = SimEngine.tickResolveDecision(start, card.optionA, card.id, card.optionB.labelAr, false)
        val s2 = SimEngine.tickPayrollAndBurn(s1)
        val s3 = SimEngine.tickMarketMovement(s2)
        val s4 = SimEngine.tickRivalActions(s3)
        val s5 = SimEngine.tickGoals(s4)
        val s6 = SimEngine.tickCrisisAndEvents(s5)
        val s7 = SimEngine.tickSnapshot(s6)

        assertTrue(s2.activeReceipt != null)
        assertEquals(1, s1.decisionLog.size)
        assertTrue(s3.marketLog.isNotEmpty())
        assertTrue(s5.goalsInPlay.isNotEmpty())
        assertFalse(s7.gameOver)
    }

    @Test
    fun `calibration 400 games per policy produces non-zero survival and multi-axis failure distribution`() {
        val report = CalibrationAndRepro.runCalibrationCheck(gamesPerPolicy = 400, monthsLimit = 60)
        assertEquals(1200, report.totalGames)
        assertTrue("Expected >0 survived runs", report.survivedChapter > 0)
        assertTrue("Expected >0 market failures", report.marketFailures > 0)
        assertTrue("Expected >0 cash failures", report.cashFailures > 0)
        assertTrue("Expected >0 team failures", report.teamFailures > 0)
        assertTrue("Expected >0 founder failures", report.founderFailures > 0)
        val exploitSummary = CalibrationAndRepro.runExploitHunter(samples = 100)
        assertTrue(exploitSummary.startsWith("ExploitHunter"))
        println("CALIBRATION_OUTPUT: total=${report.totalGames}, market=${report.marketFailures}, cash=${report.cashFailures}, team=${report.teamFailures}, founder=${report.founderFailures}, survived=${report.survivedChapter}; $exploitSummary")
    }

    @Test
    fun `story graph has zero unreachable scenes or dead ends`() {
        val errors = CalibrationAndRepro.verifyStoryGraphReachability()
        assertTrue("Story graph errors: $errors", errors.isEmpty())
    }

    @Test
    fun `once scenes never fire twice across 50 seeded 60-month runs`() {
        for (i in 1..50) {
            val finalState = CalibrationAndRepro.simulateSinglePolicyRun(
                seed = "ONCE-$i",
                policy = CalibrationAndRepro.BotPolicy.ALL_PASS,
                monthsLimit = 60,
            )
            val distinctCount = finalState.seenSceneIds.distinct().size
            assertEquals("Duplicate scene fired on seed ONCE-$i", distinctCount, finalState.seenSceneIds.size)
        }
    }

    @Test
    fun `voice audit detects zero english or banned constructions across full 4-chapter copy`() {
        val allText = mutableListOf<String>()
        CampaignChaptersData.allCards.forEach { card ->
            allText += listOf(card.titleAr, card.bodyAr, card.forecastTagAr)
            allText += listOf(card.optionA.labelAr, card.optionA.effectSummaryAr, card.optionA.outcomeLineAr)
            allText += listOf(card.optionB.labelAr, card.optionB.effectSummaryAr, card.optionB.outcomeLineAr)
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
        allText += SimEngine.buildShareCardText(SimEngine.createNewRun())
        allText += listOf(
            TagAr.HUB_TITLE, TagAr.HUB_SUBTITLE, TagAr.MAP_VIEW_LABEL,
            TagAr.DEPT_DECISION, TagAr.DEPT_TREASURY, TagAr.DEPT_PRODUCT,
            TagAr.DEPT_TEAM, TagAr.DEPT_MARKET, TagAr.DEPT_TIMELINE,
            TagAr.DEPT_ARCHIVE, TagAr.DEPT_SETTINGS, TagAr.ACTION_OPEN_HUB,
            TagAr.ACTION_STEP_MONTH, TagAr.ACTION_TOGGLE_MAP,
            TagAr.ALERT_CONVERSATION_BADGE, TagAr.ALERT_EDGE_BADGE,
            TagAr.ALERT_PROMISE_PENDING, TagAr.ALERT_RIVAL_PRESSURE,
            TagAr.FOUNDER_MOOD_STEADY, TagAr.FOUNDER_MOOD_STRAINED, TagAr.FOUNDER_MOOD_CRITICAL,
            TagAr.MAP_PIN_HQ, TagAr.MAP_PIN_TREASURY, TagAr.MAP_PIN_RIVAL, TagAr.MAP_PIN_TEAM,
            TagAr.RIVAL_COUNTER_TITLE, TagAr.RIVAL_MOVE_RETENTION_LABEL, TagAr.RIVAL_MOVE_RETENTION_DESC,
            TagAr.RIVAL_MOVE_QUALITY_LABEL, TagAr.RIVAL_MOVE_QUALITY_DESC, TagAr.RIVAL_COUNTER_DONE_BADGE,
            TagAr.SETTINGS_SFX_DECISIONS, TagAr.SETTINGS_SFX_EVENTS, TagAr.SETTINGS_SFX_NOTIFICATIONS,
            TagAr.SETTINGS_SFX_PREVIEW_TITLE, TagAr.SETTINGS_SFX_PREVIEW_DECISION,
            TagAr.SETTINGS_SFX_PREVIEW_EVENT, TagAr.SETTINGS_SFX_PREVIEW_NOTIFICATION, TagAr.SETTINGS_SFX_MUTED_NOTE,
            TagAr.MAP_STRATEGIC_TITLE, TagAr.MAP_EXPANSION_FOOTPRINT, TagAr.MAP_EXPANSION_DETAIL_TITLE,
            TagAr.MAP_LOCATION_ACTIVE, TagAr.MAP_LOCATION_READY, TagAr.MAP_LOCATION_LOCKED,
            TagAr.MAP_COST_LABEL, TagAr.MAP_MONTHLY_REV_BONUS, TagAr.MAP_MONTHLY_BURN_COST,
            TagAr.MAP_REQUIREMENTS_LABEL, TagAr.MAP_EXPAND_CTA, TagAr.MAP_EXPANDED_BADGE,
            TagAr.COMPANY_EXPANSION_TITLE, TagAr.COMPANY_OPEN_MAP_CTA,
            TagAr.NAV_ANALYTICS, TagAr.NAV_MISSIONS,
            TagAr.ANALYTICS_TITLE, TagAr.ANALYTICS_SUBTITLE,
            TagAr.ANALYTICS_MODE_RESOURCES, TagAr.ANALYTICS_MODE_MARKET, TagAr.ANALYTICS_MODE_PROFIT_BARS,
            TagAr.ANALYTICS_HORIZON_RECORDED, TagAr.ANALYTICS_HORIZON_PROJECTED, TagAr.ANALYTICS_SCRUB_HINT,
            TagAr.ANALYTICS_KPI_TOTAL_REV, TagAr.ANALYTICS_KPI_NET_PROFIT, TagAr.ANALYTICS_KPI_PEAK_CASH, TagAr.ANALYTICS_KPI_MONTHS,
            TagAr.MISSIONS_TITLE, TagAr.MISSIONS_SUBTITLE,
            TagAr.MISSIONS_FILTER_ALL, TagAr.MISSIONS_FILTER_MONTHLY, TagAr.MISSIONS_FILTER_ANNUAL,
            TagAr.MISSIONS_STATUS_READY, TagAr.MISSIONS_STATUS_IN_PROGRESS, TagAr.MISSIONS_STATUS_CLAIMED,
            TagAr.MISSIONS_CLAIM_CTA, TagAr.MISSIONS_CLAIMED_BADGE,
            TagAr.COMPANY_OPEN_ANALYTICS_CTA, TagAr.COMPANY_OPEN_MISSIONS_CTA,
            TagAr.ECONOMIC_SHOCK_BADGE, TagAr.ECONOMIC_SHOCK_TIMER_PREFIX, TagAr.ECONOMIC_SHOCK_REDUCED_TIMER,
            TagAr.NAV_HQ_STUDIO, TagAr.HQ_STUDIO_TITLE, TagAr.HQ_STUDIO_SUBTITLE,
            TagAr.FOUNDER_CUSTOM_TITLE, TagAr.FOUNDER_NAME_LABEL, TagAr.FOUNDER_NAME_PLACEHOLDER,
            TagAr.FOUNDER_TRAIT_LABEL, TagAr.HQ_OFFICE_EVOLUTION_TITLE, TagAr.HQ_OFFICE_THEME_LABEL,
            TagAr.HQ_UPGRADES_TITLE, TagAr.HQ_UPGRADE_INSTALL_CTA, TagAr.HQ_UPGRADE_INSTALLED_BADGE,
            TagAr.HQ_UPGRADE_LOCKED_PREFIX, TagAr.COMPANY_OPEN_HQ_STUDIO_CTA,
            TagAr.NAV_BOARDROOM, TagAr.BOARDROOM_TITLE, TagAr.BOARDROOM_SUBTITLE,
            TagAr.BOARD_MEETING_BADGE, TagAr.BOARD_REPORT_TITLE, TagAr.BOARD_VALUATION_LABEL,
            TagAr.BOARD_CONFIDENCE_LABEL, TagAr.BOARD_EQUITY_FOUNDER_LABEL, TagAr.BOARD_EQUITY_INVESTORS_LABEL,
            TagAr.BOARD_NEGOTIATION_TITLE, TagAr.BOARD_SETTLED_BADGE, TagAr.BOARD_EQUITY_CAP_NOTE,
            TagAr.COMPANY_OPEN_BOARDROOM_CTA, TagAr.CINEMATIC_FATEFUL_TITLE,
            TagAr.CINEMATIC_MILESTONE_TITLE, TagAr.CINEMATIC_BOARD_RAISE_TITLE, TagAr.CINEMATIC_SHOCK_CLEARED_TITLE,
            TagAr.CINEMATIC_CRISIS_AVERTED_TITLE, TagAr.CINEMATIC_LEGACY_VICTORY_TITLE,
            TagAr.HQ_DECOR_STYLE_LABEL, TagAr.HQ_LIGHTING_PRESET_LABEL, TagAr.HQ_LIGHTING_PROFILE_PREFIX,
            TagAr.NAV_HALL_OF_FAME, TagAr.HALL_OF_FAME_TITLE, TagAr.HALL_OF_FAME_SUBTITLE,
            TagAr.HALL_OF_FAME_CUMULATIVE_LABEL, TagAr.HALL_OF_FAME_CURRENT_RUN_LABEL,
            TagAr.HALL_OF_FAME_VICTORIES_LABEL, TagAr.HALL_OF_FAME_BEST_SCORE_LABEL,
            TagAr.HALL_OF_FAME_PEAK_CASH_LABEL, TagAr.HALL_OF_FAME_MEDALS_TITLE,
            TagAr.HALL_OF_FAME_MEDAL_UNLOCKED, TagAr.HALL_OF_FAME_MEDAL_LOCKED,
            TagAr.HALL_OF_FAME_LEDGER_TITLE, TagAr.HALL_OF_FAME_EMPTY_LEDGER,
            TagAr.COMPANY_OPEN_HALL_OF_FAME_CTA, TagAr.EPILOGUE_OPEN_HALL_OF_FAME_CTA,
        )
        BoardVerdict.entries.forEach { allText += it.labelAr }
        NegotiationStance.entries.forEach { allText += listOf(it.labelAr, it.descriptionAr) }
        val sampleBoard = SimEngine.buildBoardMeetingSession(SimEngine.createNewRun("AUDIT-BOARD"))
        allText += sampleBoard.report.boardSummaryAr
        sampleBoard.investors.forEach { inv ->
            allText += listOf(inv.nameAr, inv.firmAr, inv.focusAr, inv.stanceNoteAr)
        }
        EconomicShocksData.allShocks.forEach { shock ->
            allText += listOf(shock.category.labelAr, shock.titleAr, shock.descriptionAr, shock.urgencyNoteAr)
            shock.options.forEach { opt ->
                allText += listOf(opt.labelAr, opt.effectSummaryAr, opt.outcomeLineAr)
            }
        }
        FounderSkinTone.entries.forEach { allText += it.labelAr }
        FounderAttire.entries.forEach { allText += it.labelAr }
        FounderAccessory.entries.forEach { allText += it.labelAr }
        FounderAura.entries.forEach { allText += it.labelAr }
        FounderTrait.entries.forEach { allText += listOf(it.labelAr, it.benefitAr) }
        OfficeTheme.entries.forEach { allText += it.labelAr }
        OfficeDecorStyle.entries.forEach { allText += listOf(it.labelAr, it.detailAr) }
        OfficeLightingPreset.entries.forEach { allText += it.labelAr }
        allText += CustomizationData.titlePresetsAr
        Chapter.entries.forEach { ch ->
            allText += listOf(CustomizationData.chapterOfficeStageTitleAr(ch), CustomizationData.chapterOfficeDescriptionAr(ch))
            OfficeLightingPreset.entries.forEach { preset ->
                val lp = CustomizationData.lightingProfileFor(ch, preset)
                allText += listOf(lp.titleAr, lp.atmosphereDescAr)
            }
        }
        CustomizationData.officeUpgrades.forEach { u ->
            allText += listOf(u.titleAr, u.descriptionAr, u.benefitAr)
        }
        HonorMedalTier.entries.forEach { allText += it.labelAr }
        HallOfFameData.ranks.forEach { allText += listOf(it.titleAr, it.subtitleAr) }
        HallOfFameData.allMedals.forEach { m ->
            allText += listOf(m.titleAr, m.descriptionAr, m.criteriaAr)
        }
        val probeState = SimEngine.createNewRun("AUDIT-MISSIONS")
        MissionsData.allMissions.forEach { spec ->
            allText += listOf(
                spec.cadence.labelAr,
                spec.titleAr,
                spec.descriptionAr,
                spec.periodLabelAr,
                spec.reward.summaryAr,
                MissionsData.progressLabelAr(probeState, spec),
            )
        }
        StrategicMapData.locations.forEach { loc ->
            allText += listOf(
                loc.nameAr,
                loc.shortNameAr,
                loc.regionTypeAr,
                loc.strategicRoleAr,
                loc.expansionBenefitAr,
                StrategicMapData.formatImmediateImpactAr(loc),
            )
        }
        val violations = allText.flatMap { RegisterRules.auditText(it) }
        assertTrue("Voice audit violations: $violations", violations.isEmpty())
    }

    @Test
    fun `arabic classifier routes free text deterministically to bounded outcomes`() {
        val state = SimEngine.createNewRun("CLS-1")
        val cost = ArabicClassifier.classify("سنقوم بتقليص المصروفات وحماية السيولة", state)
        val tech = ArabicClassifier.classify("إصلاح الأعطال وتنظيف الدين التقني في الخادم", state)
        assertEquals(ArabicClassifier.IntentBucket.COST_CUT, cost.bucket)
        assertEquals(ArabicClassifier.IntentBucket.PRODUCT_PUSH, tech.bucket)
    }

    @Test
    fun `loop mode flag supports both card_first and free_text_first over full 12 month chapter`() {
        val cardFirstRun = CalibrationAndRepro.simulateSinglePolicyRun("LOOP-A", CalibrationAndRepro.BotPolicy.MIXED, 12)
        assertTrue(cardFirstRun.decisionLog.size >= 3)

        var freeTextState = SimEngine.createNewRun("LOOP-B", loopMode = LoopMode.FREE_TEXT_FIRST)
        assertEquals(LoopMode.FREE_TEXT_FIRST, freeTextState.loopMode)
        freeTextState = ShiftPolicyBot.playMonthShift(freeTextState, ShiftPolicyBot.TicketPolicy.ALL_PASS)
        assertEquals(3, freeTextState.decisionLog.size)
        assertEquals(LoopBeat.RESULT_REVEALED, freeTextState.beat)
    }

    @Test
    fun `two runs with different choices produce individualized epilogues`() {
        val runA = CalibrationAndRepro.simulateSinglePolicyRun("EPI-1", CalibrationAndRepro.BotPolicy.ALL_PASS, 12)
        val runB = CalibrationAndRepro.simulateSinglePolicyRun("EPI-1", CalibrationAndRepro.BotPolicy.ALL_FAIL, 12)
        val epiA = SimEngine.assembleEpilogue(runA, runA.ending)
        val epiB = SimEngine.assembleEpilogue(runB, runB.ending)
        assertNotEquals(epiA, epiB)
    }

    @Test
    fun `tagAr formats western digits and isolates currency properly`() {
        val money = TagAr.formatCurrencyAr(120000)
        assertTrue(money.contains("120,000"))
        assertTrue(money.contains("وحدة"))
    }

    @Test
    fun `chapter progression and snapshot retry preserve continuity in chapters 2 to 4`() {
        val endCh1 = SimEngine.createNewRun("CH2-TEST").copy(
            month = BalanceConfig.CHAPTER_1_MONTHS,
            chapter = Chapter.GARAGE,
            beat = LoopBeat.CHAPTER_COMPLETE,
            cash = 90_000,
        )
        val enteredValley = SimEngine.continueToNextChapter(endCh1)
        assertEquals(Chapter.VALLEY, enteredValley.chapter)
        assertEquals(13, enteredValley.month)
        assertEquals(LoopBeat.TICKET_QUEUE, enteredValley.beat)
        assertEquals(Chapter.VALLEY, enteredValley.chapterSnapshot?.chapter)

        val crashedInValley = enteredValley.copy(
            month = 18,
            gameOver = true,
            ending = FailureEnding.MARKET_OBSOLESCENCE,
            beat = LoopBeat.GAME_OVER,
            cash = 10_000,
        )
        val retried = SimEngine.retryChapterStart(crashedInValley)
        assertEquals(Chapter.VALLEY, retried.chapter)
        assertEquals(13, retried.month)
        assertFalse(retried.gameOver)
        assertTrue(retried.people.all { it.memory.retryAcknowledged })
    }

    @Test
    fun `rival counter moves are deterministic, resource-guarded, and limited to once per chapter`() {
        val baseA = SimEngine.createNewRun("RIVAL-DET").copy(cash = 50_000)
        val baseB = SimEngine.createNewRun("RIVAL-DET").copy(cash = 50_000)

        assertTrue(SimEngine.canExecuteRivalCounterMove(baseA, RivalCounterMoveType.CUSTOMER_RETENTION))
        val lowCash = baseA.copy(cash = 5_000)
        assertFalse(SimEngine.canExecuteRivalCounterMove(lowCash, RivalCounterMoveType.CUSTOMER_RETENTION))

        val afterA = SimEngine.executeRivalCounterMove(baseA, RivalCounterMoveType.CUSTOMER_RETENTION)
        val afterB = SimEngine.executeRivalCounterMove(baseB, RivalCounterMoveType.CUSTOMER_RETENTION)
        assertEquals(afterA, afterB)
        assertEquals(38_000, afterA.cash)
        assertTrue(afterA.rivals.first().marketShare < baseA.rivals.first().marketShare)
        assertTrue(SimEngine.hasUsedRivalCounterInChapter(afterA))
        assertFalse(SimEngine.canExecuteRivalCounterMove(afterA, RivalCounterMoveType.QUALITY_SPRINT))

        // Second attempt in same chapter is a no-op
        assertEquals(afterA, SimEngine.executeRivalCounterMove(afterA, RivalCounterMoveType.QUALITY_SPRINT))

        // Entering Chapter 2 unlocks a fresh tactical counter-move and QUALITY_SPRINT respects stability guard
        val chapter2 = SimEngine.continueToNextChapter(afterA.copy(month = BalanceConfig.CHAPTER_1_MONTHS, beat = LoopBeat.CHAPTER_COMPLETE))
        assertFalse(SimEngine.hasUsedRivalCounterInChapter(chapter2))
        val lowStability = chapter2.copy(founder = chapter2.founder.copy(health = 10, mental = 10))
        assertFalse(SimEngine.canExecuteRivalCounterMove(lowStability, RivalCounterMoveType.QUALITY_SPRINT))

        val sprintBase = chapter2.copy(techDebt = 30, founder = chapter2.founder.copy(health = 70, mental = 70))
        assertTrue(SimEngine.canExecuteRivalCounterMove(sprintBase, RivalCounterMoveType.QUALITY_SPRINT))
        val afterSprint = SimEngine.executeRivalCounterMove(sprintBase, RivalCounterMoveType.QUALITY_SPRINT)
        assertEquals(25, afterSprint.techDebt)
        assertTrue(afterSprint.productMarketFit > sprintBase.productMarketFit)
        assertTrue(afterSprint.rivals.first().marketShare < sprintBase.rivals.first().marketShare)
        assertEquals(65, afterSprint.founder.stability)
        assertTrue(SimEngine.hasUsedRivalCounterInChapter(afterSprint))
    }

    @Test
    fun `strategic map locations enforce prerequisites, modify payroll, and survive snapshots`() {
        val fresh = SimEngine.createNewRun("MAP-EXP")
        assertEquals(listOf(StrategicMapData.STARTER_LOCATION_ID), fresh.expandedLocationIds)
        assertFalse(SimEngine.canExpandToLocation(fresh, "loc_logistics_corridor"))

        val ready = fresh.copy(month = 4, productMarketFit = 25, cash = 45_000)
        assertTrue(SimEngine.canExpandToLocation(ready, "loc_logistics_corridor"))
        val expanded = SimEngine.expandToStrategicLocation(ready, "loc_logistics_corridor")
        assertTrue("loc_logistics_corridor" in expanded.expandedLocationIds)
        assertEquals(31_000, expanded.cash)
        assertEquals(30, expanded.productMarketFit)
        assertTrue(expanded.rivals.first().marketShare < ready.rivals.first().marketShare)
        assertFalse(SimEngine.canExpandToLocation(expanded, "loc_logistics_corridor"))

        val basePayroll = SimEngine.tickPayrollAndBurn(ready)
        val expandedPayroll = SimEngine.tickPayrollAndBurn(expanded.copy(productMarketFit = ready.productMarketFit))
        assertEquals(basePayroll.monthlyBurn + 450, expandedPayroll.monthlyBurn)
        assertEquals(basePayroll.monthlyRevenue + 1_100, expandedPayroll.monthlyRevenue)

        val ch2 = SimEngine.continueToNextChapter(expanded.copy(month = BalanceConfig.CHAPTER_1_MONTHS, beat = LoopBeat.CHAPTER_COMPLETE))
        assertTrue("loc_logistics_corridor" in ch2.expandedLocationIds)
        val retried = SimEngine.retryChapterStart(ch2.copy(gameOver = true))
        assertTrue("loc_logistics_corridor" in retried.expandedLocationIds)
    }

    @Test
    fun `monthly metrics history records progression and missions grant deterministic rewards`() {
        var state = SimEngine.createNewRun("METRICS-60")
        assertEquals(1, state.metricsHistory.size)

        // Advance through 3 months cleanly
        repeat(3) {
            val activeShock = state.activeEconomicShock
            if (state.beat == LoopBeat.ECONOMIC_SHOCK && activeShock != null) {
                state = SimEngine.resolveEconomicShock(state, activeShock.options.first())
            }
            state = ShiftPolicyBot.playMonthShift(state, ShiftPolicyBot.TicketPolicy.ALL_PASS)
            state = SimEngine.proceedAfterResult(state)
            if (state.beat == LoopBeat.CONVERSATION) {
                val conv = state.activeConversation!!
                for (ex in conv.exchanges) {
                    if (state.beat != LoopBeat.CONVERSATION) break
                    state = SimEngine.answerConversation(state, ex.choices.first())
                }
            }
            if (state.beat == LoopBeat.RECEIPT) {
                state = SimEngine.stampReceipt(state)
            }
            if (state.beat == LoopBeat.INVESTMENT) {
                state = SimEngine.chooseInvestment(state, null)
            }
            if (state.beat == LoopBeat.EDGE_RESCUE) {
                state = SimEngine.resolveEdgeRescue(state, state.activeEdgeRescue!!.optionA)
            }
        }

        assertTrue("Expected >= 3 recorded months", state.metricsHistory.size >= 3)
        val recordedTimeline = SimEngine.buildAnalyticsTimeline(state, projectTo60 = false)
        assertTrue(recordedTimeline.none { it.isProjected })
        assertTrue(recordedTimeline.zipWithNext().all { (a, b) -> a.month < b.month })

        val full60 = SimEngine.buildAnalyticsTimeline(state, projectTo60 = true)
        assertEquals(BalanceConfig.FULL_CAMPAIGN_MONTHS, full60.last().month)
        assertFalse(full60.first().isProjected)
        assertTrue(full60.last().isProjected)

        // Verify monthly & annual mission claims
        val readyState = state.copy(
            techDebt = 15,
            productMarketFit = 34,
            cash = 100_000,
        )
        assertTrue(SimEngine.canClaimMission(readyState, "mission_m_lean_ops"))
        val afterMonthly = SimEngine.claimMissionReward(readyState, "mission_m_lean_ops")
        assertEquals(readyState.cash + 6_000, afterMonthly.cash)
        assertTrue("mission_m_lean_ops" in afterMonthly.claimedMissionIds)
        assertFalse(SimEngine.canClaimMission(afterMonthly, "mission_m_lean_ops"))

        assertTrue(SimEngine.canClaimMission(afterMonthly, "mission_y1_foundation"))
        val afterAnnual = SimEngine.claimMissionReward(afterMonthly, "mission_y1_foundation")
        assertEquals(afterMonthly.cash + 16_000, afterAnnual.cash)
        assertTrue(com.deathvalleyos.game.sim.HistoryMark.FRAMED_MILESTONE in afterAnnual.historyMarks)

        // Snapshot & retry preserve metrics history and claimed mission IDs
        val ch2 = SimEngine.continueToNextChapter(afterAnnual.copy(month = BalanceConfig.CHAPTER_1_MONTHS, beat = LoopBeat.CHAPTER_COMPLETE))
        assertTrue("mission_y1_foundation" in ch2.claimedMissionIds)
        assertTrue(ch2.metricsHistory.size >= 3)
        val retried = SimEngine.retryChapterStart(ch2.copy(gameOver = true))
        assertTrue("mission_y1_foundation" in retried.claimedMissionIds)
        assertTrue(retried.metricsHistory.size >= 3)
    }

    @Test
    fun `economic shocks trigger deterministically, honor solar mitigation and traits, and resume decisions`() {
        var state = SimEngine.createNewRun("SHOCK-TEST")
        var sawShock = false
        for (step in 1..4) {
            state = ShiftPolicyBot.playMonthShift(state, ShiftPolicyBot.TicketPolicy.ALL_PASS)
            state = SimEngine.proceedAfterResult(state)
            if (state.beat == LoopBeat.CONVERSATION) {
                val conv = state.activeConversation!!
                for (ex in conv.exchanges) {
                    if (state.beat != LoopBeat.CONVERSATION) break
                    state = SimEngine.answerConversation(state, ex.choices.first())
                }
            }
            if (state.beat == LoopBeat.RECEIPT) state = SimEngine.stampReceipt(state)
            if (state.beat == LoopBeat.INVESTMENT) state = SimEngine.chooseInvestment(state, null)
            if (state.beat == LoopBeat.EDGE_RESCUE) state = SimEngine.resolveEdgeRescue(state, state.activeEdgeRescue!!.optionA)
            if (state.beat == LoopBeat.ECONOMIC_SHOCK) {
                sawShock = true
                val shock = state.activeEconomicShock!!
                val resolved = SimEngine.resolveEconomicShock(state, shock.options.first())
                assertEquals(LoopBeat.TICKET_QUEUE, resolved.beat)
                assertEquals(null, resolved.activeEconomicShock)
                assertEquals(1, resolved.resolvedShockCount)
                state = resolved
                break
            }
        }
        assertTrue("Expected an economic shock within 3 months", sawShock)

        // Solar microgrid cuts negative cash impact of ENERGY shocks by 50%
        val energyShock = EconomicShocksData.allShocks.first { it.category == EconomicShockCategory.ENERGY }
        val energyOpt = energyShock.options.first() // -14,000 cash
        val withoutSolar = SimEngine.createNewRun("SOLAR-A").copy(
            cash = 50_000,
            beat = LoopBeat.ECONOMIC_SHOCK,
            activeEconomicShock = energyShock,
        )
        val withSolar = withoutSolar.copy(
            officeCustomization = withoutSolar.officeCustomization.copy(
                installedUpgrades = listOf("upgrade_solar_microgrid"),
            ),
            founderCustomization = withoutSolar.founderCustomization.copy(trait = FounderTrait.ARCHITECT),
        )
        val resNoSolar = SimEngine.resolveEconomicShock(withoutSolar, energyOpt)
        val resSolar = SimEngine.resolveEconomicShock(withSolar, energyOpt)
        assertEquals(36_000, resNoSolar.cash)
        assertEquals(43_000, resSolar.cash)
        assertTrue(resSolar.techDebt <= resNoSolar.techDebt)
    }

    @Test
    fun `founder customization and 4-chapter office upgrades enforce chapter rank and persist across snapshots`() {
        val base = SimEngine.createNewRun("HQ-CUSTOM").copy(cash = 70_000)
        val customFounder = SimEngine.updateFounderCustomization(
            base,
            FounderCustomization(
                displayNameAr = "طارق المنصور",
                titleAr = "المهندس المؤسِّس",
                skinTone = FounderSkinTone.BRONZE,
                attire = FounderAttire.TRADITIONAL_THOBE,
                accessory = FounderAccessory.ARCHITECT_GLASSES,
                aura = FounderAura.DESERT_GOLD,
                trait = FounderTrait.FINANCIER,
            ),
        )
        val themed = SimEngine.selectOfficeTheme(customFounder, OfficeTheme.GREEN_OASIS)
        assertEquals("طارق المنصور", themed.founderCustomization.displayNameAr)
        assertEquals(OfficeTheme.GREEN_OASIS, themed.officeCustomization.theme)

        // Chapter 1 allows ergonomic desks & solar microgrid, blocks Chapter 2+ R&D Lab
        assertTrue(SimEngine.canInstallOfficeUpgrade(themed, "upgrade_ergonomic_desks"))
        assertFalse(SimEngine.canInstallOfficeUpgrade(themed, "upgrade_rnd_lab"))

        val withDesks = SimEngine.installOfficeUpgrade(themed, "upgrade_ergonomic_desks")
        val withSolar = SimEngine.installOfficeUpgrade(withDesks, "upgrade_solar_microgrid")
        assertEquals(70_000 - 7_500 - 11_000, withSolar.cash)
        assertEquals(listOf("upgrade_ergonomic_desks", "upgrade_solar_microgrid"), withSolar.officeCustomization.installedUpgrades)

        // Solar microgrid reduces monthlyBurn in tickPayrollAndBurn
        val payrollWithout = SimEngine.tickPayrollAndBurn(themed)
        val payrollWith = SimEngine.tickPayrollAndBurn(withSolar)
        assertEquals(payrollWithout.monthlyBurn - 600, payrollWith.monthlyBurn)

        // Chapter 2 transition unlocks R&D lab & preserves customization across snapshot & retry
        val ch2 = SimEngine.continueToNextChapter(withSolar.copy(month = BalanceConfig.CHAPTER_1_MONTHS, beat = LoopBeat.CHAPTER_COMPLETE))
        assertTrue(SimEngine.canInstallOfficeUpgrade(ch2, "upgrade_rnd_lab"))
        val retried = SimEngine.retryChapterStart(ch2.copy(gameOver = true))
        assertEquals("طارق المنصور", retried.founderCustomization.displayNameAr)
        assertEquals(OfficeTheme.GREEN_OASIS, retried.officeCustomization.theme)
        assertTrue("upgrade_solar_microgrid" in retried.officeCustomization.installedUpgrades)
    }

    @Test
    fun `quarterly financial reports and board negotiations enforce equity cap and trigger at end of quarter`() {
        var state = SimEngine.createNewRun("BOARD-Q1").copy(cash = 90_000)
        var reachedBoardBeat = false
        for (step in 1..4) {
            val activeShock = state.activeEconomicShock
            if (state.beat == LoopBeat.ECONOMIC_SHOCK && activeShock != null) {
                state = SimEngine.resolveEconomicShock(state, activeShock.options.first())
            }
            state = ShiftPolicyBot.playMonthShift(state, ShiftPolicyBot.TicketPolicy.ALL_PASS)
            state = SimEngine.proceedAfterResult(state)
            if (state.beat == LoopBeat.CONVERSATION) {
                val conv = state.activeConversation!!
                for (ex in conv.exchanges) {
                    if (state.beat != LoopBeat.CONVERSATION) break
                    state = SimEngine.answerConversation(state, ex.choices.first())
                }
            }
            if (state.beat == LoopBeat.RECEIPT) state = SimEngine.stampReceipt(state)
            if (state.beat == LoopBeat.INVESTMENT) state = SimEngine.chooseInvestment(state, null)
            if (state.beat == LoopBeat.EDGE_RESCUE) state = SimEngine.resolveEdgeRescue(state, state.activeEdgeRescue!!.optionA)
            if (state.beat == LoopBeat.BOARD_MEETING) {
                reachedBoardBeat = true
                break
            }
        }
        assertTrue("Expected LoopBeat.BOARD_MEETING to trigger at end of Month 3", reachedBoardBeat)
        val session = state.activeBoardMeeting!!
        assertEquals(1, session.quarterNumber)
        assertEquals(3, session.investors.size)

        val beforeEquity = state.investorEquityPercent
        val afterFair = SimEngine.negotiateBoardProposal(state, NegotiationStance.FAIR_ROUND, 1)
        assertTrue(afterFair.cash > state.cash)
        assertTrue(afterFair.investorEquityPercent > beforeEquity)
        assertTrue(1 in afterFair.completedBoardQuarters)
        assertEquals(4, afterFair.month)

        // Determinism of BOLD_VALUATION roll
        val boldA = SimEngine.negotiateBoardProposal(state, NegotiationStance.BOLD_VALUATION, 1)
        val boldB = SimEngine.negotiateBoardProposal(state, NegotiationStance.BOLD_VALUATION, 1)
        assertEquals(boldA, boldB)

        // VENTURE_DEBT raises cash and increases burn without diluting equity
        val afterDebt = SimEngine.negotiateBoardProposal(state, NegotiationStance.VENTURE_DEBT, 1)
        assertEquals(beforeEquity, afterDebt.investorEquityPercent)
        assertTrue(afterDebt.cash > state.cash)
        assertTrue(afterDebt.monthlyBurn > state.monthlyBurn)

        // BOOTSTRAP_HOLD preserves equity & boosts founder reputation + team morale
        val afterBootstrap = SimEngine.negotiateBoardProposal(state, NegotiationStance.BOOTSTRAP_HOLD, 1)
        assertEquals(beforeEquity, afterBootstrap.investorEquityPercent)
        assertTrue(afterBootstrap.founder.reputation >= state.founder.reputation)

        // 75% equity cap blocks equity rounds while allowing VENTURE_DEBT
        val capped = state.copy(investorEquityPercent = BoardAndReportsData.MAX_INVESTOR_EQUITY_PERCENT)
        assertFalse(SimEngine.canUseEquityRound(capped))
        assertEquals(capped, SimEngine.negotiateBoardProposal(capped, NegotiationStance.FAIR_ROUND, 1))
        val debtAtCap = SimEngine.negotiateBoardProposal(capped, NegotiationStance.VENTURE_DEBT, 1)
        assertTrue(debtAtCap.cash > capped.cash)

        // Snapshot & retry preserve boardroom state
        val ch2 = SimEngine.continueToNextChapter(afterFair.copy(month = BalanceConfig.CHAPTER_1_MONTHS, beat = LoopBeat.CHAPTER_COMPLETE))
        assertEquals(afterFair.investorEquityPercent, ch2.investorEquityPercent)
        assertTrue(1 in ch2.completedBoardQuarters)
        val retried = SimEngine.retryChapterStart(ch2.copy(gameOver = true))
        assertEquals(afterFair.investorEquityPercent, retried.investorEquityPercent)
        assertTrue(1 in retried.completedBoardQuarters)
    }

    @Test
    fun `hall of fame evaluates medals, deduplicates terminal archive scores, and expands HQ lighting and decor`() {
        // 1. Expanded HQ decor, lighting, and new upgrades
        val ch2Base = SimEngine.createNewRun("HQ-LIGHT-TEST").copy(
            chapter = Chapter.VALLEY,
            month = 14,
            cash = 100_000,
        )
        val styled = SimEngine.selectOfficeDecorStyle(
            SimEngine.selectOfficeLighting(
                SimEngine.selectOfficeTheme(ch2Base, OfficeTheme.ROYAL_MARBLE),
                OfficeLightingPreset.ROYAL_SPOTLIGHT,
            ),
            OfficeDecorStyle.EXECUTIVE_MONOLITH,
        )
        assertEquals(OfficeTheme.ROYAL_MARBLE, styled.officeCustomization.theme)
        assertEquals(OfficeDecorStyle.EXECUTIVE_MONOLITH, styled.officeCustomization.decorStyle)
        assertEquals(OfficeLightingPreset.ROYAL_SPOTLIGHT, styled.officeCustomization.lightingPreset)

        assertTrue(SimEngine.canInstallOfficeUpgrade(styled, "upgrade_trophy_gallery"))
        val withGallery = SimEngine.installOfficeUpgrade(styled, "upgrade_trophy_gallery")
        assertTrue(HistoryMark.FRAMED_MILESTONE in withGallery.historyMarks)
        assertTrue("upgrade_trophy_gallery" in withGallery.officeCustomization.installedUpgrades)

        // Chapter 4 transition & snapshot preserve decor + lighting preset
        val ch4 = withGallery.copy(chapter = Chapter.LEGACY, month = 43, cash = 200_000)
        assertTrue(SimEngine.canInstallOfficeUpgrade(ch4, "upgrade_hologram_warroom"))
        val withWarroom = SimEngine.installOfficeUpgrade(ch4, "upgrade_hologram_warroom")
        val ch4Profile = CustomizationData.lightingProfileFor(Chapter.LEGACY, OfficeLightingPreset.CHAPTER_DYNAMIC)
        assertEquals(Chapter.LEGACY, ch4Profile.chapter)
        assertTrue(ch4Profile.beamOpacity > 0.2f)

        // 2. 60-month Legacy victory unlocks all key honor medals & high score
        val legacyWin = withWarroom.copy(
            month = BalanceConfig.FULL_CAMPAIGN_MONTHS,
            chapter = Chapter.LEGACY,
            beat = LoopBeat.CHAPTER_COMPLETE,
            gameOver = false,
            ending = null,
            cash = 185_000,
            productMarketFit = 82,
            techDebt = 12,
            expandedLocationIds = listOf(
                "loc_garage_hub",
                "loc_logistics_corridor",
                "loc_cloud_oasis",
                "loc_regional_bridge",
            ),
            claimedMissionIds = listOf(
                "mission_m_lean_ops",
                "mission_y1_foundation",
                "mission_y2_valley_shield",
                "mission_y3_desert_grid",
            ),
            officeCustomization = withWarroom.officeCustomization.copy(
                installedUpgrades = listOf(
                    "upgrade_ergonomic_desks",
                    "upgrade_solar_microgrid",
                    "upgrade_trophy_gallery",
                    "upgrade_hologram_warroom",
                ),
            ),
            investorEquityPercent = 20,
        )
        val medals = HallOfFameData.evaluateRunMedals(legacyWin)
        assertTrue("medal_first_year" in medals)
        assertTrue("medal_valley_survivor" in medals)
        assertTrue("medal_desert_pioneer" in medals)
        assertTrue("medal_legacy_crown" in medals)
        assertTrue("medal_treasury_fortress" in medals)
        assertTrue("medal_market_champion" in medals)
        assertTrue("medal_zero_debt_artisan" in medals)
        assertTrue("medal_continental_grid" in medals)
        assertTrue("medal_hq_architect" in medals)
        assertTrue("medal_sovereign_founder" in medals)

        val winScore = HallOfFameData.computeRunLegacyScore(legacyWin)
        assertTrue("Expected high legacy score >= 10,000, got $winScore", winScore >= 10_000)

        // 3. Deduplication check: if the terminal run is already in ArchiveStore, cumulativePoints must not double-count
        val archiveEntry = ArchiveEntry(
            id = HallOfFameData.terminalArchiveIdFor(legacyWin),
            seedCode = legacyWin.seedCode,
            finalMonth = legacyWin.month,
            finalChapter = legacyWin.chapter,
            ending = null,
            wonCampaign = true,
            finalCash = legacyWin.cash,
            finalPmf = legacyWin.productMarketFit,
            finalFounderStability = legacyWin.founder.stability,
            summaryAr = "عبور الستين شهراً بنجاح.",
            legacyScore = winScore,
            medalsEarned = medals,
        )
        val store = ArchiveStore(entries = listOf(archiveEntry), unlockedMedals = medals)
        val summaryArchived = HallOfFameData.buildHallOfFameSummary(legacyWin, store)
        assertTrue(summaryArchived.isCurrentRunArchived)
        assertEquals(winScore, summaryArchived.cumulativePoints)
        assertEquals(1, summaryArchived.legacyVictoriesCount)
        assertEquals(HallOfFameData.ranks.last().titleAr, summaryArchived.rank.titleAr)
    }
}
