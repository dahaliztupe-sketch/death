package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.SaveCodec
import com.deathvalleyos.game.state.SettingsState
import com.deathvalleyos.game.ui.theme.ThemeMode
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
class AuditCoverageRobolectricTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var context: Context
    private lateinit var saveDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        saveDir = File(context.filesDir, "dvos_saves")
        saveDir.deleteRecursively()
        RuntimeEnvironment.setFontScale(1.0f)
        TestCloudHarness.installSignedInTestSession()
    }

    @After
    fun tearDown() {
        TestCloudHarness.reset()
        RuntimeEnvironment.setFontScale(1.0f)
        saveDir.deleteRecursively()
    }

    @Test
    fun `charcoal theme and 1_3 font scale render HUD, decisions, and company hub cleanly`() {
        RuntimeEnvironment.setFontScale(1.3f)
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("nav_more").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("toggle_theme").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("nav_command").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("modern_age_top_hud").assertIsDisplayed()
            composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("action_step_medallion").assertIsDisplayed()

            composeRule.onNodeWithTag("nav_company").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("company_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("open_analytics_button").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `back handler navigates deterministically across sub-destinations`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("nav_company").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_analytics_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("analytics_screen").assertIsDisplayed()

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("company_screen").assertIsDisplayed()

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("nav_more").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_timeline_tab").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("timeline_screen").assertIsDisplayed()

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("more_settings_screen").assertIsDisplayed()
        }
    }

    @Test
    fun `legacy v2 save triggers migration notice banner while preserving archive and settings`() {
        saveDir.mkdirs()
        val settings = SettingsState(themeMode = ThemeMode.CHARCOAL, soundMuted = false)
        assertTrue(SaveCodec.writeSettingsAtomic(File(saveDir, "settings_v1.json"), settings).isSuccess)

        val archive = ArchiveStore(
            entries = listOf(
                ArchiveEntry(
                    id = "LEGACY_ENTRY_1",
                    seedCode = "OLD-SEED",
                    finalMonth = 18,
                    finalChapter = Chapter.VALLEY,
                    wonCampaign = false,
                    finalCash = 0,
                    finalPmf = 31,
                    finalFounderStability = 40,
                    summaryAr = "سجل محفوظ قبل التحديث.",
                ),
            ),
        )
        assertTrue(SaveCodec.writeArchiveAtomic(File(saveDir, "archive_v1.json"), archive).isSuccess)

        val legacyRunJson = SaveCodec.encodeRun(SimEngine.createNewRun("MIG-RUN")).replace(
            "\"schemaVersion\":${BalanceConfig.SCHEMA_VERSION}",
            "\"schemaVersion\":2",
        )
        File(saveDir, "run_v1.json").writeText(legacyRunJson, Charsets.UTF_8)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("migration_notice_banner").assertIsDisplayed()
            composeRule.onNodeWithTag("migration_notice_dismiss_button").performClick()
            composeRule.waitForIdle()
            assertEquals(0, composeRule.onAllNodesWithTag("migration_notice_banner").fetchSemanticsNodes().size)

            composeRule.onNodeWithTag("nav_more").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_archive_tab").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("archive_entry_LEGACY_ENTRY_1").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `chapter epilogue opens Hall of Fame directly via CTA`() {
        saveDir.mkdirs()
        val wonState = SimEngine.createNewRun("EPILOGUE-HOF").copy(
            month = BalanceConfig.FULL_CAMPAIGN_MONTHS,
            chapter = Chapter.LEGACY,
            beat = LoopBeat.CHAPTER_COMPLETE,
            gameOver = false,
            cash = 190_000,
            productMarketFit = 80,
            epilogueLinesAr = listOf("اكتملت الرحلة بنجاح عبر الفصول الأربعة."),
        )
        assertTrue(SaveCodec.writeRunAtomic(File(saveDir, "run_v1.json"), wonState).isSuccess)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("chapter_epilogue_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("open_hall_of_fame_from_epilogue").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("hall_of_fame_screen").assertIsDisplayed()
        }
    }

    @Test
    fun `campaign setup, founder guide, product sprints, and market rivals screens navigate cleanly`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_setup_from_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("campaign_setup_screen").assertIsDisplayed()

            composeRule.onNodeWithTag("setup_open_guide_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("founder_guide_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("guide_open_setup_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("setup_difficulty_generous_seed").performScrollTo().performClick()
            composeRule.onNodeWithTag("setup_start_campaign_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ticket_queue").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("nav_company").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_product_tech_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("product_tech_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("product_sprint_button_sprint_refactor").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("product_sprint_done_badge").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("product_back_company_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_market_rivals_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("market_rivals_screen").assertIsDisplayed()
        }
    }

    @Test
    fun `team screen fulfills promises and analytics chart steppers step months accessibly`() {
        saveDir.mkdirs()
        val base = SimEngine.createNewRun("UI-PROMISE-CHART").copy(cash = 75_000, month = 3)
        val withPromise = base.copy(
            people = base.people.map { p ->
                if (p.id == "tariq") {
                    p.copy(memory = p.memory.copy(unkeptPromises = listOf("تحديث خوادم الإنتاج")))
                } else p
            },
            metricsHistory = listOf(
                base.metricsHistory.first(),
                base.metricsHistory.first().copy(month = 2, cash = 82_000),
                base.metricsHistory.first().copy(month = 3, cash = 75_000),
            ),
        )
        assertTrue(SaveCodec.writeRunAtomic(File(saveDir, "run_v1.json"), withPromise).isSuccess)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_team").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("fulfill_promise_button_tariq_0").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("kept_promises_tariq").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("nav_company").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_analytics_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("chart_prev_month_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("chart_next_month_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("analytics_scrub_tooltip").performScrollTo().assertIsDisplayed()
        }
    }
}
