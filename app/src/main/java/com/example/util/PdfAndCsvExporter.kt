package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.BusinessReport
import com.example.data.model.Customer
import com.example.data.model.Invoice
import com.example.data.model.KhataTransaction
import com.example.data.model.Product
import com.example.data.model.Shop
import java.io.File
import java.io.FileOutputStream

object PdfAndCsvExporter {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun shareFileUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String, targetPackage: String? = null) {
        val uri = shareFileUri(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
        }
        try {
            if (targetPackage != null) {
                context.startActivity(intent)
            } else {
                context.startActivity(Intent.createChooser(intent, chooserTitle))
            }
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(fallback, chooserTitle))
        }
    }

    fun generateCustomerLedgerPdf(
        context: Context,
        shop: Shop?,
        customer: Customer,
        transactions: List<KhataTransaction>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.parseColor("#1447E6") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 11f
            isAntiAlias = true
        }
        val redPaint = Paint(bodyPaint).apply { color = Color.parseColor("#DC2626"); typeface = Typeface.DEFAULT_BOLD }
        val greenPaint = Paint(bodyPaint).apply { color = Color.parseColor("#15803D"); typeface = Typeface.DEFAULT_BOLD }
        val linePaint = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

        // Header banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerBgPaint)
        canvas.drawText(shop?.shopName ?: "BOOK DIGITAL WORK", 32f, 36f, titlePaint)
        canvas.drawText("BOOK DIGITAL WORK — Customer Khata Ledger | ${shop?.mobileNumber ?: ""}", 32f, 58f, subtitlePaint)

        var y = 110f
        canvas.drawText("Customer: ${customer.name} (${customer.mobileNumber})", 32f, y, sectionPaint)
        y += 20f
        if (!customer.address.isNullOrBlank()) {
            canvas.drawText("Address: ${customer.address}", 32f, y, bodyPaint)
            y += 16f
        }
        canvas.drawText(
            "Opening: ${CurrencyUtils.formatPaiseFullDecimals(customer.openingBalancePaise)}   |   " +
                "Total Udhar: ${CurrencyUtils.formatPaiseFullDecimals(customer.totalUdharPaise)}   |   " +
                "Received: ${CurrencyUtils.formatPaiseFullDecimals(customer.totalReceivedPaise)}",
            32f,
            y,
            bodyPaint
        )
        y += 18f
        val netLabel = when {
            customer.netBalancePaise > 0 -> "Net Balance (You Will Get): ${CurrencyUtils.formatPaiseFullDecimals(customer.netBalancePaise)}"
            customer.netBalancePaise < 0 -> "Net Balance (You Will Give): ${CurrencyUtils.formatPaiseFullDecimals(-customer.netBalancePaise)}"
            else -> "Net Balance: Settled (₹0.00)"
        }
        canvas.drawText(netLabel, 32f, y, if (customer.netBalancePaise > 0) redPaint else greenPaint)
        y += 16f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 20f

        // Table Header
        canvas.drawText("Date", 32f, y, sectionPaint)
        canvas.drawText("Type", 175f, y, sectionPaint)
        canvas.drawText("Amount", 260f, y, sectionPaint)
        canvas.drawText("Notes", 355f, y, sectionPaint)
        y += 10f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 18f

        for (txn in transactions.sortedByDescending { it.entryDateMillis }) {
            if (y > pageHeight - 60) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            val dateText = DateUtils.formatDate(txn.entryDateMillis)
            val isGave = txn.type == "GAVE" || txn.type == "ADJUSTMENT"
            val amtPaint = if (isGave) redPaint else greenPaint
            val noteText = (txn.notes ?: "-").take(34) + if (txn.reversed) " [REV]" else ""
            canvas.drawText(dateText, 32f, y, bodyPaint)
            canvas.drawText(txn.type, 175f, y, bodyPaint)
            canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(txn.amountPaise), 260f, y, amtPaint)
            canvas.drawText(noteText, 355f, y, bodyPaint)
            y += 20f
        }

        doc.finishPage(page)
        val safeName = customer.name.replace(Regex("[^A-Za-z0-9]"), "_").take(24)
        val outFile = File(exportsDir(context), "Khata_${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateInvoicePdf(
        context: Context,
        shop: Shop?,
        invoice: Invoice
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas: Canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.parseColor("#1447E6") }
        val whiteBold = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
        val whiteSub = Paint().apply { color = Color.parseColor("#DBEAFE"); textSize = 11f; isAntiAlias = true }
        val boldDark = Paint().apply { color = Color.parseColor("#0F172A"); textSize = 12f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val textDark = Paint().apply { color = Color.parseColor("#334155"); textSize = 11f; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 94f, headerPaint)
        canvas.drawText(shop?.shopName ?: "BOOK DIGITAL WORK", 32f, 36f, whiteBold)
        canvas.drawText(shop?.shopAddress ?: "", 32f, 56f, whiteSub)
        val gstLine = buildString {
            append("Ph: ${shop?.mobileNumber ?: ""}")
            if (!shop?.gstNumber.isNullOrBlank()) append("   |   GSTIN: ${shop?.gstNumber}")
        }
        canvas.drawText(gstLine, 32f, 74f, whiteSub)

        var y = 122f
        val billTitle = if (invoice.gstBill) "TAX INVOICE (GST)" else "INVOICE / BILL"
        canvas.drawText(billTitle, 32f, y, boldDark)
        canvas.drawText("Invoice #: ${invoice.invoiceNumber}", 380f, y, boldDark)
        y += 18f
        canvas.drawText("Bill To: ${invoice.customerName}", 32f, y, textDark)
        canvas.drawText("Date: ${DateUtils.formatDate(invoice.invoiceDateMillis)}", 380f, y, textDark)
        y += 16f
        if (!invoice.customerMobile.isNullOrBlank()) {
            canvas.drawText("Mobile: ${invoice.customerMobile}", 32f, y, textDark)
        }
        canvas.drawText("Status: ${invoice.paymentStatus}", 380f, y, boldDark)
        y += 18f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 18f

        // Table Header
        canvas.drawText("Item", 32f, y, boldDark)
        canvas.drawText("Qty", 270f, y, boldDark)
        canvas.drawText("Rate", 330f, y, boldDark)
        canvas.drawText("GST%", 420f, y, boldDark)
        canvas.drawText("Amount", 485f, y, boldDark)
        y += 10f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 18f

        for (item in invoice.items) {
            if (y > pageHeight - 140) break
            canvas.drawText(item.name.take(34), 32f, y, textDark)
            canvas.drawText("${item.quantity}", 270f, y, textDark)
            canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(item.unitPricePaise), 330f, y, textDark)
            canvas.drawText(if (invoice.gstBill) "${item.gstPercent}%" else "0%", 420f, y, textDark)
            canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(item.lineTotalPaise), 485f, y, textDark)
            y += 20f
        }

        y += 8f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 22f

        canvas.drawText("Subtotal:", 360f, y, textDark)
        canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(invoice.subtotalPaise), 480f, y, textDark)
        y += 18f
        if (invoice.discountPaise > 0) {
            canvas.drawText("Discount:", 360f, y, textDark)
            canvas.drawText("-${CurrencyUtils.formatPaiseFullDecimals(invoice.discountPaise)}", 480f, y, textDark)
            y += 18f
        }
        if (invoice.gstBill) {
            canvas.drawText("GST Tax:", 360f, y, textDark)
            canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(invoice.taxPaise), 480f, y, textDark)
            y += 18f
        }
        canvas.drawText("Grand Total:", 360f, y, boldDark)
        canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(invoice.totalPaise), 480f, y, boldDark)
        y += 18f
        canvas.drawText("Paid:", 360f, y, textDark)
        canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(invoice.paidPaise), 480f, y, textDark)
        y += 18f
        canvas.drawText("Balance Due:", 360f, y, boldDark)
        canvas.drawText(CurrencyUtils.formatPaiseFullDecimals((invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)), 480f, y, boldDark)

        canvas.drawText("Generated by BOOK DIGITAL WORK — Your Business, Your Digital Khata.", 32f, pageHeight - 36f, textDark)
        doc.finishPage(page)

        val outFile = File(exportsDir(context), "${invoice.invoiceNumber}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateBusinessReportPdf(
        context: Context,
        shop: Shop?,
        periodLabel: String,
        totalSalesPaise: Long,
        totalCollectionsPaise: Long,
        totalUdharPaise: Long,
        totalPaymentsPaise: Long,
        customers: List<Customer>,
        products: List<Product>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.parseColor("#1447E6") }
        val whiteBold = Paint().apply { color = Color.WHITE; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val whiteSub = Paint().apply { color = Color.parseColor("#DBEAFE"); textSize = 11f; isAntiAlias = true }
        val boldDark = Paint().apply { color = Color.parseColor("#0F172A"); textSize = 13f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val textDark = Paint().apply { color = Color.parseColor("#334155"); textSize = 11f; isAntiAlias = true }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerPaint)
        canvas.drawText("${shop?.shopName ?: "BOOK DIGITAL WORK"} — Business Report", 32f, 36f, whiteBold)
        canvas.drawText("Period: $periodLabel  |  Generated: ${DateUtils.formatDateTime(System.currentTimeMillis())}", 32f, 58f, whiteSub)

        var y = 114f
        canvas.drawText("Financial Summary", 32f, y, boldDark)
        y += 20f
        canvas.drawText("Total Sales (Invoices): ${CurrencyUtils.formatPaiseFullDecimals(totalSalesPaise)}", 32f, y, textDark); y += 18f
        canvas.drawText("Total Collections: ${CurrencyUtils.formatPaiseFullDecimals(totalCollectionsPaise)}", 32f, y, textDark); y += 18f
        canvas.drawText("Total Udhar Given: ${CurrencyUtils.formatPaiseFullDecimals(totalUdharPaise)}", 32f, y, textDark); y += 18f
        canvas.drawText("Total Payments Received: ${CurrencyUtils.formatPaiseFullDecimals(totalPaymentsPaise)}", 32f, y, textDark); y += 26f

        canvas.drawText("Top Customer Pending Balances", 32f, y, boldDark); y += 18f
        customers.filter { !it.archived && it.netBalancePaise > 0 }.sortedByDescending { it.netBalancePaise }.take(12).forEach { cust ->
            canvas.drawText("${cust.name} (${cust.mobileNumber})", 32f, y, textDark)
            canvas.drawText(CurrencyUtils.formatPaiseFullDecimals(cust.netBalancePaise), 420f, y, textDark)
            y += 16f
        }

        y += 14f
        val lowStock = products.filter { it.isLowStockAlert() }
        canvas.drawText("Low Stock Items (${lowStock.size})", 32f, y, boldDark); y += 18f
        lowStock.take(10).forEach { prod ->
            if (y < pageHeight - 40) {
                canvas.drawText("${prod.name} (${prod.category})", 32f, y, textDark)
                canvas.drawText("Stock: ${prod.availableStock} / Limit: ${prod.lowStockLimit}", 380f, y, textDark)
                y += 16f
            }
        }

        doc.finishPage(page)
        val outFile = File(exportsDir(context), "Report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateBusinessReportCsv(
        context: Context,
        periodLabel: String,
        totalSalesPaise: Long,
        totalCollectionsPaise: Long,
        totalUdharPaise: Long,
        totalPaymentsPaise: Long,
        customers: List<Customer>,
        products: List<Product>
    ): File {
        val sb = StringBuilder()
        sb.appendLine("BOOK DIGITAL WORK - BUSINESS REPORT")
        sb.appendLine("Period,$periodLabel")
        sb.appendLine("Total Sales,${CurrencyUtils.formatPaiseFullDecimals(totalSalesPaise)}")
        sb.appendLine("Total Collections,${CurrencyUtils.formatPaiseFullDecimals(totalCollectionsPaise)}")
        sb.appendLine("Total Udhar,${CurrencyUtils.formatPaiseFullDecimals(totalUdharPaise)}")
        sb.appendLine("Total Payments,${CurrencyUtils.formatPaiseFullDecimals(totalPaymentsPaise)}")
        sb.appendLine()
        sb.appendLine("CUSTOMER REPORT")
        sb.appendLine("Name,Mobile,Total Udhar (INR),Total Received (INR),Net Balance (INR)")
        customers.filter { !it.archived }.forEach { c ->
            sb.appendLine("\"${c.name.replace("\"", "\"\"")}\",${c.mobileNumber},${c.totalUdharPaise / 100.0},${c.totalReceivedPaise / 100.0},${c.netBalancePaise / 100.0}")
        }
        sb.appendLine()
        sb.appendLine("INVENTORY & LOW STOCK REPORT")
        sb.appendLine("Product,Category,SKU,Available Stock,Low Stock Limit,Selling Price (INR),Low Stock Alert")
        products.forEach { p ->
            sb.appendLine("\"${p.name.replace("\"", "\"\"")}\",\"${p.category.replace("\"", "\"\"")}\",${p.sku},${p.availableStock},${p.lowStockLimit},${p.sellingPricePaise / 100.0},${p.isLowStockAlert()}")
        }
        val outFile = File(exportsDir(context), "Report_${System.currentTimeMillis()}.csv")
        outFile.writeText(sb.toString())
        return outFile
    }

    fun generateBackupJsonFile(context: Context, jsonText: String): File {
        val outFile = File(exportsDir(context), "BookDigitalWork_Backup_${System.currentTimeMillis()}.json")
        outFile.writeText(jsonText)
        return outFile
    }
}
