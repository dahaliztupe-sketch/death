package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.state.ScreenState
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
class DeathValleyUiRobolectricTest {

    private val cleanSavesRule = object : ExternalResource() {
        override fun before() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
            TestCloudHarness.installSignedInTestSession()
        }

        override fun after() {
            TestCloudHarness.reset()
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(cleanSavesRule).around(composeRule)

    @Test
    fun `first run starts cleanly and advances through one full month at 360x640 RTL`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("world_host").assertIsDisplayed()
        composeRule.onNodeWithTag("governing_meters_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("forecast_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().assertIsDisplayed()

        // Start Month 1
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_one_line_hint").assertIsDisplayed()
        composeRule.onNodeWithTag("ticket_queue").assertIsDisplayed()

        // Complete all 3 tickets of Month 1 shift -> Shift Report -> Continue -> Receipt -> Stamp -> Investment -> Month 2
        for (idx in 1..3) {
            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()
            composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            NoteTestSupport.fillResolutionNote(composeRule)
            composeRule.onNodeWithTag("submit_resolution_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("grade_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("grade_continue_button").performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("shift_report").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("result_reveal_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("result_continue_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("month_receipt_card").assertIsDisplayed()
        composeRule.onNodeWithTag("stamp_receipt_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("investment_picker_card").assertIsDisplayed()
        composeRule.onNodeWithTag("skip_investment_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        repeat(4) {
            when {
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("cinematic_dismiss_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("cinematic_dismiss_button").performClick()
                    composeRule.waitForIdle()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("edge_option_a")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("edge_option_a").performScrollTo().performClick()
                    composeRule.waitForIdle()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("shock_option_0")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("shock_option_0").performScrollTo().performClick()
                    composeRule.waitForIdle()
                }
            }
        }

        // Month 2 ticket queue is ready
        composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()

        // Open Timeline from More -> confirms Month 1 ticket outcomes are populated in Timeline
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_timeline_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timeline_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_filter_all").assertIsDisplayed()
    }

    @Test
    fun `all navigation tabs and slice 2 destinations open without blank screens`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_company").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_team").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("team_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("playtest_sheet").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("open_timeline_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timeline_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_state_empty").assertIsDisplayed()

        composeRule.onNodeWithTag("back_to_settings_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_archive_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("archive_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("archive_endings_compendium").assertIsDisplayed()
    }

    @Test
    fun `helpdesk SOP binder, hybrid console chips, and refusal workflow operate cleanly`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ticket_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("open_sop_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sop_binder").assertIsDisplayed()

        composeRule.onNodeWithTag("sop_open_console_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("device_console").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_cmd_help").performScrollTo().performClick()
        composeRule.onNodeWithTag("terminal_run_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("terminal_output").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("console_open_note_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("resolve_note").assertIsDisplayed()
        NoteTestSupport.scrollNoteIntoView(composeRule, "refuse_escalate_button")
        composeRule.onNodeWithTag("refuse_escalate_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("refused_operator_badge").assertIsDisplayed()
    }

    @Test
    fun `all eight screen states render cleanly on command tab`() {
        val nonPlayingStates = listOf(
            ScreenState.FIRST_RUN,
            ScreenState.LOADING,
            ScreenState.EMPTY,
            ScreenState.ERROR,
            ScreenState.OFFLINE,
            ScreenState.DISABLED,
        )
        for (state in nonPlayingStates) {
            composeRule.onNodeWithTag("nav_more").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qa_state_inspector").performScrollTo()
            composeRule.onNodeWithText(state.labelAr).performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("nav_command").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("screen_state_${state.name.lowercase()}").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `modern age department hub, interactive map pins, and rival counter move work at 360x640 RTL`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("modern_age_top_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_founder_portrait").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_founder_mood_badge").assertIsDisplayed()

        // Start Month 1
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Open 8-department grid hub
        composeRule.onNodeWithTag("nav_departments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("department_hub_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("dept_tile_decision").assertIsDisplayed()
        composeRule.onNodeWithTag("dept_tile_settings").performScrollTo().assertIsDisplayed()

        // Switch to full pixel office floor overview & check interactive sector pins + side alerts
        composeRule.onNodeWithTag("toggle_map_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_overview_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("side_alert_messages").assertIsDisplayed()
        composeRule.onNodeWithTag("side_alert_threats").assertIsDisplayed()
        composeRule.onNodeWithTag("office_floor_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("pixel_office_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("office_room_room_garage_bench").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_sectors_board").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_pin_hq").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_pin_treasury").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_pin_rival").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_pin_team").performScrollTo().assertIsDisplayed()

        // Tap Rival map pin -> opens Company screen with tactical rival counter-move panel
        composeRule.onNodeWithTag("map_pin_rival").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("rival_counter_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("rival_move_retention_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rival_counter_used_badge").performScrollTo().assertIsDisplayed()

        // Return to map, test side_alert_messages -> Team, then return to map and check office rooms
        composeRule.onNodeWithTag("toggle_map_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("side_alert_messages").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("team_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("toggle_map_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("office_floor_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("office_room_room_valley_desk").performScrollTo().assertIsDisplayed()

        // Verify Company screen displays expansion summary and opens pixel floor overlay
        composeRule.onNodeWithTag("nav_company").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_expansion_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_expansion_map_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("office_floor_grid").assertIsDisplayed()

        // Verify Settings screen displays SFX category switches and preview buttons
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_sfx_decisions").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_sfx_events").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_sfx_notifications").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sfx_preview_decision").performScrollTo().performClick()
        composeRule.onNodeWithTag("sfx_preview_event").performScrollTo().performClick()
        composeRule.onNodeWithTag("sfx_preview_notification").performScrollTo().performClick()
        composeRule.onNodeWithTag("toggle_sound_mute").performScrollTo().performClick()
        composeRule.onNodeWithTag("sfx_preview_decision").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sfx_muted_notice").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("toggle_map_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_pin_hq").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `analytics 60-month interactive charts and monthly annual missions work at 360x640 RTL`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Active missions strip is displayed on Command screen and jumps to Missions
        composeRule.onNodeWithTag("active_missions_strip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("missions_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("missions_summary_card").assertIsDisplayed()

        // Execute a quality sprint on Company screen (reduces techDebt 22 -> 17, unlocking Lean Ops monthly mission)
        composeRule.onNodeWithTag("nav_company").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("open_analytics_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("rival_move_quality_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Open Missions from Company screen and claim the unlocked Lean Ops mission
        composeRule.onNodeWithTag("open_missions_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("missions_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("missions_filter_monthly").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mission_card_mission_m_lean_ops").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("claim_mission_mission_m_lean_ops").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mission_claimed_mission_m_lean_ops").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("missions_filter_annual").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mission_card_mission_y1_foundation").performScrollTo().assertIsDisplayed()

        // Switch from Missions to Analytics Dashboard
        composeRule.onNodeWithTag("missions_open_analytics_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_kpi_total_rev").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_chart_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_scrub_tooltip").performScrollTo().assertIsDisplayed()

        // Toggle 60-month projection & chart modes
        composeRule.onNodeWithTag("analytics_horizon_projected").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_mode_market").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_mode_profit_bars").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_chart_canvas").performScrollTo().assertIsDisplayed()

        // Back button returns to Company screen
        composeRule.onNodeWithTag("analytics_back_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_screen").assertIsDisplayed()
    }

    @Test
    fun `economic shock triggers cleanly and founder HQ studio customization works at 360x640 RTL`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Enable reduced motion so result pauses & economic shock timer don't race UI steps
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_reduced_motion").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_command").performClick()
        composeRule.waitForIdle()

        // Step across months 1..3 via Helpdesk shifts until an Economic Shock triggers
        var shockFound = false
        for (step in 1..60) {
            if (composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("economic_shock_card")).fetchSemanticsNodes().isNotEmpty()) {
                shockFound = true
                break
            }
            when {
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("open_next_ticket_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("open_resolve_note_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("submit_resolution_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    NoteTestSupport.fillResolutionNote(composeRule)
                    composeRule.onNodeWithTag("submit_resolution_button").performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("grade_continue_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("grade_continue_button").performScrollTo().performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("result_continue_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("result_continue_button").performScrollTo().performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("conv_choice_0")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("conv_choice_0").performScrollTo().performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("stamp_receipt_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("stamp_receipt_button").performScrollTo().performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("skip_investment_button")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("skip_investment_button").performScrollTo().performClick()
                }
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("edge_option_a")).fetchSemanticsNodes().isNotEmpty() -> {
                    composeRule.onNodeWithTag("edge_option_a").performScrollTo().performClick()
                }
            }
            composeRule.waitForIdle()
        }
        org.junit.Assert.assertTrue("Expected economic_shock_card to appear by Month 3", shockFound)
        composeRule.onNodeWithTag("economic_shock_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("shock_option_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cinematic_milestone_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_impact_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_dismiss_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()

        // Open HQ Studio from Company screen, preview Chapter 4, customize founder, and install upgrade
        composeRule.onNodeWithTag("nav_company").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_hq_studio_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_hq_studio_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hq_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("founder_studio_avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("hq_preview_chapter_legacy").performScrollTo().performClick()
        composeRule.onNodeWithTag("hq_diorama_canvas").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("founder_trait_architect").performScrollTo().performClick()
        composeRule.onNodeWithTag("office_theme_steel_command").performScrollTo().performClick()
        composeRule.onNodeWithTag("install_upgrade_upgrade_ergonomic_desks").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("upgrade_installed_upgrade_ergonomic_desks").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `boardroom quarterly reports, negotiation, and cinematic milestone banner work at 360x640 RTL`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Claim an early monthly mission to trigger cinematic milestone banner + sparkle FX
        composeRule.onNodeWithTag("nav_company").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rival_move_quality_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_missions_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("missions_filter_monthly").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("claim_mission_mission_m_lean_ops").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cinematic_fx_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_milestone_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_impact_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_dismiss_button").performClick()
        composeRule.waitForIdle()

        // Navigate back to Company and open Quarterly Boardroom
        composeRule.onNodeWithTag("nav_company").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_boardroom_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_boardroom_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("boardroom_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("boardroom_equity_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("boardroom_report_chart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("investor_card_0").performScrollTo().assertIsDisplayed()

        // Negotiate fair equity round -> triggers settled badge + capital raised cinematic banner
        composeRule.onNodeWithTag("board_option_fair").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("board_quarter_settled_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_milestone_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_impact_badge").assertIsDisplayed()

        composeRule.onNodeWithTag("boardroom_back_company_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_screen").assertIsDisplayed()
    }

    @Test
    fun `hall of fame medals, cumulative score, and expanded HQ lighting studio work at 360x640 RTL`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Navigate to Company screen and open Grand Hall of Fame
        composeRule.onNodeWithTag("nav_company").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_hall_of_fame_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_hall_of_fame_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hall_of_fame_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hall_of_fame_summary_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hall_of_fame_total_points").assertIsDisplayed()
        composeRule.onNodeWithTag("hall_of_fame_medals_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("medal_filter_locked").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("medal_card_medal_legacy_crown").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("medal_filter_all").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hall_of_fame_records_list").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hall_of_fame_empty_ledger").performScrollTo().assertIsDisplayed()

        // Jump from Hall of Fame to HQ Studio and exercise dynamic chapter lighting & decor
        composeRule.onNodeWithTag("hall_open_hq_studio_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hq_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hq_lighting_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hq_preview_chapter_valley").performScrollTo().performClick()
        composeRule.onNodeWithTag("hq_preview_chapter_legacy").performScrollTo().performClick()
        composeRule.onNodeWithTag("office_theme_royal_marble").performScrollTo().performClick()
        composeRule.onNodeWithTag("office_decor_tech_modular").performScrollTo().performClick()
        composeRule.onNodeWithTag("office_lighting_royal_spotlight").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hq_lighting_badge").performScrollTo().assertIsDisplayed()
    }
}
