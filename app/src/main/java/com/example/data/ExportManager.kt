package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportManager {
    private val NAVY = Color.parseColor("#0F1F4B")
    private val ROYAL = Color.parseColor("#1D4ED8")
    private val ICE = Color.parseColor("#EFF5FF")
    private val INK = Color.parseColor("#0B1633")
    private val STEEL = Color.parseColor("#3B5578")
    private val BORDER = Color.parseColor("#CBD9F0")

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun exportReceiptPdf(context: Context, org: Organization, sale: Sale): Result<File> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(380, 680, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val bgHeader = Paint().apply { color = NAVY; style = Paint.Style.FILL }
        val cardPaint = Paint().apply { color = ICE; style = Paint.Style.FILL }
        val linePaint = Paint().apply { color = BORDER; strokeWidth = 1f }
        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val subPaint = Paint().apply { color = Color.parseColor("#DBEAFE"); textSize = 10f; isAntiAlias = true }
        val labelPaint = Paint().apply { color = STEEL; textSize = 10f; isAntiAlias = true }
        val valuePaint = Paint().apply { color = INK; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val totalPaint = Paint().apply { color = ROYAL; textSize = 14f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        c.drawRect(0f, 0f, 380f, 92f, bgHeader)
        c.drawText(org.businessName.uppercase(Locale.FRANCE), 20f, 36f, titlePaint)
        c.drawText("NIMBA STOCKPRO • ${org.boutiqueDisplayName(sale.boutiqueId)}", 20f, 56f, subPaint)
        c.drawText("Reçu N° ${sale.receiptNumber}", 20f, 74f, subPaint)

        var y = 116f
        c.drawText("Date : ${FormatUtils.formatTimestamp(sale.createdAt)}", 20f, y, labelPaint); y += 18f
        c.drawText("Vendeur : ${sale.employeeName}", 20f, y, labelPaint); y += 18f
        if (!sale.customerName.isNullOrBlank()) {
            c.drawText("Client : ${sale.customerName} ${sale.customerPhone.orEmpty()}", 20f, y, labelPaint); y += 18f
        }
        c.drawText("Paiement : ${PaymentMethod.fromCode(sale.paymentMethod).label}", 20f, y, labelPaint); y += 18f
        c.drawText("Statut : ${sale.status}", 20f, y, valuePaint); y += 20f
        c.drawLine(20f, y, 360f, y, linePaint); y += 18f

        c.drawText("ARTICLES", 20f, y, valuePaint)
        c.drawText("TOTAL", 300f, y, valuePaint); y += 14f
        c.drawLine(20f, y, 360f, y, linePaint); y += 18f

        sale.parsedItems().forEach { item ->
            if (y > 520f) return@forEach
            val lineTotal = item.qty * item.unitPrice
            c.drawText("${item.qty}x ${item.productName.take(26)}", 20f, y, valuePaint)
            c.drawText(FormatUtils.money(lineTotal, org.currency), 250f, y, labelPaint)
            y += 14f
            c.drawText("   PU : ${FormatUtils.money(item.unitPrice, org.currency)}", 20f, y, labelPaint)
            y += 18f
        }

        y += 8f
        c.drawRect(20f, y, 360f, y + 108f, cardPaint)
        y += 22f
        c.drawText("Sous-total :", 32f, y, labelPaint)
        c.drawText(FormatUtils.money(sale.subtotal, org.currency), 220f, y, valuePaint); y += 18f
        c.drawText("Réduction :", 32f, y, labelPaint)
        c.drawText(FormatUtils.money(sale.discount, org.currency), 220f, y, valuePaint); y += 22f
        c.drawText("TOTAL TTC :", 32f, y, totalPaint)
        c.drawText(FormatUtils.money(sale.totalAmount, org.currency), 205f, y, totalPaint); y += 20f
        c.drawText("Payé : ${FormatUtils.money(sale.amountPaid, org.currency)}", 32f, y, labelPaint)
        c.drawText("Reste : ${FormatUtils.money(sale.creditBalance, org.currency)}", 205f, y, labelPaint)

        c.drawText("Merci de votre confiance — Nimba StockPro", 82f, 650f, labelPaint)
        doc.finishPage(page)

        val file = File(exportDir(context), "Recu_${sale.receiptNumber}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Reçu ${sale.receiptNumber}")
        file
    }

    fun exportReportPdf(
        context: Context,
        org: Organization,
        period: ReportPeriod,
        filter: BoutiqueFilter,
        metrics: DashboardMetrics,
        sales: List<Sale>,
        expenses: List<Expense>
    ): Result<File> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val headerPaint = Paint().apply { color = NAVY; style = Paint.Style.FILL }
        val cardPaint = Paint().apply { color = ICE; style = Paint.Style.FILL }
        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 22f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val subPaint = Paint().apply { color = Color.parseColor("#DBEAFE"); textSize = 11f; isAntiAlias = true }
        val sectionPaint = Paint().apply { color = ROYAL; textSize = 14f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val textPaint = Paint().apply { color = INK; textSize = 10f; isAntiAlias = true }
        val boldPaint = Paint().apply { color = NAVY; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val mutedPaint = Paint().apply { color = STEEL; textSize = 9.5f; isAntiAlias = true }
        val linePaint = Paint().apply { color = BORDER; strokeWidth = 1f }

        c.drawRect(0f, 0f, 595f, 96f, headerPaint)
        c.drawText("${org.businessName} — Rapport ${period.label}", 28f, 40f, titlePaint)
        val scopeLabel = if (filter == BoutiqueFilter.ALL) "Toutes les boutiques" else org.boutiqueDisplayName(filter.code)
        c.drawText("Périmètre : $scopeLabel • Généré le ${FormatUtils.todayDisplay()} • Nimba StockPro", 28f, 66f, subPaint)

        var y = 124f
        c.drawText("Indicateurs financiers clés", 28f, y, sectionPaint); y += 14f
        c.drawRect(28f, y, 567f, y + 108f, cardPaint)
        val rows = listOf(
            "Chiffre d'affaires du mois" to FormatUtils.money(metrics.monthRevenue, org.currency),
            "Marge brute estimée" to FormatUtils.money(metrics.grossMargin, org.currency),
            "Dépenses totales" to FormatUtils.money(metrics.totalExpenses, org.currency),
            "Bénéfice net estimé" to FormatUtils.money(metrics.netProfit, org.currency),
            "Valeur du stock" to FormatUtils.money(metrics.stockValue, org.currency)
        )
        var ky = y + 20f
        rows.forEach { (k, v) ->
            c.drawText(k, 42f, ky, textPaint)
            c.drawText(v, 360f, ky, boldPaint)
            ky += 18f
        }

        y += 136f
        c.drawText("Comparatif des deux boutiques", 28f, y, sectionPaint); y += 16f
        c.drawText("${org.boutique1Name} : CA ${FormatUtils.money(metrics.b1Revenue, org.currency)} | Dép. ${FormatUtils.money(metrics.b1Expenses, org.currency)} | Bén. ${FormatUtils.money(metrics.b1Profit, org.currency)}", 28f, y, textPaint); y += 18f
        c.drawText("${org.boutique2Name} : CA ${FormatUtils.money(metrics.b2Revenue, org.currency)} | Dép. ${FormatUtils.money(metrics.b2Expenses, org.currency)} | Bén. ${FormatUtils.money(metrics.b2Profit, org.currency)}", 28f, y, textPaint); y += 26f
        c.drawLine(28f, y, 567f, y, linePaint); y += 20f

        c.drawText("Dernières ventes (${sales.size})", 28f, y, sectionPaint); y += 18f
        c.drawText("Reçu", 28f, y, boldPaint)
        c.drawText("Boutique", 145f, y, boldPaint)
        c.drawText("Vendeur", 220f, y, boldPaint)
        c.drawText("Paiement", 340f, y, boldPaint)
        c.drawText("Total", 445f, y, boldPaint); y += 14f
        sales.take(15).forEach { s ->
            if (y > 670f) return@forEach
            c.drawText(s.receiptNumber.take(16), 28f, y, textPaint)
            c.drawText(org.boutiqueDisplayName(s.boutiqueId).take(12), 145f, y, textPaint)
            c.drawText(s.employeeName.take(16), 220f, y, textPaint)
            c.drawText(PaymentMethod.fromCode(s.paymentMethod).label.take(14), 340f, y, textPaint)
            c.drawText(FormatUtils.money(s.totalAmount, org.currency), 445f, y, textPaint)
            y += 15f
        }

        y += 16f
        c.drawLine(28f, y, 567f, y, linePaint); y += 20f
        c.drawText("Dépenses récentes (${expenses.size})", 28f, y, sectionPaint); y += 18f
        expenses.take(8).forEach { e ->
            if (y > 800f) return@forEach
            c.drawText("${e.dateLabel} — ${ExpenseCategory.fromCode(e.category).label} : ${e.description.take(36)}", 28f, y, textPaint)
            c.drawText(FormatUtils.money(e.amount, org.currency), 445f, y, boldPaint)
            y += 15f
        }

        c.drawText("Document généré par Nimba StockPro • Confidentiel Propriétaire", 28f, 822f, mutedPaint)
        doc.finishPage(page)

        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(exportDir(context), "Rapport_Nimba_${period.name}_$stamp.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Rapport Nimba StockPro ${period.label}")
        file
    }

    fun exportExcelCsv(
        context: Context,
        org: Organization,
        products: List<Product>,
        sales: List<Sale>,
        expenses: List<Expense>
    ): Result<File> = runCatching {
        val sb = StringBuilder()
        // UTF-8 BOM pour ouverture native dans Microsoft Excel avec accents français
        sb.append('\uFEFF')
        sb.appendLine("NIMBA STOCKPRO;${org.businessName};Export du ${FormatUtils.todayDisplay()}")
        sb.appendLine()
        sb.appendLine("=== PRODUITS ===")
        sb.appendLine("Nom;Code-barres;Référence;Catégorie;Boutique;Prix Achat;Prix Vente;Prix Minimum;Quantité;Stock Min;Fournisseur;Expiration")
        products.forEach { p ->
            sb.appendLine("${esc(p.name)};${esc(p.barcode)};${esc(p.reference)};${esc(p.category)};${esc(org.boutiqueDisplayName(p.boutiqueId))};${p.purchasePrice};${p.salePrice};${p.minAllowedPrice};${p.quantity};${p.minStock};${esc(p.supplierName.orEmpty())};${esc(p.expiryDate.orEmpty())}")
        }
        sb.appendLine()
        sb.appendLine("=== VENTES ===")
        sb.appendLine("Reçu;Date;Boutique;Employé;Client;Paiement;Sous-total;Réduction;Total;Payé;Crédit;Statut")
        sales.forEach { s ->
            sb.appendLine("${esc(s.receiptNumber)};${FormatUtils.formatTimestamp(s.createdAt)};${esc(org.boutiqueDisplayName(s.boutiqueId))};${esc(s.employeeName)};${esc(s.customerName.orEmpty())};${s.paymentMethod};${s.subtotal};${s.discount};${s.totalAmount};${s.amountPaid};${s.creditBalance};${s.status}")
        }
        sb.appendLine()
        sb.appendLine("=== DEPENSES ===")
        sb.appendLine("Date;Boutique;Catégorie;Description;Montant")
        expenses.forEach { e ->
            sb.appendLine("${esc(e.dateLabel)};${esc(org.boutiqueDisplayName(e.boutiqueId))};${ExpenseCategory.fromCode(e.category).label};${esc(e.description)};${e.amount}")
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(exportDir(context), "Export_Excel_Nimba_$stamp.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "Export Excel Nimba StockPro")
        file
    }

    fun exportBackupJson(
        context: Context,
        org: Organization,
        products: List<Product>,
        sales: List<Sale>,
        suppliers: List<Supplier>,
        expenses: List<Expense>,
        customers: List<CustomerCredit>
    ): Result<File> = runCatching {
        val root = JSONObject().apply {
            put("app", "Nimba StockPro")
            put("exportedAt", FormatUtils.todayIso())
            put("businessName", org.businessName)
            put("boutique1Name", org.boutique1Name)
            put("boutique2Name", org.boutique2Name)
            put("currency", org.currency)
            put("products", JSONArray(products.map { p ->
                JSONObject().apply {
                    put("name", p.name); put("barcode", p.barcode); put("reference", p.reference)
                    put("category", p.category); put("boutiqueId", p.boutiqueId); put("quantity", p.quantity)
                    put("purchasePrice", p.purchasePrice); put("salePrice", p.salePrice)
                    put("minAllowedPrice", p.minAllowedPrice); put("minStock", p.minStock)
                    put("expiryDate", p.expiryDate ?: "")
                }
            }))
            put("salesCount", sales.size)
            put("suppliersCount", suppliers.size)
            put("expensesCount", expenses.size)
            put("customersCount", customers.size)
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(exportDir(context), "Sauvegarde_Nimba_$stamp.json")
        file.writeText(root.toString(2), Charsets.UTF_8)
        shareFile(context, file, "application/json", "Sauvegarde Nimba StockPro")
        file
    }

    fun shareReceiptText(context: Context, org: Organization, sale: Sale) {
        val sb = StringBuilder()
        sb.appendLine("===== ${org.businessName.uppercase(Locale.FRANCE)} =====")
        sb.appendLine("NIMBA STOCKPRO — ${org.boutiqueDisplayName(sale.boutiqueId)}")
        sb.appendLine("Reçu : ${sale.receiptNumber}")
        sb.appendLine("Date : ${FormatUtils.formatTimestamp(sale.createdAt)}")
        sb.appendLine("Vendeur : ${sale.employeeName}")
        if (!sale.customerName.isNullOrBlank()) sb.appendLine("Client : ${sale.customerName}")
        sb.appendLine("--------------------------------")
        sale.parsedItems().forEach {
            sb.appendLine("${it.qty}x ${it.productName} : ${FormatUtils.money(it.qty * it.unitPrice, org.currency)}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("Sous-total : ${FormatUtils.money(sale.subtotal, org.currency)}")
        if (sale.discount > 0) sb.appendLine("Réduction : -${FormatUtils.money(sale.discount, org.currency)}")
        sb.appendLine("TOTAL : ${FormatUtils.money(sale.totalAmount, org.currency)}")
        sb.appendLine("Paiement : ${PaymentMethod.fromCode(sale.paymentMethod).label}")
        sb.appendLine("Payé : ${FormatUtils.money(sale.amountPaid, org.currency)}")
        if (sale.creditBalance > 0) sb.appendLine("Reste à payer : ${FormatUtils.money(sale.creditBalance, org.currency)}")
        sb.appendLine("Statut : ${sale.status}")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        context.startActivity(Intent.createChooser(intent, "Partager le reçu").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun esc(raw: String): String =
        raw.replace(";", ",").replace("\n", " ").trim()
}
