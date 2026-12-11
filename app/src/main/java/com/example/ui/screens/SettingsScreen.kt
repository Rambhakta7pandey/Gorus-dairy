package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.AppThemePreset
import com.example.model.StaffPermissions
import com.example.model.UserRole
import com.example.ui.auth.SmsUserConsentEffect
import com.example.ui.auth.completeMfaPhoneEnrollment
import com.example.ui.auth.composeAutofill
import com.example.ui.auth.findActivity
import com.example.ui.auth.startMfaPhoneEnrollment
import com.example.ui.auth.unenrollMfaFactor
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.PhoneNumberField
import com.example.ui.components.PhoneValidationResult
import com.example.ui.components.validateAndNormalizeE164Phone
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.VoiceMicButton
import com.example.viewmodel.DairyAppState
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneMultiFactorInfo
import com.google.firebase.auth.auth

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Suppress("DEPRECATION")
@Composable
fun SettingsScreen(
    state: DairyAppState,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemePreset) -> Unit,
    onSaveProfile: (
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        defaultRate: Double,
        cowRate: Double,
        buffaloRate: Double,
        pureRate: Double
    ) -> Unit,
    onCreateInvite: (role: UserRole, linkedCustomerId: String, linkedCustomerName: String) -> Unit,
    onDeleteInvite: (code: String) -> Unit,
    onUpdateMemberPermissions: (memberUid: String, perms: StaffPermissions) -> Unit,
    onOpenUpgradeDialog: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val role = state.profile.userRole
    val isOwner = role == UserRole.OWNER

    var businessName by remember(state.profile.businessName) { mutableStateOf(state.profile.businessName) }
    var ownerName by remember(state.profile.ownerName) { mutableStateOf(state.profile.ownerName) }
    var phone by remember(state.profile.phone) { mutableStateOf(state.profile.phone) }
    var address by remember(state.profile.address) { mutableStateOf(state.profile.address) }
    var rateText by remember(state.profile.defaultPricePerLitre) { mutableStateOf(state.profile.defaultPricePerLitre.toString()) }
    var cowRateText by remember(state.profile.cowRatePerLitre) { mutableStateOf(state.profile.cowRatePerLitre.toString()) }
    var buffaloRateText by remember(state.profile.buffaloRatePerLitre) { mutableStateOf(state.profile.buffaloRatePerLitre.toString()) }
    var pureRateText by remember(state.profile.pureRatePerLitre) { mutableStateOf(state.profile.pureRatePerLitre.toString()) }
    var rateErr by remember { mutableStateOf<String?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showCustomerInvitePicker by remember { mutableStateOf(false) }

    var mfaRefreshTick by remember { mutableIntStateOf(0) }
    var showEnrollMfaDialog by remember { mutableStateOf(false) }
    var enrollPhoneInput by remember { mutableStateOf(Firebase.auth.currentUser?.phoneNumber.orEmpty()) }
    var enrollVerId by remember { mutableStateOf<String?>(null) }
    var enrollOtp by remember { mutableStateOf("") }
    var enrollLoading by remember { mutableStateOf(false) }
    var enrollError by remember { mutableStateOf<String?>(null) }

    val currentUser = Firebase.auth.currentUser
    val userEmail = currentUser?.email.orEmpty()
    val userPhone = currentUser?.phoneNumber.orEmpty()
    val enrolledFactors = remember(mfaRefreshTick, currentUser?.uid) {
        Firebase.auth.currentUser?.multiFactor?.enrolledFactors.orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Language & Theme Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.languageSetting, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = state.language == AppLanguage.ENGLISH,
                            onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                            label = { Text(strings.englishLabel) },
                            modifier = Modifier.testTag("settings_lang_en")
                        )
                        FilterChip(
                            selected = state.language == AppLanguage.NEPALI,
                            onClick = { onLanguageChange(AppLanguage.NEPALI) },
                            label = { Text(strings.nepaliLabel) },
                            modifier = Modifier.testTag("settings_lang_ne")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.themeSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppThemePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = state.themePreset == preset,
                                onClick = { onThemeChange(preset) },
                                label = { Text(strings.themeLabel(preset)) },
                                modifier = Modifier.testTag("settings_theme_${preset.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Subscription Card (Owner)
        if (isOwner && state.subscription != null) {
            item {
                SubscriptionPlanCard(state = state, onOpenUpgrade = onOpenUpgradeDialog)
            }
        }

        // Developer Super Admin Console shortcut
        if (state.isDeveloperAdmin) {
            item {
                Button(
                    onClick = onOpenAdminConsole,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_open_admin_button")
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.adminConsoleTitle, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Team & Customer Invite Management + Granular Staff Permissions (Owner)
        if (isOwner) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.teamInvitesSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onCreateInvite(UserRole.STAFF, "", "") },
                                modifier = Modifier.weight(1f).testTag("create_staff_invite_button")
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.createStaffInvite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (state.customers.isEmpty()) onCreateInvite(UserRole.CUSTOMER, "", "")
                                    else showCustomerInvitePicker = true
                                },
                                modifier = Modifier.weight(1f).testTag("create_customer_invite_button")
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.createCustomerInvite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (state.invites.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            state.invites.forEach { invite ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(invite.code, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(
                                                "${strings.roleLabel(invite.targetRole)}${if (invite.linkedCustomerName.isNotBlank()) " • ${invite.linkedCustomerName}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { clipboard.setText(AnnotatedString(invite.code)); onFeedbackMessage(strings.codeCopied) }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyCode)
                                            }
                                            IconButton(onClick = { onDeleteInvite(invite.code) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                StaffPermissionsCard(members = state.members, onUpdatePermissions = onUpdateMemberPermissions)
            }
        }

        // Dairy Profile Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.dairyProfileSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    if (isOwner) {
                        OutlinedTextField(
                            value = businessName,
                            onValueChange = { businessName = it },
                            label = { Text(strings.businessName) },
                            trailingIcon = { VoiceMicButton(state.language, strings.businessName, "settings_biz_voice", { businessName = it }) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_business_name")
                        )
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text(strings.ownerName) },
                            trailingIcon = { VoiceMicButton(state.language, strings.ownerName, "settings_owner_voice", { ownerName = it }) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PhoneNumberField(value = phone, onValueChange = { phone = it }, label = strings.phoneNumber, testTag = "settings_phone_input")
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(strings.address) },
                            trailingIcon = { VoiceMicButton(state.language, strings.address, "settings_addr_voice", { address = it }) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = rateText,
                                onValueChange = { rateText = it; rateErr = null },
                                label = { Text(strings.defaultMilkRate, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                isError = rateErr != null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("settings_default_rate")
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
                        Button(
                            onClick = {
                                val rate = rateText.toDoubleOrNull()
                                if (rate == null || rate <= 0.0 || rate > 10000.0) {
                                    rateErr = strings.errInvalidNumber
                                } else {
                                    onSaveProfile(
                                        businessName.ifBlank { "Gorus" },
                                        ownerName.ifBlank { "Dairy Manager" },
                                        phone,
                                        address,
                                        rate,
                                        cowRateText.toDoubleOrNull()?.takeIf { it > 0 } ?: state.profile.cowRatePerLitre,
                                        buffaloRateText.toDoubleOrNull()?.takeIf { it > 0 } ?: state.profile.buffaloRatePerLitre,
                                        pureRateText.toDoubleOrNull()?.takeIf { it > 0 } ?: state.profile.pureRatePerLitre
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_settings_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.save)
                        }
                    } else {
                        Text("${strings.businessName}: ${state.workspaceProfile.businessName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${strings.ownerName}: ${state.profile.ownerName}", style = MaterialTheme.typography.bodyMedium)
                        Text("${strings.phoneNumber}: ${state.profile.phone}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Account Info & 2FA
        item {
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
                        Text(strings.mfaSettingsSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (userEmail.isNotBlank()) Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (userPhone.isNotBlank()) Text(userPhone, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)

                    enrolledFactors.forEach { factor ->
                        val phoneLabel = (factor as? PhoneMultiFactorInfo)?.phoneNumber ?: factor.displayName ?: "Phone 2FA"
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(phoneLabel, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = {
                                unenrollMfaFactor(factor.uid, scope, { mfaRefreshTick++; onFeedbackMessage(strings.mfaRemoveSuccess) }, { onFeedbackMessage(it) })
                            }) { Text(strings.removeMfaButton, color = ExpenseRose) }
                        }
                    }
                    OutlinedButton(
                        onClick = { enrollVerId = null; enrollOtp = ""; enrollError = null; showEnrollMfaDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("enroll_mfa_button")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.enrollMfaButton)
                    }
                }
            }
        }

        // Prominent Logout directly below Settings
        item {
            Button(
                onClick = { showSignOutConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = ExpenseRose),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCustomerInvitePicker) {
        AlertDialog(
            onDismissRequest = { showCustomerInvitePicker = false },
            title = { Text(strings.createCustomerInvite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable { showCustomerInvitePicker = false; onCreateInvite(UserRole.CUSTOMER, "", "") }
                    ) { Text(strings.filterAll, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp)) }
                    state.customers.take(8).forEach { cust ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { showCustomerInvitePicker = false; onCreateInvite(UserRole.CUSTOMER, cust.id, cust.name) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(cust.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(cust.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCustomerInvitePicker = false }) { Text(strings.cancel) } }
        )
    }

    if (showEnrollMfaDialog) {
        SmsUserConsentEffect(enabled = enrollVerId != null && !enrollLoading, restartKey = enrollVerId, onOtpExtracted = { enrollOtp = it; enrollError = null })
        AlertDialog(
            onDismissRequest = { if (!enrollLoading) showEnrollMfaDialog = false },
            title = { Text(strings.enrollMfaButton, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (enrollVerId == null) {
                        PhoneNumberField(value = enrollPhoneInput, onValueChange = { enrollPhoneInput = it; enrollError = null }, label = strings.phoneNumber, enabled = !enrollLoading)
                    } else {
                        Text("${strings.otpSentHint} ${enrollPhoneInput.trim()}", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = enrollOtp,
                            onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) enrollOtp = it },
                            label = { Text(strings.enterOtpCode) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().composeAutofill(listOf(AutofillType.SmsOtpCode)) { f ->
                                val d = f.filter { ch -> ch.isDigit() }.take(6)
                                if (d.isNotEmpty()) { enrollOtp = d; enrollError = null }
                            }
                        )
                    }
                    if (enrollError != null) Text(enrollError.orEmpty(), color = ExpenseRose, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(enabled = !enrollLoading, onClick = {
                    val activeVerId = enrollVerId
                    if (activeVerId == null) {
                        when (val checked = validateAndNormalizeE164Phone(enrollPhoneInput)) {
                            PhoneValidationResult.EmptyOrTooShort -> enrollError = strings.invalidPhoneE164
                            PhoneValidationResult.TooLong -> enrollError = strings.errPhoneTooLong
                            is PhoneValidationResult.Valid -> {
                                val cleanPhone = checked.e164Phone
                                enrollPhoneInput = cleanPhone
                                if (activity == null) enrollError = "Activity unavailable"
                                else {
                                    enrollLoading = true; enrollError = null
                                    startMfaPhoneEnrollment(activity, cleanPhone, scope, { enrollLoading = false; enrollVerId = it }, { enrollOtp = it }, { enrollLoading = false; enrollError = it.localized(strings) })
                                }
                            }
                        }
                    } else {
                        if (enrollOtp.trim().length < 6) enrollError = strings.invalidOtpCode
                        else {
                            enrollLoading = true; enrollError = null
                            completeMfaPhoneEnrollment(activeVerId, enrollOtp, "Phone 2FA", scope, {
                                enrollLoading = false; showEnrollMfaDialog = false; mfaRefreshTick++; onFeedbackMessage(strings.mfaEnrollSuccess)
                            }, { enrollLoading = false; enrollError = it.localized(strings) })
                        }
                    }
                }) {
                    if (enrollLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(if (enrollVerId == null) strings.sendOtp else strings.verifyOtp)
                }
            },
            dismissButton = { TextButton(enabled = !enrollLoading, onClick = { showEnrollMfaDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showSignOutConfirm) {
        ConfirmDestructiveDialog(
            title = strings.signOutConfirmTitle,
            message = strings.signOutConfirmMsg,
            confirmLabel = strings.signOut,
            onConfirm = { showSignOutConfirm = false; onSignOut() },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}
