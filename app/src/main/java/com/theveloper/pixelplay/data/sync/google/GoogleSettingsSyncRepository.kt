package com.theveloper.pixelplay.data.sync.google

import android.content.Context
import android.net.Uri
import com.theveloper.pixelplay.data.backup.BackupManager
import com.theveloper.pixelplay.data.backup.format.BackupFormatDetector
import com.theveloper.pixelplay.data.backup.model.BackupManifest
import com.theveloper.pixelplay.data.backup.model.BackupSection
import com.theveloper.pixelplay.data.backup.model.RestoreResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.TreeMap
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates exporting local PixelPlayer settings into temporary `.pxpl` archives,
 * uploading/downloading snapshots via [GoogleDriveAppDataClient], and restoring via [BackupManager].
 */
@Singleton
class GoogleSettingsSyncRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authManager: GoogleAccountAuthManager,
    private val driveClient: GoogleDriveAppDataClient,
    private val backupManager: BackupManager
) {
    private val _remoteBackupInfoFlow = MutableStateFlow<GoogleRemoteBackupInfo?>(null)
    val remoteBackupInfoFlow: StateFlow<GoogleRemoteBackupInfo?> = _remoteBackupInfoFlow.asStateFlow()

    fun selectedSections(includePlaylistsAndFavorites: Boolean): Set<BackupSection> = buildSet {
        add(BackupSection.GLOBAL_SETTINGS)
        add(BackupSection.EQUALIZER)
        add(BackupSection.TRANSITIONS)
        add(BackupSection.QUICK_FILL)
        if (includePlaylistsAndFavorites) {
            add(BackupSection.PLAYLISTS)
            add(BackupSection.FAVORITES)
        }
    }

    suspend fun refreshRemoteBackupInfo(accessToken: String): Result<GoogleRemoteBackupInfo?> {
        val result = driveClient.findSettingsBackup(accessToken)
        result.onSuccess { info ->
            _remoteBackupInfoFlow.value = info
        }.onFailure { throwable ->
            invalidateTokenIfUnauthorized(throwable)
        }
        return result
    }

    suspend fun syncToGoogle(accessToken: String): Result<GoogleRemoteBackupInfo> =
        withContext(Dispatchers.IO) {
            val tempFile = createTempSyncFile("upload")
            try {
                val includePlaylistsAndFavorites = authManager.includePlaylistsAndFavoritesFlow.value
                val sections = selectedSections(includePlaylistsAndFavorites)

                backupManager.export(Uri.fromFile(tempFile), sections) {}.getOrThrow()
                val payloadBytes = tempFile.readBytes()
                val fingerprint = computeContentFingerprint(payloadBytes)

                val uploaded = uploadSnapshot(accessToken, payloadBytes, fingerprint)
                Result.success(uploaded)
            } catch (e: Exception) {
                invalidateTokenIfUnauthorized(e)
                Result.failure(e)
            } finally {
                tempFile.delete()
            }
        }

    suspend fun syncToGoogleIfChanged(accessToken: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            val tempFile = createTempSyncFile("autosync")
            try {
                val includePlaylistsAndFavorites = authManager.includePlaylistsAndFavoritesFlow.value
                val sections = selectedSections(includePlaylistsAndFavorites)

                backupManager.export(Uri.fromFile(tempFile), sections) {}.getOrThrow()
                val payloadBytes = tempFile.readBytes()
                val fingerprint = computeContentFingerprint(payloadBytes)

                if (fingerprint == authManager.lastSyncedPayloadSha256()) {
                    return@withContext Result.success(false)
                }

                uploadSnapshot(accessToken, payloadBytes, fingerprint)
                Result.success(true)
            } catch (e: Exception) {
                invalidateTokenIfUnauthorized(e)
                Result.failure(e)
            } finally {
                tempFile.delete()
            }
        }

    suspend fun inspectRemoteBackup(accessToken: String): Result<GoogleRemoteRestorePreview> =
        withContext(Dispatchers.IO) {
            val tempFile = createTempSyncFile("inspect")
            try {
                val remoteInfo = driveClient.findSettingsBackup(accessToken)
                    .onFailure { invalidateTokenIfUnauthorized(it) }
                    .getOrThrow()
                    ?: return@withContext Result.failure(NoRemoteSettingsBackupException())

                _remoteBackupInfoFlow.value = remoteInfo

                val payloadBytes = driveClient.downloadSettingsBackup(accessToken, remoteInfo.fileId)
                    .onFailure { invalidateTokenIfUnauthorized(it) }
                    .getOrThrow()

                tempFile.writeBytes(payloadBytes)
                val plan = backupManager.inspectBackup(Uri.fromFile(tempFile)).getOrThrow()

                val deviceName = listOf(
                    plan.manifest.deviceInfo.manufacturer.trim(),
                    plan.manifest.deviceInfo.model.trim()
                ).filter { it.isNotEmpty() }
                    .joinToString(" ")

                val preview = GoogleRemoteRestorePreview(
                    remoteInfo = remoteInfo,
                    deviceName = deviceName,
                    appVersion = plan.manifest.appVersion,
                    createdAtMs = plan.manifest.createdAt.takeIf { it > 0L } ?: remoteInfo.modifiedTimeMs,
                    sections = plan.availableModules.sortedBy { it.key }.toImmutableList(),
                    warnings = plan.warnings.toImmutableList()
                )
                Result.success(preview)
            } catch (e: Exception) {
                invalidateTokenIfUnauthorized(e)
                Result.failure(e)
            } finally {
                tempFile.delete()
            }
        }

    suspend fun restoreFromGoogle(accessToken: String): Result<RestoreResult> =
        withContext(Dispatchers.IO) {
            val tempFile = createTempSyncFile("restore")
            try {
                val remoteInfo = driveClient.findSettingsBackup(accessToken)
                    .onFailure { invalidateTokenIfUnauthorized(it) }
                    .getOrThrow()
                    ?: return@withContext Result.failure(NoRemoteSettingsBackupException())

                _remoteBackupInfoFlow.value = remoteInfo

                val payloadBytes = driveClient.downloadSettingsBackup(accessToken, remoteInfo.fileId)
                    .onFailure { invalidateTokenIfUnauthorized(it) }
                    .getOrThrow()

                tempFile.writeBytes(payloadBytes)

                val fileUri = Uri.fromFile(tempFile)
                val plan = backupManager.inspectBackup(fileUri).getOrThrow()
                val restoreResult = backupManager.restore(
                    uri = fileUri,
                    plan = plan,
                    recordHistory = false
                ) {}
                when (restoreResult) {
                    is RestoreResult.Success,
                    is RestoreResult.PartialFailure -> {
                        val syncTime = remoteInfo.modifiedTimeMs.takeIf { it > 0L }
                            ?: System.currentTimeMillis()
                        val fingerprint = computeContentFingerprint(payloadBytes)
                        authManager.recordSyncResult(syncTime, fingerprint)
                        Result.success(restoreResult)
                    }
                    is RestoreResult.TotalFailure -> Result.failure(
                        IllegalStateException(restoreResult.error)
                    )
                }
            } catch (e: Exception) {
                invalidateTokenIfUnauthorized(e)
                Result.failure(e)
            } finally {
                tempFile.delete()
            }
        }

    fun clearRemoteInfoCache() {
        _remoteBackupInfoFlow.value = null
    }

    private suspend fun uploadSnapshot(
        accessToken: String,
        payloadBytes: ByteArray,
        fingerprint: String
    ): GoogleRemoteBackupInfo {
        val existing = driveClient.findSettingsBackup(accessToken)
            .onFailure { invalidateTokenIfUnauthorized(it) }
            .getOrThrow()

        val uploaded = driveClient.uploadSettingsBackup(
            accessToken = accessToken,
            payloadBytes = payloadBytes,
            existingFileId = existing?.fileId
        ).onFailure { invalidateTokenIfUnauthorized(it) }
            .getOrThrow()

        _remoteBackupInfoFlow.value = uploaded
        val syncTime = uploaded.modifiedTimeMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        authManager.recordSyncResult(syncTime, fingerprint)
        return uploaded
    }

    /**
     * Hashes module payloads inside the PXPL v3 ZIP sorted by entry name, ignoring
     * volatile `manifest.json` timestamps so identical settings produce identical fingerprints.
     */
    internal fun computeContentFingerprint(payloadBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hasMagic = payloadBytes.size > BackupFormatDetector.PXPL_MAGIC_SIZE &&
            payloadBytes[0] == BackupFormatDetector.PXPL_MAGIC[0] &&
            payloadBytes[1] == BackupFormatDetector.PXPL_MAGIC[1] &&
            payloadBytes[2] == BackupFormatDetector.PXPL_MAGIC[2] &&
            payloadBytes[3] == BackupFormatDetector.PXPL_MAGIC[3]

        val moduleEntries = if (hasMagic) {
            runCatching {
                val entries = TreeMap<String, ByteArray>()
                val zipBytes = payloadBytes.copyOfRange(
                    BackupFormatDetector.PXPL_MAGIC_SIZE,
                    payloadBytes.size
                )
                ZipInputStream(zipBytes.inputStream()).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name != BackupManifest.MANIFEST_FILENAME) {
                            entries[entry.name] = zip.readBytes()
                        }
                        entry = zip.nextEntry
                    }
                }
                entries
            }.getOrNull()
        } else {
            null
        }

        if (!moduleEntries.isNullOrEmpty()) {
            moduleEntries.forEach { (name, bytes) ->
                digest.update(name.toByteArray(Charsets.UTF_8))
                digest.update(bytes)
            }
        } else {
            digest.update(payloadBytes)
        }

        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun invalidateTokenIfUnauthorized(throwable: Throwable) {
        if (throwable is GoogleDriveHttpException && throwable.statusCode == 401) {
            authManager.invalidateDriveToken()
        }
    }

    private fun createTempSyncFile(prefix: String): File {
        val dir = context.cacheDir ?: throw IllegalStateException("Cache directory unavailable")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "google_sync_${prefix}_${UUID.randomUUID()}.pxpl")
    }
}

class NoRemoteSettingsBackupException : IllegalStateException("No settings backup found in Google Drive AppData")
