package com.theveloper.pixelplay.data.service.player

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class QueueSourceNameHolderTest {

    private val holder = QueueSourceNameHolder()

    @Test
    fun `restore publishes the saved name after a cold start`() {
        holder.restore("Liked Songs")

        assertEquals("Liked Songs", holder.current)
        assertEquals("Liked Songs", holder.restoredName.value)
    }

    @Test
    fun `restore does not replace the name of a queue started meanwhile`() {
        holder.onQueueNamed("New Album")

        holder.restore("Liked Songs")

        assertEquals("New Album", holder.current)
        assertNull(holder.restoredName.value)
    }

    @Test
    fun `restore ignores snapshots saved without a name`() {
        holder.restore(null)
        holder.restore("")

        assertNull(holder.current)
        assertNull(holder.restoredName.value)
    }

    @Test
    fun `clearing the queue name forgets it`() {
        holder.onQueueNamed("New Album")

        holder.onQueueNamed("")

        assertNull(holder.current)
    }
}
