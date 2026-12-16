package com.theveloper.pixelplay.data.worker

import com.theveloper.pixelplay.data.database.AlbumEntity
import com.theveloper.pixelplay.data.database.SongEntity
import com.theveloper.pixelplay.data.database.SourceType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncWorkerPreprocessingTest {

    private fun songEntity(
        id: Long,
        artistName: String,
        albumId: Long,
        albumName: String,
        albumArtUri: String? = null,
        year: Int = 0
    ): SongEntity = SongEntity(
        id = id,
        title = "Title $id",
        artistName = artistName,
        artistId = id * 10,
        albumName = albumName,
        albumId = albumId,
        contentUriString = "content://media/external/audio/media/$id",
        albumArtUriString = albumArtUri,
        duration = 180_000L,
        genre = "Rock",
        filePath = "/music/Album/song_$id.mp3",
        parentDirectoryPath = "/music/Album",
        year = year,
        dateAdded = 1000L,
        sourceType = SourceType.LOCAL
    )

    @Test
    fun `preProcessAndDeduplicateSongs only materializes touched artists`() {
        val existingArtistIdMap = (1L..1500L).associate { "Untouched Artist $it" to it }.toMutableMap()
        existingArtistIdMap["Touched Artist"] = 2001L
        val song = songEntity(id = 1L, artistName = "Touched Artist", albumId = 50L, albumName = "Album X")

        val result = preProcessAndDeduplicateSongs(
            songs = listOf(song),
            artistDelimiters = listOf(";"),
            wordDelimiters = listOf("feat."),
            extractFromTitle = true,
            groupByAlbumArtist = false,
            existingArtistMetadata = mapOf(2001L to ("https://img/artist.jpg" to null)),
            existingAlbums = emptyList(),
            existingArtistIdMap = existingArtistIdMap,
            initialMaxArtistId = 2001L,
            preserveExistingAlbumMetadata = true
        )

        assertEquals(1, result.artists.size)
        assertEquals(2001L, result.artists.single().id)
        assertEquals("https://img/artist.jpg", result.artists.single().imageUrl)
    }

    @Test
    fun `preProcessAndDeduplicateSongs preserves existing album metadata during incremental sync`() {
        val existingAlbum = AlbumEntity(
            id = 50L,
            title = "Existing Album",
            artistName = "Main Artist",
            artistId = 10L,
            albumArtUriString = "content://existing/art.jpg",
            songCount = 12,
            dateAdded = 5000L,
            year = 2021,
            albumArtist = "Main Artist"
        )
        val incrementalSong = songEntity(
            id = 99L,
            artistName = "Main Artist",
            albumId = 50L,
            albumName = "Existing Album",
            albumArtUri = null,
            year = 0
        )

        val result = preProcessAndDeduplicateSongs(
            songs = listOf(incrementalSong),
            artistDelimiters = listOf(";"),
            groupByAlbumArtist = false,
            existingArtistMetadata = emptyMap(),
            existingAlbums = listOf(existingAlbum),
            existingArtistIdMap = mutableMapOf("Main Artist" to 10L),
            initialMaxArtistId = 10L,
            preserveExistingAlbumMetadata = true
        )

        val album = result.albums.single()
        assertEquals(50L, album.id)
        assertEquals(12, album.songCount)
        assertEquals("content://existing/art.jpg", album.albumArtUriString)
        assertEquals(2021, album.year)
        assertEquals(5000L, album.dateAdded)
    }
}
