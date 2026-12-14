package com.deathvalleyos.game

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.GameStorageManager
import com.deathvalleyos.game.state.SaveCodec
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The manifest promises minSdk 24 (Android 7.0) while every other Robolectric test runs on SDK 36,
 * so nothing checked that the app's own Android-dependent code still works on the floor it claims.
 * This class runs the save layer on API 24 and API 27 (his own phone class) so the claim is tested,
 * not assumed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 27])
class AndroidFloorSaveSmokeTest {

    private fun storage(): GameStorageManager {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return GameStorageManager(File(context.filesDir, "floor_saves"))
    }

    @Test
    fun `a run survives save, reload and schema check on the floor`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = storage()
        val run = SimEngine.createNewRun("FLOOR-24").copy(cash = 42_000)

        val saved = runBlocking { storage.persistRun(run) }
        assertTrue("persistRun failed on SDK ${android.os.Build.VERSION.SDK_INT}: ${saved.exceptionOrNull()}", saved.isSuccess)

        val reloaded = storage.loadInitialBundle(context).uiState.runState
        assertEquals(run.month, reloaded.month)
        assertEquals(run.chapter, reloaded.chapter)
        assertEquals(run.cash, reloaded.cash)
        assertEquals(run.seedCode, reloaded.seedCode)
        assertEquals(BalanceConfig.SCHEMA_VERSION, reloaded.schemaVersion)
    }

    @Test
    fun `settings and archive survive save and reload on the floor`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = storage()
        val settings = com.deathvalleyos.game.state.SettingsState()

        assertTrue(runBlocking { storage.persistSettings(settings) }.isSuccess)
        val archive = com.deathvalleyos.game.sim.ArchiveStore()
        assertTrue(runBlocking { storage.persistArchive(archive) }.isSuccess)

        val bundle = storage.loadInitialBundle(context)
        assertEquals(settings.loopMode, bundle.uiState.settings.loopMode)
        assertTrue(bundle.uiState.archive.entries.isEmpty())
    }

    @Test
    fun `an encoded run decodes to the same values on the floor`() {
        val run = SimEngine.createNewRun("FLOOR-CODEC").copy(cash = 7_500, techDebt = 12)
        val json = SaveCodec.encodeRun(run)
        val decoded = SaveCodec.decodeRun(json)
        assertTrue("decode failed on SDK ${android.os.Build.VERSION.SDK_INT}", decoded is SaveCodec.LoadResult.Success)
        val restored = (decoded as SaveCodec.LoadResult.Success).value
        assertEquals(run.cash, restored.cash)
        assertEquals(run.techDebt, restored.techDebt)
        assertEquals(run.month, restored.month)
    }
}
