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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.FeatureKey
import com.example.model.PlatformConfig
import com.example.model.SubscriptionPayment
import com.example.model.SubscriptionPaymentStatus
import com.example.model.SubscriptionStatus
import com.example.model.WorkspaceSubscription
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MorningAmber
import com.example.util.DairyFormat
import com.example.util.VoiceMicButton
import com.example.viewmodel.DairyAppState

@Composable
fun AdminScreen(
    state: DairyAppState,
    onSavePlatformConfig: (PlatformConfig) -> Unit,
    onUpdateSubscription: (
        workspaceId: String,
        status: SubscriptionStatus,
        paidUntilMs: Long,
        customMonthlyPriceNpr: Double?,
        disabledFeatures: List<String>
    ) -> Unit,
    onReviewPayment: (SubscriptionPayment, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var managingSub by remember { mutableStateOf<WorkspaceSubscription?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${strings.adminFarmsTab} (${state.adminSubscriptions.size})", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.adminPaymentsTab} (${state.adminSubscriptionPayments.size})", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.adminConfigTab, maxLines = 1) }
                )
            }
        }

        if (selectedTab == 0) {
            if (state.adminSubscriptions.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.Storefront, strings.noRecordsYet) }
            } else {
                items(state.adminSubscriptions, key = { it.workspaceId.ifBlank { it.id } }) { sub ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.businessName.ifBlank { "Farm" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${sub.ownerName} • ${sub.ownerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (sub.isPremiumActive()) IncomeEmerald.copy(alpha = 0.14f) else ExpenseRose.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        "${sub.subStatus.name} (${sub.daysRemaining()}d)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sub.isPremiumActive()) IncomeEmerald else ExpenseRose,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    DairyFormat.formatMoney(sub.effectiveMonthlyPrice(state.platformConfig), strings.currencySymbol) + "/mo",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedButton(onClick = { managingSub = sub }) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.edit)
                                }
                            }
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            if (state.adminSubscriptionPayments.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.Payments, strings.noPaymentsMsg) }
            } else {
                items(state.adminSubscriptionPayments, key = { it.id }) { pay ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pay.businessName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${pay.months} mo • ${strings.methodLabel(pay.payMethod)} • ${pay.reference}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    DairyFormat.formatMoney(pay.amountNpr, strings.currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    pay.paymentStatus.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when (pay.paymentStatus) {
                                        SubscriptionPaymentStatus.APPROVED -> IncomeEmerald
                                        SubscriptionPaymentStatus.REJECTED -> ExpenseRose
                                        SubscriptionPaymentStatus.PENDING -> MorningAmber
                                    }
                                )
                                if (pay.paymentStatus == SubscriptionPaymentStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onReviewPayment(pay, false) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRose)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.reject)
                                        }
                                        Button(onClick = { onReviewPayment(pay, true) }) {
                                            Icon(Icons.Rounded.Check, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.approve)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                PlatformConfigCard(
                    initial = state.platformConfig,
                    language = state.language,
                    onSave = onSavePlatformConfig
                )
            }
        }
    }

    managingSub?.let { sub ->
        ManageFarmSubDialog(
            sub = sub,
            defaultPrice = state.platformConfig.defaultMonthlyPriceNpr,
            onDismiss = { managingSub = null },
            onSave = { status, paidUntil, customPrice, disabled ->
                onUpdateSubscription(sub.workspaceId.ifBlank { sub.id }, status, paidUntil, customPrice, disabled)
                managingSub = null
            }
        )
    }
}

@Composable
private fun PlatformConfigCard(
    initial: PlatformConfig,
    language: com.example.model.AppLanguage,
    onSave: (PlatformConfig) -> Unit
) {
    val strings = LocalStrings.current
    var priceText by remember(initial.defaultMonthlyPriceNpr) { mutableStateOf(initial.defaultMonthlyPriceNpr.toString()) }
    var trialDaysText by remember(initial.trialDays) { mutableStateOf(initial.trialDays.toString()) }
    var instructions by remember(initial.paymentInstructions) { mutableStateOf(initial.paymentInstructions) }
    var disabledSet by remember(initial.disabledFeatures) { mutableStateOf(initial.disabledFeatures.toSet()) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text(strings.defaultPriceLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_default_price_input")
            )
            OutlinedTextField(
                value = trialDaysText,
                onValueChange = { trialDaysText = it },
                label = { Text(strings.trialDaysLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text(strings.paymentInstructionsLabel) },
                trailingIcon = {
                    VoiceMicButton(language, strings.paymentInstructionsLabel, "admin_instr_voice", { instructions = it })
                },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FeatureKey.entries.forEach { fk ->
                val enabled = fk.name !in disabledSet
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.featureLabel(fk), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = enabled,
                        onCheckedChange = { isOn ->
                            disabledSet = if (isOn) disabledSet - fk.name else disabledSet + fk.name
                        }
                    )
                }
            }

            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: initial.defaultMonthlyPriceNpr
                    val td = trialDaysText.toIntOrNull()?.coerceIn(1, 365) ?: initial.trialDays
                    onSave(
                        initial.copy(
                            defaultMonthlyPriceNpr = p,
                            trialDays = td,
                            paymentInstructions = instructions.trim(),
                            disabledFeatures = disabledSet.toList()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("admin_save_config_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.save)
            }
        }
    }
}

@Composable
private fun ManageFarmSubDialog(
    sub: WorkspaceSubscription,
    defaultPrice: Double,
    onDismiss: () -> Unit,
    onSave: (SubscriptionStatus, Long, Double?, List<String>) -> Unit
) {
    val strings = LocalStrings.current
    var status by remember { mutableStateOf(sub.subStatus) }
    var paidUntilMs by remember { mutableStateOf(sub.paidUntilMs) }
    var priceText by remember { mutableStateOf(sub.customMonthlyPriceNpr?.toString() ?: "") }
    var disabledSet by remember { mutableStateOf(sub.disabledFeatures.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sub.businessName, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubscriptionStatus.entries.forEach { st ->
                        item {
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.name) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        status = SubscriptionStatus.ACTIVE
                        val base = maxOf(System.currentTimeMillis(), paidUntilMs)
                        paidUntilMs = base + 30L * 86_400_000L
                    }) { Text("+30 Days") }
                    OutlinedButton(onClick = {
                        status = SubscriptionStatus.ACTIVE
                        val base = maxOf(System.currentTimeMillis(), paidUntilMs)
                        paidUntilMs = base + 365L * 86_400_000L
                    }) { Text("+1 Year") }
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("${strings.defaultPriceLabel} (Default: $defaultPrice)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FeatureKey.entries.forEach { fk ->
                    val enabled = fk.name !in disabledSet
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.featureLabel(fk), style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = enabled,
                            onCheckedChange = { isOn ->
                                disabledSet = if (isOn) disabledSet - fk.name else disabledSet + fk.name
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val customPrice = priceText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                onSave(status, paidUntilMs, customPrice, disabledSet.toList())
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
