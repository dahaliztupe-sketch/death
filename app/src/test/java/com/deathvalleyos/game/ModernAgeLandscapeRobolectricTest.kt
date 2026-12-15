package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w800dp-h400dp")
class ModernAgeLandscapeRobolectricTest {

    private val cleanSavesRule = object : ExternalResource() {
        override fun before() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
        }

        override fun after() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(cleanSavesRule).around(composeRule)

    @Test
    fun `landscape 800x400 RTL displays Modern Age HUD, 4x2 hub, and helpdesk ticket queue`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("modern_age_top_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_founder_mood_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("governing_meters_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("side_alert_messages").assertIsDisplayed()
        composeRule.onNodeWithTag("side_alert_threats").assertIsDisplayed()
        composeRule.onNodeWithTag("action_step_medallion").assertIsDisplayed()

        // Step straight into Month 1 via bottom-right Play medallion
        composeRule.onNodeWithTag("action_step_medallion").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().assertIsDisplayed()

        // The shift itself, sideways: 800x400 leaves the game body 59dp tall before the fix, so the
        // sheet's finishing action was measured at 0,0,0,0. Opening a ticket now hands it the window.
        composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.assertTappableHeight("open_resolve_note_button")
        composeRule.assertTappableHeight("refuse_escalate_button")

        // Open 4x2 Executive Department Hub
        composeRule.onNodeWithTag("nav_departments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("department_hub_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("dept_tile_decision").assertIsDisplayed()
        composeRule.onNodeWithTag("dept_tile_treasury").assertIsDisplayed()
        composeRule.onNodeWithTag("dept_tile_archive").performScrollTo().assertIsDisplayed()

        // Tap side threat alert -> jumps to Company screen with rival counter panel
        composeRule.onNodeWithTag("side_alert_threats").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("company_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("rival_counter_panel").performScrollTo().assertIsDisplayed()

        // Toggle Floor Overview -> verify pixel office canvas + chapter rooms + 4 sector pins
        composeRule.onNodeWithTag("toggle_map_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("office_floor_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("pixel_office_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("office_room_room_garage_bench").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_sectors_board").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_pin_hq").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_pin_team").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("team_screen").assertIsDisplayed()

        // Open Hub -> Analytics -> Missions in 800x400 RTL landscape
        composeRule.onNodeWithTag("nav_departments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dept_tile_analytics").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_horizon_projected").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_chart_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_scrub_tooltip").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("analytics_open_missions_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("missions_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("missions_filter_annual").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mission_card_mission_y1_foundation").performScrollTo().assertIsDisplayed()

        // Open Department Hub -> Founder & HQ Evolution Studio in 800x400 RTL landscape
        composeRule.onNodeWithTag("nav_departments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dept_tile_hq_studio").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hq_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hq_preview_chapter_open_desert").performScrollTo().performClick()
        composeRule.onNodeWithTag("hq_lighting_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("founder_name_input").performScrollTo().performTextInput("سارة")
        composeRule.onNodeWithTag("office_decor_executive_monolith").performScrollTo().performClick()
        composeRule.onNodeWithTag("office_lighting_azure_skylight").performScrollTo().performClick()
        composeRule.onNodeWithTag("install_upgrade_upgrade_solar_microgrid").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("upgrade_installed_upgrade_solar_microgrid").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_milestone_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_dismiss_button").performClick()
        composeRule.waitForIdle()

        // Open Boardroom from Department Hub in 800x400 RTL landscape and negotiate venture debt bridge
        composeRule.onNodeWithTag("nav_departments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dept_tile_boardroom").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("boardroom_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("boardroom_report_chart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("investor_card_2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("board_option_bridge").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("board_quarter_settled_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_milestone_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("cinematic_dismiss_button").performClick()
        composeRule.waitForIdle()

        // Open Grand Hall of Fame from Department Hub in 800x400 RTL landscape
        composeRule.onNodeWithTag("nav_departments").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dept_tile_hall_of_fame").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hall_of_fame_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hall_of_fame_summary_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hall_of_fame_medals_section").performScrollTo().assertIsDisplayed()
    }
}
