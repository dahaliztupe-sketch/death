package com.deathvalleyos.game

import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertTrue

/**
 * A control that is "displayed" can still be a 4dp sliver at the bottom edge of a card, which is
 * what the ticket sheet's finishing actions were: they measured 4dp tall and every
 * `assertIsDisplayed` in the suite passed them. Assert the room a finger needs instead of a
 * non-zero rect.
 */
fun ComposeTestRule.assertTappableHeight(tag: String, minHeight: Int = 40) {
    val rect = onNodeWithTag(tag).getBoundsInRoot()
    assertTrue(
        "$tag has ${rect.height.value}dp of visible height, needs at least ${minHeight}dp " +
            "(bounds in root: $rect)",
        rect.height.value >= minHeight.toFloat(),
    )
}
