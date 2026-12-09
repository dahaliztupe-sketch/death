package com.deathvalleyos.game.sim

/**
 * Pure deterministic Mulberry32 PRNG.
 * No Math.random, no System.currentTimeMillis, no hidden global state.
 * The 32-bit state integer lives inside RunState.rngState and serializes with every save.
 */
object Mulberry32 {
    data class RandResult<T>(val value: T, val nextState: Long)

    fun seedFromCode(seedCode: String): Long {
        var hash = 0x811c9dc5L
        val normalized = seedCode.trim().ifEmpty { "DVOS-01" }
        for (ch in normalized) {
            hash = hash xor ch.code.toLong()
            hash = (hash * 0x01000193L) and 0xFFFFFFFFL
        }
        return if (hash == 0L) 0x6D2B79F5L else hash
    }

    fun nextUnit(state: Long): RandResult<Double> {
        val nextState = (state + 0x6D2B79F5L) and 0xFFFFFFFFL
        var t = nextState
        t = ((t xor (t ushr 15)) * (t or 1L)) and 0xFFFFFFFFL
        t = (t xor ((t + ((t xor (t ushr 7)) * (t or 61L))) and 0xFFFFFFFFL)) and 0xFFFFFFFFL
        val out = (t xor (t ushr 14)) and 0xFFFFFFFFL
        val unit = out.toDouble() / 4294967296.0
        return RandResult(unit, nextState)
    }

    fun nextInt(state: Long, boundExclusive: Int): RandResult<Int> {
        require(boundExclusive > 0) { "boundExclusive must be > 0" }
        val r = nextUnit(state)
        val idx = (r.value * boundExclusive).toInt().coerceIn(0, boundExclusive - 1)
        return RandResult(idx, r.nextState)
    }
}
