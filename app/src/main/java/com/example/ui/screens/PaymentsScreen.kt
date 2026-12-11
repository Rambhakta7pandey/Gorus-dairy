package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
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
import com.example.model.PaymentApprovalStatus
import com.example.model.PaymentMethod
import com.example.model.UserRole
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchInputBar
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.viewmodel.DairyAppState

@Composable
fun PaymentsScreen(
    state: DairyAppState,
    onRecordPaymentForCustomer: (Customer) -> Unit,
    onCustomerPayBill: (CustomerBalanceSummary) -> Unit,
    onReviewPayment: (CustomerPayment, Boolean) -> Unit,
    onEditPayment: (CustomerPayment) -> Unit,
    onDeletePayment: (CustomerPayment) -> Unit,
    onOpenBill: (CustomerBalanceSummary) -> Unit
) {
    val strings = LocalStrings.current
    val role = state.profile.userRole
    val isCustomer = role == UserRole.CUSTOMER
    val canEdit = role == UserRole.OWNER || (role == UserRole.STAFF && state.permissions.canRecordPayments)
    val canDelete = role == UserRole.OWNER
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Customer Balances, 1 = Payment History
    var search by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var pendingDelete by remember { mutableStateOf<CustomerPayment?>(null) }

    val totalBilled = state.customerSummaries.sumOf { it.totalBilled }
    val totalPaid = state.customerSummaries.sumOf { it.totalPaid }
    val totalOutstanding = state.totalOutstandingDue

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(strings.totalBilled, style = MaterialTheme.typography.labelSmall)
                        Text(DairyFormat.formatMoney(totalBilled, strings.currencySymbol), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(strings.paidLabel, style = MaterialTheme.typography.labelSmall)
                        Text(DairyFormat.formatMoney(totalPaid, strings.currencySymbol), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold, color = IncomeEmerald)
                    }
                    Column {
                        Text(strings.unpaidLabel, style = MaterialTheme.typography.labelSmall)
                        Text(DairyFormat.formatMoney(totalOutstanding, strings.currencySymbol), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold, color = if (totalOutstanding > 0) ExpenseRose else IncomeEmerald)
                    }
                }
            }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.customerBalances) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.transactionHistory} (${state.payments.size})") })
            }
        }

        if (!isCustomer) {
            item {
                SearchInputBar(query = search, onQueryChange = { search = it }, placeholder = strings.searchPlaceholder, testTag = "payments_search_input")
            }
        }

        if (selectedTab == 0) {
            val filteredBalances = state.customerSummaries
                .filter {
                    val q = search.trim().lowercase()
                    q.isEmpty() || it.customer.name.lowercase().contains(q) || it.customer.phone.lowercase().contains(q)
                }
                .sortedByDescending { it.outstandingBalance }

            if (filteredBalances.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.Payments, strings.noCustomersMsg) }
            } else {
                items(filteredBalances, key = { it.customer.id }) { summary ->
                    CustomerBalanceCard(
                        summary = summary,
                        canRecordPayment = canEdit,
                        isCustomer = isCustomer,
                        onRecordPayment = { onRecordPaymentForCustomer(summary.customer) },
                        onCustomerPayBill = { onCustomerPayBill(summary) },
                        onGenerateBill = { onOpenBill(summary) }
                    )
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = methodFilter == null, onClick = { methodFilter = null }, label = { Text(strings.filterAll) }) }
                    PaymentMethod.entries.forEach { m ->
                        item { FilterChip(selected = methodFilter == m, onClick = { methodFilter = m }, label = { Text(strings.methodLabel(m)) }) }
                    }
                }
            }

            val filteredPayments = state.payments.filter { p ->
                val matchesMethod = methodFilter == null || p.paymentMethod == methodFilter
                val q = search.trim().lowercase()
                val matchesSearch = q.isEmpty() || p.customerName.lowercase().contains(q) || p.reference.lowercase().contains(q)
                matchesMethod && matchesSearch
            }

            if (filteredPayments.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.Payments, strings.noPaymentsMsg) }
            } else {
                items(filteredPayments, key = { it.id }) { payment ->
                    PaymentHistoryCard(
                        payment = payment,
                        canEdit = canEdit,
                        canDelete = canDelete,
                        onReview = { approved -> onReviewPayment(payment, approved) },
                        onEdit = { onEditPayment(payment) },
                        onDelete = { pendingDelete = payment }
                    )
                }
            }
        }
    }

    pendingDelete?.let { pay ->
        ConfirmDestructiveDialog(
            title = strings.deletePaymentTitle,
            message = strings.deletePaymentMsg,
            confirmLabel = strings.delete,
            onConfirm = { onDeletePayment(pay); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun CustomerBalanceCard(
    summary: CustomerBalanceSummary,
    canRecordPayment: Boolean,
    isCustomer: Boolean,
    onRecordPayment: () -> Unit,
    onCustomerPayBill: () -> Unit,
    onGenerateBill: () -> Unit
) {
    val strings = LocalStrings.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(summary.customer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${strings.totalBilled}: ${DairyFormat.formatMoney(summary.totalBilled, strings.currencySymbol)} • ${strings.paidLabel}: ${DairyFormat.formatMoney(summary.totalPaid, strings.currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    DairyFormat.formatMoney(summary.outstandingBalance, strings.currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = if (summary.outstandingBalance > 0) ExpenseRose else IncomeEmerald
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onGenerateBill) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.generateBill)
                }
                if (isCustomer) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onCustomerPayBill, modifier = Modifier.testTag("customer_pay_bill_button")) {
                        Icon(Icons.Rounded.Payments, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.payMilkBill)
                    }
                } else if (canRecordPayment) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(onClick = onRecordPayment) {
                        Icon(Icons.Rounded.Payments, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.recordPayment)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentHistoryCard(
    payment: CustomerPayment,
    canEdit: Boolean,
    canDelete: Boolean,
    onReview: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("payment_card_${payment.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(payment.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ApprovalStatusBadge(payment.approvalStatus)
                    }
                    Text("${payment.paymentDate} • ${strings.methodLabel(payment.paymentMethod)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (payment.reference.isNotBlank()) {
                        Text("${strings.referenceNumber}: ${payment.reference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(DairyFormat.formatMoney(payment.amount, strings.currencySymbol), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold, color = IncomeEmerald)
                    if (canEdit || canDelete) {
                        Row {
                            if (canEdit) {
                                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_payment_${payment.id}")) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                            }
                            if (canDelete) {
                                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_payment_${payment.id}")) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose)
                                }
                            }
                        }
                    }
                }
            }
            if (canEdit && payment.approvalStatus == PaymentApprovalStatus.PENDING) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { onReview(false) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRose)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.rejectPayment)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onReview(true) }) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.approvePayment)
                    }
                }
            }
        }
    }
}
