package com.theveloper.pixelplay.presentation.viewmodel

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.backup.model.RestoreResult
import com.theveloper.pixelplay.data.sync.google.DriveAuthOutcome
import com.theveloper.pixelplay.data.sync.google.GoogleAccountAuthManager
import com.theveloper.pixelplay.data.sync.google.GoogleAccountProfile
import com.theveloper.pixelplay.data.sync.google.GoogleRemoteBackupInfo
import com.theveloper.pixelplay.data.sync.google.GoogleRemoteRestorePreview
import com.theveloper.pixelplay.data.sync.google.GoogleSettingsAutoSyncScheduler
import com.theveloper.pixelplay.data.sync.google.GoogleSettingsSyncRepository
import com.theveloper.pixelplay.data.sync.google.GoogleSyncConfig
import com.theveloper.pixelplay.data.sync.google.GoogleSyncPhase
import com.theveloper.pixelplay.data.sync.google.GoogleSyncState
import com.theveloper.pixelplay.data.sync.google.NoRemoteSettingsBackupException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class PendingDriveAction {
    SYNC_UP,
    PREVIEW_RESTORE,
    RESTORE,
    REFRESH_INFO
}

@HiltViewModel
class AccountsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val authManager: GoogleAccountAuthManager,
    private val syncRepository: GoogleSettingsSyncRepository,
    private val autoSyncScheduler: GoogleSettingsAutoSyncScheduler
) : ViewModel() {

    private val _phaseFlow = MutableStateFlow(GoogleSyncPhase.IDLE)
    private val _statusMessageFlow = MutableStateFlow<String?>(null)
    private val _errorMessageFlow = MutableStateFlow<String?>(null)
    private val _pendingRestorePreviewFlow = MutableStateFlow<GoogleRemoteRestorePreview?>(null)
    private var pendingDriveAction: PendingDriveAction? = null

    private val _uiState = MutableStateFlow(
        GoogleSyncState(
            isConfigured = GoogleSyncConfig.isConfigured,
            account = authManager.accountFlow.value,
            isDriveAuthorized = authManager.isDriveAuthorizedFlow.value,
            includePlaylistsAndFavorites = authManager.includePlaylistsAndFavoritesFlow.value,
            autoSyncEnabled = authManager.autoSyncEnabledFlow.value,
            lastSyncedAtMs = authManager.lastSyncedAtMsFlow.value,
            remoteBackupInfo = syncRepository.remoteBackupInfoFlow.value
        )
    )
    val uiState: StateFlow<GoogleSyncState> = _uiState.asStateFlow()

    private val _driveConsentEvent = MutableSharedFlow<PendingIntent>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val driveConsentEvent: SharedFlow<PendingIntent> = _driveConsentEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            val accountSnapshotFlow = combine(
                authManager.accountFlow,
                authManager.isDriveAuthorizedFlow,
                authManager.includePlaylistsAndFavoritesFlow,
                authManager.autoSyncEnabledFlow,
                authManager.lastSyncedAtMsFlow
            ) { account, isAuthorized, includePlaylists, autoSync, lastSynced ->
                AccountSnapshot(account, isAuthorized, includePlaylists, autoSync, lastSynced)
            }
            val syncSnapshotFlow = combine(
                syncRepository.remoteBackupInfoFlow,
                _pendingRestorePreviewFlow,
                _phaseFlow,
                _statusMessageFlow,
                _errorMessageFlow
            ) { remoteInfo, restorePreview, phase, status, error ->
                SyncUiSnapshot(remoteInfo, restorePreview, phase, status, error)
            }
            combine(accountSnapshotFlow, syncSnapshotFlow) { accountSnapshot, syncSnapshot ->
                GoogleSyncState(
                    isConfigured = GoogleSyncConfig.isConfigured,
                    account = accountSnapshot.account,
                    isDriveAuthorized = accountSnapshot.isAuthorized,
                    includePlaylistsAndFavorites = accountSnapshot.includePlaylists,
                    autoSyncEnabled = accountSnapshot.autoSync,
                    lastSyncedAtMs = accountSnapshot.lastSynced,
                    remoteBackupInfo = syncSnapshot.remoteInfo,
                    pendingRestorePreview = syncSnapshot.restorePreview,
                    phase = syncSnapshot.phase,
                    statusMessage = syncSnapshot.status,
                    errorMessage = syncSnapshot.error
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun signIn(activityContext: Context) {
        if (_phaseFlow.value != GoogleSyncPhase.IDLE) return
        viewModelScope.launch {
            _errorMessageFlow.value = null
            _statusMessageFlow.value = null
            _phaseFlow.value = GoogleSyncPhase.SIGNING_IN

            val signInResult = authManager.signInWithGoogle(activityContext)
            signInResult.onSuccess { profile ->
                _statusMessageFlow.value = appContext.getString(
                    R.string.google_sync_status_signed_in_fmt,
                    profile.email
                )
                executeWithDriveAuth(
                    activityContext = activityContext,
                    action = PendingDriveAction.REFRESH_INFO
                )
            }.onFailure { error ->
                _phaseFlow.value = GoogleSyncPhase.IDLE
                _errorMessageFlow.value = error.message
                    ?: appContext.getString(R.string.google_sync_error_sign_in_failed)
            }
        }
    }

    fun syncNow(activityContext: Context) {
        if (_phaseFlow.value != GoogleSyncPhase.IDLE) return
        if (authManager.accountFlow.value == null) {
            _errorMessageFlow.value = appContext.getString(R.string.google_sync_error_sign_in_required)
            return
        }
        viewModelScope.launch {
            _errorMessageFlow.value = null
            _statusMessageFlow.value = null
            executeWithDriveAuth(
                activityContext = activityContext,
                action = PendingDriveAction.SYNC_UP
            )
        }
    }

    fun prepareRestorePreview(activityContext: Context) {
        if (_phaseFlow.value != GoogleSyncPhase.IDLE) return
        if (authManager.accountFlow.value == null) {
            _errorMessageFlow.value = appContext.getString(R.string.google_sync_error_sign_in_required)
            return
        }
        viewModelScope.launch {
            _errorMessageFlow.value = null
            _statusMessageFlow.value = null
            _pendingRestorePreviewFlow.value = null
            executeWithDriveAuth(
                activityContext = activityContext,
                action = PendingDriveAction.PREVIEW_RESTORE
            )
        }
    }

    fun dismissRestorePreview() {
        _pendingRestorePreviewFlow.value = null
    }

    fun confirmRestoreFromGoogle(activityContext: Context) {
        _pendingRestorePreviewFlow.value = null
        restoreFromGoogle(activityContext)
    }

    fun restoreFromGoogle(activityContext: Context) {
        if (_phaseFlow.value != GoogleSyncPhase.IDLE) return
        if (authManager.accountFlow.value == null) {
            _errorMessageFlow.value = appContext.getString(R.string.google_sync_error_sign_in_required)
            return
        }
        viewModelScope.launch {
            _errorMessageFlow.value = null
            _statusMessageFlow.value = null
            executeWithDriveAuth(
                activityContext = activityContext,
                action = PendingDriveAction.RESTORE
            )
        }
    }

    fun onDriveConsentResult(activityContext: Context, resultCode: Int, data: Intent?) {
        val action = pendingDriveAction
        pendingDriveAction = null

        if (resultCode != Activity.RESULT_OK) {
            _phaseFlow.value = GoogleSyncPhase.IDLE
            if (action != PendingDriveAction.REFRESH_INFO) {
                _errorMessageFlow.value =
                    appContext.getString(R.string.google_sync_error_drive_auth_cancelled)
            }
            return
        }

        when (val outcome = authManager.handleDriveAuthorizationResult(activityContext, data)) {
            is DriveAuthOutcome.Authorized -> {
                if (action == null) {
                    _phaseFlow.value = GoogleSyncPhase.IDLE
                    return
                }
                viewModelScope.launch {
                    runDriveAction(action, outcome.accessToken)
                }
            }
            is DriveAuthOutcome.ResolutionRequired -> {
                pendingDriveAction = action
                _driveConsentEvent.tryEmit(outcome.pendingIntent)
            }
            is DriveAuthOutcome.Failed -> {
                _phaseFlow.value = GoogleSyncPhase.IDLE
                if (action != PendingDriveAction.REFRESH_INFO) {
                    _errorMessageFlow.value = outcome.message
                }
            }
        }
    }

    fun setIncludePlaylistsAndFavorites(enabled: Boolean) {
        authManager.setIncludePlaylistsAndFavorites(enabled)
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        authManager.setAutoSyncEnabled(enabled)
        if (enabled && authManager.accountFlow.value != null) {
            autoSyncScheduler.schedulePeriodicSync()
        } else {
            autoSyncScheduler.cancelPeriodicSync()
        }
    }

    fun signOut(activityContext: Context) {
        if (_phaseFlow.value != GoogleSyncPhase.IDLE) return
        viewModelScope.launch {
            pendingDriveAction = null
            _pendingRestorePreviewFlow.value = null
            _errorMessageFlow.value = null
            _statusMessageFlow.value = null
            _phaseFlow.value = GoogleSyncPhase.SIGNING_OUT

            autoSyncScheduler.cancelPeriodicSync()
            authManager.signOut(activityContext)
            syncRepository.clearRemoteInfoCache()

            _phaseFlow.value = GoogleSyncPhase.IDLE
            _statusMessageFlow.value = appContext.getString(R.string.google_sync_status_signed_out)
        }
    }

    fun clearFeedback() {
        _statusMessageFlow.value = null
        _errorMessageFlow.value = null
    }

    private suspend fun executeWithDriveAuth(
        activityContext: Context,
        action: PendingDriveAction
    ) {
        _phaseFlow.value = GoogleSyncPhase.AUTHORIZING_DRIVE
        when (val outcome = authManager.requestDriveAppDataAccess(activityContext)) {
            is DriveAuthOutcome.Authorized -> {
                runDriveAction(action, outcome.accessToken)
            }
            is DriveAuthOutcome.ResolutionRequired -> {
                pendingDriveAction = action
                _driveConsentEvent.tryEmit(outcome.pendingIntent)
            }
            is DriveAuthOutcome.Failed -> {
                _phaseFlow.value = GoogleSyncPhase.IDLE
                if (action != PendingDriveAction.REFRESH_INFO) {
                    _errorMessageFlow.value = outcome.message
                }
            }
        }
    }

    private suspend fun runDriveAction(action: PendingDriveAction, accessToken: String) {
        when (action) {
            PendingDriveAction.REFRESH_INFO -> {
                syncRepository.refreshRemoteBackupInfo(accessToken)
                _phaseFlow.value = GoogleSyncPhase.IDLE
            }
            PendingDriveAction.SYNC_UP -> {
                _phaseFlow.value = GoogleSyncPhase.SYNCING_UP
                val result = syncRepository.syncToGoogle(accessToken)
                _phaseFlow.value = GoogleSyncPhase.IDLE
                result.onSuccess {
                    _statusMessageFlow.value = appContext.getString(R.string.google_sync_status_synced)
                }.onFailure { error ->
                    _errorMessageFlow.value = error.message
                        ?: appContext.getString(R.string.google_sync_error_drive_auth_failed)
                }
            }
            PendingDriveAction.PREVIEW_RESTORE -> {
                _phaseFlow.value = GoogleSyncPhase.INSPECTING_REMOTE
                val result = syncRepository.inspectRemoteBackup(accessToken)
                _phaseFlow.value = GoogleSyncPhase.IDLE
                result.onSuccess { preview ->
                    _pendingRestorePreviewFlow.value = preview
                }.onFailure { error ->
                    _errorMessageFlow.value = if (error is NoRemoteSettingsBackupException) {
                        appContext.getString(R.string.google_sync_error_no_remote_backup)
                    } else {
                        error.message
                            ?: appContext.getString(R.string.google_sync_error_drive_auth_failed)
                    }
                }
            }
            PendingDriveAction.RESTORE -> {
                _phaseFlow.value = GoogleSyncPhase.RESTORING
                val result = syncRepository.restoreFromGoogle(accessToken)
                _phaseFlow.value = GoogleSyncPhase.IDLE
                result.onSuccess { restoreResult ->
                    when (restoreResult) {
                        is RestoreResult.Success -> {
                            _statusMessageFlow.value =
                                appContext.getString(R.string.google_sync_status_restored)
                        }
                        is RestoreResult.PartialFailure -> {
                            val summary = restoreResult.failed.values.firstOrNull().orEmpty()
                            _statusMessageFlow.value = appContext.getString(
                                R.string.google_sync_status_restored_partial_fmt,
                                summary
                            )
                        }
                        is RestoreResult.TotalFailure -> {
                            _errorMessageFlow.value = restoreResult.error
                        }
                    }
                }.onFailure { error ->
                    _errorMessageFlow.value = if (error is NoRemoteSettingsBackupException) {
                        appContext.getString(R.string.google_sync_error_no_remote_backup)
                    } else {
                        error.message
                            ?: appContext.getString(R.string.google_sync_error_drive_auth_failed)
                    }
                }
            }
        }
    }

    private data class AccountSnapshot(
        val account: GoogleAccountProfile?,
        val isAuthorized: Boolean,
        val includePlaylists: Boolean,
        val autoSync: Boolean,
        val lastSynced: Long?
    )

    private data class SyncUiSnapshot(
        val remoteInfo: GoogleRemoteBackupInfo?,
        val restorePreview: GoogleRemoteRestorePreview?,
        val phase: GoogleSyncPhase,
        val status: String?,
        val error: String?
    )
}
