package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiActionDraft
import com.example.ai.AiAssistantResponse
import com.example.ai.AiLedgerDraft
import com.example.ai.GorusAiService
import com.example.data.DairyRepository
import com.example.data.DuplicateDeliveryException
import com.example.data.InvalidInviteException
import com.example.data.SettingsDataStore
import com.example.model.ADMIN_EMAIL
import com.example.model.ADMIN_PHONE
import com.example.model.AppLanguage
import com.example.model.AppThemePreset
import com.example.model.CartLineItem
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Customer
import com.example.model.CustomerBalanceSummary
import com.example.model.CustomerOrder
import com.example.model.CustomerPayment
import com.example.model.CustomerStatus
import com.example.model.DeliveryShift
import com.example.model.FeatureKey
import com.example.model.FinanceCategory
import com.example.model.FinanceScope
import com.example.model.FinanceTransaction
import com.example.model.FinanceType
import com.example.model.FulfillmentType
import com.example.model.MilkDelivery
import com.example.model.MilkType
import com.example.model.OrderPaymentStatus
import com.example.model.OrderStatus
import com.example.model.PatroCustomEvent
import com.example.model.PaymentApprovalStatus
import com.example.model.PaymentMethod
import com.example.model.PersonalFinanceCategory
import com.example.model.PersonalTransaction
import com.example.model.PlatformConfig
import com.example.model.ProductItem
import com.example.model.StaffPermissions
import com.example.model.SubscriptionPayment
import com.example.model.SubscriptionStatus
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.WorkspaceInvite
import com.example.model.WorkspaceMember
import com.example.model.WorkspaceSubscription
import com.example.util.DairyFormat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface DairySessionState {
    data class NeedsSignup(
        val language: AppLanguage,
        val theme: AppThemePreset,
        val authPhone: String,
        val authDisplayName: String
    ) : DairySessionState

    data class Active(val appState: DairyAppState) : DairySessionState
}

sealed interface DairyActivity {
    val sortKey: String
    data class DeliveryItem(val delivery: MilkDelivery) : DairyActivity {
        override val sortKey: String get() = delivery.deliveryDate
    }
    data class PaymentItem(val payment: CustomerPayment) : DairyActivity {
        override val sortKey: String get() = payment.paymentDate
    }
    data class FinanceItem(val transaction: FinanceTransaction) : DairyActivity {
        override val sortKey: String get() = transaction.transactionDate
    }
}

data class DailyMilkSummary(
    val date: String,
    val morningLitres: Double,
    val eveningLitres: Double
) {
    val totalLitres: Double get() = morningLitres + eveningLitres
}

data class AiPanelState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val lastReply: String = "",
    val pendingActions: List<AiActionDraft> = emptyList(),
    val ledgerDrafts: List<AiLedgerDraft> = emptyList(),
    val ledgerScope: FinanceScope = FinanceScope.BUSINESS
)

data class DairyAppState(
    val profile: UserProfile,
    val workspaceProfile: UserProfile,
    val language: AppLanguage,
    val themePreset: AppThemePreset,
    val isDeveloperAdmin: Boolean,
    val permissions: StaffPermissions,
    val customers: List<Customer>,
    val deliveries: List<MilkDelivery>,
    val payments: List<CustomerPayment>,
    val transactions: List<FinanceTransaction>,
    val personalTransactions: List<PersonalTransaction>,
    val products: List<ProductItem>,
    val orders: List<CustomerOrder>,
    val chatThreads: List<ChatThread>,
    val members: List<WorkspaceMember>,
    val patroEvents: List<PatroCustomEvent>,
    val invites: List<WorkspaceInvite>,
    val platformConfig: PlatformConfig,
    val subscription: WorkspaceSubscription?,
    val mySubscriptionPayments: List<SubscriptionPayment>,
    val adminSubscriptions: List<WorkspaceSubscription>,
    val adminSubscriptionPayments: List<SubscriptionPayment>,
    val customerSummaries: List<CustomerBalanceSummary>,
    val todayTotalLitres: Double,
    val todayMorningLitres: Double,
    val todayEveningLitres: Double,
    val todayDeliveriesCount: Int,
    val activeCustomersCount: Int,
    val currentMonthSalesAmount: Double,
    val currentMonthCollectedAmount: Double,
    val totalOutstandingDue: Double,
    val monthlyFinanceIncome: Double,
    val monthlyFinanceExpense: Double,
    val monthlyPersonalIncome: Double,
    val monthlyPersonalExpense: Double,
    val weeklyTrend: List<DailyMilkSummary>,
    val recentActivities: List<DairyActivity>
) {
    val monthlyNetProfit: Double get() = monthlyFinanceIncome - monthlyFinanceExpense
    val myCustomerRecord: Customer? get() = customers.firstOrNull { it.id == profile.linkedCustomerId } ?: customers.firstOrNull()
    val effectiveMonthlyPriceNpr: Double get() = subscription?.effectiveMonthlyPrice(platformConfig) ?: platformConfig.defaultMonthlyPriceNpr
    val trialDaysRemaining: Int get() = subscription?.daysRemaining() ?: 30
    val isSubscriptionActive: Boolean get() = subscription?.isPremiumActive() ?: true

    fun isFeatureEnabled(feature: FeatureKey): Boolean {
        if (isDeveloperAdmin) return true
        val key = feature.name
        if (key in platformConfig.disabledFeatures) return false
        val sub = subscription
        if (sub != null && key in sub.disabledFeatures) return false
        if (sub != null && !sub.isPremiumActive()) {
            // After 1-month trial expires without payment, lock advanced features while keeping basic operations accessible
            return feature == FeatureKey.PATRO
        }
        return true
    }
}

sealed interface FeedbackEvent {
    data class Message(val text: String, val isError: Boolean = false) : FeedbackEvent
    data object DuplicateDelivery : FeedbackEvent
    data object InvalidInvite : FeedbackEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class DairyViewModel(
    private val repository: DairyRepository,
    private val settingsDataStore: SettingsDataStore,
    private val currentUserId: String
) : ViewModel() {

    private val _feedback = MutableSharedFlow<FeedbackEvent>(extraBufferCapacity = 16)
    val feedback = _feedback.asSharedFlow()

    private val _cart = MutableStateFlow<List<CartLineItem>>(emptyList())
    val cart = _cart.asStateFlow()

    private val _aiState = MutableStateFlow(AiPanelState())
    val aiState = _aiState.asStateFlow()

    private val _activeChatThreadId = MutableStateFlow("")

    val activeChatMessages: StateFlow<List<ChatMessage>> = _activeChatThreadId
        .flatMapLatest { threadId ->
            if (threadId.isBlank()) flowOf(emptyList())
            else repository.observeChatMessages(currentWorkspaceId(), threadId)
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private fun checkIsDeveloperAdmin(): Boolean {
        val user = Firebase.auth.currentUser
        val emailMatch = user?.email.equals(ADMIN_EMAIL, ignoreCase = true) && user?.isEmailVerified == true
        val phoneMatch = user?.phoneNumber == ADMIN_PHONE
        return emailMatch || phoneMatch
    }

    val uiState: StateFlow<UiState<DairySessionState>> = (
        repository.observeProfile(currentUserId)
            .flatMapLatest { profile ->
                if (profile == null) {
                        combine(
                            settingsDataStore.languageFlow,
                            settingsDataStore.themeFlow
                        ) { lang, theme ->
                            val firebaseUser = Firebase.auth.currentUser
                            UiState.Success(
                                DairySessionState.NeedsSignup(
                                    language = lang,
                                    theme = theme,
                                    authPhone = firebaseUser?.phoneNumber.orEmpty(),
                                    authDisplayName = firebaseUser?.displayName.orEmpty()
                                )
                            ) as UiState<DairySessionState>
                        }
                    } else {
                        val workspaceId = profile.effectiveWorkspaceId
                        val role = profile.userRole
                        val isAdmin = checkIsDeveloperAdmin()

                    if (role == UserRole.OWNER) {
                        viewModelScope.launch { repository.ensureTrialSubscription(profile) }
                    }

                    val workspaceProfileFlow = if (workspaceId == currentUserId) {
                        flowOf(profile)
                    } else {
                        repository.observeWorkspaceProfile(workspaceId)
                    }

                    val coreFlow = combine(
                        workspaceProfileFlow,
                        repository.observeCustomers(workspaceId, role, profile.linkedCustomerId),
                        repository.observeDeliveries(workspaceId, role, profile.linkedCustomerId),
                        repository.observePayments(workspaceId, role, profile.linkedCustomerId),
                        repository.observeMembers(workspaceId, role)
                    ) { wp, custs, dels, pays, mems ->
                        CoreStreamBundle(wp ?: profile, custs, dels, pays, mems)
                    }

                    val txFlow = if (role == UserRole.OWNER || role == UserRole.STAFF) {
                        repository.observeTransactions(workspaceId).catch { emit(emptyList()) }
                    } else flowOf(emptyList())

                    val invitesFlow = if (role == UserRole.OWNER) {
                        repository.observeInvites(currentUserId)
                    } else flowOf(emptyList())

                    val extraFlow = combine(
                        txFlow,
                        repository.observePersonalTransactions(currentUserId),
                        repository.observeProducts(workspaceId, role, profile.linkedCustomerId),
                        repository.observeOrders(workspaceId, role),
                        repository.observeChatThreads(workspaceId, role)
                    ) { txs, ptxs, prods, ords, chats ->
                        ExtraStreamBundle(txs, ptxs, prods, ords, chats)
                    }

                    val adminSubsFlow: Flow<List<WorkspaceSubscription>> = if (isAdmin) {
                        repository.observeAllSubscriptionsAdmin().catch { emit(emptyList()) }
                    } else flowOf(emptyList())

                    val adminPaysFlow: Flow<List<SubscriptionPayment>> = if (isAdmin) {
                        repository.observeAllSubscriptionPaymentsAdmin().catch { emit(emptyList()) }
                    } else flowOf(emptyList())

                    val myPaysFlow: Flow<List<SubscriptionPayment>> = if (role == UserRole.OWNER) {
                        repository.observeMySubscriptionPayments(currentUserId).catch { emit(emptyList()) }
                    } else flowOf(emptyList())

                    val metaFlow = combine(
                        repository.observePatroEvents(currentUserId),
                        invitesFlow,
                        repository.observePlatformConfig(),
                        repository.observeWorkspaceSubscription(workspaceId),
                        combine(myPaysFlow, adminSubsFlow, adminPaysFlow) { a, b, c -> Triple(a, b, c) }
                    ) { events, invs, cfg, sub, payTriple ->
                            MetaStreamBundle(events, invs, cfg, sub, payTriple.first, payTriple.second, payTriple.third)
                        }

                        combine(
                            coreFlow,
                            extraFlow,
                            metaFlow,
                            settingsDataStore.themeFlow
                        ) { core, extra, meta, localTheme ->
                            val perms = when (role) {
                                UserRole.OWNER -> StaffPermissions.OWNER_FULL
                                UserRole.CUSTOMER -> StaffPermissions.CUSTOMER_NONE
                                UserRole.STAFF -> core.members.firstOrNull { it.memberUid == currentUserId }
                                    ?.toPermissions() ?: StaffPermissions()
                            }

                            val (customers, deliveries, payments) = scopeDataForRole(
                                profile = profile,
                                allCustomers = core.customers,
                                allDeliveries = core.deliveries,
                                allPayments = core.payments
                            )

                            val effectiveLanguage = AppLanguage.fromCode(profile.language)
                            val effectiveTheme = AppThemePreset.fromRaw(profile.appTheme.ifBlank { localTheme.name })
                            val appState = buildDashboardState(
                                profile = profile,
                                workspaceProfile = core.workspaceProfile,
                                language = effectiveLanguage,
                                themePreset = effectiveTheme,
                                isDeveloperAdmin = isAdmin,
                                permissions = perms,
                                customers = customers,
                                deliveries = deliveries,
                                payments = payments,
                                transactions = if (perms.canViewFinance) extra.transactions else emptyList(),
                                personalTransactions = extra.personalTransactions,
                                products = extra.products,
                                orders = extra.orders,
                                chatThreads = extra.chatThreads,
                                members = core.members,
                                patroEvents = meta.patroEvents,
                                invites = meta.invites,
                                platformConfig = meta.platformConfig,
                                subscription = meta.subscription,
                                mySubscriptionPayments = meta.myPayments,
                                adminSubscriptions = meta.adminSubscriptions,
                                adminSubscriptionPayments = meta.adminPayments
                            )
                        UiState.Success(DairySessionState.Active(appState)) as UiState<DairySessionState>
                    }
                }
            }
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing dairy data", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load dairy records"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private fun currentAppState(): DairyAppState? =
        ((uiState.value as? UiState.Success)?.data as? DairySessionState.Active)?.appState

    private fun currentWorkspaceId(): String =
        currentAppState()?.profile?.effectiveWorkspaceId ?: currentUserId

    private fun scopeDataForRole(
        profile: UserProfile,
        allCustomers: List<Customer>,
        allDeliveries: List<MilkDelivery>,
        allPayments: List<CustomerPayment>
    ): Triple<List<Customer>, List<MilkDelivery>, List<CustomerPayment>> {
        if (profile.userRole != UserRole.CUSTOMER) {
            return Triple(allCustomers, allDeliveries, allPayments)
        }
        val matched = if (profile.linkedCustomerId.isNotBlank()) {
            allCustomers.filter { it.id == profile.linkedCustomerId }
        } else allCustomers
        val allowedIds = matched.map { it.id }.toSet()
        return Triple(
            matched,
            allDeliveries.filter { it.customerId in allowedIds },
            allPayments.filter { it.customerId in allowedIds }
        )
    }

    private fun buildDashboardState(
        profile: UserProfile,
        workspaceProfile: UserProfile,
        language: AppLanguage,
        themePreset: AppThemePreset,
        isDeveloperAdmin: Boolean,
        permissions: StaffPermissions,
        customers: List<Customer>,
        deliveries: List<MilkDelivery>,
        payments: List<CustomerPayment>,
        transactions: List<FinanceTransaction>,
        personalTransactions: List<PersonalTransaction>,
        products: List<ProductItem>,
        orders: List<CustomerOrder>,
        chatThreads: List<ChatThread>,
        members: List<WorkspaceMember>,
        patroEvents: List<PatroCustomEvent>,
        invites: List<WorkspaceInvite>,
        platformConfig: PlatformConfig,
        subscription: WorkspaceSubscription?,
        mySubscriptionPayments: List<SubscriptionPayment>,
        adminSubscriptions: List<WorkspaceSubscription>,
        adminSubscriptionPayments: List<SubscriptionPayment>
    ): DairyAppState {
        val today = DairyFormat.todayDate()
        val monthPrefix = DairyFormat.currentMonthPrefix()

        val deliveriesByCustomer = deliveries.groupBy { it.customerId }
        val paymentsByCustomer = payments
            .filter { it.approvalStatus == PaymentApprovalStatus.CONFIRMED }
            .groupBy { it.customerId }

        val summaries = customers.map { c ->
            val custDeliveries = deliveriesByCustomer[c.id].orEmpty()
            val custPayments = paymentsByCustomer[c.id].orEmpty()
            CustomerBalanceSummary(
                customer = c,
                totalLitres = custDeliveries.sumOf { it.quantityLitres },
                morningLitres = custDeliveries.filter { it.deliveryShift == DeliveryShift.MORNING }.sumOf { it.quantityLitres },
                eveningLitres = custDeliveries.filter { it.deliveryShift == DeliveryShift.EVENING }.sumOf { it.quantityLitres },
                deliveryCount = custDeliveries.size,
                totalBilled = custDeliveries.sumOf { it.totalAmount },
                totalPaid = custPayments.sumOf { it.amount }
            )
        }

        val todayDeliveries = deliveries.filter { it.deliveryDate == today }
        val todayMorning = todayDeliveries.filter { it.deliveryShift == DeliveryShift.MORNING }.sumOf { it.quantityLitres }
        val todayEvening = todayDeliveries.filter { it.deliveryShift == DeliveryShift.EVENING }.sumOf { it.quantityLitres }

        val monthDeliveries = deliveries.filter { it.deliveryDate.startsWith(monthPrefix) }
        val monthPayments = payments.filter {
            it.paymentDate.startsWith(monthPrefix) && it.approvalStatus == PaymentApprovalStatus.CONFIRMED
        }
        val monthTransactions = transactions.filter { it.transactionDate.startsWith(monthPrefix) }
        val monthPersonal = personalTransactions.filter { it.transactionDate.startsWith(monthPrefix) }

        val last7Days = DairyFormat.lastNDays(7).map { day ->
            val dayDel = deliveries.filter { it.deliveryDate == day }
            DailyMilkSummary(
                date = day,
                morningLitres = dayDel.filter { it.deliveryShift == DeliveryShift.MORNING }.sumOf { it.quantityLitres },
                eveningLitres = dayDel.filter { it.deliveryShift == DeliveryShift.EVENING }.sumOf { it.quantityLitres }
            )
        }

        val activities = (
            deliveries.take(8).map { DairyActivity.DeliveryItem(it) } +
                payments.take(6).map { DairyActivity.PaymentItem(it) } +
                transactions.take(6).map { DairyActivity.FinanceItem(it) }
            ).sortedByDescending { it.sortKey }.take(10)

        return DairyAppState(
            profile = profile,
            workspaceProfile = workspaceProfile,
            language = language,
            themePreset = themePreset,
            isDeveloperAdmin = isDeveloperAdmin,
            permissions = permissions,
            customers = customers,
            deliveries = deliveries,
            payments = payments,
            transactions = transactions,
            personalTransactions = personalTransactions,
            products = products,
            orders = orders,
            chatThreads = chatThreads,
            members = members,
            patroEvents = patroEvents,
            invites = invites,
            platformConfig = platformConfig,
            subscription = subscription,
            mySubscriptionPayments = mySubscriptionPayments,
            adminSubscriptions = adminSubscriptions,
            adminSubscriptionPayments = adminSubscriptionPayments,
            customerSummaries = summaries,
            todayTotalLitres = todayMorning + todayEvening,
            todayMorningLitres = todayMorning,
            todayEveningLitres = todayEvening,
            todayDeliveriesCount = todayDeliveries.size,
            activeCustomersCount = customers.count { it.customerStatus == CustomerStatus.ACTIVE },
            currentMonthSalesAmount = monthDeliveries.sumOf { it.totalAmount },
            currentMonthCollectedAmount = monthPayments.sumOf { it.amount },
            totalOutstandingDue = summaries.sumOf { it.outstandingBalance },
            monthlyFinanceIncome = monthTransactions.filter { it.financeType == FinanceType.INCOME }.sumOf { it.amount },
            monthlyFinanceExpense = monthTransactions.filter { it.financeType == FinanceType.EXPENSE }.sumOf { it.amount },
            monthlyPersonalIncome = monthPersonal.filter { it.financeType == FinanceType.INCOME }.sumOf { it.amount },
            monthlyPersonalExpense = monthPersonal.filter { it.financeType == FinanceType.EXPENSE }.sumOf { it.amount },
            weeklyTrend = last7Days,
            recentActivities = activities
        )
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsDataStore.setLanguage(language)
            repository.updateLanguagePreference(language)
        }
    }

    fun setThemePreset(theme: AppThemePreset) {
        viewModelScope.launch {
            settingsDataStore.setTheme(theme)
            repository.updateThemePreference(theme)
        }
    }

    fun completeSignup(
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
        language: AppLanguage,
        theme: AppThemePreset = AppThemePreset.NAGARIK,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            settingsDataStore.setLanguage(language)
            settingsDataStore.setTheme(theme)
            val result = repository.completeRoleSignup(
                businessName = businessName,
                fullName = fullName,
                phone = phone,
                phoneVerified = phoneVerified,
                address = address,
                defaultPricePerLitre = defaultPrice,
                cowRatePerLitre = cowRate,
                buffaloRatePerLitre = buffaloRate,
                pureRatePerLitre = pureRate,
                selectedRole = role,
                inviteCode = inviteCode,
                language = language,
                themePreset = theme
            )
            result.onFailure { err ->
                if (err is InvalidInviteException) {
                    _feedback.tryEmit(FeedbackEvent.InvalidInvite)
                } else {
                    _feedback.tryEmit(FeedbackEvent.Message(err.localizedMessage ?: "Signup failed", isError = true))
                }
            }
            onComplete(result)
        }
    }

    fun bindPhoneToProfile(phone: String, verified: Boolean, successMsg: String) {
        viewModelScope.launch {
            val result = repository.updateUserPhone(phone, verified)
            emitResult(result, successMsg)
        }
    }

    fun saveProfile(
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        defaultPrice: Double,
        cowRate: Double,
        buffaloRate: Double,
        pureRate: Double,
        language: AppLanguage,
        theme: AppThemePreset,
        successMsg: String
    ) {
        viewModelScope.launch {
            settingsDataStore.setLanguage(language)
            settingsDataStore.setTheme(theme)
            val result = repository.saveProfile(
                businessName, ownerName, phone, address,
                defaultPrice, cowRate, buffaloRate, pureRate, language, theme
            )
            emitResult(result, successMsg)
        }
    }

    fun updateMemberPermissions(memberUid: String, perms: StaffPermissions, successMsg: String) {
        val ownerId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.updateMemberPermissions(ownerId, memberUid, perms)
            emitResult(result, successMsg)
        }
    }

    fun createInvite(
        businessName: String,
        role: UserRole,
        linkedCustomerId: String = "",
        linkedCustomerName: String = "",
        successMsg: String
    ) {
        viewModelScope.launch {
            val result = repository.createInvite(
                currentUserId, businessName, role, linkedCustomerId, linkedCustomerName
            ).map { Unit }
            emitResult(result, successMsg)
        }
    }

    fun deleteInvite(code: String, successMsg: String) {
        viewModelScope.launch {
            val result = repository.deleteInvite(code)
            emitResult(result, successMsg)
        }
    }

    fun saveCustomer(customer: Customer, isEdit: Boolean, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = if (isEdit) {
                repository.updateCustomer(workspaceId, customer)
            } else {
                repository.addCustomer(workspaceId, customer)
            }
            emitResult(result, successMsg)
        }
    }

    fun deleteCustomer(customerId: String, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.deleteCustomer(workspaceId, customerId)
            emitResult(result, successMsg)
        }
    }

    fun saveDelivery(delivery: MilkDelivery, isEdit: Boolean, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = if (isEdit) {
                repository.updateDelivery(workspaceId, delivery)
            } else {
                repository.addDelivery(workspaceId, delivery)
            }
            result.onSuccess {
                _feedback.tryEmit(FeedbackEvent.Message(successMsg))
            }.onFailure { err ->
                if (err is DuplicateDeliveryException) {
                    _feedback.tryEmit(FeedbackEvent.DuplicateDelivery)
                } else {
                    _feedback.tryEmit(FeedbackEvent.Message(err.localizedMessage ?: "Operation failed", isError = true))
                }
            }
        }
    }

    fun deleteDelivery(deliveryId: String, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.deleteDelivery(workspaceId, deliveryId)
            emitResult(result, successMsg)
        }
    }

    fun savePayment(payment: CustomerPayment, isEdit: Boolean, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = if (isEdit) {
                repository.updatePayment(workspaceId, payment)
            } else {
                repository.addPayment(workspaceId, payment)
            }
            emitResult(result, successMsg)
        }
    }

    fun deletePayment(paymentId: String, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.deletePayment(workspaceId, paymentId)
            emitResult(result, successMsg)
        }
    }

    fun saveTransaction(transaction: FinanceTransaction, isEdit: Boolean, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = if (isEdit) {
                repository.updateTransaction(workspaceId, transaction)
            } else {
                repository.addTransaction(workspaceId, transaction)
            }
            emitResult(result, successMsg)
        }
    }

    fun deleteTransaction(transactionId: String, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.deleteTransaction(workspaceId, transactionId)
            emitResult(result, successMsg)
        }
    }

    fun savePersonalTransaction(transaction: PersonalTransaction, isEdit: Boolean, successMsg: String) {
        viewModelScope.launch {
            val result = if (isEdit) {
                repository.updatePersonalTransaction(currentUserId, transaction)
            } else {
                repository.addPersonalTransaction(currentUserId, transaction)
            }
            emitResult(result, successMsg)
        }
    }

    fun deletePersonalTransaction(txId: String, successMsg: String) {
        viewModelScope.launch {
            val result = repository.deletePersonalTransaction(currentUserId, txId)
            emitResult(result, successMsg)
        }
    }

    // Store & Cart
    fun saveProduct(product: ProductItem, isEdit: Boolean, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.saveProduct(workspaceId, product, isEdit)
            emitResult(result, successMsg)
        }
    }

    fun deleteProduct(productId: String, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.deleteProduct(workspaceId, productId)
            emitResult(result, successMsg)
        }
    }

    fun addToCart(product: ProductItem) {
        _cart.update { items ->
            val existing = items.firstOrNull { it.product.id == product.id }
            if (existing != null) {
                items.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it }
            } else {
                items + CartLineItem(product = product, quantity = 1)
            }
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        _cart.update { items ->
            items.mapNotNull { line ->
                if (line.product.id == productId) {
                    val next = line.quantity + delta
                    if (next <= 0) null else line.copy(quantity = next)
                } else line
            }
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun placeOrder(
        itemsSummary: String,
        totalAmount: Double,
        fulfillmentType: FulfillmentType,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        notes: String,
        clearCartAfter: Boolean,
        successMsg: String
    ) {
        val state = currentAppState() ?: return
        val cust = state.myCustomerRecord
        val customerId = state.profile.linkedCustomerId.ifBlank { cust?.id ?: currentUserId }
        val order = CustomerOrder(
            userId = state.profile.effectiveWorkspaceId,
            customerId = customerId,
            customerAuthUid = currentUserId,
            customerName = state.profile.ownerName.ifBlank { cust?.name ?: "Customer" },
            itemsSummary = itemsSummary,
            totalAmount = totalAmount,
            fulfillmentType = fulfillmentType.name,
            deliveryAddress = deliveryAddress,
            paymentMethod = paymentMethod.name,
            paymentStatus = if (paymentReference.isNotBlank()) OrderPaymentStatus.PAID.name else OrderPaymentStatus.PENDING.name,
            paymentReference = paymentReference,
            orderStatus = OrderStatus.PENDING.name,
            notes = notes
        )
        viewModelScope.launch {
            val result = repository.createOrder(state.profile.effectiveWorkspaceId, order)
            result.onSuccess {
                if (clearCartAfter) _cart.value = emptyList()
            }
            emitResult(result, successMsg)
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus, paymentStatus: OrderPaymentStatus?, successMsg: String) {
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            val result = repository.updateOrderStatus(workspaceId, orderId, status, paymentStatus)
            emitResult(result, successMsg)
        }
    }

    // Chat
    fun selectChatThread(threadId: String) {
        _activeChatThreadId.value = threadId
    }

    fun sendChatMessage(customerId: String, customerName: String, customerAuthUid: String, text: String) {
        val state = currentAppState() ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val result = repository.sendChatMessage(
                workspaceId = state.profile.effectiveWorkspaceId,
                customerId = customerId,
                customerAuthUid = customerAuthUid,
                customerName = customerName,
                senderName = state.profile.ownerName.ifBlank { "Gorus" },
                senderRole = state.profile.userRole,
                text = clean
            )
            result.onFailure { err ->
                _feedback.tryEmit(FeedbackEvent.Message(err.localizedMessage ?: "Failed to send message", isError = true))
            }
        }
    }

    // Patro Events
    fun savePatroEvent(event: PatroCustomEvent, successMsg: String) {
        viewModelScope.launch {
            val result = repository.savePatroEvent(currentUserId, event)
            emitResult(result, successMsg)
        }
    }

    fun deletePatroEvent(eventId: String, successMsg: String) {
        viewModelScope.launch {
            val result = repository.deletePatroEvent(currentUserId, eventId)
            emitResult(result, successMsg)
        }
    }

    // Subscriptions & Admin
    fun submitSubscriptionPayment(
        amountNpr: Double,
        months: Int,
        method: PaymentMethod,
        reference: String,
        notes: String,
        successMsg: String
    ) {
        val state = currentAppState() ?: return
        viewModelScope.launch {
            val result = repository.submitSubscriptionPayment(
                workspaceId = state.profile.effectiveWorkspaceId,
                businessName = state.profile.businessName,
                amountNpr = amountNpr,
                months = months,
                method = method,
                reference = reference,
                notes = notes
            )
            emitResult(result, successMsg)
        }
    }

    fun savePlatformConfig(config: PlatformConfig, successMsg: String) {
        viewModelScope.launch {
            val result = repository.savePlatformConfig(config)
            emitResult(result, successMsg)
        }
    }

    fun adminUpdateSubscription(
        workspaceId: String,
        status: SubscriptionStatus,
        paidUntilMs: Long,
        customMonthlyPriceNpr: Double?,
        disabledFeatures: List<String>,
        successMsg: String
    ) {
        viewModelScope.launch {
            val result = repository.adminUpdateSubscription(
                workspaceId, status, paidUntilMs, customMonthlyPriceNpr, disabledFeatures
            )
            emitResult(result, successMsg)
        }
    }

    fun adminReviewSubscriptionPayment(payment: SubscriptionPayment, approved: Boolean, successMsg: String) {
        viewModelScope.launch {
            val result = repository.adminReviewSubscriptionPayment(payment, approved)
            emitResult(result, successMsg)
        }
    }

    // Firebase AI Logic Actions
    fun runAiAssistantCommand(utterance: String) {
        val state = currentAppState() ?: return
        val clean = utterance.trim()
        if (clean.isEmpty()) return

        viewModelScope.launch {
            _aiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response: AiAssistantResponse = GorusAiService.runAssistantCommand(
                    utterance = clean,
                    role = state.profile.userRole,
                    customerNames = state.customers.map { it.name },
                    language = state.language
                )
                _aiState.update {
                    it.copy(
                        isLoading = false,
                        lastReply = response.replyText,
                        pendingActions = response.actions
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI assistant timed out", e)
                _aiState.update { it.copy(isLoading = false, error = "AI request timed out. Please try again.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant failed", e)
                _aiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "AI assistant failed.") }
            }
        }
    }

    fun parseVoiceLedger(utterance: String, scope: FinanceScope) {
        val state = currentAppState() ?: return
        val clean = utterance.trim()
        if (clean.isEmpty()) return

        viewModelScope.launch {
            _aiState.update { it.copy(isLoading = true, error = null, ledgerScope = scope) }
            try {
                val (summary, drafts) = GorusAiService.parseVoiceLedger(
                    utterance = clean,
                    isPersonalScope = scope == FinanceScope.PERSONAL,
                    language = state.language
                )
                _aiState.update {
                    it.copy(
                        isLoading = false,
                        lastReply = summary,
                        ledgerDrafts = drafts
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice ledger parse timed out", e)
                _aiState.update { it.copy(isLoading = false, error = "Voice parsing timed out. Please try again.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice ledger parse failed", e)
                _aiState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Could not parse voice entries.") }
            }
        }
    }

    fun commitLedgerDrafts(scope: FinanceScope, successMsg: String) {
        val drafts = _aiState.value.ledgerDrafts
        if (drafts.isEmpty()) return
        val today = DairyFormat.todayDate()
        val workspaceId = currentWorkspaceId()
        viewModelScope.launch {
            var anyFailed = false
            for (d in drafts) {
                val fType = FinanceType.fromRaw(d.type)
                val res = if (scope == FinanceScope.PERSONAL) {
                    val tx = PersonalTransaction(
                        type = fType.name,
                        category = PersonalFinanceCategory.fromRaw(d.category, fType).name,
                        title = d.title,
                        amount = d.amount,
                        transactionDate = today,
                        source = "VOICE_AI",
                        notes = d.notes
                    )
                    repository.addPersonalTransaction(currentUserId, tx)
                } else {
                    val tx = FinanceTransaction(
                        type = fType.name,
                        category = FinanceCategory.fromRaw(d.category, fType).name,
                        title = d.title,
                        amount = d.amount,
                        transactionDate = today,
                        source = "VOICE_AI",
                        notes = d.notes
                    )
                    repository.addTransaction(workspaceId, tx)
                }
                if (res.isFailure) anyFailed = true
            }
            _aiState.update { it.copy(ledgerDrafts = emptyList()) }
            if (!anyFailed) {
                _feedback.tryEmit(FeedbackEvent.Message(successMsg))
            }
        }
    }

    fun removeLedgerDraft(index: Int) {
        _aiState.update { st ->
            st.copy(ledgerDrafts = st.ledgerDrafts.filterIndexed { i, _ -> i != index })
        }
    }

    fun executePendingAiAction(action: AiActionDraft, successMsg: String) {
        val state = currentAppState() ?: return
        val today = DairyFormat.todayDate()
        viewModelScope.launch {
            val res: Result<Unit> = when (action.actionType) {
                "ADD_CUSTOMER" -> {
                    val cust = Customer(
                        name = action.customerName.ifBlank { "Customer" },
                        phone = action.phone.ifBlank { "9800000000" },
                        ratePerLitre = action.ratePerLitre.takeIf { it > 0 } ?: state.profile.defaultPricePerLitre,
                        registrationDate = today
                    )
                    repository.addCustomer(state.profile.effectiveWorkspaceId, cust)
                }
                "LOG_DELIVERY" -> {
                    val cust = state.customers.firstOrNull {
                        it.name.contains(action.customerName, ignoreCase = true)
                    }
                    if (cust == null) {
                        Result.failure(IllegalArgumentException("Customer '${action.customerName}' not found"))
                    } else {
                        val mType = MilkType.fromRaw(action.milkType)
                        val qty = action.quantityLitres.takeIf { it > 0 } ?: 1.0
                        val rate = action.ratePerLitre.takeIf { it > 0 } ?: cust.rateFor(mType, state.workspaceProfile)
                        val delivery = MilkDelivery(
                            customerId = cust.id,
                            customerName = cust.name,
                            deliveryDate = today,
                            shift = DeliveryShift.fromRaw(action.shift).name,
                            milkType = mType.name,
                            quantityLitres = qty,
                            ratePerLitre = rate,
                            totalAmount = kotlin.math.round(qty * rate * 100.0) / 100.0,
                            notes = action.notes
                        )
                        repository.addDelivery(state.profile.effectiveWorkspaceId, delivery)
                    }
                }
                "RECORD_PAYMENT" -> {
                    val cust = state.customers.firstOrNull {
                        it.name.contains(action.customerName, ignoreCase = true)
                    }
                    if (cust == null || action.amount <= 0.0) {
                        Result.failure(IllegalArgumentException("Invalid customer or payment amount"))
                    } else {
                        val pay = CustomerPayment(
                            customerId = cust.id,
                            customerName = cust.name,
                            amount = action.amount,
                            paymentDate = today,
                            method = PaymentMethod.fromRaw(action.method).name,
                            notes = action.notes
                        )
                        repository.addPayment(state.profile.effectiveWorkspaceId, pay)
                    }
                }
                "ADD_TRANSACTION" -> {
                    val fType = FinanceType.fromRaw(action.financeType)
                    val tx = FinanceTransaction(
                        type = fType.name,
                        category = FinanceCategory.fromRaw(action.category, fType).name,
                        title = action.title.ifBlank { action.category },
                        amount = action.amount.takeIf { it > 0 } ?: 100.0,
                        transactionDate = today,
                        source = "VOICE_AI",
                        notes = action.notes
                    )
                    repository.addTransaction(state.profile.effectiveWorkspaceId, tx)
                }
                "ADD_PERSONAL_TRANSACTION" -> {
                    val fType = FinanceType.fromRaw(action.financeType)
                    val tx = PersonalTransaction(
                        type = fType.name,
                        category = PersonalFinanceCategory.fromRaw(action.category, fType).name,
                        title = action.title.ifBlank { action.category },
                        amount = action.amount.takeIf { it > 0 } ?: 100.0,
                        transactionDate = today,
                        source = "VOICE_AI",
                        notes = action.notes
                    )
                    repository.addPersonalTransaction(currentUserId, tx)
                }
                else -> Result.success(Unit)
            }
            _aiState.update { st -> st.copy(pendingActions = st.pendingActions.filterNot { it == action }) }
            emitResult(res, successMsg)
        }
    }

    fun clearAiMessages() {
        _aiState.update { AiPanelState() }
    }

    private fun emitResult(result: Result<Unit>, successMsg: String) {
        result.onSuccess {
            _feedback.tryEmit(FeedbackEvent.Message(successMsg))
        }.onFailure { err ->
            _feedback.tryEmit(FeedbackEvent.Message(err.localizedMessage ?: "Operation failed", isError = true))
        }
    }

    private data class CoreStreamBundle(
        val workspaceProfile: UserProfile,
        val customers: List<Customer>,
        val deliveries: List<MilkDelivery>,
        val payments: List<CustomerPayment>,
        val members: List<WorkspaceMember>
    )

    private data class ExtraStreamBundle(
        val transactions: List<FinanceTransaction>,
        val personalTransactions: List<PersonalTransaction>,
        val products: List<ProductItem>,
        val orders: List<CustomerOrder>,
        val chatThreads: List<ChatThread>
    )

    private data class MetaStreamBundle(
        val patroEvents: List<PatroCustomEvent>,
        val invites: List<WorkspaceInvite>,
        val platformConfig: PlatformConfig,
        val subscription: WorkspaceSubscription?,
        val myPayments: List<SubscriptionPayment>,
        val adminSubscriptions: List<WorkspaceSubscription>,
        val adminPayments: List<SubscriptionPayment>
    )

    private companion object {
        const val TAG = "DairyViewModel"
    }
}
