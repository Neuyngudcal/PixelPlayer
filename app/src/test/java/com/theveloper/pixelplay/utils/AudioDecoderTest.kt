package com.theveloper.pixelplay.utils

import android.media.AudioFormat
import android.media.MediaFormat
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AudioDecoderTest {

    @Test
    fun byteBufferToFloatArray_slicesOffsetAndSizeWithByteOrderFor16BitPcm() {
        val buffer = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN)
        // 2 bytes garbage padding at start
        buffer.putShort(0x7FFF)
        // 4 bytes (2 samples) at offset = 2, size = 4: 0 and Short.MAX_VALUE
        buffer.putShort(0)
        buffer.putShort(Short.MAX_VALUE)
        // 4 bytes trailing garbage
        buffer.putShort(-1234)
        buffer.rewind()

        val format = mockk<MediaFormat> {
            every { containsKey(MediaFormat.KEY_PCM_ENCODING) } returns true
            every { getInteger(MediaFormat.KEY_PCM_ENCODING) } returns AudioFormat.ENCODING_PCM_16BIT
        }

        val samples = AudioDecoder.byteBufferToFloatArray(
            buffer = buffer,
            offset = 2,
            size = 4,
            format = format,
        )

        assertThat(samples).hasLength(2)
        assertThat(samples[0]).isWithin(0.0001f).of(0f)
        assertThat(samples[1]).isWithin(0.0001f).of(1f)
    }

    @Test
    fun byteBufferToFloatArray_handlesFloatPcmEncodingFromOutputFormat() {
        val buffer = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putFloat(999f) // padding at offset 0
        buffer.putFloat(0.25f) // at offset 4
        buffer.putFloat(-0.5f) // at offset 8
        buffer.rewind()

        val format = mockk<MediaFormat> {
            every { containsKey(MediaFormat.KEY_PCM_ENCODING) } returns true
            every { getInteger(MediaFormat.KEY_PCM_ENCODING) } returns AudioFormat.ENCODING_PCM_FLOAT
        }

        val samples = AudioDecoder.byteBufferToFloatArray(
            buffer = buffer,
            offset = 4,
            size = 8,
            format = format,
        )

        assertThat(samples).hasLength(2)
        assertThat(samples[0]).isWithin(0.0001f).of(0.25f)
        assertThat(samples[1]).isWithin(0.0001f).of(-0.5f)
    }
}
