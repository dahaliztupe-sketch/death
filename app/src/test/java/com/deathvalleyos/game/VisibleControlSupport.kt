package com.deathvalleyos.game

import androidx.compose.ui.test.ComposeTestRule
import androidx.compose.ui.test.fetchSemanticsNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue

/**
 * A control that is "displayed" can still be a 4dp sliver at the bottom edge of a card, which is
 * what the ticket sheet's finishing actions were before this check existed: they measured 4dp tall
 * and every `assertIsDisplayed` in the suite passed them. Assert the room a finger needs instead of
 * a non-zero rect.
 */
fun ComposeTestRule.assertTappableHeight(tag: String, minHeight: Int = 40) {
    val node = onNodeWithTag(tag).fetchSemanticsNode()
    val density = density.density
    val heightDp = node.boundsInRoot.height / density
    assertTrue(
        "$tag has ${heightDp}dp of visible height, needs at least ${minHeight}dp " +
            "(rect in root: ${node.boundsInRoot})",
        heightDp >= minHeight.dp.value,
    )
}
