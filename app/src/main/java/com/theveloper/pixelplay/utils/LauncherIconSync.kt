package com.theveloper.pixelplay.utils

import android.app.UiModeManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.provider.Settings
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.theveloper.pixelplay.data.worker.LauncherIconWorker
import timber.log.Timber
import java.time.Duration
import java.time.LocalTime

/**
 * Keeps the launcher icon in step with the system dark theme.
 *
 * The icon has a light and a dark version, but launchers cache the one they drew when the app was
 * installed. They draw it again when the package changes, so this toggles [LauncherIconRefreshMarker],
 * a component that does nothing else.
 *
 * Android does not tell a stopped app about a theme change. Two background jobs cover that: one runs
 * when a dark theme setting is written, the other at the times of the dark theme schedule.
 */
object LauncherIconSync {
    private const val PREFERENCES_NAME = "launcher_icon_preferences"
    private const val KEY_IS_NIGHT = "drawn_for_night"
    private const val KEY_INSTALL_TIME = "drawn_for_install"

    private const val WORK_ON_SETTING_CHANGE = "launcher_icon_setting_change"
    private const val WORK_ON_SCHEDULE = "launcher_icon_schedule"

    // Not in the public API. A device without one of these keys never writes it, so the job simply
    // does not run for that key.
    private val NIGHT_MODE_SETTINGS = listOf(
        "ui_night_mode",
        "ui_night_mode_override_on",
        "ui_night_mode_override_off",
        "dark_theme_custom_start_time",
        "dark_theme_custom_end_time",
    )

    /** Refreshes the icon if it is out of date and schedules the next background checks. */
    @Synchronized
    fun sync(context: Context) {
        try {
            refreshIfOutdated(context)
            scheduleChecks(context)
        } catch (e: Exception) {
            // The icon is cosmetic: never let it break app start.
            Timber.w(e, "Could not sync the launcher icon")
        }
    }

    /** False for the many configuration changes, such as a rotation, that leave the icon correct. */
    fun isOutdated(context: Context): Boolean {
        val preferences = preferences(context)
        return !preferences.contains(KEY_IS_NIGHT) ||
            preferences.getBoolean(KEY_IS_NIGHT, false) != isSystemNight() ||
            // Launchers draw the icon again on an update, in the theme of that moment.
            preferences.getLong(KEY_INSTALL_TIME, 0L) != installTime(context)
    }

    private fun refreshIfOutdated(context: Context) {
        if (!isOutdated(context)) return
        val isNight = isSystemNight()
        val marker = ComponentName(context, LauncherIconRefreshMarker::class.java)
        val packageManager = context.packageManager
        val isEnabled = packageManager.getComponentEnabledSetting(marker) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        packageManager.setComponentEnabledSetting(
            marker,
            if (isEnabled) {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            },
            PackageManager.DONT_KILL_APP,
        )
        preferences(context).edit {
            putBoolean(KEY_IS_NIGHT, isNight)
            putLong(KEY_INSTALL_TIME, installTime(context))
        }
        Timber.d("Launcher icon refreshed (night=%s)", isNight)
    }

    private fun scheduleChecks(context: Context) {
        val workManager = WorkManager.getInstance(context)

        val constraints = Constraints.Builder()
            .apply {
                NIGHT_MODE_SETTINGS.forEach { key ->
                    addContentUriTrigger(Settings.Secure.getUriFor(key), false)
                }
            }
            .setTriggerContentUpdateDelay(Duration.ofSeconds(1))
            .setTriggerContentMaxDelay(Duration.ofSeconds(5))
            .build()
        // REPLACE also when called from the worker itself: the icon is already up to date by then.
        workManager.enqueueUniqueWork(
            WORK_ON_SETTING_CHANGE,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<LauncherIconWorker>().setConstraints(constraints).build(),
        )

        val uiModeManager = context.getSystemService(UiModeManager::class.java)
        val delay = nextNightCheckDelay(
            nightMode = uiModeManager.nightMode,
            isNight = isSystemNight(),
            now = LocalTime.now(),
            start = uiModeManager.customNightModeStart,
            end = uiModeManager.customNightModeEnd,
        )
        if (delay == null) {
            workManager.cancelUniqueWork(WORK_ON_SCHEDULE)
        } else {
            workManager.enqueueUniqueWork(
                WORK_ON_SCHEDULE,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<LauncherIconWorker>().setInitialDelay(delay).build(),
            )
        }
    }

    // Read from the system resources: with an app language set, the application context keeps the
    // night mode it was created with (see AppLocaleManager.wrapContext).
    private fun isSystemNight(): Boolean =
        Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    private fun installTime(context: Context): Long =
        context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime

    // Device state read and written under a lock, not a user setting for the in-app backup.
    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE) // Legacy: synchronous device state
}

private const val SECONDS_PER_DAY = 24 * 60 * 60
private val SCHEDULE_MARGIN = Duration.ofMinutes(1)
private val MIN_RECHECK_DELAY = Duration.ofMinutes(15)
private val SUNSET_RECHECK_DELAY = Duration.ofHours(1)

/**
 * How long to wait before checking the system theme again, or null when only a setting change can
 * alter it.
 */
internal fun nextNightCheckDelay(
    nightMode: Int,
    isNight: Boolean,
    now: LocalTime,
    start: LocalTime,
    end: LocalTime,
): Duration? = when (nightMode) {
    // The sunset and sunrise times are not available to apps.
    UiModeManager.MODE_NIGHT_AUTO -> SUNSET_RECHECK_DELAY
    UiModeManager.MODE_NIGHT_CUSTOM -> {
        val untilNextSwitch = minOf(secondsUntil(now, start), secondsUntil(now, end))
        val nextSwitch = Duration.ofSeconds(untilNextSwitch.toLong()) + SCHEDULE_MARGIN
        val isNightOnSchedule = secondsUntil(now, end) < secondsUntil(now, start)
        if (isNight == isNightOnSchedule) {
            nextSwitch
        } else {
            // Android may hold a scheduled switch back until the screen turns off, or the user
            // overrode it. Wait longer each time, so an override does not wake the app all night.
            val sinceLastSwitch = minOf(secondsSince(now, start), secondsSince(now, end))
            minOf(nextSwitch, maxOf(MIN_RECHECK_DELAY, Duration.ofSeconds(sinceLastSwitch.toLong())))
        }
    }
    else -> null
}

private fun secondsSince(now: LocalTime, time: LocalTime): Int =
    Math.floorMod(now.toSecondOfDay() - time.toSecondOfDay(), SECONDS_PER_DAY)

private fun secondsUntil(now: LocalTime, time: LocalTime): Int =
    SECONDS_PER_DAY - secondsSince(now, time)
