package com.theveloper.pixelplay.data

import android.app.Application
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.NodeClient
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.local.LocalSongDao
import com.theveloper.pixelplay.data.local.LocalSongEntity
import com.theveloper.pixelplay.shared.WearDataPaths
import com.theveloper.pixelplay.shared.WearTransferMetadata
import com.theveloper.pixelplay.shared.WearTransferProgress
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class WearTransferRepositoryTest {

    @TempDir
    lateinit var tempDir: File

    private val json = Json { ignoreUnknownKeys = true }

    private fun createRepository(
        dispatcher: kotlinx.coroutines.CoroutineDispatcher,
        localSongDao: LocalSongDao = mockk(relaxed = true),
        messageClient: MessageClient = mockk(relaxed = true),
    ): WearTransferRepository {
        every { localSongDao.getAllSongs() } returns emptyFlow()
        val app = mockk<Application>(relaxed = true)
        every { app.filesDir } returns tempDir
        every { app.cacheDir } returns tempDir

        return WearTransferRepository(
            application = app,
            localSongDao = localSongDao,
            channelClient = mockk<ChannelClient>(relaxed = true),
            messageClient = messageClient,
            nodeClient = mockk<NodeClient>(relaxed = true),
            localPlayerRepository = mockk<WearLocalPlayerRepository>(relaxed = true),
            stateRepository = WearStateRepository(),
            playbackController = mockk<WearPlaybackController>(relaxed = true),
            ioDispatcher = dispatcher,
        )
    }

    @Test
    fun onProgressReceived_ignoresLateCompletedPacketForUnknownRequestId() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = createRepository(dispatcher)

        repository.onProgressReceived(
            WearTransferProgress(
                requestId = "already-finished-req",
                songId = "song-1",
                bytesTransferred = 1024L,
                totalBytes = 1024L,
                status = WearTransferProgress.STATUS_COMPLETED,
            )
        )

        assertThat(repository.activeTransfers.value).isEmpty()
    }

    @Test
    fun onMetadataReceived_duplicateSongMarksRequestCancelledSoLateProgressIsIgnored() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val localFile = File(tempDir, "song-1.mp3").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        val existingSong = LocalSongEntity(
            songId = "song-1",
            title = "Existing",
            artist = "Artist",
            album = "Album",
            albumId = 1L,
            duration = 1000L,
            mimeType = "audio/mpeg",
            fileSize = 4L,
            bitrate = 320000,
            sampleRate = 44100,
            localPath = localFile.absolutePath,
            transferredAt = 100L,
        )
        val dao = mockk<LocalSongDao>(relaxed = true)
        every { dao.getAllSongs() } returns emptyFlow()
        coEvery { dao.getSongById("song-1") } returns existingSong

        val messageClient = mockk<MessageClient>(relaxed = true)
        every {
            messageClient.sendMessage(any(), any(), any())
        } returns Tasks.forResult(1)

        val repository = createRepository(
            dispatcher = dispatcher,
            localSongDao = dao,
            messageClient = messageClient,
        )

        repository.onMetadataReceived(
            metadata = WearTransferMetadata(
                requestId = "dup-req-1",
                songId = "song-1",
                title = "Existing",
                artist = "Artist",
                album = "Album",
                albumId = 1L,
                duration = 1000L,
                mimeType = "audio/mpeg",
                fileSize = 4L,
                bitrate = 320000,
                sampleRate = 44100,
            ),
            sourceNodeId = "phone-node",
        )
        runCurrent()

        verify {
            messageClient.sendMessage(
                "phone-node",
                WearDataPaths.TRANSFER_PROGRESS,
                match { bytes ->
                    val progress = json.decodeFromString<WearTransferProgress>(String(bytes, Charsets.UTF_8))
                    progress.requestId == "dup-req-1" &&
                        progress.status == WearTransferProgress.STATUS_FAILED &&
                        progress.error == WearTransferProgress.ERROR_ALREADY_ON_WATCH
                },
            )
        }

        // Subsequent progress update for the rejected duplicate request must be ignored
        repository.onProgressReceived(
            WearTransferProgress(
                requestId = "dup-req-1",
                songId = "song-1",
                bytesTransferred = 512L,
                totalBytes = 1024L,
                status = WearTransferProgress.STATUS_TRANSFERRING,
            )
        )
        assertThat(repository.activeTransfers.value["dup-req-1"]).isNull()
    }
}
