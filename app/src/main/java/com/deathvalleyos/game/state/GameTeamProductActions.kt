package com.deathvalleyos.game.state

import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ProductSprintType
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class GameTeamProductActions(
    private val audio: GameAudioAndHaptics,
    private val uiState: MutableStateFlow<GameUiState>,
    private val enqueuePersistRun: (RunState) -> Unit,
    private val emitCinematicMoment: (
        kind: CinematicEventKind,
        titleAr: String,
        subtitleAr: String,
        impactBadgeAr: String?,
        isCritical: Boolean,
    ) -> Unit,
) {

    fun fulfillPromise(personId: String, promiseTitle: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canFulfillPromise(current.runState, personId, promiseTitle)) return@update current
            val next = SimEngine.fulfillPromise(current.runState, personId, promiseTitle)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.TEAM to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)
        emitCinematicMoment(
            CinematicEventKind.MILESTONE_ACHIEVED,
            TagAr.CINEMATIC_MILESTONE_TITLE,
            "تم الوفاء بوعد: $promiseTitle",
            TagAr.TEAM_FULFILL_PROMISE_CTA,
            false,
        )
    }

    fun holdTeamCheckIn(personId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canHoldTeamCheckIn(current.runState, personId)) return@update current
            val next = SimEngine.holdTeamCheckIn(current.runState, personId)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates + (AppDestination.TEAM to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)
    }

    fun runProductSprint(sprintType: ProductSprintType) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canRunProductSprint(current.runState, sprintType)) return@update current
            val next = SimEngine.runProductSprint(current.runState, sprintType)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.PRODUCT_TECH to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS) +
                    (AppDestination.ANALYTICS to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)
    }
}
