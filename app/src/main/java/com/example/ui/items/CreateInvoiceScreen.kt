package com.example.ui.items

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.Invoice
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.Product
import com.example.data.model.Shop
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateInvoiceScreen(
    shop: Shop,
    customers: List<Customer>,
    products: List<Product>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSaveInvoice: (
        customer: Customer?,
        customerNameInput: String,
        customerMobileInput: String?,
        gstBill: Boolean,
        items: List<InvoiceLineItem>,
        subtotalPaise: Long,
        discountPaise: Long,
        taxPaise: Long,
        totalPaise: Long,
        paidPaise: Long,
        notes: String?
    ) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    BackHandler(onBack = onBack)

    val activeCustomers = remember(customers) { customers.filter { !it.archived } }
    var isGstBill by remember { mutableStateOf(true) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var customerDropdownExpanded by remember { mutableStateOf(false) }
    var walkInName by remember { mutableStateOf("") }
    var walkInMobile by remember { mutableStateOf("") }

    val lineItems = remember { mutableStateListOf<InvoiceLineItem>() }
    var showAddItemDialog by remember { mutableStateOf(false) }

    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Accurate Paise & BigDecimal calculations
    val subtotalPaise = lineItems.sumOf { it.unitPricePaise * it.quantity }
    val discountPaise = (CurrencyUtils.parseRupeesToPaise(discountText) ?: 0L).coerceIn(0L, subtotalPaise)
    val taxPaise = if (!isGstBill || subtotalPaise == 0L) {
        0L
    } else {
        // Apply discount proportionally across taxable items for accurate GST calculation
        val rawTaxSum = lineItems.sumOf { item ->
            val itemSub = item.unitPricePaise * item.quantity
            val itemDiscount = if (subtotalPaise > 0L) (itemSub * discountPaise) / subtotalPaise else 0L
            val taxable = (itemSub - itemDiscount).coerceAtLeast(0L)
            CurrencyUtils.computeTaxPaise(taxable, item.gstPercent)
        }
        rawTaxSum
    }
    val grandTotalPaise = (subtotalPaise - discountPaise + taxPaise).coerceAtLeast(0L)
    val paidPaise = (if (paidText.isBlank()) grandTotalPaise else (CurrencyUtils.parseRupeesToPaise(paidText) ?: 0L))
        .coerceIn(0L, grandTotalPaise)
    val computedStatus = when {
        grandTotalPaise == 0L -> InvoicePaymentStatus.PAID
        paidPaise >= grandTotalPaise -> InvoicePaymentStatus.PAID
        paidPaise <= 0L -> InvoicePaymentStatus.UNPAID
        else -> InvoicePaymentStatus.PARTIAL
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.newBillTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // GST / Non-GST Switch
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isGstBill) strings.gstBillLabel else strings.nonGstBillLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Next: INV-${(shop.invoiceCounter + 1L).toString().padStart(4, '0')}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isGstBill,
                        onCheckedChange = { isGstBill = it },
                        modifier = Modifier.testTag("gst_bill_switch")
                    )
                }
            }

            // Customer Selection
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = customerDropdownExpanded,
                        onExpandedChange = { customerDropdownExpanded = !customerDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.let { "${it.name} (${it.mobileNumber})" } ?: strings.walkInCustomer,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectCustomerLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = customerDropdownExpanded,
                            onDismissRequest = { customerDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.walkInCustomer) },
                                onClick = {
                                    selectedCustomer = null
                                    customerDropdownExpanded = false
                                }
                            )
                            activeCustomers.forEach { cust ->
                                DropdownMenuItem(
                                    text = { Text("${cust.name} (${cust.mobileNumber})") },
                                    onClick = {
                                        selectedCustomer = cust
                                        customerDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedCustomer == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = walkInName,
                                onValueChange = { walkInName = it },
                                label = { Text(strings.customerNameLabel.removeSuffix(" *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = walkInMobile,
                                onValueChange = { walkInMobile = it.filter { c -> c.isDigit() }.take(12) },
                                label = { Text(strings.mobileNumberLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Line Items
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.inventoryTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = { showAddItemDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_invoice_item_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addLineItem)
                        }
                    }

                    if (lineItems.isEmpty()) {
                        Text(
                            text = strings.addLineItem,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        lineItems.forEachIndexed { index, item ->
                            val itemSub = item.unitPricePaise * item.quantity
                            val itemTax = if (isGstBill) CurrencyUtils.computeTaxPaise(itemSub, item.gstPercent) else 0L
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${item.quantity} x ${CurrencyUtils.formatPaise(item.unitPricePaise)}" +
                                            if (isGstBill && item.gstPercent > 0) " (+${item.gstPercent}% GST)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = CurrencyUtils.formatPaise(itemSub + itemTax),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { lineItems.removeAt(index) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = bookColors.gaveRed)
                                }
                            }
                            if (index < lineItems.lastIndex) HorizontalDivider()
                        }
                    }
                }
            }

            // Discount, Payment & Totals
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            label = { Text(strings.discountRupeesLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = paidText,
                            onValueChange = { paidText = it },
                            label = { Text(strings.paidAmountLabel) },
                            placeholder = { Text(CurrencyUtils.paiseToEditableString(grandTotalPaise)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = computedStatus == InvoicePaymentStatus.PAID,
                            onClick = { paidText = CurrencyUtils.paiseToEditableString(grandTotalPaise) },
                            label = { Text(strings.statusPaid) }
                        )
                        FilterChip(
                            selected = computedStatus == InvoicePaymentStatus.UNPAID,
                            onClick = { paidText = "0" },
                            label = { Text(strings.statusUnpaid) }
                        )
                        FilterChip(
                            selected = computedStatus == InvoicePaymentStatus.PARTIAL,
                            onClick = {
                                val half = grandTotalPaise / 2L
                                paidText = CurrencyUtils.paiseToEditableString(half)
                            },
                            label = { Text(strings.statusPartial) }
                        )
                    }

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text(strings.notesOptionalLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()
                    SummaryLine(strings.subtotalLabel, CurrencyUtils.formatPaiseFullDecimals(subtotalPaise))
                    if (discountPaise > 0L) {
                        SummaryLine(strings.discountRupeesLabel, "-${CurrencyUtils.formatPaiseFullDecimals(discountPaise)}")
                    }
                    if (isGstBill) {
                        SummaryLine(strings.taxGstLabel, CurrencyUtils.formatPaiseFullDecimals(taxPaise))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.grandTotalLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = CurrencyUtils.formatPaiseFullDecimals(grandTotalPaise),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(errorMessage!!, color = bookColors.gaveRed, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (lineItems.isEmpty()) {
                        errorMessage = "Please add at least one product or line item"
                        return@Button
                    }
                    val finalItems = lineItems.map { item ->
                        val sub = item.unitPricePaise * item.quantity
                        val tax = if (isGstBill) CurrencyUtils.computeTaxPaise(sub, item.gstPercent) else 0L
                        item.copy(
                            gstPercent = if (isGstBill) item.gstPercent else 0L,
                            lineTotalPaise = sub + tax
                        )
                    }
                    onSaveInvoice(
                        selectedCustomer,
                        walkInName.ifBlank { strings.walkInCustomer },
                        walkInMobile.takeIf { it.isNotBlank() },
                        isGstBill,
                        finalItems,
                        subtotalPaise,
                        discountPaise,
                        taxPaise,
                        grandTotalPaise,
                        paidPaise,
                        notesText.takeIf { it.isNotBlank() }
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_invoice_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text(strings.saveInvoice, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showAddItemDialog) {
        AddInvoiceLineItemDialog(
            products = products,
            isGstBill = isGstBill,
            onDismiss = { showAddItemDialog = false },
            onAddItem = { item ->
                lineItems.add(item)
                showAddItemDialog = false
            }
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddInvoiceLineItemDialog(
    products: List<Product>,
    isGstBill: Boolean,
    onDismiss: () -> Unit,
    onAddItem: (InvoiceLineItem) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    var selectedProduct by remember { mutableStateOf<Product?>(products.firstOrNull()) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var priceText by remember(selectedProduct) {
        mutableStateOf(selectedProduct?.let { CurrencyUtils.paiseToEditableString(it.sellingPricePaise) } ?: "")
    }
    var gstRate by remember(selectedProduct) { mutableLongStateOf(selectedProduct?.gstPercent ?: 0L) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addLineItem, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (products.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProduct?.let { "${it.name} (Stock: ${it.availableStock})" } ?: strings.customItemName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.inventoryTab) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.customItemName) },
                                onClick = {
                                    selectedProduct = null
                                    priceText = ""
                                    gstRate = 0L
                                    dropdownExpanded = false
                                }
                            )
                            products.forEach { prod ->
                                DropdownMenuItem(
                                    text = { Text("${prod.name} (${CurrencyUtils.formatPaise(prod.sellingPricePaise)})") },
                                    onClick = {
                                        selectedProduct = prod
                                        priceText = CurrencyUtils.paiseToEditableString(prod.sellingPricePaise)
                                        gstRate = prod.gstPercent
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (selectedProduct == null) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it; error = null },
                        label = { Text(strings.customItemName) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { c -> c.isDigit() }; error = null },
                        label = { Text(strings.quantityLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; error = null },
                        label = { Text(strings.sellingPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isGstBill) {
                    Column {
                        Text(strings.gstPercentLabel, style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0L, 5L, 12L, 18L, 28L).forEach { r ->
                                FilterChip(
                                    selected = gstRate == r,
                                    onClick = { gstRate = r },
                                    label = { Text("$r%") }
                                )
                            }
                        }
                    }
                }

                if (!error.isNullOrBlank()) {
                    Text(error!!, color = bookColors.gaveRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val itemName = selectedProduct?.name ?: customName.trim()
                val qty = qtyText.toLongOrNull() ?: 0L
                val unitPrice = CurrencyUtils.parseRupeesToPaise(priceText)
                if (itemName.isEmpty() || qty <= 0L || unitPrice == null) {
                    error = "Enter valid item, quantity, and price"
                    return@Button
                }
                val sub = unitPrice * qty
                val tax = if (isGstBill) CurrencyUtils.computeTaxPaise(sub, gstRate) else 0L
                onAddItem(
                    InvoiceLineItem(
                        productId = selectedProduct?.id ?: "",
                        name = itemName,
                        quantity = qty,
                        unitPricePaise = unitPrice,
                        gstPercent = if (isGstBill) gstRate else 0L,
                        lineTotalPaise = sub + tax
                    )
                )
            }) {
                Text(strings.addLineItem)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
