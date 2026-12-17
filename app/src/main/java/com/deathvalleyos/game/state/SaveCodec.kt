package com.deathvalleyos.game.state

import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.RunState
import com.squareup.moshi.Moshi
import java.io.File

/**
 * Single versioned local save path (Section 3.3 & 10.1).
 * Uses atomic write-then-rename and validates schemaVersion using KSP-generated Moshi adapters.
 */
object SaveCodec {
    private val moshi: Moshi = Moshi.Builder().build()

    private val runAdapter = moshi.adapter(RunState::class.java)
    private val settingsAdapter = moshi.adapter(SettingsState::class.java)
    private val archiveAdapter = moshi.adapter(ArchiveStore::class.java)

    sealed class LoadResult<out T> {
        /** [migratedFrom] is the schema the save was upgraded from, or null for a current save. */
        data class Success<T>(val value: T, val migratedFrom: Int? = null) : LoadResult<T>()
        data object Missing : LoadResult<Nothing>()
        data class LegacyMigrated(val fromSchemaVersion: Int, val noticeAr: String) : LoadResult<Nothing>()
        data class Corrupt(val reasonAr: String) : LoadResult<Nothing>()
    }

    fun encodeRun(state: RunState): String = runAdapter.toJson(state)

    fun decodeRun(json: String): LoadResult<RunState> = try {
        val parsed = runAdapter.fromJson(json)
        if (parsed == null) {
            LoadResult.Corrupt("ملف الحفظ فارغ أو تالف.")
        } else if (parsed.schemaVersion > BalanceConfig.SCHEMA_VERSION) {
            LoadResult.Corrupt("إصدار الحفظ أحدث من هذه النسخة.")
        } else if (parsed.schemaVersion < BalanceConfig.SCHEMA_VERSION) {
            if (!SaveMigrations.canMigrate(parsed.schemaVersion)) {
                LoadResult.LegacyMigrated(
                    fromSchemaVersion = parsed.schemaVersion,
                    noticeAr = "هذا الحفظ من إصدار قديم لا يمكن ترقيته؛ بدأت جولة جديدة مع الإبقاء على الأرشيف والإعدادات.",
                )
            } else {
                LoadResult.Success(SaveMigrations.migrate(parsed), migratedFrom = parsed.schemaVersion)
            }
        } else {
            LoadResult.Success(parsed)
        }
    } catch (_: Exception) {
        LoadResult.Corrupt("تعذّر قراءة ملف الحفظ المحلي.")
    }

    fun writeRunAtomic(file: File, state: RunState): Result<Unit> = runCatching {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(encodeRun(state), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun readRun(file: File): LoadResult<RunState> {
        if (!file.exists()) return LoadResult.Missing
        return try {
            decodeRun(file.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            LoadResult.Corrupt("تعذّر فتح ملف الحفظ من الذاكرة المحلية.")
        }
    }

    fun writeSettingsAtomic(file: File, settings: SettingsState): Result<Unit> = runCatching {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(settingsAdapter.toJson(settings), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun readSettings(file: File): SettingsState {
        if (!file.exists()) return SettingsState()
        return runCatching {
            settingsAdapter.fromJson(file.readText(Charsets.UTF_8)) ?: SettingsState()
        }.getOrDefault(SettingsState())
    }

    fun writeArchiveAtomic(file: File, store: ArchiveStore): Result<Unit> = runCatching {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(archiveAdapter.toJson(store), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun readArchive(file: File): ArchiveStore {
        if (!file.exists()) return ArchiveStore()
        return runCatching {
            archiveAdapter.fromJson(file.readText(Charsets.UTF_8)) ?: ArchiveStore()
        }.getOrDefault(ArchiveStore())
    }
}
