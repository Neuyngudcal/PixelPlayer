package com.theveloper.pixelplay.data.service.wear

import android.app.Application
import android.media.AudioManager
import android.net.Uri
import androidx.datastore.preferences.core.emptyPreferences
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.PutDataRequest
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.PlayerInfo
import com.theveloper.pixelplay.shared.WearDataPaths
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

@OptIn(ExperimentalCoroutinesApi::class)
class WearStatePublisherTest {

    @AfterEach
    fun tearDown() {
        unmockkStatic(Uri::class)
        unmockkStatic(PutDataMapRequest::class)
    }

    @Test
    fun isAllowedRemoteArtworkUrl_permitsHttpsAndLocalPrivateHttpOnly() {
        val app = mockk<Application>(relaxed = true)
        val publisher = WearStatePublisher(app)

        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("https://cdn.example.com/cover.jpg"))).isTrue()
        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("http://192.168.1.25:4533/art.jpg"))).isTrue()
        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("http://10.0.0.12:8096/art.jpg"))).isTrue()
        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("http://127.0.0.1:8080/art.jpg"))).isTrue()
        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("http://nas.local/art.jpg"))).isTrue()

        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("http://example.com/cover.jpg"))).isFalse()
        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("http://8.8.8.8/cover.jpg"))).isFalse()
        assertThat(publisher.isAllowedRemoteArtworkUrl(URL("ftp://example.com/cover.jpg"))).isFalse()
    }

    @Test
    fun downloadRemoteArtworkBytes_rejectsHttpsRedirectToPublicCleartextHttp() {
        val app = mockk<Application>(relaxed = true)
        val connectionsOpened = mutableListOf<String>()
        val publisher = WearStatePublisher(
            application = app,
            ioDispatcher = StandardTestDispatcher(),
            connectionFactory = { url ->
                connectionsOpened.add(url.toString())
                mockk<HttpURLConnection>(relaxed = true) {
                    every { responseCode } returns 302
                    every { getHeaderField("Location") } returns "http://public-attacker.example.com/art.jpg"
                }
            },
            dataClientProvider = { mockk(relaxed = true) },
            audioManagerProvider = { mockk(relaxed = true) },
            preferencesProvider = { emptyPreferences() },
        )

        val result = publisher.downloadRemoteArtworkBytes("https://trusted.example.com/redirect")

        assertThat(result).isNull()
        assertThat(connectionsOpened).containsExactly("https://trusted.example.com/redirect")
    }

    @Test
    fun downloadRemoteArtworkBytes_allowsRedirectToPrivateLanHttpAndDisablesAutoRedirect() {
        val app = mockk<Application>(relaxed = true)
        val expectedBytes = byteArrayOf(1, 2, 3, 4)
        val followRedirectsValues = mutableListOf<Boolean>()
        val publisher = WearStatePublisher(
            application = app,
            ioDispatcher = StandardTestDispatcher(),
            connectionFactory = { url ->
                mockk<HttpURLConnection>(relaxed = true) {
                    every { setInstanceFollowRedirects(capture(followRedirectsValues)) } returns Unit
                    if (url.toString() == "https://trusted.example.com/redirect") {
                        every { responseCode } returns 302
                        every { getHeaderField("Location") } returns "http://192.168.1.10:8080/art.jpg"
                    } else {
                        every { responseCode } returns 200
                        every { inputStream } returns ByteArrayInputStream(expectedBytes)
                    }
                }
            },
            dataClientProvider = { mockk(relaxed = true) },
            audioManagerProvider = { mockk(relaxed = true) },
            preferencesProvider = { emptyPreferences() },
        )

        val result = publisher.downloadRemoteArtworkBytes("https://trusted.example.com/redirect")

        assertThat(result).isEqualTo(expectedBytes)
        assertThat(followRedirectsValues).containsExactly(false, false)
    }

    @Test
    fun publishState_coalescesRapidUpdatesAndClearStateDeletesDataItem() = runTest {
        mockkStatic(Uri::class)
        mockkStatic(PutDataMapRequest::class)

        val expectedUri = mockk<Uri>(relaxed = true)
        every { Uri.parse("wear://*${WearDataPaths.PLAYER_STATE}") } returns expectedUri

        val publishedTitles = mutableListOf<String>()
        val dataMap = mockk<DataMap>(relaxed = true)
        every { dataMap.putString(WearDataPaths.KEY_STATE_JSON, capture(publishedTitles)) } returns Unit
        val putRequest = mockk<PutDataRequest>(relaxed = true)
        every { putRequest.setUrgent() } returns putRequest
        val putDataMapRequest = mockk<PutDataMapRequest>(relaxed = true)
        every { putDataMapRequest.dataMap } returns dataMap
        every { putDataMapRequest.asPutDataRequest() } returns putRequest
        every { PutDataMapRequest.create(WearDataPaths.PLAYER_STATE) } returns putDataMapRequest

        val dataClient = mockk<DataClient>(relaxed = true)
        every { dataClient.putDataItem(any()) } returns Tasks.forResult(mockk<DataItem>(relaxed = true))
        every { dataClient.deleteDataItems(expectedUri) } returns Tasks.forResult(1)

        val audioManager = mockk<AudioManager>(relaxed = true)
        every { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) } returns 6
        every { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) } returns 15

        val dispatcher = StandardTestDispatcher(testScheduler)
        val publisher = WearStatePublisher(
            application = mockk(relaxed = true),
            ioDispatcher = dispatcher,
            connectionFactory = { null },
            dataClientProvider = { dataClient },
            audioManagerProvider = { audioManager },
            preferencesProvider = { emptyPreferences() },
        )

        publisher.publishState("1", PlayerInfo(songTitle = "First"))
        publisher.publishState("2", PlayerInfo(songTitle = "Latest"))
        advanceUntilIdle()

        assertThat(publishedTitles).hasSize(1)
        assertThat(publishedTitles.first()).contains("\"songTitle\":\"Latest\"")
        verify(exactly = 1) { dataClient.putDataItem(putRequest) }

        publisher.clearState()
        advanceUntilIdle()

        verify(exactly = 1) { dataClient.deleteDataItems(expectedUri) }
    }
}
