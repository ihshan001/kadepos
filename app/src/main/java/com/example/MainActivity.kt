package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSurface
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BusinessProfileEntity
import com.example.data.model.Permission
import com.example.ui.screens.auth.SignInScreen
import com.example.ui.screens.inventory.InventoryScreen
import com.example.ui.screens.more.MoreManagementHubScreen
import com.example.ui.screens.onboarding.OnboardingFlow
import com.example.ui.screens.products.ProductsScreen
import com.example.ui.screens.sales.SalesHistoryScreen
import com.example.ui.screens.sell.SellScreen
import com.example.ui.theme.KadeTheme
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Sizes
import com.example.ui.design.FloatingCartBar
import com.example.ui.design.KadeIcons
import com.example.ui.design.KadeNavBar
import com.example.ui.design.KadeNavItem
import com.example.ui.util.CurrencyUtils
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightSurface
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.KadeText
import com.example.ui.theme.Shapes
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.MoreDestination
import com.example.ui.viewmodel.PosTab
import com.example.ui.viewmodel.PosViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PosViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KadeTheme {
                ArroPosApp(viewModel = viewModel)
            }
        }
    }
}

/**
 * One bottom bar entry. Which of these appear depends on the answers given
 * during setup and on what the signed-in person is allowed to do — a tiny shop
 * sees three tabs, a full retail business sees five.
 */
private data class NavEntry(
    val tab: PosTab?,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    /** The centre Scan action: raises out of the bar and does not switch tabs. */
    val raised: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArroPosApp(viewModel: PosViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val billDiscount by viewModel.billDiscount.collectAsStateWithLifecycle()
    val billNote by viewModel.billNote.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val moreDestination by viewModel.moreDestination.collectAsStateWithLifecycle()
    val onboardingStep by viewModel.onboardingStep.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val messageImportant by viewModel.messageImportant.collectAsStateWithLifecycle()
    val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val staffList by viewModel.staffList.collectAsStateWithLifecycle()
    val requiresSignIn by viewModel.requiresSignIn.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()

    // ---- Setup wizard ----------------------------------------------------
    val needsSetup = profile != null && profile?.isConfigured == false
    val activeStep = when {
        onboardingStep > 0 -> onboardingStep
        needsSetup -> 1
        else -> 0
    }

    if (profile == null) {
        // First composition before the profile row exists; nothing to show yet.
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    if (activeStep > 0) {
        OnboardingFlow(
            profile = profile ?: BusinessProfileEntity(),
            currentStep = activeStep,
            onStepChange = { viewModel.setOnboardingStep(it) },
            onFinish = { updatedProfile, draft ->
                viewModel.finishSetup(
                    profileToSave = updatedProfile,
                    shopTypeKey = draft.shopTypeKey,
                    loadStarterItems = draft.loadStarterItems,
                    ownerName = draft.ownerName.trim(),
                    ownerPin = draft.ownerPin
                )
            },
            onOpenPrinterSetup = {
                viewModel.selectTab(PosTab.MORE)
                viewModel.navigateMore(MoreDestination.PRINTER)
            }
        )
        return
    }

    // ---- PIN gate --------------------------------------------------------
    if (requiresSignIn) {
        SignInScreen(
            shopName = profile?.name.orEmpty(),
            staff = staffList,
            onSubmitPin = { viewModel.signInWithPin(it) }
        )
        return
    }

    // ---- Adaptive bottom navigation --------------------------------------
    val navEntries = buildList {
        add(NavEntry(PosTab.SELL, "POS", KadeIcons.Pos))

        if (permissions.can(Permission.VIEW_SALES_HISTORY)) {
            add(NavEntry(PosTab.SALES, "Orders", KadeIcons.Orders))
        }

        // Scanning is the fastest way to serve someone, so it gets the centre
        // slot and the only raised button in the app. It is not a tab: it opens
        // the scanner in place and stays where the owner is.
        add(NavEntry(null, "Scan", KadeIcons.Scan, raised = true))

        val canSeeItems = permissions.can(Permission.MANAGE_PRODUCTS)
        val canSeeStock = profile?.trackStock == true &&
            permissions.can(Permission.MANAGE_INVENTORY)

        // Items and Stock are two views of the same catalogue. A shop that only
        // bills does not need either, so the slot is reused rather than wasted.
        when {
            canSeeStock -> add(
                NavEntry(
                    PosTab.INVENTORY,
                    "Inventory",
                    KadeIcons.Inventory,
                    badgeCount = lowStockProducts.size
                )
            )
            canSeeItems -> add(NavEntry(PosTab.PRODUCTS, "Items", KadeIcons.Items))
        }

        add(NavEntry(PosTab.MORE, "More", KadeIcons.More))
    }

    // If the current tab got hidden (e.g. a cashier signed in), fall back to Sell.
    LaunchedEffect(navEntries, selectedTab) {
        if (navEntries.none { it.tab != null && it.tab == selectedTab }) {
            viewModel.selectTab(PosTab.SELL)
        }
    }

    // The floating cart bar is shared by every tab, so it is owned here rather
    // than by the Sell screen. It only appears when there is something on the
    // bill, and it opens the cart sheet that SellScreen renders.
    val cartBar by viewModel.cartBar.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize().background(LocalKadeColors.current.background)) {
        when (selectedTab) {
            PosTab.SELL -> SellScreen(
                viewModel = viewModel,
                profile = profile,
                products = products,
                cart = cart,
                selectedCustomer = selectedCustomer,
                billDiscount = billDiscount,
                billNote = billNote,
                onOpenMore = {
                    viewModel.selectTab(PosTab.MORE)
                    viewModel.clearMoreDestination()
                }
            )

            PosTab.SALES -> SalesHistoryScreen(viewModel = viewModel)

            PosTab.PRODUCTS -> ProductsScreen(
                viewModel = viewModel,
                onSellItem = { product -> viewModel.openVariantPickerOnSellTab(product.id) }
            )

            PosTab.INVENTORY -> InventoryScreen(viewModel = viewModel)

            PosTab.MORE -> MoreManagementHubScreen(
                viewModel = viewModel,
                destination = moreDestination,
                onSelectDestination = { viewModel.navigateMore(it) },
                // Back one step, not all the way out: each sub-screen's own
                // arrow and the system back gesture both land here.
                onBackToHub = { viewModel.goBackInMore() }
            )
        }

        // ---- Floating cart bar --------------------------------------------
        if (selectedTab == PosTab.SELL && cartBar.visible) {
            FloatingCartBar(
                itemCount = cartBar.itemCount,
                totalText = CurrencyUtils.formatLkr(cartBar.total),
                actionLabel = "View cart",
                onClick = { viewModel.requestOpenCart?.invoke() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = Sizes.navBar + 8.dp)
            )
        }

        // ---- Navigation ----------------------------------------------------
        KadeNavBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            navEntries.forEach { entry ->
                if (entry.raised) {
                    KadeNavItem(
                        label = entry.label,
                        icon = entry.icon,
                        selected = false,
                        raised = true,
                        onClick = { viewModel.requestScan?.invoke() }
                    )
                } else {
                    // Only the raised entry has a null tab, and it never reaches
                    // this branch. Bind it to a local so the null-check is explicit
                    // rather than relying on a smart cast that will not happen on
                    // another class's property.
                    val tab = entry.tab ?: return@forEach
                    KadeNavItem(
                        label = entry.label,
                        icon = entry.icon,
                        selected = selectedTab == tab,
                        badgeCount = entry.badgeCount,
                        onClick = { viewModel.selectTab(tab) },
                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                    )
                }
            }
        }

        // ---- Transient messages -------------------------------------------
        // These sit above everything, including the navigation, so a warning is
        // never hidden behind the cart bar.
        Box(modifier = Modifier.fillMaxSize()) {
            // Warnings: a banner at the top that stays until it is read and
            // tapped away. Real problems deserve the interruption.
            AnimatedVisibility(
                visible = userMessage != null && messageImportant,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Surface(
                    shape = Shapes.chip,
                    color = StatusAmberBg,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.mdPlus)
                        .clickable { viewModel.clearMessage() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.mdMinus),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            userMessage.orEmpty(),
                            color = StatusAmber,
                            modifier = Modifier.weight(1f),
                            style = KadeText.captionStrong,
                        )
                        IconButton(
                            onClick = { viewModel.clearMessage() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = StatusAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Confirmations ("Added Biryani"): a small pill around the middle
            // of the screen that clears itself in about a second. It used to
            // sit at the very top, where nobody looks while tapping.
            AnimatedVisibility(
                visible = userMessage != null && !messageImportant,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = Shapes.panel,
                    color = BrandSurface,
                    shadowElevation = 6.dp,
                    modifier = Modifier.clickable { viewModel.clearMessage() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.mdMinus),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            userMessage.orEmpty(),
                            color = BrandPrimaryDark,
                            style = KadeText.rowSubtitleStrong,
                        )
                    }
                }
            }
        }
    }
}
