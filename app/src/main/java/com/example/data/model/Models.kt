package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val language: String = "en",
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val deletionRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "",
    val ownerName: String = "",
    val mobileNumber: String = "",
    val shopAddress: String = "",
    val businessCategory: String = "",
    val gstNumber: String? = null,
    val logoUri: String? = null,
    val invoiceCounter: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mobileNumber: String = "",
    val address: String? = null,
    val notes: String? = null,
    val openingBalancePaise: Long = 0L,
    val totalUdharPaise: Long = 0L,
    val totalReceivedPaise: Long = 0L,
    val netBalancePaise: Long = 0L,
    val dueDateMillis: Long? = null,
    val archived: Boolean = false,
    val lastTransactionAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TransactionType(val wireValue: String) {
    GAVE("GAVE"),
    GOT("GOT"),
    ADJUSTMENT("ADJUSTMENT"),
    REVERSAL("REVERSAL");

    companion object {
        fun fromWire(raw: String): TransactionType =
            entries.firstOrNull { it.wireValue == raw } ?: GAVE
    }
}

@Keep
@IgnoreExtraProperties
data class KhataTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val type: String = TransactionType.GAVE.wireValue,
    val amountPaise: Long = 0L,
    val notes: String? = null,
    val entryDateMillis: Long = 0L,
    val dueDateMillis: Long? = null,
    val invoiceId: String? = null,
    val reversedEntryId: String? = null,
    val reversed: Boolean = false,
    val balanceAfterPaise: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): TransactionType = TransactionType.fromWire(type)
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "",
    val sku: String = "",
    val purchasePricePaise: Long = 0L,
    val sellingPricePaise: Long = 0L,
    val gstPercent: Long = 0L,
    val availableStock: Long = 0L,
    val lowStockLimit: Long = 5L,
    val unit: String = "pcs",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isLowStockAlert(): Boolean = availableStock <= lowStockLimit
}

enum class StockMovementType(val wireValue: String) {
    IN("IN"),
    OUT("OUT"),
    ADJUSTMENT("ADJUSTMENT"),
    SALE("SALE");

    companion object {
        fun fromWire(raw: String): StockMovementType =
            entries.firstOrNull { it.wireValue == raw } ?: IN
    }
}

@Keep
@IgnoreExtraProperties
data class InventoryLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val movementType: String = StockMovementType.IN.wireValue,
    val quantityDelta: Long = 0L,
    val previousStock: Long = 0L,
    val newStock: Long = 0L,
    val reason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvoiceLineItem(
    val productId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val unitPricePaise: Long = 0L,
    val gstPercent: Long = 0L,
    val lineTotalPaise: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "quantity" to quantity,
        "unitPricePaise" to unitPricePaise,
        "gstPercent" to gstPercent,
        "lineTotalPaise" to lineTotalPaise
    )
}

enum class InvoicePaymentStatus(val wireValue: String) {
    PAID("PAID"),
    UNPAID("UNPAID"),
    PARTIAL("PARTIAL");

    companion object {
        fun fromWire(raw: String): InvoicePaymentStatus =
            entries.firstOrNull { it.wireValue == raw } ?: UNPAID
    }
}

@Keep
@IgnoreExtraProperties
data class Invoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: String = "",
    val customerId: String? = null,
    val customerName: String = "",
    val customerMobile: String? = null,
    val gstBill: Boolean = false,
    val items: List<InvoiceLineItem> = emptyList(),
    val subtotalPaise: Long = 0L,
    val discountPaise: Long = 0L,
    val taxPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val paidPaise: Long = 0L,
    val paymentStatus: String = InvoicePaymentStatus.UNPAID.wireValue,
    val notes: String? = null,
    val invoiceDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ReminderChannel(val wireValue: String) {
    WHATSAPP("WHATSAPP"),
    SMS("SMS"),
    SHARE("SHARE");

    companion object {
        fun fromWire(raw: String): ReminderChannel =
            entries.firstOrNull { it.wireValue == raw } ?: WHATSAPP
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerMobile: String = "",
    val pendingAmountPaise: Long = 0L,
    val dueDateMillis: Long? = null,
    val channel: String = ReminderChannel.WHATSAPP.wireValue,
    val message: String = "",
    val launchStatus: String = "INTENT_LAUNCHED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ReportType(val wireValue: String) {
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    CUSTOM("CUSTOM");

    companion object {
        fun fromWire(raw: String): ReportType =
            entries.firstOrNull { it.wireValue == raw } ?: DAILY
    }
}

@Keep
@IgnoreExtraProperties
data class BusinessReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportType: String = ReportType.DAILY.wireValue,
    val periodLabel: String = "",
    val startMillis: Long = 0L,
    val endMillis: Long = 0L,
    val totalSalesPaise: Long = 0L,
    val totalCollectionsPaise: Long = 0L,
    val totalUdharPaise: Long = 0L,
    val totalPaymentsPaise: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
