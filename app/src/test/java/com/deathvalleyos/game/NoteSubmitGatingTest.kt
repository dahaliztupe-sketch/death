package com.deathvalleyos.game

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertTrue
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

    private fun openNoteFromFirewallTab() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_first_run_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_next_ticket_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tool_tab_firewall").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fw_open_note_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("resolve_note").assertIsDisplayed()
    }

    private fun fieldText(tag: String): String =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    @Test
    fun `submit stays disabled and explains itself until all four note fields have content`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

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

    /**
     * Diagnostic for the quick-draft chips: one tap should put the chip's phrase into its field.
     * If this fails, the chips are not drafting anything for a player either.
     */
    @Test
    fun `one tap on each quick draft chip fills all four note fields`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

            val noteBounds = composeRule.onNodeWithTag("resolve_note").fetchSemanticsNode().boundsInRoot
            val fieldBounds = composeRule.onNodeWithTag("note_field_problem").fetchSemanticsNode().boundsInRoot
            val rowBounds = composeRule.onNodeWithTag("note_chip_problem_row").fetchSemanticsNode().boundsInRoot
            val chip0 = composeRule.onNodeWithTag("note_chip_problem_0").fetchSemanticsNode()
            val chip1 = composeRule.onNodeWithTag("note_chip_problem_1").fetchSemanticsNode()
            val layout = "note=$noteBounds field=$fieldBounds row=$rowBounds " +
                "chip0=${chip0.boundsInRoot} placed0=${chip0.layoutInfo.isPlaced} " +
                "chip1=${chip1.boundsInRoot} placed1=${chip1.layoutInfo.isPlaced}"
            val chip = composeRule.onNodeWithTag("note_chip_problem_0").performScrollTo()
            val chipBounds = chip.fetchSemanticsNode().boundsInRoot
            assertTrue(
                "chip bounds after scrollTo were $chipBounds; $layout",
                chipBounds.left >= 0f && chipBounds.top >= 0f,
            )
            chip.performClick()
            composeRule.waitForIdle()
            assertTrue(
                "problem chip tap at $chipBounds left the problem field empty",
                fieldText("note_field_problem").isNotBlank(),
            )

            composeRule.onNodeWithTag("note_chip_cause_0").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(
                "cause chip tap left the cause field empty",
                fieldText("note_field_cause").isNotBlank(),
            )

            composeRule.onNodeWithTag("note_chip_fix_0").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(
                "fix chip tap left the fix field empty",
                fieldText("note_field_fix").isNotBlank(),
            )

            composeRule.onNodeWithTag("note_chip_verification_0").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(
                "verification chip tap left the verification field empty",
                fieldText("note_field_verification").isNotBlank(),
            )

            composeRule.onNodeWithTag("submit_resolution_button").assertIsEnabled()
        }
    }

    /**
     * Same chip, clicked through its semantics action instead of a touch tap. If this fills the
     * field while the touch version above does not, the chip is covered or clipped on screen.
     */
    @Test
    fun `quick draft chip fills its field when clicked through its semantics action`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

            composeRule.onNodeWithTag("note_chip_problem_0").performScrollTo()
                .performSemanticsAction(SemanticsActions.OnClick)
            composeRule.waitForIdle()
            assertTrue(
                "semantics click on the problem chip left the field empty",
                fieldText("note_field_problem").isNotBlank(),
            )
        }
    }
}
