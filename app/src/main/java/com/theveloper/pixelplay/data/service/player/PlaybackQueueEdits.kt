package com.theveloper.pixelplay.data.service.player

import androidx.media3.common.MediaItem
import androidx.media3.common.Player

internal data class RemovedQueueItem(val index: Int, val mediaItem: MediaItem)

/** Whether [player] holds exactly the part of [fullQueue] that starts at [windowStartIndex]. */
internal fun holdsQueueWindow(
    player: Player,
    fullQueue: List<MediaItem>,
    windowStartIndex: Int
): Boolean {
    val count = player.mediaItemCount
    if (count == 0 || windowStartIndex < 0 || windowStartIndex + count > fullQueue.size) return false
    return (0 until count).all { index ->
        player.getMediaItemAt(index).mediaId == fullQueue[windowStartIndex + index].mediaId
    }
}

/**
 * Adds the rest of [fullQueue] around the window that [player] holds. The current item stays
 * loaded, so playback goes on without a new prepare. Returns false, and changes nothing, when the
 * player does not hold that window.
 */
internal fun expandQueueWindowInPlace(
    player: Player,
    fullQueue: List<MediaItem>,
    windowStartIndex: Int
): Boolean {
    if (!holdsQueueWindow(player, fullQueue, windowStartIndex)) return false
    val windowEndIndex = windowStartIndex + player.mediaItemCount
    if (windowEndIndex < fullQueue.size) {
        player.addMediaItems(fullQueue.subList(windowEndIndex, fullQueue.size))
    }
    if (windowStartIndex > 0) {
        player.addMediaItems(0, fullQueue.subList(0, windowStartIndex))
    }
    return true
}

/** Adds [mediaItem] right after the current item and returns its index. */
internal fun Player.addItemAfterCurrent(mediaItem: MediaItem): Int {
    val index = (currentMediaItemIndex + 1).coerceIn(0, mediaItemCount)
    addMediaItem(index, mediaItem)
    return index
}

/**
 * Removes the item with [mediaId] at [preferredIndex], or the first one when that position holds
 * another song. The same song can be queued twice. Returns null when the queue has none.
 */
internal fun Player.removeQueueItem(mediaId: String, preferredIndex: Int? = null): RemovedQueueItem? {
    val indices = 0 until mediaItemCount
    val index = preferredIndex?.takeIf { it in indices && getMediaItemAt(it).mediaId == mediaId }
        ?: indices.firstOrNull { getMediaItemAt(it).mediaId == mediaId }
        ?: return null
    val removed = RemovedQueueItem(index, getMediaItemAt(index))
    removeMediaItem(index)
    return removed
}

/** Removes every copy of the song with [mediaId], for example when its file is deleted. */
internal fun Player.removeAllCopies(mediaId: String) {
    for (index in mediaItemCount - 1 downTo 0) {
        if (getMediaItemAt(index).mediaId == mediaId) removeMediaItem(index)
    }
}

/**
 * Moves an item, unless [fromIndex] does not hold [expectedMediaId]: the caller's list is then out
 * of step with the player, and the move would hit another song.
 */
internal fun Player.moveQueueItem(fromIndex: Int, toIndex: Int, expectedMediaId: String): Boolean {
    val indices = 0 until mediaItemCount
    if (fromIndex !in indices || toIndex !in indices) return false
    if (getMediaItemAt(fromIndex).mediaId != expectedMediaId) return false
    moveMediaItem(fromIndex, toIndex)
    return true
}

internal fun Player.removeAllButCurrentItem() {
    val currentIndex = currentMediaItemIndex
    val count = mediaItemCount
    if (currentIndex !in 0 until count) return
    if (currentIndex + 1 < count) removeMediaItems(currentIndex + 1, count)
    if (currentIndex > 0) removeMediaItems(0, currentIndex)
}
