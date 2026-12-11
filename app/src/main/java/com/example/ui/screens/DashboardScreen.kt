package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.FinanceType
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MilkTypeBadge
import com.example.ui.components.NagarikServiceTile
import com.example.ui.components.WeeklyMilkChart
import com.example.ui.theme.EveningIndigo
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MilkSky
import com.example.ui.theme.MorningAmber
import com.example.util.DairyFormat
import com.example.util.NepaliPatro
import com.example.viewmodel.DairyActivity
import com.example.viewmodel.DairyAppState
import kotlinx.coroutines.delay

private data class ServiceTileSpec(
    val icon: ImageVector,
    val label: String,
    val color: Color,
    val badge: String? = null,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun DashboardScreen(
    state: DairyAppState,
    cartCount: Int = 0,
    onQuickAddDelivery: () -> Unit,
    onQuickRecordPayment: () -> Unit,
    onCustomerPayBill: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateDeliveries: () -> Unit,
    onNavigatePayments: () -> Unit,
    onNavigateFinance: () -> Unit,
    onNavigateStore: () -> Unit,
    onNavigateChat: () -> Unit,
    onNavigatePatro: () -> Unit,
    onNavigateReports: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onOpenUpgrade: () -> Unit
) {
    val strings = LocalStrings.current
    val role = state.profile.userRole
    val isOwner = role == UserRole.OWNER
    val isCustomer = role == UserRole.CUSTOMER
    val canMutateOperations = role == UserRole.OWNER || role == UserRole.STAFF
    val isNe = state.language == AppLanguage.NEPALI
    val todayBs = remember { NepaliPatro.todayBs() }
    var liveTime by remember { mutableStateOf(NepaliPatro.formattedLiveTime()) }

    LaunchedEffect(Unit) {
        while (true) {
            liveTime = NepaliPatro.formattedLiveTime()
            delay(1000L)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val serviceTiles = remember(strings, role, state.permissions, state.isDeveloperAdmin, cartCount, primaryColor) {
        val list = mutableListOf<ServiceTileSpec>()
        list += ServiceTileSpec(Icons.Rounded.CalendarMonth, strings.navPatro, primaryColor, null, "tile_patro", onNavigatePatro)
        list += ServiceTileSpec(Icons.Rounded.WaterDrop, strings.navDeliveries, MilkSky, null, "tile_deliveries", onNavigateDeliveries)
        if (canMutateOperations) {
            list += ServiceTileSpec(Icons.Rounded.Groups, strings.navCustomers, EveningIndigo, null, "tile_customers", onNavigateCustomers)
        }
        list += ServiceTileSpec(Icons.Rounded.Payments, if (isCustomer) strings.payMilkBill else strings.navPayments, IncomeEmerald, null, "tile_payments", onNavigatePayments)
        list += ServiceTileSpec(Icons.Rounded.ShoppingBag, strings.navStore, MorningAmber, cartCount.takeIf { it > 0 }?.toString(), "tile_store", onNavigateStore)
        if (!isCustomer || state.workspaceProfile.userId.isNotBlank()) {
            list += ServiceTileSpec(Icons.AutoMirrored.Rounded.Chat, strings.navChat, Color(0xFF0284C7), null, "tile_chat", onNavigateChat)
        }
        if (isCustomer || state.permissions.canViewFinance || isOwner) {
            list += ServiceTileSpec(Icons.Rounded.AccountBalanceWallet, strings.navFinance, Color(0xFF7C3AED), null, "tile_finance", onNavigateFinance)
        }
        if (isOwner || state.permissions.canViewReports) {
            list += ServiceTileSpec(Icons.Rounded.Analytics, strings.navReports, Color(0xFF0D9488), null, "tile_reports", onNavigateReports)
        }
        list += ServiceTileSpec(Icons.Rounded.AutoAwesome, strings.voiceAiEntry, Color(0xFFDB2777), null, "tile_voice_ai", onOpenAiAssistant)
        if (state.isDeveloperAdmin) {
            list += ServiceTileSpec(Icons.Rounded.AdminPanelSettings, strings.navAdmin, ExpenseRose, null, "tile_admin", onNavigateAdmin)
        }
        list += ServiceTileSpec(Icons.Rounded.Settings, strings.navSettings, Color(0xFF475569), null, "tile_settings", onNavigateSettings)
        list
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clickable Compact Nepali Patro + Live Nepal Time Strip
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigatePatro)
                    .testTag("dashboard_patro_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = strings.navPatro, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(todayBs.format(isNe), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${NepaliPatro.bsToAdDateString(todayBs)} • ${NepaliPatro.tithiForAd(NepaliPatro.nepalCalendarNow(), isNe)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(
                                text = liveTime,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Trial / Subscription Alert for Owner when expired or expiring within 7 days
        val sub = state.subscription
        if (isOwner && sub != null && (!sub.isPremiumActive() || (sub.subStatus == SubscriptionStatus.TRIAL && sub.daysRemaining() <= 7))) {
            val expired = !sub.isPremiumActive()
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (expired) MaterialTheme.colorScheme.errorContainer else MorningAmber.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (expired) strings.subscriptionExpiredMsg
                            else "${strings.trialActiveLabel}: ${sub.daysRemaining()}d",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (expired) ExpenseRose else MorningAmber,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenUpgrade) {
                            Text(strings.upgradeNow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Hero Card (clean role-tailored metrics)
        item {
            val heroStart = MaterialTheme.colorScheme.primary
            val heroEnd = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(colors = listOf(heroStart, heroEnd)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.workspaceProfile.businessName.ifBlank { state.profile.businessName },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isCustomer) state.myCustomerRecord?.name ?: state.profile.ownerName
                                    else "${strings.dashboardGreeting} • ${state.profile.ownerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            if (isCustomer) {
                                state.myCustomerRecord?.let { cust ->
                                    Surface(shape = MaterialTheme.shapes.small, color = Color.White.copy(alpha = 0.16f)) {
                                        Text(
                                            text = "${strings.shiftPrefLabel(cust.shiftPreference)} • ${strings.milkTypeLabel(cust.milkPreference)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            } else {
                                Surface(shape = MaterialTheme.shapes.small, color = Color.White.copy(alpha = 0.16f)) {
                                    Text(
                                        text = "${state.todayDeliveriesCount} ${strings.deliveriesCompleted}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = if (isCustomer) strings.totalMilkDelivered else strings.todayTotalMilk,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = DairyFormat.formatLitres(state.todayTotalLitres, strings.litresShort),
                                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isCustomer) {
                                FilledTonalButton(onClick = onCustomerPayBill, modifier = Modifier.testTag("dashboard_pay_bill_button")) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.payMilkBill, maxLines = 1)
                                }
                            } else {
                                FilledTonalButton(onClick = onQuickAddDelivery, modifier = Modifier.testTag("quick_add_milk_button")) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.addMilkDelivery, maxLines = 1)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ShiftStatPill(
                                icon = Icons.Rounded.WbSunny,
                                label = strings.morningShift,
                                value = DairyFormat.formatLitres(state.todayMorningLitres, strings.litresShort),
                                accent = Color(0xFFFCD34D),
                                modifier = Modifier.weight(1f)
                            )
                            ShiftStatPill(
                                icon = Icons.Rounded.NightsStay,
                                label = strings.eveningShift,
                                value = DairyFormat.formatLitres(state.todayEveningLitres, strings.litresShort),
                                accent = Color(0xFFA5B4FC),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Nagarik App-style Services Grid (balanced 3-column rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.servicesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = onOpenAiAssistant,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("dashboard_ai_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.voiceAiEntry, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                serviceTiles.chunked(3).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { spec ->
                            NagarikServiceTile(
                                icon = spec.icon,
                                label = spec.label,
                                accentColor = spec.color,
                                badgeText = spec.badge,
                                onClick = spec.onClick,
                                testTag = spec.testTag,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Compact KPI Summary
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.totalOutstandingDue,
                        value = DairyFormat.formatMoney(state.totalOutstandingDue, strings.currencySymbol),
                        subtitle = "${strings.monthlyCollected}: ${DairyFormat.formatMoney(state.currentMonthCollectedAmount, strings.currencySymbol)}",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = if (state.totalOutstandingDue > 0) ExpenseRose else IncomeEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigatePayments
                    )
                    if (canMutateOperations) {
                        KpiMetricCard(
                            title = strings.activeCustomers,
                            value = state.activeCustomersCount.toString(),
                            subtitle = "${state.customers.size} ${strings.filterAll}",
                            icon = Icons.Rounded.Groups,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateCustomers
                        )
                    } else {
                        KpiMetricCard(
                            title = strings.monthlyMilkSales,
                            value = DairyFormat.formatMoney(state.currentMonthSalesAmount, strings.currencySymbol),
                            subtitle = strings.thisMonth,
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accentColor = MilkSky,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateDeliveries
                        )
                    }
                }
                if (isOwner) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard(
                            title = strings.monthlyMilkSales,
                            value = DairyFormat.formatMoney(state.currentMonthSalesAmount, strings.currencySymbol),
                            subtitle = strings.thisMonth,
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accentColor = MilkSky,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateDeliveries
                        )
                        val profit = state.monthlyNetProfit
                        KpiMetricCard(
                            title = strings.monthlyNetProfit,
                            value = DairyFormat.formatMoney(profit, strings.currencySymbol),
                            subtitle = "${strings.income}: ${DairyFormat.formatMoney(state.monthlyFinanceIncome, strings.currencySymbol)}",
                            icon = Icons.Rounded.ReceiptLong,
                            accentColor = if (profit >= 0) IncomeEmerald else ExpenseRose,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateFinance
                        )
                    }
                }
            }
        }

        // 7-Day Milk Chart
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.weeklyMilkTrend, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(10.dp))
                    WeeklyMilkChart(data = state.weeklyTrend)
                }
            }
        }

        // Recent Activity
        item {
            Text(strings.recentActivity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        if (state.recentActivities.isEmpty()) {
            item { EmptyStateCard(Icons.Rounded.WaterDrop, strings.noRecentActivity) }
        } else {
            items(state.recentActivities) { activity ->
                RecentActivityRow(activity = activity)
            }
        }
    }
}

@Composable
private fun ShiftStatPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = MaterialTheme.shapes.medium, color = Color.White.copy(alpha = 0.14f), modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RecentActivityRow(activity: DairyActivity) {
    val strings = LocalStrings.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val (icon, tint, title, subtitle, trailing) = when (activity) {
                is DairyActivity.DeliveryItem -> {
                    val d = activity.delivery
                    ActivityMeta(
                        icon = Icons.Rounded.WaterDrop,
                        tint = if (d.deliveryShift.name == "MORNING") MorningAmber else EveningIndigo,
                        title = d.customerName,
                        subtitle = "${d.deliveryDate} • ${strings.shiftLabel(d.deliveryShift)} • ${strings.milkTypeLabel(d.milkKind)}",
                        trailing = "${DairyFormat.formatLitres(d.quantityLitres, strings.litresShort)} (${DairyFormat.formatMoney(d.totalAmount, strings.currencySymbol)})"
                    )
                }
                is DairyActivity.PaymentItem -> {
                    val p = activity.payment
                    ActivityMeta(
                        icon = Icons.Rounded.Payments,
                        tint = IncomeEmerald,
                        title = p.customerName,
                        subtitle = "${p.paymentDate} • ${strings.methodLabel(p.paymentMethod)}",
                        trailing = "+${DairyFormat.formatMoney(p.amount, strings.currencySymbol)}"
                    )
                }
                is DairyActivity.FinanceItem -> {
                    val t = activity.transaction
                    val isInc = t.financeType == FinanceType.INCOME
                    ActivityMeta(
                        icon = Icons.Rounded.ReceiptLong,
                        tint = if (isInc) IncomeEmerald else ExpenseRose,
                        title = t.title,
                        subtitle = "${t.transactionDate} • ${strings.categoryLabel(t.financeCategory)}",
                        trailing = (if (isInc) "+" else "-") + DairyFormat.formatMoney(t.amount, strings.currencySymbol)
                    )
                }
            }

            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.SemiBold,
                color = tint
            )
        }
    }
}

private data class ActivityMeta(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val subtitle: String,
    val trailing: String
)
