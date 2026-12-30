package com.theveloper.pixelplay.presentation.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.preferences.AiPreferencesRepository
import com.theveloper.pixelplay.presentation.model.SettingsCategory
import com.theveloper.pixelplay.presentation.screens.ActionSettingsItem
import com.theveloper.pixelplay.presentation.screens.AiSystemPromptItem
import com.theveloper.pixelplay.presentation.screens.AiUsageDateHeader
import com.theveloper.pixelplay.presentation.screens.AiUsageLogItem
import com.theveloper.pixelplay.presentation.screens.MainSwitchBar
import com.theveloper.pixelplay.presentation.screens.SettingsFooter
import com.theveloper.pixelplay.presentation.screens.SettingsIllustrationSlot
import com.theveloper.pixelplay.presentation.screens.SettingsSectionHeader
import com.theveloper.pixelplay.presentation.screens.SettingsSubsection
import com.theveloper.pixelplay.presentation.screens.SliderSettingsItem
import com.theveloper.pixelplay.presentation.screens.SwitchSettingItem
import com.theveloper.pixelplay.presentation.screens.ThemeSelectorItem
import com.theveloper.pixelplay.presentation.viewmodel.SettingsUiState
import com.theveloper.pixelplay.presentation.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Settings that have a page of their own below a category page. */
enum class SettingsFeature(
    val id: String,
    @StringRes val titleRes: Int,
    val category: SettingsCategory
) {
    CROSSFADE("crossfade", R.string.settings_crossfade_title, SettingsCategory.PLAYBACK),
    VOLUME_LEVELING("volume_leveling", R.string.settings_replaygain_section, SettingsCategory.PLAYBACK),
    IMMERSIVE_LYRICS("immersive_lyrics", R.string.settings_immersive_lyrics_title, SettingsCategory.LYRICS),
    AI_PROMPT("ai_prompt", R.string.settings_ai_prompt_page_title, SettingsCategory.AI_INTEGRATION),
    AI_SONG_DATA("ai_song_data", R.string.settings_ai_song_data_section, SettingsCategory.AI_INTEGRATION),
    AI_USAGE("ai_usage", R.string.settings_ai_usage_report_section, SettingsCategory.AI_INTEGRATION);

    companion object {
        fun fromId(id: String?): SettingsFeature? = entries.find { it.id == id }
    }
}

/**
 * A feature page. Pages with a main switch follow the order Android 17 uses: illustration, main
 * switch, options, explanation.
 */
@Composable
fun SettingsFeatureScreen(
    feature: SettingsFeature,
    onBackClick: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    embeddedInPane: Boolean = false
) {
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val usageLog = if (feature == SettingsFeature.AI_USAGE) {
        settingsViewModel.recentAiUsage.collectAsStateWithLifecycle().value
    } else {
        emptyList()
    }
    val usageByDate = remember(usageLog) {
        val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        usageLog.groupBy { dateFormat.format(Date(it.timestamp)) }
    }

    SettingsPageScaffold(
        title = stringResource(feature.titleRes),
        embeddedInPane = embeddedInPane,
        onBackClick = onBackClick
    ) {
        when (feature) {
            SettingsFeature.CROSSFADE -> page { CrossfadePage(uiState, settingsViewModel) }
            SettingsFeature.VOLUME_LEVELING -> page { VolumeLevelingPage(uiState, settingsViewModel) }
            SettingsFeature.IMMERSIVE_LYRICS -> page { ImmersiveLyricsPage(uiState, settingsViewModel) }
            SettingsFeature.AI_PROMPT -> page { AiPromptPage(settingsViewModel) }
            SettingsFeature.AI_SONG_DATA -> page { AiSongDataPage(uiState, settingsViewModel) }
            SettingsFeature.AI_USAGE -> {
                page { AiUsageSummary(settingsViewModel) }
                if (usageLog.isNotEmpty()) {
                    item(key = "ai_usage_header", contentType = "header") {
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_ai_activity_log_title, usageLog.size)
                        )
                    }
                }
                usageByDate.forEach { (date, usages) ->
                    item(key = "ai_usage_date_$date", contentType = "ai_usage_date_header") {
                        AiUsageDateHeader(date = date)
                    }
                    items(
                        items = usages,
                        key = { usage -> "ai_usage_item_${usage.id}" },
                        contentType = { "ai_usage_item" }
                    ) { usage ->
                        AiUsageLogItem(usage = usage)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.page(content: @Composable () -> Unit) {
    item(key = "page", contentType = "settings_page") {
        Column { content() }
    }
}

@Composable
private fun CrossfadePage(uiState: SettingsUiState, settingsViewModel: SettingsViewModel) {
    SettingsIllustrationSlot()
    MainSwitchBar(
        title = stringResource(R.string.settings_crossfade_use),
        checked = uiState.isCrossfadeEnabled,
        onCheckedChange = settingsViewModel::setCrossfadeEnabled
    )
    SettingsSubsection {
        SliderSettingsItem(
            label = stringResource(R.string.settings_crossfade_duration_title),
            value = uiState.crossfadeDuration.toFloat(),
            valueRange = 1000f..12_000f,
            steps = 10,
            enabled = uiState.isCrossfadeEnabled,
            onValueChange = { settingsViewModel.setCrossfadeDuration(it.toInt()) },
            valueText = { crossfadeDurationText(it.toInt()) }
        )
    }
    SettingsFooter(text = stringResource(R.string.settings_crossfade_footer))
}

@Composable
private fun VolumeLevelingPage(uiState: SettingsUiState, settingsViewModel: SettingsViewModel) {
    SettingsIllustrationSlot()
    MainSwitchBar(
        title = stringResource(R.string.settings_replaygain_enable_title),
        checked = uiState.replayGainEnabled,
        onCheckedChange = settingsViewModel::setReplayGainEnabled
    )
    SettingsSubsection {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_gain_mode_title),
            description = stringResource(R.string.settings_gain_mode_subtitle),
            options = mapOf(
                "track" to stringResource(R.string.settings_gain_mode_track),
                "album" to stringResource(R.string.settings_gain_mode_album)
            ),
            selectedKey = if (uiState.replayGainUseAlbumGain) "album" else "track",
            enabled = uiState.replayGainEnabled,
            onSelectionChanged = { settingsViewModel.setReplayGainUseAlbumGain(it == "album") }
        )
    }
    SettingsFooter(text = stringResource(R.string.settings_replaygain_enable_subtitle))
}

@Composable
private fun ImmersiveLyricsPage(uiState: SettingsUiState, settingsViewModel: SettingsViewModel) {
    SettingsIllustrationSlot()
    MainSwitchBar(
        title = stringResource(R.string.settings_immersive_lyrics_use),
        checked = uiState.immersiveLyricsEnabled,
        onCheckedChange = settingsViewModel::setImmersiveLyricsEnabled
    )
    SettingsSubsection {
        ThemeSelectorItem(
            label = stringResource(R.string.settings_auto_hide_delay_title),
            description = stringResource(R.string.settings_auto_hide_delay_subtitle),
            options = mapOf(
                "3000" to stringResource(R.string.settings_auto_hide_delay_3s),
                "4000" to stringResource(R.string.settings_auto_hide_delay_4s),
                "5000" to stringResource(R.string.settings_auto_hide_delay_5s),
                "6000" to stringResource(R.string.settings_auto_hide_delay_6s)
            ),
            selectedKey = uiState.immersiveLyricsTimeout.toString(),
            enabled = uiState.immersiveLyricsEnabled,
            onSelectionChanged = { settingsViewModel.setImmersiveLyricsTimeout(it.toLong()) }
        )
    }
    SettingsFooter(text = stringResource(R.string.settings_immersive_lyrics_subtitle))
}

@Composable
private fun AiPromptPage(settingsViewModel: SettingsViewModel) {
    val systemPrompt by settingsViewModel.currentAiSystemPrompt.collectAsStateWithLifecycle()
    val temperature by settingsViewModel.aiTemperature.collectAsStateWithLifecycle()
    val topP by settingsViewModel.aiTopP.collectAsStateWithLifecycle()
    val topK by settingsViewModel.aiTopK.collectAsStateWithLifecycle()
    val maxTokens by settingsViewModel.aiMaxTokens.collectAsStateWithLifecycle()
    val presencePenalty by settingsViewModel.aiPresencePenalty.collectAsStateWithLifecycle()
    val frequencyPenalty by settingsViewModel.aiFrequencyPenalty.collectAsStateWithLifecycle()

    SettingsSubsection {
        AiSystemPromptItem(
            systemPrompt = systemPrompt,
            defaultPrompt = AiPreferencesRepository.DEFAULT_SYSTEM_PROMPT,
            onSystemPromptSave = settingsViewModel::onAiSystemPromptChange,
            onReset = settingsViewModel::resetAiSystemPrompt,
            title = stringResource(R.string.settings_system_prompt_title),
            subtitle = stringResource(R.string.settings_system_prompt_subtitle)
        )
    }
    SettingsSubsection(title = stringResource(R.string.settings_ai_generation_params_section)) {
        SliderSettingsItem(
            label = stringResource(R.string.settings_ai_temperature_label),
            description = stringResource(R.string.settings_ai_temperature_desc),
            value = temperature,
            valueRange = 0.0f..2.0f,
            steps = 20,
            onValueChange = settingsViewModel::onAiTemperatureChange,
            valueText = { String.format(Locale.US, "%.2f", it) }
        )
        SliderSettingsItem(
            label = stringResource(R.string.settings_ai_top_p_label),
            description = stringResource(R.string.settings_ai_top_p_desc),
            value = topP,
            valueRange = 0.0f..1.0f,
            steps = 20,
            onValueChange = settingsViewModel::onAiTopPChange,
            valueText = { String.format(Locale.US, "%.2f", it) }
        )
        SliderSettingsItem(
            label = stringResource(R.string.settings_ai_top_k_label),
            description = stringResource(R.string.settings_ai_top_k_desc),
            value = topK.toFloat(),
            valueRange = 1f..100f,
            steps = 99,
            onValueChange = { settingsViewModel.onAiTopKChange(it.toInt()) },
            valueText = { it.toInt().toString() }
        )
        SliderSettingsItem(
            label = stringResource(R.string.settings_ai_max_tokens_label),
            description = stringResource(R.string.settings_ai_max_tokens_desc),
            value = maxTokens.toFloat(),
            valueRange = 128f..8192f,
            steps = 63,
            onValueChange = { settingsViewModel.onAiMaxTokensChange(it.toInt()) },
            valueText = { it.toInt().toString() }
        )
        SliderSettingsItem(
            label = stringResource(R.string.settings_ai_presence_penalty_label),
            description = stringResource(R.string.settings_ai_presence_penalty_desc),
            value = presencePenalty,
            valueRange = -2.0f..2.0f,
            steps = 40,
            onValueChange = settingsViewModel::onAiPresencePenaltyChange,
            valueText = { String.format(Locale.US, "%.1f", it) }
        )
        SliderSettingsItem(
            label = stringResource(R.string.settings_ai_frequency_penalty_label),
            description = stringResource(R.string.settings_ai_frequency_penalty_desc),
            value = frequencyPenalty,
            valueRange = -2.0f..2.0f,
            steps = 40,
            onValueChange = settingsViewModel::onAiFrequencyPenaltyChange,
            valueText = { String.format(Locale.US, "%.1f", it) }
        )
    }
}

@Composable
private fun AiSongDataPage(uiState: SettingsUiState, settingsViewModel: SettingsViewModel) {
    val sampleSize by settingsViewModel.aiSampleSize.collectAsStateWithLifecycle()
    val digestMode by settingsViewModel.aiDigestMode.collectAsStateWithLifecycle()
    val includeExtendedFields by settingsViewModel.aiIncludeExtendedFields.collectAsStateWithLifecycle()
    val resources = LocalResources.current

    SettingsSubsection {
        SwitchSettingItem(
            title = stringResource(R.string.settings_safe_token_title),
            subtitle = stringResource(
                if (uiState.isSafeTokenLimitEnabled) R.string.settings_safe_token_on else R.string.settings_safe_token_off
            ),
            checked = uiState.isSafeTokenLimitEnabled,
            onCheckedChange = settingsViewModel::setSafeTokenLimitEnabled
        )
        ThemeSelectorItem(
            label = stringResource(R.string.settings_ai_digest_detail_label),
            description = stringResource(R.string.settings_ai_digest_detail_desc),
            options = mapOf(
                "safe" to stringResource(R.string.settings_ai_digest_concise),
                "full" to stringResource(R.string.settings_ai_digest_full)
            ),
            selectedKey = digestMode,
            onSelectionChanged = settingsViewModel::onAiDigestModeChange
        )
        SwitchSettingItem(
            title = stringResource(R.string.settings_ai_extended_fields_title),
            subtitle = stringResource(R.string.settings_ai_extended_fields_subtitle),
            checked = includeExtendedFields,
            onCheckedChange = settingsViewModel::onAiIncludeExtendedFieldsChange
        )
        SliderSettingsItem(
            label = stringResource(R.string.settings_ai_sample_size_label),
            description = stringResource(R.string.settings_ai_sample_size_desc),
            value = sampleSize.toFloat(),
            valueRange = 10f..120f,
            steps = 11,
            onValueChange = { settingsViewModel.onAiSampleSizeChange(it.toInt()) },
            valueText = { value ->
                val count = value.toInt()
                resources.getQuantityString(R.plurals.settings_ai_sample_size_songs, count, count)
            }
        )
    }
}

@Composable
private fun AiUsageSummary(settingsViewModel: SettingsViewModel) {
    val promptTokens by settingsViewModel.totalPromptTokens.collectAsStateWithLifecycle()
    val outputTokens by settingsViewModel.totalOutputTokens.collectAsStateWithLifecycle()
    val thoughtTokens by settingsViewModel.totalThoughtTokens.collectAsStateWithLifecycle()

    SettingsSubsection {
        ActionSettingsItem(
            title = stringResource(R.string.settings_total_consumption_title),
            subtitle = stringResource(
                R.string.settings_ai_usage_tokens_subtitle,
                String.format(Locale.US, "%,d", promptTokens + outputTokens + thoughtTokens),
                String.format(Locale.US, "%,d", promptTokens),
                String.format(Locale.US, "%,d", outputTokens),
                String.format(Locale.US, "%,d", thoughtTokens)
            ),
            primaryActionLabel = stringResource(R.string.settings_ai_clear_logs),
            onPrimaryAction = settingsViewModel::clearAiUsageData
        )
    }
}
