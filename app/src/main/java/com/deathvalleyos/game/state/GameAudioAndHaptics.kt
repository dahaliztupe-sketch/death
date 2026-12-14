package com.deathvalleyos.game.state

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.Collections
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Interactive procedural PCM SFX engine + Danger/Commit haptics.
 * Differentiates Decisions, Events, Notifications, and UI navigation cues.
 * Zero external audio assets required; zero network calls.
 */
class GameAudioAndHaptics(private val context: Context) {

    enum class SoundCategory {
        DECISIONS,
        EVENTS,
        NOTIFICATIONS,
        UI,
    }

    enum class Cue(val category: SoundCategory) {
        // UI & Map interactions
        UI_TAP(SoundCategory.UI),
        MAP_PIN_SELECT(SoundCategory.UI),

        // Decisions
        CARD_SNAP(SoundCategory.DECISIONS),
        DECISION_CALM(SoundCategory.DECISIONS),
        DECISION_STRAIN(SoundCategory.DECISIONS),
        DECISION_CRITICAL(SoundCategory.DECISIONS),
        RECEIPT_STAMP(SoundCategory.DECISIONS),
        METER_TICK(SoundCategory.DECISIONS),
        COUNTER_STOP(SoundCategory.DECISIONS),

        // Events
        EVENT_RIVAL_COUNTER(SoundCategory.EVENTS),
        EVENT_EXPANSION(SoundCategory.EVENTS),
        CHAPTER_CLOSE(SoundCategory.EVENTS),

        // Notifications & Alerts
        NOTIFICATION_MESSAGE(SoundCategory.NOTIFICATIONS),
        NOTIFICATION_URGENT(SoundCategory.NOTIFICATIONS),
        DANGER_ALERT(SoundCategory.NOTIFICATIONS),

        // Workstation & Live Day Cues
        RDP_CONNECT(SoundCategory.EVENTS),
        ADUC_MUTATION(SoundCategory.DECISIONS),
        CHAT_REPLY(SoundCategory.NOTIFICATIONS),
        SLA_TICK_WARNING(SoundCategory.NOTIFICATIONS),
        WORKDAY_END(SoundCategory.EVENTS),
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(2))

    private val historyLock = Any()
    private val _playedCues = Collections.synchronizedList(mutableListOf<Cue>())

    @Volatile
    var isUnlocked: Boolean = false
        private set

    @Volatile
    var lastPlayedCue: Cue? = null
        private set

    fun playedCueSnapshot(): List<Cue> = synchronized(historyLock) { _playedCues.toList() }

    fun unlockOnFirstGesture() {
        isUnlocked = true
    }

    fun isCueAllowed(cue: Cue, settings: SettingsState): Boolean =
        Companion.isCueAllowed(cue, settings)

    fun playCue(cue: Cue, settings: SettingsState) {
        if (!isUnlocked || !isCueAllowed(cue, settings)) return
        dispatchCue(cue)
    }

    fun playCue(cue: Cue, muted: Boolean) {
        if (muted || !isUnlocked) return
        dispatchCue(cue)
    }

    private fun dispatchCue(cue: Cue) {
        lastPlayedCue = cue
        synchronized(historyLock) {
            _playedCues.add(cue)
            if (_playedCues.size > 40) {
                _playedCues.removeAt(0)
            }
        }
        scope.launch {
            runCatching {
                val pcm = synthesizeCuePcm(cue)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                try {
                    if (track.state == AudioTrack.STATE_INITIALIZED) {
                        track.write(pcm, 0, pcm.size)
                        track.play()
                        delay((pcm.size * 1000L / SAMPLE_RATE) + 25L)
                    }
                } finally {
                    runCatching { track.release() }
                }
            }
        }
    }

    fun vibrateCommit(reducedMotion: Boolean) {
        if (reducedMotion) return
        triggerHaptic(durationMs = 24L, amplitude = 90)
    }

    fun vibrateDanger(reducedMotion: Boolean) {
        if (reducedMotion) return
        triggerHaptic(durationMs = 55L, amplitude = 170)
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic(durationMs: Long, amplitude: Int) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    companion object {
        const val SAMPLE_RATE = 22050

        fun isCueAllowed(cue: Cue, settings: SettingsState): Boolean {
            if (settings.soundMuted) return false
            return when (cue.category) {
                SoundCategory.DECISIONS -> settings.sfxDecisionsEnabled
                SoundCategory.EVENTS -> settings.sfxEventsEnabled
                SoundCategory.NOTIFICATIONS -> settings.sfxNotificationsEnabled
                SoundCategory.UI -> settings.sfxDecisionsEnabled || settings.sfxEventsEnabled || settings.sfxNotificationsEnabled
            }
        }

        /**
         * Pure multi-tone & enveloped PCM synthesizer for all interactive cues.
         * Safely callable from JVM unit tests without Android audio hardware.
         */
        fun synthesizeCuePcm(cue: Cue): ShortArray {
            return when (cue) {
                Cue.UI_TAP -> renderSegments(
                    listOf(Segment(780.0, 1170.0, 28, 32.0, 0.45)),
                )
                Cue.MAP_PIN_SELECT -> renderSegments(
                    listOf(
                        Segment(580.0, 870.0, 30, 18.0, 0.55),
                        Segment(870.0, 1160.0, 35, 16.0, 0.50),
                    ),
                )
                Cue.CARD_SNAP, Cue.DECISION_CALM -> renderSegments(
                    listOf(
                        Segment(360.0, 540.0, 42, 16.0, 0.72),
                        Segment(540.0, 810.0, 52, 12.0, 0.65),
                    ),
                )
                Cue.DECISION_STRAIN -> renderSegments(
                    listOf(
                        Segment(270.0, 405.0, 50, 12.0, 0.72),
                        Segment(215.0, 322.0, 55, 10.0, 0.68),
                    ),
                )
                Cue.DECISION_CRITICAL -> renderSegments(
                    listOf(
                        Segment(290.0, 145.0, 55, 11.0, 0.85),
                        Segment(220.0, 110.0, 75, 9.0, 0.85),
                    ),
                )
                Cue.METER_TICK -> renderSegments(
                    listOf(Segment(620.0, 930.0, 35, 22.0, 0.55)),
                )
                Cue.COUNTER_STOP -> renderSegments(
                    listOf(
                        Segment(510.0, 765.0, 45, 14.0, 0.65),
                        Segment(680.0, 1020.0, 60, 11.0, 0.62),
                    ),
                )
                Cue.RECEIPT_STAMP -> renderSegments(
                    listOf(
                        Segment(145.0, 92.0, 80, 14.0, 0.90),
                        Segment(420.0, 630.0, 35, 24.0, 0.50),
                    ),
                )
                Cue.NOTIFICATION_MESSAGE -> renderSegments(
                    listOf(
                        Segment(660.0, 990.0, 70, 10.0, 0.65),
                        Segment(880.0, 1320.0, 95, 8.0, 0.65),
                    ),
                )
                Cue.NOTIFICATION_URGENT -> renderSegments(
                    listOf(
                        Segment(520.0, 780.0, 65, 10.0, 0.82),
                        Segment(390.0, 585.0, 65, 10.0, 0.80),
                        Segment(520.0, 780.0, 85, 8.0, 0.82),
                    ),
                )
                Cue.DANGER_ALERT -> renderSegments(
                    listOf(
                        Segment(220.0, 185.0, 100, 6.0, 0.88),
                        Segment(200.0, 165.0, 110, 5.5, 0.85),
                    ),
                )
                Cue.EVENT_RIVAL_COUNTER -> renderSegments(
                    listOf(
                        Segment(330.0, 495.0, 65, 10.0, 0.72),
                        Segment(440.0, 660.0, 65, 10.0, 0.72),
                        Segment(660.0, 990.0, 95, 7.5, 0.75),
                    ),
                )
                Cue.EVENT_EXPANSION -> renderSegments(
                    listOf(
                        Segment(440.0, 660.0, 65, 10.0, 0.72),
                        Segment(554.0, 831.0, 65, 10.0, 0.72),
                        Segment(659.0, 988.0, 70, 9.0, 0.74),
                        Segment(880.0, 1320.0, 110, 6.5, 0.76),
                    ),
                )
                Cue.CHAPTER_CLOSE -> renderSegments(
                    listOf(
                        Segment(440.0, 660.0, 90, 7.0, 0.75),
                        Segment(554.0, 880.0, 110, 6.0, 0.78),
                        Segment(659.0, 1318.0, 140, 4.5, 0.80),
                    ),
                )
                Cue.RDP_CONNECT -> renderSegments(
                    listOf(
                        Segment(480.0, 720.0, 40, 16.0, 0.62),
                        Segment(640.0, 960.0, 50, 14.0, 0.68),
                        Segment(960.0, 1440.0, 65, 11.0, 0.65),
                    ),
                )
                Cue.ADUC_MUTATION -> renderSegments(
                    listOf(
                        Segment(520.0, 780.0, 38, 18.0, 0.65),
                        Segment(780.0, 1040.0, 50, 14.0, 0.68),
                    ),
                )
                Cue.CHAT_REPLY -> renderSegments(
                    listOf(
                        Segment(740.0, 1110.0, 42, 16.0, 0.60),
                        Segment(980.0, 1470.0, 58, 13.0, 0.62),
                    ),
                )
                Cue.SLA_TICK_WARNING -> renderSegments(
                    listOf(
                        Segment(440.0, 660.0, 55, 11.0, 0.78),
                        Segment(330.0, 495.0, 65, 10.0, 0.75),
                    ),
                )
                Cue.WORKDAY_END -> renderSegments(
                    listOf(
                        Segment(587.0, 880.0, 75, 9.0, 0.68),
                        Segment(440.0, 659.0, 95, 7.0, 0.66),
                    ),
                )
            }
        }

        private data class Segment(
            val primaryHz: Double,
            val harmonicHz: Double,
            val durationMs: Int,
            val decay: Double,
            val gain: Double,
        )

        private fun renderSegments(segments: List<Segment>): ShortArray {
            val totalSamples = segments.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
            val out = ShortArray(totalSamples)
            var cursor = 0
            for (seg in segments) {
                val count = (SAMPLE_RATE * seg.durationMs) / 1000
                val attackSamples = (count / 8).coerceIn(1, 120)
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                    val env = attack * exp(-seg.decay * t)
                    val wave = 0.72 * sin(2.0 * PI * seg.primaryHz * t) +
                        0.28 * sin(2.0 * PI * seg.harmonicHz * t)
                    val sample = (wave * env * seg.gain * 15000.0).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                    out[cursor++] = sample
                }
            }
            return out
        }
    }
}
