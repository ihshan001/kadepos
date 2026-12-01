package com.example

import com.example.data.imagepack.ImagePackFormat
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * The pack manifest is the contract between whoever builds photos and the phone
 * that installs them. These tests hold that contract still: the reader accepts
 * exactly the shape the builder writes, and refuses everything else with a
 * message a shopkeeper can act on.
 *
 * Runs under Robolectric because the manifest is read with org.json, which is
 * part of the Android framework: a plain JVM test would get the stubbed
 * version and every assertion would fail with "not mocked".
 */
@RunWith(RobolectricTestRunner::class)
class ImagePackFormatTest {

    private fun manifestJson(
        format: String = ImagePackFormat.FORMAT_TAG,
        version: Int = ImagePackFormat.FORMAT_VERSION,
        shopType: String = "ELECTRONICS",
        images: String = """[{"sku":"ELE-001","file":"images/ELE-001.jpg"}]"""
    ) = """
        {
          "format": "$format",
          "formatVersion": $version,
          "shopType": "$shopType",
          "name": "Electronics & Mobile",
          "version": "2026.11",
          "images": $images
        }
    """.trimIndent()

    private fun read(json: String) =
        ImagePackFormat.readFromStream(ByteArrayInputStream(json.toByteArray()))

    /** The message a shopkeeper would see, or a clear failure if none was given. */
    private fun messageOf(json: String): String =
        read(json).exceptionOrNull()?.message
            ?: throw AssertionError("expected this pack to be refused, but it was accepted")

    @Test
    fun `reads the manifest the builder writes`() {
        val manifest = read(manifestJson()).getOrThrow()
        assertEquals("ELECTRONICS", manifest.shopType)
        assertEquals("2026.11", manifest.version)
        assertEquals(1, manifest.entries.size)
        assertEquals("ELE-001", manifest.entries.first().sku)
        assertTrue(manifest.imported)
    }

    @Test
    fun `round trips through toJson`() {
        val original = ImagePackFormat.Manifest(
            shopType = "PHARMACY",
            name = "Pharmacy & Healthcare",
            version = "3",
            entries = listOf(
                ImagePackFormat.Entry("PHA-001", "images/PHA-001.jpg", "Paracetamol 500mg"),
                ImagePackFormat.Entry("PHA-002", "images/PHA-002.jpg")
            ),
            imported = false
        )
        val again = read(ImagePackFormat.toJson(original)).getOrThrow()
        assertEquals(original.shopType, again.shopType)
        assertEquals(original.version, again.version)
        assertEquals(original.entries, again.entries)
    }

    @Test
    fun `refuses a file that is not a pack`() {
        assertTrue(messageOf("""{"hello":"world"}""").contains("not a Kadepos image pack"))
    }

    @Test
    fun `refuses a pack from a newer app version`() {
        assertTrue(messageOf(manifestJson(version = 99)).contains("Update Kadepos"))
    }

    @Test
    fun `refuses a pack that names no shop type`() {
        assertTrue(messageOf(manifestJson(shopType = " ")).contains("shop type"))
    }

    @Test
    fun `refuses a pack with no photos`() {
        assertTrue(messageOf(manifestJson(images = "[]")).contains("no photos"))
    }

    @Test
    fun `skips entries that are missing a sku or a file`() {
        val json = manifestJson(
            images = """[
                {"sku":"ELE-001","file":"images/ELE-001.jpg"},
                {"sku":"","file":"images/x.jpg"},
                {"sku":"ELE-003","file":""}
            ]"""
        )
        val manifest = read(json).getOrThrow()
        assertEquals(1, manifest.entries.size)
    }

    @Test
    fun `reads a manifest out of a zip`() {
        val zip = ByteArrayOutputStream()
        ZipOutputStream(zip).use { out ->
            out.putNextEntry(ZipEntry(ImagePackFormat.MANIFEST_NAME))
            out.write(manifestJson().toByteArray())
            out.closeEntry()
        }
        val file = File.createTempFile("pack", ".zip").apply {
            writeBytes(zip.toByteArray())
            deleteOnExit()
        }
        val manifest = ImagePackFormat.readFromZip(file).getOrThrow()
        assertEquals("ELECTRONICS", manifest.shopType)
    }

    @Test
    fun `a zip with no manifest is not a pack`() {
        val zip = ByteArrayOutputStream()
        ZipOutputStream(zip).use { out ->
            out.putNextEntry(ZipEntry("images/ELE-001.jpg"))
            out.write(byteArrayOf(1, 2, 3))
            out.closeEntry()
        }
        val file = File.createTempFile("bad", ".zip").apply {
            writeBytes(zip.toByteArray())
            deleteOnExit()
        }
        val message = ImagePackFormat.readFromZip(file).exceptionOrNull()?.message
            ?: throw AssertionError("a zip with no manifest must be refused")
        assertTrue(message.contains("pack.json"))
    }

    @Test
    fun `only photos under the pack folder count as pack photos`() {
        val files = File.createTempFile("files", "").parentFile!!
        assertTrue(
            ImagePackFormat.isPackPhoto(files, File(files, "image_packs/GROCERY/1_x.jpg").absolutePath)
        )
        assertFalse(
            ImagePackFormat.isPackPhoto(files, File(files, "product_images/own.jpg").absolutePath)
        )
        assertFalse(ImagePackFormat.isPackPhoto(files, ""))
    }

    @Test
    fun `pack names are read by the parser as written`() {
        // Guards the case where the JSON is valid but the app cannot see it.
        val json = JSONObject(manifestJson())
        assertEquals(ImagePackFormat.FORMAT_TAG, json.getString("format"))
        assertEquals(1, json.getJSONArray("images").length())
    }
}
