package com.theveloper.pixelplay.presentation.viewmodel

import android.content.Context
import com.theveloper.pixelplay.MainCoroutineExtension
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.preferences.PlaylistPreferencesRepository
import com.theveloper.pixelplay.data.repository.MusicRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainCoroutineExtension::class)
class SongRemovalStateHolderTest {

    private fun createHolder(
        musicRepository: MusicRepository = mockk(relaxed = true),
        playlistPreferencesRepository: PlaylistPreferencesRepository = mockk(relaxed = true),
        libraryStateHolder: LibraryStateHolder = mockk(relaxed = true),
    ): SongRemovalStateHolder {
        return SongRemovalStateHolder(
            musicRepository = musicRepository,
            metadataEditStateHolder = mockk(relaxed = true),
            playlistPreferencesRepository = playlistPreferencesRepository,
            libraryStateHolder = libraryStateHolder,
            playbackStateHolder = mockk(relaxed = true),
            multiSelectionStateHolder = mockk(relaxed = true),
            context = mockk<Context>(relaxed = true),
        )
    }

    @Test
    fun `removeSongFromLibrary skips deleteById on non-numeric song ID without throwing`() = runTest {
        val musicRepository = mockk<MusicRepository>(relaxed = true)
        val playlistPreferencesRepository = mockk<PlaylistPreferencesRepository>(relaxed = true)
        val libraryStateHolder = mockk<LibraryStateHolder>(relaxed = true)
        val holder = createHolder(
            musicRepository = musicRepository,
            playlistPreferencesRepository = playlistPreferencesRepository,
            libraryStateHolder = libraryStateHolder,
        )
        val cloudSong = Song.emptySong().copy(id = "telegram:12345")

        holder.removeSongFromLibrary(cloudSong)

        coVerify(exactly = 1) { libraryStateHolder.removeSong("telegram:12345") }
        coVerify(exactly = 0) { musicRepository.deleteById(any()) }
        coVerify(exactly = 1) { playlistPreferencesRepository.removeSongFromAllPlaylists("telegram:12345") }
    }

    @Test
    fun `removeSongFromLibrary calls deleteById on numeric song ID`() = runTest {
        val musicRepository = mockk<MusicRepository>(relaxed = true)
        val playlistPreferencesRepository = mockk<PlaylistPreferencesRepository>(relaxed = true)
        val libraryStateHolder = mockk<LibraryStateHolder>(relaxed = true)
        val holder = createHolder(
            musicRepository = musicRepository,
            playlistPreferencesRepository = playlistPreferencesRepository,
            libraryStateHolder = libraryStateHolder,
        )
        val localSong = Song.emptySong().copy(id = "42")

        holder.removeSongFromLibrary(localSong)

        coVerify(exactly = 1) { libraryStateHolder.removeSong("42") }
        coVerify(exactly = 1) { musicRepository.deleteById(42L) }
        coVerify(exactly = 1) { playlistPreferencesRepository.removeSongFromAllPlaylists("42") }
    }
}
