package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class BoutiqueFilter(val code: String, val label: String) {
    ALL("ALL", "Toutes"),
    B1("B1", "Boutique 1"),
    B2("B2", "Boutique 2")
}

enum class PaymentMethod(val code: String, val label: String) {
    ESPECES("ESPECES", "Espèces"),
    MOBILE("MOBILE", "Paiement mobile"),
    PARTIEL("PARTIEL", "Paiement partiel"),
    CREDIT("CREDIT", "Crédit client");

    companion object {
        fun fromCode(raw: String?): PaymentMethod =
            entries.firstOrNull { it.code == raw } ?: ESPECES
    }
}

enum class ExpenseCategory(val code: String, val label: String) {
    TRANSPORT("TRANSPORT", "Transport"),
    LOYER("LOYER", "Loyer"),
    ELECTRICITE("ELECTRICITE", "Électricité"),
    SALAIRES("SALAIRES", "Salaires"),
    ENTRETIEN("ENTRETIEN", "Entretien"),
    AUTRES("AUTRES", "Autres charges");

    companion object {
        fun fromCode(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.code == raw } ?: AUTRES
    }
}

enum class ReportPeriod(val label: String, val daysBack: Int) {
    DAILY("Journalier", 1),
    WEEKLY("Hebdomadaire", 7),
    MONTHLY("Mensuel", 30),
    ANNUAL("Annuel", 365)
}

enum class AppScreen(val label: String) {
    DASHBOARD("Accueil"),
    PRODUCTS("Produits"),
    SALES("Ventes"),
    ALERTS("Alertes"),
    MORE("Plus"),
    TRANSFERS("Transferts"),
    SUPPLIERS("Fournisseurs"),
    EXPENSES("Dépenses"),
    EMPLOYEES("Employés"),
    INVENTORY("Inventaire"),
    REPORTS("Rapports"),
    CUSTOMERS("Crédits"),
    SETTINGS("Paramètres")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val orgId: String = "",
    val role: String = "OWNER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Organization(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val businessName: String = "Nimba StockPro",
    val boutique1Name: String = "Boutique 1",
    val boutique2Name: String = "Boutique 2",
    val currency: String = "GNF",
    val ownerPinHash: String? = null,
    val ownerPinSalt: String? = null,
    val autoLogoutMinutes: Long = 15L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun boutiqueDisplayName(code: String): String = when (code) {
        "B1" -> boutique1Name
        "B2" -> boutique2Name
        else -> "Toutes boutiques"
    }
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val barcode: String = "",
    val reference: String = "",
    val category: String = "Général",
    val photoUri: String? = null,
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val minAllowedPrice: Double = 0.0,
    val quantity: Long = 0L,
    val minStock: Long = 5L,
    val supplierId: String? = null,
    val supplierName: String? = null,
    val manufactureDate: String? = null,
    val expiryDate: String? = null,
    val boutiqueId: String = "B1",
    val createdBy: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SaleLineItem(
    val productId: String = "",
    val productName: String = "",
    val qty: Long = 1L,
    val unitPrice: Double = 0.0,
    val unitCost: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class Sale(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val receiptNumber: String = "",
    val boutiqueId: String = "B1",
    val employeeUid: String = "",
    val employeeName: String = "",
    val customerId: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val paymentMethod: String = "ESPECES",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val creditBalance: Double = 0.0,
    val totalCost: Double = 0.0,
    val status: String = "VALIDEE",
    val cancelReason: String? = null,
    val cancelledBy: String? = null,
    val items: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedItems(): List<SaleLineItem> = items.map { raw ->
        SaleLineItem(
            productId = raw["productId"] as? String ?: "",
            productName = raw["productName"] as? String ?: "",
            qty = (raw["qty"] as? Number)?.toLong() ?: 0L,
            unitPrice = (raw["unitPrice"] as? Number)?.toDouble() ?: 0.0,
            unitCost = (raw["unitCost"] as? Number)?.toDouble() ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val linkedUid: String? = null,
    val boutiqueAccess: String = "BOTH",
    val active: Boolean = true,
    val canSell: Boolean = true,
    val canManageProducts: Boolean = false,
    val canManagePurchases: Boolean = false,
    val canManageExpenses: Boolean = false,
    val canDoInventory: Boolean = false,
    val canViewReports: Boolean = false,
    val canTransfer: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val totalPurchased: Double = 0.0,
    val totalPaid: Double = 0.0,
    val debtRemaining: Double = 0.0,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Purchase(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val supplierId: String = "",
    val supplierName: String = "",
    val boutiqueId: String = "B1",
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 0L,
    val unitCost: Double = 0.0,
    val totalAmount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val status: String = "VALIDEE",
    val notes: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val boutiqueId: String = "B1",
    val category: String = "AUTRES",
    val description: String = "",
    val amount: Double = 0.0,
    val dateLabel: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Transfer(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val productId: String = "",
    val productName: String = "",
    val barcode: String? = null,
    val fromBoutique: String = "B1",
    val toBoutique: String = "B2",
    val quantity: Long = 0L,
    val status: String = "EN_ATTENTE",
    val requestedBy: String = "",
    val validatedBy: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryCount(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val boutiqueId: String = "B1",
    val productId: String = "",
    val productName: String = "",
    val systemQty: Long = 0L,
    val actualQty: Long = 0L,
    val variance: Long = 0L,
    val adjusted: Boolean = false,
    val notes: String? = null,
    val countedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerCredit(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val phone: String = "",
    val boutiqueId: String = "B1",
    val totalCredit: Double = 0.0,
    val totalPaid: Double = 0.0,
    val balance: Double = 0.0,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val boutiqueId: String = "ALL",
    val userUid: String = "",
    val userName: String = "",
    val oldValue: String? = null,
    val newValue: String? = null,
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoginEntry(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val userUid: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val role: String = "OWNER",
    val eventType: String = "CONNEXION",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class AlertType(val label: String) {
    OUT_OF_STOCK("Rupture"),
    LOW_STOCK("Stock bas"),
    EXPIRED("Expiré"),
    EXPIRING_SOON("Expire < 2 mois"),
    INVENTORY_VARIANCE("Écart inventaire"),
    UNUSUAL_OPERATION("Opération inhabituelle"),
    PENDING_TRANSFER("Transfert en attente")
}

data class SmartAlert(
    val id: String,
    val type: AlertType,
    val title: String,
    val description: String,
    val boutiqueId: String,
    val targetScreen: AppScreen,
    val priority: Int // 1 = critique, 2 = moyen, 3 = info
)

data class CartItem(
    val product: Product,
    val quantity: Long,
    val unitPrice: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
    val lineCost: Double get() = quantity * product.purchasePrice
    val isBelowMinPrice: Boolean get() = unitPrice < product.minAllowedPrice
}

data class DashboardMetrics(
    val todayRevenue: Double = 0.0,
    val monthRevenue: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val grossMargin: Double = 0.0,
    val netProfit: Double = 0.0,
    val stockValue: Double = 0.0,
    val availableProducts: Int = 0,
    val outOfStockCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val b1Revenue: Double = 0.0,
    val b2Revenue: Double = 0.0,
    val b1Expenses: Double = 0.0,
    val b2Expenses: Double = 0.0,
    val b1Profit: Double = 0.0,
    val b2Profit: Double = 0.0,
    val last7DaysLabels: List<String> = emptyList(),
    val last7DaysRevenue: List<Double> = emptyList(),
    val totalDiscounts: Double = 0.0,
    val totalCogs: Double = 0.0
)

object FormatUtils {
    private val frenchDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
    private val frenchDateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun money(amount: Double, currency: String = "GNF"): String {
        val nf = NumberFormat.getNumberInstance(Locale.FRANCE).apply {
            maximumFractionDigits = if (currency == "USD" || currency == "EUR") 2 else 0
            minimumFractionDigits = 0
        }
        return "${nf.format(amount)} $currency"
    }

    fun compactNumber(value: Double): String = when {
        abs(value) >= 1_000_000 -> String.format(Locale.FRANCE, "%.1fM", value / 1_000_000)
        abs(value) >= 1_000 -> String.format(Locale.FRANCE, "%.0fk", value / 1_000)
        else -> String.format(Locale.FRANCE, "%.0f", value)
    }

    fun todayIso(): String = isoDateFormat.format(Date())

    fun formatTimestamp(ts: Timestamp?): String =
        ts?.toDate()?.let { frenchDateTimeFormat.format(it) } ?: "En cours..."

    fun formatDate(ts: Timestamp?): String =
        ts?.toDate()?.let { frenchDateFormat.format(it) } ?: todayDisplay()

    fun todayDisplay(): String = frenchDateFormat.format(Date())

    fun parseExpiryDaysFromNow(expiryDate: String?): Int? {
        if (expiryDate.isNullOrBlank()) return null
        val parsed = try {
            isoDateFormat.parse(expiryDate.trim())
        } catch (_: Exception) {
            try {
                frenchDateFormat.parse(expiryDate.trim())
            } catch (_: Exception) {
                null
            }
        } ?: return null

        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = parsed.time - todayCal.timeInMillis
        return (diffMs / (1000L * 60 * 60 * 24)).toInt()
    }

    fun isSameDay(ts: Timestamp?, daysAgo: Int = 0): Boolean {
        val date = ts?.toDate() ?: return false
        val target = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        val dCal = Calendar.getInstance().apply { time = date }
        return dCal.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            dCal.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    }

    fun isSameMonth(ts: Timestamp?): Boolean {
        val date = ts?.toDate() ?: return false
        val now = Calendar.getInstance()
        val dCal = Calendar.getInstance().apply { time = date }
        return dCal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            dCal.get(Calendar.MONTH) == now.get(Calendar.MONTH)
    }

    fun dayShortLabel(daysAgo: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        return SimpleDateFormat("EEE", Locale.FRANCE).format(cal.time)
            .replace(".", "").replaceFirstChar { it.uppercase() }
    }
}

object SecurityUtils {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, salt: String?, expectedHash: String?): Boolean {
        if (salt.isNullOrBlank() || expectedHash.isNullOrBlank()) return true
        return MessageDigest.isEqual(
            hashPin(pin, salt).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}

object BusinessAnalytics {
    fun computeMetrics(
        products: List<Product>,
        sales: List<Sale>,
        expenses: List<Expense>,
        filter: BoutiqueFilter
    ): DashboardMetrics {
        val scopedProducts = if (filter == BoutiqueFilter.ALL) products else products.filter { it.boutiqueId == filter.code }
        val validSales = sales.filter { it.status == "VALIDEE" }
        val scopedSales = if (filter == BoutiqueFilter.ALL) validSales else validSales.filter { it.boutiqueId == filter.code }
        val scopedExpenses = if (filter == BoutiqueFilter.ALL) expenses else expenses.filter {
            it.boutiqueId == filter.code || it.boutiqueId == "ALL"
        }

        val todayRev = scopedSales.filter { FormatUtils.isSameDay(it.createdAt, 0) }.sumOf { it.totalAmount }
        val monthRev = scopedSales.filter { FormatUtils.isSameMonth(it.createdAt) }.sumOf { it.totalAmount }
        val totalRev = scopedSales.sumOf { it.totalAmount }
        val totalCost = scopedSales.sumOf { it.totalCost }
        val totalDiscounts = scopedSales.sumOf { it.discount }
        val totalExp = scopedExpenses.sumOf { it.amount }
        val grossMargin = totalRev - totalCost
        val netProfit = grossMargin - totalExp
        val stockVal = scopedProducts.sumOf { it.quantity * it.purchasePrice }
        val available = scopedProducts.count { it.quantity > 0 }
        val outOfStock = scopedProducts.count { it.quantity <= 0 }
        val expiringSoon = scopedProducts.count {
            val d = FormatUtils.parseExpiryDaysFromNow(it.expiryDate)
            d != null && d <= 60
        }

        val b1Sales = validSales.filter { it.boutiqueId == "B1" }
        val b2Sales = validSales.filter { it.boutiqueId == "B2" }
        val b1Rev = b1Sales.sumOf { it.totalAmount }
        val b2Rev = b2Sales.sumOf { it.totalAmount }
        val b1Exp = expenses.filter { it.boutiqueId == "B1" }.sumOf { it.amount }
        val b2Exp = expenses.filter { it.boutiqueId == "B2" }.sumOf { it.amount }
        val b1Profit = b1Sales.sumOf { it.totalAmount - it.totalCost } - b1Exp
        val b2Profit = b2Sales.sumOf { it.totalAmount - it.totalCost } - b2Exp

        val labels = (6 downTo 0).map { FormatUtils.dayShortLabel(it) }
        val dailyRev = (6 downTo 0).map { daysAgo ->
            scopedSales.filter { FormatUtils.isSameDay(it.createdAt, daysAgo) }.sumOf { it.totalAmount }
        }

        return DashboardMetrics(
            todayRevenue = todayRev,
            monthRevenue = monthRev,
            totalExpenses = totalExp,
            grossMargin = grossMargin,
            netProfit = netProfit,
            stockValue = stockVal,
            availableProducts = available,
            outOfStockCount = outOfStock,
            expiringSoonCount = expiringSoon,
            b1Revenue = b1Rev,
            b2Revenue = b2Rev,
            b1Expenses = b1Exp,
            b2Expenses = b2Exp,
            b1Profit = b1Profit,
            b2Profit = b2Profit,
            last7DaysLabels = labels,
            last7DaysRevenue = dailyRev,
            totalDiscounts = totalDiscounts,
            totalCogs = totalCost
        )
    }

    fun computeAlerts(
        products: List<Product>,
        sales: List<Sale>,
        transfers: List<Transfer>,
        inventories: List<InventoryCount>,
        org: Organization?,
        filter: BoutiqueFilter
    ): List<SmartAlert> {
        val alerts = mutableListOf<SmartAlert>()
        val scope = { b: String -> filter == BoutiqueFilter.ALL || b == filter.code }

        products.filter { scope(it.boutiqueId) }.forEach { p ->
            val bName = org?.boutiqueDisplayName(p.boutiqueId) ?: p.boutiqueId
            if (p.quantity <= 0L) {
                alerts.add(
                    SmartAlert(
                        id = "oos_${p.id}",
                        type = AlertType.OUT_OF_STOCK,
                        title = "Rupture : ${p.name}",
                        description = "Stock épuisé dans $bName. Réapprovisionnement requis.",
                        boutiqueId = p.boutiqueId,
                        targetScreen = AppScreen.PRODUCTS,
                        priority = 1
                    )
                )
            } else if (p.quantity <= p.minStock) {
                alerts.add(
                    SmartAlert(
                        id = "low_${p.id}",
                        type = AlertType.LOW_STOCK,
                        title = "Stock bas : ${p.name}",
                        description = "${p.quantity} unité(s) restante(s) (seuil : ${p.minStock}) — $bName.",
                        boutiqueId = p.boutiqueId,
                        targetScreen = AppScreen.PRODUCTS,
                        priority = 2
                    )
                )
            }

            val days = FormatUtils.parseExpiryDaysFromNow(p.expiryDate)
            if (days != null) {
                if (days < 0) {
                    alerts.add(
                        SmartAlert(
                            id = "exp_${p.id}",
                            type = AlertType.EXPIRED,
                            title = "Expiré : ${p.name}",
                            description = "Date d'expiration dépassée (${p.expiryDate}) — $bName.",
                            boutiqueId = p.boutiqueId,
                            targetScreen = AppScreen.PRODUCTS,
                            priority = 1
                        )
                    )
                } else if (days <= 60) {
                    alerts.add(
                        SmartAlert(
                            id = "soon_${p.id}",
                            type = AlertType.EXPIRING_SOON,
                            title = "Expire dans $days j : ${p.name}",
                            description = "Expiration prévue le ${p.expiryDate} — $bName.",
                            boutiqueId = p.boutiqueId,
                            targetScreen = AppScreen.PRODUCTS,
                            priority = 2
                        )
                    )
                }
            }
        }

        transfers.filter { it.status == "EN_ATTENTE" }.forEach { t ->
            alerts.add(
                SmartAlert(
                    id = "tr_${t.id}",
                    type = AlertType.PENDING_TRANSFER,
                    title = "Transfert en attente : ${t.productName}",
                    description = "${t.quantity} u. de ${org?.boutiqueDisplayName(t.fromBoutique) ?: t.fromBoutique} vers ${org?.boutiqueDisplayName(t.toBoutique) ?: t.toBoutique}.",
                    boutiqueId = t.fromBoutique,
                    targetScreen = AppScreen.TRANSFERS,
                    priority = 2
                )
            )
        }

        inventories.filter { it.variance != 0L && scope(it.boutiqueId) }.take(10).forEach { inv ->
            val sign = if (inv.variance > 0) "+" else ""
            alerts.add(
                SmartAlert(
                    id = "inv_${inv.id}",
                    type = AlertType.INVENTORY_VARIANCE,
                    title = "Écart d'inventaire : ${inv.productName}",
                    description = "Système : ${inv.systemQty}, Réel : ${inv.actualQty} (Écart : $sign${inv.variance}).",
                    boutiqueId = inv.boutiqueId,
                    targetScreen = AppScreen.INVENTORY,
                    priority = 2
                )
            )
        }

        sales.filter { scope(it.boutiqueId) }.forEach { s ->
            if (s.status == "ANNULEE") {
                alerts.add(
                    SmartAlert(
                        id = "can_${s.id}",
                        type = AlertType.UNUSUAL_OPERATION,
                        title = "Vente annulée : ${s.receiptNumber}",
                        description = "Montant : ${FormatUtils.money(s.totalAmount, org?.currency ?: "GNF")}. Motif : ${s.cancelReason ?: "Non précisé"}.",
                        boutiqueId = s.boutiqueId,
                        targetScreen = AppScreen.SALES,
                        priority = 1
                    )
                )
            } else if (s.subtotal > 0 && s.discount / s.subtotal > 0.20) {
                val pct = ((s.discount / s.subtotal) * 100).toInt()
                alerts.add(
                    SmartAlert(
                        id = "disc_${s.id}",
                        type = AlertType.UNUSUAL_OPERATION,
                        title = "Remise élevée ($pct%) : ${s.receiptNumber}",
                        description = "Réduction de ${FormatUtils.money(s.discount, org?.currency ?: "GNF")} par ${s.employeeName}.",
                        boutiqueId = s.boutiqueId,
                        targetScreen = AppScreen.SALES,
                        priority = 3
                    )
                )
            }
        }

        return alerts.sortedBy { it.priority }
    }
}
