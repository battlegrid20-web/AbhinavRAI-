package com.example.ui.items

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InventoryLog
import com.example.data.model.Invoice
import com.example.data.model.InvoicePaymentStatus
import com.example.data.model.Product
import com.example.data.model.Shop
import com.example.localization.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.PdfAndCsvExporter

@Composable
fun ItemsAndBillingScreen(
    shop: Shop?,
    products: List<Product>,
    inventoryLogs: List<InventoryLog>,
    invoices: List<Invoice>,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onStockAction: (Product) -> Unit,
    onCreateBill: () -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var showStockHistory by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, searchQuery, lowStockOnly) {
        val q = searchQuery.trim().lowercase()
        products.filter { prod ->
            val matchLow = !lowStockOnly || prod.isLowStockAlert()
            val matchSearch = q.isEmpty() ||
                prod.name.lowercase().contains(q) ||
                prod.category.lowercase().contains(q) ||
                prod.sku.lowercase().contains(q)
            matchLow && matchSearch
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = if (selectedTab == 0) onAddProduct else onCreateBill,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag(if (selectedTab == 0) "fab_add_product" else "fab_create_bill")
            ) {
                Icon(
                    imageVector = if (selectedTab == 0) Icons.Rounded.Add else Icons.Rounded.ReceiptLong,
                    contentDescription = if (selectedTab == 0) strings.addProduct else strings.createBill
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.itemsAndBillingTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (selectedTab == 0) {
                    TextButton(onClick = { showStockHistory = true }) {
                        Icon(Icons.Rounded.History, contentDescription = strings.stockHistory, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.stockHistory, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.inventoryTab) },
                    modifier = Modifier.testTag("tab_inventory")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.invoicesTab) },
                    modifier = Modifier.testTag("tab_invoices")
                )
            }

            if (selectedTab == 0) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchProductsHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !lowStockOnly,
                        onClick = { lowStockOnly = false },
                        label = { Text("${strings.allFilter} (${products.size})") }
                    )
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = true },
                        label = { Text("${strings.lowStockOnly} (${products.count { it.isLowStockAlert() }})") },
                        leadingIcon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                if (filteredProducts.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noProductsEmptyTitle,
                        subtitle = strings.noProductsEmptySubtitle,
                        actionLabel = strings.addProduct,
                        onAction = onAddProduct,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { prod ->
                            val low = prod.isLowStockAlert()
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (low) bookColors.gaveRed.copy(alpha = 0.5f) else bookColors.cardBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = prod.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(prod.category)
                                                    if (prod.sku.isNotBlank()) append(" • SKU: ${prod.sku}")
                                                    append(" • GST ${prod.gstPercent}%")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (low) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = bookColors.gaveRedContainer) {
                                                Text(
                                                    text = strings.lowStockBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = bookColors.gaveRed,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Sell: ${CurrencyUtils.formatPaise(prod.sellingPricePaise)}  |  Buy: ${CurrencyUtils.formatPaise(prod.purchasePricePaise)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${strings.availableStockLabel.removeSuffix(" *")}: ${prod.availableStock} ${prod.unit}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (low) bookColors.gaveRed else bookColors.gotGreen
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            OutlinedButton(
                                                onClick = { onStockAction(prod) },
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("IN/OUT", style = MaterialTheme.typography.labelMedium)
                                            }
                                            IconButton(onClick = { onEditProduct(prod) }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Invoices & Bills Tab
                if (invoices.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noInvoicesEmptyTitle,
                        subtitle = strings.noInvoicesEmptySubtitle,
                        actionLabel = strings.createBill,
                        onAction = onCreateBill,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(invoices, key = { it.id }) { inv ->
                            val statusColor = when (InvoicePaymentStatus.fromWire(inv.paymentStatus)) {
                                InvoicePaymentStatus.PAID -> bookColors.gotGreen
                                InvoicePaymentStatus.UNPAID -> bookColors.gaveRed
                                InvoicePaymentStatus.PARTIAL -> bookColors.warningAmber
                            }
                            val statusBg = when (InvoicePaymentStatus.fromWire(inv.paymentStatus)) {
                                InvoicePaymentStatus.PAID -> bookColors.gotGreenContainer
                                InvoicePaymentStatus.UNPAID -> bookColors.gaveRedContainer
                                InvoicePaymentStatus.PARTIAL -> bookColors.warningAmberContainer
                            }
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
                                            Text(
                                                text = "${inv.invoiceNumber} • ${inv.customerName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${DateUtils.formatDate(inv.invoiceDateMillis)} • ${if (inv.gstBill) strings.gstBillLabel else strings.nonGstBillLabel} • ${inv.items.size} items",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = CurrencyUtils.formatPaise(inv.totalPaise),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                                                Text(
                                                    text = inv.paymentStatus,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val pdf = PdfAndCsvExporter.generateInvoicePdf(context, shop, inv)
                                                PdfAndCsvExporter.shareFile(context, pdf, "application/pdf", strings.downloadInvoicePdf)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.downloadInvoicePdf, style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val pdf = PdfAndCsvExporter.generateInvoicePdf(context, shop, inv)
                                                PdfAndCsvExporter.shareFile(
                                                    context = context,
                                                    file = pdf,
                                                    mimeType = "application/pdf",
                                                    chooserTitle = strings.shareOnWhatsApp,
                                                    targetPackage = "com.whatsapp"
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStockHistory) {
        StockHistoryDialog(logs = inventoryLogs, onDismiss = { showStockHistory = false })
    }
}
