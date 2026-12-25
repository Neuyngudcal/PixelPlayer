package com.theveloper.pixelplay.data.service

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.service.player.DualPlayerEngine
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class PlaybackQueueCaptureTest {

    private val uri = mockk<Uri> { every { this@mockk.toString() } returns "content://media/audio/1" }

    @Test
    fun windowedQueue_isSavedWholeWithTheAbsoluteIndex() {
        val fullQueue = List(5_352) { mediaItem("song-$it") }
        val engine = windowedEngine(fullQueue, windowStart = 2_900, playerIndex = 100)

        val snapshot = capture(engine)!!.toSnapshot { null }!!

        assertThat(snapshot.items).hasSize(5_352)
        assertThat(snapshot.items.first().mediaId).isEqualTo("song-0")
        assertThat(snapshot.items.last().mediaId).isEqualTo("song-5351")
        assertThat(snapshot.currentIndex).isEqualTo(3_000)
        assertThat(snapshot.currentMediaId).isEqualTo("song-3000")
        assertThat(snapshot.currentPositionMs).isEqualTo(POSITION_MS)
        assertThat(snapshot.queueName).isEqualTo("Library")
    }

    @Test
    fun windowedQueue_keepsTheSecondCopyOfASongAsCurrent() {
        val fullQueue = List(500) { mediaItem(if (it == 10 || it == 300) "twice" else "song-$it") }
        val engine = windowedEngine(fullQueue, windowStart = 200, playerIndex = 100)

        val snapshot = capture(engine)!!.toSnapshot { null }!!

        assertThat(snapshot.currentIndex).isEqualTo(300)
        assertThat(snapshot.currentMediaId).isEqualTo("twice")
    }

    @Test
    fun fullPlayerQueue_isReadFromThePlayerAndKeepsTheSecondCopy() {
        val queue = listOf("a", "twice", "b", "twice", "c").map(::mediaItem)
        val engine = engine(playerItems = queue, playerIndex = 3)
        every { engine.isUsingWindowedQueue() } returns false

        val snapshot = capture(engine)!!.toSnapshot { null }!!

        assertThat(snapshot.items.map { it.mediaId }).containsExactly("a", "twice", "b", "twice", "c").inOrder()
        assertThat(snapshot.currentIndex).isEqualTo(3)
    }

    @Test
    fun capture_doesNotReadTheItemsOnThePlayerThread() {
        val timeline = FakeTimeline(List(5_000) { mediaItem("song-$it") })
        val engine = engine(playerItems = emptyList(), playerIndex = 0, timeline = timeline)
        every { engine.isUsingWindowedQueue() } returns false
        val player = engine.masterPlayer

        val capture = capture(engine)!!

        assertThat(timeline.reads).isEqualTo(0)
        verify(exactly = 0) { player.getMediaItemAt(any()) }
        assertThat(capture.toSnapshot { null }!!.items).hasSize(5_000)
    }

    @Test
    fun itemsThatCannotBeRestored_areLeftOutWithoutShiftingTheCurrentSong() {
        val queue = listOf(
            mediaItem("a"),
            MediaItem.Builder().setMediaId("no-uri").build(),
            mediaItem("b"),
            mediaItem("c"),
        )
        val engine = engine(playerItems = queue, playerIndex = 2)
        every { engine.isUsingWindowedQueue() } returns false

        val snapshot = capture(engine)!!.toSnapshot { null }!!

        assertThat(snapshot.items.map { it.mediaId }).containsExactly("a", "b", "c").inOrder()
        assertThat(snapshot.currentIndex).isEqualTo(1)
    }

    @Test
    fun emptyPlayer_hasNothingToCapture() {
        assertThat(capture(engine(playerItems = emptyList(), playerIndex = 0))).isNull()
    }

    private fun capture(engine: DualPlayerEngine) =
        capturePlaybackQueue(engine = engine, shuffleEnabled = false, queueName = "Library")

    private fun windowedEngine(
        fullQueue: List<MediaItem>,
        windowStart: Int,
        playerIndex: Int,
    ): DualPlayerEngine {
        val window = fullQueue.subList(windowStart, windowStart + 200)
        return engine(playerItems = window, playerIndex = playerIndex).also { engine ->
            every { engine.isUsingWindowedQueue() } returns true
            every { engine.getFullQueue() } returns fullQueue
            every { engine.getCurrentAbsoluteIndex() } returns windowStart + playerIndex
        }
    }

    private fun engine(
        playerItems: List<MediaItem>,
        playerIndex: Int,
        timeline: FakeTimeline = FakeTimeline(playerItems),
    ): DualPlayerEngine {
        val player = mockk<Player>(relaxed = true) {
            every { mediaItemCount } returns timeline.windowCount
            every { currentTimeline } returns timeline
            every { currentMediaItemIndex } returns playerIndex
            every { currentMediaItem } returns playerItems.getOrNull(playerIndex)
            every { currentPosition } returns POSITION_MS
        }
        return mockk { every { masterPlayer } returns player }
    }

    private fun mediaItem(mediaId: String): MediaItem =
        MediaItem.Builder().setMediaId(mediaId).setUri(uri).build()

    private class FakeTimeline(private val items: List<MediaItem>) : Timeline() {
        var reads = 0
            private set

        override fun getWindowCount(): Int = items.size

        override fun getWindow(windowIndex: Int, window: Window, defaultPositionProjectionUs: Long): Window {
            reads++
            window.mediaItem = items[windowIndex]
            return window
        }

        override fun getPeriodCount(): Int = items.size

        override fun getPeriod(periodIndex: Int, period: Period, setIds: Boolean): Period = period

        override fun getIndexOfPeriod(uid: Any): Int = -1

        override fun getUidOfPeriod(periodIndex: Int): Any = periodIndex
    }

    private companion object {
        const val POSITION_MS = 61_000L
    }
}
