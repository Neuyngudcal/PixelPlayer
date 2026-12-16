package com.theveloper.pixelplay.presentation.viewmodel

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.MainCoroutineExtension
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.backup.model.BackupSection
import com.theveloper.pixelplay.data.backup.model.RestoreResult
import com.theveloper.pixelplay.data.sync.google.DriveAuthOutcome
import com.theveloper.pixelplay.data.sync.google.GoogleAccountAuthManager
import com.theveloper.pixelplay.data.sync.google.GoogleAccountProfile
import com.theveloper.pixelplay.data.sync.google.GoogleRemoteBackupInfo
import com.theveloper.pixelplay.data.sync.google.GoogleRemoteRestorePreview
import com.theveloper.pixelplay.data.sync.google.GoogleSettingsAutoSyncScheduler
import com.theveloper.pixelplay.data.sync.google.GoogleSettingsSyncRepository
import com.theveloper.pixelplay.data.sync.google.GoogleSyncPhase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainCoroutineExtension::class)
class AccountsViewModelTest {

    private val appContext: Context = mockk(relaxed = true)
    private val activityContext: Context = mockk(relaxed = true)
    private val authManager: GoogleAccountAuthManager = mockk(relaxed = true)
    private val syncRepository: GoogleSettingsSyncRepository = mockk(relaxed = true)
    private val autoSyncScheduler: GoogleSettingsAutoSyncScheduler = mockk(relaxed = true)

    private val accountFlow = MutableStateFlow<GoogleAccountProfile?>(null)
    private val isDriveAuthorizedFlow = MutableStateFlow(false)
    private val includePlaylistsFlow = MutableStateFlow(false)
    private val autoSyncEnabledFlow = MutableStateFlow(false)
    private val lastSyncedFlow = MutableStateFlow<Long?>(null)
    private val remoteInfoFlow = MutableStateFlow<GoogleRemoteBackupInfo?>(null)

    private lateinit var viewModel: AccountsViewModel

    @BeforeEach
    fun setUp() {
        every { authManager.accountFlow } returns accountFlow
        every { authManager.isDriveAuthorizedFlow } returns isDriveAuthorizedFlow
        every { authManager.includePlaylistsAndFavoritesFlow } returns includePlaylistsFlow
        every { authManager.autoSyncEnabledFlow } returns autoSyncEnabledFlow
        every { authManager.lastSyncedAtMsFlow } returns lastSyncedFlow
        every { syncRepository.remoteBackupInfoFlow } returns remoteInfoFlow

        every { appContext.getString(R.string.google_sync_status_synced) } returns "Settings synced"
        every { appContext.getString(R.string.google_sync_status_restored) } returns "Settings restored"
        every { appContext.getString(R.string.google_sync_status_signed_out) } returns "Signed out"
        every { appContext.getString(R.string.google_sync_error_sign_in_required) } returns "Sign in required"

        viewModel = AccountsViewModel(
            appContext = appContext,
            authManager = authManager,
            syncRepository = syncRepository,
            autoSyncScheduler = autoSyncScheduler
        )
    }

    @Test
    fun `setIncludePlaylistsAndFavorites forwards toggle to authManager and updates uiState`() = runTest {
        every { authManager.setIncludePlaylistsAndFavorites(true) } answers {
            includePlaylistsFlow.value = true
        }

        viewModel.setIncludePlaylistsAndFavorites(true)
        advanceUntilIdle()

        verify { authManager.setIncludePlaylistsAndFavorites(true) }
        assertThat(viewModel.uiState.value.includePlaylistsAndFavorites).isTrue()
    }

    @Test
    fun `setAutoSyncEnabled schedules periodic work when signed in and cancels when disabled`() = runTest {
        accountFlow.value = GoogleAccountProfile("user@example.com", "User", null)
        every { authManager.setAutoSyncEnabled(any()) } answers {
            autoSyncEnabledFlow.value = firstArg()
        }

        viewModel.setAutoSyncEnabled(true)
        advanceUntilIdle()

        verify(exactly = 1) { autoSyncScheduler.schedulePeriodicSync() }
        assertThat(viewModel.uiState.value.autoSyncEnabled).isTrue()

        viewModel.setAutoSyncEnabled(false)
        advanceUntilIdle()

        verify(exactly = 1) { autoSyncScheduler.cancelPeriodicSync() }
        assertThat(viewModel.uiState.value.autoSyncEnabled).isFalse()
    }

    @Test
    fun `syncNow requests consent on ResolutionRequired and resumes sync after RESULT_OK`() = runTest {
        accountFlow.value = GoogleAccountProfile("user@example.com", "User", null)
        val consentIntent: PendingIntent = mockk(relaxed = true)
        val resultData: Intent = mockk(relaxed = true)
        coEvery { authManager.requestDriveAppDataAccess(activityContext) } returns
            DriveAuthOutcome.ResolutionRequired(consentIntent)
        every { authManager.handleDriveAuthorizationResult(activityContext, resultData) } returns
            DriveAuthOutcome.Authorized("drive-token-99")
        coEvery { syncRepository.syncToGoogle("drive-token-99") } returns Result.success(
            GoogleRemoteBackupInfo("remote-id", 1234L, 512L)
        )

        viewModel.driveConsentEvent.test {
            viewModel.syncNow(activityContext)
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(consentIntent)

            viewModel.onDriveConsentResult(activityContext, Activity.RESULT_OK, resultData)
            advanceUntilIdle()
        }

        coVerify(exactly = 1) { syncRepository.syncToGoogle("drive-token-99") }
        assertThat(viewModel.uiState.value.phase).isEqualTo(GoogleSyncPhase.IDLE)
        assertThat(viewModel.uiState.value.statusMessage).isEqualTo("Settings synced")
    }

    @Test
    fun `prepareRestorePreview populates pendingRestorePreview and confirmRestoreFromGoogle clears and restores`() = runTest {
        accountFlow.value = GoogleAccountProfile("user@example.com", "User", null)
        val preview = GoogleRemoteRestorePreview(
            remoteInfo = GoogleRemoteBackupInfo("file-p", 2000L, 4096L),
            deviceName = "Google Pixel Tablet",
            appVersion = "1.0.0",
            createdAtMs = 1900L,
            sections = persistentListOf(BackupSection.GLOBAL_SETTINGS),
            warnings = persistentListOf()
        )
        coEvery { authManager.requestDriveAppDataAccess(activityContext) } returns
            DriveAuthOutcome.Authorized("drive-token-1")
        coEvery { syncRepository.inspectRemoteBackup("drive-token-1") } returns Result.success(preview)
        coEvery { syncRepository.restoreFromGoogle("drive-token-1") } returns
            Result.success(RestoreResult.Success)

        viewModel.prepareRestorePreview(activityContext)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.pendingRestorePreview).isEqualTo(preview)
        assertThat(viewModel.uiState.value.phase).isEqualTo(GoogleSyncPhase.IDLE)

        viewModel.confirmRestoreFromGoogle(activityContext)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.pendingRestorePreview).isNull()
        coVerify(exactly = 1) { syncRepository.restoreFromGoogle("drive-token-1") }
        assertThat(viewModel.uiState.value.statusMessage).isEqualTo("Settings restored")
        assertThat(viewModel.uiState.value.errorMessage).isNull()
    }

    @Test
    fun `signOut cancels periodic sync, clears account state and remote info cache`() = runTest {
        accountFlow.value = GoogleAccountProfile("user@example.com", "User", null)
        coEvery { authManager.signOut(activityContext) } coAnswers {
            accountFlow.value = null
            isDriveAuthorizedFlow.value = false
            autoSyncEnabledFlow.value = false
        }

        viewModel.signOut(activityContext)
        advanceUntilIdle()

        verify(exactly = 1) { autoSyncScheduler.cancelPeriodicSync() }
        coVerify(exactly = 1) { authManager.signOut(activityContext) }
        verify(exactly = 1) { syncRepository.clearRemoteInfoCache() }
        assertThat(viewModel.uiState.value.account).isNull()
        assertThat(viewModel.uiState.value.statusMessage).isEqualTo("Signed out")
    }
}
