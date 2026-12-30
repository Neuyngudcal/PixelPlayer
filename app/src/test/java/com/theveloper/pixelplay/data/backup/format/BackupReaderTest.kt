package com.theveloper.pixelplay.data.backup.format

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.theveloper.pixelplay.data.backup.englishBackupStrings
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupReaderTest {

    private fun buildPxplV3Bytes(entries: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(BackupFormatDetector.PXPL_MAGIC)
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun `readAllModulePayloads reads multiple ZIP entries without closing ZipInputStream`() = runTest {
        val archiveBytes = buildPxplV3Bytes(
            linkedMapOf(
                "manifest.json" to """{"schemaVersion":3}""",
                "favorites.json" to """[{"songId":1,"isFavorite":true,"timestamp":100}]""",
                "lyrics.json" to """[{"songId":1,"content":"la la","isSynced":false}]""",
                "global_settings.json" to """[{"key":"nav_bar_style","type":"string","stringValue":"default"}]"""
            )
        )

        val uri = mockk<Uri>()
        val contentResolver = mockk<ContentResolver>()
        every { contentResolver.openInputStream(uri) } answers { ByteArrayInputStream(archiveBytes) }
        val context = mockk<Context>()
        every { context.contentResolver } returns contentResolver

        val reader = BackupReader(
            context = context,
            gson = Gson(),
            formatDetector = BackupFormatDetector(),
            legacyAdapter = LegacyPayloadAdapter(),
            strings = englishBackupStrings()
        )

        val result = reader.readAllModulePayloads(uri)

        assertTrue(result.isSuccess, "Expected readAllModulePayloads to succeed, got: ${result.exceptionOrNull()}")
        val payloads = result.getOrThrow()
        assertEquals(setOf("favorites", "lyrics", "global_settings"), payloads.keys)
        assertEquals("""[{"songId":1,"isFavorite":true,"timestamp":100}]""", payloads["favorites"])
        assertEquals("""[{"songId":1,"content":"la la","isSynced":false}]""", payloads["lyrics"])
        assertEquals("""[{"key":"nav_bar_style","type":"string","stringValue":"default"}]""", payloads["global_settings"])
    }
}
