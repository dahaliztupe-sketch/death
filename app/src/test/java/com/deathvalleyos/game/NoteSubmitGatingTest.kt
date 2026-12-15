package com.deathvalleyos.game

import androidx.compose.ui.semantics.SemanticsActions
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

    @org.junit.Before
    fun setUp() {
        TestCloudHarness.installSignedInTestSession()
    }

    @org.junit.After
    fun tearDown() {
        TestCloudHarness.reset()
    }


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
            composeRule.onNodeWithTag("note_submit_blocked_hint").assertIsDisplayed()
            composeRule.onNodeWithTag("submit_resolution_button").assertIsNotEnabled()

            composeRule.onNodeWithTag("note_field_problem")
                .performTextInput("تعذر دخول المستخدم على الجهاز")
            composeRule.onNodeWithTag("note_field_cause")
                .performTextInput("سبب العطل توقف الخدمة وقفل الحساب")
            composeRule.onNodeWithTag("note_field_fix")
                .performTextInput("تم فحص الحساب وإصلاح الإعداد عبر الطرفية")
            composeRule.onNodeWithTag("submit_resolution_button").assertIsNotEnabled()

            composeRule.onNodeWithTag("note_field_verification")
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

            // The note is taller than the phone window, so each chip has to be scrolled into view
            // before it can be clicked. The tap itself is covered by the test below, which uses a
            // real touch on the first chip.
            listOf(
                Triple("note_chip_problem_0", "note_field_problem", "note_field_cause"),
                Triple("note_chip_cause_0", "note_field_cause", "note_field_fix"),
                Triple("note_chip_fix_0", "note_field_fix", "note_field_verification"),
                Triple("note_chip_verification_0", "note_field_verification", "refuse_escalate_button"),
            ).forEach { (chipTag, fieldTag, anchorBelow) ->
                NoteTestSupport.scrollNoteIntoView(composeRule, anchorBelow)
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(chipTag).performSemanticsAction(SemanticsActions.OnClick)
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
     * A real finger on the first quick-draft chip, not its click action: the chip has to be
     * reachable and tappable on screen.
     */
    @Test
    fun `tapping a quick draft chip on screen fills its field`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

            NoteTestSupport.scrollNoteIntoView(composeRule, "note_chip_problem_0")
            composeRule.waitForIdle()
            val chip = composeRule.onNodeWithTag("note_chip_problem_0")
            val chipRect = chip.fetchSemanticsNode().boundsInRoot
            assertTrue("problem chip not on screen; rect=$chipRect", chip.isDisplayed())
            chip.performClick()
            composeRule.waitForIdle()
            assertTrue(
                "tapping the problem chip on screen left the field empty",
                fieldText("note_field_problem").isNotBlank(),
            )
        }
    }

    /**
     * The note is the tallest screen in the loop. On a 360x640 phone it has to be visible when it
     * opens, not sit below the office map with the player wondering whether the tap did anything.
     */
    @Test
    fun `opening the note shows its first field without scrolling`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

            val noteRect = composeRule.onNodeWithTag("resolve_note").fetchSemanticsNode().boundsInRoot
            val fieldRect = composeRule.onNodeWithTag("note_field_problem").fetchSemanticsNode().boundsInRoot
            assertTrue(
                "note=$noteRect problem field=$fieldRect: the note opens with its field off screen",
                composeRule.onNodeWithTag("note_field_problem").isDisplayed(),
            )
        }
    }

    /**
     * The note is the core action of a shift, so its screen carries the ticket context, the form and
     * the submit button without the player hunting for any of them.
     */
    @Test
    fun `the note screen shows its context, form and submit without scrolling`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openNoteFromFirewallTab()

            listOf(
                "note_sla_clock" to "the ticket clock",
                "note_field_problem" to "the first note field",
                "note_submit_blocked_hint" to "the reason the note cannot be submitted",
                "submit_resolution_button" to "the submit button",
            ).forEach { (tag, what) ->
                val rect = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                assertTrue("$what is off screen at rect=$rect", composeRule.onNodeWithTag(tag).isDisplayed())
            }
        }
    }
}
