package com.example.ui.items

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.InventoryLog
import com.example.data.model.Product
import com.example.data.model.StockMovementType
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditProductDialog(
    existingProduct: Product? = null,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        sku: String,
        purchasePricePaise: Long,
        sellingPricePaise: Long,
        gstPercent: Long,
        availableStock: Long,
        lowStockLimit: Long,
        unit: String
    ) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current

    var name by remember(existingProduct) { mutableStateOf(existingProduct?.name ?: "") }
    var category by remember(existingProduct) { mutableStateOf(existingProduct?.category ?: "General") }
    var sku by remember(existingProduct) { mutableStateOf(existingProduct?.sku ?: "") }
    var purchaseText by remember(existingProduct) {
        mutableStateOf(existingProduct?.let { CurrencyUtils.paiseToEditableString(it.purchasePricePaise) } ?: "")
    }
    var sellingText by remember(existingProduct) {
        mutableStateOf(existingProduct?.let { CurrencyUtils.paiseToEditableString(it.sellingPricePaise) } ?: "")
    }
    var gstPercent by remember(existingProduct) { mutableLongStateOf(existingProduct?.gstPercent ?: 0L) }
    var stockText by remember(existingProduct) {
        mutableStateOf(existingProduct?.availableStock?.toString() ?: "0")
    }
    var lowLimitText by remember(existingProduct) {
        mutableStateOf(existingProduct?.lowStockLimit?.toString() ?: "5")
    }
    var unit by remember(existingProduct) { mutableStateOf(existingProduct?.unit ?: "pcs") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingProduct == null) strings.addProduct else strings.edit,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(strings.productNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it; error = null },
                        label = { Text(strings.productCategoryLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text(strings.skuLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchaseText,
                        onValueChange = { purchaseText = it; error = null },
                        label = { Text(strings.purchasePriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellingText,
                        onValueChange = { sellingText = it; error = null },
                        label = { Text(strings.sellingPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_selling_price_input")
                    )
                }
                Column {
                    Text(strings.gstPercentLabel, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0L, 5L, 12L, 18L, 28L).forEach { rate ->
                            FilterChip(
                                selected = gstPercent == rate,
                                onClick = { gstPercent = rate },
                                label = { Text("$rate%") }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() }; error = null },
                        label = { Text(strings.availableStockLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowLimitText,
                        onValueChange = { lowLimitText = it.filter { ch -> ch.isDigit() }; error = null },
                        label = { Text(strings.lowStockLimitLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(strings.unitLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) {
                    Text(error!!, color = bookColors.gaveRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pPrice = if (purchaseText.isBlank()) 0L else CurrencyUtils.parseRupeesToPaise(purchaseText)
                    val sPrice = CurrencyUtils.parseRupeesToPaise(sellingText)
                    val stock = stockText.toLongOrNull()
                    val limit = lowLimitText.toLongOrNull()
                    if (name.isBlank() || category.isBlank() || pPrice == null || sPrice == null || stock == null || limit == null) {
                        error = "Please enter valid product details"
                        return@Button
                    }
                    onSave(name, category, sku, pPrice, sPrice, gstPercent, stock, limit, unit.ifBlank { "pcs" })
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_product_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun StockMovementDialog(
    product: Product,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (StockMovementType, Long, String?) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    var movementType by remember { mutableStateOf(StockMovementType.IN) }
    var quantityText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${product.name} (${product.availableStock} ${product.unit})", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = movementType == StockMovementType.IN,
                        onClick = { movementType = StockMovementType.IN },
                        label = { Text(strings.stockIn) }
                    )
                    FilterChip(
                        selected = movementType == StockMovementType.OUT,
                        onClick = { movementType = StockMovementType.OUT },
                        label = { Text(strings.stockOut) }
                    )
                    FilterChip(
                        selected = movementType == StockMovementType.ADJUSTMENT,
                        onClick = { movementType = StockMovementType.ADJUSTMENT },
                        label = { Text(strings.stockAdjust) }
                    )
                }
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter { c -> c.isDigit() }; error = null },
                    label = {
                        Text(
                            if (movementType == StockMovementType.ADJUSTMENT) strings.availableStockLabel
                            else strings.quantityLabel
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(strings.reasonLabel) },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) {
                    Text(error!!, color = bookColors.gaveRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantityText.toLongOrNull()
                    if (qty == null || (movementType != StockMovementType.ADJUSTMENT && qty <= 0L)) {
                        error = "Enter a valid quantity"
                        return@Button
                    }
                    onConfirm(movementType, qty, reason.takeIf { it.isNotBlank() })
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (movementType == StockMovementType.OUT) bookColors.gaveRed else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(strings.confirm, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun StockHistoryDialog(
    logs: List<InventoryLog>,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.stockHistory, fontWeight = FontWeight.Bold) },
        text = {
            if (logs.isEmpty()) {
                Text(strings.noProductsEmptySubtitle, style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(logs, key = { it.id }) { log ->
                        val isPositive = log.quantityDelta >= 0L
                        val tint = if (isPositive) bookColors.gotGreen else bookColors.gaveRed
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, bookColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(log.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${if (isPositive) "+" else ""}${log.quantityDelta} (${log.movementType})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tint
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${log.previousStock} → ${log.newStock}" +
                                        (log.reason?.let { " • $it" } ?: "") +
                                        (log.createdAt?.toDate()?.time?.let { " • ${DateUtils.formatDateTime(it)}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}
