package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BoutiqueFilter
import com.example.data.CustomerCredit
import com.example.data.ExpenseCategory
import com.example.data.FormatUtils
import com.example.data.Product
import com.example.data.Supplier
import com.example.data.Transfer
import com.example.ui.NimbaUiState
import com.example.ui.components.BoutiqueFilterBar
import com.example.ui.components.ExpenseBreakdownBars
import com.example.ui.components.NimbaBadge
import com.example.ui.components.NimbaEmptyState
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SteelBlueText

@Composable
fun TransfersScreen(
    state: NimbaUiState,
    isOwner: Boolean,
    onRequestTransfer: (Product, String, Long, String?) -> Unit,
    onValidateTransfer: (Transfer, Boolean) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Transferts inter-boutiques", style = MaterialTheme.typography.headlineSmall, color = NavyBlue)
                Text("${state.transfers.count { it.status == "EN_ATTENTE" }} en attente de validation", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
            }
            Button(onClick = { showForm = true }, enabled = state.products.isNotEmpty()) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text("Nouveau")
            }
        }

        if (state.transfers.isEmpty()) {
            NimbaEmptyState(
                title = "Aucun transfert enregistré",
                subtitle = "Transférez facilement des marchandises entre ${state.boutiqueName("B1")} et ${state.boutiqueName("B2")} avec traçabilité.",
                actionLabel = if (state.products.isNotEmpty()) "Créer un transfert" else null,
                onAction = if (state.products.isNotEmpty()) ({ showForm = true }) else null
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.transfers, key = { it.id }) { t ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = IceBlue),
                        border = BorderStroke(1.dp, if (t.status == "EN_ATTENTE") RoyalBlue else BorderBlue)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(t.productName, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                                NimbaBadge(text = t.status.replace("_", " "), strong = t.status == "EN_ATTENTE" || t.status == "REFUSEE")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = RoyalBlue)
                                Text(
                                    "${state.boutiqueName(t.fromBoutique)} → ${state.boutiqueName(t.toBoutique)} • ${t.quantity} unité(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NavyBlue
                                )
                            }
                            Text(FormatUtils.formatTimestamp(t.createdAt), style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                            if (!t.notes.isNullOrBlank()) {
                                Text("Note : ${t.notes}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                            }
                            if (isOwner && t.status == "EN_ATTENTE") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onValidateTransfer(t, false) }, modifier = Modifier.weight(1f)) {
                                        Text("Refuser", color = DeepNavy)
                                    }
                                    Button(onClick = { onValidateTransfer(t, true) }, modifier = Modifier.weight(1f)) {
                                        Text("Valider")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm && state.products.isNotEmpty()) {
        var selectedProd by remember { mutableStateOf(state.products.first()) }
        var qtyStr by remember { mutableStateOf("1") }
        var notes by remember { mutableStateOf("") }
        val targetBoutique = if (selectedProd.boutiqueId == "B1") "B2" else "B1"

        AlertDialog(
            onDismissRequest = { showForm = false },
            containerColor = PureWhite,
            title = { Text("Demander un transfert", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sélectionner le produit source", style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.products.filter { it.quantity > 0 }.forEach { p ->
                            FilterChip(
                                selected = selectedProd.id == p.id,
                                onClick = { selectedProd = p },
                                label = { Text("${p.name} (${p.boutiqueId}: ${p.quantity})", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyBlue, selectedLabelColor = PureWhite)
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = SkyBlueLight, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Direction : ${state.boutiqueName(selectedProd.boutiqueId)} → ${state.boutiqueName(targetBoutique)}",
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it.filter(Char::isDigit) },
                        label = { Text("Quantité (max ${selectedProd.quantity})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Note optionnelle") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = qtyStr.toLongOrNull() ?: 0L
                    if (qty > 0 && qty <= selectedProd.quantity) {
                        onRequestTransfer(selectedProd, targetBoutique, qty, notes.takeIf { it.isNotBlank() })
                        showForm = false
                    }
                }) { Text("Envoyer") }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Annuler") } }
        )
    }
}

@Composable
fun SuppliersScreen(
    state: NimbaUiState,
    onSaveSupplier: (String, String, String, String?) -> Unit,
    onPayDebt: (Supplier, Double) -> Unit,
    onRecordPurchase: (Supplier, Product, Long, Double, Double, String?) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var showAddSupplier by remember { mutableStateOf(false) }
    var showAddPurchase by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<Supplier?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        TabRow(selectedTabIndex = tab, containerColor = NavyBlue, contentColor = PureWhite) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Fournisseurs (${state.suppliers.size})", color = PureWhite) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Achats (${state.purchases.size})", color = PureWhite) })
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (tab == 0) "Dettes totales : ${FormatUtils.money(state.suppliers.sumOf { it.debtRemaining }, state.currency)}"
                else "Entrées stock validées",
                style = MaterialTheme.typography.titleSmall,
                color = NavyBlue
            )
            Button(onClick = { if (tab == 0) showAddSupplier = true else showAddPurchase = true }) {
                Text(if (tab == 0) "+ Fournisseur" else "+ Achat")
            }
        }

        if (tab == 0) {
            if (state.suppliers.isEmpty()) {
                NimbaEmptyState(title = "Aucun fournisseur", subtitle = "Enregistrez vos fournisseurs pour suivre les achats et dettes restantes.", actionLabel = "Ajouter un fournisseur", onAction = { showAddSupplier = true })
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.suppliers, key = { it.id }) { s ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.name, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                                    NimbaBadge(text = if (s.debtRemaining > 0) "DETTE ACTIVE" else "SOLDÉ", strong = s.debtRemaining > 0)
                                }
                                Text("${s.phone} • ${s.address}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                                Text(
                                    "Total achats : ${FormatUtils.money(s.totalPurchased, state.currency)} • Payé : ${FormatUtils.money(s.totalPaid, state.currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NavyBlue
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Dette : ${FormatUtils.money(s.debtRemaining, state.currency)}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = RoyalBlue)
                                    if (s.debtRemaining > 0) {
                                        OutlinedButton(onClick = { payTarget = s }) { Text("Régler") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (state.purchases.isEmpty()) {
                NimbaEmptyState(title = "Aucun achat enregistré", subtitle = "Chaque achat validé incrémente automatiquement le stock du produit concerné.")
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.purchases, key = { it.id }) { p ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${p.productName} (+${p.quantity})", style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                                    NimbaBadge(text = state.boutiqueName(p.boutiqueId))
                                }
                                Text("Fournisseur : ${p.supplierName} • ${FormatUtils.formatTimestamp(p.createdAt)}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                                Text("Total : ${FormatUtils.money(p.totalAmount, state.currency)} • Payé : ${FormatUtils.money(p.amountPaid, state.currency)}", fontFamily = JetBrainsMono, fontSize = 12.sp, color = RoyalBlue)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSupplier) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSupplier = false },
            containerColor = PureWhite,
            title = { Text("Nouveau fournisseur", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Adresse") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveSupplier(name, phone, address, notes.takeIf { it.isNotBlank() })
                        showAddSupplier = false
                    }
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showAddSupplier = false }) { Text("Annuler") } }
        )
    }

    if (showAddPurchase && state.suppliers.isNotEmpty() && state.products.isNotEmpty()) {
        var selSup by remember { mutableStateOf(state.suppliers.first()) }
        var selProd by remember { mutableStateOf(state.products.first()) }
        var qtyStr by remember { mutableStateOf("10") }
        var unitStr by remember { mutableStateOf(selProd.purchasePrice.toLong().toString()) }
        var paidStr by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPurchase = false },
            containerColor = PureWhite,
            title = { Text("Enregistrer un achat / entrée stock", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fournisseur :", style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.suppliers.forEach { s ->
                            FilterChip(selected = selSup.id == s.id, onClick = { selSup = s }, label = { Text(s.name, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Text("Produit :", style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.products.forEach { p ->
                            FilterChip(selected = selProd.id == p.id, onClick = { selProd = p; unitStr = p.purchasePrice.toLong().toString() }, label = { Text("${p.name} (${p.boutiqueId})", style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it.filter(Char::isDigit) }, label = { Text("Quantité reçue") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = unitStr, onValueChange = { unitStr = it }, label = { Text("Coût unitaire (${state.currency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = paidStr, onValueChange = { paidStr = it }, label = { Text("Montant payé (${state.currency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Référence / Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = qtyStr.toLongOrNull() ?: 0L
                    val cost = unitStr.toDoubleOrNull() ?: 0.0
                    val paid = paidStr.toDoubleOrNull() ?: (qty * cost)
                    if (qty > 0) {
                        onRecordPurchase(selSup, selProd, qty, cost, paid, notes.takeIf { it.isNotBlank() })
                        showAddPurchase = false
                    }
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { showAddPurchase = false }) { Text("Annuler") } }
        )
    }

    payTarget?.let { sup ->
        var amtStr by remember { mutableStateOf(sup.debtRemaining.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { payTarget = null },
            containerColor = PureWhite,
            title = { Text("Règlement — ${sup.name}", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dette restante : ${FormatUtils.money(sup.debtRemaining, state.currency)}", color = SteelBlueText)
                    OutlinedTextField(value = amtStr, onValueChange = { amtStr = it }, label = { Text("Montant réglé") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amtStr.toDoubleOrNull() ?: 0.0
                    if (v > 0 && v <= sup.debtRemaining) {
                        onPayDebt(sup, v)
                        payTarget = null
                    }
                }) { Text("Confirmer") }
            },
            dismissButton = { TextButton(onClick = { payTarget = null }) { Text("Annuler") } }
        )
    }
}

@Composable
fun ExpensesScreen(
    state: NimbaUiState,
    onSelectBoutique: (BoutiqueFilter) -> Unit,
    onAddExpense: (String, ExpenseCategory, String, Double) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    val scoped = remember(state.expenses, state.boutiqueFilter) {
        state.expenses.filter { state.boutiqueFilter == BoutiqueFilter.ALL || it.boutiqueId == state.boutiqueFilter.code || it.boutiqueId == "ALL" }
    }
    val breakdown = remember(scoped) {
        ExpenseCategory.entries.map { cat ->
            cat.label to scoped.filter { it.category == cat.code }.sumOf { it.amount }
        }.filter { it.second > 0 }
    }
    val m = state.metrics

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PureWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Dépenses & Bénéfices", style = MaterialTheme.typography.headlineSmall, color = NavyBlue)
                Button(onClick = { showForm = true }) { Text("+ Dépense") }
            }
        }
        item {
            BoutiqueFilterBar(selected = state.boutiqueFilter, b1Name = state.boutiqueName("B1"), b2Name = state.boutiqueName("B2"), onSelect = onSelectBoutique)
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Analyse financière consolidée", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    FinLine("Chiffre d'affaires", FormatUtils.money(m.grossMargin + m.totalCogs, state.currency), SkyBlueLight)
                    FinLine("Coût d'achat marchandises", "-${FormatUtils.money(m.totalCogs, state.currency)}", SkyBlueLight)
                    FinLine("Réductions accordées", FormatUtils.money(m.totalDiscounts, state.currency), SkyBlueLight)
                    HorizontalDivider(color = SkyBlueLight.copy(alpha = 0.3f))
                    FinLine("Marge brute", FormatUtils.money(m.grossMargin, state.currency), PureWhite, true)
                    FinLine("Dépenses d'exploitation", "-${FormatUtils.money(m.totalExpenses, state.currency)}", SkyBlueLight)
                    HorizontalDivider(color = SkyBlueLight.copy(alpha = 0.5f))
                    FinLine("BÉNÉFICE NET ESTIMÉ", FormatUtils.money(m.netProfit, state.currency), PureWhite, true)
                }
            }
        }
        if (breakdown.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderBlue)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Répartition des charges", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                        ExpenseBreakdownBars(entries = breakdown, currency = state.currency)
                    }
                }
            }
        }
        if (scoped.isEmpty()) {
            item {
                NimbaEmptyState(title = "Aucune dépense enregistrée", subtitle = "Suivez transport, loyer, électricité, salaires, entretien et autres charges.", actionLabel = "Ajouter une dépense", onAction = { showForm = true })
            }
        } else {
            items(scoped, key = { it.id }) { e ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.description, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.SemiBold)
                            Text("${ExpenseCategory.fromCode(e.category).label} • ${state.boutiqueName(e.boutiqueId)} • ${e.dateLabel}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                        }
                        Text(FormatUtils.money(e.amount, state.currency), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = RoyalBlue)
                    }
                }
            }
        }
    }

    if (showForm) {
        var cat by remember { mutableStateOf(ExpenseCategory.TRANSPORT) }
        var boutique by remember { mutableStateOf("B1") }
        var desc by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showForm = false },
            containerColor = PureWhite,
            title = { Text("Nouvelle dépense", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseCategory.entries.forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("B1" to state.boutiqueName("B1"), "B2" to state.boutiqueName("B2"), "ALL" to "Commune").forEach { (code, lbl) ->
                            FilterChip(selected = boutique == code, onClick = { boutique = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description *") }, singleLine = true)
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Montant (${state.currency}) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (desc.isNotBlank() && amt > 0) {
                        onAddExpense(boutique, cat, desc, amt)
                        showForm = false
                    }
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun FinLine(label: String, value: String, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall, color = color)
        Text(value, fontFamily = JetBrainsMono, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, fontSize = if (bold) 14.sp else 12.sp, color = color)
    }
}

@Composable
fun CustomersScreen(
    state: NimbaUiState,
    onRecordPayment: (CustomerCredit, Double) -> Unit
) {
    var payTarget by remember { mutableStateOf<CustomerCredit?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(PureWhite).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Crédits clients", style = MaterialTheme.typography.headlineSmall, color = NavyBlue)
        Surface(shape = RoundedCornerShape(14.dp), color = SkyBlueLight, border = BorderStroke(1.dp, BorderBlue), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Total restant à encaisser", style = MaterialTheme.typography.labelMedium, color = SteelBlueText)
                Text(FormatUtils.money(state.customers.sumOf { it.balance }, state.currency), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = NavyBlue)
            }
        }
        if (state.customers.isEmpty()) {
            NimbaEmptyState(title = "Aucun crédit client en cours", subtitle = "Les ventes en paiement partiel ou à crédit créent automatiquement un suivi ici.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.customers, key = { it.id }) { c ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                                Text("${c.phone} • ${state.boutiqueName(c.boutiqueId)}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                                Text("Reste : ${FormatUtils.money(c.balance, state.currency)}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = RoyalBlue)
                            }
                            if (c.balance > 0) {
                                Button(onClick = { payTarget = c }) { Text("Encaisser") }
                            } else {
                                NimbaBadge("SOLDÉ")
                            }
                        }
                    }
                }
            }
        }
    }

    payTarget?.let { c ->
        var amtStr by remember { mutableStateOf(c.balance.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { payTarget = null },
            containerColor = PureWhite,
            title = { Text("Encaisser — ${c.name}", color = NavyBlue) },
            text = {
                OutlinedTextField(value = amtStr, onValueChange = { amtStr = it }, label = { Text("Montant encaissé (max ${c.balance.toLong()})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    val v = amtStr.toDoubleOrNull() ?: 0.0
                    if (v > 0 && v <= c.balance) {
                        onRecordPayment(c, v)
                        payTarget = null
                    }
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { payTarget = null }) { Text("Annuler") } }
        )
    }
}
