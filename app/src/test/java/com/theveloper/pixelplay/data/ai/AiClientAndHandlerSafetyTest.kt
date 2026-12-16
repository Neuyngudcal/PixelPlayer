package com.theveloper.pixelplay.data.ai

import com.theveloper.pixelplay.data.ai.offline.AndroidAiCoreEngine
import com.theveloper.pixelplay.data.ai.provider.AiClientFactory
import com.theveloper.pixelplay.data.ai.provider.AiProvider
import com.theveloper.pixelplay.data.ai.provider.GenericOpenAiClient
import com.theveloper.pixelplay.data.database.AiCacheDao
import com.theveloper.pixelplay.data.database.AiUsageDao
import com.theveloper.pixelplay.data.preferences.AiPreferencesRepository
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.ConcurrentHashMap

class AiClientAndHandlerSafetyTest {

    @Test
    fun `AiHandler uses ConcurrentHashMap for providerCooldowns`() {
        val handler = AiHandler(
            preferencesRepo = mockk<AiPreferencesRepository>(relaxed = true),
            clientFactory = dagger.Lazy { mockk<AiClientFactory>(relaxed = true) },
            androidAiCoreEngine = dagger.Lazy { mockk<AndroidAiCoreEngine>(relaxed = true) },
            cacheDao = dagger.Lazy { mockk<AiCacheDao>(relaxed = true) },
            usageDao = dagger.Lazy { mockk<AiUsageDao>(relaxed = true) },
            promptEngine = mockk<AiSystemPromptEngine>(relaxed = true),
            appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )

        val field = AiHandler::class.java.getDeclaredField("providerCooldowns")
        field.isAccessible = true
        val map = field.get(handler)
        assertTrue(map is ConcurrentHashMap<*, *>)
    }

    @Test
    fun `GenericOpenAiClient closes OkHttp responses in validateApiKey and error getAvailableModels`() = runTest {
        var closedCount = 0
        val interceptingClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val payload = "{}".toByteArray()
                val body = object : ResponseBody() {
                    override fun contentType() = "application/json".toMediaType()
                    override fun contentLength() = payload.size.toLong()
                    override fun source(): BufferedSource = Buffer().write(payload)
                    override fun close() {
                        closedCount++
                        super.close()
                    }
                }
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(401)
                    .message("Unauthorized")
                    .body(body)
                    .build()
            }
            .build()

        val client = GenericOpenAiClient(
            apiKey = "test-key",
            baseUrl = "https://api.example.com/v1",
            defaultModelId = "default-model"
        )
        val clientField = GenericOpenAiClient::class.java.getDeclaredField("client")
        clientField.isAccessible = true
        clientField.set(client, interceptingClient)

        val models = client.getAvailableModels("test-key")
        val valid = client.validateApiKey("test-key")

        assertEquals(listOf("default-model"), models)
        assertFalse(valid)
        assertEquals(2, closedCount)
    }
}
