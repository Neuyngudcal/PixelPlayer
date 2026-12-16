package com.theveloper.pixelplay.utils

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.Song
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.InputStream

class ZipShareHelperTest {

    @TempDir
    lateinit var tempDir: File

    @AfterEach
    fun tearDown() {
        unmockkStatic(Uri::class)
    }

    @Test
    fun createAndShareZip_returnsFailureAndDoesNotShareEmptyZipWhenNoSongsOpen() = runTest {
        mockkStatic(Uri::class)
        val songUri = mockk<Uri>(relaxed = true)
        every { Uri.parse(any()) } returns songUri

        val resolver = mockk<ContentResolver>(relaxed = true) {
            every { openInputStream(songUri) } returns null
        }
        val context = mockk<Context>(relaxed = true) {
            every { cacheDir } returns tempDir
            every { contentResolver } returns resolver
        }

        val song = Song.emptySong().copy(
            id = "1",
            title = "Cloud Track",
            contentUriString = "telegram://1/2",
        )

        val result = ZipShareHelper.createAndShareZip(context, listOf(song))

        assertThat(result.isFailure).isTrue()
        verify(exactly = 0) { context.startActivity(any()) }
        val sharedZipDir = File(tempDir, "shared_zips")
        assertThat(sharedZipDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun calculateTotalSize_readsOpenableColumnsSizeInsteadOfInputStreamAvailable() = runTest {
        mockkStatic(Uri::class)
        val songUri = mockk<Uri>(relaxed = true) {
            every { scheme } returns "content"
        }
        every { Uri.parse("content://media/external/audio/media/55") } returns songUri

        val cursor = mockk<Cursor>(relaxed = true) {
            every { getColumnIndex(OpenableColumns.SIZE) } returns 0
            every { moveToFirst() } returns true
            every { isNull(0) } returns false
            every { getLong(0) } returns 4_567_890L
            every { close() } just runs
        }
        val inputStreamReturningZeroAvailable = mockk<InputStream>(relaxed = true) {
            every { available() } returns 0
        }
        val resolver = mockk<ContentResolver>(relaxed = true) {
            every { query(songUri, arrayOf(OpenableColumns.SIZE), null, null, null) } returns cursor
            every { openInputStream(songUri) } returns inputStreamReturningZeroAvailable
        }
        val context = mockk<Context>(relaxed = true) {
            every { contentResolver } returns resolver
        }

        val song = Song.emptySong().copy(
            id = "55",
            title = "Lossless Track",
            contentUriString = "content://media/external/audio/media/55",
        )

        val totalSize = ZipShareHelper.calculateTotalSize(context, listOf(song))

        assertThat(totalSize).isEqualTo(4_567_890L)
        verify(exactly = 0) { inputStreamReturningZeroAvailable.available() }
    }
}
