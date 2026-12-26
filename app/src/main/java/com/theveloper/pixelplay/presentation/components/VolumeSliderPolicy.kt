package com.theveloper.pixelplay.presentation.components

import kotlin.math.roundToInt

/**
 * `steps` for a volume `Slider`, so that it only stops where the device can: Android and Cast
 * devices round the volume to whole levels, and a free slider would jump there after the drag.
 *
 * @param levels number of volume levels above silence, or 0 when unknown (free slider).
 */
internal fun volumeSliderSteps(levels: Int): Int = (levels - 1).coerceAtLeast(0)

/** Text of the volume next to the slider: a percentage, or level / max for a device with its own scale. */
internal fun volumeLabel(value: Float, max: Float): String =
    if (max <= 1f) {
        "${(value * 100).roundToInt()}%"
    } else {
        "${value.roundToInt()} / ${max.roundToInt()}"
    }
