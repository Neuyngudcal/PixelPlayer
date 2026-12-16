package com.theveloper.pixelplay.presentation.viewmodel.exts

import android.content.Context
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class DeckControllerTest {

    private fun attachPlayer(controller: DeckController, player: ExoPlayer) {
        val field = DeckController::class.java.getDeclaredField("player")
        field.isAccessible = true
        field.set(controller, player)
    }

    @Test
    fun `nudge returns early when duration is C TIME_UNSET or zero`() {
        val controller = DeckController(mockk<Context>(relaxed = true))
        val player = mockk<ExoPlayer>(relaxed = true)
        attachPlayer(controller, player)

        every { player.duration } returns C.TIME_UNSET
        every { player.currentPosition } returns 500L
        controller.nudge(100L)

        every { player.duration } returns 0L
        controller.nudge(-100L)

        verify(exactly = 0) { player.seekTo(any<Long>()) }
    }

    @Test
    fun `nudge clamps seek position within valid duration`() {
        val controller = DeckController(mockk<Context>(relaxed = true))
        val player = mockk<ExoPlayer>(relaxed = true)
        attachPlayer(controller, player)

        every { player.duration } returns 10_000L
        every { player.currentPosition } returns 9_950L
        controller.nudge(200L)

        verify(exactly = 1) { player.seekTo(10_000L) }
    }
}
