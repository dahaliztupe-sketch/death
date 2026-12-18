package com.deathvalleyos.game

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.GameStorageManager
import com.deathvalleyos.game.sim.ArchiveStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The win condition is one rule: survive to month 60 of 60. Not the end of any chapter, not a good
 * score, and never a run that already ended on a failure meter. These cases pin the rule itself and
 * the two places that act on it: the archive entry and the victory banner.
 */
class CampaignVictoryTest {

    private fun finished(chapter: Chapter, month: Int, beat: LoopBeat = LoopBeat.CHAPTER_COMPLETE): RunState =
        SimEngine.createNewRun(seedCode = "WIN-1").copy(
            chapter = chapter,
            lastCompletedChapter = chapter,
            month = month,
            beat = beat,
        )

    @Test
    fun `finishing the last chapter at month sixty is a victory`() {
        val won = finished(Chapter.LEGACY, BalanceConfig.FULL_CAMPAIGN_MONTHS)
        assertTrue("60 of 60 in the last chapter wins", SimEngine.isCampaignVictory(won))
    }

    @Test
    fun `finishing an earlier chapter is a milestone, not a victory`() {
        assertFalse(
            "closing the garage chapter is not winning the campaign",
            SimEngine.isCampaignVictory(finished(Chapter.GARAGE, 12)),
        )
        assertFalse(
            "the same is true of every middle chapter",
            SimEngine.isCampaignVictory(finished(Chapter.OPEN_DESERT, 42)),
        )
    }

    @Test
    fun `month sixty in the last chapter but not finished is not a victory yet`() {
        val stillPlaying = finished(Chapter.LEGACY, BalanceConfig.FULL_CAMPAIGN_MONTHS, beat = LoopBeat.TICKET_QUEUE)
        assertFalse("the campaign is won when the chapter closes", SimEngine.isCampaignVictory(stillPlaying))
    }

    @Test
    fun `a run that ended on a failure meter never counts as a victory`() {
        val dead = finished(Chapter.LEGACY, BalanceConfig.FULL_CAMPAIGN_MONTHS).copy(
            gameOver = true,
            ending = com.deathvalleyos.game.sim.FailureEnding.CASH_DEPLETION,
        )
        assertFalse("a failure ending outranks the month count", SimEngine.isCampaignVictory(dead))
    }

    @Test
    fun `the archive records a win only for the sixtieth month of the last chapter`() {
        val manager = manager()
        val won = finished(Chapter.LEGACY, BalanceConfig.FULL_CAMPAIGN_MONTHS)
        val entry = manager.computeTerminalArchiveUpdate(won, ArchiveStore())
        assertNotNull("a finished campaign writes an archive entry", entry)
        val stored = entry!!.entries.first { it.finalMonth == BalanceConfig.FULL_CAMPAIGN_MONTHS }
        assertTrue("and marks it as a won campaign", stored.wonCampaign)

        val milestone = finished(Chapter.GARAGE, 12)
        assertNull(
            "an earlier chapter close is not a terminal entry at all",
            manager.computeTerminalArchiveUpdate(milestone, ArchiveStore()),
        )
    }

    @Test
    fun `a run that ends in failure is archived without a win`() {
        val manager = manager()
        val dead = finished(Chapter.VALLEY, 20, beat = LoopBeat.GAME_OVER).copy(
            gameOver = true,
            ending = com.deathvalleyos.game.sim.FailureEnding.TEAM_REVOLT,
        )
        val entry = manager.computeTerminalArchiveUpdate(dead, ArchiveStore())
        assertNotNull("a failed run is still recorded", entry)
        assertFalse("but never as a win", entry!!.entries.first().wonCampaign)
    }

    private fun manager(): GameStorageManager {
        val dir = java.io.File(System.getProperty("java.io.tmpdir"), "dvos-victory-test")
        dir.mkdirs()
        return GameStorageManager(dir)
    }
}
