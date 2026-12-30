package com.theveloper.pixelplay.data.backup.validation

import androidx.annotation.StringRes
import com.google.gson.JsonParser
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.backup.BackupStrings
import com.theveloper.pixelplay.data.backup.model.BackupSection
import com.theveloper.pixelplay.data.backup.model.BackupValidationResult
import com.theveloper.pixelplay.data.backup.model.Severity
import com.theveloper.pixelplay.data.backup.model.ValidationError
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModuleSchemaValidator @Inject constructor(
    private val contentSanitizer: ContentSanitizer,
    private val strings: BackupStrings
) {
    private data class NumericFieldResult(
        val present: Boolean,
        val value: Long?
    )

    companion object {
        const val MAX_STRING_LENGTH = 50_000
        const val MAX_ENTRIES_PER_MODULE = 100_000
        private val VALID_PREF_TYPES = setOf("string", "int", "long", "boolean", "float", "double", "string_set")
    }

    fun validate(section: BackupSection, payload: String): BackupValidationResult {
        val errors = mutableListOf<ValidationError>()

        // Basic JSON structure check
        val jsonElement = try {
            JsonParser.parseString(payload)
        } catch (e: Exception) {
            errors.add(ValidationError("INVALID_JSON", strings.get(R.string.backup_error_section_unreadable), module = section.key))
            return BackupValidationResult.Invalid(errors)
        }

        if (section == BackupSection.PLAYLISTS) {
            validatePlaylistsModule(jsonElement, errors)
            return if (errors.any { it.severity == Severity.ERROR }) {
                BackupValidationResult.Invalid(errors)
            } else if (errors.isNotEmpty()) {
                BackupValidationResult.Invalid(errors)
            } else {
                BackupValidationResult.Valid
            }
        }

        // All non-PLAYLISTS modules are JSON arrays
        if (!jsonElement.isJsonArray) {
            errors.add(ValidationError("NOT_ARRAY", strings.get(R.string.backup_error_section_unreadable), module = section.key))
            return BackupValidationResult.Invalid(errors)
        }
        val array = jsonElement.asJsonArray
        if (array.size() > MAX_ENTRIES_PER_MODULE) {
            errors.add(ValidationError("TOO_MANY_ENTRIES", strings.get(R.string.backup_error_too_many, array.size(), MAX_ENTRIES_PER_MODULE), module = section.key))
            return BackupValidationResult.Invalid(errors)
        }

        // Per-module validation
        when (section) {
            BackupSection.PLAYLISTS -> {
                // Already handled above for object/legacy compatibility.
            }
            BackupSection.FAVORITES -> validateFavorites(jsonElement.asJsonArray, errors)
            BackupSection.LYRICS -> validateLyrics(jsonElement.asJsonArray, errors)
            BackupSection.SEARCH_HISTORY -> validateSearchHistory(jsonElement.asJsonArray, errors)
            BackupSection.ENGAGEMENT_STATS -> validateEngagementStats(jsonElement.asJsonArray, errors)
            BackupSection.PLAYBACK_HISTORY -> validatePlaybackHistory(jsonElement.asJsonArray, errors)
            BackupSection.ARTIST_IMAGES -> validateArtistImages(jsonElement.asJsonArray, errors)
            BackupSection.TRANSITIONS -> validateTransitions(jsonElement.asJsonArray, errors)
            BackupSection.GLOBAL_SETTINGS,
            BackupSection.QUICK_FILL,
            BackupSection.EQUALIZER -> {
                // These are PreferenceBackupEntry arrays; validate basic structure
                validatePreferenceEntries(jsonElement, section.key, errors)
            }
            BackupSection.AI_USAGE_LOGS -> {
                // Basic array validation is already done at line 50. 
                // Any extra specific field validation for AI logs can be added here.
            }
        }

        return if (errors.any { it.severity == Severity.ERROR }) {
            BackupValidationResult.Invalid(errors)
        } else if (errors.isNotEmpty()) {
            BackupValidationResult.Invalid(errors)
        } else {
            BackupValidationResult.Valid
        }
    }

    /** People count entries from 1. */
    private fun itemMessage(@StringRes id: Int, index: Int): String = strings.get(id, index + 1)

    private fun validatePlaylistsModule(
        jsonElement: com.google.gson.JsonElement,
        errors: MutableList<ValidationError>
    ) {
        if (jsonElement.isJsonArray) {
            // Legacy v1/v2 playlists module: PreferenceBackupEntry array.
            validatePreferenceEntries(jsonElement, BackupSection.PLAYLISTS.key, errors)
            return
        }

        if (!jsonElement.isJsonObject) {
            errors.add(
                ValidationError(
                    "INVALID_PLAYLISTS_PAYLOAD",
                    strings.get(R.string.backup_error_section_unreadable),
                    module = BackupSection.PLAYLISTS.key
                )
            )
            return
        }

        val obj = jsonElement.asJsonObject
        val playlistsArray = obj.getAsJsonArray("playlists")
        if (playlistsArray != null && playlistsArray.size() > MAX_ENTRIES_PER_MODULE) {
            errors.add(
                ValidationError(
                    "TOO_MANY_ENTRIES",
                    strings.get(R.string.backup_error_too_many, playlistsArray.size(), MAX_ENTRIES_PER_MODULE),
                    module = BackupSection.PLAYLISTS.key
                )
            )
            return
        }

        playlistsArray?.forEachIndexed { index, element ->
            if (!element.isJsonObject) {
                errors.add(
                    ValidationError(
                        "INVALID_PLAYLIST_ENTRY",
                        itemMessage(R.string.backup_warning_item_invalid, index),
                        module = BackupSection.PLAYLISTS.key,
                        severity = Severity.WARNING
                    )
                )
                return@forEachIndexed
            }
            val playlistObj = element.asJsonObject
            val id = playlistObj.get("id")?.asString
            val name = playlistObj.get("name")?.asString
            if (id.isNullOrBlank()) {
                errors.add(
                    ValidationError(
                        "MISSING_PLAYLIST_ID",
                        itemMessage(R.string.backup_warning_item_incomplete, index),
                        module = BackupSection.PLAYLISTS.key,
                        severity = Severity.WARNING
                    )
                )
            }
            if (name.isNullOrBlank()) {
                errors.add(
                    ValidationError(
                        "MISSING_PLAYLIST_NAME",
                        itemMessage(R.string.backup_warning_item_incomplete, index),
                        module = BackupSection.PLAYLISTS.key,
                        severity = Severity.WARNING
                    )
                )
            }
        }

        val sortOption = obj.get("playlistsSortOption")?.asString
        if (sortOption != null && sortOption.length > 200) {
            errors.add(
                ValidationError(
                    "INVALID_SORT_OPTION",
                    strings.get(R.string.backup_warning_sort_invalid),
                    module = BackupSection.PLAYLISTS.key,
                    severity = Severity.WARNING
                )
            )
        }
    }

    private fun validateFavorites(array: com.google.gson.JsonArray, errors: MutableList<ValidationError>) {
        array.forEachIndexed { i, element ->
            if (!element.isJsonObject) return@forEachIndexed
            val obj = element.asJsonObject
            val songId = readNumericField(obj, "songId", "song_id")
            if (!songId.present || songId.value == null || songId.value <= 0L) {
                errors.add(
                    ValidationError(
                        "INVALID_SONG_ID",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "favorites",
                        severity = Severity.WARNING
                    )
                )
            }
        }
    }

    private fun validateLyrics(array: com.google.gson.JsonArray, errors: MutableList<ValidationError>) {
        array.forEachIndexed { i, element ->
            if (!element.isJsonObject) return@forEachIndexed
            val obj = element.asJsonObject
            val content = obj.get("content")?.asString ?: ""
            if (content.length > MAX_STRING_LENGTH) {
                errors.add(ValidationError("LYRICS_TOO_LONG", itemMessage(R.string.backup_warning_item_too_long, i), module = "lyrics", severity = Severity.WARNING))
            }
        }
    }

    private fun validateSearchHistory(array: com.google.gson.JsonArray, errors: MutableList<ValidationError>) {
        array.forEachIndexed { i, element ->
            if (!element.isJsonObject) return@forEachIndexed
            val obj = element.asJsonObject
            val query = obj.get("query")?.asString ?: ""
            if (query.length > 500) {
                errors.add(ValidationError("QUERY_TOO_LONG", itemMessage(R.string.backup_warning_item_too_long, i), module = "search_history", severity = Severity.WARNING))
            }
        }
    }

    private fun validateEngagementStats(array: com.google.gson.JsonArray, errors: MutableList<ValidationError>) {
        val seenSongIds = mutableSetOf<String>()
        array.forEachIndexed { i, element ->
            if (!element.isJsonObject) {
                errors.add(
                    ValidationError(
                        "INVALID_ENGAGEMENT_ENTRY",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
                return@forEachIndexed
            }
            val obj = element.asJsonObject
            val songId = readStringField(obj, "songId", "song_id")?.trim()
            if (songId.isNullOrEmpty()) {
                errors.add(
                    ValidationError(
                        "MISSING_SONG_ID",
                        itemMessage(R.string.backup_warning_item_incomplete, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            } else if (!seenSongIds.add(songId)) {
                errors.add(
                    ValidationError(
                        "DUPLICATE_SONG_ID",
                        itemMessage(R.string.backup_warning_item_duplicate, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            }

            val playCount = readNumericField(obj, "play_count", "playCount", "score", "plays")
            if (playCount.present && playCount.value == null) {
                errors.add(
                    ValidationError(
                        "INVALID_PLAY_COUNT",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            } else if ((playCount.value ?: 0L) < 0L) {
                errors.add(
                    ValidationError(
                        "NEGATIVE_PLAY_COUNT",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            }

            val totalDuration = readNumericField(
                obj,
                "total_play_duration_ms",
                "totalPlayDurationMs",
                "totalDuration",
                "total_duration",
                "durationMs",
                "duration_ms"
            )
            if (totalDuration.present && totalDuration.value == null) {
                errors.add(
                    ValidationError(
                        "INVALID_TOTAL_DURATION",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            } else if ((totalDuration.value ?: 0L) < 0L) {
                errors.add(
                    ValidationError(
                        "NEGATIVE_TOTAL_DURATION",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            }

            val lastPlayed = readNumericField(
                obj,
                "last_played_timestamp",
                "lastPlayedTimestamp",
                "lastPlayedAt",
                "last_played_at",
                "timestamp"
            )
            if (lastPlayed.present && lastPlayed.value == null) {
                errors.add(
                    ValidationError(
                        "INVALID_LAST_PLAYED_TIMESTAMP",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            } else if ((lastPlayed.value ?: 0L) < 0L) {
                errors.add(
                    ValidationError(
                        "NEGATIVE_LAST_PLAYED_TIMESTAMP",
                        itemMessage(R.string.backup_warning_item_invalid, i),
                        module = "engagement_stats",
                        severity = Severity.WARNING
                    )
                )
            }
        }
    }

    private fun validatePlaybackHistory(array: com.google.gson.JsonArray, errors: MutableList<ValidationError>) {
        array.forEachIndexed { i, element ->
            if (!element.isJsonObject) return@forEachIndexed
            val obj = element.asJsonObject
            val durationMs = obj.get("durationMs")?.asLong ?: 0
            if (durationMs < 0) {
                errors.add(ValidationError("NEGATIVE_DURATION", itemMessage(R.string.backup_warning_item_invalid, i), module = "playback_history", severity = Severity.WARNING))
            }
        }
    }

    private fun validateArtistImages(array: com.google.gson.JsonArray, errors: MutableList<ValidationError>) {
        array.forEachIndexed { i, element ->
            if (!element.isJsonObject) return@forEachIndexed
            val obj = element.asJsonObject
            val imageUrl = obj.get("imageUrl")?.asString ?: ""
            if (imageUrl.isNotEmpty() && !imageUrl.startsWith("https://")) {
                errors.add(ValidationError("INSECURE_URL", itemMessage(R.string.backup_warning_item_insecure_link, i), module = "artist_images", severity = Severity.WARNING))
            }
            if (imageUrl.length > 2000) {
                errors.add(ValidationError("URL_TOO_LONG", itemMessage(R.string.backup_warning_item_too_long, i), module = "artist_images", severity = Severity.WARNING))
            }
        }
    }

    private fun validateTransitions(array: com.google.gson.JsonArray, errors: MutableList<ValidationError>) {
        array.forEachIndexed { i, element ->
            if (!element.isJsonObject) return@forEachIndexed
            val obj = element.asJsonObject
            val settings = obj.getAsJsonObject("settings")
            if (settings != null) {
                val durationMs = settings.get("durationMs")?.asInt ?: 0
                if (durationMs < 0 || durationMs > 30_000) {
                    errors.add(ValidationError("INVALID_TRANSITION_DURATION", itemMessage(R.string.backup_warning_item_invalid, i), module = "transitions", severity = Severity.WARNING))
                }
            }
        }
    }

    private fun validatePreferenceEntries(jsonElement: com.google.gson.JsonElement, moduleKey: String, errors: MutableList<ValidationError>) {
        if (!jsonElement.isJsonArray) return
        jsonElement.asJsonArray.forEachIndexed { i, element ->
            if (!element.isJsonObject) return@forEachIndexed
            val obj = element.asJsonObject
            val key = obj.get("key")?.asString
            val type = obj.get("type")?.asString
            if (key.isNullOrBlank()) {
                errors.add(ValidationError("MISSING_PREF_KEY", itemMessage(R.string.backup_warning_item_incomplete, i), module = moduleKey, severity = Severity.WARNING))
            }
            if (type == null || type !in VALID_PREF_TYPES) {
                errors.add(ValidationError("INVALID_PREF_TYPE", itemMessage(R.string.backup_warning_item_invalid, i), module = moduleKey, severity = Severity.WARNING))
            }
        }
    }

    private fun readStringField(obj: com.google.gson.JsonObject, vararg keys: String): String? {
        return keys.asSequence()
            .mapNotNull { key ->
                obj.get(key)
                    ?.takeIf { it.isJsonPrimitive }
                    ?.asString
            }
            .firstOrNull()
    }

    private fun readNumericField(obj: com.google.gson.JsonObject, vararg keys: String): NumericFieldResult {
        keys.forEach { key ->
            val primitive = obj.get(key)
                ?.takeIf { it.isJsonPrimitive }
                ?.asJsonPrimitive
                ?: return@forEach
            return when {
                primitive.isNumber -> NumericFieldResult(present = true, value = primitive.asNumber.toLong())
                primitive.isString -> NumericFieldResult(present = true, value = primitive.asString.toLongOrNull())
                else -> NumericFieldResult(present = true, value = null)
            }
        }
        return NumericFieldResult(present = false, value = null)
    }
}
