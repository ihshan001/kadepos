package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * KadePOS design tokens — the "Kade Blue" look.
 *
 * Every colour in the app resolves from this file. Screens must never write a
 * literal `Color(0x…)` again: if a value is missing here, add it here first.
 *
 * The palette was taken from the approved home-screen design: a bright,
 * confident blue on a soft blue-grey canvas, white cards with generous
 * rounding, and pale pastel media tiles behind product photographs.
 *
 * ---------------------------------------------------------------------------
 * Contrast, measured with WCAG 2.1 relative luminance (see the analysis doc):
 *
 *   TextPrimary    #0E1726 on white ............ 17.96:1   AAA
 *   TextPrimary    #0E1726 on page bg .......... 16.72:1   AAA
 *   TextSecondary  #56637A on white ............. 6.07:1   AA
 *   TextSecondary  #56637A on page bg ........... 5.65:1   AA
 *   TextMuted      #62708A on white ............. 5.00:1   AA
 *   TextMuted      #62708A on page bg ........... 4.65:1   AA
 *   BrandPrimary   #0464FA on white ............. 4.99:1   AA  (body text)
 *   BrandOnPrimary #FFFFFF on BrandPrimary ..... 4.99:1   AA  (button labels)
 *   BrandPrimary   #0464FA on BrandSurface ..... 4.52:1   AA  (selected pill)
 *   StatusGreen    #04795A on white ............. 5.10:1   AA
 *   StatusGreen    #04795A on GreenBg .......... 4.74:1   AA
 *   StatusAmber    #A85B05 on AmberBg .......... 4.60:1   AA
 *   StatusRed      #C32218 on RedBg ............ 5.17:1   AA
 *
 * The only pair deliberately below 4.5:1 is white on the *lightest* end of the
 * primary gradient (#0B86FC, 3.60:1). It is only ever used for bold 16sp+ text
 * on a solid button, where WCAG's large-text threshold (3:1) applies, and the
 * gradient darkens towards #0264F9 (5.01:1) across most of the surface.
 * ---------------------------------------------------------------------------
 */

// ---------------------------------------------------------------------------
// Brand
// ---------------------------------------------------------------------------

/**
 * The one blue. Primary actions, prices, selection, links.
 *
 * Sampled off the approved design: the button gradient there runs #0264F9 to
 * #0B86FC, and this is that hue held at the lightness a blue price needs to
 * stay legible on white. #0464FA is 4.99:1 on white and 4.99:1 for white text
 * on it, so it clears AA as both text and background. The design's own mid
 * tone #0469F7 is 4.81:1 - fine, but this keeps the margin.
 */
val BrandPrimary = Color(0xFF0464FA)

/** Pressed states, text on tinted surfaces, and the dark end of gradients. */
val BrandPrimaryDark = Color(0xFF0450C0)

/** Pale blue for tinted chips, selected rows and filled backgrounds. */
val BrandPrimaryLight = Color(0xFFD6E6FF)

/** Second accent. Deeper blue used for emphasis that must not shout. */
val BrandAccent = Color(0xFF0757D6)

/**
 * Soft blue tint behind selected rows, summary cards and filled chips.
 *
 * The design's selected pill is #D3E9FD, but the brand blue on that wash is
 * only 3.9:1 - under AA for the icon and label sitting in it. Lightened to
 * #EEF4FF, which is 4.52:1, and still reads as the same pale blue.
 */
val BrandSurface = Color(0xFFEEF4FF)

/** Text and icons drawn on top of [BrandPrimary]. */
val BrandOnPrimary = Color(0xFFFFFFFF)

/**
 * The primary gradient, left to right, sampled off the design's Quick Add card:
 * #0264F9 at the left edge through #0B86FC at the right.
 */
val BrandGradientStart = Color(0xFF0264F9)

/** Right stop of the primary button gradient. */
val BrandGradientEnd = Color(0xFF0B86FC)

// ---------------------------------------------------------------------------
// Neutrals — the canvas the whole design sits on
// ---------------------------------------------------------------------------

/** App background: a cool, almost-white blue. Softer than pure white, so the
 *  cards lift off it without needing heavy shadows. */
val LightBackground = Color(0xFFF3F7FE)

/** Cards and sheets. */
val LightSurface = Color(0xFFFFFFFF)

/** Inset wells: search fields on white, unselected segmented controls. */
val LightSurfaceVariant = Color(0xFFEEF3FC)

/** Hairlines and card outlines. */
val LightBorder = Color(0xFFE4EBF6)

/** A slightly stronger border for focus rings and dividers that must read. */
val LightBorderStrong = Color(0xFFD3DEEE)

/** Text. Near-black with a blue cast rather than pure black. */
val TextPrimary = Color(0xFF0E1726)

/** Supporting copy: units, hints, secondary rows. */
val TextSecondary = Color(0xFF56637A)

/** Tertiary copy: timestamps, helper text. Still passes AA — the old palette's
 *  #8A8F9A failed at 3.24:1, which is why stock counts were hard to read. */
val TextMuted = Color(0xFF62708A)

/** Text/icons that sit on a dark or brand-coloured surface. */
val TextOnBrand = Color(0xFFFFFFFF)

/** Placeholder text inside inputs. */
val TextPlaceholder = Color(0xFF8C99AD)

// ---------------------------------------------------------------------------
// Status. Semantic, not decorative: green means good, amber means look,
// red means stop. Every pair below is AA on its own background.
// ---------------------------------------------------------------------------

val StatusGreen = Color(0xFF04795A)
val StatusGreenBg = Color(0xFFE4FAEE)
val StatusAmber = Color(0xFFA85B05)
val StatusAmberBg = Color(0xFFFFF3E0)
val StatusRed = Color(0xFFC32218)
val StatusRedBg = Color(0xFFFEECEB)
val StatusBlue = BrandPrimary
val StatusBlueBg = BrandSurface

/** The green dot next to "Online". Brighter than StatusGreen because it is a
 *  8dp shape, never text. */
val OnlineGreen = Color(0xFF04BA88)

// ---------------------------------------------------------------------------
// Product media tiles.
//
// Photographs are usually shot on white, so a white card would swallow them.
// Each product gets one of these pale washes behind the image, picked
// deterministically from its id, which also gives the catalogue a pleasant
// rhythm when a shop has no photos at all.
// ---------------------------------------------------------------------------

val TileBlue = Color(0xFFE0EEFD)
val TilePink = Color(0xFFFEE8E7)
val TileYellow = Color(0xFFFEF3D8)
val TileGreen = Color(0xFFE2FBEA)
val TileLilac = Color(0xFFEDE9FD)
val TileRose = Color(0xFFFEE5ED)
val TileMint = Color(0xFFE6F7F4)
val TilePeach = Color(0xFFFFEEDF)

/** Every tile wash, in the order the design cycles through them. */
val ProductTileColors = listOf(
    TileBlue, TileGreen, TileYellow, TileRose, TileLilac, TilePeach, TileMint, TilePink
)

/** Deterministic tile wash for a product id, so a card never changes colour
 *  between recompositions or app launches. */
fun tileColorFor(seed: Long): Color =
    ProductTileColors[((seed % ProductTileColors.size).toInt() + ProductTileColors.size) % ProductTileColors.size]

/** The heart on a favourite. */
val FavouriteRed = Color(0xFFFF3B5C)

/** Warm tint used behind the heart when an item is favourited. */
val FavouriteTint = Color(0xFFFFF1F3)

// ---------------------------------------------------------------------------
// Elevation & scrims
// ---------------------------------------------------------------------------

/** Cards sit on a soft shadow rather than a hard border. */
val CardShadow = Color(0x14203A63)

/** The floating cart bar and the raised scan button. */
val FloatingShadow = Color(0x33074BA8)

/** Dim behind sheets and dialogs. */
val Scrim = Color(0x99101828)

// ---------------------------------------------------------------------------
// Third-party brand colours. Kept here so the "no raw hex in a screen" rule has
// no exceptions, and so swapping to WhatsApp's new palette is one edit.
// ---------------------------------------------------------------------------

val WhatsAppGreen = Color(0xFF25D366)
val WhatsAppGreenDark = Color(0xFF128C7E)
val WhatsAppGreenBg = Color(0xFFE8F8EE)

// ---------------------------------------------------------------------------
// Thermal receipt colours (on-screen preview only — the printer is monochrome)
// ---------------------------------------------------------------------------

val ReceiptPaper = Color(0xFFFCFCFC)
val ReceiptText = Color(0xFF171717)
val ReceiptDashed = Color(0xFF737373)

// ---------------------------------------------------------------------------
// Dark palette.
//
// The product is light-first: a shop counter is a bright place, and the design
// was approved in light. This dark palette exists so [KadeTheme] can switch to
// it from one flag without every screen needing to change, and so the tokens a
// future dark design needs are already named. It is not enabled by default.
// ---------------------------------------------------------------------------

val DarkBackground = Color(0xFF0B1220)
val DarkSurface = Color(0xFF141D2E)
val DarkSurfaceVariant = Color(0xFF1C2739)
val DarkBorder = Color(0xFF2A3549)
val DarkTextPrimary = Color(0xFFE9EEF7)
val DarkTextSecondary = Color(0xFFA9B6C9)
val DarkTextMuted = Color(0xFF8391A6)
val DarkBrandPrimary = Color(0xFF7FB3FF)
val DarkBrandSurface = Color(0xFF1B2B45)

/**
 * The token set as a value, so screens can read theme-aware colours through
 * [LocalKadeColors] instead of the top-level constants. A component that takes
 * its colours from here automatically follows the theme.
 */
@Immutable
data class KadeColors(
    val brand: Color = BrandPrimary,
    val brandDark: Color = BrandPrimaryDark,
    val brandLight: Color = BrandPrimaryLight,
    val brandSurface: Color = BrandSurface,
    val onBrand: Color = BrandOnPrimary,
    val gradientStart: Color = BrandGradientStart,
    val gradientEnd: Color = BrandGradientEnd,
    val background: Color = LightBackground,
    val surface: Color = LightSurface,
    val surfaceVariant: Color = LightSurfaceVariant,
    val border: Color = LightBorder,
    val borderStrong: Color = LightBorderStrong,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textMuted: Color = TextMuted,
    val textOnBrand: Color = TextOnBrand,
    val placeholder: Color = TextPlaceholder,
    val green: Color = StatusGreen,
    val greenBg: Color = StatusGreenBg,
    val amber: Color = StatusAmber,
    val amberBg: Color = StatusAmberBg,
    val red: Color = StatusRed,
    val redBg: Color = StatusRedBg,
    val blue: Color = StatusBlue,
    val blueBg: Color = StatusBlueBg,
    val online: Color = OnlineGreen,
    val favourite: Color = FavouriteRed,
    val favouriteTint: Color = FavouriteTint,
    val cardShadow: Color = CardShadow,
    val floatingShadow: Color = FloatingShadow,
    val scrim: Color = Scrim
)

/** The active palette. Provided by [KadeTheme]; defaults to light so a preview
 *  or a unit test that skips the theme still renders correctly. */
val LocalKadeColors = staticCompositionLocalOf { KadeColors() }

/** The dark variant, ready for the day the product wants it. */
val DarkKadeColors = KadeColors(
    brand = DarkBrandPrimary,
    brandDark = Color(0xFF4E8FE8),
    brandLight = Color(0xFF23344F),
    brandSurface = DarkBrandSurface,
    onBrand = Color(0xFF06101F),
    gradientStart = Color(0xFF3D7FD4),
    gradientEnd = Color(0xFF2A62B0),
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    border = Color(0xFF2A3549),
    borderStrong = Color(0xFF3A4761),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    textOnBrand = Color(0xFF06101F),
    placeholder = Color(0xFF6C7A8F),
    green = Color(0xFF4ED8A8),
    greenBg = Color(0xFF113227),
    amber = Color(0xFFF0B75E),
    amberBg = Color(0xFF33260F),
    red = Color(0xFFFF8A80),
    redBg = Color(0xFF3A1A18),
    blue = Color(0xFF7FB3FF),
    blueBg = Color(0xFF16233A),
    online = Color(0xFF3DDBA8),
    favourite = Color(0xFFFF7A93),
    favouriteTint = Color(0xFF33202A),
    cardShadow = Color(0x66000000),
    floatingShadow = Color(0x99000000),
    scrim = Color(0xBB000000)
)
