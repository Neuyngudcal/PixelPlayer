package com.theveloper.pixelplay.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.Artist
import com.theveloper.pixelplay.data.model.Genre
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.repository.MusicRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GenreDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init accepts percent and plus characters without double URL decoding crash`() = runTest(testDispatcher) {
        val repository = mockk<MusicRepository>()
        val rawGenreId = "100% R&B+Soul"
        val genre = Genre(id = rawGenreId, name = rawGenreId)
        val song = Song.emptySong().copy(id = "1", title = "Track A", artist = "Artist A", album = "Album A")

        every { repository.getGenres() } returns flowOf(listOf(genre))
        every { repository.getMusicByGenre(rawGenreId) } returns flowOf(listOf(song))
        every { repository.getArtists() } returns flowOf(listOf(Artist(id = 1L, name = "Artist A", songCount = 1)))

        val viewModel = GenreDetailViewModel(
            musicRepository = repository,
            savedStateHandle = SavedStateHandle(mapOf("genreId" to rawGenreId)),
            defaultDispatcher = testDispatcher
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.error).isNull()
        assertThat(state.genre?.id).isEqualTo(rawGenreId)
        assertThat(state.songs).hasSize(1)
        assertThat(state.isLoadingSongs).isFalse()
    }

    @Test
    fun `updateSortOption updates sortOption and keeps loaded genre and songs intact`() = runTest(testDispatcher) {
        val repository = mockk<MusicRepository>()
        val genre = Genre(id = "electronic", name = "Electronic")
        val songB = Song.emptySong().copy(id = "2", title = "Zeta", artist = "Artist B", album = "Album B")
        val songA = Song.emptySong().copy(id = "1", title = "Alpha", artist = "Artist A", album = "Album A")

        every { repository.getGenres() } returns flowOf(listOf(genre))
        every { repository.getMusicByGenre("Electronic") } returns flowOf(listOf(songB, songA))
        every { repository.getArtists() } returns flowOf(emptyList())

        val viewModel = GenreDetailViewModel(
            musicRepository = repository,
            savedStateHandle = SavedStateHandle(mapOf("genreId" to "electronic")),
            defaultDispatcher = testDispatcher
        )

        advanceUntilIdle()

        viewModel.updateSortOption(SortOption.ALBUM)
        viewModel.updateSortOption(SortOption.TITLE)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.genre).isEqualTo(genre)
        assertThat(state.sortOption).isEqualTo(SortOption.TITLE)
        assertThat(state.isLoadingSongs).isFalse()
        assertThat(state.sortedSongs.map { it.title }).containsExactly("Alpha", "Zeta").inOrder()
    }
}
