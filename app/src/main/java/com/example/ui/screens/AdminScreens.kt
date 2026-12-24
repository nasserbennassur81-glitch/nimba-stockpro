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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlertType
import com.example.data.AppScreen
import com.example.data.BoutiqueFilter
import com.example.data.Employee
import com.example.data.ExportManager
import com.example.data.FormatUtils
import com.example.data.Product
import com.example.data.ReportPeriod
import com.example.ui.NimbaUiState
import com.example.ui.components.BoutiqueFilterBar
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
fun AlertsScreen(
    state: NimbaUiState,
    onSelectBoutique: (BoutiqueFilter) -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    var selectedType by remember { mutableStateOf<AlertType?>(null) }
    val filtered = remember(state.alerts, selectedType) {
        if (selectedType == null) state.alerts else state.alerts.filter { it.type == selectedType }
    }

    Column(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Alertes intelligentes", style = MaterialTheme.typography.headlineSmall, color = NavyBlue)
            BoutiqueFilterBar(selected = state.boutiqueFilter, b1Name = state.boutiqueName("B1"), b2Name = state.boutiqueName("B2"), onSelect = onSelectBoutique)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("Toutes (${state.alerts.size})", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyBlue, selectedLabelColor = PureWhite)
                )
                AlertType.entries.forEach { t ->
                    val cnt = state.alerts.count { it.type == t }
                    if (cnt > 0) {
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text("${t.label} ($cnt)", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            NimbaEmptyState(
                title = "Aucune alerte active",
                subtitle = "Vos stocks, dates d'expiration, inventaires et transferts sont sous contrôle."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { alert ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onNavigate(alert.targetScreen) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (alert.priority == 1) SkyBlueLight else IceBlue),
                        border = BorderStroke(1.dp, if (alert.priority == 1) NavyBlue else BorderBlue)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(if (alert.priority == 1) NavyBlue else RoyalBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                NimbaBadge(text = alert.type.label.uppercase(), strong = alert.priority == 1)
                                Text(alert.title, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                                Text(alert.description, style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Ouvrir", tint = NavyBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmployeesScreen(
    state: NimbaUiState,
    onSaveEmployee: (
        existingId: String?, name: String, email: String, phone: String,
        boutiqueAccess: String, active: Boolean, canSell: Boolean,
        canManageProducts: Boolean, canManagePurchases: Boolean,
        canManageExpenses: Boolean, canDoInventory: Boolean,
        canViewReports: Boolean, canTransfer: Boolean
    ) -> Unit
) {
    var editing by remember { mutableStateOf<Employee?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Gestion des employés", style = MaterialTheme.typography.headlineSmall, color = NavyBlue)
                Text("${state.employees.count { it.active }} compte(s) actif(s)", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
            }
            Button(onClick = { editing = null; showForm = true }) { Text("+ Employé") }
        }

        if (state.employees.isEmpty()) {
            NimbaEmptyState(
                title = "Aucun employé enregistré",
                subtitle = "Créez des comptes employés avec affectation par boutique et permissions granulaires.",
                actionLabel = "Ajouter un employé",
                onAction = { editing = null; showForm = true }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.employees, key = { it.id }) { emp ->
                    val empSales = state.sales.filter { it.status == "VALIDEE" && it.employeeName.equals(emp.name, true) }
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(emp.name, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                                    Text("${emp.email} • ${emp.phone}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                                }
                                NimbaBadge(text = if (emp.active) "ACTIF" else "DÉSACTIVÉ", strong = !emp.active)
                            }
                            Text(
                                "Affectation : ${if (emp.boutiqueAccess == "BOTH") "Les 2 boutiques" else state.boutiqueName(emp.boutiqueAccess)} • Ventes : ${empSales.size} (${FormatUtils.money(empSales.sumOf { it.totalAmount }, state.currency)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalBlue
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (emp.canSell) NimbaBadge("Vente")
                                if (emp.canManageProducts) NimbaBadge("Produits")
                                if (emp.canManagePurchases) NimbaBadge("Achats")
                                if (emp.canManageExpenses) NimbaBadge("Dépenses")
                                if (emp.canDoInventory) NimbaBadge("Inventaire")
                                if (emp.canTransfer) NimbaBadge("Transferts")
                                if (emp.canViewReports) NimbaBadge("Rapports")
                            }
                            OutlinedButton(onClick = { editing = emp; showForm = true }) { Text("Modifier compte & permissions") }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var name by remember { mutableStateOf(editing?.name.orEmpty()) }
        var email by remember { mutableStateOf(editing?.email.orEmpty()) }
        var phone by remember { mutableStateOf(editing?.phone.orEmpty()) }
        var access by remember { mutableStateOf(editing?.boutiqueAccess ?: "BOTH") }
        var active by remember { mutableStateOf(editing?.active ?: true) }
        var canSell by remember { mutableStateOf(editing?.canSell ?: true) }
        var canProducts by remember { mutableStateOf(editing?.canManageProducts ?: false) }
        var canPurchases by remember { mutableStateOf(editing?.canManagePurchases ?: false) }
        var canExpenses by remember { mutableStateOf(editing?.canManageExpenses ?: false) }
        var canInv by remember { mutableStateOf(editing?.canDoInventory ?: false) }
        var canReports by remember { mutableStateOf(editing?.canViewReports ?: false) }
        var canTransfer by remember { mutableStateOf(editing?.canTransfer ?: false) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            containerColor = PureWhite,
            title = { Text(if (editing == null) "Nouveau compte employé" else "Modifier l'employé", color = NavyBlue) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom complet *") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Google *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("B1" to "B1", "B2" to "B2", "BOTH" to "Les 2").forEach { (code, lbl) ->
                            FilterChip(selected = access == code, onClick = { access = code }, label = { Text(lbl) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Compte actif", color = NavyBlue)
                        Switch(checked = active, onCheckedChange = { active = it }, colors = SwitchDefaults.colors(checkedTrackColor = RoyalBlue))
                    }
                    PermCheck("Effectuer des ventes", canSell) { canSell = it }
                    PermCheck("Gérer les produits", canProducts) { canProducts = it }
                    PermCheck("Achats fournisseurs", canPurchases) { canPurchases = it }
                    PermCheck("Enregistrer des dépenses", canExpenses) { canExpenses = it }
                    PermCheck("Inventaire physique", canInv) { canInv = it }
                    PermCheck("Demander des transferts", canTransfer) { canTransfer = it }
                    PermCheck("Consulter les rapports", canReports) { canReports = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && email.contains("@")) {
                        onSaveEmployee(editing?.id, name, email, phone, access, active, canSell, canProducts, canPurchases, canExpenses, canInv, canReports, canTransfer)
                        showForm = false
                    }
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun PermCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }) {
        Checkbox(checked = checked, onCheckedChange = onChange, colors = CheckboxDefaults.colors(checkedColor = RoyalBlue))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NavyBlue)
    }
}

@Composable
fun InventoryScreen(
    state: NimbaUiState,
    onRecordCount: (Product, Long, Boolean, String?) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var countTarget by remember { mutableStateOf<Product?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        TabRow(selectedTabIndex = tab, containerColor = NavyBlue, contentColor = PureWhite) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Inventaire physique", color = PureWhite) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Audit (${state.auditLogs.size})", color = PureWhite) })
        }

        if (tab == 0) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("Sélectionnez un produit pour comparer la quantité réelle au stock système.", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                }
                items(state.products, key = { it.id }) { p ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                                Text("${state.boutiqueName(p.boutiqueId)} • Stock système : ${p.quantity}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                            }
                            Button(onClick = { countTarget = p }) { Text("Compter") }
                        }
                    }
                }
                if (state.inventories.isNotEmpty()) {
                    item { Text("Derniers relevés d'inventaire", style = MaterialTheme.typography.titleMedium, color = NavyBlue, modifier = Modifier.padding(top = 8.dp)) }
                    items(state.inventories.take(15), key = { it.id }) { inv ->
                        val sign = if (inv.variance > 0) "+" else ""
                        Surface(shape = RoundedCornerShape(12.dp), color = SkyBlueLight, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(inv.productName, fontWeight = FontWeight.Bold, color = NavyBlue)
                                    NimbaBadge(text = "Écart : $sign${inv.variance}", strong = inv.variance != 0L)
                                }
                                Text("Système : ${inv.systemQty} | Réel : ${inv.actualQty} • ${FormatUtils.formatTimestamp(inv.createdAt)}", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                            }
                        }
                    }
                }
            }
        } else {
            if (state.auditLogs.isEmpty()) {
                NimbaEmptyState(title = "Journal d'audit vide", subtitle = "Toutes les opérations (ajouts, ventes, annulations, transferts, inventaires) sont tracées ici.")
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.auditLogs, key = { it.id }) { log ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    NimbaBadge(text = log.action, strong = log.action.contains("ANNUL") || log.action.contains("SUPP"))
                                    Text(FormatUtils.formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SteelBlueText)
                                }
                                Text(log.details, style = MaterialTheme.typography.bodyMedium, color = NavyBlue)
                                Text("Par : ${log.userName} • ${state.boutiqueName(log.boutiqueId)}", style = MaterialTheme.typography.labelSmall, color = SteelBlueText)
                                if (!log.oldValue.isNullOrBlank() || !log.newValue.isNullOrBlank()) {
                                    Text("Ancien : ${log.oldValue ?: "-"} → Nouveau : ${log.newValue ?: "-"}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = RoyalBlue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    countTarget?.let { p ->
        var actualStr by remember { mutableStateOf(p.quantity.toString()) }
        var adjust by remember { mutableStateOf(true) }
        var notes by remember { mutableStateOf("") }
        val actual = actualStr.toLongOrNull() ?: p.quantity
        val diff = actual - p.quantity
        AlertDialog(
            onDismissRequest = { countTarget = null },
            containerColor = PureWhite,
            title = { Text("Comptage : ${p.name}", color = NavyBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quantité enregistrée : ${p.quantity}", color = SteelBlueText)
                    OutlinedTextField(value = actualStr, onValueChange = { actualStr = it.filter(Char::isDigit) }, label = { Text("Quantité réelle comptée") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Text("Écart calculé : ${if (diff > 0) "+" else ""}$diff", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = if (diff == 0L) RoyalBlue else DeepNavy)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { adjust = !adjust }) {
                        Checkbox(checked = adjust, onCheckedChange = { adjust = it }, colors = CheckboxDefaults.colors(checkedColor = RoyalBlue))
                        Text("Mettre à jour le stock automatiquement", style = MaterialTheme.typography.bodySmall, color = NavyBlue)
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observation / justification") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRecordCount(p, actual, adjust, notes.takeIf { it.isNotBlank() })
                    countTarget = null
                }) { Text("Valider le relevé") }
            },
            dismissButton = { TextButton(onClick = { countTarget = null }) { Text("Annuler") } }
        )
    }
}

@Composable
fun ReportsScreen(
    state: NimbaUiState,
    onSelectBoutique: (BoutiqueFilter) -> Unit,
    onPostMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    val validSales = remember(state.sales, state.boutiqueFilter) {
        state.sales.filter {
            it.status == "VALIDEE" && (state.boutiqueFilter == BoutiqueFilter.ALL || it.boutiqueId == state.boutiqueFilter.code)
        }
    }
    val topProducts = remember(validSales) {
        validSales.flatMap { it.parsedItems() }
            .groupBy { it.productName }
            .mapValues { (_, list) -> list.sumOf { it.qty } to list.sumOf { it.qty * it.unitPrice } }
            .entries.sortedByDescending { it.value.second }.take(5)
    }
    val byEmployee = remember(validSales) {
        validSales.groupBy { it.employeeName }
            .mapValues { (_, list) -> list.size to list.sumOf { it.totalAmount } }
            .entries.sortedByDescending { it.value.second }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PureWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Rapports & Exportations", style = MaterialTheme.typography.headlineSmall, color = NavyBlue) }
        item { BoutiqueFilterBar(selected = state.boutiqueFilter, b1Name = state.boutiqueName("B1"), b2Name = state.boutiqueName("B2"), onSelect = onSelectBoutique) }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReportPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyBlue, selectedLabelColor = PureWhite)
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        state.organization?.let { org ->
                            ExportManager.exportReportPdf(context, org, period, state.boutiqueFilter, state.metrics, validSales, state.expenses)
                                .onFailure { onPostMessage("Erreur PDF : ${it.localizedMessage}") }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exporter PDF")
                }
                OutlinedButton(
                    onClick = {
                        state.organization?.let { org ->
                            ExportManager.exportExcelCsv(context, org, state.products, state.sales, state.expenses)
                                .onFailure { onPostMessage("Erreur Excel : ${it.localizedMessage}") }
                        }
                    },
                    border = BorderStroke(1.dp, RoyalBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excel (.csv)", color = RoyalBlue)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Synthèse ${period.label}", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                    Text("CA du jour : ${FormatUtils.money(state.metrics.todayRevenue, state.currency)}", fontFamily = JetBrainsMono, fontSize = 13.sp, color = NavyBlue)
                    Text("CA du mois : ${FormatUtils.money(state.metrics.monthRevenue, state.currency)}", fontFamily = JetBrainsMono, fontSize = 13.sp, color = RoyalBlue)
                    Text("Dépenses : ${FormatUtils.money(state.metrics.totalExpenses, state.currency)}", fontFamily = JetBrainsMono, fontSize = 13.sp, color = NavyBlue)
                    Text("Bénéfice net estimé : ${FormatUtils.money(state.metrics.netProfit, state.currency)}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = NavyBlue)
                    HorizontalDivider(color = BorderBlue, modifier = Modifier.padding(vertical = 4.dp))
                    Text("${state.boutiqueName("B1")} : ${FormatUtils.money(state.metrics.b1Revenue, state.currency)} (Bén. ${FormatUtils.money(state.metrics.b1Profit, state.currency)})", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    Text("${state.boutiqueName("B2")} : ${FormatUtils.money(state.metrics.b2Revenue, state.currency)} (Bén. ${FormatUtils.money(state.metrics.b2Profit, state.currency)})", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Produits les plus vendus", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                    if (topProducts.isEmpty()) Text("Aucune vente sur la période.", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    topProducts.forEach { (name, pair) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$name (${pair.first} u.)", style = MaterialTheme.typography.bodyMedium, color = NavyBlue, modifier = Modifier.weight(1f))
                            Text(FormatUtils.money(pair.second, state.currency), fontFamily = JetBrainsMono, fontSize = 12.sp, color = RoyalBlue)
                        }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ventes par employé", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                    if (byEmployee.isEmpty()) Text("Aucune donnée disponible.", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    byEmployee.forEach { (emp, pair) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$emp (${pair.first} vente(s))", style = MaterialTheme.typography.bodyMedium, color = NavyBlue, modifier = Modifier.weight(1f))
                            Text(FormatUtils.money(pair.second, state.currency), fontFamily = JetBrainsMono, fontSize = 12.sp, color = RoyalBlue)
                        }
                    }
                }
            }
        }
    }
}
