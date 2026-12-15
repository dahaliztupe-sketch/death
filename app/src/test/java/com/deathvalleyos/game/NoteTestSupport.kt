package com.deathvalleyos.game

import android.content.Context
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.state.SaveCodec
import com.deathvalleyos.game.state.SettingsState
import java.io.File
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput

/**
 * Helpers for the resolution note.
 *
 * The note panel is opened through an AnimatedContent transition, so for a moment it is still
 * measured at the size of the screen it replaced and its lower half (fields, quick-draft chips,
 * submit) is clipped to nothing. A test that reads or taps those nodes has to wait for the panel to
 * reach its final size first; a player sees the same thing for a quarter of a second.
 */
internal object NoteTestSupport {

    /**
     * Reduced motion makes the beat change instant, so a screen that needs more room than the one
     * it replaces is laid out at its own size straight away.
     */
    fun enableReducedMotion() {
        val filesDir = ApplicationProvider.getApplicationContext<Context>().filesDir
        val settingsFile = File(File(filesDir, "dvos_saves"), "settings_v1.json")
        SaveCodec.writeSettingsAtomic(settingsFile, SettingsState(reducedMotion = true))
    }

    fun awaitNoteReady(rule: ComposeTestRule) {
        // The panel opens inside an AnimatedContent transition: until that transition advances it is
        // still measured at the size of the screen it replaced, so its fields and chips are clipped
        // to nothing and a tap on them lands nowhere. Pump the transition clock until the panel has
        // its own height.
        repeat(12) {
            rule.waitForIdle()
            val height = runCatching {
                rule.onNodeWithTag("resolve_note").fetchSemanticsNode().boundsInRoot.height
            }.getOrDefault(0f)
            if (height > 400f) return
            runCatching { rule.mainClock.advanceTimeBy(200) }
        }
        rule.waitForIdle()
    }

    fun fillResolutionNote(rule: ComposeTestRule) {
        awaitNoteReady(rule)
        rule.onNodeWithTag("note_field_problem").performScrollTo().performTextInput("تعذر دخول المستخدم على الجهاز")
        rule.onNodeWithTag("note_field_cause").performScrollTo().performTextInput("سبب العطل توقف الخدمة وقفل الحساب")
        rule.onNodeWithTag("note_field_fix").performScrollTo().performTextInput("تم فحص الحساب وإصلاح الإعداد عبر الطرفية")
        rule.onNodeWithTag("note_field_verification").performScrollTo().performTextInput("تم التحقق من استقرار الخدمة بعد التنفيذ")
    }
}
