package com.example.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Elevation
import com.example.ui.theme.KadeText
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Shapes
import com.example.ui.theme.Sizes
import com.example.ui.theme.Spacing
import com.example.ui.design.pressable

/**
 * The one page frame every screen uses.
 *
 * Replaces the sixteen hand-rolled `Scaffold` + `TopAppBar` pairs. It owns:
 *  - the status-bar inset, so no screen has to think about it;
 *  - the background colour, so the canvas never differs between tabs;
 *  - an optional [header], rendered by the screen (the Sell screen has a rich
 *    one; settings screens use [KadeTopBar]);
 *  - an optional [bottomBar], which is drawn over the content rather than
 *    pushing it, so the floating cart bar can overlap the list.
 *
 * [content] receives a ColumnScope and should usually be a single lazy list.
 */
@Composable
fun PageScreen(
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    /** Extra bottom room inside the scrollable content. Add the height of any
     *  floating element here so the last row is never hidden under it. */
    contentBottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    onBack: (() -> Unit)? = null,
    background: Color = LocalKadeColors.current.background,
    content: @Composable ColumnScope.() -> Unit
) {
    // Android's back gesture must do what the on-screen arrow does.
    if (onBack != null) BackHandler(onBack = onBack)

    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = modifier.fillMaxSize().background(background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(statusBar))
            topBar?.invoke()
            header?.invoke()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = contentBottomPadding),
                content = content
            )
        }
        bottomBar?.let {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) { it() }
        }
    }
}

/**
 * The standard screen header: optionally a back arrow, a title, an optional
 * subtitle and a trailing action row. Every non-Sell screen uses this.
 */
@Composable
fun KadeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconDisc(
                icon = KadeIcons.Back,
                contentDescription = "Go back",
                size = 40.dp,
                tint = colors.textPrimary,
                background = colors.surface,
                onClick = onBack
            )
            Spacer(Modifier.width(Spacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = KadeText.screenTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = KadeText.rowSubtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions?.invoke()
    }
}

/**
 * The Sell-screen header from the approved design: hamburger, a rounded brand
 * app tile, the shop name with a live status line, then search / alerts /
 * avatar.
 */
@Composable
fun ShopHeader(
    shopName: String,
    staffName: String,
    isOnline: Boolean,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onAlerts: () -> Unit,
    alertCount: Int,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier,
    avatarLetter: String = shopName.firstOrNull()?.uppercase() ?: "K"
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            KadeIcons.Menu,
            contentDescription = "Menu",
            tint = colors.textPrimary,
            modifier = Modifier
                .size(Sizes.minTouchTarget)
                .pressable(onClick = onMenu)
                .padding(Spacing.sm)
        )
        Spacer(Modifier.width(Spacing.xs))

        // Brand tile.
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(Shapes.sm)
                .background(Brush.verticalGradient(listOf(colors.gradientStart, colors.gradientEnd))),
            contentAlignment = Alignment.Center
        ) {
            Icon(KadeIcons.Shop, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(Spacing.sm))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                shopName,
                style = KadeText.shopName,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(Shapes.pill)
                        .background(if (isOnline) colors.online else colors.textMuted)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "${staffName.ifBlank { "Staff" }} • ${if (isOnline) "Online" else "Offline"}",
                    style = KadeText.caption,
                    color = if (isOnline) colors.online else colors.textMuted,
                    maxLines = 1
                )
            }
        }

        IconDisc(
            icon = KadeIcons.Search,
            contentDescription = "Search",
            size = 40.dp,
            tint = colors.textPrimary,
            background = colors.surface,
            onClick = onSearch
        )
        Spacer(Modifier.width(Spacing.sm))
        Box {
            IconDisc(
                icon = KadeIcons.Bell,
                contentDescription = if (alertCount > 0) "Alerts, $alertCount new" else "Alerts",
                size = 40.dp,
                tint = colors.textPrimary,
                background = colors.surface,
                onClick = onAlerts
            )
            if (alertCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(17.dp)
                        .clip(Shapes.pill)
                        .background(colors.red)
                        .border(BorderStroke(1.5.dp, colors.surface), Shapes.pill),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (alertCount > 9) "9+" else "$alertCount",
                        style = KadeText.badge,
                        color = Color.White
                    )
                }
            }
        }
        Spacer(Modifier.width(Spacing.sm))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(Shapes.pill)
                .background(colors.brand)
                .pressable(onClick = onProfile),
            contentAlignment = Alignment.Center
        ) {
            Text(
                avatarLetter,
                style = KadeText.button,
                color = Color.White
            )
        }
    }
}

/**
 * The floating cart bar from the design: a blue pill showing the line count and
 * the running total, with a white "View Cart" pill on the right.
 *
 * It floats above the navigation and overlaps the list, so pages that show it
 * must pass a matching [Sizes.cartBar] allowance to [PageScreen].
 */
@Composable
fun FloatingCartBar(
    itemCount: Int,
    totalText: String,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKadeColors.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg)
            .padding(bottom = navInset + Spacing.sm)
            .height(Sizes.cartBar)
            .graphicsLayer {
                // The cart bar floats over the scrolling product grid. Drawing the
                // shadow into the same layer keeps the bar a single cached layer
                // instead of re-shadowing on every scroll frame.
                shadowElevation = Elevation.floating.toPx()
                shape = Shapes.pill
                clip = true
                ambientShadowColor = colors.floatingShadow
                spotShadowColor = colors.floatingShadow
            }
            .background(Brush.horizontalGradient(listOf(colors.gradientStart, colors.gradientEnd)))
            .pressable(onClick = onClick)
            .padding(start = Spacing.md, end = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(Shapes.pill)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(KadeIcons.Cart, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            if (itemCount > 0) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(Shapes.pill)
                        .background(colors.red),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (itemCount > 99) "99" else "$itemCount",
                        style = KadeText.badge,
                        color = Color.White
                    )
                }
            }
        }
        Spacer(Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text("Total amount", style = KadeText.caption, color = Color.White.copy(alpha = 0.9f))
            Text(totalText, style = KadeText.priceLarge, color = Color.White, maxLines = 1)
        }
        Spacer(Modifier.width(Spacing.sm))
        Row(
            modifier = Modifier
                .height(48.dp)
                .clip(Shapes.pill)
                .background(Color.White)
                .padding(horizontal = Spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(actionLabel, style = KadeText.button, color = colors.brand, maxLines = 1)
            Spacer(Modifier.width(Spacing.xs))
            Icon(KadeIcons.ArrowForward, contentDescription = null, tint = colors.brand, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * A single entry in the custom bottom navigation.
 *
 * [raised] is the centre "Scan" item, which breaks out of the bar and sits in a
 * blue disc — the one interaction the design makes unmissable, because scanning
 * a barcode is the fastest way to serve a customer.
 */
@Composable
fun KadeNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    raised: Boolean = false
) {
    val colors = LocalKadeColors.current
    if (raised) {
        Column(
            modifier = modifier.width(72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .offset(y = (-14).dp)
                    .size(Sizes.scanButton)
                    .graphicsLayer {
                        shadowElevation = Elevation.floating.toPx()
                        shape = Shapes.pill
                        clip = true
                        ambientShadowColor = colors.floatingShadow
                        spotShadowColor = colors.floatingShadow
                    }
                    .background(Brush.verticalGradient(listOf(colors.gradientStart, colors.gradientEnd)))
                    .pressable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Text(
                label,
                style = KadeText.badge,
                color = colors.textSecondary,
                modifier = Modifier.offset(y = (-8).dp)
            )
        }
        return
    }

    Column(
        modifier = modifier
            .clip(Shapes.sm)
            .pressable(onClick = onClick)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(Shapes.pill)
                    .background(if (selected) colors.brandSurface else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (selected) colors.brand else colors.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(Shapes.pill)
                        .background(colors.red),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (badgeCount > 9) "9" else "$badgeCount", style = KadeText.badge, color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            label,
            style = KadeText.badge,
            color = if (selected) colors.brand else colors.textMuted,
            maxLines = 1
        )
    }
}

/** The white bar the navigation sits on, with the system inset accounted for. */
@Composable
fun KadeNavBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val colors = LocalKadeColors.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(Elevation.sheet, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(colors.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.navBar)
                .padding(horizontal = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            content = content
        )
        Spacer(Modifier.height(navInset))
    }
}
