package com.theveloper.pixelplay.data.sync.google

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.io.IOException

/**
 * Periodically uploads changed PixelPlayer settings to Google Drive AppData when the user is
 * signed in, has enabled background auto-sync, and silent Drive authorization is available.
 */
@HiltWorker
class GoogleSettingsAutoSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val authManager: GoogleAccountAuthManager,
    private val syncRepository: GoogleSettingsSyncRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (authManager.accountFlow.value == null || !authManager.autoSyncEnabledFlow.value) {
            return Result.success()
        }

        val accessToken = authManager.trySilentDriveAccess() ?: run {
            Timber.d("Skipping background settings sync: silent Drive access unavailable")
            return Result.success()
        }

        val syncResult = syncRepository.syncToGoogleIfChanged(accessToken)
        return syncResult.fold(
            onSuccess = { uploaded ->
                Timber.d("Background settings sync finished (uploaded=%s)", uploaded)
                Result.success()
            },
            onFailure = { error ->
                if (error is GoogleDriveHttpException && error.statusCode == 401) {
                    Timber.w(error, "Background settings sync token expired; stopping retries")
                    Result.success()
                } else if (error is IOException && runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Timber.w(error, "Transient failure in background settings sync; retrying")
                    Result.retry()
                } else {
                    Timber.e(error, "Background settings sync failed")
                    Result.failure()
                }
            }
        )
    }

    private companion object {
        const val MAX_RETRY_ATTEMPTS = 3
    }
}
