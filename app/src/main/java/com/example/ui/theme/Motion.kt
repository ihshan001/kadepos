package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

/**
 * The app's motion, in one place.
 *
 * Why this file exists: the app previously had almost no motion. A grep for
 * animation primitives found 5 real uses in 61 files, and every pressable was a
 * bare `Modifier.clickable` — which in Compose means the **Material ripple**. The
 * ripple is the single loudest "this is not the design we asked for" signal in an
 * otherwise calm interface: it is a grey circle that expands from the touch point,
 * and on a POS where a cashier taps twenty times a minute it makes the whole app
 * feel unsettled.
 *
 * The rules:
 *
 *  1. **Springs for anything the user directly moves** — sheets, chips, the
 *     selected segment, the cart bar. A spring settles; a tween is dragged to a
 *     stop and reads as a stutter even at 120fps.
 *  2. **Short tweens for anything the system reports** — a value counting up, a
 *     fade. These must NOT overshoot; money that bounces is untrustworthy.
 *  3. **Press feedback is scale, never ripple.** 0.96 at 90ms in, spring back.
 *  4. **Never animate layout during scroll.** If a list row changes size mid
 *     flick, the frame budget is gone. Content fades; boxes stay put.
 */
object Motion {

    // ------------------------------------------------------------------ easing
    /** Standard "ease out" — fast start, soft landing. For enters. */
    val easeOut: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** For exits. Slightly quicker than [easeOut] so dismissal feels decisive. */
    val easeIn: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    // ------------------------------------------------------------------ springs
    /**
     * Anything the user drags or picks. Damping 0.85 is the reference app's feel:
     * a small, quick overshoot that reads as "settling", not "bouncing".
     */
    fun <T> snappy(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = 380f,
    )

    /** Sheets and dialogs — heavier, so they feel like a sheet of card. */
    fun <T> sheet(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.9f,
        stiffness = 300f,
    )

    /** Small chips and toggles: fast, low overshoot. */
    fun <T> chip(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.8f,
        stiffness = 640f,
    )

    /** A gentle settle with no overshoot, for things that must not wobble. */
    fun <T> gentle(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    // ------------------------------------------------------------------- tweens
    /** Press scale in. 90ms: short enough to feel instant on a slow phone. */
    const val PRESS_IN_MS = 90
    /** Press scale back out. Longer, because release should feel elastic. */
    const val PRESS_OUT_MS = 220

    /** How far a pressed element shrinks. */
    const val PRESS_SCALE = 0.96f

    fun pressOut(): FiniteAnimationSpec<Float> = tween(PRESS_OUT_MS, easing = easeOut)

    /** Fades. Nothing user-facing should fade slower than this. */
    const val FADE_MS = 140
    const val FADE_SLOW_MS = 220

    fun fade(): FiniteAnimationSpec<Float> = tween(FADE_MS, easing = easeOut)

    /**
     * Values that count up (a total changing, a number landing). Deliberately a
     * tween, NOT a spring: overshoot on a price looks like a bug.
     */
    fun value(): FiniteAnimationSpec<Float> = tween(320, easing = easeOut)

    /** Sheet slide/fade. */
    const val SHEET_MS = 320

    /** Offset spec for anything that slides (snackbars, sheets, bars). */
    fun <T> slide(): FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = 0.9f,
        stiffness = 320f,
    )
}
