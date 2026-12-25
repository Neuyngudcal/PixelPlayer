package com.theveloper.pixelplay.data.repository

import android.content.Context
import android.net.ConnectivityManager
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.database.LyricsEntity
import com.theveloper.pixelplay.data.database.LyricsDao
import com.theveloper.pixelplay.data.model.LyricsSourcePreference
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.network.lyrics.LrcLibApiService
import com.theveloper.pixelplay.data.network.lyrics.LrcLibResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import java.io.File
import java.nio.file.Files
import org.junit.jupiter.api.Test

class LyricsRepositoryImplTest {

    @Test
    fun parseBestEmbeddedLyricsField_prefersSyncedLyricsWhenLyricsFieldIsPlain() {
        val result = parseBestEmbeddedLyricsField(
            mapOf(
                "LYRICS" to arrayOf("plain lyrics only"),
                "SYNCEDLYRICS" to arrayOf("[00:01.00]Synced lyrics")
            )
        )

        assertThat(result).isNotNull()
        assertThat(result!!.synced).hasSize(1)
        assertThat(result.synced!!.first().line).isEqualTo("Synced lyrics")
        assertThat(result.areFromRemote).isFalse()
    }

    @Test
    fun getLyrics_returnsSongLyricsBeforeNeedingStorageRead() = runTest {
        val repository = LyricsRepositoryImpl(
            context = mockk<Context>(relaxed = true),
            lrcLibApiService = mockk<LrcLibApiService>(relaxed = true),
            lyricsDao = mockk<LyricsDao>(relaxed = true),
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
        val song = Song(
            id = "12",
            title = "Track",
            artist = "Artist",
            artistId = 5L,
            album = "Album",
            albumId = 8L,
            path = "",
            contentUriString = "",
            albumArtUriString = null,
            duration = 180_000L,
            lyrics = "[00:01.00]Hello again",
            mimeType = "audio/mpeg",
            bitrate = 320_000,
            sampleRate = 44_100
        )

        val lyrics = repository.getLyrics(song, LyricsSourcePreference.EMBEDDED_FIRST)

        assertThat(lyrics).isNotNull()
        assertThat(lyrics!!.areFromRemote).isFalse()
        assertThat(lyrics.synced).isNotEmpty()
        assertThat(lyrics.synced!!.first().line).isEqualTo("Hello again")
    }

    @Test
    fun getLyrics_apiFirst_usesStoredLyricsBeforeCallingLrcLib() = runTest {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        val repository = LyricsRepositoryImpl(
            context = mockk<Context>(relaxed = true),
            lrcLibApiService = apiService,
            lyricsDao = mockk<LyricsDao>(relaxed = true),
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
        val song = Song(
            id = "45",
            title = "Already Here",
            artist = "Artist",
            artistId = 5L,
            album = "Album",
            albumId = 8L,
            path = "",
            contentUriString = "",
            albumArtUriString = null,
            duration = 180_000L,
            lyrics = "These lyrics are already saved",
            mimeType = "audio/mpeg",
            bitrate = 320_000,
            sampleRate = 44_100
        )

        val lyrics = repository.getLyrics(song, LyricsSourcePreference.API_FIRST)

        assertThat(lyrics).isNotNull()
        assertThat(lyrics!!.plain).containsExactly("These lyrics are already saved")
        assertThat(lyrics.areFromRemote).isFalse()
        coVerify(exactly = 0) { apiService.searchLyrics(any(), any(), any(), any()) }
        coVerify(exactly = 0) { apiService.getLyrics(any(), any(), any(), any()) }
    }

    @Test
    fun fetchFromRemote_returnsStoredLyricsWithoutCallingApi() = runTest {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        val lyricsDao = mockk<LyricsDao>(relaxed = true)
        coEvery { lyricsDao.getLyrics(77L) } returns LyricsEntity(
            songId = 77L,
            content = "[00:01.00]Stored line",
            isSynced = true,
            source = "manual"
        )
        val repository = LyricsRepositoryImpl(
            context = mockk<Context>(relaxed = true),
            lrcLibApiService = apiService,
            lyricsDao = lyricsDao,
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
        val song = Song(
            id = "77",
            title = "Stored Track",
            artist = "Artist",
            artistId = 5L,
            album = "Album",
            albumId = 8L,
            path = "",
            contentUriString = "",
            albumArtUriString = null,
            duration = 180_000L,
            lyrics = null,
            mimeType = "audio/mpeg",
            bitrate = 320_000,
            sampleRate = 44_100
        )

        val result = repository.fetchFromRemote(song)

        assertThat(result.isSuccess).isTrue()
        val (lyrics, rawLyrics) = result.getOrThrow()
        assertThat(rawLyrics).isEqualTo("[00:01.00]Stored line")
        assertThat(lyrics.synced).isNotEmpty()
        assertThat(lyrics.areFromRemote).isFalse()
        coVerify(exactly = 0) { apiService.searchLyrics(any(), any(), any(), any()) }
        coVerify(exactly = 0) { apiService.getLyrics(any(), any(), any(), any()) }
    }

    @Test
    fun fetchFromRemote_rejectsDurationOnlySearchMatch() = runTest {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        val lyricsDao = mockk<LyricsDao>(relaxed = true)
        coEvery { lyricsDao.getLyrics(101L) } returns null
        coEvery { apiService.searchLyrics(any(), any(), any(), any()) } returns arrayOf(
            lrcResponse(
                name = "Completely Different Song",
                artistName = "Different Artist",
                duration = 180.0
            )
        )
        coEvery { apiService.getLyrics(any(), any(), any(), any()) } returns null

        val repository = LyricsRepositoryImpl(
            context = testContext(),
            lrcLibApiService = apiService,
            lyricsDao = lyricsDao,
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
        val song = testSong(
            id = "101",
            title = "Actual Song",
            artist = "Actual Artist",
            duration = 180_000L
        )

        val result = repository.fetchFromRemote(song)

        assertThat(result.isFailure).isTrue()
        coVerify(exactly = 0) { lyricsDao.insert(any()) }
    }

    @Test
    fun fetchFromRemote_rejectsOriginalLyricsForRemix() = runTest {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        val lyricsDao = mockk<LyricsDao>(relaxed = true)
        val originalSongLyrics = lrcResponse(
            name = "Midnight City",
            artistName = "M83",
            duration = 242.0
        )
        coEvery { lyricsDao.getLyrics(102L) } returns null
        coEvery { apiService.searchLyrics(any(), any(), any(), any()) } returns arrayOf(originalSongLyrics)
        coEvery { apiService.getLyrics(any(), any(), any(), any()) } returns originalSongLyrics

        val repository = LyricsRepositoryImpl(
            context = testContext(),
            lrcLibApiService = apiService,
            lyricsDao = lyricsDao,
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
        val song = testSong(
            id = "102",
            title = "Midnight City (Remix)",
            artist = "M83",
            path = "/music/Midnight City (Remix).mp3",
            duration = 242_000L
        )

        val result = repository.fetchFromRemote(song)

        assertThat(result.isFailure).isTrue()
        coVerify(exactly = 0) { lyricsDao.insert(any()) }
    }

    @Test
    fun fetchFromRemote_acceptsMatchingRemixVariant() = runTest {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        val lyricsDao = mockk<LyricsDao>(relaxed = true)
        val remixLyrics = lrcResponse(
            name = "Midnight City (Eric Prydz Remix)",
            artistName = "M83",
            duration = 242.0
        )
        coEvery { lyricsDao.getLyrics(103L) } returns null
        coEvery { apiService.searchLyrics(any(), any(), any(), any()) } returns arrayOf(remixLyrics)

        val repository = LyricsRepositoryImpl(
            context = testContext(),
            lrcLibApiService = apiService,
            lyricsDao = lyricsDao,
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
        val song = testSong(
            id = "103",
            title = "Midnight City (Eric Prydz Remix)",
            artist = "M83",
            path = "/music/Midnight City (Eric Prydz Remix).mp3",
            duration = 242_000L
        )

        val result = repository.fetchFromRemote(song)

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrThrow().first.areFromRemote).isTrue()
        coVerify(exactly = 1) { lyricsDao.insert(any()) }
    }

    @Test
    fun fetchFromRemote_doesNotTreatArtistNameInFilePathAsVariant() = runTest {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        val lyricsDao = mockk<LyricsDao>(relaxed = true)
        val lyrics = lrcResponse(
            name = "Black Magic",
            artistName = "Little Mix",
            duration = 211.0
        )
        coEvery { lyricsDao.getLyrics(104L) } returns null
        coEvery { apiService.searchLyrics(any(), any(), any(), any()) } returns arrayOf(lyrics)

        val repository = LyricsRepositoryImpl(
            context = testContext(),
            lrcLibApiService = apiService,
            lyricsDao = lyricsDao,
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
        val song = testSong(
            id = "104",
            title = "Black Magic",
            artist = "Little Mix",
            path = "/music/Little Mix - Black Magic.mp3",
            duration = 211_000L
        )

        val result = repository.fetchFromRemote(song)

        assertThat(result.isSuccess).isTrue()
        coVerify(exactly = 1) { lyricsDao.insert(any()) }
    }

    private fun testContext(filesDir: File = Files.createTempDirectory("pixelplay-lyrics-test").toFile()): Context {
        return mockk<Context>(relaxed = true) {
            every { this@mockk.filesDir } returns filesDir
        }
    }

    private fun testSong(
        id: String,
        title: String,
        artist: String,
        path: String = "",
        duration: Long
    ): Song {
        return Song(
            id = id,
            title = title,
            artist = artist,
            artistId = 5L,
            album = "Album",
            albumId = 8L,
            path = path,
            contentUriString = "",
            albumArtUriString = null,
            duration = duration,
            lyrics = null,
            mimeType = "audio/mpeg",
            bitrate = 320_000,
            sampleRate = 44_100
        )
    }

    private fun lrcResponse(
        name: String,
        artistName: String,
        duration: Double
    ): LrcLibResponse {
        return LrcLibResponse(
            id = name.hashCode(),
            name = name,
            artistName = artistName,
            albumName = "Album",
            duration = duration,
            plainLyrics = null,
            syncedLyrics = "[00:01.00]First line\n[00:05.00]Second line"
        )
    }

    @Test
    fun extractTitleArtistCandidates_neverSearchesTheTaggedArtistAsATitle() {
        val candidates = candidatesFor(title = "superstar", artist = "jjean", fileName = "superstar - jjean.flac")

        assertThat(candidates).containsExactly("superstar" to "jjean")
    }

    @Test
    fun extractTitleArtistCandidates_guessesBothOrdersWhenTheArtistIsUnknown() {
        val candidates = candidatesFor(title = "track", artist = "<unknown>", fileName = "superstar - jjean.flac")

        assertThat(candidates).containsAtLeast("superstar" to "jjean", "jjean" to "superstar")
    }

    @Test
    fun extractTitleArtistCandidates_keepsSelfTitledSongs() {
        val candidates = candidatesFor(title = "Metallica", artist = "Metallica", fileName = "01.flac")

        assertThat(candidates).containsExactly("Metallica" to "Metallica")
    }

    @Test
    fun extractTitleArtistCandidates_neverSearchesTheAlbumInTheFileNameAsATitle() {
        val candidates = candidatesFor(title = "Beat It", artist = "Michael Jackson", fileName = "Thriller - Beat It.flac")

        assertThat(candidates.map { it.first }.distinct()).containsExactly("Beat It")
    }

    @Test
    fun getLyrics_dropsOldLyricsThatNoSourceConfirms() = runTest {
        val lyricsDao = daoWithOldRemoteLyrics()
        val song = oldLyricsSong()

        val lyrics = oldLyricsRepository(lyricsDao, online = true).getLyrics(song, LyricsSourcePreference.API_FIRST)

        assertThat(lyrics).isNull()
        coVerify(exactly = 1) { lyricsDao.deleteLyrics(105L) }
    }

    @Test
    fun getLyrics_keepsOldLyricsWhileOffline() = runTest {
        val lyricsDao = daoWithOldRemoteLyrics()
        val song = oldLyricsSong()

        val lyrics = oldLyricsRepository(lyricsDao, online = false).getLyrics(song, LyricsSourcePreference.API_FIRST)

        assertThat(lyrics?.synced?.first()?.line).isEqualTo("Words of another song")
        coVerify(exactly = 0) { lyricsDao.deleteLyrics(any()) }
    }

    @Test
    fun getLyrics_keepsLyricsThatWereMatchedStrictly() = runTest {
        val lyricsDao = daoWithOldRemoteLyrics(source = "remote_v2")

        val lyrics = oldLyricsRepository(lyricsDao, online = true)
            .getLyrics(oldLyricsSong().copy(lyrics = null), LyricsSourcePreference.API_FIRST)

        assertThat(lyrics).isNotNull()
        coVerify(exactly = 0) { lyricsDao.deleteLyrics(any()) }
    }

    @Test
    fun isMarkedInstrumental_onlyWhenEveryRecordingOfTheSongIs() = runTest {
        val song = testSong(id = "106", title = "Safe Haven", artist = "Garoad", duration = 159_957L)
        val instrumental = lrcResponse("Safe Haven", "Garoad", 160.0).copy(syncedLyrics = null, instrumental = true)

        assertThat(isMarkedInstrumental(song, instrumental)).isTrue()
        assertThat(isMarkedInstrumental(song, instrumental, lrcResponse("Safe Haven", "Garoad", 160.0))).isFalse()
        assertThat(isMarkedInstrumental(song, instrumental.copy(artistName = "Somebody Else"))).isFalse()
        assertThat(isMarkedInstrumental(song, instrumental.copy(duration = 220.0))).isFalse()
        assertThat(isMarkedInstrumental(song)).isFalse()
    }

    private suspend fun isMarkedInstrumental(song: Song, vararg recordings: LrcLibResponse): Boolean {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        coEvery { apiService.searchLyrics(any(), any(), any(), any()) } returns arrayOf(*recordings)
        return LyricsRepositoryImpl(
            context = testContext(),
            lrcLibApiService = apiService,
            lyricsDao = mockk<LyricsDao>(relaxed = true),
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        ).isMarkedInstrumental(song)
    }

    private val oldLyrics = "[00:10.00]Words of another song"

    private fun daoWithOldRemoteLyrics(source: String = "remote") = mockk<LyricsDao>(relaxed = true).also { dao ->
        coEvery { dao.getLyrics(105L) } returns LyricsEntity(105L, oldLyrics, isSynced = true, source = source)
    }

    // The song query fills Song.lyrics from the lyrics table.
    private fun oldLyricsSong() =
        testSong(id = "105", title = "Quiet Song", artist = "Nobody Known", duration = 200_000L).copy(lyrics = oldLyrics)

    private fun oldLyricsRepository(lyricsDao: LyricsDao, online: Boolean): LyricsRepositoryImpl {
        val apiService = mockk<LrcLibApiService>(relaxed = true)
        coEvery { apiService.searchLyrics(any(), any(), any(), any()) } returns emptyArray()
        coEvery { apiService.getLyrics(any(), any(), any(), any()) } returns null
        val connectivity = mockk<ConnectivityManager>(relaxed = true)
        every { connectivity.getNetworkCapabilities(any())?.hasCapability(any()) } returns online
        val context = testContext()
        every { context.getSystemService(Context.CONNECTIVITY_SERVICE) } returns connectivity
        return LyricsRepositoryImpl(
            context = context,
            lrcLibApiService = apiService,
            lyricsDao = lyricsDao,
            okHttpClient = mockk<OkHttpClient>(relaxed = true)
        )
    }

    private fun candidatesFor(title: String, artist: String, fileName: String) = LyricsRepositoryImpl(
        context = mockk<Context>(relaxed = true),
        lrcLibApiService = mockk<LrcLibApiService>(relaxed = true),
        lyricsDao = mockk<LyricsDao>(relaxed = true),
        okHttpClient = mockk<OkHttpClient>(relaxed = true)
    ).extractTitleArtistCandidates(
        Song.emptySong().copy(title = title, artist = artist, path = "/music/$fileName")
    )
}
