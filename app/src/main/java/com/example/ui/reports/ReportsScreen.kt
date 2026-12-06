package com.example.ui.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.BusinessReport
import com.example.data.model.Customer
import com.example.data.model.Invoice
import com.example.data.model.KhataTransaction
import com.example.data.model.Product
import com.example.data.model.ReportType
import com.example.data.model.Shop
import com.example.data.model.TransactionType
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.PdfAndCsvExporter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    shop: Shop?,
    customers: List<Customer>,
    transactions: List<KhataTransaction>,
    products: List<Product>,
    invoices: List<Invoice>,
    savedReports: List<BusinessReport>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSaveSnapshot: (
        reportType: ReportType,
        periodLabel: String,
        startMillis: Long,
        endMillis: Long,
        totalSalesPaise: Long,
        totalCollectionsPaise: Long,
        totalUdharPaise: Long,
        totalPaymentsPaise: Long
    ) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    var selectedType by remember { mutableStateOf(ReportType.DAILY) }
    var customStartMillis by remember { mutableLongStateOf(DateUtils.startOfMonthMillis()) }
    var customEndMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val (startMillis, endMillis, periodLabel) = remember(selectedType, customStartMillis, customEndMillis, now, strings) {
        when (selectedType) {
            ReportType.DAILY -> Triple(DateUtils.startOfTodayMillis(), now, strings.dailyReport)
            ReportType.WEEKLY -> Triple(DateUtils.startOfWeekMillis(), now, strings.weeklyReport)
            ReportType.MONTHLY -> Triple(DateUtils.startOfMonthMillis(), now, strings.monthlyReport)
            ReportType.CUSTOM -> Triple(
                customStartMillis,
                customEndMillis.coerceAtLeast(customStartMillis),
                "${DateUtils.formatShortDate(customStartMillis)} - ${DateUtils.formatShortDate(customEndMillis)}"
            )
        }
    }

    val periodInvoices = remember(invoices, startMillis, endMillis) {
        invoices.filter { it.invoiceDateMillis in startMillis..endMillis }
    }
    val periodTxns = remember(transactions, startMillis, endMillis) {
        transactions.filter { !it.reversed && it.entryDateMillis in startMillis..endMillis }
    }

    val totalSalesPaise = periodInvoices.sumOf { it.totalPaise }
    val totalInvoiceCollectionsPaise = periodInvoices.sumOf { it.paidPaise }
    val totalUdharPaise = periodTxns.filter { it.type == TransactionType.GAVE.wireValue }.sumOf { it.amountPaise }
    val totalPaymentsPaise = periodTxns.filter { it.type == TransactionType.GOT.wireValue }.sumOf { it.amountPaise }
    val totalCollectionsPaise = totalInvoiceCollectionsPaise + totalPaymentsPaise

    val activeCustomers = remember(customers) { customers.filter { !it.archived } }
    val lowStockProducts = remember(products) { products.filter { it.isLowStockAlert() } }
    val totalInventoryValuePaise = remember(products) { products.sumOf { it.purchasePricePaise * it.availableStock } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.reportsTitle, fontWeight = FontWeight.Bold) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Period Chips & Exports
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == ReportType.DAILY,
                        onClick = { selectedType = ReportType.DAILY },
                        label = { Text(strings.dailyReport) }
                    )
                    FilterChip(
                        selected = selectedType == ReportType.WEEKLY,
                        onClick = { selectedType = ReportType.WEEKLY },
                        label = { Text(strings.weeklyReport) }
                    )
                    FilterChip(
                        selected = selectedType == ReportType.MONTHLY,
                        onClick = { selectedType = ReportType.MONTHLY },
                        label = { Text(strings.monthlyReport) }
                    )
                    FilterChip(
                        selected = selectedType == ReportType.CUSTOM,
                        onClick = {
                            selectedType = ReportType.CUSTOM
                            showDatePicker = true
                        },
                        leadingIcon = { Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (selectedType == ReportType.CUSTOM) periodLabel else strings.customReport) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val pdf = PdfAndCsvExporter.generateBusinessReportPdf(
                                context = context,
                                shop = shop,
                                periodLabel = periodLabel,
                                totalSalesPaise = totalSalesPaise,
                                totalCollectionsPaise = totalCollectionsPaise,
                                totalUdharPaise = totalUdharPaise,
                                totalPaymentsPaise = totalPaymentsPaise,
                                customers = activeCustomers,
                                products = products
                            )
                            PdfAndCsvExporter.shareFile(context, pdf, "application/pdf", strings.exportPdf)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_report_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.exportPdf, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            val csv = PdfAndCsvExporter.generateBusinessReportCsv(
                                context = context,
                                periodLabel = periodLabel,
                                totalSalesPaise = totalSalesPaise,
                                totalCollectionsPaise = totalCollectionsPaise,
                                totalUdharPaise = totalUdharPaise,
                                totalPaymentsPaise = totalPaymentsPaise,
                                customers = activeCustomers,
                                products = products
                            )
                            PdfAndCsvExporter.shareFile(context, csv, "text/csv", strings.exportCsv)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_report_csv_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.exportCsv, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSaveSnapshot(
                            selectedType,
                            periodLabel,
                            startMillis,
                            endMillis,
                            totalSalesPaise,
                            totalCollectionsPaise,
                            totalUdharPaise,
                            totalPaymentsPaise
                        )
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.saveSnapshot)
                }
            }

            // Financial KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportStatCard(
                            label = strings.totalSales,
                            value = CurrencyUtils.formatPaise(totalSalesPaise),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        ReportStatCard(
                            label = strings.totalCollections,
                            value = CurrencyUtils.formatPaise(totalCollectionsPaise),
                            color = bookColors.gotGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportStatCard(
                            label = strings.totalUdhar,
                            value = CurrencyUtils.formatPaise(totalUdharPaise),
                            color = bookColors.gaveRed,
                            modifier = Modifier.weight(1f)
                        )
                        ReportStatCard(
                            label = strings.totalPayments,
                            value = CurrencyUtils.formatPaise(totalPaymentsPaise),
                            color = bookColors.gotGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Customer-Wise Report
            item {
                Text(strings.customerWiseReport, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (activeCustomers.isEmpty()) {
                item {
                    Text(strings.noCustomersEmptyTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(activeCustomers.sortedByDescending { it.netBalancePaise }.take(15), key = { "rep_${it.id}" }) { cust ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, bookColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${strings.totalUdhar}: ${CurrencyUtils.formatPaise(cust.totalUdharPaise)} • ${strings.totalReceived}: ${CurrencyUtils.formatPaise(cust.totalReceivedPaise)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = CurrencyUtils.formatPaise(cust.netBalancePaise),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (cust.netBalancePaise > 0) bookColors.gaveRed else bookColors.gotGreen
                            )
                        }
                    }
                }
            }

            // Inventory & Low Stock Report
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(strings.inventoryReport, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${strings.totalProducts}: ${products.size}", fontWeight = FontWeight.SemiBold)
                        Text("Value: ${CurrencyUtils.formatPaise(totalInventoryValuePaise)}", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Text("${strings.lowStockReport} (${lowStockProducts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(lowStockProducts, key = { "low_${it.id}" }) { prod ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = bookColors.gaveRedContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(prod.name, fontWeight = FontWeight.SemiBold, color = bookColors.gaveRed)
                        Text("${prod.availableStock} / ${prod.lowStockLimit} ${prod.unit}", color = bookColors.gaveRed, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (savedReports.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(strings.savedSnapshots, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(savedReports, key = { it.id }) { rep ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, bookColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${rep.reportType} • ${rep.periodLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${strings.totalSales}: ${CurrencyUtils.formatPaise(rep.totalSalesPaise)} | ${strings.totalCollections}: ${CurrencyUtils.formatPaise(rep.totalCollectionsPaise)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartMillis,
            initialSelectedEndDateMillis = customEndMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    rangeState.selectedStartDateMillis?.let { customStartMillis = it }
                    rangeState.selectedEndDateMillis?.let { customEndMillis = it + 86_399_999L }
                    showDatePicker = false
                }) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DateRangePicker(state = rangeState, modifier = Modifier.height(420.dp))
        }
    }
}

@Composable
private fun ReportStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val bookColors = LocalBookColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, bookColors.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
