package com.example.ui.screens.inventory

import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Permission
import com.example.data.model.ProductEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.design.KadeTopBar
import com.example.ui.design.PageScreen
import com.example.ui.util.CurrencyUtils
import com.example.ui.viewmodel.PosViewModel
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/**
 * Stock — "what am I about to run out of".
 *
 * The old screen led with total asset valuation and a stock-movement audit
 * trail. A shop owner does not open this to value their business; they open it
 * to find out what to buy. So the list is ordered by urgency: out of stock
 * first, running low next, and everything that is fine is collapsed away.
 *
 * Two actions only: "Got more" (a delivery arrived) and "Recount" (the shelf
 * disagrees with the phone).
 */
private enum class StockFilter(val label: String) {
    NEEDS_ATTENTION("Need to buy"),
    ALL("Everything")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(viewModel: PosViewModel) {
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    if (permissions.cannot(Permission.MANAGE_INVENTORY)) {
        LockedScreenNotice(message = permissions.denialMessage(Permission.MANAGE_INVENTORY))
        return
    }

    val products by viewModel.products.collectAsStateWithLifecycle()
    val stockMovements by viewModel.stockMovements.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(StockFilter.NEEDS_ATTENTION) }
    var receiving by remember { mutableStateOf<ProductEntity?>(null) }
    var recounting by remember { mutableStateOf<ProductEntity?>(null) }

    val tracked = remember(products) { products.filter { it.isTracked && !it.isArchived } }

    val outOfStock = remember(tracked, search) {
        tracked.filter { it.currentStock <= 0.0 }.filter { it.matches(search) }
            .sortedBy { it.name.lowercase() }
    }
    val runningLow = remember(tracked, search) {
        tracked.filter { it.currentStock > 0.0 && it.currentStock <= it.lowStockThreshold }
            .filter { it.matches(search) }
            .sortedBy { it.currentStock }
    }
    val healthy = remember(tracked, search) {
        tracked.filter { it.currentStock > it.lowStockThreshold }.filter { it.matches(search) }
            .sortedBy { it.name.lowercase() }
    }
    val recentStock = remember(stockMovements) {
        stockMovements
            .filter { it.type == "PURCHASE" || it.type == "INITIAL" || it.type.startsWith("ADJUST_") }
            .take(6)
    }
    val needsAttention = outOfStock.size + runningLow.size

    PageScreen(
        topBar = {
            KadeTopBar(
                title = "Inventory",
                subtitle = if (needsAttention > 0) {
                    "$needsAttention ${if (needsAttention == 1) "item needs" else "items need"} attention"
                } else {
                    "${tracked.size} items counted"
                }
            )
        },
        contentBottomPadding = Sizes.navBar
    ) {
        if (tracked.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Default.Inventory2,
                    title = "Nothing to count yet",
                    message = "Items you choose to count stock for will appear here, so you can see what is running out."
                )
            }
            return@PageScreen
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.mdMinus),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
        ) {
            // The one sentence that matters.
            item {
                Surface(
                    shape = Shapes.md,
                    color = if (needsAttention == 0) StatusGreen else StatusAmber,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (needsAttention == 0) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                when {
                                    needsAttention == 0 -> "Stock looks good"
                                    needsAttention == 1 -> "1 item needs buying"
                                    else -> "$needsAttention items need buying"
                                },
                                color = Color.White,
                                style = KadeText.topBar,
                            )
                            Text(
                                if (outOfStock.isEmpty()) {
                                    "${tracked.size} items counted"
                                } else {
                                    "${outOfStock.size} finished completely"
                                },
                                color = Color.White.copy(alpha = 0.9f),
                                style = KadeText.rowSubtitle,
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(StockFilter.entries.toList(), key = { it.name }) { option ->
                        val selected = filter == option
                        Surface(
                            shape = Shapes.panel,
                            color = if (selected) BrandPrimary else LightSurface,
                            border = BorderStroke(1.dp, if (selected) BrandPrimary else LightBorder),
                            modifier = Modifier
                                .clickable { filter = option }
                                .testTag("stock_filter_${option.name}")
                        ) {
                            Text(
                                if (option == StockFilter.NEEDS_ATTENTION && needsAttention > 0) {
                                    "${option.label} ($needsAttention)"
                                } else {
                                    option.label
                                },
                                color = if (selected) BrandOnPrimary else TextSecondary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.smPlus),
                                style = KadeText.rowSubtitleStrong,
                            )
                        }
                    }
                }
            }

            if (recentStock.isNotEmpty()) {
                item {
                    Card(
                        shape = Shapes.sm,
                        colors = CardDefaults.cardColors(containerColor = LightSurface),
                        border = BorderStroke(1.dp, LightBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Recently stocked", color = TextPrimary, style = KadeText.rowSubtitleStrong)
                            Spacer(modifier = Modifier.height(6.dp))
                            recentStock.forEach { movement ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xxsPlus),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(movement.productName, color = TextPrimary, maxLines = 1, modifier = Modifier.weight(1f), style = KadeText.caption)
                                    Text(
                                        CurrencyUtils.formatDateOnly(movement.timestamp),
                                        color = TextMuted,
                                        modifier = Modifier.padding(end = Spacing.sm),
                                        style = KadeText.caption,
                                    )
                                    Text(
                                        "+${movement.changeQty.clean()}",
                                        color = StatusGreen,
                                        style = KadeText.badge,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (tracked.size > 6) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search an item", style = KadeText.body) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                        singleLine = true,
                        shape = Shapes.sm,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LightSurface,
                            unfocusedContainerColor = LightSurface,
                            focusedBorderColor = BrandPrimary
                        )
                    )
                }
            }

            if (outOfStock.isNotEmpty()) {
                item { SectionLabel("Finished") }
                items(outOfStock, key = { it.id }) { product ->
                    StockRow(product, StockLevel.OUT, { receiving = product }, { recounting = product })
                }
            }

            if (runningLow.isNotEmpty()) {
                item { SectionLabel("Running low") }
                items(runningLow, key = { it.id }) { product ->
                    StockRow(product, StockLevel.LOW, { receiving = product }, { recounting = product })
                }
            }

            if (filter == StockFilter.ALL && healthy.isNotEmpty()) {
                item { SectionLabel("Plenty left") }
                items(healthy, key = { it.id }) { product ->
                    StockRow(product, StockLevel.OK, { receiving = product }, { recounting = product })
                }
            }

            if (filter == StockFilter.NEEDS_ATTENTION && needsAttention == 0) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    EmptyState(
                        icon = Icons.Default.CheckCircle,
                        title = "Nothing to buy",
                        message = "Every item you count has enough left. Tap Everything to see the full list."
                    )
                }
            }
        }
    }

    receiving?.let { product ->
        ReceiveStockSheet(
            product = product,
            onConfirm = { qty, cost ->
                viewModel.receiveStockDirect(product.id, qty, cost, "")
                receiving = null
            },
            onDismiss = { receiving = null }
        )
    }

    recounting?.let { product ->
        RecountSheet(
            product = product,
            onConfirm = { actual ->
                viewModel.adjustStock(product.id, actual, "Recount", "Counted on the shelf")
                recounting = null
            },
            onDismiss = { recounting = null }
        )
    }
}

private fun ProductEntity.matches(query: String): Boolean {
    if (query.isBlank()) return true
    val q = query.trim().lowercase()
    return name.lowercase().contains(q) ||
        barcode.contains(q) ||
        category.lowercase().contains(q)
}

private enum class StockLevel { OUT, LOW, OK }

@Composable
private fun StockRow(
    product: ProductEntity,
    level: StockLevel,
    onReceive: () -> Unit,
    onRecount: () -> Unit
) {
    val (tint, bg, word) = when (level) {
        StockLevel.OUT -> Triple(StatusRed, StatusRedBg, "Finished")
        StockLevel.LOW -> Triple(StatusAmber, StatusAmberBg, "Only ${product.currentStock.clean()} left")
        StockLevel.OK -> Triple(StatusGreen, StatusGreenBg, "${product.currentStock.clean()} ${product.unit}")
    }

    Surface(
        shape = Shapes.sm,
        color = LightSurface,
        border = BorderStroke(1.dp, LightBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        product.currentStock.clean(),
                        color = tint,
                        style = KadeText.buttonSmall,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        product.name,
                        color = TextPrimary,
                        maxLines = 1,
                        style = KadeText.rowTitle,
                    )
                    Text(word, color = tint, style = KadeText.caption)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.mdMinus)) {
                Button(
                    onClick = onReceive,
                    shape = Shapes.xs,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receive_${product.id}")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Got more", style = KadeText.rowSubtitleStrong)
                }
                OutlinedButton(
                    onClick = onRecount,
                    shape = Shapes.xs,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("recount_${product.id}")
                ) {
                    Text("Recount", style = KadeText.rowSubtitleStrong)
                }
            }
        }
    }
}

/** A delivery arrived: how many, and what it cost. Cost is optional. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiveStockSheet(
    product: ProductEntity,
    onConfirm: (qty: Double, unitCost: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var qty by remember { mutableStateOf(0) }
    var costText by remember { mutableStateOf(if (product.costPrice > 0) product.costPrice.clean() else "") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LightSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Got more stock", color = TextPrimary, style = KadeText.topBar)
            Text(
                product.name,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp),
                style = KadeText.body,
            )
            Text(
                "You have ${product.currentStock.clean()} ${product.unit} now",
                color = TextMuted,
                modifier = Modifier.padding(top = 2.dp, bottom = 20.dp),
                style = KadeText.caption,
            )

            Stepper(
                value = qty,
                onChange = { qty = it.coerceAtLeast(0) },
                testTag = "receive_qty"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                listOf(6, 12, 24, 50).forEach { preset ->
                    Surface(
                        shape = Shapes.panel,
                        color = BrandSurface,
                        modifier = Modifier.clickable { qty = preset }
                    ) {
                        Text(
                            "+$preset",
                            color = BrandPrimary,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                            style = KadeText.rowSubtitleStrong,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Cost for one (optional)") },
                singleLine = true,
                shape = Shapes.chip,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandPrimary)
            )

            if (qty > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = Shapes.chip,
                    color = BrandSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "You will have ${(product.currentStock + qty).clean()} ${product.unit}",
                        color = BrandPrimary,
                        modifier = Modifier.padding(14.dp),
                        style = KadeText.buttonSmall,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = { onConfirm(qty.toDouble(), costText.toDoubleOrNull() ?: product.costPrice) },
                enabled = qty > 0,
                shape = Shapes.sm,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_receive")
            ) {
                Text("Add to stock", style = KadeText.button)
            }
        }
    }
}

/** The shelf disagrees with the phone. Type what is really there. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecountSheet(
    product: ProductEntity,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var actual by remember { mutableStateOf(product.currentStock.roundToInt()) }
    val diff = actual - product.currentStock

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LightSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Recount", color = TextPrimary, style = KadeText.topBar)
            Text(product.name, color = TextSecondary, modifier = Modifier.padding(top = 2.dp), style = KadeText.body)
            Text(
                "Count what is actually on the shelf",
                color = TextMuted,
                modifier = Modifier.padding(top = 2.dp, bottom = 20.dp),
                style = KadeText.caption,
            )

            Stepper(value = actual, onChange = { actual = it.coerceAtLeast(0) }, testTag = "recount_qty")

            Spacer(modifier = Modifier.height(16.dp))

            if (diff != 0.0) {
                Surface(
                    shape = Shapes.chip,
                    color = if (diff < 0) StatusRedBg else StatusGreenBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (diff < 0) {
                            "${(-diff).clean()} ${product.unit} fewer than the phone thought"
                        } else {
                            "${diff.clean()} ${product.unit} more than the phone thought"
                        },
                        color = if (diff < 0) StatusRed else StatusGreen,
                        modifier = Modifier.padding(14.dp),
                        style = KadeText.rowSubtitleStrong,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            Button(
                onClick = { onConfirm(actual.toDouble()) },
                shape = Shapes.sm,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_recount")
            ) {
                Text("Save count", style = KadeText.button)
            }
        }
    }
}

/** Big plus/minus with the number between them. Works with one thumb. */
@Composable
private fun Stepper(value: Int, onChange: (Int) -> Unit, testTag: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = { onChange(value - 1) },
            modifier = Modifier.size(56.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = LightSurfaceVariant)
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Less", tint = TextPrimary)
        }
        Text(
            "$value",
            color = TextPrimary,
            modifier = Modifier
                .widthIn(min = 110.dp)
                .testTag(testTag),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            style = KadeText.displayLarge,
        )
        FilledTonalIconButton(
            onClick = { onChange(value + 1) },
            modifier = Modifier.size(56.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = BrandSurface)
        ) {
            Icon(Icons.Default.Add, contentDescription = "More", tint = BrandPrimary)
        }
    }
}

/** 12.0 -> "12", 12.5 -> "12.5". Shop owners do not want trailing zeroes. */
private fun Double.clean(): String =
    if (this % 1.0 == 0.0) toLong().toString() else "%.1f".format(this)
