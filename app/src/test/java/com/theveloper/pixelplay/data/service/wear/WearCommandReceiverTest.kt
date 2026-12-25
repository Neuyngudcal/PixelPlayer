package com.theveloper.pixelplay.data.service.wear

import android.media.AudioManager
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.google.android.gms.wearable.MessageEvent
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.preferences.PlaylistPreferencesRepository
import com.theveloper.pixelplay.data.repository.MusicRepository
import com.theveloper.pixelplay.data.service.MusicNotificationProvider
import com.theveloper.pixelplay.data.service.player.DualPlayerEngine
import com.theveloper.pixelplay.data.service.player.QueueSourceNameHolder
import com.theveloper.pixelplay.shared.WearDataPaths
import com.theveloper.pixelplay.shared.WearFavoriteSyncRequest
import com.theveloper.pixelplay.shared.WearFavoriteSyncResponse
import com.theveloper.pixelplay.shared.WearLibraryState
import com.theveloper.pixelplay.shared.WearPlaybackCommand
import com.theveloper.pixelplay.shared.WearPlaybackResult
import com.theveloper.pixelplay.shared.WearTransferProgress
import com.theveloper.pixelplay.shared.WearVolumeCommand
import com.theveloper.pixelplay.shared.WearVolumeState
import com.theveloper.pixelplay.utils.MediaItemBuilder
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WearCommandReceiverTest {

    private val json = Json { ignoreUnknownKeys = true }

    @AfterEach
    fun tearDown() {
        unmockkObject(MediaItemBuilder)
    }

    private fun testSong(
        id: String = "101",
        contentUriString: String = "content://media/external/audio/media/101",
        path: String = "/storage/emulated/0/Music/track.mp3",
    ): Song = Song.emptySong().copy(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        path = path,
        contentUriString = contentUriString,
        mimeType = "audio/mpeg",
    )

    private fun messageEvent(path: String, payload: ByteArray, nodeId: String = "watch-1"): MessageEvent {
        return mockk {
            every { this@mockk.path } returns path
            every { data } returns payload
            every { sourceNodeId } returns nodeId
        }
    }

    private fun createReceiver(
        dispatcher: kotlinx.coroutines.CoroutineDispatcher,
        sentMessages: MutableList<Triple<String, String, ByteArray>> = mutableListOf(),
        dispatchedCustomCommands: MutableList<Pair<String, Bundle?>> = mutableListOf(),
        controller: MediaController = mockk(relaxed = true),
        musicRepository: MusicRepository = mockk(relaxed = true),
        transferStateStore: PhoneWatchTransferStateStore = PhoneWatchTransferStateStore(),
        audioManager: AudioManager = mockk(relaxed = true),
        queueSourceNameHolder: QueueSourceNameHolder = QueueSourceNameHolder(),
    ): WearCommandReceiver {
        return WearCommandReceiver().apply {
            this.musicRepository = musicRepository
            this.playlistPreferencesRepository = mockk<PlaylistPreferencesRepository>(relaxed = true)
            this.dualPlayerEngine = mockk<DualPlayerEngine>(relaxed = true) {
                coEvery { resolveMediaItem(any()) } answers { firstArg() }
            }
            this.queueSourceNameHolder = queueSourceNameHolder
            this.queueSourceNameResolver = mockk {
                coEvery { resolve("album", "7") } returns "5SOS5"
            }
            this.directTransferCoordinator = mockk(relaxed = true)
            this.transferCancellationStore = PhoneWatchTransferCancellationStore()
            this.transferStateStore = transferStateStore
            this.ioDispatcher = dispatcher
            this.audioManagerProvider = { audioManager }
            this.messageSender = { nodeId, path, payload ->
                sentMessages.add(Triple(nodeId, path, payload))
            }
            this.controllerInvoker = { action, _ -> action(controller) }
            this.customCommandDispatcher = { _, action, populateExtras ->
                val argsBundle = populateExtras?.let { populate ->
                    mockk<Bundle>(relaxed = true).also(populate)
                }
                dispatchedCustomCommands.add(action to argsBundle)
            }
        }
    }

    @Test
    fun isSongEligibleForWatchSave_allowsLocalAndRejectsCloudSchemes() {
        assertThat(WearCommandReceiver.isSongEligibleForWatchSave(testSong())).isTrue()
        assertThat(
            WearCommandReceiver.isSongEligibleForWatchSave(
                testSong(contentUriString = "telegram://1/2", path = "/cache/t.mp3")
            )
        ).isFalse()
        assertThat(
            WearCommandReceiver.isSongEligibleForWatchSave(
                testSong(contentUriString = "netease://123", path = "")
            )
        ).isFalse()
        assertThat(
            WearCommandReceiver.isSongEligibleForWatchSave(
                testSong(contentUriString = "navidrome://abc", path = "")
            )
        ).isFalse()
    }

    @Test
    fun onMessageReceived_handlesWatchLibraryStateAndTransferProgress() {
        val stateStore = PhoneWatchTransferStateStore()
        stateStore.markRequested("req-dup", "song-55")
        val receiver = createReceiver(
            dispatcher = StandardTestDispatcher(),
            transferStateStore = stateStore,
        )

        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.WATCH_LIBRARY_STATE,
                payload = json.encodeToString(WearLibraryState(listOf("song-1", "song-2"))).toByteArray(),
            )
        )
        assertThat(stateStore.watchSongIds.value).containsExactly("song-1", "song-2")

        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.TRANSFER_PROGRESS,
                payload = json.encodeToString(
                    WearTransferProgress(
                        requestId = "req-dup",
                        songId = "song-55",
                        bytesTransferred = 0L,
                        totalBytes = 0L,
                        status = WearTransferProgress.STATUS_FAILED,
                        error = WearTransferProgress.ERROR_ALREADY_ON_WATCH,
                    )
                ).toByteArray(),
            )
        )

        val transfer = stateStore.transfers.value["req-dup"]
        assertThat(transfer?.status).isEqualTo(WearTransferProgress.STATUS_FAILED)
        assertThat(transfer?.error).isEqualTo(WearTransferProgress.ERROR_ALREADY_ON_WATCH)
        assertThat(stateStore.watchSongIds.value).contains("song-55")
    }

    @Test
    fun onMessageReceived_handlesFavoritesSyncRequest() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val sentMessages = mutableListOf<Triple<String, String, ByteArray>>()
        val musicRepository = mockk<MusicRepository>(relaxed = true) {
            coEvery { getFavoriteSongIdsOnce() } returns setOf("s1", "s3")
        }
        val receiver = createReceiver(
            dispatcher = dispatcher,
            sentMessages = sentMessages,
            musicRepository = musicRepository,
        )

        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.FAVORITES_SYNC_REQUEST,
                payload = json.encodeToString(WearFavoriteSyncRequest(listOf("s1", "s2", "s3"))).toByteArray(),
            )
        )
        advanceUntilIdle()

        assertThat(sentMessages).hasSize(1)
        assertThat(sentMessages[0].second).isEqualTo(WearDataPaths.FAVORITES_SYNC_STATE)
        val response = json.decodeFromString<WearFavoriteSyncResponse>(String(sentMessages[0].third))
        assertThat(response.states.map { it.songId to it.isFavorite }).containsExactly(
            "s1" to true,
            "s2" to false,
            "s3" to true,
        ).inOrder()
    }

    @Test
    fun onMessageReceived_handlesVolumeQueryAndEmitsVolumeState() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val sentMessages = mutableListOf<Triple<String, String, ByteArray>>()
        val audioManager = mockk<AudioManager>(relaxed = true) {
            every { getStreamMaxVolume(AudioManager.STREAM_MUSIC) } returns 15
            every { getStreamVolume(AudioManager.STREAM_MUSIC) } returns 9
        }
        val receiver = createReceiver(
            dispatcher = dispatcher,
            sentMessages = sentMessages,
            audioManager = audioManager,
        )

        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.VOLUME_COMMAND,
                payload = json.encodeToString(WearVolumeCommand(WearVolumeCommand.QUERY)).toByteArray(),
            )
        )
        advanceUntilIdle()

        assertThat(sentMessages).hasSize(1)
        assertThat(sentMessages[0].second).isEqualTo(WearDataPaths.VOLUME_STATE)
        val volumeState = json.decodeFromString<WearVolumeState>(String(sentMessages[0].third))
        assertThat(volumeState.level).isEqualTo(9)
        assertThat(volumeState.max).isEqualTo(15)
    }

    @Test
    fun onMessageReceived_handlesPlayItemAndTargetedToggleFavoriteWithPlaybackResult() = runTest {
        mockkObject(MediaItemBuilder)
        val builtMediaItem = mockk<MediaItem>(relaxed = true)
        every { MediaItemBuilder.build(any()) } returns builtMediaItem

        val dispatcher = StandardTestDispatcher(testScheduler)
        val sentMessages = mutableListOf<Triple<String, String, ByteArray>>()
        val controller = mockk<MediaController>(relaxed = true)
        val song = testSong(id = "song-99")
        val musicRepository = mockk<MusicRepository>(relaxed = true) {
            every { getSongsByIds(listOf("song-99")) } returns flowOf(listOf(song))
            every { getSongsByIds(listOf("missing")) } returns flowOf(emptyList())
            coEvery { setFavoriteStatus("song-99", true) } just runs
        }
        val receiver = createReceiver(
            dispatcher = dispatcher,
            sentMessages = sentMessages,
            controller = controller,
            musicRepository = musicRepository,
        )

        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.PLAYBACK_COMMAND,
                payload = json.encodeToString(
                    WearPlaybackCommand(
                        action = WearPlaybackCommand.PLAY_ITEM,
                        songId = "song-99",
                        requestId = "play-req-1",
                    )
                ).toByteArray(),
            )
        )
        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.PLAYBACK_COMMAND,
                payload = json.encodeToString(
                    WearPlaybackCommand(
                        action = WearPlaybackCommand.PLAY_ITEM,
                        songId = "missing",
                        requestId = "play-req-2",
                    )
                ).toByteArray(),
            )
        )
        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.PLAYBACK_COMMAND,
                payload = json.encodeToString(
                    WearPlaybackCommand(
                        action = WearPlaybackCommand.TOGGLE_FAVORITE,
                        songId = "song-99",
                        targetEnabled = true,
                        requestId = "fav-req-1",
                    )
                ).toByteArray(),
            )
        )
        advanceUntilIdle()

        verify(exactly = 1) { controller.setMediaItem(builtMediaItem) }
        verify(exactly = 1) { controller.prepare() }
        verify(exactly = 1) { controller.play() }
        coVerify(exactly = 1) { musicRepository.setFavoriteStatus("song-99", true) }

        val results = sentMessages
            .filter { it.second == WearDataPaths.PLAYBACK_RESULT }
            .map { json.decodeFromString<WearPlaybackResult>(String(it.third)) }
        assertThat(results.map { it.requestId to it.success }).containsExactly(
            "play-req-1" to true,
            "play-req-2" to false,
            "fav-req-1" to true,
        )
    }

    @Test
    fun onMessageReceived_namesQueuesStartedFromTheWatch() = runTest {
        mockkObject(MediaItemBuilder)
        every { MediaItemBuilder.build(any()) } returns mockk<MediaItem>(relaxed = true)
        val song = testSong(id = "song-99")
        val holder = QueueSourceNameHolder().apply { onQueueNamed("Liked Songs") }
        val receiver = createReceiver(
            dispatcher = StandardTestDispatcher(testScheduler),
            musicRepository = mockk(relaxed = true) {
                every { getSongsForAlbum(7L) } returns flowOf(listOf(song))
                every { getSongsByIds(listOf("song-99")) } returns flowOf(listOf(song))
            },
            queueSourceNameHolder = holder,
        )
        fun send(command: WearPlaybackCommand) {
            receiver.onMessageReceived(
                messageEvent(WearDataPaths.PLAYBACK_COMMAND, json.encodeToString(command).toByteArray())
            )
            advanceUntilIdle()
        }

        send(
            WearPlaybackCommand(
                action = WearPlaybackCommand.PLAY_FROM_CONTEXT,
                songId = "song-99",
                contextType = "album",
                contextId = "7",
            )
        )
        assertThat(holder.current).isEqualTo("5SOS5")

        send(WearPlaybackCommand(action = WearPlaybackCommand.PLAY_ITEM, songId = "song-99"))
        assertThat(holder.current).isEqualTo("Library")
    }

    @Test
    fun onMessageReceived_handlesSleepTimerAndQueueInsertionCommands() = runTest {
        mockkObject(MediaItemBuilder)
        val builtMediaItem = mockk<MediaItem>(relaxed = true)
        every { MediaItemBuilder.build(any()) } returns builtMediaItem

        val dispatcher = StandardTestDispatcher(testScheduler)
        val dispatchedCustomCommands = mutableListOf<Pair<String, Bundle?>>()
        val controller = mockk<MediaController>(relaxed = true) {
            every { mediaItemCount } returns 4
            every { currentMediaItemIndex } returns 1
        }
        val song = testSong(id = "song-20")
        val musicRepository = mockk<MusicRepository>(relaxed = true) {
            every { getSongsByIds(listOf("song-20")) } returns flowOf(listOf(song))
        }
        val receiver = createReceiver(
            dispatcher = dispatcher,
            dispatchedCustomCommands = dispatchedCustomCommands,
            controller = controller,
            musicRepository = musicRepository,
        )
        // The controller sees only a part of the queue here, the engine all of it.
        val fullQueuePlayer = mockk<Player>(relaxed = true) {
            every { mediaItemCount } returns 1_000
            every { currentMediaItemIndex } returns 500
        }
        every { receiver.dualPlayerEngine.editFullQueue(any<(Player) -> Int>()) } answers {
            firstArg<(Player) -> Int>().invoke(fullQueuePlayer)
        }

        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.PLAYBACK_COMMAND,
                payload = json.encodeToString(
                    WearPlaybackCommand(
                        action = WearPlaybackCommand.PLAY_NEXT_FROM_CONTEXT,
                        songId = "song-20",
                    )
                ).toByteArray(),
            )
        )
        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.PLAYBACK_COMMAND,
                payload = json.encodeToString(
                    WearPlaybackCommand(
                        action = WearPlaybackCommand.ADD_TO_QUEUE_FROM_CONTEXT,
                        songId = "song-20",
                    )
                ).toByteArray(),
            )
        )
        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.PLAYBACK_COMMAND,
                payload = json.encodeToString(
                    WearPlaybackCommand(
                        action = WearPlaybackCommand.SET_SLEEP_TIMER_DURATION,
                        durationMinutes = 30,
                    )
                ).toByteArray(),
            )
        )
        receiver.onMessageReceived(
            messageEvent(
                path = WearDataPaths.PLAYBACK_COMMAND,
                payload = json.encodeToString(
                    WearPlaybackCommand(
                        action = WearPlaybackCommand.CANCEL_SLEEP_TIMER,
                    )
                ).toByteArray(),
            )
        )
        advanceUntilIdle()

        verify(exactly = 1) { fullQueuePlayer.addMediaItem(501, builtMediaItem) }
        verify(exactly = 0) { controller.addMediaItem(any(), any()) }
        verify(exactly = 1) { controller.addMediaItem(builtMediaItem) }

        assertThat(dispatchedCustomCommands.map { it.first }).containsExactly(
            MusicNotificationProvider.CUSTOM_COMMAND_SET_SLEEP_TIMER_DURATION,
            MusicNotificationProvider.CUSTOM_COMMAND_CANCEL_SLEEP_TIMER,
        ).inOrder()
        val sleepTimerBundle = requireNotNull(dispatchedCustomCommands[0].second)
        verify(exactly = 1) {
            sleepTimerBundle.putInt(
                MusicNotificationProvider.EXTRA_SLEEP_TIMER_MINUTES,
                30,
            )
        }
    }
}
