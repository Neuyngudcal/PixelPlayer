package com.theveloper.pixelplay.presentation.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.ai.provider.AiProvider
import com.theveloper.pixelplay.data.model.LyricsSourcePreference
import com.theveloper.pixelplay.data.preferences.AppLanguage
import com.theveloper.pixelplay.data.preferences.AppThemeMode
import com.theveloper.pixelplay.data.preferences.CarouselStyle
import com.theveloper.pixelplay.data.preferences.CollagePattern
import com.theveloper.pixelplay.data.preferences.LaunchTab
import com.theveloper.pixelplay.data.preferences.LibraryNavigationMode
import com.theveloper.pixelplay.data.preferences.NavBarStyle
import com.theveloper.pixelplay.data.preferences.PlayerButtonStyle
import com.theveloper.pixelplay.data.preferences.ThemePreference
import com.theveloper.pixelplay.presentation.screens.AiApiKeyItem
import com.theveloper.pixelplay.presentation.screens.PrimarySwitchItem
import com.theveloper.pixelplay.presentation.screens.SearchableModelSelector
import com.theveloper.pixelplay.presentation.screens.SettingsFooter
import com.theveloper.pixelplay.presentation.screens.SettingsItem
import com.theveloper.pixelplay.presentation.screens.SettingsSubsection
import com.theveloper.pixelplay.presentation.screens.SliderSettingsItem
import com.theveloper.pixelplay.presentation.screens.SwitchSettingItem
import com.theveloper.pixelplay.presentation.screens.ThemeSelectorItem
import com.theveloper.pixelplay.presentation.screens.albumArtPaletteStyleLabel
import com.theveloper.pixelplay.presentation.viewmodel.SettingsUiState
import com.theveloper.pixelplay.presentation.viewmodel.SettingsViewModel
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import java.util.Locale

// Pages of the settings menu, arranged like the Android 17 Settings app: titles only, the current
// value as the second line, and explanations inside the option sheet or at the end of the page.

@Composable
internal fun PlayerSettingsPage(
    uiState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    onOpen: (SettingsDetailDestination) -> Unit
) {
    SettingsSubsection {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_player_theme_title),
            description = stringResource(R.string.settings_player_theme_subtitle),
            options = mapOf(
                ThemePreference.ALBUM_ART to stringResource(R.string.settings_player_theme_album_art),
                ThemePreference.DYNAMIC to stringResource(R.string.settings_player_theme_dynamic)
            ),
            selectedKey = uiState.playerThemePreference,
            onSelectionChanged = settingsViewModel::setPlayerThemePreference
        )
        ThemeSelectorItem(
            label = stringResource(R.string.settings_player_button_style_title),
            description = stringResource(R.string.settings_player_button_style_subtitle),
            options = mapOf(
                PlayerButtonStyle.BLENDED to stringResource(R.string.settings_player_button_style_blended),
                PlayerButtonStyle.SOLID to stringResource(R.string.settings_player_button_style_solid)
            ),
            selectedKey = uiState.playerButtonStyle,
            onSelectionChanged = settingsViewModel::setPlayerButtonStyle
        )
        ThemeSelectorItem(
            label = stringResource(R.string.settings_playback_button_colors_title),
            description = stringResource(R.string.settings_playback_button_colors_subtitle),
            options = mapOf(
                "false" to stringResource(R.string.settings_playback_button_colors_same),
                "true" to stringResource(R.string.settings_playback_button_colors_multi)
            ),
            selectedKey = uiState.multicolorPlaybackButtons.toString(),
            onSelectionChanged = { settingsViewModel.setMulticolorPlaybackButtons(it.toBoolean()) }
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_album_art_section)) {
        SettingsItem(
            title = stringResource(R.string.settings_album_art_palette_title),
            subtitle = albumArtPaletteStyleLabel(uiState.albumArtPaletteStyle),
            onClick = { onOpen(SettingsDetailDestination.PaletteStyle) }
        )
        ThemeSelectorItem(
            label = stringResource(R.string.settings_carousel_style_title),
            description = stringResource(R.string.settings_carousel_style_subtitle),
            options = mapOf(
                CarouselStyle.NO_PEEK to stringResource(R.string.settings_carousel_no_peek),
                CarouselStyle.ONE_PEEK to stringResource(R.string.settings_carousel_one_peek)
            ),
            selectedKey = uiState.carouselStyle,
            onSelectionChanged = settingsViewModel::setCarouselStyle
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_show_player_file_info_title),
            checked = uiState.showPlayerFileInfo,
            onCheckedChange = settingsViewModel::setShowPlayerFileInfo
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_queue_section)) {
        SwitchSettingItem(
            title = stringResource(R.string.settings_persistent_shuffle_title),
            checked = uiState.persistentShuffleEnabled,
            onCheckedChange = settingsViewModel::setPersistentShuffleEnabled
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_show_queue_history_title),
            checked = uiState.showQueueHistory,
            onCheckedChange = settingsViewModel::setShowQueueHistory
        )
    }
}

@Composable
internal fun LyricsSettingsPage(
    uiState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    onOpen: (SettingsDetailDestination) -> Unit,
    onResetImportedLyrics: () -> Unit
) {
    SettingsSubsection {
        PrimarySwitchItem(
            title = stringResource(R.string.settings_immersive_lyrics_title),
            checked = uiState.immersiveLyricsEnabled,
            onCheckedChange = settingsViewModel::setImmersiveLyricsEnabled,
            onClick = { onOpen(SettingsDetailDestination.Feature(SettingsFeature.IMMERSIVE_LYRICS)) }
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_lyrics_source_section)) {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_lyrics_source_priority_title),
            description = stringResource(R.string.settings_lyrics_source_priority_subtitle),
            options = mapOf(
                LyricsSourcePreference.EMBEDDED_FIRST.name to stringResource(R.string.settings_lyrics_embedded_first),
                LyricsSourcePreference.API_FIRST.name to stringResource(R.string.settings_lyrics_online_first),
                LyricsSourcePreference.LOCAL_FIRST.name to stringResource(R.string.settings_lyrics_local_first)
            ),
            selectedKey = uiState.lyricsSourcePreference.name,
            onSelectionChanged = {
                settingsViewModel.setLyricsSourcePreference(LyricsSourcePreference.fromName(it))
            }
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_auto_scan_lrc_title),
            checked = uiState.autoScanLrcFiles,
            onCheckedChange = settingsViewModel::setAutoScanLrcFiles
        )
    }
    SettingsSubsection {
        SettingsItem(
            title = stringResource(R.string.settings_reset_imported_lyrics_title),
            onClick = onResetImportedLyrics
        )
    }
}

@Composable
internal fun PlaybackSettingsPage(
    uiState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    onOpen: (SettingsDetailDestination) -> Unit
) {
    SettingsSubsection {
        SettingsItem(
            title = stringResource(R.string.settings_category_equalizer_title),
            onClick = { onOpen(SettingsDetailDestination.Equalizer) }
        )
        PrimarySwitchItem(
            title = stringResource(R.string.settings_crossfade_title),
            subtitle = crossfadeDurationText(uiState.crossfadeDuration).takeIf { uiState.isCrossfadeEnabled },
            checked = uiState.isCrossfadeEnabled,
            onCheckedChange = settingsViewModel::setCrossfadeEnabled,
            onClick = { onOpen(SettingsDetailDestination.Feature(SettingsFeature.CROSSFADE)) }
        )
        PrimarySwitchItem(
            title = stringResource(R.string.settings_replaygain_section),
            subtitle = stringResource(
                if (uiState.replayGainUseAlbumGain) {
                    R.string.settings_gain_mode_album
                } else {
                    R.string.settings_gain_mode_track
                }
            ).takeIf { uiState.replayGainEnabled },
            checked = uiState.replayGainEnabled,
            onCheckedChange = settingsViewModel::setReplayGainEnabled,
            onClick = { onOpen(SettingsDetailDestination.Feature(SettingsFeature.VOLUME_LEVELING)) }
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_hifi_mode_title),
            subtitle = stringResource(
                if (uiState.hiFiModeDeviceSupported) {
                    R.string.settings_hifi_mode_summary
                } else {
                    R.string.settings_hifi_mode_unsupported_subtitle
                }
            ),
            checked = uiState.hiFiModeEnabled,
            onCheckedChange = settingsViewModel::setHiFiModeEnabled,
            enabled = uiState.hiFiModeDeviceSupported
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_auto_play_pause_section)) {
        SwitchSettingItem(
            title = stringResource(R.string.settings_headphones_resume_title),
            checked = uiState.resumeOnHeadsetReconnect,
            onCheckedChange = settingsViewModel::setResumeOnHeadsetReconnect
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_cast_autoplay_title),
            checked = !uiState.disableCastAutoplay,
            onCheckedChange = { settingsViewModel.setDisableCastAutoplay(!it) }
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_pause_on_volume_zero),
            checked = uiState.pauseOnVolumeZero,
            onCheckedChange = settingsViewModel::setPauseOnVolumeZero
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_background_playback_section)) {
        SwitchSettingItem(
            title = stringResource(R.string.settings_keep_playing_title),
            checked = uiState.keepPlayingInBackground,
            onCheckedChange = settingsViewModel::setKeepPlayingInBackground
        )
        BatteryOptimizationItem()
    }
}

@Composable
private fun BatteryOptimizationItem() {
    val context = LocalContext.current
    val alreadyDisabledMessage = stringResource(R.string.settings_toast_battery_already_disabled)
    val unavailableMessage = stringResource(R.string.settings_toast_battery_settings_unavailable)
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    }
    fun isUnrestricted() = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    // The answer is given in a system dialog, so read it again when the app comes back.
    var unrestricted by remember { mutableStateOf(isUnrestricted()) }
    LifecycleResumeEffect(Unit) {
        unrestricted = isUnrestricted()
        onPauseOrDispose {}
    }

    SettingsItem(
        title = stringResource(R.string.settings_battery_optimization_title),
        subtitle = stringResource(
            if (unrestricted) R.string.settings_battery_unrestricted else R.string.settings_battery_restricted
        ),
        onClick = {
            if (isUnrestricted()) {
                Toast.makeText(context, alreadyDisabledMessage, Toast.LENGTH_SHORT).show()
                return@SettingsItem
            }
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                        .setData("package:${context.packageName}".toUri())
                )
            }.recoverCatching {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }.onFailure {
                Toast.makeText(context, unavailableMessage, Toast.LENGTH_SHORT).show()
            }
        }
    )
}

@Composable
internal fun AppearanceSettingsPage(
    uiState: SettingsUiState,
    settingsViewModel: SettingsViewModel
) {
    val context = LocalContext.current
    val useSmoothCorners by settingsViewModel.useSmoothCorners.collectAsStateWithLifecycle()

    SettingsSubsection {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_app_theme_title),
            options = mapOf(
                AppThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                AppThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                AppThemeMode.FOLLOW_SYSTEM to stringResource(R.string.settings_theme_follow_system)
            ),
            selectedKey = uiState.appThemeMode,
            onSelectionChanged = settingsViewModel::setAppThemeMode
        )
        ThemeSelectorItem(
            label = stringResource(R.string.settings_app_language_title),
            options = AppLanguage.getLanguageOptions(context),
            selectedKey = uiState.appLanguageTag,
            onSelectionChanged = {
                settingsViewModel.setAppLanguage(it)
                (context as? Activity)?.recreate()
            }
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_effects_section)) {
        SwitchSettingItem(
            title = stringResource(R.string.settings_smooth_corners_title),
            checked = useSmoothCorners,
            onCheckedChange = settingsViewModel::setUseSmoothCorners
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_blur_effects_title),
            checked = !uiState.disableBlurAllOver,
            onCheckedChange = { settingsViewModel.setDisableBlurAllOver(!it) }
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_show_scrollbar_title),
            checked = uiState.showScrollbar,
            onCheckedChange = settingsViewModel::setShowScrollbar
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_home_collage_section)) {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_collage_pattern_title),
            description = stringResource(R.string.settings_collage_pattern_subtitle),
            options = CollagePattern.entries.associate { it.storageKey to it.label },
            selectedKey = uiState.collagePattern.storageKey,
            onSelectionChanged = { settingsViewModel.setCollagePattern(CollagePattern.fromStorageKey(it)) }
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_auto_rotate_patterns_title),
            checked = uiState.collageAutoRotate,
            onCheckedChange = settingsViewModel::setCollageAutoRotate
        )
    }
    SettingsFooter(text = stringResource(R.string.settings_effects_footer))
}

@Composable
internal fun NavigationSettingsPage(
    uiState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    onOpen: (SettingsDetailDestination) -> Unit
) {
    SettingsSubsection {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_default_tab_title),
            description = stringResource(R.string.settings_default_tab_subtitle),
            options = mapOf(
                LaunchTab.HOME to stringResource(R.string.settings_default_tab_home),
                LaunchTab.SEARCH to stringResource(R.string.common_search),
                LaunchTab.LIBRARY to stringResource(R.string.settings_default_tab_library)
            ),
            selectedKey = uiState.launchTab,
            onSelectionChanged = settingsViewModel::setLaunchTab
        )
        ThemeSelectorItem(
            label = stringResource(R.string.settings_library_navigation_title),
            description = stringResource(R.string.settings_library_navigation_subtitle),
            options = mapOf(
                LibraryNavigationMode.TAB_ROW to stringResource(R.string.settings_library_nav_tab_row),
                LibraryNavigationMode.COMPACT_PILL to stringResource(R.string.settings_library_nav_compact_pill)
            ),
            selectedKey = uiState.libraryNavigationMode,
            onSelectionChanged = settingsViewModel::setLibraryNavigationMode
        )
    }
    SettingsSubsection(
        title = stringResource(R.string.settings_navigation_bar_section),
        footnote = if (LocalPixelPlayWindowInfo.current.useNavigationRail) {
            stringResource(R.string.settings_navbar_tablet_note)
        } else {
            null
        }
    ) {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_navbar_style_title),
            description = stringResource(R.string.settings_navbar_style_subtitle),
            options = mapOf(
                NavBarStyle.DEFAULT to stringResource(R.string.settings_navbar_style_default),
                NavBarStyle.FULL_WIDTH to stringResource(R.string.settings_navbar_style_full_width)
            ),
            selectedKey = uiState.navBarStyle,
            onSelectionChanged = settingsViewModel::setNavBarStyle
        )
        SettingsItem(
            title = stringResource(R.string.settings_navbar_corner_title),
            onClick = { onOpen(SettingsDetailDestination.NavBarCornerRadius) }
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_compact_mode_title),
            subtitle = stringResource(R.string.settings_compact_mode_subtitle),
            checked = uiState.navBarCompactMode,
            onCheckedChange = settingsViewModel::setNavBarCompactMode
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_gestures_section)) {
        SwitchSettingItem(
            title = stringResource(R.string.settings_folder_back_gesture_title),
            subtitle = stringResource(R.string.settings_folder_back_gesture_subtitle),
            checked = uiState.folderBackGestureNavigation,
            onCheckedChange = settingsViewModel::setFolderBackGestureNavigation
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_tap_bg_closes_title),
            checked = uiState.tapBackgroundClosesPlayer,
            onCheckedChange = settingsViewModel::setTapBackgroundClosesPlayer
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_haptic_feedback_title),
            checked = uiState.hapticsEnabled,
            onCheckedChange = settingsViewModel::setHapticsEnabled
        )
    }
}

@Composable
internal fun LibrarySettingsPage(
    uiState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    onOpen: (SettingsDetailDestination) -> Unit,
    onOpenExcludedFolders: () -> Unit,
    onRebuildDatabase: () -> Unit,
    isSyncing: Boolean,
    refreshItem: @Composable () -> Unit
) {
    var minSongDurationDraft by remember(uiState.minSongDuration) {
        mutableFloatStateOf(uiState.minSongDuration.toFloat())
    }
    var minTracksPerAlbumDraft by remember(uiState.minTracksPerAlbum) {
        mutableFloatStateOf(uiState.minTracksPerAlbum.toFloat())
    }
    var albumArtCacheLimitDraft by remember(uiState.albumArtCacheLimitMb) {
        mutableFloatStateOf(uiState.albumArtCacheLimitMb.toFloat())
    }

    SettingsSubsection {
        refreshItem()
        SettingsItem(
            title = stringResource(R.string.settings_excluded_directories_title),
            onClick = onOpenExcludedFolders
        )
        SettingsItem(
            title = stringResource(R.string.settings_artists_title),
            onClick = { onOpen(SettingsDetailDestination.ArtistSettings) }
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_filtering_section)) {
        SliderSettingsItem(
            label = stringResource(R.string.settings_min_song_duration),
            value = minSongDurationDraft,
            valueRange = 0f..120_000f,
            steps = 23, // 0, 5, 10, 15, ... 120 seconds (24 positions, 23 steps)
            onValueChange = { minSongDurationDraft = it },
            onValueChangeFinished = {
                val selectedDuration = minSongDurationDraft.toInt()
                if (selectedDuration != uiState.minSongDuration) {
                    settingsViewModel.setMinSongDuration(selectedDuration)
                }
            },
            valueText = { value -> "${(value / 1000).toInt()}s" }
        )
        SliderSettingsItem(
            label = stringResource(R.string.settings_min_tracks_per_album),
            value = minTracksPerAlbumDraft,
            valueRange = 1f..5f,
            steps = 3, // 1, 2, 3, 4, 5
            onValueChange = { minTracksPerAlbumDraft = it },
            onValueChangeFinished = {
                val selectedTracks = minTracksPerAlbumDraft.toInt()
                if (selectedTracks != uiState.minTracksPerAlbum) {
                    settingsViewModel.setMinTracksPerAlbum(selectedTracks)
                }
            },
            valueText = { value -> "${value.toInt()}" }
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_storage_section)) {
        SliderSettingsItem(
            label = stringResource(R.string.settings_album_art_cache_limit),
            value = albumArtCacheLimitDraft,
            valueRange = 50f..1500f,
            steps = 28, // 50, 100, 150, ... 1500 (30 stops)
            onValueChange = { albumArtCacheLimitDraft = it },
            onValueChangeFinished = {
                val selectedLimit = albumArtCacheLimitDraft.toInt()
                if (selectedLimit != uiState.albumArtCacheLimitMb) {
                    settingsViewModel.setAlbumArtCacheLimitMb(selectedLimit)
                }
            },
            valueText = { value -> "${value.toInt()} MB" }
        )
        SettingsItem(
            title = stringResource(R.string.settings_action_rebuild_database),
            enabled = !isSyncing,
            onClick = onRebuildDatabase
        )
    }
}

@Composable
internal fun AiSettingsPage(
    uiState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    onOpen: (SettingsDetailDestination) -> Unit
) {
    val aiProvider by settingsViewModel.aiProvider.collectAsStateWithLifecycle()
    val apiKey by settingsViewModel.currentAiApiKey.collectAsStateWithLifecycle()
    val model by settingsViewModel.currentAiModel.collectAsStateWithLifecycle()
    val customBaseUrl by settingsViewModel.customBaseUrl.collectAsStateWithLifecycle()
    val provider = remember(aiProvider) { AiProvider.fromString(aiProvider) }

    SettingsSubsection {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_ai_provider_title),
            options = AiProvider.entries.associate { it.name to it.displayName },
            selectedKey = aiProvider,
            onSelectionChanged = settingsViewModel::onAiProviderChange
        )
        if (provider.requiresApiKey) {
            AiApiKeyItem(
                apiKey = apiKey,
                onApiKeySave = settingsViewModel::onAiApiKeyChange,
                title = stringResource(R.string.settings_ai_api_key_title, provider.displayName),
                subtitle = stringResource(R.string.settings_ai_api_key_subtitle, aiKeySourceLabel(provider))
            )
        }
        if (provider.hasConfigurableUrl) {
            AiApiKeyItem(
                apiKey = customBaseUrl,
                onApiKeySave = settingsViewModel::onCustomBaseUrlChange,
                title = stringResource(R.string.settings_ai_base_url_title),
                subtitle = stringResource(R.string.settings_ai_base_url_subtitle)
            )
        }
        if (provider.requiresApiKey && apiKey.isNotBlank()) {
            AiModelItem(uiState = uiState, selectedModel = model, onModelSelected = settingsViewModel::onAiModelChange)
        }
    }
    SettingsSubsection {
        SettingsItem(
            title = stringResource(R.string.settings_on_device_ai_hub_title),
            subtitle = onDeviceAiStatus(provider, settingsViewModel),
            onClick = { onOpen(SettingsDetailDestination.OfflineModelHub) }
        )
    }
    SettingsSubsection {
        listOf(SettingsFeature.AI_PROMPT, SettingsFeature.AI_SONG_DATA, SettingsFeature.AI_USAGE).forEach { feature ->
            SettingsItem(
                title = stringResource(feature.titleRes),
                onClick = { onOpen(SettingsDetailDestination.Feature(feature)) }
            )
        }
    }
}

@Composable
private fun AiModelItem(
    uiState: SettingsUiState,
    selectedModel: String,
    onModelSelected: (String) -> Unit
) {
    val title = stringResource(R.string.settings_ai_model_title)
    val error = uiState.modelsFetchError
    when {
        uiState.isLoadingModels -> SettingsItem(
            title = title,
            subtitle = stringResource(R.string.settings_loading_models),
            enabled = false,
            onClick = {}
        )
        error != null -> SettingsItem(
            title = title,
            subtitle = error,
            subtitleColor = MaterialTheme.colorScheme.error,
            enabled = false,
            onClick = {}
        )
        uiState.availableModels.isNotEmpty() -> SearchableModelSelector(
            label = title,
            models = uiState.availableModels,
            selectedModelName = selectedModel.ifEmpty { uiState.availableModels.first().name },
            onModelSelected = onModelSelected
        )
    }
}

@Composable
private fun aiKeySourceLabel(provider: AiProvider): String = stringResource(
    when (provider) {
        AiProvider.ANDROID_AICORE -> R.string.settings_ai_source_android_aicore
        AiProvider.GEMINI -> R.string.settings_ai_source_gemini
        AiProvider.DEEPSEEK -> R.string.settings_ai_source_deepseek
        AiProvider.GROQ -> R.string.settings_ai_source_groq
        AiProvider.MISTRAL -> R.string.settings_ai_source_mistral
        AiProvider.NVIDIA -> R.string.settings_ai_source_nvidia
        AiProvider.KIMI -> R.string.settings_ai_source_kimi
        AiProvider.GLM -> R.string.settings_ai_source_glm
        AiProvider.OPENAI -> R.string.settings_ai_source_openai
        AiProvider.OPENROUTER -> R.string.settings_ai_source_openrouter
        AiProvider.OLLAMA -> R.string.settings_ai_source_ollama
        AiProvider.CUSTOM -> R.string.settings_ai_source_custom_provider
        AiProvider.OFFLINE_GGUF -> R.string.settings_ai_source_offline_gguf
    }
)

@Composable
private fun onDeviceAiStatus(provider: AiProvider, settingsViewModel: SettingsViewModel): String {
    val offlineModelName by settingsViewModel.activeOfflineModelName.collectAsStateWithLifecycle()
    val hardwarePassed by settingsViewModel.offlineHardwarePassed.collectAsStateWithLifecycle()
    val benchmarkSpeed by settingsViewModel.offlineLastBenchmarkSpeed.collectAsStateWithLifecycle()
    val aiCoreSupported by settingsViewModel.aiCoreSupported.collectAsStateWithLifecycle()
    val aiCoreModelName by settingsViewModel.aiCoreBaseModelName.collectAsStateWithLifecycle()

    return when {
        provider == AiProvider.ANDROID_AICORE && aiCoreModelName.isNotBlank() ->
            stringResource(R.string.settings_on_device_ai_running_aicore_model, aiCoreModelName)
        provider == AiProvider.ANDROID_AICORE && aiCoreSupported ->
            stringResource(R.string.settings_on_device_ai_running_aicore)
        provider == AiProvider.ANDROID_AICORE ->
            stringResource(R.string.settings_on_device_ai_check_aicore)
        offlineModelName.isNotBlank() && hardwarePassed -> {
            val speed = if (benchmarkSpeed > 0f) String.format(Locale.US, " (%.1f tok/s)", benchmarkSpeed) else ""
            stringResource(R.string.settings_on_device_ai_active_gguf, offlineModelName, speed)
        }
        aiCoreSupported && aiCoreModelName.isNotBlank() ->
            stringResource(R.string.settings_on_device_ai_aicore_supported, aiCoreModelName)
        else -> stringResource(R.string.settings_on_device_ai_hub_default_subtitle)
    }
}

@Composable
internal fun BackupSettingsPage(
    isTransferring: Boolean,
    onOpen: (SettingsDetailDestination) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    notice: (@Composable () -> Unit)?
) {
    if (notice != null) {
        Spacer(modifier = Modifier.height(LocalSpacing.current.sm))
        notice()
    }
    SettingsSubsection {
        SettingsItem(
            title = stringResource(R.string.settings_google_sync_title),
            onClick = { onOpen(SettingsDetailDestination.GoogleSync) }
        )
    }
    SettingsSubsection {
        SettingsItem(
            title = stringResource(R.string.settings_export_backup_title),
            enabled = !isTransferring,
            onClick = onExport
        )
        SettingsItem(
            title = stringResource(R.string.settings_import_backup_title),
            enabled = !isTransferring,
            onClick = onImport
        )
    }
}

@Composable
internal fun AdvancedSettingsPage(
    onOpen: (SettingsDetailDestination) -> Unit,
    canRegeneratePalettes: Boolean,
    hasAlbumArt: Boolean,
    onRegenerateDailyMix: () -> Unit,
    onRegenerateStats: () -> Unit,
    onRegenerateAllPalettes: () -> Unit,
    onRegenerateSongPalette: () -> Unit,
    onOpenSetup: () -> Unit,
    onTestCrash: () -> Unit
) {
    SettingsSubsection {
        SettingsItem(
            title = stringResource(R.string.settings_category_device_capabilities_title),
            onClick = { onOpen(SettingsDetailDestination.DeviceCapabilities) }
        )
        SettingsItem(
            title = stringResource(R.string.settings_experimental_title),
            onClick = { onOpen(SettingsDetailDestination.Experimental) }
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_maintenance_section)) {
        SettingsItem(
            title = stringResource(R.string.settings_force_daily_mix_title),
            onClick = onRegenerateDailyMix
        )
        SettingsItem(
            title = stringResource(R.string.settings_force_stats_title),
            onClick = onRegenerateStats
        )
        val emptyHint = if (hasAlbumArt) null else stringResource(R.string.settings_force_palette_empty)
        SettingsItem(
            title = stringResource(R.string.settings_force_palette_title),
            subtitle = emptyHint,
            enabled = canRegeneratePalettes,
            onClick = onRegenerateAllPalettes
        )
        SettingsItem(
            title = stringResource(R.string.settings_force_palette_song_title),
            enabled = canRegeneratePalettes,
            onClick = onRegenerateSongPalette
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_diagnostics_section)) {
        SettingsItem(
            title = stringResource(R.string.settings_test_setup_title),
            onClick = onOpenSetup
        )
        SettingsItem(
            title = stringResource(R.string.settings_trigger_crash_title),
            onClick = onTestCrash
        )
    }
}

internal fun crossfadeDurationText(durationMs: Int): String = "${durationMs / 1000}s"
