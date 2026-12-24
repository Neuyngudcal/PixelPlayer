package com.theveloper.pixelplay.data.service

import android.content.Intent
import android.view.KeyEvent
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import org.junit.jupiter.api.Test
import java.net.URL

class MusicServiceColdStartAndSecurityTest {

    @Test
    fun coldStartActionBuffer_queuesWhileRestorePendingAndDrainsInOrder() {
        val buffer = ColdStartActionBuffer()
        buffer.isRestorePending = true

        assertThat(buffer.enqueueIfPending(ColdStartPendingAction.Next, hasQueueItems = false)).isTrue()
        assertThat(buffer.enqueueIfPending(ColdStartPendingAction.PlayOrToggle, hasQueueItems = false)).isTrue()
        assertThat(buffer.enqueueIfPending(ColdStartPendingAction.PlayFromQueue(42L), hasQueueItems = false)).isTrue()
        assertThat(buffer.hasPendingActions()).isTrue()

        buffer.markRestoreFinished()
        val drained = buffer.drain()

        assertThat(drained).containsExactly(
            ColdStartPendingAction.Next,
            ColdStartPendingAction.PlayOrToggle,
            ColdStartPendingAction.PlayFromQueue(42L)
        ).inOrder()
        assertThat(buffer.hasPendingActions()).isFalse()
    }

    @Test
    fun coldStartActionBuffer_togglesRepeatedPlayPauseWhilePending() {
        val buffer = ColdStartActionBuffer()
        buffer.isRestorePending = true

        assertThat(buffer.enqueueIfPending(ColdStartPendingAction.PlayOrToggle, hasQueueItems = false)).isTrue()
        assertThat(buffer.enqueueIfPending(ColdStartPendingAction.PlayOrToggle, hasQueueItems = false)).isTrue()
        assertThat(buffer.drain()).isEmpty()
    }

    @Test
    fun coldStartActionBuffer_doesNotQueueOnceQueuePopulatedOrRestoreFinished() {
        val buffer = ColdStartActionBuffer()
        buffer.isRestorePending = true
        assertThat(buffer.enqueueIfPending(ColdStartPendingAction.PlayOrToggle, hasQueueItems = true)).isFalse()

        val mediaIntent = mockk<Intent>(relaxed = true)
        buffer.markRestoreFinished()
        assertThat(buffer.enqueueIfPending(ColdStartPendingAction.MediaButton(mediaIntent), hasQueueItems = false))
            .isFalse()
        assertThat(buffer.drain()).isEmpty()
    }

    @Test
    fun coldStartActionForMediaKey_mapsTransportKeysAndNeverPauses() {
        listOf(
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK
        ).forEach { keyCode ->
            assertThat(coldStartActionForMediaKey(keyCode)).isEqualTo(ColdStartPendingAction.Play)
        }
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)).isEqualTo(ColdStartPendingAction.Next)
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS))
            .isEqualTo(ColdStartPendingAction.Previous)
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)).isNull()
        assertThat(coldStartActionForMediaKey(KeyEvent.KEYCODE_MEDIA_STOP)).isNull()
    }

    @Test
    fun isAllowedArtworkHttpUrl_allowsHttpsAndLanHttpButBlocksPublicCleartextHttp() {
        assertThat(isAllowedArtworkHttpUrl(URL("https://cdn.example.com/cover.jpg"))).isTrue()
        assertThat(isAllowedArtworkHttpUrl(URL("http://192.168.1.42:8080/art/1"))).isTrue()
        assertThat(isAllowedArtworkHttpUrl(URL("http://10.0.0.15:8080/art/1"))).isTrue()
        assertThat(isAllowedArtworkHttpUrl(URL("http://127.0.0.1:8080/art/1"))).isTrue()
        assertThat(isAllowedArtworkHttpUrl(URL("http://localhost:8080/art/1"))).isTrue()
        assertThat(isAllowedArtworkHttpUrl(URL("http://nas.local:4533/art/1"))).isTrue()

        assertThat(isAllowedArtworkHttpUrl(URL("http://example.com/cover.jpg"))).isFalse()
        assertThat(isAllowedArtworkHttpUrl(URL("http://93.184.216.34/cover.jpg"))).isFalse()
        assertThat(isAllowedArtworkHttpUrl(URL("ftp://192.168.1.42/cover.jpg"))).isFalse()
    }
}
