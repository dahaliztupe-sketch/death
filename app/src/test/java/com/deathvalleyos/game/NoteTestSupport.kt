package com.deathvalleyos.game

import androidx.compose.ui.test.junit4.ComposeTestRule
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

    fun awaitNoteReady(rule: ComposeTestRule) {
        rule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                rule.onNodeWithTag("note_field_verification").fetchSemanticsNode().boundsInRoot.height > 0f
            }.getOrDefault(false)
        }
    }

    fun fillResolutionNote(rule: ComposeTestRule) {
        awaitNoteReady(rule)
        rule.onNodeWithTag("note_field_problem").performScrollTo().performTextInput("تعذر دخول المستخدم على الجهاز")
        rule.onNodeWithTag("note_field_cause").performScrollTo().performTextInput("سبب العطل توقف الخدمة وقفل الحساب")
        rule.onNodeWithTag("note_field_fix").performScrollTo().performTextInput("تم فحص الحساب وإصلاح الإعداد عبر الطرفية")
        rule.onNodeWithTag("note_field_verification").performScrollTo().performTextInput("تم التحقق من استقرار الخدمة بعد التنفيذ")
    }
}
