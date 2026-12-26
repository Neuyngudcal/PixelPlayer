package com.theveloper.pixelplay.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Never receives anything. [LauncherIconSync] toggles this component to tell launchers that the
 * package changed, so that they draw the app icon again.
 */
class LauncherIconRefreshMarker : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
