package com.theveloper.pixelplay.presentation.components.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.theveloper.pixelplay.R

/** Names the playback layer gives to its built-in queues. They are identifiers, not UI text. */
private const val LIBRARY_QUEUE_NAME = "Library"
private const val ALL_SONGS_QUEUE_NAME = "All Songs"
private const val ALL_SONGS_SHUFFLED_QUEUE_NAME = "All Songs (Shuffled)"
private const val LIKED_SONGS_QUEUE_NAME = "Liked Songs"
private const val LIKED_SONGS_SHUFFLED_QUEUE_NAME = "Liked Songs (Shuffled)"

/** Queue name to show to the user: translates the built-in queues, keeps every other name as is. */
@Composable
internal fun localizedQueueSourceName(queueSourceName: String): String =
    when (queueSourceName) {
        LIBRARY_QUEUE_NAME -> stringResource(R.string.nav_bar_library)
        ALL_SONGS_QUEUE_NAME -> stringResource(R.string.library_storage_filter_all_songs)
        ALL_SONGS_SHUFFLED_QUEUE_NAME -> stringResource(R.string.queue_source_all_songs_shuffled)
        LIKED_SONGS_QUEUE_NAME -> stringResource(R.string.queue_source_liked_songs)
        LIKED_SONGS_SHUFFLED_QUEUE_NAME -> stringResource(R.string.queue_source_liked_songs_shuffled)
        else -> queueSourceName
    }
