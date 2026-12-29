package com.theveloper.pixelplay.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.theveloper.pixelplay.ui.theme.AppMotion

// Screen transitions follow the M3 patterns (m3.material.io/styles/motion/transitions). They use
// easing + duration, not springs, and must not bounce. In all of them the old screen fades out
// completely before the new one fades in. The one exception is the back gesture, see below.

/** Scale of the screen that is one level behind, or that is about to come forward. */
private const val BEHIND_SCALE = 0.92f

/** How far a page travels sideways, as a fraction of its width. */
private const val PAGE_SLIDE_DIVISOR = 3

/** Scale of a page at the end of the back gesture. */
private const val BACK_GESTURE_SCALE = 0.85f

internal fun cleanFadeIn(durationMillis: Int): EnterTransition = fadeIn(
    animationSpec = tween(
        durationMillis = AppMotion.fadeInPart(durationMillis),
        delayMillis = AppMotion.fadeOutPart(durationMillis),
        easing = AppMotion.EasingEmphasizedDecelerate
    )
)

internal fun cleanFadeOut(durationMillis: Int): ExitTransition = fadeOut(
    animationSpec = tween(
        durationMillis = AppMotion.fadeOutPart(durationMillis),
        easing = AppMotion.EasingEmphasizedAccelerate
    )
)

private fun <T> pageSpec(): FiniteAnimationSpec<T> =
    tween(durationMillis = AppMotion.DURATION_PAGE, easing = AppMotion.EasingEmphasized)

// M3 "Top level" pattern (fade through): a tap on the navigation bar or rail, from any screen.
fun topLevelFadeThroughEnter(): EnterTransition =
    cleanFadeIn(AppMotion.DURATION_SWITCH) + scaleIn(
        initialScale = BEHIND_SCALE,
        animationSpec = tween(
            durationMillis = AppMotion.fadeInPart(AppMotion.DURATION_SWITCH),
            delayMillis = AppMotion.fadeOutPart(AppMotion.DURATION_SWITCH),
            easing = AppMotion.EasingEmphasizedDecelerate
        )
    )

fun topLevelFadeThroughExit(): ExitTransition = cleanFadeOut(AppMotion.DURATION_SWITCH)

// M3 "Forward and backward" pattern (shared axis X). Going back is the exact mirror of going forward.

/** Forward: the child comes in from the right. */
fun aospSharedAxisEnter(): EnterTransition =
    slideInHorizontally(animationSpec = pageSpec()) { it / PAGE_SLIDE_DIVISOR } +
        cleanFadeIn(AppMotion.DURATION_PAGE)

/** Forward: the parent leaves to the left and sinks back. */
fun aospSharedAxisExit(): ExitTransition =
    slideOutHorizontally(animationSpec = pageSpec()) { -it / PAGE_SLIDE_DIVISOR } +
        scaleOut(targetScale = BEHIND_SCALE, animationSpec = pageSpec()) +
        cleanFadeOut(AppMotion.DURATION_PAGE)

/** Back: the parent returns from the left and comes forward. */
fun aospSharedAxisPopEnter(): EnterTransition =
    slideInHorizontally(animationSpec = pageSpec()) { -it / PAGE_SLIDE_DIVISOR } +
        scaleIn(initialScale = BEHIND_SCALE, animationSpec = pageSpec()) +
        cleanFadeIn(AppMotion.DURATION_PAGE)

/** Back: the child leaves to the right, where it came from. */
fun aospSharedAxisPopExit(): ExitTransition =
    slideOutHorizontally(animationSpec = pageSpec()) { it / PAGE_SLIDE_DIVISOR } +
        cleanFadeOut(AppMotion.DURATION_PAGE)

// Predictive back: the finger scrubs the transition, so the page has to stay visible under it. A
// clean fade would make it vanish at 35 % of the drag, before the user has decided to go back. The
// parent shows through blurred and dimmed (ScreenWrapper), so the two still do not compete.

fun backGestureEnter(): EnterTransition =
    slideInHorizontally(animationSpec = pageSpec()) { -it / PAGE_SLIDE_DIVISOR } +
        fadeIn(animationSpec = pageSpec())

/** Barely moves during the drag (accelerate easing), then slides off once the gesture is confirmed. */
fun backGestureExit(): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(
            durationMillis = AppMotion.DURATION_PAGE,
            easing = AppMotion.EasingEmphasizedAccelerate
        )
    ) { it } + scaleOut(targetScale = BACK_GESTURE_SCALE, animationSpec = pageSpec())

// M3 "Container transform" (hero image variant: Library album card -> AlbumDetail header). The
// artwork + header morph in the shared-transition overlay (SharedHeroTransitions.kt); around it the
// screens change with a clean fade.
fun containerTransformEnter(): EnterTransition = cleanFadeIn(AppMotion.DURATION_HERO)

fun containerTransformExit(): ExitTransition = cleanFadeOut(AppMotion.DURATION_HERO)

/**
 * The grid behind an album while the finger drags it back. It shows from the start of the drag: with a
 * clean fade the artwork would hang over an empty screen for as long as the finger rests.
 */
fun containerTransformBackGestureEnter(): EnterTransition = fadeIn(
    animationSpec = tween(
        durationMillis = AppMotion.DURATION_HERO,
        easing = AppMotion.EasingEmphasizedDecelerate
    )
)
