package com.example.ui.auth

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillNode
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofill
import androidx.compose.ui.platform.LocalAutofillTree
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

/**
 * Attaches Android platform Autofill metadata to a Compose text input using AutofillNode.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.composeAutofill(
    autofillTypes: List<AutofillType>,
    onFill: (String) -> Unit
): Modifier = composed {
    val autofill = LocalAutofill.current
    val autofillTree = LocalAutofillTree.current
    val currentOnFill by rememberUpdatedState(onFill)
    val autofillNode = remember(autofillTypes) {
        AutofillNode(
            autofillTypes = autofillTypes,
            onFill = { value -> currentOnFill(value) }
        )
    }

    DisposableEffect(autofillNode, autofillTree) {
        autofillTree += autofillNode
        onDispose {
            // AutofillTree keeps weak/reference registrations per composition; node cleared on focus exit
        }
    }

    this
        .onGloballyPositioned { coordinates ->
            autofillNode.boundingBox = coordinates.boundsInWindow()
        }
        .onFocusChanged { focusState ->
            autofill?.let { manager ->
                if (focusState.isFocused) {
                    manager.requestAutofillForNode(autofillNode)
                } else {
                    manager.cancelAutofillForNode(autofillNode)
                }
            }
        }
}

/**
 * Triggers Google Play Services Phone Number Hint picker (zero runtime permissions)
 * so users can select their SIM / device phone number in one tap.
 */
@Composable
fun rememberPhoneNumberHintTrigger(
    onPhonePicked: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val currentOnPhonePicked by rememberUpdatedState(onPhonePicked)

    val hintLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                Identity.getSignInClient(context).getPhoneNumberFromIntent(result.data)
            }.onSuccess { phone ->
                if (phone.isNotBlank()) {
                    currentOnPhonePicked(phone)
                }
            }.onFailure { e ->
                Log.d("PhoneHint", "Failed extracting phone number hint: ${e.message}")
            }
        }
    }

    return remember(activity) {
        {
            if (activity != null) {
                val request = GetPhoneNumberHintIntentRequest.builder().build()
                Identity.getSignInClient(activity)
                    .getPhoneNumberHintIntent(request)
                    .addOnSuccessListener { pendingIntent ->
                        runCatching {
                            hintLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.d("PhoneHint", "Phone number hint unavailable on device: ${e.message}")
                    }
            }
        }
    }
}

/**
 * Listens for incoming OTP SMS using Google Play Services SMS User Consent API.
 * Uses zero dangerous SMS permissions (Google Play policy compliant) and falls back
 * gracefully on devices without Google Play Services.
 */
@Composable
fun SmsUserConsentEffect(
    enabled: Boolean,
    restartKey: Any? = Unit,
    onOtpExtracted: (String) -> Unit
) {
    val context = LocalContext.current
    val currentOnOtpExtracted by rememberUpdatedState(onOtpExtracted)

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val smsMessage = result.data?.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE)
            if (!smsMessage.isNullOrBlank()) {
                val otp = OtpRateLimiter.extractOtpFromSmsMessage(smsMessage)
                if (!otp.isNullOrBlank()) {
                    currentOnOtpExtracted(otp)
                }
            }
        }
    }

    DisposableEffect(enabled, restartKey, context) {
        if (!enabled) {
            onDispose {}
        } else {
            val client = runCatching { SmsRetriever.getClient(context) }.getOrNull()
            client?.startSmsUserConsent(null)?.addOnFailureListener { e ->
                Log.d("SmsUserConsent", "SMS consent listener unavailable: ${e.message}")
            }

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent?.action != SmsRetriever.SMS_RETRIEVED_ACTION) return
                    val extras = intent.extras ?: return
                    val status: Status? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        extras.getParcelable(SmsRetriever.EXTRA_STATUS, Status::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        extras.getParcelable(SmsRetriever.EXTRA_STATUS) as? Status
                    }
                    if (status?.statusCode == CommonStatusCodes.SUCCESS) {
                        val consentIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            extras.getParcelable(SmsRetriever.EXTRA_CONSENT_INTENT, Intent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            extras.getParcelable(SmsRetriever.EXTRA_CONSENT_INTENT) as? Intent
                        }
                        if (consentIntent != null) {
                            runCatching { consentLauncher.launch(consentIntent) }
                        }
                    }
                }
            }

            val filter = IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION)
            runCatching {
                ContextCompat.registerReceiver(
                    context,
                    receiver,
                    filter,
                    SmsRetriever.SEND_PERMISSION,
                    null,
                    ContextCompat.RECEIVER_EXPORTED
                )
            }

            onDispose {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }
    }
}
