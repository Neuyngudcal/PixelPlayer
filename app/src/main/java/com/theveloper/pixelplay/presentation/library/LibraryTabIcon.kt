package com.theveloper.pixelplay.presentation.library

import androidx.annotation.DrawableRes
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.LibraryTabId as LibraryTab

@DrawableRes
internal fun LibraryTab.iconRes(): Int = when (this) {
    LibraryTab.SONGS -> R.drawable.rounded_music_note_24
    LibraryTab.ALBUMS -> R.drawable.rounded_album_24
    LibraryTab.ARTISTS -> R.drawable.rounded_artist_24
    LibraryTab.PLAYLISTS -> R.drawable.rounded_playlist_play_24
    LibraryTab.FOLDERS -> R.drawable.rounded_folder_24
    LibraryTab.LIKED -> R.drawable.round_favorite_24
}
