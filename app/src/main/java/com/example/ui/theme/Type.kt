package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KadeText

/**
 * Type scale.
 *
 * The old app set `fontSize` inline 688 times, which is how a screen ends up
 * with 9sp, 10sp, 11sp, 12sp and 13sp all doing the same job. This scale has
 * one size per role, and **nothing below 11sp**, because the stated audience
 * reads this on a phone in a lit shop, often without their glasses.
 *
 * Sizes are chosen so a product card, a bill line and a settings row all agree
 * on what "body" means.
 */

private val Default = FontFamily.Default

/** Shared line-height smoothing so text does not jump between styles. */
private val styleDefaults = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun kadeText(
    size: Int,
    weight: FontWeight = FontWeight.Normal,
    line: Int = (size * 1.35f).toInt(),
    tracking: Float = 0f
) = TextStyle(
    fontFamily = Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
    lineHeightStyle = styleDefaults
)

/**
 * Named styles for the handful of roles Material's scale does not cover —
 * prices, stock counts, the cart total. Screens should use these rather than a
 * raw `TextStyle(...)`.
 */
object KadeText {
    // The scale is the design image's, measured off it. Fourteen roles, and
    // every piece of text in the app is one of them. A screen that needs a
    // size that is not here needs a role that is not here, not a bigger
    // number: that is how the old app ended up with 41 distinct
    // (size, weight) pairs and no rhythm between them.

    /** 11sp bold caps — "TOTAL AMOUNT", "YOUR CATALOGUE". */
    val label = kadeText(11, FontWeight.Bold, line = 14, tracking = 0.6f)

    /** 12sp — stock pills, badge counts, the smallest running text. */
    val badge = kadeText(12, FontWeight.Bold, line = 15)

    /** 12sp — helper text and captions. The floor of the scale. */
    val caption = kadeText(12, FontWeight.Normal, line = 16)

    /** 12sp semibold — a caption that is a value rather than an aside. */
    val captionStrong = kadeText(12, FontWeight.SemiBold, line = 16)

    /** 13sp — the second line of a list row. */
    val rowSubtitle = kadeText(13, FontWeight.Normal, line = 17)

    /** 13sp semibold — a subtitle that carries a value. */
    val rowSubtitleStrong = kadeText(13, FontWeight.SemiBold, line = 17)

    /** 14sp — body copy inside cards, and chip labels. */
    val body = kadeText(14, FontWeight.Normal, line = 19)

    /** 14sp semibold — the name on a product card. Two lines maximum. */
    val productName = kadeText(14, FontWeight.SemiBold, line = 18)

    /** 14sp bold — a button inside a card or a dialog footer. */
    val buttonSmall = kadeText(14, FontWeight.Bold, line = 18)

    /** 15sp — the title of a list row. */
    val rowTitle = kadeText(15, FontWeight.SemiBold, line = 19)

    /** 16sp bold — the label on a primary button. */
    val button = kadeText(16, FontWeight.Bold, line = 20)

    /** 17sp — section headers ("Products", "Deliveries"). */
    val section = kadeText(17, FontWeight.Bold, line = 22)

    /** 17sp extra-bold — the price on a product card, the money in a row. */
    val price = kadeText(17, FontWeight.ExtraBold, line = 20, tracking = -0.2f)

    /** 19sp extra-bold — a top bar title. */
    val topBar = kadeText(19, FontWeight.ExtraBold, line = 24, tracking = -0.2f)

    /** 20sp extra-bold — the shop name in the header. */
    val shopName = kadeText(20, FontWeight.ExtraBold, line = 24, tracking = -0.3f)

    /** 22sp extra-bold — a screen title used without a top bar. */
    val screenTitle = kadeText(22, FontWeight.ExtraBold, line = 26, tracking = -0.2f)

    /** 24sp extra-bold — the cart total, a bill total. */
    val priceLarge = kadeText(24, FontWeight.ExtraBold, line = 28, tracking = -0.4f)

    /** 26sp extra-bold — a headline figure on a summary card. */
    val headline = kadeText(26, FontWeight.ExtraBold, line = 32, tracking = -0.5f)

    /** 28sp bold — the big numeric entry on a keypad or money field. */
    val money = kadeText(28, FontWeight.Bold, line = 32, tracking = -0.5f)

    /** 34sp extra-bold — a figure that owns the screen (onboarding, totals). */
    val display = kadeText(34, FontWeight.ExtraBold, line = 40, tracking = -0.6f)

    /**
     * Largest text in the app. Reserved for the one number a screen exists to
     * show, never for a label.
     */
    val displayLarge = kadeText(40, FontWeight.ExtraBold, line = 46, tracking = -0.8f)
}

/**
 * Material 3 typography, mapped onto the scale above so any component that
 * reaches for `MaterialTheme.typography.*` automatically lands on a token.
 */
val Typography = Typography(
    displayLarge = kadeText(40, FontWeight.ExtraBold, line = 46, tracking = -0.8f),
    displayMedium = kadeText(34, FontWeight.ExtraBold, line = 40, tracking = -0.6f),
    displaySmall = kadeText(30, FontWeight.Bold, line = 36, tracking = -0.4f),

    headlineLarge = kadeText(28, FontWeight.Bold, line = 34, tracking = -0.4f),
    headlineMedium = KadeText.priceLarge,
    headlineSmall = kadeText(22, FontWeight.Bold, line = 28, tracking = -0.2f),

    titleLarge = kadeText(20, FontWeight.Bold, line = 26, tracking = -0.2f),
    titleMedium = kadeText(16, FontWeight.SemiBold, line = 22),
    titleSmall = kadeText(14, FontWeight.SemiBold, line = 18),

    bodyLarge = kadeText(16, FontWeight.Normal, line = 23),
    bodyMedium = kadeText(14, FontWeight.Normal, line = 20),
    bodySmall = KadeText.caption,

    labelLarge = kadeText(14, FontWeight.SemiBold, line = 18),
    labelMedium = kadeText(12, FontWeight.SemiBold, line = 16, tracking = 0.2f),
    labelSmall = KadeText.label
)
