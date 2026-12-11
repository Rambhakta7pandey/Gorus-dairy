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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.export.ReportExporter
import com.example.i18n.LocalStrings
import com.example.model.FinancePeriodFilter
import com.example.model.FinanceScope
import com.example.model.FinanceTransaction
import com.example.model.FinanceType
import com.example.model.PersonalTransaction
import com.example.model.UserRole
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseChart
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.viewmodel.DairyAppState

private data class UnifiedLedgerItem(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val date: String,
    val type: FinanceType,
    val amount: Double,
    val notes: String,
    val rawBusiness: FinanceTransaction? = null,
    val rawPersonal: PersonalTransaction? = null
)

@Composable
fun FinanceScreen(
    state: DairyAppState,
    onAddTransaction: (FinanceScope, FinanceType) -> Unit,
    onEditBusinessTransaction: (FinanceTransaction) -> Unit,
    onDeleteBusinessTransaction: (FinanceTransaction) -> Unit,
    onEditPersonalTransaction: (PersonalTransaction) -> Unit,
    onDeletePersonalTransaction: (PersonalTransaction) -> Unit,
    onOpenVoiceLedger: (FinanceScope) -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val canAccessBusiness = state.profile.userRole == UserRole.OWNER ||
        (state.profile.userRole == UserRole.STAFF && state.permissions.canViewFinance)

    var scope by remember(canAccessBusiness) {
        mutableStateOf(if (canAccessBusiness) FinanceScope.BUSINESS else FinanceScope.PERSONAL)
    }
    var period by remember { mutableStateOf(FinancePeriodFilter.MONTHLY) }
    var typeFilter by remember { mutableStateOf<FinanceType?>(null) }
    var pendingDeleteBusiness by remember { mutableStateOf<FinanceTransaction?>(null) }
    var pendingDeletePersonal by remember { mutableStateOf<PersonalTransaction?>(null) }

    val periodItems = remember(state.transactions, state.personalTransactions, scope, period, strings) {
        val today = DairyFormat.todayDate()
        val weekStart = DairyFormat.daysAgo(6)
        val monthPrefix = DairyFormat.currentMonthPrefix()
        val yearPrefix = today.take(4)

        fun matchesPeriod(dateStr: String): Boolean = when (period) {
            FinancePeriodFilter.DAILY -> dateStr == today
            FinancePeriodFilter.WEEKLY -> dateStr >= weekStart && dateStr <= today
            FinancePeriodFilter.MONTHLY -> dateStr.startsWith(monthPrefix)
            FinancePeriodFilter.YEARLY -> dateStr.startsWith(yearPrefix)
            FinancePeriodFilter.ALL -> true
        }

        if (scope == FinanceScope.BUSINESS) {
            state.transactions
                .filter { matchesPeriod(it.transactionDate) }
                .map {
                    UnifiedLedgerItem(
                        id = "biz_${it.id}",
                        title = it.title,
                        categoryLabel = strings.categoryLabel(it.financeCategory),
                        date = it.transactionDate,
                        type = it.financeType,
                        amount = it.amount,
                        notes = it.notes,
                        rawBusiness = it
                    )
                }
        } else {
            state.personalTransactions
                .filter { matchesPeriod(it.transactionDate) }
                .map {
                    UnifiedLedgerItem(
                        id = "per_${it.id}",
                        title = it.title,
                        categoryLabel = strings.personalCategoryLabel(it.personalCategory),
                        date = it.transactionDate,
                        type = it.financeType,
                        amount = it.amount,
                        notes = it.notes,
                        rawPersonal = it
                    )
                }
        }
    }

    val totalIncome = periodItems.filter { it.type == FinanceType.INCOME }.sumOf { it.amount }
    val totalExpense = periodItems.filter { it.type == FinanceType.EXPENSE }.sumOf { it.amount }
    val net = totalIncome - totalExpense

    val visibleItems = remember(periodItems, typeFilter) {
        periodItems.filter { typeFilter == null || it.type == typeFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canAccessBusiness) {
            item {
                val tabIdx = if (scope == FinanceScope.BUSINESS) 0 else 1
                TabRow(selectedTabIndex = tabIdx) {
                    Tab(
                        selected = scope == FinanceScope.BUSINESS,
                        onClick = { scope = FinanceScope.BUSINESS },
                        text = { Text(strings.financeBusinessTab) }
                    )
                    Tab(
                        selected = scope == FinanceScope.PERSONAL,
                        onClick = { scope = FinanceScope.PERSONAL },
                        text = { Text(strings.financePersonalTab) }
                    )
                }
            }
        }

        // Period Filter
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val periods = listOf(
                    FinancePeriodFilter.DAILY to strings.today,
                    FinancePeriodFilter.WEEKLY to strings.thisWeek,
                    FinancePeriodFilter.MONTHLY to strings.thisMonth,
                    FinancePeriodFilter.YEARLY to strings.thisYear,
                    FinancePeriodFilter.ALL to strings.allTime
                )
                periods.forEach { (pf, label) ->
                    item {
                        FilterChip(
                            selected = period == pf,
                            onClick = { period = pf },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Action Row: Income / Expense + Voice AI + Export PDF
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onAddTransaction(scope, FinanceType.INCOME) },
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeEmerald),
                        modifier = Modifier.weight(1f).testTag("add_income_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addIncome, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onAddTransaction(scope, FinanceType.EXPENSE) },
                        modifier = Modifier.weight(1f).testTag("add_expense_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ExpenseRose, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addExpense, color = ExpenseRose, maxLines = 1)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onOpenVoiceLedger(scope) },
                        modifier = Modifier.weight(1f).testTag("finance_voice_ai_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.voiceAiEntry, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val title = "${if (scope == FinanceScope.BUSINESS) strings.financeBusinessTab else strings.financePersonalTab} (${period.name})"
                            val rows = visibleItems.map { item ->
                                listOf(
                                    item.date,
                                    item.title,
                                    item.categoryLabel,
                                    (if (item.type == FinanceType.INCOME) "+" else "-") +
                                        DairyFormat.formatMoney(item.amount, strings.currencySymbol)
                                )
                            }
                            ReportExporter.exportPdfAndShare(
                                context = context,
                                fileBaseName = "Gorus_${scope.name.lowercase()}_${period.name.lowercase()}_${DairyFormat.todayDate()}",
                                businessName = state.profile.businessName,
                                reportTitle = title,
                                subtitle = DairyFormat.todayDate(),
                                headers = listOf(strings.date, strings.titleLabel, strings.category, strings.paymentAmount),
                                rows = rows,
                                summaryLines = listOf(
                                    "${strings.income}: ${DairyFormat.formatMoney(totalIncome, strings.currencySymbol)}",
                                    "${strings.expense}: ${DairyFormat.formatMoney(totalExpense, strings.currencySymbol)}",
                                    "${if (net >= 0) strings.netProfit else strings.netLoss}: ${DairyFormat.formatMoney(kotlin.math.abs(net), strings.currencySymbol)}"
                                ),
                                chooserTitle = strings.exportFullPdf
                            ).onSuccess {
                                onFeedbackMessage(strings.exportSuccess)
                            }.onFailure {
                                onFeedbackMessage(strings.exportFailed)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("finance_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.exportFullPdf, maxLines = 1)
                    }
                }
            }
        }

        // Chart Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (net >= 0) strings.netProfit else strings.netLoss, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            DairyFormat.formatMoney(kotlin.math.abs(net), strings.currencySymbol),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.Bold,
                            color = if (net >= 0) IncomeEmerald else ExpenseRose
                        )
                    }
                    IncomeExpenseChart(income = totalIncome, expense = totalExpense)
                }
            }
        }

        // Type Filter
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("${strings.filterAll} (${periodItems.size})") })
                FilterChip(selected = typeFilter == FinanceType.INCOME, onClick = { typeFilter = FinanceType.INCOME }, label = { Text(strings.income) })
                FilterChip(selected = typeFilter == FinanceType.EXPENSE, onClick = { typeFilter = FinanceType.EXPENSE }, label = { Text(strings.expense) })
            }
        }

        if (visibleItems.isEmpty()) {
            item { EmptyStateCard(Icons.Rounded.ReceiptLong, strings.noTransactionsMsg) }
        } else {
            items(visibleItems, key = { it.id }) { item ->
                val isInc = item.type == FinanceType.INCOME
                val tint = if (isInc) IncomeEmerald else ExpenseRose
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("transaction_card_${item.id}")
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${item.date} • ${item.categoryLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (item.notes.isNotBlank()) {
                                Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                (if (isInc) "+" else "-") + DairyFormat.formatMoney(item.amount, strings.currencySymbol),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = tint
                            )
                            Row {
                                IconButton(onClick = {
                                    item.rawBusiness?.let(onEditBusinessTransaction)
                                    item.rawPersonal?.let(onEditPersonalTransaction)
                                }) { Icon(Icons.Rounded.Edit, contentDescription = strings.edit) }
                                IconButton(onClick = {
                                    item.rawBusiness?.let { pendingDeleteBusiness = it }
                                    item.rawPersonal?.let { pendingDeletePersonal = it }
                                }) { Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose) }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteBusiness?.let { tx ->
        ConfirmDestructiveDialog(
            title = strings.deleteTransactionTitle,
            message = strings.deleteTransactionMsg,
            confirmLabel = strings.delete,
            onConfirm = { onDeleteBusinessTransaction(tx); pendingDeleteBusiness = null },
            onDismiss = { pendingDeleteBusiness = null }
        )
    }

    pendingDeletePersonal?.let { tx ->
        ConfirmDestructiveDialog(
            title = strings.deleteTransactionTitle,
            message = strings.deleteTransactionMsg,
            confirmLabel = strings.delete,
            onConfirm = { onDeletePersonalTransaction(tx); pendingDeletePersonal = null },
            onDismiss = { pendingDeletePersonal = null }
        )
    }
}
