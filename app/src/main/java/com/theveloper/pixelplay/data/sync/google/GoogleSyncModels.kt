package com.theveloper.pixelplay.data.sync.google

import android.app.PendingIntent
import androidx.compose.runtime.Immutable
import com.theveloper.pixelplay.data.backup.model.BackupSection
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class GoogleAccountProfile(
    val email: String,
    val displayName: String,
    val avatarUrl: String?
)

@Immutable
data class GoogleRemoteBackupInfo(
    val fileId: String,
    val modifiedTimeMs: Long,
    val sizeBytes: Long
)

@Immutable
data class GoogleRemoteRestorePreview(
    val remoteInfo: GoogleRemoteBackupInfo,
    val deviceName: String,
    val appVersion: String,
    val createdAtMs: Long,
    val sections: ImmutableList<BackupSection>,
    val warnings: ImmutableList<String>
)

enum class GoogleSyncPhase {
    IDLE,
    SIGNING_IN,
    AUTHORIZING_DRIVE,
    SYNCING_UP,
    INSPECTING_REMOTE,
    RESTORING,
    SIGNING_OUT
}

@Immutable
data class GoogleSyncState(
    val isConfigured: Boolean = GoogleSyncConfig.isConfigured,
    val account: GoogleAccountProfile? = null,
    val isDriveAuthorized: Boolean = false,
    val includePlaylistsAndFavorites: Boolean = false,
    val autoSyncEnabled: Boolean = false,
    val lastSyncedAtMs: Long? = null,
    val remoteBackupInfo: GoogleRemoteBackupInfo? = null,
    val pendingRestorePreview: GoogleRemoteRestorePreview? = null,
    val phase: GoogleSyncPhase = GoogleSyncPhase.IDLE,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val isBusy: Boolean
        get() = phase != GoogleSyncPhase.IDLE
}

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class ResolutionRequired(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Failed(val message: String) : DriveAuthOutcome
}
