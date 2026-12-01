package com.example.ui.screens.sales

import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SaleEntity
import com.example.data.model.SaleItemEntity
import com.example.ui.screens.sell.SaleCompleteDialog
import com.example.ui.theme.*
import com.example.ui.design.KadeTopBar
import com.example.ui.design.PageScreen
import com.example.ui.theme.Screen
import com.example.ui.theme.Sizes
import com.example.ui.theme.Spacing
import com.example.ui.util.CurrencyUtils
import com.example.data.model.Permission
import com.example.ui.viewmodel.PosViewModel
import com.example.ui.design.pressable
import kotlinx.coroutines.launch
import java.util.Calendar
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesHistoryScreen(
    viewModel: PosViewModel
) {
    val screenPermissions by viewModel.permissions.collectAsStateWithLifecycle()
    if (screenPermissions.cannot(Permission.VIEW_SALES_HISTORY)) {
        com.example.ui.components.LockedScreenNotice(
            message = screenPermissions.denialMessage(Permission.VIEW_SALES_HISTORY)
        )
        return
    }

    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedPeriod by remember { mutableStateOf("ALL") } // ALL, TODAY, YESTERDAY, THIS_WEEK, THIS_MONTH
    var selectedPaymentFilter by remember { mutableStateOf("ALL") } // ALL, CASH, CARD, CREDIT, REFUNDED

    var viewingSale by remember { mutableStateOf<SaleEntity?>(null) }
    var viewingItems by remember { mutableStateOf<List<SaleItemEntity>>(emptyList()) }
    var isLoadingDetails by remember { mutableStateOf(false) }

    // Date calculations for filtering
    val now = remember { System.currentTimeMillis() }
    val todayStart = remember(now) {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val yesterdayStart = remember(todayStart) { todayStart - (24 * 60 * 60 * 1000L) }
    val thisWeekStart = remember(now) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val thisMonthStart = remember(now) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val filteredSales = remember(sales, searchQuery, selectedPeriod, selectedPaymentFilter) {
        sales.filter { sale ->
            val matchPeriod = when (selectedPeriod) {
                "TODAY" -> sale.timestamp >= todayStart
                "YESTERDAY" -> sale.timestamp in yesterdayStart until todayStart
                "THIS_WEEK" -> sale.timestamp >= thisWeekStart
                "THIS_MONTH" -> sale.timestamp >= thisMonthStart
                else -> true
            }

            val matchPayment = when (selectedPaymentFilter) {
                "CASH" -> sale.paymentMethod == "CASH" && sale.status != "REFUNDED"
                "CARD" -> sale.paymentMethod == "CARD" && sale.status != "REFUNDED"
                "CREDIT" -> sale.paymentMethod == "CREDIT" && sale.status != "REFUNDED"
                "REFUNDED" -> sale.status.contains("REFUND", ignoreCase = true)
                else -> true
            }

            val matchQuery = searchQuery.isBlank() ||
                    sale.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                    sale.customerName.contains(searchQuery, ignoreCase = true) ||
                    sale.cashierName.contains(searchQuery, ignoreCase = true)

            matchPeriod && matchPayment && matchQuery
        }
    }

    val validSales = remember(filteredSales) { filteredSales.filter { it.status != "VOID" && !it.status.contains("REFUND") } }
    val totalRevenue = remember(validSales) { validSales.sumOf { it.totalAmount } }
    val cashRevenue = remember(validSales) { validSales.filter { it.paymentMethod == "CASH" }.sumOf { it.totalAmount } }
    val cardRevenue = remember(validSales) { validSales.filter { it.paymentMethod == "CARD" }.sumOf { it.totalAmount } }
    val creditDue = remember(validSales) { validSales.filter { it.paymentMethod == "CREDIT" }.sumOf { it.totalAmount } }
    val avgTicket = remember(validSales, totalRevenue) {
        if (validSales.isNotEmpty()) totalRevenue / validSales.size else 0.0
    }

    PageScreen(
        topBar = {
            KadeTopBar(
                title = "Orders",
                subtitle = "${filteredSales.size} bills listed"
            )
        },
        // The navigation bar floats over the content, so the last card needs
        // room to clear it.
        contentBottomPadding = Sizes.navBar
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Screen.gutter, vertical = Spacing.sm)
        ) {
            // 1. KPI Summary Cards Grid
            Card(
                shape = Shapes.input,
                colors = CardDefaults.cardColors(containerColor = BrandSurface),
                border = CardDefaults.outlinedCardBorder(),
                modifier = Modifier.fillMaxWidth().testTag("sales_history_kpi_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when (selectedPeriod) {
                                    "TODAY" -> "TODAY'S NET REVENUE"
                                    "YESTERDAY" -> "YESTERDAY'S NET REVENUE"
                                    "THIS_WEEK" -> "THIS WEEK'S NET REVENUE"
                                    "THIS_MONTH" -> "THIS MONTH'S NET REVENUE"
                                    else -> "TOTAL FILTERED REVENUE"
                                },
                                color = BrandPrimaryDark,
                                style = KadeText.badge,
                            )
                            Text(
                                CurrencyUtils.formatLkr(totalRevenue),
                                color = BrandPrimary,
                                style = KadeText.screenTitle,
                            )
                        }
                        Surface(
                            shape = Shapes.panel,
                            color = BrandPrimary
                        ) {
                            Text(
                                text = "${validSales.size} Orders",
                                color = BrandOnPrimary,
                                modifier = Modifier.padding(horizontal = Spacing.mdMinus, vertical = Spacing.xs),
                                style = KadeText.badge,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BrandPrimary.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Cash In Hand", color = TextSecondary, style = KadeText.caption)
                            Text(CurrencyUtils.formatLkr(cashRevenue), color = TextPrimary, style = KadeText.badge)
                        }
                        Column {
                            Text("Card / Digital", color = TextSecondary, style = KadeText.caption)
                            Text(CurrencyUtils.formatLkr(cardRevenue), color = TextPrimary, style = KadeText.badge)
                        }
                        Column {
                            Text("Credit / Due", color = TextSecondary, style = KadeText.caption)
                            Text(
                                CurrencyUtils.formatLkr(creditDue),
                                color = if (creditDue > 0) StatusAmber else TextPrimary,
                                style = KadeText.badge,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Avg. Bill", color = TextSecondary, style = KadeText.caption)
                            Text(CurrencyUtils.formatLkr(avgTicket), color = BrandPrimaryDark, style = KadeText.badge)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Search Box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search invoice #, customer name, cashier...", style = KadeText.rowSubtitle) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                shape = Shapes.chip,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sales_history_search_input"),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = BrandPrimary,
                    unfocusedBorderColor = LightBorder,
                    focusedContainerColor = LightSurface,
                    unfocusedContainerColor = LightSurface
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 3. Time Period Chips Carousel
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.smMinus),
                modifier = Modifier.fillMaxWidth()
            ) {
                val periods = listOf(
                    "ALL" to "All Time",
                    "TODAY" to "Today",
                    "YESTERDAY" to "Yesterday",
                    "THIS_WEEK" to "This Week",
                    "THIS_MONTH" to "This Month"
                )
                items(periods, key = { it.first }) { (key, label) ->
                    val isSelected = selectedPeriod == key
                    Surface(
                        shape = Shapes.input,
                        color = if (isSelected) BrandPrimary else LightSurface,
                        border = if (isSelected) null else CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.clickable { selectedPeriod = key }
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) BrandOnPrimary else TextPrimary,
                            modifier = Modifier.padding(horizontal = Spacing.mdMinus, vertical = Spacing.smMinus),
                            style = KadeText.caption,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4. Payment Method & Status Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.smMinus),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Real vector icons, not emoji: emoji are a different size and
                // colour on every phone and cannot be tinted with the selection.
                val filters = listOf(
                    Triple("ALL", "All bills", null),
                    Triple("CASH", "Cash", Icons.Default.Payments),
                    Triple("CARD", "Card", Icons.Default.CreditCard),
                    Triple("CREDIT", "Credit", Icons.Default.Book),
                    Triple("REFUNDED", "Refunded", Icons.AutoMirrored.Filled.Undo)
                )
                items(filters, key = { it.first }) { (key, label, icon) ->
                    val isSelected = selectedPaymentFilter == key
                    val tint = if (isSelected) Color.White else TextSecondary
                    Surface(
                        shape = Shapes.input,
                        color = if (isSelected) BrandPrimaryDark else LightSurfaceVariant,
                        border = if (isSelected) null else CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.clickable { selectedPaymentFilter = key }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = Spacing.mdMinus, vertical = Spacing.xsPlus)
                        ) {
                            if (icon != null) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = label,
                                color = tint,
                                style = KadeText.caption,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Invoices List
            if (filteredSales.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(LightSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No matching invoices found",
                            color = TextPrimary,
                            style = KadeText.rowTitle,
                        )
                        Text(
                            "Try clearing filters or search terms",
                            color = TextSecondary,
                            style = KadeText.caption,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                selectedPeriod = "ALL"
                                selectedPaymentFilter = "ALL"
                            },
                            shape = Shapes.xs
                        ) {
                            Text("Reset All Filters", style = KadeText.captionStrong)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    items(filteredSales, key = { it.id }) { sale ->
                        SaleHistoryCard(
                            sale = sale,
                            onClick = {
                                coroutineScope.launch {
                                    isLoadingDetails = true
                                    val items = viewModel.getSaleItems(sale.id)
                                    viewingItems = if (items.isNotEmpty()) items else {
                                        listOf(
                                            SaleItemEntity(
                                                saleId = sale.id,
                                                productName = "Sale item #${sale.invoiceNumber}",
                                                unitPrice = sale.totalAmount,
                                                quantity = 1.0,
                                                lineTotal = sale.totalAmount
                                            )
                                        )
                                    }
                                    viewingSale = sale
                                    isLoadingDetails = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Full Sale Details / Thermal Receipt / WhatsApp Dialog
    if (viewingSale != null) {
        SaleCompleteDialog(
            sale = viewingSale!!,
            items = viewingItems,
            profile = profile,
            viewModel = viewModel,
            onDismiss = { viewingSale = null }
        )
    }
}

@Composable
fun SaleHistoryCard(
    sale: SaleEntity,
    onClick: () -> Unit
) {
    val isRefunded = sale.status.contains("REFUND", ignoreCase = true)
    Card(
        shape = Shapes.sm,
        colors = CardDefaults.cardColors(containerColor = LightSurface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .testTag("sale_card_${sale.invoiceNumber}")
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isRefunded -> StatusRedBg
                                sale.paymentMethod == "CASH" -> StatusGreenBg
                                sale.paymentMethod == "CARD" -> BrandSurface
                                else -> StatusAmberBg
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        when {
                            isRefunded -> Icons.Default.RotateLeft
                            sale.paymentMethod == "CASH" -> Icons.Default.Payments
                            sale.paymentMethod == "CARD" -> Icons.Default.CreditCard
                            else -> Icons.Default.MenuBook
                        },
                        contentDescription = null,
                        tint = when {
                            isRefunded -> StatusRed
                            sale.paymentMethod == "CASH" -> StatusGreen
                            sale.paymentMethod == "CARD" -> BrandPrimary
                            else -> StatusAmber
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = sale.invoiceNumber,
                            color = TextPrimary,
                            style = KadeText.rowSubtitleStrong,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        PaymentBadge(method = sale.paymentMethod)
                        if (sale.discountAmount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                shape = Shapes.hairline,
                                color = BrandSurface
                            ) {
                                Text(
                                    "-${CurrencyUtils.formatLkr(sale.discountAmount)}",
                                    color = BrandPrimary,
                                    modifier = Modifier.padding(horizontal = Spacing.xs, vertical = Spacing.hairline),
                                    style = KadeText.badge,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "${CurrencyUtils.formatDateTime(sale.timestamp)} • ${sale.customerName}",
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = KadeText.caption,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyUtils.formatLkr(sale.totalAmount),
                    color = if (isRefunded) StatusRed else BrandPrimary,
                    style = KadeText.buttonSmall,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = Shapes.badge,
                    color = when {
                        isRefunded -> StatusRedBg
                        sale.status == "COMPLETED" -> StatusGreenBg
                        else -> StatusAmberBg
                    }
                ) {
                    Text(
                        text = if (isRefunded) "REFUNDED" else sale.status,
                        color = when {
                            isRefunded -> StatusRed
                            sale.status == "COMPLETED" -> StatusGreen
                            else -> StatusAmber
                        },
                        modifier = Modifier.padding(horizontal = Spacing.smMinus, vertical = Spacing.xxs),
                        style = KadeText.badge,
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentBadge(method: String) {
    val (bg, fg) = when (method) {
        "CASH" -> StatusGreenBg to StatusGreen
        "CARD" -> BrandSurface to BrandPrimary
        "CREDIT" -> StatusAmberBg to StatusAmber
        else -> LightSurfaceVariant to TextSecondary
    }
    Surface(
        shape = Shapes.badge,
        color = bg
    ) {
        Text(
            text = method,
            color = fg,
            modifier = Modifier.padding(horizontal = Spacing.smMinus, vertical = Spacing.xxs),
            style = KadeText.badge,
        )
    }
}
