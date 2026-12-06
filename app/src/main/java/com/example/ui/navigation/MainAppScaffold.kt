package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Customer
import com.example.data.model.Product
import com.example.data.model.Shop
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.localization.LocalStrings
import com.example.ui.customers.AddEditCustomerDialog
import com.example.ui.customers.AddKhataEntryDialog
import com.example.ui.customers.CustomerDetailScreen
import com.example.ui.customers.CustomersScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.items.AddEditProductDialog
import com.example.ui.items.CreateInvoiceScreen
import com.example.ui.items.ItemsAndBillingScreen
import com.example.ui.items.StockMovementDialog
import com.example.ui.khata.KhataScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.reminders.ReminderPreviewDialog
import com.example.ui.reports.ReportsScreen
import com.example.ui.shop.ShopRegistrationScreen
import com.example.ui.viewmodel.BookViewModel
import com.example.util.PdfAndCsvExporter

enum class MainTab { HOME, CUSTOMERS, KHATA, ITEMS, PROFILE }

private sealed interface SubScreen {
    data object None : SubScreen
    data class CustomerDetail(val customerId: String) : SubScreen
    data object CreateInvoice : SubScreen
    data object Reports : SubScreen
    data object EditShop : SubScreen
}

@Composable
fun MainAppScaffold(
    viewModel: BookViewModel,
    shop: Shop,
    currentLanguage: String,
    darkMode: Boolean,
    notificationsEnabled: Boolean,
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val logsState by viewModel.inventoryLogsState.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val userProfile = (userProfileState as? UiState.Success)?.data

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }

    // Shared Action Dialog States
    var showCustomerDialog by remember { mutableStateOf<Pair<Boolean, Customer?>>(false to null) }
    var khataEntryDialog by remember { mutableStateOf<Pair<TransactionType, Customer?>?>(null) }
    var reminderTarget by remember { mutableStateOf<Customer?>(null) }
    var productDialog by remember { mutableStateOf<Pair<Boolean, Product?>>(false to null) }
    var stockTarget by remember { mutableStateOf<Product?>(null) }

    // Secondary Full-Screen SubScreens with BackHandler
    when (val activeSub = subScreen) {
        is SubScreen.CustomerDetail -> {
            val cust = customers.firstOrNull { it.id == activeSub.customerId }
            if (cust == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                LaunchedEffect(customersState) {
                    if (customersState is UiState.Success) {
                        subScreen = SubScreen.None
                    }
                }
            } else {
                CustomerDetailScreen(
                    shop = shop,
                    customer = cust,
                    transactions = transactions,
                    isSubmitting = isSubmitting,
                    onBack = { subScreen = SubScreen.None },
                    onAddGave = { khataEntryDialog = TransactionType.GAVE to cust },
                    onAddGot = { khataEntryDialog = TransactionType.GOT to cust },
                    onSendReminder = { reminderTarget = cust },
                    onEditCustomer = { showCustomerDialog = true to cust },
                    onArchiveToggle = { archived ->
                        viewModel.setCustomerArchived(
                            cust.id,
                            archived,
                            if (archived) strings.archiveCustomer else strings.unarchiveCustomer
                        )
                    },
                    onDeleteCustomer = {
                        viewModel.deleteCustomer(cust.id, strings.deleteCustomer) {
                            subScreen = SubScreen.None
                        }
                    },
                    onReverseTransaction = { txn, reason ->
                        viewModel.reverseTransaction(cust, txn, reason, strings.reverseEntry)
                    }
                )
            }
        }
        SubScreen.CreateInvoice -> {
            CreateInvoiceScreen(
                shop = shop,
                customers = customers,
                products = products,
                isSubmitting = isSubmitting,
                onBack = { subScreen = SubScreen.None },
                onSaveInvoice = { customer, nameIn, mobileIn, gst, items, sub, disc, tax, total, paid, notes ->
                    viewModel.createInvoice(
                        shop = shop,
                        customer = customer,
                        customerNameInput = nameIn,
                        customerMobileInput = mobileIn,
                        gstBill = gst,
                        items = items,
                        productsSnapshot = products,
                        subtotalPaise = sub,
                        discountPaise = disc,
                        taxPaise = tax,
                        totalPaise = total,
                        paidPaise = paid,
                        notes = notes,
                        successMessage = strings.saveInvoice,
                        onCreated = { createdInvoice ->
                            subScreen = SubScreen.None
                            currentTab = MainTab.ITEMS
                            val pdf = PdfAndCsvExporter.generateInvoicePdf(context, shop, createdInvoice)
                            PdfAndCsvExporter.shareFile(context, pdf, "application/pdf", strings.downloadInvoicePdf)
                        }
                    )
                }
            )
        }
        SubScreen.Reports -> {
            ReportsScreen(
                shop = shop,
                customers = customers,
                transactions = transactions,
                products = products,
                invoices = invoices,
                savedReports = reports,
                isSubmitting = isSubmitting,
                onBack = { subScreen = SubScreen.None },
                onSaveSnapshot = { type, label, start, end, sales, coll, udhar, pay ->
                    viewModel.saveReportSnapshot(
                        reportType = type,
                        periodLabel = label,
                        startMillis = start,
                        endMillis = end,
                        totalSalesPaise = sales,
                        totalCollectionsPaise = coll,
                        totalUdharPaise = udhar,
                        totalPaymentsPaise = pay,
                        successMessage = strings.saveSnapshot
                    )
                }
            )
        }
        SubScreen.EditShop -> {
            androidx.activity.compose.BackHandler { subScreen = SubScreen.None }
            ShopRegistrationScreen(
                existingShop = shop,
                currentLanguage = currentLanguage,
                isSubmitting = isSubmitting,
                onLanguageChange = { viewModel.setLanguage(it) },
                onSaveShop = { sName, oName, mob, addr, cat, gst, logo ->
                    viewModel.saveShop(sName, oName, mob, addr, cat, gst, logo, strings.updateShopDetails) {
                        subScreen = SubScreen.None
                    }
                }
            )
        }
        SubScreen.None -> {
            data class NavTabItem(
                val tab: MainTab,
                val label: String,
                val selectedIcon: ImageVector,
                val unselectedIcon: ImageVector,
                val testTag: String
            )

            val navItems = listOf(
                NavTabItem(MainTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
                NavTabItem(MainTab.CUSTOMERS, strings.navCustomers, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_customers"),
                NavTabItem(MainTab.KHATA, strings.navKhata, Icons.Rounded.Book, Icons.Outlined.Book, "nav_khata"),
                NavTabItem(MainTab.ITEMS, strings.navItems, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "nav_items"),
                NavTabItem(MainTab.PROFILE, strings.navProfile, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, "nav_profile")
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 6.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = item.tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = item.tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                                when (tab) {
                                    MainTab.HOME -> {
                                        DashboardScreen(
                                            shop = shop,
                                            summary = summary,
                                            recentTransactions = transactions,
                                            onQuickAddCustomer = { showCustomerDialog = true to null },
                                            onQuickAddUdhar = {
                                                if (customers.none { !it.archived }) {
                                                    showCustomerDialog = true to null
                                                } else {
                                                    khataEntryDialog = TransactionType.GAVE to null
                                                }
                                            },
                                            onQuickReceivePayment = {
                                                if (customers.none { !it.archived }) {
                                                    showCustomerDialog = true to null
                                                } else {
                                                    khataEntryDialog = TransactionType.GOT to null
                                                }
                                            },
                                            onQuickSendReminder = {
                                                val pendingCust = customers.firstOrNull { !it.archived && it.netBalancePaise > 0L }
                                                if (pendingCust != null) {
                                                    reminderTarget = pendingCust
                                                } else {
                                                    currentTab = MainTab.KHATA
                                                    viewModel.postMessage(strings.noCustomersEmptySubtitle)
                                                }
                                            },
                                            onQuickCreateBill = { subScreen = SubScreen.CreateInvoice },
                                            onQuickAddProduct = { productDialog = true to null },
                                            onOpenReports = { subScreen = SubScreen.Reports },
                                            onOpenCustomerDetail = { custId ->
                                                subScreen = SubScreen.CustomerDetail(custId)
                                            },
                                            onViewAllKhata = { currentTab = MainTab.KHATA }
                                        )
                                    }
                                    MainTab.CUSTOMERS -> {
                                        CustomersScreen(
                                            customers = customers,
                                            onAddCustomerClick = { showCustomerDialog = true to null },
                                            onCustomerClick = { cust ->
                                                subScreen = SubScreen.CustomerDetail(cust.id)
                                            }
                                        )
                                    }
                                    MainTab.KHATA -> {
                                        KhataScreen(
                                            customers = customers,
                                            transactions = transactions,
                                            reminders = reminders,
                                            onYouGaveClick = {
                                                if (customers.none { !it.archived }) {
                                                    showCustomerDialog = true to null
                                                } else {
                                                    khataEntryDialog = TransactionType.GAVE to null
                                                }
                                            },
                                            onYouGotClick = {
                                                if (customers.none { !it.archived }) {
                                                    showCustomerDialog = true to null
                                                } else {
                                                    khataEntryDialog = TransactionType.GOT to null
                                                }
                                            },
                                            onOpenCustomerDetail = { custId ->
                                                subScreen = SubScreen.CustomerDetail(custId)
                                            },
                                            onSendReminderToCustomer = { cust ->
                                                reminderTarget = cust
                                            }
                                        )
                                    }
                                    MainTab.ITEMS -> {
                                        ItemsAndBillingScreen(
                                            shop = shop,
                                            products = products,
                                            inventoryLogs = logs,
                                            invoices = invoices,
                                            onAddProduct = { productDialog = true to null },
                                            onEditProduct = { prod -> productDialog = true to prod },
                                            onStockAction = { prod -> stockTarget = prod },
                                            onCreateBill = { subScreen = SubScreen.CreateInvoice }
                                        )
                                    }
                                    MainTab.PROFILE -> {
                                        ProfileScreen(
                                            shop = shop,
                                            userProfile = userProfile,
                                            currentLanguage = currentLanguage,
                                            darkMode = darkMode,
                                            notificationsEnabled = notificationsEnabled,
                                            onEditShop = { subScreen = SubScreen.EditShop },
                                            onOpenReports = { subScreen = SubScreen.Reports },
                                            onLanguageChange = { viewModel.setLanguage(it) },
                                            onDarkModeChange = { viewModel.setDarkMode(it) },
                                            onNotificationsChange = { viewModel.setNotificationsEnabled(it) },
                                            onExportBackup = { viewModel.exportBackupJson() },
                                            onRestoreBackup = { jsonText ->
                                                viewModel.restoreBackupJson(jsonText) { count ->
                                                    viewModel.postMessage("Restored $count records")
                                                }
                                            },
                                            onPostMessage = { viewModel.postMessage(it) },
                                            onRequestDeletion = {
                                                viewModel.requestAccountDeletion(strings.deletionRequestedBanner)
                                            },
                                            onLogout = onLogout
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs mounted above all routes
    if (showCustomerDialog.first) {
        AddEditCustomerDialog(
            existingCustomer = showCustomerDialog.second,
            isSubmitting = isSubmitting,
            onDismiss = { showCustomerDialog = false to null },
            onSave = { name, mobile, addr, notes, opening ->
                viewModel.saveCustomer(
                    existing = showCustomerDialog.second,
                    name = name,
                    mobileNumber = mobile,
                    address = addr,
                    notes = notes,
                    openingBalancePaise = opening,
                    successMessage = strings.saveCustomer
                ) {
                    showCustomerDialog = false to null
                }
            }
        )
    }

    khataEntryDialog?.let { (type, preCust) ->
        AddKhataEntryDialog(
            customers = customers,
            preselectedCustomer = preCust,
            initialType = type,
            isSubmitting = isSubmitting,
            onDismiss = { khataEntryDialog = null },
            onSave = { cust, entryType, amountPaise, notes, dateMillis, dueMillis ->
                viewModel.addKhataTransaction(
                    customer = cust,
                    type = entryType,
                    amountPaise = amountPaise,
                    notes = notes,
                    entryDateMillis = dateMillis,
                    dueDateMillis = dueMillis,
                    successMessage = "${entryType.wireValue} saved"
                ) {
                    khataEntryDialog = null
                }
            }
        )
    }

    reminderTarget?.let { cust ->
        ReminderPreviewDialog(
            customer = cust,
            onDismiss = { reminderTarget = null },
            onConfirmLaunched = { channel, msg ->
                viewModel.logReminder(
                    customer = cust,
                    pendingAmountPaise = cust.netBalancePaise.coerceAtLeast(1L),
                    dueDateMillis = cust.dueDateMillis,
                    channel = channel,
                    message = msg
                )
                reminderTarget = null
            }
        )
    }

    if (productDialog.first) {
        AddEditProductDialog(
            existingProduct = productDialog.second,
            isSubmitting = isSubmitting,
            onDismiss = { productDialog = false to null },
            onSave = { name, cat, sku, pPrice, sPrice, gst, stock, limit, unit ->
                viewModel.saveProduct(
                    existing = productDialog.second,
                    name = name,
                    category = cat,
                    sku = sku,
                    purchasePricePaise = pPrice,
                    sellingPricePaise = sPrice,
                    gstPercent = gst,
                    availableStock = stock,
                    lowStockLimit = limit,
                    unit = unit,
                    successMessage = strings.save
                ) {
                    productDialog = false to null
                }
            }
        )
    }

    stockTarget?.let { prod ->
        StockMovementDialog(
            product = prod,
            isSubmitting = isSubmitting,
            onDismiss = { stockTarget = null },
            onConfirm = { type, qty, reason ->
                viewModel.adjustStock(prod, type, qty, reason, strings.save) {
                    stockTarget = null
                }
            }
        )
    }
}
