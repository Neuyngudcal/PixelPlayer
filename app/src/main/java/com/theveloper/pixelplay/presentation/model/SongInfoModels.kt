package com.theveloper.pixelplay.presentation.model

import androidx.compose.runtime.Immutable

@Immutable
data class SongLocationInfo(
    val label: String,
    val value: String,
    val isCloud: Boolean,
)

enum class ToneTarget {
    Ringtone,
    Notification,
    Alarm,
}

@Immutable
sealed interface ToneActionResult {
    @Immutable
    data class Success(val message: String) : ToneActionResult

    @Immutable
    data class NeedsSystemWritePermission(val message: String) : ToneActionResult

    @Immutable
    data class Error(val message: String) : ToneActionResult
}
