package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.export.ReportExporter
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.Customer
import com.example.model.CustomerBalanceSummary
import com.example.model.CustomerPayment
import com.example.model.FeatureKey
import com.example.model.FinanceScope
import com.example.model.FinanceTransaction
import com.example.model.FinanceType
import com.example.model.MilkDelivery
import com.example.model.PaymentApprovalStatus
import com.example.model.PersonalTransaction
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.ui.auth.signOut
import com.example.ui.components.AiAssistantSheet
import com.example.ui.components.CustomerBillDialog
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.CustomerPayBillDialog
import com.example.ui.components.DeliveryFormDialog
import com.example.ui.components.GorusAdBannerSlot
import com.example.ui.components.PaymentFormDialog
import com.example.ui.components.PersonalTransactionFormDialog
import com.example.ui.components.TransactionFormDialog
import com.example.ui.components.UpgradeSubscriptionDialog
import com.example.ui.components.VoiceLedgerSheet
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliveriesScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.NepaliPatroScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoreScreen
import com.example.util.DairyFormat
import com.example.viewmodel.DairyAppState
import com.example.viewmodel.DairyViewModel
import com.example.viewmodel.FeedbackEvent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveGorusShell(
    viewModel: DairyViewModel,
    appState: DairyAppState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()

    val role = appState.profile.userRole
    val allowedDestinations = remember(role, appState.permissions, appState.isDeveloperAdmin) {
        GorusDestination.allowedForState(appState)
    }

    LaunchedEffect(strings) {
        viewModel.feedback.collect { event ->
            val msg = when (event) {
                is FeedbackEvent.Message -> event.text
                FeedbackEvent.DuplicateDelivery -> strings.duplicateDeliveryError
                FeedbackEvent.InvalidInvite -> strings.invalidInviteCode
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentDest by remember { mutableStateOf(GorusDestination.DASHBOARD) }
    LaunchedEffect(allowedDestinations) {
        if (currentDest !in allowedDestinations) {
            currentDest = GorusDestination.DASHBOARD
        }
    }

    if (currentDest != GorusDestination.DASHBOARD) {
        BackHandler { currentDest = GorusDestination.DASHBOARD }
    }

    var showCustomerDialog by remember { mutableStateOf<Pair<Boolean, Customer?>>(false to null) }
    var showDeliveryDialog by remember { mutableStateOf<Triple<Boolean, MilkDelivery?, String?>>(Triple(false, null, null)) }
    var showPaymentDialog by remember { mutableStateOf<Triple<Boolean, CustomerPayment?, String?>>(Triple(false, null, null)) }
    var showBusinessTxDialog by remember { mutableStateOf<Triple<Boolean, FinanceTransaction?, FinanceType>>(Triple(false, null, FinanceType.EXPENSE)) }
    var showPersonalTxDialog by remember { mutableStateOf<Triple<Boolean, PersonalTransaction?, FinanceType>>(Triple(false, null, FinanceType.EXPENSE)) }
    var billSummary by remember { mutableStateOf<CustomerBalanceSummary?>(null) }
    var payBillSummary by remember { mutableStateOf<CustomerBalanceSummary?>(null) }
    var showUpgradeDialog by remember { mutableStateOf(false) }
    var showAiAssistant by remember { mutableStateOf(false) }
    var voiceLedgerScope by remember { mutableStateOf<FinanceScope?>(null) }

    val handleSignOut: () -> Unit = {
        signOut(
            credentialManager = CredentialManager.create(context),
            scope = scope
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp
        val isPaidActive = appState.subscription?.let {
            it.subStatus == SubscriptionStatus.ACTIVE && it.isPremiumActive()
        } ?: false
        val shouldShowAds = !isPaidActive
        val canEditCustomers = role == UserRole.OWNER || (role == UserRole.STAFF && appState.permissions.canManageCustomers)
        val canEditDeliveries = role == UserRole.OWNER || (role == UserRole.STAFF && appState.permissions.canLogDeliveries)
        val canEditPayments = role == UserRole.OWNER || (role == UserRole.STAFF && appState.permissions.canRecordPayments)
        val canEditBusinessFinance = role == UserRole.OWNER || (role == UserRole.STAFF && appState.permissions.canViewFinance)

        val openDeliveryForm: (MilkDelivery?, String?) -> Unit = { del, preCustId ->
            if (appState.customers.isEmpty()) {
                scope.launch { snackbarHostState.showSnackbar(strings.noCustomersToDeliverMsg) }
            } else {
                showDeliveryDialog = Triple(true, del, preCustId)
            }
        }

        val openPaymentForm: (CustomerPayment?, String?) -> Unit = { pay, preCustId ->
            if (appState.customers.isEmpty()) {
                scope.launch { snackbarHostState.showSnackbar(strings.noCustomersToDeliverMsg) }
            } else {
                showPaymentDialog = Triple(true, pay, preCustId)
            }
        }

        val openAiWithGate: () -> Unit = {
            if (appState.isFeatureEnabled(FeatureKey.AI_VOICE)) {
                showAiAssistant = true
            } else {
                if (role == UserRole.OWNER) showUpgradeDialog = true
                else scope.launch { snackbarHostState.showSnackbar(strings.featureLockedMsg) }
            }
        }

        val openVoiceLedgerWithGate: (FinanceScope) -> Unit = { fScope ->
            if (appState.isFeatureEnabled(FeatureKey.AI_VOICE)) {
                voiceLedgerScope = fScope
            } else {
                if (role == UserRole.OWNER) showUpgradeDialog = true
                else scope.launch { snackbarHostState.showSnackbar(strings.featureLockedMsg) }
            }
        }

        val shellContent: @Composable () -> Unit = {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            if (!isWideScreen) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("nav_drawer_button")
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = strings.navMore)
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = currentDest.title(strings),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${appState.profile.businessName} • ${strings.roleLabel(role)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = openAiWithGate,
                                modifier = Modifier.testTag("topbar_ai_assistant_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = strings.aiAssistantTitle,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            TextButton(
                                onClick = {
                                    val next = if (appState.language == AppLanguage.ENGLISH) {
                                        AppLanguage.NEPALI
                                    } else {
                                        AppLanguage.ENGLISH
                                    }
                                    viewModel.setLanguage(next)
                                },
                                modifier = Modifier.testTag("topbar_language_toggle")
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = strings.languageSetting)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (appState.language == AppLanguage.ENGLISH) "नेपाली" else "EN")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        val bottomItems = when (role) {
                            UserRole.OWNER -> listOf(
                                GorusDestination.DASHBOARD,
                                GorusDestination.DELIVERIES,
                                GorusDestination.STORE,
                                GorusDestination.FINANCE,
                                GorusDestination.PATRO
                            )
                            UserRole.STAFF -> listOf(
                                GorusDestination.DASHBOARD,
                                GorusDestination.DELIVERIES,
                                GorusDestination.STORE,
                                GorusDestination.PATRO,
                                GorusDestination.SETTINGS
                            )
                            UserRole.CUSTOMER -> listOf(
                                GorusDestination.DASHBOARD,
                                GorusDestination.STORE,
                                GorusDestination.PAYMENTS,
                                GorusDestination.CHAT,
                                GorusDestination.PATRO
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            GorusAdBannerSlot(
                                shouldShowAds = shouldShowAds,
                                modifier = Modifier.fillMaxWidth()
                            )
                            NavigationBar {
                                bottomItems.forEach { dest ->
                                    NavigationBarItem(
                                        selected = currentDest == dest,
                                        onClick = { currentDest = dest },
                                        icon = { Icon(dest.icon, contentDescription = dest.title(strings)) },
                                        label = { Text(text = dest.title(strings), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("bottom_nav_${dest.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    } else if (shouldShowAds) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            contentAlignment = Alignment.Center
                        ) {
                            GorusAdBannerSlot(
                                shouldShowAds = true,
                                maxBannerWidth = 728.dp
                            )
                        }
                    }
                },
                floatingActionButton = {
                    when (currentDest) {
                        GorusDestination.DASHBOARD, GorusDestination.DELIVERIES -> {
                            if (canEditDeliveries) {
                                FloatingActionButton(
                                    onClick = { openDeliveryForm(null, null) },
                                    modifier = Modifier.testTag("fab_add_delivery")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.addMilkDelivery)
                                }
                            }
                        }
                        GorusDestination.CUSTOMERS -> {
                            if (canEditCustomers) {
                                FloatingActionButton(
                                    onClick = { showCustomerDialog = true to null },
                                    modifier = Modifier.testTag("fab_add_customer")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.addCustomer)
                                }
                            }
                        }
                        GorusDestination.PAYMENTS -> {
                            if (canEditPayments) {
                                FloatingActionButton(
                                    onClick = { openPaymentForm(null, null) },
                                    modifier = Modifier.testTag("fab_add_payment")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.recordPayment)
                                }
                            } else if (role == UserRole.CUSTOMER) {
                                appState.customerSummaries.firstOrNull()?.let { summary ->
                                    FloatingActionButton(
                                        onClick = { payBillSummary = summary },
                                        modifier = Modifier.testTag("fab_customer_pay_bill")
                                    ) {
                                        Icon(Icons.Rounded.Payments, contentDescription = strings.payMilkBill)
                                    }
                                }
                            }
                        }
                        GorusDestination.FINANCE -> {
                            FloatingActionButton(
                                onClick = {
                                    if (canEditBusinessFinance) {
                                        showBusinessTxDialog = Triple(true, null, FinanceType.EXPENSE)
                                    } else {
                                        showPersonalTxDialog = Triple(true, null, FinanceType.EXPENSE)
                                    }
                                },
                                modifier = Modifier.testTag("fab_add_transaction")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.addTransaction)
                            }
                        }
                        else -> Unit
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            allowedDestinations.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDest = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.title(strings)) },
                                    label = { Text(dest.title(strings), maxLines = 1) },
                                    modifier = Modifier.testTag("rail_nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 980.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                DestinationContent(
                                    destination = currentDest,
                                    state = appState,
                                    cartCount = cart.sumOf { it.quantity },
                                    cart = cart,
                                    chatMessages = chatMessages,
                                    viewModel = viewModel,
                                    onNavigate = { dest -> if (dest in allowedDestinations) currentDest = dest },
                                    onOpenCustomerForm = { showCustomerDialog = true to it },
                                    onOpenDeliveryForm = openDeliveryForm,
                                    onOpenPaymentForm = openPaymentForm,
                                    onOpenBusinessTx = { tx, type -> showBusinessTxDialog = Triple(true, tx, type) },
                                    onOpenPersonalTx = { tx, type -> showPersonalTxDialog = Triple(true, tx, type) },
                                    onOpenVoiceLedger = openVoiceLedgerWithGate,
                                    onOpenAiAssistant = openAiWithGate,
                                    onOpenBill = { billSummary = it },
                                    onCustomerPayBill = { sum -> payBillSummary = sum },
                                    onOpenUpgrade = { showUpgradeDialog = true },
                                    onFeedbackMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    onSignOut = handleSignOut
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            shellContent()
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                strings.appName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "${appState.profile.businessName} • ${strings.roleLabel(role)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                        Column(modifier = Modifier.weight(1f)) {
                            allowedDestinations.forEach { dest ->
                                NavigationDrawerItem(
                                    label = { Text(dest.title(strings)) },
                                    selected = currentDest == dest,
                                    onClick = {
                                        currentDest = dest
                                        scope.launch { drawerState.close() }
                                    },
                                    icon = { Icon(dest.icon, contentDescription = null) },
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 2.dp)
                                        .testTag("drawer_nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                        HorizontalDivider()
                        NavigationDrawerItem(
                            label = { Text(strings.signOut) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                handleSignOut()
                            },
                            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("drawer_sign_out")
                        )
                    }
                }
            ) {
                shellContent()
            }
        }

        if (showCustomerDialog.first && canEditCustomers) {
            val editing = showCustomerDialog.second
            CustomerFormDialog(
                initial = editing,
                defaultRate = appState.workspaceProfile.defaultPricePerLitre,
                workspaceProfile = appState.workspaceProfile,
                language = appState.language,
                onDismiss = { showCustomerDialog = false to null },
                onSave = { cust ->
                    viewModel.saveCustomer(cust, isEdit = editing != null, successMsg = strings.customerSaved)
                    showCustomerDialog = false to null
                }
            )
        }

        if (showDeliveryDialog.first && canEditDeliveries) {
            val editing = showDeliveryDialog.second
            DeliveryFormDialog(
                initial = editing,
                customers = appState.customers,
                workspaceProfile = appState.workspaceProfile,
                language = appState.language,
                preselectedCustomerId = showDeliveryDialog.third,
                existingDeliveries = appState.deliveries,
                onDismiss = { showDeliveryDialog = Triple(false, null, null) },
                onSave = { del ->
                    viewModel.saveDelivery(del, isEdit = editing != null, successMsg = strings.deliverySaved)
                    showDeliveryDialog = Triple(false, null, null)
                }
            )
        }

        if (showPaymentDialog.first && canEditPayments) {
            val editing = showPaymentDialog.second
            PaymentFormDialog(
                initial = editing,
                summaries = appState.customerSummaries,
                language = appState.language,
                preselectedCustomerId = showPaymentDialog.third,
                onDismiss = { showPaymentDialog = Triple(false, null, null) },
                onSave = { pay ->
                    viewModel.savePayment(pay, isEdit = editing != null, successMsg = strings.paymentSaved)
                    showPaymentDialog = Triple(false, null, null)
                }
            )
        }

        if (showBusinessTxDialog.first && canEditBusinessFinance) {
            val editing = showBusinessTxDialog.second
            TransactionFormDialog(
                initial = editing,
                defaultType = showBusinessTxDialog.third,
                language = appState.language,
                onDismiss = { showBusinessTxDialog = Triple(false, null, FinanceType.EXPENSE) },
                onSave = { tx ->
                    viewModel.saveTransaction(tx, isEdit = editing != null, successMsg = strings.transactionSaved)
                    showBusinessTxDialog = Triple(false, null, FinanceType.EXPENSE)
                }
            )
        }

        if (showPersonalTxDialog.first) {
            val editing = showPersonalTxDialog.second
            PersonalTransactionFormDialog(
                initial = editing,
                defaultType = showPersonalTxDialog.third,
                language = appState.language,
                onDismiss = { showPersonalTxDialog = Triple(false, null, FinanceType.EXPENSE) },
                onSave = { tx ->
                    viewModel.savePersonalTransaction(tx, isEdit = editing != null, successMsg = strings.transactionSaved)
                    showPersonalTxDialog = Triple(false, null, FinanceType.EXPENSE)
                }
            )
        }

        billSummary?.let { summary ->
            val custDeliveries = appState.deliveries.filter { it.customerId == summary.customer.id }
            val custPayments = appState.payments.filter { it.customerId == summary.customer.id }
            CustomerBillDialog(
                summary = summary,
                deliveries = custDeliveries,
                payments = custPayments,
                businessName = appState.workspaceProfile.businessName,
                onExportPdf = {
                    val rows = custDeliveries.map { d ->
                        listOf(
                            d.deliveryDate,
                            "${strings.shiftLabel(d.deliveryShift)} • ${strings.milkTypeLabel(d.milkKind)}",
                            DairyFormat.formatLitres(d.quantityLitres, strings.litresShort),
                            DairyFormat.formatMoney(d.totalAmount, strings.currencySymbol)
                        )
                    }
                    ReportExporter.exportPdfAndShare(
                        context = context,
                        fileBaseName = "Bill_${summary.customer.name}_${DairyFormat.todayDate()}",
                        businessName = appState.workspaceProfile.businessName,
                        reportTitle = "${strings.billTitle}: ${summary.customer.name}",
                        subtitle = "${summary.customer.phone} • ${DairyFormat.todayDate()}",
                        headers = listOf(strings.date, strings.deliveryShift, strings.quantityLitres, strings.totalBilled),
                        rows = rows,
                        summaryLines = listOf(
                            "${strings.totalMilkDelivered}: ${DairyFormat.formatLitres(summary.totalLitres, strings.litresShort)}",
                            "${strings.totalBilled}: ${DairyFormat.formatMoney(summary.totalBilled, strings.currencySymbol)}",
                            "${strings.totalPaid}: ${DairyFormat.formatMoney(summary.totalPaid, strings.currencySymbol)}",
                            "${strings.outstandingBalance}: ${DairyFormat.formatMoney(summary.outstandingBalance, strings.currencySymbol)}"
                        ),
                        chooserTitle = strings.exportBillPdf
                    ).onSuccess {
                        scope.launch { snackbarHostState.showSnackbar(strings.exportSuccess) }
                    }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar(strings.exportFailed) }
                    }
                },
                onDismiss = { billSummary = null }
            )
        }

        payBillSummary?.let { summary ->
            CustomerPayBillDialog(
                customer = summary.customer,
                suggestedDue = summary.outstandingBalance,
                customerAuthUid = appState.profile.userId,
                language = appState.language,
                onDismiss = { payBillSummary = null },
                onSubmitPayment = { pay ->
                    viewModel.savePayment(pay, isEdit = false, successMsg = strings.paymentPendingBadge)
                    payBillSummary = null
                }
            )
        }

        if (showUpgradeDialog) {
            UpgradeSubscriptionDialog(
                monthlyPriceNpr = appState.effectiveMonthlyPriceNpr,
                platformConfig = appState.platformConfig,
                onDismiss = { showUpgradeDialog = false },
                onSubmit = { amt, months, method, ref, notes ->
                    viewModel.submitSubscriptionPayment(
                        amountNpr = amt,
                        months = months,
                        method = method,
                        reference = ref,
                        notes = notes,
                        successMsg = strings.upgradePendingMsg
                    )
                    showUpgradeDialog = false
                }
            )
        }

        if (showAiAssistant) {
            AiAssistantSheet(
                aiState = aiState,
                language = appState.language,
                onAskAi = { viewModel.runAiAssistantCommand(it) },
                onExecuteAction = { viewModel.executePendingAiAction(it, strings.save) },
                onClear = { viewModel.clearAiMessages() },
                onDismiss = { showAiAssistant = false }
            )
        }

        voiceLedgerScope?.let { fScope ->
            VoiceLedgerSheet(
                scope = fScope,
                aiState = aiState,
                language = appState.language,
                onParseLedger = { text, sc -> viewModel.parseVoiceLedger(text, sc) },
                onRemoveDraft = { idx -> viewModel.removeLedgerDraft(idx) },
                onCommitDrafts = { sc -> viewModel.commitLedgerDrafts(sc, strings.transactionSaved) },
                onDismiss = { voiceLedgerScope = null }
            )
        }
    }
}

@Composable
private fun DestinationContent(
    destination: GorusDestination,
    state: DairyAppState,
    cartCount: Int,
    cart: List<com.example.model.CartLineItem>,
    chatMessages: List<com.example.model.ChatMessage>,
    viewModel: DairyViewModel,
    onNavigate: (GorusDestination) -> Unit,
    onOpenCustomerForm: (Customer?) -> Unit,
    onOpenDeliveryForm: (MilkDelivery?, String?) -> Unit,
    onOpenPaymentForm: (CustomerPayment?, String?) -> Unit,
    onOpenBusinessTx: (FinanceTransaction?, FinanceType) -> Unit,
    onOpenPersonalTx: (PersonalTransaction?, FinanceType) -> Unit,
    onOpenVoiceLedger: (FinanceScope) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenBill: (CustomerBalanceSummary) -> Unit,
    onCustomerPayBill: (CustomerBalanceSummary) -> Unit,
    onOpenUpgrade: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    val isOwner = state.profile.userRole == UserRole.OWNER

    when (destination) {
        GorusDestination.DASHBOARD -> DashboardScreen(
            state = state,
            cartCount = cartCount,
            onQuickAddDelivery = { onOpenDeliveryForm(null, null) },
            onQuickRecordPayment = { onOpenPaymentForm(null, null) },
            onCustomerPayBill = {
                val summary = state.customerSummaries.firstOrNull()
                if (summary != null) onCustomerPayBill(summary)
                else onFeedbackMessage(strings.noRecordsYet)
            },
            onOpenAiAssistant = onOpenAiAssistant,
            onNavigateCustomers = { onNavigate(GorusDestination.CUSTOMERS) },
            onNavigateDeliveries = { onNavigate(GorusDestination.DELIVERIES) },
            onNavigatePayments = { onNavigate(GorusDestination.PAYMENTS) },
            onNavigateFinance = { onNavigate(GorusDestination.FINANCE) },
            onNavigateStore = { onNavigate(GorusDestination.STORE) },
            onNavigateChat = { onNavigate(GorusDestination.CHAT) },
            onNavigatePatro = { onNavigate(GorusDestination.PATRO) },
            onNavigateReports = { onNavigate(GorusDestination.REPORTS) },
            onNavigateSettings = { onNavigate(GorusDestination.SETTINGS) },
            onNavigateAdmin = { onNavigate(GorusDestination.ADMIN) },
            onOpenUpgrade = onOpenUpgrade
        )
        GorusDestination.CUSTOMERS -> CustomersScreen(
            state = state,
            onEditCustomer = { onOpenCustomerForm(it) },
            onDeleteCustomer = { viewModel.deleteCustomer(it.id, strings.customerDeleted) },
            onAddDeliveryForCustomer = { onOpenDeliveryForm(null, it.id) },
            onRecordPaymentForCustomer = { onOpenPaymentForm(null, it.id) },
            onOpenBill = onOpenBill
        )
        GorusDestination.DELIVERIES -> DeliveriesScreen(
            state = state,
            onEditDelivery = { onOpenDeliveryForm(it, null) },
            onDeleteDelivery = { viewModel.deleteDelivery(it.id, strings.deliveryDeleted) },
            onQuickDeliver = { del ->
                viewModel.saveDelivery(del, isEdit = false, successMsg = strings.deliverySaved)
            }
        )
        GorusDestination.PAYMENTS -> PaymentsScreen(
            state = state,
            onRecordPaymentForCustomer = { onOpenPaymentForm(null, it.id) },
            onCustomerPayBill = onCustomerPayBill,
            onReviewPayment = { pay, approved ->
                viewModel.savePayment(
                    payment = pay.copy(
                        paymentStatus = if (approved) PaymentApprovalStatus.CONFIRMED.name
                        else PaymentApprovalStatus.REJECTED.name
                    ),
                    isEdit = true,
                    successMsg = if (approved) strings.approvePayment else strings.rejectPayment
                )
            },
            onEditPayment = { onOpenPaymentForm(it, null) },
            onDeletePayment = { viewModel.deletePayment(it.id, strings.paymentDeleted) },
            onOpenBill = onOpenBill
        )
        GorusDestination.STORE -> {
            if (!state.isFeatureEnabled(FeatureKey.STORE)) {
                FeatureLockedCard(isOwner = isOwner, onUpgrade = onOpenUpgrade)
            } else {
                StoreScreen(
                    state = state,
                    cart = cart,
                    onSaveProduct = { prod, isEdit ->
                        viewModel.saveProduct(prod, isEdit, strings.productSaved)
                    },
                    onDeleteProduct = { prod ->
                        viewModel.deleteProduct(prod.id, strings.productDeleted)
                    },
                    onAddToCart = { prod ->
                        viewModel.addToCart(prod)
                        onFeedbackMessage("${prod.name} +1")
                    },
                    onUpdateCartQty = { prodId, delta -> viewModel.updateCartQuantity(prodId, delta) },
                    onPlaceOrder = { summary, total, fulfillment, addr, method, ref, notes, clearCart ->
                        viewModel.placeOrder(
                            itemsSummary = summary,
                            totalAmount = total,
                            fulfillmentType = fulfillment,
                            deliveryAddress = addr,
                            paymentMethod = method,
                            paymentReference = ref,
                            notes = notes,
                            clearCartAfter = clearCart,
                            successMsg = strings.orderPlacedMsg
                        )
                    },
                    onUpdateOrderStatus = { orderId, status, payStatus ->
                        viewModel.updateOrderStatus(orderId, status, payStatus, strings.orderUpdatedMsg)
                    }
                )
            }
        }
        GorusDestination.CHAT -> {
            if (!state.isFeatureEnabled(FeatureKey.CHAT)) {
                FeatureLockedCard(isOwner = isOwner, onUpgrade = onOpenUpgrade)
            } else {
                ChatScreen(
                    state = state,
                    messages = chatMessages,
                    onSelectThread = { viewModel.selectChatThread(it) },
                    onSendMessage = { custId, custName, authUid, text ->
                        viewModel.sendChatMessage(custId, custName, authUid, text)
                    }
                )
            }
        }
        GorusDestination.FINANCE -> FinanceScreen(
            state = state,
            onAddTransaction = { fScope, type ->
                if (fScope == FinanceScope.PERSONAL) onOpenPersonalTx(null, type)
                else onOpenBusinessTx(null, type)
            },
            onEditBusinessTransaction = { tx -> onOpenBusinessTx(tx, tx.financeType) },
            onDeleteBusinessTransaction = { tx -> viewModel.deleteTransaction(tx.id, strings.transactionDeleted) },
            onEditPersonalTransaction = { tx -> onOpenPersonalTx(tx, tx.financeType) },
            onDeletePersonalTransaction = { tx -> viewModel.deletePersonalTransaction(tx.id, strings.transactionDeleted) },
            onOpenVoiceLedger = onOpenVoiceLedger,
            onFeedbackMessage = onFeedbackMessage
        )
        GorusDestination.PATRO -> NepaliPatroScreen(
            state = state,
            onSavePatroEvent = { ev -> viewModel.savePatroEvent(ev, strings.patroEventSaved) },
            onDeletePatroEvent = { id -> viewModel.deletePatroEvent(id, strings.delete) }
        )
        GorusDestination.REPORTS -> {
            if (!state.isFeatureEnabled(FeatureKey.FINANCE_REPORTS)) {
                FeatureLockedCard(isOwner = isOwner, onUpgrade = onOpenUpgrade)
            } else {
                ReportsScreen(
                    state = state,
                    onFeedback = { msg, _ -> onFeedbackMessage(msg) }
                )
            }
        }
        GorusDestination.SETTINGS -> SettingsScreen(
            state = state,
            onLanguageChange = { viewModel.setLanguage(it) },
            onThemeChange = { viewModel.setThemePreset(it) },
            onSaveProfile = { bName, oName, phone, addr, defRate, cRate, bRate, pRate ->
                viewModel.saveProfile(
                    businessName = bName,
                    ownerName = oName,
                    phone = phone,
                    address = addr,
                    defaultPrice = defRate,
                    cowRate = cRate,
                    buffaloRate = bRate,
                    pureRate = pRate,
                    language = state.language,
                    theme = state.themePreset,
                    successMsg = strings.profileSaved
                )
            },
            onCreateInvite = { invRole, custId, custName ->
                viewModel.createInvite(
                    businessName = state.profile.businessName,
                    role = invRole,
                    linkedCustomerId = custId,
                    linkedCustomerName = custName,
                    successMsg = strings.inviteCreated
                )
            },
            onDeleteInvite = { code -> viewModel.deleteInvite(code, strings.delete) },
            onUpdateMemberPermissions = { uid, perms ->
                viewModel.updateMemberPermissions(uid, perms, strings.profileSaved)
            },
            onOpenUpgradeDialog = onOpenUpgrade,
            onOpenAdminConsole = { onNavigate(GorusDestination.ADMIN) },
            onFeedbackMessage = onFeedbackMessage,
            onSignOut = onSignOut
        )
        GorusDestination.ADMIN -> AdminScreen(
            state = state,
            onSavePlatformConfig = { cfg -> viewModel.savePlatformConfig(cfg, strings.profileSaved) },
            onUpdateSubscription = { wsId, status, paidUntil, customPrice, disabled ->
                viewModel.adminUpdateSubscription(wsId, status, paidUntil, customPrice, disabled, strings.profileSaved)
            },
            onReviewPayment = { pay, approved ->
                viewModel.adminReviewSubscriptionPayment(
                    payment = pay,
                    approved = approved,
                    successMsg = if (approved) strings.approve else strings.reject
                )
            }
        )
    }
}

@Composable
private fun FeatureLockedCard(
    isOwner: Boolean,
    onUpgrade: () -> Unit
) {
    val strings = LocalStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = strings.subscriptionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.featureLockedMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isOwner) {
                    Button(
                        onClick = onUpgrade,
                        modifier = Modifier.testTag("feature_locked_upgrade_btn")
                    ) {
                        Text(strings.upgradeNow)
                    }
                }
            }
        }
    }
}
