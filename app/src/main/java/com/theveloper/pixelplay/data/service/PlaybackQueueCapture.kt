package com.theveloper.pixelplay.data.service

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.theveloper.pixelplay.data.model.PlaybackQueueItemSnapshot
import com.theveloper.pixelplay.data.model.PlaybackQueueSnapshot
import com.theveloper.pixelplay.data.service.player.DualPlayerEngine
import com.theveloper.pixelplay.utils.MediaItemBuilder

/**
 * Player state needed to build a [PlaybackQueueSnapshot].
 *
 * [capturePlaybackQueue] reads it on the player thread without walking the queue. The per-item work
 * is in [toSnapshot], which is safe to run on a background thread because [mediaItems] never changes.
 */
internal class PlaybackQueueCapture(
    private val mediaItems: List<MediaItem>,
    private val currentIndex: Int,
    private val currentMediaId: String?,
    private val currentPositionMs: Long,
    private val playWhenReady: Boolean,
    private val repeatMode: Int,
    private val shuffleEnabled: Boolean,
    private val queueName: String?,
) {

    /** Returns null when no item can be restored later. Items without an id or a URI are left out. */
    fun toSnapshot(artworkUriOf: (MediaMetadata) -> String?): PlaybackQueueSnapshot? {
        val items = ArrayList<PlaybackQueueItemSnapshot>(mediaItems.size)
        // Follows the current position, not the media id: the same song can be queued twice.
        var snapshotIndex = -1
        var itemsBeforeCurrent = 0

        mediaItems.forEachIndexed { index, mediaItem ->
            if (index == currentIndex) itemsBeforeCurrent = items.size
            val item = mediaItem.toSnapshotItem(artworkUriOf) ?: return@forEachIndexed
            if (index == currentIndex) snapshotIndex = items.size
            items.add(item)
        }
        if (items.isEmpty()) return null

        if (snapshotIndex < 0) {
            snapshotIndex = items.indexOfFirst { it.mediaId == currentMediaId }
                .takeIf { it >= 0 }
                ?: itemsBeforeCurrent.coerceAtMost(items.lastIndex)
        }

        return PlaybackQueueSnapshot(
            items = items,
            currentMediaId = currentMediaId,
            currentIndex = snapshotIndex,
            currentPositionMs = currentPositionMs,
            playWhenReady = playWhenReady,
            repeatMode = repeatMode,
            shuffleEnabled = shuffleEnabled,
            queueName = queueName,
        )
    }

    private fun MediaItem.toSnapshotItem(
        artworkUriOf: (MediaMetadata) -> String?
    ): PlaybackQueueItemSnapshot? {
        val metadata = mediaMetadata
        val uri = localConfiguration?.uri?.toString()
            ?: metadata.extras?.getString(MediaItemBuilder.EXTERNAL_EXTRA_CONTENT_URI)
        if (mediaId.isBlank() || uri.isNullOrBlank()) return null

        return PlaybackQueueItemSnapshot(
            mediaId = mediaId,
            uri = uri,
            title = metadata.title?.toString(),
            artist = metadata.artist?.toString(),
            albumTitle = metadata.albumTitle?.toString(),
            artworkUri = artworkUriOf(metadata),
            durationMs = metadata.extras
                ?.getLong(MediaItemBuilder.EXTERNAL_EXTRA_DURATION)
                ?.takeIf { it > 0L },
            filePath = metadata.extras
                ?.getString(MediaItemBuilder.EXTERNAL_EXTRA_FILE_PATH)
                ?.takeIf { it.isNotBlank() },
        )
    }
}

/**
 * Captures the whole playback queue, or null when nothing is queued. Call on the player thread.
 *
 * After a crossfade the master player may hold only a window of a long queue. The items and the
 * current index then come from [engine], which keeps the full queue.
 */
internal fun capturePlaybackQueue(
    engine: DualPlayerEngine,
    shuffleEnabled: Boolean,
    queueName: String?,
    playWhenReadyOverride: Boolean? = null,
): PlaybackQueueCapture? {
    val player = engine.masterPlayer
    if (player.mediaItemCount <= 0) return null

    val isWindowed = engine.isUsingWindowedQueue()
    return PlaybackQueueCapture(
        mediaItems = if (isWindowed) engine.getFullQueue() else TimelineMediaItems(player.currentTimeline),
        currentIndex = if (isWindowed) engine.getCurrentAbsoluteIndex() else player.currentMediaItemIndex,
        currentMediaId = player.currentMediaItem?.mediaId,
        currentPositionMs = player.currentPosition.coerceAtLeast(0L),
        playWhenReady = playWhenReadyOverride ?: player.playWhenReady,
        repeatMode = when (val mode = player.repeatMode) {
            Player.REPEAT_MODE_OFF,
            Player.REPEAT_MODE_ONE,
            Player.REPEAT_MODE_ALL -> mode
            else -> Player.REPEAT_MODE_OFF
        },
        shuffleEnabled = shuffleEnabled,
        queueName = queueName,
    )
}

/** Reads items on demand from a [Timeline], which is immutable, so nothing is copied up front. */
private class TimelineMediaItems(private val timeline: Timeline) : AbstractList<MediaItem>() {
    override val size: Int get() = timeline.windowCount

    override fun get(index: Int): MediaItem = timeline.getWindow(index, Timeline.Window()).mediaItem
}
