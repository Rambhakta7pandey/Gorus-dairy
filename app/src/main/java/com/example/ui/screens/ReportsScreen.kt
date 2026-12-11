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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.i18n.AppStrings
import com.example.i18n.LocalStrings
import com.example.model.DeliveryShift
import com.example.model.FinanceType
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.viewmodel.DairyAppState

enum class ReportType {
    DAILY_DISTRIBUTION,
    SHIFT_DISTRIBUTION,
    MONTHLY_DISTRIBUTION,
    CUSTOMER_DELIVERY,
    PAYMENT_COLLECTION,
    OUTSTANDING_PAYMENTS,
    INCOME_EXPENSE,
    PROFIT_LOSS;

    fun label(strings: AppStrings): String = when (this) {
        DAILY_DISTRIBUTION -> strings.reportDailyDist
        SHIFT_DISTRIBUTION -> strings.reportShiftDist
        MONTHLY_DISTRIBUTION -> strings.reportMonthlyDist
        CUSTOMER_DELIVERY -> strings.reportCustomerDelivery
        PAYMENT_COLLECTION -> strings.reportPaymentCollection
        OUTSTANDING_PAYMENTS -> strings.reportOutstanding
        INCOME_EXPENSE -> strings.reportIncomeExpense
        PROFIT_LOSS -> strings.reportProfitLoss
    }
}

private data class GeneratedReport(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summaryLines: List<String>
)

@Composable
fun ReportsScreen(
    state: DairyAppState,
    onFeedback: (String, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    var selectedReport by remember { mutableStateOf(ReportType.DAILY_DISTRIBUTION) }
    var fromDate by remember { mutableStateOf(DairyFormat.daysAgo(30)) }
    var toDate by remember { mutableStateOf(DairyFormat.todayDate()) }

    val report = remember(state, selectedReport, fromDate, toDate, strings) {
        buildReportData(state, selectedReport, fromDate, toDate, strings)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Report Selector Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportType.entries.forEach { type ->
                    item {
                        FilterChip(
                            selected = selectedReport == type,
                            onClick = { selectedReport = type },
                            label = { Text(type.label(strings)) },
                            modifier = Modifier.testTag("report_chip_${type.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Date Range Filter & Presets
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = fromDate == DairyFormat.todayDate() && toDate == DairyFormat.todayDate(),
                                onClick = {
                                    val t = DairyFormat.todayDate()
                                    fromDate = t
                                    toDate = t
                                },
                                label = { Text(strings.today) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = fromDate == DairyFormat.daysAgo(6),
                                onClick = {
                                    fromDate = DairyFormat.daysAgo(6)
                                    toDate = DairyFormat.todayDate()
                                },
                                label = { Text(strings.thisWeek) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = fromDate == "${DairyFormat.currentMonthPrefix()}-01",
                                onClick = {
                                    fromDate = "${DairyFormat.currentMonthPrefix()}-01"
                                    toDate = DairyFormat.todayDate()
                                },
                                label = { Text(strings.thisMonth) }
                            )
                        }
                        item {
                            val yearStart = "${DairyFormat.todayDate().take(4)}-01-01"
                            FilterChip(
                                selected = fromDate == yearStart,
                                onClick = {
                                    fromDate = yearStart
                                    toDate = DairyFormat.todayDate()
                                },
                                label = { Text(strings.thisYear) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DatePickerField(
                            label = strings.fromDate,
                            value = fromDate,
                            onDateSelected = { fromDate = it },
                            modifier = Modifier.weight(1f),
                            testTag = "report_from_date"
                        )
                        DatePickerField(
                            label = strings.toDate,
                            value = toDate,
                            onDateSelected = { toDate = it },
                            modifier = Modifier.weight(1f),
                            testTag = "report_to_date"
                        )
                    }
                }
            }
        }

        // Export Action Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        ReportExporter.exportPdfAndShare(
                            context = context,
                            fileBaseName = "Gorus_${selectedReport.name.lowercase()}_$toDate",
                            businessName = state.profile.businessName,
                            reportTitle = report.title,
                            subtitle = "$fromDate -> $toDate",
                            headers = report.headers,
                            rows = report.rows,
                            summaryLines = report.summaryLines,
                            chooserTitle = strings.exportPdf
                        ).onSuccess {
                            onFeedback(strings.exportSuccess, false)
                        }.onFailure {
                            onFeedback(strings.exportFailed, true)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("export_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportPdf)
                }
                OutlinedButton(
                    onClick = {
                        ReportExporter.exportCsvAndShare(
                            context = context,
                            fileBaseName = "Gorus_${selectedReport.name.lowercase()}_$toDate",
                            headers = report.headers,
                            rows = report.rows,
                            chooserTitle = strings.exportExcel
                        ).onSuccess {
                            onFeedback(strings.exportSuccess, false)
                        }.onFailure {
                            onFeedback(strings.exportFailed, true)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("export_excel_button")
                ) {
                    Icon(Icons.Rounded.TableView, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportExcel)
                }
            }
        }

        // Summary Box
        if (report.summaryLines.isNotEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        report.summaryLines.forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Report Table
        if (report.rows.isEmpty()) {
            item { EmptyStateCard(Icons.Rounded.Analytics, strings.noRecordsYet) }
        } else {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        report.headers.forEach { h ->
                            Text(
                                text = h,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            items(report.rows) { row ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        row.forEach { cell ->
                            Text(
                                text = cell,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildReportData(
    state: DairyAppState,
    type: ReportType,
    from: String,
    to: String,
    strings: AppStrings
): GeneratedReport {
    val deliveries = state.deliveries.filter { DairyFormat.isWithinRange(it.deliveryDate, from, to) }
    val payments = state.payments.filter { DairyFormat.isWithinRange(it.paymentDate, from, to) }
    val transactions = state.transactions.filter { DairyFormat.isWithinRange(it.transactionDate, from, to) }

    return when (type) {
        ReportType.DAILY_DISTRIBUTION -> {
            val grouped = deliveries.groupBy { it.deliveryDate }.toSortedMap(compareByDescending { it })
            val rows = grouped.map { (date, list) ->
                listOf(
                    date,
                    DairyFormat.formatLitres(list.sumOf { it.quantityLitres }, strings.litresShort),
                    list.size.toString(),
                    DairyFormat.formatMoney(list.sumOf { it.totalAmount }, strings.currencySymbol)
                )
            }
            GeneratedReport(
                title = strings.reportDailyDist,
                headers = listOf(strings.date, strings.totalDelivered, strings.deliveriesCompleted, strings.totalBilled),
                rows = rows,
                summaryLines = listOf(
                    "${strings.totalDelivered}: ${DairyFormat.formatLitres(deliveries.sumOf { it.quantityLitres }, strings.litresShort)}",
                    "${strings.totalBilled}: ${DairyFormat.formatMoney(deliveries.sumOf { it.totalAmount }, strings.currencySymbol)}"
                )
            )
        }

        ReportType.SHIFT_DISTRIBUTION -> {
            val grouped = deliveries.groupBy { it.deliveryDate }.toSortedMap(compareByDescending { it })
            val rows = grouped.map { (date, list) ->
                val m = list.filter { it.deliveryShift == DeliveryShift.MORNING }.sumOf { it.quantityLitres }
                val e = list.filter { it.deliveryShift == DeliveryShift.EVENING }.sumOf { it.quantityLitres }
                listOf(
                    date,
                    DairyFormat.formatLitres(m, strings.litresShort),
                    DairyFormat.formatLitres(e, strings.litresShort),
                    DairyFormat.formatLitres(m + e, strings.litresShort)
                )
            }
            val totalM = deliveries.filter { it.deliveryShift == DeliveryShift.MORNING }.sumOf { it.quantityLitres }
            val totalE = deliveries.filter { it.deliveryShift == DeliveryShift.EVENING }.sumOf { it.quantityLitres }
            GeneratedReport(
                title = strings.reportShiftDist,
                headers = listOf(strings.date, strings.morningShift, strings.eveningShift, strings.totalDelivered),
                rows = rows,
                summaryLines = listOf(
                    "${strings.morningShift}: ${DairyFormat.formatLitres(totalM, strings.litresShort)}",
                    "${strings.eveningShift}: ${DairyFormat.formatLitres(totalE, strings.litresShort)}"
                )
            )
        }

        ReportType.MONTHLY_DISTRIBUTION -> {
            val grouped = deliveries.groupBy { it.deliveryDate.take(7) }.toSortedMap(compareByDescending { it })
            val rows = grouped.map { (month, list) ->
                listOf(
                    month,
                    list.size.toString(),
                    DairyFormat.formatLitres(list.sumOf { it.quantityLitres }, strings.litresShort),
                    DairyFormat.formatMoney(list.sumOf { it.totalAmount }, strings.currencySymbol)
                )
            }
            GeneratedReport(
                title = strings.reportMonthlyDist,
                headers = listOf(strings.thisMonth, strings.deliveriesCompleted, strings.totalDelivered, strings.totalBilled),
                rows = rows,
                summaryLines = listOf(
                    "${strings.totalDelivered}: ${DairyFormat.formatLitres(deliveries.sumOf { it.quantityLitres }, strings.litresShort)}",
                    "${strings.totalBilled}: ${DairyFormat.formatMoney(deliveries.sumOf { it.totalAmount }, strings.currencySymbol)}"
                )
            )
        }

        ReportType.CUSTOMER_DELIVERY -> {
            val grouped = deliveries.groupBy { it.customerId }
            val rows = grouped.values.map { list ->
                listOf(
                    list.first().customerName,
                    list.size.toString(),
                    DairyFormat.formatLitres(list.sumOf { it.quantityLitres }, strings.litresShort),
                    DairyFormat.formatMoney(list.sumOf { it.totalAmount }, strings.currencySymbol)
                )
            }
            GeneratedReport(
                title = strings.reportCustomerDelivery,
                headers = listOf(strings.customerName, strings.deliveriesCompleted, strings.totalDelivered, strings.totalBilled),
                rows = rows,
                summaryLines = listOf(
                    "${strings.totalDelivered}: ${DairyFormat.formatLitres(deliveries.sumOf { it.quantityLitres }, strings.litresShort)}"
                )
            )
        }

        ReportType.PAYMENT_COLLECTION -> {
            val rows = payments.map { p ->
                listOf(
                    p.paymentDate,
                    p.customerName,
                    strings.methodLabel(p.paymentMethod),
                    DairyFormat.formatMoney(p.amount, strings.currencySymbol)
                )
            }
            GeneratedReport(
                title = strings.reportPaymentCollection,
                headers = listOf(strings.date, strings.customerName, strings.paymentMethod, strings.paidLabel),
                rows = rows,
                summaryLines = listOf(
                    "${strings.totalPaid}: ${DairyFormat.formatMoney(payments.sumOf { it.amount }, strings.currencySymbol)}"
                )
            )
        }

        ReportType.OUTSTANDING_PAYMENTS -> {
            val dueList = state.customerSummaries.filter { it.outstandingBalance > 0.0 }
                .sortedByDescending { it.outstandingBalance }
            val rows = dueList.map { s ->
                listOf(
                    s.customer.name,
                    DairyFormat.formatMoney(s.totalBilled, strings.currencySymbol),
                    DairyFormat.formatMoney(s.totalPaid, strings.currencySymbol),
                    DairyFormat.formatMoney(s.outstandingBalance, strings.currencySymbol)
                )
            }
            GeneratedReport(
                title = strings.reportOutstanding,
                headers = listOf(strings.customerName, strings.totalBilled, strings.totalPaid, strings.unpaidLabel),
                rows = rows,
                summaryLines = listOf(
                    "${strings.totalOutstandingDue}: ${DairyFormat.formatMoney(dueList.sumOf { it.outstandingBalance }, strings.currencySymbol)}"
                )
            )
        }

        ReportType.INCOME_EXPENSE -> {
            val rows = transactions.map { t ->
                listOf(
                    t.transactionDate,
                    t.title,
                    strings.categoryLabel(t.financeCategory),
                    (if (t.financeType == FinanceType.INCOME) "+" else "-") +
                        DairyFormat.formatMoney(t.amount, strings.currencySymbol)
                )
            }
            val inc = transactions.filter { it.financeType == FinanceType.INCOME }.sumOf { it.amount }
            val exp = transactions.filter { it.financeType == FinanceType.EXPENSE }.sumOf { it.amount }
            GeneratedReport(
                title = strings.reportIncomeExpense,
                headers = listOf(strings.date, strings.titleLabel, strings.category, strings.paymentAmount),
                rows = rows,
                summaryLines = listOf(
                    "${strings.income}: ${DairyFormat.formatMoney(inc, strings.currencySymbol)}",
                    "${strings.expense}: ${DairyFormat.formatMoney(exp, strings.currencySymbol)}"
                )
            )
        }

        ReportType.PROFIT_LOSS -> {
            val grouped = transactions.groupBy { it.financeCategory }
            val rows = grouped.map { (cat, list) ->
                listOf(
                    strings.financeTypeLabel(cat.type),
                    strings.categoryLabel(cat),
                    list.size.toString(),
                    DairyFormat.formatMoney(list.sumOf { it.amount }, strings.currencySymbol)
                )
            }
            val inc = transactions.filter { it.financeType == FinanceType.INCOME }.sumOf { it.amount }
            val exp = transactions.filter { it.financeType == FinanceType.EXPENSE }.sumOf { it.amount }
            val net = inc - exp
            GeneratedReport(
                title = strings.reportProfitLoss,
                headers = listOf(strings.actions, strings.category, strings.deliveriesCompleted, strings.paymentAmount),
                rows = rows,
                summaryLines = listOf(
                    "${strings.income}: ${DairyFormat.formatMoney(inc, strings.currencySymbol)}",
                    "${strings.expense}: ${DairyFormat.formatMoney(exp, strings.currencySymbol)}",
                    "${if (net >= 0) strings.netProfit else strings.netLoss}: ${DairyFormat.formatMoney(kotlin.math.abs(net), strings.currencySymbol)}"
                )
            )
        }
    }
}
