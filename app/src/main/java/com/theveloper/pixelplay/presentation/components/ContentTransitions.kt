package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import com.theveloper.pixelplay.presentation.navigation.aospSharedAxisEnter
import com.theveloper.pixelplay.presentation.navigation.aospSharedAxisExit
import com.theveloper.pixelplay.presentation.navigation.aospSharedAxisPopEnter
import com.theveloper.pixelplay.presentation.navigation.aospSharedAxisPopExit
import com.theveloper.pixelplay.presentation.navigation.cleanFadeIn
import com.theveloper.pixelplay.presentation.navigation.cleanFadeOut
import com.theveloper.pixelplay.ui.theme.AppMotion

// Transitions for content that changes inside a screen, for `AnimatedContent` and dialogs. Pick one by
// situation (docs/standards/UI_UX_STANDARDS.md, Motion). Whole screens use navigation/Transitions.kt.
//
// The content lambda must only read the state it is given: the old content is still drawn while it
// leaves. Set `contentKey` when that state also changes without a visible switch, or it fades each time.

private const val ICON_SWAP_SCALE = 0.68f

/** The lyrics rise by this fraction of the player's height, and start this much smaller. */
private const val PLAYER_LAYER_RISE_DIVISOR = 5
private const val PLAYER_LAYER_SCALE = 0.94f

/**
 * Content changes in place: loading, results, empty, another panel, a new title.
 *
 * Set [animateSize] to false where the parent decides the size (`weight`, `fillMaxSize`) and that size
 * changes together with the content. The running size animation would overflow the parent and shift it.
 */
fun contentSwitch(animateSize: Boolean = true): ContentTransform = ContentTransform(
    targetContentEnter = cleanFadeIn(AppMotion.DURATION_SWITCH),
    initialContentExit = cleanFadeOut(AppMotion.DURATION_SWITCH),
    sizeTransform = if (animateSize) SizeTransform(clip = false) else null
)

/** Steps or tabs that sit side by side: both slide by a full width, without a fade. */
fun contentStep(forward: Boolean): ContentTransform {
    val direction = if (forward) 1 else -1
    return slideInHorizontally(
        animationSpec = tween(AppMotion.DURATION_PAGE, easing = AppMotion.EasingEmphasized)
    ) { it * direction } togetherWith slideOutHorizontally(
        animationSpec = tween(AppMotion.DURATION_PAGE, easing = AppMotion.EasingEmphasized)
    ) { -it * direction }
}

/** Opens a child inside the same screen, such as a folder, or goes back. Same motion as a page. */
fun contentOpen(forward: Boolean): ContentTransform = if (forward) {
    aospSharedAxisEnter() togetherWith aospSharedAxisExit()
} else {
    aospSharedAxisPopEnter() togetherWith aospSharedAxisPopExit()
}

/** The icon of a button changes, such as play and pause. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun iconSwap(motionScheme: MotionScheme): ContentTransform =
    (scaleIn(motionScheme.fastSpatialSpec(), initialScale = ICON_SWAP_SCALE) +
        fadeIn(motionScheme.fastEffectsSpec())) togetherWith
        (scaleOut(motionScheme.fastSpatialSpec(), targetScale = ICON_SWAP_SCALE) +
            fadeOut(motionScheme.fastEffectsSpec()))

/**
 * A dialog that covers the whole screen, such as creating a playlist or editing a song. It slides over the
 * screen without a fade: half transparent, its form would mix with the screen behind it.
 */
fun fullScreenDialogEnter(): EnterTransition = slideInVertically(
    animationSpec = tween(AppMotion.DURATION_PAGE, easing = AppMotion.EasingEmphasizedDecelerate)
) { it }

fun fullScreenDialogExit(): ExitTransition = slideOutVertically(
    animationSpec = tween(AppMotion.DURATION_EXIT, easing = AppMotion.EasingEmphasizedAccelerate)
) { it }

/**
 * Turns off the fade that Android adds to every dialog window, which would run on top of
 * [fullScreenDialogEnter]. Call it first inside the `Dialog`.
 */
@Composable
fun DisableDialogWindowAnimation() {
    val view = LocalView.current
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.setWindowAnimations(0)
    }
}

// The lyrics cover the player but share its background, so their text would be readable on top of the
// artwork. The player therefore fades with `coveredByLayerSpec`: only one of the two is ever visible.

fun playerLayerEnter(): EnterTransition = slideInVertically(
    animationSpec = tween(AppMotion.DURATION_HERO, easing = AppMotion.EasingEmphasizedDecelerate)
) { it / PLAYER_LAYER_RISE_DIVISOR } + scaleIn(
    animationSpec = tween(AppMotion.DURATION_HERO, easing = AppMotion.EasingEmphasizedDecelerate),
    initialScale = PLAYER_LAYER_SCALE
) + cleanFadeIn(AppMotion.DURATION_SWITCH)

fun playerLayerExit(): ExitTransition = slideOutVertically(
    animationSpec = tween(AppMotion.DURATION_EXIT, easing = AppMotion.EasingEmphasizedAccelerate)
) { it / PLAYER_LAYER_RISE_DIVISOR } + scaleOut(
    animationSpec = tween(AppMotion.DURATION_EXIT, easing = AppMotion.EasingEmphasizedAccelerate),
    targetScale = PLAYER_LAYER_SCALE
) + cleanFadeOut(AppMotion.DURATION_SWITCH)

/** Alpha of the player under such a layer: gone before the layer shows, back after it has left. */
fun coveredByLayerSpec(covered: Boolean): FiniteAnimationSpec<Float> = if (covered) {
    tween(
        durationMillis = AppMotion.fadeOutPart(AppMotion.DURATION_SWITCH),
        easing = AppMotion.EasingEmphasizedAccelerate
    )
} else {
    tween(
        durationMillis = AppMotion.fadeInPart(AppMotion.DURATION_SWITCH),
        delayMillis = AppMotion.fadeOutPart(AppMotion.DURATION_SWITCH),
        easing = AppMotion.EasingEmphasizedDecelerate
    )
}
