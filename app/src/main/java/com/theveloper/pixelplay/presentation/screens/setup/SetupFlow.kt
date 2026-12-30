package com.theveloper.pixelplay.presentation.screens.setup

import android.os.Build
import com.theveloper.pixelplay.presentation.viewmodel.SetupUiState

/** The setup pages, in the order in which they are shown. */
enum class SetupPage {
    WELCOME,
    LANGUAGE,
    PERMISSIONS,
    LIBRARY,
    APPEARANCE,
    FINISH;

    val next: SetupPage? get() = entries.getOrNull(ordinal + 1)
    val previous: SetupPage? get() = entries.getOrNull(ordinal - 1)
}

enum class SetupPermission(val required: Boolean) {
    MEDIA(required = true),
    NOTIFICATIONS(required = true),
    EXACT_ALARMS(required = false),
    BACKGROUND(required = false)
}

/** Older Android versions do not ask for every permission. */
fun setupPermissions(sdkInt: Int): List<SetupPermission> = SetupPermission.entries.filter { permission ->
    when (permission) {
        SetupPermission.NOTIFICATIONS -> sdkInt >= Build.VERSION_CODES.TIRAMISU
        SetupPermission.EXACT_ALARMS -> sdkInt >= Build.VERSION_CODES.S
        SetupPermission.MEDIA, SetupPermission.BACKGROUND -> true
    }
}

fun SetupUiState.isGranted(permission: SetupPermission): Boolean = when (permission) {
    SetupPermission.MEDIA -> mediaPermissionGranted
    SetupPermission.NOTIFICATIONS -> notificationsPermissionGranted
    SetupPermission.EXACT_ALARMS -> alarmsPermissionGranted
    SetupPermission.BACKGROUND -> backgroundUnrestricted
}

/** The permission that still keeps the user from going on, or null. */
fun SetupUiState.missingRequiredPermission(permissions: List<SetupPermission>): SetupPermission? =
    permissions.firstOrNull { it.required && !isGranted(it) }
