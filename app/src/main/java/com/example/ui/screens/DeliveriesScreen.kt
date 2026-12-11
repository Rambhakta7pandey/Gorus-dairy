package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.CustomerStatus
import com.example.model.DeliveryShift
import com.example.model.DeliveryShiftPreference
import com.example.model.MilkDelivery
import com.example.model.UserRole
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MilkTypeBadge
import com.example.ui.components.SearchInputBar
import com.example.ui.components.ShiftBadge
import com.example.ui.theme.EveningIndigo
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.IncomeEmeraldBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MorningAmber
import com.example.util.DairyFormat
import com.example.viewmodel.DairyAppState
import kotlin.math.round

@Composable
fun DeliveriesScreen(
    state: DairyAppState,
    onEditDelivery: (MilkDelivery) -> Unit,
    onDeleteDelivery: (MilkDelivery) -> Unit,
    onQuickDeliver: (MilkDelivery) -> Unit
) {
    val strings = LocalStrings.current
    val role = state.profile.userRole
    val canEdit = role == UserRole.OWNER || (role == UserRole.STAFF && state.permissions.canLogDeliveries)
    val canDelete = role == UserRole.OWNER
    var viewTab by remember { mutableIntStateOf(0) } // 0 = Daily History, 1 = Customer-wise, 2 = Route Checklist
    var search by remember { mutableStateOf("") }
    var shiftFilter by remember { mutableStateOf<DeliveryShift?>(null) }
    var checklistShift by remember { mutableStateOf(DeliveryShift.MORNING) }
    var dateFilterMode by remember { mutableIntStateOf(0) } // 0 = Today, 1 = All, 2 = Custom
    var customDate by remember { mutableStateOf(DairyFormat.todayDate()) }
    var pendingDelete by remember { mutableStateOf<MilkDelivery?>(null) }

    val activeDate = when (dateFilterMode) {
        0 -> DairyFormat.todayDate()
        2 -> customDate
        else -> null
    }

    val filteredDeliveries = remember(state.deliveries, search, shiftFilter, activeDate) {
        val q = search.trim().lowercase()
        state.deliveries.filter { d ->
            val matchesDate = activeDate == null || d.deliveryDate == activeDate
            val matchesShift = shiftFilter == null || d.deliveryShift == shiftFilter
            val matchesSearch = q.isEmpty() || d.customerName.lowercase().contains(q) || d.notes.lowercase().contains(q)
            matchesDate && matchesShift && matchesSearch
        }
    }

    val totalLitres = filteredDeliveries.sumOf { it.quantityLitres }
    val morningLitres = filteredDeliveries.filter { it.deliveryShift == DeliveryShift.MORNING }.sumOf { it.quantityLitres }
    val eveningLitres = filteredDeliveries.filter { it.deliveryShift == DeliveryShift.EVENING }.sumOf { it.quantityLitres }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TabRow(selectedTabIndex = viewTab) {
                Tab(selected = viewTab == 0, onClick = { viewTab = 0 }, text = { Text(strings.dailyHistory, maxLines = 1) })
                Tab(selected = viewTab == 1, onClick = { viewTab = 1 }, text = { Text(strings.customerWiseHistory, maxLines = 1) })
                if (canEdit) {
                    Tab(selected = viewTab == 2, onClick = { viewTab = 2 }, text = { Text(strings.routeChecklistTab, maxLines = 1) })
                }
            }
        }

        if (viewTab == 2 && canEdit) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.offlineSyncNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeliveryShift.entries.forEach { s ->
                        FilterChip(
                            selected = checklistShift == s,
                            onClick = { checklistShift = s },
                            label = { Text(strings.shiftLabel(s)) }
                        )
                    }
                }
            }

            val today = DairyFormat.todayDate()
            val deliveredTodayIds = state.deliveries
                .filter { it.deliveryDate == today && it.deliveryShift == checklistShift }
                .map { it.customerId }
                .toSet()

            val routeCustomers = state.customers.filter { cust ->
                cust.customerStatus == CustomerStatus.ACTIVE && (
                    cust.shiftPreference == DeliveryShiftPreference.BOTH ||
                        cust.shiftPreference.name == checklistShift.name
                    )
            }
            val pendingRoute = routeCustomers.filter { it.id !in deliveredTodayIds }
            val completedRoute = routeCustomers.filter { it.id in deliveredTodayIds }

            item {
                Text(
                    "${strings.pendingDeliveriesLabel} (${pendingRoute.size}) • ${strings.deliveredDoneLabel} (${completedRoute.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (routeCustomers.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.WaterDrop, strings.noCustomersToDeliverMsg) }
            } else {
                items(pendingRoute, key = { "pending_${it.id}" }) { cust ->
                    var quickQty by remember(cust.id) { mutableStateOf("1.0") }
                    val mType = cust.milkPreference
                    val unitRate = cust.rateFor(mType, state.workspaceProfile)
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("route_pending_${cust.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    MilkTypeBadge(mType)
                                    Text(
                                        "${DairyFormat.formatMoney(unitRate, strings.currencySymbol)}/${strings.litresShort}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = quickQty,
                                onValueChange = { quickQty = it },
                                label = { Text(strings.litresShort) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.width(74.dp)
                            )
                            Button(
                                onClick = {
                                    val qty = quickQty.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0
                                    onQuickDeliver(
                                        MilkDelivery(
                                            customerId = cust.id,
                                            customerName = cust.name,
                                            deliveryDate = today,
                                            shift = checklistShift.name,
                                            milkType = mType.name,
                                            quantityLitres = qty,
                                            ratePerLitre = unitRate,
                                            totalAmount = round(qty * unitRate * 100.0) / 100.0
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("route_deliver_btn_${cust.id}")
                            ) { Text(strings.markDelivered) }
                        }
                    }
                }

                items(completedRoute, key = { "done_${it.id}" }) { cust ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = IncomeEmeraldBg.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = IncomeEmerald)
                                Text(strings.deliveredDoneLabel, style = MaterialTheme.typography.labelMedium, color = IncomeEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        DeliveryStatCol(strings.totalDelivered, DairyFormat.formatLitres(totalLitres, strings.litresShort), MaterialTheme.colorScheme.primary)
                        DeliveryStatCol(strings.morningShift, DairyFormat.formatLitres(morningLitres, strings.litresShort), MorningAmber)
                        DeliveryStatCol(strings.eveningShift, DairyFormat.formatLitres(eveningLitres, strings.litresShort), EveningIndigo)
                    }
                }
            }

            item {
                SearchInputBar(query = search, onQueryChange = { search = it }, placeholder = strings.searchPlaceholder, testTag = "deliveries_search_input")
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = dateFilterMode == 0, onClick = { dateFilterMode = 0 }, label = { Text(strings.today) }) }
                    item { FilterChip(selected = dateFilterMode == 1, onClick = { dateFilterMode = 1 }, label = { Text(strings.allTime) }) }
                    item { FilterChip(selected = dateFilterMode == 2, onClick = { dateFilterMode = 2 }, label = { Text(strings.date) }) }
                    item { FilterChip(selected = shiftFilter == null, onClick = { shiftFilter = null }, label = { Text(strings.filterAll) }) }
                    item { FilterChip(selected = shiftFilter == DeliveryShift.MORNING, onClick = { shiftFilter = DeliveryShift.MORNING }, label = { Text(strings.morningShift) }) }
                    item { FilterChip(selected = shiftFilter == DeliveryShift.EVENING, onClick = { shiftFilter = DeliveryShift.EVENING }, label = { Text(strings.eveningShift) }) }
                }
            }

            if (dateFilterMode == 2) {
                item {
                    DatePickerField(label = strings.deliveryDate, value = customDate, onDateSelected = { customDate = it }, testTag = "deliveries_date_filter")
                }
            }

            if (viewTab == 0) {
                if (filteredDeliveries.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.WaterDrop,
                            message = if (state.customers.isEmpty()) strings.noCustomersToDeliverMsg else strings.noDeliveriesMsg
                        )
                    }
                } else {
                    items(filteredDeliveries, key = { it.id }) { delivery ->
                        DeliveryRowCard(
                            delivery = delivery,
                            canEdit = canEdit,
                            canDelete = canDelete,
                            onEdit = { onEditDelivery(delivery) },
                            onDelete = { pendingDelete = delivery }
                        )
                    }
                }
            } else {
                val grouped = filteredDeliveries.groupBy { it.customerId }.values.toList()
                if (grouped.isEmpty()) {
                    item { EmptyStateCard(Icons.Rounded.WaterDrop, strings.noDeliveriesMsg) }
                } else {
                    items(grouped, key = { it.first().customerId }) { list ->
                        val name = list.first().customerName
                        val sumLitres = list.sumOf { it.quantityLitres }
                        val sumMorning = list.filter { it.deliveryShift == DeliveryShift.MORNING }.sumOf { it.quantityLitres }
                        val sumEvening = list.filter { it.deliveryShift == DeliveryShift.EVENING }.sumOf { it.quantityLitres }
                        val sumAmount = list.sumOf { it.totalAmount }

                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        DairyFormat.formatMoney(sumAmount, strings.currencySymbol),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${strings.totalDelivered}: ${DairyFormat.formatLitres(sumLitres, strings.litresShort)}", style = MaterialTheme.typography.bodySmall)
                                    Text("${strings.morningShift}: ${DairyFormat.formatLitres(sumMorning, strings.litresShort)} | ${strings.eveningShift}: ${DairyFormat.formatLitres(sumEvening, strings.litresShort)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { del ->
        ConfirmDestructiveDialog(
            title = strings.deleteDeliveryTitle,
            message = strings.deleteDeliveryMsg,
            confirmLabel = strings.delete,
            onConfirm = { onDeleteDelivery(del); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun DeliveryStatCol(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun DeliveryRowCard(
    delivery: MilkDelivery,
    canEdit: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("delivery_card_${delivery.id}")
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(delivery.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShiftBadge(delivery.deliveryShift)
                    MilkTypeBadge(delivery.milkKind)
                }
                Text(
                    delivery.deliveryDate,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (delivery.notes.isNotBlank()) {
                    Text(delivery.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(DairyFormat.formatLitres(delivery.quantityLitres, strings.litresShort), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold)
                Text(DairyFormat.formatMoney(delivery.totalAmount, strings.currencySymbol), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.primary)
                if (canEdit || canDelete) {
                    Row {
                        if (canEdit) {
                            IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_delivery_${delivery.id}")) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                            }
                        }
                        if (canDelete) {
                            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_delivery_${delivery.id}")) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose)
                            }
                        }
                    }
                }
            }
        }
    }
}
