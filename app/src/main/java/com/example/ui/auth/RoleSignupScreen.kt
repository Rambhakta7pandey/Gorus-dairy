package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InvalidInviteException
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.PhoneNumberField
import com.example.ui.components.PhoneValidationResult
import com.example.ui.components.validateAndNormalizeE164Phone
import com.example.util.VoiceMicButton

@Composable
fun RoleSignupContent(
    initialPhone: String,
    initialDisplayName: String,
    prefillPhone: String = "",
    language: AppLanguage = AppLanguage.ENGLISH,
    onSubmitSignup: (
        businessName: String,
        fullName: String,
        phone: String,
        phoneVerified: Boolean,
        address: String,
        defaultPrice: Double,
        cowRate: Double,
        buffaloRate: Double,
        pureRate: Double,
        role: UserRole,
        inviteCode: String,
        onFinished: (Result<Unit>) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current

    var selectedRole by remember { mutableStateOf(UserRole.OWNER) }
    var fullName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    val resolvedInitialPhone = remember(initialPhone, prefillPhone) {
        initialPhone.ifBlank { prefillPhone }
    }
    var phone by remember(resolvedInitialPhone) { mutableStateOf(resolvedInitialPhone) }
    var businessName by remember { mutableStateOf("Gorus Farm") }
    var address by remember { mutableStateOf("") }
    var showOptionalRates by remember { mutableStateOf(false) }
    var defaultRateText by remember { mutableStateOf("110") }
    var cowRateText by remember { mutableStateOf("105") }
    var buffaloRateText by remember { mutableStateOf("125") }
    var pureRateText by remember { mutableStateOf("150") }
    var inviteCode by remember { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val phoneAlreadyAuthVerified = remember(initialPhone, phone) {
        initialPhone.isNotBlank() && phone.trim() == initialPhone.trim()
    }

    BackHandler(enabled = !isSubmitting) {
        onSignOut()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.signupTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = strings.chooseRoleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                RoleOptionCard(
                    role = UserRole.OWNER,
                    selected = selectedRole == UserRole.OWNER,
                    icon = Icons.Rounded.Storefront,
                    title = strings.roleOwner,
                    description = strings.roleOwnerDesc,
                    onClick = { selectedRole = UserRole.OWNER; errorMessage = null }
                )
                RoleOptionCard(
                    role = UserRole.STAFF,
                    selected = selectedRole == UserRole.STAFF,
                    icon = Icons.Rounded.LocalShipping,
                    title = strings.roleStaff,
                    description = strings.roleStaffDesc,
                    onClick = { selectedRole = UserRole.STAFF; errorMessage = null }
                )
                RoleOptionCard(
                    role = UserRole.CUSTOMER,
                    selected = selectedRole == UserRole.CUSTOMER,
                    icon = Icons.Rounded.Person,
                    title = strings.roleCustomer,
                    description = strings.roleCustomerDesc,
                    onClick = { selectedRole = UserRole.CUSTOMER; errorMessage = null }
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMessage = null },
                    label = { Text(strings.ownerName) },
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                    trailingIcon = {
                        VoiceMicButton(
                            language = language,
                            contentDescription = strings.ownerName,
                            testTag = "signup_name_voice",
                            onResult = { fullName = it; errorMessage = null },
                            onError = { errorMessage = it }
                        )
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_name_input")
                )

                PhoneNumberField(
                    value = phone,
                    onValueChange = { phone = it; errorMessage = null },
                    label = strings.phoneNumber,
                    enabled = !isSubmitting,
                    testTag = "signup_phone_input"
                )

                if (selectedRole == UserRole.OWNER) {
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it; errorMessage = null },
                        label = { Text(strings.businessName) },
                        trailingIcon = {
                            VoiceMicButton(
                                language = language,
                                contentDescription = strings.businessName,
                                testTag = "signup_business_voice",
                                onResult = { businessName = it; errorMessage = null },
                                onError = { errorMessage = it }
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_business_input")
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(strings.address) },
                        trailingIcon = {
                            VoiceMicButton(
                                language = language,
                                contentDescription = strings.address,
                                testTag = "signup_address_voice",
                                onResult = { address = it },
                                onError = { errorMessage = it }
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showOptionalRates = !showOptionalRates }
                            .testTag("signup_optional_rates_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.optionalRatesTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (showOptionalRates) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = strings.optionalRatesTitle
                            )
                        }
                    }

                    AnimatedVisibility(visible = showOptionalRates) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = cowRateText,
                                    onValueChange = { cowRateText = it; errorMessage = null },
                                    label = { Text(strings.cowRateLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("signup_cow_rate_input")
                                )
                                OutlinedTextField(
                                    value = buffaloRateText,
                                    onValueChange = { buffaloRateText = it; errorMessage = null },
                                    label = { Text(strings.buffaloRateLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("signup_buffalo_rate_input")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = pureRateText,
                                    onValueChange = { pureRateText = it; errorMessage = null },
                                    label = { Text(strings.pureRateLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("signup_pure_rate_input")
                                )
                                OutlinedTextField(
                                    value = defaultRateText,
                                    onValueChange = { defaultRateText = it; errorMessage = null },
                                    label = { Text(strings.defaultMilkRate, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("signup_rate_input")
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = {
                            inviteCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }
                            errorMessage = null
                        },
                        label = { Text(strings.inviteCodeLabel) },
                        supportingText = { Text(strings.inviteCodeHint) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_invite_code_input")
                    )
                }

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (fullName.trim().isEmpty()) {
                            errorMessage = strings.errRequiredField
                            return@Button
                        }
                        val validPhone = when (val phoneRes = validateAndNormalizeE164Phone(phone)) {
                            is PhoneValidationResult.Valid -> phoneRes.e164Phone
                            PhoneValidationResult.TooLong -> {
                                errorMessage = strings.errPhoneTooLong
                                return@Button
                            }
                            PhoneValidationResult.EmptyOrTooShort -> {
                                errorMessage = strings.invalidPhoneE164
                                return@Button
                            }
                        }
                        if (selectedRole == UserRole.OWNER && businessName.trim().isEmpty()) {
                            errorMessage = strings.errRequiredField
                            return@Button
                        }

                        // Rates are optional on signup and gracefully fall back to farm defaults
                        val defRate = defaultRateText.toDoubleOrNull()?.takeIf { it > 0.0 && it <= 10000.0 } ?: 110.0
                        val cRate = cowRateText.toDoubleOrNull()?.takeIf { it > 0.0 && it <= 10000.0 } ?: 105.0
                        val bRate = buffaloRateText.toDoubleOrNull()?.takeIf { it > 0.0 && it <= 10000.0 } ?: 125.0
                        val pRate = pureRateText.toDoubleOrNull()?.takeIf { it > 0.0 && it <= 10000.0 } ?: 150.0

                        errorMessage = null
                        isSubmitting = true
                        onSubmitSignup(
                            businessName.ifBlank { "Gorus Farm" },
                            fullName.trim(),
                            validPhone,
                            phoneAlreadyAuthVerified,
                            address.trim(),
                            defRate,
                            cRate,
                            bRate,
                            pRate,
                            selectedRole,
                            inviteCode.trim()
                        ) { result ->
                            isSubmitting = false
                            result.onFailure { err ->
                                errorMessage = if (err is InvalidInviteException) {
                                    strings.invalidInviteCode
                                } else {
                                    err.localizedMessage ?: "Signup failed"
                                }
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("complete_signup_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = strings.completeSignup,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    role: UserRole,
    selected: Boolean,
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("signup_role_${role.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }
    }
}
