package com.theveloper.pixelplay.data.service.cast

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class CastAudioMimeUtilsTest {

    @Test
    fun toCastSupportedMimeTypeOrNull_mapsAc3AndEac3ToAacForTranscodedAdtsOutput() {
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("audio/ac3")).isEqualTo("audio/aac")
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("audio/eac3")).isEqualTo("audio/aac")
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("audio/eac3-joc")).isEqualTo("audio/aac")
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("AUDIO/EAC3; codecs=\"ec-3\""))
            .isEqualTo("audio/aac")
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("audio/alac")).isEqualTo("audio/aac")
    }

    @Test
    fun toCastSupportedMimeTypeOrNull_preservesDirectCastFormats() {
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("audio/flac")).isEqualTo("audio/flac")
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("audio/opus"))
            .isEqualTo(CastAudioMimeUtils.AUDIO_OGG_OPUS)
        assertThat(CastAudioMimeUtils.toCastSupportedMimeTypeOrNull("audio/vorbis"))
            .isEqualTo(CastAudioMimeUtils.AUDIO_OGG_VORBIS)
    }
}
