package com.deathvalleyos.game

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput

/**
 * The submit button on the resolution note stays disabled until all four fields have content, so a
 * UI test that wants to grade a ticket has to write a note the way a player does.
 */
internal object NoteTestSupport {
    fun fillResolutionNote(rule: ComposeTestRule) {
        rule.onNodeWithTag("note_field_problem").performScrollTo().performTextInput("تعذر دخول المستخدم على الجهاز")
        rule.onNodeWithTag("note_field_cause").performScrollTo().performTextInput("سبب العطل توقف الخدمة وقفل الحساب")
        rule.onNodeWithTag("note_field_fix").performScrollTo().performTextInput("تم فحص الحساب وإصلاح الإعداد عبر الطرفية")
        rule.onNodeWithTag("note_field_verification").performScrollTo().performTextInput("تم التحقق من استقرار الخدمة بعد التنفيذ")
    }
}
