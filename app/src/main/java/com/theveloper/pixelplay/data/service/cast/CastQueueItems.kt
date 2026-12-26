package com.theveloper.pixelplay.data.service.cast

/**
 * Pairs the items on the Cast device with positions in the app's queue, so that two copies of one
 * song can be told apart. The pairs count only while the device still has the songs in the order
 * they were sent: it shuffles them by itself in shuffle mode.
 *
 * @param sentIndices queue position of every song sent to the device, in order.
 * @param itemIds every item on the device, in order.
 * @param reportedSongIds song ids by item id; the device reports only the items around the current one.
 */
internal class CastQueueItems(
    private val sentIndices: List<Int>,
    private val itemIds: List<Int>,
    reportedSongIds: Map<Int, String>,
    songIdAt: (Int) -> String?
) {
    private val isInOrder = sentIndices.size == itemIds.size &&
        itemIds.indices.all { offset ->
            val reportedSongId = reportedSongIds[itemIds[offset]]
            reportedSongId == null || reportedSongId == songIdAt(sentIndices[offset])
        }

    fun itemIdAt(queueIndex: Int): Int? =
        if (isInOrder) itemIds.getOrNull(sentIndices.indexOf(queueIndex)) else null

    fun queueIndexOf(itemId: Int): Int? =
        if (isInOrder) sentIndices.getOrNull(itemIds.indexOf(itemId)) else null
}

/**
 * The position in [target] of the copy of [songId] that is at [sourceIndex] in [source]. [target]
 * is the same queue, but may lack some songs. Returns null when [sourceIndex] holds another song.
 */
internal fun indexOfSameCopy(songId: String, source: List<String>, sourceIndex: Int, target: List<String>): Int? {
    if (source.getOrNull(sourceIndex) != songId) return null
    val copiesBefore = source.subList(0, sourceIndex).count { it == songId }
    return target.indices.filter { target[it] == songId }.getOrNull(copiesBefore)
}
