package com.theveloper.pixelplay.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

/** Downloaded lyrics whose title, artist and length were checked against the song. */
const val LYRICS_SOURCE_REMOTE = "remote_v2"

/**
 * Lyrics downloaded when results were matched loosely, so they may belong to another song. They are
 * looked up again the next time the song plays, and are not shown until then.
 */
const val LYRICS_SOURCE_REMOTE_UNVERIFIED = "remote"

@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey
    @SerializedName(value = "songId", alternate = ["song_id"])
    val songId: Long,
    @SerializedName("content")
    val content: String,
    @SerializedName(value = "isSynced", alternate = ["is_synced"])
    val isSynced: Boolean = false,
    @SerializedName("source")
    val source: String? = null // "manual", "local_file" or LYRICS_SOURCE_* - optional
)
