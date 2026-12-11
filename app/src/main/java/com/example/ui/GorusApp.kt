package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DairyRepository
import com.example.data.SettingsDataStore
import com.example.i18n.AppStrings
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.model.AppLanguage
import com.example.model.AppThemePreset
import com.example.model.UserRole
import com.example.ui.auth.AnimatedDairyVillageHeader
import com.example.ui.auth.PhoneAuthContent
import com.example.ui.auth.RoleSignupContent
import com.example.ui.auth.WelcomeLandingContent
import com.example.ui.auth.signOut
import com.example.ui.components.GorusSplashOverlay
import com.example.ui.components.PhoneNumberField
import com.example.ui.components.PhoneValidationResult
import com.example.ui.components.validateAndNormalizeE164Phone
import com.example.ui.theme.GorusDairyTheme
import com.example.viewmodel.DairyAppState
import com.example.viewmodel.DairySessionState
import com.example.viewmodel.DairyViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.MultiFactorResolver
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class GorusDestination(val icon: ImageVector) {
    DASHBOARD(Icons.Rounded.Dashboard),
    DELIVERIES(Icons.Rounded.WaterDrop),
    CUSTOMERS(Icons.Rounded.Groups),
    PAYMENTS(Icons.Rounded.Payments),
    STORE(Icons.Rounded.ShoppingBag),
    CHAT(Icons.AutoMirrored.Rounded.Chat),
    FINANCE(Icons.Rounded.AccountBalanceWallet),
    PATRO(Icons.Rounded.CalendarMonth),
    REPORTS(Icons.Rounded.Analytics),
    SETTINGS(Icons.Rounded.Settings),
    ADMIN(Icons.Rounded.AdminPanelSettings);

    fun title(strings: AppStrings): String = when (this) {
        DASHBOARD -> strings.navDashboard
        DELIVERIES -> strings.navDeliveries
        CUSTOMERS -> strings.navCustomers
        PAYMENTS -> strings.navPayments
        STORE -> strings.navStore
        CHAT -> strings.navChat
        FINANCE -> strings.navFinance
        PATRO -> strings.navPatro
        REPORTS -> strings.navReports
        SETTINGS -> strings.navSettings
        ADMIN -> strings.navAdmin
    }

    companion object {
        fun allowedForState(state: DairyAppState): List<GorusDestination> {
            val role = state.profile.userRole
            val list = mutableListOf<GorusDestination>()
            when (role) {
                UserRole.OWNER -> {
                    list += listOf(
                        DASHBOARD, DELIVERIES, CUSTOMERS, PAYMENTS,
                        STORE, CHAT, FINANCE, PATRO, REPORTS, SETTINGS
                    )
                }
                UserRole.STAFF -> {
                    list += DASHBOARD
                    list += DELIVERIES
                    if (state.permissions.canManageCustomers) list += CUSTOMERS
                    list += PAYMENTS
                    list += STORE
                    if (state.permissions.canChatCustomers) list += CHAT
                    list += FINANCE
                    list += PATRO
                    if (state.permissions.canViewReports) list += REPORTS
                    list += SETTINGS
                }
                UserRole.CUSTOMER -> {
                    list += listOf(
                        DASHBOARD, DELIVERIES, PAYMENTS, STORE, CHAT, FINANCE, PATRO, SETTINGS
                    )
                }
            }
            if (state.isDeveloperAdmin) {
                list += ADMIN
            }
            return list
        }
    }
}

private sealed interface OnboardingStage {
    val key: String
    data object Welcome : OnboardingStage { override val key = "welcome" }
    data object PhoneAuth : OnboardingStage { override val key = "auth" }
    data object Loading : OnboardingStage { override val key = "loading" }
    data class Signup(val uid: String, val session: DairySessionState.NeedsSignup) : OnboardingStage {
        override val key = "signup:$uid"
    }
    data class Error(val message: String) : OnboardingStage {
        override val key = "error:$message"
    }
}

@Composable
fun GorusAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsStore = remember(context) { SettingsDataStore(context.applicationContext) }
    val localLanguage by settingsStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val localTheme by settingsStore.themeFlow.collectAsStateWithLifecycle(initialValue = AppThemePreset.NAGARIK)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showLoginPage by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var pendingPhoneE164 by rememberSaveable { mutableStateOf("") }
    var pendingMfaResolver by remember { mutableStateOf<MultiFactorResolver?>(null) }

    DisposableEffect(Unit) {
        var lastKnownUid = Firebase.auth.currentUser?.uid
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            val nextUid = user?.uid
            val signedOut = lastKnownUid != null && nextUid == null
            lastKnownUid = nextUid
            currentUser = user
            if (signedOut) {
                showLoginPage = false
                pendingPhoneE164 = ""
                pendingMfaResolver = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val viewModel: DairyViewModel? = if (user != null) {
        val uid = user.uid
        key(uid) {
            viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(com.example.R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        DairyViewModel(
                            repository = DairyRepository(db),
                            settingsDataStore = SettingsDataStore(app.applicationContext),
                            currentUserId = uid
                        )
                    }
                }
            )
        }
    } else {
        null
    }

    val authUiState: UiState<DairySessionState>? = if (viewModel != null) {
        viewModel.uiState.collectAsStateWithLifecycle().value
    } else {
        null
    }

    val successSession = (authUiState as? UiState.Success)?.data
    val activeTheme = when (successSession) {
        is DairySessionState.Active -> successSession.appState.themePreset
        is DairySessionState.NeedsSignup -> successSession.theme
        null -> localTheme
    }

    GorusDairyTheme(themePreset = activeTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
        if (viewModel != null && successSession is DairySessionState.Active) {
            val activeStrings = stringsFor(successSession.appState.language)
            CompositionLocalProvider(LocalStrings provides activeStrings) {
                ActiveGorusShell(
                    viewModel = viewModel,
                    appState = successSession.appState
                )

                if (successSession.appState.profile.phone.isBlank()) {
                    PhoneSetupBlockingDialog(
                        initialPhone = pendingPhoneE164,
                        onSavePhone = { e164 ->
                            pendingPhoneE164 = ""
                            viewModel.bindPhoneToProfile(e164, false, activeStrings.profileSaved)
                        },
                        onSignOut = {
                            signOut(
                                credentialManager = CredentialManager.create(context),
                                scope = scope
                            )
                        }
                    )
                }
            }
        } else {
            val needsSignupSession = successSession as? DairySessionState.NeedsSignup
            val effectiveLanguage = needsSignupSession?.language ?: localLanguage
            val effectiveStrings = stringsFor(effectiveLanguage)
            val isOnPhoneLogin = user == null && showLoginPage

            val stage: OnboardingStage = when {
                user == null && !showLoginPage -> OnboardingStage.Welcome
                user == null && showLoginPage -> OnboardingStage.PhoneAuth
                authUiState == null || authUiState is UiState.Loading -> OnboardingStage.Loading
                authUiState is UiState.Error -> OnboardingStage.Error(authUiState.message)
                needsSignupSession != null && user != null -> OnboardingStage.Signup(user.uid, needsSignupSession)
                else -> OnboardingStage.Loading
            }

            CompositionLocalProvider(LocalStrings provides effectiveStrings) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedDairyVillageHeader(
                        language = effectiveLanguage,
                        onLanguageChange = { lang ->
                            if (viewModel != null && needsSignupSession != null) {
                                viewModel.setLanguage(lang)
                            } else {
                                scope.launch { settingsStore.setLanguage(lang) }
                            }
                        },
                        showBackButton = isOnPhoneLogin || needsSignupSession != null,
                        backContentDescription = if (needsSignupSession != null) effectiveStrings.signOut else "",
                        onBackClick = {
                            if (needsSignupSession != null) {
                                signOut(
                                    credentialManager = CredentialManager.create(context),
                                    scope = scope
                                )
                            } else {
                                pendingMfaResolver = null
                                showLoginPage = false
                            }
                        },
                        backTestTag = if (needsSignupSession != null) "signup_sign_out_button" else "auth_back_to_welcome"
                    )

                    AnimatedContent(
                        targetState = stage,
                        contentKey = { it.key },
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                        },
                        label = "onboarding_middle_stage",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { currentStage ->
                        when (currentStage) {
                            OnboardingStage.Welcome -> {
                                WelcomeLandingContent(
                                    onOpenLogin = {
                                        pendingMfaResolver = null
                                        showLoginPage = true
                                    },
                                    onGoogleAuthSuccess = {
                                        pendingMfaResolver = null
                                        currentUser = Firebase.auth.currentUser
                                    },
                                    onGoogleMfaRequired = { resolver ->
                                        pendingMfaResolver = resolver
                                        showLoginPage = true
                                    }
                                )
                            }
                            OnboardingStage.PhoneAuth -> {
                                PhoneAuthContent(
                                    onAuthSuccess = {
                                        pendingMfaResolver = null
                                        currentUser = Firebase.auth.currentUser
                                    },
                                    initialPhone = pendingPhoneE164,
                                    onPhoneChanged = { pendingPhoneE164 = it },
                                    initialMfaResolver = pendingMfaResolver,
                                    onBack = {
                                        pendingMfaResolver = null
                                        showLoginPage = false
                                    }
                                )
                            }
                            OnboardingStage.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator()
                                        Text(effectiveStrings.loading, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            is OnboardingStage.Signup -> {
                                if (viewModel != null) {
                                    RoleSignupContent(
                                        initialPhone = currentStage.session.authPhone,
                                        initialDisplayName = currentStage.session.authDisplayName,
                                        prefillPhone = pendingPhoneE164,
                                        language = currentStage.session.language,
                                        onSubmitSignup = { business, fullName, phone, phoneVerified, addr, defRate, cRate, bRate, pRate, role, code, onDone ->
                                            viewModel.completeSignup(
                                                businessName = business,
                                                fullName = fullName,
                                                phone = phone,
                                                phoneVerified = phoneVerified,
                                                address = addr,
                                                defaultPrice = defRate,
                                                cowRate = cRate,
                                                buffaloRate = bRate,
                                                pureRate = pRate,
                                                role = role,
                                                inviteCode = code,
                                                language = currentStage.session.language,
                                                theme = currentStage.session.theme,
                                                onComplete = onDone
                                            )
                                        },
                                        onSignOut = {
                                            signOut(
                                                credentialManager = CredentialManager.create(context),
                                                scope = scope
                                            )
                                        }
                                    )
                                }
                            }
                            is OnboardingStage.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 460.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                effectiveStrings.errorLoadingData,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                currentStage.message,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Button(
                                                onClick = {
                                                    signOut(
                                                        credentialManager = CredentialManager.create(context),
                                                        scope = scope
                                                    )
                                                }
                                            ) {
                                                Text(effectiveStrings.signOut)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val splashStrings = when (successSession) {
            is DairySessionState.Active -> stringsFor(successSession.appState.language)
            is DairySessionState.NeedsSignup -> stringsFor(successSession.language)
            null -> stringsFor(localLanguage)
        }
        CompositionLocalProvider(LocalStrings provides splashStrings) {
            AnimatedVisibility(
                visible = showSplash,
                exit = fadeOut(animationSpec = tween(340))
            ) {
                GorusSplashOverlay(
                    onFinished = { showSplash = false }
                )
            }
        }
        }
    }
}

@Composable
private fun PhoneSetupBlockingDialog(
    initialPhone: String = "",
    onSavePhone: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var phoneErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {},
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.phoneSetupTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.phoneSetupSubtitle, style = MaterialTheme.typography.bodySmall)
                PhoneNumberField(
                    value = phone,
                    onValueChange = { phone = it; phoneErr = null },
                    label = strings.phoneNumberWithCode,
                    isError = phoneErr != null,
                    supportingText = phoneErr?.let { { Text(it) } },
                    testTag = "blocking_phone_setup_input"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (val res = validateAndNormalizeE164Phone(phone)) {
                        is PhoneValidationResult.Valid -> onSavePhone(res.e164Phone)
                        PhoneValidationResult.TooLong -> phoneErr = strings.errPhoneTooLong
                        PhoneValidationResult.EmptyOrTooShort -> phoneErr = strings.errInvalidPhone
                    }
                },
                modifier = Modifier.testTag("blocking_phone_setup_save")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onSignOut) { Text(strings.signOut) }
        }
    )
}
