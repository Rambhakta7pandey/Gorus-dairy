package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.BuildConfig
import com.example.R
import com.example.i18n.AppStrings
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMultiFactorException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.MultiFactorResolver
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.PhoneMultiFactorGenerator
import com.google.firebase.auth.PhoneMultiFactorInfo
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

import com.example.ui.components.PhoneValidationResult
import com.example.ui.components.validateAndNormalizeE164Phone

enum class AuthFailureKind {
    TOO_MANY_REQUESTS,
    INVALID_CODE,
    EXPIRED_CODE,
    INVALID_PHONE,
    PHONE_TOO_LONG,
    SMS_REGION_DISABLED,
    NETWORK,
    VERIFICATION_FAILED,
    OTHER
}

data class AuthFailure(
    val kind: AuthFailureKind,
    val rawMessage: String
) {
    fun localized(strings: AppStrings): String = when (kind) {
        AuthFailureKind.TOO_MANY_REQUESTS -> strings.errTooManyRequests
        AuthFailureKind.INVALID_CODE -> strings.invalidOtpCode
        AuthFailureKind.EXPIRED_CODE -> strings.errExpiredCode
        AuthFailureKind.INVALID_PHONE -> strings.invalidPhoneE164
        AuthFailureKind.PHONE_TOO_LONG -> strings.errPhoneTooLong
        AuthFailureKind.SMS_REGION_DISABLED -> strings.errSmsRegionDisabled
        AuthFailureKind.NETWORK -> strings.errNetworkAuth
        AuthFailureKind.VERIFICATION_FAILED -> strings.errRecaptchaOrSetup
        AuthFailureKind.OTHER -> rawMessage.ifBlank { strings.errRecaptchaOrSetup }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun classifyAuthException(e: Throwable): AuthFailure {
    val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.message.orEmpty()
    val rawWithCode = if (e is FirebaseAuthException && e.errorCode.isNotBlank() && e.errorCode !in msg) {
        "[${e.errorCode}] $msg".trim()
    } else {
        msg.ifBlank { e.javaClass.simpleName }
    }
    val lower = msg.lowercase()
    return when (e) {
        is FirebaseTooManyRequestsException -> AuthFailure(AuthFailureKind.TOO_MANY_REQUESTS, rawWithCode)
        is FirebaseNetworkException -> AuthFailure(AuthFailureKind.NETWORK, rawWithCode)
        is FirebaseAuthInvalidCredentialsException -> {
            val code = e.errorCode
            val kind = when {
                "too_long" in lower || "too long" in lower || "17042" in lower -> AuthFailureKind.PHONE_TOO_LONG
                code == "ERROR_INVALID_PHONE_NUMBER" ||
                    "e.164" in lower ||
                    "format of the phone number" in lower ||
                    "too_short" in lower ||
                    "17043" in lower -> AuthFailureKind.INVALID_PHONE
                code == "ERROR_INVALID_VERIFICATION_CODE" -> AuthFailureKind.INVALID_CODE
                code == "ERROR_SESSION_EXPIRED" || "expired" in lower -> AuthFailureKind.EXPIRED_CODE
                else -> AuthFailureKind.INVALID_CODE
            }
            AuthFailure(kind, rawWithCode)
        }
        is FirebaseAuthException -> {
            val kind = when (e.errorCode) {
                "ERROR_TOO_MANY_REQUESTS", "ERROR_QUOTA_EXCEEDED" -> AuthFailureKind.TOO_MANY_REQUESTS
                "ERROR_INVALID_VERIFICATION_CODE" -> AuthFailureKind.INVALID_CODE
                "ERROR_SESSION_EXPIRED" -> AuthFailureKind.EXPIRED_CODE
                "ERROR_INVALID_PHONE_NUMBER" -> {
                    if ("too_long" in lower || "17042" in lower) AuthFailureKind.PHONE_TOO_LONG
                    else AuthFailureKind.INVALID_PHONE
                }
                "ERROR_OPERATION_NOT_ALLOWED" -> AuthFailureKind.SMS_REGION_DISABLED
                "ERROR_MISSING_CLIENT_IDENTIFIER",
                "ERROR_INVALID_APP_CREDENTIAL",
                "ERROR_APP_NOT_AUTHORIZED",
                "ERROR_CAPTCHA_CHECK_FAILED",
                "ERROR_INTERNAL_ERROR",
                "ERROR_WEB_CONTEXT_CANCELED",
                "ERROR_WEB_CONTEXT_ALREADY_PRESENTED" -> AuthFailureKind.VERIFICATION_FAILED
                else -> classifyByMessage(lower)
            }
            AuthFailure(kind, rawWithCode)
        }
        else -> AuthFailure(classifyByMessage(lower), rawWithCode)
    }
}

private fun classifyByMessage(lower: String): AuthFailureKind = when {
    "too many" in lower || "quota" in lower || "blocked all requests" in lower || "unusual activity" in lower ->
        AuthFailureKind.TOO_MANY_REQUESTS
    "too_long" in lower || "too long" in lower || "17042" in lower ->
        AuthFailureKind.PHONE_TOO_LONG
    "region enabled" in lower || "sms unable to be sent" in lower || "17006" in lower ||
        "operation is not allowed" in lower || "sign-in provider is disabled" in lower ->
        AuthFailureKind.SMS_REGION_DISABLED
    "network" in lower || "timeout" in lower || "unable to resolve host" in lower || "internet" in lower ->
        AuthFailureKind.NETWORK
    "expired" in lower -> AuthFailureKind.EXPIRED_CODE
    "invalid verification code" in lower || "sms verification code" in lower -> AuthFailureKind.INVALID_CODE
    "invalid phone" in lower || "e.164" in lower || "format of the phone number" in lower || "too_short" in lower || "17043" in lower ->
        AuthFailureKind.INVALID_PHONE
    "recaptcha" in lower || "captcha" in lower || "play integrity" in lower || "integrity" in lower ||
        "app not authorized" in lower || "invalid_app_credential" in lower || "17093" in lower ||
        "valid app identifier" in lower || "app verification" in lower ||
        "internal error has occurred" in lower ->
        AuthFailureKind.VERIFICATION_FAILED
    else -> AuthFailureKind.OTHER
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onMfaRequired: (MultiFactorResolver) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activity = context.findActivity()
                ?: throw IllegalStateException("Activity context required for Google Sign-In")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: FirebaseAuthMultiFactorException) {
            Log.i("Auth", "MFA required during Google Sign-In")
            onMfaRequired(e.resolver)
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun sendPhoneOtp(
    activity: Activity,
    phoneNumber: String,
    resendToken: PhoneAuthProvider.ForceResendingToken?,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoCodeFilled: (String) -> Unit = {},
    onAutoVerifiedSuccess: () -> Unit,
    onMfaRequired: (MultiFactorResolver) -> Unit,
    onError: (AuthFailure) -> Unit
) {
    val normalizedPhone = when (val checked = validateAndNormalizeE164Phone(phoneNumber)) {
        is PhoneValidationResult.Valid -> checked.e164Phone
        PhoneValidationResult.TooLong -> {
            onError(AuthFailure(AuthFailureKind.PHONE_TOO_LONG, "TOO_LONG"))
            return
        }
        PhoneValidationResult.EmptyOrTooShort -> {
            onError(AuthFailure(AuthFailureKind.INVALID_PHONE, "INVALID_PHONE"))
            return
        }
    }

    dispatchPhoneOtp(
        activity = activity,
        normalizedPhone = normalizedPhone,
        resendToken = resendToken,
        scope = scope,
        forceRecaptcha = false,
        allowRecaptchaFallback = BuildConfig.DEBUG,
        onCodeSent = onCodeSent,
        onAutoCodeFilled = onAutoCodeFilled,
        onAutoVerifiedSuccess = onAutoVerifiedSuccess,
        onMfaRequired = onMfaRequired,
        onError = onError
    )
}

private fun dispatchPhoneOtp(
    activity: Activity,
    normalizedPhone: String,
    resendToken: PhoneAuthProvider.ForceResendingToken?,
    scope: CoroutineScope,
    forceRecaptcha: Boolean,
    allowRecaptchaFallback: Boolean,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoCodeFilled: (String) -> Unit,
    onAutoVerifiedSuccess: () -> Unit,
    onMfaRequired: (MultiFactorResolver) -> Unit,
    onError: (AuthFailure) -> Unit
) {
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            runCatching { Firebase.auth.firebaseAuthSettings.forceRecaptchaFlowForTesting(false) }
            val detectedCode = credential.smsCode
            if (!detectedCode.isNullOrBlank()) {
                onAutoCodeFilled(detectedCode)
            }
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerifiedSuccess()
                } catch (e: FirebaseAuthMultiFactorException) {
                    onMfaRequired(e.resolver)
                } catch (e: Exception) {
                    onError(classifyAuthException(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            val failure = classifyAuthException(e)
            if (!forceRecaptcha && allowRecaptchaFallback && failure.kind == AuthFailureKind.VERIFICATION_FAILED) {
                Log.w(
                    "Auth",
                    "Primary phone verification failed (${failure.rawMessage}); retrying with reCAPTCHA flow."
                )
                dispatchPhoneOtp(
                    activity = activity,
                    normalizedPhone = normalizedPhone,
                    resendToken = resendToken,
                    scope = scope,
                    forceRecaptcha = true,
                    allowRecaptchaFallback = false,
                    onCodeSent = onCodeSent,
                    onAutoCodeFilled = onAutoCodeFilled,
                    onAutoVerifiedSuccess = onAutoVerifiedSuccess,
                    onMfaRequired = onMfaRequired,
                    onError = onError
                )
                return
            }
            runCatching { Firebase.auth.firebaseAuthSettings.forceRecaptchaFlowForTesting(false) }
            Log.e("Auth", "Phone verification failed: ${failure.rawMessage}", e)
            onError(failure)
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            runCatching { Firebase.auth.firebaseAuthSettings.forceRecaptchaFlowForTesting(false) }
            onCodeSent(verificationId, token)
        }
    }

    try {
        Firebase.auth.useAppLanguage()
        runCatching { Firebase.auth.firebaseAuthSettings.forceRecaptchaFlowForTesting(forceRecaptcha) }
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(normalizedPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        runCatching { Firebase.auth.firebaseAuthSettings.forceRecaptchaFlowForTesting(false) }
        Log.e("Auth", "PhoneAuthProvider.verifyPhoneNumber threw synchronously", e)
        onError(classifyAuthException(e))
    }
}

fun verifyPhoneOtp(
    verificationId: String,
    code: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onMfaRequired: (MultiFactorResolver) -> Unit,
    onError: (AuthFailure) -> Unit
) {
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, code.trim())
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: FirebaseAuthMultiFactorException) {
            onMfaRequired(e.resolver)
        } catch (e: Exception) {
            Log.e("Auth", "OTP sign-in failed", e)
            onError(classifyAuthException(e))
        }
    }
}

fun sendMfaSecondFactorOtp(
    activity: Activity,
    resolver: MultiFactorResolver,
    scope: CoroutineScope,
    hintIndex: Int = 0,
    onCodeSent: (verificationId: String) -> Unit,
    onAutoCodeFilled: (String) -> Unit = {},
    onAutoVerifiedSuccess: () -> Unit = {},
    onError: (AuthFailure) -> Unit
) {
    val hint = resolver.hints.getOrNull(hintIndex) as? PhoneMultiFactorInfo
    if (hint == null) {
        onError(AuthFailure(AuthFailureKind.OTHER, "No phone second factor available on this account"))
        return
    }
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            val detectedCode = credential.smsCode
            if (!detectedCode.isNullOrBlank()) {
                onAutoCodeFilled(detectedCode)
            }
            scope.launch {
                try {
                    val assertion = PhoneMultiFactorGenerator.getAssertion(credential)
                    resolver.resolveSignIn(assertion).await()
                    onAutoVerifiedSuccess()
                } catch (e: Exception) {
                    Log.e("Auth", "MFA auto-resolution failed", e)
                    onError(classifyAuthException(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("Auth", "MFA SMS failed", e)
            onError(classifyAuthException(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId)
        }
    }
    val options = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setMultiFactorHint(hint)
        .setMultiFactorSession(resolver.session)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
        .build()
    PhoneAuthProvider.verifyPhoneNumber(options)
}

fun verifyMfaSecondFactor(
    resolver: MultiFactorResolver,
    verificationId: String,
    code: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (AuthFailure) -> Unit
) {
    scope.launch {
        try {
            val cred = PhoneAuthProvider.getCredential(verificationId, code.trim())
            val assertion = PhoneMultiFactorGenerator.getAssertion(cred)
            resolver.resolveSignIn(assertion).await()
            onSuccess()
        } catch (e: Exception) {
            Log.e("Auth", "MFA resolution failed", e)
            onError(classifyAuthException(e))
        }
    }
}

fun startMfaPhoneEnrollment(
    activity: Activity,
    phoneNumber: String,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String) -> Unit,
    onAutoCodeFilled: (String) -> Unit = {},
    onError: (AuthFailure) -> Unit
) {
    val user = Firebase.auth.currentUser
    if (user == null) {
        onError(AuthFailure(AuthFailureKind.OTHER, "Must be signed in to enroll MFA"))
        return
    }
    scope.launch {
        try {
            val session = user.multiFactor.session.await()
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    credential.smsCode?.let { if (it.isNotBlank()) onAutoCodeFilled(it) }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    onError(classifyAuthException(e))
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    onCodeSent(verificationId)
                }
            }
            val normalizedPhone = when (val checked = validateAndNormalizeE164Phone(phoneNumber)) {
                is PhoneValidationResult.Valid -> checked.e164Phone
                PhoneValidationResult.TooLong -> {
                    onError(AuthFailure(AuthFailureKind.PHONE_TOO_LONG, "TOO_LONG"))
                    return@launch
                }
                PhoneValidationResult.EmptyOrTooShort -> {
                    onError(AuthFailure(AuthFailureKind.INVALID_PHONE, "INVALID_PHONE"))
                    return@launch
                }
            }
            val options = PhoneAuthOptions.newBuilder(Firebase.auth)
                .setPhoneNumber(normalizedPhone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setMultiFactorSession(session)
                .setCallbacks(callbacks)
                .build()
            PhoneAuthProvider.verifyPhoneNumber(options)
        } catch (e: Exception) {
            onError(classifyAuthException(e))
        }
    }
}

fun completeMfaPhoneEnrollment(
    verificationId: String,
    code: String,
    displayName: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (AuthFailure) -> Unit
) {
    val user = Firebase.auth.currentUser
    if (user == null) {
        onError(AuthFailure(AuthFailureKind.OTHER, "Must be signed in"))
        return
    }
    scope.launch {
        try {
            val cred = PhoneAuthProvider.getCredential(verificationId, code.trim())
            val assertion = PhoneMultiFactorGenerator.getAssertion(cred)
            user.multiFactor.enroll(assertion, displayName).await()
            onSuccess()
        } catch (e: Exception) {
            onError(classifyAuthException(e))
        }
    }
}

fun unenrollMfaFactor(
    factorUid: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val user = Firebase.auth.currentUser ?: return
    scope.launch {
        try {
            user.multiFactor.unenroll(factorUid).await()
            onSuccess()
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Failed to remove MFA factor")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
