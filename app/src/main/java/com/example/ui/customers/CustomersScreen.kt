package com.example.ui.customers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.localization.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

private enum class CustomerFilter { ACTIVE, OVERDUE, ARCHIVED }

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    onAddCustomerClick: () -> Unit,
    onCustomerClick: (Customer) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CustomerFilter.ACTIVE) }

    val now = System.currentTimeMillis()
    val filteredCustomers = remember(customers, searchQuery, filter, now) {
        customers.filter { cust ->
            val matchesFilter = when (filter) {
                CustomerFilter.ACTIVE -> !cust.archived
                CustomerFilter.OVERDUE -> !cust.archived && cust.netBalancePaise > 0L && cust.dueDateMillis != null && cust.dueDateMillis < now
                CustomerFilter.ARCHIVED -> cust.archived
            }
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                cust.name.lowercase().contains(q) ||
                cust.mobileNumber.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCustomerClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_customer")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = strings.addCustomer)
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
            Text(
                text = strings.customersTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchCustomersHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_customers_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == CustomerFilter.ACTIVE,
                    onClick = { filter = CustomerFilter.ACTIVE },
                    label = { Text(strings.activeFilter) }
                )
                FilterChip(
                    selected = filter == CustomerFilter.OVERDUE,
                    onClick = { filter = CustomerFilter.OVERDUE },
                    label = { Text(strings.overdueFilter) }
                )
                FilterChip(
                    selected = filter == CustomerFilter.ARCHIVED,
                    onClick = { filter = CustomerFilter.ARCHIVED },
                    label = { Text(strings.archivedFilter) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (filteredCustomers.isEmpty()) {
                EmptyStateCard(
                    title = strings.noCustomersEmptyTitle,
                    subtitle = strings.noCustomersEmptySubtitle,
                    actionLabel = strings.addCustomer,
                    onAction = onAddCustomerClick,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        val isOverdue = customer.netBalancePaise > 0L && customer.dueDateMillis != null && customer.dueDateMillis < now
                        val (balanceColor, badgeText, avatarBg) = when {
                            customer.netBalancePaise > 0L -> Triple(bookColors.gaveRed, strings.youWillGetBadge, bookColors.gaveRedContainer)
                            customer.netBalancePaise < 0L -> Triple(bookColors.gotGreen, strings.youWillGiveBadge, bookColors.gotGreenContainer)
                            else -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, strings.settledBadge, MaterialTheme.colorScheme.primaryContainer)
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, bookColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onCustomerClick(customer) }
                                .testTag("customer_card_${customer.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialsAvatar(
                                    name = customer.name,
                                    containerColor = avatarBg,
                                    contentColor = balanceColor
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = customer.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(customer.mobileNumber)
                                            if (isOverdue) {
                                                append(" • ${strings.overdueFilter} (${DateUtils.formatShortDate(customer.dueDateMillis!!)})")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOverdue) bookColors.gaveRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = CurrencyUtils.formatPaise(kotlin.math.abs(customer.netBalancePaise)),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = balanceColor
                                    )
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = balanceColor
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
