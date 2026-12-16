package com.theveloper.pixelplay.data.sync.google

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

class GoogleSettingsAutoSyncWorkerTest {

    private val context: Context = mockk(relaxed = true)
    private val workerParams: WorkerParameters = mockk(relaxed = true)
    private val authManager: GoogleAccountAuthManager = mockk(relaxed = true)
    private val syncRepository: GoogleSettingsSyncRepository = mockk(relaxed = true)

    private val accountFlow = MutableStateFlow<GoogleAccountProfile?>(null)
    private val autoSyncEnabledFlow = MutableStateFlow(false)

    private lateinit var worker: GoogleSettingsAutoSyncWorker

    @BeforeEach
    fun setUp() {
        every { workerParams.runAttemptCount } returns 0
        every { authManager.accountFlow } returns accountFlow
        every { authManager.autoSyncEnabledFlow } returns autoSyncEnabledFlow
        worker = GoogleSettingsAutoSyncWorker(
            appContext = context,
            workerParams = workerParams,
            authManager = authManager,
            syncRepository = syncRepository
        )
    }

    @Test
    fun `doWork succeeds immediately without Drive call when signed out or auto-sync disabled`() = runTest {
        val signedOutResult = worker.doWork()
        assertThat(signedOutResult).isEqualTo(ListenableWorker.Result.success())
        coVerify(exactly = 0) { authManager.trySilentDriveAccess() }

        accountFlow.value = GoogleAccountProfile("user@example.com", "User", null)
        val disabledResult = worker.doWork()
        assertThat(disabledResult).isEqualTo(ListenableWorker.Result.success())
        coVerify(exactly = 0) { authManager.trySilentDriveAccess() }
    }

    @Test
    fun `doWork skips gracefully when silent Drive token is unavailable`() = runTest {
        accountFlow.value = GoogleAccountProfile("user@example.com", "User", null)
        autoSyncEnabledFlow.value = true
        coEvery { authManager.trySilentDriveAccess() } returns null

        val result = worker.doWork()

        assertThat(result).isEqualTo(ListenableWorker.Result.success())
        coVerify(exactly = 0) { syncRepository.syncToGoogleIfChanged(any()) }
    }

    @Test
    fun `doWork syncs when silent token succeeds and retries transient IO errors`() = runTest {
        accountFlow.value = GoogleAccountProfile("user@example.com", "User", null)
        autoSyncEnabledFlow.value = true
        coEvery { authManager.trySilentDriveAccess() } returns "silent-token"
        coEvery { syncRepository.syncToGoogleIfChanged("silent-token") } returns Result.success(true)

        val okResult = worker.doWork()
        assertThat(okResult).isEqualTo(ListenableWorker.Result.success())
        coVerify(exactly = 1) { syncRepository.syncToGoogleIfChanged("silent-token") }

        coEvery { syncRepository.syncToGoogleIfChanged("silent-token") } returns Result.failure(
            IOException("timeout")
        )
        val retryResult = worker.doWork()
        assertThat(retryResult).isEqualTo(ListenableWorker.Result.retry())
    }
}
