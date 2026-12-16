package com.theveloper.pixelplay.utils

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.nio.ByteBuffer

object AudioDecoder {

    private const val TIMEOUT_US = 1000L

    suspend fun decodeToFloatArray(context: Context, uri: Uri, requiredSamples: Int): Result<FloatArray> = withContext(Dispatchers.IO) {
        if (requiredSamples <= 0) {
            return@withContext Result.success(FloatArray(0))
        }
        runCatching {
            var extractor: MediaExtractor? = null
            var decoder: MediaCodec? = null
            try {
                val localExtractor = MediaExtractor().also { extractor = it }
                localExtractor.setDataSource(context, uri, null)

                val trackIndex = findAudioTrack(localExtractor)
                if (trackIndex == -1) {
                    error("No audio track found in the file.")
                }
                localExtractor.selectTrack(trackIndex)
                val inputFormat = localExtractor.getTrackFormat(trackIndex)

                val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: error("MIME type not found.")
                val localDecoder = MediaCodec.createDecoderByType(mime).also { decoder = it }
                localDecoder.configure(inputFormat, null, null, 0)
                localDecoder.start()

                var outputFormat = localDecoder.outputFormat
                val pcmData = mutableListOf<Float>()
                val bufferInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false

                while (!outputDone && pcmData.size < requiredSamples) {
                    coroutineContext.ensureActive()
                    if (!inputDone) {
                        val inputBufferIndex = localDecoder.dequeueInputBuffer(TIMEOUT_US)
                        if (inputBufferIndex >= 0) {
                            val inputBuffer = localDecoder.getInputBuffer(inputBufferIndex)
                            if (inputBuffer == null) {
                                Timber.tag("AudioDecoder").w("Decoder input buffer was null, ending input early")
                                localDecoder.queueInputBuffer(
                                    inputBufferIndex,
                                    0,
                                    0,
                                    0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val sampleSize = localExtractor.readSampleData(inputBuffer, 0)
                                if (sampleSize < 0) {
                                    localDecoder.queueInputBuffer(
                                        inputBufferIndex,
                                        0,
                                        0,
                                        0,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    inputDone = true
                                } else {
                                    localDecoder.queueInputBuffer(
                                        inputBufferIndex,
                                        0,
                                        sampleSize,
                                        localExtractor.sampleTime,
                                        0
                                    )
                                    localExtractor.advance()
                                }
                            }
                        }
                    }

                    var outputBufferIndex = localDecoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    while (outputBufferIndex >= 0 || outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            outputFormat = localDecoder.outputFormat
                            outputBufferIndex = localDecoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                            continue
                        }

                        val outputBuffer = localDecoder.getOutputBuffer(outputBufferIndex)
                        if (outputBuffer == null) {
                            Timber.tag("AudioDecoder").w("Decoder output buffer was null, skipping chunk")
                        } else if (bufferInfo.size > 0) {
                            val activeFormat = runCatching { localDecoder.outputFormat }.getOrDefault(outputFormat)
                            pcmData.addAll(
                                byteBufferToFloatArray(
                                    buffer = outputBuffer,
                                    offset = bufferInfo.offset,
                                    size = bufferInfo.size,
                                    format = activeFormat
                                ).asList()
                            )
                        }
                        localDecoder.releaseOutputBuffer(outputBufferIndex, false)

                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                            break
                        }
                        if (pcmData.size >= requiredSamples) break

                        outputBufferIndex = localDecoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    }
                }

                Timber.tag("AudioDecoder").d("Successfully decoded ${pcmData.size} samples.")

                // Pad with silence if the track is shorter than the requested sample count.
                if (pcmData.size < requiredSamples) {
                    val padding = FloatArray(requiredSamples - pcmData.size) { 0f }
                    pcmData.addAll(padding.asList())
                }

                pcmData.toFloatArray().copyOf(requiredSamples)
            } finally {
                runCatching { decoder?.stop() }
                runCatching { decoder?.release() }
                runCatching { extractor?.release() }
            }
        }.onFailure { error ->
            if (error is CancellationException) throw error
        }
    }

    private fun findAudioTrack(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME)
            if (mime?.startsWith("audio/") == true) {
                return i
            }
        }
        return -1
    }

    internal fun byteBufferToFloatArray(
        buffer: ByteBuffer,
        offset: Int,
        size: Int,
        format: MediaFormat
    ): FloatArray {
        if (size <= 0) return FloatArray(0)
        val safeOffset = offset.coerceIn(0, buffer.capacity())
        val safeLimit = (safeOffset + size).coerceIn(safeOffset, buffer.capacity())
        val sliced = buffer.duplicate().apply {
            position(safeOffset)
            limit(safeLimit)
        }.slice().order(buffer.order())

        val pcmEncoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else {
            AudioFormat.ENCODING_PCM_16BIT
        }

        return when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_16BIT -> {
                val shortBuffer = sliced.asShortBuffer()
                FloatArray(shortBuffer.remaining()) {
                    shortBuffer.get().toFloat() / Short.MAX_VALUE
                }
            }
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val floatBuffer = sliced.asFloatBuffer()
                FloatArray(floatBuffer.remaining()) { floatBuffer.get() }
            }
            else -> throw UnsupportedOperationException("Unsupported PCM encoding: $pcmEncoding")
        }
    }
}
