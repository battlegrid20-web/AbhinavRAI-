package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.BusinessReport
import com.example.data.model.Customer
import com.example.data.model.InventoryLog
import com.example.data.model.Invoice
import com.example.data.model.InvoiceLineItem
import com.example.data.model.KhataTransaction
import com.example.data.model.PaymentReminder
import com.example.data.model.Product
import com.example.data.model.ReminderChannel
import com.example.data.model.ReportType
import com.example.data.model.Shop
import com.example.data.model.StockMovementType
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.BookRepository
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardSummary(
    val totalYouWillGetPaise: Long = 0L,
    val totalYouWillGivePaise: Long = 0L,
    val todaysCollectionPaise: Long = 0L,
    val totalCustomers: Int = 0,
    val pendingPaymentsCount: Int = 0,
    val overduePaymentsCount: Int = 0,
    val totalProducts: Int = 0,
    val lowStockAlertsCount: Int = 0
)

class BookViewModel(
    private val repository: BookRepository,
    private val preferences: AppPreferences,
    val currentUserId: String
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("profile")

    val shopState: StateFlow<UiState<Shop?>> =
        repository.observeShop(currentUserId).toUiStateFlow("shop")

    val customersState: StateFlow<UiState<List<Customer>>> =
        repository.observeCustomers(currentUserId).toUiStateFlow("customers")

    val transactionsState: StateFlow<UiState<List<KhataTransaction>>> =
        repository.observeTransactions(currentUserId).toUiStateFlow("transactions")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts(currentUserId).toUiStateFlow("products")

    val inventoryLogsState: StateFlow<UiState<List<InventoryLog>>> =
        repository.observeInventoryLogs(currentUserId).toUiStateFlow("inventory logs")

    val invoicesState: StateFlow<UiState<List<Invoice>>> =
        repository.observeInvoices(currentUserId).toUiStateFlow("invoices")

    val remindersState: StateFlow<UiState<List<PaymentReminder>>> =
        repository.observeReminders(currentUserId).toUiStateFlow("reminders")

    val reportsState: StateFlow<UiState<List<BusinessReport>>> =
        repository.observeReports(currentUserId).toUiStateFlow("reports")

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        customersState,
        transactionsState,
        productsState,
        invoicesState
    ) { custState, txnState, prodState, invState ->
        val customers = (custState as? UiState.Success)?.data.orEmpty().filter { !it.archived }
        val transactions = (txnState as? UiState.Success)?.data.orEmpty()
        val products = (prodState as? UiState.Success)?.data.orEmpty()
        val invoices = (invState as? UiState.Success)?.data.orEmpty()

        val now = System.currentTimeMillis()
        val todayStart = DateUtils.startOfTodayMillis()

        val totalGet = customers.filter { it.netBalancePaise > 0L }.sumOf { it.netBalancePaise }
        val totalGive = customers.filter { it.netBalancePaise < 0L }.sumOf { -it.netBalancePaise }
        val pendingCount = customers.count { it.netBalancePaise > 0L }
        val overdueCount = customers.count {
            it.netBalancePaise > 0L && it.dueDateMillis != null && it.dueDateMillis < now
        }
        val todaysGot = transactions
            .filter { !it.reversed && it.type == TransactionType.GOT.wireValue && it.entryDateMillis >= todayStart }
            .sumOf { it.amountPaise }
        val todaysInvoicePaid = invoices
            .filter { it.invoiceDateMillis >= todayStart }
            .sumOf { it.paidPaise }
        val lowStockCount = products.count { it.isLowStockAlert() }

        DashboardSummary(
            totalYouWillGetPaise = totalGet,
            totalYouWillGivePaise = totalGive,
            todaysCollectionPaise = todaysGot + todaysInvoicePaid,
            totalCustomers = customers.size,
            pendingPaymentsCount = pendingCount,
            overduePaymentsCount = overdueCount,
            totalProducts = products.size,
            lowStockAlertsCount = lowStockCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardSummary()
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                language = "en",
                darkMode = false,
                notificationsEnabled = true
            )
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun runMutation(
        successMessage: String? = null,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<*>
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val result = block()
                result.onSuccess {
                    if (successMessage != null) _snackbarMessage.value = successMessage
                    onSuccess()
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Operation failed"
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            preferences.setLanguage(code)
            repository.updateUserPreferences(language = code)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDarkMode(enabled)
            repository.updateUserPreferences(darkMode = enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
            repository.updateUserPreferences(notificationsEnabled = enabled)
        }
    }

    fun requestAccountDeletion(successMsg: String) {
        runMutation(successMessage = successMsg) {
            repository.updateUserPreferences(deletionRequested = true)
        }
    }

    fun saveShop(
        shopName: String,
        ownerName: String,
        mobileNumber: String,
        shopAddress: String,
        businessCategory: String,
        gstNumber: String?,
        logoUri: String?,
        successMessage: String,
        onComplete: () -> Unit = {}
    ) {
        runMutation(successMessage = successMessage, onSuccess = onComplete) {
            repository.saveShop(
                shopName = shopName,
                ownerName = ownerName,
                mobileNumber = mobileNumber,
                shopAddress = shopAddress,
                businessCategory = businessCategory,
                gstNumber = gstNumber,
                logoUri = logoUri
            )
        }
    }

    fun saveCustomer(
        existing: Customer?,
        name: String,
        mobileNumber: String,
        address: String?,
        notes: String?,
        openingBalancePaise: Long,
        successMessage: String,
        onComplete: (String) -> Unit = {}
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.saveCustomer(
                    existingCustomer = existing,
                    name = name,
                    mobileNumber = mobileNumber,
                    address = address,
                    notes = notes,
                    openingBalancePaise = openingBalancePaise
                ).onSuccess { id ->
                    _snackbarMessage.value = successMessage
                    onComplete(id)
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to save customer"
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun setCustomerArchived(customerId: String, archived: Boolean, msg: String) {
        runMutation(successMessage = msg) {
            repository.setCustomerArchived(customerId, archived)
        }
    }

    fun deleteCustomer(customerId: String, msg: String, onComplete: () -> Unit = {}) {
        runMutation(successMessage = msg, onSuccess = onComplete) {
            repository.deleteCustomer(customerId)
        }
    }

    fun addKhataTransaction(
        customer: Customer,
        type: TransactionType,
        amountPaise: Long,
        notes: String?,
        entryDateMillis: Long,
        dueDateMillis: Long?,
        successMessage: String,
        onComplete: () -> Unit = {}
    ) {
        runMutation(successMessage = successMessage, onSuccess = onComplete) {
            repository.addKhataTransaction(
                customer = customer,
                type = type,
                amountPaise = amountPaise,
                notes = notes,
                entryDateMillis = entryDateMillis,
                dueDateMillis = dueDateMillis
            )
        }
    }

    fun reverseTransaction(
        customer: Customer,
        transaction: KhataTransaction,
        reason: String,
        successMessage: String,
        onComplete: () -> Unit = {}
    ) {
        runMutation(successMessage = successMessage, onSuccess = onComplete) {
            repository.reverseKhataTransaction(customer, transaction, reason)
        }
    }

    fun saveProduct(
        existing: Product?,
        name: String,
        category: String,
        sku: String,
        purchasePricePaise: Long,
        sellingPricePaise: Long,
        gstPercent: Long,
        availableStock: Long,
        lowStockLimit: Long,
        unit: String,
        successMessage: String,
        onComplete: () -> Unit = {}
    ) {
        runMutation(successMessage = successMessage, onSuccess = onComplete) {
            repository.saveProduct(
                existing = existing,
                name = name,
                category = category,
                sku = sku,
                purchasePricePaise = purchasePricePaise,
                sellingPricePaise = sellingPricePaise,
                gstPercent = gstPercent,
                availableStock = availableStock,
                lowStockLimit = lowStockLimit,
                unit = unit
            )
        }
    }

    fun adjustStock(
        product: Product,
        movementType: StockMovementType,
        quantity: Long,
        reason: String?,
        successMessage: String,
        onComplete: () -> Unit = {}
    ) {
        runMutation(successMessage = successMessage, onSuccess = onComplete) {
            repository.adjustStock(product, movementType, quantity, reason)
        }
    }

    fun createInvoice(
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
        notes: String?,
        successMessage: String,
        onCreated: (Invoice) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.createInvoice(
                    shop = shop,
                    customer = customer,
                    customerNameInput = customerNameInput,
                    customerMobileInput = customerMobileInput,
                    gstBill = gstBill,
                    items = items,
                    productsSnapshot = productsSnapshot,
                    subtotalPaise = subtotalPaise,
                    discountPaise = discountPaise,
                    taxPaise = taxPaise,
                    totalPaise = totalPaise,
                    paidPaise = paidPaise,
                    notes = notes
                ).onSuccess { invoice ->
                    _snackbarMessage.value = successMessage
                    onCreated(invoice)
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to create invoice"
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun logReminder(
        customer: Customer,
        pendingAmountPaise: Long,
        dueDateMillis: Long?,
        channel: ReminderChannel,
        message: String
    ) {
        viewModelScope.launch {
            repository.logPaymentReminder(customer, pendingAmountPaise, dueDateMillis, channel, message)
        }
    }

    fun saveReportSnapshot(
        reportType: ReportType,
        periodLabel: String,
        startMillis: Long,
        endMillis: Long,
        totalSalesPaise: Long,
        totalCollectionsPaise: Long,
        totalUdharPaise: Long,
        totalPaymentsPaise: Long,
        successMessage: String
    ) {
        runMutation(successMessage = successMessage) {
            repository.saveReportSnapshot(
                reportType = reportType,
                periodLabel = periodLabel,
                startMillis = startMillis,
                endMillis = endMillis,
                totalSalesPaise = totalSalesPaise,
                totalCollectionsPaise = totalCollectionsPaise,
                totalUdharPaise = totalUdharPaise,
                totalPaymentsPaise = totalPaymentsPaise
            )
        }
    }

    suspend fun exportBackupJson(): Result<String> = repository.exportBackupJson()

    fun restoreBackupJson(jsonText: String, onRestored: (Int) -> Unit) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.restoreBackupJson(jsonText)
                    .onSuccess { count -> onRestored(count) }
                    .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Restore failed" }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    private companion object {
        const val TAG = "BookVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
