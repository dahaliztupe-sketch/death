package com.deathvalleyos.game.state

import android.app.Application
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class GameSettingsController(
    private val application: Application,
    private val storage: GameStorageManager,
    private val audio: GameAudioAndHaptics,
    private val uiState: MutableStateFlow<GameUiState>,
    private val enqueuePersistSettings: (SettingsState) -> Unit,
    private val enqueuePersistRun: (RunState) -> Unit,
) {

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }

    fun setReducedMotion(enabled: Boolean) = updateSettings { it.copy(reducedMotion = enabled) }

    fun setSoundMuted(muted: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(soundMuted = muted) }
        if (!muted) {
            audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, uiState.value.settings)
            uiState.update { it.copy(sfxNoticeAr = null) }
        }
    }

    fun setSfxDecisionsEnabled(enabled: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(sfxDecisionsEnabled = enabled) }
        if (enabled) audio.playCue(GameAudioAndHaptics.Cue.DECISION_CALM, uiState.value.settings)
    }

    fun setSfxEventsEnabled(enabled: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(sfxEventsEnabled = enabled) }
        if (enabled) audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, uiState.value.settings)
    }

    fun setSfxNotificationsEnabled(enabled: Boolean) {
        audio.unlockOnFirstGesture()
        updateSettings { it.copy(sfxNotificationsEnabled = enabled) }
        if (enabled) audio.playCue(GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE, uiState.value.settings)
    }

    fun previewSoundCue(cue: GameAudioAndHaptics.Cue) {
        audio.unlockOnFirstGesture()
        val settings = uiState.value.settings
        if (settings.soundMuted) {
            uiState.update { it.copy(sfxNoticeAr = TagAr.SETTINGS_SFX_MUTED_NOTE) }
            return
        }
        audio.playCue(cue, muted = false)
        uiState.update { it.copy(sfxNoticeAr = null) }
    }

    fun setCompactHqDuringTicket(enabled: Boolean) =
        updateSettings { it.copy(compactHqDuringTicket = enabled) }

    fun setAutoPauseOnEscalation(enabled: Boolean) =
        updateSettings { it.copy(autoPauseOnEscalation = enabled) }

    fun setLoopMode(mode: LoopMode) {
        updateSettings { it.copy(loopMode = mode) }
        var updatedRun: RunState? = null
        uiState.update { current ->
            val updated = current.runState.copy(loopMode = mode)
            updatedRun = updated
            current.copy(
                runState = updated,
                showFreeTextComposer = mode == LoopMode.FREE_TEXT_FIRST && updated.beat == LoopBeat.TICKET_QUEUE,
            )
        }
        updatedRun?.let(enqueuePersistRun)
    }

    private fun updateSettings(transform: (SettingsState) -> SettingsState) {
        var nextSettingsToSave: SettingsState? = null
        uiState.update { current ->
            val nextSettings = transform(current.settings)
            nextSettingsToSave = nextSettings
            current.copy(settings = nextSettings)
        }
        nextSettingsToSave?.let(enqueuePersistSettings)
    }
}
