package com.example.ui.screens.sell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomerEntity
import com.example.ui.design.IconDisc
import com.example.ui.design.KadeIcons
import com.example.ui.design.KadePrimaryButton
import com.example.ui.design.KadeSecondaryButton
import com.example.ui.design.KadeTextLink
import com.example.ui.design.PillTone
import com.example.ui.design.StatusPill
import com.example.ui.design.KadeDivider
import com.example.ui.theme.KadeText
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Shapes
import com.example.ui.theme.Sizes
import com.example.ui.theme.Spacing
import com.example.ui.util.CurrencyUtils
import com.example.ui.viewmodel.CartItem
import com.example.ui.design.pressable
import java.util.Locale

/**
 * The bill, as a sheet.
 *
 * The approved design keeps the bill out of the scroll: the grid is the screen
 * and the cart is one tap away behind the floating bar. That is also what makes
 * the grid fast — there is no second list competing for the same vertical space
 * or nesting inside the first.
 *
 * Every line can be edited (tap), stepped (plus/minus) or swiped away, and the
 * bill-level actions live in one row above the total so they are always reachable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartSheet(
    cart: List<CartItem>,
    billDiscount: Double,
    billNote: String,
    selectedCustomer: CustomerEntity?,
    subtotal: Double,
    total: Double,
    onQuantity: (index: Int, qty: Double) -> Unit,
    onEdit: (index: Int) -> Unit,
    onRemove: (index: Int) -> Unit,
    onDiscount: () -> Unit,
    onNote: () -> Unit,
    onHold: () -> Unit,
    onCustomer: () -> Unit,
    onClear: () -> Unit,
    onCheckout: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalKadeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val itemCount = cart.sumOf { it.quantity.toInt() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        shape = Shapes.lg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = Spacing.md)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(Shapes.pill)
                    .background(colors.borderStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(bottom = Spacing.lg)
        ) {
            // ---- Header ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenGutter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Current bill", style = KadeText.screenTitle, color = colors.textPrimary)
                    Text(
                        "$itemCount ${if (itemCount == 1) "item" else "items"}",
                        style = KadeText.caption,
                        color = colors.textSecondary
                    )
                }
                if (cart.isNotEmpty()) {
                    IconDisc(
                        icon = KadeIcons.Delete,
                        contentDescription = "Clear the whole bill",
                        size = 40.dp,
                        tint = colors.red,
                        background = colors.redBg,
                        onClick = onClear
                    )
                }
            }

            Spacer(Modifier.height(Spacing.md))

            // ---- Bill actions ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenGutter),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                BillAction(
                    icon = KadeIcons.Person,
                    label = selectedCustomer?.name?.take(12) ?: "Walk-in",
                    active = selectedCustomer != null,
                    modifier = Modifier.weight(1f),
                    onClick = onCustomer
                )
                BillAction(
                    icon = KadeIcons.Star,
                    label = if (billDiscount > 0) "-${CurrencyUtils.formatLkr(billDiscount, false)}" else "Discount",
                    active = billDiscount > 0,
                    modifier = Modifier.weight(1f),
                    onClick = onDiscount
                )
                BillAction(
                    icon = KadeIcons.Edit,
                    label = if (billNote.isBlank()) "Note" else "Note ✓",
                    active = billNote.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    onClick = onNote
                )
                BillAction(
                    icon = KadeIcons.Refresh,
                    label = "Park",
                    active = false,
                    modifier = Modifier.weight(1f),
                    onClick = onHold
                )
            }

            Spacer(Modifier.height(Spacing.md))

            // ---- Lines ----
            if (cart.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ScreenGutter)
                        .clip(Shapes.card)
                        .background(colors.surface)
                        .padding(Spacing.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconDisc(icon = KadeIcons.Cart, contentDescription = null, size = 56.dp)
                    Spacer(Modifier.height(Spacing.md))
                    Text("The bill is empty", style = KadeText.rowTitle, color = colors.textPrimary)
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        "Tap a product, scan a barcode, or use Quick Add.",
                        style = KadeText.caption,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 420.dp)
                        .clip(Shapes.card)
                        .background(colors.surface),
                    contentPadding = PaddingValues(vertical = Spacing.xs)
                ) {
                    itemsIndexed(cart, key = { index, line ->
                        "${line.productId ?: "custom"}-$index"
                    }) { index, line ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    onRemove(index)
                                    true
                                } else false
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(Sizes.buttonSmall + Spacing.md)
                                        .background(colors.redBg)
                                        .padding(horizontal = Spacing.lg),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        KadeIcons.Delete,
                                        contentDescription = "Remove",
                                        tint = colors.red,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        ) {
                            CartLine(
                                line = line,
                                onEdit = { onEdit(index) },
                                onQuantity = { onQuantity(index, it) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(Spacing.md))

            // ---- Totals + checkout ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenGutter)
                    .clip(Shapes.card)
                    .background(colors.surface)
                    .padding(Spacing.lg)
            ) {
                if (billDiscount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal", style = KadeText.rowSubtitle, color = colors.textSecondary)
                        Text(CurrencyUtils.formatLkr(subtotal), style = KadeText.rowSubtitle, color = colors.textSecondary)
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Discount", style = KadeText.rowSubtitle, color = colors.green)
                        Text(
                            "-${CurrencyUtils.formatLkr(billDiscount)}",
                            style = KadeText.rowSubtitle,
                            color = colors.green
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    KadeDivider()
                    Spacer(Modifier.height(Spacing.sm))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total", style = KadeText.rowTitle, color = colors.textPrimary)
                    Text(
                        CurrencyUtils.formatLkr(total),
                        style = KadeText.priceLarge,
                        color = colors.brand
                    )
                }
                Spacer(Modifier.height(Spacing.md))
                KadePrimaryButton(
                    text = if (cart.isEmpty()) "Charge" else "Charge ${CurrencyUtils.formatLkr(total)}",
                    icon = KadeIcons.Pos,
                    trailingIcon = KadeIcons.ArrowForward,
                    enabled = cart.isNotEmpty(),
                    fillWidth = true,
                    onClick = onCheckout
                )
            }

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}

/** One of the four bill-level actions in the row above the lines. */
@Composable
private fun BillAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKadeColors.current
    Column(
        modifier = modifier
            .clip(Shapes.sm)
            .background(if (active) colors.brandSurface else colors.surface)
            .pressable(onClick = onClick)
            .padding(vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) colors.brand else colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            label,
            style = KadeText.badge,
            color = if (active) colors.brand else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * A bill line: name and unit price on the left, a quantity stepper and the line
 * total on the right. Tapping the row opens the full editor for price and
 * per-line discount.
 */
@Composable
private fun CartLine(
    line: CartItem,
    onEdit: () -> Unit,
    onQuantity: (Double) -> Unit
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onEdit)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                line.name,
                style = KadeText.rowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${CurrencyUtils.formatLkr(line.unitPrice, false)} / ${line.unit}" +
                    if (line.discount > 0) "  •  -${CurrencyUtils.formatLkr(line.discount, false)}" else "",
                style = KadeText.caption,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
        QuantityStepper(
            quantity = line.quantity,
            onQuantity = onQuantity
        )
        Spacer(Modifier.width(Spacing.sm))
        Text(
            CurrencyUtils.formatLkr(line.lineTotal, false),
            style = KadeText.rowTitle,
            color = colors.textPrimary
        )
    }
}

/** Minus / quantity / plus, sized for a thumb. */
@Composable
fun QuantityStepper(
    quantity: Double,
    onQuantity: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = modifier
            .clip(Shapes.pill)
            .background(colors.surfaceVariant),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(Shapes.pill)
                .clickable {
                    val next = if (quantity <= 1.0) 0.0 else quantity - 1.0
                    onQuantity(next)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                KadeIcons.Remove,
                contentDescription = "Less",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            formatQty(quantity),
            style = KadeText.rowTitle,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = Spacing.xs)
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(Shapes.pill)
                .clickable { onQuantity(quantity + 1.0) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                KadeIcons.Add,
                contentDescription = "More",
                tint = colors.brand,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private val ScreenGutter = Spacing.lg

/** "2" not "2.0", but "1.5" stays "1.5". */
internal fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
