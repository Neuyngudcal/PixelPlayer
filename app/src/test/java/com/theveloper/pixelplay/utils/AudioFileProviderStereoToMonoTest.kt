package com.theveloper.pixelplay.utils

import android.media.AudioFormat
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AudioFileProviderStereoToMonoTest {

    @Test
    fun stereoToMono_handlesNonMultipleOfFourLengthsWithoutOutOfBounds() {
        assertThat(AudioFileProvider.stereoToMono(byteArrayOf())).isEmpty()
        assertThat(AudioFileProvider.stereoToMono(byteArrayOf(1, 2, 3))).isEmpty()

        // 1 complete stereo frame (4 bytes) + 2 trailing partial bytes = 6 bytes
        // Left = 100 (0x64, 0x00), Right = 200 (0xC8, 0x00) -> Avg = 150 (0x96, 0x00)
        val input = byteArrayOf(0x64, 0x00, 0xC8.toByte(), 0x00, 0x11, 0x22)
        val mono = AudioFileProvider.stereoToMono(input)

        assertThat(mono).isEqualTo(byteArrayOf(0x96.toByte(), 0x00))
    }

    @Test
    fun stereoToMono_averagesSigned16BitSamplesCorrectly() {
        // Left = -1000 (0x18, 0xFC), Right = 1000 (0xE8, 0x03) -> Avg = 0
        val input = byteArrayOf(0x18, 0xFC.toByte(), 0xE8.toByte(), 0x03)
        val mono = AudioFileProvider.stereoToMono(input)

        assertThat(mono).isEqualTo(byteArrayOf(0x00, 0x00))
    }

    @Test
    fun pcmToMono16Bit_downmixesSixChannel16BitAudio() {
        val channels = listOf<Short>(100, 200, 300, 400, 500, 900) // avg = 400
        val buffer = ByteBuffer.allocate(channels.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        channels.forEach { buffer.putShort(it) }

        val mono = AudioFileProvider.pcmToMono16Bit(
            pcmBytes = buffer.array(),
            channelCount = 6,
            pcmEncoding = AudioFormat.ENCODING_PCM_16BIT,
        )

        val resultSample = ByteBuffer.wrap(mono).order(ByteOrder.LITTLE_ENDIAN).short
        assertThat(resultSample).isEqualTo(400.toShort())
    }

    @Test
    fun pcmToMono16Bit_downmixesStereoFloatPcmTo16BitMono() {
        val buffer = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putFloat(1.0f)
        buffer.putFloat(0.0f) // avg = 0.5f

        val mono = AudioFileProvider.pcmToMono16Bit(
            pcmBytes = buffer.array(),
            channelCount = 2,
            pcmEncoding = AudioFormat.ENCODING_PCM_FLOAT,
        )

        val resultSample = ByteBuffer.wrap(mono).order(ByteOrder.LITTLE_ENDIAN).short
        assertThat(resultSample.toInt()).isIn(16_383..16_384)
    }
}
