package com.theveloper.pixelplay.presentation.viewmodel

import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.Song
import org.junit.jupiter.api.Test

class PlaybackQueueListTest {

    private val queue = listOf("a", "b", "a", "c").map { Song.emptySong().copy(id = it) }.toPlaybackQueue()

    @Test
    fun removeSongById_removesEveryCopy() {
        assertThat(queue.removeSongById("a").map { it.id }).containsExactly("b", "c").inOrder()
    }

    @Test
    fun removeSongById_keepsTheSameListWhenTheSongIsNotQueued() {
        assertThat(queue.removeSongById("x")).isSameInstanceAs(queue)
    }
}
