package com.theveloper.pixelplay.data.service.player

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QueueSourceNameHolderTest {

    private val holder = QueueSourceNameHolder()

    @Test
    fun `restore publishes the saved name after a cold start`() {
        holder.restore("Liked Songs")

        assertEquals("Liked Songs", holder.current)
        assertEquals(listOf("Liked Songs"), holder.namesSetOutsideUi.replayCache)
    }

    @Test
    fun `restore does not replace the name of a queue started meanwhile`() {
        holder.onQueueNamed("New Album")

        holder.restore("Liked Songs")

        assertEquals("New Album", holder.current)
        assertTrue(holder.namesSetOutsideUi.replayCache.isEmpty())
    }

    @Test
    fun `restore ignores snapshots saved without a name`() {
        holder.restore(null)
        holder.restore("")

        assertNull(holder.current)
        assertTrue(holder.namesSetOutsideUi.replayCache.isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `the same queue started twice outside the UI is announced both times`() = runTest {
        val announced = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.namesSetOutsideUi.collect { announced += it }
        }

        holder.onQueueStartedOutsideUi("5SOS5")
        holder.onQueueNamed("Liked Songs")
        holder.onQueueStartedOutsideUi("5SOS5")

        assertEquals(listOf("5SOS5", "5SOS5"), announced)
        assertEquals("5SOS5", holder.current)
    }

    @Test
    fun `clearing the queue name forgets it`() {
        holder.onQueueNamed("New Album")

        holder.onQueueNamed("")

        assertNull(holder.current)
    }
}
