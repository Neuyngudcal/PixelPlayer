package com.theveloper.pixelplay.data.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.theveloper.pixelplay.R

@Immutable
enum class FolderSource(val storageKey: String, @StringRes val displayNameRes: Int) {
    INTERNAL("internal", R.string.library_storage_internal),
    SD_CARD("sd_card", R.string.library_storage_sd_card);

    companion object {
        fun fromStorageKey(rawValue: String?): FolderSource =
            entries.firstOrNull { it.storageKey == rawValue } ?: INTERNAL
    }
}
