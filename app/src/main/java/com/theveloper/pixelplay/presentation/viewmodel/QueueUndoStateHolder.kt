package com.theveloper.pixelplay.presentation.viewmodel

import androidx.media3.common.MediaItem
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.data.service.player.DualPlayerEngine
import com.theveloper.pixelplay.data.service.player.removeQueueItem
import com.theveloper.pixelplay.utils.MediaItemBuilder
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@ViewModelScoped
class QueueUndoStateHolder @Inject constructor(
    private val dualPlayerEngine: DualPlayerEngine,
) {
    private var queueItemUndoTimerJob: Job? = null
    private var lastRemovedMediaItem: MediaItem? = null

    fun removeSongFromQueue(
        scope: CoroutineScope,
        songId: String,
        indexInQueue: Int? = null,
        getUiState: () -> PlayerUiState,
        updateUiState: (((PlayerUiState) -> PlayerUiState) -> Unit),
    ) {
        val removedSong = getUiState().currentPlaybackQueue.find { it.id == songId } ?: return
        // The engine works on the full queue; the MediaController may hold only a window of it.
        val removed = dualPlayerEngine.editFullQueue { player ->
            player.removeQueueItem(songId, preferredIndex = indexInQueue)
        } ?: return
        lastRemovedMediaItem = removed.mediaItem

        updateUiState { state ->
            val queue = state.currentPlaybackQueue
            state.copy(
                // During a crossfade no timeline update refreshes the list, so mirror the edit here.
                currentPlaybackQueue = if (queue.getOrNull(removed.index)?.id == songId) {
                    queue.asPersistentPlaybackQueue().removeAt(removed.index)
                } else {
                    queue
                },
                showQueueItemUndoBar = true,
                lastRemovedQueueSong = removedSong,
                lastRemovedQueueIndex = removed.index
            )
        }

        queueItemUndoTimerJob?.cancel()
        queueItemUndoTimerJob = scope.launch {
            delay(4000L)
            if (getUiState().showQueueItemUndoBar) {
                updateUiState {
                    it.copy(
                        showQueueItemUndoBar = false,
                        lastRemovedQueueSong = null,
                        lastRemovedQueueIndex = -1
                    )
                }
            }
        }
    }

    fun undoRemoveSongFromQueue(
        getUiState: () -> PlayerUiState,
        updateUiState: (((PlayerUiState) -> PlayerUiState) -> Unit),
    ) {
        val uiState = getUiState()
        val song = uiState.lastRemovedQueueSong ?: return
        val index = uiState.lastRemovedQueueIndex
        if (index < 0) return

        val mediaItem = lastRemovedMediaItem?.takeIf { it.mediaId == song.id } ?: MediaItemBuilder.build(song)
        dualPlayerEngine.editFullQueue { player ->
            val sizeBefore = player.mediaItemCount
            val insertAt = index.coerceAtMost(sizeBefore)
            player.addMediaItem(insertAt, mediaItem)
            updateUiState { state ->
                val queue = state.currentPlaybackQueue
                if (queue.size != sizeBefore) {
                    state
                } else {
                    state.copy(currentPlaybackQueue = queue.asPersistentPlaybackQueue().add(insertAt, song))
                }
            }
        }

        hideQueueItemUndoBar(updateUiState)
    }

    fun hideQueueItemUndoBar(
        updateUiState: (((PlayerUiState) -> PlayerUiState) -> Unit),
    ) {
        queueItemUndoTimerJob?.cancel()
        updateUiState {
            it.copy(
                showQueueItemUndoBar = false,
                lastRemovedQueueSong = null,
                lastRemovedQueueIndex = -1
            )
        }
    }

    fun onCleared() {
        queueItemUndoTimerJob?.cancel()
    }
}
