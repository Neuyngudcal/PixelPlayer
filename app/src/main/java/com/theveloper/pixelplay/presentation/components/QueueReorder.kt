package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Song
import com.theveloper.pixelplay.presentation.utils.LocalAppHapticsConfig
import com.theveloper.pixelplay.presentation.utils.performAppCompatHapticFeedback
import com.theveloper.pixelplay.ui.theme.AppMotion
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * The queue order while the user drags a song, kept local until the finger lifts.
 *
 * The preview stays after the drop until the real queue arrives in the new order, so the row
 * does not jump back for a few frames.
 */
@Stable
internal class QueueReorderPreview {
    var order by mutableStateOf<List<Int>?>(null)
    var keys by mutableStateOf<List<Long>?>(null)
    var baseQueue by mutableStateOf<List<Song>?>(null)
    var isHandleInUse by mutableStateOf(false)

    var expectedIds: List<String>? = null
    var graceUpdates = 0
    var movedFrom: Int? = null
    var movedTo: Int? = null
    var wasDragging = false

    fun clear() {
        order = null
        keys = null
        baseQueue = null
        expectedIds = null
        graceUpdates = 0
        movedFrom = null
        movedTo = null
    }
}

/** What a queue list needs to draw its rows in the current (or previewed) order and let them be dragged. */
@Stable
internal class QueueReorderState(
    val listState: ReorderableLazyListState,
    private val preview: QueueReorderPreview,
    private val source: List<Song>,
    private val order: List<Int>?,
    private val keys: List<Long>?,
    private val queueIndexOffset: Int
) {
    /** True from the touch on a handle until the drop. */
    val isActive: Boolean
        get() = listState.isAnyItemDragging || preview.isHandleInUse

    val hasPreview: Boolean
        get() = order != null

    fun keyAt(index: Int): Long = keys?.getOrNull(index) ?: (queueIndexOffset + index).toLong()

    /** Position in the full queue of the row shown at [index]. */
    fun queueIndexAt(index: Int): Int = order?.getOrNull(index) ?: (queueIndexOffset + index)

    fun songAt(index: Int): Song? = source.getOrNull(queueIndexAt(index))

    fun onHandleUse(inUse: Boolean) {
        preview.isHandleInUse = inUse
    }
}

/**
 * @param displaySongs the part of [queue] that the list shows, starting at [queueIndexOffset].
 * @param onReorder called once per drag, with positions in the full [queue].
 */
@Composable
internal fun rememberQueueReorderState(
    queue: List<Song>,
    displaySongs: List<Song>,
    queueIndexOffset: Int,
    lazyListState: LazyListState,
    onReorder: (from: Int, to: Int) -> Unit
): QueueReorderState {
    val preview = remember { QueueReorderPreview() }
    val displaySongCount = displaySongs.size

    // Stable keys for queue rows to prevent state recycling glitches on remove/reorder, derived
    // without state writes during composition.
    val committedKeyTracker = remember { CommittedKeyTracker() }
    val committedKeys = remember(displaySongs, queueIndexOffset) {
        computeCommittedKeys(
            tracker = committedKeyTracker,
            newSongs = displaySongs,
            queueIndexOffset = queueIndexOffset,
            pendingExpectedIds = preview.expectedIds,
            previewKeys = preview.keys
        )
    }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        onMove = { from, to ->
            val currentKeys = preview.keys
                ?: committedKeys.takeIf { it.size == displaySongCount }
                ?: List(displaySongCount) { (queueIndexOffset + it).toLong() }
            val fromIndex = currentKeys.indexOf(from.key as? Long)
            val toIndex = currentKeys.indexOf(to.key as? Long)
            if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) {
                return@rememberReorderableLazyListState
            }

            if (preview.order == null) preview.baseQueue = queue
            preview.order = (preview.order ?: List(displaySongCount) { queueIndexOffset + it })
                .withItemMoved(fromIndex, toIndex)
            preview.keys = currentKeys.withItemMoved(fromIndex, toIndex)
            if (preview.movedFrom == null) preview.movedFrom = fromIndex
            preview.movedTo = toIndex
        }
    )

    // Drop the preview once the queue holds the new order, or when something else changed the queue.
    var hasSeenInitialSongs by remember { mutableStateOf(false) }
    LaunchedEffect(displaySongs, queueIndexOffset) {
        val expectedIds = preview.expectedIds
        val isStillWaiting = expectedIds != null &&
            !displaySongs.hasSameIds(expectedIds) &&
            preview.order != null &&
            preview.graceUpdates > 0
        if (isStillWaiting) {
            preview.graceUpdates -= 1
        } else if (hasSeenInitialSongs) {
            preview.clear()
        }
        hasSeenInitialSongs = true
    }

    val isAnyItemDragging = reorderableState.isAnyItemDragging
    val currentOnReorder by rememberUpdatedState(onReorder)
    LaunchedEffect(isAnyItemDragging) {
        if (isAnyItemDragging) {
            preview.wasDragging = true
            return@LaunchedEffect
        }
        if (!preview.wasDragging) return@LaunchedEffect
        preview.wasDragging = false

        val from = preview.movedFrom?.plus(queueIndexOffset)
        val to = preview.movedTo?.plus(queueIndexOffset)
        preview.movedFrom = null
        preview.movedTo = null
        if (from != null && to != null && from != to && from in queue.indices && to in queue.indices) {
            val base = preview.baseQueue ?: queue
            preview.expectedIds = preview.order
                ?.mapNotNull { base.getOrNull(it)?.id }
                ?.takeIf { it.size == displaySongCount }
            preview.graceUpdates = if (preview.expectedIds != null) MAX_GRACE_UPDATES else 0
            currentOnReorder(from, to)
            // The player may refuse the move; show the real order again then.
            delay(REORDER_CONFIRM_TIMEOUT_MS)
            if (preview.expectedIds != null) preview.clear()
        } else {
            preview.clear()
        }
    }

    val source = preview.baseQueue ?: queue
    val order = preview.order
    val keys = preview.keys ?: committedKeys.takeIf { it.size == displaySongCount }
    return remember(reorderableState, source, order, keys, queueIndexOffset) {
        QueueReorderState(
            listState = reorderableState,
            preview = preview,
            source = source,
            order = order,
            keys = keys,
            queueIndexOffset = queueIndexOffset
        )
    }
}

/** One row of a queue list that can be dragged while [canReorder]; other rows keep their place. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LazyItemScope.QueueReorderableRow(
    reorder: QueueReorderState,
    rowKey: Long,
    canReorder: Boolean,
    content: @Composable ReorderableCollectionItemScope.(rowModifier: Modifier, isDragging: Boolean) -> Unit
) {
    ReorderableItem(
        state = reorder.listState,
        key = rowKey,
        enabled = canReorder,
        animateItemModifier = if (reorder.isActive || reorder.hasPreview) {
            Modifier.animateItem(placementSpec = MaterialTheme.motionScheme.slowEffectsSpec())
        } else {
            Modifier.animateItem(
                fadeInSpec = AppMotion.emphasized(AppMotion.DURATION_EXIT),
                fadeOutSpec = AppMotion.emphasized(AppMotion.DURATION_QUICK),
                placementSpec = AppMotion.emphasized(AppMotion.DURATION_EXIT)
            )
        }
    ) { isDragging ->
        val scale by animateFloatAsState(
            targetValue = if (isDragging) 1.015f else 1f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "queueRowDragScale"
        )
        content(
            Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            isDragging
        )
    }
}

@Composable
internal fun ReorderableCollectionItemScope.QueueDragHandle(
    reorder: QueueReorderState,
    tint: Color,
    onDragStarted: () -> Unit = {}
) {
    val view = LocalView.current
    val hapticsConfig = LocalAppHapticsConfig.current
    IconButton(
        onClick = {},
        modifier = Modifier
            .draggableHandle(
                onDragStarted = {
                    onDragStarted()
                    reorder.onHandleUse(true)
                    performAppCompatHapticFeedback(
                        view,
                        hapticsConfig,
                        HapticFeedbackConstantsCompat.GESTURE_START
                    )
                },
                onDragStopped = {
                    reorder.onHandleUse(false)
                    performAppCompatHapticFeedback(
                        view,
                        hapticsConfig,
                        HapticFeedbackConstantsCompat.GESTURE_END
                    )
                }
            )
            .size(48.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.DragIndicator,
            contentDescription = stringResource(R.string.queue_cd_reorder_song),
            tint = tint
        )
    }
}

/** Queue updates that may still show the old order after a drop before the preview is given up. */
private const val MAX_GRACE_UPDATES = 6
private const val REORDER_CONFIRM_TIMEOUT_MS = 2_000L

private fun <T> List<T>.withItemMoved(from: Int, to: Int): List<T> =
    toMutableList().apply { add(to, removeAt(from)) }

private fun List<Song>.hasSameIds(ids: List<String>): Boolean =
    size == ids.size && indices.all { this[it].id == ids[it] }

internal class CommittedKeyTracker(
    var songIds: List<String> = emptyList(),
    var keys: List<Long> = emptyList(),
    var nextKey: Long = 0L
)

internal fun computeCommittedKeys(
    tracker: CommittedKeyTracker,
    newSongs: List<Song>,
    queueIndexOffset: Int,
    pendingExpectedIds: List<String>?,
    previewKeys: List<Long>?
): List<Long> {
    if (
        pendingExpectedIds != null &&
        previewKeys != null &&
        previewKeys.size == newSongs.size &&
        newSongs.size == pendingExpectedIds.size &&
        newSongs.indices.all { newSongs[it].id == pendingExpectedIds[it] }
    ) {
        tracker.songIds = pendingExpectedIds
        tracker.keys = previewKeys
        return previewKeys
    }

    // Fast path: common queue-skip case where display list is just a suffix of previous display list.
    if (tracker.songIds.isNotEmpty() && newSongs.isNotEmpty()) {
        val firstNewId = newSongs.first().id
        val startIndex = tracker.songIds.indexOf(firstNewId)
        if (startIndex >= 0 && startIndex + newSongs.size <= tracker.songIds.size) {
            var suffixMatches = true
            for (i in newSongs.indices) {
                if (tracker.songIds[startIndex + i] != newSongs[i].id) {
                    suffixMatches = false
                    break
                }
            }
            if (suffixMatches) {
                val slicedIds = tracker.songIds.subList(startIndex, startIndex + newSongs.size).toList()
                val slicedKeys = tracker.keys.subList(startIndex, startIndex + newSongs.size).toList()
                tracker.songIds = slicedIds
                tracker.keys = slicedKeys
                return slicedKeys
            }
        }
    }

    val reusableKeysBySongId = HashMap<String, ArrayDeque<Long>>(tracker.songIds.size)
    tracker.songIds.forEachIndexed { index, songId ->
        val key = tracker.keys.getOrNull(index) ?: return@forEachIndexed
        reusableKeysBySongId.getOrPut(songId) { ArrayDeque() }.addLast(key)
    }

    var nextKey = if (tracker.songIds.isEmpty() && tracker.keys.isEmpty()) {
        queueIndexOffset.toLong()
    } else {
        tracker.nextKey
    }
    val newKeys = ArrayList<Long>(newSongs.size)
    val newSongIds = ArrayList<String>(newSongs.size)
    newSongs.forEach { song ->
        newSongIds.add(song.id)
        val bucket = reusableKeysBySongId[song.id]
        val reusedKey = if (bucket != null && bucket.isNotEmpty()) bucket.removeFirst() else null
        if (reusedKey != null) {
            newKeys.add(reusedKey)
        } else {
            newKeys.add(nextKey)
            nextKey++
        }
    }

    tracker.songIds = newSongIds
    tracker.keys = newKeys
    tracker.nextKey = nextKey
    return newKeys
}
