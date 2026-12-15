package com.deathvalleyos.game

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput

/**
 * Helpers for the resolution note.
 *
 * The note is taller than the phone window, so its fields and the quick-draft chips sit below the
 * fold. `performScrollTo` only scrolls the nearest scrollable ancestor, and for a chip that is the
 * chip row itself, which scrolls sideways and never brings the chip into view. Scrolling the screen
 * first is what a player does with their thumb.
 */
internal object NoteTestSupport {

    fun scrollNoteIntoView(rule: ComposeTestRule, tag: String) {
        rule.onNodeWithTag("command_screen").performScrollToNode(hasTestTag(tag))
    }

    fun fillResolutionNote(rule: ComposeTestRule) {
        listOf(
            "note_field_problem" to "تعذر دخول المستخدم على الجهاز",
            "note_field_cause" to "سبب العطل توقف الخدمة وقفل الحساب",
            "note_field_fix" to "تم فحص الحساب وإصلاح الإعداد عبر الطرفية",
            "note_field_verification" to "تم التحقق من استقرار الخدمة بعد التنفيذ",
        ).forEach { (tag, text) ->
            scrollNoteIntoView(rule, tag)
            rule.onNodeWithTag(tag).performScrollTo().performTextInput(text)
        }
    }
}
