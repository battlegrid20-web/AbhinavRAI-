package com.example.ui.customers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.KhataTransaction
import com.example.data.model.Shop
import com.example.data.model.TransactionType
import com.example.localization.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.PdfAndCsvExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    shop: Shop?,
    customer: Customer,
    transactions: List<KhataTransaction>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onAddGave: () -> Unit,
    onAddGot: () -> Unit,
    onSendReminder: () -> Unit,
    onEditCustomer: () -> Unit,
    onArchiveToggle: (Boolean) -> Unit,
    onDeleteCustomer: () -> Unit,
    onReverseTransaction: (KhataTransaction, String) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var txnToReverse by remember { mutableStateOf<KhataTransaction?>(null) }

    val customerTxns = remember(transactions, customer.id) {
        transactions.filter { it.customerId == customer.id }.sortedByDescending { it.entryDateMillis }
    }

    val netColor = when {
        customer.netBalancePaise > 0L -> bookColors.gaveRed
        customer.netBalancePaise < 0L -> bookColors.gotGreen
        else -> MaterialTheme.colorScheme.primary
    }
    val netLabel = when {
        customer.netBalancePaise > 0L -> strings.youWillGetBadge
        customer.netBalancePaise < 0L -> strings.youWillGiveBadge
        else -> strings.settledBadge
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(customer.name, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                    }
                },
                actions = {
                    IconButton(onClick = onEditCustomer) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.editCustomer)
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (customer.archived) strings.unarchiveCustomer else strings.archiveCustomer) },
                                leadingIcon = {
                                    Icon(
                                        if (customer.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    if (customer.archived) onArchiveToggle(false) else showArchiveConfirm = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.deleteCustomer, color = bookColors.gaveRed) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = bookColors.gaveRed) },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, bookColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onAddGave,
                        colors = ButtonDefaults.buttonColors(containerColor = bookColors.gaveRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("customer_you_gave_button")
                    ) {
                        Text(strings.youGaveButton, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onAddGot,
                        colors = ButtonDefaults.buttonColors(containerColor = bookColors.gotGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("customer_you_got_button")
                    ) {
                        Text(strings.youGotButton, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Customer Profile & Balance Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, bookColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            InitialsAvatar(
                                name = customer.name,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = customer.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = customer.mobileNumber,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!customer.address.isNullOrBlank()) {
                                    Text(
                                        text = customer.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyUtils.formatPaise(kotlin.math.abs(customer.netBalancePaise)),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = netColor
                                )
                                Text(
                                    text = netLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = netColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (!customer.notes.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = customer.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bookColors.gaveRedContainer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(strings.totalUdhar, style = MaterialTheme.typography.labelSmall, color = bookColors.gaveRed)
                                    Text(
                                        CurrencyUtils.formatPaise(customer.totalUdharPaise),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = bookColors.gaveRed
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bookColors.gotGreenContainer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(strings.totalReceived, style = MaterialTheme.typography.labelSmall, color = bookColors.gotGreen)
                                    Text(
                                        CurrencyUtils.formatPaise(customer.totalReceivedPaise),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = bookColors.gotGreen
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (customer.netBalancePaise > 0L) {
                                OutlinedButton(
                                    onClick = onSendReminder,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("customer_send_reminder_button")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.sendReminder, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val pdf = PdfAndCsvExporter.generateCustomerLedgerPdf(
                                        context = context,
                                        shop = shop,
                                        customer = customer,
                                        transactions = customerTxns
                                    )
                                    PdfAndCsvExporter.shareFile(
                                        context = context,
                                        file = pdf,
                                        mimeType = "application/pdf",
                                        chooserTitle = strings.downloadLedgerPdf
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_ledger_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    val pdf = PdfAndCsvExporter.generateCustomerLedgerPdf(
                                        context = context,
                                        shop = shop,
                                        customer = customer,
                                        transactions = customerTxns
                                    )
                                    PdfAndCsvExporter.shareFile(
                                        context = context,
                                        file = pdf,
                                        mimeType = "application/pdf",
                                        chooserTitle = strings.shareLedger,
                                        targetPackage = "com.whatsapp"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.shareLedger.split(" ").first(), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.transactionHistory,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (customerTxns.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noTransactionsEmptyTitle,
                        subtitle = strings.noTransactionsEmptySubtitle
                    )
                }
            } else {
                items(customerTxns, key = { it.id }) { txn ->
                    val type = txn.parsedType()
                    val isGave = type == TransactionType.GAVE || type == TransactionType.ADJUSTMENT
                    val amtColor = if (isGave) bookColors.gaveRed else bookColors.gotGreen
                    val bg = if (isGave) bookColors.gaveRedContainer else bookColors.gotGreenContainer

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, bookColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                                            Text(
                                                text = txn.type,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = amtColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (txn.reversed) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = bookColors.warningAmberContainer
                                            ) {
                                                Text(
                                                    text = strings.reversedTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = bookColors.warningAmber,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = DateUtils.formatDateTime(txn.entryDateMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!txn.notes.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = txn.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = CurrencyUtils.formatPaise(txn.amountPaise),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = amtColor
                                    )
                                    Text(
                                        text = "Bal: ${CurrencyUtils.formatPaise(txn.balanceAfterPaise)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!txn.reversed && type != TransactionType.REVERSAL) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { txnToReverse = txn }) {
                                        Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.reverseEntry, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteCustomer, fontWeight = FontWeight.Bold, color = bookColors.gaveRed) },
            text = { Text(strings.confirmDeleteCustomer) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCustomer()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = bookColors.gaveRed)
                ) {
                    Text(strings.delete, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(strings.archiveCustomer, fontWeight = FontWeight.Bold) },
            text = { Text(strings.confirmArchiveCustomer) },
            confirmButton = {
                Button(onClick = {
                    showArchiveConfirm = false
                    onArchiveToggle(true)
                }) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    txnToReverse?.let { target ->
        ReverseTransactionDialog(
            transaction = target,
            isSubmitting = isSubmitting,
            onDismiss = { txnToReverse = null },
            onConfirmReverse = { reason ->
                txnToReverse = null
                onReverseTransaction(target, reason)
            }
        )
    }
}
