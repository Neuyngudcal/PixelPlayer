package com.theveloper.pixelplay.presentation.screens.settings

import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.model.SettingsCategory
import org.junit.jupiter.api.Test

class SettingsSearchIndexTest {

    private val mockTitles: Map<Int, String> = mapOf(
        R.string.settings_category_music_management_title to "Music Management",
        R.string.settings_category_appearance_title to "Appearance",
        R.string.settings_category_playback_title to "Playback",
        R.string.settings_category_behavior_title to "Behavior",
        R.string.settings_category_equalizer_title to "Equalizer",
        R.string.settings_category_ai_title to "AI Integration",
        R.string.settings_category_backup_title to "Backup & Restore",
        R.string.settings_category_device_capabilities_title to "Device Capabilities",
        R.string.settings_category_developer_title to "Developer",
        R.string.settings_category_about_title to "About",
        R.string.settings_palette_style_title to "Album Art Palette Style",
        R.string.settings_excluded_directories_title to "Excluded Directories",
        R.string.settings_artists_title to "Artists",
        R.string.settings_refresh_library_title to "Refresh Library",
        R.string.settings_min_song_duration to "Minimum Song Duration",
        R.string.navbar_adjust_title to "Navigation Bar Corner Radius",
        R.string.settings_pause_on_volume_zero to "Pause on volume zero",
        R.string.settings_exp_screen_title to "Experimental",
        R.string.about_open_source_licenses to "Open source licenses"
    )

    private fun runSearch(query: String): List<SettingsSearchEntry> =
        SettingsSearchIndex.search(
            query = query,
            titleProvider = { resId -> mockTitles[resId] ?: "" },
            subtitleProvider = { "" }
        )

    @Test
    fun `normalizes Vietnamese diacritics and letter d-stroke consistently`() {
        assertThat(SettingsSearchIndex.normalizeForSearch("Giao diện & Bảng màu"))
            .isEqualTo("giao dien & bang mau")
        assertThat(SettingsSearchIndex.normalizeForSearch("Âm Thanh ĐẶC BIỆT"))
            .isEqualTo("am thanh dac biet")
    }

    @Test
    fun `finds palette style and equalizer from English and Vietnamese queries`() {
        val paletteResults = runSearch("palette")
        assertThat(paletteResults.map { it.destination }).contains(SettingsDetailDestination.PaletteStyle)

        val vietnamesePaletteResults = runSearch("bảng màu")
        assertThat(vietnamesePaletteResults.map { it.destination }).contains(SettingsDetailDestination.PaletteStyle)

        val eqResults = runSearch("equalizer")
        assertThat(eqResults.first().destination).isEqualTo(SettingsDetailDestination.Equalizer)

        val backupViResults = runSearch("sao luu")
        assertThat(backupViResults.map { it.category }).contains(SettingsCategory.BACKUP_RESTORE)
    }

    @Test
    fun `returns empty list for blank or unmatched query`() {
        assertThat(runSearch("   ")).isEmpty()
        assertThat(runSearch("zzzz_nonexistent_setting_xyz")).isEmpty()
    }

    @Test
    fun `finds settings that moved to a page of their own`() {
        assertThat(runSearch("crossfade").map { it.destination })
            .contains(SettingsDetailDestination.Feature(SettingsFeature.CROSSFADE))
        assertThat(runSearch("cân bằng âm lượng").map { it.destination })
            .contains(SettingsDetailDestination.Feature(SettingsFeature.VOLUME_LEVELING))
        assertThat(runSearch("toàn màn hình").map { it.destination })
            .contains(SettingsDetailDestination.Feature(SettingsFeature.IMMERSIVE_LYRICS))
        assertThat(runSearch("ngôn ngữ").map { it.category }).contains(SettingsCategory.APPEARANCE)
    }

    @Test
    fun `entries have unique ids and open a page of the category they are listed under`() {
        val entries = SettingsSearchIndex.entries
        assertThat(entries.map { it.id }).containsNoDuplicates()
        entries.forEach { entry ->
            assertThat(entry.destination.parentCategory).isEqualTo(entry.category)
        }
    }

    @Test
    fun `every category and feature page can be found by search and by id`() {
        val destinations = SettingsSearchIndex.entries.map { it.destination }
        SettingsCategory.entries.forEach { category ->
            assertThat(destinations).contains(SettingsDetailDestination.forCategory(category))
            assertThat(SettingsCategory.fromId(category.id)).isEqualTo(category)
        }
        SettingsFeature.entries.forEach { feature ->
            assertThat(destinations).contains(SettingsDetailDestination.Feature(feature))
            assertThat(SettingsFeature.fromId(feature.id)).isEqualTo(feature)
        }
    }

    @Test
    fun `every destination has its own route`() {
        val routes = SettingsSearchIndex.entries.map { it.destination }.distinct().map { it.toRoute() }
        assertThat(routes).containsNoDuplicates()
        assertThat(SettingsDetailDestination.Feature(SettingsFeature.CROSSFADE).toRoute())
            .isEqualTo("settings_feature/crossfade")
    }
}
