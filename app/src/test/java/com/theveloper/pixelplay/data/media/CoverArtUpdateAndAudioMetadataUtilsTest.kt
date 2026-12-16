package com.theveloper.pixelplay.data.media

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.io.InputStream
import java.nio.file.Path

class CoverArtUpdateAndAudioMetadataUtilsTest {

    @Test
    fun coverArtUpdate_equalsAndHashCodeIncludeIsDeletion() {
        val deleteUpdate = CoverArtUpdate(bytes = null, mimeType = "image/jpeg", isDeletion = true)
        val noopUpdate = CoverArtUpdate(bytes = null, mimeType = "image/jpeg", isDeletion = false)
        val sameDeleteUpdate = CoverArtUpdate(bytes = null, mimeType = "image/jpeg", isDeletion = true)

        assertThat(deleteUpdate).isNotEqualTo(noopUpdate)
        assertThat(deleteUpdate.hashCode()).isNotEqualTo(noopUpdate.hashCode())
        assertThat(deleteUpdate).isEqualTo(sameDeleteUpdate)
        assertThat(deleteUpdate.hashCode()).isEqualTo(sameDeleteUpdate.hashCode())
    }

    @Test
    fun createTempAudioFileFromUri_returnsNullWithoutLeakingTempFileWhenInputStreamIsNull(
        @TempDir tempDir: Path
    ) {
        val cacheDir = tempDir.toFile()
        val resolver = mockk<ContentResolver>(relaxed = true)
        val context = mockk<Context>(relaxed = true)
        val uri = mockk<Uri>(relaxed = true)

        every { context.contentResolver } returns resolver
        every { context.cacheDir } returns cacheDir
        every { resolver.openInputStream(uri) } returns null

        val result = createTempAudioFileFromUri(context, uri)

        assertThat(result).isNull()
        assertThat(cacheDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun createTempAudioFileFromUri_deletesTempFileWhenCopyFails(
        @TempDir tempDir: Path
    ) {
        val cacheDir = tempDir.toFile()
        val resolver = mockk<ContentResolver>(relaxed = true)
        val context = mockk<Context>(relaxed = true)
        val uri = mockk<Uri>(relaxed = true)
        val failingStream = object : InputStream() {
            override fun read(): Int = throw IOException("Simulated stream read failure")
        }

        every { context.contentResolver } returns resolver
        every { context.cacheDir } returns cacheDir
        every { uri.lastPathSegment } returns "track.mp3"
        every { resolver.openInputStream(uri) } returns failingStream

        val result = createTempAudioFileFromUri(context, uri)

        assertThat(result).isNull()
        assertThat(cacheDir.listFiles().orEmpty()).isEmpty()
    }
}
