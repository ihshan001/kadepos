package com.example.ui.screens.images

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.imagepack.ImagePackFormat
import com.example.data.model.ProductCatalogPresets
import com.example.ui.design.KadeCard
import com.example.ui.design.KadeDivider
import com.example.ui.design.KadeIcons
import com.example.ui.design.KadePrimaryButton
import com.example.ui.design.KadeSecondaryButton
import com.example.ui.design.KadeSectionHeader
import com.example.ui.design.KadeTopBar
import com.example.ui.design.PageScreen
import com.example.ui.design.PillTone
import com.example.ui.design.StatusPill
import com.example.ui.theme.KadeText
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Screen
import com.example.ui.theme.Shapes
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.PosViewModel
import kotlinx.coroutines.launch

/**
 * Install, inspect and share the product photo pack for this shop type.
 *
 * The screen exists because a shopkeeper's first minute with Kadepos should not
 * be a grid of drawn placeholders. A pack fills fifty products at once; the
 * camera on the product screen fills one.
 *
 * Layout follows docs/DESIGN-SYSTEM.md: one PageScreen, one KadeTopBar, cards on
 * the canvas gutter, and the same primary and secondary buttons as everywhere
 * else.
 */
@Composable
fun ProductImagePackScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalKadeColors.current

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val progress by viewModel.imagePackProgress.collectAsStateWithLifecycle()
    val result by viewModel.imagePackResult.collectAsStateWithLifecycle()
    val error by viewModel.imagePackError.collectAsStateWithLifecycle()

    val shopType = profile?.shopTypeKey.orEmpty()
    val shopName = ProductCatalogPresets.displayNameFor(shopType)

    val filesDir = remember { context.filesDir }
    val withPhoto = remember(products) { products.count { it.imageUrl.isNotBlank() } }
    val fromPack = remember(products, filesDir) {
        products.count { ImagePackFormat.isPackPhoto(filesDir, it.imageUrl) }
    }

    // Choosing a pack only reads it. Installing is a second, deliberate tap, so
    // the wrong file can never rewrite the catalogue by accident.
    var pending by remember { mutableStateOf<PendingPack?>(null) }
    val pickPack = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val manifest = viewModel.inspectImagePack(uri) ?: return@launch
            pending = PendingPack(uri, manifest)
        }
    }

    val exportPack = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { destination ->
        if (destination == null) return@rememberLauncherForActivityResult
        scope.launch {
            val built = viewModel.exportImagePack() ?: return@launch
            runCatching {
                context.contentResolver.openOutputStream(destination)?.use { out ->
                    context.contentResolver.openInputStream(built)?.use { it.copyTo(out) }
                }
            }
        }
    }

    PageScreen(
        onBack = onBack,
        topBar = {
            KadeTopBar(
                title = "Product photos",
                subtitle = shopName,
                onBack = onBack
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Screen.gutter),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Spacer(Modifier.height(Spacing.sm))

            // ---- Where this shop stands ---------------------------------
            KadeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = "YOUR CATALOGUE",
                        style = KadeText.label,
                        color = colors.textMuted
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = "$withPhoto of ${products.size} products have a photo",
                        style = KadeText.rowTitle,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(Spacing.md))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        StatusPill(
                            text = "$withPhoto with photo",
                            tone = if (withPhoto > 0) PillTone.GREEN else PillTone.NEUTRAL
                        )
                        if (fromPack > 0) {
                            StatusPill(text = "$fromPack from a pack", tone = PillTone.BLUE)
                        }
                    }
                    if (products.isNotEmpty() && withPhoto == 0) {
                        Spacer(Modifier.height(Spacing.md))
                        Text(
                            text = "Installing a pack is the quickest way to fill them " +
                                "all at once. You can still change any photo later " +
                                "with the camera.",
                            style = KadeText.caption,
                            color = colors.textMuted
                        )
                    }
                }
            }

            // ---- 1. Install ---------------------------------------------
            KadeSectionHeader(title = "Install a photo pack")
            KadeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = "A pack is a file of photos for $shopName products. " +
                            "Download it once, then choose it here.",
                        style = KadeText.rowSubtitle,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(Spacing.md))

                    if (progress != null) {
                        val done = progress?.done ?: 0
                        val total = progress?.total ?: 0
                        Text(
                            text = if (total > 0) "Installing… $done of $total" else "Reading the pack…",
                            style = KadeText.caption,
                            color = colors.textMuted
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        // Between photos the work is not evenly spread, so the
                        // bar reports the count it actually has.
                        LinearProgressIndicator(
                            progress = { if (total > 0) done.toFloat() / total.toFloat() else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(Shapes.badge),
                            color = colors.brand,
                            trackColor = colors.brandSurface
                        )
                    } else {
                        KadePrimaryButton(
                            text = "Choose a pack file",
                            icon = KadeIcons.Add,
                            onClick = {
                                viewModel.clearImagePackMessage()
                                pending = null
                                pickPack.launch(arrayOf("application/zip"))
                            },
                            modifier = Modifier.testTag("choose_pack")
                        )
                    }
                }
            }

            // ---- 2. Confirm --------------------------------------------
            val chosen = pending
            if (chosen != null) {
                val manifest = chosen.manifest
                val wrongType = !manifest.shopType.equals(shopType, ignoreCase = true)
                KadeCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(manifest.name, style = KadeText.rowTitle, color = colors.textPrimary)
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = buildString {
                                append("${manifest.entries.size} photos")
                                if (manifest.version.isNotBlank()) {
                                    append(" · version ${manifest.version}")
                                }
                            },
                            style = KadeText.caption,
                            color = colors.textMuted
                        )
                        Spacer(Modifier.height(Spacing.md))

                        if (wrongType) {
                            StatusPill(text = "Wrong shop type", tone = PillTone.RED)
                            Spacer(Modifier.height(Spacing.sm))
                            Text(
                                text = "This pack is for ${manifest.name}, but your shop " +
                                    "is set up as $shopName. Its photos would not match " +
                                    "your items.",
                                style = KadeText.caption,
                                color = colors.textMuted
                            )
                        } else {
                            Text(
                                text = "Photos fill the items that have none. Photos you " +
                                    "took yourself are kept.",
                                style = KadeText.caption,
                                color = colors.textMuted
                            )
                            Spacer(Modifier.height(Spacing.md))
                            KadePrimaryButton(
                                text = "Install ${manifest.entries.size} photos",
                                onClick = {
                                    pending = null
                                    viewModel.installImagePack(chosen.uri)
                                },
                                modifier = Modifier.testTag("install_pack")
                            )
                        }
                    }
                }
            }

            // ---- Outcome ----------------------------------------------
            val outcome = result
            if (outcome != null) {
                KadeCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        StatusPill(text = "Installed", tone = PillTone.GREEN)
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            text = "${outcome.assigned} products now have a photo",
                            style = KadeText.rowTitle,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            text = buildString {
                                if (outcome.kept > 0) append("${outcome.kept} kept your own photo. ")
                                if (outcome.missing > 0) append("${outcome.missing} are not in this catalogue. ")
                                if (outcome.unusable > 0) append("${outcome.unusable} could not be read.")
                            }.trim().ifBlank { "Nothing was skipped." },
                            style = KadeText.caption,
                            color = colors.textMuted
                        )
                    }
                }
            }

            val problem = error
            if (problem != null) {
                KadeCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        StatusPill(text = "Could not install", tone = PillTone.RED)
                        Spacer(Modifier.height(Spacing.sm))
                        Text(problem, style = KadeText.rowSubtitle, color = colors.textPrimary)
                    }
                }
            }

            // ---- 3. Share to a second phone ----------------------------
            KadeSectionHeader(title = "Copy to another phone")
            KadeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = "Save the photos on this phone as a pack file, then open " +
                            "it on the other phone. No internet needed.",
                        style = KadeText.rowSubtitle,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(Spacing.md))
                    KadeSecondaryButton(
                        text = if (fromPack > 0) "Save pack file" else "No pack photos yet",
                        onClick = {
                            exportPack.launch("kadepos_${shopType.lowercase()}_photos.zip")
                        },
                        enabled = fromPack > 0,
                        modifier = Modifier.testTag("export_pack")
                    )
                }
            }

            // ---- Honest footnote --------------------------------------
            KadeDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KadeIcons.Check,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    text = "Packs are matched by item code, so your own products are " +
                        "never given the wrong picture.",
                    style = KadeText.caption,
                    color = colors.textMuted
                )
            }
            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

/** A chosen pack file and what is inside it, kept together until it is installed. */
private data class PendingPack(
    val uri: android.net.Uri,
    val manifest: ImagePackFormat.Manifest
)
