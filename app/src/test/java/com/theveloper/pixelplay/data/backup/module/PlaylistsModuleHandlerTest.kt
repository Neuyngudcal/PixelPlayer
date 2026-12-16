package com.theveloper.pixelplay.data.backup.module

import android.content.Context
import com.google.gson.Gson
import com.theveloper.pixelplay.data.database.MusicDao
import com.theveloper.pixelplay.data.database.SongSummary
import com.theveloper.pixelplay.data.model.Playlist
import com.theveloper.pixelplay.data.preferences.PlaylistPreferencesRepository
import com.theveloper.pixelplay.data.preferences.UserPreferencesRepository
import com.theveloper.pixelplay.data.worker.SyncManager
import com.theveloper.pixelplay.data.worker.SyncProgress
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import javax.inject.Provider

class PlaylistsModuleHandlerTest {

    private fun createHandler(
        tempDir: java.io.File,
        musicDao: MusicDao,
        playlistPrefs: PlaylistPreferencesRepository
    ): PlaylistsModuleHandler {
        val context = mockk<Context>()
        every { context.filesDir } returns tempDir

        val userPrefs = mockk<UserPreferencesRepository>(relaxed = true)
        val syncManager = mockk<SyncManager>()
        every { syncManager.syncProgress } returns MutableStateFlow(SyncProgress())

        return PlaylistsModuleHandler(
            context = context,
            playlistPreferencesRepository = playlistPrefs,
            userPreferencesRepository = userPrefs,
            musicDao = musicDao,
            gson = Gson(),
            syncManagerProvider = Provider { syncManager }
        )
    }

    @Test
    fun `buildCloudSongIdSet returns empty set when cloud providers are removed`() = runTest {
        val tempDir = Files.createTempDirectory("playlists-cloud-ids-test").toFile()
        try {
            val musicDao = mockk<MusicDao>()
            val playlistPrefs = mockk<PlaylistPreferencesRepository>(relaxed = true)
            coEvery { playlistPrefs.getPlaylistsOnce() } returns emptyList()

            val handler = createHandler(tempDir, musicDao, playlistPrefs)
            val cloudIds = handler.buildCloudSongIdSet()

            assertTrue(cloudIds.isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `resolvePendingPlaylistsNow merges newly resolved songs without clobbering user edits`() = runTest {
        val tempDir = Files.createTempDirectory("playlists-merge-test").toFile()
        try {
            val musicDao = mockk<MusicDao>()
            // During initial restore: song "1" exists, song "2" is missing
            coEvery { musicDao.getAllLocalSongSummaries() } returns listOf(
                SongSummary(id = 100L, title = "Song One", artistName = "Artist A", albumName = "Album", duration = 180_000L)
            ) andThen listOf(
                SongSummary(id = 100L, title = "Song One", artistName = "Artist A", albumName = "Album", duration = 180_000L),
                SongSummary(id = 200L, title = "Song Two", artistName = "Artist B", albumName = "Album", duration = 200_000L)
            )

            val playlistPrefs = mockk<PlaylistPreferencesRepository>(relaxed = true)
            // After initial restore, user removed "100" and added "901", "902", "903"
            coEvery { playlistPrefs.getPlaylistsOnce() } returns listOf(
                Playlist(
                    id = "pl-1",
                    name = "Favorites Mix",
                    songIds = listOf("901", "902", "903"),
                    source = "LOCAL"
                )
            )

            val handler = createHandler(tempDir, musicDao, playlistPrefs)
            val backupPayload = """
                {
                  "playlists": [
                    {
                      "id": "pl-1",
                      "name": "Favorites Mix",
                      "songIds": ["1", "2"],
                      "createdAt": 1,
                      "lastModified": 1,
                      "isAiGenerated": false,
                      "isQueueGenerated": false,
                      "source": "LOCAL"
                    }
                  ],
                  "songMetadata": {
                    "1": {"title": "Song One", "artist": "Artist A", "album": "Album", "duration": 180000},
                    "2": {"title": "Song Two", "artist": "Artist B", "album": "Album", "duration": 200000}
                  }
                }
            """.trimIndent()

            handler.restore(backupPayload)
            handler.resolvePendingPlaylistsNow()

            val capturedPlaylists = mutableListOf<List<Playlist>>()
            coVerify(atLeast = 1) { playlistPrefs.replaceAllPlaylists(capture(capturedPlaylists)) }

            val mergedPlaylist = capturedPlaylists.last().single { it.id == "pl-1" }
            // User's edits ("901", "902", "903", and removal of "100") are preserved AND newly resolved "200" is appended.
            assertEquals(listOf("901", "902", "903", "200"), mergedPlaylist.songIds)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
