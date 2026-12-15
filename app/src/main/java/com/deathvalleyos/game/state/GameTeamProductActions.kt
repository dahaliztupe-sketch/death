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

    fun hireSpecialist(candidateId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canHireSpecialist(current.runState, candidateId)) return@update current
            val next = SimEngine.hireSpecialist(current.runState, candidateId)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.TEAM to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        val hired = resolved.people.firstOrNull { it.id == candidateId }
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)
        if (hired != null) {
            emitCinematicMoment(
                CinematicEventKind.MILESTONE_ACHIEVED,
                TagAr.TEAM_RECRUIT_SECTION_TITLE,
                "انضم ${hired.nameAr} (${hired.roleKind.titleAr}) إلى طاقم الشركة.",
                TagAr.TEAM_HIRE_CTA,
                false,
            )
        }
    }

    fun trainSpecialist(personId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canTrainSpecialist(current.runState, personId)) return@update current
            val next = SimEngine.trainSpecialist(current.runState, personId)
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

    fun assignSpecialistToRoom(personId: String, roomId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.assignSpecialistToRoom(current.runState, personId, roomId)
            if (next == current.runState) return@update current
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates + (AppDestination.TEAM to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.MAP_PIN_SELECT, settingsUsed)
        enqueuePersistRun(resolved)
    }

    fun toggleRestSpecialist(personId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.toggleRestSpecialist(current.runState, personId)
            if (next == current.runState) return@update current
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates + (AppDestination.TEAM to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, settingsUsed)
        enqueuePersistRun(resolved)
    }

    fun resolveTeamRequest(chooseOptionA: Boolean) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canResolveTeamRequestOption(current.runState, chooseOptionA)) return@update current
            val next = SimEngine.resolveTeamRequest(current.runState, chooseOptionA)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.TEAM to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)
    }
}
