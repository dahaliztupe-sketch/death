package com.deathvalleyos.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
class WorkstationNativeAuditTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Test fun normalTicket() = audit(false)
    @Test fun crisisTicket() = audit(true)

    private fun audit(crisis: Boolean) {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(ctx.filesDir, "dvos_saves")
        dir.deleteRecursively()
        val ticket = if (crisis) TicketData.findById("tkt_g_04_sync_and_share")!! else null
        if (ticket != null) {
            dir.mkdirs()
            val base = SimEngine.createNewRun("CRISIS-CONSOLE")
            val run = base.copy(month = 4, activeTicketId = ticket.id, activeShift = base.activeShift?.copy(
                month = 4, queueTicketIds = listOf(ticket.id, "tkt_g_07_vpn_desk", "tkt_g_08_finance_read"),
                activeTicket = ticket,
            ))
            check(SaveCodec.writeRunAtomic(File(dir, "run_v1.json"), run).isSuccess)
        }
        val prefix = if (crisis) "crisis" else "normal"
        val results = mutableListOf<String>()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var activity: MainActivity
            scenario.onActivity { activity = it }
            fun click(tag: String) {
                rule.onNodeWithTag(tag).performScrollTo().performClick()
                rule.waitForIdle()
            }
            fun take(screen: String, vararg tags: String) {
                val bmp = rule.runOnUiThread {
                    val view = activity.window.decorView
                    Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
                }
                val out = File("build/reports/tests/screenshots")
                out.mkdirs()
                File(out, "$prefix-$screen.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                for (tag in tags) {
                    val node = rule.onAllNodesWithTag(tag).fetchSemanticsNodes()
                    if (node.size == 1) {
                        val b = rule.onNodeWithTag(tag).getBoundsInRoot()
                        results += "$tag: ${(b.bottom - b.top).value}dp $b"
                    } else results += "$tag: ${node.size} matches"
                }
            }
            if (ticket == null) {
                click("start_first_run_button")
                click("open_next_ticket_button")
            } else click("ticket_card_${ticket.id}")
            click("tool_tab_console")
            take("console", "device_console", "terminal_input", "terminal_run_button", "console_back_button", "console_open_note_button")
            click("tool_tab_rdp")
            take("remote", "remote_desktop_view", "rdp_back_button", "rdp_open_note_button", "rdp_toggle_vpn_button", "rdp_fix_dns_button")
            click("tool_tab_aduc")
            take("ad", "aduc_panel_view", "aduc_search_input", "aduc_back_button", "aduc_open_note_button")
            click("tool_tab_chat")
            take("employee", "employee_chat_view", "chat_ask_symptom", "chat_back_button", "chat_open_note_button")
        }
        throw AssertionError("PIXEL EVIDENCE: $prefix " + results.joinToString(" | "))
    }
}
