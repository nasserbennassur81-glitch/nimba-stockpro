package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.BoutiqueFilter
import com.example.data.CartItem
import com.example.data.ExportManager
import com.example.data.FormatUtils
import com.example.data.Organization
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.Sale
import com.example.ui.NimbaUiState
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.BoutiqueFilterBar
import com.example.ui.components.NimbaBadge
import com.example.ui.components.NimbaEmptyState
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
fun SalesScreen(
    state: NimbaUiState,
    isOwner: Boolean,
    onSelectBoutique: (BoutiqueFilter) -> Unit,
    onAddToCart: (Product) -> Unit,
    onUpdateQty: (String, Long) -> Unit,
    onUpdatePrice: (String, Double) -> Unit,
    onClearCart: () -> Unit,
    onSubmitSale: (Double, PaymentMethod, Double, String?, String?) -> Unit,
    onCancelSale: (Sale, String) -> Unit,
    onDismissReceipt: () -> Unit,
    onPostMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var discountStr by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.ESPECES) }
    var paidStr by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var selectedReceipt by remember { mutableStateOf<Sale?>(null) }
    var cancelTarget by remember { mutableStateOf<Sale?>(null) }
    var priceEditItem by remember { mutableStateOf<CartItem?>(null) }

    val availableProducts = remember(state.products, state.boutiqueFilter, search) {
        state.products
            .filter { state.boutiqueFilter == BoutiqueFilter.ALL || it.boutiqueId == state.boutiqueFilter.code }
            .filter {
                if (search.isBlank()) true
                else it.name.contains(search, true) || it.barcode.contains(search, true) || it.reference.contains(search, true)
            }
            .sortedBy { it.name.lowercase() }
    }

    val scopedSales = remember(state.sales, state.boutiqueFilter) {
        state.sales.filter { state.boutiqueFilter == BoutiqueFilter.ALL || it.boutiqueId == state.boutiqueFilter.code }
    }

    val subtotal = state.cart.sumOf { it.lineTotal }
    val discount = (discountStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val total = subtotal - discount

    Column(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        TabRow(
            selectedTabIndex = tab,
            containerColor = NavyBlue,
            contentColor = PureWhite
        ) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text("Caisse (${state.cart.sumOf { it.quantity }})", color = PureWhite) },
                modifier = Modifier.testTag("sales_tab_pos")
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text("Historique (${scopedSales.size})", color = PureWhite) },
                modifier = Modifier.testTag("sales_tab_history")
            )
        }

        BoutiqueFilterBar(
            selected = state.boutiqueFilter,
            b1Name = state.boutiqueName("B1"),
            b2Name = state.boutiqueName("B2"),
            onSelect = onSelectBoutique,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        if (tab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search + Barcode scan
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Rechercher produit ou code-barres") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = RoyalBlue) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("pos_search_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalBlue,
                            modifier = Modifier.size(54.dp).clickable { showScanner = true }.testTag("pos_scan_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Scanner", tint = PureWhite)
                            }
                        }
                    }
                }

                // Quick product picker
                if (availableProducts.isEmpty()) {
                    item {
                        NimbaEmptyState(
                            title = "Aucun produit disponible",
                            subtitle = "Ajoutez des produits dans l'onglet Produits pour démarrer vos ventes."
                        )
                    }
                } else {
                    items(availableProducts.take(12), key = { it.id }) { p ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = p.quantity > 0) { onAddToCart(p) },
                            shape = RoundedCornerShape(12.dp),
                            color = IceBlue,
                            border = BorderStroke(1.dp, BorderBlue)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${state.boutiqueName(p.boutiqueId)} • Stock : ${p.quantity} • Min : ${FormatUtils.money(p.minAllowedPrice, state.currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelBlueText
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        FormatUtils.money(p.salePrice, state.currency),
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = RoyalBlue
                                    )
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(if (p.quantity > 0) RoyalBlue else PaleAzure),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.AddShoppingCart, contentDescription = "Ajouter", tint = PureWhite, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Cart Checkout Card
                if (state.cart.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(2.dp, RoyalBlue)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Panier en cours", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                                    TextButton(onClick = onClearCart) { Text("Vider") }
                                }

                                state.cart.forEach { item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(IceBlue)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.product.name, style = MaterialTheme.typography.labelLarge, color = NavyBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    "PU : ${FormatUtils.money(item.unitPrice, state.currency)} (min ${FormatUtils.money(item.product.minAllowedPrice, state.currency)})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = RoyalBlue,
                                                    modifier = Modifier.clickable { priceEditItem = item }
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { onUpdateQty(item.product.id, -1) }) {
                                                    Icon(Icons.Rounded.Remove, contentDescription = "Diminuer", tint = NavyBlue)
                                                }
                                                Text(item.quantity.toString(), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = NavyBlue)
                                                IconButton(onClick = { onUpdateQty(item.product.id, 1) }) {
                                                    Icon(Icons.Rounded.Add, contentDescription = "Augmenter", tint = RoyalBlue)
                                                }
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            Text(
                                                FormatUtils.money(item.lineTotal, state.currency),
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold,
                                                color = NavyBlue
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = BorderBlue)

                                OutlinedTextField(
                                    value = discountStr,
                                    onValueChange = { discountStr = it },
                                    label = { Text("Réduction (${state.currency})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Mode de paiement", style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PaymentMethod.entries.forEach { method ->
                                        FilterChip(
                                            selected = paymentMethod == method,
                                            onClick = { paymentMethod = method },
                                            label = { Text(method.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NavyBlue,
                                                selectedLabelColor = PureWhite,
                                                containerColor = IceBlue,
                                                labelColor = NavyBlue
                                            )
                                        )
                                    }
                                }

                                if (paymentMethod == PaymentMethod.PARTIEL) {
                                    OutlinedTextField(
                                        value = paidStr,
                                        onValueChange = { paidStr = it },
                                        label = { Text("Montant versé maintenant (${state.currency})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (paymentMethod == PaymentMethod.CREDIT || paymentMethod == PaymentMethod.PARTIEL || customerName.isNotBlank()) {
                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = { customerName = it },
                                        label = { Text("Nom du client${if (paymentMethod != PaymentMethod.ESPECES && paymentMethod != PaymentMethod.MOBILE) " *" else ""}") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customerPhone,
                                        onValueChange = { customerPhone = it },
                                        label = { Text("Téléphone client") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Surface(shape = RoundedCornerShape(12.dp), color = SkyBlueLight, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Sous-total", color = SteelBlueText, style = MaterialTheme.typography.bodySmall)
                                            Text(FormatUtils.money(subtotal, state.currency), fontFamily = JetBrainsMono, color = NavyBlue)
                                        }
                                        if (discount > 0) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Réduction", color = SteelBlueText, style = MaterialTheme.typography.bodySmall)
                                                Text("-${FormatUtils.money(discount, state.currency)}", fontFamily = JetBrainsMono, color = NavyBlue)
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("TOTAL À PAYER", fontWeight = FontWeight.ExtraBold, color = NavyBlue)
                                            Text(FormatUtils.money(total, state.currency), fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = RoyalBlue)
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        onSubmitSale(
                                            discount,
                                            paymentMethod,
                                            paidStr.toDoubleOrNull() ?: total,
                                            customerName.takeIf { it.isNotBlank() },
                                            customerPhone.takeIf { it.isNotBlank() }
                                        )
                                        discountStr = ""
                                        paidStr = ""
                                        customerName = ""
                                        customerPhone = ""
                                    },
                                    enabled = !state.isBusy,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("validate_sale_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
                                ) {
                                    Text("Valider la vente & générer le reçu", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Historique
            if (scopedSales.isEmpty()) {
                NimbaEmptyState(
                    title = "Aucune vente enregistrée",
                    subtitle = "Validez votre première transaction depuis l'onglet Caisse."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(scopedSales, key = { it.id }) { sale ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { selectedReceipt = sale },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = IceBlue),
                            border = BorderStroke(1.dp, if (sale.status == "ANNULEE") NavyBlue else BorderBlue)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = RoyalBlue)
                                        Text(sale.receiptNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = NavyBlue)
                                    }
                                    NimbaBadge(text = if (sale.status == "ANNULEE") "ANNULÉE" else "VALIDÉE", strong = sale.status == "ANNULEE")
                                }
                                Text(
                                    "${state.boutiqueName(sale.boutiqueId)} • ${sale.employeeName} • ${FormatUtils.formatTimestamp(sale.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelBlueText
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(PaymentMethod.fromCode(sale.paymentMethod).label, style = MaterialTheme.typography.labelMedium, color = RoyalBlue)
                                    Text(FormatUtils.money(sale.totalAmount, state.currency), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = NavyBlue)
                                }
                                if (sale.creditBalance > 0) {
                                    Text("Crédit restant : ${FormatUtils.money(sale.creditBalance, state.currency)} (${sale.customerName ?: "Client"})", style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                                }
                                if (!sale.cancelReason.isNullOrBlank()) {
                                    Text("Motif annulation : ${sale.cancelReason}", style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { selectedReceipt = sale }, modifier = Modifier.weight(1f)) {
                                        Text("Reçu")
                                    }
                                    if (isOwner && sale.status == "VALIDEE") {
                                        OutlinedButton(
                                            onClick = { cancelTarget = sale },
                                            border = BorderStroke(1.dp, DeepNavy),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.Cancel, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Annuler", color = DeepNavy)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Barcode scanner in POS
    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                showScanner = false
                val found = state.products.firstOrNull { it.barcode.equals(code, ignoreCase = true) }
                if (found != null) {
                    onAddToCart(found)
                    onPostMessage("${found.name} ajouté au panier.")
                } else {
                    search = code
                    onPostMessage("Aucun produit trouvé pour le code $code.")
                }
            },
            onDismiss = { showScanner = false }
        )
    }

    // Edit unit price enforcing minAllowedPrice
    priceEditItem?.let { ci ->
        var priceText by remember { mutableStateOf(ci.unitPrice.toLong().toString()) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { priceEditItem = null },
            containerColor = PureWhite,
            title = { Text("Modifier prix unitaire", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ci.product.name, fontWeight = FontWeight.Bold, color = NavyBlue)
                    Text("Prix minimum autorisé : ${FormatUtils.money(ci.product.minAllowedPrice, state.currency)}", style = MaterialTheme.typography.bodySmall, color = RoyalBlue)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; err = null },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = err != null,
                        supportingText = err?.let { { Text(it, color = DeepNavy) } }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = priceText.toDoubleOrNull() ?: 0.0
                    if (v < ci.product.minAllowedPrice) {
                        err = "Interdit : inférieur au prix minimum autorisé."
                    } else {
                        onUpdatePrice(ci.product.id, v)
                        priceEditItem = null
                    }
                }) { Text("Appliquer") }
            },
            dismissButton = { TextButton(onClick = { priceEditItem = null }) { Text("Annuler") } }
        )
    }

    // Cancel sale dialog (Owner only)
    cancelTarget?.let { sale ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            containerColor = PureWhite,
            title = { Text("Annuler la vente ${sale.receiptNumber}", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cette opération restaure le stock et sera enregistrée de façon permanente dans l'audit.", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Motif obligatoire *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelSale(sale, reason)
                        cancelTarget = null
                    },
                    enabled = reason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                ) { Text("Confirmer l'annulation") }
            },
            dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text("Fermer") } }
        )
    }

    // Auto Receipt dialog after checkout OR from history
    val activeReceipt = selectedReceipt ?: state.lastCompletedSale
    if (activeReceipt != null && state.organization != null) {
        ReceiptDialog(
            org = state.organization,
            sale = activeReceipt,
            onShareText = { ExportManager.shareReceiptText(context, state.organization, activeReceipt) },
            onExportPdf = {
                ExportManager.exportReceiptPdf(context, state.organization, activeReceipt)
                    .onFailure { onPostMessage("Erreur export PDF : ${it.localizedMessage}") }
            },
            onDismiss = {
                selectedReceipt = null
                onDismissReceipt()
            }
        )
    }
}

@Composable
private fun ReceiptDialog(
    org: Organization,
    sale: Sale,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = PureWhite) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyBlue)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(org.businessName, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                    Text("Reçu ${sale.receiptNumber} • ${org.boutiqueDisplayName(sale.boutiqueId)}", style = MaterialTheme.typography.bodySmall, color = SkyBlueLight)
                }
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Date : ${FormatUtils.formatTimestamp(sale.createdAt)}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    Text("Vendeur : ${sale.employeeName}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    if (!sale.customerName.isNullOrBlank()) {
                        Text("Client : ${sale.customerName}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    }
                    HorizontalDivider(color = BorderBlue)
                    sale.parsedItems().forEach { line ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${line.qty}x ${line.productName}", style = MaterialTheme.typography.bodyMedium, color = NavyBlue, modifier = Modifier.weight(1f))
                            Text(FormatUtils.money(line.qty * line.unitPrice, org.currency), fontFamily = JetBrainsMono, fontSize = 12.sp, color = NavyBlue)
                        }
                    }
                    HorizontalDivider(color = BorderBlue)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOTAL TTC", fontWeight = FontWeight.Bold, color = NavyBlue)
                        Text(FormatUtils.money(sale.totalAmount, org.currency), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = RoyalBlue)
                    }
                    Text("Payé : ${FormatUtils.money(sale.amountPaid, org.currency)} • Reste : ${FormatUtils.money(sale.creditBalance, org.currency)}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)

                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onShareText, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Partager")
                        }
                        Button(onClick = onExportPdf, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Fermer")
                    }
                }
            }
        }
    }
}
