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
    /** 1dp — a true hairline, e.g. beside a divider. */
    val hairline = 1.dp

    /** 2dp — hairline separation. */
    val xxs = 2.dp

    /** 3dp — a tight icon inset. */
    val xxsPlus = 3.dp

    /** 4dp — icon-to-label. */
    val xs = 4.dp

    /** 5dp — a compact stacked gap. */
    val xsPlus = 5.dp

    /** 6dp — a tight row gap. */
    val smMinus = 6.dp

    /** 7dp — a compact row inset. */
    val smMinusMinus = 7.dp

    /** 8dp — the default small gap. */
    val sm = 8.dp

    /** 9dp — a chip's inner padding. */
    val smPlus = 9.dp

    /** 10dp — a field's inner gap. */
    val mdMinus = 10.dp

    /** 12dp — gap between stacked cards. */
    val md = 12.dp

    /** 13dp — a dense footer inset. */
    val mdPlusMinus = 13.dp

    /** 14dp — a roomy field gap. */
    val mdPlus = 14.dp

    /** 15dp — a dialog footer inset. */
    val mdPlusPlus = 15.dp

    /** 16dp — card padding, the most common value in the app. */
    val lg = 16.dp

    /** 18dp — a section's inner gap. */
    val lgPlus = 18.dp

    /** 20dp — around a screen section. */
    val xl = 20.dp

    /** 24dp — between major sections. */
    val xxl = 24.dp

    /** 28dp — a generous inset above a footer. */
    val xxlPlus = 28.dp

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
    // Radii below are the measured v2 set: cards are 20dp (was 18), sheets 28dp,
    // icon tiles 12-14dp, and everything that is a pill uses 50% height.

    /** 4dp — a hairline tag, the smallest rounding in the app. */
    val hairline = RoundedCornerShape(4.dp)

    /** 6dp — a badge sitting inside another shape. */
    val badge = RoundedCornerShape(6.dp)

    /** 8dp — a thumbnail corner. */
    val tiny = RoundedCornerShape(8.dp)

    /** 10dp — inline tags. */
    val xs = RoundedCornerShape(10.dp)

    /** 12dp — a chip or a small segmented control. */
    val chip = RoundedCornerShape(12.dp)

    /** 14dp — a small button. */
    val sm = RoundedCornerShape(14.dp)

    /** 16dp — a text field, a nested card. */
    val input = RoundedCornerShape(16.dp)

    /** 18dp — buttons and the search field. */
    val md = RoundedCornerShape(20.dp)

    /** 20dp — an inner panel. */
    val panel = RoundedCornerShape(20.dp)

    /** 22dp — product cards. The design's signature corner. */
    val card = RoundedCornerShape(22.dp)

    /** 24dp — a sheet edge. */
    val sheet = RoundedCornerShape(24.dp)

    /** 26dp — a large panel. */
    val lg = RoundedCornerShape(28.dp)

    /** 32dp — dialogs. */
    val xl = RoundedCornerShape(32.dp)

    /** Fully round: chips, FABs, avatars, the cart bar. */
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
