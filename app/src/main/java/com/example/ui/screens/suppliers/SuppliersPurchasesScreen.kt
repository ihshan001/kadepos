package com.example.ui.screens.suppliers

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Permission
import com.example.data.model.PurchaseEntity
import com.example.data.model.SupplierEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.util.CurrencyUtils
import com.example.ui.viewmodel.PosViewModel
import com.example.ui.design.KadeTopBar
import com.example.ui.design.PageScreen
import com.example.ui.design.IconDisc
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/**
 * Suppliers — "who I buy from, and what I still owe them".
 *
 * The old version made you build a purchase order with line items before you
 * could record anything. Shop owners get a handwritten invoice and a delivery;
 * they want to note the total and how much they paid. That is now the whole
 * flow, and it mirrors the credit book exactly, in reverse.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersPurchasesScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit
) {
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    if (permissions.cannot(Permission.MANAGE_SUPPLIERS)) {
        LockedScreenNotice(
            message = permissions.denialMessage(Permission.MANAGE_SUPPLIERS),
            onBack = onBack
        )
        return
    }

    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var openSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var payingSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var billFor by remember { mutableStateOf<SupplierEntity?>(null) }
    var showAddSupplier by remember { mutableStateOf(false) }

    val owed = remember(suppliers) {
        suppliers.filter { it.outstandingBalance > 0.0 }.sortedByDescending { it.outstandingBalance }
    }
    val clear = remember(suppliers) {
        suppliers.filter { it.outstandingBalance <= 0.0 }.sortedBy { it.name.lowercase() }
    }
    val totalOwed = remember(suppliers) {
        suppliers.sumOf { it.outstandingBalance.coerceAtLeast(0.0) }
    }

    PageScreen(
        onBack = onBack,
        topBar = {
            KadeTopBar(
                title = "Suppliers",
                onBack = onBack,
                actions = {
                    IconDisc(
                        icon = Icons.Default.Add,
                        contentDescription = "New supplier",
                        size = 44.dp,
                        tint = BrandOnPrimary,
                        background = LocalKadeColors.current.brand,
                        modifier = Modifier.testTag("add_supplier_fab"),
                        onClick = { showAddSupplier = true }
                    )
                }
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.mdMinus),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
        ) {
            item {
                MoneyHeadline(
                    label = "YOU OWE SUPPLIERS",
                    amount = totalOwed,
                    caption = when (owed.size) {
                        0 -> "All your suppliers are paid"
                        1 -> "1 supplier waiting to be paid"
                        else -> "${owed.size} suppliers waiting to be paid"
                    },
                    accent = BrandPrimary
                )
            }

            if (suppliers.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(30.dp))
                    EmptyState(
                        icon = Icons.Default.LocalShipping,
                        title = "No suppliers yet",
                        message = "Add the people you buy stock from. You will see what you owe each of them here."
                    )
                }
            }

            if (owed.isNotEmpty()) {
                item { SectionLabel("To pay") }
                items(owed, key = { it.id }) { supplier ->
                    MoneyPersonRow(
                        name = supplier.name,
                        detail = supplier.phone.ifBlank { "No phone saved" },
                        amount = supplier.outstandingBalance,
                        amountLabel = "you owe",
                        isSettled = false,
                        initialsColor = StatusBlue,
                        onClick = { openSupplier = supplier },
                        trailingAction = {
                            FilledTonalButton(
                                onClick = { payingSupplier = supplier },
                                shape = Shapes.xs,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = StatusBlueBg,
                                    contentColor = StatusBlue
                                ),
                                modifier = Modifier.testTag("pay_${supplier.id}")
                            ) {
                                Text("Pay", style = KadeText.rowSubtitleStrong)
                            }
                        }
                    )
                }
            }

            if (clear.isNotEmpty()) {
                item { SectionLabel("Nothing owing") }
                items(clear, key = { it.id }) { supplier ->
                    MoneyPersonRow(
                        name = supplier.name,
                        detail = supplier.phone.ifBlank { "No phone saved" },
                        amount = 0.0,
                        amountLabel = "",
                        isSettled = true,
                        initialsColor = StatusGreen,
                        onClick = { openSupplier = supplier }
                    )
                }
            }

            if (purchases.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionLabel("Recent deliveries")
                }
                items(purchases.take(15), key = { it.id }) { purchase ->
                    DeliveryRow(purchase)
                }
            }
        }
    }

    // ----- Pay a supplier -----
    payingSupplier?.let { supplier ->
        val oldest = purchases
            .filter { it.supplierId == supplier.id && it.dueAmount > 0.0 }
            .minByOrNull { it.timestamp }
        MoneySheet(
            title = "Pay ${supplier.name}",
            subtitle = "You owe ${CurrencyUtils.formatLkr(supplier.outstandingBalance)}",
            confirmLabel = "Save payment",
            suggestedAmount = supplier.outstandingBalance,
            suggestedLabel = "All of it",
            maxAmount = supplier.outstandingBalance,
            accent = BrandPrimary,
            onConfirm = { amount ->
                if (oldest != null) {
                    viewModel.settlePurchaseDue(oldest.id, amount, "CASH", "")
                } else {
                    viewModel.showMessage("No unpaid bill found for ${supplier.name}")
                }
                payingSupplier = null
            },
            onDismiss = { payingSupplier = null }
        )
    }

    // ----- Record a delivery -----
    billFor?.let { supplier ->
        SupplierBillSheet(
            supplier = supplier,
            onSave = { total, paidNow ->
                viewModel.recordSupplierBill(supplier, total, paidNow)
                billFor = null
            },
            onDismiss = { billFor = null }
        )
    }

    openSupplier?.let { supplier ->
        val live = suppliers.firstOrNull { it.id == supplier.id } ?: supplier
        SupplierSheet(
            supplier = live,
            // Remembered: without this the whole purchase history is re-filtered
            // every time the sheet recomposes (i.e. on every keystroke in it).
            deliveries = remember(purchases, live.id) {
                purchases.filter { it.supplierId == live.id }
            },
            onPay = { payingSupplier = live; openSupplier = null },
            onNewBill = { billFor = live; openSupplier = null },
            onCall = {
                if (live.phone.isBlank()) {
                    viewModel.showMessage("No phone saved for ${live.name}")
                } else {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${live.phone}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure { viewModel.showMessage("Could not open the dialler") }
                }
            },
            onDelete = {
                viewModel.deleteSupplier(live.id)
                openSupplier = null
            },
            onDismiss = { openSupplier = null }
        )
    }

    if (showAddSupplier) {
        AddSupplierSheet(
            onSave = { name, phone ->
                viewModel.saveSupplier(0, name, "", phone, "", "", "")
                showAddSupplier = false
            },
            onDismiss = { showAddSupplier = false }
        )
    }
}

@Composable
private fun DeliveryRow(purchase: PurchaseEntity) {
    val unpaid = purchase.dueAmount > 0.0
    Surface(
        shape = Shapes.chip,
        color = LightSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, LightBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.LocalShipping,
                contentDescription = null,
                tint = if (unpaid) StatusBlue else StatusGreen,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    purchase.supplierName,
                    color = TextPrimary,
                    style = KadeText.productName,
                )
                Text(
                    CurrencyUtils.formatDateOnly(purchase.timestamp),
                    color = TextMuted,
                    style = KadeText.caption,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    CurrencyUtils.formatLkr(purchase.totalAmount),
                    color = TextPrimary,
                    style = KadeText.buttonSmall,
                )
                Text(
                    if (unpaid) "${CurrencyUtils.formatLkr(purchase.dueAmount)} still due" else "paid",
                    color = if (unpaid) StatusBlue else StatusGreen,
                    style = KadeText.caption,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierSheet(
    supplier: SupplierEntity,
    deliveries: List<PurchaseEntity>,
    onPay: () -> Unit,
    onNewBill: () -> Unit,
    onCall: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LightSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(StatusBlueBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        supplier.name.take(1).uppercase(),
                        color = StatusBlue,
                        style = KadeText.screenTitle,
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(supplier.name, color = TextPrimary, style = KadeText.topBar)
                    Text(
                        supplier.phone.ifBlank { "No phone saved" },
                        color = TextSecondary,
                        style = KadeText.rowSubtitle,
                    )
                }
                if (supplier.phone.isNotBlank()) {
                    IconButton(onClick = onCall) {
                        Icon(Icons.Default.Phone, contentDescription = "Call", tint = BrandPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = Shapes.sm,
                color = if (supplier.outstandingBalance > 0) StatusBlueBg else StatusGreenBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        if (supplier.outstandingBalance > 0) "You owe" else "All settled",
                        color = if (supplier.outstandingBalance > 0) StatusBlue else StatusGreen,
                        style = KadeText.badge,
                    )
                    Text(
                        CurrencyUtils.formatLkr(supplier.outstandingBalance.coerceAtLeast(0.0)),
                        color = if (supplier.outstandingBalance > 0) StatusBlue else StatusGreen,
                        style = KadeText.display,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.mdMinus)) {
                if (supplier.outstandingBalance > 0) {
                    Button(
                        onClick = onPay,
                        shape = Shapes.chip,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = BrandOnPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Pay them", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onNewBill,
                    shape = Shapes.chip,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("New delivery", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            SectionLabel("Deliveries")

            if (deliveries.isEmpty()) {
                Text("Nothing recorded yet.", color = TextMuted, style = KadeText.rowSubtitle)
            } else {
                deliveries.sortedByDescending { it.timestamp }.take(10).forEach { d ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                CurrencyUtils.formatDateOnly(d.timestamp),
                                color = TextPrimary,
                                style = KadeText.rowSubtitleStrong,
                            )
                            if (d.dueAmount > 0) {
                                Text(
                                    "${CurrencyUtils.formatLkr(d.dueAmount)} still due",
                                    color = StatusBlue,
                                    style = KadeText.caption,
                                )
                            } else {
                                Text("Paid in full", color = StatusGreen, style = KadeText.caption)
                            }
                        }
                        Text(
                            CurrencyUtils.formatLkr(d.totalAmount),
                            color = TextPrimary,
                            style = KadeText.buttonSmall,
                        )
                    }
                    HorizontalDivider(color = LightBorder)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (confirmDelete) {
                Surface(shape = Shapes.chip, color = StatusRedBg, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Remove ${supplier.name}?",
                            color = StatusRed,
                            style = KadeText.buttonSmall,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.mdMinus)) {
                            Button(
                                onClick = onDelete,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusRed, contentColor = Color.White),
                                shape = Shapes.xs,
                                modifier = Modifier.weight(1f)
                            ) { Text("Yes, remove") }
                            OutlinedButton(
                                onClick = { confirmDelete = false },
                                shape = Shapes.xs,
                                modifier = Modifier.weight(1f)
                            ) { Text("Keep") }
                        }
                    }
                }
            } else {
                TextButton(onClick = { confirmDelete = true }) {
                    Text("Remove this supplier", color = StatusRed, style = KadeText.rowSubtitle)
                }
            }
        }
    }
}

/** Record a delivery: the bill total, and what you handed over today. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierBillSheet(
    supplier: SupplierEntity,
    onSave: (total: Double, paidNow: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var totalText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    val total = totalText.toDoubleOrNull() ?: 0.0
    val paid = (paidText.toDoubleOrNull() ?: 0.0).coerceAtMost(total)
    val due = (total - paid).coerceAtLeast(0.0)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LightSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = 28.dp)
        ) {
            Text(
                "Delivery from ${supplier.name}",
                color = TextPrimary,
                style = KadeText.topBar,
            )
            Text(
                "Enter the invoice total and how much you paid today.",
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
                style = KadeText.rowSubtitle,
            )

            OutlinedTextField(
                value = totalText,
                onValueChange = { totalText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Bill total (Rs.)") },
                singleLine = true,
                shape = Shapes.chip,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bill_total_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandPrimary)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = paidText,
                onValueChange = { paidText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Paid today (Rs.)") },
                singleLine = true,
                shape = Shapes.chip,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandPrimary)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                TextButton(onClick = { paidText = totalText }) { Text("Paid in full") }
                TextButton(onClick = { paidText = "0" }) { Text("Paying later") }
            }

            if (total > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = Shapes.chip,
                    color = if (due > 0) StatusBlueBg else StatusGreenBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (due > 0) {
                            "You will still owe ${CurrencyUtils.formatLkr(due)}"
                        } else {
                            "Nothing left to pay"
                        },
                        color = if (due > 0) StatusBlue else StatusGreen,
                        modifier = Modifier.padding(14.dp),
                        style = KadeText.rowSubtitleStrong,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = { onSave(total, paid) },
                enabled = total > 0,
                shape = Shapes.sm,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_bill")
            ) {
                Text("Save delivery", style = KadeText.button)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSupplierSheet(
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LightSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = 28.dp)
        ) {
            Text("New supplier", color = TextPrimary, style = KadeText.topBar)
            Text(
                "The company or person you buy stock from.",
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
                style = KadeText.rowSubtitle,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Supplier name") },
                singleLine = true,
                shape = Shapes.chip,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supplier_name_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandPrimary)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                label = { Text("Phone (optional)") },
                singleLine = true,
                shape = Shapes.chip,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandPrimary)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { onSave(name.trim(), phone.trim()) },
                enabled = name.isNotBlank(),
                shape = Shapes.sm,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_supplier")
            ) {
                Text("Save supplier", style = KadeText.button)
            }
        }
    }
}
