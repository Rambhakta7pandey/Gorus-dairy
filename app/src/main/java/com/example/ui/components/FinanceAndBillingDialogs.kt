package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.Customer
import com.example.model.CustomerBalanceSummary
import com.example.model.CustomerPayment
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.FinanceType
import com.example.model.MilkDelivery
import com.example.model.PaymentApprovalStatus
import com.example.model.PaymentMethod
import com.example.model.PersonalFinanceCategory
import com.example.model.PersonalTransaction
import com.example.model.PlatformConfig
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.util.VoiceMicButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormDialog(
    initial: FinanceTransaction?,
    defaultType: FinanceType = FinanceType.EXPENSE,
    language: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSave: (FinanceTransaction) -> Unit
) {
    val strings = LocalStrings.current
    var type by remember { mutableStateOf(initial?.financeType ?: defaultType) }
    var category by remember { mutableStateOf(initial?.financeCategory ?: FinanceCategory.forType(type).first()) }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var date by remember { mutableStateOf(initial?.transactionDate ?: DairyFormat.todayDate()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    var titleErr by remember { mutableStateOf<String?>(null) }
    var amountErr by remember { mutableStateOf<String?>(null) }
    var dateErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initial != null -> strings.editTransaction
                    type == FinanceType.INCOME -> strings.addIncome
                    else -> strings.addExpense
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinanceType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                if (category.type != t) category = FinanceCategory.forType(t).first()
                            },
                            label = { Text(strings.financeTypeLabel(t)) },
                            modifier = Modifier.testTag("finance_type_${t.name.lowercase()}")
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = catMenuExpanded,
                    onExpandedChange = { catMenuExpanded = !catMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = strings.categoryLabel(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.category) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catMenuExpanded, onDismissRequest = { catMenuExpanded = false }) {
                        FinanceCategory.forType(type).forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(strings.categoryLabel(cat)) },
                                onClick = { category = cat; catMenuExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleErr = null },
                    label = { Text(strings.titleLabel) },
                    isError = titleErr != null,
                    supportingText = titleErr?.let { { Text(it) } },
                    trailingIcon = {
                        VoiceMicButton(language, strings.titleLabel, "finance_title_voice", { title = it; titleErr = null })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("finance_title_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; amountErr = null },
                    label = { Text(strings.paymentAmount) },
                    isError = amountErr != null,
                    supportingText = amountErr?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("finance_amount_input")
                )

                DatePickerField(
                    label = strings.transactionDate,
                    value = date,
                    onDateSelected = { date = it; dateErr = null },
                    isError = dateErr != null,
                    errorText = dateErr,
                    testTag = "finance_date_input"
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.notesOptional, "finance_notes_voice", { notes = it })
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val amt = amountText.toDoubleOrNull()
                    titleErr = if (trimmedTitle.isEmpty()) strings.errRequiredField else null
                    amountErr = if (amt == null || amt <= 0.0 || amt > 100000000.0) strings.errInvalidNumber else null
                    dateErr = if (!DairyFormat.isValidDate(date)) strings.errInvalidDate else null

                    if (titleErr == null && amountErr == null && dateErr == null && amt != null) {
                        onSave(
                            (initial ?: FinanceTransaction()).copy(
                                type = type.name,
                                category = category.name,
                                title = trimmedTitle,
                                amount = amt,
                                transactionDate = date,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_transaction_button")
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalTransactionFormDialog(
    initial: PersonalTransaction?,
    defaultType: FinanceType = FinanceType.EXPENSE,
    language: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSave: (PersonalTransaction) -> Unit
) {
    val strings = LocalStrings.current
    var type by remember { mutableStateOf(initial?.financeType ?: defaultType) }
    var category by remember { mutableStateOf(initial?.personalCategory ?: PersonalFinanceCategory.forType(type).first()) }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var date by remember { mutableStateOf(initial?.transactionDate ?: DairyFormat.todayDate()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    var titleErr by remember { mutableStateOf<String?>(null) }
    var amountErr by remember { mutableStateOf<String?>(null) }
    var dateErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initial != null -> strings.editTransaction
                    type == FinanceType.INCOME -> "${strings.financePersonalTab}: ${strings.addIncome}"
                    else -> "${strings.financePersonalTab}: ${strings.addExpense}"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinanceType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                if (category.type != t) category = PersonalFinanceCategory.forType(t).first()
                            },
                            label = { Text(strings.financeTypeLabel(t)) }
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = catMenuExpanded,
                    onExpandedChange = { catMenuExpanded = !catMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = strings.personalCategoryLabel(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.category) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catMenuExpanded, onDismissRequest = { catMenuExpanded = false }) {
                        PersonalFinanceCategory.forType(type).forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(strings.personalCategoryLabel(cat)) },
                                onClick = { category = cat; catMenuExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleErr = null },
                    label = { Text(strings.titleLabel) },
                    isError = titleErr != null,
                    supportingText = titleErr?.let { { Text(it) } },
                    trailingIcon = {
                        VoiceMicButton(language, strings.titleLabel, "personal_title_voice", { title = it; titleErr = null })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_title_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; amountErr = null },
                    label = { Text(strings.paymentAmount) },
                    isError = amountErr != null,
                    supportingText = amountErr?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_amount_input")
                )

                DatePickerField(
                    label = strings.transactionDate,
                    value = date,
                    onDateSelected = { date = it; dateErr = null },
                    isError = dateErr != null,
                    errorText = dateErr,
                    testTag = "personal_date_input"
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.notesOptional, "personal_notes_voice", { notes = it })
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val amt = amountText.toDoubleOrNull()
                    titleErr = if (trimmedTitle.isEmpty()) strings.errRequiredField else null
                    amountErr = if (amt == null || amt <= 0.0 || amt > 100000000.0) strings.errInvalidNumber else null
                    dateErr = if (!DairyFormat.isValidDate(date)) strings.errInvalidDate else null

                    if (titleErr == null && amountErr == null && dateErr == null && amt != null) {
                        onSave(
                            (initial ?: PersonalTransaction()).copy(
                                type = type.name,
                                category = category.name,
                                title = trimmedTitle,
                                amount = amt,
                                transactionDate = date,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_personal_tx_button")
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun CustomerBillDialog(
    summary: CustomerBalanceSummary,
    deliveries: List<MilkDelivery>,
    payments: List<CustomerPayment>,
    businessName: String,
    onExportPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(strings.billTitle, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${summary.customer.name} • ${summary.customer.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BillRow(strings.appName, businessName)
                        BillRow(strings.totalMilkDelivered, DairyFormat.formatLitres(summary.totalLitres, strings.litresShort))
                        BillRow(strings.totalBilled, DairyFormat.formatMoney(summary.totalBilled, strings.currencySymbol))
                        BillRow(strings.totalPaid, DairyFormat.formatMoney(summary.totalPaid, strings.currencySymbol))
                        HorizontalDivider()
                        BillRow(
                            label = if (summary.advanceCredit > 0) strings.advanceCredit else strings.outstandingBalance,
                            value = DairyFormat.formatMoney(
                                if (summary.advanceCredit > 0) summary.advanceCredit else summary.outstandingBalance,
                                strings.currencySymbol
                            ),
                            bold = true
                        )
                    }
                }
                if (deliveries.isNotEmpty()) {
                    Text(strings.deliveryHistory, style = MaterialTheme.typography.labelLarge)
                    deliveries.take(6).forEach { d ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${d.deliveryDate} (${strings.shiftLabel(d.deliveryShift)})", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${DairyFormat.formatLitres(d.quantityLitres, strings.litresShort)} • ${DairyFormat.formatMoney(d.totalAmount, strings.currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                    }
                }
                if (payments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(strings.paymentHistory, style = MaterialTheme.typography.labelLarge)
                    payments.take(5).forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${p.paymentDate} (${strings.methodLabel(p.paymentMethod)})", style = MaterialTheme.typography.bodySmall)
                            Text(
                                DairyFormat.formatMoney(p.amount, strings.currencySymbol),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = IncomeEmerald
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onExportPdf, modifier = Modifier.testTag("export_bill_pdf_button")) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.exportBillPdf)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.close) } }
    )
}

@Composable
private fun BillRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall).copy(fontFamily = JetBrainsMonoFamily), fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerPayBillDialog(
    customer: Customer,
    suggestedDue: Double,
    customerAuthUid: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSubmitPayment: (CustomerPayment) -> Unit
) {
    val strings = LocalStrings.current
    var amountText by remember { mutableStateOf(if (suggestedDue > 0.0) suggestedDue.toString() else "") }
    var method by remember { mutableStateOf(PaymentMethod.ESEWA) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.payMilkBill, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${customer.name} • ${strings.outstandingBalance}: ${DairyFormat.formatMoney(suggestedDue, strings.currencySymbol)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; err = null },
                    label = { Text(strings.paymentAmount) },
                    isError = err != null,
                    supportingText = err?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cust_pay_amount_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(strings.methodLabel(m)) })
                    }
                }
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text(strings.referenceNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.notesOptional, "cust_pay_notes_voice", { notes = it })
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        err = strings.errInvalidNumber
                    } else {
                        onSubmitPayment(
                            CustomerPayment(
                                customerId = customer.id,
                                customerName = customer.name,
                                customerAuthUid = customerAuthUid,
                                amount = amt,
                                paymentDate = DairyFormat.todayDate(),
                                method = method.name,
                                paymentStatus = PaymentApprovalStatus.PENDING.name,
                                reference = reference.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("cust_pay_submit_button")
            ) { Text(strings.confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpgradeSubscriptionDialog(
    monthlyPriceNpr: Double,
    platformConfig: PlatformConfig,
    onDismiss: () -> Unit,
    onSubmit: (amountNpr: Double, months: Int, method: PaymentMethod, reference: String, notes: String) -> Unit
) {
    val strings = LocalStrings.current
    var months by remember { mutableIntStateOf(1) }
    var method by remember { mutableStateOf(PaymentMethod.ESEWA) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var refErr by remember { mutableStateOf<String?>(null) }

    val totalAmount = monthlyPriceNpr * months

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.upgradeNow, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(platformConfig.paymentInstructions, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${strings.paymentAmount}: ${DairyFormat.formatMoney(totalAmount, strings.currencySymbol)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 6, 12).forEach { m ->
                        FilterChip(selected = months == m, onClick = { months = m }, label = { Text("${m}M") })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PaymentMethod.ESEWA, PaymentMethod.KHALTI, PaymentMethod.BANK_TRANSFER).forEach { pm ->
                        FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(strings.methodLabel(pm)) })
                    }
                }
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it; refErr = null },
                    label = { Text(strings.referenceNumber) },
                    isError = refErr != null,
                    supportingText = refErr?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (reference.trim().isEmpty()) {
                    refErr = strings.errRequiredField
                } else {
                    onSubmit(totalAmount, months, method, reference.trim(), notes.trim())
                }
            }) { Text(strings.submitUpgradePayment) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
