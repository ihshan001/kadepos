package com.example.ui.design

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.KadeText
import com.example.ui.theme.LocalKadeColors
import com.example.ui.theme.Shapes
import com.example.ui.theme.Sizes
import com.example.ui.theme.Spacing
import com.example.ui.design.pressable
import java.io.File

/**
 * Choose a photo for a product: take one with the camera, or pick one from the
 * gallery.
 *
 * Why it copies the file instead of keeping the content URI:
 *
 *  - A gallery URI is a *permission grant*, not a permanent path. It can expire
 *    when the app restarts or the owner clears the gallery app's data. A product
 *    photo has to survive for years.
 *  - App-private storage needs no permission and is invisible to other apps, so
 *    a photo cannot be deleted from under a product by clearing a gallery.
 *
 * Photos are NOT included in the Drive backup: CloudBackupManager zips the
 * database only, and there is no restore path yet. That is a known gap, tracked
 * in docs/SYSTEM-ANALYSIS.md — do not assume a restored phone has its photos.

 * The result is an absolute path in `ProductEntity.imageUrl`. An empty string
 * means "no photo", and the card falls back to a drawn placeholder, so the grid
 * always looks complete.
 */
@Composable
fun ProductImagePicker(
    currentPath: String,
    onPicked: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Palette wash drawn behind the image so a transparent PNG still reads. */
    tileColor: androidx.compose.ui.graphics.Color = LocalKadeColors.current.surfaceVariant
) {
    val context = LocalContext.current
    val colors = LocalKadeColors.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = copyIntoAppStorage(context, uri)
            if (saved != null) onPicked(saved)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val saved = saveBitmap(context, bitmap)
            if (saved != null) onPicked(saved)
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(Shapes.card)
                .background(tileColor)
                .border(1.dp, colors.border, Shapes.card),
            contentAlignment = Alignment.Center
        ) {
            if (currentPath.isNotBlank() && File(currentPath).exists()) {
                AsyncImage(
                    model = File(currentPath),
                    contentDescription = "Product photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.md)
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconDisc(icon = KadeIcons.Gallery, contentDescription = null, size = 52.dp)
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        "No photo yet",
                        style = KadeText.rowSubtitle,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "A photo helps you find the item fast",
                        style = KadeText.caption,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            PhotoSourceButton(
                label = "Camera",
                icon = KadeIcons.Camera,
                modifier = Modifier.weight(1f),
                onClick = { cameraLauncher.launch(null) }
            )
            PhotoSourceButton(
                label = "Gallery",
                icon = KadeIcons.Gallery,
                modifier = Modifier.weight(1f),
                onClick = { galleryLauncher.launch("image/*") }
            )
            if (currentPath.isNotBlank()) {
                PhotoSourceButton(
                    label = "Remove",
                    icon = KadeIcons.Close,
                    destructive = true,
                    modifier = Modifier.weight(1f),
                    onClick = { onPicked("") }
                )
            }
        }
    }
}

@Composable
private fun PhotoSourceButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false
) {
    val colors = LocalKadeColors.current
    val tint = if (destructive) colors.red else colors.brand
    Row(
        modifier = modifier
            .height(Sizes.buttonSmall)
            .clip(Shapes.pill)
            .background(colors.surface)
            .border(1.dp, colors.border, Shapes.pill)
            .pressable(onClick = onClick)
            .padding(horizontal = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(Spacing.xs))
        Text(label, style = KadeText.rowSubtitle, color = tint, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------
// Storage helpers
// ---------------------------------------------------------------------------

/** The folder every product photo is copied into: app-private, backed up. */
private fun productPhotoDir(context: Context): File =
    File(context.filesDir, "product_images").apply { if (!exists()) mkdirs() }

/** Copies a picked gallery image into private storage. Returns the new path. */
private fun copyIntoAppStorage(context: Context, uri: Uri): String? = runCatching {
    val dest = File(productPhotoDir(context), "item_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "Could not open the chosen image" }
        dest.outputStream().use { output -> input.copyTo(output) }
    }
    dest.absolutePath
}.getOrNull()

/** Writes a camera thumbnail to private storage. Returns the new path. */
private fun saveBitmap(context: Context, bitmap: android.graphics.Bitmap): String? = runCatching {
    val dest = File(productPhotoDir(context), "item_${System.currentTimeMillis()}.jpg")
    dest.outputStream().use { output ->
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, output)
    }
    dest.absolutePath
}.getOrNull()
