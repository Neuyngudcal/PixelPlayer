package com.theveloper.pixelplay.data.sync.google

import android.content.Context
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.backup.BackupManager
import com.theveloper.pixelplay.data.backup.format.BackupFormatDetector
import com.theveloper.pixelplay.data.backup.model.BackupManifest
import com.theveloper.pixelplay.data.backup.model.BackupSection
import com.theveloper.pixelplay.data.backup.model.DeviceInfo
import com.theveloper.pixelplay.data.backup.model.RestorePlan
import com.theveloper.pixelplay.data.backup.model.RestoreResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class GoogleSettingsSyncRepositoryTest {

    @TempDir
    lateinit var tempCacheDir: File

    private val context: Context = mockk(relaxed = true)
    private val authManager: GoogleAccountAuthManager = mockk(relaxed = true)
    private val driveClient: GoogleDriveAppDataClient = mockk(relaxed = true)
    private val backupManager: BackupManager = mockk(relaxed = true)

    private val includePlaylistsFlow = MutableStateFlow(false)
    private var lastUriFile: File? = null

    private lateinit var repository: GoogleSettingsSyncRepository

    @BeforeEach
    fun setUp() {
        mockkStatic(Uri::class)
        every { Uri.fromFile(any()) } answers {
            lastUriFile = firstArg<File>()
            mockk(relaxed = true)
        }
        every { context.cacheDir } returns tempCacheDir
        every { authManager.includePlaylistsAndFavoritesFlow } returns includePlaylistsFlow
        every { authManager.lastSyncedPayloadSha256() } returns null

        repository = GoogleSettingsSyncRepository(
            context = context,
            authManager = authManager,
            driveClient = driveClient,
            backupManager = backupManager
        )
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(Uri::class)
    }

    private fun buildPxplBytes(manifestJson: String, moduleJson: String): ByteArray {
        val raw = ByteArrayOutputStream()
        raw.write(BackupFormatDetector.PXPL_MAGIC)
        ZipOutputStream(raw).use { zip ->
            zip.putNextEntry(ZipEntry(BackupManifest.MANIFEST_FILENAME))
            zip.write(manifestJson.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("global_settings.json"))
            zip.write(moduleJson.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return raw.toByteArray()
    }

    @Test
    fun `selectedSections includes base settings only when toggle is false and adds playlists plus favorites when true`() {
        val baseOnly = repository.selectedSections(includePlaylistsAndFavorites = false)
        assertThat(baseOnly).containsExactly(
            BackupSection.GLOBAL_SETTINGS,
            BackupSection.EQUALIZER,
            BackupSection.TRANSITIONS,
            BackupSection.QUICK_FILL
        )

        val expanded = repository.selectedSections(includePlaylistsAndFavorites = true)
        assertThat(expanded).containsExactly(
            BackupSection.GLOBAL_SETTINGS,
            BackupSection.EQUALIZER,
            BackupSection.TRANSITIONS,
            BackupSection.QUICK_FILL,
            BackupSection.PLAYLISTS,
            BackupSection.FAVORITES
        )
    }

    @Test
    fun `syncToGoogle exports selected sections, uploads snapshot, records timestamp, and deletes temp file`() = runTest {
        includePlaylistsFlow.value = true
        coEvery { backupManager.export(any(), any(), any()) } coAnswers {
            lastUriFile?.writeBytes("pxpl-export".toByteArray())
            Result.success(Unit)
        }
        coEvery { driveClient.findSettingsBackup("access-1") } returns Result.success(
            GoogleRemoteBackupInfo("remote-1", 100L, 50L)
        )
        val updatedInfo = GoogleRemoteBackupInfo("remote-1", 9_999L, 11L)
        coEvery {
            driveClient.uploadSettingsBackup("access-1", any(), "remote-1")
        } returns Result.success(updatedInfo)

        val result = repository.syncToGoogle("access-1")

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrThrow()).isEqualTo(updatedInfo)
        assertThat(repository.remoteBackupInfoFlow.value).isEqualTo(updatedInfo)
        verify { authManager.recordSyncResult(9_999L, any()) }
        coVerify {
            backupManager.export(
                any(),
                repository.selectedSections(includePlaylistsAndFavorites = true),
                any()
            )
        }
        assertThat(tempCacheDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun `syncToGoogleIfChanged ignores volatile manifest timestamp and skips upload when modules match`() = runTest {
        val firstArchive = buildPxplBytes("""{"createdAt":100}""", """{"theme":"dark"}""")
        val secondArchiveSameContent = buildPxplBytes("""{"createdAt":999}""", """{"theme":"dark"}""")
        val thirdArchiveChanged = buildPxplBytes("""{"createdAt":1000}""", """{"theme":"light"}""")

        val firstFingerprint = repository.computeContentFingerprint(firstArchive)
        assertThat(repository.computeContentFingerprint(secondArchiveSameContent)).isEqualTo(firstFingerprint)
        assertThat(repository.computeContentFingerprint(thirdArchiveChanged)).isNotEqualTo(firstFingerprint)

        every { authManager.lastSyncedPayloadSha256() } returns firstFingerprint
        coEvery { backupManager.export(any(), any(), any()) } coAnswers {
            lastUriFile?.writeBytes(secondArchiveSameContent)
            Result.success(Unit)
        }

        val skippedResult = repository.syncToGoogleIfChanged("access-1")
        assertThat(skippedResult.isSuccess).isTrue()
        assertThat(skippedResult.getOrThrow()).isFalse()
        coVerify(exactly = 0) { driveClient.uploadSettingsBackup(any(), any(), any()) }

        coEvery { backupManager.export(any(), any(), any()) } coAnswers {
            lastUriFile?.writeBytes(thirdArchiveChanged)
            Result.success(Unit)
        }
        coEvery { driveClient.findSettingsBackup("access-1") } returns Result.success(null)
        coEvery { driveClient.uploadSettingsBackup("access-1", any(), null) } returns Result.success(
            GoogleRemoteBackupInfo("remote-new", 42_000L, thirdArchiveChanged.size.toLong())
        )

        val uploadedResult = repository.syncToGoogleIfChanged("access-1")
        assertThat(uploadedResult.isSuccess).isTrue()
        assertThat(uploadedResult.getOrThrow()).isTrue()
        coVerify(exactly = 1) { driveClient.uploadSettingsBackup("access-1", any(), null) }
        assertThat(tempCacheDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun `inspectRemoteBackup returns device, version, sections, and warnings preview and deletes temp file`() = runTest {
        val remoteInfo = GoogleRemoteBackupInfo("remote-preview", 77_000L, 1024L)
        val plan = RestorePlan(
            manifest = BackupManifest(
                appVersion = "1.2.3",
                createdAt = 66_000L,
                deviceInfo = DeviceInfo(manufacturer = "Google", model = "Pixel Tablet")
            ),
            backupUri = "file:///tmp/inspect.pxpl",
            availableModules = setOf(BackupSection.EQUALIZER, BackupSection.GLOBAL_SETTINGS),
            selectedModules = setOf(BackupSection.EQUALIZER, BackupSection.GLOBAL_SETTINGS),
            moduleDetails = emptyMap(),
            warnings = listOf("Sample warning")
        )
        coEvery { driveClient.findSettingsBackup("access-p") } returns Result.success(remoteInfo)
        coEvery { driveClient.downloadSettingsBackup("access-p", "remote-preview") } returns Result.success(
            "pxpl-bytes".toByteArray()
        )
        coEvery { backupManager.inspectBackup(any()) } returns Result.success(plan)

        val result = repository.inspectRemoteBackup("access-p")

        assertThat(result.isSuccess).isTrue()
        val preview = result.getOrThrow()
        assertThat(preview.deviceName).isEqualTo("Google Pixel Tablet")
        assertThat(preview.appVersion).isEqualTo("1.2.3")
        assertThat(preview.createdAtMs).isEqualTo(66_000L)
        assertThat(preview.sections).containsExactly(
            BackupSection.EQUALIZER,
            BackupSection.GLOBAL_SETTINGS
        ).inOrder()
        assertThat(preview.warnings).containsExactly("Sample warning")
        assertThat(tempCacheDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun `syncToGoogle invalidates Drive token on HTTP 401 and cleans temp file`() = runTest {
        coEvery { backupManager.export(any(), any(), any()) } coAnswers {
            lastUriFile?.writeBytes("pxpl-export".toByteArray())
            Result.success(Unit)
        }
        coEvery { driveClient.findSettingsBackup("bad-token") } returns Result.failure(
            GoogleDriveHttpException(401, "Unauthorized")
        )

        val result = repository.syncToGoogle("bad-token")

        assertThat(result.isFailure).isTrue()
        verify { authManager.invalidateDriveToken() }
        assertThat(tempCacheDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun `restoreFromGoogle downloads snapshot, inspects, restores without recording history, and cleans temp file`() = runTest {
        val remoteInfo = GoogleRemoteBackupInfo("remote-2", 55_000L, 12L)
        val plan = RestorePlan(
            manifest = BackupManifest(),
            backupUri = "file:///tmp/restore.pxpl",
            availableModules = setOf(BackupSection.GLOBAL_SETTINGS),
            selectedModules = setOf(BackupSection.GLOBAL_SETTINGS),
            moduleDetails = emptyMap()
        )
        coEvery { driveClient.findSettingsBackup("access-2") } returns Result.success(remoteInfo)
        coEvery { driveClient.downloadSettingsBackup("access-2", "remote-2") } returns Result.success(
            "pxpl-restore".toByteArray()
        )
        coEvery { backupManager.inspectBackup(any()) } returns Result.success(plan)
        coEvery {
            backupManager.restore(any(), plan, recordHistory = false, onProgress = any())
        } returns RestoreResult.Success

        val result = repository.restoreFromGoogle("access-2")

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrThrow()).isEqualTo(RestoreResult.Success)
        verify { authManager.recordSyncResult(55_000L, any()) }
        coVerify { backupManager.restore(any(), plan, recordHistory = false, onProgress = any()) }
        assertThat(tempCacheDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    fun `restoreFromGoogle fails with NoRemoteSettingsBackupException when remote file is absent`() = runTest {
        coEvery { driveClient.findSettingsBackup("access-3") } returns Result.success(null)

        val result = repository.restoreFromGoogle("access-3")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(NoRemoteSettingsBackupException::class.java)
    }
}
