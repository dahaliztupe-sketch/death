package com.deathvalleyos.game

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The resolution note is worth 20% of a ticket's grade. Submitting it empty used to be a single tap
 * that lost all of it with no warning; the submit button now stays disabled until the four fields
 * have content, with the reason shown next to it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-ldrtl-w360dp-h640dp")
class NoteSubmitGatingTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun `submit stays disabled and explains itself until all four note fields have content`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_resolve_note_button").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("resolve_note").assertIsDisplayed()
            composeRule.onNodeWithTag("note_submit_blocked_hint").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("submit_resolution_button").assertIsNotEnabled()

            composeRule.onNodeWithTag("note_field_problem").performScrollTo()
                .performTextInput("تعذر دخول المستخدم على الجهاز")
            composeRule.onNodeWithTag("note_field_cause").performScrollTo()
                .performTextInput("سبب العطل توقف الخدمة وقفل الحساب")
            composeRule.onNodeWithTag("note_field_fix").performScrollTo()
                .performTextInput("تم فحص الحساب وإصلاح الإعداد عبر الطرفية")
            composeRule.onNodeWithTag("submit_resolution_button").assertIsNotEnabled()

            composeRule.onNodeWithTag("note_field_verification").performScrollTo()
                .performTextInput("تم التحقق من استقرار الخدمة بعد التنفيذ")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("submit_resolution_button").assertIsEnabled()
        }
    }
}
