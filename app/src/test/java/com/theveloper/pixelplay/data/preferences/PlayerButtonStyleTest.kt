package com.theveloper.pixelplay.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class PlayerButtonStyleTest {

    @Test
    fun `the chosen styles are stored and reach the player`(@TempDir tempDir: Path) = runTest {
        val repository = UserPreferencesRepository(
            dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { tempDir.resolve("settings.preferences_pb").toFile() }
            ),
            json = Json
        )
        val defaults = repository.lyricsUiPreferencesFlow.first()
        assertThat(defaults.playerButtonStyle).isEqualTo(PlayerButtonStyle.BLENDED)
        assertThat(defaults.multicolorPlaybackButtons).isFalse()

        repository.setPlayerButtonStyle(PlayerButtonStyle.SOLID)
        repository.setMulticolorPlaybackButtons(true)

        assertThat(repository.playerButtonStyleFlow.first()).isEqualTo(PlayerButtonStyle.SOLID)
        assertThat(repository.multicolorPlaybackButtonsFlow.first()).isTrue()
        val changed = repository.lyricsUiPreferencesFlow.first()
        assertThat(changed.playerButtonStyle).isEqualTo(PlayerButtonStyle.SOLID)
        assertThat(changed.multicolorPlaybackButtons).isTrue()
    }

    @Test
    fun `an unknown stored style falls back to blended`() {
        assertThat(PlayerButtonStyle.fromStored("auto")).isEqualTo(PlayerButtonStyle.BLENDED)
        assertThat(PlayerButtonStyle.fromStored(null)).isEqualTo(PlayerButtonStyle.BLENDED)
        assertThat(PlayerButtonStyle.fromStored("solid")).isEqualTo(PlayerButtonStyle.SOLID)
    }
}
