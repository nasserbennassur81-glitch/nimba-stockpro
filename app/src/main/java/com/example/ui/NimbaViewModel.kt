package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppScreen
import com.example.data.AuditLog
import com.example.data.BoutiqueFilter
import com.example.data.BusinessAnalytics
import com.example.data.CartItem
import com.example.data.CustomerCredit
import com.example.data.DashboardMetrics
import com.example.data.Employee
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.InventoryCount
import com.example.data.LoginEntry
import com.example.data.NimbaRepository
import com.example.data.Organization
import com.example.data.PaymentMethod
import com.example.data.PreferencesStore
import com.example.data.Product
import com.example.data.Purchase
import com.example.data.Sale
import com.example.data.SecurityUtils
import com.example.data.SmartAlert
import com.example.data.Supplier
import com.example.data.Transfer
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NimbaUiState(
    val organization: Organization? = null,
    val isLoadingOrg: Boolean = true,
    val products: List<Product> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val employees: List<Employee> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val purchases: List<Purchase> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val transfers: List<Transfer> = emptyList(),
    val inventories: List<InventoryCount> = emptyList(),
    val customers: List<CustomerCredit> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val loginHistory: List<LoginEntry> = emptyList(),
    val boutiqueFilter: BoutiqueFilter = BoutiqueFilter.ALL,
    val currentScreen: AppScreen = AppScreen.DASHBOARD,
    val screenHistory: List<AppScreen> = emptyList(),
    val cart: List<CartItem> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val alerts: List<SmartAlert> = emptyList(),
    val snackbarMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
    val lastCompletedSale: Sale? = null,
    val autoLogoutMinutes: Int = 15,
    val isOnline: Boolean = true,
    val isOwnerUnlocked: Boolean = false,
    val showPinUnlockFor: AppScreen? = null
) {
    val orgId: String get() = organization?.ownerUid ?: ""
    val members: List<String> get() = organization?.memberUids?.ifEmpty { listOf(orgId) } ?: listOf(orgId)
    val currency: String get() = organization?.currency ?: "GNF"
    val hasOwnerPin: Boolean
        get() = !organization?.ownerPinHash.isNullOrBlank() && !organization?.ownerPinSalt.isNullOrBlank()

    fun boutiqueName(code: String): String =
        organization?.boutiqueDisplayName(code) ?: when (code) {
            "B1" -> "Boutique 1"
            "B2" -> "Boutique 2"
            else -> "Toutes"
        }
}

class NimbaViewModel(
    private val repository: NimbaRepository,
    private val prefs: PreferencesStore,
    val currentUserId: String
) : ViewModel() {

    private val _state = MutableStateFlow(NimbaUiState())
    val uiState: StateFlow<NimbaUiState> = _state.asStateFlow()

    val isOwner: Boolean
        get() = _state.value.organization?.ownerUid == currentUserId || _state.value.organization == null

    init {
        initializeWorkspace()
        observePreferences()
    }

    private fun initializeWorkspace() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoadingOrg = true, errorMessage = null)
            val result = repository.ensureOwnerWorkspace(
                businessName = "Nimba StockPro",
                boutique1Name = "Boutique 1",
                boutique2Name = "Boutique 2",
                currency = "GNF"
            )
            result.onSuccess { org ->
                _state.value = _state.value.copy(
                    organization = org,
                    isLoadingOrg = false
                )
                startObservers(org.ownerUid.ifBlank { currentUserId })
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isLoadingOrg = false,
                    errorMessage = err.localizedMessage ?: "Erreur de chargement de l'espace."
                )
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefs.autoLogoutMinutes.collect { mins ->
                _state.value = _state.value.copy(autoLogoutMinutes = mins)
            }
        }
        viewModelScope.launch {
            prefs.lastBoutiqueFilter.collect { code ->
                val filter = BoutiqueFilter.entries.firstOrNull { it.code == code } ?: BoutiqueFilter.ALL
                _state.value = _state.value.copy(boutiqueFilter = filter)
                recomputeDerived()
            }
        }
    }

    private fun <T> safeCollect(
        flow: kotlinx.coroutines.flow.Flow<T>,
        onData: (T) -> Unit
    ) {
        viewModelScope.launch {
            flow
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _state.value = _state.value.copy(
                        errorMessage = (fsError ?: error).localizedMessage ?: "Erreur de synchronisation."
                    )
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = null
                )
                .collect { value ->
                    if (value != null) onData(value)
                }
        }
    }

    private fun startObservers(orgId: String) {
        safeCollect(repository.observeOrganization(orgId)) { org ->
            if (org != null) {
                _state.value = _state.value.copy(organization = org)
                recomputeDerived()
            }
        }
        safeCollect(repository.observeProducts(orgId)) { list ->
            _state.value = _state.value.copy(products = list)
            recomputeDerived()
        }
        safeCollect(repository.observeSales(orgId)) { list ->
            _state.value = _state.value.copy(
                sales = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            )
            recomputeDerived()
        }
        safeCollect(repository.observeEmployees(orgId)) { list ->
            _state.value = _state.value.copy(employees = list.sortedBy { it.name })
        }
        safeCollect(repository.observeSuppliers(orgId)) { list ->
            _state.value = _state.value.copy(suppliers = list.sortedBy { it.name })
        }
        safeCollect(repository.observePurchases(orgId)) { list ->
            _state.value = _state.value.copy(
                purchases = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            )
        }
        safeCollect(repository.observeExpenses(orgId)) { list ->
            _state.value = _state.value.copy(
                expenses = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            )
            recomputeDerived()
        }
        safeCollect(repository.observeTransfers(orgId)) { list ->
            _state.value = _state.value.copy(
                transfers = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            )
            recomputeDerived()
        }
        safeCollect(repository.observeInventories(orgId)) { list ->
            _state.value = _state.value.copy(
                inventories = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            )
            recomputeDerived()
        }
        safeCollect(repository.observeCustomers(orgId)) { list ->
            _state.value = _state.value.copy(
                customers = list.sortedByDescending { it.balance }
            )
        }
        safeCollect(repository.observeAuditLogs(orgId)) { list ->
            _state.value = _state.value.copy(auditLogs = list)
        }
        safeCollect(repository.observeLoginHistory(orgId)) { list ->
            _state.value = _state.value.copy(loginHistory = list)
        }
    }

    private fun recomputeDerived() {
        val s = _state.value
        val metrics = BusinessAnalytics.computeMetrics(s.products, s.sales, s.expenses, s.boutiqueFilter)
        val alerts = BusinessAnalytics.computeAlerts(s.products, s.sales, s.transfers, s.inventories, s.organization, s.boutiqueFilter)
        _state.value = s.copy(metrics = metrics, alerts = alerts)
    }

    fun setOnlineStatus(online: Boolean) {
        _state.value = _state.value.copy(isOnline = online)
    }

    fun selectBoutique(filter: BoutiqueFilter) {
        _state.value = _state.value.copy(boutiqueFilter = filter)
        recomputeDerived()
        viewModelScope.launch { prefs.setLastBoutiqueFilter(filter.code) }
    }

    fun navigateTo(screen: AppScreen) {
        val cur = _state.value
        val protectedScreens = setOf(AppScreen.EMPLOYEES, AppScreen.SETTINGS)
        if (screen in protectedScreens && cur.hasOwnerPin && !cur.isOwnerUnlocked) {
            _state.value = cur.copy(showPinUnlockFor = screen)
            return
        }
        if (cur.currentScreen == screen) return
        val newHistory = if (screen in listOf(AppScreen.DASHBOARD, AppScreen.PRODUCTS, AppScreen.SALES, AppScreen.ALERTS, AppScreen.MORE)) {
            emptyList()
        } else {
            cur.screenHistory + cur.currentScreen
        }
        _state.value = cur.copy(currentScreen = screen, screenHistory = newHistory)
    }

    fun navigateBack(): Boolean {
        val cur = _state.value
        if (cur.screenHistory.isNotEmpty()) {
            val prev = cur.screenHistory.last()
            _state.value = cur.copy(currentScreen = prev, screenHistory = cur.screenHistory.dropLast(1))
            return true
        }
        if (cur.currentScreen != AppScreen.DASHBOARD) {
            _state.value = cur.copy(currentScreen = AppScreen.DASHBOARD)
            return true
        }
        return false
    }

    fun dismissPinDialog() {
        _state.value = _state.value.copy(showPinUnlockFor = null)
    }

    fun verifyAndUnlockOwner(pin: String): Boolean {
        val org = _state.value.organization ?: return false
        val ok = SecurityUtils.verifyPin(pin, org.ownerPinSalt, org.ownerPinHash)
        if (ok) {
            val target = _state.value.showPinUnlockFor
            _state.value = _state.value.copy(isOwnerUnlocked = true, showPinUnlockFor = null)
            if (target != null) navigateTo(target)
        }
        return ok
    }

    fun lockOwnerSpace() {
        _state.value = _state.value.copy(isOwnerUnlocked = false)
    }

    fun clearMessage() {
        _state.value = _state.value.copy(snackbarMessage = null, errorMessage = null)
    }

    fun clearLastReceipt() {
        _state.value = _state.value.copy(lastCompletedSale = null)
    }

    fun postMessage(msg: String) {
        _state.value = _state.value.copy(snackbarMessage = msg)
    }

    // === CART ===

    fun addToCart(product: Product) {
        if (product.quantity <= 0) {
            postMessage("Stock épuisé pour ${product.name}.")
            return
        }
        val cur = _state.value.cart.toMutableList()
        val idx = cur.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val existing = cur[idx]
            if (existing.quantity >= product.quantity) {
                postMessage("Quantité maximale atteinte (${product.quantity}).")
                return
            }
            cur[idx] = existing.copy(quantity = existing.quantity + 1)
        } else {
            cur.add(CartItem(product = product, quantity = 1, unitPrice = product.salePrice))
        }
        _state.value = _state.value.copy(cart = cur)
    }

    fun updateCartQty(productId: String, delta: Long) {
        val cur = _state.value.cart.toMutableList()
        val idx = cur.indexOfFirst { it.product.id == productId }
        if (idx < 0) return
        val item = cur[idx]
        val newQty = item.quantity + delta
        when {
            newQty <= 0 -> cur.removeAt(idx)
            newQty > item.product.quantity -> postMessage("Stock insuffisant (${item.product.quantity} disponible).")
            else -> cur[idx] = item.copy(quantity = newQty)
        }
        _state.value = _state.value.copy(cart = cur)
    }

    fun updateCartPrice(productId: String, newPrice: Double) {
        val cur = _state.value.cart.toMutableList()
        val idx = cur.indexOfFirst { it.product.id == productId }
        if (idx < 0) return
        val item = cur[idx]
        if (newPrice < item.product.minAllowedPrice) {
            postMessage("Prix interdit ! Minimum autorisé : ${com.example.data.FormatUtils.money(item.product.minAllowedPrice, _state.value.currency)}.")
            return
        }
        cur[idx] = item.copy(unitPrice = newPrice)
        _state.value = _state.value.copy(cart = cur)
    }

    fun clearCart() {
        _state.value = _state.value.copy(cart = emptyList())
    }

    // === ACTIONS ===

    fun saveProduct(
        existingId: String?,
        name: String,
        barcode: String,
        reference: String,
        category: String,
        photoUri: String?,
        purchasePrice: Double,
        salePrice: Double,
        minAllowedPrice: Double,
        quantity: Long,
        minStock: Long,
        supplierId: String?,
        supplierName: String?,
        manufactureDate: String?,
        expiryDate: String?,
        boutiqueId: String,
        oldQty: Long? = null
    ) = runAction(if (existingId == null) "Produit ajouté avec succès." else "Produit mis à jour.") {
        repository.saveProduct(
            orgId = currentOrgId(),
            members = _state.value.members,
            existingId = existingId,
            name = name,
            barcode = barcode,
            reference = reference,
            category = category,
            photoUri = photoUri,
            purchasePrice = purchasePrice,
            salePrice = salePrice,
            minAllowedPrice = minAllowedPrice,
            quantity = quantity,
            minStock = minStock,
            supplierId = supplierId,
            supplierName = supplierName,
            manufactureDate = manufactureDate,
            expiryDate = expiryDate,
            boutiqueId = boutiqueId,
            oldQty = oldQty
        )
    }

    fun deleteProduct(product: Product) = runAction("Produit supprimé.") {
        repository.deleteProduct(currentOrgId(), _state.value.members, product)
    }

    fun submitSale(
        discount: Double,
        paymentMethod: PaymentMethod,
        amountPaid: Double,
        customerName: String?,
        customerPhone: String?
    ) {
        val cart = _state.value.cart
        if (cart.isEmpty()) {
            postMessage("Ajoutez au moins un produit au panier.")
            return
        }
        val boutiqueId = cart.first().product.boutiqueId
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true)
            val result = repository.createSale(
                orgId = currentOrgId(),
                members = _state.value.members,
                boutiqueId = boutiqueId,
                cart = cart,
                discount = discount,
                paymentMethod = paymentMethod,
                amountPaidInput = amountPaid,
                customerName = customerName,
                customerPhone = customerPhone
            )
            result.onSuccess { sale ->
                _state.value = _state.value.copy(
                    isBusy = false,
                    cart = emptyList(),
                    lastCompletedSale = sale,
                    snackbarMessage = "Vente ${sale.receiptNumber} validée !"
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isBusy = false,
                    errorMessage = err.localizedMessage ?: "Impossible d'enregistrer la vente."
                )
            }
        }
    }

    fun cancelSale(sale: Sale, reason: String) = runAction("Vente annulée et stock restauré.") {
        repository.cancelSaleAsOwner(currentOrgId(), _state.value.members, sale, reason)
    }

    fun requestTransfer(product: Product, toBoutique: String, qty: Long, notes: String?) =
        runAction("Demande de transfert enregistrée.") {
            repository.requestTransfer(currentOrgId(), _state.value.members, product, toBoutique, qty, notes)
        }

    fun validateTransfer(transfer: Transfer, approve: Boolean) =
        runAction(if (approve) "Transfert validé et stocks mis à jour." else "Transfert refusé.") {
            repository.validateTransfer(currentOrgId(), _state.value.members, transfer, approve, _state.value.products)
        }

    fun saveEmployee(
        existingId: String?,
        name: String,
        email: String,
        phone: String,
        boutiqueAccess: String,
        active: Boolean,
        canSell: Boolean,
        canManageProducts: Boolean,
        canManagePurchases: Boolean,
        canManageExpenses: Boolean,
        canDoInventory: Boolean,
        canViewReports: Boolean,
        canTransfer: Boolean
    ) = runAction(if (existingId == null) "Compte employé créé." else "Employé mis à jour.") {
        repository.saveEmployee(
            orgId = currentOrgId(),
            members = _state.value.members,
            existingId = existingId,
            name = name,
            email = email,
            phone = phone,
            boutiqueAccess = boutiqueAccess,
            active = active,
            canSell = canSell,
            canManageProducts = canManageProducts,
            canManagePurchases = canManagePurchases,
            canManageExpenses = canManageExpenses,
            canDoInventory = canDoInventory,
            canViewReports = canViewReports,
            canTransfer = canTransfer
        )
    }

    fun saveSupplier(name: String, phone: String, address: String, notes: String?) =
        runAction("Fournisseur ajouté.") {
            repository.saveSupplier(currentOrgId(), _state.value.members, name, phone, address, notes)
        }

    fun paySupplierDebt(supplier: Supplier, amount: Double) =
        runAction("Règlement fournisseur enregistré.") {
            repository.paySupplierDebt(currentOrgId(), _state.value.members, supplier, amount)
        }

    fun recordPurchase(supplier: Supplier, product: Product, qty: Long, unitCost: Double, amountPaid: Double, notes: String?) =
        runAction("Achat validé et stock mis à jour.") {
            repository.recordPurchase(currentOrgId(), _state.value.members, supplier, product, qty, unitCost, amountPaid, notes)
        }

    fun addExpense(boutiqueId: String, category: ExpenseCategory, description: String, amount: Double) =
        runAction("Dépense enregistrée.") {
            repository.addExpense(currentOrgId(), _state.value.members, boutiqueId, category, description, amount)
        }

    fun recordInventoryCount(product: Product, actualQty: Long, applyAdjustment: Boolean, notes: String?) =
        runAction("Inventaire enregistré dans l'historique.") {
            repository.recordInventoryCount(currentOrgId(), _state.value.members, product, actualQty, applyAdjustment, notes)
        }

    fun recordCustomerPayment(customer: CustomerCredit, amount: Double) =
        runAction("Paiement client enregistré.") {
            repository.recordCustomerPayment(currentOrgId(), _state.value.members, customer, amount)
        }

    fun saveSettings(businessName: String, b1Name: String, b2Name: String, currency: String, autoLogoutMin: Int) {
        viewModelScope.launch {
            prefs.setAutoLogoutMinutes(autoLogoutMin)
        }
        runAction("Paramètres sauvegardés.") {
            repository.updateOrganizationSettings(currentOrgId(), businessName, b1Name, b2Name, currency, autoLogoutMin.toLong())
        }
    }

    fun updateOwnerPin(pin: String?) = runAction(if (pin.isNullOrBlank()) "Code PIN supprimé." else "Code PIN propriétaire activé.") {
        repository.setOwnerPin(currentOrgId(), pin)
    }

    suspend fun recordLogoutEvent() {
        repository.recordLoginEvent(currentOrgId(), _state.value.members, "OWNER", "DECONNEXION")
    }

    private fun currentOrgId(): String = _state.value.organization?.ownerUid?.ifBlank { currentUserId } ?: currentUserId

    private fun runAction(successMsg: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true)
            block().onSuccess {
                _state.value = _state.value.copy(isBusy = false, snackbarMessage = successMsg)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isBusy = false,
                    errorMessage = err.localizedMessage ?: "Une erreur est survenue."
                )
            }
        }
    }
}
