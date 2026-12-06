package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BusinessReport
import com.example.data.model.Customer
import com.example.data.model.InventoryLog
import com.example.data.model.Invoice
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.KhataTransaction
import com.example.data.model.PaymentReminder
import com.example.data.model.Product
import com.example.data.model.ReminderChannel
import com.example.data.model.ReportType
import com.example.data.model.Shop
import com.example.data.model.StockMovementType
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class BookRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in before accessing Firestore." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun shopDoc(uid: String) = userDoc(uid).collection("shops").document("primary")
    private fun customersCol(uid: String) = userDoc(uid).collection("customers")
    private fun transactionsCol(uid: String) = userDoc(uid).collection("transactions")
    private fun productsCol(uid: String) = userDoc(uid).collection("products")
    private fun inventoryLogsCol(uid: String) = userDoc(uid).collection("inventory_logs")
    private fun invoicesCol(uid: String) = userDoc(uid).collection("invoices")
    private fun remindersCol(uid: String) = userDoc(uid).collection("reminders")
    private fun reportsCol(uid: String) = userDoc(uid).collection("reports")

    private fun <T> Flow<T>.logFirestoreStreamError(uid: String, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- Observers ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeShop(uid: String): Flow<Shop?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid/shops/primary"
        emitAll(
            shopDoc(uid).snapshots()
                .map { it.toObject(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeCustomers(uid: String): Flow<List<Customer>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/customers"
        emitAll(
            customersCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeTransactions(uid: String): Flow<List<KhataTransaction>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/transactions"
        emitAll(
            transactionsCol(uid)
                .orderBy("entryDateMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(KhataTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeProducts(uid: String): Flow<List<Product>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/products"
        emitAll(
            productsCol(uid)
                .orderBy("name", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeInventoryLogs(uid: String): Flow<List<InventoryLog>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/inventory_logs"
        emitAll(
            inventoryLogsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { it.toObjects(InventoryLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeInvoices(uid: String): Flow<List<Invoice>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/invoices"
        emitAll(
            invoicesCol(uid)
                .orderBy("invoiceDateMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Invoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeReminders(uid: String): Flow<List<PaymentReminder>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/reminders"
        emitAll(
            remindersCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { it.toObjects(PaymentReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    fun observeReports(uid: String): Flow<List<BusinessReport>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/reports"
        emitAll(
            reportsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(BusinessReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreStreamError(uid, path)
        )
    }

    // --- User Profile & Preferences ---

    suspend fun ensureUserProfile(
        language: String,
        darkMode: Boolean,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        val currentUser = auth.currentUser
        val uid = currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val existing = userDoc(uid).get().await()
            if (!existing.exists()) {
                val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }?.take(100)
                    ?: currentUser.phoneNumber?.takeIf { it.isNotBlank() }
                    ?: "Shop Owner"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to currentUser.email?.take(200),
                    "phone" to currentUser.phoneNumber?.take(30),
                    "language" to (if (language == "hi") "hi" else "en"),
                    "darkMode" to darkMode,
                    "notificationsEnabled" to notificationsEnabled,
                    "deletionRequested" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        language: String? = null,
        darkMode: Boolean? = null,
        notificationsEnabled: Boolean? = null,
        deletionRequested: Boolean? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (language != null) updates["language"] = if (language == "hi") "hi" else "en"
            if (darkMode != null) updates["darkMode"] = darkMode
            if (notificationsEnabled != null) updates["notificationsEnabled"] = notificationsEnabled
            if (deletionRequested != null) updates["deletionRequested"] = deletionRequested

            val existing = userDoc(uid).get().await()
            if (existing.exists()) {
                userDoc(uid).update(updates).await()
            } else {
                ensureUserProfile(
                    language = language ?: "en",
                    darkMode = darkMode ?: false,
                    notificationsEnabled = notificationsEnabled ?: true
                ).getOrThrow()
                if (deletionRequested == true) {
                    userDoc(uid).update(mapOf("deletionRequested" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Shop Registration & Profile ---

    suspend fun saveShop(
        shopName: String,
        ownerName: String,
        mobileNumber: String,
        shopAddress: String,
        businessCategory: String,
        gstNumber: String?,
        logoUri: String?
    ): Result<Unit> {
        var path = "users/shops"
        return try {
            val uid = requireUserId()
            path = "users/$uid/shops/primary"
            val cleanShopName = shopName.trim().take(120)
            val cleanOwner = ownerName.trim().take(100)
            val cleanMobile = mobileNumber.trim().take(20)
            val cleanAddr = shopAddress.trim().take(300)
            val cleanCat = businessCategory.trim().take(80)
            require(cleanShopName.isNotEmpty()) { "Shop name is required" }
            require(cleanOwner.isNotEmpty()) { "Owner name is required" }
            require(cleanMobile.length >= 6) { "Valid mobile number is required" }
            require(cleanAddr.isNotEmpty()) { "Shop address is required" }
            require(cleanCat.isNotEmpty()) { "Business category is required" }

            val existing = shopDoc(uid).get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "shopName" to cleanShopName,
                    "ownerName" to cleanOwner,
                    "mobileNumber" to cleanMobile,
                    "shopAddress" to cleanAddr,
                    "businessCategory" to cleanCat,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                gstNumber?.trim()?.take(30)?.takeIf { it.isNotEmpty() }?.let { updateMap["gstNumber"] = it }
                logoUri?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }?.let { updateMap["logoUri"] = it }
                shopDoc(uid).update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "shopName" to cleanShopName,
                    "ownerName" to cleanOwner,
                    "mobileNumber" to cleanMobile,
                    "shopAddress" to cleanAddr,
                    "businessCategory" to cleanCat,
                    "gstNumber" to gstNumber?.trim()?.take(30)?.takeIf { it.isNotEmpty() },
                    "logoUri" to logoUri?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                    "invoiceCounter" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                shopDoc(uid).set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Customers ---

    suspend fun saveCustomer(
        existingCustomer: Customer?,
        name: String,
        mobileNumber: String,
        address: String?,
        notes: String?,
        openingBalancePaise: Long
    ): Result<String> {
        var path = "users/customers"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanMobile = mobileNumber.trim().take(20)
            require(cleanName.isNotEmpty()) { "Customer name is required" }
            require(cleanMobile.length >= 6) { "Valid mobile number is required" }

            if (existingCustomer == null) {
                val docRef = customersCol(uid).document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "mobileNumber" to cleanMobile,
                    "address" to address?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                    "notes" to notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                    "openingBalancePaise" to openingBalancePaise,
                    "totalUdharPaise" to 0L,
                    "totalReceivedPaise" to 0L,
                    "netBalancePaise" to openingBalancePaise,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = customersCol(uid).document(existingCustomer.id)
                path = docRef.path
                val newNet = openingBalancePaise + existingCustomer.totalUdharPaise - existingCustomer.totalReceivedPaise
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "mobileNumber" to cleanMobile,
                    "openingBalancePaise" to openingBalancePaise,
                    "netBalancePaise" to newNet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                address?.trim()?.take(300)?.let { if (it.isNotEmpty()) updates["address"] = it }
                notes?.trim()?.take(500)?.let { if (it.isNotEmpty()) updates["notes"] = it }
                docRef.update(updates).await()
                Result.success(existingCustomer.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setCustomerArchived(customerId: String, archived: Boolean): Result<Unit> {
        var path = "users/customers/$customerId"
        return try {
            val uid = requireUserId()
            val docRef = customersCol(uid).document(customerId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> {
        var path = "users/customers/$customerId"
        return try {
            val uid = requireUserId()
            val docRef = customersCol(uid).document(customerId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Digital Udhar Khata (Atomic Batch Updates + Audit Reversal) ---

    suspend fun addKhataTransaction(
        customer: Customer,
        type: TransactionType,
        amountPaise: Long,
        notes: String?,
        entryDateMillis: Long,
        dueDateMillis: Long?,
        invoiceId: String? = null
    ): Result<Unit> {
        var path = "users/transactions"
        return try {
            val uid = requireUserId()
            require(amountPaise > 0L) { "Amount must be greater than zero" }
            require(customer.id.isNotBlank()) { "Customer ID required" }

            val custRef = customersCol(uid).document(customer.id)
            val txnRef = transactionsCol(uid).document()
            path = txnRef.path

            val newUdhar: Long
            val newReceived: Long
            when (type) {
                TransactionType.GAVE -> {
                    newUdhar = customer.totalUdharPaise + amountPaise
                    newReceived = customer.totalReceivedPaise
                }
                TransactionType.GOT -> {
                    newUdhar = customer.totalUdharPaise
                    newReceived = customer.totalReceivedPaise + amountPaise
                }
                TransactionType.ADJUSTMENT -> {
                    newUdhar = customer.totalUdharPaise + amountPaise
                    newReceived = customer.totalReceivedPaise
                }
                TransactionType.REVERSAL -> {
                    newUdhar = customer.totalUdharPaise
                    newReceived = customer.totalReceivedPaise + amountPaise
                }
            }
            val newBalance = customer.openingBalancePaise + newUdhar - newReceived

            val batch = db.batch()
            val txnMap = mapOf(
                "userId" to uid,
                "customerId" to customer.id,
                "customerName" to customer.name,
                "type" to type.wireValue,
                "amountPaise" to amountPaise,
                "notes" to notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "entryDateMillis" to entryDateMillis,
                "dueDateMillis" to dueDateMillis,
                "invoiceId" to invoiceId,
                "reversed" to false,
                "balanceAfterPaise" to newBalance,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(txnRef, txnMap)

            val custUpdates = mutableMapOf<String, Any>(
                "totalUdharPaise" to newUdhar,
                "totalReceivedPaise" to newReceived,
                "netBalancePaise" to newBalance,
                "lastTransactionAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (dueDateMillis != null && type == TransactionType.GAVE) {
                custUpdates["dueDateMillis"] = dueDateMillis
            }
            batch.update(custRef, custUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reverseKhataTransaction(
        customer: Customer,
        original: KhataTransaction,
        reason: String
    ): Result<Unit> {
        var path = "users/transactions/${original.id}"
        return try {
            val uid = requireUserId()
            require(!original.reversed) { "Transaction already reversed" }
            val cleanReason = reason.trim().take(400)
            require(cleanReason.isNotEmpty()) { "Reversal reason is required" }

            val origRef = transactionsCol(uid).document(original.id)
            val reversalRef = transactionsCol(uid).document()
            val custRef = customersCol(uid).document(customer.id)
            path = origRef.path

            val isOriginalCredit = original.parsedType() == TransactionType.GAVE ||
                original.parsedType() == TransactionType.ADJUSTMENT

            val newUdhar = if (isOriginalCredit) {
                (customer.totalUdharPaise - original.amountPaise).coerceAtLeast(0L)
            } else {
                customer.totalUdharPaise
            }
            val newReceived = if (!isOriginalCredit) {
                (customer.totalReceivedPaise - original.amountPaise).coerceAtLeast(0L)
            } else {
                customer.totalReceivedPaise
            }
            val newBalance = customer.openingBalancePaise + newUdhar - newReceived

            val batch = db.batch()
            batch.update(
                origRef,
                mapOf(
                    "reversed" to true,
                    "notes" to listOfNotNull(original.notes, "Reversed: $cleanReason").joinToString(" | ").take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val revMap = mapOf(
                "userId" to uid,
                "customerId" to customer.id,
                "customerName" to customer.name,
                "type" to TransactionType.REVERSAL.wireValue,
                "amountPaise" to original.amountPaise,
                "notes" to "Reversal (${original.type}): $cleanReason".take(500),
                "entryDateMillis" to System.currentTimeMillis(),
                "reversedEntryId" to original.id,
                "reversed" to false,
                "balanceAfterPaise" to newBalance,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(reversalRef, revMap)

            batch.update(
                custRef,
                mapOf(
                    "totalUdharPaise" to newUdhar,
                    "totalReceivedPaise" to newReceived,
                    "netBalancePaise" to newBalance,
                    "lastTransactionAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Inventory & Stock Movements ---

    suspend fun saveProduct(
        existing: Product?,
        name: String,
        category: String,
        sku: String,
        purchasePricePaise: Long,
        sellingPricePaise: Long,
        gstPercent: Long,
        availableStock: Long,
        lowStockLimit: Long,
        unit: String
    ): Result<Unit> {
        var path = "users/products"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(120)
            val cleanCat = category.trim().take(80)
            val cleanSku = sku.trim().take(60)
            val cleanUnit = unit.trim().take(20).ifEmpty { "pcs" }
            require(cleanName.isNotEmpty()) { "Product name required" }
            require(cleanCat.isNotEmpty()) { "Category required" }
            require(purchasePricePaise >= 0L && sellingPricePaise >= 0L) { "Prices cannot be negative" }
            require(gstPercent in 0L..28L) { "GST must be between 0% and 28%" }
            require(availableStock >= 0L && lowStockLimit >= 0L) { "Stock cannot be negative" }

            if (existing == null) {
                val prodRef = productsCol(uid).document()
                val logRef = inventoryLogsCol(uid).document()
                path = prodRef.path
                val batch = db.batch()
                batch.set(
                    prodRef,
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "category" to cleanCat,
                        "sku" to cleanSku,
                        "purchasePricePaise" to purchasePricePaise,
                        "sellingPricePaise" to sellingPricePaise,
                        "gstPercent" to gstPercent,
                        "availableStock" to availableStock,
                        "lowStockLimit" to lowStockLimit,
                        "unit" to cleanUnit,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (availableStock > 0L) {
                    batch.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "productId" to prodRef.id,
                            "productName" to cleanName,
                            "movementType" to StockMovementType.IN.wireValue,
                            "quantityDelta" to availableStock,
                            "previousStock" to 0L,
                            "newStock" to availableStock,
                            "reason" to "Opening stock",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val prodRef = productsCol(uid).document(existing.id)
                path = prodRef.path
                prodRef.update(
                    mapOf(
                        "name" to cleanName,
                        "category" to cleanCat,
                        "sku" to cleanSku,
                        "purchasePricePaise" to purchasePricePaise,
                        "sellingPricePaise" to sellingPricePaise,
                        "gstPercent" to gstPercent,
                        "availableStock" to availableStock,
                        "lowStockLimit" to lowStockLimit,
                        "unit" to cleanUnit,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustStock(
        product: Product,
        movementType: StockMovementType,
        quantity: Long,
        reason: String?
    ): Result<Unit> {
        var path = "users/products/${product.id}"
        return try {
            val uid = requireUserId()
            require(quantity >= 0L) { "Quantity must be non-negative" }
            val previous = product.availableStock
            val newStock: Long
            val delta: Long
            when (movementType) {
                StockMovementType.IN -> {
                    require(quantity > 0L) { "Quantity must be > 0" }
                    newStock = previous + quantity
                    delta = quantity
                }
                StockMovementType.OUT, StockMovementType.SALE -> {
                    require(quantity > 0L) { "Quantity must be > 0" }
                    newStock = (previous - quantity).coerceAtLeast(0L)
                    delta = -(previous - newStock)
                }
                StockMovementType.ADJUSTMENT -> {
                    newStock = quantity
                    delta = quantity - previous
                }
            }

            val prodRef = productsCol(uid).document(product.id)
            val logRef = inventoryLogsCol(uid).document()
            path = prodRef.path
            val batch = db.batch()
            batch.update(
                prodRef,
                mapOf(
                    "availableStock" to newStock,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logMap = mapOf(
                "userId" to uid,
                "productId" to product.id,
                "productName" to product.name,
                "movementType" to movementType.wireValue,
                "quantityDelta" to delta,
                "previousStock" to previous,
                "newStock" to newStock,
                "reason" to reason?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(logRef, logMap)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Billing & GST Invoices ---

    suspend fun createInvoice(
        shop: Shop,
        customer: Customer?,
        customerNameInput: String,
        customerMobileInput: String?,
        gstBill: Boolean,
        items: List<InvoiceLineItem>,
        productsSnapshot: List<Product>,
        subtotalPaise: Long,
        discountPaise: Long,
        taxPaise: Long,
        totalPaise: Long,
        paidPaise: Long,
        notes: String?
    ): Result<Invoice> {
        var path = "users/invoices"
        return try {
            val uid = requireUserId()
            require(items.isNotEmpty()) { "At least one item is required" }
            val nextNumber = shop.invoiceCounter + 1L
            val invoiceNumber = "INV-${nextNumber.toString().padStart(4, '0')}"
            val finalCustomerName = (customer?.name ?: customerNameInput.trim()).ifEmpty { "Walk-in Customer" }.take(100)
            val finalMobile = (customer?.mobileNumber ?: customerMobileInput?.trim())?.take(20)?.takeIf { it.isNotEmpty() }
            val clampedPaid = paidPaise.coerceIn(0L, totalPaise)
            val paymentStatus = when {
                clampedPaid >= totalPaise -> InvoicePaymentStatus.PAID
                clampedPaid <= 0L -> InvoicePaymentStatus.UNPAID
                else -> InvoicePaymentStatus.PARTIAL
            }
            val nowMillis = System.currentTimeMillis()

            val invoiceRef = invoicesCol(uid).document()
            path = invoiceRef.path
            val batch = db.batch()

            val invoiceMap = mapOf(
                "userId" to uid,
                "invoiceNumber" to invoiceNumber,
                "customerId" to customer?.id,
                "customerName" to finalCustomerName,
                "customerMobile" to finalMobile,
                "gstBill" to gstBill,
                "items" to items.map { it.toMap() },
                "subtotalPaise" to subtotalPaise,
                "discountPaise" to discountPaise,
                "taxPaise" to taxPaise,
                "totalPaise" to totalPaise,
                "paidPaise" to clampedPaid,
                "paymentStatus" to paymentStatus.wireValue,
                "notes" to notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "invoiceDateMillis" to nowMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(invoiceRef, invoiceMap)

            // Increment shop invoice counter
            batch.update(
                shopDoc(uid),
                mapOf(
                    "invoiceCounter" to nextNumber,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Deduct inventory stock for catalog items
            val productMap = productsSnapshot.associateBy { it.id }
            val aggregatedDeductions = mutableMapOf<String, Long>()
            items.forEach { item ->
                if (item.productId.isNotBlank()) {
                    aggregatedDeductions[item.productId] = (aggregatedDeductions[item.productId] ?: 0L) + item.quantity
                }
            }
            aggregatedDeductions.forEach { (productId, qtySold) ->
                val prod = productMap[productId] ?: return@forEach
                val newStock = (prod.availableStock - qtySold).coerceAtLeast(0L)
                val delta = -(prod.availableStock - newStock)
                batch.update(
                    productsCol(uid).document(productId),
                    mapOf(
                        "availableStock" to newStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    inventoryLogsCol(uid).document(),
                    mapOf(
                        "userId" to uid,
                        "productId" to productId,
                        "productName" to prod.name,
                        "movementType" to StockMovementType.SALE.wireValue,
                        "quantityDelta" to delta,
                        "previousStock" to prod.availableStock,
                        "newStock" to newStock,
                        "reason" to "Invoice $invoiceNumber",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // If customer is linked and has unpaid credit balance, post atomic Udhar entry
            val duePaise = totalPaise - clampedPaid
            if (customer != null && duePaise > 0L) {
                val newUdhar = customer.totalUdharPaise + duePaise
                val newBalance = customer.openingBalancePaise + newUdhar - customer.totalReceivedPaise
                batch.set(
                    transactionsCol(uid).document(),
                    mapOf(
                        "userId" to uid,
                        "customerId" to customer.id,
                        "customerName" to customer.name,
                        "type" to TransactionType.GAVE.wireValue,
                        "amountPaise" to duePaise,
                        "notes" to "Bill $invoiceNumber",
                        "entryDateMillis" to nowMillis,
                        "invoiceId" to invoiceRef.id,
                        "reversed" to false,
                        "balanceAfterPaise" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    customersCol(uid).document(customer.id),
                    mapOf(
                        "totalUdharPaise" to newUdhar,
                        "netBalancePaise" to newBalance,
                        "lastTransactionAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(
                Invoice(
                    id = invoiceRef.id,
                    userId = uid,
                    invoiceNumber = invoiceNumber,
                    customerId = customer?.id,
                    customerName = finalCustomerName,
                    customerMobile = finalMobile,
                    gstBill = gstBill,
                    items = items,
                    subtotalPaise = subtotalPaise,
                    discountPaise = discountPaise,
                    taxPaise = taxPaise,
                    totalPaise = totalPaise,
                    paidPaise = clampedPaid,
                    paymentStatus = paymentStatus.wireValue,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                    invoiceDateMillis = nowMillis
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Reminders & Reports ---

    suspend fun logPaymentReminder(
        customer: Customer,
        pendingAmountPaise: Long,
        dueDateMillis: Long?,
        channel: ReminderChannel,
        message: String
    ): Result<Unit> {
        var path = "users/reminders"
        return try {
            val uid = requireUserId()
            require(pendingAmountPaise > 0L) { "Pending amount must be > 0" }
            val remRef = remindersCol(uid).document()
            path = remRef.path
            val payload = mapOf(
                "userId" to uid,
                "customerId" to customer.id,
                "customerName" to customer.name,
                "customerMobile" to customer.mobileNumber,
                "pendingAmountPaise" to pendingAmountPaise,
                "dueDateMillis" to dueDateMillis,
                "channel" to channel.wireValue,
                "message" to message.trim().take(1000),
                "launchStatus" to "INTENT_LAUNCHED",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            remRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReportSnapshot(
        reportType: ReportType,
        periodLabel: String,
        startMillis: Long,
        endMillis: Long,
        totalSalesPaise: Long,
        totalCollectionsPaise: Long,
        totalUdharPaise: Long,
        totalPaymentsPaise: Long
    ): Result<Unit> {
        var path = "users/reports"
        return try {
            val uid = requireUserId()
            val ref = reportsCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "reportType" to reportType.wireValue,
                    "periodLabel" to periodLabel.trim().take(100),
                    "startMillis" to startMillis,
                    "endMillis" to endMillis,
                    "totalSalesPaise" to totalSalesPaise,
                    "totalCollectionsPaise" to totalCollectionsPaise,
                    "totalUdharPaise" to totalUdharPaise,
                    "totalPaymentsPaise" to totalPaymentsPaise,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Backup & Restore (JSON Export / Import) ---

    suspend fun exportBackupJson(): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val shopSnap = shopDoc(uid).get().await()
            val customersSnap = customersCol(uid).get().await()
            val txnsSnap = transactionsCol(uid).get().await()
            val productsSnap = productsCol(uid).get().await()
            val invoicesSnap = invoicesCol(uid).get().await()

            val root = JSONObject().apply {
                put("app", "BOOK DIGITAL WORK")
                put("exportedAtMillis", System.currentTimeMillis())
                put("shop", shopSnap.data?.let { JSONObject(sanitizeForJson(it)) } ?: JSONObject.NULL)
                put("customers", JSONArray(customersSnap.documents.map { doc ->
                    JSONObject(sanitizeForJson(doc.data ?: emptyMap())).apply { put("_docId", doc.id) }
                }))
                put("transactions", JSONArray(txnsSnap.documents.map { doc ->
                    JSONObject(sanitizeForJson(doc.data ?: emptyMap())).apply { put("_docId", doc.id) }
                }))
                put("products", JSONArray(productsSnap.documents.map { doc ->
                    JSONObject(sanitizeForJson(doc.data ?: emptyMap())).apply { put("_docId", doc.id) }
                }))
                put("invoices", JSONArray(invoicesSnap.documents.map { doc ->
                    JSONObject(sanitizeForJson(doc.data ?: emptyMap())).apply { put("_docId", doc.id) }
                }))
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun restoreBackupJson(jsonText: String): Result<Int> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val root = JSONObject(jsonText)
            require(root.optString("app") == "BOOK DIGITAL WORK") { "Invalid backup file format" }

            var restoredCount = 0
            val batch = db.batch()

            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            for (i in 0 until customersArr.length()) {
                val obj = customersArr.getJSONObject(i)
                val docId = obj.optString("_docId").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) } ?: continue
                val map = mapOf(
                    "userId" to uid,
                    "name" to obj.optString("name", "Customer").take(100),
                    "mobileNumber" to obj.optString("mobileNumber", "0000000000").take(20),
                    "address" to obj.optString("address").take(300).takeIf { it.isNotEmpty() },
                    "notes" to obj.optString("notes").take(500).takeIf { it.isNotEmpty() },
                    "openingBalancePaise" to obj.optLong("openingBalancePaise", 0L),
                    "totalUdharPaise" to obj.optLong("totalUdharPaise", 0L).coerceAtLeast(0L),
                    "totalReceivedPaise" to obj.optLong("totalReceivedPaise", 0L).coerceAtLeast(0L),
                    "netBalancePaise" to obj.optLong("netBalancePaise", 0L),
                    "archived" to obj.optBoolean("archived", false),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(customersCol(uid).document(docId), map)
                restoredCount++
            }

            val productsArr = root.optJSONArray("products") ?: JSONArray()
            for (i in 0 until productsArr.length()) {
                val obj = productsArr.getJSONObject(i)
                val docId = obj.optString("_docId").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) } ?: continue
                val map = mapOf(
                    "userId" to uid,
                    "name" to obj.optString("name", "Item").take(120),
                    "category" to obj.optString("category", "General").take(80),
                    "sku" to obj.optString("sku", "").take(60),
                    "purchasePricePaise" to obj.optLong("purchasePricePaise", 0L).coerceAtLeast(0L),
                    "sellingPricePaise" to obj.optLong("sellingPricePaise", 0L).coerceAtLeast(0L),
                    "gstPercent" to obj.optLong("gstPercent", 0L).coerceIn(0L, 28L),
                    "availableStock" to obj.optLong("availableStock", 0L).coerceAtLeast(0L),
                    "lowStockLimit" to obj.optLong("lowStockLimit", 5L).coerceAtLeast(0L),
                    "unit" to obj.optString("unit", "pcs").take(20).ifEmpty { "pcs" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(productsCol(uid).document(docId), map)
                restoredCount++
            }

            val txnsArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txnsArr.length()) {
                val obj = txnsArr.getJSONObject(i)
                val docId = obj.optString("_docId").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) } ?: continue
                val custId = obj.optString("customerId").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) } ?: continue
                val amount = obj.optLong("amountPaise", 0L)
                if (amount <= 0L) continue
                val map = mapOf(
                    "userId" to uid,
                    "customerId" to custId,
                    "customerName" to obj.optString("customerName", "Customer").take(100),
                    "type" to obj.optString("type", "GAVE"),
                    "amountPaise" to amount,
                    "notes" to obj.optString("notes").take(500).takeIf { it.isNotEmpty() },
                    "entryDateMillis" to obj.optLong("entryDateMillis", System.currentTimeMillis()),
                    "reversed" to obj.optBoolean("reversed", false),
                    "balanceAfterPaise" to obj.optLong("balanceAfterPaise", 0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(transactionsCol(uid).document(docId), map)
                restoredCount++
            }

            batch.commit().await()
            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeForJson(map: Map<String, Any>): Map<String, Any> {
        val out = mutableMapOf<String, Any>()
        map.forEach { (k, v) ->
            when (v) {
                is Timestamp -> out[k] = v.toDate().time
                is Map<*, *> -> {
                    @Suppress("UNCHECKED_CAST")
                    out[k] = sanitizeForJson(v as Map<String, Any>)
                }
                is List<*> -> out[k] = v.map { elem ->
                    if (elem is Timestamp) elem.toDate().time else elem
                }
                else -> out[k] = v
            }
        }
        return out
    }
}
