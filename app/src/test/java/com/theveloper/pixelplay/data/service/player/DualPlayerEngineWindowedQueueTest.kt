package com.theveloper.pixelplay.data.service.player

import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.TransitionMode
import com.theveloper.pixelplay.data.model.TransitionSettings
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.lang.reflect.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** Queue edits while a player holds only 200 songs (400..599) of a 1000-song queue. */
@OptIn(ExperimentalCoroutinesApi::class)
class DualPlayerEngineWindowedQueueTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fullQueue = List(1_000) { item("song-$it") }
    private val window = fullQueue.subList(WINDOW_START, WINDOW_START + 200)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun removeQueueItem_keepsTheRestOfTheFullQueueAndPlaybackRunning() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)

        val removed = engine.editFullQueue { it.removeQueueItem("song-20") }

        assertThat(removed?.index).isEqualTo(20)
        assertThat(engine.queueIds()).isEqualTo(fullIds - "song-20")
        assertThat(master.ids).isEqualTo(fullIds - "song-20")
        assertThat(engine.isUsingWindowedQueue()).isFalse()
        assertThat(engine.getCurrentAbsoluteIndex()).isEqualTo(499)
        assertThat(master.currentId).isEqualTo("song-500")
        // Loading the current song again would be heard as a gap.
        verify(exactly = 0) {
            master.player.setMediaItems(any(), any<Int>(), any())
            master.player.prepare()
        }
    }

    @Test
    fun removeAllCopies_removesTheSongInsideAndOutsideTheWindow() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)
        engine.editFullQueue { it.addMediaItem(501, item("song-20")) }

        engine.editFullQueue { it.removeAllCopies("song-20") }

        assertThat(engine.queueIds()).isEqualTo(fullIds - "song-20")
        assertThat(master.currentId).isEqualTo("song-500")
    }

    @Test
    fun undoRemove_putsTheSongBackAtItsFullQueuePosition() {
        val engine = windowedEngine(FakeQueuePlayer(window, index = 100))

        val removed = engine.editFullQueue { it.removeQueueItem("song-450") }!!
        engine.editFullQueue { it.addMediaItem(removed.index, removed.mediaItem) }

        assertThat(engine.queueIds()).isEqualTo(fullIds)
    }

    @Test
    fun addItemAfterCurrent_insertsRightAfterTheCurrentSongOfTheFullQueue() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)

        // Two calls in a row, as "Play next" for several selected songs does.
        assertThat(engine.editFullQueue { it.addItemAfterCurrent(item("second")) }).isEqualTo(501)
        assertThat(engine.editFullQueue { it.addItemAfterCurrent(item("first")) }).isEqualTo(501)

        val expected = fullIds.toMutableList().apply { addAll(501, listOf("first", "second")) }
        assertThat(master.ids).isEqualTo(expected)
        assertThat(engine.queueIds()).isEqualTo(expected)
        assertThat(master.currentId).isEqualTo("song-500")
        verify(exactly = 0) { master.player.prepare() }
    }

    @Test
    fun addItemAfterCurrent_duringCrossfadeFollowsTheIncomingSong() = runFadeTest {
        val incoming = FakeQueuePlayer(window, index = 100)
        val engine = crossfadingEngine(FakeQueuePlayer(fullQueue, index = 499), incoming)

        engine.editFullQueue { it.addItemAfterCurrent(item("next")) }
        advanceTimeBy(100)
        runCurrent()
        assertThat(engine.isTransitionRunning()).isTrue()
        finishCrossfade(incoming)

        val expected = fullIds.toMutableList().apply { add(501, "next") }
        assertThat(incoming.ids).isEqualTo(expected)
        assertThat(engine.queueIds()).isEqualTo(expected)
    }

    @Test
    fun seekToQueueItem_keepsTheFullQueueAndItsOrder() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)

        // One song outside the window, one inside it.
        assertThat(engine.seekToQueueItem(950, "song-950")).isTrue()
        assertThat(master.currentId).isEqualTo("song-950")
        assertThat(engine.seekToQueueItem(450, "song-450")).isTrue()
        assertThat(master.currentId).isEqualTo("song-450")

        assertThat(master.ids).isEqualTo(fullIds)
        assertThat(engine.queueIds()).isEqualTo(fullIds)
        verify(exactly = 0) { master.player.setMediaItems(any(), any<Int>(), any()) }
    }

    @Test
    fun seekToQueueItem_staysWhenAnotherSongIsThere() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)

        assertThat(engine.seekToQueueItem(950, "song-20")).isFalse()
        assertThat(engine.seekToQueueItem(1_000, "song-20")).isFalse()

        assertThat(master.currentId).isEqualTo("song-500")
    }

    @Test
    fun seekToQueueItem_duringCrossfadeEndsTheFadeOnTheChosenSong() = runFadeTest {
        val incoming = FakeQueuePlayer(window, index = 100)
        val engine = crossfadingEngine(FakeQueuePlayer(fullQueue, index = 499), incoming)

        assertThat(engine.seekToQueueItem(20, "song-20")).isTrue()
        advanceTimeBy(100)
        runCurrent()

        assertThat(engine.masterPlayer).isSameInstanceAs(incoming.player)
        assertThat(incoming.currentId).isEqualTo("song-20")
        assertThat(engine.queueIds()).isEqualTo(fullIds)
        assertThat(engine.getCurrentAbsoluteIndex()).isEqualTo(20)
    }

    @Test
    fun toFullQueueIndex_keepsThePlayerIndexOfAWholeQueue() {
        assertThat(engine(FakeQueuePlayer(fullQueue, index = 7)).toFullQueueIndex(7)).isEqualTo(7)
    }

    @Test
    fun addItemAfterCurrent_startsAnEmptyQueue() {
        val master = FakeQueuePlayer(emptyList(), index = 0)
        val engine = engine(master).apply { setField("queueSnapshot", emptyList<MediaItem>()) }

        assertThat(engine.editFullQueue { it.addItemAfterCurrent(item("only")) }).isEqualTo(0)

        assertThat(master.ids).containsExactly("only")
    }

    @Test
    fun moveQueueItem_usesFullQueueIndicesInsideAndOutsideTheWindow() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)

        assertThat(engine.editFullQueue { it.moveQueueItem(501, 950, "song-501") }).isTrue()

        assertThat(engine.queueIds()).isEqualTo(fullIds.toMutableList().apply { add(950, removeAt(501)) })
        assertThat(master.currentId).isEqualTo("song-500")
    }

    @Test
    fun moveQueueItem_movesNothingWhenTheCallerSeesAnotherSong() {
        val engine = windowedEngine(FakeQueuePlayer(window, index = 100))

        assertThat(engine.editFullQueue { it.moveQueueItem(100, 101, "song-500") }).isFalse()

        assertThat(engine.queueIds()).isEqualTo(fullIds)
    }

    @Test
    fun clearQueueExceptCurrent_leavesOnlyTheCurrentSong() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)

        engine.clearQueueExceptCurrent()

        assertThat(master.ids).containsExactly("song-500")
        assertThat(engine.queueIds()).containsExactly("song-500")
        assertThat(engine.isUsingWindowedQueue()).isFalse()
        verify(exactly = 0) { master.player.addMediaItems(any()) }
    }

    @Test
    fun replacedCurrentSong_reachesTheFullQueueWithoutCuttingIt() {
        val master = FakeQueuePlayer(window, index = 100)
        val engine = windowedEngine(master)

        master.replace(100, item("song-500", title = "New title"))

        assertThat(engine.isUsingWindowedQueue()).isTrue()
        assertThat(engine.queueIds()).isEqualTo(fullIds)
        assertThat(engine.getFullQueue()[500].mediaMetadata.title.toString()).isEqualTo("New title")
    }

    @Test
    fun editDuringCrossfade_changesTheIncomingPlayerAndKeepsTheFade() = runFadeTest {
        val outgoing = FakeQueuePlayer(fullQueue, index = 499)
        val incoming = FakeQueuePlayer(window, index = 100)
        val engine = crossfadingEngine(outgoing, incoming)

        engine.editFullQueue { it.removeQueueItem("song-20") }
        advanceTimeBy(100)
        runCurrent()

        assertThat(engine.isTransitionRunning()).isTrue()
        assertThat(engine.masterPlayer).isSameInstanceAs(outgoing.player)
        assertThat(incoming.ids).isEqualTo(fullIds - "song-20")
        assertThat(incoming.currentId).isEqualTo("song-500")

        finishCrossfade(incoming)

        assertThat(engine.masterPlayer).isSameInstanceAs(incoming.player)
        assertThat(engine.isUsingWindowedQueue()).isFalse()
        assertThat(engine.queueIds()).isEqualTo(fullIds - "song-20")
    }

    @Test
    fun crossfadeWithoutEdits_keepsTheFullQueueBehindTheWindow() = runFadeTest {
        val incoming = FakeQueuePlayer(window, index = 100)
        val engine = crossfadingEngine(FakeQueuePlayer(fullQueue, index = 499), incoming)

        // The incoming song is shown at once, while the outgoing player is still the master.
        assertThat(engine.toFullQueueIndex(incoming.index)).isEqualTo(500)

        finishCrossfade(incoming)

        assertThat(engine.toFullQueueIndex(incoming.index)).isEqualTo(500)

        assertThat(engine.masterPlayer).isSameInstanceAs(incoming.player)
        assertThat(engine.isUsingWindowedQueue()).isTrue()
        assertThat(engine.queueIds()).isEqualTo(fullIds)
        assertThat(engine.getCurrentAbsoluteIndex()).isEqualTo(500)
    }

    @Test
    fun cancelledCrossfade_goesBackToTheQueueOfTheOutgoingPlayer() = runFadeTest {
        val outgoing = FakeQueuePlayer(fullQueue.subList(399, 599), index = 100)
        val engine = crossfadingEngine(outgoing, FakeQueuePlayer(window, index = 100))
        engine.setField("activeWindowStartIndex", 399)
        engine.setField("activePlayerUsesWindowedQueue", true)

        engine.editFullQueue { it.removeQueueItem("song-20") }
        engine.cancelNext()

        assertThat(engine.queueIds()).isEqualTo(fullIds)
        assertThat(engine.getCurrentAbsoluteIndex()).isEqualTo(499)
        assertThat(engine.editFullQueue { it.removeQueueItem("song-20") }).isNotNull()
        assertThat(engine.queueIds()).isEqualTo(fullIds - "song-20")
    }

    private val fullIds = fullQueue.map { it.mediaId }

    private fun DualPlayerEngine.queueIds() = getFullQueue().map { it.mediaId }

    private fun windowedEngine(master: FakeQueuePlayer) = engine(master).apply {
        setField("activeWindowStartIndex", WINDOW_START)
        setField("activePlayerUsesWindowedQueue", true)
    }

    private var fadingEngine: DualPlayerEngine? = null

    /** The fade never ends by itself here, because its clock is not virtual, so stop it. */
    private fun runFadeTest(body: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        try {
            body()
        } finally {
            fadingEngine?.cancelNext()
        }
    }

    /** An engine that is a few steps into the crossfade to [incoming]. */
    private fun TestScope.crossfadingEngine(
        outgoing: FakeQueuePlayer,
        incoming: FakeQueuePlayer,
    ): DualPlayerEngine = engine(outgoing).apply {
        setField("playerB", incoming.player)
        setField("preparedWindowStartIndex", WINDOW_START)
        setField("preparedPlayerUsesWindowedQueue", true)
        fadingEngine = this
        performTransition(TransitionSettings(mode = TransitionMode.OVERLAP, durationMs = 5_000))
        advanceTimeBy(100)
        runCurrent()
    }

    /** Skips to the next song, which ends a crossfade at once. */
    private fun TestScope.finishCrossfade(incoming: FakeQueuePlayer) {
        val index = incoming.index
        incoming.index = index + 1
        advanceTimeBy(100)
        incoming.index = index
        runCurrent()
    }

    private fun engine(master: FakeQueuePlayer): DualPlayerEngine {
        val context = mockk<Context>(relaxed = true) {
            every { getSystemService(Context.AUDIO_SERVICE) } returns mockk<AudioManager>(relaxed = true)
        }
        return DualPlayerEngine(context).apply {
            setField("playerA", master.player)
            setField("queueSnapshot", fullQueue)
            master.listener = getField("masterPlayerListener") as Player.Listener
        }
    }

    private fun DualPlayerEngine.setField(name: String, value: Any?) = field(name).set(this, value)

    private fun DualPlayerEngine.getField(name: String): Any? = field(name).get(this)

    private fun field(name: String) =
        DualPlayerEngine::class.java.getDeclaredField(name).apply { isAccessible = true }

    private fun item(mediaId: String, title: String? = null): MediaItem = MediaItem.Builder()
        .setMediaId(mediaId)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
        .build()

    /** An [ExoPlayer] with a working playlist that reports each edit at once, as the real one does. */
    private class FakeQueuePlayer(initialItems: List<MediaItem>, var index: Int) {
        private val items = initialItems.toMutableList()
        var listener: Player.Listener? = null
        val ids get() = items.map { it.mediaId }
        val currentId get() = items[index].mediaId

        val player: ExoPlayer = mockk(relaxed = true) {
            every { mediaItemCount } answers { items.size }
            every { getMediaItemAt(any()) } answers { items[firstArg()] }
            every { currentMediaItemIndex } answers { index }
            every { currentMediaItem } answers { items.getOrNull(index) }
            every { applicationLooper.thread } returns Thread.currentThread()
            every { playbackState } returns Player.STATE_READY
            every { isPlaying } returns true
            every { playWhenReady } returns true
            every { addMediaItem(any(), any()) } answers { add(firstArg(), listOf(secondArg())) }
            every { addMediaItems(any()) } answers { add(items.size, firstArg()) }
            every { addMediaItems(any<Int>(), any()) } answers { add(firstArg(), secondArg()) }
            every { removeMediaItem(any()) } answers { remove(firstArg(), firstArg<Int>() + 1) }
            every { removeMediaItems(any(), any()) } answers { remove(firstArg(), secondArg()) }
            every { seekTo(any<Int>(), any()) } answers { index = firstArg() }
            every { moveMediaItem(any(), any()) } answers { move(firstArg(), secondArg()) }
        }

        fun replace(at: Int, item: MediaItem) = edit { items[at] = item }

        private fun add(at: Int, added: List<MediaItem>) = edit {
            items.addAll(at, added)
            if (index >= at) index += added.size
        }

        private fun remove(from: Int, to: Int) = edit {
            items.subList(from, to).clear()
            if (index >= to) index -= to - from else if (index >= from) index = from
        }

        private fun move(from: Int, to: Int) = edit {
            val current = items[index]
            items.add(to, items.removeAt(from))
            index = items.indexOfFirst { it === current }
        }

        private fun edit(change: () -> Unit) {
            change()
            listener?.onTimelineChanged(Timeline.EMPTY, Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED)
        }
    }

    companion object {
        private const val WINDOW_START = 400

        /** The stub android.jar leaves the text fields of [Build] null, which the engine reads. */
        @JvmStatic
        @BeforeAll
        fun fillBuildFields() {
            val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe")
                .apply { isAccessible = true }.get(null) as sun.misc.Unsafe
            Build::class.java.declaredFields
                .filter { Modifier.isStatic(it.modifiers) && it.type == String::class.java }
                .forEach { unsafe.putObject(unsafe.staticFieldBase(it), unsafe.staticFieldOffset(it), "") }
        }
    }
}
