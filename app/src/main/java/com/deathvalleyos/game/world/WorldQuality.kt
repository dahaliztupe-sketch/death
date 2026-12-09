package com.deathvalleyos.game.world

/**
 * Pure World Quality contract & frame-time probe (Section 13).
 * - Quality modes: HIGH (3D GLES primitives) or OFF (2D equal Compose Canvas fallback).
 * - Discards 45 warmup frames, samples 90 frames, computes median, degrades if > 22ms.
 * - Forced OFF when reducedMotion is enabled, GLES is unavailable, or user prefers 2D.
 */
enum class WorldQuality {
    HIGH,
    OFF,
}

object WorldQualityPolicy {
    const val WARMUP_DISCARD_FRAMES = 45
    const val SAMPLE_WINDOW_FRAMES = 90
    const val DEGRADE_THRESHOLD_MS = 22.0

    fun shouldDegrade(medianMs: Double, thresholdMs: Double = DEGRADE_THRESHOLD_MS): Boolean =
        medianMs > thresholdMs

    fun resolveInitialQuality(
        hasGles20: Boolean,
        reducedMotion: Boolean,
        force2D: Boolean,
    ): WorldQuality {
        if (!hasGles20 || reducedMotion || force2D) return WorldQuality.OFF
        return WorldQuality.HIGH
    }

    fun medianOf(samples: List<Double>): Double {
        if (samples.isEmpty()) return 0.0
        val sorted = samples.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        } else {
            sorted[mid]
        }
    }
}

class FrameTimeProbe(
    private val discardCount: Int = WorldQualityPolicy.WARMUP_DISCARD_FRAMES,
    private val sampleCount: Int = WorldQualityPolicy.SAMPLE_WINDOW_FRAMES,
    private val thresholdMs: Double = WorldQualityPolicy.DEGRADE_THRESHOLD_MS,
) {
    private var totalFramesSeen = 0
    private val collected = mutableListOf<Double>()

    @Volatile
    var degraded: Boolean = false
        private set

    @Volatile
    var lastMedianMs: Double = 0.0
        private set

    @Synchronized
    fun recordFrameMs(frameMs: Double): WorldQuality? {
        if (degraded) return WorldQuality.OFF
        totalFramesSeen++
        if (totalFramesSeen <= discardCount) return null
        collected += frameMs
        if (collected.size < sampleCount) return null

        val median = WorldQualityPolicy.medianOf(collected)
        lastMedianMs = median
        collected.clear()
        return if (WorldQualityPolicy.shouldDegrade(median, thresholdMs)) {
            degraded = true
            WorldQuality.OFF
        } else {
            WorldQuality.HIGH
        }
    }

    @Synchronized
    fun reset() {
        totalFramesSeen = 0
        collected.clear()
        degraded = false
        lastMedianMs = 0.0
    }
}
