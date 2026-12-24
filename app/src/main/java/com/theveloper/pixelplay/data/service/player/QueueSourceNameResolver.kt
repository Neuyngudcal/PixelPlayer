package com.theveloper.pixelplay.data.service.player

import android.content.Context
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.preferences.PlaylistPreferencesRepository
import com.theveloper.pixelplay.data.repository.MusicRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Names a queue started from a browse context sent by Android Auto or the watch. */
class QueueSourceNameResolver @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
    private val playlistPreferencesRepository: PlaylistPreferencesRepository
) {

    /** Uses the same names as the phone UI. Unknown sources get [LIBRARY_QUEUE_NAME]. */
    suspend fun resolve(contextType: String?, contextId: String?): String {
        val name = when (contextType) {
            "recent" -> context.getString(R.string.recently_played_queue_name)
            "favorites" -> LIKED_SONGS_QUEUE_NAME
            "all_songs" -> ALL_SONGS_QUEUE_NAME
            "album" -> contextId?.toLongOrNull()?.let { musicRepository.getAlbumById(it).first()?.title }
            "artist" -> contextId?.toLongOrNull()?.let { musicRepository.getArtistById(it).first()?.name }
            "playlist" -> playlistPreferencesRepository.userPlaylistsFlow.first()
                .find { it.id == contextId }?.name
            else -> null
        }
        return name?.takeIf { it.isNotBlank() } ?: LIBRARY_QUEUE_NAME
    }

    companion object {
        /** Name the app gives to a song played on its own. */
        const val LIBRARY_QUEUE_NAME = "Library"
        private const val LIKED_SONGS_QUEUE_NAME = "Liked Songs"
        private const val ALL_SONGS_QUEUE_NAME = "All Songs"
    }
}
