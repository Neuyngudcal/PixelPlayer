package com.theveloper.pixelplay.data.service.player

import android.content.Context
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Album
import com.theveloper.pixelplay.data.model.Artist
import com.theveloper.pixelplay.data.model.Playlist
import com.theveloper.pixelplay.data.preferences.PlaylistPreferencesRepository
import com.theveloper.pixelplay.data.repository.MusicRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class QueueSourceNameResolverTest {

    private val context = mockk<Context> {
        every { getString(R.string.recently_played_queue_name) } returns "Recently Played"
    }
    private val album = mockk<Album> { every { title } returns "5SOS5" }
    private val artist = mockk<Artist> { every { name } returns "5 Seconds of Summer" }
    private val playlist = mockk<Playlist> {
        every { id } returns "p1"
        every { name } returns "Road trip"
    }
    private val musicRepository = mockk<MusicRepository> {
        every { getAlbumById(any()) } returns flowOf(null)
        every { getAlbumById(7L) } returns flowOf(album)
        every { getArtistById(8L) } returns flowOf(artist)
    }
    private val playlistRepository = mockk<PlaylistPreferencesRepository> {
        every { userPlaylistsFlow } returns flowOf(listOf(playlist))
    }
    private val resolver = QueueSourceNameResolver(context, musicRepository, playlistRepository)

    @Test
    fun `album, artist and playlist contexts use their own names`() = runTest {
        assertThat(resolver.resolve("album", "7")).isEqualTo("5SOS5")
        assertThat(resolver.resolve("artist", "8")).isEqualTo("5 Seconds of Summer")
        assertThat(resolver.resolve("playlist", "p1")).isEqualTo("Road trip")
    }

    @Test
    fun `built-in contexts use the names of the phone UI`() = runTest {
        assertThat(resolver.resolve("favorites", null)).isEqualTo("Liked Songs")
        assertThat(resolver.resolve("all_songs", null)).isEqualTo("All Songs")
        assertThat(resolver.resolve("recent", null)).isEqualTo("Recently Played")
    }

    @Test
    fun `unknown or deleted sources fall back to the library`() = runTest {
        assertThat(resolver.resolve(null, null)).isEqualTo("Library")
        assertThat(resolver.resolve("album", "404")).isEqualTo("Library")
        assertThat(resolver.resolve("album", "not-a-number")).isEqualTo("Library")
        assertThat(resolver.resolve("playlist", "deleted")).isEqualTo("Library")
    }
}
