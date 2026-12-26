package com.theveloper.pixelplay.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.theveloper.pixelplay.utils.LauncherIconSync
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Updates the launcher icon after a dark theme change that happened while the app was closed. */
@HiltWorker
class LauncherIconWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        LauncherIconSync.sync(appContext)
        return Result.success()
    }
}
