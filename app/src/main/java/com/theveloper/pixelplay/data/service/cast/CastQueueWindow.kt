package com.theveloper.pixelplay.data.service.cast

import kotlin.math.abs

/**
 * The part of a queue that has been sent to the Cast device. A Cast message holds at most 64 KB,
 * about 100 songs, so a long queue is sent around the current song and extended as it plays.
 *
 * Positions past the end of the queue continue from its start, for a repeating queue.
 */
internal class CastQueueWindow(private val songIds: List<String>, startIndex: Int) {
    private val size = songIds.size
    private var current = startIndex

    var first: Int = if (size <= WHOLE_QUEUE_LIMIT) 0 else (startIndex - SONGS_BEFORE).coerceAtLeast(0)
        private set
    private var end: Int =
        if (size <= WHOLE_QUEUE_LIMIT) size else (startIndex + SONGS_AFTER + 1).coerceAtMost(size)

    val positions: IntRange get() = first until end

    /** The Cast device can repeat the queue by itself once it has every song. */
    val holdsWholeQueue: Boolean get() = end - first >= size

    fun indexAt(position: Int): Int = position % size

    /**
     * Follows the song reported by the Cast device. When the queue has it twice, this is the one at
     * [queueIndex], or the nearest one when that is not known.
     */
    fun moveTo(songId: String, queueIndex: Int? = null) {
        current = positions
            .filter { songIds[indexAt(it)] == songId && (queueIndex == null || indexAt(it) == queueIndex) }
            .minByOrNull { abs(it - current) }
            ?: return
    }

    /** Positions to add at the end, or null when enough songs are left to play. */
    fun nextAppend(repeatsQueue: Boolean): IntRange? {
        if (end - 1 - current > REFILL_AHEAD) return null
        val limit = if (repeatsQueue) first + size else size
        return (end until minOf(end + CHUNK_SIZE, limit)).takeUnless { it.isEmpty() }
    }

    /** Positions to add at the start, or null when there is still a previous song to go back to. */
    fun nextPrepend(): IntRange? {
        if (current - first > REFILL_BEHIND) return null
        val from = maxOf(0, first - CHUNK_SIZE, end - size)
        return (from until first).takeUnless { it.isEmpty() }
    }

    /** Records that [added], from [nextAppend] or [nextPrepend], reached the Cast device. */
    fun extend(added: IntRange) {
        if (added.first >= end) end = added.last + 1 else first = added.first
    }

    companion object {
        const val WHOLE_QUEUE_LIMIT = 40
        const val SONGS_BEFORE = 5
        const val SONGS_AFTER = 20
        const val CHUNK_SIZE = 20
        const val REFILL_AHEAD = 10
        const val REFILL_BEHIND = 2
    }
}
