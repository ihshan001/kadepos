package com.example.ui.screens.purchase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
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
import com.example.data.billing.Entitlement
import com.example.ui.theme.*
import com.example.ui.design.pressable

/**
 * The paywall.
 *
 * Layout follows the v2 design system measured from the reference captures:
 * #F6F6F6 canvas, white cards at r=20, indigo #4953CF for the single primary
 * action, pastel icon tiles, letterspaced section labels, round pills.
 *
 * Two ways to pay sit side by side because that is how this product is actually
 * sold in Sri Lanka: most shops pay by bank transfer and have no card, and the
 * ones that do prefer Play. Showing only Play would lose the majority.
 */
@Composable
fun PurchaseScreen(
    entitlement: Entitlement,
    priceLabel: String?,
    busy: Boolean,
    message: String?,
    bank: BankDetails,
    onBuyWithPlay: () -> Unit,
    onRestore: () -> Unit,
    onActivateKey: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var key by remember { mutableStateOf("") }
    var showKeyField by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("purchase_screen"),
    ) {
        Spacer(Modifier.height(28.dp))

        // ---- hero
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(BrandSurface),
            contentAlignment = Alignment.Center,
        ) { Text("A", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = BrandPrimary) }
        Spacer(Modifier.height(18.dp))
        Text("Arro-POS", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "One payment. Yours for good.",
            fontSize = 15.sp, color = TextSecondary,
        )

        Spacer(Modifier.height(22.dp))

        // ---- status card
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(LightSurface)
                .padding(20.dp),
        ) {
            val (title, sub, tint) = when {
                entitlement.isPaid -> Triple("Licensed", "Thank you — this shop is fully unlocked.", StatusGreen)
                entitlement.isActive -> Triple(
                    "Trial · ${entitlement.daysLeft()} days left",
                    "Everything works. Buy any time to keep it.",
                    StatusAmber,
                )
                else -> Triple("Trial ended", "Buy once to keep selling.", StatusRed)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (entitlement.isPaid) StatusGreenBg else if (entitlement.isActive) StatusAmberBg else StatusRedBg),
                    contentAlignment = Alignment.Center,
                ) { Text("✓", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = tint) }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(sub, fontSize = 12.sp, color = TextSecondary)
                }
            }
            if (entitlement.customerEmail != null) {
                Spacer(Modifier.height(10.dp))
                Text(entitlement.customerEmail!!, fontSize = 12.sp, color = TextMuted)
            }
        }

        if (!entitlement.isPaid) {
            Spacer(Modifier.height(24.dp))
            SectionLabel("Buy once")
            Spacer(Modifier.height(10.dp))

            // ---- Play purchase
            OptionCard(
                tile = { Tile("▶", StatusBlueBg, BrandPrimary) },
                title = "Pay with Google Play",
                subtitle = priceLabel?.let { "$it · one-time, no subscription" }
                    ?: "One-time purchase · no subscription",
                onClick = onBuyWithPlay,
                enabled = !busy,
                primary = true,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Instant. Google handles the payment and the receipt.",
                fontSize = 11.5.sp, color = TextMuted,
                modifier = Modifier.padding(start = 4.dp),
            )

            Spacer(Modifier.height(18.dp))

            // ---- bank transfer
            OptionCard(
                tile = { Tile("₨", StatusGreenBg, StatusGreen) },
                title = "Pay by bank transfer",
                subtitle = "Transfer, then activate with your key",
                onClick = { showKeyField = true },
                enabled = !busy,
                primary = false,
            )

            if (showKeyField) {
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(LightSurface).padding(20.dp),
                ) {
                    SectionLabel("Transfer to")
                    Spacer(Modifier.height(10.dp))
                    BankRow("Bank", bank.bankName)
                    BankRow("Account name", bank.accountName)
                    BankRow("Account number", bank.accountNumber)
                    BankRow("Branch", bank.branch)
                    BankRow("Reference", bank.reference)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Use the reference so we can match your transfer, then enter the " +
                            "activation key we send you.",
                        fontSize = 11.5.sp, color = TextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    SectionLabel("Activation key")
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = key,
                        onValueChange = { key = it.uppercase().take(24) },
                        singleLine = true,
                        placeholder = { Text("ARRO-XXXX-XXXXXXXX", fontSize = 14.sp, color = TextPlaceholder) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("activation_key_field"),
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryPill(
                        label = if (busy) "Checking…" else "Activate",
                        enabled = !busy && key.isNotBlank(),
                        onClick = { onActivateKey(key) },
                    )
                }
            }

            if (message != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    message, fontSize = 12.5.sp, color = StatusRed,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            Spacer(Modifier.height(22.dp))
            Text(
                "Restore a previous purchase",
                fontSize = 13.sp, fontWeight = FontWeight.Medium, color = BrandPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .pressable(enabled = !busy) { onRestore() }
                    .padding(vertical = 14.dp)
                    .testTag("restore_purchase"),
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            "Signed in as ${entitlement.customerEmail ?: "your Google account"}  ·  Sign out",
            fontSize = 12.sp, color = TextMuted,
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .clickable { onSignOut() }
                .padding(vertical = 12.dp),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
    }

    if (busy) {
        Box(Modifier.fillMaxSize().background(Color(0x11000000)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandPrimary)
        }
    }
}

data class BankDetails(
    val bankName: String,
    val accountName: String,
    val accountNumber: String,
    val branch: String,
    val reference: String,
)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun Tile(glyph: String, bg: Color, fg: Color) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(bg),
        contentAlignment = Alignment.Center,
    ) { Text(glyph, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = fg) }
}

@Composable
private fun OptionCard(
    tile: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean,
    primary: Boolean,
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (primary) BrandPrimary else LightSurface)
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!primary) tile()
        if (!primary) Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = if (primary) BrandOnPrimary else TextPrimary,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                subtitle, fontSize = 12.sp,
                color = if (primary) BrandOnPrimary.copy(alpha = 0.78f) else TextSecondary,
            )
        }
        if (primary) Spacer(Modifier.width(10.dp))
        Text(
            "›", fontSize = 20.sp, fontWeight = FontWeight.Bold,
            color = if (primary) BrandOnPrimary else TextMuted,
        )
    }
}

@Composable
private fun BankRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 13.sp, color = TextSecondary)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
    }
}

@Composable
private fun PrimaryPill(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) BrandPrimary else BrandPrimary.copy(alpha = 0.38f))
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandOnPrimary)
    }
}
