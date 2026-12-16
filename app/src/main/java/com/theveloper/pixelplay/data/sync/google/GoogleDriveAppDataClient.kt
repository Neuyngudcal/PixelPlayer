package com.theveloper.pixelplay.data.sync.google

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

class GoogleDriveHttpException(
    val statusCode: Int,
    message: String
) : IOException(message)

/**
 * Minimal OkHttp client for reading and writing PixelPlayer's single settings snapshot inside
 * the hidden per-app Google Drive `appDataFolder`.
 */
@Singleton
class GoogleDriveAppDataClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    suspend fun findSettingsBackup(accessToken: String): Result<GoogleRemoteBackupInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = GoogleSyncConfig.DRIVE_FILES_ENDPOINT.toHttpUrl().newBuilder()
                    .addQueryParameter("spaces", "appDataFolder")
                    .addQueryParameter(
                        "q",
                        "name='${GoogleSyncConfig.SETTINGS_BACKUP_FILE_NAME}' and trashed=false"
                    )
                    .addQueryParameter("fields", "files(id,name,modifiedTime,size)")
                    .addQueryParameter("orderBy", "modifiedTime desc")
                    .addQueryParameter("pageSize", "1")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body.string()
                    if (!response.isSuccessful) {
                        throw GoogleDriveHttpException(
                            statusCode = response.code,
                            message = parseDriveErrorMessage(response.code, rawBody)
                        )
                    }
                    val root = JSONObject(rawBody)
                    val files = root.optJSONArray("files")
                    val first = files?.takeIf { it.length() > 0 }?.optJSONObject(0)
                        ?: return@runCatching null
                    parseBackupInfo(first)
                }
            }
        }

    suspend fun uploadSettingsBackup(
        accessToken: String,
        payloadBytes: ByteArray,
        existingFileId: String?
    ): Result<GoogleRemoteBackupInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val request = if (existingFileId.isNullOrBlank()) {
                val metadataJson = JSONObject().apply {
                    put("name", GoogleSyncConfig.SETTINGS_BACKUP_FILE_NAME)
                    put("parents", listOf("appDataFolder").let { org.json.JSONArray(it) })
                }.toString()

                val multipartBody = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(
                        metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
                    )
                    .addPart(
                        payloadBytes.toRequestBody(GoogleSyncConfig.SETTINGS_BACKUP_MIME_TYPE.toMediaType())
                    )
                    .build()

                val createUrl = GoogleSyncConfig.DRIVE_UPLOAD_ENDPOINT.toHttpUrl().newBuilder()
                    .addQueryParameter("uploadType", "multipart")
                    .addQueryParameter("fields", "id,modifiedTime,size")
                    .build()

                Request.Builder()
                    .url(createUrl)
                    .header("Authorization", "Bearer $accessToken")
                    .post(multipartBody)
                    .build()
            } else {
                val updateUrl = "${GoogleSyncConfig.DRIVE_UPLOAD_ENDPOINT}/$existingFileId"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("uploadType", "media")
                    .addQueryParameter("fields", "id,modifiedTime,size")
                    .build()

                Request.Builder()
                    .url(updateUrl)
                    .header("Authorization", "Bearer $accessToken")
                    .patch(
                        payloadBytes.toRequestBody(
                            GoogleSyncConfig.SETTINGS_BACKUP_MIME_TYPE.toMediaType()
                        )
                    )
                    .build()
            }

            okHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body.string()
                if (!response.isSuccessful) {
                    throw GoogleDriveHttpException(
                        statusCode = response.code,
                        message = parseDriveErrorMessage(response.code, rawBody)
                    )
                }
                parseBackupInfo(JSONObject(rawBody), fallbackSizeBytes = payloadBytes.size.toLong())
            }
        }
    }

    suspend fun downloadSettingsBackup(
        accessToken: String,
        fileId: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val downloadUrl = "${GoogleSyncConfig.DRIVE_FILES_ENDPOINT}/$fileId"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("alt", "media")
                .build()

            val request = Request.Builder()
                .url(downloadUrl)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body.string()
                    throw GoogleDriveHttpException(
                        statusCode = response.code,
                        message = parseDriveErrorMessage(response.code, errorBody)
                    )
                }
                val declaredLength = response.body.contentLength()
                if (declaredLength > GoogleSyncConfig.MAX_REMOTE_SYNC_BYTES) {
                    throw IOException("Remote settings backup exceeds ${GoogleSyncConfig.MAX_REMOTE_SYNC_BYTES} bytes limit")
                }

                val out = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var totalRead = 0L
                response.body.byteStream().use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalRead += read
                        if (totalRead > GoogleSyncConfig.MAX_REMOTE_SYNC_BYTES) {
                            throw IOException("Remote settings backup exceeds ${GoogleSyncConfig.MAX_REMOTE_SYNC_BYTES} bytes limit")
                        }
                        out.write(buffer, 0, read)
                    }
                }
                out.toByteArray()
            }
        }
    }

    private fun parseBackupInfo(
        json: JSONObject,
        fallbackSizeBytes: Long = 0L
    ): GoogleRemoteBackupInfo {
        val id = json.optString("id")
        require(id.isNotBlank()) { "Drive response did not include file id" }
        val modifiedTimeStr = json.optString("modifiedTime")
        val modifiedTimeMs = runCatching {
            if (modifiedTimeStr.isNotBlank()) Instant.parse(modifiedTimeStr).toEpochMilli() else 0L
        }.getOrDefault(0L)
        val sizeBytes = json.optString("size").toLongOrNull() ?: fallbackSizeBytes
        return GoogleRemoteBackupInfo(
            fileId = id,
            modifiedTimeMs = modifiedTimeMs,
            sizeBytes = sizeBytes
        )
    }

    private fun parseDriveErrorMessage(statusCode: Int, rawBody: String): String {
        val parsed = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return parsed ?: "Google Drive API HTTP $statusCode"
    }
}
