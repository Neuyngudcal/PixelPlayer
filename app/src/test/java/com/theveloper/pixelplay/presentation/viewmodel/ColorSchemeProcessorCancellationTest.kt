package com.theveloper.pixelplay.presentation.viewmodel

import android.content.Context
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.MainCoroutineExtension
import com.theveloper.pixelplay.data.database.AlbumArtThemeDao
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainCoroutineExtension::class)
class ColorSchemeProcessorCancellationTest {

    @Test
    fun `cancelling owner of getOrExtractSeedColor does not complete waiting caller with null`() = runTest {
        val gate = CompletableDeferred<Int?>()
        val dao = mockk<AlbumArtThemeDao>(relaxed = true) {
            coEvery { getSeedByUri("content://art/1", any()) } coAnswers {
                gate.await()
            }
        }
        val processor = ColorSchemeProcessor(
            context = mockk<Context>(relaxed = true),
            albumArtThemeDao = dao
        )

        val ownerJob = launch {
            processor.getOrExtractSeedColor("content://art/1")
        }
        runCurrent()

        val waiterDeferred = async {
            runCatching { processor.getOrExtractSeedColor("content://art/1") }
        }
        runCurrent()

        ownerJob.cancel(CancellationException("Owner cancelled"))
        runCurrent()

        val waiterOutcome = waiterDeferred.await()
        assertThat(waiterOutcome.isFailure).isTrue()
        assertThat(waiterOutcome.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
    }
}
