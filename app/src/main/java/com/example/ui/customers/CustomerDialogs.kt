package com.example.ui.customers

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.KhataTransaction
import com.example.data.model.TransactionType
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@Composable
fun AddEditCustomerDialog(
    existingCustomer: Customer? = null,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, mobile: String, address: String?, notes: String?, openingBalancePaise: Long) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    var name by remember(existingCustomer) { mutableStateOf(existingCustomer?.name ?: "") }
    var mobile by remember(existingCustomer) { mutableStateOf(existingCustomer?.mobileNumber ?: "") }
    var address by remember(existingCustomer) { mutableStateOf(existingCustomer?.address ?: "") }
    var notes by remember(existingCustomer) { mutableStateOf(existingCustomer?.notes ?: "") }
    var openingText by remember(existingCustomer) {
        mutableStateOf(
            if (existingCustomer != null && existingCustomer.openingBalancePaise != 0L) {
                CurrencyUtils.paiseToEditableString(existingCustomer.openingBalancePaise)
            } else ""
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingCustomer == null) strings.addCustomer else strings.editCustomer,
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
                    label = { Text(strings.customerNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { c -> c.isDigit() || c == '+' }.take(14); error = null },
                    label = { Text(strings.mobileNumberLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_mobile_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.addressOptionalLabel) },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptionalLabel) },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = it; error = null },
                    label = { Text(strings.openingBalanceLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    val trimmedName = name.trim()
                    val trimmedMobile = mobile.trim()
                    if (trimmedName.isEmpty() || trimmedMobile.length < 6) {
                        error = strings.fillRequiredShopFields
                        return@Button
                    }
                    val openingPaise = if (openingText.isBlank()) 0L else {
                        CurrencyUtils.parseSignedRupeesToPaise(openingText) ?: run {
                            error = "Invalid opening balance"
                            return@Button
                        }
                    }
                    onSave(
                        trimmedName,
                        trimmedMobile,
                        address.takeIf { it.isNotBlank() },
                        notes.takeIf { it.isNotBlank() },
                        openingPaise
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_customer_button")
            ) {
                Text(strings.saveCustomer)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddKhataEntryDialog(
    customers: List<Customer>,
    preselectedCustomer: Customer?,
    initialType: TransactionType,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        customer: Customer,
        type: TransactionType,
        amountPaise: Long,
        notes: String?,
        entryDateMillis: Long,
        dueDateMillis: Long?
    ) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    val activeCustomers = remember(customers) { customers.filter { !it.archived } }

    var selectedCustomer by remember(preselectedCustomer, activeCustomers) {
        mutableStateOf(preselectedCustomer ?: activeCustomers.firstOrNull())
    }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    var amountInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var dueDaysOffset by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val isRedType = selectedType == TransactionType.GAVE || selectedType == TransactionType.ADJUSTMENT
    val accentColor = if (isRedType) bookColors.gaveRed else bookColors.gotGreen

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (selectedType) {
                    TransactionType.GAVE -> strings.youGaveButton
                    TransactionType.GOT -> strings.youGotButton
                    else -> strings.adjustEntry
                },
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Type toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == TransactionType.GAVE,
                        onClick = { selectedType = TransactionType.GAVE },
                        label = { Text(strings.youGaveButton, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = bookColors.gaveRedContainer,
                            selectedLabelColor = bookColors.gaveRed
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == TransactionType.GOT,
                        onClick = { selectedType = TransactionType.GOT },
                        label = { Text(strings.youGotButton, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = bookColors.gotGreenContainer,
                            selectedLabelColor = bookColors.gotGreen
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (preselectedCustomer == null) {
                    ExposedDropdownMenuBox(
                        expanded = customerMenuExpanded,
                        onExpandedChange = { customerMenuExpanded = !customerMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.let { "${it.name} (${it.mobileNumber})" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectCustomerLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenuExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = customerMenuExpanded,
                            onDismissRequest = { customerMenuExpanded = false }
                        ) {
                            activeCustomers.forEach { cust ->
                                DropdownMenuItem(
                                    text = { Text("${cust.name} (${cust.mobileNumber})") },
                                    onClick = {
                                        selectedCustomer = cust
                                        customerMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${preselectedCustomer.name} (${preselectedCustomer.mobileNumber})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it; error = null },
                    label = { Text(strings.amountRupeesLabel) },
                    prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = accentColor) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khata_amount_input")
                )

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text(strings.notesOptionalLabel) },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khata_notes_input")
                )

                if (selectedType == TransactionType.GAVE) {
                    Column {
                        Text(
                            text = strings.dueDateOptionalLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(null to "None", 7 to "+7d", 15 to "+15d", 30 to "+30d").forEach { (days, label) ->
                                FilterChip(
                                    selected = dueDaysOffset == days,
                                    onClick = { dueDaysOffset = days },
                                    label = { Text(label) }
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
            Button(
                onClick = {
                    val cust = selectedCustomer
                    if (cust == null) {
                        error = strings.noCustomersEmptyTitle
                        return@Button
                    }
                    val paise = CurrencyUtils.parseRupeesToPaise(amountInput)
                    if (paise == null || paise <= 0L) {
                        error = "Enter a valid amount > ₹0"
                        return@Button
                    }
                    val now = System.currentTimeMillis()
                    val dueMillis = dueDaysOffset?.let { now + it * 86_400_000L }
                    onSave(
                        cust,
                        selectedType,
                        paise,
                        notesInput.takeIf { it.isNotBlank() },
                        now,
                        dueMillis
                    )
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.testTag("save_khata_entry_button")
            ) {
                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun ReverseTransactionDialog(
    transaction: KhataTransaction,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmReverse: (String) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.reverseEntry, fontWeight = FontWeight.Bold, color = bookColors.gaveRed) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bookColors.warningAmberContainer,
                    border = BorderStroke(1.dp, bookColors.warningAmber.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.confirmReversalMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = bookColors.warningAmber,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "${transaction.type}: ${CurrencyUtils.formatPaise(transaction.amountPaise)} (${DateUtils.formatDate(transaction.entryDateMillis)})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; error = null },
                    label = { Text(strings.reversalReasonLabel) },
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
                    if (reason.isBlank()) {
                        error = strings.reversalReasonLabel
                        return@Button
                    }
                    onConfirmReverse(reason.trim())
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = bookColors.gaveRed)
            ) {
                Text(strings.confirm, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
