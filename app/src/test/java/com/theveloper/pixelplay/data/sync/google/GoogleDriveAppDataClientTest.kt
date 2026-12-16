package com.theveloper.pixelplay.data.sync.google

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.jupiter.api.Test

class GoogleDriveAppDataClientTest {

    private fun buildClient(handler: (Request) -> Response): GoogleDriveAppDataClient {
        val interceptor = Interceptor { chain -> handler(chain.request()) }
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()
        return GoogleDriveAppDataClient(okHttp)
    }

    private fun jsonResponse(request: Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()

    @Test
    fun `findSettingsBackup parses existing snapshot in appDataFolder`() = runTest {
        var capturedUrl = ""
        var capturedAuth = ""
        val client = buildClient { request ->
            capturedUrl = request.url.toString()
            capturedAuth = request.header("Authorization").orEmpty()
            jsonResponse(
                request,
                200,
                """
                {
                  "files": [
                    {
                      "id": "file-123",
                      "name": "${GoogleSyncConfig.SETTINGS_BACKUP_FILE_NAME}",
                      "modifiedTime": "2026-12-16T06:00:00Z",
                      "size": "2048"
                    }
                  ]
                }
                """.trimIndent()
            )
        }

        val result = client.findSettingsBackup("token-abc")

        assertThat(result.isSuccess).isTrue()
        val info = result.getOrThrow()
        assertThat(info).isNotNull()
        assertThat(info?.fileId).isEqualTo("file-123")
        assertThat(info?.sizeBytes).isEqualTo(2048L)
        assertThat(info?.modifiedTimeMs).isGreaterThan(0L)
        assertThat(capturedAuth).isEqualTo("Bearer token-abc")
        assertThat(capturedUrl).contains("spaces=appDataFolder")
    }

    @Test
    fun `findSettingsBackup returns null when files list is empty`() = runTest {
        val client = buildClient { request ->
            jsonResponse(request, 200, """{"files": []}""")
        }

        val result = client.findSettingsBackup("token-abc")

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()).isNull()
    }

    @Test
    fun `findSettingsBackup returns GoogleDriveHttpException on 401`() = runTest {
        val client = buildClient { request ->
            jsonResponse(
                request,
                401,
                """{"error":{"code":401,"message":"Invalid Credentials"}}"""
            )
        }

        val result = client.findSettingsBackup("expired-token")

        assertThat(result.isFailure).isTrue()
        val error = result.exceptionOrNull()
        assertThat(error).isInstanceOf(GoogleDriveHttpException::class.java)
        assertThat((error as GoogleDriveHttpException).statusCode).isEqualTo(401)
        assertThat(error.message).isEqualTo("Invalid Credentials")
    }

    @Test
    fun `uploadSettingsBackup creates multipart POST when existingFileId is null`() = runTest {
        var method = ""
        var url = ""
        var bodyPreview = ""
        val client = buildClient { request ->
            method = request.method
            url = request.url.toString()
            val buffer = Buffer()
            request.body?.writeTo(buffer)
            bodyPreview = buffer.readUtf8()
            jsonResponse(
                request,
                200,
                """{"id":"new-id","modifiedTime":"2026-12-16T06:10:00Z","size":"9"}"""
            )
        }

        val result = client.uploadSettingsBackup(
            accessToken = "token-1",
            payloadBytes = "pxpl-data".toByteArray(),
            existingFileId = null
        )

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrThrow().fileId).isEqualTo("new-id")
        assertThat(method).isEqualTo("POST")
        assertThat(url).contains("uploadType=multipart")
        assertThat(bodyPreview).contains("appDataFolder")
        assertThat(bodyPreview).contains(GoogleSyncConfig.SETTINGS_BACKUP_FILE_NAME)
        assertThat(bodyPreview).contains("pxpl-data")
    }

    @Test
    fun `uploadSettingsBackup uses PATCH media upload when existingFileId is provided`() = runTest {
        var method = ""
        var url = ""
        val client = buildClient { request ->
            method = request.method
            url = request.url.toString()
            jsonResponse(
                request,
                200,
                """{"id":"existing-99","modifiedTime":"2026-12-16T06:20:00Z","size":"4"}"""
            )
        }

        val result = client.uploadSettingsBackup(
            accessToken = "token-1",
            payloadBytes = byteArrayOf(1, 2, 3, 4),
            existingFileId = "existing-99"
        )

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrThrow().fileId).isEqualTo("existing-99")
        assertThat(method).isEqualTo("PATCH")
        assertThat(url).contains("/files/existing-99")
        assertThat(url).contains("uploadType=media")
    }

    @Test
    fun `downloadSettingsBackup returns payload bytes and rejects oversized Content-Length`() = runTest {
        val expected = "hello-pxpl".toByteArray()
        val okClient = buildClient { request ->
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(expected.toResponseBody("application/octet-stream".toMediaType()))
                .build()
        }

        val okResult = okClient.downloadSettingsBackup("token-1", "file-1")
        assertThat(okResult.isSuccess).isTrue()
        assertThat(okResult.getOrThrow()).isEqualTo(expected)

        val oversizedBytes = ByteArray(GoogleSyncConfig.MAX_REMOTE_SYNC_BYTES.toInt() + 1)
        val oversizedClient = buildClient { request ->
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(oversizedBytes.toResponseBody("application/octet-stream".toMediaType()))
                .build()
        }

        val oversizedResult = oversizedClient.downloadSettingsBackup("token-1", "file-big")
        assertThat(oversizedResult.isFailure).isTrue()
    }
}
