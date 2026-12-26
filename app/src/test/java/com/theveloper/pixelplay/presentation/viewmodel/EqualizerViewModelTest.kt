package com.theveloper.pixelplay.presentation.viewmodel

import android.content.Context
import android.media.AudioManager
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.MainCoroutineExtension
import com.theveloper.pixelplay.data.equalizer.EqualizerManager
import com.theveloper.pixelplay.data.equalizer.EqualizerPreset
import com.theveloper.pixelplay.data.preferences.EqualizerPreferencesRepository
import com.theveloper.pixelplay.data.preferences.EqualizerViewMode
import com.theveloper.pixelplay.data.service.player.DualPlayerEngine
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainCoroutineExtension::class)
class EqualizerViewModelTest {

    @Test
    fun `unrelated flow emission during debounce window does not overwrite pending band edit`() = runTest {
        val bassBoostEnabledFlow = MutableStateFlow(false)
        val viewModel = createViewModel(bassBoostEnabledFlow = bassBoostEnabledFlow)
        runCurrent()

        // Drag band 2 to +7 within the 150ms debounce window
        viewModel.setBandLevel(2, 7)
        assertThat(viewModel.uiState.value.bandLevels[2]).isEqualTo(7)

        // Emit an unrelated preference change before the debounce finishes
        advanceTimeBy(50)
        bassBoostEnabledFlow.value = true
        runCurrent()

        assertThat(viewModel.uiState.value.bassBoostEnabled).isTrue()
        assertThat(viewModel.uiState.value.bandLevels[2]).isEqualTo(7)
        assertThat(viewModel.uiState.value.currentPreset).isEqualTo(EqualizerPreset.custom(viewModel.uiState.value.bandLevels))

        advanceUntilIdle()
    }

    @Test
    fun `system volume shows the level that was really set`() = runTest {
        val audioManager = createAudioManager()
        val viewModel = createViewModel(audioManager = audioManager)
        runCurrent()
        assertThat(viewModel.systemVolumeLevels).isEqualTo(15)

        viewModel.setSystemVolume(0.36f)
        runCurrent()

        verify { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0) }
        assertThat(viewModel.systemVolume.value).isWithin(0.0001f).of(5f / 15f)

        advanceUntilIdle()
    }

    private fun createAudioManager(): AudioManager = mockk(relaxed = true) {
        every { getStreamVolume(AudioManager.STREAM_MUSIC) } returns 5
        every { getStreamMaxVolume(AudioManager.STREAM_MUSIC) } returns 15
    }

    private fun createViewModel(
        bassBoostEnabledFlow: MutableStateFlow<Boolean> = MutableStateFlow(false),
        audioManager: AudioManager = createAudioManager()
    ): EqualizerViewModel {
        val bandLevelsFlow = MutableStateFlow(List(10) { 0 })
        val equalizerManager = mockk<EqualizerManager>(relaxed = true) {
            every { isAttached } returns true
            every { bandLevels } returns bandLevelsFlow
            every { setBandLevel(any(), any()) } answers {
                val idx = firstArg<Int>()
                val level = secondArg<Int>()
                val updated = bandLevelsFlow.value.toMutableList().apply { set(idx, level) }
                bandLevelsFlow.value = updated
            }
            every { isBassBoostSupported() } returns true
            every { isVirtualizerSupported() } returns true
            every { isLoudnessEnhancerSupported() } returns true
        }

        val prefsRepo = mockk<EqualizerPreferencesRepository>(relaxed = true) {
            every { equalizerEnabledFlow } returns MutableStateFlow(true)
            every { equalizerPresetFlow } returns MutableStateFlow("flat")
            every { equalizerCustomBandsFlow } returns MutableStateFlow(List(10) { 0 })
            every { this@mockk.bassBoostEnabledFlow } returns bassBoostEnabledFlow
            every { bassBoostStrengthFlow } returns MutableStateFlow(0)
            every { virtualizerEnabledFlow } returns MutableStateFlow(false)
            every { virtualizerStrengthFlow } returns MutableStateFlow(0)
            every { loudnessEnhancerEnabledFlow } returns MutableStateFlow(false)
            every { loudnessEnhancerStrengthFlow } returns MutableStateFlow(0)
            every { bassBoostDismissedFlow } returns MutableStateFlow(false)
            every { virtualizerDismissedFlow } returns MutableStateFlow(false)
            every { loudnessDismissedFlow } returns MutableStateFlow(false)
            every { equalizerViewModeFlow } returns MutableStateFlow(EqualizerViewMode.SLIDERS)
            every { customPresetsFlow } returns MutableStateFlow(emptyList())
            every { pinnedPresetsFlow } returns MutableStateFlow(emptyList())
        }

        val dualPlayerEngine = mockk<DualPlayerEngine>(relaxed = true) {
            every { activeAudioSessionId } returns MutableStateFlow(0)
        }
        val context = mockk<Context>(relaxed = true) {
            every { getSystemService(Context.AUDIO_SERVICE) } returns audioManager
        }

        return EqualizerViewModel(
            equalizerManager = equalizerManager,
            equalizerPreferencesRepository = prefsRepo,
            dualPlayerEngine = dualPlayerEngine,
            context = context
        )
    }
}
