package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.Customer
import com.example.model.CustomerBalanceSummary
import com.example.model.CustomerPayment
import com.example.model.CustomerStatus
import com.example.model.MilkDelivery
import com.example.model.MilkType
import com.example.model.UserRole
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.CustomerStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MilkTypeBadge
import com.example.ui.components.SearchInputBar
import com.example.ui.components.ShiftBadge
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.viewmodel.DairyAppState

@Composable
fun CustomersScreen(
    state: DairyAppState,
    onEditCustomer: (Customer) -> Unit,
    onDeleteCustomer: (Customer) -> Unit,
    onAddDeliveryForCustomer: (Customer) -> Unit,
    onRecordPaymentForCustomer: (Customer) -> Unit,
    onOpenBill: (CustomerBalanceSummary) -> Unit
) {
    val strings = LocalStrings.current
    val role = state.profile.userRole
    val canEdit = role == UserRole.OWNER || (role == UserRole.STAFF && state.permissions.canManageCustomers)
    val canDelete = role == UserRole.OWNER
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<CustomerStatus?>(null) }
    var selectedCustomerId by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<Customer?>(null) }

    val selectedSummary = state.customerSummaries.firstOrNull { it.customer.id == selectedCustomerId }

    if (selectedSummary != null) {
        BackHandler { selectedCustomerId = null }
        CustomerProfileView(
            summary = selectedSummary,
            state = state,
            deliveries = state.deliveries.filter { it.customerId == selectedSummary.customer.id },
            payments = state.payments.filter { it.customerId == selectedSummary.customer.id },
            canEdit = canEdit,
            canDelete = canDelete,
            onBack = { selectedCustomerId = null },
            onEdit = { onEditCustomer(selectedSummary.customer) },
            onDelete = { pendingDelete = selectedSummary.customer },
            onAddMilk = { onAddDeliveryForCustomer(selectedSummary.customer) },
            onRecordPayment = { onRecordPaymentForCustomer(selectedSummary.customer) },
            onGenerateBill = { onOpenBill(selectedSummary) }
        )
    } else {
        val filtered = remember(state.customerSummaries, search, statusFilter) {
            state.customerSummaries.filter { s ->
                val matchesStatus = statusFilter == null || s.customer.customerStatus == statusFilter
                val q = search.trim().lowercase()
                val matchesSearch = q.isEmpty() ||
                    s.customer.name.lowercase().contains(q) ||
                    s.customer.phone.lowercase().contains(q) ||
                    s.customer.address.lowercase().contains(q)
                matchesStatus && matchesSearch
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SearchInputBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = strings.searchPlaceholder,
                    testTag = "customers_search_input"
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("${strings.filterAll} (${state.customers.size})") }
                    )
                    FilterChip(
                        selected = statusFilter == CustomerStatus.ACTIVE,
                        onClick = { statusFilter = CustomerStatus.ACTIVE },
                        label = { Text("${strings.active} (${state.activeCustomersCount})") }
                    )
                    FilterChip(
                        selected = statusFilter == CustomerStatus.INACTIVE,
                        onClick = { statusFilter = CustomerStatus.INACTIVE },
                        label = { Text("${strings.inactive} (${state.customers.size - state.activeCustomersCount})") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.Groups, strings.noCustomersMsg) }
            } else {
                items(filtered, key = { it.customer.id }) { summary ->
                    CustomerDirectoryCard(
                        summary = summary,
                        canEdit = canEdit,
                        canDelete = canDelete,
                        onClick = { selectedCustomerId = summary.customer.id },
                        onEdit = { onEditCustomer(summary.customer) },
                        onDelete = { pendingDelete = summary.customer }
                    )
                }
            }
        }
    }

    pendingDelete?.let { cust ->
        ConfirmDestructiveDialog(
            title = strings.deleteCustomerTitle,
            message = strings.deleteCustomerMsg,
            confirmLabel = strings.delete,
            onConfirm = {
                onDeleteCustomer(cust)
                if (selectedCustomerId == cust.id) selectedCustomerId = null
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun CustomerDirectoryCard(
    summary: CustomerBalanceSummary,
    canEdit: Boolean,
    canDelete: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val c = summary.customer
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("customer_card_${c.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.padding(end = 4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(c.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MilkTypeBadge(c.milkPreference)
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                strings.shiftPrefLabel(c.shiftPreference),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                CustomerStatusBadge(c.customerStatus)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(strings.totalMilkDelivered, style = MaterialTheme.typography.labelSmall)
                    Text(DairyFormat.formatLitres(summary.totalLitres, strings.litresShort), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text(strings.outstandingBalance, style = MaterialTheme.typography.labelSmall)
                    Text(
                        DairyFormat.formatMoney(summary.outstandingBalance, strings.currencySymbol),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = if (summary.outstandingBalance > 0) ExpenseRose else IncomeEmerald
                    )
                }
                Row {
                    if (canEdit) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_customer_${c.id}")) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_customer_${c.id}")) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerProfileView(
    summary: CustomerBalanceSummary,
    state: DairyAppState,
    deliveries: List<MilkDelivery>,
    payments: List<CustomerPayment>,
    canEdit: Boolean,
    canDelete: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddMilk: () -> Unit,
    onRecordPayment: () -> Unit,
    onGenerateBill: () -> Unit
) {
    val strings = LocalStrings.current
    val c = summary.customer
    var selectedTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_to_customers_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(strings.customerProfile, style = MaterialTheme.typography.titleLarge)
                }
                Row {
                    if (canEdit) {
                        IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = strings.edit) }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose) }
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(c.phone, style = MaterialTheme.typography.bodyMedium)
                            if (c.address.isNotBlank()) {
                                Text(c.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${strings.cowRateLabel}: ${c.rateFor(MilkType.COW, state.workspaceProfile)} • ${strings.buffaloRateLabel}: ${c.rateFor(MilkType.BUFFALO, state.workspaceProfile)} • ${strings.pureRateLabel}: ${c.rateFor(MilkType.PURE, state.workspaceProfile)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        CustomerStatusBadge(c.customerStatus)
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProfileStat(strings.totalMilkDelivered, DairyFormat.formatLitres(summary.totalLitres, strings.litresShort))
                        ProfileStat(strings.totalBilled, DairyFormat.formatMoney(summary.totalBilled, strings.currencySymbol))
                        ProfileStat(strings.totalPaid, DairyFormat.formatMoney(summary.totalPaid, strings.currencySymbol))
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (summary.outstandingBalance > 0) ExpenseRose.copy(alpha = 0.1f) else IncomeEmerald.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (summary.advanceCredit > 0) strings.advanceCredit else strings.outstandingBalance, style = MaterialTheme.typography.titleSmall)
                            Text(
                                DairyFormat.formatMoney(if (summary.advanceCredit > 0) summary.advanceCredit else summary.outstandingBalance, strings.currencySymbol),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (summary.outstandingBalance > 0) ExpenseRose else IncomeEmerald
                            )
                        }
                    }

                    if (canEdit) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onAddMilk, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.addMilkDelivery, maxLines = 1)
                            }
                            OutlinedButton(onClick = onRecordPayment, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Payments, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.recordPayment, maxLines = 1)
                            }
                        }
                    }
                    OutlinedButton(onClick = onGenerateBill, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.generateBill)
                    }
                }
            }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("${strings.deliveryHistory} (${deliveries.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.paymentHistory} (${payments.size})") })
            }
        }

        if (selectedTab == 0) {
            if (deliveries.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.WaterDrop, strings.noDeliveriesMsg) }
            } else {
                items(deliveries, key = { it.id }) { d ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(d.deliveryDate, style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ShiftBadge(d.deliveryShift)
                                    MilkTypeBadge(d.milkKind)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(DairyFormat.formatLitres(d.quantityLitres, strings.litresShort), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold)
                                Text(DairyFormat.formatMoney(d.totalAmount, strings.currencySymbol), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        } else {
            if (payments.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.Payments, strings.noPaymentsMsg) }
            } else {
                items(payments, key = { it.id }) { p ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(p.paymentDate, style = MaterialTheme.typography.titleSmall)
                                Text(strings.methodLabel(p.paymentMethod), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(DairyFormat.formatMoney(p.amount, strings.currencySymbol), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold, color = IncomeEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.SemiBold)
    }
}
