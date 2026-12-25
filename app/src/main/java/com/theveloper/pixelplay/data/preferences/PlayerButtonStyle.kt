package com.theveloper.pixelplay.data.preferences

/** Color style of the buttons of the player, its lyrics and queue panels, and the full lyrics screen. */
object PlayerButtonStyle {
    /** Translucent controls on the ambient background of the player. */
    const val BLENDED = "blended"

    /** Black or white controls, with the album accent color while pressed or on. */
    const val SOLID = "solid"

    fun fromStored(value: String?): String = if (value == SOLID) SOLID else BLENDED
}
