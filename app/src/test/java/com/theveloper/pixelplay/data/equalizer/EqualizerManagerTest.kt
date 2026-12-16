package com.theveloper.pixelplay.data.equalizer

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EqualizerManagerTest {

    @Test
    fun `failed audio session does not disable equalizer for subsequent valid sessions`() = runTest {
        val eqSession20 = mockk<Equalizer>(relaxed = true).apply {
            every { bandLevelRange } returns shortArrayOf(-1500, 1500)
            every { numberOfBands } returns 5.toShort()
        }

        val manager = EqualizerManager().apply {
            equalizerFactory = { sessionId ->
                if (sessionId == 10) {
                    throw IllegalStateException("Offload session does not expose EQ")
                }
                eqSession20
            }
            bassBoostFactory = { throw UnsupportedOperationException("No BassBoost") }
            virtualizerFactory = { throw UnsupportedOperationException("No Virtualizer") }
            loudnessEnhancerFactory = { throw UnsupportedOperationException("No Loudness") }
        }

        manager.restoreState(
            enabled = true,
            presetName = "flat",
            customBands = List(10) { 0 },
            bassBoostEnabled = true,
            bassBoostStrength = 500,
            virtualizerEnabled = false,
            virtualizerStrength = 0,
            loudnessEnabled = false,
            loudnessStrength = 0,
        )

        // Session 10 fails (e.g., offload/BT), but user preferences remain intact
        manager.attachToAudioSession(10)
        assertFalse(manager.isAttached)
        assertTrue(manager.isEnabled.value)
        assertTrue(manager.bassBoostEnabled.value)

        // Session 20 succeeds when audio route switches back to normal PCM
        manager.attachToAudioSession(20)
        assertTrue(manager.isAttached)
        verify(atLeast = 1) { eqSession20.enabled = true }
    }

    @Test
    fun `concurrent attachToAudioSession calls serialize via Mutex without leaking previous session`() = runTest {
        val createdBySession = mutableMapOf<Int, Equalizer>()
        val manager = EqualizerManager().apply {
            equalizerFactory = { sessionId ->
                mockk<Equalizer>(relaxed = true).apply {
                    every { bandLevelRange } returns shortArrayOf(-1500, 1500)
                    every { numberOfBands } returns 5.toShort()
                    createdBySession[sessionId] = this
                }
            }
            bassBoostFactory = { mockk(relaxed = true) }
            virtualizerFactory = { mockk(relaxed = true) }
            loudnessEnhancerFactory = { mockk(relaxed = true) }
        }

        val jobs = (1..5).map { idx ->
            async { manager.attachToAudioSession(idx) }
        }
        jobs.awaitAll()

        assertTrue(manager.isAttached)
        // Every intermediate session's Equalizer (except possibly the final attached one) must be released cleanly
        val releasedCount = createdBySession.values.count { eq ->
            runCatching { verify(atLeast = 1) { eq.release() } }.isSuccess
        }
        assertTrue(releasedCount >= createdBySession.size - 1)
    }

    @Test
    fun `invalidated native equalizer does not crash getBandFrequencies or restoreState`() = runTest {
        val flakyEq = mockk<Equalizer>(relaxed = true).apply {
            every { bandLevelRange } returns shortArrayOf(-1500, 1500)
            every { numberOfBands } throws IllegalStateException("AudioEffect released")
            every { enabled = any() } throws IllegalStateException("AudioEffect released")
        }

        val manager = EqualizerManager().apply {
            equalizerFactory = { flakyEq }
            bassBoostFactory = { throw UnsupportedOperationException("No BassBoost") }
            virtualizerFactory = { throw UnsupportedOperationException("No Virtualizer") }
            loudnessEnhancerFactory = { throw UnsupportedOperationException("No Loudness") }
        }

        manager.attachToAudioSession(30)

        // getBandFrequencies must fall back cleanly instead of throwing IllegalStateException.
        val frequencies = manager.getBandFrequencies()
        assertTrue(frequencies.size == 10)

        // restoreState must not crash even when native Equalizer throws on enabled / numberOfBands.
        manager.restoreState(
            enabled = true,
            presetName = "rock",
            customBands = List(10) { 2 },
            bassBoostEnabled = false,
            bassBoostStrength = 0,
            virtualizerEnabled = false,
            virtualizerStrength = 0,
            loudnessEnabled = false,
            loudnessStrength = 0
        )
        assertTrue(manager.isEnabled.value)
    }

    @Test
    fun `concurrent release and effect setters serialize safely via effectHandleLock`() = runTest {
        val eq = mockk<Equalizer>(relaxed = true).apply {
            every { bandLevelRange } returns shortArrayOf(-1500, 1500)
            every { numberOfBands } returns 5.toShort()
        }
        val loudness = mockk<LoudnessEnhancer>(relaxed = true)

        val manager = EqualizerManager().apply {
            equalizerFactory = { eq }
            bassBoostFactory = { throw UnsupportedOperationException("No BassBoost") }
            virtualizerFactory = { throw UnsupportedOperationException("No Virtualizer") }
            loudnessEnhancerFactory = { loudness }
        }

        manager.setEnabled(true)
        manager.setLoudnessEnhancerEnabled(true)
        manager.attachToAudioSession(42)

        withContext(Dispatchers.Default) {
            val jobs = listOf(
                async {
                    repeat(50) {
                        manager.setEnabled(true)
                        manager.setLoudnessEnhancerEnabled(true)
                        manager.setLoudnessEnhancerStrength(500)
                        manager.setBassBoostEnabled(true)
                        manager.setBassBoostStrength(400)
                        manager.setVirtualizerEnabled(true)
                        manager.setVirtualizerStrength(300)
                    }
                },
                async {
                    repeat(50) {
                        manager.release()
                    }
                }
            )
            jobs.awaitAll()
        }

        manager.release()
        assertFalse(manager.isAttached)
    }
}
