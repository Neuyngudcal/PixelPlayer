package com.theveloper.pixelplay.shared

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class WearProtocolDtoTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun wearPlayerState_deserializesLegacyPayloadWithMissingOptionalFields() {
        val legacyJson = """{"songId":"42","songTitle":"Track","artistName":"Artist","isPlaying":true}"""

        val decoded = json.decodeFromString<WearPlayerState>(legacyJson)

        assertThat(decoded.songId).isEqualTo("42")
        assertThat(decoded.songTitle).isEqualTo("Track")
        assertThat(decoded.artistName).isEqualTo("Artist")
        assertThat(decoded.isPlaying).isTrue()
        assertThat(decoded.albumName).isEmpty()
        assertThat(decoded.currentPositionMs).isEqualTo(0L)
        assertThat(decoded.totalDurationMs).isEqualTo(0L)
        assertThat(decoded.isFavorite).isFalse()
        assertThat(decoded.isShuffleEnabled).isFalse()
        assertThat(decoded.repeatMode).isEqualTo(0)
        assertThat(decoded.volumeLevel).isEqualTo(0)
        assertThat(decoded.volumeMax).isEqualTo(0)
        assertThat(decoded.themePalette).isNull()
        assertThat(decoded.queueRevision).isEmpty()
        assertThat(decoded.lyrics).isNull()
        assertThat(decoded.positionUpdatedElapsedRealtimeMs).isEqualTo(0L)
    }

    @Test
    fun wearLibraryItem_defaultsCanSaveToWatchAndSubtitleWhenMissing() {
        val legacyJson = """{"id":"10","title":"Song","type":"song"}"""

        val decoded = json.decodeFromString<WearLibraryItem>(legacyJson)

        assertThat(decoded.id).isEqualTo("10")
        assertThat(decoded.title).isEqualTo("Song")
        assertThat(decoded.type).isEqualTo(WearLibraryItem.TYPE_SONG)
        assertThat(decoded.subtitle).isEmpty()
        assertThat(decoded.canSaveToWatch).isFalse()
        assertThat(decoded.isCurrentItem).isFalse()
    }

    @Test
    fun wearLibraryItem_roundTripsIsCurrentItemWhenTrue() {
        val original = WearLibraryItem(
            id = "42",
            title = "Current Track",
            subtitle = "Artist Name",
            type = WearLibraryItem.TYPE_SONG,
            canSaveToWatch = true,
            isCurrentItem = true,
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<WearLibraryItem>(encoded)

        assertThat(decoded).isEqualTo(original)
        assertThat(decoded.isCurrentItem).isTrue()
    }

    @Test
    fun wearPlaybackCommand_ignoresUnknownKeysAndUsesDefaultsForOptionalFields() {
        val legacyJson = """{"action":"play_item","songId":"77","unknownFutureField":123}"""

        val decoded = json.decodeFromString<WearPlaybackCommand>(legacyJson)

        assertThat(decoded.action).isEqualTo(WearPlaybackCommand.PLAY_ITEM)
        assertThat(decoded.songId).isEqualTo("77")
        assertThat(decoded.requestId).isNull()
        assertThat(decoded.targetEnabled).isNull()
        assertThat(decoded.contextType).isNull()
        assertThat(decoded.contextId).isNull()
        assertThat(decoded.queueIndex).isNull()
        assertThat(decoded.durationMinutes).isNull()
    }

    @Test
    fun wearVolumeState_deserializesLegacyPayloadWithDefaultRoute() {
        val legacyJson = """{"level":7,"max":15}"""

        val decoded = json.decodeFromString<WearVolumeState>(legacyJson)

        assertThat(decoded.level).isEqualTo(7)
        assertThat(decoded.max).isEqualTo(15)
        assertThat(decoded.routeType).isEqualTo(WearVolumeState.ROUTE_TYPE_PHONE)
        assertThat(decoded.routeName).isEmpty()
    }

    @Test
    fun wearTransferDtos_roundTripAndUseDefaults() {
        val request = json.decodeFromString<WearTransferRequest>("""{"requestId":"r1","songId":"s1"}""")
        assertThat(request.transferMode).isEqualTo(WearTransferRequest.MODE_SAVE_TO_LIBRARY)
        assertThat(request.startPositionMs).isEqualTo(0L)
        assertThat(request.autoPlay).isFalse()

        val metadataJson = """
            {
              "requestId":"r1","songId":"s1","title":"T","artist":"A","album":"Al",
              "albumId":1,"duration":1000,"mimeType":"audio/mpeg","fileSize":1234,
              "bitrate":320000,"sampleRate":44100
            }
        """.trimIndent()
        val metadata = json.decodeFromString<WearTransferMetadata>(metadataJson)
        assertThat(metadata.isFavorite).isFalse()
        assertThat(metadata.paletteSeedArgb).isNull()
        assertThat(metadata.themePalette).isNull()
        assertThat(metadata.transferMode).isEqualTo(WearTransferRequest.MODE_SAVE_TO_LIBRARY)
        assertThat(metadata.error).isNull()

        val result = WearPlaybackResult(requestId = "r1", action = WearPlaybackCommand.PLAY_ITEM, songId = "s1", success = true)
        val encoded = json.encodeToString(result)
        assertThat(json.decodeFromString<WearPlaybackResult>(encoded)).isEqualTo(result)
    }

    @Test
    fun wearDataPaths_exposeExpectedCanonicalPaths() {
        assertThat(WearDataPaths.PLAYER_STATE).isEqualTo("/player_state")
        assertThat(WearDataPaths.PLAYBACK_COMMAND).isEqualTo("/playback_command")
        assertThat(WearDataPaths.PLAYBACK_RESULT).isEqualTo("/playback_result")
        assertThat(WearDataPaths.VOLUME_COMMAND).isEqualTo("/volume_command")
        assertThat(WearDataPaths.VOLUME_STATE).isEqualTo("/volume_state")
        assertThat(WearDataPaths.WATCH_LIBRARY_STATE).isEqualTo("/watch_library_state")
        assertThat(WearDataPaths.TRANSFER_PROGRESS).isEqualTo("/transfer_progress")
        assertThat(WearDataPaths.FAVORITES_SYNC_REQUEST).isEqualTo("/favorites_sync_request")
        assertThat(WearDataPaths.FAVORITES_SYNC_STATE).isEqualTo("/favorites_sync_state")
    }
}
