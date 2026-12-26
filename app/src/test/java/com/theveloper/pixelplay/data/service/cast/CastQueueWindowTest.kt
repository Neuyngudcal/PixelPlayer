package com.theveloper.pixelplay.data.service.cast

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class CastQueueWindowTest {

    @Test
    fun `a short queue is sent whole`() {
        val window = CastQueueWindow(songs(40), startIndex = 39)

        assertThat(window.positions).isEqualTo(0..39)
        assertThat(window.holdsWholeQueue).isTrue()
        assertThat(window.nextAppend(repeatsQueue = true)).isNull()
        assertThat(window.nextPrepend()).isNull()
    }

    @Test
    fun `a long queue is sent around the current song and extended while it plays`() {
        val window = CastQueueWindow(songs(5_000), startIndex = 2_000)
        assertThat(window.positions).isEqualTo(1_995..2_020)

        window.moveTo("2009")
        assertThat(window.nextAppend(repeatsQueue = false)).isNull()

        window.moveTo("2010")
        val added = window.nextAppend(repeatsQueue = false)
        assertThat(added).isEqualTo(2_021..2_040)
        window.extend(added!!)
        assertThat(window.positions).isEqualTo(1_995..2_040)
        assertThat(window.nextAppend(repeatsQueue = false)).isNull()
    }

    @Test
    fun `the known copy of a song that is queued twice is followed`() {
        val queue = songs(5_000).toMutableList().also { it[2_012] = "2001" }
        val window = CastQueueWindow(queue, startIndex = 2_000)

        window.moveTo("2001")
        assertThat(window.nextAppend(repeatsQueue = false)).isNull()

        window.moveTo("2001", queueIndex = 2_012)
        assertThat(window.nextAppend(repeatsQueue = false)).isEqualTo(2_021..2_040)
    }

    @Test
    fun `going back adds the songs before the window`() {
        val window = CastQueueWindow(songs(5_000), startIndex = 10)
        assertThat(window.nextPrepend()).isNull()

        window.moveTo("7")
        val added = window.nextPrepend()
        assertThat(added).isEqualTo(0..4)
        window.extend(added!!)
        assertThat(window.first).isEqualTo(0)
        assertThat(window.nextPrepend()).isNull()
    }

    @Test
    fun `the end of the queue is the end unless it repeats`() {
        val window = CastQueueWindow(songs(50), startIndex = 45)
        assertThat(window.positions).isEqualTo(40..49)

        assertThat(window.nextAppend(repeatsQueue = false)).isNull()
        val wrapped = window.nextAppend(repeatsQueue = true)
        assertThat(wrapped).isEqualTo(50..69)
        assertThat(wrapped!!.map(window::indexAt)).isEqualTo((0..19).toList())
    }

    @Test
    fun `a repeating queue never gets the same song twice`() {
        val window = CastQueueWindow(songs(50), startIndex = 45)
        repeat(10) {
            window.moveTo((window.positions.last % 50).toString())
            window.nextAppend(repeatsQueue = true)?.let(window::extend)
        }

        assertThat(window.holdsWholeQueue).isTrue()
        assertThat(window.positions.map(window::indexAt)).containsNoDuplicates()
        window.moveTo("40")
        assertThat(window.nextPrepend()).isNull()
    }

    @Test
    fun `a song that is in the queue twice is followed from where playback is`() {
        val ids = songs(200).toMutableList().also { it[108] = "95" }
        val window = CastQueueWindow(ids, startIndex = 100)

        window.moveTo("107")
        window.moveTo("95")

        // At 108, not back at 95: there are 12 songs left, so nothing to add at either end.
        assertThat(window.nextPrepend()).isNull()
        window.moveTo("110")
        assertThat(window.nextAppend(repeatsQueue = false)).isEqualTo(121..140)
    }

    private fun songs(count: Int): List<String> = List(count) { it.toString() }
}
