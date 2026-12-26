package com.theveloper.pixelplay.presentation.components.scoped

import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.Song
import org.junit.jupiter.api.Test

class QueueSongSelectionTest {

    private val queue = listOf("a", "b", "c", "a").map { Song.emptySong().copy(id = it) }

    @Test
    fun indexIn_keepsTheChosenCopyOfASongThatIsQueuedTwice() {
        assertThat(QueueSongSelection(queue[3], queueIndex = 3).indexIn(queue)).isEqualTo(3)
    }

    @Test
    fun indexIn_isNullWhenThePositionNowHoldsAnotherSong() {
        assertThat(QueueSongSelection(queue[3], queueIndex = 3).indexIn(queue.reversed().drop(1) + queue[1])).isNull()
    }

    @Test
    fun indexIn_isNullWhenTheQueueGotShorter() {
        assertThat(QueueSongSelection(queue[3], queueIndex = 3).indexIn(queue.take(2))).isNull()
    }
}
