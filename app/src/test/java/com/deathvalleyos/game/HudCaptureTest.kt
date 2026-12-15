package com.deathvalleyos.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.cloud.AuthSession
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.FounderSpecialization
import com.deathvalleyos.game.cloud.GlobalLeaderboardEntry
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.FailureEnding
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Scratch capture harness: writes real decorView pixels so screens can be inspected by eye. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
class HudCaptureTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun setUp() {
        TestCloudHarness.installSignedInTestSession()
    }

    @After fun tearDown() {
        TestCloudHarness.reset()
    }

    @Test fun `hud default font`() {
        RuntimeEnvironment.setFontScale(1f)
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        File(ctx.filesDir, "dvos_saves").deleteRecursively()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            rule.waitForIdle()
            rule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            rule.waitForIdle()
            shot(scenario, "hud-360x640-rtl-1.0.png")
        }
    }

    @Test fun `hud large font`() {
        RuntimeEnvironment.setFontScale(1.3f)
        try {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                rule.waitForIdle()
                rule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
                rule.waitForIdle()
                shot(scenario, "hud-360x640-rtl-1.3.png")
            }
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    @Test fun `hub after nav departments in the multi slot scenario`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        File(ctx.filesDir, "dvos_saves").deleteRecursively()
        val (_, gateway) = TestCloudHarness.installSignedInTestSession(tutorialCompleted = true)
        gateway.seedLeaderboardEntry(
            GlobalLeaderboardEntry(
                id = "rival_global_01",
                userId = "rival_global_01",
                visibility = "PUBLIC",
                displayNameAr = "ليان السحابية",
                companyNameAr = "منظومة النخيل",
                emblemId = FounderEmblem.CROWN.id,
                specializationId = FounderSpecialization.OPS_DIRECTOR.id,
                bestCampaignScore = 6200L,
                bestEndlessWave = 14L,
                achievementCount = 9L,
            ),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            rule.waitForIdle()
            rule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            rule.waitForIdle()
            shot(scenario, "multislot-01-command.png")
            rule.onNodeWithTag("nav_departments").performClick()
            rule.waitForIdle()
            shot(scenario, "multislot-02-after-hub-click.png")
        }
    }

    @Test fun `post merge landing`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saveDir = File(ctx.filesDir, "dvos_saves").apply {
            deleteRecursively()
            mkdirs()
        }
        val uid = "new_founder_uid_01"
        val localRun = SimEngine.createNewRun("LOCAL-M4").copy(month = 4, cash = 28_500)
        check(SaveCodec.writeRunAtomic(File(saveDir, "run_v1.json"), localRun).isSuccess)
        val (authRepo, gateway) = TestCloudHarness.installSignedOutTestSession()
        val cloudRun = SimEngine.createNewRun("CLOUD-M2").copy(month = 2, cash = 15_000)
        gateway.seedSlotRun(uid, 1, cloudRun, updatedAtMs = 1_000L)
        gateway.seedArchiveEntry(
            uid,
            ArchiveEntry(
                id = "cloud_arch_01",
                seedCode = "CLOUD-OLD",
                finalMonth = 18,
                finalChapter = Chapter.VALLEY,
                ending = FailureEnding.MENTAL_COLLAPSE,
                wonCampaign = false,
                finalCash = 4000,
                finalPmf = 40,
                finalFounderStability = 0,
                summaryAr = "نهاية قديمة في السحابة",
                legacyScore = 1500,
            ),
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            rule.waitForIdle()
            authRepo.simulateSignIn(
                AuthSession(
                    uid = uid,
                    googleDisplayName = "Tareq Founder",
                    googleEmail = "tareq@deathvalleyos.test",
                ),
            )
            rule.waitForIdle()
            rule.onNodeWithTag("onboarding_display_name_input").performTextInput("يزن المؤسس")
            rule.onNodeWithTag("onboarding_company_name_input").performTextInput("مختبر الصحراء")
            rule.onNodeWithTag("onboarding_emblem_${FounderEmblem.FALCON.id}").performScrollTo().performClick()
            rule.onNodeWithTag("onboarding_spec_${FounderSpecialization.SECURITY_ANALYST.id}").performScrollTo().performClick()
            rule.onNodeWithTag("onboarding_submit_button").performScrollTo().performClick()
            rule.waitForIdle()
            shot(scenario, "merge-01-dialog.png")
            rule.onNodeWithTag("merge_pick_newest_button").performScrollTo().performClick()
            rule.waitForIdle()
            shot(scenario, "merge-02-after-pick-newest.png")
            val landed = runCatching {
                rule.waitUntil(timeoutMillis = 15_000) {
                    rule.onAllNodesWithTag("ticket_queue").fetchSemanticsNodes().isNotEmpty()
                }
            }.isSuccess
            shot(scenario, if (landed) "merge-03-landed-command.png" else "merge-03-still-merged-dialog.png")
        }
    }

    private fun shot(scenario: ActivityScenario<MainActivity>, name: String) {
        scenario.onActivity { activity ->
            val view = activity.window.decorView
            val bmp = Bitmap.createBitmap(
                view.width.coerceAtLeast(1),
                view.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            view.draw(Canvas(bmp))
            val outDir = File("build/reports/tests/hud-capture").apply { mkdirs() }
            FileOutputStream(File(outDir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
