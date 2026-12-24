package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.BoutiqueFilter
import com.example.data.FormatUtils
import com.example.data.Product
import com.example.data.Supplier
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
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SteelBlueText

@Composable
fun ProductsScreen(
    state: NimbaUiState,
    onSelectBoutique: (BoutiqueFilter) -> Unit,
    onSaveProduct: (
        existingId: String?, name: String, barcode: String, reference: String, category: String,
        photoUri: String?, purchasePrice: Double, salePrice: Double, minAllowedPrice: Double,
        quantity: Long, minStock: Long, supplierId: String?, supplierName: String?,
        manufactureDate: String?, expiryDate: String?, boutiqueId: String, oldQty: Long?
    ) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    openScannerOnStart: Boolean = false,
    onScannerConsumed: () -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Toutes") }
    var sortMode by remember { mutableStateOf("Nom") }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(openScannerOnStart) }
    var prefillBarcode by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<Product?>(null) }

    val categories = remember(state.products) {
        listOf("Toutes") + state.products.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(state.products, state.boutiqueFilter, search, selectedCategory, sortMode) {
        state.products
            .filter { state.boutiqueFilter == BoutiqueFilter.ALL || it.boutiqueId == state.boutiqueFilter.code }
            .filter { selectedCategory == "Toutes" || it.category == selectedCategory }
            .filter {
                if (search.isBlank()) true
                else {
                    val q = search.trim()
                    it.name.contains(q, true) || it.barcode.contains(q, true) ||
                        it.reference.contains(q, true) || (it.supplierName?.contains(q, true) == true)
                }
            }
            .let { list ->
                when (sortMode) {
                    "Stock" -> list.sortedBy { it.quantity }
                    "Prix" -> list.sortedByDescending { it.salePrice }
                    "Expiration" -> list.sortedBy { FormatUtils.parseExpiryDaysFromNow(it.expiryDate) ?: Int.MAX_VALUE }
                    else -> list.sortedBy { it.name.lowercase() }
                }
            }
    }

    Box(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PureWhite)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Produits & Stocks", style = MaterialTheme.typography.headlineSmall, color = NavyBlue)
                        Text("${filtered.size} produit(s) affiché(s)", style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
                    }
                    OutlinedButton(
                        onClick = { showScanner = true },
                        border = BorderStroke(1.dp, RoyalBlue),
                        modifier = Modifier.testTag("products_scan_button")
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scanner", color = RoyalBlue)
                    }
                }

                BoutiqueFilterBar(
                    selected = state.boutiqueFilter,
                    b1Name = state.boutiqueName("B1"),
                    b2Name = state.boutiqueName("B2"),
                    onSelect = onSelectBoutique
                )

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Rechercher nom, code-barres, réf., fournisseur...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = RoyalBlue) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("products_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = PureWhite,
                                containerColor = IceBlue,
                                labelColor = NavyBlue
                            )
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    listOf("Nom", "Stock", "Prix", "Expiration").forEach { mode ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text("Tri: $mode", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyBlue,
                                selectedLabelColor = PureWhite,
                                containerColor = PureWhite,
                                labelColor = SteelBlueText
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                NimbaEmptyState(
                    title = "Aucun produit trouvé",
                    subtitle = "Ajoutez votre premier produit ou modifiez vos filtres de recherche.",
                    actionLabel = "Ajouter un produit",
                    onAction = {
                        editingProduct = null
                        prefillBarcode = ""
                        showForm = true
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        ProductRowCard(
                            product = p,
                            boutiqueName = state.boutiqueName(p.boutiqueId),
                            currency = state.currency,
                            onEdit = {
                                editingProduct = p
                                prefillBarcode = p.barcode
                                showForm = true
                            },
                            onDelete = { confirmDelete = p }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingProduct = null
                prefillBarcode = ""
                showForm = true
            },
            containerColor = RoyalBlue,
            contentColor = PureWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_product_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Ajouter un produit")
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                showScanner = false
                onScannerConsumed()
                val match = state.products.firstOrNull { it.barcode.equals(code, ignoreCase = true) }
                if (match != null) {
                    search = code
                } else {
                    editingProduct = null
                    prefillBarcode = code
                    showForm = true
                }
            },
            onDismiss = {
                showScanner = false
                onScannerConsumed()
            }
        )
    }

    if (showForm) {
        ProductFormDialog(
            initial = editingProduct,
            prefillBarcode = prefillBarcode,
            defaultBoutique = if (state.boutiqueFilter == BoutiqueFilter.B2) "B2" else "B1",
            b1Name = state.boutiqueName("B1"),
            b2Name = state.boutiqueName("B2"),
            currency = state.currency,
            suppliers = state.suppliers,
            onSave = { name, barcode, ref, cat, photo, buy, sale, minP, qty, minS, supId, supName, mfg, exp, bId ->
                onSaveProduct(
                    editingProduct?.id, name, barcode, ref, cat, photo, buy, sale, minP,
                    qty, minS, supId, supName, mfg, exp, bId, editingProduct?.quantity
                )
                showForm = false
            },
            onDismiss = { showForm = false }
        )
    }

    confirmDelete?.let { prod ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = PureWhite,
            title = { Text("Supprimer le produit ?", color = NavyBlue) },
            text = { Text("Confirmez-vous la suppression de « ${prod.name} » ? Cette action sera tracée dans le journal d'audit.", color = SteelBlueText) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(prod)
                        confirmDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Annuler") }
            }
        )
    }
}

@Composable
private fun ProductRowCard(
    product: Product,
    boutiqueName: String,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val expDays = FormatUtils.parseExpiryDaysFromNow(product.expiryDate)
    val badgeText = when {
        product.quantity <= 0L -> "RUPTURE"
        expDays != null && expDays < 0 -> "EXPIRÉ"
        product.quantity <= product.minStock -> "STOCK BAS"
        expDays != null && expDays <= 60 -> "EXPIRE ${expDays}J"
        else -> "EN STOCK"
    }
    val strongBadge = product.quantity <= 0L || (expDays != null && expDays < 0)

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = IceBlue),
        border = BorderStroke(1.dp, if (strongBadge) NavyBlue else BorderBlue)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SkyBlueLight),
                contentAlignment = Alignment.Center
            ) {
                if (!product.photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = product.photoUri,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(28.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyBlue,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    NimbaBadge(text = badgeText, strong = strongBadge)
                }
                Text(
                    text = "$boutiqueName • ${product.category}${if (product.barcode.isNotBlank()) " • #${product.barcode}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelBlueText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = FormatUtils.money(product.salePrice, currency),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = RoyalBlue
                    )
                    Text(
                        text = "Qté : ${product.quantity}",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = NavyBlue
                    )
                }
                Text(
                    text = "Min autorisé : ${FormatUtils.money(product.minAllowedPrice, currency)}${if (!product.expiryDate.isNullOrBlank()) " • Exp : ${product.expiryDate}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelBlueText
                )
            }

            Column {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_product_${product.id}")) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Modifier", tint = RoyalBlue)
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_product_${product.id}")) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer", tint = DeepNavy)
                }
            }
        }
    }
}

@Composable
private fun ProductFormDialog(
    initial: Product?,
    prefillBarcode: String,
    defaultBoutique: String,
    b1Name: String,
    b2Name: String,
    currency: String,
    suppliers: List<Supplier>,
    onSave: (
        name: String, barcode: String, ref: String, category: String, photoUri: String?,
        purchase: Double, sale: Double, minPrice: Double, qty: Long, minStock: Long,
        supplierId: String?, supplierName: String?, mfg: String?, exp: String?, boutiqueId: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var barcode by remember { mutableStateOf(initial?.barcode?.ifBlank { prefillBarcode } ?: prefillBarcode) }
    var reference by remember { mutableStateOf(initial?.reference.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Alimentation") }
    var photoUri by remember { mutableStateOf(initial?.photoUri) }
    var purchaseStr by remember { mutableStateOf(initial?.purchasePrice?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var saleStr by remember { mutableStateOf(initial?.salePrice?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var minPriceStr by remember { mutableStateOf(initial?.minAllowedPrice?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var qtyStr by remember { mutableStateOf(initial?.quantity?.toString() ?: "0") }
    var minStockStr by remember { mutableStateOf(initial?.minStock?.toString() ?: "5") }
    var supplierName by remember { mutableStateOf(initial?.supplierName.orEmpty()) }
    var mfgDate by remember { mutableStateOf(initial?.manufactureDate.orEmpty()) }
    var expDate by remember { mutableStateOf(initial?.expiryDate.orEmpty()) }
    var boutiqueId by remember { mutableStateOf(initial?.boutiqueId ?: defaultBoutique) }
    var formError by remember { mutableStateOf<String?>(null) }
    var inlineScanner by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).clip(RoundedCornerShape(22.dp)),
            color = PureWhite
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) "Nouveau produit" else "Modifier le produit",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyBlue
                )

                // Boutique Selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("B1" to b1Name, "B2" to b2Name).forEach { (code, lbl) ->
                        FilterChip(
                            selected = boutiqueId == code,
                            onClick = { boutiqueId = code },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyBlue,
                                selectedLabelColor = PureWhite,
                                containerColor = IceBlue,
                                labelColor = NavyBlue
                            )
                        )
                    }
                }

                // Photo picker row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(IceBlue)
                            .clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!photoUri.isNullOrBlank()) {
                            AsyncImage(model = photoUri, contentDescription = "Photo produit", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Ajouter photo", tint = RoyalBlue)
                        }
                    }
                    OutlinedButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(if (photoUri.isNullOrBlank()) "Choisir une photo" else "Changer la photo")
                    }
                }

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom du produit *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("product_name_input"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("Code-barres") }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = { inlineScanner = true }) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Scanner", tint = RoyalBlue)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Référence") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Catégorie") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchaseStr, onValueChange = { purchaseStr = it },
                        label = { Text("Prix achat ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = saleStr, onValueChange = { saleStr = it },
                        label = { Text("Prix vente ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("product_sale_price_input")
                    )
                }
                OutlinedTextField(
                    value = minPriceStr, onValueChange = { minPriceStr = it },
                    label = { Text("Prix minimum autorisé ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyStr, onValueChange = { qtyStr = it.filter(Char::isDigit) },
                        label = { Text("Quantité") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("product_qty_input")
                    )
                    OutlinedTextField(
                        value = minStockStr, onValueChange = { minStockStr = it.filter(Char::isDigit) },
                        label = { Text("Stock minimum") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = supplierName, onValueChange = { supplierName = it }, label = { Text("Fournisseur") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (suppliers.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        suppliers.take(5).forEach { sup ->
                            FilterChip(
                                selected = supplierName == sup.name,
                                onClick = { supplierName = sup.name },
                                label = { Text(sup.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mfgDate, onValueChange = { mfgDate = it }, label = { Text("Fabrication (AAAA-MM-JJ)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expDate, onValueChange = { expDate = it }, label = { Text("Expiration (AAAA-MM-JJ)") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                if (!formError.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = SkyBlueLight, border = BorderStroke(1.dp, NavyBlue)) {
                        Text(formError!!, color = DeepNavy, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Annuler") }
                    Button(
                        onClick = {
                            val buy = purchaseStr.toDoubleOrNull() ?: 0.0
                            val sale = saleStr.toDoubleOrNull() ?: 0.0
                            val minP = minPriceStr.toDoubleOrNull() ?: buy.coerceAtMost(sale)
                            val qty = qtyStr.toLongOrNull() ?: 0L
                            val minS = minStockStr.toLongOrNull() ?: 5L
                            when {
                                name.isBlank() -> formError = "Veuillez saisir le nom du produit."
                                sale < 0 || buy < 0 -> formError = "Les prix doivent être positifs."
                                minP > sale -> formError = "Le prix minimum ne peut pas dépasser le prix de vente."
                                else -> {
                                    val supId = suppliers.firstOrNull { it.name.equals(supplierName, true) }?.id
                                    onSave(name, barcode, reference, category, photoUri, buy, sale, minP, qty, minS, supId, supplierName, mfgDate, expDate, boutiqueId)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite),
                        modifier = Modifier.weight(1f).testTag("save_product_button")
                    ) { Text("Enregistrer") }
                }
            }
        }
    }

    if (inlineScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = {
                barcode = it
                inlineScanner = false
            },
            onDismiss = { inlineScanner = false }
        )
    }
}
