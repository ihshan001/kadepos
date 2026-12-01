package com.example.data.imagepack

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.db.PosDao
import com.example.data.model.AuditLogEntity
import com.example.data.model.ProductEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/**
 * Installs an image pack onto this device.
 *
 * The three things that make this safe, and why each one is here:
 *
 *  **It never trusts a name inside the zip.** A zip entry called
 *  `../../databases/pos.db` would otherwise write outside the pack folder and
 *  corrupt the shop's data. Every entry is reduced to its file name and written
 *  only inside the pack's own directory.
 *
 *  **It downsamples while reading, never after.** A 12 MP phone photo decodes to
 *  about 48 MB in memory. Decoding it whole and then scaling has killed real
 *  apps on real shelves. Bounds are read first, then the bitmap is decoded at a
 *  sample size, capped at [MAX_EDGE_PX].
 *
 *  **It fills blanks, it does not overwrite.** A photo the owner took is never
 *  replaced by a pack photo. The install reports what it skipped so the screen
 *  can say so.
 */
class ImagePackInstaller(
    private val context: Context,
    private val dao: PosDao
) {

    /**
     * What happened, in the terms the screen needs to show.
     *
     * @param assigned photos that filled an empty product
     * @param kept photos skipped because the owner had already set one
     * @param missing manifest entries with no matching product on this phone
     * @param unusable entries whose image would not decode
     */
    /** Progress for a long install: photos done out of photos in the pack. */
    data class Progress(val done: Int, val total: Int)

    data class Result(
        val assigned: Int,
        val kept: Int,
        val missing: Int,
        val unusable: Int,
        val shopType: String,
        val packName: String
    ) {
        val total: Int get() = assigned + kept + missing + unusable
    }

    /**
     * Reads the manifest out of a chosen file without touching anything.
     *
     * Separate from [install] so the screen can show *what* will be installed
     * and refuse a pack for the wrong shop type before writing a single byte.
     */
    suspend fun inspect(uri: Uri): kotlin.Result<ImagePackFormat.Manifest> = withContext(Dispatchers.IO) {
        val copied = copyToCache(uri) ?: return@withContext kotlin.Result.failure(
            IllegalArgumentException("That file could not be opened. Choose it again.")
        )
        try {
            ImagePackFormat.readFromZip(copied)
        } finally {
            copied.delete()
        }
    }

    /**
     * Copies the pack into private storage and points every matching product at
     * its photo.
     *
     * @param expectedShopType the active shop type. A pack for another type is
     *   refused outright: installing pharmacy photos onto a grocery catalogue
     *   would be worse than having none.
     */
    suspend fun install(
        uri: Uri,
        expectedShopType: String,
        onProgress: (Progress) -> Unit = {}
    ): kotlin.Result<Result> = withContext(Dispatchers.IO) {
        val cached = copyToCache(uri) ?: return@withContext kotlin.Result.failure(
            IllegalArgumentException("That file could not be opened. Choose it again.")
        )
        try {
            val manifest = ImagePackFormat.readFromZip(cached).getOrElse {
                return@withContext kotlin.Result.failure(it)
            }
            if (!manifest.shopType.equals(expectedShopType, ignoreCase = true)) {
                return@withContext kotlin.Result.failure(
                    IllegalArgumentException(
                        "That pack is for ${manifest.name}. " +
                            "Your shop is set up as ${com.example.data.model.ProductCatalogPresets.displayNameFor(expectedShopType)}."
                    )
                )
            }
            installFromZip(cached, manifest, expectedShopType, onProgress)
        } finally {
            cached.delete()
        }
    }

    private suspend fun installFromZip(
        zipFile: File,
        manifest: ImagePackFormat.Manifest,
        shopType: String,
        onProgress: (Progress) -> Unit
    ): kotlin.Result<Result> {
        val filesDir = context.filesDir
        val destDir = ImagePackFormat.packDir(filesDir, shopType)
        if (!destDir.exists()) destDir.mkdirs()

        // Snapshot the catalogue once. Reading it inside the loop would be a
        // query per photo, which is exactly the N+1 this codebase avoids.
        val products = dao.getAllProductsSync()
            .filter { it.shopType.equals(shopType, ignoreCase = true) && !it.isVariant }
        val bySku = products.associateBy { it.sku.trim().uppercase() }
        val byName = products.associateBy { it.name.trim().lowercase() }

        var assigned = 0
        var kept = 0
        var missing = 0
        var unusable = 0
        val updates = ArrayList<ProductEntity>()

        ZipFile(zipFile).use { zip ->
            val total = manifest.entries.size
            manifest.entries.forEachIndexed { index, entry ->
                onProgress(Progress(index + 1, total))

                val product = bySku[entry.sku.trim().uppercase()]
                    ?: byName[entry.product.trim().lowercase()]
                if (product == null) {
                    missing++
                    return@forEachIndexed
                }
                if (product.imageUrl.isNotBlank()) {
                    // The owner's own photo wins. Always.
                    kept++
                    return@forEachIndexed
                }

                // Reduce to a bare file name: a crafted entry must not escape.
                val safeName = File(entry.file).name
                val zipEntry = zip.getEntry(entry.file) ?: zip.getEntry(safeName)
                if (zipEntry == null || zipEntry.isDirectory) {
                    unusable++
                    return@forEachIndexed
                }

                val target = File(destDir, "${product.id}_$safeName")
                val wrote = zip.getInputStream(zipEntry).use { input ->
                    decodeDownsampled(input, target)
                }
                if (!wrote) {
                    unusable++
                    return@forEachIndexed
                }

                updates += product.copy(imageUrl = target.absolutePath, updatedAt = System.currentTimeMillis())
                assigned++
            }
        }

        if (updates.isNotEmpty()) {
            dao.updateProducts(updates)
            dao.insertAuditLog(
                AuditLogEntity(
                    action = "IMAGE_PACK",
                    description = "Installed $assigned photo(s) from ${manifest.name}, " +
                        "$kept kept, $missing not in this catalogue",
                    reference = manifest.shopType,
                    staffName = "System"
                )
            )
        }

        return kotlin.Result.success(
            Result(
                assigned = assigned,
                kept = kept,
                missing = missing,
                unusable = unusable,
                shopType = shopType.uppercase(),
                packName = manifest.name
            )
        )
    }

    // ------------------------------------------------------------------
    // Storage
    // ------------------------------------------------------------------

    /**
     * Decodes at a sample size and writes a JPEG to [target].
     *
     * Returns false when the bytes are not an image this device can read, so the
     * caller can count it instead of pointing a product at a broken file.
     */
    private fun decodeDownsampled(input: java.io.InputStream, target: File): Boolean {
        // The stream cannot be rewound, so it is read into a byte array once.
        // Photos in a pack are already small; the cap stops a malicious pack
        // from exhausting memory.
        //
        // Read by hand rather than with readNBytes(): that is Java 9, which only
        // reached Android in API 33, and this app supports API 24. Calling it
        // here would be a NoSuchMethodError on most phones still in use.
        val bytes = readAtMost(input, MAX_ENTRY_BYTES)
        if (bytes.isEmpty()) return false

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_EDGE_PX &&
            bounds.outHeight / (sample * 2) >= MAX_EDGE_PX
        ) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return false
        return try {
            target.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            true
        } finally {
            bitmap.recycle()
        }
    }

    /** Reads up to [limit] bytes, or everything if the stream ends first. */
    private fun readAtMost(input: java.io.InputStream, limit: Int): ByteArray {
        val buffer = java.io.ByteArrayOutputStream(minOf(limit, 64 * 1024))
        val chunk = ByteArray(16 * 1024)
        var total = 0
        while (total < limit) {
            val read = input.read(chunk, 0, minOf(chunk.size, limit - total))
            if (read <= 0) break
            buffer.write(chunk, 0, read)
            total += read
        }
        return buffer.toByteArray()
    }

    /** Copies a content URI into the cache so a ZipFile can be opened on it. */
    private fun copyToCache(uri: Uri): File? = runCatching {
        val dest = File(context.cacheDir, "image_pack_${System.currentTimeMillis()}.zip")
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Could not open the chosen file" }
            dest.outputStream().use { out -> input.copyTo(out) }
        }
        dest
    }.getOrNull()

    companion object {
        /** Longest edge kept after downsampling. Enough for a 3x grid tile. */
        const val MAX_EDGE_PX = 720
        const val JPEG_QUALITY = 82

        /** A single photo larger than this is not a product photo. */
        const val MAX_ENTRY_BYTES = 8 * 1024 * 1024
    }
}
