package com.theveloper.pixelplay.data.sync.google

import android.content.Context
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.security.SecureSharedPreferencesFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles Google Account sign-in via Credential Manager and incremental Drive AppData
 * OAuth authorization via Play Services [Identity.getAuthorizationClient].
 */
@Singleton
class GoogleAccountAuthManager @Inject constructor(
    @ApplicationContext private val appContext: Context
) {
    private val prefs = SecureSharedPreferencesFactory.create(appContext, PREFS_NAME)

    private val _accountFlow = MutableStateFlow(loadSavedAccount())
    val accountFlow: StateFlow<GoogleAccountProfile?> = _accountFlow.asStateFlow()

    private val _includePlaylistsAndFavoritesFlow = MutableStateFlow(
        prefs.getBoolean(KEY_INCLUDE_PLAYLISTS_AND_FAVORITES, false)
    )
    val includePlaylistsAndFavoritesFlow: StateFlow<Boolean> =
        _includePlaylistsAndFavoritesFlow.asStateFlow()

    private val _autoSyncEnabledFlow = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_SYNC_ENABLED, false)
    )
    val autoSyncEnabledFlow: StateFlow<Boolean> = _autoSyncEnabledFlow.asStateFlow()

    private val _lastSyncedAtMsFlow = MutableStateFlow(
        prefs.getLong(KEY_LAST_SYNCED_AT_MS, 0L).takeIf { it > 0L }
    )
    val lastSyncedAtMsFlow: StateFlow<Long?> = _lastSyncedAtMsFlow.asStateFlow()

    // Kept in memory only so OAuth access tokens are never written to disk.
    @Volatile
    private var cachedDriveAccessToken: String? = null

    private val _isDriveAuthorizedFlow = MutableStateFlow(false)
    val isDriveAuthorizedFlow: StateFlow<Boolean> = _isDriveAuthorizedFlow.asStateFlow()

    suspend fun signInWithGoogle(activityContext: Context): Result<GoogleAccountProfile> {
        val webClientId = GoogleSyncConfig.webClientId
        if (!GoogleSyncConfig.isConfigured) {
            return Result.failure(
                IllegalStateException(appContext.getString(R.string.google_sync_error_not_configured))
            )
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            val googleCredential = GoogleIdTokenCredential.createFrom(response.credential.data)
            val email = googleCredential.id
            val displayName = googleCredential.displayName
                ?.takeIf { it.isNotBlank() }
                ?: email.substringBefore('@')
            val avatarUrl = googleCredential.profilePictureUri?.toString()

            val profile = GoogleAccountProfile(
                email = email,
                displayName = displayName,
                avatarUrl = avatarUrl
            )
            saveAccount(profile)
            Result.success(profile)
        } catch (e: GetCredentialCancellationException) {
            Timber.d(e, "Google Sign-In cancelled by user")
            Result.failure(
                IllegalStateException(appContext.getString(R.string.google_sync_error_sign_in_cancelled))
            )
        } catch (e: NoCredentialException) {
            Timber.w(e, "No Google credential available on device")
            Result.failure(
                IllegalStateException(appContext.getString(R.string.google_sync_error_no_account))
            )
        } catch (e: GetCredentialException) {
            Timber.w(e, "Google Sign-In failed")
            Result.failure(
                IllegalStateException(
                    e.errorMessage?.toString()
                        ?: appContext.getString(R.string.google_sync_error_sign_in_failed)
                )
            )
        } catch (e: Exception) {
            Timber.e(e, "Unexpected Google Sign-In failure")
            Result.failure(
                IllegalStateException(
                    e.message ?: appContext.getString(R.string.google_sync_error_sign_in_failed)
                )
            )
        }
    }

    suspend fun requestDriveAppDataAccess(activityContext: Context): DriveAuthOutcome {
        cachedDriveAccessToken?.let { existing ->
            return DriveAuthOutcome.Authorized(existing)
        }

        return try {
            val authRequest = AuthorizationRequest.Builder()
                .setRequestedScopes(listOf(Scope(GoogleSyncConfig.DRIVE_APPDATA_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(activityContext)
                .authorize(authRequest)
                .await()

            val pendingIntent = result.pendingIntent
            if (result.hasResolution() && pendingIntent != null) {
                DriveAuthOutcome.ResolutionRequired(pendingIntent)
            } else {
                val token = result.accessToken?.takeIf { it.isNotBlank() }
                if (token != null) {
                    cachedDriveAccessToken = token
                    _isDriveAuthorizedFlow.value = true
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Failed(
                        appContext.getString(R.string.google_sync_error_drive_token_missing)
                    )
                }
            }
        } catch (e: Exception) {
            Timber.w(e, "Drive AppData authorization failed")
            DriveAuthOutcome.Failed(
                e.message ?: appContext.getString(R.string.google_sync_error_drive_auth_failed)
            )
        }
    }

    fun handleDriveAuthorizationResult(activityContext: Context, data: Intent?): DriveAuthOutcome {
        if (data == null) {
            return DriveAuthOutcome.Failed(
                appContext.getString(R.string.google_sync_error_drive_auth_cancelled)
            )
        }
        return try {
            val authResult = Identity.getAuthorizationClient(activityContext)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken?.takeIf { it.isNotBlank() }
            if (token != null) {
                cachedDriveAccessToken = token
                _isDriveAuthorizedFlow.value = true
                DriveAuthOutcome.Authorized(token)
            } else {
                DriveAuthOutcome.Failed(
                    appContext.getString(R.string.google_sync_error_drive_token_missing)
                )
            }
        } catch (e: Exception) {
            Timber.w(e, "Failed parsing Drive authorization result")
            DriveAuthOutcome.Failed(
                e.message ?: appContext.getString(R.string.google_sync_error_drive_auth_failed)
            )
        }
    }

    suspend fun trySilentDriveAccess(): String? {
        return when (val outcome = requestDriveAppDataAccess(appContext)) {
            is DriveAuthOutcome.Authorized -> outcome.accessToken
            is DriveAuthOutcome.ResolutionRequired,
            is DriveAuthOutcome.Failed -> null
        }
    }

    fun invalidateDriveToken() {
        cachedDriveAccessToken = null
        _isDriveAuthorizedFlow.value = false
    }

    fun setIncludePlaylistsAndFavorites(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_PLAYLISTS_AND_FAVORITES, enabled).apply()
        _includePlaylistsAndFavoritesFlow.value = enabled
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC_ENABLED, enabled).apply()
        _autoSyncEnabledFlow.value = enabled
    }

    fun lastSyncedPayloadSha256(): String? {
        return prefs.getString(KEY_LAST_SYNCED_HASH, null)?.takeIf { it.isNotBlank() }
    }

    fun recordSyncTimestamp(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_SYNCED_AT_MS, timestampMs).apply()
        _lastSyncedAtMsFlow.value = timestampMs
    }

    fun recordSyncResult(timestampMs: Long, payloadSha256: String) {
        prefs.edit()
            .putLong(KEY_LAST_SYNCED_AT_MS, timestampMs)
            .putString(KEY_LAST_SYNCED_HASH, payloadSha256)
            .apply()
        _lastSyncedAtMsFlow.value = timestampMs
    }

    suspend fun signOut(activityContext: Context) {
        try {
            CredentialManager.create(activityContext)
                .clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Timber.d(e, "CredentialManager clearCredentialState completed with non-fatal error")
        }
        cachedDriveAccessToken = null
        _isDriveAuthorizedFlow.value = false
        _accountFlow.value = null
        _autoSyncEnabledFlow.value = false
        _lastSyncedAtMsFlow.value = null
        prefs.edit()
            .remove(KEY_EMAIL)
            .remove(KEY_DISPLAY_NAME)
            .remove(KEY_AVATAR_URL)
            .remove(KEY_AUTO_SYNC_ENABLED)
            .remove(KEY_LAST_SYNCED_AT_MS)
            .remove(KEY_LAST_SYNCED_HASH)
            .apply()
    }

    private fun saveAccount(profile: GoogleAccountProfile) {
        prefs.edit()
            .putString(KEY_EMAIL, profile.email)
            .putString(KEY_DISPLAY_NAME, profile.displayName)
            .apply {
                if (profile.avatarUrl != null) {
                    putString(KEY_AVATAR_URL, profile.avatarUrl)
                } else {
                    remove(KEY_AVATAR_URL)
                }
            }
            .apply()
        _accountFlow.value = profile
    }

    private fun loadSavedAccount(): GoogleAccountProfile? {
        val email = prefs.getString(KEY_EMAIL, null)?.takeIf { it.isNotBlank() } ?: return null
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null)
            ?.takeIf { it.isNotBlank() }
            ?: email.substringBefore('@')
        val avatarUrl = prefs.getString(KEY_AVATAR_URL, null)
        return GoogleAccountProfile(
            email = email,
            displayName = displayName,
            avatarUrl = avatarUrl
        )
    }

    private companion object {
        const val PREFS_NAME = "google_settings_sync_prefs"
        const val KEY_EMAIL = "account_email"
        const val KEY_DISPLAY_NAME = "account_display_name"
        const val KEY_AVATAR_URL = "account_avatar_url"
        const val KEY_INCLUDE_PLAYLISTS_AND_FAVORITES = "include_playlists_and_favorites"
        const val KEY_AUTO_SYNC_ENABLED = "auto_sync_enabled"
        const val KEY_LAST_SYNCED_AT_MS = "last_synced_at_ms"
        const val KEY_LAST_SYNCED_HASH = "last_synced_payload_sha256"
    }
}
