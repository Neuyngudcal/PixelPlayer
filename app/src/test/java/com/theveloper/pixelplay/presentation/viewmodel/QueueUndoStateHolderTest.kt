package com.theveloper.pixelplay.presentation.viewmodel

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.service.player.DualPlayerEngine
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueueUndoStateHolderTest {

    private val playerItems = List(300) { MediaItem.Builder().setMediaId("song-$it").build() }.toMutableList()
    private val originalItems = playerItems.toList()
    private val player = mockk<Player> {
        every { mediaItemCount } answers { playerItems.size }
        every { getMediaItemAt(any()) } answers { playerItems[firstArg()] }
        every { removeMediaItem(any()) } answers { playerItems.removeAt(firstArg()) }
        every { addMediaItem(any(), any()) } answers { playerItems.add(firstArg(), secondArg()) }
    }
    private val engine = mockk<DualPlayerEngine> {
        every { editFullQueue(any<(Player) -> Any?>()) } answers { firstArg<(Player) -> Any?>()(player) }
    }
    private val holder = QueueUndoStateHolder(engine)
    private val songs = originalItems.map { Song.emptySong().copy(id = it.mediaId, title = it.mediaId) }
    private var state = PlayerUiState(currentPlaybackQueue = songs.toPlaybackQueue())

    @Test
    fun removeAndUndo_useTheFullQueuePositionInPlayerAndUi() = runTest {
        remove("song-250")

        assertThat(state.lastRemovedQueueIndex).isEqualTo(250)
        assertThat(state.showQueueItemUndoBar).isTrue()
        assertThat(playerItems).isEqualTo(originalItems - originalItems[250])
        assertThat(state.currentPlaybackQueue).isEqualTo(songs - songs[250])

        undo()

        assertThat(playerItems).isEqualTo(originalItems)
        assertThat(state.currentPlaybackQueue).isEqualTo(songs)
        assertThat(state.showQueueItemUndoBar).isFalse()
    }

    @Test
    fun removeAndUndo_takeTheChosenCopyOfASongThatIsQueuedTwice() = runTest {
        playerItems.add(200, originalItems[20])
        state = state.copy(currentPlaybackQueue = (songs.take(200) + songs[20] + songs.drop(200)).toPlaybackQueue())
        val itemsWithCopy = playerItems.toList()

        remove("song-20", indexInQueue = 200)

        assertThat(state.lastRemovedQueueIndex).isEqualTo(200)
        assertThat(playerItems).isEqualTo(originalItems)
        assertThat(state.currentPlaybackQueue).isEqualTo(songs)

        undo()

        assertThat(playerItems).isEqualTo(itemsWithCopy)
    }

    @Test
    fun remove_findsTheSongWhenItsPositionIsOutOfDate() = runTest {
        remove("song-250", indexInQueue = 249)

        assertThat(playerItems).isEqualTo(originalItems - originalItems[250])
    }

    @Test
    fun undo_leavesTheUiListToTheNextSyncWhenItIsOutOfStep() = runTest {
        remove("song-250")
        state = state.copy(currentPlaybackQueue = songs.toPlaybackQueue())

        undo()

        assertThat(playerItems).isEqualTo(originalItems)
        assertThat(state.currentPlaybackQueue).isEqualTo(songs)
    }

    @Test
    fun undoBar_hidesAfterItsTimeout() = runTest {
        remove("song-250")

        advanceTimeBy(4_000)
        runCurrent()

        assertThat(state.showQueueItemUndoBar).isFalse()
        assertThat(state.lastRemovedQueueSong).isNull()
    }

    private fun TestScope.remove(songId: String, indexInQueue: Int? = null) = holder.removeSongFromQueue(
        scope = this,
        songId = songId,
        indexInQueue = indexInQueue,
        getUiState = { state },
        updateUiState = { mutation -> state = mutation(state) },
    )

    private fun undo() = holder.undoRemoveSongFromQueue(
        getUiState = { state },
        updateUiState = { mutation -> state = mutation(state) },
    )
}
