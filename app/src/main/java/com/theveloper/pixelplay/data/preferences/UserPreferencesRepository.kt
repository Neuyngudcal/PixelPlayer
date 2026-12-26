package com.theveloper.pixelplay.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.Player
import com.theveloper.pixelplay.data.equalizer.EqualizerPreset
import com.theveloper.pixelplay.data.diagnostics.AdvancedPerformanceDiagnostics
import com.theveloper.pixelplay.data.model.FolderSource
import com.theveloper.pixelplay.data.model.LyricsSourcePreference
import com.theveloper.pixelplay.data.model.PlaybackQueueSnapshot
import com.theveloper.pixelplay.data.model.Playlist
import com.theveloper.pixelplay.data.model.SortOption
import com.theveloper.pixelplay.data.model.StorageFilter
import com.theveloper.pixelplay.data.model.TransitionSettings
import com.theveloper.pixelplay.data.network.lyrics.LyricsProviderConfig
import com.theveloper.pixelplay.data.network.lyrics.LyricsProviderType
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

internal val DataStore<Preferences>.safeData: Flow<Preferences>
    get() = data.catch { exception ->
        if (exception is IOException) {
            Timber.e(exception, "Error reading preferences DataStore; falling back to emptyPreferences()")
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

object ThemePreference {
    const val DEFAULT = "default"
    const val DYNAMIC = "dynamic"
    const val ALBUM_ART = "album_art"
    const val GLOBAL = "global"
}

object AppThemeMode {
    const val FOLLOW_SYSTEM = "follow_system"
    const val LIGHT = "light"
    const val DARK = "dark"
}

const val MIN_NAV_BAR_CORNER_RADIUS = 0
const val MAX_NAV_BAR_CORNER_RADIUS = 60
const val DEFAULT_NAV_BAR_CORNER_RADIUS = 32

internal fun sanitizeNavBarCornerRadius(radius: Int): Int =
    radius.coerceIn(MIN_NAV_BAR_CORNER_RADIUS, MAX_NAV_BAR_CORNER_RADIUS)

/**
 * Album art quality settings for developer options.
 * Controls maximum resolution for album artwork in player view.
 * Thumbnails in lists always use low resolution for performance.
 *
 * @property maxSize Maximum size in pixels (0 = original size)
 * @property label Human-readable label for UI
 */
enum class AlbumArtQuality(val maxSize: Int, val label: String) {
    LOW(256, "Low (256px) - Better performance"),
    MEDIUM(512, "Medium (512px) - Balanced"),
    HIGH(800, "High (800px) - Best quality"),
    ORIGINAL(0, "Original - Maximum quality")
}

data class AdvancedPerformanceDiagnosticsSettings(
    val enabled: Boolean,
    val sessionStartedEpochMs: Long?,
    val expiresAtEpochMs: Long?
) {
    fun isActive(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        enabled && expiresAtEpochMs?.let { nowEpochMs < it } == true
}

@Immutable
data class LyricsUiPreferences(
    val playerButtonStyle: String = PlayerButtonStyle.BLENDED,
    val multicolorPlaybackButtons: Boolean = false,
    val lyricsAlignment: String = "left",
    val showLyricsTranslation: Boolean = true,
    val showLyricsRomanization: Boolean = true,
    val useAnimatedLyrics: Boolean = false,
    val animatedLyricsBlurEnabled: Boolean = true,
    val disableBlurAllOver: Boolean = false,
    val animatedLyricsBlurStrength: Float = 2.5f,
    val keepScreenOn: Boolean = false
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {

    private val backupExcludedKeyNames = STATIC_BACKUP_EXCLUDED_KEYS

    // ─── Preference keys ────────────────────────────────────────────────────

    private object PreferencesKeys {
        val BETA_05_CLEAN_INSTALL_DISCLAIMER_DISMISSED =
            booleanPreferencesKey("beta_05_clean_install_disclaimer_dismissed")
        val ALLOWED_DIRECTORIES = stringSetPreferencesKey("allowed_directories")
        val BLOCKED_DIRECTORIES = stringSetPreferencesKey("blocked_directories")
        val INITIAL_SETUP_DONE = booleanPreferencesKey("initial_setup_done")
        val PLAYER_THEME_PREFERENCE = stringPreferencesKey("player_theme_preference_v2")
        val ALBUM_ART_PALETTE_STYLE = stringPreferencesKey("album_art_palette_style_v1")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val FAVORITE_SONG_IDS = stringSetPreferencesKey("favorite_song_ids")
        val USER_PLAYLISTS = stringPreferencesKey("user_playlists_json_v1")
        val PLAYLIST_SONG_ORDER_MODES = stringPreferencesKey("playlist_song_order_modes")

        // Sort options
        val SONGS_SORT_OPTION = stringPreferencesKey("songs_sort_option")
        val SONGS_SORT_OPTION_MIGRATED = booleanPreferencesKey("songs_sort_option_migrated_v2")
        val ALBUMS_SORT_OPTION = stringPreferencesKey("albums_sort_option")
        val ARTISTS_SORT_OPTION = stringPreferencesKey("artists_sort_option")
        val PLAYLISTS_SORT_OPTION = stringPreferencesKey("playlists_sort_option")
        val FOLDERS_SORT_OPTION = stringPreferencesKey("folders_sort_option")
        val LIKED_SONGS_SORT_OPTION = stringPreferencesKey("liked_songs_sort_option")

        // UI state
        val LAST_LIBRARY_TAB_INDEX = intPreferencesKey("last_library_tab_index")
        val LAST_STORAGE_FILTER = stringPreferencesKey("last_storage_filter")
        val MOCK_GENRES_ENABLED = booleanPreferencesKey("mock_genres_enabled")
        val LAST_DAILY_MIX_UPDATE = longPreferencesKey("last_daily_mix_update")
        val DAILY_MIX_SONG_IDS = stringPreferencesKey("daily_mix_song_ids")
        val YOUR_MIX_SONG_IDS = stringPreferencesKey("your_mix_song_ids")
        val NAV_BAR_CORNER_RADIUS = intPreferencesKey("nav_bar_corner_radius")
        val NAV_BAR_ROUNDED_CORNERS_FLOATING = stringSetPreferencesKey("nav_bar_rounded_corners_floating")
        val NAV_BAR_ROUNDED_CORNERS_FULL_WIDTH = stringSetPreferencesKey("nav_bar_rounded_corners_full_width")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val NAV_BAR_COMPACT_MODE = booleanPreferencesKey("nav_bar_compact_mode")
        val CAROUSEL_STYLE = stringPreferencesKey("carousel_style")
        val LIBRARY_NAVIGATION_MODE = stringPreferencesKey("library_navigation_mode")
        val LAUNCH_TAB = stringPreferencesKey("launch_tab")

        // Transition
        val GLOBAL_TRANSITION_SETTINGS = stringPreferencesKey("global_transition_settings_json")
        val LIBRARY_TABS_ORDER = stringPreferencesKey("library_tabs_order")
        val IS_FOLDER_FILTER_ACTIVE = booleanPreferencesKey("is_folder_filter_active")
        val IS_FOLDERS_PLAYLIST_VIEW = booleanPreferencesKey("is_folders_playlist_view")
        val HIDE_LOCAL_MEDIA = booleanPreferencesKey("hide_local_media")
        val FOLDERS_SOURCE = stringPreferencesKey("folders_source")
        val FOLDER_BACK_GESTURE_NAVIGATION = booleanPreferencesKey("folder_back_gesture_navigation")
        val USE_SMOOTH_CORNERS = booleanPreferencesKey("use_smooth_corners")
        val KEEP_PLAYING_IN_BACKGROUND = booleanPreferencesKey("keep_playing_in_background")
        val IS_CROSSFADE_ENABLED = booleanPreferencesKey("is_crossfade_enabled")
        val HI_FI_MODE_ENABLED = booleanPreferencesKey("hi_fi_mode_enabled")
        val CROSSFADE_DURATION = intPreferencesKey("crossfade_duration")
        val CUSTOM_GENRES = stringSetPreferencesKey("custom_genres")
        val CUSTOM_GENRE_ICONS = stringPreferencesKey("custom_genre_icons")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
        val IS_SHUFFLE_ON = booleanPreferencesKey("is_shuffle_on")
        val PERSISTENT_SHUFFLE_ENABLED = booleanPreferencesKey("persistent_shuffle_enabled")
        val DISABLE_CAST_AUTOPLAY = booleanPreferencesKey("disable_cast_autoplay")
        val RESUME_ON_HEADSET_RECONNECT = booleanPreferencesKey("resume_on_headset_reconnect")
        val SHOW_QUEUE_HISTORY = booleanPreferencesKey("show_queue_history")
        val PLAYBACK_QUEUE_SNAPSHOT = stringPreferencesKey("playback_queue_snapshot_v1")
        val FULL_PLAYER_SHOW_FILE_INFO = booleanPreferencesKey("full_player_show_file_info")
        val FULL_PLAYER_DELAY_ALBUM = booleanPreferencesKey("full_player_delay_album")
        val FULL_PLAYER_DELAY_METADATA = booleanPreferencesKey("full_player_delay_metadata")
        val FULL_PLAYER_DELAY_PROGRESS = booleanPreferencesKey("full_player_delay_progress")
        val FULL_PLAYER_DELAY_CONTROLS = booleanPreferencesKey("full_player_delay_controls")
        val FULL_PLAYER_PLACEHOLDERS = booleanPreferencesKey("full_player_placeholders")
        val FULL_PLAYER_PLACEHOLDER_TRANSPARENT =
            booleanPreferencesKey("full_player_placeholder_transparent")
        val FULL_PLAYER_PLACEHOLDERS_ON_CLOSE =
            booleanPreferencesKey("full_player_placeholders_on_close")
        val FULL_PLAYER_SWITCH_ON_DRAG_RELEASE =
            booleanPreferencesKey("full_player_switch_on_drag_release")
        val FULL_PLAYER_DELAY_THRESHOLD = intPreferencesKey("full_player_delay_threshold_percent")
        val FULL_PLAYER_CLOSE_THRESHOLD = intPreferencesKey("full_player_close_threshold_percent")
        // Kept only for one-time cleanup after removing the legacy player sheet.
        val USE_PLAYER_SHEET_V2 = booleanPreferencesKey("use_player_sheet_v2")

        // Multi-artist
        val ARTIST_DELIMITERS = stringPreferencesKey("artist_delimiters")
        val ARTIST_WORD_DELIMITERS = stringPreferencesKey("artist_word_delimiters")
        val EXTRACT_ARTISTS_FROM_TITLE = booleanPreferencesKey("extract_artists_from_title")
        val GROUP_BY_ALBUM_ARTIST = booleanPreferencesKey("group_by_album_artist")
        val ARTIST_SETTINGS_RESCAN_REQUIRED =
            booleanPreferencesKey("artist_settings_rescan_required")

        // Equalizer
        val EQUALIZER_ENABLED = booleanPreferencesKey("equalizer_enabled")
        val EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        val EQUALIZER_CUSTOM_BANDS = stringPreferencesKey("equalizer_custom_bands")
        val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")
        val BASS_BOOST_ENABLED = booleanPreferencesKey("bass_boost_enabled")
        val VIRTUALIZER_ENABLED = booleanPreferencesKey("virtualizer_enabled")
        val LOUDNESS_ENHANCER_ENABLED = booleanPreferencesKey("loudness_enhancer_enabled")
        val LOUDNESS_ENHANCER_STRENGTH = intPreferencesKey("loudness_enhancer_strength")

        // Dismissed warning states
        val BASS_BOOST_DISMISSED = booleanPreferencesKey("bass_boost_dismissed")
        val VIRTUALIZER_DISMISSED = booleanPreferencesKey("virtualizer_dismissed")
        val LOUDNESS_DISMISSED = booleanPreferencesKey("loudness_dismissed")
        val BACKUP_INFO_DISMISSED = booleanPreferencesKey("backup_info_dismissed")

        // Equalizer view
        val VIEW_MODE = stringPreferencesKey("equalizer_view_mode")
        val CUSTOM_PRESETS = stringPreferencesKey("custom_presets_json")
        val PINNED_PRESETS = stringPreferencesKey("pinned_presets_json")

        // Library sync
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val DIRECTORY_RULES_VERSION = intPreferencesKey("directory_rules_version")
        val LAST_APPLIED_DIRECTORY_RULES_VERSION =
            intPreferencesKey("last_applied_directory_rules_version")

        // Lyrics
        val LYRICS_SYNC_OFFSETS = stringPreferencesKey("lyrics_sync_offsets_json")
        val LYRICS_SOURCE_PREFERENCE = stringPreferencesKey("lyrics_source_preference")
        val AUTO_SCAN_LRC_FILES = booleanPreferencesKey("auto_scan_lrc_files")
        val PLAYER_BUTTON_STYLE = stringPreferencesKey("player_button_style")
        val MULTICOLOR_PLAYBACK_BUTTONS = booleanPreferencesKey("multicolor_playback_buttons")
        val LYRICS_ALIGNMENT = stringPreferencesKey("lyrics_alignment")
        val SHOW_LYRICS_TRANSLATION = booleanPreferencesKey("show_lyrics_translation")
        val SHOW_LYRICS_ROMANIZATION = booleanPreferencesKey("show_lyrics_romanization")
        val KEEP_SCREEN_ON_LYRICS = booleanPreferencesKey("keep_screen_on_lyrics")
        val LYRICS_PROVIDER_CHAIN = stringPreferencesKey("mornye_lyrics_provider_chain_v1")

        // Developer options
        val ALBUM_ART_QUALITY = stringPreferencesKey("album_art_quality")
        val ALBUM_ART_CACHE_LIMIT_MB = intPreferencesKey("album_art_cache_limit_mb")
        val TAP_BACKGROUND_CLOSES_PLAYER = booleanPreferencesKey("tap_background_closes_player")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ADVANCED_PERFORMANCE_DIAGNOSTICS_ENABLED =
            booleanPreferencesKey("advanced_performance_diagnostics_enabled")
        val ADVANCED_PERFORMANCE_DIAGNOSTICS_STARTED_AT =
            longPreferencesKey("advanced_performance_diagnostics_started_at_epoch_ms")
        val ADVANCED_PERFORMANCE_DIAGNOSTICS_EXPIRES_AT =
            longPreferencesKey("advanced_performance_diagnostics_expires_at_epoch_ms")
        val IMMERSIVE_LYRICS_ENABLED = booleanPreferencesKey("immersive_lyrics_enabled")
        val IMMERSIVE_LYRICS_TIMEOUT = longPreferencesKey("immersive_lyrics_timeout")
        val USE_ANIMATED_LYRICS = booleanPreferencesKey("use_animated_lyrics")
        val ANIMATED_LYRICS_BLUR_ENABLED = booleanPreferencesKey("animated_lyrics_blur_enabled")
        val ANIMATED_LYRICS_BLUR_STRENGTH = androidx.datastore.preferences.core.floatPreferencesKey("animated_lyrics_blur_strength")
        val DISABLE_BLUR_ALL_OVER = booleanPreferencesKey("disable_blur_all_over")
        // View preferences
        val IS_GENRE_GRID_VIEW = booleanPreferencesKey("is_genre_grid_view")
        val IS_ALBUMS_LIST_VIEW = booleanPreferencesKey("is_albums_list_view")
        val IS_SONGS_GRID_VIEW = booleanPreferencesKey("is_songs_grid_view")

        // Collage
        val COLLAGE_PATTERN = stringPreferencesKey("collage_pattern")
        val COLLAGE_AUTO_ROTATE = booleanPreferencesKey("collage_auto_rotate")

        // Quick settings / last playlist
        val LAST_PLAYLIST_ID = stringPreferencesKey("last_playlist_id")
        val LAST_PLAYLIST_NAME = stringPreferencesKey("last_playlist_name")

        // Filtering
        val MIN_SONG_DURATION = intPreferencesKey("min_song_duration_ms")
        val MIN_TRACKS_PER_ALBUM = intPreferencesKey("min_tracks_per_album")

        // ReplayGain
        val REPLAYGAIN_ENABLED = booleanPreferencesKey("replaygain_enabled")
        val REPLAYGAIN_USE_ALBUM_GAIN = booleanPreferencesKey("replaygain_use_album_gain")
        val PAUSE_ON_VOLUME_ZERO = booleanPreferencesKey("pause_on_volume_zero")
        val SHOW_SCROLLBAR = booleanPreferencesKey("show_scrollbar")
    }

    // ─── Private helpers ─────────────────────────────────────────────────────

    /** Shorthand to map a single value out of the DataStore. */
    private fun <T> pref(transform: (Preferences) -> T): Flow<T> =
        dataStore.safeData.map(transform).distinctUntilChanged()

    /**
     * Shorthand for JSON-encoded string preferences: filters out unrelated DataStore
     * updates before running JSON deserialization.
     */
    private fun <T> jsonPref(
        key: Preferences.Key<String>,
        decode: (String?) -> T
    ): Flow<T> = dataStore.safeData
        .map { it[key] }
        .distinctUntilChanged()
        .map(decode)
        .distinctUntilChanged()

    /** Decode a JSON string preference, returning [default] on missing or malformed data. */
    private inline fun <reified T> decodeJsonPref(
        preferences: Preferences,
        key: Preferences.Key<String>,
        default: T
    ): T = preferences[key]
        ?.let { runCatching { json.decodeFromString<T>(it) }.getOrNull() }
        ?: default

    /** Read the current JSON map stored at [key], apply [block], and persist the result. */
    private suspend inline fun <reified V> editJsonMap(
        key: Preferences.Key<String>,
        crossinline block: MutableMap<String, V>.() -> Unit
    ) {
        dataStore.edit { preferences ->
            val current = decodeJsonPref(preferences, key, emptyMap<String, V>()).toMutableMap()
            current.block()
            preferences[key] = json.encodeToString(current)
        }
    }

    // ─── Onboarding / dialogs ─────────────────────────────────────────────────

    val beta05CleanInstallDisclaimerDismissedFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.BETA_05_CLEAN_INSTALL_DISCLAIMER_DISMISSED] ?: false }

    suspend fun setBeta05CleanInstallDisclaimerDismissed(dismissed: Boolean) {
        dataStore.edit { it[PreferencesKeys.BETA_05_CLEAN_INSTALL_DISCLAIMER_DISMISSED] = dismissed }
    }

    val backupInfoDismissedFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.BACKUP_INFO_DISMISSED] ?: false }

    suspend fun setBackupInfoDismissed(dismissed: Boolean) {
        dataStore.edit { it[PreferencesKeys.BACKUP_INFO_DISMISSED] = dismissed }
    }

    val initialSetupDoneFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.INITIAL_SETUP_DONE] ?: false }

    suspend fun setInitialSetupDone(isDone: Boolean) {
        dataStore.edit { it[PreferencesKeys.INITIAL_SETUP_DONE] = isDone }
    }

    // ─── Playback ─────────────────────────────────────────────────────────────

    val repeatModeFlow: Flow<Int> =
        pref { it[PreferencesKeys.REPEAT_MODE] ?: Player.REPEAT_MODE_OFF }

    suspend fun setRepeatMode(@Player.RepeatMode mode: Int) {
        dataStore.edit { it[PreferencesKeys.REPEAT_MODE] = mode }
    }

    val isShuffleOnFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.IS_SHUFFLE_ON] ?: false }

    suspend fun setShuffleOn(on: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_SHUFFLE_ON] = on }
    }

    val persistentShuffleEnabledFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.PERSISTENT_SHUFFLE_ENABLED] ?: false }

    suspend fun setPersistentShuffleEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.PERSISTENT_SHUFFLE_ENABLED] = enabled }
    }

    val isCrossfadeEnabledFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.IS_CROSSFADE_ENABLED] ?: false }

    suspend fun setCrossfadeEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_CROSSFADE_ENABLED] = enabled }
    }

    val crossfadeDurationFlow: Flow<Int> =
        pref { (it[PreferencesKeys.CROSSFADE_DURATION] ?: 2000).coerceIn(1000, 12000) }

    suspend fun setCrossfadeDuration(duration: Int) {
        dataStore.edit { it[PreferencesKeys.CROSSFADE_DURATION] = duration.coerceIn(1000, 12000) }
    }

    val hiFiModeEnabledFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.HI_FI_MODE_ENABLED] ?: false }

    suspend fun setHiFiModeEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.HI_FI_MODE_ENABLED] = enabled }
    }

    val keepPlayingInBackgroundFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.KEEP_PLAYING_IN_BACKGROUND] ?: true }

    suspend fun setKeepPlayingInBackground(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.KEEP_PLAYING_IN_BACKGROUND] = enabled }
    }

    val disableCastAutoplayFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.DISABLE_CAST_AUTOPLAY] ?: false }

    suspend fun setDisableCastAutoplay(disabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.DISABLE_CAST_AUTOPLAY] = disabled }
    }

    val resumeOnHeadsetReconnectFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.RESUME_ON_HEADSET_RECONNECT] ?: false }

    suspend fun setResumeOnHeadsetReconnect(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.RESUME_ON_HEADSET_RECONNECT] = enabled }
    }

    val showQueueHistoryFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.SHOW_QUEUE_HISTORY] ?: false }

    suspend fun setShowQueueHistory(show: Boolean) {
        dataStore.edit { it[PreferencesKeys.SHOW_QUEUE_HISTORY] = show }
    }

    val playbackQueueSnapshotFlow: Flow<PlaybackQueueSnapshot?> =
        jsonPref(PreferencesKeys.PLAYBACK_QUEUE_SNAPSHOT) { raw ->
            raw?.let {
                runCatching { json.decodeFromString<PlaybackQueueSnapshot>(it) }.getOrNull()
            }
        }

    suspend fun getPlaybackQueueSnapshotOnce(): PlaybackQueueSnapshot? =
        playbackQueueSnapshotFlow.first()

    suspend fun setPlaybackQueueSnapshot(snapshot: PlaybackQueueSnapshot?) {
        dataStore.edit { preferences ->
            if (snapshot == null || snapshot.items.isEmpty()) {
                preferences.remove(PreferencesKeys.PLAYBACK_QUEUE_SNAPSHOT)
            } else {
                preferences[PreferencesKeys.PLAYBACK_QUEUE_SNAPSHOT] = json.encodeToString(snapshot)
            }
        }
    }

    // ─── Full player loading tweaks ───────────────────────────────────────────

    val showPlayerFileInfoFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.FULL_PLAYER_SHOW_FILE_INFO] ?: true }

    suspend fun setShowPlayerFileInfo(show: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_SHOW_FILE_INFO] = show }
    }

    val fullPlayerLoadingTweaksFlow: Flow<FullPlayerLoadingTweaks> =
        pref { preferences ->
            val delayAlbum = preferences[PreferencesKeys.FULL_PLAYER_DELAY_ALBUM] ?: false
            val delayMetadata = preferences[PreferencesKeys.FULL_PLAYER_DELAY_METADATA] ?: false
            val delayProgress = preferences[PreferencesKeys.FULL_PLAYER_DELAY_PROGRESS] ?: false
            val delayControls = preferences[PreferencesKeys.FULL_PLAYER_DELAY_CONTROLS] ?: false
            FullPlayerLoadingTweaks(
                delayAll = delayAlbum && delayMetadata && delayProgress && delayControls,
                delayAlbumCarousel = delayAlbum,
                delaySongMetadata = delayMetadata,
                delayProgressBar = delayProgress,
                delayControls = delayControls,
                showPlaceholders = preferences[PreferencesKeys.FULL_PLAYER_PLACEHOLDERS] ?: true,
                transparentPlaceholders =
                    preferences[PreferencesKeys.FULL_PLAYER_PLACEHOLDER_TRANSPARENT] ?: false,
                applyPlaceholdersOnClose =
                    preferences[PreferencesKeys.FULL_PLAYER_PLACEHOLDERS_ON_CLOSE] ?: false,
                switchOnDragRelease =
                    preferences[PreferencesKeys.FULL_PLAYER_SWITCH_ON_DRAG_RELEASE] ?: true,
                contentAppearThresholdPercent =
                    preferences[PreferencesKeys.FULL_PLAYER_DELAY_THRESHOLD] ?: 98,
                contentCloseThresholdPercent =
                    preferences[PreferencesKeys.FULL_PLAYER_CLOSE_THRESHOLD] ?: 0
            )
        }

    /** Sets all four delay flags to [enabled] atomically. */
    suspend fun setDelayAllFullPlayerContent(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.FULL_PLAYER_DELAY_ALBUM] = enabled
            preferences[PreferencesKeys.FULL_PLAYER_DELAY_METADATA] = enabled
            preferences[PreferencesKeys.FULL_PLAYER_DELAY_PROGRESS] = enabled
            preferences[PreferencesKeys.FULL_PLAYER_DELAY_CONTROLS] = enabled
        }
    }

    suspend fun setDelayAlbumCarousel(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_DELAY_ALBUM] = enabled }
    }

    suspend fun setDelaySongMetadata(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_DELAY_METADATA] = enabled }
    }

    suspend fun setDelayProgressBar(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_DELAY_PROGRESS] = enabled }
    }

    suspend fun setDelayControls(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_DELAY_CONTROLS] = enabled }
    }

    suspend fun setFullPlayerPlaceholders(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.FULL_PLAYER_PLACEHOLDERS] = enabled
            if (!enabled) preferences[PreferencesKeys.FULL_PLAYER_PLACEHOLDER_TRANSPARENT] = false
        }
    }

    suspend fun setTransparentPlaceholders(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_PLACEHOLDER_TRANSPARENT] = enabled }
    }

    suspend fun setFullPlayerPlaceholdersOnClose(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_PLACEHOLDERS_ON_CLOSE] = enabled }
    }

    suspend fun setFullPlayerSwitchOnDragRelease(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FULL_PLAYER_SWITCH_ON_DRAG_RELEASE] = enabled }
    }

    suspend fun setFullPlayerAppearThreshold(thresholdPercent: Int) {
        dataStore.edit {
            it[PreferencesKeys.FULL_PLAYER_DELAY_THRESHOLD] = thresholdPercent.coerceIn(0, 100)
        }
    }

    suspend fun setFullPlayerCloseThreshold(thresholdPercent: Int) {
        dataStore.edit {
            it[PreferencesKeys.FULL_PLAYER_CLOSE_THRESHOLD] = thresholdPercent.coerceIn(0, 100)
        }
    }

    /** Removes the deprecated player sheet V2 preference key. */
    suspend fun clearDeprecatedPlayerSheetPreference() {
        dataStore.edit { it.remove(PreferencesKeys.USE_PLAYER_SHEET_V2) }
    }

    // ─── Transitions ──────────────────────────────────────────────────────────

    val globalTransitionSettingsFlow: Flow<TransitionSettings> =
        pref { preferences ->
            val duration = (preferences[PreferencesKeys.CROSSFADE_DURATION] ?: 2000).coerceIn(1000, 12000)
            val settings = decodeJsonPref(preferences, PreferencesKeys.GLOBAL_TRANSITION_SETTINGS, TransitionSettings())
            settings.copy(durationMs = duration)
        }

    suspend fun saveGlobalTransitionSettings(settings: TransitionSettings) {
        dataStore.edit { it[PreferencesKeys.GLOBAL_TRANSITION_SETTINGS] = json.encodeToString(settings) }
    }

    // ─── Favorites ────────────────────────────────────────────────────────────

    val favoriteSongIdsFlow: Flow<Set<String>> =
        pref { it[PreferencesKeys.FAVORITE_SONG_IDS] ?: emptySet() }

    /**
     * Adds or removes [songId] from favorites depending on [isFavorite].
     * Prefer this over [toggleFavoriteSong] when the desired state is known.
     */
    suspend fun setFavoriteSong(songId: String, isFavorite: Boolean) {
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.FAVORITE_SONG_IDS] ?: emptySet()
            preferences[PreferencesKeys.FAVORITE_SONG_IDS] =
                if (isFavorite) current + songId else current - songId
        }
    }

    /** Toggles [songId] in the favorites set. */
    suspend fun toggleFavoriteSong(songId: String) {
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.FAVORITE_SONG_IDS] ?: emptySet()
            preferences[PreferencesKeys.FAVORITE_SONG_IDS] =
                if (songId in current) current - songId else current + songId
        }
    }

    suspend fun clearFavoriteSongIds() {
        dataStore.edit { it[PreferencesKeys.FAVORITE_SONG_IDS] = emptySet() }
    }

    // ─── Playlists ────────────────────────────────────────────────────────────

    val playlistSongOrderModesFlow: Flow<Map<String, String>> =
        jsonPref(PreferencesKeys.PLAYLIST_SONG_ORDER_MODES) { raw ->
            raw?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() } ?: emptyMap()
        }

    suspend fun setPlaylistSongOrderMode(playlistId: String, modeValue: String) {
        editJsonMap<String>(PreferencesKeys.PLAYLIST_SONG_ORDER_MODES) { put(playlistId, modeValue) }
    }

    suspend fun setPlaylistSongOrderModes(modes: Map<String, String>) {
        dataStore.edit { preferences ->
            if (modes.isEmpty()) {
                preferences.remove(PreferencesKeys.PLAYLIST_SONG_ORDER_MODES)
            } else {
                preferences[PreferencesKeys.PLAYLIST_SONG_ORDER_MODES] = json.encodeToString(modes)
            }
        }
    }

    suspend fun clearPlaylistSongOrderMode(playlistId: String) {
        editJsonMap<String>(PreferencesKeys.PLAYLIST_SONG_ORDER_MODES) { remove(playlistId) }
    }

    // Legacy DataStore playlist payload kept only for one-time migration and old backup compatibility.
    val legacyUserPlaylistsFlow: Flow<List<Playlist>> =
        jsonPref(PreferencesKeys.USER_PLAYLISTS) { raw ->
            raw?.let { runCatching { json.decodeFromString<List<Playlist>>(it) }.getOrNull() } ?: emptyList()
        }

    suspend fun getLegacyUserPlaylistsOnce(): List<Playlist> = legacyUserPlaylistsFlow.first()

    suspend fun clearLegacyUserPlaylists() {
        dataStore.edit { it.remove(PreferencesKeys.USER_PLAYLISTS) }
    }

    // ─── Directories ──────────────────────────────────────────────────────────

    val allowedDirectoriesFlow: Flow<Set<String>> =
        pref { it[PreferencesKeys.ALLOWED_DIRECTORIES] ?: emptySet() }.distinctUntilChanged()

    val blockedDirectoriesFlow: Flow<Set<String>> =
        pref { it[PreferencesKeys.BLOCKED_DIRECTORIES] ?: emptySet() }.distinctUntilChanged()

    suspend fun updateAllowedDirectories(allowedPaths: Set<String>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.ALLOWED_DIRECTORIES] = allowedPaths
            preferences[PreferencesKeys.LAST_SYNC_TIMESTAMP] = 0L
            preferences[PreferencesKeys.DIRECTORY_RULES_VERSION] =
                incrementWrapped(preferences[PreferencesKeys.DIRECTORY_RULES_VERSION])
        }
    }

    suspend fun updateDirectorySelections(allowedPaths: Set<String>, blockedPaths: Set<String>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.ALLOWED_DIRECTORIES] = allowedPaths
            preferences[PreferencesKeys.BLOCKED_DIRECTORIES] = blockedPaths
            preferences[PreferencesKeys.LAST_SYNC_TIMESTAMP] = 0L
            preferences[PreferencesKeys.DIRECTORY_RULES_VERSION] =
                incrementWrapped(preferences[PreferencesKeys.DIRECTORY_RULES_VERSION])
        }
    }

    // ─── Library sync ─────────────────────────────────────────────────────────

    val lastSyncTimestampFlow: Flow<Long> =
        pref { it[PreferencesKeys.LAST_SYNC_TIMESTAMP] ?: 0L }

    val directoryRulesVersionFlow: Flow<Int> =
        pref { it[PreferencesKeys.DIRECTORY_RULES_VERSION] ?: 0 }

    val lastAppliedDirectoryRulesVersionFlow: Flow<Int> =
        pref { it[PreferencesKeys.LAST_APPLIED_DIRECTORY_RULES_VERSION] ?: 0 }

    suspend fun getLastSyncTimestamp(): Long = lastSyncTimestampFlow.first()
    suspend fun getDirectoryRulesVersion(): Int = directoryRulesVersionFlow.first()
    suspend fun getLastAppliedDirectoryRulesVersion(): Int =
        lastAppliedDirectoryRulesVersionFlow.first()

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        dataStore.edit { it[PreferencesKeys.LAST_SYNC_TIMESTAMP] = timestamp }
    }

suspend fun markDirectoryRulesVersionApplied(version: Int) {
        dataStore.edit { it[PreferencesKeys.LAST_APPLIED_DIRECTORY_RULES_VERSION] = version }
    }

    val dailyMixSongIdsFlow: Flow<List<String>> =
        jsonPref(PreferencesKeys.DAILY_MIX_SONG_IDS) { jsonString ->
            if (jsonString != null) {
                try {
                    json.decodeFromString<List<String>>(jsonString)
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }

    suspend fun saveDailyMixSongIds(songIds: List<String>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DAILY_MIX_SONG_IDS] = json.encodeToString(songIds)
        }
    }

    val yourMixSongIdsFlow: Flow<List<String>> =
        jsonPref(PreferencesKeys.YOUR_MIX_SONG_IDS) { jsonString ->
            if (jsonString != null) {
                try {
                    json.decodeFromString<List<String>>(jsonString)
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }

    suspend fun saveYourMixSongIds(songIds: List<String>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.YOUR_MIX_SONG_IDS] = json.encodeToString(songIds)
        }
    }

    val isGenreGridViewFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.IS_GENRE_GRID_VIEW] ?: true
        }

    suspend fun setGenreGridView(isGrid: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_GENRE_GRID_VIEW] = isGrid
        }
    }

    val isAlbumsListViewFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.IS_ALBUMS_LIST_VIEW] ?: false
        }

    suspend fun setAlbumsListView(isList: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_ALBUMS_LIST_VIEW] = isList
        }
    }

    val isSongsGridViewFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.IS_SONGS_GRID_VIEW] ?: false
        }

    suspend fun setSongsGridView(isGrid: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_SONGS_GRID_VIEW] = isGrid
        }
    }

    val lastDailyMixUpdateFlow: Flow<Long> =
        pref { preferences ->
            preferences[PreferencesKeys.LAST_DAILY_MIX_UPDATE] ?: 0L
        }

    suspend fun saveLastDailyMixUpdateTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_DAILY_MIX_UPDATE] = timestamp
        }
    }

    val minSongDurationFlow: Flow<Int> =
        pref { preferences ->
            (preferences[PreferencesKeys.MIN_SONG_DURATION] ?: 10000).coerceIn(0, 120000)
        }

    suspend fun setMinSongDuration(durationMs: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MIN_SONG_DURATION] = durationMs.coerceIn(0, 120000)
        }
    }

    suspend fun getMinSongDuration(): Int {
        return minSongDurationFlow.first()
    }

    val minTracksPerAlbumFlow: Flow<Int> =
        pref { preferences ->
            preferences[PreferencesKeys.MIN_TRACKS_PER_ALBUM] ?: 1
        }

    suspend fun setMinTracksPerAlbum(minTracks: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MIN_TRACKS_PER_ALBUM] = minTracks
        }
    }

    val replayGainEnabledFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.REPLAYGAIN_ENABLED] ?: false
        }

    val replayGainUseAlbumGainFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.REPLAYGAIN_USE_ALBUM_GAIN] ?: false
        }

    suspend fun setReplayGainEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.REPLAYGAIN_ENABLED] = enabled
        }
    }

    suspend fun setReplayGainUseAlbumGain(useAlbumGain: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.REPLAYGAIN_USE_ALBUM_GAIN] = useAlbumGain
        }
    }

    // ─── Pause on volume zero ─────────────────────────────────────────────────

    val pauseOnVolumeZeroFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.PAUSE_ON_VOLUME_ZERO] ?: false
        }

    suspend fun setPauseOnVolumeZero(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.PAUSE_ON_VOLUME_ZERO] = enabled
        }
    }

    val showScrollbarFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.SHOW_SCROLLBAR] ?: true
        }

    suspend fun setShowScrollbar(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SHOW_SCROLLBAR] = enabled
        }
    }

    // ─── Sort options ─────────────────────────────────────────────────────────

    val songsSortOptionFlow: Flow<String> =
        pref { SortOption.fromStorageKey(it[PreferencesKeys.SONGS_SORT_OPTION], SortOption.SONGS, SortOption.SongTitleAZ).storageKey }

    val albumsSortOptionFlow: Flow<String> =
        pref { SortOption.fromStorageKey(it[PreferencesKeys.ALBUMS_SORT_OPTION], SortOption.ALBUMS, SortOption.AlbumTitleAZ).storageKey }

    val artistsSortOptionFlow: Flow<String> =
        pref { SortOption.fromStorageKey(it[PreferencesKeys.ARTISTS_SORT_OPTION], SortOption.ARTISTS, SortOption.ArtistNameAZ).storageKey }

    val playlistsSortOptionFlow: Flow<String> =
        pref { SortOption.fromStorageKey(it[PreferencesKeys.PLAYLISTS_SORT_OPTION], SortOption.PLAYLISTS, SortOption.PlaylistNameAZ).storageKey }

    val foldersSortOptionFlow: Flow<String> =
        pref { SortOption.fromStorageKey(it[PreferencesKeys.FOLDERS_SORT_OPTION], SortOption.FOLDERS, SortOption.FolderNameAZ).storageKey }

    val likedSongsSortOptionFlow: Flow<String> =
        pref { SortOption.fromStorageKey(it[PreferencesKeys.LIKED_SONGS_SORT_OPTION], SortOption.LIKED, SortOption.LikedSongDateLiked).storageKey }

    suspend fun setSongsSortOption(optionKey: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SONGS_SORT_OPTION] = optionKey
            preferences[PreferencesKeys.SONGS_SORT_OPTION_MIGRATED] = true
        }
    }

    suspend fun setAlbumsSortOption(optionKey: String) {
        dataStore.edit { it[PreferencesKeys.ALBUMS_SORT_OPTION] = optionKey }
    }

    suspend fun setArtistsSortOption(optionKey: String) {
        dataStore.edit { it[PreferencesKeys.ARTISTS_SORT_OPTION] = optionKey }
    }

    suspend fun setPlaylistsSortOption(optionKey: String) {
        dataStore.edit { it[PreferencesKeys.PLAYLISTS_SORT_OPTION] = optionKey }
    }

    suspend fun setFoldersSortOption(optionKey: String) {
        dataStore.edit { it[PreferencesKeys.FOLDERS_SORT_OPTION] = optionKey }
    }

    suspend fun setLikedSongsSortOption(optionKey: String) {
        dataStore.edit { it[PreferencesKeys.LIKED_SONGS_SORT_OPTION] = optionKey }
    }

    suspend fun ensureLibrarySortDefaults() {
        val current = dataStore.safeData.first()
        val songsMigrated = current[PreferencesKeys.SONGS_SORT_OPTION_MIGRATED] ?: false
        val needsEdit = !songsMigrated ||
            current[PreferencesKeys.SONGS_SORT_OPTION] != SortOption.fromStorageKey(current[PreferencesKeys.SONGS_SORT_OPTION], SortOption.SONGS, SortOption.SongTitleAZ).storageKey ||
            current[PreferencesKeys.ALBUMS_SORT_OPTION] != SortOption.fromStorageKey(current[PreferencesKeys.ALBUMS_SORT_OPTION], SortOption.ALBUMS, SortOption.AlbumTitleAZ).storageKey ||
            current[PreferencesKeys.ARTISTS_SORT_OPTION] != SortOption.fromStorageKey(current[PreferencesKeys.ARTISTS_SORT_OPTION], SortOption.ARTISTS, SortOption.ArtistNameAZ).storageKey ||
            current[PreferencesKeys.PLAYLISTS_SORT_OPTION] != SortOption.fromStorageKey(current[PreferencesKeys.PLAYLISTS_SORT_OPTION], SortOption.PLAYLISTS, SortOption.PlaylistNameAZ).storageKey ||
            current[PreferencesKeys.FOLDERS_SORT_OPTION] != SortOption.fromStorageKey(current[PreferencesKeys.FOLDERS_SORT_OPTION], SortOption.FOLDERS, SortOption.FolderNameAZ).storageKey ||
            current[PreferencesKeys.LIKED_SONGS_SORT_OPTION] != SortOption.fromStorageKey(current[PreferencesKeys.LIKED_SONGS_SORT_OPTION], SortOption.LIKED, SortOption.LikedSongDateLiked).storageKey
        if (!needsEdit) return

        dataStore.edit { preferences ->
            val migrated = preferences[PreferencesKeys.SONGS_SORT_OPTION_MIGRATED] ?: false
            val rawSongSort = preferences[PreferencesKeys.SONGS_SORT_OPTION]
            val shouldForceSongDefault = !migrated &&
                (rawSongSort.isNullOrBlank() ||
                    rawSongSort == SortOption.SongTitleZA.storageKey ||
                    rawSongSort == SortOption.SongTitleZA.displayName)

            preferences[PreferencesKeys.SONGS_SORT_OPTION] =
                if (shouldForceSongDefault) SortOption.SongTitleAZ.storageKey
                else SortOption.fromStorageKey(rawSongSort, SortOption.SONGS, SortOption.SongTitleAZ).storageKey

            if (!migrated) preferences[PreferencesKeys.SONGS_SORT_OPTION_MIGRATED] = true

            migrateSortPreference(preferences, PreferencesKeys.SONGS_SORT_OPTION, SortOption.SONGS, SortOption.SongTitleAZ)
            migrateSortPreference(preferences, PreferencesKeys.ALBUMS_SORT_OPTION, SortOption.ALBUMS, SortOption.AlbumTitleAZ)
            migrateSortPreference(preferences, PreferencesKeys.ARTISTS_SORT_OPTION, SortOption.ARTISTS, SortOption.ArtistNameAZ)
            migrateSortPreference(preferences, PreferencesKeys.PLAYLISTS_SORT_OPTION, SortOption.PLAYLISTS, SortOption.PlaylistNameAZ)
            migrateSortPreference(preferences, PreferencesKeys.FOLDERS_SORT_OPTION, SortOption.FOLDERS, SortOption.FolderNameAZ)
            migrateSortPreference(preferences, PreferencesKeys.LIKED_SONGS_SORT_OPTION, SortOption.LIKED, SortOption.LikedSongDateLiked)
        }
    }

    private fun migrateSortPreference(
        preferences: MutablePreferences,
        key: Preferences.Key<String>,
        allowed: Collection<SortOption>,
        fallback: SortOption
    ) {
        val resolved = SortOption.fromStorageKey(preferences[key], allowed, fallback)
        if (preferences[key] != resolved.storageKey) preferences[key] = resolved.storageKey
    }

    // ─── Library UI state ─────────────────────────────────────────────────────

    val lastLibraryTabIndexFlow: Flow<Int> =
        pref { it[PreferencesKeys.LAST_LIBRARY_TAB_INDEX] ?: 0 }

    suspend fun saveLastLibraryTabIndex(tabIndex: Int) {
        dataStore.edit { it[PreferencesKeys.LAST_LIBRARY_TAB_INDEX] = tabIndex }
    }

    val lastStorageFilterFlow: Flow<StorageFilter> =
        pref { preferences ->
            when (preferences[PreferencesKeys.LAST_STORAGE_FILTER]) {
                "OFFLINE" -> StorageFilter.OFFLINE
                else      -> StorageFilter.ALL
            }
        }

    suspend fun saveLastStorageFilter(filter: StorageFilter) {
        dataStore.edit { it[PreferencesKeys.LAST_STORAGE_FILTER] = filter.name }
    }

    val mockGenresEnabledFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.MOCK_GENRES_ENABLED] ?: false }

    suspend fun setMockGenresEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.MOCK_GENRES_ENABLED] = enabled }
    }

    val libraryTabsOrderFlow: Flow<String?> =
        pref { it[PreferencesKeys.LIBRARY_TABS_ORDER] }

    suspend fun saveLibraryTabsOrder(order: String) {
        dataStore.edit { it[PreferencesKeys.LIBRARY_TABS_ORDER] = order }
    }

    suspend fun resetLibraryTabsOrder() {
        dataStore.edit { it.remove(PreferencesKeys.LIBRARY_TABS_ORDER) }
    }

    suspend fun migrateTabOrder() {
        val currentOrderJson = dataStore.safeData.first()[PreferencesKeys.LIBRARY_TABS_ORDER] ?: return
        val currentOrder = runCatching {
            json.decodeFromString<List<String>>(currentOrderJson)
        }.getOrNull() ?: return
        if ("FOLDERS" in currentOrder) return

        dataStore.edit { preferences ->
            val orderJson = preferences[PreferencesKeys.LIBRARY_TABS_ORDER] ?: return@edit
            val order = runCatching {
                json.decodeFromString<MutableList<String>>(orderJson)
            }.getOrNull() ?: return@edit  // Abort on malformed data; don't overwrite user data.

            if ("FOLDERS" !in order) {
                val insertAfter = order.indexOf("LIKED").takeIf { it != -1 } ?: order.lastIndex
                order.add(insertAfter + 1, "FOLDERS")
                preferences[PreferencesKeys.LIBRARY_TABS_ORDER] = json.encodeToString(order)
            }
        }
    }

    val isFolderFilterActiveFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.IS_FOLDER_FILTER_ACTIVE] ?: false }

    suspend fun setFolderFilterActive(isActive: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_FOLDER_FILTER_ACTIVE] = isActive }
    }

    val isFoldersPlaylistViewFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.IS_FOLDERS_PLAYLIST_VIEW] ?: false }

    suspend fun setFoldersPlaylistView(isPlaylistView: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_FOLDERS_PLAYLIST_VIEW] = isPlaylistView }
    }

    val hideLocalMediaFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.HIDE_LOCAL_MEDIA] ?: false }.distinctUntilChanged()

    suspend fun setHideLocalMedia(hide: Boolean) {
        dataStore.edit { it[PreferencesKeys.HIDE_LOCAL_MEDIA] = hide }
    }

    val foldersSourceFlow: Flow<FolderSource> =
        pref { FolderSource.fromStorageKey(it[PreferencesKeys.FOLDERS_SOURCE]) }

    suspend fun setFoldersSource(source: FolderSource) {
        dataStore.edit { it[PreferencesKeys.FOLDERS_SOURCE] = source.storageKey }
    }

    val folderBackGestureNavigationFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.FOLDER_BACK_GESTURE_NAVIGATION] ?: true }

    suspend fun setFolderBackGestureNavigation(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.FOLDER_BACK_GESTURE_NAVIGATION] = enabled }
    }

    // ─── Navigation bar ───────────────────────────────────────────────────────

    val navBarCornerRadiusFlow: Flow<Int> =
        pref { sanitizeNavBarCornerRadius(it[PreferencesKeys.NAV_BAR_CORNER_RADIUS] ?: DEFAULT_NAV_BAR_CORNER_RADIUS) }

    suspend fun setNavBarCornerRadius(radius: Int) {
        dataStore.edit { it[PreferencesKeys.NAV_BAR_CORNER_RADIUS] = sanitizeNavBarCornerRadius(radius) }
    }

    private fun navBarRoundedCornersKey(navBarStyle: String): Preferences.Key<Set<String>> =
        if (navBarStyle == NavBarStyle.FULL_WIDTH) {
            PreferencesKeys.NAV_BAR_ROUNDED_CORNERS_FULL_WIDTH
        } else {
            PreferencesKeys.NAV_BAR_ROUNDED_CORNERS_FLOATING
        }

    /** Corners rounded for the current nav bar style. Each style keeps its own choice. */
    val navBarRoundedCornersFlow: Flow<Set<NavBarCorner>> =
        pref { preferences ->
            val style = preferences[PreferencesKeys.NAV_BAR_STYLE] ?: NavBarStyle.DEFAULT
            preferences[navBarRoundedCornersKey(style)]?.let(NavBarCorner::fromStorageKeys)
                ?: defaultNavBarCorners(style)
        }

    /** Saves the radius and the rounded corners of the current nav bar style together. */
    suspend fun setNavBarCorners(radius: Int, roundedCorners: Set<NavBarCorner>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.NAV_BAR_CORNER_RADIUS] = sanitizeNavBarCornerRadius(radius)
            val style = preferences[PreferencesKeys.NAV_BAR_STYLE] ?: NavBarStyle.DEFAULT
            val key = navBarRoundedCornersKey(style)
            if (roundedCorners == defaultNavBarCorners(style)) {
                preferences.remove(key)
            } else {
                preferences[key] = roundedCorners.mapTo(mutableSetOf()) { it.storageKey }
            }
        }
    }

    val navBarStyleFlow: Flow<String> =
        pref { it[PreferencesKeys.NAV_BAR_STYLE] ?: NavBarStyle.DEFAULT }

    suspend fun setNavBarStyle(style: String) {
        dataStore.edit { it[PreferencesKeys.NAV_BAR_STYLE] = style }
    }

    val navBarCompactModeFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.NAV_BAR_COMPACT_MODE] ?: false }

    suspend fun setNavBarCompactMode(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.NAV_BAR_COMPACT_MODE] = enabled }
    }

    val libraryNavigationModeFlow: Flow<String> =
        pref { it[PreferencesKeys.LIBRARY_NAVIGATION_MODE] ?: LibraryNavigationMode.TAB_ROW }

    suspend fun setLibraryNavigationMode(mode: String) {
        dataStore.edit { it[PreferencesKeys.LIBRARY_NAVIGATION_MODE] = mode }
    }

    val carouselStyleFlow: Flow<String> =
        pref { it[PreferencesKeys.CAROUSEL_STYLE] ?: CarouselStyle.NO_PEEK }

    suspend fun setCarouselStyle(style: String) {
        dataStore.edit { it[PreferencesKeys.CAROUSEL_STYLE] = style }
    }

    val launchTabFlow: Flow<String> =
        pref { it[PreferencesKeys.LAUNCH_TAB] ?: LaunchTab.HOME }

    suspend fun setLaunchTab(tab: String) {
        dataStore.edit { it[PreferencesKeys.LAUNCH_TAB] = tab }
    }

    val useSmoothCornersFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.USE_SMOOTH_CORNERS] ?: false }

    suspend fun setUseSmoothCorners(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.USE_SMOOTH_CORNERS] = enabled }
    }

    // ─── Multi-artist settings ────────────────────────────────────────────────

    val artistDelimitersFlow: Flow<List<String>> =
        jsonPref(PreferencesKeys.ARTIST_DELIMITERS) { raw ->
            val decoded = raw?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                ?: DEFAULT_ARTIST_DELIMITERS
            normalizeLegacyDefaultArtistDelimiters(decoded)
        }

    suspend fun setArtistDelimiters(delimiters: List<String>) {
        if (delimiters.isEmpty()) return
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.ARTIST_DELIMITERS] = json.encodeToString(delimiters)
            preferences[PreferencesKeys.ARTIST_SETTINGS_RESCAN_REQUIRED] = true
        }
    }

    suspend fun resetArtistDelimitersToDefault() = setArtistDelimiters(DEFAULT_ARTIST_DELIMITERS)

    val artistWordDelimitersFlow: Flow<List<String>> =
        jsonPref(PreferencesKeys.ARTIST_WORD_DELIMITERS) { raw ->
            raw?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                ?: DEFAULT_ARTIST_WORD_DELIMITERS
        }

    suspend fun setArtistWordDelimiters(delimiters: List<String>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.ARTIST_WORD_DELIMITERS] = json.encodeToString(delimiters)
            preferences[PreferencesKeys.ARTIST_SETTINGS_RESCAN_REQUIRED] = true
        }
    }

    suspend fun resetArtistWordDelimitersToDefault() = setArtistWordDelimiters(DEFAULT_ARTIST_WORD_DELIMITERS)

    val extractArtistsFromTitleFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.EXTRACT_ARTISTS_FROM_TITLE] ?: true }

    suspend fun setExtractArtistsFromTitle(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.EXTRACT_ARTISTS_FROM_TITLE] = enabled
            preferences[PreferencesKeys.ARTIST_SETTINGS_RESCAN_REQUIRED] = true
        }
    }

    val groupByAlbumArtistFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.GROUP_BY_ALBUM_ARTIST] ?: false }

    suspend fun setGroupByAlbumArtist(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.GROUP_BY_ALBUM_ARTIST] = enabled
            preferences[PreferencesKeys.ARTIST_SETTINGS_RESCAN_REQUIRED] = true
        }
    }

    val artistSettingsRescanRequiredFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.ARTIST_SETTINGS_RESCAN_REQUIRED] ?: false }

    suspend fun clearArtistSettingsRescanRequired() {
        dataStore.edit { it[PreferencesKeys.ARTIST_SETTINGS_RESCAN_REQUIRED] = false }
    }

    // ─── Lyrics ───────────────────────────────────────────────────────────────

    /**
     * Per-song lyrics sync offsets in milliseconds, stored as a JSON map.
     * Positive = lyrics appear later; negative = lyrics appear earlier.
     */
    private val lyricsSyncOffsetsFlow: Flow<Map<String, Int>> =
        jsonPref(PreferencesKeys.LYRICS_SYNC_OFFSETS) { raw ->
            raw?.let { runCatching { json.decodeFromString<Map<String, Int>>(it) }.getOrNull() } ?: emptyMap()
        }

    fun getLyricsSyncOffsetFlow(songId: String): Flow<Int> =
        lyricsSyncOffsetsFlow.map { it[songId] ?: 0 }.distinctUntilChanged()

    suspend fun getLyricsSyncOffset(songId: String): Int =
        getLyricsSyncOffsetFlow(songId).first()

    suspend fun setLyricsSyncOffset(songId: String, offsetMs: Int) {
        editJsonMap<Int>(PreferencesKeys.LYRICS_SYNC_OFFSETS) {
            if (offsetMs == 0) remove(songId) else put(songId, offsetMs)
        }
    }

    val lyricsSourcePreferenceFlow: Flow<LyricsSourcePreference> =
        pref { LyricsSourcePreference.fromName(it[PreferencesKeys.LYRICS_SOURCE_PREFERENCE]) }

    suspend fun setLyricsSourcePreference(preference: LyricsSourcePreference) {
        dataStore.edit { it[PreferencesKeys.LYRICS_SOURCE_PREFERENCE] = preference.name }
    }

    val autoScanLrcFilesFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.AUTO_SCAN_LRC_FILES] ?: false }

    suspend fun setAutoScanLrcFiles(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.AUTO_SCAN_LRC_FILES] = enabled }
    }

    val immersiveLyricsEnabledFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.IMMERSIVE_LYRICS_ENABLED] ?: false }

    suspend fun setImmersiveLyricsEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.IMMERSIVE_LYRICS_ENABLED] = enabled }
    }

    val immersiveLyricsTimeoutFlow: Flow<Long> =
        pref { it[PreferencesKeys.IMMERSIVE_LYRICS_TIMEOUT] ?: 4000L }

    suspend fun setImmersiveLyricsTimeout(timeout: Long) {
        dataStore.edit { it[PreferencesKeys.IMMERSIVE_LYRICS_TIMEOUT] = timeout }
    }

    val useAnimatedLyricsFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.USE_ANIMATED_LYRICS] ?: false }

    suspend fun setUseAnimatedLyrics(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.USE_ANIMATED_LYRICS] = enabled }
    }

    val animatedLyricsBlurEnabledFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.ANIMATED_LYRICS_BLUR_ENABLED] ?: true }

    suspend fun setAnimatedLyricsBlurEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.ANIMATED_LYRICS_BLUR_ENABLED] = enabled }
    }

    val animatedLyricsBlurStrengthFlow: Flow<Float> =
        pref { it[PreferencesKeys.ANIMATED_LYRICS_BLUR_STRENGTH] ?: 2.5f }

    suspend fun setAnimatedLyricsBlurStrength(strength: Float) {
        dataStore.edit { it[PreferencesKeys.ANIMATED_LYRICS_BLUR_STRENGTH] = strength }
    }

    val playerButtonStyleFlow: Flow<String> =
        pref { PlayerButtonStyle.fromStored(it[PreferencesKeys.PLAYER_BUTTON_STYLE]) }

    suspend fun setPlayerButtonStyle(style: String) {
        dataStore.edit { it[PreferencesKeys.PLAYER_BUTTON_STYLE] = style }
    }

    val multicolorPlaybackButtonsFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.MULTICOLOR_PLAYBACK_BUTTONS] ?: false }

    suspend fun setMulticolorPlaybackButtons(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.MULTICOLOR_PLAYBACK_BUTTONS] = enabled }
    }

    val lyricsAlignmentFlow: Flow<String> =
        pref { it[PreferencesKeys.LYRICS_ALIGNMENT] ?: "left" }

    suspend fun setLyricsAlignment(alignment: String) {
        dataStore.edit { it[PreferencesKeys.LYRICS_ALIGNMENT] = alignment }
    }

    val showLyricsTranslationFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.SHOW_LYRICS_TRANSLATION] ?: true }

    suspend fun setShowLyricsTranslation(show: Boolean) {
        dataStore.edit { it[PreferencesKeys.SHOW_LYRICS_TRANSLATION] = show }
    }

    val showLyricsRomanizationFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.SHOW_LYRICS_ROMANIZATION] ?: true }

    suspend fun setShowLyricsRomanization(show: Boolean) {
        dataStore.edit { it[PreferencesKeys.SHOW_LYRICS_ROMANIZATION] = show }
    }

    val keepScreenOnLyricsFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.KEEP_SCREEN_ON_LYRICS] ?: false }

    suspend fun setKeepScreenOnLyrics(keepScreenOn: Boolean) {
        dataStore.edit { it[PreferencesKeys.KEEP_SCREEN_ON_LYRICS] = keepScreenOn }
    }

    val lyricsUiPreferencesFlow: Flow<LyricsUiPreferences> =
        pref { prefs ->
            LyricsUiPreferences(
                playerButtonStyle = PlayerButtonStyle.fromStored(prefs[PreferencesKeys.PLAYER_BUTTON_STYLE]),
                multicolorPlaybackButtons = prefs[PreferencesKeys.MULTICOLOR_PLAYBACK_BUTTONS] ?: false,
                lyricsAlignment = prefs[PreferencesKeys.LYRICS_ALIGNMENT] ?: "left",
                showLyricsTranslation = prefs[PreferencesKeys.SHOW_LYRICS_TRANSLATION] ?: true,
                showLyricsRomanization = prefs[PreferencesKeys.SHOW_LYRICS_ROMANIZATION] ?: true,
                useAnimatedLyrics = prefs[PreferencesKeys.USE_ANIMATED_LYRICS] ?: false,
                animatedLyricsBlurEnabled = prefs[PreferencesKeys.ANIMATED_LYRICS_BLUR_ENABLED] ?: true,
                disableBlurAllOver = prefs[PreferencesKeys.DISABLE_BLUR_ALL_OVER] ?: false,
                animatedLyricsBlurStrength = prefs[PreferencesKeys.ANIMATED_LYRICS_BLUR_STRENGTH] ?: 2.5f,
                keepScreenOn = prefs[PreferencesKeys.KEEP_SCREEN_ON_LYRICS] ?: false
            )
        }

    val lyricsProviderConfigsFlow: Flow<List<LyricsProviderConfig>> =
        pref { prefs -> decodeLyricsProviderChain(prefs[PreferencesKeys.LYRICS_PROVIDER_CHAIN]) }

    suspend fun saveLyricsProviderConfigs(configs: List<LyricsProviderConfig>) {
        val safeConfigs = if (configs.none { it.enabled }) {
            configs.mapIndexed { index, item -> if (index == 0) item.copy(enabled = true) else item }
        } else {
            configs
        }
        val serialized = safeConfigs.joinToString(",") { "${it.provider.id}:${if (it.enabled) "1" else "0"}" }
        dataStore.edit { it[PreferencesKeys.LYRICS_PROVIDER_CHAIN] = serialized }
    }

    suspend fun resetLyricsProviderConfigs() {
        saveLyricsProviderConfigs(defaultLyricsProviderConfigs())
    }

    // ─── Custom genres ────────────────────────────────────────────────────────

    val customGenresFlow: Flow<Set<String>> =
        pref { it[PreferencesKeys.CUSTOM_GENRES] ?: emptySet() }

    val customGenreIconsFlow: Flow<Map<String, Int>> =
        jsonPref(PreferencesKeys.CUSTOM_GENRE_ICONS) { raw ->
            raw?.let { runCatching { json.decodeFromString<Map<String, Int>>(it) }.getOrNull() } ?: emptyMap()
        }

    suspend fun addCustomGenre(genre: String, iconResId: Int? = null) {
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.CUSTOM_GENRES] ?: emptySet()
            preferences[PreferencesKeys.CUSTOM_GENRES] = current + genre

            if (iconResId != null) {
                val icons = decodeJsonPref(preferences, PreferencesKeys.CUSTOM_GENRE_ICONS, emptyMap<String, Int>())
                    .toMutableMap()
                icons[genre] = iconResId
                preferences[PreferencesKeys.CUSTOM_GENRE_ICONS] = json.encodeToString(icons)
            }
        }
    }

    val disableBlurAllOverFlow: Flow<Boolean> =
        pref { preferences ->
            preferences[PreferencesKeys.DISABLE_BLUR_ALL_OVER] ?: false
        }

    suspend fun setDisableBlurAllOver(disabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISABLE_BLUR_ALL_OVER] = disabled
        }
    }

    // ─── Collage ──────────────────────────────────────────────────────────────

    val collagePatternFlow: Flow<CollagePattern> =
        pref { CollagePattern.fromStorageKey(it[PreferencesKeys.COLLAGE_PATTERN]) }

    suspend fun setCollagePattern(pattern: CollagePattern) {
        dataStore.edit { it[PreferencesKeys.COLLAGE_PATTERN] = pattern.storageKey }
    }

    val collageAutoRotateFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.COLLAGE_AUTO_ROTATE] ?: false }

    suspend fun setCollageAutoRotate(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.COLLAGE_AUTO_ROTATE] = enabled }
    }

    // ─── Quick settings / last playlist ──────────────────────────────────────

    val lastPlaylistIdFlow: Flow<String?> =
        pref { it[PreferencesKeys.LAST_PLAYLIST_ID]?.takeIf { id -> id.isNotBlank() } }

    val lastPlaylistNameFlow: Flow<String?> =
        pref { it[PreferencesKeys.LAST_PLAYLIST_NAME] }

    suspend fun setLastPlaylist(playlistId: String, playlistName: String) {
        dataStore.edit {
            it[PreferencesKeys.LAST_PLAYLIST_ID] = playlistId
            it[PreferencesKeys.LAST_PLAYLIST_NAME] = playlistName
        }
    }

    suspend fun clearLastPlaylist() {
        dataStore.edit {
            it.remove(PreferencesKeys.LAST_PLAYLIST_ID)
            it.remove(PreferencesKeys.LAST_PLAYLIST_NAME)
        }
    }

    // ─── Developer options ────────────────────────────────────────────────────

    /**
     * Album art quality for player view.
     * Thumbnails in lists always use low resolution (256 px) for performance.
     */
    val albumArtQualityFlow: Flow<AlbumArtQuality> =
        pref { preferences ->
            preferences[PreferencesKeys.ALBUM_ART_QUALITY]
                ?.let { runCatching { AlbumArtQuality.valueOf(it) }.getOrNull() }
                ?: AlbumArtQuality.MEDIUM
        }

    suspend fun setAlbumArtQuality(quality: AlbumArtQuality) {
        dataStore.edit { it[PreferencesKeys.ALBUM_ART_QUALITY] = quality.name }
    }

    val albumArtCacheLimitMbFlow: Flow<Int> =
        pref { it[PreferencesKeys.ALBUM_ART_CACHE_LIMIT_MB] ?: DEFAULT_ALBUM_ART_CACHE_LIMIT_MB }

    suspend fun setAlbumArtCacheLimitMb(limitMb: Int) {
        dataStore.edit { it[PreferencesKeys.ALBUM_ART_CACHE_LIMIT_MB] = limitMb.coerceIn(50, 1500) }
    }

    /** Whether tapping the player sheet background closes it. Defaults to false to avoid accidental dismissal. */
    val tapBackgroundClosesPlayerFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.TAP_BACKGROUND_CLOSES_PLAYER] ?: false }

    suspend fun setTapBackgroundClosesPlayer(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.TAP_BACKGROUND_CLOSES_PLAYER] = enabled }
    }

    val hapticsEnabledFlow: Flow<Boolean> =
        pref { it[PreferencesKeys.HAPTICS_ENABLED] ?: true }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.HAPTICS_ENABLED] = enabled }
    }

    // ─── Backup / restore ─────────────────────────────────────────────────────

    val advancedPerformanceDiagnosticsSettingsFlow: Flow<AdvancedPerformanceDiagnosticsSettings> =
        pref { preferences ->
            AdvancedPerformanceDiagnosticsSettings(
                enabled = preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_ENABLED] ?: false,
                sessionStartedEpochMs =
                    preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_STARTED_AT],
                expiresAtEpochMs =
                    preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_EXPIRES_AT]
            )
        }.distinctUntilChanged()

    suspend fun setAdvancedPerformanceDiagnosticsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            if (enabled) {
                val now = System.currentTimeMillis()
                preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_ENABLED] = true
                preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_STARTED_AT] = now
                preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_EXPIRES_AT] =
                    now + AdvancedPerformanceDiagnostics.DEFAULT_SESSION_DURATION_MS
            } else {
                preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_ENABLED] = false
                preferences.remove(PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_STARTED_AT)
                preferences.remove(PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_EXPIRES_AT)
            }
        }
    }

    suspend fun disableExpiredAdvancedPerformanceDiagnostics(nowEpochMs: Long = System.currentTimeMillis()) {
        dataStore.edit { preferences ->
            val enabled = preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_ENABLED] ?: false
            val expiresAt = preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_EXPIRES_AT]
            if (enabled && (expiresAt == null || nowEpochMs >= expiresAt)) {
                preferences[PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_ENABLED] = false
                preferences.remove(PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_STARTED_AT)
                preferences.remove(PreferencesKeys.ADVANCED_PERFORMANCE_DIAGNOSTICS_EXPIRES_AT)
            }
        }
    }

    suspend fun clearPreferencesByKeys(keyNames: Set<String>) {
        if (keyNames.isEmpty()) return
        dataStore.edit { preferences ->
            preferences.asMap().keys
                .filter { key -> key.name in keyNames && !isExcludedFromBackup(key.name) }
                .forEach { key ->
                    @Suppress("UNCHECKED_CAST")
                    preferences.remove(key as Preferences.Key<Any>)
                }
        }
    }

    suspend fun clearPreferencesExceptKeys(excludedKeyNames: Set<String>) {
        dataStore.edit { preferences ->
            preferences.asMap().keys
                .filterNot { key -> key.name in excludedKeyNames || isExcludedFromBackup(key.name) }
                .forEach { key ->
                    @Suppress("UNCHECKED_CAST")
                    preferences.remove(key as Preferences.Key<Any>)
                }
        }
    }

    suspend fun exportPreferencesForBackup(): List<PreferenceBackupEntry> {
        val snapshot = dataStore.safeData.first().asMap()
        return snapshot.mapNotNull { (key, value) ->
            if (isExcludedFromBackup(key.name)) return@mapNotNull null
            when (value) {
                is String  -> PreferenceBackupEntry(key = key.name, type = "string",     stringValue = value)
                is Int     -> PreferenceBackupEntry(key = key.name, type = "int",        intValue = value)
                is Long    -> PreferenceBackupEntry(key = key.name, type = "long",       longValue = value)
                is Boolean -> PreferenceBackupEntry(key = key.name, type = "boolean",    booleanValue = value)
                is Float   -> PreferenceBackupEntry(key = key.name, type = "float",      floatValue = value)
                is Double  -> PreferenceBackupEntry(key = key.name, type = "double",     doubleValue = value)
                is Set<*>  -> PreferenceBackupEntry(
                    key = key.name, type = "string_set",
                    stringSetValue = value.filterIsInstance<String>().toSet()
                )
                else -> null
            }
        }
    }

    suspend fun importPreferencesFromBackup(
        entries: List<PreferenceBackupEntry>,
        clearExisting: Boolean = true
    ) {
        dataStore.edit { preferences ->
            if (clearExisting) {
                preferences.asMap().keys
                    .filterNot { key -> isExcludedFromBackup(key.name) }
                    .forEach { key ->
                        @Suppress("UNCHECKED_CAST")
                        preferences.remove(key as Preferences.Key<Any>)
                    }
            }
            entries.forEach { entry ->
                if (isExcludedFromBackup(entry.key)) return@forEach
                when (entry.type) {
                    "string"     -> entry.stringValue?.let { preferences[stringPreferencesKey(entry.key)] = it }
                    "int"        -> (entry.intValue ?: entry.doubleValue?.toInt() ?: entry.longValue?.toInt())
                        ?.let { preferences[intPreferencesKey(entry.key)] = it }
                    "long"       -> (entry.longValue ?: entry.doubleValue?.toLong() ?: entry.intValue?.toLong())
                        ?.let { preferences[longPreferencesKey(entry.key)] = it }
                    "boolean"    -> entry.booleanValue?.let { preferences[booleanPreferencesKey(entry.key)] = it }
                    "float"      -> (entry.floatValue ?: entry.doubleValue?.toFloat())
                        ?.let { preferences[floatPreferencesKey(entry.key)] = it }
                    "double"     -> (entry.doubleValue ?: entry.floatValue?.toDouble())
                        ?.let { preferences[androidx.datastore.preferences.core.doublePreferencesKey(entry.key)] = it }
                    "string_set" -> entry.stringSetValue?.let { preferences[stringSetPreferencesKey(entry.key)] = it }
                }
            }
        }
    }

    // ─── Companion ────────────────────────────────────────────────────────────

    companion object {
        private val STATIC_BACKUP_EXCLUDED_KEYS = buildSet {
            add("initial_setup_done")
            add("backup_history_json")
            add("active_offline_model_path")
            add("active_offline_model_name")
            add("active_offline_model_id")
            com.theveloper.pixelplay.data.ai.provider.AiProvider.entries.forEach { provider ->
                add("${provider.name.lowercase()}_api_key")
            }
        }

        private val SENSITIVE_BACKUP_SUFFIXES = listOf(
            "_api_key",
            "_secret",
            "_token",
            "_password",
            "_cookie"
        )

        /**
         * Returns `true` for keys that must never be exported, overwritten, or cleared by `.pxpl`
         * backup/restore operations (credentials, API keys, local device paths, and internal state).
         */
        fun isExcludedFromBackup(keyName: String): Boolean {
            val normalized = keyName.trim().lowercase()
            if (normalized in STATIC_BACKUP_EXCLUDED_KEYS) return true
            if (normalized.startsWith("active_offline_model_")) return true
            return SENSITIVE_BACKUP_SUFFIXES.any { suffix -> normalized.endsWith(suffix) }
        }

        /** Default character delimiters for splitting multi-artist tags. */
        val DEFAULT_ARTIST_DELIMITERS = listOf(";")

        private val LEGACY_DEFAULT_ARTIST_DELIMITERS = listOf("/", ";", ",", "+", "&")

        /** Default word-based delimiters matched case-insensitively with whitespace boundaries. */
        val DEFAULT_ARTIST_WORD_DELIMITERS = listOf(
            "featuring", "feat.", "feat", "ft.", "ft",
            "vs.", "vs", "versus", "with", "prod.", "prod"
        )

        const val DEFAULT_ALBUM_ART_CACHE_LIMIT_MB = 200
    }

    // ─── Private utilities ────────────────────────────────────────────────────

    private fun defaultLyricsProviderConfigs(): List<LyricsProviderConfig> =
        LyricsProviderType.DEFAULT_ORDER.map { LyricsProviderConfig(it, enabled = true) }

    private fun decodeLyricsProviderChain(raw: String?): List<LyricsProviderConfig> {
        if (raw.isNullOrBlank()) return defaultLyricsProviderConfigs()
        val seen = mutableSetOf<LyricsProviderType>()
        val parsed = mutableListOf<LyricsProviderConfig>()
        raw.split(",").forEach { token ->
            val parts = token.split(":")
            val id = parts.getOrNull(0)?.trim().orEmpty()
            val enabled = parts.getOrNull(1)?.trim() != "0"
            val type = LyricsProviderType.fromId(id) ?: return@forEach
            if (seen.add(type)) {
                parsed += LyricsProviderConfig(type, enabled)
            }
        }
        LyricsProviderType.DEFAULT_ORDER.forEach { type ->
            if (seen.add(type)) {
                parsed += LyricsProviderConfig(type, enabled = true)
            }
        }
        if (parsed.none { it.enabled } && parsed.isNotEmpty()) {
            parsed[0] = parsed[0].copy(enabled = true)
        }
        return parsed
    }

    private fun normalizeLegacyDefaultArtistDelimiters(delimiters: List<String>): List<String> =
        if (delimiters == LEGACY_DEFAULT_ARTIST_DELIMITERS) DEFAULT_ARTIST_DELIMITERS else delimiters

    /** Increments [value] by 1, wrapping back to 0 on overflow. */
    private fun incrementWrapped(value: Int?) =
        if (value == null || value == Int.MAX_VALUE) 0 else value + 1
}
