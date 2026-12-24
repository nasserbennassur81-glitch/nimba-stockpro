package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppScreen
import com.example.data.FormatUtils
import com.example.ui.NimbaUiState
import com.example.ui.components.BoutiqueFilterBar
import com.example.ui.components.DualBoutiqueBarChart
import com.example.ui.components.NimbaBadge
import com.example.ui.components.NimbaKpiCard
import com.example.ui.components.RevenueTrendChart
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PaleAzure
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SteelBlueText

@Composable
fun DashboardScreen(
    state: NimbaUiState,
    onSelectBoutique: (com.example.data.BoutiqueFilter) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onQuickScan: () -> Unit
) {
    val m = state.metrics
    val cur = state.currency
    val bannerPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_boutique_banner_1798112620333)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Navy Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(NavyBlue)
            ) {
                AsyncImage(
                    model = R.drawable.img_boutique_banner_1798112620333,
                    contentDescription = null,
                    placeholder = bannerPreview,
                    error = bannerPreview,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.5f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(DeepNavy.copy(alpha = 0.45f), NavyBlue.copy(alpha = 0.90f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.organization?.businessName ?: "Nimba StockPro",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tableau de bord central • ${FormatUtils.todayDisplay()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SkyBlueLight
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PureWhite.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SkyBlueLight.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.isOnline) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                    contentDescription = "Statut réseau",
                                    tint = PureWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (state.isOnline) "Synchronisé" else "Hors ligne",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "Chiffre d'affaires du jour",
                                style = MaterialTheme.typography.labelMedium,
                                color = SkyBlueLight
                            )
                            Text(
                                text = FormatUtils.money(m.todayRevenue, cur),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = PureWhite
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Bénéfice net estimé",
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyBlueLight
                            )
                            Text(
                                text = FormatUtils.money(m.netProfit, cur),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = PureWhite
                            )
                        }
                    }
                }
            }
        }

        // Boutique Filter Chips
        item {
            BoutiqueFilterBar(
                selected = state.boutiqueFilter,
                b1Name = state.boutiqueName("B1"),
                b2Name = state.boutiqueName("B2"),
                onSelect = onSelectBoutique,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.PointOfSale,
                    label = "Vente",
                    tag = "quick_sale",
                    onClick = { onNavigate(AppScreen.SALES) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.QrCodeScanner,
                    label = "Scanner",
                    tag = "quick_scan",
                    onClick = onQuickScan,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.AddBox,
                    label = "Produit",
                    tag = "quick_product",
                    onClick = { onNavigate(AppScreen.PRODUCTS) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.SwapHoriz,
                    label = "Transfert",
                    tag = "quick_transfer",
                    onClick = { onNavigate(AppScreen.TRANSFERS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // KPI Grid 2x3
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NimbaKpiCard(
                        title = "CA du mois",
                        value = FormatUtils.compactNumber(m.monthRevenue) + " $cur",
                        subtitle = "${state.sales.count { it.status == "VALIDEE" }} vente(s)",
                        icon = Icons.Rounded.CalendarMonth,
                        highlighted = true,
                        modifier = Modifier.weight(1f)
                    )
                    NimbaKpiCard(
                        title = "Dépenses totales",
                        value = FormatUtils.compactNumber(m.totalExpenses) + " $cur",
                        subtitle = "${state.expenses.size} charge(s)",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NimbaKpiCard(
                        title = "Marge brute",
                        value = FormatUtils.compactNumber(m.grossMargin) + " $cur",
                        subtitle = "Coût : ${FormatUtils.compactNumber(m.totalCogs)}",
                        icon = Icons.Outlined.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    NimbaKpiCard(
                        title = "Valeur du stock",
                        value = FormatUtils.compactNumber(m.stockValue) + " $cur",
                        subtitle = "${m.availableProducts} réf. dispo",
                        icon = Icons.Outlined.Inventory2,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NimbaKpiCard(
                        title = "En rupture",
                        value = "${m.outOfStockCount}",
                        subtitle = "À réapprovisionner",
                        icon = Icons.Outlined.WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    NimbaKpiCard(
                        title = "Bientôt expirés",
                        value = "${m.expiringSoonCount}",
                        subtitle = "Échéance ≤ 60 j",
                        icon = Icons.Outlined.NotificationsActive,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Smart Alerts strip
        if (state.alerts.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigate(AppScreen.ALERTS) }
                        .testTag("dashboard_alerts_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SkyBlueLight),
                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(NavyBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.alerts.size} alerte(s) intelligente(s) active(s)",
                                style = MaterialTheme.typography.titleSmall,
                                color = NavyBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.alerts.first().title,
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelBlueText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Voir", tint = NavyBlue)
                    }
                }
            }
        }

        // Dual Boutique Bar Chart
        item {
            DualBoutiqueBarChart(
                b1Label = state.boutiqueName("B1"),
                b2Label = state.boutiqueName("B2"),
                b1Revenue = m.b1Revenue,
                b2Revenue = m.b2Revenue,
                b1Expenses = m.b1Expenses,
                b2Expenses = m.b2Expenses,
                currency = cur,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 7-Day Trend Line Chart
        item {
            RevenueTrendChart(
                labels = m.last7DaysLabels,
                values = m.last7DaysRevenue,
                currency = cur,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Recent Sales preview
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ventes récentes", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                        Text(
                            text = "Tout voir",
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalBlue,
                            modifier = Modifier.clickable { onNavigate(AppScreen.SALES) }.padding(4.dp)
                        )
                    }
                    if (state.sales.isEmpty()) {
                        Text(
                            "Aucune vente enregistrée pour l'instant. Ajoutez vos produits puis ouvrez la caisse.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelBlueText
                        )
                    } else {
                        state.sales.take(4).forEach { sale ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(IceBlue)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sale.receiptNumber, style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                                    Text(
                                        "${state.boutiqueName(sale.boutiqueId)} • ${sale.employeeName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelBlueText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        FormatUtils.money(sale.totalAmount, cur),
                                        fontFamily = JetBrainsMono,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyBlue
                                    )
                                    NimbaBadge(
                                        text = if (sale.status == "ANNULEE") "ANNULÉE" else "VALIDÉE",
                                        strong = sale.status == "ANNULEE"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = IceBlue,
        border = BorderStroke(1.dp, PaleAzure)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RoyalBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = PureWhite, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NavyBlue,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
