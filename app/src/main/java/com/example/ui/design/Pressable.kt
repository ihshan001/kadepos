package com.example.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import com.example.ui.theme.Motion
import kotlinx.coroutines.launch

/**
 * Press feedback that is not a ripple.
 *
 * `Modifier.clickable` defaults to the Material ripple, which is the one visual
 * that instantly dates an interface as Material rather than the calm design this
 * app is going for. Every pressable surface in Arro-POS should use one of these
 * instead: [pressable] for cards and rows, [pressableScale] when only the scale
 * is wanted and the click is handled elsewhere, [pressablePill] for buttons.
 *
 * The feedback is a 0.96 scale over 90ms in, springing back over 220ms — the same
 * shape as the reference app, and cheap: scale is a draw-time transform, so it
 * allocates nothing and never triggers layout.
 */

/**
 * Clickable with scale feedback and no ripple.
 *
 * [bounded] false makes it behave like a list-wide clickable (no clip bounds on
 * the splash — there is no splash, but it also affects semantics).
 */
fun Modifier.pressable(
    enabled: Boolean = true,
    role: Role? = null,
    onClickLabel: String? = null,
    scaleTo: Float = Motion.PRESS_SCALE,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = remember { Animatable(1f, Float.VectorConverter) }
    val scope = rememberCoroutineScope()

    // Launch rather than using animateTo in a LaunchedEffect so a rapid
    // press-release-press never queues two animations behind each other.
    if (enabled) {
        val target = if (pressed) scaleTo else 1f
        if (scale.targetValue != target) {
            scope.launch {
                if (pressed) {
                    // Snap in fast — a slow shrink feels laggy on a slow phone.
                    scale.animateTo(target, tween(Motion.PRESS_IN_MS))
                } else {
                    scale.animateTo(target, Motion.pressOut())
                }
            }
        }
    }

    this
        .scale(if (enabled) scale.value else 1f)
        .clickable(
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            interactionSource = interaction,
            indication = null, // <- no ripple. This is the point of the file.
            onClick = onClick,
        )
}

/** Scale only; the caller owns the click. For rows inside a list that is itself clickable. */
fun Modifier.pressableScale(
    pressed: Boolean,
    enabled: Boolean = true,
    scaleTo: Float = Motion.PRESS_SCALE,
): Modifier = composed {
    val scale = remember { Animatable(1f, Float.VectorConverter) }
    val scope = rememberCoroutineScope()
    val target = if (pressed && enabled) scaleTo else 1f
    if (scale.targetValue != target) {
        scope.launch {
            scale.animateTo(
                target,
                if (pressed) tween(Motion.PRESS_IN_MS)
                else Motion.pressOut(),
            )
        }
    }
    this.scale(scale.value)
}

/**
 * A filled/outline pill button with scale press feedback.
 *
 * Kept here rather than in `Buttons.kt` because the v2 design's buttons are all
 * pills of 50% height, and this is the shape every new screen needs.
 */
@Composable
fun pressablePillModifier(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = Modifier.pressable(enabled = enabled, role = Role.Button, onClick = onClick)
