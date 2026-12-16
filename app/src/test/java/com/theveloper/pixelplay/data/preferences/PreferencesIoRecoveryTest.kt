package com.theveloper.pixelplay.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.google.gson.Gson
import com.theveloper.pixelplay.data.backup.history.BackupHistoryRepository
import com.theveloper.pixelplay.data.security.SecretStore
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class PreferencesIoRecoveryTest {

    private fun failingDataStore(): DataStore<Preferences> {
        val dataStore = mockk<DataStore<Preferences>>()
        every { dataStore.data } returns flow { throw IOException("corrupted pb") }
        return dataStore
    }

    @Test
    fun `preference repositories recover from IOException by emitting defaults`() = runTest {
        val ds = failingDataStore()
        val secretStore = mockk<SecretStore>(relaxed = true)

        val userRepo = UserPreferencesRepository(ds, Json)
        val aiRepo = AiPreferencesRepository(ds, secretStore)
        val eqRepo = EqualizerPreferencesRepository(ds, Json)
        val themeRepo = ThemePreferencesRepository(ds)
        val backupHistoryRepo = BackupHistoryRepository(ds, Gson())

        assertEquals(NavBarStyle.DEFAULT, userRepo.navBarStyleFlow.first())
        assertEquals(emptySet<String>(), userRepo.allowedDirectoriesFlow.first())
        assertEquals("ANDROID_AICORE", aiRepo.aiProvider.first())
        assertFalse(eqRepo.equalizerEnabledFlow.first())
        assertEquals(AppThemeMode.FOLLOW_SYSTEM, themeRepo.appThemeModeFlow.first())
        assertTrue(backupHistoryRepo.historyFlow.first().isEmpty())
    }
}
