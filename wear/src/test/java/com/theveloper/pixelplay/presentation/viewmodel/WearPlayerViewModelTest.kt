package com.theveloper.pixelplay.presentation.viewmodel

import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.WearFavoriteSyncRepository
import com.theveloper.pixelplay.data.WearLocalPlayerRepository
import com.theveloper.pixelplay.data.WearLocalPlayerState
import com.theveloper.pixelplay.data.WearPlaybackController
import com.theveloper.pixelplay.data.WearStateRepository
import com.theveloper.pixelplay.data.WearTransferRepository
import com.theveloper.pixelplay.data.WearVolumeRepository
import com.theveloper.pixelplay.shared.WearVolumeState
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WearPlayerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        stateRepository: WearStateRepository = WearStateRepository(),
        playbackController: WearPlaybackController = mockk(relaxed = true),
    ): WearPlayerViewModel {
        val localPlayerRepository = mockk<WearLocalPlayerRepository>(relaxed = true)
        every { localPlayerRepository.isLocalPlaybackActive } returns MutableStateFlow(false)
        every { localPlayerRepository.localQueueState } returns MutableStateFlow(com.theveloper.pixelplay.data.WearLocalQueueState())
        every { localPlayerRepository.localPlayerState } returns MutableStateFlow(WearLocalPlayerState())
        every { localPlayerRepository.localAlbumArt } returns MutableStateFlow(null)
        every { localPlayerRepository.localPaletteSeedArgb } returns MutableStateFlow(null)
        every { localPlayerRepository.localThemePalette } returns MutableStateFlow(null)

        val transferRepository = mockk<WearTransferRepository>(relaxed = true)
        every { transferRepository.localSongs } returns emptyFlow()

        val volumeRepository = mockk<WearVolumeRepository>(relaxed = true)
        every { volumeRepository.watchVolumeState } returns MutableStateFlow(WearVolumeState())
        every { volumeRepository.watchAudioRoutes } returns MutableStateFlow(emptyList())

        val favoriteSyncRepository = mockk<WearFavoriteSyncRepository>(relaxed = true)

        return WearPlayerViewModel(
            stateRepository = stateRepository,
            playbackController = playbackController,
            localPlayerRepository = localPlayerRepository,
            transferRepository = transferRepository,
            volumeRepository = volumeRepository,
            favoriteSyncRepository = favoriteSyncRepository,
        )
    }

    @Test
    fun sleepTimerActions_updateSharedUiStateAndDispatchCommandsWhenConnected() = runTest {
        val stateRepository = WearStateRepository().apply { setPhoneConnected(true) }
        val playbackController = mockk<WearPlaybackController>(relaxed = true)
        every { playbackController.setSleepTimerDuration(any()) } just runs
        every { playbackController.setSleepTimerEndOfTrack(any()) } just runs
        every { playbackController.cancelSleepTimer() } just runs

        val viewModel = createViewModel(stateRepository, playbackController)

        viewModel.setSleepTimerDuration(15)
        assertThat(viewModel.sleepTimerUiState.value).isEqualTo(
            WearSleepTimerUiState(mode = WearSleepTimerMode.DURATION, durationMinutes = 15)
        )
        verify(exactly = 1) { playbackController.setSleepTimerDuration(15) }

        viewModel.setSleepTimerEndOfTrack(true)
        assertThat(viewModel.sleepTimerUiState.value).isEqualTo(
            WearSleepTimerUiState(mode = WearSleepTimerMode.END_OF_TRACK, durationMinutes = 0)
        )
        verify(exactly = 1) { playbackController.setSleepTimerEndOfTrack(true) }

        viewModel.cancelSleepTimer()
        assertThat(viewModel.sleepTimerUiState.value).isEqualTo(
            WearSleepTimerUiState(mode = WearSleepTimerMode.OFF, durationMinutes = 0)
        )
        verify(exactly = 1) { playbackController.cancelSleepTimer() }
    }

    @Test
    fun sleepTimerDuration_ignoredWhenPhoneDisconnectedOrNonPositive() = runTest {
        val stateRepository = WearStateRepository().apply { setPhoneConnected(false) }
        val playbackController = mockk<WearPlaybackController>(relaxed = true)
        val viewModel = createViewModel(stateRepository, playbackController)

        viewModel.setSleepTimerDuration(10)
        assertThat(viewModel.sleepTimerUiState.value.mode).isEqualTo(WearSleepTimerMode.OFF)

        stateRepository.setPhoneConnected(true)
        viewModel.setSleepTimerDuration(0)
        assertThat(viewModel.sleepTimerUiState.value.mode).isEqualTo(WearSleepTimerMode.OFF)
        verify(exactly = 0) { playbackController.setSleepTimerDuration(any()) }
    }
}
