package com.theveloper.pixelplay.data.backup.model

import androidx.annotation.StringRes
import com.theveloper.pixelplay.R

enum class BackupSection(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val iconRes: Int,
    val sinceVersion: Int = 1
) {
    PLAYLISTS(
        key = "playlists",
        titleRes = R.string.backup_section_playlists,
        descriptionRes = R.string.backup_section_playlists_desc,
        iconRes = R.drawable.rounded_playlist_play_24
    ),
    GLOBAL_SETTINGS(
        key = "global_settings",
        titleRes = R.string.backup_section_settings,
        descriptionRes = R.string.backup_section_settings_desc,
        iconRes = R.drawable.rounded_settings_24
    ),
    FAVORITES(
        key = "favorites",
        titleRes = R.string.backup_section_favorites,
        descriptionRes = R.string.backup_section_favorites_desc,
        iconRes = R.drawable.rounded_favorite_24
    ),
    LYRICS(
        key = "lyrics",
        titleRes = R.string.backup_section_lyrics,
        descriptionRes = R.string.backup_section_lyrics_desc,
        iconRes = R.drawable.rounded_lyrics_24
    ),
    SEARCH_HISTORY(
        key = "search_history",
        titleRes = R.string.backup_section_search_history,
        descriptionRes = R.string.backup_section_search_history_desc,
        iconRes = R.drawable.rounded_search_24
    ),
    TRANSITIONS(
        key = "transitions",
        titleRes = R.string.backup_section_transitions,
        descriptionRes = R.string.backup_section_transitions_desc,
        iconRes = R.drawable.rounded_align_justify_space_even_24
    ),
    ENGAGEMENT_STATS(
        key = "engagement_stats",
        titleRes = R.string.backup_section_engagement,
        descriptionRes = R.string.backup_section_engagement_desc,
        iconRes = R.drawable.rounded_monitoring_24
    ),
    PLAYBACK_HISTORY(
        key = "playback_history",
        titleRes = R.string.backup_section_playback_history,
        descriptionRes = R.string.backup_section_playback_history_desc,
        iconRes = R.drawable.rounded_schedule_24
    ),
    QUICK_FILL(
        key = "quick_fill",
        titleRes = R.string.backup_section_quick_fill,
        descriptionRes = R.string.backup_section_quick_fill_desc,
        iconRes = R.drawable.rounded_instant_mix_24,
        sinceVersion = 3
    ),
    ARTIST_IMAGES(
        key = "artist_images",
        titleRes = R.string.backup_section_artist_images,
        descriptionRes = R.string.backup_section_artist_images_desc,
        iconRes = R.drawable.rounded_person_24,
        sinceVersion = 3
    ),
    EQUALIZER(
        key = "equalizer",
        titleRes = R.string.settings_category_equalizer_title,
        descriptionRes = R.string.backup_section_equalizer_desc,
        iconRes = R.drawable.rounded_surround_sound_24,
        sinceVersion = 3
    ),
    AI_USAGE_LOGS(
        key = "ai_usage_logs",
        titleRes = R.string.backup_section_ai_logs,
        descriptionRes = R.string.backup_section_ai_logs_desc,
        iconRes = R.drawable.rounded_monitoring_24,
        sinceVersion = 4
    );

    companion object {
        val defaultSelection: Set<BackupSection> = entries.toSet()

        fun fromKey(key: String): BackupSection? = entries.find { it.key == key }
    }
}
