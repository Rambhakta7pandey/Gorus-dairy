package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.StaffPermissions
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.model.WorkspaceMember
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.viewmodel.DairyAppState

@Composable
fun StaffPermissionsCard(
    members: List<WorkspaceMember>,
    onUpdatePermissions: (memberUid: String, perms: StaffPermissions) -> Unit
) {
    val strings = LocalStrings.current
    val staffMembers = members.filter { it.role == UserRole.STAFF.name }
    if (staffMembers.isEmpty()) return

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.staffPermissionsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            staffMembers.forEach { member ->
                val perms = member.toPermissions()
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(member.displayName.ifBlank { "Staff" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PermissionToggleRow(strings.permCustomers, perms.canManageCustomers) {
                            onUpdatePermissions(member.memberUid, perms.copy(canManageCustomers = it))
                        }
                        PermissionToggleRow(strings.permDeliveries, perms.canLogDeliveries) {
                            onUpdatePermissions(member.memberUid, perms.copy(canLogDeliveries = it))
                        }
                        PermissionToggleRow(strings.permPayments, perms.canRecordPayments) {
                            onUpdatePermissions(member.memberUid, perms.copy(canRecordPayments = it))
                        }
                        PermissionToggleRow(strings.permProducts, perms.canManageProducts) {
                            onUpdatePermissions(member.memberUid, perms.copy(canManageProducts = it))
                        }
                        PermissionToggleRow(strings.permFinance, perms.canViewFinance) {
                            onUpdatePermissions(member.memberUid, perms.copy(canViewFinance = it))
                        }
                        PermissionToggleRow(strings.permReports, perms.canViewReports) {
                            onUpdatePermissions(member.memberUid, perms.copy(canViewReports = it))
                        }
                        PermissionToggleRow(strings.permChat, perms.canChatCustomers) {
                            onUpdatePermissions(member.memberUid, perms.copy(canChatCustomers = it))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SubscriptionPlanCard(
    state: DairyAppState,
    onOpenUpgrade: () -> Unit
) {
    val strings = LocalStrings.current
    val sub = state.subscription ?: return
    val isActive = sub.isPremiumActive()
    val statusText = when {
        sub.subStatus == SubscriptionStatus.TRIAL && isActive -> "${strings.trialActiveLabel} (${sub.daysRemaining()}d)"
        sub.subStatus == SubscriptionStatus.ACTIVE && isActive -> "${strings.paidActiveLabel} (${sub.daysRemaining()}d)"
        else -> strings.subscriptionExpiredMsg
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.subscriptionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleSmall,
                color = if (isActive) IncomeEmerald else ExpenseRose,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${strings.defaultPriceLabel}: ${DairyFormat.formatMoney(state.effectiveMonthlyPriceNpr, strings.currencySymbol)}/mo",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
            )
            if (state.mySubscriptionPayments.isNotEmpty()) {
                val latest = state.mySubscriptionPayments.first()
                Text(
                    text = "${latest.months}M • ${latest.paymentStatus.name} • ${latest.reference}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onOpenUpgrade, modifier = Modifier.fillMaxWidth()) {
                Text(strings.upgradeNow)
            }
        }
    }
}
