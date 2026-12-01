package com.example.ui.screens.sell

import android.Manifest
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import androidx.compose.ui.layout.layout
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.BusinessProfileEntity
import com.example.data.model.Permission
import com.example.data.model.CustomerEntity
import com.example.data.model.HeldSaleEntity
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.SaleItemEntity
import com.example.data.model.VariantCatalog
import com.example.data.model.VariantCombination
import com.example.ui.components.AppTextField
import com.example.ui.components.BatchReorderDialog
import com.example.ui.components.HintCard
import com.example.ui.components.LowStockRestockDialog
import com.example.ui.theme.*
import com.example.ui.util.CurrencyUtils
import com.example.ui.util.ReceiptDesign
import com.example.ui.util.ReceiptItemData
import com.example.ui.util.receiptDesign
import com.example.ui.viewmodel.CartItem
import com.example.ui.viewmodel.PosViewModel
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import java.io.File
import java.util.Locale
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.PauseCircleFilled
import com.example.ui.design.HeroActionCard
import com.example.ui.design.IconDisc
import com.example.ui.design.KadeCard
import com.example.ui.design.KadeFilterChip
import com.example.ui.design.KadeIcons
import com.example.ui.design.KadePrimaryButton
import com.example.ui.design.KadeTextLink
import com.example.ui.design.MediaTile
import com.example.ui.design.PageScreen
import com.example.ui.design.PillTone
import com.example.ui.design.ShopHeader
import com.example.ui.design.StatusPill
import com.example.ui.theme.KadeText
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Screen
import com.example.ui.theme.Shapes
import com.example.ui.theme.Sizes
import com.example.ui.theme.Spacing
import com.example.ui.theme.tileColorFor
import com.example.ui.viewmodel.PosTab
import com.example.ui.viewmodel.MoreDestination

/** Horizontal breathing room used by the sell canvas. */
private val SCREEN_PADDING = 14.dp

/** Chip labels that are not real product categories. */
private const val ALL_CATEGORY = "All"
private const val FAVOURITES_CATEGORY = "Favourites"

/** Parent rows only. Child variant lines are stocked separately but are chosen
 * through the parent's picker, so they should never appear as their own card. */
private fun catalogParentRows(products: List<ProductEntity>): List<ProductEntity> =
    products.filter { !it.isVariant }

/** Child lines created from a parent's [ProductEntity.variants] by [saveProduct]. */
private fun variantChildrenOf(products: List<ProductEntity>, parent: ProductEntity): List<ProductEntity> =
    products.filter { it.parentProductId == parent.id && it.isVariant }

/** A product only opens the variant chooser when it actually has options. */
private fun hasVariantOptions(products: List<ProductEntity>, product: ProductEntity): Boolean =
    product.variants.isNotBlank() || variantChildrenOf(products, product).isNotEmpty()

/** When a search matches a variant line, show its parent card instead. */
private fun parentOfVariant(products: List<ProductEntity>, child: ProductEntity): ProductEntity? =
    child.takeIf { it.isVariant }?.let { c ->
        products.firstOrNull { !it.isVariant && it.id == c.parentProductId }
    }

/** Parses parent "Name|price" definitions into quick-pick options. */
private fun parseVariantOptions(product: ProductEntity): List<Pair<String, Double>> =
    product.variants
        .split(Regex("""\n|;"""))
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .mapNotNull { line ->
            val parts = line.split("|").map { it.trim() }
            val name = parts.getOrNull(0).orEmpty()
            if (name.isBlank()) null else name to (parts.getOrNull(1)?.toDoubleOrNull() ?: product.sellingPrice)
        }

// -------------------------------------------------------------------------------------
// The Sell screen — the app's home.
//
// Rebuilt to the approved design: shop header, two hero actions, search field,
// category pills, a two-up product grid and a floating cart bar over a floating
// navigation bar.
//
// Three performance faults in the old version are fixed here structurally
// rather than patched:
//
//  1. The grid is no longer a LazyVerticalGrid nested inside a LazyColumn. The
//     whole screen is one LazyVerticalGrid with span-aware items, so both axes
//     keep virtualisation and the cart/footers are items rather than a second
//     scroll container.
//  2. Cart quantities are a Map<Long, Double> built once per change, instead of
//     a linear `cart.find { }` executed inside every card.
//  3. Filtering and today's totals are derived state keyed only on what they
//     actually depend on, not recomputed on every recomposition.
// -------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellScreen(
    viewModel: PosViewModel,
    profile: BusinessProfileEntity?,
    products: List<ProductEntity>,
    cart: List<CartItem>,
    selectedCustomer: CustomerEntity?,
    billDiscount: Double,
    billNote: String,
    onOpenMore: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ALL_CATEGORY) }
    var showBarcodeDialog by remember { mutableStateOf(false) }
    var showCameraScannerDialog by remember { mutableStateOf(false) }
    var showQuickSaleDialog by remember { mutableStateOf(false) }
    var quickPrefillName by remember { mutableStateOf("") }
    var quickPrefillBarcode by remember { mutableStateOf<String?>(null) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var showHoldDialog by remember { mutableStateOf(false) }
    var showBillNoteDialog by remember { mutableStateOf(false) }
    var showHeldListDialog by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showShiftOverviewDialog by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var editingCartItemIndex by remember { mutableStateOf<Int?>(null) }
    var unknownBarcode by remember { mutableStateOf<String?>(null) }
    var variantPickerProduct by remember { mutableStateOf<ProductEntity?>(null) }

    // The Items tab sends an item with options here rather than leaving the
    // owner to find it again; open its picker as soon as we arrive.
    val pendingVariantProductId by viewModel.pendingVariantProductId.collectAsStateWithLifecycle()
    LaunchedEffect(pendingVariantProductId, products) {
        val wanted = pendingVariantProductId ?: return@LaunchedEffect
        val product = products.firstOrNull { it.id == wanted }
        if (product != null && hasVariantOptions(products, product)) {
            variantPickerProduct = product
        }
        viewModel.consumePendingVariantProduct()
    }

    val lastCompletedSale by viewModel.lastCompletedSale.collectAsStateWithLifecycle()
    val lastCompletedItems by viewModel.lastCompletedItems.collectAsStateWithLifecycle()
    val showSaleSuccessDialog by viewModel.showSaleSuccessDialog.collectAsStateWithLifecycle()
    val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val heldSales by viewModel.heldSales.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    // Read once at the top level: this used to be collected inside an `if`
    // block further down, which silently breaks recomposition ordering.
    val allCustomers by viewModel.customers.collectAsStateWithLifecycle()
    // The revenue chart inside the shift dialog needs the individual bills. That
    // list is only collected while the dialog is actually open, so the Sell
    // screen does not pay for it on every keystroke.
    val salesForChart by if (showShiftOverviewDialog) {
        viewModel.sales.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf(emptyList<SaleEntity>()) }
    }

    var productForLowStockRestock by remember { mutableStateOf<ProductEntity?>(null) }
    var showBatchReorderDialog by remember { mutableStateOf(false) }

    // ---- Derived state ----------------------------------------------------
    // Cart quantities by product id: one pass instead of one scan per card.
    val cartQtyById = remember(cart) {
        cart.mapNotNull { line -> line.productId?.let { it to line.quantity } }.toMap()
    }
    val cartItemCount = remember(cart) { cart.sumOf { it.quantity.toInt() } }
    val subtotal = remember(cart) { cart.sumOf { it.lineTotal } }
    val totalAmount = remember(subtotal, billDiscount) { (subtotal - billDiscount).coerceAtLeast(0.0) }

    // Today's takings come from the database aggregate, not from filtering the
    // entire sales history in composition on every frame.
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()

    // Categories from this shop's own products only.
    val categories = remember(products) {
        val paths = products.mapNotNull { p ->
            listOf(p.category, p.subCategory)
                .filter { it.isNotBlank() }
                .joinToString(" > ")
                .ifBlank { null }
        }
        buildList {
            add(ALL_CATEGORY)
            if (products.any { it.isFavourite }) add(FAVOURITES_CATEGORY)
            addAll(products.map { it.category.trim() }.filter { it.isNotBlank() }.distinct().sorted())
            addAll(paths.filter { it.contains(" > ") }.distinct().sorted())
        }
    }

    val parentProducts = remember(products) { catalogParentRows(products) }

    val filteredProducts = remember(parentProducts, products, searchQuery, selectedCategory) {
        val base = parentProducts
        fun ProductEntity.matches(q: String) =
            name.contains(q, ignoreCase = true) ||
                barcode.contains(q, ignoreCase = true) ||
                category.contains(q, ignoreCase = true) ||
                subCategory.contains(q, ignoreCase = true)

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            val parentsOfMatchedVariants = products
                .filter { it.isVariant && it.matches(q) }
                .mapNotNull { parentOfVariant(products, it) }
            (base.filter { it.matches(q) } + parentsOfMatchedVariants)
                .distinctBy { it.id }
                .sortedBy { it.name }
        } else {
            when (selectedCategory) {
                ALL_CATEGORY -> base
                FAVOURITES_CATEGORY -> base.filter { it.isFavourite }
                else -> base.filter { p ->
                    val path = listOf(p.category, p.subCategory)
                        .filter { it.isNotBlank() }
                        .joinToString(" > ")
                    p.category.equals(selectedCategory, ignoreCase = true) ||
                        path.equals(selectedCategory, ignoreCase = true) ||
                        path.startsWith("$selectedCategory > ")
                }
            }
        }
    }

    // A function so both the grid and the cart sheet add items the same way.
    val addProduct: (ProductEntity) -> Unit = remember(products) {
        { product ->
            if (hasVariantOptions(products, product)) {
                variantPickerProduct = product
            } else {
                viewModel.addToCart(product)
            }
        }
    }

    val shopName = profile?.name.orEmpty().ifBlank { "Your shop" }
    val staffName = profile?.activeStaffName.orEmpty()
    val hasProducts = parentProducts.isNotEmpty()

    // ---- Layout -----------------------------------------------------------
    PageScreen(
        // Cart bar (72) + nav bar (64) + the floating Scan disc overlap (14).
        contentBottomPadding = if (cart.isNotEmpty()) Sizes.cartBar + Sizes.navBar + 20.dp else 0.dp,
        header = {
            ShopHeader(
                shopName = shopName,
                staffName = staffName,
                isOnline = true,
                onMenu = onOpenMore,
                onSearch = { searchFocusRequester.requestFocus() },
                onAlerts = {
                    viewModel.selectTab(PosTab.MORE)
                    viewModel.navigateMore(MoreDestination.ALERTS)
                },
                alertCount = lowStockProducts.size,
                onProfile = onOpenMore
            )
        }
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Screen.gutter,
                end = Screen.gutter,
                top = Spacing.xs,
                bottom = Spacing.xxl
            ),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // 1. Hero actions.
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    HeroActionCard(
                        title = "Quick Add",
                        subtitle = "Add product by barcode",
                        icon = KadeIcons.Bolt,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            quickPrefillName = ""
                            quickPrefillBarcode = null
                            showQuickSaleDialog = true
                        }
                    )
                    HeroActionCard(
                        title = "Walk In",
                        subtitle = "New customer sale",
                        icon = KadeIcons.WalkIn,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.selectCustomer(null)
                            viewModel.showMessage("Walk-in customer")
                        }
                    )
                }
            }

            // 2. Search field.
            item(span = { GridItemSpan(maxLineSpan) }) {
                KadeSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it; selectedCategory = ALL_CATEGORY },
                    placeholder = "Search products, barcode or category…",
                    onScan = { showBarcodeDialog = true },
                    onCamera = { showCameraScannerDialog = true },
                    focusRequester = searchFocusRequester
                )
            }

            // 3. Category pills.
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    // The grid already applies the gutter; negate it so the row
                    // can scroll edge to edge with its own padding inside.
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val extra = Screen.gutter.roundToPx() * 2
                            val placeable = measurable.measure(
                                constraints.copy(
                                    maxWidth = constraints.maxWidth + extra,
                                    minWidth = constraints.maxWidth + extra
                                )
                            )
                            layout(placeable.width, placeable.height) {
                                placeable.place(-Screen.gutter.roundToPx(), 0)
                            }
                        },
                    contentPadding = PaddingValues(horizontal = Screen.gutter)
                ) {
                    items(categories, key = { it }) { cat ->
                        KadeFilterChip(
                            label = cat,
                            selected = selectedCategory == cat,
                            icon = categoryIcon(cat),
                            onClick = {
                                selectedCategory = cat
                                searchQuery = ""
                            }
                        )
                    }
                }
            }

            // 4. "Products" header with a manage link.
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (searchQuery.isNotBlank()) "Results" else "Products",
                        style = KadeText.section,
                        color = LocalKadeColors.current.textPrimary
                    )
                    KadeTextLink(
                        text = "See all",
                        icon = KadeIcons.ChevronRight,
                        onClick = {
                            viewModel.selectTab(PosTab.PRODUCTS)
                        }
                    )
                }
            }

            // 5. Empty states.
            if (filteredProducts.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    NoProductsCard(
                        query = searchQuery,
                        hasAnyProducts = hasProducts,
                        onAdd = {
                            quickPrefillName = searchQuery.trim()
                            quickPrefillBarcode = null
                            showQuickSaleDialog = true
                        },
                        onOpenItems = { viewModel.selectTab(PosTab.PRODUCTS) }
                    )
                }
            }

            // 6. The grid.
            items(filteredProducts, key = { it.id }) { product ->
                ProductGridCard(
                    product = product,
                    cartQty = cartQtyById[product.id] ?: 0.0,
                    hasVariants = hasVariantOptions(products, product),
                    onClick = { addProduct(product) },
                    onFavourite = {
                        viewModel.saveProduct(
                            id = product.id,
                            name = product.name,
                            sellingPrice = product.sellingPrice,
                            costPrice = product.costPrice,
                            barcode = product.barcode,
                            sku = product.sku,
                            category = product.category,
                            unit = product.unit,
                            openingStock = product.currentStock,
                            lowStock = product.lowStockThreshold,
                            isTracked = product.isTracked,
                            isFavourite = !product.isFavourite,
                            subCategory = product.subCategory,
                            variants = product.variants,
                            imageUrl = product.imageUrl
                        )
                    },
                    onMore = { viewModel.selectTab(PosTab.PRODUCTS) }
                )
            }

            // 7. Parked bills, if any. Kept at the bottom of the catalogue so
            //    it never pushes the products down.
            if (heldSales.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ParkedBillsBanner(count = heldSales.size) { showHeldListDialog = true }
                }
            }
        }
    }

    // ---- Floating cart + navigation ---------------------------------------
    // The cart bar and nav bar live in the app-level shell; this screen only
    // needs to hand the current totals up. They are rendered by ArroPosApp so
    // every tab shares the same bar.
    LaunchedEffect(cartItemCount, totalAmount, cart.isNotEmpty()) {
        viewModel.updateCartBar(
            visible = cart.isNotEmpty(),
            itemCount = cartItemCount,
            total = totalAmount
        )
    }
    LaunchedEffect(Unit) {
        viewModel.requestOpenCart = { showCartSheet = true }
        viewModel.requestScan = { showCameraScannerDialog = true }
    }
    // Clear the callbacks when the screen leaves so the app-level buttons never
    // hold a reference to a disposed composition.
    DisposableEffect(Unit) {
        onDispose {
            viewModel.requestOpenCart = null
            viewModel.requestScan = null
        }
    }

    // ---- Cart sheet -------------------------------------------------------
    if (showCartSheet) {
        CartSheet(
            cart = cart,
            billDiscount = billDiscount,
            billNote = billNote,
            selectedCustomer = selectedCustomer,
            subtotal = subtotal,
            total = totalAmount,
            onQuantity = { index, qty -> viewModel.updateCartItemQuantity(index, qty) },
            onEdit = { editingCartItemIndex = it },
            onRemove = { viewModel.removeFromCart(it) },
            onDiscount = { showDiscountDialog = true },
            onNote = { showBillNoteDialog = true },
            onHold = { showHoldDialog = true },
            onCustomer = { showCustomerPicker = true },
            onClear = { viewModel.clearCart() },
            onCheckout = { showCartSheet = false; showCheckoutSheet = true },
            onDismiss = { showCartSheet = false }
        )
    }

    // ---- Dialogs & sheets -------------------------------------------------
    editingCartItemIndex?.let { index ->
        cart.getOrNull(index)?.let { line ->
            EditCartLineSheet(
                item = line,
                canChangePrice = viewModel.can(Permission.CHANGE_PRICE),
                canDiscount = viewModel.can(Permission.GIVE_DISCOUNT),
                onQuantity = { viewModel.updateCartItemQuantity(index, it) },
                onPrice = { viewModel.updateCartItemPrice(index, it) },
                onDiscount = { viewModel.updateCartItemDiscount(index, it) },
                onRemove = { viewModel.removeFromCart(index) },
                onDismiss = { editingCartItemIndex = null }
            )
        }
    }

    if (showShiftOverviewDialog) {
        TodayShiftOverviewDialog(
            todayDate = CurrencyUtils.formatDateOnly(System.currentTimeMillis()),
            totalSales = todaySummary.total,
            orderCount = todaySummary.count,
            cashSales = todaySummary.cash,
            creditSales = todaySummary.credit,
            sales = salesForChart,
            onDismiss = { showShiftOverviewDialog = false }
        )
    }

    if (showHeldListDialog) {
        HeldSalesPickerDialog(
            heldSales = heldSales,
            onResume = { held ->
                viewModel.resumeHeldSale(held)
                showHeldListDialog = false
            },
            onDismiss = { showHeldListDialog = false }
        )
    }

    if (showBarcodeDialog) {
        BarcodeEntryDialog(
            onBarcodeEntered = { barcode ->
                viewModel.addProductByBarcode(
                    barcode,
                    onFound = addProduct,
                    onMissing = { missing ->
                        unknownBarcode = missing
                        quickPrefillBarcode = missing
                        quickPrefillName = ""
                        showQuickSaleDialog = true
                    }
                )
                showBarcodeDialog = false
            },
            onOpenCamera = {
                showBarcodeDialog = false
                showCameraScannerDialog = true
            },
            onDismiss = { showBarcodeDialog = false }
        )
    }

    if (showCameraScannerDialog) {
        CameraScannerDialog(
            onCodeScanned = { code ->
                viewModel.addProductByBarcode(
                    code,
                    onFound = addProduct,
                    onMissing = { missing ->
                        unknownBarcode = missing
                        quickPrefillBarcode = missing
                        quickPrefillName = ""
                        showQuickSaleDialog = true
                    }
                )
                showCameraScannerDialog = false
            },
            onUseManual = {
                showCameraScannerDialog = false
                showBarcodeDialog = true
            },
            onDismiss = { showCameraScannerDialog = false }
        )
    }

    variantPickerProduct?.let { parent ->
        VariantPickerDialog(
            parent = parent,
            children = variantChildrenOf(products, parent),
            addedCount = cart.filter { line ->
                line.productId == parent.id ||
                    variantChildrenOf(products, parent).any { it.id == line.productId }
            }.sumOf { it.quantity }.toInt(),
            onAddVariant = { child, qty ->
                viewModel.addToCart(child, qty)
                variantPickerProduct = null
            },
            onAddDefinition = { lineName, variantPrice, qty ->
                viewModel.addQuickItemToCart(name = lineName, price = variantPrice, quantity = qty)
                variantPickerProduct = null
            },
            onDismiss = { variantPickerProduct = null }
        )
    }

    if (showQuickSaleDialog) {
        QuickSaleDialog(
            prefillName = quickPrefillName,
            prefillBarcode = quickPrefillBarcode,
            onSell = { amount ->
                viewModel.addQuickSaleToCart(amount)
                quickPrefillName = ""
                quickPrefillBarcode = null
                showQuickSaleDialog = false
            },
            onAddItem = { name, price, qty, disc, savePermanent ->
                viewModel.addQuickItemToCart(name, price, qty, disc)
                if (savePermanent) {
                    viewModel.saveProduct(
                        id = 0,
                        name = name,
                        sellingPrice = price,
                        costPrice = 0.0,
                        barcode = quickPrefillBarcode.orEmpty(),
                        sku = "",
                        category = "Other",
                        unit = "Piece",
                        openingStock = 0.0,
                        lowStock = 0.0,
                        isTracked = false,
                        isFavourite = true,
                        subCategory = "",
                        variants = ""
                    )
                }
                quickPrefillName = ""
                quickPrefillBarcode = null
                showQuickSaleDialog = false
            },
            onDismiss = {
                quickPrefillName = ""
                quickPrefillBarcode = null
                showQuickSaleDialog = false
            }
        )
    }

    if (showCustomerPicker) {
        CustomerPickerDialog(
            customers = allCustomers,
            selected = selectedCustomer,
            onSelect = {
                viewModel.selectCustomer(it)
                showCustomerPicker = false
            },
            onAddNew = { name, phone ->
                viewModel.saveCustomer(0, name, phone, "", "", 0.0, "")
                showCustomerPicker = false
            },
            onDismiss = { showCustomerPicker = false }
        )
    }

    if (showDiscountDialog) {
        DiscountDialog(
            currentDiscount = billDiscount,
            subtotal = subtotal,
            onApply = {
                viewModel.setBillDiscount(it)
                showDiscountDialog = false
            },
            onDismiss = { showDiscountDialog = false }
        )
    }

    if (showBillNoteDialog) {
        BillNoteDialog(
            note = billNote,
            onSave = {
                viewModel.setBillNote(it)
                showBillNoteDialog = false
            },
            onDismiss = { showBillNoteDialog = false }
        )
    }

    if (showHoldDialog) {
        HoldSaleDialog(
            totalAmount = totalAmount,
            onHold = { label ->
                viewModel.holdCurrentSale(label)
                showHoldDialog = false
            },
            onDismiss = { showHoldDialog = false }
        )
    }

    if (showCheckoutSheet) {
        CheckoutSheet(
            totalAmount = totalAmount,
            customer = selectedCustomer,
            onAddCustomer = { name, phone ->
                viewModel.saveCustomer(0, name, phone, "", "", 0.0, "")
            },
            onComplete = { method, cashReceived, cardAmt, creditAmt ->
                viewModel.completeSale(method, cashReceived, cardAmt, creditAmt)
                showCheckoutSheet = false
            },
            onDismiss = { showCheckoutSheet = false }
        )
    }

    if (showSaleSuccessDialog && lastCompletedSale != null) {
        SaleCompleteDialog(
            sale = lastCompletedSale!!,
            items = lastCompletedItems,
            profile = profile,
            viewModel = viewModel,
            onDismiss = { viewModel.dismissSaleSuccess() }
        )
    }

    if (productForLowStockRestock != null) {
        LowStockRestockDialog(
            initialProduct = productForLowStockRestock!!,
            lowStockList = lowStockProducts,
            suppliers = suppliers,
            profile = profile,
            onReceiveStock = { prodId, qty, cost, supName ->
                viewModel.receiveStockDirect(prodId, qty, cost, supName)
            },
            onOpenBatchReorder = {
                productForLowStockRestock = null
                showBatchReorderDialog = true
            },
            onDismiss = { productForLowStockRestock = null }
        )
    }

    if (showBatchReorderDialog && lowStockProducts.isNotEmpty()) {
        BatchReorderDialog(
            lowStockList = lowStockProducts,
            suppliers = suppliers,
            profile = profile,
            onBulkReceiveStock = { items, supName ->
                viewModel.receiveBatchStockDirect(items, supName)
            },
            onDismiss = { showBatchReorderDialog = false }
        )
    }
}

/** A small icon guess per category chip, with a neutral fallback. */
private fun categoryIcon(category: String): ImageVector = when {
    category.equals(ALL_CATEGORY, ignoreCase = true) -> KadeIcons.Grid
    category.equals(FAVOURITES_CATEGORY, ignoreCase = true) -> KadeIcons.Star
    category.contains("drink", true) || category.contains("bever", true) -> Icons.Default.LocalCafe
    category.contains("food", true) || category.contains("rice", true) -> Icons.Default.Restaurant
    category.contains("electron", true) || category.contains("phone", true) -> Icons.Default.Smartphone
    category.contains("light", true) -> Icons.Default.Lightbulb
    category.contains("cable", true) -> Icons.Default.Cable
    category.contains("grocer", true) -> Icons.Default.LocalGroceryStore
    category.contains("cloth", true) -> Icons.Default.Checkroom
    category.contains("medicine", true) || category.contains("pharm", true) -> Icons.Default.Medication
    else -> Icons.Default.Category
}

/**
 * The search field from the design: a white pill with a leading magnifier and a
 * scan button on the right, sitting on the pale canvas.
 */
@Composable
private fun KadeSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onScan: () -> Unit,
    onCamera: () -> Unit,
    focusRequester: FocusRequester
) {
    val colors = LocalKadeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Sizes.field)
            .clip(Shapes.md)
            .background(colors.surface)
            .padding(start = Spacing.lg, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(KadeIcons.Search, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.sm))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .testTag("search_product_input"),
            textStyle = KadeText.rowTitle.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.brand),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = KadeText.rowTitle, color = colors.placeholder, maxLines = 1)
                    }
                    inner()
                }
            }
        )
        if (value.isNotEmpty()) {
            IconDisc(
                icon = KadeIcons.Close,
                contentDescription = "Clear search",
                size = 32.dp,
                tint = colors.textMuted,
                background = Color.Transparent,
                onClick = { onValueChange("") }
            )
        }
        IconDisc(
            icon = KadeIcons.Scan,
            contentDescription = "Scan a barcode",
            size = 40.dp,
            tint = colors.brand,
            background = Color.Transparent,
            onClick = onScan
        )
        IconDisc(
            icon = KadeIcons.Camera,
            contentDescription = "Scan with the camera",
            size = 40.dp,
            tint = colors.textSecondary,
            background = Color.Transparent,
            onClick = onCamera
        )
    }
}

/**
 * The product card from the design.
 *
 * A pale media tile holds the photo (or a drawn stand-in when the shop has none
 * yet), the favourite heart sits top-left, an overflow dots button top-right, and
 * a round blue add button overlaps the bottom-right of the media. Price and stock
 * read as the two facts that matter at a glance.
 */
@Composable
fun ProductGridCard(
    product: ProductEntity,
    cartQty: Double = 0.0,
    hasVariants: Boolean = false,
    onClick: () -> Unit,
    onFavourite: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalKadeColors.current
    val tile = tileColorFor(product.id)
    val inCart = cartQty > 0
    val outOfStock = product.isTracked && product.currentStock <= 0.0
    val lowStock = product.isTracked && !outOfStock &&
        product.currentStock <= product.lowStockThreshold

    KadeCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
            .then(if (outOfStock) Modifier.alpha(0.72f) else Modifier),
        onClick = onClick
    ) {
        Box(modifier = Modifier.padding(Spacing.sm)) {
            MediaTile(
                color = if (outOfStock) colors.surfaceVariant else tile,
                shape = Shapes.sm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Sizes.productMedia)
            ) {
                ProductImage(product = product, modifier = Modifier.fillMaxSize())
            }

            // Favourite heart, top-left.
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(Spacing.sm)
                    .size(30.dp)
                    .clip(Shapes.pill)
                    .background(Color.White.copy(alpha = 0.92f))
                    .clickable(onClick = onFavourite)
                    .testTag("favourite_${product.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (product.isFavourite) KadeIcons.Favourite else KadeIcons.FavouriteBorder,
                    contentDescription = if (product.isFavourite) "Remove from favourites" else "Add to favourites",
                    tint = if (product.isFavourite) colors.favourite else colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Overflow dots, top-right.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.sm)
                    .size(30.dp)
                    .clip(Shapes.pill)
                    .background(Color.White.copy(alpha = 0.92f))
                    .clickable(onClick = onMore),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    KadeIcons.MoreVert,
                    contentDescription = "More options",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            // The add button, overlapping the media's bottom-right corner.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 18.dp)
                    .size(42.dp)
                    .shadow(6.dp, Shapes.pill, ambientColor = colors.floatingShadow, spotColor = colors.floatingShadow)
                    .clip(Shapes.pill)
                    .background(if (inCart) colors.green else colors.brand)
                    .clickable(onClick = onClick)
                    .testTag("add_${product.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (inCart) {
                    Text(
                        cartQty.trimZeros(),
                        style = KadeText.button,
                        color = Color.White
                    )
                } else {
                    Icon(KadeIcons.Add, contentDescription = "Add to bill", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }

        Column(modifier = Modifier.padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.md)) {
            Text(
                product.name,
                style = KadeText.productName,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 1
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                CurrencyUtils.formatCompact(product.sellingPrice),
                style = KadeText.price,
                color = colors.brand,
                maxLines = 1
            )
            if (product.isTracked) {
                Spacer(Modifier.height(Spacing.sm))
                StatusPill(
                    text = "${product.currentStock.trimZeros()} ${product.unit}",
                    tone = when {
                        outOfStock -> PillTone.RED
                        lowStock -> PillTone.AMBER
                        else -> PillTone.GREEN
                    },
                    icon = KadeIcons.Inventory
                )
            } else if (hasVariants) {
                Spacer(Modifier.height(Spacing.sm))
                StatusPill(text = "Tap to choose", tone = PillTone.BLUE, icon = Icons.Default.CallSplit)
            }
        }
    }
}

/**
 * The product image. Uses the stored image when the shop has one; otherwise
 * draws the item's initial on the pale tile, which keeps the grid visually
 * complete before any image bundle is imported.
 */
@Composable
private fun ProductImage(product: ProductEntity, modifier: Modifier = Modifier) {
    val colors = LocalKadeColors.current
    if (product.imageUrl.isNotBlank()) {
        AsyncImage(
            model = File(product.imageUrl),
            contentDescription = product.name,
            contentScale = ContentScale.Fit,
            modifier = modifier.padding(Spacing.sm)
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = product.name.firstOrNull()?.uppercase() ?: "?",
                style = KadeText.priceLarge.copy(fontSize = 40.sp, lineHeight = 44.sp),
                color = colors.textPrimary.copy(alpha = 0.22f)
            )
        }
    }
}

/** Shown when the search or filter produced nothing. Offers the useful next step. */
@Composable
private fun NoProductsCard(
    query: String,
    hasAnyProducts: Boolean,
    onAdd: () -> Unit,
    onOpenItems: () -> Unit
) {
    val colors = LocalKadeColors.current
    KadeCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconDisc(
                icon = if (query.isBlank()) KadeIcons.Inventory else KadeIcons.Search,
                contentDescription = null,
                size = 56.dp
            )
            Spacer(Modifier.height(Spacing.md))
            Text(
                when {
                    query.isNotBlank() -> "Nothing found for \u201C$query\u201D"
                    !hasAnyProducts -> "No items yet"
                    else -> "Nothing in this category"
                },
                style = KadeText.rowTitle,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                if (hasAnyProducts) {
                    "Try another word, or add it as a new item."
                } else {
                    "Add your first item and it will appear here."
                },
                style = KadeText.caption,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(Spacing.lg))
            if (query.isNotBlank()) {
                KadePrimaryButton(
                    text = "Add \u201C$query\u201D as an item",
                    icon = KadeIcons.Add,
                    onClick = onAdd
                )
            } else {
                KadePrimaryButton(text = "Open items", icon = KadeIcons.Add, onClick = onOpenItems)
            }
        }
    }
}

/** A quiet strip that tells the owner bills are parked and can be resumed. */
@Composable
private fun ParkedBillsBanner(count: Int, onClick: () -> Unit) {
    val colors = LocalKadeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.md)
            .background(colors.blueBg)
            .clickable(onClick = onClick)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.PauseCircleFilled, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(Spacing.sm))
        Text(
            "$count ${if (count == 1) "bill is" else "bills are"} parked",
            style = KadeText.rowSubtitle,
            color = colors.blue,
            modifier = Modifier.weight(1f)
        )
        Icon(KadeIcons.ChevronRight, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
    }
}

/** Formats a stock quantity without a trailing ".0". */
private fun Double.trimZeros(): String =
    if (this % 1.0 == 0.0) this.toInt().toString() else String.format(Locale.US, "%.2f", this)

@Composable
fun ProductQuickCard(
    product: ProductEntity,
    cartQty: Double = 0.0,
    hasVariants: Boolean = false,
    onAdd: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (cartQty > 0) BrandSurface else LightSurface
        ),
        border = if (cartQty > 0) CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(StatusGreen)) else CardDefaults.outlinedCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAdd)
            .testTag("product_card_${product.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    color = TextPrimary
                )
                if (product.isVariant) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.Default.CallSplit,
                        contentDescription = "Variant",
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (cartQty > 0) StatusGreen else BrandSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add",
                        tint = if (cartQty > 0) Color.White else BrandOnPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (cartQty > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StatusGreenBg
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = StatusGreen,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${cartQty.toInt()} in cart",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusGreen
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    CurrencyUtils.formatLkr(product.sellingPrice),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = BrandPrimary
                )
                if (product.isTracked) {
                    val isLow = product.currentStock <= product.lowStockThreshold
                    Text(
                        "${product.currentStock.toInt()} ${product.unit}",
                        fontSize = 12.sp,
                        fontWeight = if (isLow) FontWeight.Bold else FontWeight.Normal,
                        color = if (isLow) StatusAmber else TextSecondary
                    )
                }
            }

            if (hasVariants) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = BrandSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.Default.CallSplit,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            "Tap to choose an option",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandPrimary
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Variant picker: a product with sizes/colours/portions opens before adding it.
// -------------------------------------------------------------------------------------
/**
 * The adaptive option picker.
 *
 * A shop sells the same thing in different shapes, and the number of shapes
 * differs per item, so the picker follows the item:
 *
 *  * no options at all — the grid adds the item straight to the bill;
 *  * one set (Regular/Full) — one row of choices, then add;
 *  * two sets (Keeri/Basmati, then Regular/Full) — choose the rice first, then
 *    the portion, and each choice shows what it costs and what is left.
 *
 * Every choice also carries its own count, because every combination is its own
 * stock line: Green can be sold out while Black still has five. Choices with
 * nothing left go grey but stay visible, so the owner can see the item exists.
 */
@Composable
fun VariantPickerDialog(
    parent: ProductEntity,
    children: List<ProductEntity>,
    addedCount: Int = 0,
    onAddVariant: (child: ProductEntity, qty: Double) -> Unit,
    onAddDefinition: (name: String, price: Double, qty: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val combos = remember(parent.variants, parent.sellingPrice) {
        VariantCatalog.buildCombinations(parent.variants, parent.sellingPrice)
    }
    val groups = remember(parent.variants) { VariantCatalog.parseGroups(parent.variants) }
    val levels = (combos.maxOfOrNull { it.labels.size } ?: 1).coerceAtLeast(1)

    var chosen by remember(parent.id, parent.variants) { mutableStateOf(emptyList<String>()) }
    var qty by remember(parent.id) { mutableStateOf(1.0) }

    /** How many of this exact combination are on the shelf, if we track it. */
    fun stockFor(combo: VariantCombination): Double? {
        if (!parent.isTracked) return null
        return VariantCatalog.findChild(children, parent.id, parent.name, combo)?.currentStock
    }

    fun matches(prefix: List<String>, combo: VariantCombination): Boolean =
        prefix.withIndex().all { (index, value) ->
            combo.labels.getOrNull(index)?.equals(value, ignoreCase = true) == true
        }

    /** The choices offered at [level], narrowed by what was already chosen. */
    fun optionsAt(level: Int, prefix: List<String>): List<String> =
        combos.filter { matches(prefix.take(level), it) }
            .mapNotNull { it.labels.getOrNull(level) }
            .distinct()

    /** What is left of one choice, adding up every size underneath it. */
    fun remainingFor(prefix: List<String>): Double? {
        if (!parent.isTracked) return null
        val matching = combos.filter { matches(prefix, it) }
        val known = matching.mapNotNull { stockFor(it) }
        // No saved stock lines yet: say nothing rather than showing a wrong 0.
        return if (known.isEmpty()) null else known.sum()
    }

    /** Cheapest and dearest price under one choice. */
    fun pricesFor(prefix: List<String>): List<Double> =
        combos.filter { matches(prefix, it) }.map { it.price }

    val complete = chosen.size >= levels || optionsAt(chosen.size, chosen).isEmpty()
    val selectedCombo = combos.firstOrNull { it.labels.size == chosen.size && matches(chosen, it) }
    val selectedStock = selectedCombo?.let { stockFor(it) }
    val soldOut = parent.isTracked && selectedStock != null && selectedStock <= 0.0

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            parent.name,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = TextPrimary
                        )
                        Text(
                            "Choose what you are selling",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    if (addedCount > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = StatusGreenBg) {
                            Text(
                                "$addedCount in bill",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (combos.isEmpty()) {
                    Text(
                        "This item has no options saved yet. Add them from the Items tab.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                // One block per level already reached. Tapping an earlier level
                // re-opens it and forgets the deeper choices, which is the only
                // way back that does not need a Back button.
                val shownLevels = if (complete) chosen.size else (chosen.size + 1)
                for (level in 0 until shownLevels.coerceAtMost(levels)) {
                    val levelName = groups.getOrNull(level)?.name ?: if (level == 0) "Option" else "Size"
                    val options = optionsAt(level, chosen)
                    if (options.isEmpty()) continue

                    Spacer(modifier = Modifier.height(if (level == 0) 0.dp else 14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            levelName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (chosen.size > level) {
                            Text(
                                "Change",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                modifier = Modifier.clickable { chosen = chosen.take(level) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    options.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { option ->
                                val prefix = chosen.take(level) + option
                                val prices = pricesFor(prefix)
                                val lowest = prices.minOrNull()
                                val highest = prices.maxOrNull()
                                val priceText = when {
                                    lowest == null || highest == null -> ""
                                    lowest == highest -> CurrencyUtils.formatLkr(lowest)
                                    else -> "${CurrencyUtils.formatLkr(lowest)} – ${CurrencyUtils.formatLkr(highest)}"
                                }
                                val remaining = remainingFor(prefix)
                                OptionTile(
                                    label = option,
                                    priceText = priceText,
                                    stockText = when {
                                        remaining == null -> ""
                                        remaining <= 0.0 -> "Out of stock"
                                        else -> "${remaining.toInt()} ${parent.unit} left"
                                    },
                                    selected = chosen.getOrNull(level) == option,
                                    // Greyed out, never hidden: the owner still
                                    // sees that the size exists.
                                    outOfStock = remaining != null && remaining <= 0.0,
                                    onClick = { chosen = prefix },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (complete && selectedCombo != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BrandSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${parent.name} · ${selectedCombo.displayName.replace("/", " · ")}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    when {
                                        selectedStock == null -> "Not counted"
                                        selectedStock <= 0.0 -> "None left"
                                        else -> "${selectedStock.toInt()} ${parent.unit} left"
                                    },
                                    fontSize = 12.sp,
                                    color = if (selectedStock != null && selectedStock <= 0.0) StatusRed else TextSecondary
                                )
                            }
                            Text(
                                CurrencyUtils.formatLkr(selectedCombo.price * qty),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = BrandPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LightSurfaceVariant,
                            border = CardDefaults.outlinedCardBorder()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { qty = (qty - 1).coerceAtLeast(1.0) }) {
                                    Icon(Icons.Default.Remove, contentDescription = "Less", tint = TextPrimary)
                                }
                                Text(
                                    "${qty.toInt()}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.width(24.dp),
                                    textAlign = TextAlign.Center
                                )
                                IconButton(onClick = { qty = (qty + 1).coerceAtMost(999.0) }) {
                                    Icon(Icons.Default.Add, contentDescription = "More", tint = TextPrimary)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val child = VariantCatalog.findChild(children, parent.id, parent.name, selectedCombo)
                                if (child != null) {
                                    onAddVariant(child, qty)
                                } else {
                                    onAddDefinition(
                                        "${parent.name} - ${selectedCombo.displayName}",
                                        selectedCombo.price,
                                        qty
                                    )
                                }
                            },
                            enabled = !soldOut,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                Icons.Default.AddShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (soldOut) "NOTHING LEFT" else "ADD TO BILL",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (!complete) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Choose one from each row to see the price.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Every option keeps its own count, so selling one never takes stock from another.",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun OptionTile(
    label: String,
    priceText: String,
    stockText: String,
    selected: Boolean,
    outOfStock: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = when {
        outOfStock -> LightSurfaceVariant
        selected -> BrandSurface
        else -> LightSurface
    }
    val border = if (selected) BrandPrimary else LightBorder
    val labelColor = if (outOfStock) TextMuted else TextPrimary
    val priceColor = if (outOfStock) TextMuted else BrandPrimary

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(width = if (selected) 2.dp else 1.dp, color = border),
        modifier = modifier.then(
            if (outOfStock) Modifier else Modifier.clickable(onClick = onClick)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Chosen",
                        tint = BrandPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (priceText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    priceText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = priceColor
                )
            }
            if (stockText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    stockText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (outOfStock) StatusRed else TextSecondary
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Today's Shift & Sales Overview Modal Dialog
// -------------------------------------------------------------------------------------
@Composable
fun TodayShiftOverviewDialog(
    todayDate: String,
    totalSales: Double,
    orderCount: Int,
    cashSales: Double,
    creditSales: Double,
    sales: List<SaleEntity>,
    onDismiss: () -> Unit
) {
    var showChart by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TODAY'S SALES OVERVIEW", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = TextPrimary)
                        Text(todayDate, fontSize = 12.sp, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Summary Metric Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandSurface),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Total Sales", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                            Text(
                                CurrencyUtils.formatLkr(totalSales),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = BrandPrimary
                            )
                            Text("$orderCount ${if (orderCount == 1) "bill" else "bills"}", fontSize = 12.sp, color = TextSecondary)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = LightSurfaceVariant),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Cash In", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                            Text(
                                CurrencyUtils.formatLkr(cashSales),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                            Text("Collected", fontSize = 12.sp, color = StatusGreen)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = LightSurfaceVariant),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Credit/Due", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                            Text(
                                CurrencyUtils.formatLkr(creditSales),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (creditSales > 0) StatusAmber else TextPrimary
                            )
                            Text("Receivable", fontSize = 12.sp, color = if (creditSales > 0) StatusAmber else TextMuted)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Toggle Visual Growth Chart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showChart = !showChart },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            if (showChart) Icons.Default.ExpandLess else Icons.Default.ShowChart,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (showChart) "Hide Revenue Chart" else "View Revenue Growth Trajectory",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandPrimary
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showChart,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(6.dp))
                        com.example.ui.components.SalesTrendsChart(
                            sales = sales,
                            title = "Daily & Weekly Trajectory"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("DONE", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Held / Parked Bills Picker Dialog
// -------------------------------------------------------------------------------------
@Composable
fun HeldSalesPickerDialog(
    heldSales: List<HeldSaleEntity>,
    onResume: (HeldSaleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PARKED / HELD BILLS", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = TextPrimary)
                        Text("${heldSales.size} parked cart(s) waiting", fontSize = 12.sp, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(heldSales.size) { idx ->
                        val held = heldSales[idx]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LightSurfaceVariant,
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onResume(held) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(held.label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                    Text(
                                        "Customer: ${held.customerName} • ${held.itemsCount} item(s)",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                    Text(
                                        CurrencyUtils.formatDateTime(held.timestamp),
                                        fontSize = 12.sp,
                                        color = TextMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        CurrencyUtils.formatLkr(held.totalAmount),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = BrandPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = BrandPrimary
                                    ) {
                                        Text(
                                            "RESUME",
                                            color = BrandOnPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun CartItemRow(
    item: CartItem,
    onQtyChange: (Double) -> Unit,
    onRemove: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = LightSurface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Tap anywhere on the line to change quantity, price or discount.
                .clickable { onEdit() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.isPriceChanged) {
                        // Show the old price struck through so the change is obvious.
                        Text(
                            CurrencyUtils.formatLkr(item.listPrice),
                            fontSize = 12.sp,
                            color = TextMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        CurrencyUtils.formatLkr(item.unitPrice) + if (item.discount > 0) " (-${CurrencyUtils.formatLkr(item.discount)})" else "",
                        fontSize = 12.sp,
                        fontWeight = if (item.isPriceChanged) FontWeight.Bold else FontWeight.Normal,
                        color = if (item.isPriceChanged) StatusAmber else TextSecondary
                    )
                }
                // The unit travels with the line so "3 Kg" never becomes "3".
                Text(
                    "${CurrencyUtils.trimQuantity(item.quantity)} ${item.unit}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
            }

            // Quantity stepper
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(LightSurfaceVariant)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                IconButton(
                    onClick = { onQtyChange(item.quantity - 1.0) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Minus", modifier = Modifier.size(16.dp))
                }

                Text(
                    text = "${item.quantity.toInt()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                IconButton(
                    onClick = { onQtyChange(item.quantity + 1.0) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Plus", modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                CurrencyUtils.formatLkr(item.lineTotal),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TextPrimary
            )
        }
    }
}

// -------------------------------------------------------------------------------------
// Barcode Entry Dialog (USB/Bluetooth keyboard scanner or manual entry)
// -------------------------------------------------------------------------------------
@Composable
fun BarcodeEntryDialog(
    onBarcodeEntered: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenCamera: () -> Unit
) {
    var barcode by remember { mutableStateOf("") }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }

    // Most shops use a cheap USB or Bluetooth scanner, which behaves exactly
    // like a keyboard and ends with Enter. Keeping this field focused means the
    // cashier can just scan, with no tapping at all.
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scan barcode", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Text(
                    "Scan with your barcode reader, type the number, or open the in-app camera.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                FilledTonalButton(
                    onClick = onOpenCamera,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open camera scanner", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = barcode,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isLetterOrDigit() }
                        barcode = cleaned
                    },
                    label = { Text("Barcode") },
                    leadingIcon = {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = BrandPrimary)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("barcode_input"),
                    textStyle = TextStyle(color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onDone = { if (barcode.isNotBlank()) onBarcodeEntered(barcode) }
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { if (barcode.isNotBlank()) onBarcodeEntered(barcode) },
                    enabled = barcode.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Find item", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// In-app camera barcode + QR scanner.
// -------------------------------------------------------------------------------------
@androidx.camera.core.ExperimentalGetImage
@Composable
fun CameraScannerDialog(
    onCodeScanned: (String) -> Unit,
    onUseManual: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    var found by remember { mutableStateOf(false) }

    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .build()
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { result -> granted = result }

    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.CAMERA)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scan barcode / QR", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Text(
                    "Point the camera at the product code. When it is found, the item goes straight onto the bill.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (!granted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusAmberBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Camera permission is needed to scan inside the app.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmber,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onUseManual,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Use keyboard", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { launcher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Allow camera", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                providerFuture.addListener({
                                    val provider = providerFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.setSurfaceProvider(previewView.surfaceProvider)
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also { analyzer ->
                                            analyzer.setAnalyzer(ContextCompat.getMainExecutor(ctx)) { imageProxy ->
                                                val mediaImage = imageProxy.image
                                                if (mediaImage != null) {
                                                    val input = InputImage.fromMediaImage(
                                                        mediaImage,
                                                        imageProxy.imageInfo.rotationDegrees
                                                    )
                                                    scanner.process(input)
                                                        .addOnSuccessListener { codes ->
                                                            if (!found && codes.isNotEmpty()) {
                                                                val raw = codes.first().rawValue.orEmpty()
                                                                if (raw.isNotBlank()) {
                                                                    found = true
                                                                    onCodeScanned(raw)
                                                                }
                                                            }
                                                        }
                                                        .addOnCompleteListener { imageProxy.close() }
                                                } else {
                                                    imageProxy.close()
                                                }
                                            }
                                        }
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "If the scan is slow, tap Use keyboard instead.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    TextButton(onClick = onUseManual, modifier = Modifier.fillMaxWidth()) {
                        Text("Use keyboard entry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Quick Item Dialog
// -------------------------------------------------------------------------------------

// -------------------------------------------------------------------------------------
// Quick Sale Dialog
// -------------------------------------------------------------------------------------
// Quick Add — one shortcut that does both the old Quick Item and Quick Sale.
// “Item” is for a named product/topup; “Total” is for a bulk amount with no
// item detail. Either way it reaches the same cart in one or two taps.
@Composable
fun QuickSaleDialog(
    prefillName: String = "",
    prefillBarcode: String? = null,
    onSell: (Double) -> Unit,
    onAddItem: (name: String, price: Double, qty: Double, discount: Double, savePermanent: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf("ITEM") }
    var name by remember { mutableStateOf(prefillName) }
    var priceText by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf(1.0) }
    var amountText by remember { mutableStateOf("") }
    var saveAsPermanent by remember { mutableStateOf(prefillBarcode != null || prefillName.isNotBlank()) }

    val price = priceText.toDoubleOrNull() ?: 0.0

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("QUICK ADD", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                if (prefillBarcode != null) {
                    Text(
                        "Barcode $prefillBarcode is not in your items yet. Add it here and it can be saved too.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                } else {
                    Text("For a busy sale — name an item or just take a total.", fontSize = 13.sp, color = TextSecondary)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickModeButton("ITEM", "Name it, price it", mode == "ITEM", { mode = "ITEM" }, Modifier.weight(1f))
                    QuickModeButton("TOTAL", "Just the amount", mode == "TOTAL", { mode = "TOTAL" }, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (mode == "ITEM") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Item name / description") },
                        placeholder = { Text("e.g. Custom cup of tea") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Medium),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (Rs.)") },
                        leadingIcon = { Text("Rs.", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp), color = Color.Black) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quantity", fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (qty > 1) qty -= 1.0 }) {
                                Icon(Icons.Default.Remove, contentDescription = null)
                            }
                            Text("${qty.toInt()}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            IconButton(onClick = { qty += 1.0 }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = saveAsPermanent, onCheckedChange = { saveAsPermanent = it })
                        Text(
                            "Also save to my items. ${name.ifBlank { "this item" }} can be categorised later.",
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { if (price > 0) onAddItem(name.ifBlank { "Quick Item" }, price, qty, 0.0, saveAsPermanent) },
                        enabled = price > 0 && name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("ADD TO BILL", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (Rs.)") },
                        placeholder = { Text("2,500") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("500", "1000", "2500", "5000").forEach { preset ->
                            OutlinedButton(
                                onClick = { amountText = preset },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(4.dp)
                            ) {
                                Text(preset, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val amount = amountText.toDoubleOrNull() ?: 0.0
                            if (amount > 0) onSell(amount)
                        },
                        enabled = amountText.toDoubleOrNull() != null,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("ADD TOTAL TO BILL", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickModeButton(
    label: String,
    sub: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BrandPrimary else LightSurfaceVariant,
        border = if (selected) null else CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) BrandOnPrimary else TextPrimary)
            Text(sub, fontSize = 12.sp, color = if (selected) BrandOnPrimary.copy(alpha = 0.8f) else TextSecondary)
        }
    }
}

// -------------------------------------------------------------------------------------
// Customer Picker Dialog
// -------------------------------------------------------------------------------------
@Composable
fun CustomerPickerDialog(
    customers: List<CustomerEntity>,
    selected: CustomerEntity?,
    onSelect: (CustomerEntity?) -> Unit,
    onAddNew: (name: String, phone: String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var isAddingNew by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }

    val filtered = remember(customers, search) {
        if (search.isBlank()) customers else customers.filter {
            it.name.contains(search, ignoreCase = true) || it.phone.contains(search)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.75f)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SELECT CUSTOMER", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                if (!isAddingNew) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search name or phone...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { onSelect(null) }) {
                            Text("Default (Walk-in)")
                        }
                        TextButton(onClick = { isAddingNew = true }) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ New Customer")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered.size) { idx ->
                            val c = filtered[idx]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected?.id == c.id) BrandSurface else LightSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().clickable { onSelect(c) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(c.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(c.phone, fontSize = 12.sp, color = TextSecondary)
                                    }
                                    if (c.creditBalance > 0) {
                                        Badge(containerColor = StatusAmberBg) {
                                            Text("Due: ${CurrencyUtils.formatLkr(c.creditBalance)}", color = StatusAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text("Add customer without losing active cart", fontSize = 12.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Customer Name") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Medium),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = { Text("Phone Number") },
                        placeholder = { Text("077 123 4567") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Medium),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (newName.isNotBlank()) onAddNew(newName, newPhone)
                        },
                        enabled = newName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save & Select Customer", fontWeight = FontWeight.Bold)
                    }

                    TextButton(
                        onClick = { isAddingNew = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Back to list")
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Discount Dialog
// -------------------------------------------------------------------------------------
@Composable
fun DiscountDialog(
    currentDiscount: Double,
    subtotal: Double,
    onApply: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var discountText by remember { mutableStateOf(if (currentDiscount > 0) currentDiscount.toString() else "") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("APPLY DISCOUNT", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Subtotal: ${CurrencyUtils.formatLkr(subtotal)}", fontSize = 13.sp, color = TextSecondary)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("Discount Amount (Rs.)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(50.0, 100.0, 200.0, 500.0).forEach { disc ->
                        OutlinedButton(
                            onClick = { discountText = disc.toInt().toString() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Text("Rs.${disc.toInt()}", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onApply(0.0) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Remove")
                    }
                    Button(
                        onClick = {
                            val disc = discountText.toDoubleOrNull() ?: 0.0
                            onApply(disc)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Bill note: a line that travels with the bill
// -------------------------------------------------------------------------------------
/**
 * A short note the shop writes on a bill.
 *
 * It carries the things a total cannot say — "deliver after five", a customer's
 * own reference, or which order this was for. It is stored with the sale and
 * comes back with it when the bill is looked up again, so it is worth showing
 * on the bill itself while the sale is still open.
 */
@Composable
private fun BillNoteDialog(
    note: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(note) { mutableStateOf(note) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Note on this bill",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Kept with this sale, so you can read it back later.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                AppTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = "Note",
                    placeholder = "e.g. Deliver after 5pm",
                    singleLine = false,
                    minLines = 3
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSave("") },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Remove", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { onSave(text.trim()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Save note", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Hold Sale Dialog
// -------------------------------------------------------------------------------------
@Composable
fun HoldSaleDialog(
    totalAmount: Double,
    onHold: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf("Customer ${(100..999).random()}") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("HOLD / PARK BILL", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Temporarily park this bill (${CurrencyUtils.formatLkr(totalAmount)}) to serve the next customer.", fontSize = 12.sp, color = TextSecondary)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Bill Identifier / Note") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { onHold(label) },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("HOLD BILL", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Checkout Sheet
// -------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheet(
    totalAmount: Double,
    customer: CustomerEntity?,
    onAddCustomer: (name: String, phone: String) -> Unit,
    onComplete: (paymentMethod: String, cashReceived: Double, cardAmount: Double, creditAmount: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMethod by remember { mutableStateOf("CASH") } // CASH, CARD, CREDIT, SPLIT, QR
    // True from the moment the owner confirms until the sheet is dismissed, so a
    // slow write cannot be started twice.
    var submitting by remember { mutableStateOf(false) }
    var cashReceivedText by remember { mutableStateOf(totalAmount.toInt().toString()) }
    var splitCashText by remember { mutableStateOf((totalAmount / 2).toInt().toString()) }
    var splitRemainingMethod by remember { mutableStateOf("CARD") } // CARD or CREDIT for the rest of a split
    var showAddCustomer by remember { mutableStateOf(false) }
    var newCustomerName by remember { mutableStateOf("") }
    var newCustomerPhone by remember { mutableStateOf("") }

    val cashReceived = cashReceivedText.toDoubleOrNull() ?: 0.0
    val change = (cashReceived - totalAmount).coerceAtLeast(0.0)
    val cashShort = selectedMethod == "CASH" && cashReceived > 0.0 && cashReceived < totalAmount - 0.001

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LightSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CHECKOUT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    CurrencyUtils.formatLkr(totalAmount),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = BrandPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Payment modes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentModeButton(
                    modifier = Modifier.weight(1f),
                    title = "CASH",
                    icon = Icons.Default.Payments,
                    isSelected = selectedMethod == "CASH",
                    onClick = { selectedMethod = "CASH" }
                )
                PaymentModeButton(
                    modifier = Modifier.weight(1f),
                    title = "CARD",
                    icon = Icons.Default.CreditCard,
                    isSelected = selectedMethod == "CARD",
                    onClick = { selectedMethod = "CARD" }
                )
                PaymentModeButton(
                    modifier = Modifier.weight(1f),
                    title = "CREDIT",
                    icon = Icons.Default.AccountBalanceWallet,
                    isSelected = selectedMethod == "CREDIT",
                    onClick = { selectedMethod = "CREDIT" }
                )
                PaymentModeButton(
                    modifier = Modifier.weight(1f),
                    title = "SPLIT",
                    icon = Icons.Default.CallSplit,
                    isSelected = selectedMethod == "SPLIT",
                    onClick = { selectedMethod = "SPLIT" }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedMethod) {
                "CASH" -> {
                    Text("Cash Received", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = cashReceivedText,
                        onValueChange = { cashReceivedText = it },
                        modifier = Modifier.fillMaxWidth().testTag("cash_received_input"),
                        leadingIcon = { Text("Rs.", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp), color = Color.Black) },
                        shape = RoundedCornerShape(12.dp),
                        textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(totalAmount.toInt(), 500, 1000, 2000, 5000).distinct().forEach { amt ->
                            OutlinedButton(
                                onClick = { cashReceivedText = amt.toString() },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(2.dp)
                            ) {
                                Text("Rs.$amt", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Change to Return:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                CurrencyUtils.formatLkr(change),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = BrandPrimary
                            )
                        }
                    }

                    if (cashShort) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusAmberBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    "Cash received is less than the bill.",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusAmber
                                )
                                Text(
                                    "The sale can't go through with less than ${CurrencyUtils.formatLkr(totalAmount)}. " +
                                        "Split the remaining ${CurrencyUtils.formatLkr(totalAmount - cashReceived)} on card or as credit instead.",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                                )
                                TextButton(
                                    onClick = {
                                        splitCashText = cashReceived.toInt().toString()
                                        splitRemainingMethod = "CARD"
                                        selectedMethod = "SPLIT"
                                    }
                                ) {
                                    Text("Split the rest on card", fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = {
                                        splitCashText = cashReceived.toInt().toString()
                                        splitRemainingMethod = "CREDIT"
                                        selectedMethod = "SPLIT"
                                    }
                                ) {
                                    Text("Split the rest as credit", fontWeight = FontWeight.Bold, color = StatusAmber)
                                }
                            }
                        }
                    }
                }
                "CARD" -> {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = LightSurfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CreditCard, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Swipe or Tap Card on POS Terminal", fontWeight = FontWeight.Bold)
                            Text("Full amount ${CurrencyUtils.formatLkr(totalAmount)} will be charged.", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
                "CREDIT" -> {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusAmberBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = StatusAmber)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (customer != null) "Customer: ${customer.name}" else "Choose a customer for credit",
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            if (customer != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Previous balance: ${CurrencyUtils.formatLkr(customer.creditBalance)}", fontSize = 12.sp)
                                Text("New balance: ${CurrencyUtils.formatLkr(customer.creditBalance + totalAmount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text("Please select a customer before saving a credit sale.", fontSize = 12.sp, color = StatusRed)
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = { showAddCustomer = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create customer now", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                "SPLIT" -> {
                    Text("Split payment", fontWeight = FontWeight.Bold)
                    Text(
                        "Enter what the customer is paying cash first. The rest can go on a card or straight into their credit book.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = splitCashText,
                        onValueChange = { splitCashText = it },
                        label = { Text("Cash Portion (Rs.)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    val splitCash = splitCashText.toDoubleOrNull() ?: 0.0
                    val remaining = (totalAmount - splitCash).coerceAtLeast(0.0)
                    if (remaining > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Rest of bill (${CurrencyUtils.formatLkr(remaining)}):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (splitRemainingMethod == "CARD") BrandPrimary else LightSurfaceVariant,
                                modifier = Modifier.weight(1f).clickable { splitRemainingMethod = "CARD" }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.CreditCard, contentDescription = null, tint = if (splitRemainingMethod == "CARD") BrandOnPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                                    Text("On card", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (splitRemainingMethod == "CARD") BrandOnPrimary else TextPrimary)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (splitRemainingMethod == "CREDIT") StatusAmber else LightSurfaceVariant,
                                modifier = Modifier.weight(1f).clickable { splitRemainingMethod = "CREDIT" }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = if (splitRemainingMethod == "CREDIT") Color.White else TextSecondary, modifier = Modifier.size(18.dp))
                                    Text("As credit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (splitRemainingMethod == "CREDIT") Color.White else TextPrimary)
                                }
                            }
                        }
                        if (splitRemainingMethod == "CREDIT") {
                            Spacer(modifier = Modifier.height(8.dp))
                            if (customer != null) {
                                Surface(shape = RoundedCornerShape(10.dp), color = StatusAmberBg, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        "Credit to ${customer.name} — new balance ${CurrencyUtils.formatLkr(customer.creditBalance + remaining)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusAmber,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                Text("Select or create a customer for the credit portion.", fontSize = 12.sp, color = StatusRed)
                                OutlinedButton(
                                    onClick = { showAddCustomer = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Create customer now", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Full bill is covered by cash — no remaining amount to split.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val splitCash = splitCashText.toDoubleOrNull() ?: 0.0
            val splitRemaining = (totalAmount - splitCash).coerceAtLeast(0.0)

            // The cash part of a split may cover the whole bill, so the old rule
            // that demanded it be strictly less than the total is gone.
            val splitIsValid = splitCash > 0.0 &&
                splitCash <= totalAmount + 0.001 &&
                (splitRemainingMethod == "CARD" || customer != null)

            val enableComplete = when (selectedMethod) {
                "CASH" -> cashReceived >= totalAmount - 0.001
                "CARD" -> totalAmount > 0.0
                // Credit needs a person. You can create one on the spot below.
                "CREDIT" -> customer != null
                "SPLIT" -> splitIsValid
                else -> false
            }

            com.example.ui.design.KadePrimaryButton(
                text = "Take payment  •  ${CurrencyUtils.formatLkr(totalAmount)}",
                icon = Icons.Default.CheckCircle,
                enabled = enableComplete,
                loading = submitting,
                fillWidth = true,
                modifier = Modifier.testTag("complete_sale_button"),
                onClick = {
                    // Guard against a double tap landing two sales. The button
                    // disables itself while the write is in flight, and the
                    // once-only flag stops a second onClick before recomposition.
                    if (!enableComplete || submitting) return@KadePrimaryButton
                    submitting = true
                    when (selectedMethod) {
                        "CASH" -> onComplete("CASH", cashReceived, 0.0, 0.0)
                        "CARD" -> onComplete("CARD", 0.0, totalAmount, 0.0)
                        "CREDIT" -> onComplete("CREDIT", 0.0, 0.0, totalAmount)
                        "SPLIT" -> {
                            if (splitRemainingMethod == "CREDIT") {
                                onComplete("SPLIT", splitCash, 0.0, splitRemaining)
                            } else {
                                onComplete("SPLIT", splitCash, splitRemaining, 0.0)
                            }
                        }
                    }
                }
            )

            if (selectedMethod == "CASH" && cashShort) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Enter the full amount before completing. The bill is ${CurrencyUtils.formatLkr(totalAmount)}.",
                    fontSize = 12.sp,
                    color = StatusRed,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showAddCustomer) {
        AlertDialog(
            onDismissRequest = { showAddCustomer = false },
            title = { Text("Create customer for credit", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newCustomerName,
                        onValueChange = { newCustomerName = it },
                        label = { Text("Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newCustomerPhone,
                        onValueChange = { newCustomerPhone = it },
                        label = { Text("Phone (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCustomerName.isNotBlank()) {
                            onAddCustomer(newCustomerName.trim(), newCustomerPhone.trim())
                            newCustomerName = ""
                            newCustomerPhone = ""
                            showAddCustomer = false
                        }
                    },
                    enabled = newCustomerName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                ) {
                    Text("Save & select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomer = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PaymentModeButton(
    modifier: Modifier = Modifier,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) BrandPrimary else LightSurfaceVariant,
        border = if (isSelected) null else CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) BrandOnPrimary else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) BrandOnPrimary else TextPrimary
            )
        }
    }
}

// -------------------------------------------------------------------------------------
// Sale Complete & Thermal Receipt Dialog
// -------------------------------------------------------------------------------------
@Composable
fun SaleCompleteDialog(
    sale: SaleEntity,
    items: List<SaleItemEntity>,
    profile: BusinessProfileEntity?,
    viewModel: PosViewModel,
    onDismiss: () -> Unit
) {
    var isPrinting by remember { mutableStateOf(false) }
    var printDone by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = LightSurface),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(StatusGreenBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(32.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("SALE COMPLETE", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = TextPrimary)
                    Text(
                        CurrencyUtils.formatLkr(sale.totalAmount),
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        color = BrandPrimary
                    )

                    if (sale.paymentMethod == "CASH" && sale.changeGiven > 0) {
                        Text(
                            "Change: ${CurrencyUtils.formatLkr(sale.changeGiven)}",
                            fontWeight = FontWeight.Bold,
                            color = StatusAmber,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Receipt preview. This is the *exact* text that goes to
                    // the thermal printer - same monospace grid, same columns,
                    // same quantity lines - so what the shopkeeper sees on
                    // screen is what comes out on paper.
                    val receiptText = remember(sale, items, profile) {
                        CurrencyUtils.buildReceiptText(
                            businessName = profile?.name.orEmpty(),
                            businessPhone = profile?.phone.orEmpty(),
                            businessAddress = profile?.address.orEmpty(),
                            invoiceNumber = sale.invoiceNumber,
                            timestamp = sale.timestamp,
                            cashierName = sale.cashierName,
                            customerName = sale.customerName,
                            items = items.map {
                                ReceiptItemData(
                                    name = it.productName,
                                    quantity = it.quantity,
                                    unitPrice = it.unitPrice,
                                    lineTotal = it.lineTotal,
                                    unit = it.unit
                                )
                            },
                            subtotal = sale.subtotal,
                            discount = sale.discountAmount,
                            total = sale.totalAmount,
                            paymentMethod = sale.paymentMethod,
                            cashReceived = sale.cashReceived,
                            change = sale.changeGiven,
                            footerMessage = profile?.receiptFooter.orEmpty(),
                            paperWidth = profile?.printerPaperWidth ?: "58mm",
                            design = profile?.receiptDesign() ?: ReceiptDesign()
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(4.dp),
                        colors = CardDefaults.cardColors(containerColor = ReceiptPaper),
                        border = CardDefaults.outlinedCardBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = receiptText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 13.sp,
                                color = ReceiptText,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Printing / Sharing Actions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                isPrinting = true
                                printDone = true
                                viewModel.printBillReceipt(sale, items)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (printDone) "Printed" else "Print Receipt")
                        }

                        OutlinedButton(
                            onClick = { /* Share simulated WhatsApp message */ },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share Bill")
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("new_sale_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("NEW SALE", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Edit a line in the bill: quantity, the price it is actually selling for, and
// any discount. Retail is not fixed-price — a regular haggles, a dented tin
// goes cheap, a bulk buyer gets a better rate. This is where that happens.
// -------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCartLineSheet(
    item: CartItem,
    canChangePrice: Boolean,
    canDiscount: Boolean,
    onQuantity: (Double) -> Unit,
    onPrice: (Double) -> Unit,
    onDiscount: (Double) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var qty by remember(item) { mutableStateOf(item.quantity) }
    var priceText by remember(item) { mutableStateOf(item.unitPrice.trimZeros()) }
    var discountText by remember(item) {
        mutableStateOf(if (item.discount > 0) item.discount.trimZeros() else "")
    }

    val price = priceText.toDoubleOrNull() ?: item.unitPrice
    val discount = discountText.toDoubleOrNull() ?: 0.0
    val lineTotal = ((price * qty) - discount).coerceAtLeast(0.0)
    val below = price < item.listPrice - 0.001
    val above = price > item.listPrice + 0.001

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LightSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(item.name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Text(
                "Normal price ${CurrencyUtils.formatLkr(item.listPrice)}",
                fontSize = 12.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
            )

            // Quantity
            Text("How many", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalIconButton(
                    onClick = { if (qty > 1) qty -= 1.0 },
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = LightSurfaceVariant)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Less", tint = TextPrimary)
                }
                Text(
                    qty.trimZeros(),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(min = 100.dp)
                        .testTag("edit_qty")
                )
                FilledTonalIconButton(
                    onClick = { qty += 1.0 },
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = BrandSurface)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "More", tint = BrandPrimary)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Price for this sale
            if (canChangePrice) {
                Text(
                    "Selling price for one",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                    leadingIcon = { Text("Rs.", fontWeight = FontWeight.Bold, color = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_price"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandPrimary)
                )

                if (below || above) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (below) StatusAmberBg else StatusGreenBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (below) {
                                "Selling ${CurrencyUtils.formatLkr(item.listPrice - price)} cheaper than normal"
                            } else {
                                "Selling ${CurrencyUtils.formatLkr(price - item.listPrice)} above normal"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (below) StatusAmber else StatusGreen,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { priceText = item.listPrice.trimZeros() }) {
                        Text("Normal price", fontSize = 12.sp)
                    }
                    listOf(5, 10).forEach { pct ->
                        TextButton(onClick = {
                            priceText = (item.listPrice * (100 - pct) / 100.0).trimZeros()
                        }) {
                            Text("-$pct%", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Line discount
            if (canDiscount) {
                Text("Take off an amount", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.filter { c -> c.isDigit() || c == '.' } },
                    placeholder = { Text("0") },
                    leadingIcon = { Text("Rs.", fontWeight = FontWeight.Bold, color = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandPrimary)
                )
                Spacer(modifier = Modifier.height(18.dp))
            }

            // Nothing this person may change? Say so plainly instead of showing
            // a sheet that only has a quantity stepper and no explanation.
            if (!canChangePrice && !canDiscount) {
                com.example.ui.components.HintCard(
                    text = "You can change how many, but not the price or discount. " +
                        "Ask the owner if a customer needs a better price."
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BrandSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Line total", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        CurrencyUtils.formatLkr(lineTotal),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    if (canChangePrice && kotlin.math.abs(price - item.unitPrice) > 0.001) {
                        onPrice(price)
                    }
                    if (qty != item.quantity) onQuantity(qty)
                    if (discount != item.discount) onDiscount(discount)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_cart_line")
            ) {
                Text("Save", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = { onRemove(); onDismiss() },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Remove from bill", color = StatusRed, fontSize = 13.sp)
            }
        }
    }
}

/** 12.0 -> "12", 12.50 -> "12.5". Nobody wants to read trailing zeroes. */
private fun Double.trimZeros(): String =
    if (this % 1.0 == 0.0) toLong().toString() else "%.2f".format(this).trimEnd('0').trimEnd('.')
