package com.theveloper.pixelplay.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme

/**
 * The only durations and easings a transition may use when an API needs a `tween` (screen changes,
 * container transform, phased fades, size changes that must not overshoot). Everything else reads its
 * springs from `MaterialTheme.motionScheme`. `scripts/check-standards.sh` reports numbers written elsewhere.
 *
 * Values are the official M3 `MotionTokens`. Which pattern goes where: docs/standards/UI_UX_STANDARDS.md, Motion.
 */
object AppMotion {
    /** Tiny fades: an icon or a label that swaps in place. DurationShort2. */
    const val DURATION_QUICK = 100

    /** Something leaves the screen for good. DurationShort4. */
    const val DURATION_EXIT = 200

    /** Content or a top-level destination changes in place. DurationMedium2. */
    const val DURATION_SWITCH = 300

    /** A screen opens on top of its parent, or goes back to it. DurationMedium3. */
    const val DURATION_PAGE = 350

    /** Waits and effects that have to last as long as the player sheet moves. DurationMedium4. */
    const val DURATION_SHEET = 400

    /** An album card grows into its page. DurationLong1. */
    const val DURATION_CONTAINER = 450

    /** Hero moments: an element grows into the next screen. DurationLong2. */
    const val DURATION_HERO = 500

    /**
     * Share of a transition in which the old content fades out completely. The new content only starts
     * to fade in afterwards, so the two are never readable on top of each other (M3 "clean fades").
     */
    private const val FADE_OUT_PERCENT = 35

    /** Begins and ends on screen. */
    val EasingEmphasized = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    /** Enters: starts at peak velocity and settles gently. */
    val EasingEmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    /** Leaves: starts slowly and speeds up. */
    val EasingEmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    /** Dim and blur behind a page: ramps in late, so the screen behind stays readable at first. */
    val EasingLate = CubicBezierEasing(0.5f, 0f, 0.8f, 0.2f)

    /** Size, progress or list placement that changes on screen and must not overshoot. */
    fun <T> emphasized(durationMillis: Int = DURATION_SWITCH): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = EasingEmphasized)

    /** A collapsing header settles on its nearest stop after the finger lifts. No bounce past the edge. */
    fun <T> headerSnap(): SpringSpec<T> = spring(stiffness = Spring.StiffnessMedium)

    /** Length of the fade-out part of a transition that lasts [durationMillis]. */
    fun fadeOutPart(durationMillis: Int): Int = durationMillis * FADE_OUT_PERCENT / 100

    /** Length of the fade-in part, which starts after [fadeOutPart]. */
    fun fadeInPart(durationMillis: Int): Int = durationMillis - fadeOutPart(durationMillis)
}
