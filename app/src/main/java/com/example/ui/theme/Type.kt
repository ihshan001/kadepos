package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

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
    /** Shop name in the header. */
    val shopName = kadeText(20, FontWeight.ExtraBold, line = 24, tracking = -0.3f)

    /** The staff/location line under the shop name. */
    val shopSubtitle = kadeText(13, FontWeight.Medium, line = 16)

    /** Screen titles inside the app (Bills, Items, Stock). */
    val screenTitle = kadeText(22, FontWeight.ExtraBold, line = 26, tracking = -0.2f)

    /** Section header, e.g. "Products". */
    val section = kadeText(17, FontWeight.Bold, line = 22)

    /** Product name on a card. Two lines maximum. */
    val productName = kadeText(14, FontWeight.SemiBold, line = 18)

    /** Product price on a card. Reads as money, so it is bold and blue. */
    val price = kadeText(17, FontWeight.ExtraBold, line = 20, tracking = -0.2f)

    /** A bigger price: the cart total, checkout, a bill. */
    val priceLarge = kadeText(24, FontWeight.ExtraBold, line = 28, tracking = -0.4f)

    /** Stock count chips. */
    val stock = kadeText(12, FontWeight.Medium, line = 14)

    /** Primary button label. */
    val button = kadeText(16, FontWeight.Bold, line = 20)

    /** Chip label. */
    val chip = kadeText(14, FontWeight.Medium, line = 18)

    /** List row title. */
    val rowTitle = kadeText(15, FontWeight.SemiBold, line = 19)

    /** List row subtitle. */
    val rowSubtitle = kadeText(13, FontWeight.Normal, line = 17)

    /** Helper text and captions. The floor of the scale. */
    val caption = kadeText(12, FontWeight.Normal, line = 16)

    /** Small bold label: "TOTAL AMOUNT", "CURRENT BILL". */
    val label = kadeText(11, FontWeight.Bold, line = 14, tracking = 0.6f)

    /** Text inside a status badge. */
    val badge = kadeText(11, FontWeight.Bold, line = 13)

    /** Big numeric entry on a keypad or money field. */
    val money = kadeText(28, FontWeight.Bold, line = 32, tracking = -0.5f)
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
