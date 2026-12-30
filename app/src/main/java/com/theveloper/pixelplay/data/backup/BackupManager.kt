package com.theveloper.pixelplay.data.backup

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.backup.format.BackupReader
import com.theveloper.pixelplay.data.backup.format.BackupWriter
import com.theveloper.pixelplay.data.backup.history.BackupHistoryRepository
import com.theveloper.pixelplay.data.backup.model.BackupHistoryEntry
import com.theveloper.pixelplay.data.backup.model.BackupManifest
import com.theveloper.pixelplay.data.backup.model.BackupOperationType
import com.theveloper.pixelplay.data.backup.model.BackupSection
import com.theveloper.pixelplay.data.backup.model.BackupTransferProgressUpdate
import com.theveloper.pixelplay.data.backup.model.BackupValidationResult
import com.theveloper.pixelplay.data.backup.model.DeviceInfo
import com.theveloper.pixelplay.data.backup.model.RestorePlan
import com.theveloper.pixelplay.data.backup.model.RestoreResult
import com.theveloper.pixelplay.data.backup.module.BackupModuleHandler
import com.theveloper.pixelplay.data.backup.restore.RestoreExecutor
import com.theveloper.pixelplay.data.backup.restore.RestorePlanner
import com.theveloper.pixelplay.data.backup.validation.ValidationPipeline
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import timber.log.Timber

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupWriter: BackupWriter,
    private val backupReader: BackupReader,
    private val restorePlanner: RestorePlanner,
    private val restoreExecutor: RestoreExecutor,
    private val validationPipeline: ValidationPipeline,
    private val backupHistoryRepository: BackupHistoryRepository,
    private val handlers: Map<BackupSection, @JvmSuppressWildcards BackupModuleHandler>,
    private val strings: BackupStrings
) {
    private companion object {
        const val TAG = "BackupManager"
    }

    /**
     * Exports selected modules to a .pxpl file at the given URI.
     */
    suspend fun export(
        uri: Uri,
        sections: Set<BackupSection>,
        onProgress: (BackupTransferProgressUpdate) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val selectedSections = sections.toList()
            val totalSteps = selectedSections.size + 3
            var step = 0

            reportProgress(onProgress, BackupOperationType.EXPORT, ++step, totalSteps,
                strings.get(R.string.settings_backup_progress_preparing_backup), strings.get(R.string.backup_progress_prepare_detail))

            // Collect module payloads
            val modulePayloads = mutableMapOf<String, String>()
            selectedSections.forEach { section ->
                reportProgress(onProgress, BackupOperationType.EXPORT, ++step, totalSteps,
                    strings.get(R.string.backup_progress_collecting, section.title()),
                    strings.get(section.descriptionRes), section)
                val handler = handlers[section]
                    ?: throw IllegalStateException("No handler for module ${section.key}")
                modulePayloads[section.key] = handler.export()
            }

            // Build manifest
            val packageInfo = try {
                context.packageManager.getPackageInfo(context.packageName, 0)
            } catch (_: Exception) { null }

            val manifest = BackupManifest(
                schemaVersion = BackupManifest.CURRENT_SCHEMA_VERSION,
                appVersion = packageInfo?.versionName ?: "unknown",
                appVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo?.longVersionCode?.toInt() ?: 0
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo?.versionCode ?: 0
                },
                createdAt = System.currentTimeMillis(),
                deviceInfo = DeviceInfo(
                    manufacturer = Build.MANUFACTURER,
                    model = Build.MODEL,
                    androidVersion = Build.VERSION.SDK_INT
                )
            )

            reportProgress(onProgress, BackupOperationType.EXPORT, ++step, totalSteps,
                strings.get(R.string.backup_progress_packaging), strings.get(R.string.backup_progress_packaging_detail))

            backupWriter.write(uri, manifest, modulePayloads).getOrElse { error ->
                throw error.asBackupException(R.string.backup_error_save)
            }

            reportProgress(onProgress, BackupOperationType.EXPORT, ++step, totalSteps,
                strings.get(R.string.backup_progress_export_done), strings.get(R.string.backup_progress_export_done_detail))
        }.withReadableError(R.string.common_error_unknown)
    }

    /**
     * Inspects a backup file and returns a RestorePlan (without actually restoring).
     */
    suspend fun inspectBackup(uri: Uri): Result<RestorePlan> = withContext(Dispatchers.IO) {
        runCatching {
            // Validate file first
            val fileValidation = validationPipeline.validateFile(uri)
            val warnings = mutableListOf<String>()
            if (fileValidation is BackupValidationResult.Invalid && fileValidation.fatalErrors.isNotEmpty()) {
                throw BackupException(fileValidation.fatalErrors.first().message)
            }
            if (fileValidation is BackupValidationResult.Invalid) {
                warnings.addAll(fileValidation.warnings.map { it.message })
            }

            // Build restore plan
            val plan = restorePlanner.buildRestorePlan(uri).getOrThrow()

            // Validate manifest
            val manifestValidation = validationPipeline.validateManifest(plan.manifest)
            warnings.addAll(plan.warnings)
            if (manifestValidation is BackupValidationResult.Invalid) {
                if (manifestValidation.fatalErrors.isNotEmpty()) {
                    throw BackupException(manifestValidation.fatalErrors.first().message)
                }
                warnings.addAll(manifestValidation.warnings.map { it.message })
            }

            plan.availableModules.toList().sortedBy { it.key }.forEach { section ->
                val moduleInfo = plan.manifest.modules[section.key]
                if (moduleInfo != null && moduleInfo.sizeBytes > BackupReader.MAX_MODULE_PAYLOAD_BYTES) {
                    warnings.add(
                        "${section.title()}: " + strings.get(
                            R.string.backup_warning_preview_skipped,
                            moduleInfo.sizeBytes / (1024 * 1024)
                        )
                    )
                    return@forEach
                }

                val payload = backupReader.readModulePayload(uri, section.key).getOrElse { error ->
                    val readable = error.asBackupException(R.string.backup_error_section_unreadable)
                    throw if (readable is BackupException) {
                        BackupException("${section.title()}: ${readable.message}", error)
                    } else {
                        readable
                    }
                }

                val moduleValidation = validationPipeline.validateModulePayload(
                    section = section,
                    payload = payload,
                    manifest = plan.manifest
                )
                if (moduleValidation is BackupValidationResult.Invalid) {
                    if (moduleValidation.fatalErrors.isNotEmpty()) {
                        throw BackupException(
                            "${section.title()}: ${moduleValidation.fatalErrors.first().message}"
                        )
                    }
                    warnings.addAll(
                        moduleValidation.warnings.map { warning ->
                            "${section.title()}: ${warning.message}"
                        }
                    )
                }
            }

            plan.copy(warnings = warnings)
        }.withReadableError(R.string.backup_error_corrupted)
    }

    /**
     * Executes a restore according to the given plan.
     */
    suspend fun restore(
        uri: Uri,
        plan: RestorePlan,
        recordHistory: Boolean = true,
        onProgress: (BackupTransferProgressUpdate) -> Unit
    ): RestoreResult = withContext(Dispatchers.IO) {
        val result = restoreExecutor.execute(uri, plan, onProgress)

        // Add to backup history on successful inspection/restore
        if (result is RestoreResult.Success && recordHistory) {
            try {
                val docFile = androidx.documentfile.provider.DocumentFile.fromSingleUri(context, uri)
                backupHistoryRepository.addEntry(
                    BackupHistoryEntry(
                        uri = uri.toString(),
                        displayName = docFile?.name ?: "backup.pxpl",
                        createdAt = plan.manifest.createdAt,
                        schemaVersion = plan.manifest.schemaVersion,
                        modules = plan.manifest.modules.keys,
                        sizeBytes = docFile?.length() ?: 0,
                        appVersion = plan.manifest.appVersion
                    )
                )
            } catch (_: Exception) {
                // Non-critical; don't fail restore because of history persistence
            }
        }

        result
    }

    fun getBackupHistory(): Flow<List<BackupHistoryEntry>> {
        return backupHistoryRepository.historyFlow
    }

    suspend fun removeBackupHistoryEntry(uri: String) {
        backupHistoryRepository.removeEntry(uri)
    }

    private fun BackupSection.title(): String = strings.get(titleRes)

    private fun <T> Result<T>.withReadableError(@StringRes fallbackRes: Int): Result<T> =
        fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(it.asBackupException(fallbackRes)) }
        )

    /** Keeps messages written for the user; replaces technical ones with [fallbackRes] and logs them. */
    private fun Throwable.asBackupException(@StringRes fallbackRes: Int): Throwable = when (this) {
        is BackupException, is CancellationException -> this
        else -> {
            Timber.tag(TAG).e(this, "Backup operation failed")
            BackupException(strings.get(fallbackRes), this)
        }
    }

    private fun reportProgress(
        onProgress: (BackupTransferProgressUpdate) -> Unit,
        operation: BackupOperationType,
        step: Int,
        totalSteps: Int,
        title: String,
        detail: String,
        section: BackupSection? = null
    ) {
        onProgress(
            BackupTransferProgressUpdate(
                operation = operation,
                step = step,
                totalSteps = totalSteps,
                title = title,
                detail = detail,
                section = section
            )
        )
    }
}
