package com.example.data.imagepack

import com.example.data.model.ProductCatalogPresets
import com.example.data.model.ProductEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

/**
 * A downloadable set of product photos for one shop type.
 *
 * ## Why a pack, and not photos in the APK
 *
 * The starter catalogue holds 50 products for each of 13 shop types: 650 items.
 * Shipping a photo for all of them would add megabytes to every install, and a
 * grocery in Kalmunai would carry the shoe shop's pictures for as long as the
 * app is installed. A pack is downloaded once, by the shop type that needs it,
 * and installed into app-private storage.
 *
 * ## The file format
 *
 * A pack is an ordinary ZIP, so an owner can build one with tools they already
 * have and support can inspect it without a special program.
 *
 * ```
 *   pack.json            manifest: shop type, version, photo list
 *   images/<SKU>.jpg     one photo per product, named by SKU
 * ```
 *
 * The manifest:
 *
 * ```json
 *   {
 *     "format": "kadepos-image-pack",
 *     "formatVersion": 1,
 *     "shopType": "ELECTRONICS",
 *     "name": "Electronics & Mobile",
 *     "version": "2026.11",
 *     "images": [
 *       { "sku": "ELE-001", "file": "images/ELE-001.jpg" },
 *       { "sku": "ELE-002", "file": "images/ELE-002.jpg", "product": "USB-C Cable" }
 *     ]
 *   }
 * ```
 *
 * Matching is by SKU, not by name: a SKU is a catalogue line's stable identity
 * and does not change when someone fixes a spelling. The optional product name
 * is only a fallback, for packs assembled by hand.
 *
 * ## What installing never does
 *
 * It never overwrites a photo the owner took themselves. Their photo is theirs;
 * a pack only fills blanks. That is why the installer reports how many photos
 * it skipped rather than quietly replacing them.
 */
object ImagePackFormat {
    const val MANIFEST_NAME = "pack.json"
    const val FORMAT_TAG = "kadepos-image-pack"

    /** Bumped only when the manifest shape changes incompatibly. */
    const val FORMAT_VERSION = 1

    /** Installed packs live app-private, so the Drive backup already copies them. */
    fun packsDir(filesDir: File): File =
        File(filesDir, "image_packs").apply { if (!exists()) mkdirs() }

    /** The folder holding the unpacked photos of one shop type. */
    fun packDir(filesDir: File, shopType: String): File {
        val safe = shopType.uppercase().replace(Regex("[^A-Z0-9_]"), "_")
        return File(packsDir(filesDir), safe)
    }

    /** True when this path is a photo the app installed, not one the owner took. */
    fun isPackPhoto(filesDir: File, path: String): Boolean {
        if (path.isBlank()) return false
        return path.startsWith(packsDir(filesDir).absolutePath + File.separator)
    }

    data class Entry(
        val sku: String,
        /** Path of the photo inside the zip. */
        val file: String,
        /** Optional product name, used only when no SKU matches. */
        val product: String = ""
    )

    data class Manifest(
        val shopType: String,
        val name: String,
        val version: String,
        val entries: List<Entry>,
        /** True when read from a file rather than built from installed photos. */
        val imported: Boolean
    )

    // ------------------------------------------------------------------
    // Writing
    // ------------------------------------------------------------------

    fun toJson(manifest: Manifest): String {
        val images = JSONArray()
        for (e in manifest.entries) {
            images.put(
                JSONObject()
                    .put("sku", e.sku)
                    .put("file", e.file)
                    .apply { if (e.product.isNotBlank()) put("product", e.product) }
            )
        }
        return JSONObject()
            .put("format", FORMAT_TAG)
            .put("formatVersion", FORMAT_VERSION)
            .put("shopType", manifest.shopType)
            .put("name", manifest.name)
            .put("version", manifest.version)
            .put("images", images)
            .toString(2)
    }

    // ------------------------------------------------------------------
    // Reading
    // ------------------------------------------------------------------

    /**
     * Reads a manifest from a pack file, or explains why it cannot be installed.
     *
     * The messages are written for the shopkeeper: they chose the file, and
     * "this pack is for Pharmacy, your shop is Electronics" is actionable in a
     * way that "shopType mismatch" is not.
     */
    fun readFromZip(source: File): Result<Manifest> = runCatching {
        require(source.exists()) { "That file is not there any more. Choose it again." }
        ZipFile(source).use { zip ->
            val entry = zip.getEntry(MANIFEST_NAME)
                ?: throw IllegalArgumentException(
                    "This is not an image pack: it has no pack.json inside."
                )
            zip.getInputStream(entry).bufferedReader().use { parse(it.readText()) }
        }
    }

    fun readFromStream(source: InputStream): Result<Manifest> = runCatching {
        source.bufferedReader().use { parse(it.readText()) }
    }

    private fun parse(text: String): Manifest {
        val root = JSONObject(text)
        require(root.optString("format", "") == FORMAT_TAG) {
            "This file is not a Kadepos image pack."
        }
        require(root.optInt("formatVersion", 0) in 1..FORMAT_VERSION) {
            "This pack was made by a newer version of the app. Update Kadepos to install it."
        }
        val shopType = root.optString("shopType", "").trim()
        require(shopType.isNotBlank()) { "The pack does not say which shop type it is for." }

        val array = root.optJSONArray("images") ?: JSONArray()
        val entries = ArrayList<Entry>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val sku = o.optString("sku", "").trim()
            val file = o.optString("file", "").trim()
            if (sku.isBlank() || file.isBlank()) continue
            entries += Entry(sku = sku, file = file, product = o.optString("product", "").trim())
        }
        require(entries.isNotEmpty()) { "This pack has no photos in it." }

        return Manifest(
            shopType = shopType.uppercase(),
            name = root.optString("name", shopType),
            version = root.optString("version", ""),
            entries = entries,
            imported = true
        )
    }

    /**
     * A manifest of the pack photos currently installed for this shop type.
     *
     * Lets one phone export what it has so a second phone can import it, which
     * is the practical way a shop with two counters stays consistent without
     * either phone needing internet.
     */
    fun buildManifest(
        filesDir: File,
        shopType: String,
        products: List<ProductEntity>,
        version: String = ""
    ): Manifest {
        val root = packsDir(filesDir).absolutePath + File.separator
        val entries = products
            .filter { it.imageUrl.startsWith(root) }
            .map { Entry(sku = it.sku, file = "images/" + File(it.imageUrl).name, product = it.name) }
        return Manifest(
            shopType = shopType.uppercase(),
            name = ProductCatalogPresets.displayNameFor(shopType),
            version = version,
            entries = entries,
            imported = false
        )
    }
}
