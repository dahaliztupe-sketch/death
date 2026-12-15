package com.deathvalleyos.game

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDisplayed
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
     * The quick-draft chips have to draft: one tap per field fills that field, and once all four
     * are filled the submit button becomes usable.
     */
    @Test
    fun `one tap on each quick draft chip fills all four note fields`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

            var ancestor = composeRule.onNodeWithTag("resolve_note").fetchSemanticsNode()
            repeat(9) { depth ->
                println(
                    "ANC$depth ${ancestor.boundsInRoot} " +
                        "tag=${ancestor.config.getOrNull(SemanticsProperties.TestTag)}",
                )
                ancestor = ancestor.parent ?: return@repeat
            }

            // Scroll to the element below each chip so the chip itself ends up in the middle of the
            // window. Scrolling straight to the chip leaves it on the bottom edge, where it is
            // clipped and a tap misses it.
            listOf(
                Triple("note_chip_problem_0", "note_field_problem", "note_field_cause"),
                Triple("note_chip_cause_0", "note_field_cause", "note_field_fix"),
                Triple("note_chip_fix_0", "note_field_fix", "note_field_verification"),
                Triple("note_chip_verification_0", "note_field_verification", "submit_resolution_button"),
            ).forEach { (chipTag, fieldTag, anchorBelow) ->
                NoteTestSupport.scrollNoteIntoView(composeRule, anchorBelow)
                composeRule.waitForIdle()
                if (!composeRule.onNodeWithTag(chipTag).isDisplayed()) {
                    NoteTestSupport.scrollNoteIntoView(composeRule, chipTag)
                    composeRule.waitForIdle()
                }
                val chip = composeRule.onNodeWithTag(chipTag)
                val chipRect = chip.fetchSemanticsNode().boundsInRoot
                assertTrue("$chipTag not on screen after scrolling; rect=$chipRect", chip.isDisplayed())
                chip.performClick()
                composeRule.waitForIdle()
                assertTrue(
                    "$chipTag tap left $fieldTag empty",
                    fieldText(fieldTag).isNotBlank(),
                )
            }

            composeRule.onNodeWithTag("submit_resolution_button").assertIsEnabled()
        }
    }

    /**
     * Same chip, clicked through its semantics action instead of a touch tap.
     */
    @Test
    fun `quick draft chip fills its field when clicked through its semantics action`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

            NoteTestSupport.scrollNoteIntoView(composeRule, "note_chip_problem_0")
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
