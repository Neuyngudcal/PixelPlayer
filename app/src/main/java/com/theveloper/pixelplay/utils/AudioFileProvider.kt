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
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

object AudioFileProvider {

    private const val TIMEOUT_US = 1000L
    private const val DEFAULT_SAMPLE_RATE = 44_100

    suspend fun getWavFile(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            var extractor: MediaExtractor? = null
            var decoder: MediaCodec? = null
            var fileOutputStream: FileOutputStream? = null
            var tempWavFile: File? = null
            var completed = false

            try {
                val localExtractor = MediaExtractor().also { extractor = it }
                localExtractor.setDataSource(context, uri, null)
                val trackIndex = findAudioTrack(localExtractor)
                if (trackIndex == -1) {
                    error("No audio track found.")
                }
                localExtractor.selectTrack(trackIndex)
                val inputFormat = localExtractor.getTrackFormat(trackIndex)

                val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: error("MIME type not found.")
                val localDecoder = MediaCodec.createDecoderByType(mime).also { decoder = it }
                localDecoder.configure(inputFormat, null, null, 0)
                localDecoder.start()

                val outputFile = File.createTempFile("input_mono", ".wav", context.cacheDir)
                    .also { tempWavFile = it }
                val outputStream = FileOutputStream(outputFile).also { fileOutputStream = it }
                // Write placeholder WAV header (updated once PCM length and format are finalized)
                val wavHeader = WavHeader(0, 0, 0, 0, 1)
                outputStream.write(wavHeader.asByteArray())

                var outputFormat = localDecoder.outputFormat
                var totalBytesWritten = 0
                val bufferInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false

                while (!outputDone) {
                    coroutineContext.ensureActive()
                    if (!inputDone) {
                        val inputBufferIndex = localDecoder.dequeueInputBuffer(TIMEOUT_US)
                        if (inputBufferIndex >= 0) {
                            val inputBuffer = localDecoder.getInputBuffer(inputBufferIndex)
                            if (inputBuffer == null) {
                                Timber.tag("AudioFileProvider").w("Decoder input buffer was null, ending input early")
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
                            Timber.tag("AudioFileProvider").w("Decoder output buffer was null, skipping chunk")
                        } else if (bufferInfo.size > 0) {
                            val safeOffset = bufferInfo.offset.coerceIn(0, outputBuffer.capacity())
                            val safeLimit = (safeOffset + bufferInfo.size).coerceIn(safeOffset, outputBuffer.capacity())
                            val sliced = outputBuffer.duplicate().apply {
                                position(safeOffset)
                                limit(safeLimit)
                            }
                            val chunk = ByteArray(safeLimit - safeOffset)
                            sliced.get(chunk)

                            val activeFormat = runCatching { localDecoder.outputFormat }.getOrDefault(outputFormat)
                            val channelCount = when {
                                activeFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ->
                                    activeFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ->
                                    inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                else -> 2
                            }
                            val pcmEncoding = when {
                                activeFormat.containsKey(MediaFormat.KEY_PCM_ENCODING) ->
                                    activeFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING) ->
                                    inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                else -> AudioFormat.ENCODING_PCM_16BIT
                            }
                            val monoChunk = pcmToMono16Bit(
                                pcmBytes = chunk,
                                channelCount = channelCount.coerceAtLeast(1),
                                pcmEncoding = pcmEncoding,
                            )
                            outputStream.write(monoChunk)
                            totalBytesWritten += monoChunk.size
                        }

                        localDecoder.releaseOutputBuffer(outputBufferIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                            break
                        }
                        outputBufferIndex = localDecoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    }
                }

                outputStream.flush()
                outputStream.close()
                fileOutputStream = null

                val activeFormat = runCatching { localDecoder.outputFormat }.getOrDefault(outputFormat)
                val sampleRate = when {
                    activeFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE) ->
                        activeFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE) ->
                        inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    else -> DEFAULT_SAMPLE_RATE
                }
                val finalHeader = WavHeader(
                    fileSize = totalBytesWritten + 36,
                    subchunk2Size = totalBytesWritten,
                    sampleRate = sampleRate,
                    bitsPerSample = 16,
                    numChannels = 1
                )
                finalHeader.updateHeader(outputFile)
                completed = true

                Timber.tag("AudioFileProvider").d("Mono WAV file created at: %s", outputFile.absolutePath)
                outputFile
            } finally {
                runCatching { fileOutputStream?.close() }
                runCatching { decoder?.stop() }
                runCatching { decoder?.release() }
                runCatching { extractor?.release() }
                if (!completed) {
                    runCatching { tempWavFile?.delete() }
                }
            }
        }.onFailure { error ->
            if (error is CancellationException) throw error
        }
    }

    private fun findAudioTrack(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            if (format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                return i
            }
        }
        return -1
    }

    internal fun pcmToMono16Bit(
        pcmBytes: ByteArray,
        channelCount: Int,
        pcmEncoding: Int,
    ): ByteArray {
        val safeChannels = channelCount.coerceAtLeast(1)
        return when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_16BIT -> {
                if (safeChannels == 1) {
                    val sampleBytes = (pcmBytes.size / 2) * 2
                    return pcmBytes.copyOf(sampleBytes)
                }
                val frameBytes = safeChannels * 2
                val frameCount = pcmBytes.size / frameBytes
                if (frameCount <= 0) return ByteArray(0)
                val monoPcm = ByteArray(frameCount * 2)
                for (frame in 0 until frameCount) {
                    var sum = 0
                    val frameBase = frame * frameBytes
                    for (channel in 0 until safeChannels) {
                        val sampleOffset = frameBase + channel * 2
                        val sample = (pcmBytes[sampleOffset].toInt() and 0xFF) or
                            (pcmBytes[sampleOffset + 1].toInt() shl 8)
                        sum += sample
                    }
                    val avg = (sum / safeChannels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    val monoOffset = frame * 2
                    monoPcm[monoOffset] = (avg and 0xFF).toByte()
                    monoPcm[monoOffset + 1] = ((avg ushr 8) and 0xFF).toByte()
                }
                monoPcm
            }

            AudioFormat.ENCODING_PCM_FLOAT -> {
                val frameBytes = safeChannels * 4
                val frameCount = pcmBytes.size / frameBytes
                if (frameCount <= 0) return ByteArray(0)
                val floatBuffer = ByteBuffer
                    .wrap(pcmBytes, 0, frameCount * frameBytes)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .asFloatBuffer()
                val monoPcm = ByteArray(frameCount * 2)
                for (frame in 0 until frameCount) {
                    var sum = 0f
                    for (channel in 0 until safeChannels) {
                        sum += floatBuffer.get()
                    }
                    val avg = (sum / safeChannels).coerceIn(-1f, 1f)
                    val sample = (avg * Short.MAX_VALUE)
                        .roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    val monoOffset = frame * 2
                    monoPcm[monoOffset] = (sample and 0xFF).toByte()
                    monoPcm[monoOffset + 1] = ((sample ushr 8) and 0xFF).toByte()
                }
                monoPcm
            }

            else -> throw UnsupportedOperationException("Unsupported PCM encoding: $pcmEncoding")
        }
    }

    // Mix a 16-bit PCM stereo buffer down to mono by averaging left and right channels.
    internal fun stereoToMono(stereoPcm: ByteArray): ByteArray =
        pcmToMono16Bit(
            pcmBytes = stereoPcm,
            channelCount = 2,
            pcmEncoding = AudioFormat.ENCODING_PCM_16BIT,
        )
}
