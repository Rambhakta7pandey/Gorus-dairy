package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.Customer
import com.example.model.CustomerBalanceSummary
import com.example.model.CustomerPayment
import com.example.model.CustomerStatus
import com.example.model.DeliveryShift
import com.example.model.DeliveryShiftPreference
import com.example.model.MilkDelivery
import com.example.model.MilkType
import com.example.model.PaymentMethod
import com.example.model.UserProfile
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.util.VoiceMicButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerFormDialog(
    initial: Customer?,
    defaultRate: Double,
    workspaceProfile: UserProfile? = null,
    language: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSave: (Customer) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var rateText by remember { mutableStateOf((initial?.ratePerLitre ?: defaultRate).toString()) }
    var cowRateText by remember {
        mutableStateOf(
            (initial?.cowRatePerLitre?.takeIf { it > 0 } ?: workspaceProfile?.cowRatePerLitre ?: defaultRate).toString()
        )
    }
    var buffaloRateText by remember {
        mutableStateOf(
            (initial?.buffaloRatePerLitre?.takeIf { it > 0 } ?: workspaceProfile?.buffaloRatePerLitre ?: 125.0).toString()
        )
    }
    var pureRateText by remember {
        mutableStateOf(
            (initial?.pureRatePerLitre?.takeIf { it > 0 } ?: workspaceProfile?.pureRatePerLitre ?: 150.0).toString()
        )
    }
    var preferredShift by remember { mutableStateOf(initial?.shiftPreference ?: DeliveryShiftPreference.MORNING) }
    var preferredMilk by remember { mutableStateOf(initial?.milkPreference ?: MilkType.COW) }
    var regDate by remember { mutableStateOf(initial?.registrationDate?.ifBlank { DairyFormat.todayDate() } ?: DairyFormat.todayDate()) }
    var status by remember { mutableStateOf(initial?.customerStatus ?: CustomerStatus.ACTIVE) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    var nameErr by remember { mutableStateOf<String?>(null) }
    var phoneErr by remember { mutableStateOf<String?>(null) }
    var rateErr by remember { mutableStateOf<String?>(null) }
    var dateErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) strings.addCustomer else strings.editCustomer,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameErr = null },
                    label = { Text(strings.customerName) },
                    isError = nameErr != null,
                    supportingText = nameErr?.let { { Text(it) } },
                    trailingIcon = {
                        VoiceMicButton(language, strings.customerName, "customer_name_voice", { name = it; nameErr = null })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                )
                PhoneNumberField(
                    value = phone,
                    onValueChange = { phone = it; phoneErr = null },
                    label = strings.phoneNumber,
                    isError = phoneErr != null,
                    supportingText = phoneErr?.let { { Text(it) } },
                    testTag = "customer_phone_input"
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.address) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.address, "customer_address_voice", { address = it })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_address_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it; rateErr = null },
                        label = { Text(strings.ratePerLitre, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        isError = rateErr != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("customer_rate_input")
                    )
                    OutlinedTextField(
                        value = cowRateText,
                        onValueChange = { cowRateText = it },
                        label = { Text(strings.cowRateLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buffaloRateText,
                        onValueChange = { buffaloRateText = it },
                        label = { Text(strings.buffaloRateLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pureRateText,
                        onValueChange = { pureRateText = it },
                        label = { Text(strings.pureRateLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rateErr != null) {
                    Text(rateErr.orEmpty(), color = ExpenseRose, style = MaterialTheme.typography.bodySmall)
                }

                Text(strings.preferredMilkTypeLabel(strings), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MilkType.entries.forEach { mt ->
                        FilterChip(
                            selected = preferredMilk == mt,
                            onClick = { preferredMilk = mt },
                            label = { Text(strings.milkTypeLabel(mt)) }
                        )
                    }
                }

                Text(strings.preferredShiftLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeliveryShiftPreference.entries.forEach { sp ->
                        FilterChip(
                            selected = preferredShift == sp,
                            onClick = { preferredShift = sp },
                            label = { Text(strings.shiftPrefLabel(sp)) }
                        )
                    }
                }

                DatePickerField(
                    label = strings.registrationDate,
                    value = regDate,
                    onDateSelected = { regDate = it; dateErr = null },
                    isError = dateErr != null,
                    errorText = dateErr,
                    testTag = "customer_date_input"
                )
                Text(strings.status, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomerStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(strings.statusLabel(st)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.notesOptional, "customer_notes_voice", { notes = it })
                    },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val rate = rateText.toDoubleOrNull()
                    val normalizedPhone = when (val pr = validateAndNormalizeE164Phone(phone)) {
                        is PhoneValidationResult.Valid -> pr.e164Phone
                        PhoneValidationResult.TooLong -> {
                            phoneErr = strings.errPhoneTooLong
                            null
                        }
                        PhoneValidationResult.EmptyOrTooShort -> {
                            phoneErr = strings.errInvalidPhone
                            null
                        }
                    }
                    nameErr = if (trimmedName.isEmpty()) strings.errRequiredField else null
                    rateErr = if (rate == null || rate <= 0.0 || rate > 10000.0) strings.errInvalidNumber else null
                    dateErr = if (!DairyFormat.isValidDate(regDate)) strings.errInvalidDate else null

                    if (nameErr == null && normalizedPhone != null && rateErr == null && dateErr == null && rate != null) {
                        onSave(
                            (initial ?: Customer()).copy(
                                name = trimmedName,
                                phone = normalizedPhone,
                                address = address.trim(),
                                notes = notes.trim(),
                                ratePerLitre = rate,
                                cowRatePerLitre = cowRateText.toDoubleOrNull()?.coerceIn(0.0, 10000.0) ?: 0.0,
                                buffaloRatePerLitre = buffaloRateText.toDoubleOrNull()?.coerceIn(0.0, 10000.0) ?: 0.0,
                                pureRatePerLitre = pureRateText.toDoubleOrNull()?.coerceIn(0.0, 10000.0) ?: 0.0,
                                preferredShift = preferredShift.name,
                                preferredMilkType = preferredMilk.name,
                                status = status.name,
                                registrationDate = regDate
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_customer_button")
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

private fun com.example.i18n.AppStrings.preferredMilkTypeLabel(strings: com.example.i18n.AppStrings): String = strings.milkTypeLabel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeliveryFormDialog(
    initial: MilkDelivery?,
    customers: List<Customer>,
    workspaceProfile: UserProfile? = null,
    language: AppLanguage = AppLanguage.ENGLISH,
    preselectedCustomerId: String? = null,
    existingDeliveries: List<MilkDelivery>,
    onDismiss: () -> Unit,
    onSave: (MilkDelivery) -> Unit
) {
    val strings = LocalStrings.current
    val activeOrAllCustomers = remember(customers) {
        val active = customers.filter { it.customerStatus == CustomerStatus.ACTIVE }
        active.ifEmpty { customers }
    }

    var selectedCustomer by remember {
        mutableStateOf(
            customers.firstOrNull { it.id == (initial?.customerId ?: preselectedCustomerId) }
                ?: activeOrAllCustomers.firstOrNull()
        )
    }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var milkType by remember {
        mutableStateOf(initial?.milkKind ?: selectedCustomer?.milkPreference ?: MilkType.COW)
    }
    var quantityText by remember { mutableStateOf(initial?.quantityLitres?.toString() ?: "") }
    var rateText by remember {
        mutableStateOf(
            (initial?.ratePerLitre ?: selectedCustomer?.rateFor(milkType, workspaceProfile) ?: 105.0).toString()
        )
    }
    var shift by remember { mutableStateOf(initial?.deliveryShift ?: DeliveryShift.MORNING) }
    var date by remember { mutableStateOf(initial?.deliveryDate ?: DairyFormat.todayDate()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    var qtyErr by remember { mutableStateOf<String?>(null) }
    var rateErr by remember { mutableStateOf<String?>(null) }
    var dateErr by remember { mutableStateOf<String?>(null) }

    val hasDuplicate = remember(selectedCustomer?.id, date, shift, existingDeliveries, initial?.id) {
        val custId = selectedCustomer?.id ?: return@remember false
        existingDeliveries.any {
            it.id != initial?.id && it.customerId == custId && it.deliveryDate == date && it.deliveryShift == shift
        }
    }

    val estimatedTotal = ((quantityText.toDoubleOrNull() ?: 0.0) * (rateText.toDoubleOrNull() ?: 0.0))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) strings.addMilkDelivery else strings.editDelivery,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = customerMenuExpanded,
                    onExpandedChange = { customerMenuExpanded = !customerMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCustomer?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.selectCustomer) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("delivery_customer_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = customerMenuExpanded,
                        onDismissRequest = { customerMenuExpanded = false }
                    ) {
                        customers.forEach { customer ->
                            DropdownMenuItem(
                                text = {
                                    Text("${customer.name} (${DairyFormat.formatMoney(customer.rateFor(milkType, workspaceProfile), strings.currencySymbol)}/${strings.litresShort})")
                                },
                                onClick = {
                                    selectedCustomer = customer
                                    if (initial == null) {
                                        milkType = customer.milkPreference
                                        rateText = customer.rateFor(milkType, workspaceProfile).toString()
                                    }
                                    customerMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(strings.milkTypeLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MilkType.entries.forEach { mt ->
                        FilterChip(
                            selected = milkType == mt,
                            onClick = {
                                milkType = mt
                                selectedCustomer?.let { cust ->
                                    rateText = cust.rateFor(mt, workspaceProfile).toString()
                                }
                            },
                            label = { Text(strings.milkTypeLabel(mt)) }
                        )
                    }
                }

                Text(strings.deliveryShift, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeliveryShift.entries.forEach { s ->
                        FilterChip(
                            selected = shift == s,
                            onClick = { shift = s },
                            label = { Text(strings.shiftLabel(s)) },
                            modifier = Modifier.testTag("shift_chip_${s.name.lowercase()}")
                        )
                    }
                }

                DatePickerField(
                    label = strings.deliveryDate,
                    value = date,
                    onDateSelected = { date = it; dateErr = null },
                    isError = dateErr != null,
                    errorText = dateErr,
                    testTag = "delivery_date_input"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it; qtyErr = null },
                        label = { Text(strings.quantityLitres) },
                        isError = qtyErr != null,
                        supportingText = qtyErr?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("delivery_qty_input")
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it; rateErr = null },
                        label = { Text(strings.ratePerLitre) },
                        isError = rateErr != null,
                        supportingText = rateErr?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("delivery_rate_input")
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.estimatedAmount, style = MaterialTheme.typography.labelMedium)
                        Text(
                            DairyFormat.formatMoney(estimatedTotal, strings.currencySymbol),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (hasDuplicate) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.duplicateDeliveryError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseRose,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.notesOptional, "delivery_notes_voice", { notes = it })
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !hasDuplicate && selectedCustomer != null,
                onClick = {
                    val cust = selectedCustomer ?: return@Button
                    val qty = quantityText.toDoubleOrNull()
                    val rate = rateText.toDoubleOrNull()
                    qtyErr = if (qty == null || qty <= 0.0 || qty > 10000.0) strings.errInvalidNumber else null
                    rateErr = if (rate == null || rate <= 0.0 || rate > 10000.0) strings.errInvalidNumber else null
                    dateErr = if (!DairyFormat.isValidDate(date)) strings.errInvalidDate else null

                    if (qtyErr == null && rateErr == null && dateErr == null && qty != null && rate != null) {
                        onSave(
                            (initial ?: MilkDelivery()).copy(
                                customerId = cust.id,
                                customerName = cust.name,
                                deliveryDate = date,
                                shift = shift.name,
                                milkType = milkType.name,
                                quantityLitres = qty,
                                ratePerLitre = rate,
                                totalAmount = kotlin.math.round(qty * rate * 100.0) / 100.0,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_delivery_button")
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentFormDialog(
    initial: CustomerPayment?,
    summaries: List<CustomerBalanceSummary>,
    language: AppLanguage = AppLanguage.ENGLISH,
    preselectedCustomerId: String? = null,
    onDismiss: () -> Unit,
    onSave: (CustomerPayment) -> Unit
) {
    val strings = LocalStrings.current
    var selectedSummary by remember {
        mutableStateOf(
            summaries.firstOrNull { it.customer.id == (initial?.customerId ?: preselectedCustomerId) }
                ?: summaries.firstOrNull()
        )
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var date by remember { mutableStateOf(initial?.paymentDate ?: DairyFormat.todayDate()) }
    var method by remember { mutableStateOf(initial?.paymentMethod ?: PaymentMethod.CASH) }
    var reference by remember { mutableStateOf(initial?.reference ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    var amountErr by remember { mutableStateOf<String?>(null) }
    var dateErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) strings.recordPayment else strings.editPayment,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = menuExpanded,
                    onExpandedChange = { menuExpanded = !menuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedSummary?.customer?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.selectCustomer) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("payment_customer_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        summaries.forEach { s ->
                            DropdownMenuItem(
                                text = {
                                    Text("${s.customer.name} (${strings.unpaidLabel}: ${DairyFormat.formatMoney(s.outstandingBalance, strings.currencySymbol)})")
                                },
                                onClick = { selectedSummary = s; menuExpanded = false }
                            )
                        }
                    }
                }

                selectedSummary?.let { summary ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.outstandingBalance, style = MaterialTheme.typography.bodySmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    DairyFormat.formatMoney(summary.outstandingBalance, strings.currencySymbol),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (summary.outstandingBalance > 0) ExpenseRose else IncomeEmerald
                                )
                                if (summary.outstandingBalance > 0 && initial == null) {
                                    TextButton(onClick = {
                                        amountText = summary.outstandingBalance.toString()
                                        amountErr = null
                                    }) { Text(strings.paidLabel) }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; amountErr = null },
                    label = { Text(strings.paymentAmount) },
                    isError = amountErr != null,
                    supportingText = amountErr?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )

                DatePickerField(
                    label = strings.paymentDate,
                    value = date,
                    onDateSelected = { date = it; dateErr = null },
                    isError = dateErr != null,
                    errorText = dateErr,
                    testTag = "payment_date_input"
                )

                Text(strings.paymentMethod, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(strings.methodLabel(pm)) }
                        )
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
                        VoiceMicButton(language, strings.notesOptional, "payment_notes_voice", { notes = it })
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = selectedSummary != null,
                onClick = {
                    val cust = selectedSummary?.customer ?: return@Button
                    val amt = amountText.toDoubleOrNull()
                    amountErr = if (amt == null || amt <= 0.0 || amt > 100000000.0) strings.errInvalidNumber else null
                    dateErr = if (!DairyFormat.isValidDate(date)) strings.errInvalidDate else null

                    if (amountErr == null && dateErr == null && amt != null) {
                        onSave(
                            (initial ?: CustomerPayment()).copy(
                                customerId = cust.id,
                                customerName = cust.name,
                                customerAuthUid = cust.linkedAuthUid,
                                amount = amt,
                                paymentDate = date,
                                method = method.name,
                                reference = reference.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_payment_button")
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
