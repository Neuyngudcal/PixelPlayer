package com.theveloper.pixelplay.data.repository

import android.content.Context
import com.theveloper.pixelplay.MainCoroutineExtension
import com.theveloper.pixelplay.data.database.FavoritesDao
import com.theveloper.pixelplay.data.database.MusicDao
import com.theveloper.pixelplay.data.database.SearchHistoryDao
import com.theveloper.pixelplay.data.database.SongEntity
import com.theveloper.pixelplay.data.preferences.PlaylistPreferencesRepository
import com.theveloper.pixelplay.data.preferences.UserPreferencesRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainCoroutineExtension::class)
class MusicRepositoryImplChunkingTest {

    private fun createRepository(
        musicDao: MusicDao = mockk(relaxed = true)
    ): MusicRepositoryImpl {
        val userPrefs = mockk<UserPreferencesRepository>(relaxed = true)
        every { userPrefs.allowedDirectoriesFlow } returns flowOf(emptySet())
        every { userPrefs.blockedDirectoriesFlow } returns flowOf(emptySet())
        return MusicRepositoryImpl(
            context = mockk<Context>(relaxed = true),
            userPreferencesRepository = userPrefs,
            playlistPreferencesRepository = mockk<PlaylistPreferencesRepository>(relaxed = true),
            searchHistoryDao = mockk<SearchHistoryDao>(relaxed = true),
            musicDao = musicDao,
            lyricsRepository = mockk(relaxed = true),
            songRepository = mockk(relaxed = true),
            favoritesDao = mockk<FavoritesDao>(relaxed = true),
            artistImageRepository = mockk(relaxed = true),
            folderTreeBuilder = mockk(relaxed = true)
        )
    }

    private fun songEntity(id: Long, parentDir: String = "/music"): SongEntity = SongEntity(
        id = id,
        title = "Song $id",
        artistName = "Artist",
        artistId = 1L,
        albumName = "Album",
        albumId = 2L,
        contentUriString = "content://song/$id",
        albumArtUriString = null,
        duration = 120_000L,
        genre = "Pop",
        filePath = "$parentDir/song_$id.mp3",
        parentDirectoryPath = parentDir,
        year = 2024,
        trackNumber = 1
    )

    @Test
    fun `getSongsByIds chunks large lists below 999 bind limit and preserves order`() = runTest {
        val musicDao = mockk<MusicDao>(relaxed = true)
        val requestedChunkSizes = mutableListOf<Int>()
        every { musicDao.getSongsByIds(any(), any(), any()) } answers {
            val ids = firstArg<List<Long>>()
            requestedChunkSizes.add(ids.size)
            flowOf(ids.map { songEntity(it) })
        }

        val repo = createRepository(musicDao = musicDao)
        val inputIds = (1L..2100L).reversed().map { it.toString() }

        val songs = repo.getSongsByIds(inputIds).first()

        assertEquals(2100, songs.size)
        assertEquals("2100", songs.first().id)
        assertEquals("1", songs.last().id)
        assertTrue(requestedChunkSizes.size >= 3)
        assertTrue(requestedChunkSizes.all { it <= MusicDao.SAFE_IN_CLAUSE_BATCH_SIZE })
    }

    @Test
    fun `querySongsByIdsSafely bounds songIds plus allowedParentDirs and falls back when dirs exceed 900`() = runTest {
        val musicDao = mockk<MusicDao>(relaxed = true)
        val capturedCalls = mutableListOf<Triple<Int, Int, Boolean>>()
        every { musicDao.getSongsByIds(any(), any(), any()) } answers {
            val ids = firstArg<List<Long>>()
            val dirs = secondArg<List<String>>()
            val apply = thirdArg<Boolean>()
            capturedCalls.add(Triple(ids.size, dirs.size, apply))
            flowOf(ids.map { id -> songEntity(id, parentDir = if (id % 2L == 0L) "/dir/0" else "/blocked") })
        }

        val repo = createRepository(musicDao = musicDao)

        // Case 1: 500 allowed dirs -> each song batch <= 400 so total <= 900
        val dirs500 = (0 until 500).map { "/dir/$it" }
        repo.querySongsByIdsSafely((1L..850L).toList(), dirs500, applyDirectoryFilter = true).first()
        assertTrue(capturedCalls.all { (songSize, dirSize, apply) -> apply && songSize + dirSize <= 900 })

        // Case 2: 1000 allowed dirs -> filter in memory so SQL query stays < 999 bind vars
        capturedCalls.clear()
        val dirs1000 = (0 until 1000).map { "/dir/$it" }
        val filtered = repo.querySongsByIdsSafely(listOf(1L, 2L, 3L, 4L), dirs1000, applyDirectoryFilter = true).first()
        assertEquals(listOf(2L, 4L), filtered.map { it.id })
        assertTrue(capturedCalls.all { (songSize, dirSize, apply) -> !apply && dirSize == 0 && songSize <= 900 })
    }
}
