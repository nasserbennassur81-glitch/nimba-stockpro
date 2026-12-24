package com.example

import com.example.data.AlertType
import com.example.data.BoutiqueFilter
import com.example.data.BusinessAnalytics
import com.example.data.CartItem
import com.example.data.Expense
import com.example.data.FormatUtils
import com.example.data.Organization
import com.example.data.Product
import com.example.data.Sale
import com.example.data.SecurityUtils
import com.example.data.Transfer
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class NimbaBusinessLogicTest {

    @Test
    fun pinHashingVerifiesCorrectPinAndRejectsWrongPin() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPin("2580", salt)
        assertTrue(SecurityUtils.verifyPin("2580", salt, hash))
        assertFalse(SecurityUtils.verifyPin("0000", salt, hash))
    }

    @Test
    fun cartFlagsPriceBelowMinimumAllowed() {
        val p = Product(id = "p1", name = "Sucre", purchasePrice = 100.0, salePrice = 150.0, minAllowedPrice = 130.0, quantity = 10)
        assertTrue(CartItem(p, 1, 120.0).isBelowMinPrice)
        assertFalse(CartItem(p, 1, 130.0).isBelowMinPrice)
        assertFalse(CartItem(p, 2, 150.0).isBelowMinPrice)
    }

    @Test
    fun analyticsSeparatesTwoBoutiquesAndComputesNetProfit() {
        val now = Timestamp.now()
        val products = listOf(
            Product(id = "1", name = "Riz", boutiqueId = "B1", purchasePrice = 100.0, salePrice = 150.0, minAllowedPrice = 120.0, quantity = 0, minStock = 5),
            Product(id = "2", name = "Huile", boutiqueId = "B2", purchasePrice = 200.0, salePrice = 280.0, minAllowedPrice = 240.0, quantity = 10, minStock = 3)
        )
        val sales = listOf(
            Sale(id = "s1", boutiqueId = "B1", status = "VALIDEE", totalAmount = 1500.0, totalCost = 1000.0, createdAt = now),
            Sale(id = "s2", boutiqueId = "B2", status = "VALIDEE", totalAmount = 2800.0, totalCost = 2000.0, createdAt = now),
            Sale(id = "s3", boutiqueId = "B1", status = "ANNULEE", totalAmount = 500.0, totalCost = 300.0, createdAt = now)
        )
        val expenses = listOf(
            Expense(id = "e1", boutiqueId = "B1", amount = 200.0),
            Expense(id = "e2", boutiqueId = "B2", amount = 300.0)
        )

        val all = BusinessAnalytics.computeMetrics(products, sales, expenses, BoutiqueFilter.ALL)
        assertEquals(4300.0, all.todayRevenue, 0.01)
        assertEquals(1300.0, all.grossMargin, 0.01)
        assertEquals(500.0, all.totalExpenses, 0.01)
        assertEquals(800.0, all.netProfit, 0.01)
        assertEquals(1, all.outOfStockCount)
        assertEquals(1500.0, all.b1Revenue, 0.01)
        assertEquals(2800.0, all.b2Revenue, 0.01)

        val b1Only = BusinessAnalytics.computeMetrics(products, sales, expenses, BoutiqueFilter.B1)
        assertEquals(1500.0, b1Only.todayRevenue, 0.01)
        assertEquals(300.0, b1Only.netProfit, 0.01)
    }

    @Test
    fun alertsDetectOutOfStockExpiringSoonAndPendingTransfers() {
        val soonCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 30) }
        val soonStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(soonCal.time)
        val products = listOf(
            Product(id = "p1", name = "Lait", boutiqueId = "B1", quantity = 0, minStock = 5, expiryDate = soonStr)
        )
        val transfers = listOf(
            Transfer(id = "t1", productName = "Lait", fromBoutique = "B2", toBoutique = "B1", quantity = 5, status = "EN_ATTENTE")
        )
        val alerts = BusinessAnalytics.computeAlerts(products, emptyList(), transfers, emptyList(), Organization(), BoutiqueFilter.ALL)
        assertTrue(alerts.any { it.type == AlertType.OUT_OF_STOCK })
        assertTrue(alerts.any { it.type == AlertType.EXPIRING_SOON })
        assertTrue(alerts.any { it.type == AlertType.PENDING_TRANSFER })
    }

    @Test
    fun moneyFormattingWorksForGnf() {
        val formatted = FormatUtils.money(150000.0, "GNF")
        assertTrue(formatted.contains("150"))
        assertTrue(formatted.endsWith("GNF"))
    }
}
