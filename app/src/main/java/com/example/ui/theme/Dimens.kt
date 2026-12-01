package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Spacing, sizing and shape tokens.
 *
 * The old app had 132 literal `padding(N.dp)` calls, 352 literal
 * `RoundedCornerShape(N.dp)` calls and no rhythm between any of them. Everything
 * here is deliberately on one scale so screens line up by construction.
 *
 * Rule of thumb: use [Spacing] for gaps *inside* a component and [Screen] for
 * the screen's own gutter. Do not invent a number.
 */
object Spacing {
    /** 2dp — hairline separation. */
    val xxs = 2.dp

    /** 4dp — icon-to-label. */
    val xs = 4.dp

    /** 8dp — the default small gap. */
    val sm = 8.dp

    /** 12dp — gap between stacked cards. */
    val md = 12.dp

    /** 16dp — card padding, the most common value in the app. */
    val lg = 16.dp

    /** 20dp — breathing room around a section. */
    val xl = 20.dp

    /** 24dp — between major sections. */
    val xxl = 24.dp

    /** 32dp — around an empty state or a full-screen message. */
    val huge = 32.dp
}

/** Named spacers, so a screen reads as a layout and not a pile of `.dp`. */
object Screen {
    /** Outer gutter. Matches the design's 16dp side margin. */
    val gutter = 16.dp

    /** Bottom padding that clears the floating cart bar and navigation. */
    val bottomBarClearance = 168.dp

    /** Vertical gap between catalogue sections. */
    val sectionGap = 18.dp
}

/**
 * Corner radii. The design uses generous rounding on cards and a full pill for
 * anything chip-shaped.
 */
object Shapes {
    /** 10dp — small chips, inline tags. */
    val xs = RoundedCornerShape(10.dp)

    /** 14dp — inputs, small buttons. */
    val sm = RoundedCornerShape(14.dp)

    /** 18dp — buttons and the search field. */
    val md = RoundedCornerShape(18.dp)

    /** 22dp — product cards. */
    val card = RoundedCornerShape(22.dp)

    /** 26dp — sheets and large panels. */
    val lg = RoundedCornerShape(26.dp)

    /** 32dp — dialogs. */
    val xl = RoundedCornerShape(32.dp)

    /** Fully round: chips, FABs, avatars. */
    val pill = RoundedCornerShape(percent = 50)
}

/**
 * Fixed heights. Keeping these as tokens is what stops one screen's primary
 * button being 48dp and the next one's 56dp.
 */
object Sizes {
    /** Primary button height. 56dp is comfortably above the 48dp touch target. */
    val button = 56.dp

    /** Secondary button height. */
    val buttonSmall = 48.dp

    /** Search field height. */
    val field = 56.dp

    /** The big two-up action cards at the top of the Sell screen. */
    val heroAction = 84.dp

    /** Product card media area. */
    val productMedia = 132.dp

    /** Minimum touch target. Nothing tappable may be smaller than this. */
    val minTouchTarget = 48.dp

    /** Navigation bar content height, excluding system insets. */
    val navBar = 64.dp

    /** The raised Scan button that breaks the navigation bar. */
    val scanButton = 60.dp

    /** The floating cart bar. */
    val cartBar = 72.dp

    /** Icons inside list rows. */
    val icon = 22.dp

    /** Icons inside chips and small buttons. */
    val iconSm = 16.dp

    /** Avatar and icon discs. */
    val avatar = 44.dp

    /** Hairline divider thickness. */
    val divider = 1.dp
}

/** Standard elevation steps. Shadows are soft and low-contrast in this design. */
object Elevation {
    /** Resting card. */
    val card = 2.dp

    /** Floating bar, sticky footer. */
    val floating = 10.dp

    /** Sheet or dialog. */
    val sheet = 16.dp
}
