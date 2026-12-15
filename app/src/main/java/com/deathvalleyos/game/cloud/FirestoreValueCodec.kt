package com.deathvalleyos.game.cloud

import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.RunState
import com.squareup.moshi.Moshi

/**
 * Converts domain snapshots (RunState, ArchiveEntry) into native Firestore Maps/Lists
 * without storing JSON strings or explicit null map values.
 */
object FirestoreValueCodec {
    private val moshi: Moshi = Moshi.Builder().build()
    private val runAdapter = moshi.adapter(RunState::class.java)
    private val archiveEntryAdapter = moshi.adapter(ArchiveEntry::class.java)

    @Suppress("UNCHECKED_CAST")
    fun encodeRunToMap(state: RunState): Map<String, Any> {
        val raw = runAdapter.toJsonValue(state)
        return normalizeValue(raw) as? Map<String, Any> ?: emptyMap()
    }

    fun decodeRunFromMap(map: Map<String, Any?>): RunState? = runCatching {
        runAdapter.fromJsonValue(map)
    }.getOrNull()

    @Suppress("UNCHECKED_CAST")
    fun encodeArchiveEntryToMap(entry: ArchiveEntry): Map<String, Any> {
        val raw = archiveEntryAdapter.toJsonValue(entry)
        return normalizeValue(raw) as? Map<String, Any> ?: emptyMap()
    }

    fun decodeArchiveEntryFromMap(map: Map<String, Any?>): ArchiveEntry? = runCatching {
        archiveEntryAdapter.fromJsonValue(map)
    }.getOrNull()

    private fun normalizeValue(value: Any?): Any? = when (value) {
        null -> null
        is Boolean, is String, is Long, is Double -> value
        is Int -> value.toLong()
        is Float -> value.toDouble()
        is Short -> value.toLong()
        is Byte -> value.toLong()
        is Number -> value.toDouble()
        is Map<*, *> -> buildMap<String, Any> {
            value.forEach { (k, v) ->
                val key = k?.toString() ?: return@forEach
                val normalized = normalizeValue(v)
                if (normalized != null) {
                    put(key, normalized)
                }
            }
        }
        is Iterable<*> -> value.mapNotNull { normalizeValue(it) }
        else -> value.toString()
    }
}
