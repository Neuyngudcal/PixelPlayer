package com.theveloper.pixelplay.presentation.screens.setup

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import com.theveloper.pixelplay.R

/**
 * Asks for a [SetupPermission] in the way that the system wants for it: a dialog, or a page of the
 * system settings. [onResult] runs after a dialog; pages are covered by the resume of the screen.
 */
@Composable
internal fun rememberSetupPermissionRequester(onResult: () -> Unit): (SetupPermission) -> Unit {
    val context = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<SetupPermission?>(null) }
    // After two refusals Android no longer shows the dialog. Only the app's settings page is left then.
    var refusedForGood by rememberSaveable { mutableStateOf(emptySet<SetupPermission>()) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val asked = pending
        pending = null
        val name = asked?.manifestName()
        val activity = context.findActivity()
        if (!granted && asked != null && name != null && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, name)
        ) {
            refusedForGood = refusedForGood + asked
        }
        onResult()
    }

    return remember(context, launcher) {
        { permission ->
            val name = permission.manifestName()
            when {
                name != null && permission !in refusedForGood -> {
                    pending = permission
                    launcher.launch(name)
                }
                name != null -> context.openSystemPage(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                permission == SetupPermission.EXACT_ALARMS -> context.openExactAlarmPage()
                else -> context.openBackgroundPage()
            }
        }
    }
}

private fun SetupPermission.manifestName(): String? = when (this) {
    SetupPermission.MEDIA -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    SetupPermission.NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.POST_NOTIFICATIONS
    } else {
        null
    }
    SetupPermission.EXACT_ALARMS, SetupPermission.BACKGROUND -> null
}

private fun Context.openExactAlarmPage() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        openSystemPage(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
    }
}

@SuppressLint("BatteryLife")
private fun Context.openBackgroundPage() {
    if (openSystemPage(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, reportFailure = false)) return
    try {
        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, getString(R.string.settings_toast_battery_settings_unavailable), Toast.LENGTH_SHORT).show()
    }
}

/** Some manufacturers leave out one of these pages, or keep other apps from opening it. */
private fun Context.openSystemPage(action: String, reportFailure: Boolean = true): Boolean = try {
    startActivity(Intent(action).setData("package:$packageName".toUri()))
    true
} catch (_: ActivityNotFoundException) {
    if (reportFailure) openAppSettings(failedAction = action)
    false
} catch (_: SecurityException) {
    if (reportFailure) openAppSettings(failedAction = action)
    false
}

private fun Context.openAppSettings(failedAction: String) {
    if (failedAction != Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
        openSystemPage(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
