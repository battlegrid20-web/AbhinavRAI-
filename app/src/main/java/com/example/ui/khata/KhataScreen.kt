package com.example.ui.khata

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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.KhataTransaction
import com.example.data.model.PaymentReminder
import com.example.data.model.TransactionType
import com.example.localization.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.dashboard.RecentTransactionRow
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

private enum class KhataFilter { ALL, GAVE, GOT }

@Composable
fun KhataScreen(
    customers: List<Customer>,
    transactions: List<KhataTransaction>,
    reminders: List<PaymentReminder>,
    onYouGaveClick: () -> Unit,
    onYouGotClick: () -> Unit,
    onOpenCustomerDetail: (String) -> Unit,
    onSendReminderToCustomer: (Customer) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(KhataFilter.ALL) }

    val filteredTransactions = remember(transactions, filter) {
        when (filter) {
            KhataFilter.ALL -> transactions
            KhataFilter.GAVE -> transactions.filter { it.type == TransactionType.GAVE.wireValue || it.type == TransactionType.ADJUSTMENT.wireValue }
            KhataFilter.GOT -> transactions.filter { it.type == TransactionType.GOT.wireValue || it.type == TransactionType.REVERSAL.wireValue }
        }
    }

    val pendingCustomers = remember(customers) {
        customers.filter { !it.archived && it.netBalancePaise > 0L }
            .sortedByDescending { it.netBalancePaise }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = strings.khataTitle,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Quick RED / GREEN Ledger Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onYouGaveClick,
                colors = ButtonDefaults.buttonColors(containerColor = bookColors.gaveRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("khata_you_gave_button")
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.youGaveButton, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onYouGotClick,
                colors = ButtonDefaults.buttonColors(containerColor = bookColors.gotGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("khata_you_got_button")
            ) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.youGotButton, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.transactionHistory) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.reminderTitle) }
            )
        }

        if (selectedTab == 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == KhataFilter.ALL,
                    onClick = { filter = KhataFilter.ALL },
                    label = { Text(strings.allFilter) }
                )
                FilterChip(
                    selected = filter == KhataFilter.GAVE,
                    onClick = { filter = KhataFilter.GAVE },
                    label = { Text(strings.youGaveButton) }
                )
                FilterChip(
                    selected = filter == KhataFilter.GOT,
                    onClick = { filter = KhataFilter.GOT },
                    label = { Text(strings.youGotButton) }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            if (filteredTransactions.isEmpty()) {
                EmptyStateCard(
                    title = strings.noTransactionsEmptyTitle,
                    subtitle = strings.noTransactionsEmptySubtitle,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTransactions, key = { it.id }) { txn ->
                        RecentTransactionRow(
                            transaction = txn,
                            onClick = { onOpenCustomerDetail(txn.customerId) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (pendingCustomers.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.pendingPayments,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(pendingCustomers, key = { it.id }) { cust ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, bookColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${strings.pendingAmountLabel}: ${CurrencyUtils.formatPaise(cust.netBalancePaise)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = bookColors.gaveRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onSendReminderToCustomer(cust) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.sendReminder, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.reminderHistoryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (reminders.isEmpty()) {
                    item {
                        Text(
                            text = strings.noRemindersYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(reminders, key = { it.id }) { rem ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, bookColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(rem.customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${rem.channel} • ${strings.launchStatusNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${CurrencyUtils.formatPaise(rem.pendingAmountPaise)} • ${rem.createdAt?.toDate()?.time?.let { DateUtils.formatDateTime(it) } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = rem.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
