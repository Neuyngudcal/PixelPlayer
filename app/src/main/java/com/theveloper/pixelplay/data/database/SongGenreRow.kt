package com.theveloper.pixelplay.data.database

import androidx.room.ColumnInfo

/** The few columns needed to sort songs into genres, so the whole table can be read cheaply. */
data class SongGenreRow(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "genre") val genre: String?,
    @ColumnInfo(name = "artist_name") val artistName: String,
    @ColumnInfo(name = "parent_directory_path") val parentDirectoryPath: String
)
