package com.example.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KadeText
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Shapes
import com.example.ui.theme.Sizes
import com.example.ui.theme.Spacing
import com.example.ui.design.pressable

/**
 * The primary action button: a blue gradient pill, 56dp tall, bold label.
 *
 * This is the "Charge Rs. 1,450", "Save item", "Complete sale" button. There is
 * exactly one treatment so the owner always knows which button moves them
 * forward. [loading] exists because the old app had no busy state at all and a
 * slow phone could double-submit a sale.
 */
@Composable
fun KadePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    fillWidth: Boolean = true,
    height: Dp = Sizes.button
) {
    val colors = LocalKadeColors.current
    val active = enabled && !loading
    val brush = if (active) {
        Brush.horizontalGradient(listOf(colors.gradientStart, colors.gradientEnd))
    } else {
        Brush.horizontalGradient(listOf(colors.borderStrong, colors.borderStrong))
    }
    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .height(height)
            .clip(Shapes.pill)
            .background(brush)
            .then(if (active) Modifier.pressable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(Spacing.sm))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.sm))
            }
            Text(
                text = text,
                style = KadeText.button,
                color = if (active) Color.White else colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null && !loading) {
                Spacer(Modifier.width(Spacing.sm))
                Icon(trailingIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * A quieter action: white pill, hairline border, brand-blue label. Used for
 * "Cancel", "Add customer", "Print again" and anything that is not the one
 * forward move on a screen.
 */
@Composable
fun KadeSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    height: Dp = Sizes.buttonSmall
) {
    val colors = LocalKadeColors.current
    val fg = when {
        !enabled -> colors.textMuted
        destructive -> colors.red
        else -> colors.brand
    }
    Row(
        modifier = modifier
            .heightIn(min = height)
            .clip(Shapes.pill)
            .background(colors.surface)
            .border(BorderStroke(1.dp, colors.border), Shapes.pill)
            .then(if (enabled) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(text, style = KadeText.rowTitle, color = fg, maxLines = 1)
    }
}

/**
 * The big two-up action card at the top of the Sell screen — "Quick Add" and
 * "Walk In". Solid gradient, an oversized icon, a title and a one-line
 * explanation, because this is the first thing a new user sees and the copy is
 * what teaches them.
 */
@Composable
fun HeroActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = Sizes.heroAction
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = modifier
            .height(height)
            .clip(Shapes.md)
            .background(Brush.horizontalGradient(listOf(colors.gradientStart, colors.gradientEnd)))
            .pressable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = KadeText.button, color = Color.White, maxLines = 1)
            Text(
                subtitle,
                style = KadeText.caption,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * A filter chip for the category row: pill, icon, label.
 *
 * Selected chips are solid brand blue; unselected ones are white with a
 * hairline border. Both keep a 44dp height so the row is comfortable to hit
 * while scrolling one-handed.
 */
@Composable
fun KadeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(Shapes.pill)
            .background(if (selected) colors.brand else colors.surface)
            .border(
                BorderStroke(1.dp, if (selected) Color.Transparent else colors.border),
                Shapes.pill
            )
            .pressable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Color.White else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(
            text = label,
            style = KadeText.chip,
            color = if (selected) Color.White else colors.textPrimary,
            maxLines = 1
        )
    }
}

/** A small status pill: "51 Piece", "Low stock", "Paid", "Credit". */
@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.NEUTRAL,
    icon: ImageVector? = null
) {
    val colors = LocalKadeColors.current
    val (bg, fg) = when (tone) {
        PillTone.NEUTRAL -> colors.surfaceVariant to colors.textSecondary
        PillTone.GREEN -> colors.greenBg to colors.green
        PillTone.AMBER -> colors.amberBg to colors.amber
        PillTone.RED -> colors.redBg to colors.red
        PillTone.BLUE -> colors.blueBg to colors.blue
    }
    Row(
        modifier = modifier
            .clip(Shapes.xs)
            .background(bg)
            .padding(horizontal = Spacing.mdMinus, vertical = Spacing.xsPlus),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(text, style = KadeText.badge, color = fg, maxLines = 1)
    }
}

enum class PillTone { NEUTRAL, GREEN, AMBER, RED, BLUE }

/**
 * A square-ish tile used for the quick actions under a header (scan, quick
 * charge, parked bills). Big enough to tap with a thumb.
 */
@Composable
fun QuickTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    tint: Color = LocalKadeColors.current.brand
) {
    val colors = LocalKadeColors.current
    Box(
        modifier = modifier
            .clip(Shapes.sm)
            .background(colors.brandSurface)
            .pressable(onClick = onClick)
            .padding(vertical = Spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(14.dp)
                            .clip(Shapes.pill)
                            .background(colors.red),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (badgeCount > 9) "9" else "$badgeCount",
                            style = KadeText.badge,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(label, style = KadeText.badge, color = colors.textSecondary, maxLines = 1)
        }
    }
}

/** Rounded square container used behind product media, drawn in a pale wash. */
@Composable
fun MediaTile(
    modifier: Modifier = Modifier,
    color: Color,
    shape: RoundedCornerShape = Shapes.sm,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color),
        contentAlignment = Alignment.Center
    ) { content() }
}
