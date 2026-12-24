package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NimbaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    init {
        try {
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
            db.firestoreSettings = settings
        } catch (_: IllegalStateException) {
            // Firestore settings already applied for this instance
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Utilisateur non authentifié. Connectez-vous avec Google.")

    private fun orgDoc(orgId: String) = db.collection("organizations").document(orgId)
    private fun subCol(orgId: String, name: String) = orgDoc(orgId).collection(name)

    private fun <T> Flow<T>.logAndRethrow(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // === PROFILE & ORG ===

    suspend fun ensureOwnerWorkspace(
        businessName: String,
        boutique1Name: String,
        boutique2Name: String,
        currency: String
    ): Result<Organization> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Non connecté"))
        val email = auth.currentUser?.email ?: ""
        val displayName = (auth.currentUser?.displayName ?: email.substringBefore("@")).ifBlank { "Propriétaire" }
        return try {
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val orgRef = orgDoc(uid)
            val existingOrg = orgRef.get().await()
            if (!existingOrg.exists()) {
                val orgMap = mapOf(
                    "ownerUid" to uid,
                    "businessName" to businessName.trim().take(120).ifBlank { "Nimba StockPro" },
                    "boutique1Name" to boutique1Name.trim().take(80).ifBlank { "Boutique 1" },
                    "boutique2Name" to boutique2Name.trim().take(80).ifBlank { "Boutique 2" },
                    "currency" to currency,
                    "autoLogoutMinutes" to 15L,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(orgRef, orgMap)
            }
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(200),
                        "displayName" to displayName.take(120),
                        "orgId" to uid,
                        "role" to "OWNER",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            val org = orgRef.get().await()
                .toObject(Organization::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: Organization(ownerUid = uid, businessName = businessName, boutique1Name = boutique1Name, boutique2Name = boutique2Name, currency = currency, memberUids = listOf(uid))
            recordLoginEvent(uid, listOf(uid), "OWNER", "CONNEXION")
            Result.success(org)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "organizations/$uid")
            Result.failure(e)
        }
    }

    fun observeOrganization(orgId: String): Flow<Organization?> = flow {
        val uid = requireUserId()
        emitAll(
            orgDoc(orgId).snapshots()
                .map { it.toObject(Organization::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, "organizations/$orgId", OperationType.GET)
        )
    }

    suspend fun updateOrganizationSettings(
        orgId: String,
        businessName: String,
        boutique1Name: String,
        boutique2Name: String,
        currency: String,
        autoLogoutMinutes: Long
    ): Result<Unit> = runMutation("organizations/$orgId", OperationType.UPDATE) {
        val uid = requireUserId()
        check(uid == orgId) { "Seul le propriétaire peut modifier les paramètres." }
        orgDoc(orgId).update(
            mapOf(
                "businessName" to businessName.trim().take(120).ifBlank { "Nimba StockPro" },
                "boutique1Name" to boutique1Name.trim().take(80).ifBlank { "Boutique 1" },
                "boutique2Name" to boutique2Name.trim().take(80).ifBlank { "Boutique 2" },
                "currency" to currency,
                "autoLogoutMinutes" to autoLogoutMinutes.coerceIn(0L, 240L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        appendAudit(orgId, listOf(uid), "PARAMETRES", "ORG", orgId, "ALL", "Mise à jour des paramètres de l'entreprise ($boutique1Name / $boutique2Name, $currency).")
    }

    suspend fun setOwnerPin(orgId: String, pin: String?): Result<Unit> = runMutation("organizations/$orgId", OperationType.UPDATE) {
        val uid = requireUserId()
        check(uid == orgId) { "Seul le propriétaire peut modifier le code PIN." }
        val payload = if (pin.isNullOrBlank()) {
            mapOf(
                "ownerPinHash" to "",
                "ownerPinSalt" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            val salt = SecurityUtils.generateSalt()
            val hash = SecurityUtils.hashPin(pin, salt)
            mapOf(
                "ownerPinHash" to hash,
                "ownerPinSalt" to salt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
        orgDoc(orgId).update(payload).await()
        appendAudit(orgId, listOf(uid), "SECURITE_PIN", "ORG", orgId, "ALL", if (pin.isNullOrBlank()) "Code PIN propriétaire désactivé." else "Code PIN propriétaire mis à jour.")
    }

    suspend fun recordLoginEvent(orgId: String, members: List<String>, role: String, eventType: String): Result<Unit> =
        runMutation("organizations/$orgId/loginHistory", OperationType.CREATE) {
            val uid = requireUserId()
            val email = auth.currentUser?.email ?: ""
            val name = (auth.currentUser?.displayName ?: email.substringBefore("@")).ifBlank { "Utilisateur" }
            subCol(orgId, "loginHistory").document().set(
                mapOf(
                    "ownerUid" to orgId,
                    "memberUids" to ensureOwnerIncluded(orgId, members),
                    "userUid" to uid,
                    "userEmail" to email.take(200),
                    "userName" to name.take(120),
                    "role" to role,
                    "eventType" to eventType,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // === REALTIME STREAMS ===

    fun observeProducts(orgId: String): Flow<List<Product>> = observeSharedList(orgId, "products", Product::class.java)
    fun observeSales(orgId: String): Flow<List<Sale>> = observeSharedList(orgId, "sales", Sale::class.java)
    fun observeSuppliers(orgId: String): Flow<List<Supplier>> = observeSharedList(orgId, "suppliers", Supplier::class.java)
    fun observePurchases(orgId: String): Flow<List<Purchase>> = observeSharedList(orgId, "purchases", Purchase::class.java)
    fun observeExpenses(orgId: String): Flow<List<Expense>> = observeSharedList(orgId, "expenses", Expense::class.java)
    fun observeTransfers(orgId: String): Flow<List<Transfer>> = observeSharedList(orgId, "transfers", Transfer::class.java)
    fun observeInventories(orgId: String): Flow<List<InventoryCount>> = observeSharedList(orgId, "inventories", InventoryCount::class.java)
    fun observeCustomers(orgId: String): Flow<List<CustomerCredit>> = observeSharedList(orgId, "customers", CustomerCredit::class.java)

    fun observeEmployees(orgId: String): Flow<List<Employee>> = flow {
        val uid = requireUserId()
        emitAll(
            subCol(orgId, "employees").snapshots()
                .map { snap -> snap.toObjects(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, "organizations/$orgId/employees", OperationType.LIST)
        )
    }

    fun observeAuditLogs(orgId: String): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            subCol(orgId, "auditLogs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, "organizations/$orgId/auditLogs", OperationType.LIST)
        )
    }

    fun observeLoginHistory(orgId: String): Flow<List<LoginEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            subCol(orgId, "loginHistory").snapshots()
                .map { snap ->
                    snap.toObjects(LoginEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, "organizations/$orgId/loginHistory", OperationType.LIST)
        )
    }

    private fun <T : Any> observeSharedList(orgId: String, col: String, clazz: Class<T>): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "organizations/$orgId/$col"
        emitAll(
            subCol(orgId, col)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, path, OperationType.LIST)
        )
    }

    // === PRODUCTS ===

    suspend fun saveProduct(
        orgId: String,
        members: List<String>,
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
    ): Result<String> = runMutation("organizations/$orgId/products", OperationType.WRITE) {
        val uid = requireUserId()
        require(name.isNotBlank()) { "Le nom du produit est obligatoire." }
        require(salePrice >= 0 && purchasePrice >= 0) { "Les prix doivent être positifs." }
        require(minAllowedPrice in 0.0..salePrice) { "Le prix minimum doit être inférieur ou égal au prix de vente." }
        require(quantity >= 0 && minStock >= 0) { "Les quantités doivent être positives." }

        val safeMembers = ensureOwnerIncluded(orgId, members)
        val colRef = subCol(orgId, "products")
        if (existingId.isNullOrBlank()) {
            val docRef = colRef.document()
            val payload = cleanMap(
                "ownerUid" to orgId,
                "memberUids" to safeMembers,
                "name" to name.trim().take(160),
                "barcode" to barcode.trim().take(80),
                "reference" to reference.trim().take(80),
                "category" to category.trim().take(80).ifBlank { "Général" },
                "photoUri" to photoUri?.take(500),
                "purchasePrice" to purchasePrice,
                "salePrice" to salePrice,
                "minAllowedPrice" to minAllowedPrice,
                "quantity" to quantity,
                "minStock" to minStock,
                "supplierId" to supplierId?.takeIf { it.isNotBlank() }?.take(128),
                "supplierName" to supplierName?.takeIf { it.isNotBlank() }?.take(120),
                "manufactureDate" to manufactureDate?.takeIf { it.isNotBlank() }?.take(32),
                "expiryDate" to expiryDate?.takeIf { it.isNotBlank() }?.take(32),
                "boutiqueId" to boutiqueId,
                "createdBy" to uid,
                "updatedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendAudit(orgId, safeMembers, "AJOUT_PRODUIT", "PRODUCT", docRef.id, boutiqueId, "Nouveau produit : $name (Qté : $quantity)", newValue = "Qté=$quantity, Prix=$salePrice")
            docRef.id
        } else {
            val docRef = colRef.document(existingId)
            val updates = cleanMap(
                "name" to name.trim().take(160),
                "barcode" to barcode.trim().take(80),
                "reference" to reference.trim().take(80),
                "category" to category.trim().take(80).ifBlank { "Général" },
                "photoUri" to photoUri?.take(500),
                "purchasePrice" to purchasePrice,
                "salePrice" to salePrice,
                "minAllowedPrice" to minAllowedPrice,
                "quantity" to quantity,
                "minStock" to minStock,
                "supplierId" to supplierId?.takeIf { it.isNotBlank() }?.take(128),
                "supplierName" to supplierName?.takeIf { it.isNotBlank() }?.take(120),
                "manufactureDate" to manufactureDate?.takeIf { it.isNotBlank() }?.take(32),
                "expiryDate" to expiryDate?.takeIf { it.isNotBlank() }?.take(32),
                "boutiqueId" to boutiqueId,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            appendAudit(orgId, safeMembers, "MODIF_PRODUIT", "PRODUCT", existingId, boutiqueId, "Modification : $name", oldValue = oldQty?.let { "Qté=$it" }, newValue = "Qté=$quantity, Prix=$salePrice")
            existingId
        }
    }

    suspend fun deleteProduct(orgId: String, members: List<String>, product: Product): Result<Unit> =
        runMutation("organizations/$orgId/products/${product.id}", OperationType.DELETE) {
            val uid = requireUserId()
            check(uid == orgId) { "Seul le propriétaire peut supprimer un produit." }
            subCol(orgId, "products").document(product.id).delete().await()
            appendAudit(orgId, members, "SUPPRESSION_PRODUIT", "PRODUCT", product.id, product.boutiqueId, "Suppression produit : ${product.name}", oldValue = "Qté=${product.quantity}")
        }

    // === SALES ===

    suspend fun createSale(
        orgId: String,
        members: List<String>,
        boutiqueId: String,
        cart: List<CartItem>,
        discount: Double,
        paymentMethod: PaymentMethod,
        amountPaidInput: Double,
        customerName: String?,
        customerPhone: String?
    ): Result<Sale> = runMutation("organizations/$orgId/sales", OperationType.CREATE) {
        val uid = requireUserId()
        val empName = (auth.currentUser?.displayName ?: auth.currentUser?.email?.substringBefore("@") ?: "Propriétaire").take(120)
        require(cart.isNotEmpty()) { "Le panier est vide." }
        for (line in cart) {
            require(line.quantity > 0) { "Quantité invalide pour ${line.product.name}." }
            require(line.unitPrice >= line.product.minAllowedPrice) {
                "Vente interdite : ${line.product.name} est en dessous du prix minimum autorisé (${FormatUtils.money(line.product.minAllowedPrice)})."
            }
            require(line.quantity <= line.product.quantity) {
                "Stock insuffisant pour ${line.product.name} (disponible : ${line.product.quantity})."
            }
        }
        val subtotal = cart.sumOf { it.lineTotal }
        val safeDiscount = discount.coerceIn(0.0, subtotal)
        val totalAmount = subtotal - safeDiscount
        val totalCost = cart.sumOf { it.lineCost }
        val effectivePaid = when (paymentMethod) {
            PaymentMethod.ESPECES, PaymentMethod.MOBILE -> totalAmount
            PaymentMethod.CREDIT -> 0.0
            PaymentMethod.PARTIEL -> amountPaidInput.coerceIn(0.0, totalAmount)
        }
        val creditBalance = (totalAmount - effectivePaid).coerceAtLeast(0.0)
        if (creditBalance > 0.0) {
            require(!customerName.isNullOrBlank()) { "Veuillez renseigner le nom du client pour une vente à crédit ou paiement partiel." }
        }

        val safeMembers = ensureOwnerIncluded(orgId, members)
        val receiptNumber = "RC-${SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())}"
        val saleRef = subCol(orgId, "sales").document()
        val customerRef = if (creditBalance > 0.0) subCol(orgId, "customers").document() else null

        val itemsList = cart.map {
            mapOf<String, Any>(
                "productId" to it.product.id,
                "productName" to it.product.name,
                "qty" to it.quantity,
                "unitPrice" to it.unitPrice,
                "unitCost" to it.product.purchasePrice
            )
        }

        db.runTransaction { tx ->
            // Verify latest stock server/cache side first
            val prodSnaps = cart.map { tx.get(subCol(orgId, "products").document(it.product.id)) }
            cart.forEachIndexed { idx, line ->
                val curQty = prodSnaps[idx].getLong("quantity") ?: 0L
                if (curQty < line.quantity) {
                    throw IllegalStateException("Stock insuffisant pour ${line.product.name} ($curQty disponible).")
                }
            }
            // Decrement stock
            cart.forEachIndexed { idx, line ->
                val curQty = prodSnaps[idx].getLong("quantity") ?: 0L
                tx.update(
                    subCol(orgId, "products").document(line.product.id),
                    mapOf(
                        "quantity" to (curQty - line.quantity),
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            // Record customer credit if needed
            if (customerRef != null && !customerName.isNullOrBlank()) {
                tx.set(
                    customerRef,
                    cleanMap(
                        "ownerUid" to orgId,
                        "memberUids" to safeMembers,
                        "name" to customerName.trim().take(120),
                        "phone" to (customerPhone?.trim() ?: "").take(40),
                        "boutiqueId" to boutiqueId,
                        "totalCredit" to creditBalance,
                        "totalPaid" to 0.0,
                        "balance" to creditBalance,
                        "notes" to "Reçu $receiptNumber",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            // Create sale record
            val saleMap = cleanMap(
                "ownerUid" to orgId,
                "memberUids" to safeMembers,
                "receiptNumber" to receiptNumber,
                "boutiqueId" to boutiqueId,
                "employeeUid" to uid,
                "employeeName" to empName,
                "customerId" to customerRef?.id,
                "customerName" to customerName?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                "customerPhone" to customerPhone?.trim()?.takeIf { it.isNotBlank() }?.take(40),
                "paymentMethod" to paymentMethod.code,
                "subtotal" to subtotal,
                "discount" to safeDiscount,
                "totalAmount" to totalAmount,
                "amountPaid" to effectivePaid,
                "creditBalance" to creditBalance,
                "totalCost" to totalCost,
                "status" to "VALIDEE",
                "items" to itemsList,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            tx.set(saleRef, saleMap)
        }.await()

        appendAudit(
            orgId, safeMembers, "VENTE", "SALE", saleRef.id, boutiqueId,
            "Vente $receiptNumber — ${paymentMethod.label} — ${cart.size} article(s)",
            newValue = "Total=$totalAmount, Payé=$effectivePaid, Crédit=$creditBalance"
        )

        Sale(
            id = saleRef.id,
            ownerUid = orgId,
            memberUids = safeMembers,
            receiptNumber = receiptNumber,
            boutiqueId = boutiqueId,
            employeeUid = uid,
            employeeName = empName,
            customerName = customerName,
            customerPhone = customerPhone,
            paymentMethod = paymentMethod.code,
            subtotal = subtotal,
            discount = safeDiscount,
            totalAmount = totalAmount,
            amountPaid = effectivePaid,
            creditBalance = creditBalance,
            totalCost = totalCost,
            status = "VALIDEE",
            items = itemsList
        )
    }

    suspend fun cancelSaleAsOwner(orgId: String, members: List<String>, sale: Sale, reason: String): Result<Unit> =
        runMutation("organizations/$orgId/sales/${sale.id}", OperationType.UPDATE) {
            val uid = requireUserId()
            check(uid == orgId) { "Seul le propriétaire peut annuler une vente validée." }
            require(sale.status == "VALIDEE") { "Cette vente est déjà annulée." }
            require(reason.isNotBlank()) { "Veuillez indiquer le motif d'annulation." }

            val parsed = sale.parsedItems()
            db.runTransaction { tx ->
                val prodRefs = parsed.map { subCol(orgId, "products").document(it.productId) }
                val snaps = prodRefs.map { tx.get(it) }
                parsed.forEachIndexed { idx, line ->
                    if (snaps[idx].exists()) {
                        val cur = snaps[idx].getLong("quantity") ?: 0L
                        tx.update(
                            prodRefs[idx],
                            mapOf("quantity" to (cur + line.qty), "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                }
                tx.update(
                    subCol(orgId, "sales").document(sale.id),
                    mapOf(
                        "status" to "ANNULEE",
                        "cancelReason" to reason.trim().take(300),
                        "cancelledBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            appendAudit(
                orgId, members, "ANNULATION_VENTE", "SALE", sale.id, sale.boutiqueId,
                "Annulation du reçu ${sale.receiptNumber} : $reason",
                oldValue = "VALIDEE (${sale.totalAmount})",
                newValue = "ANNULEE"
            )
        }

    // === TRANSFERS ===

    suspend fun requestTransfer(
        orgId: String,
        members: List<String>,
        product: Product,
        toBoutique: String,
        quantity: Long,
        notes: String?
    ): Result<Unit> = runMutation("organizations/$orgId/transfers", OperationType.CREATE) {
        val uid = requireUserId()
        require(product.boutiqueId != toBoutique) { "La boutique source et la destination doivent être différentes." }
        require(quantity > 0) { "La quantité transférée doit être positive." }
        require(quantity <= product.quantity) { "Stock insuffisant (${product.quantity} disponible)." }

        val safeMembers = ensureOwnerIncluded(orgId, members)
        val docRef = subCol(orgId, "transfers").document()
        docRef.set(
            cleanMap(
                "ownerUid" to orgId,
                "memberUids" to safeMembers,
                "productId" to product.id,
                "productName" to product.name.take(160),
                "barcode" to product.barcode.takeIf { it.isNotBlank() }?.take(80),
                "fromBoutique" to product.boutiqueId,
                "toBoutique" to toBoutique,
                "quantity" to quantity,
                "status" to "EN_ATTENTE",
                "requestedBy" to uid,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        appendAudit(orgId, safeMembers, "DEMANDE_TRANSFERT", "TRANSFER", docRef.id, product.boutiqueId, "Transfert demandé : $quantity x ${product.name} (${product.boutiqueId} → $toBoutique)")
    }

    suspend fun validateTransfer(
        orgId: String,
        members: List<String>,
        transfer: Transfer,
        approve: Boolean,
        allProducts: List<Product>
    ): Result<Unit> = runMutation("organizations/$orgId/transfers/${transfer.id}", OperationType.UPDATE) {
        val uid = requireUserId()
        check(uid == orgId) { "Seul le propriétaire peut valider ou refuser un transfert." }
        require(transfer.status == "EN_ATTENTE") { "Ce transfert a déjà été traité." }

        val safeMembers = ensureOwnerIncluded(orgId, members)
        if (!approve) {
            subCol(orgId, "transfers").document(transfer.id).update(
                mapOf(
                    "status" to "REFUSEE",
                    "validatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAudit(orgId, safeMembers, "REFUS_TRANSFERT", "TRANSFER", transfer.id, transfer.fromBoutique, "Transfert refusé : ${transfer.productName}")
            return@runMutation
        }

        val srcProduct = allProducts.firstOrNull { it.id == transfer.productId }
            ?: throw IllegalStateException("Produit source introuvable.")
        val destExisting = allProducts.firstOrNull {
            it.boutiqueId == transfer.toBoutique &&
                ((it.barcode.isNotBlank() && it.barcode == srcProduct.barcode) || it.name.equals(srcProduct.name, ignoreCase = true))
        }

        db.runTransaction { tx ->
            val srcRef = subCol(orgId, "products").document(srcProduct.id)
            val srcSnap = tx.get(srcRef)
            val curSrcQty = srcSnap.getLong("quantity") ?: 0L
            if (curSrcQty < transfer.quantity) {
                throw IllegalStateException("Stock source insuffisant ($curSrcQty disponible).")
            }
            tx.update(srcRef, mapOf("quantity" to (curSrcQty - transfer.quantity), "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp()))
            if (destExisting != null) {
                val destRef = subCol(orgId, "products").document(destExisting.id)
                val destSnap = tx.get(destRef)
                val curDestQty = destSnap.getLong("quantity") ?: 0L
                tx.update(destRef, mapOf("quantity" to (curDestQty + transfer.quantity), "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                val newDestRef = subCol(orgId, "products").document()
                tx.set(
                    newDestRef,
                    cleanMap(
                        "ownerUid" to orgId,
                        "memberUids" to safeMembers,
                        "name" to srcProduct.name,
                        "barcode" to srcProduct.barcode,
                        "reference" to srcProduct.reference,
                        "category" to srcProduct.category,
                        "photoUri" to srcProduct.photoUri,
                        "purchasePrice" to srcProduct.purchasePrice,
                        "salePrice" to srcProduct.salePrice,
                        "minAllowedPrice" to srcProduct.minAllowedPrice,
                        "quantity" to transfer.quantity,
                        "minStock" to srcProduct.minStock,
                        "supplierId" to srcProduct.supplierId,
                        "supplierName" to srcProduct.supplierName,
                        "manufactureDate" to srcProduct.manufactureDate,
                        "expiryDate" to srcProduct.expiryDate,
                        "boutiqueId" to transfer.toBoutique,
                        "createdBy" to uid,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            tx.update(
                subCol(orgId, "transfers").document(transfer.id),
                mapOf("status" to "VALIDEE", "validatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())
            )
        }.await()

        appendAudit(orgId, safeMembers, "VALIDATION_TRANSFERT", "TRANSFER", transfer.id, transfer.toBoutique, "Transfert validé : ${transfer.quantity} x ${transfer.productName} (${transfer.fromBoutique} → ${transfer.toBoutique})")
    }

    // === EMPLOYEES ===

    suspend fun saveEmployee(
        orgId: String,
        members: List<String>,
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
    ): Result<Unit> = runMutation("organizations/$orgId/employees", OperationType.WRITE) {
        val uid = requireUserId()
        check(uid == orgId) { "Seul le propriétaire peut gérer les comptes employés." }
        require(name.isNotBlank() && email.contains("@")) { "Nom et email valides requis." }
        val safeMembers = ensureOwnerIncluded(orgId, members)
        val col = subCol(orgId, "employees")
        if (existingId.isNullOrBlank()) {
            val doc = col.document()
            doc.set(
                mapOf(
                    "ownerUid" to orgId,
                    "memberUids" to safeMembers,
                    "name" to name.trim().take(120),
                    "email" to email.trim().lowercase().take(200),
                    "phone" to phone.trim().take(40),
                    "boutiqueAccess" to boutiqueAccess,
                    "active" to active,
                    "canSell" to canSell,
                    "canManageProducts" to canManageProducts,
                    "canManagePurchases" to canManagePurchases,
                    "canManageExpenses" to canManageExpenses,
                    "canDoInventory" to canDoInventory,
                    "canViewReports" to canViewReports,
                    "canTransfer" to canTransfer,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAudit(orgId, safeMembers, "AJOUT_EMPLOYE", "EMPLOYEE", doc.id, boutiqueAccess, "Création compte employé : $name ($email)")
        } else {
            col.document(existingId).update(
                mapOf(
                    "name" to name.trim().take(120),
                    "email" to email.trim().lowercase().take(200),
                    "phone" to phone.trim().take(40),
                    "boutiqueAccess" to boutiqueAccess,
                    "active" to active,
                    "canSell" to canSell,
                    "canManageProducts" to canManageProducts,
                    "canManagePurchases" to canManagePurchases,
                    "canManageExpenses" to canManageExpenses,
                    "canDoInventory" to canDoInventory,
                    "canViewReports" to canViewReports,
                    "canTransfer" to canTransfer,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAudit(orgId, safeMembers, "MODIF_EMPLOYE", "EMPLOYEE", existingId, boutiqueAccess, "Mise à jour employé : $name (actif=$active)")
        }
    }

    // === SUPPLIERS & PURCHASES ===

    suspend fun saveSupplier(
        orgId: String,
        members: List<String>,
        name: String,
        phone: String,
        address: String,
        notes: String?
    ): Result<Unit> = runMutation("organizations/$orgId/suppliers", OperationType.CREATE) {
        requireUserId()
        require(name.isNotBlank()) { "Le nom du fournisseur est requis." }
        val safeMembers = ensureOwnerIncluded(orgId, members)
        val doc = subCol(orgId, "suppliers").document()
        doc.set(
            cleanMap(
                "ownerUid" to orgId,
                "memberUids" to safeMembers,
                "name" to name.trim().take(140),
                "phone" to phone.trim().take(40),
                "address" to address.trim().take(250),
                "totalPurchased" to 0.0,
                "totalPaid" to 0.0,
                "debtRemaining" to 0.0,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        appendAudit(orgId, safeMembers, "AJOUT_FOURNISSEUR", "SUPPLIER", doc.id, "ALL", "Nouveau fournisseur : $name")
    }

    suspend fun paySupplierDebt(orgId: String, members: List<String>, supplier: Supplier, amount: Double): Result<Unit> =
        runMutation("organizations/$orgId/suppliers/${supplier.id}", OperationType.UPDATE) {
            requireUserId()
            require(amount > 0 && amount <= supplier.debtRemaining) { "Montant invalide (dette : ${supplier.debtRemaining})." }
            val newPaid = supplier.totalPaid + amount
            val newDebt = (supplier.debtRemaining - amount).coerceAtLeast(0.0)
            subCol(orgId, "suppliers").document(supplier.id).update(
                mapOf("totalPaid" to newPaid, "debtRemaining" to newDebt, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            appendAudit(orgId, members, "REGLEMENT_FOURNISSEUR", "SUPPLIER", supplier.id, "ALL", "Paiement fournisseur ${supplier.name} : $amount", oldValue = "Dette=${supplier.debtRemaining}", newValue = "Dette=$newDebt")
        }

    suspend fun recordPurchase(
        orgId: String,
        members: List<String>,
        supplier: Supplier,
        product: Product,
        quantity: Long,
        unitCost: Double,
        amountPaid: Double,
        notes: String?
    ): Result<Unit> = runMutation("organizations/$orgId/purchases", OperationType.CREATE) {
        val uid = requireUserId()
        require(quantity > 0 && unitCost >= 0) { "Quantité et coût unitaire invalides." }
        val totalAmount = quantity * unitCost
        val safePaid = amountPaid.coerceIn(0.0, totalAmount)
        val addedDebt = totalAmount - safePaid
        val safeMembers = ensureOwnerIncluded(orgId, members)
        val purRef = subCol(orgId, "purchases").document()

        db.runTransaction { tx ->
            val prodRef = subCol(orgId, "products").document(product.id)
            val supRef = subCol(orgId, "suppliers").document(supplier.id)
            val pSnap = tx.get(prodRef)
            val sSnap = tx.get(supRef)
            val curQty = pSnap.getLong("quantity") ?: 0L
            val curTotal = sSnap.getDouble("totalPurchased") ?: 0.0
            val curPaid = sSnap.getDouble("totalPaid") ?: 0.0
            val curDebt = sSnap.getDouble("debtRemaining") ?: 0.0

            tx.update(prodRef, mapOf("quantity" to (curQty + quantity), "purchasePrice" to unitCost, "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp()))
            tx.update(supRef, mapOf("totalPurchased" to (curTotal + totalAmount), "totalPaid" to (curPaid + safePaid), "debtRemaining" to (curDebt + addedDebt), "updatedAt" to FieldValue.serverTimestamp()))
            tx.set(
                purRef,
                cleanMap(
                    "ownerUid" to orgId,
                    "memberUids" to safeMembers,
                    "supplierId" to supplier.id,
                    "supplierName" to supplier.name.take(140),
                    "boutiqueId" to product.boutiqueId,
                    "productId" to product.id,
                    "productName" to product.name.take(160),
                    "quantity" to quantity,
                    "unitCost" to unitCost,
                    "totalAmount" to totalAmount,
                    "amountPaid" to safePaid,
                    "status" to "VALIDEE",
                    "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        appendAudit(orgId, safeMembers, "ACHAT_STOCK", "PURCHASE", purRef.id, product.boutiqueId, "Entrée stock : +$quantity x ${product.name} (${supplier.name})", newValue = "Total=$totalAmount, Payé=$safePaid")
    }

    // === EXPENSES ===

    suspend fun addExpense(
        orgId: String,
        members: List<String>,
        boutiqueId: String,
        category: ExpenseCategory,
        description: String,
        amount: Double
    ): Result<Unit> = runMutation("organizations/$orgId/expenses", OperationType.CREATE) {
        val uid = requireUserId()
        require(description.isNotBlank() && amount > 0) { "Description et montant positif requis." }
        val safeMembers = ensureOwnerIncluded(orgId, members)
        val doc = subCol(orgId, "expenses").document()
        doc.set(
            mapOf(
                "ownerUid" to orgId,
                "memberUids" to safeMembers,
                "boutiqueId" to boutiqueId,
                "category" to category.code,
                "description" to description.trim().take(300),
                "amount" to amount,
                "dateLabel" to FormatUtils.todayDisplay(),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        appendAudit(orgId, safeMembers, "DEPENSE", "EXPENSE", doc.id, boutiqueId, "${category.label} : $description ($amount)")
    }

    // === INVENTORY ===

    suspend fun recordInventoryCount(
        orgId: String,
        members: List<String>,
        product: Product,
        actualQty: Long,
        applyAdjustment: Boolean,
        notes: String?
    ): Result<Unit> = runMutation("organizations/$orgId/inventories", OperationType.CREATE) {
        val uid = requireUserId()
        require(actualQty >= 0) { "La quantité réelle doit être positive ou nulle." }
        val safeMembers = ensureOwnerIncluded(orgId, members)
        val variance = actualQty - product.quantity
        val invRef = subCol(orgId, "inventories").document()

        db.runTransaction { tx ->
            if (applyAdjustment && variance != 0L) {
                tx.update(
                    subCol(orgId, "products").document(product.id),
                    mapOf("quantity" to actualQty, "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            tx.set(
                invRef,
                cleanMap(
                    "ownerUid" to orgId,
                    "memberUids" to safeMembers,
                    "boutiqueId" to product.boutiqueId,
                    "productId" to product.id,
                    "productName" to product.name.take(160),
                    "systemQty" to product.quantity,
                    "actualQty" to actualQty,
                    "variance" to variance,
                    "adjusted" to (applyAdjustment && variance != 0L),
                    "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    "countedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        appendAudit(
            orgId, safeMembers, "INVENTAIRE", "INVENTORY", invRef.id, product.boutiqueId,
            "Comptage ${product.name} (écart=$variance, ajusté=${applyAdjustment && variance != 0L})",
            oldValue = "Système=${product.quantity}",
            newValue = "Réel=$actualQty"
        )
    }

    // === CUSTOMER CREDITS ===

    suspend fun recordCustomerPayment(orgId: String, members: List<String>, customer: CustomerCredit, amount: Double): Result<Unit> =
        runMutation("organizations/$orgId/customers/${customer.id}", OperationType.UPDATE) {
            requireUserId()
            require(amount > 0 && amount <= customer.balance) { "Montant invalide (solde dû : ${customer.balance})." }
            val newPaid = customer.totalPaid + amount
            val newBalance = (customer.balance - amount).coerceAtLeast(0.0)
            subCol(orgId, "customers").document(customer.id).update(
                mapOf("totalPaid" to newPaid, "balance" to newBalance, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            appendAudit(orgId, members, "REGLEMENT_CLIENT", "CUSTOMER", customer.id, customer.boutiqueId, "Paiement client ${customer.name} : $amount", oldValue = "Solde=${customer.balance}", newValue = "Solde=$newBalance")
        }

    // === INTERNAL HELPERS ===

    private suspend fun appendAudit(
        orgId: String,
        members: List<String>,
        action: String,
        entityType: String,
        entityId: String,
        boutiqueId: String,
        details: String,
        oldValue: String? = null,
        newValue: String? = null
    ) {
        val uid = auth.currentUser?.uid ?: return
        val name = (auth.currentUser?.displayName ?: auth.currentUser?.email?.substringBefore("@") ?: "Utilisateur").take(120)
        try {
            subCol(orgId, "auditLogs").document().set(
                cleanMap(
                    "ownerUid" to orgId,
                    "memberUids" to ensureOwnerIncluded(orgId, members),
                    "action" to action.take(80),
                    "entityType" to entityType.take(60),
                    "entityId" to entityId.take(128),
                    "boutiqueId" to boutiqueId.take(20),
                    "userUid" to uid,
                    "userName" to name,
                    "oldValue" to oldValue?.take(500),
                    "newValue" to newValue?.take(500),
                    "details" to details.take(600),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Audit log failures should never break primary transaction feedback
        }
    }

    private fun ensureOwnerIncluded(orgId: String, members: List<String>): List<String> =
        (members + orgId).distinct().take(40)

    private fun cleanMap(vararg pairs: Pair<String, Any?>): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        for ((k, v) in pairs) {
            if (v != null) map[k] = v
        }
        return map
    }

    private suspend fun <T> runMutation(
        path: String,
        op: OperationType,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
