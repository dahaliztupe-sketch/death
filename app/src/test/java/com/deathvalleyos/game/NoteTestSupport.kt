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
 * The note form scrolls inside its own screen. `performScrollTo` only scrolls the nearest scrollable
 * ancestor, and for a chip that is the chip row itself, which scrolls sideways and never brings the
 * chip into view, so the form has to be scrolled first, the way a thumb would.
 */
internal object NoteTestSupport {

    fun scrollNoteIntoView(rule: ComposeTestRule, tag: String) {
        // On a tall window the note's context and submit are pinned outside the scrolling form, so
        // there is nothing to scroll; on a short one everything scrolls together.
        runCatching { rule.onNodeWithTag("note_form_scroll").performScrollToNode(hasTestTag(tag)) }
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
