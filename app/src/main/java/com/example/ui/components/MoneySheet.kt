package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.util.CurrencyUtils
import com.example.ui.design.pressable
import kotlin.math.roundToLong

/**
 * The one way money is entered anywhere in Arro-POS.
 *
 * Settling a customer's credit, paying a supplier, recording an expense and
 * receiving stock are all the same action to a shop owner: type a number and
 * confirm. They used to be four different dialogs with four different layouts.
 * Now they are this sheet, so learning it once is enough.
 *
 * Deliberate choices:
 *  - Its own big number pad. The Android keyboard is small, slow, and puts
 *    letters next to digits. Nobody mistypes on a pad this size.
 *  - "Pay all" and rounded shortcuts, because most payments are the full
 *    amount or a round number.
 *  - The amount is echoed in words-sized type so it is checkable at a glance
 *    before money changes hands.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneySheet(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit,
    suggestedAmount: Double? = null,
    suggestedLabel: String = "Pay all",
    maxAmount: Double? = null,
    accent: Color = BrandPrimary,
    footer: (@Composable () -> Unit)? = null
) {
    var digits by remember { mutableStateOf("") }
    val amount = remember(digits) { (digits.toLongOrNull() ?: 0L).toDouble() }
    val tooMuch = maxAmount != null && amount > maxAmount + 0.001
    val canConfirm = amount > 0.0 && !tooMuch

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LightSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = TextPrimary, style = KadeText.topBar)
            Text(
                subtitle,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
                style = KadeText.rowSubtitle,
            )

            Spacer(modifier = Modifier.height(18.dp))

            // The running amount, large enough to double-check across a counter.
            Text(
                CurrencyUtils.formatLkr(amount),
                color = if (tooMuch) StatusRed else BrandPrimaryDark,
                modifier = Modifier.testTag("money_amount"),
                style = KadeText.displayLarge,
            )

            if (tooMuch && maxAmount != null) {
                Text(
                    "That is more than the ${CurrencyUtils.formatLkr(maxAmount)} owing",
                    color = StatusRed,
                    modifier = Modifier.padding(top = 4.dp),
                    style = KadeText.caption,
                )
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Shortcuts: the exact amount owed, plus sensible round numbers.
            val shortcuts = buildList {
                if (suggestedAmount != null && suggestedAmount > 0) {
                    add(suggestedLabel to suggestedAmount)
                }
                listOf(100.0, 500.0, 1000.0, 5000.0).forEach { step ->
                    if (maxAmount == null || step <= maxAmount) add(CurrencyUtils.formatLkr(step) to step)
                }
            }.take(4)

            if (shortcuts.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    shortcuts.forEach { (label, value) ->
                        Surface(
                            shape = Shapes.panel,
                            color = BrandSurface,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { digits = value.roundToLong().toString() }
                        ) {
                            Text(
                                label,
                                color = BrandPrimaryDark,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = Spacing.smPlus, horizontal = Spacing.xs),
                                style = KadeText.badge,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Number pad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("00", "0", "del")
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.mdMinus)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.mdMinus)) {
                        row.forEach { key ->
                            MoneyKey(
                                key = key,
                                onClick = {
                                    digits = when (key) {
                                        "del" -> digits.dropLast(1)
                                        else -> (digits + key).trimStart('0').take(9)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (footer != null) {
                Spacer(modifier = Modifier.height(14.dp))
                footer()
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = { onConfirm(amount) },
                enabled = canConfirm,
                shape = Shapes.sm,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("money_confirm")
            ) {
                Text(confirmLabel, style = KadeText.button)
            }
        }
    }
}

@Composable
private fun RowScope.MoneyKey(key: String, onClick: () -> Unit) {
    Surface(
        shape = Shapes.sm,
        color = LightSurfaceVariant,
        modifier = Modifier
            .weight(1f)
            .height(58.dp)
            .pressable(onClick = onClick)
            .testTag("money_key_$key")
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (key == "del") {
                Icon(
                    Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Delete",
                    tint = TextSecondary
                )
            } else {
                Text(key, color = TextPrimary, style = KadeText.screenTitle)
            }
        }
    }
}

/**
 * A person or company with money attached — a customer who owes, or a supplier
 * who is owed. Both lists looked different before; they are the same shape of
 * problem, so they now look the same.
 */
@Composable
fun MoneyPersonRow(
    name: String,
    detail: String,
    amount: Double,
    amountLabel: String,
    isSettled: Boolean,
    initialsColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = Shapes.sm,
        color = LightSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, LightBorder),
        modifier = modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isSettled) LightSurfaceVariant else initialsColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    name.trim().take(1).uppercase().ifBlank { "?" },
                    color = if (isSettled) TextMuted else initialsColor,
                    style = KadeText.section,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name,
                    color = TextPrimary,
                    maxLines = 1,
                    style = KadeText.rowTitle,
                )
                Text(detail, color = TextSecondary, maxLines = 1, style = KadeText.caption)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (isSettled) "Settled" else CurrencyUtils.formatLkr(amount),
                    color = if (isSettled) StatusGreen else initialsColor,
                    style = KadeText.rowTitle,
                )
                Text(
                    if (isSettled) "nothing owing" else amountLabel,
                    color = TextMuted,
                    style = KadeText.caption,
                )
            }

            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingAction()
            }
        }
    }
}

/**
 * The headline number at the top of a money screen. One figure, said plainly,
 * with the count underneath.
 */
@Composable
fun MoneyHeadline(
    label: String,
    amount: Double,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = Shapes.md,
        color = accent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    color = BrandOnPrimary.copy(alpha = 0.85f),
                    style = KadeText.badge,
                )
                Text(
                    CurrencyUtils.formatLkr(amount),
                    color = BrandOnPrimary,
                    style = KadeText.display,
                )
                Text(caption, color = BrandOnPrimary.copy(alpha = 0.85f), style = KadeText.caption)
            }
            if (action != null) action()
        }
    }
}
