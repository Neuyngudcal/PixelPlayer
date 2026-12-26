package com.theveloper.pixelplay.data.service.cast

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class CastQueueItemsTest {

    private val queue = listOf("a", "b", "c", "a", "d", "e")

    @Test
    fun `each copy of a song has its own item`() {
        val items = items(sent = queue.indices.toList(), itemIds = listOf(11, 12, 13, 14, 15, 16))

        assertThat(items.itemIdAt(0)).isEqualTo(11)
        assertThat(items.itemIdAt(3)).isEqualTo(14)
        assertThat(items.queueIndexOf(14)).isEqualTo(3)
    }

    @Test
    fun `positions count from the part of the queue that was sent`() {
        val items = items(sent = listOf(2, 3, 4), itemIds = listOf(21, 22, 23), reported = mapOf(22 to "a"))

        assertThat(items.itemIdAt(3)).isEqualTo(22)
        assertThat(items.itemIdAt(0)).isNull()
        assertThat(items.queueIndexOf(23)).isEqualTo(4)
        assertThat(items.queueIndexOf(99)).isNull()
    }

    @Test
    fun `nothing is paired when the device has another number of items`() {
        val items = items(sent = queue.indices.toList(), itemIds = listOf(11, 12))

        assertThat(items.itemIdAt(0)).isNull()
        assertThat(items.queueIndexOf(11)).isNull()
    }

    @Test
    fun `nothing is paired when the device changed the order`() {
        val items = items(sent = listOf(0, 1, 2), itemIds = listOf(13, 11, 12), reported = mapOf(13 to "c"))

        assertThat(items.itemIdAt(0)).isNull()
        assertThat(items.queueIndexOf(13)).isNull()
    }

    @Test
    fun `the same copy is found after songs were left out`() {
        val target = listOf("a", "c", "a", "d")

        assertThat(indexOfSameCopy("a", queue, sourceIndex = 3, target)).isEqualTo(2)
        assertThat(indexOfSameCopy("a", queue, sourceIndex = 0, target)).isEqualTo(0)
        assertThat(indexOfSameCopy("a", queue, sourceIndex = 1, target)).isNull()
        assertThat(indexOfSameCopy("b", queue, sourceIndex = 1, target)).isNull()
    }

    private fun items(sent: List<Int>, itemIds: List<Int>, reported: Map<Int, String> = emptyMap()) =
        CastQueueItems(sent, itemIds, reported, queue::getOrNull)
}
