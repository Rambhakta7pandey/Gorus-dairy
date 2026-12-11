package com.example.ui.auth

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SettingsDataStore
import com.example.i18n.LocalStrings
import com.example.ui.components.PhoneNumberField
import com.example.ui.components.PhoneValidationResult
import com.example.ui.components.validateAndNormalizeE164Phone
import com.example.ui.theme.JetBrainsMonoFamily
import com.google.firebase.auth.MultiFactorResolver
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.PhoneMultiFactorInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PhoneAuthContent(
    onAuthSuccess: () -> Unit,
    initialPhone: String = "",
    onPhoneChanged: (String) -> Unit = {},
    initialMfaResolver: MultiFactorResolver? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val settingsStore = remember(context) { SettingsDataStore(context.applicationContext) }
    val rateLimitState by settingsStore.otpRateLimitFlow.collectAsStateWithLifecycle(initialValue = OtpRateLimitState())

    var isLoading by remember { mutableStateOf(false) }
    var isAutoVerifying by remember { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var errorDetail by rememberSaveable { mutableStateOf<String?>(null) }
    var lastFailureKind by remember { mutableStateOf<AuthFailureKind?>(null) }

    // Phone OTP state saved cleanly across low-RAM activity restarts
    var phoneInput by rememberSaveable { mutableStateOf(initialPhone) }
    var hasPrefilledPhone by rememberSaveable { mutableStateOf(initialPhone.isNotBlank()) }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var lastAutoSubmittedOtp by rememberSaveable { mutableStateOf("") }

    // MFA 2FA challenge state
    var mfaResolver by remember(initialMfaResolver) { mutableStateOf(initialMfaResolver) }
    var mfaVerificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var mfaOtpCode by rememberSaveable { mutableStateOf("") }
    var lastAutoSubmittedMfaOtp by rememberSaveable { mutableStateOf("") }

    // Forgot / recovery dialog
    var showForgotDialog by remember { mutableStateOf(false) }

    val triggerPhoneHint = rememberPhoneNumberHintTrigger { pickedPhone ->
        val normalized = (validateAndNormalizeE164Phone(pickedPhone) as? PhoneValidationResult.Valid)?.e164Phone ?: pickedPhone
        phoneInput = normalized
        onPhoneChanged(normalized)
        errorMessage = null
        lastFailureKind = null
    }

    // Pre-fill last used phone number for fast return login (normalized to valid E.164)
    LaunchedEffect(rateLimitState.lastPhoneE164) {
        if (!hasPrefilledPhone && phoneInput.isBlank() && rateLimitState.lastPhoneE164.isNotBlank()) {
            val validPrefill = (validateAndNormalizeE164Phone(rateLimitState.lastPhoneE164) as? PhoneValidationResult.Valid)
            if (validPrefill != null) {
                phoneInput = validPrefill.e164Phone
                onPhoneChanged(validPrefill.e164Phone)
            }
            hasPrefilledPhone = true
        }
    }

    // Live 1s ticker only when a cooldown or lockout timer is actively counting down
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val normalizedCurrentPhone = (validateAndNormalizeE164Phone(phoneInput) as? PhoneValidationResult.Valid)?.e164Phone.orEmpty()
    val sendCooldownSeconds = OtpRateLimiter.effectiveSendCooldownSeconds(
        state = rateLimitState,
        candidatePhoneE164 = normalizedCurrentPhone,
        nowMs = nowMs
    )
    val verifyBlockedSeconds = OtpRateLimiter.verifyLockSeconds(rateLimitState, nowMs)
    val isVerifyLocked = verifyBlockedSeconds > 0L
    val requestsInWindow = OtpRateLimiter.activeRequestsInWindow(rateLimitState, nowMs)

    LaunchedEffect(rateLimitState.resendAvailableAtMs, rateLimitState.verifyBlockedUntilMs) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            val hasSendWait = OtpRateLimiter.sendCooldownSeconds(rateLimitState, current) > 0L
            val hasVerifyLock = OtpRateLimiter.verifyLockSeconds(rateLimitState, current) > 0L
            if (!hasSendWait && !hasVerifyLock) break
            delay(1000L)
        }
    }

    val triggerGoogleSignIn: () -> Unit = {
        errorMessage = null
        lastFailureKind = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onMfaRequired = { resolver ->
                isLoading = false
                mfaResolver = resolver
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    val handleAuthFailure: (AuthFailure, Boolean) -> Unit = { failure, isOtpVerify ->
        scope.launch {
            val currentNow = System.currentTimeMillis()
            when {
                failure.kind == AuthFailureKind.TOO_MANY_REQUESTS -> {
                    val updated = OtpRateLimiter.onServerRateLimited(rateLimitState, currentNow)
                    settingsStore.saveOtpRateLimitState(updated)
                    nowMs = currentNow
                    lastFailureKind = AuthFailureKind.TOO_MANY_REQUESTS
                    errorMessage = strings.errTooManyRequests
                    errorDetail = failure.rawMessage.take(180).takeIf { it.isNotBlank() }
                }
                isOtpVerify && failure.kind == AuthFailureKind.INVALID_CODE -> {
                    val updated = OtpRateLimiter.onFailedVerifyAttempt(rateLimitState, currentNow)
                    settingsStore.saveOtpRateLimitState(updated)
                    nowMs = currentNow
                    lastFailureKind = AuthFailureKind.INVALID_CODE
                    val left = OtpRateLimiter.remainingVerifyAttempts(updated, currentNow)
                    val lockSecs = OtpRateLimiter.verifyLockSeconds(updated, currentNow)
                    errorMessage = if (lockSecs > 0L) {
                        "${strings.otpVerifyLocked} ${OtpRateLimiter.formatCountdown(lockSecs)}"
                    } else {
                        "${strings.wrongOtpRemaining} $left/${OtpRateLimiter.MAX_WRONG_OTP_ATTEMPTS}"
                    }
                    errorDetail = null
                }
                else -> {
                    lastFailureKind = failure.kind
                    errorMessage = failure.localized(strings)
                    errorDetail = if (
                        failure.kind == AuthFailureKind.VERIFICATION_FAILED ||
                        failure.kind == AuthFailureKind.SMS_REGION_DISABLED ||
                        failure.kind == AuthFailureKind.OTHER
                    ) {
                        failure.rawMessage.take(180).takeIf { it.isNotBlank() && it != errorMessage }
                    } else {
                        null
                    }
                }
            }
        }
    }

    val submitPhoneOtpVerification: (String, String) -> Unit = { verId, code ->
        val cleanCode = code.trim()
        val currentNow = System.currentTimeMillis()
        val lockSecs = OtpRateLimiter.verifyLockSeconds(rateLimitState, currentNow)
        if (lockSecs > 0L) {
            errorMessage = "${strings.otpVerifyLocked} ${OtpRateLimiter.formatCountdown(lockSecs)}"
        } else if (cleanCode.length < 6) {
            errorMessage = strings.invalidOtpCode
        } else {
            errorMessage = null
            lastFailureKind = null
            isLoading = true
            verifyPhoneOtp(
                verificationId = verId,
                code = cleanCode,
                scope = scope,
                onSuccess = {
                    val savedE164 = (validateAndNormalizeE164Phone(phoneInput) as? PhoneValidationResult.Valid)?.e164Phone
                        ?: phoneInput.trim().replace(" ", "")
                    scope.launch {
                        settingsStore.saveOtpRateLimitState(
                            OtpRateLimiter.onVerifySucceeded(savedE164)
                        )
                    }
                    isLoading = false
                    isAutoVerifying = false
                    onAuthSuccess()
                },
                onMfaRequired = { resolver ->
                    isLoading = false
                    isAutoVerifying = false
                    mfaResolver = resolver
                },
                onError = { failure ->
                    isLoading = false
                    isAutoVerifying = false
                    handleAuthFailure(failure, true)
                }
            )
        }
    }

    val submitSendOrResendOtp: (PhoneAuthProvider.ForceResendingToken?) -> Unit = { tokenToUse ->
        val phoneCheck = validateAndNormalizeE164Phone(phoneInput)
        val currentNow = System.currentTimeMillis()
        when (phoneCheck) {
            is PhoneValidationResult.EmptyOrTooShort -> {
                errorMessage = strings.invalidPhoneE164
            }
            is PhoneValidationResult.TooLong -> {
                errorMessage = strings.errPhoneTooLong
            }
            is PhoneValidationResult.Valid -> {
                val cleaned = phoneCheck.e164Phone
                val activeWait = OtpRateLimiter.effectiveSendCooldownSeconds(rateLimitState, cleaned, currentNow)
                if (activeWait > 0L) {
                    errorMessage = "${strings.otpRateLimitWait} ${OtpRateLimiter.formatCountdown(activeWait)}"
                } else if (activity == null) {
                    errorMessage = "Activity unavailable"
                } else {
                    phoneInput = cleaned
                    onPhoneChanged(cleaned)
                    errorMessage = null
                    errorDetail = null
                    lastFailureKind = null
                    isLoading = true
                    isAutoVerifying = false
            sendPhoneOtp(
                activity = activity,
                phoneNumber = cleaned,
                resendToken = tokenToUse,
                scope = scope,
                onCodeSent = { verId, token ->
                    scope.launch {
                        val nowSent = System.currentTimeMillis()
                        val updated = OtpRateLimiter.onOtpSent(rateLimitState, cleaned, nowSent)
                        settingsStore.saveOtpRateLimitState(updated)
                        nowMs = nowSent
                    }
                    isLoading = false
                    verificationId = verId
                    resendToken = token
                    otpCode = ""
                    lastAutoSubmittedOtp = ""
                },
                onAutoCodeFilled = { code ->
                    otpCode = code.take(6)
                    lastAutoSubmittedOtp = otpCode
                    isAutoVerifying = true
                },
                onAutoVerifiedSuccess = {
                    scope.launch {
                        settingsStore.saveOtpRateLimitState(OtpRateLimiter.onVerifySucceeded(cleaned))
                    }
                    isLoading = false
                    isAutoVerifying = false
                    onAuthSuccess()
                },
                onMfaRequired = { resolver ->
                    isLoading = false
                    isAutoVerifying = false
                    mfaResolver = resolver
                },
                onError = { failure ->
                    isLoading = false
                    isAutoVerifying = false
                    handleAuthFailure(failure, false)
                }
            )
                }
            }
        }
    }

    SmsUserConsentEffect(
        enabled = (verificationId != null && !isVerifyLocked && !isLoading) ||
            (mfaResolver != null && mfaVerificationId != null && !isVerifyLocked && !isLoading),
        restartKey = verificationId ?: mfaVerificationId,
        onOtpExtracted = { extracted ->
            if (mfaResolver != null) {
                mfaOtpCode = extracted
                errorMessage = null
                isAutoVerifying = true
            } else {
                otpCode = extracted
                errorMessage = null
                isAutoVerifying = true
            }
        }
    )

    LaunchedEffect(otpCode, verificationId, isVerifyLocked) {
        val activeVerId = verificationId
        if (activeVerId != null &&
            otpCode.length == 6 &&
            !isLoading &&
            !isVerifyLocked &&
            lastAutoSubmittedOtp != otpCode
        ) {
            lastAutoSubmittedOtp = otpCode
            submitPhoneOtpVerification(activeVerId, otpCode)
        }
    }

    LaunchedEffect(mfaOtpCode, mfaVerificationId, mfaResolver, isVerifyLocked) {
        val resolver = mfaResolver
        val activeMfaVerId = mfaVerificationId
        if (resolver != null &&
            activeMfaVerId != null &&
            mfaOtpCode.length == 6 &&
            !isLoading &&
            !isVerifyLocked &&
            lastAutoSubmittedMfaOtp != mfaOtpCode
        ) {
            lastAutoSubmittedMfaOtp = mfaOtpCode
            errorMessage = null
            isLoading = true
            verifyMfaSecondFactor(
                resolver = resolver,
                verificationId = activeMfaVerId,
                code = mfaOtpCode,
                scope = scope,
                onSuccess = {
                    scope.launch {
                        settingsStore.saveOtpRateLimitState(
                            OtpRateLimiter.onVerifySucceeded(rateLimitState.lastPhoneE164)
                        )
                    }
                    isLoading = false
                    isAutoVerifying = false
                    onAuthSuccess()
                },
                onError = { failure ->
                    isLoading = false
                    isAutoVerifying = false
                    handleAuthFailure(failure, true)
                }
            )
        }
    }

    LaunchedEffect(mfaResolver) {
        val resolver = mfaResolver
        if (resolver != null && mfaVerificationId == null && activity != null) {
            isLoading = true
            errorMessage = null
            sendMfaSecondFactorOtp(
                activity = activity,
                resolver = resolver,
                scope = scope,
                onCodeSent = { verId ->
                    isLoading = false
                    mfaVerificationId = verId
                },
                onAutoCodeFilled = { code ->
                    mfaOtpCode = code.take(6)
                    lastAutoSubmittedMfaOtp = mfaOtpCode
                    isAutoVerifying = true
                },
                onAutoVerifiedSuccess = {
                    isLoading = false
                    isAutoVerifying = false
                    onAuthSuccess()
                },
                onError = { failure ->
                    isLoading = false
                    isAutoVerifying = false
                    handleAuthFailure(failure, false)
                }
            )
        }
    }

    if (mfaResolver != null) {
        BackHandler {
            mfaResolver = null
            mfaVerificationId = null
            mfaOtpCode = ""
            lastAutoSubmittedMfaOtp = ""
            errorMessage = null
            if (initialMfaResolver != null && onBack != null) onBack()
        }
    } else if (verificationId != null) {
        BackHandler {
            verificationId = null
            otpCode = ""
            lastAutoSubmittedOtp = ""
            errorMessage = null
        }
    } else if (onBack != null) {
        BackHandler { onBack() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

            val activeMfaResolver = mfaResolver
            if (activeMfaResolver != null) {
                val maskedHint = (activeMfaResolver.hints.firstOrNull() as? PhoneMultiFactorInfo)?.phoneNumber.orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                strings.mfaChallengeTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (maskedHint.isNotBlank()) {
                            Text(
                                text = "${strings.otpSentHint} $maskedHint",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (isAutoVerifying) {
                            AutoVerifyBanner(strings.autoVerifyingSms)
                        }

                        if (verifyBlockedSeconds > 0L) {
                            RateLimitBanner(
                                text = "${strings.otpVerifyLocked} ${OtpRateLimiter.formatCountdown(verifyBlockedSeconds)}"
                            )
                        }

                        if (errorMessage != null) {
                            ErrorBanner(
                                message = errorMessage.orEmpty(),
                                showGoogleShortcut = false,
                                googleButtonLabel = strings.fastRetryWithGoogle,
                                onGoogleClick = triggerGoogleSignIn
                            )
                        }

                        OutlinedTextField(
                            value = mfaOtpCode,
                            onValueChange = {
                                if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                    mfaOtpCode = it
                                    errorMessage = null
                                }
                            },
                            label = { Text(strings.enterOtpCode) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            enabled = !isLoading && !isVerifyLocked,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .fillMaxWidth()
                                .composeAutofill(
                                    autofillTypes = listOf(AutofillType.SmsOtpCode),
                                    onFill = { filled ->
                                        val digits = filled.filter { ch -> ch.isDigit() }.take(6)
                                        if (digits.isNotEmpty()) {
                                            mfaOtpCode = digits
                                            errorMessage = null
                                        }
                                    }
                                )
                                .testTag("mfa_otp_input")
                        )

                        Button(
                            onClick = {
                                val verId = mfaVerificationId
                                if (verId == null) {
                                    if (activity != null) {
                                        isLoading = true
                                        errorMessage = null
                                        sendMfaSecondFactorOtp(
                                            activity = activity,
                                            resolver = activeMfaResolver,
                                            scope = scope,
                                            onCodeSent = { id ->
                                                isLoading = false
                                                mfaVerificationId = id
                                            },
                                            onAutoCodeFilled = { code ->
                                                mfaOtpCode = code.take(6)
                                                lastAutoSubmittedMfaOtp = mfaOtpCode
                                                isAutoVerifying = true
                                            },
                                            onAutoVerifiedSuccess = {
                                                isLoading = false
                                                isAutoVerifying = false
                                                onAuthSuccess()
                                            },
                                            onError = { failure ->
                                                isLoading = false
                                                isAutoVerifying = false
                                                handleAuthFailure(failure, false)
                                            }
                                        )
                                    }
                                } else if (mfaOtpCode.trim().length < 6) {
                                    errorMessage = strings.invalidOtpCode
                                } else {
                                    isLoading = true
                                    errorMessage = null
                                    verifyMfaSecondFactor(
                                        resolver = activeMfaResolver,
                                        verificationId = verId,
                                        code = mfaOtpCode,
                                        scope = scope,
                                        onSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onError = { failure ->
                                            isLoading = false
                                            handleAuthFailure(failure, true)
                                        }
                                    )
                                }
                            },
                            enabled = !isLoading && !isVerifyLocked,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("verify_mfa_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    if (mfaVerificationId == null) strings.sendMfaSms else strings.verifyMfaCode
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                mfaResolver = null
                                mfaVerificationId = null
                                mfaOtpCode = ""
                                lastAutoSubmittedMfaOtp = ""
                                errorMessage = null
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(strings.cancel)
                        }
                    }
                }
            } else {
                // Ultra-Minimal Login Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.phoneLoginTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (requestsInWindow > 0) {
                                Text(
                                    text = "${strings.otpRequestsUsedHint} $requestsInWindow/${OtpRateLimiter.MAX_REQUESTS_PER_WINDOW}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (isAutoVerifying) {
                            AutoVerifyBanner(strings.autoVerifyingSms)
                        }

                        if (verifyBlockedSeconds > 0L) {
                            RateLimitBanner(
                                text = "${strings.otpVerifyLocked} ${OtpRateLimiter.formatCountdown(verifyBlockedSeconds)}"
                            )
                        } else if (sendCooldownSeconds > 0L && verificationId == null) {
                            RateLimitBanner(
                                text = "${strings.otpRateLimitWait} ${OtpRateLimiter.formatCountdown(sendCooldownSeconds)}"
                            )
                        }

                        if (errorMessage != null) {
                            ErrorBanner(
                                message = errorMessage.orEmpty(),
                                detail = errorDetail,
                                showGoogleShortcut = lastFailureKind == AuthFailureKind.TOO_MANY_REQUESTS ||
                                    lastFailureKind == AuthFailureKind.VERIFICATION_FAILED ||
                                    lastFailureKind == AuthFailureKind.SMS_REGION_DISABLED ||
                                    lastFailureKind == AuthFailureKind.OTHER,
                                googleButtonLabel = strings.fastRetryWithGoogle,
                                onGoogleClick = triggerGoogleSignIn
                            )
                        }

                        val activeVerificationId = verificationId
                        if (activeVerificationId == null) {
                            PhoneNumberField(
                                value = phoneInput,
                                onValueChange = {
                                    phoneInput = it
                                    val normalized = (validateAndNormalizeE164Phone(it) as? PhoneValidationResult.Valid)?.e164Phone ?: it
                                    onPhoneChanged(normalized)
                                    errorMessage = null
                                    errorDetail = null
                                    lastFailureKind = null
                                },
                                label = strings.phoneNumber,
                                trailingIcon = {
                                    IconButton(
                                        onClick = triggerPhoneHint,
                                        enabled = !isLoading,
                                        modifier = Modifier.testTag("phone_hint_picker_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContactPhone,
                                            contentDescription = strings.phoneNumber,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                enabled = !isLoading,
                                testTag = "phone_number_input"
                            )

                            Button(
                                onClick = { submitSendOrResendOtp(null) },
                                enabled = !isLoading && sendCooldownSeconds == 0L,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("send_otp_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else if (sendCooldownSeconds > 0L) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "${strings.resendOtpWait} ${OtpRateLimiter.formatCountdown(sendCooldownSeconds)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        strings.sendOtp,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${strings.otpSentHint} ${phoneInput.trim()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { raw ->
                                    val digitsOnly = raw.filter { ch -> ch.isDigit() }.take(6)
                                    otpCode = digitsOnly
                                    errorMessage = null
                                    if (digitsOnly.length < 6) {
                                        lastAutoSubmittedOtp = ""
                                    }
                                },
                                label = { Text(strings.enterOtpCode) },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                enabled = !isLoading && !isVerifyLocked,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (!isLoading && !isVerifyLocked) {
                                            submitPhoneOtpVerification(activeVerificationId, otpCode)
                                        }
                                    }
                                ),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .composeAutofill(
                                        autofillTypes = listOf(AutofillType.SmsOtpCode),
                                        onFill = { filled ->
                                            val digits = filled.filter { ch -> ch.isDigit() }.take(6)
                                            if (digits.isNotEmpty()) {
                                                otpCode = digits
                                                errorMessage = null
                                            }
                                        }
                                    )
                                    .testTag("otp_code_input")
                            )

                            Button(
                                onClick = { submitPhoneOtpVerification(activeVerificationId, otpCode) },
                                enabled = !isLoading && !isVerifyLocked,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("verify_otp_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        strings.verifyOtp,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpCode = ""
                                        lastAutoSubmittedOtp = ""
                                        errorMessage = null
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier.testTag("change_phone_button")
                                ) {
                                    Text(strings.changePhoneNumber)
                                }

                                TextButton(
                                    onClick = { submitSendOrResendOtp(resendToken) },
                                    enabled = !isLoading && sendCooldownSeconds == 0L,
                                    modifier = Modifier.testTag("resend_otp_button")
                                ) {
                                    Text(
                                        if (sendCooldownSeconds > 0L) {
                                            "${strings.resendOtpWait} ${OtpRateLimiter.formatCountdown(sendCooldownSeconds)}"
                                        } else {
                                            strings.resendOtp
                                        }
                                    )
                                }
                            }
                        }

                        // Compact Help / Forgot link
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { showForgotDialog = true },
                                modifier = Modifier.testTag("forgot_option_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.forgotOptionLabel, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = strings.orContinueWith,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f))
                        }

                        OutlinedButton(
                            onClick = triggerGoogleSignIn,
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.signInWithGoogle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(strings.forgotDialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.forgotPhoneOtpNote, style = MaterialTheme.typography.bodyMedium)
                    Text(strings.forgotOtpChecklist, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = { showForgotDialog = false }) {
                    Text(strings.close)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showForgotDialog = false
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://accounts.google.com/signin/recovery")
                        )
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.testTag("google_recovery_link_button")
                ) {
                    Text(strings.openGoogleRecovery)
                }
            }
        )
    }
}

@Composable
private fun AutoVerifyBanner(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auto_verifying_banner")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RateLimitBanner(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rate_limit_banner")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    detail: String? = null,
    showGoogleShortcut: Boolean = false,
    googleButtonLabel: String = "",
    onGoogleClick: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_error_banner")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                )
            }
            if (showGoogleShortcut && googleButtonLabel.isNotBlank()) {
                Button(
                    onClick = onGoogleClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("error_google_shortcut_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = googleButtonLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
