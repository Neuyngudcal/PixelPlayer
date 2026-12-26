package com.theveloper.pixelplay.presentation.components.scoped

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AnimatedNavIconTest {

    @Test
    fun `icon is an outline at rest and filled once selected`() {
        assertThat(navIconFill(0f)).isEqualTo(0f)
        assertThat(navIconFill(1f)).isEqualTo(1f)
        // The spring overshoots on both ends.
        assertThat(navIconFill(-0.02f)).isEqualTo(0f)
        assertThat(navIconFill(1.02f)).isEqualTo(1f)
    }

    @Test
    fun `search lens is whole at both ends and edge-on halfway`() {
        assertThat(searchLensScale(0f)).isWithin(0.001f).of(1f)
        assertThat(searchLensScale(0.5f)).isWithin(0.001f).of(0f)
        assertThat(searchLensScale(1f)).isWithin(0.001f).of(1f)
    }

    @Test
    fun `equalizer bars return to their rest heights`() {
        val rest = listOf(80f, 240f, 400f, 240f, 80f)
        rest.forEachIndexed { index, height ->
            assertThat(equalizerBarHalfHeight(index, 0f)).isWithin(0.01f).of(height)
            assertThat(equalizerBarHalfHeight(index, 1f)).isWithin(0.01f).of(height)
            // Never shorter than its round caps, never outside the icon.
            (0..100).forEach { step ->
                assertThat(equalizerBarHalfHeight(index, step / 100f)).isAtLeast(40f)
                assertThat(equalizerBarHalfHeight(index, step / 100f)).isAtMost(480f)
            }
        }
    }
}
