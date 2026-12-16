package com.theveloper.pixelplay.utils

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.IntentSender
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class MediaStorePermissionHelperWriteRequestTest {

    @AfterEach
    fun tearDown() {
        unmockkStatic(MediaStore.Files::class)
        unmockkStatic(MediaStore::class)
    }

    @Test
    fun createWriteRequestIntentSender_chunksQueriesBelow999BindLimit() {
        mockkStatic(MediaStore.Files::class)
        mockkStatic(MediaStore::class)

        val externalFilesUri = mockk<Uri>(relaxed = true)
        every { MediaStore.Files.getContentUri("external") } returns externalFilesUri

        val observedBatchSizes = mutableListOf<Int>()
        val resolver = mockk<ContentResolver>(relaxed = true) {
            every {
                query(externalFilesUri, any(), any(), any(), null)
            } answers {
                val selectionArgs = arg<Array<String>>(3)
                observedBatchSizes.add(selectionArgs.size)
                val ids = selectionArgs.map { it.toLong() }
                var rowIndex = -1
                mockk<Cursor>(relaxed = true) {
                    every { getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID) } returns 0
                    every { moveToNext() } answers {
                        rowIndex++
                        rowIndex < ids.size
                    }
                    every { getLong(0) } answers { ids[rowIndex] }
                    every { close() } just runs
                }
            }
        }
        val context = mockk<Context>(relaxed = true) {
            every { contentResolver } returns resolver
        }

        val expectedIntentSender = mockk<IntentSender>(relaxed = true)
        val pendingIntent = mockk<PendingIntent>(relaxed = true) {
            every { intentSender } returns expectedIntentSender
        }
        every { MediaStore.createWriteRequest(resolver, any()) } returns pendingIntent

        val uris = (1L..1500L).map { id ->
            mockk<Uri>(relaxed = true) {
                every { lastPathSegment } returns id.toString()
            }
        }

        val result = MediaStorePermissionHelper.createWriteRequestIntentSender(context, uris)

        assertThat(result).isSameInstanceAs(expectedIntentSender)
        assertThat(observedBatchSizes).containsExactly(900, 600).inOrder()
    }
}
