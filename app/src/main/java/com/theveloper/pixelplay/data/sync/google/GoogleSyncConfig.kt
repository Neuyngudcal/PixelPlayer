package com.theveloper.pixelplay.data.sync.google

import com.theveloper.pixelplay.BuildConfig

/**
 * Configuration constants for lightweight Google Sign-In and Drive AppData settings sync.
 */
object GoogleSyncConfig {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val DRIVE_FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
    const val DRIVE_UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"
    const val SETTINGS_BACKUP_FILE_NAME = "pixelplay_settings_sync.pxpl"
    const val SETTINGS_BACKUP_MIME_TYPE = "application/octet-stream"
    const val MAX_REMOTE_SYNC_BYTES = 10L * 1024L * 1024L

    val webClientId: String
        get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()

    val isConfigured: Boolean
        get() = webClientId.isNotEmpty() && !webClientId.startsWith("YOUR_")
}
