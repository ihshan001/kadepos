package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Shapes as M3Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * KadePOS theme — the single place the app's look is expressed.
 *
 * Before this file, sixteen screens each built their own colours from raw hex
 * values, their own padding from raw dp, and their own type sizes. Now there is
 * one entry point: wrap the app (or a preview) in [KadeTheme] and every token
 * in the app follows.
 *
 * Three things are provided:
 *  1. The Material 3 [MaterialTheme] — colour scheme, [Typography], shapes.
 *  2. [LocalKadeColors] — the design tokens as a value, for components that
 *     need a token Material does not model (pale product tiles, brand gradient).
 *  3. [LocalKadeDark] — lets a composable ask whether it is on a dark surface
 *     without reading the system setting itself.
 *
 * The product is **light-first**: a shop counter is a bright place and the
 * approved design is light. [darkTheme] therefore defaults to `false` rather
 * than following the system, so the app looks the same on every phone. Pass it
 * explicitly (or wire it to a preference later) to opt in — every screen already
 * reads its colours from tokens, so nothing else has to change.
 */

private val LightScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandOnPrimary,
    primaryContainer = BrandSurface,
    onPrimaryContainer = BrandPrimaryDark,
    secondary = BrandAccent,
    onSecondary = BrandOnPrimary,
    secondaryContainer = BrandSurface,
    onSecondaryContainer = BrandPrimaryDark,
    tertiary = BrandPrimaryLight,
    onTertiary = BrandPrimaryDark,
    error = StatusRed,
    onError = Color.White,
    errorContainer = StatusRedBg,
    onErrorContainer = StatusRed,
    background = LightBackground,
    onBackground = TextPrimary,
    surface = LightSurface,
    onSurface = TextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = LightBorderStrong,
    outlineVariant = LightBorder,
    surfaceTint = BrandPrimary,
    scrim = Scrim
)

private val DarkScheme = darkColorScheme(
    primary = DarkBrandPrimary,
    onPrimary = Color(0xFF06101F),
    primaryContainer = DarkBrandSurface,
    onPrimaryContainer = DarkTextPrimary,
    secondary = Color(0xFF7FB3FF),
    onSecondary = Color(0xFF06101F),
    secondaryContainer = DarkBrandSurface,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = Color(0xFF23344F),
    onTertiary = DarkTextPrimary,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3A1A18),
    errorContainer = Color(0xFF3A1A18),
    onErrorContainer = Color(0xFFFF8A80),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF3A4761),
    outlineVariant = Color(0xFF2A3549),
    surfaceTint = DarkBrandPrimary,
    scrim = Color(0xBB000000)
)

/** Material shapes, mapped to the token radii so `Card()`, `Button()` and
 *  `AlertDialog()` all agree with the hand-built components. */
private val KadeShapes = M3Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** True when the composition is rendering on a dark palette. */
val LocalKadeDark = staticCompositionLocalOf { false }

@Composable
fun KadeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkKadeColors else KadeColors()
    CompositionLocalProvider(
        LocalKadeColors provides colors,
        LocalKadeDark provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = Typography,
            shapes = KadeShapes,
            content = content
        )
    }
}

/**
 * The old name, kept so nothing breaks mid-migration. New code should call
 * [KadeTheme].
 */
@Composable
fun ArroPosTheme(content: @Composable () -> Unit) = KadeTheme(content = content)

@Deprecated("Renamed to KadeTheme", ReplaceWith("KadeTheme(content)"))
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) = KadeTheme(darkTheme = darkTheme, content = content)
