package com.deathvalleyos.game.state

import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.RunState

/**
 * Sequential upgrades from every older save schema to the current one.
 *
 * A campaign is hours of a player's time, so an older save is upgraded, not thrown away. Each
 * version has its own step: it bumps the schema and puts the state into the shape that version's
 * consumers expect. The repairs are about transient screens, not archaeology: a save written before
 * a screen existed cannot be sitting in the middle of that screen, so any transient field the newer
 * build would read must start empty, and the beat must not point at a screen whose state is gone.
 *
 * Only a version listed in [breakingVersions] is refused, because upgrading it would invent
 * progress the player never made.
 */
internal object SaveMigrations {

    /** Older than this, the state cannot be upgraded without inventing data. */
    const val MIN_MIGRATABLE_VERSION = 1

    /** Versions whose meaning changed so much that the campaign cannot be carried over. */
    private val breakingVersions: Set<Int> = emptySet()

    /** Beats that only make sense while a shift is loaded. */
    private val shiftBeats: Set<LoopBeat> = setOf(
        LoopBeat.TICKET_OPEN,
        LoopBeat.SOP_BINDER,
        LoopBeat.DEVICE_CONSOLE,
        LoopBeat.REMOTE_DESKTOP,
        LoopBeat.ADUC_PANEL,
        LoopBeat.EMPLOYEE_CHAT,
        LoopBeat.FIREWALL_SIEM,
        LoopBeat.RESOLVE_NOTE,
        LoopBeat.TICKET_GRADE,
    )

    fun canMigrate(fromVersion: Int): Boolean =
        fromVersion >= MIN_MIGRATABLE_VERSION && fromVersion !in breakingVersions

    fun noticeAr(fromVersion: Int): String =
        "تم ترقية حفظك من الإصدار ${fromVersion} إلى الإصدار الحالي، وحملتك مستمرة من حيث توقفت."

    /**
     * Walks the state up one version at a time. Callers must check [canMigrate] first; a version
     * that cannot be migrated is refused rather than half-upgraded.
     */
    fun migrate(state: RunState): RunState {
        var current = state
        var guard = 0
        while (current.schemaVersion < BalanceConfig.SCHEMA_VERSION && guard < 64) {
            guard++
            current = stepFrom(current.schemaVersion, current)
        }
        return current.copy(schemaVersion = BalanceConfig.SCHEMA_VERSION)
    }

    /** One version forward. Exposed so a test can prove the chain never skips a step. */
    internal fun stepOnce(state: RunState): RunState = stepFrom(state.schemaVersion, state)

    private fun stepFrom(fromVersion: Int, state: RunState): RunState = when (fromVersion) {
        1 -> state.copy(schemaVersion = 2)
        2 -> state.copy(schemaVersion = 3, activeBoardMeeting = null)
        3 -> state.copy(schemaVersion = 4, activeEconomicShock = null)
        4 -> state.copy(schemaVersion = 5, activeEdgeRescue = null)
        5 -> state.copy(schemaVersion = 6).let(::clearShift)
        6 -> state.copy(schemaVersion = 7)
        7 -> state.copy(schemaVersion = 8, automationCredits = 0, completedWalkthroughSteps = emptyList())
            .let(::settleShift)
        else -> state.copy(schemaVersion = BalanceConfig.SCHEMA_VERSION)
    }

    /** Before the shift kernel existed there is no shift to resume, whatever the beat says. */
    private fun clearShift(state: RunState): RunState {
        val next = state.copy(activeShift = null, activeTicketId = null)
        return if (next.beat in shiftBeats) next.copy(beat = LoopBeat.TICKET_QUEUE) else next
    }

    /** A save from before the stage walkthrough has a shift but no stage progress to resume. */
    private fun settleShift(state: RunState): RunState {
        val shift = state.activeShift ?: return clearShift(state)
        val settled = shift.copy(
            activeTicketStageIndex = 0,
            stageCompletedFlags = emptyList(),
            activeSlaEscalationBannerAr = "",
        )
        return state.copy(
            activeShift = settled,
            activeTicketId = settled.activeTicket?.id,
        )
    }
}
