package com.theveloper.pixelplay.data.backup.module

import android.content.Context
import com.google.gson.Gson
import com.theveloper.pixelplay.data.database.ArtistEntity
import com.theveloper.pixelplay.data.database.MusicDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files

class ArtistImagesModuleHandlerTest {

    @Test
    fun `snapshot includes artists with null images and rollback clears newly added images`() = runTest {
        val tempDir = Files.createTempDirectory("artist-images-handler-test").toFile()
        try {
            val context = mockk<Context>()
            every { context.filesDir } returns tempDir

            val musicDao = mockk<MusicDao>(relaxed = true)
            val initialArtists = listOf(
                ArtistEntity(id = 1L, name = "Artist A", trackCount = 2, imageUrl = null, customImageUri = null),
                ArtistEntity(id = 2L, name = "Artist B", trackCount = 1, imageUrl = "https://cdn.example/b.jpg", customImageUri = null)
            )
            coEvery { musicDao.getAllArtistsListRaw() } returns initialArtists
            coEvery { musicDao.getArtistIdByName("Artist A") } returns 1L
            coEvery { musicDao.getArtistIdByName("Artist B") } returns 2L

            val handler = ArtistImagesModuleHandler(context, musicDao, Gson())

            val snapshot = handler.snapshot()
            assertTrue(snapshot.contains("Artist A"))
            assertTrue(snapshot.contains("Artist B"))

            // Simulate a restored file created for Artist A before rollback
            val orphanedArtFile = File(tempDir, "artist_art_1.jpg")
            orphanedArtFile.writeBytes(byteArrayOf(1, 2, 3))
            assertTrue(orphanedArtFile.exists())

            handler.rollback(snapshot)

            coVerify { musicDao.updateArtistImageUrl(1L, null) }
            coVerify { musicDao.updateArtistCustomImage(1L, null) }
            coVerify { musicDao.updateArtistImageUrl(2L, "https://cdn.example/b.jpg") }
            coVerify { musicDao.updateArtistCustomImage(2L, null) }
            assertFalse(orphanedArtFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
