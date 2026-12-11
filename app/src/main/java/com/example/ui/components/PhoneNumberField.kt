package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.auth.composeAutofill
import com.example.ui.theme.JetBrainsMonoFamily

data class CountryDialCode(
    val isoCode: String,
    val dialCode: String,
    val name: String,
    val flag: String,
    val minNationalDigits: Int = 7,
    val maxNationalDigits: Int = 10
) {
    val dialDigits: String get() = dialCode.filter { it.isDigit() }
    val effectiveMaxNationalDigits: Int
        get() = minOf(maxNationalDigits, (15 - dialDigits.length).coerceAtLeast(1))
}

val SUPPORTED_COUNTRY_CODES = listOf(
    CountryDialCode("NP", "+977", "Nepal", "🇳🇵", minNationalDigits = 7, maxNationalDigits = 10),
    CountryDialCode("IN", "+91", "India", "🇮🇳", minNationalDigits = 10, maxNationalDigits = 10),
    CountryDialCode("US", "+1", "United States", "🇺🇸", minNationalDigits = 10, maxNationalDigits = 10),
    CountryDialCode("CA", "+1", "Canada", "🇨🇦", minNationalDigits = 10, maxNationalDigits = 10),
    CountryDialCode("GB", "+44", "United Kingdom", "🇬🇧", minNationalDigits = 9, maxNationalDigits = 10),
    CountryDialCode("AU", "+61", "Australia", "🇦🇺", minNationalDigits = 9, maxNationalDigits = 9),
    CountryDialCode("AE", "+971", "UAE", "🇦🇪", minNationalDigits = 8, maxNationalDigits = 9),
    CountryDialCode("QA", "+974", "Qatar", "🇶🇦", minNationalDigits = 8, maxNationalDigits = 8),
    CountryDialCode("SA", "+966", "Saudi Arabia", "🇸🇦", minNationalDigits = 9, maxNationalDigits = 9),
    CountryDialCode("MY", "+60", "Malaysia", "🇲🇾", minNationalDigits = 9, maxNationalDigits = 10),
    CountryDialCode("JP", "+81", "Japan", "🇯🇵", minNationalDigits = 9, maxNationalDigits = 11),
    CountryDialCode("KR", "+82", "South Korea", "🇰🇷", minNationalDigits = 9, maxNationalDigits = 11),
    CountryDialCode("SG", "+65", "Singapore", "🇸🇬", minNationalDigits = 8, maxNationalDigits = 8),
    CountryDialCode("BD", "+880", "Bangladesh", "🇧🇩", minNationalDigits = 10, maxNationalDigits = 10),
    CountryDialCode("BT", "+975", "Bhutan", "🇧🇹", minNationalDigits = 8, maxNationalDigits = 8),
    CountryDialCode("DE", "+49", "Germany", "🇩🇪", minNationalDigits = 7, maxNationalDigits = 12),
    CountryDialCode("CN", "+86", "China", "🇨🇳", minNationalDigits = 11, maxNationalDigits = 11)
)

private val COUNTRIES_BY_LONGEST_DIAL = SUPPORTED_COUNTRY_CODES.sortedByDescending { it.dialCode.length }

fun defaultNepalCountry(): CountryDialCode = SUPPORTED_COUNTRY_CODES.first()

sealed interface PhoneValidationResult {
    data class Valid(val e164Phone: String) : PhoneValidationResult
    data object EmptyOrTooShort : PhoneValidationResult
    data object TooLong : PhoneValidationResult
}

private fun Char.toAsciiDigitOrNull(): Char? {
    if (this in '0'..'9') return this
    val numeric = Character.digit(this, 10)
    return if (numeric in 0..9) ('0' + numeric) else null
}

private fun extractAsciiDigits(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        ch.toAsciiDigitOrNull()?.let { append(it) }
    }
}

private fun cleanRawPhoneInput(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    val hasPlus = trimmed.startsWith("+")
    val digitsOnly = extractAsciiDigits(trimmed)
    return when {
        hasPlus -> "+$digitsOnly"
        digitsOnly.startsWith("00") && digitsOnly.length > 2 -> "+" + digitsOnly.drop(2)
        else -> digitsOnly
    }
}

private fun normalizeLocalDigitsForCountry(
    country: CountryDialCode,
    digits: String,
    stripTrunkZeroAlways: Boolean
): String {
    var local = extractAsciiDigits(digits)
    val maxCap = country.effectiveMaxNationalDigits
    // Strip trunk '0' when user pasted full domestic number (e.g. 09841234567 -> 9841234567)
    if (local.startsWith("0") && (stripTrunkZeroAlways || local.length > maxCap)) {
        val dropped = local.drop(1)
        if (dropped.isNotEmpty()) {
            local = dropped
        }
    }
    return local.take(maxCap)
}

fun splitE164Phone(rawPhone: String, fallback: CountryDialCode): Pair<CountryDialCode, String> {
    val compact = cleanRawPhoneInput(rawPhone)
    if (compact.isEmpty()) return fallback to ""

    if (compact.startsWith("+")) {
        val matched = COUNTRIES_BY_LONGEST_DIAL.firstOrNull { compact.startsWith(it.dialCode) }
        if (matched != null) {
            val rawLocal = compact.removePrefix(matched.dialCode).filter { it.isDigit() }
            val normalizedLocal = normalizeLocalDigitsForCountry(
                country = matched,
                digits = rawLocal,
                stripTrunkZeroAlways = rawLocal.startsWith("0") && rawLocal.drop(1).length >= matched.minNationalDigits
            )
            return matched to normalizedLocal
        }
    }

    val digits = compact.filter { it.isDigit() }
    val digitsWithoutTrunk = if (!compact.startsWith("+") && digits.startsWith("0") && digits.length > fallback.effectiveMaxNationalDigits) {
        digits.drop(1)
    } else {
        digits
    }
    // Handle pasted international number missing '+' (e.g., 9779841234567 or 09779841234567)
    if (digitsWithoutTrunk.length > fallback.effectiveMaxNationalDigits) {
        if (digitsWithoutTrunk.startsWith(fallback.dialDigits)) {
            val remainder = digitsWithoutTrunk.removePrefix(fallback.dialDigits)
            if (remainder.length >= fallback.minNationalDigits) {
                return fallback to normalizeLocalDigitsForCountry(fallback, remainder, stripTrunkZeroAlways = true)
            }
        }
        val otherCountry = COUNTRIES_BY_LONGEST_DIAL.firstOrNull { country ->
            val dial = country.dialDigits
            if (!digitsWithoutTrunk.startsWith(dial)) return@firstOrNull false
            val remLen = digitsWithoutTrunk.length - dial.length
            remLen in country.minNationalDigits..country.effectiveMaxNationalDigits
        }
        if (otherCountry != null) {
            val remainder = digitsWithoutTrunk.removePrefix(otherCountry.dialDigits)
            return otherCountry to normalizeLocalDigitsForCountry(otherCountry, remainder, stripTrunkZeroAlways = true)
        }
    }

    return fallback to normalizeLocalDigitsForCountry(fallback, digits, stripTrunkZeroAlways = false)
}

fun formatE164Phone(country: CountryDialCode, localDigits: String): String {
    val cleanDigits = normalizeLocalDigitsForCountry(
        country = country,
        digits = localDigits,
        stripTrunkZeroAlways = localDigits.startsWith("0") && localDigits.drop(1).length >= country.minNationalDigits
    )
    if (cleanDigits.isEmpty()) return ""
    return "${country.dialCode}$cleanDigits"
}

fun validateAndNormalizeE164Phone(
    rawPhone: String,
    fallback: CountryDialCode = defaultNepalCountry()
): PhoneValidationResult {
    val compact = cleanRawPhoneInput(rawPhone)
    val allDigits = extractAsciiDigits(compact)
    if (allDigits.isEmpty()) return PhoneValidationResult.EmptyOrTooShort

    if (compact.startsWith("+") && COUNTRIES_BY_LONGEST_DIAL.none { compact.startsWith(it.dialCode) }) {
        return when {
            allDigits.length > 15 -> PhoneValidationResult.TooLong
            allDigits.length < 8 -> PhoneValidationResult.EmptyOrTooShort
            else -> PhoneValidationResult.Valid("+$allDigits")
        }
    }

    val (country, parsedLocalDigits) = splitE164Phone(compact, fallback)
    val localDigits = if (parsedLocalDigits.startsWith("0") && parsedLocalDigits.drop(1).length >= country.minNationalDigits) {
        parsedLocalDigits.drop(1)
    } else {
        parsedLocalDigits
    }
    if (localDigits.isEmpty()) return PhoneValidationResult.EmptyOrTooShort

    // Check raw overflow if user supplied an explicit +number that still exceeded limits
    if (compact.startsWith("+")) {
        val rawAfterDial = extractAsciiDigits(compact.removePrefix(country.dialCode))
        val normalizedCandidate = if (rawAfterDial.startsWith("0") && rawAfterDial.drop(1).length >= country.minNationalDigits) {
            rawAfterDial.drop(1)
        } else {
            rawAfterDial
        }
        val totalDigits = country.dialDigits.length + normalizedCandidate.length
        if (totalDigits > 15 || normalizedCandidate.length > country.maxNationalDigits) {
            return PhoneValidationResult.TooLong
        }
    }

    val totalE164Digits = country.dialDigits.length + localDigits.length
    if (totalE164Digits > 15 || localDigits.length > country.maxNationalDigits) {
        return PhoneValidationResult.TooLong
    }
    if (totalE164Digits < 8 || localDigits.length < country.minNationalDigits) {
        return PhoneValidationResult.EmptyOrTooShort
    }

    return PhoneValidationResult.Valid("${country.dialCode}$localDigits")
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PhoneNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "9800000000",
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    testTag: String = "phone_number_input"
) {
    val defaultCountry = remember { defaultNepalCountry() }

    var selectedCountry by remember {
        mutableStateOf(splitE164Phone(value, defaultCountry).first)
    }
    var localDigits by remember {
        mutableStateOf(splitE164Phone(value, defaultCountry).second)
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val applyIncomingRaw: (String) -> Unit = { raw ->
        val (parsedCountry, parsedLocal) = splitE164Phone(raw, selectedCountry)
        selectedCountry = parsedCountry
        localDigits = parsedLocal
        onValueChange(formatE164Phone(parsedCountry, parsedLocal))
    }

    LaunchedEffect(value) {
        val currentCombined = formatE164Phone(selectedCountry, localDigits)
        if (value.isBlank() && localDigits.isNotEmpty()) {
            localDigits = ""
        } else if (value.isNotBlank() && value != currentCombined) {
            val (parsedCountry, parsedLocal) = splitE164Phone(value, selectedCountry)
            selectedCountry = parsedCountry
            localDigits = parsedLocal
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val effectiveWidth = maxWidth / fontScale
        val isStacked = effectiveWidth < 285.dp
        val isCompact = effectiveWidth < 340.dp
        val digitFontSize = when {
            isStacked -> 15.5.sp
            isCompact -> 14.5.sp
            effectiveWidth < 390.dp -> 15.5.sp
            else -> 16.5.sp
        }
        val dialFontSize = if (isCompact && !isStacked) 13.sp else 14.sp
        val pillHorizontalPadding = if (isCompact && !isStacked) 8.dp else 11.dp

        @Composable
        fun CountryPickerButton(fullWidth: Boolean) {
            Box(modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier.padding(top = 6.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                    ),
                    modifier = (if (fullWidth) Modifier.fillMaxWidth() else Modifier)
                        .defaultMinSize(minHeight = if (fullWidth) 48.dp else 56.dp)
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = enabled) { dropdownExpanded = true }
                        .testTag("${testTag}_country_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = pillHorizontalPadding,
                            vertical = if (fullWidth) 10.dp else 14.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 5.dp)
                    ) {
                        Text(
                            text = selectedCountry.flag,
                            style = if (isCompact && !isStacked) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium
                        )
                        if (fullWidth) {
                            Text(
                                text = selectedCountry.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        Text(
                            text = selectedCountry.dialCode,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = dialFontSize
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = selectedCountry.name,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    SUPPORTED_COUNTRY_CODES.forEach { country ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(country.flag)
                                    Text(
                                        country.name,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        country.dialCode,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                selectedCountry = country
                                onValueChange(formatE164Phone(country, localDigits))
                            }
                        )
                    }
                }
            }
        }

        @Composable
        fun DigitsInputField(fieldModifier: Modifier) {
            OutlinedTextField(
                value = localDigits,
                onValueChange = applyIncomingRaw,
                label = { Text(label, maxLines = 1) },
                placeholder = {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = digitFontSize
                        ),
                        maxLines = 1
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = digitFontSize,
                    fontWeight = FontWeight.SemiBold
                ),
                enabled = enabled,
                isError = isError,
                trailingIcon = trailingIcon,
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                modifier = fieldModifier
                    .heightIn(min = 56.dp)
                    .composeAutofill(
                        autofillTypes = listOf(AutofillType.PhoneNumberNational, AutofillType.PhoneNumber),
                        onFill = applyIncomingRaw
                    )
                    .testTag(testTag)
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isStacked) {
                CountryPickerButton(fullWidth = true)
                DigitsInputField(Modifier.fillMaxWidth())
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CountryPickerButton(fullWidth = false)
                    DigitsInputField(Modifier.weight(1f))
                }
            }

            if (supportingText != null) {
                Box(modifier = Modifier.padding(start = 6.dp)) {
                    supportingText()
                }
            }
        }
    }
}
