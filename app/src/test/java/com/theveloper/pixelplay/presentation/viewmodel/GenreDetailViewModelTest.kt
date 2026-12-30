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

    private fun song(id: String, tag: String?) =
        Song.emptySong().copy(id = id, title = "Song $id", artist = "Artist", album = "Album", genre = tag)

    private fun viewModel(route: String, genres: List<Genre>, songs: List<Song>): GenreDetailViewModel {
        val repository = mockk<MusicRepository>()
        every { repository.getGenres() } returns flowOf(genres)
        every { repository.getMusicByGenre(any()) } returns flowOf(songs)
        every { repository.getArtists() } returns flowOf(emptyList())
        return GenreDetailViewModel(
            musicRepository = repository,
            savedStateHandle = SavedStateHandle(mapOf("genreId" to route)),
            defaultDispatcher = testDispatcher
        )
    }

    private val library = listOf(
        Genre(id = "electronic", name = "Dance & Electronic"),
        Genre(id = "kpop", name = "K-Pop"),
        Genre(id = "pop", name = "Pop"),
        Genre(id = "rock", name = "Rock"),
        Genre(id = "world", name = "World"),
        Genre(id = "unknown", name = "Unknown")
    )

    @Test
    fun `the whole tag of a song opens the right genre`() = runTest(testDispatcher) {
        mapOf(
            "Pop/Rock; Pop" to "pop",
            "Asian Music, K-Pop" to "kpop",
            "Electro, Dance" to "electronic",
            "World; K-Pop" to "kpop",
            "Other" to "unknown"
        ).forEach { (tag, expected) ->
            val viewModel = viewModel(tag, library, listOf(song("1", tag)))
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.genre?.id).isEqualTo(expected)
        }
    }

    @Test
    fun `a genre of the user goes before the catalog group`() = runTest(testDispatcher) {
        val viewModel = viewModel("House", library + Genre(id = "house", name = "House"), listOf(song("1", "House")))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.genre?.id).isEqualTo("house")
    }

    @Test
    fun `filters narrow the list and can be cleared`() = runTest(testDispatcher) {
        val songs = listOf(song("1", "House"), song("2", "Techno/House"), song("3", "Dance"), song("4", null))
        val viewModel = viewModel("electronic", library, songs)
        advanceUntilIdle()

        val filters = viewModel.uiState.value.filters
        assertThat(filters).containsExactly(
            GenreFilter.BySubgenre("house", "House", 2),
            GenreFilter.BySubgenre("techno", "Techno", 1),
            GenreFilter.Guessed(1)
        ).inOrder()

        viewModel.selectFilter(filters.first())
        viewModel.updateSortOption(SortOption.TITLE)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.sortedSongs.map { it.id }).containsExactly("1", "2").inOrder()

        viewModel.selectFilter(GenreFilter.Guessed(1))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.songs.map { it.id }).containsExactly("4")

        viewModel.selectFilter(null)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.songs).hasSize(4)
    }

    @Test
    fun `opening from a subgenre tag selects its filter`() = runTest(testDispatcher) {
        val viewModel = viewModel("Techno", library, listOf(song("1", "House"), song("2", "Techno")))
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertThat(state.selectedFilter).isEqualTo(GenreFilter.BySubgenre("techno", "Techno", 1))
        assertThat(state.songs.map { it.id }).containsExactly("2")
    }
}
