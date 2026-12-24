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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AppScreen
import com.example.data.ExportManager
import com.example.data.FormatUtils
import com.example.ui.NimbaUiState
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SteelBlueText

private data class HubItem(val screen: AppScreen, val icon: ImageVector, val title: String, val subtitle: String)

@Composable
fun MoreHubScreen(
    state: NimbaUiState,
    onNavigate: (AppScreen) -> Unit
) {
    val items = listOf(
        HubItem(AppScreen.TRANSFERS, Icons.Outlined.SwapHoriz, "Transferts inter-boutiques", "${state.transfers.count { it.status == "EN_ATTENTE" }} en attente"),
        HubItem(AppScreen.SUPPLIERS, Icons.Outlined.LocalShipping, "Fournisseurs & Achats", "${state.suppliers.size} fournisseur(s)"),
        HubItem(AppScreen.EXPENSES, Icons.Outlined.AccountBalanceWallet, "Dépenses & Bénéfices", "Suivi des charges et marges"),
        HubItem(AppScreen.CUSTOMERS, Icons.Outlined.CreditCard, "Crédits clients", "${state.customers.count { it.balance > 0 }} solde(s) actif(s)"),
        HubItem(AppScreen.EMPLOYEES, Icons.Outlined.Badge, "Employés & Permissions", "${state.employees.size} compte(s)"),
        HubItem(AppScreen.INVENTORY, Icons.Outlined.FactCheck, "Inventaire & Journal d'audit", "${state.auditLogs.size} entrée(s)"),
        HubItem(AppScreen.REPORTS, Icons.Outlined.Assessment, "Rapports PDF & Excel", "Journaliers à annuels"),
        HubItem(AppScreen.SETTINGS, Icons.Outlined.Settings, "Paramètres & Sécurité", "Boutiques, PIN, sauvegarde")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PureWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                Text("Tous les modules", style = MaterialTheme.typography.headlineSmall, color = NavyBlue)
                Text("Gérez l'ensemble de ${state.organization?.businessName ?: "Nimba StockPro"}.", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
            }
        }
        items(items) { item ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onNavigate(item.screen) }.testTag("hub_${item.screen.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = IceBlue),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(RoyalBlue), contentAlignment = Alignment.Center) {
                        Icon(item.icon, contentDescription = item.title, tint = PureWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = NavyBlue, fontWeight = FontWeight.Bold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NavyBlue)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: NimbaUiState,
    onSaveSettings: (String, String, String, String, Int) -> Unit,
    onUpdatePin: (String?) -> Unit,
    onSignOut: () -> Unit,
    onPostMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val org = state.organization
    var businessName by remember(org?.businessName) { mutableStateOf(org?.businessName ?: "Nimba StockPro") }
    var b1Name by remember(org?.boutique1Name) { mutableStateOf(org?.boutique1Name ?: "Boutique 1") }
    var b2Name by remember(org?.boutique2Name) { mutableStateOf(org?.boutique2Name ?: "Boutique 2") }
    var currency by remember(org?.currency) { mutableStateOf(org?.currency ?: "GNF") }
    var autoLogout by remember(state.autoLogoutMinutes) { mutableStateOf(state.autoLogoutMinutes) }
    var showPinDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PureWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Paramètres & Sécurité", style = MaterialTheme.typography.headlineSmall, color = NavyBlue) }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Identité de l'entreprise", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                    OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Nom de l'entreprise") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = b1Name, onValueChange = { b1Name = it }, label = { Text("Nom Boutique 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = b2Name, onValueChange = { b2Name = it }, label = { Text("Nom Boutique 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Devise", style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("GNF", "XOF", "XAF", "USD", "EUR", "MAD").forEach { c ->
                            FilterChip(selected = currency == c, onClick = { currency = c }, label = { Text(c) })
                        }
                    }
                    Text("Déconnexion automatique d'inactivité", style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Désactivé", 5 to "5 min", 15 to "15 min", 30 to "30 min", 60 to "60 min").forEach { (min, lbl) ->
                            FilterChip(selected = autoLogout == min, onClick = { autoLogout = min }, label = { Text(lbl) })
                        }
                    }
                    Button(
                        onClick = { onSaveSettings(businessName, b1Name, b2Name, currency, autoLogout) },
                        modifier = Modifier.fillMaxWidth().testTag("save_settings_button")
                    ) { Text("Enregistrer les paramètres") }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = RoyalBlue)
                        Text("Protection Espace Propriétaire", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                    }
                    Text(
                        if (state.hasOwnerPin) "Un code PIN protège l'accès aux employés et paramètres." else "Aucun code PIN configuré pour l'instant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelBlueText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showPinDialog = true }, modifier = Modifier.weight(1f)) {
                            Text(if (state.hasOwnerPin) "Modifier PIN" else "Activer PIN")
                        }
                        if (state.hasOwnerPin) {
                            OutlinedButton(onClick = { onUpdatePin(null) }, modifier = Modifier.weight(1f)) {
                                Text("Désactiver")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, BorderBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, tint = RoyalBlue)
                        Text("Sauvegarde & Export", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                    }
                    Text("Synchronisation cloud + cache hors ligne actifs. Exportez une copie de sécurité locale JSON à tout moment.", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    OutlinedButton(
                        onClick = {
                            state.organization?.let {
                                ExportManager.exportBackupJson(context, it, state.products, state.sales, state.suppliers, state.expenses, state.customers)
                                    .onFailure { err -> onPostMessage("Erreur sauvegarde : ${err.localizedMessage}") }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Télécharger la sauvegarde JSON") }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = IceBlue), border = BorderStroke(1.dp, BorderBlue)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Historique des connexions", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                    if (state.loginHistory.isEmpty()) {
                        Text("Aucune connexion enregistrée.", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    } else {
                        state.loginHistory.take(8).forEach { h ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${h.eventType} — ${h.userName}", style = MaterialTheme.typography.bodySmall, color = NavyBlue)
                                Text(FormatUtils.formatTimestamp(h.createdAt), style = MaterialTheme.typography.labelSmall, color = SteelBlueText)
                            }
                            HorizontalDivider(color = BorderBlue.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Se déconnecter du compte")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = PureWhite,
            title = { Text("Définir le code PIN (4 à 8 chiffres)", color = NavyBlue) },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 8) newPin = it.filter(Char::isDigit) },
                    label = { Text("Nouveau PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePin(newPin)
                        showPinDialog = false
                    },
                    enabled = newPin.length >= 4
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Annuler") } }
        )
    }
}
