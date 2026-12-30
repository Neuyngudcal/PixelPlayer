package com.theveloper.pixelplay.presentation.screens.settings

import android.os.Parcelable
import androidx.annotation.StringRes
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.model.SettingsCategory
import com.theveloper.pixelplay.presentation.navigation.Screen
import kotlinx.parcelize.Parcelize
import java.text.Normalizer
import java.util.Locale

/**
 * Typed detail-pane destinations hosted inside [SettingsAdaptiveScreen]'s [ListDetailPaneScaffold].
 */
@Parcelize
sealed interface SettingsDetailDestination : Parcelable {
    val parentCategory: SettingsCategory
    val isSubDestination: Boolean

    @Parcelize
    data class Category(val categoryId: String) : SettingsDetailDestination {
        override val parentCategory: SettingsCategory
            get() = SettingsCategory.fromId(categoryId) ?: SettingsCategory.PLAYER
        override val isSubDestination: Boolean get() = false
    }

    @Parcelize
    data object Equalizer : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.PLAYBACK
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object DeviceCapabilities : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.DEVELOPER
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object About : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.ABOUT
        override val isSubDestination: Boolean get() = false
    }

    @Parcelize
    data object PaletteStyle : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.PLAYER
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object NavBarCornerRadius : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.BEHAVIOR
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object ArtistSettings : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.LIBRARY
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object DelimiterConfig : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.LIBRARY
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object WordDelimiterConfig : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.LIBRARY
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object OfflineModelHub : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.AI_INTEGRATION
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object Experimental : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.DEVELOPER
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object OpenSourceLicenses : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.ABOUT
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data object GoogleSync : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = SettingsCategory.BACKUP_RESTORE
        override val isSubDestination: Boolean get() = true
    }

    @Parcelize
    data class Feature(val feature: SettingsFeature) : SettingsDetailDestination {
        override val parentCategory: SettingsCategory get() = feature.category
        override val isSubDestination: Boolean get() = true
    }

    companion object {
        fun forCategory(category: SettingsCategory): SettingsDetailDestination = when (category) {
            SettingsCategory.ABOUT -> About
            else -> Category(category.id)
        }
    }
}

/** Route of the same page as a screen of its own, for when it is not shown inside the settings pane. */
fun SettingsDetailDestination.toRoute(): String = when (this) {
    is SettingsDetailDestination.Category -> Screen.SettingsCategory.createRoute(categoryId)
    is SettingsDetailDestination.Feature -> Screen.SettingsFeature.createRoute(feature.id)
    SettingsDetailDestination.Equalizer -> Screen.Equalizer.route
    SettingsDetailDestination.DeviceCapabilities -> Screen.DeviceCapabilities.route
    SettingsDetailDestination.About -> Screen.About.route
    SettingsDetailDestination.PaletteStyle -> Screen.PaletteStyle.route
    SettingsDetailDestination.NavBarCornerRadius -> Screen.NavBarCrRad.route
    SettingsDetailDestination.ArtistSettings -> Screen.ArtistSettings.route
    SettingsDetailDestination.DelimiterConfig -> Screen.DelimiterConfig.route
    SettingsDetailDestination.WordDelimiterConfig -> Screen.WordDelimiterConfig.route
    SettingsDetailDestination.OfflineModelHub -> Screen.OfflineModelHub.route
    SettingsDetailDestination.Experimental -> Screen.Experimental.route
    SettingsDetailDestination.OpenSourceLicenses -> Screen.OpenSourceLicenses.route
    SettingsDetailDestination.GoogleSync -> Screen.GoogleSync.route
}

data class SettingsSearchEntry(
    val id: String,
    val category: SettingsCategory,
    val destination: SettingsDetailDestination,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val keywords: List<String> = emptyList()
)

object SettingsSearchIndex {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

    // The second line of a row names the page it is on; pages themselves show their summary.
    val entries: List<SettingsSearchEntry> = listOf(
        // Player
        SettingsSearchEntry(
            id = "cat_player",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_category_player_title,
            subtitleRes = R.string.settings_category_player_subtitle,
            keywords = listOf("player", "now playing", "trinh phat", "dang phat")
        ),
        SettingsSearchEntry(
            id = "player_theme",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_player_theme_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf("player", "theme", "color", "album art", "dynamic", "mau sac")
        ),
        SettingsSearchEntry(
            id = "player_button_style",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_player_button_style_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf(
                "lyrics", "player", "button", "color", "style", "solid", "transparent", "black", "nut",
                "kieu mau", "trong suot", "den"
            )
        ),
        SettingsSearchEntry(
            id = "playback_button_colors",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_playback_button_colors_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf(
                "play", "pause", "next", "previous", "button", "color", "nut phat", "chuyen bai",
                "nhieu mau"
            )
        ),
        SettingsSearchEntry(
            id = "palette_style",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.PaletteStyle,
            titleRes = R.string.settings_palette_style_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf(
                "palette", "color", "dynamic", "material you", "contrast", "expressive", "vibrant", "tonal",
                "monochrome", "bang mau", "tuong phan", "mau dong"
            )
        ),
        SettingsSearchEntry(
            id = "carousel_style",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_carousel_style_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf("carousel", "album art", "cover", "bang chuyen", "anh bia")
        ),
        SettingsSearchEntry(
            id = "player_file_info",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_show_player_file_info_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf("file info", "bitrate", "codec", "sample rate", "thong so", "tep")
        ),
        SettingsSearchEntry(
            id = "persistent_shuffle",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_persistent_shuffle_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf("shuffle", "queue", "random", "tron bai", "hang doi")
        ),
        SettingsSearchEntry(
            id = "queue_history",
            category = SettingsCategory.PLAYER,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYER.id),
            titleRes = R.string.settings_show_queue_history_title,
            subtitleRes = R.string.settings_category_player_title,
            keywords = listOf("queue", "history", "lich su", "hang doi")
        ),

        // Lyrics
        SettingsSearchEntry(
            id = "cat_lyrics",
            category = SettingsCategory.LYRICS,
            destination = SettingsDetailDestination.Category(SettingsCategory.LYRICS.id),
            titleRes = R.string.settings_category_lyrics_title,
            subtitleRes = R.string.settings_category_lyrics_subtitle,
            keywords = listOf("lyrics", "loi bai hat")
        ),
        SettingsSearchEntry(
            id = "immersive_lyrics",
            category = SettingsCategory.LYRICS,
            destination = SettingsDetailDestination.Feature(SettingsFeature.IMMERSIVE_LYRICS),
            titleRes = R.string.settings_immersive_lyrics_title,
            subtitleRes = R.string.settings_category_lyrics_title,
            keywords = listOf("immersive", "full screen", "auto hide", "delay", "toan man hinh", "tu an")
        ),
        SettingsSearchEntry(
            id = "lyrics_source",
            category = SettingsCategory.LYRICS,
            destination = SettingsDetailDestination.Category(SettingsCategory.LYRICS.id),
            titleRes = R.string.settings_lyrics_source_priority_title,
            subtitleRes = R.string.settings_category_lyrics_title,
            keywords = listOf("source", "online", "embedded", "local", "lrc", "nguon", "truc tuyen")
        ),
        SettingsSearchEntry(
            id = "auto_scan_lrc",
            category = SettingsCategory.LYRICS,
            destination = SettingsDetailDestination.Category(SettingsCategory.LYRICS.id),
            titleRes = R.string.settings_auto_scan_lrc_title,
            subtitleRes = R.string.settings_category_lyrics_title,
            keywords = listOf("lrc", "scan", "quet", "tep")
        ),
        SettingsSearchEntry(
            id = "reset_lyrics",
            category = SettingsCategory.LYRICS,
            destination = SettingsDetailDestination.Category(SettingsCategory.LYRICS.id),
            titleRes = R.string.settings_reset_imported_lyrics_title,
            subtitleRes = R.string.settings_category_lyrics_title,
            keywords = listOf("reset", "clear", "imported", "dat lai", "xoa")
        ),

        // Playback
        SettingsSearchEntry(
            id = "cat_playback",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYBACK.id),
            titleRes = R.string.settings_category_playback_title,
            subtitleRes = R.string.settings_category_playback_subtitle,
            keywords = listOf("playback", "sound", "audio", "phat nhac", "am thanh", "am luong")
        ),
        SettingsSearchEntry(
            id = "equalizer",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Equalizer,
            titleRes = R.string.settings_category_equalizer_title,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf(
                "equalizer", "eq", "bass", "treble", "virtualizer", "loudness", "preset", "am thanh",
                "bo chinh am"
            )
        ),
        SettingsSearchEntry(
            id = "crossfade",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Feature(SettingsFeature.CROSSFADE),
            titleRes = R.string.settings_crossfade_title,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf("crossfade", "gapless", "fade", "transition", "chuyen bai", "hoa am")
        ),
        SettingsSearchEntry(
            id = "volume_leveling",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Feature(SettingsFeature.VOLUME_LEVELING),
            titleRes = R.string.settings_replaygain_section,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf(
                "replaygain", "volume", "normalize", "loudness", "gain", "album", "track",
                "can bang am luong"
            )
        ),
        SettingsSearchEntry(
            id = "playback_hifi_mode",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYBACK.id),
            titleRes = R.string.settings_hifi_mode_title,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf(
                "hifi", "hi-fi", "hires", "hi-res", "float", "pcm", "16bit", "32bit", "1000", "lossless",
                "flac", "audio"
            )
        ),
        SettingsSearchEntry(
            id = "headphones_resume",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYBACK.id),
            titleRes = R.string.settings_headphones_resume_title,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf("headphones", "headset", "bluetooth", "resume", "tai nghe")
        ),
        SettingsSearchEntry(
            id = "cast_autoplay",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYBACK.id),
            titleRes = R.string.settings_cast_autoplay_title,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf("cast", "chromecast", "tv", "autoplay", "tu phat")
        ),
        SettingsSearchEntry(
            id = "volume_pause_zero",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYBACK.id),
            titleRes = R.string.settings_pause_on_volume_zero,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf("volume", "zero", "mute", "pause", "am luong", "tam dung")
        ),
        SettingsSearchEntry(
            id = "keep_playing",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYBACK.id),
            titleRes = R.string.settings_keep_playing_title,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf("background", "close", "recents", "phat nen", "vuot dong")
        ),
        SettingsSearchEntry(
            id = "battery",
            category = SettingsCategory.PLAYBACK,
            destination = SettingsDetailDestination.Category(SettingsCategory.PLAYBACK.id),
            titleRes = R.string.settings_battery_optimization_title,
            subtitleRes = R.string.settings_category_playback_title,
            keywords = listOf("battery", "background", "optimization", "pin", "chay nen")
        ),

        // Appearance
        SettingsSearchEntry(
            id = "cat_appearance",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_category_appearance_title,
            subtitleRes = R.string.settings_category_appearance_subtitle,
            keywords = listOf(
                "appearance", "theme", "dark", "light", "color", "giao dien", "mau sac", "toi", "sang"
            )
        ),
        SettingsSearchEntry(
            id = "app_theme",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_app_theme_title,
            subtitleRes = R.string.settings_category_appearance_title,
            keywords = listOf("theme", "dark", "light", "system", "sang", "toi", "chu de")
        ),
        SettingsSearchEntry(
            id = "app_language",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_app_language_title,
            subtitleRes = R.string.settings_category_appearance_title,
            keywords = listOf("language", "locale", "ngon ngu", "tieng viet", "english")
        ),
        SettingsSearchEntry(
            id = "smooth_corners",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_smooth_corners_title,
            subtitleRes = R.string.settings_category_appearance_title,
            keywords = listOf("corner", "smooth", "rounded", "bo goc", "hieu ung")
        ),
        SettingsSearchEntry(
            id = "blur",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_blur_effects_title,
            subtitleRes = R.string.settings_category_appearance_title,
            keywords = listOf("blur", "transparency", "performance", "lam mo", "hieu ung")
        ),
        SettingsSearchEntry(
            id = "scrollbar",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_show_scrollbar_title,
            subtitleRes = R.string.settings_category_appearance_title,
            keywords = listOf("scrollbar", "scroll", "thanh cuon")
        ),
        SettingsSearchEntry(
            id = "collage_pattern",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_collage_pattern_title,
            subtitleRes = R.string.settings_category_appearance_title,
            keywords = listOf("collage", "home", "pattern", "your mix", "trang chu", "ghep anh")
        ),
        SettingsSearchEntry(
            id = "collage_rotate",
            category = SettingsCategory.APPEARANCE,
            destination = SettingsDetailDestination.Category(SettingsCategory.APPEARANCE.id),
            titleRes = R.string.settings_auto_rotate_patterns_title,
            subtitleRes = R.string.settings_category_appearance_title,
            keywords = listOf("collage", "rotate", "home", "tu xoay", "ghep anh")
        ),

        // Behavior
        SettingsSearchEntry(
            id = "cat_behavior",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_category_behavior_title,
            subtitleRes = R.string.settings_category_behavior_subtitle,
            keywords = listOf("behavior", "navigation", "gesture", "hanh vi", "cu chi", "dieu huong")
        ),
        SettingsSearchEntry(
            id = "default_tab",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_default_tab_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("launch", "start", "home", "tab", "the mo mac dinh", "khoi dong")
        ),
        SettingsSearchEntry(
            id = "library_navigation",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_library_navigation_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("library", "tab", "pill", "thu vien")
        ),
        SettingsSearchEntry(
            id = "navbar_style",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_navbar_style_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("navbar", "navigation bar", "full width", "thanh dieu huong")
        ),
        SettingsSearchEntry(
            id = "nav_bar_radius",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.NavBarCornerRadius,
            titleRes = R.string.settings_navbar_corner_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("navbar", "corner", "radius", "smooth", "bo goc", "thanh dieu huong")
        ),
        SettingsSearchEntry(
            id = "navbar_compact",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_compact_mode_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("navbar", "compact", "icons", "gon", "thanh dieu huong")
        ),
        SettingsSearchEntry(
            id = "folder_back",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_folder_back_gesture_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("back", "gesture", "folder", "quay lai", "thu muc")
        ),
        SettingsSearchEntry(
            id = "tap_background",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_tap_bg_closes_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("tap", "background", "close", "player", "cham", "dong trinh phat")
        ),
        SettingsSearchEntry(
            id = "haptics",
            category = SettingsCategory.BEHAVIOR,
            destination = SettingsDetailDestination.Category(SettingsCategory.BEHAVIOR.id),
            titleRes = R.string.settings_haptic_feedback_title,
            subtitleRes = R.string.settings_category_behavior_title,
            keywords = listOf("haptic", "vibration", "rung")
        ),

        // Library
        SettingsSearchEntry(
            id = "cat_library",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id),
            titleRes = R.string.settings_category_music_management_title,
            subtitleRes = R.string.settings_category_music_management_subtitle,
            keywords = listOf("library", "music", "folder", "scan", "sync", "thu vien", "nhac", "quet")
        ),
        SettingsSearchEntry(
            id = "refresh_library",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id),
            titleRes = R.string.settings_refresh_library_title,
            subtitleRes = R.string.settings_category_music_management_title,
            keywords = listOf("rescan", "refresh", "scan", "lam moi", "quet lai")
        ),
        SettingsSearchEntry(
            id = "excluded_dirs",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id),
            titleRes = R.string.settings_excluded_directories_title,
            subtitleRes = R.string.settings_category_music_management_title,
            keywords = listOf("folder", "directory", "exclude", "hide", "blacklist", "thu muc", "loai tru")
        ),
        SettingsSearchEntry(
            id = "artists",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.ArtistSettings,
            titleRes = R.string.settings_artists_title,
            subtitleRes = R.string.settings_category_music_management_title,
            keywords = listOf("artist", "delimiter", "split", "multi artist", "nghe si", "tach")
        ),
        SettingsSearchEntry(
            id = "min_duration",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id),
            titleRes = R.string.settings_min_song_duration,
            subtitleRes = R.string.settings_category_music_management_title,
            keywords = listOf("duration", "filter", "short", "ringtone", "thoi luong", "loc")
        ),
        SettingsSearchEntry(
            id = "min_tracks",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id),
            titleRes = R.string.settings_min_tracks_per_album,
            subtitleRes = R.string.settings_category_music_management_title,
            keywords = listOf("album", "tracks", "filter", "so bai", "loc")
        ),
        SettingsSearchEntry(
            id = "album_art_cache",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id),
            titleRes = R.string.settings_album_art_cache_limit,
            subtitleRes = R.string.settings_category_music_management_title,
            keywords = listOf("cache", "storage", "album art", "bo nho", "anh bia")
        ),
        SettingsSearchEntry(
            id = "rebuild_database",
            category = SettingsCategory.LIBRARY,
            destination = SettingsDetailDestination.Category(SettingsCategory.LIBRARY.id),
            titleRes = R.string.settings_action_rebuild_database,
            subtitleRes = R.string.settings_category_music_management_title,
            keywords = listOf("rebuild", "database", "reset", "co so du lieu", "xay dung lai")
        ),

        // Ai integration
        SettingsSearchEntry(
            id = "cat_ai_integration",
            category = SettingsCategory.AI_INTEGRATION,
            destination = SettingsDetailDestination.Category(SettingsCategory.AI_INTEGRATION.id),
            titleRes = R.string.settings_category_ai_title,
            subtitleRes = R.string.settings_category_ai_subtitle,
            keywords = listOf(
                "ai", "gemini", "openai", "api key", "model", "playlist", "llm", "tri tue nhan tao",
                "mo hinh"
            )
        ),
        SettingsSearchEntry(
            id = "offline_model_hub",
            category = SettingsCategory.AI_INTEGRATION,
            destination = SettingsDetailDestination.OfflineModelHub,
            titleRes = R.string.settings_on_device_ai_hub_title,
            subtitleRes = R.string.settings_category_ai_title,
            keywords = listOf("offline", "on device", "gguf", "local model", "aicore", "mo hinh offline")
        ),
        SettingsSearchEntry(
            id = "ai_prompt",
            category = SettingsCategory.AI_INTEGRATION,
            destination = SettingsDetailDestination.Feature(SettingsFeature.AI_PROMPT),
            titleRes = R.string.settings_ai_prompt_page_title,
            subtitleRes = R.string.settings_category_ai_title,
            keywords = listOf(
                "prompt", "temperature", "top p", "top k", "tokens", "penalty", "cau lenh", "tham so"
            )
        ),
        SettingsSearchEntry(
            id = "ai_song_data",
            category = SettingsCategory.AI_INTEGRATION,
            destination = SettingsDetailDestination.Feature(SettingsFeature.AI_SONG_DATA),
            titleRes = R.string.settings_ai_song_data_section,
            subtitleRes = R.string.settings_category_ai_title,
            keywords = listOf("safe token", "sample size", "digest", "privacy", "du lieu", "kich thuoc mau")
        ),
        SettingsSearchEntry(
            id = "ai_usage",
            category = SettingsCategory.AI_INTEGRATION,
            destination = SettingsDetailDestination.Feature(SettingsFeature.AI_USAGE),
            titleRes = R.string.settings_ai_usage_report_section,
            subtitleRes = R.string.settings_category_ai_title,
            keywords = listOf("usage", "tokens", "log", "cost", "muc dung", "nhat ky")
        ),

        // Backup restore
        SettingsSearchEntry(
            id = "cat_backup_restore",
            category = SettingsCategory.BACKUP_RESTORE,
            destination = SettingsDetailDestination.Category(SettingsCategory.BACKUP_RESTORE.id),
            titleRes = R.string.settings_category_backup_title,
            subtitleRes = R.string.settings_category_backup_subtitle,
            keywords = listOf("backup", "restore", "sao luu", "khoi phuc")
        ),
        SettingsSearchEntry(
            id = "google_settings_sync",
            category = SettingsCategory.BACKUP_RESTORE,
            destination = SettingsDetailDestination.GoogleSync,
            titleRes = R.string.settings_google_sync_title,
            subtitleRes = R.string.settings_category_backup_title,
            keywords = listOf("google", "account", "sign in", "sync", "drive", "dang nhap", "dong bo", "tai khoan")
        ),
        SettingsSearchEntry(
            id = "export_backup",
            category = SettingsCategory.BACKUP_RESTORE,
            destination = SettingsDetailDestination.Category(SettingsCategory.BACKUP_RESTORE.id),
            titleRes = R.string.settings_export_backup_title,
            subtitleRes = R.string.settings_category_backup_title,
            keywords = listOf("backup", "export", "pxpl", "sao luu", "xuat")
        ),
        SettingsSearchEntry(
            id = "import_backup",
            category = SettingsCategory.BACKUP_RESTORE,
            destination = SettingsDetailDestination.Category(SettingsCategory.BACKUP_RESTORE.id),
            titleRes = R.string.settings_import_backup_title,
            subtitleRes = R.string.settings_category_backup_title,
            keywords = listOf("backup", "restore", "import", "pxpl", "khoi phuc", "nhap")
        ),

        // Developer
        SettingsSearchEntry(
            id = "cat_developer",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Category(SettingsCategory.DEVELOPER.id),
            titleRes = R.string.settings_category_developer_title,
            subtitleRes = R.string.settings_category_developer_subtitle,
            keywords = listOf("advanced", "developer", "debug", "nang cao", "nha phat trien")
        ),
        SettingsSearchEntry(
            id = "device_capabilities",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.DeviceCapabilities,
            titleRes = R.string.settings_category_device_capabilities_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf(
                "device", "capabilities", "audio", "decoder", "flac", "hifi", "sample rate", "storage",
                "thiet bi"
            )
        ),
        SettingsSearchEntry(
            id = "experimental",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Experimental,
            titleRes = R.string.settings_exp_screen_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf("experimental", "blur", "lyrics", "animation", "album art resolution", "thu nghiem")
        ),
        SettingsSearchEntry(
            id = "daily_mix",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Category(SettingsCategory.DEVELOPER.id),
            titleRes = R.string.settings_force_daily_mix_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf("daily mix", "regenerate", "tao lai")
        ),
        SettingsSearchEntry(
            id = "stats",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Category(SettingsCategory.DEVELOPER.id),
            titleRes = R.string.settings_force_stats_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf("stats", "statistics", "regenerate", "thong ke", "tinh lai")
        ),
        SettingsSearchEntry(
            id = "palette_all",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Category(SettingsCategory.DEVELOPER.id),
            titleRes = R.string.settings_force_palette_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf("palette", "cache", "regenerate", "bang mau", "tao lai")
        ),
        SettingsSearchEntry(
            id = "palette_song",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Category(SettingsCategory.DEVELOPER.id),
            titleRes = R.string.settings_force_palette_song_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf("palette", "song", "regenerate", "bang mau", "bai hat")
        ),
        SettingsSearchEntry(
            id = "test_setup",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Category(SettingsCategory.DEVELOPER.id),
            titleRes = R.string.settings_test_setup_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf("setup", "welcome", "onboarding", "chao mung")
        ),
        SettingsSearchEntry(
            id = "test_crash",
            category = SettingsCategory.DEVELOPER,
            destination = SettingsDetailDestination.Category(SettingsCategory.DEVELOPER.id),
            titleRes = R.string.settings_trigger_crash_title,
            subtitleRes = R.string.settings_category_developer_title,
            keywords = listOf("crash", "diagnostics", "test", "loi", "chan doan")
        ),

        // About
        SettingsSearchEntry(
            id = "cat_about",
            category = SettingsCategory.ABOUT,
            destination = SettingsDetailDestination.About,
            titleRes = R.string.settings_category_about_title,
            subtitleRes = R.string.settings_category_about_subtitle,
            keywords = listOf("about", "version", "github", "telegram", "contributors", "gioi thieu", "phien ban")
        ),
        SettingsSearchEntry(
            id = "open_source_licenses",
            category = SettingsCategory.ABOUT,
            destination = SettingsDetailDestination.OpenSourceLicenses,
            titleRes = R.string.about_open_source_licenses,
            subtitleRes = R.string.settings_category_about_title,
            keywords = listOf("license", "open source", "notice", "mit", "giay phep", "ma nguon mo")
        )
    )

    fun normalizeForSearch(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
            .replace('đ', 'd')
            .replace('Đ', 'd')
            .lowercase(Locale.ROOT)
    }

    fun search(
        query: String,
        sourceEntries: List<SettingsSearchEntry> = entries,
        titleProvider: (Int) -> String,
        subtitleProvider: (Int) -> String
    ): List<SettingsSearchEntry> {
        val normalizedQuery = normalizeForSearch(query)
        if (normalizedQuery.isEmpty()) return emptyList()
        val queryTokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (queryTokens.isEmpty()) return emptyList()

        return sourceEntries.mapNotNull { entry ->
            val titleNorm = normalizeForSearch(titleProvider(entry.titleRes))
            val subtitleNorm = normalizeForSearch(subtitleProvider(entry.subtitleRes))
            val keywordsNorm = entry.keywords.map { normalizeForSearch(it) }
            val searchableBlob = buildString {
                append(titleNorm)
                append(' ')
                append(subtitleNorm)
                for (kw in keywordsNorm) {
                    append(' ')
                    append(kw)
                }
            }
            if (queryTokens.all { token -> searchableBlob.contains(token) }) {
                val score = when {
                    titleNorm.startsWith(normalizedQuery) -> 0
                    titleNorm.contains(normalizedQuery) -> 1
                    keywordsNorm.any { it.startsWith(normalizedQuery) } -> 2
                    else -> 3
                }
                entry to score
            } else {
                null
            }
        }
            .sortedBy { it.second }
            .map { it.first }
    }
}
