package com.example.ui.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CurrencyUtils {
    private val formatter = DecimalFormat("#,##0.00")
    private val compactFormatter = DecimalFormat("#,##0")

    fun formatLkr(amount: Double, showDecimals: Boolean = true): String {
        return if (showDecimals) {
            "Rs. ${formatter.format(amount)}"
        } else {
            "Rs. ${compactFormatter.format(amount)}"
        }
    }

    /**
     * A price for a product card: always two decimals, matching the approved
     * design ("Rs. 1,650.00"). Kept as its own function so the card, the cart
     * line and the printed bill can never drift apart on rounding.
     */
    fun formatCompact(amount: Double): String = "Rs. ${formatter.format(amount)}"

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatTimeOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    /**
     * A bill number that cannot repeat.
     *
     * The old implementation drew six random digits, which meant a collision was
     * unlikely but possible - and a duplicate bill number breaks reprints,
     * returns, the audit trail and any future sync merge. This is a
     * monotonically increasing sequence formatted per day, backed by a UNIQUE
     * index in the database (schema v9), so the number is unique even if this
     * process is restarted or the phone's clock changes.
     *
     * The counter is supplied by the repository (it asks the database for the
     * highest number used today); this function only formats it.
     */
    fun formatInvoiceNumber(dateStamp: String, sequence: Int): String =
        "INV-$dateStamp-${String.format(Locale.US, "%04d", sequence)}"

    /** The per-day stamp used inside a bill number, e.g. "20261201". */
    fun invoiceDateStamp(timestamp: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(timestamp))

    /**
     * Kept for callers that have not migrated yet: a time-based fallback that is
     * still far safer than six random digits, because it can only collide within
     * the same millisecond. New code should use [formatInvoiceNumber].
     */
    fun generateInvoiceNumber(): String =
        "INV-" + SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date())

    /**
     * Renders a bill the way a thermal receipt actually looks: fixed-width
     * columns, a QTY x RATE line under every item, and a totals block that
     * lines up on the right edge. Works out to 32 characters on 58mm paper
     * and 48 on 80mm, which is exactly what the printer expects.
     */
    fun buildReceiptText(
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        invoiceNumber: String,
        timestamp: Long,
        cashierName: String,
        customerName: String,
        items: List<ReceiptItemData>,
        subtotal: Double,
        discount: Double,
        total: Double,
        paymentMethod: String,
        cashReceived: Double,
        change: Double,
        footerMessage: String,
        paperWidth: String = "58mm",
        /** Everything the shop chose to show or hide under Settings > Bill design. */
        design: ReceiptDesign = ReceiptDesign()
    ): String {
        val width = if (paperWidth == "58mm") 32 else 48
        val thin = "-".repeat(width)
        val thick = "=".repeat(width)

        val sb = StringBuilder()

        // --- Shop header. The name can be overridden for the bill only. ---
        val headerName = design.headerName.ifBlank { businessName }
        sb.appendLine(centerText(headerName.uppercase(), width))
        if (design.headerNote.isNotBlank()) {
            wrapText(design.headerNote, width).forEach { sb.appendLine(centerText(it, width)) }
        }
        if (design.showAddress && businessAddress.isNotBlank()) {
            wrapText(businessAddress, width).forEach { sb.appendLine(centerText(it, width)) }
        }
        if (design.showPhone && businessPhone.isNotBlank()) {
            sb.appendLine(centerText("Tel: $businessPhone", width))
        }
        sb.appendLine(thick)

        // --- Bill meta, label column kept narrow so values align ---
        val labelWidth = 9
        fun meta(label: String, value: String) {
            sb.appendLine(label.padEnd(labelWidth) + ": " + value.take(width - labelWidth - 2))
        }
        meta("Bill No", invoiceNumber)
        // Date and time of the sale, always from the sale's own timestamp so a
        // reprint months later still shows when it was actually sold.
        if (design.showDateTime) {
            meta("Date", formatDateOnly(timestamp))
            meta("Time", formatTimeOnly(timestamp))
        }
        if (design.showCashier && cashierName.isNotBlank()) meta("Served by", cashierName)
        if (customerName.isNotBlank() && !customerName.equals("Walk-in", true)) {
            meta("Customer", customerName)
        }

        // --- Item table ---
        sb.appendLine(thin)
        sb.appendLine(padBetween("QTY x RATE", "AMOUNT", width))
        sb.appendLine(thin)

        var totalUnits = 0.0
        for (item in items) {
            totalUnits += item.quantity
            // Full product name on its own line(s) - never truncated to
            // something the customer cannot recognise.
            wrapText(item.name, width).forEach { sb.appendLine(it) }
            val plainRate = "  " + trimNumber(item.quantity) + " x " + money(item.unitPrice)
            // "2 Kg x 250.00" reads better than "2 x 250.00", but only when it
            // still fits the paper — 58mm is 32 characters, no more.
            val unitRate = if (item.unit.isBlank()) {
                plainRate
            } else {
                "  " + trimNumber(item.quantity) + " " + item.unit + " x " + money(item.unitPrice)
            }
            val amount = money(item.lineTotal)
            val qtyRate = if (unitRate.length + amount.length + 1 <= width) unitRate else plainRate
            sb.appendLine(padBetween(qtyRate, amount, width))
        }

        // --- Totals ---
        sb.appendLine(thin)
        if (design.showItemCount) {
            sb.appendLine(padBetween("Items: ${items.size}", "Qty: ${trimNumber(totalUnits)}", width))
            sb.appendLine(thin)
        }
        sb.appendLine(padBetween("SUBTOTAL", money(subtotal), width))
        if (discount > 0) {
            sb.appendLine(padBetween("DISCOUNT", "-" + money(discount), width))
        }
        sb.appendLine(thick)
        sb.appendLine(padBetween("TOTAL (LKR)", money(total), width))
        sb.appendLine(thick)

        sb.appendLine(padBetween("Paid by", paymentMethod, width))
        if (paymentMethod.equals("CASH", true) && cashReceived > 0) {
            sb.appendLine(padBetween("Cash given", money(cashReceived), width))
            sb.appendLine(padBetween("Change", money(change), width))
        }

        // --- Footer ---
        sb.appendLine(thin)
        if (design.returnNote.isNotBlank()) {
            wrapText(design.returnNote, width).forEach { sb.appendLine(centerText(it, width)) }
            sb.appendLine("")
        }
        if (footerMessage.isNotBlank()) {
            wrapText(footerMessage, width).forEach { sb.appendLine(centerText(it, width)) }
        }
        return sb.toString()
    }

    /** Bare amount for receipt columns: "1,250.00". The Rs. sign lives in the header. */
    private fun money(amount: Double): String = formatter.format(amount)

    /** 3.0 -> "3", 1.5 -> "1.5". Whole quantities should not read "3.00". */
    fun trimQuantity(value: Double): String = trimNumber(value)

    private fun trimNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString()
        else DecimalFormat("0.##").format(value)

    /** Breaks text on word boundaries so nothing runs off the paper edge. */
    private fun wrapText(text: String, width: Int): List<String> {
        if (text.length <= width) return listOf(text)
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in text.split(" ")) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            when {
                candidate.length <= width -> {
                    current = StringBuilder(candidate)
                }
                // A single word longer than the paper: hard-split it.
                word.length > width -> {
                    if (current.isNotEmpty()) { lines.add(current.toString()); current = StringBuilder() }
                    word.chunked(width).forEach { lines.add(it) }
                }
                else -> {
                    lines.add(current.toString())
                    current = StringBuilder(word)
                }
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun centerText(text: String, width: Int): String {
        if (text.length >= width) return text.take(width)
        val padding = (width - text.length) / 2
        return " ".repeat(padding) + text
    }

    private fun padBetween(left: String, right: String, width: Int): String {
        val spaces = (width - left.length - right.length).coerceAtLeast(1)
        return left + " ".repeat(spaces) + right
    }
}

/**
 * The parts of the printed bill a shop can turn on, off or reword, without
 * touching the layout itself. Defaults match a normal Sri Lankan retail bill.
 */
data class ReceiptDesign(
    val headerName: String = "",
    val headerNote: String = "",
    val showAddress: Boolean = true,
    val showPhone: Boolean = true,
    val showDateTime: Boolean = true,
    val showCashier: Boolean = true,
    val showItemCount: Boolean = true,
    val returnNote: String = ""
)

data class ReceiptItemData(
    val name: String,
    val quantity: Double,
    val unitPrice: Double,
    val lineTotal: Double,
    /**
     * How the item is sold — "Kg", "Piece", "Bottle". Printed next to the
     * quantity ("2 Kg x 250.00") so a customer can read the bill without
     * asking. Left blank on older call sites, which then print exactly what
     * they printed before.
     */
    val unit: String = ""
)

/** Reads the shop's saved bill-design choices off the business profile. */
fun com.example.data.model.BusinessProfileEntity.receiptDesign(): ReceiptDesign = ReceiptDesign(
    headerName = receiptHeaderName,
    headerNote = receiptHeaderNote,
    showAddress = receiptShowAddress,
    showPhone = receiptShowPhone,
    showDateTime = receiptShowDateTime,
    showCashier = receiptShowCashier,
    showItemCount = receiptShowItemCount,
    returnNote = receiptReturnNote
)
