package com.theveloper.pixelplay.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.MainCoroutineExtension
import com.theveloper.pixelplay.data.model.TransitionMode
import com.theveloper.pixelplay.data.model.TransitionRule
import com.theveloper.pixelplay.data.model.TransitionSettings
import com.theveloper.pixelplay.data.repository.TransitionRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainCoroutineExtension::class)
class TransitionViewModelTest {

    @Test
    fun `saveSettings preserves isSaved true without being overwritten by loadSettings`() = runTest {
        val repository = mockk<TransitionRepository>(relaxed = true)
        val initialSettings = TransitionSettings(mode = TransitionMode.OVERLAP, durationMs = 2000)
        every { repository.getGlobalSettings() } returns flow {
            delay(100)
            emit(initialSettings)
        }

        val viewModel = TransitionViewModel(
            transitionRepository = repository,
            savedStateHandle = SavedStateHandle()
        )
        advanceUntilIdle()

        viewModel.updateDuration(4000)
        assertThat(viewModel.uiState.value.isSaved).isFalse()

        viewModel.saveSettings()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.isSaved).isTrue()
        coVerify(exactly = 1) {
            repository.saveGlobalSettings(initialSettings.copy(durationMs = 4000))
        }
    }

    @Test
    fun `saveSettings deletes playlist rule and marks saved when mode is NONE`() = runTest {
        val repository = mockk<TransitionRepository>(relaxed = true)
        val playlistId = "pl_1"
        val existingRule = TransitionRule(
            id = 1L,
            playlistId = playlistId,
            settings = TransitionSettings(mode = TransitionMode.OVERLAP, durationMs = 3000)
        )
        every { repository.getPlaylistDefaultRule(playlistId) } returns flowOf(existingRule)
        every { repository.getGlobalSettings() } returns flowOf(TransitionSettings())

        val viewModel = TransitionViewModel(
            transitionRepository = repository,
            savedStateHandle = SavedStateHandle(mapOf("playlistId" to playlistId))
        )
        advanceUntilIdle()

        viewModel.updateMode(TransitionMode.NONE)
        viewModel.saveSettings()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.isSaved).isTrue()
        assertThat(viewModel.uiState.value.useGlobalDefaults).isTrue()
        assertThat(viewModel.uiState.value.rule).isNull()
        coVerify(exactly = 1) { repository.deletePlaylistDefaultRule(playlistId) }
    }
}
