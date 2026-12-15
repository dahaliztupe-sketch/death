package com.deathvalleyos.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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

/** Scratch capture harness: writes real decorView pixels so the HUD can be inspected by eye. */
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

    @Test fun `capture large font`() {
        capture("hud-360x640-rtl-1.3.png", 1.3f, cycleSpeed = false, openHub = false)
    }

    @Test fun `capture speed 2x`() {
        capture("hud-360x640-rtl-1.0-speed2x.png", 1f, cycleSpeed = true, openHub = false)
    }

    @Test fun `capture department hub`() {
        capture("hub-360x640-rtl-1.0.png", 1f, cycleSpeed = false, openHub = true)
    }

    private fun capture(name: String, scale: Float, cycleSpeed: Boolean, openHub: Boolean) {
        RuntimeEnvironment.setFontScale(scale)
        try {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            File(ctx.filesDir, "dvos_saves").deleteRecursively()
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                rule.waitForIdle()
                rule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
                rule.waitForIdle()
                if (cycleSpeed) {
                    rule.onNodeWithTag("clock_speed_button").performClick()
                    rule.waitForIdle()
                }
                if (openHub) {
                    rule.onNodeWithTag("nav_departments").performClick()
                    rule.waitForIdle()
                }
                scenario.onActivity { activity ->
                    val view = activity.window.decorView
                    val bmp = Bitmap.createBitmap(
                        view.width.coerceAtLeast(1),
                        view.height.coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888,
                    )
                    view.draw(Canvas(bmp))
                    val outDir = File("build/reports/tests/hud-capture").apply { mkdirs() }
                    FileOutputStream(File(outDir, name)).use {
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
            }
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}
