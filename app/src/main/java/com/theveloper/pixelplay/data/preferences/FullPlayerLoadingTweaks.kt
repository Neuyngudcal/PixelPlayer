package com.theveloper.pixelplay.data.preferences

/**
 * Optional delays for the full player content, set in Experimental settings.
 *
 * Off by default: the content is already composed while the player is collapsed, so dragging the
 * player up shows the real artwork and controls instead of gray placeholders.
 */
data class FullPlayerLoadingTweaks(
    val delayAll: Boolean = false,
    val delayAlbumCarousel: Boolean = false,
    val delaySongMetadata: Boolean = false,
    val delayProgressBar: Boolean = false,
    val delayControls: Boolean = false,
    val showPlaceholders: Boolean = true,
    val transparentPlaceholders: Boolean = false,
    val applyPlaceholdersOnClose: Boolean = false,
    val switchOnDragRelease: Boolean = true,
    val contentAppearThresholdPercent: Int = 98,
    val contentCloseThresholdPercent: Int = 0
)
