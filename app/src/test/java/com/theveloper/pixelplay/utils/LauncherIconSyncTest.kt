package com.theveloper.pixelplay.utils

import android.app.UiModeManager
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.LocalTime

class LauncherIconSyncTest {

    private fun delayAt(
        now: String,
        isNight: Boolean,
        mode: Int = UiModeManager.MODE_NIGHT_CUSTOM,
        start: String = "18:00",
        end: String = "06:00",
    ): Duration? = nextNightCheckDelay(
        nightMode = mode,
        isNight = isNight,
        now = LocalTime.parse(now),
        start = LocalTime.parse(start),
        end = LocalTime.parse(end),
    )

    @Test
    fun `a theme set by hand needs no timed check`() {
        assertThat(delayAt("12:00", isNight = false, mode = UiModeManager.MODE_NIGHT_NO)).isNull()
        assertThat(delayAt("12:00", isNight = true, mode = UiModeManager.MODE_NIGHT_YES)).isNull()
    }

    @Test
    fun `sunset schedule is checked every hour`() {
        assertThat(delayAt("12:00", isNight = false, mode = UiModeManager.MODE_NIGHT_AUTO))
            .isEqualTo(Duration.ofHours(1))
    }

    @Test
    fun `waits until one minute after the next scheduled switch`() {
        assertThat(delayAt("12:00", isNight = false)).isEqualTo(Duration.ofMinutes(6 * 60 + 1))
        assertThat(delayAt("23:00", isNight = true)).isEqualTo(Duration.ofMinutes(7 * 60 + 1))
        assertThat(delayAt("02:00", isNight = true)).isEqualTo(Duration.ofMinutes(4 * 60 + 1))
    }

    @Test
    fun `handles a dark period that does not cross midnight`() {
        assertThat(delayAt("08:00", isNight = false, start = "09:00", end = "17:00"))
            .isEqualTo(Duration.ofMinutes(61))
        assertThat(delayAt("10:00", isNight = true, start = "09:00", end = "17:00"))
            .isEqualTo(Duration.ofMinutes(7 * 60 + 1))
    }

    @Test
    fun `at the exact switch time the new theme is expected`() {
        assertThat(delayAt("18:00", isNight = true)).isEqualTo(Duration.ofMinutes(12 * 60 + 1))
        assertThat(delayAt("18:00", isNight = false)).isEqualTo(Duration.ofMinutes(15))
    }

    @Test
    fun `checks again with growing delays when the switch is late`() {
        assertThat(delayAt("18:01", isNight = false)).isEqualTo(Duration.ofMinutes(15))
        assertThat(delayAt("19:00", isNight = false)).isEqualTo(Duration.ofHours(1))
        assertThat(delayAt("21:00", isNight = false)).isEqualTo(Duration.ofHours(3))
        // Never later than the next switch.
        assertThat(delayAt("05:00", isNight = false)).isEqualTo(Duration.ofMinutes(61))
    }
}
