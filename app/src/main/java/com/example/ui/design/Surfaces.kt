package com.example.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Elevation
import com.example.ui.theme.KadeText
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Shapes
import com.example.ui.theme.Sizes
import com.example.ui.theme.Spacing
import com.example.ui.design.pressable

/**
 * The card every screen uses.
 *
 * White surface, 22dp radius, a very soft shadow and **no hard border** — the
 * design lifts cards off the pale blue canvas with light rather than a stroke,
 * which is what keeps a dense product grid from looking like a spreadsheet.
 *
 * Set [outlined] for the few places a border is the better cue (a disabled or
 * "add new" tile), and [onClick] to make the whole surface tappable with a
 * ripple that respects the rounded shape.
 */
@Composable
fun KadeCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = Shapes.card,
    containerColor: Color = LocalKadeColors.current.surface,
    border: BorderStroke? = null,
    elevation: Dp = Elevation.card,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalKadeColors.current
    val shadow = if (border != null) 0.dp else elevation
    var m = modifier
        .graphicsLayer {
            // `Modifier.shadow` reads the elevation and colour inside a layer
            // block but also invalidates on every recomposition of the call site,
            // which is a real cost when it sits on 60 cards in a scrolling grid.
            // Folding the shadow into a single graphicsLayer keeps it a draw-time
            // property: it is promoted once and never re-measured on scroll.
            this.shadowElevation = shadow.toPx()
            this.shape = shape
            this.clip = true
            this.ambientShadowColor = colors.cardShadow
            this.spotShadowColor = colors.cardShadow
        }
        .background(containerColor)
    if (border != null) m = m.border(border, shape)
    if (onClick != null) {
        m = m.pressable(onClick = onClick)
    }
    Column(modifier = m, content = content)
}

/**
 * A labelled block inside a card or a settings list. Gives the app one section
 * header everywhere, instead of the four different ones it had.
 */
@Composable
fun KadeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = KadeText.section, color = LocalKadeColors.current.textPrimary)
        trailing?.invoke()
    }
}

/**
 * A tappable text link that sits at the right of a section header — "See All",
 * "Manage". Always 48dp tall so it is a legal touch target even though it reads
 * as plain text.
 */
@Composable
fun KadeTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = modifier
            .clip(Shapes.pill)
            .pressable(onClick = onClick)
            .height(Sizes.minTouchTarget)
            .padding(horizontal = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = KadeText.rowSubtitle, color = colors.brand)
        if (icon != null) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(icon, contentDescription = null, tint = colors.brand, modifier = Modifier.size(16.dp))
        }
    }
}

/** A horizontal hairline in the theme's border colour. */
@Composable
fun KadeDivider(modifier: Modifier = Modifier, color: Color = LocalKadeColors.current.border) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.divider)
            .background(color)
    )
}

/**
 * A round, tinted icon disc. Used for status glyphs, list-row leading icons and
 * the header buttons, so they all share one size language.
 */
@Composable
fun IconDisc(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.avatar,
    tint: Color = LocalKadeColors.current.brand,
    background: Color = LocalKadeColors.current.brandSurface,
    onClick: (() -> Unit)? = null
) {
    val base = modifier
        .size(size)
        .clip(Shapes.pill)
        .background(background)
    Box(
        modifier = if (onClick != null) base.pressable(onClick = onClick) else base,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.45f)
        )
    }
}
