package com.theveloper.pixelplay.presentation.components

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class VolumeSliderPolicyTest {

    @Test
    fun `slider stops only at the volume levels of the device`() {
        assertThat(volumeSliderSteps(levels = 15)).isEqualTo(14)
        assertThat(volumeSliderSteps(levels = 1)).isEqualTo(0)
        // Unknown levels keep a free slider.
        assertThat(volumeSliderSteps(levels = 0)).isEqualTo(0)
    }

    @Test
    fun `volume label rounds to the nearest whole number`() {
        assertThat(volumeLabel(value = 5f / 15f, max = 1f)).isEqualTo("33%")
        assertThat(volumeLabel(value = 7f / 15f, max = 1f)).isEqualTo("47%")
        assertThat(volumeLabel(value = 1f, max = 1f)).isEqualTo("100%")
        assertThat(volumeLabel(value = 7.8f, max = 25f)).isEqualTo("8 / 25")
    }
}
