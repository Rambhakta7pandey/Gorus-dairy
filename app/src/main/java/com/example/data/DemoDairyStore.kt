package com.example.data

import com.example.model.AppLanguage
import com.example.model.AppThemePreset
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Customer
import com.example.model.CustomerOrder
import com.example.model.CustomerPayment
import com.example.model.CustomerStatus
import com.example.model.DeliveryShift
import com.example.model.DeliveryShiftPreference
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.FinanceType
import com.example.model.FulfillmentType
import com.example.model.MilkDelivery
import com.example.model.MilkType
import com.example.model.OrderPaymentStatus
import com.example.model.OrderStatus
import com.example.model.PatroCustomEvent
import com.example.model.PaymentMethod
import com.example.model.PersonalFinanceCategory
import com.example.model.PersonalTransaction
import com.example.model.PlatformConfig
import com.example.model.ProductCategory
import com.example.model.ProductItem
import com.example.model.StaffPermissions
import com.example.model.SubscriptionPayment
import com.example.model.SubscriptionPaymentStatus
import com.example.model.SubscriptionStatus
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.WorkspaceInvite
import com.example.model.WorkspaceMember
import com.example.model.WorkspaceSubscription
import com.example.model.normalizePhoneKey
import com.example.util.DairyFormat
import com.example.util.NepaliPatro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * In-memory interactive workspace used only when the user explicitly selects
 * "Try Demo Preview" before signing in. Keeps real Firestore data untouched.
 */
class DemoDairyStore(initialLanguage: AppLanguage = AppLanguage.ENGLISH) {
    private val days = DairyFormat.lastNDays(5)
    private val today = days.lastOrNull() ?: DairyFormat.todayDate()
    private val yesterday = days.getOrNull(days.size - 2) ?: today
    private val twoDaysAgo = days.getOrNull(days.size - 3) ?: yesterday

    private val _profile = MutableStateFlow(
        UserProfile(
            id = DEMO_OWNER_UID,
            userId = DEMO_OWNER_UID,
            workspaceId = DEMO_OWNER_UID,
            role = UserRole.OWNER.name,
            businessName = "Gorus",
            ownerName = "Ram Thapa",
            phone = "+9779841000000",
            phoneNormalized = "9841000000",
            phoneVerified = true,
            address = "Lalitpur, Nepal",
            defaultPricePerLitre = 110.0,
            cowRatePerLitre = 105.0,
            buffaloRatePerLitre = 125.0,
            pureRatePerLitre = 150.0,
            language = initialLanguage.code,
            appTheme = AppThemePreset.NAGARIK.name
        )
    )
    val profile = _profile.asStateFlow()

    private val _customers = MutableStateFlow(
        listOf(
            Customer(
                id = "demo_c1",
                userId = DEMO_OWNER_UID,
                name = "Sita Sharma",
                phone = "+9779841223344",
                phoneNormalized = "9841223344",
                address = "Patan Dhoka",
                notes = "Morning 2L Cow Milk",
                ratePerLitre = 105.0,
                cowRatePerLitre = 105.0,
                buffaloRatePerLitre = 125.0,
                pureRatePerLitre = 150.0,
                preferredShift = DeliveryShiftPreference.MORNING.name,
                preferredMilkType = MilkType.COW.name,
                status = CustomerStatus.ACTIVE.name,
                registrationDate = twoDaysAgo
            ),
            Customer(
                id = "demo_c2",
                userId = DEMO_OWNER_UID,
                name = "Hari Gurung",
                phone = "+9779851112233",
                phoneNormalized = "9851112233",
                address = "Jhamsikhel",
                notes = "Buffalo milk",
                ratePerLitre = 125.0,
                cowRatePerLitre = 105.0,
                buffaloRatePerLitre = 125.0,
                pureRatePerLitre = 155.0,
                preferredShift = DeliveryShiftPreference.BOTH.name,
                preferredMilkType = MilkType.BUFFALO.name,
                status = CustomerStatus.ACTIVE.name,
                registrationDate = twoDaysAgo
            ),
            Customer(
                id = "demo_c3",
                userId = DEMO_OWNER_UID,
                name = "Kamala Adhikari",
                phone = "+9779803334455",
                phoneNormalized = "9803334455",
                address = "Kupondole",
                ratePerLitre = 150.0,
                pureRatePerLitre = 150.0,
                preferredShift = DeliveryShiftPreference.EVENING.name,
                preferredMilkType = MilkType.PURE.name,
                status = CustomerStatus.ACTIVE.name,
                registrationDate = yesterday
            )
        )
    )
    val customers = _customers.asStateFlow()

    private val _deliveries = MutableStateFlow(
        listOf(
            MilkDelivery(
                id = "demo_d1",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c1",
                customerName = "Sita Sharma",
                deliveryDate = today,
                shift = DeliveryShift.MORNING.name,
                milkType = MilkType.COW.name,
                quantityLitres = 2.0,
                ratePerLitre = 105.0,
                totalAmount = 210.0
            ),
            MilkDelivery(
                id = "demo_d2",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c2",
                customerName = "Hari Gurung",
                deliveryDate = today,
                shift = DeliveryShift.MORNING.name,
                milkType = MilkType.BUFFALO.name,
                quantityLitres = 3.5,
                ratePerLitre = 125.0,
                totalAmount = 437.5
            ),
            MilkDelivery(
                id = "demo_d3",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c1",
                customerName = "Sita Sharma",
                deliveryDate = yesterday,
                shift = DeliveryShift.MORNING.name,
                milkType = MilkType.COW.name,
                quantityLitres = 2.0,
                ratePerLitre = 105.0,
                totalAmount = 210.0
            ),
            MilkDelivery(
                id = "demo_d4",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c3",
                customerName = "Kamala Adhikari",
                deliveryDate = twoDaysAgo,
                shift = DeliveryShift.EVENING.name,
                milkType = MilkType.PURE.name,
                quantityLitres = 2.5,
                ratePerLitre = 150.0,
                totalAmount = 375.0
            )
        )
    )
    val deliveries = _deliveries.asStateFlow()

    private val _payments = MutableStateFlow(
        listOf(
            CustomerPayment(
                id = "demo_p1",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c1",
                customerName = "Sita Sharma",
                amount = 300.0,
                paymentDate = yesterday,
                method = PaymentMethod.CASH.name
            ),
            CustomerPayment(
                id = "demo_p2",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c2",
                customerName = "Hari Gurung",
                amount = 500.0,
                paymentDate = today,
                method = PaymentMethod.ESEWA.name,
                reference = "ESW-7741"
            )
        )
    )
    val payments = _payments.asStateFlow()

    private val _transactions = MutableStateFlow(
        listOf(
            FinanceTransaction(
                id = "demo_t1",
                userId = DEMO_OWNER_UID,
                type = FinanceType.INCOME.name,
                category = FinanceCategory.MILK_SALES.name,
                title = "Counter Milk Sales",
                amount = 1850.0,
                transactionDate = today
            ),
            FinanceTransaction(
                id = "demo_t2",
                userId = DEMO_OWNER_UID,
                type = FinanceType.EXPENSE.name,
                category = FinanceCategory.DANA_PITHO.name,
                title = "Dana Pitho (2 Sacks)",
                amount = 3400.0,
                transactionDate = yesterday
            ),
            FinanceTransaction(
                id = "demo_t3",
                userId = DEMO_OWNER_UID,
                type = FinanceType.EXPENSE.name,
                category = FinanceCategory.GHAS.name,
                title = "Green Ghas / Fodder",
                amount = 950.0,
                transactionDate = today
            )
        )
    )
    val transactions = _transactions.asStateFlow()

    private val _personalTransactions = MutableStateFlow(
        listOf(
            PersonalTransaction(
                id = "demo_pt1",
                userId = DEMO_OWNER_UID,
                type = FinanceType.EXPENSE.name,
                category = PersonalFinanceCategory.SCHOOL_FEES.name,
                title = "Children School Monthly Fee",
                amount = 4500.0,
                transactionDate = yesterday
            ),
            PersonalTransaction(
                id = "demo_pt2",
                userId = DEMO_OWNER_UID,
                type = FinanceType.EXPENSE.name,
                category = PersonalFinanceCategory.VEGETABLES.name,
                title = "Fresh Vegetables & Kitchen",
                amount = 650.0,
                transactionDate = today
            )
        )
    )
    val personalTransactions = _personalTransactions.asStateFlow()

    private val _products = MutableStateFlow(
        listOf(
            ProductItem(
                id = "demo_prod1",
                userId = DEMO_OWNER_UID,
                name = "Pure Farm Cow Ghee (गाईको शुद्ध घ्यू)",
                category = ProductCategory.GHEE.name,
                description = "Traditional churned A2 cow ghee from farm.",
                price = 1350.0,
                unit = "Kg",
                available = true,
                deliveryAvailable = true,
                visibleToIds = listOf("ALL")
            ),
            ProductItem(
                id = "demo_prod2",
                userId = DEMO_OWNER_UID,
                name = "Fresh Farm Paneer (ताजा पनिर)",
                category = ProductCategory.PANEER.name,
                description = "Soft fresh paneer prepared every morning.",
                price = 850.0,
                unit = "Kg",
                available = true,
                deliveryAvailable = true,
                visibleToIds = listOf("ALL")
            ),
            ProductItem(
                id = "demo_prod3",
                userId = DEMO_OWNER_UID,
                name = "Organic Cow Dung Compost (गाईको मल)",
                category = ProductCategory.COW_DUNG.name,
                description = "Aged organic farm manure sack for garden & kitchen farming (Pickup at farm).",
                price = 250.0,
                unit = "Sack",
                available = true,
                deliveryAvailable = false,
                visibleToIds = listOf("ALL")
            )
        )
    )
    val products = _products.asStateFlow()

    private val _orders = MutableStateFlow(
        listOf(
            CustomerOrder(
                id = "demo_ord1",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c1",
                customerAuthUid = "demo_c1",
                customerName = "Sita Sharma",
                itemsSummary = "1x Pure Farm Cow Ghee",
                totalAmount = 1350.0,
                fulfillmentType = FulfillmentType.DELIVERY.name,
                deliveryAddress = "Patan Dhoka",
                paymentMethod = PaymentMethod.ESEWA.name,
                paymentStatus = OrderPaymentStatus.PAID.name,
                orderStatus = OrderStatus.CONFIRMED.name
            )
        )
    )
    val orders = _orders.asStateFlow()

    private val _chatThreads = MutableStateFlow(
        listOf(
            ChatThread(
                id = "demo_c1",
                userId = DEMO_OWNER_UID,
                customerId = "demo_c1",
                customerAuthUid = "demo_c1",
                customerName = "Sita Sharma",
                lastMessage = "Bholi bihana 2 litre cow milk pathaunu hola.",
                lastSenderRole = UserRole.CUSTOMER.name
            )
        )
    )
    val chatThreads = _chatThreads.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        mapOf(
            "demo_c1" to listOf(
                ChatMessage(
                    id = "m1",
                    userId = DEMO_OWNER_UID,
                    threadId = "demo_c1",
                    customerId = "demo_c1",
                    customerAuthUid = "demo_c1",
                    senderUid = "demo_c1",
                    senderName = "Sita Sharma",
                    senderRole = UserRole.CUSTOMER.name,
                    text = "Namaste! Bholi bihana 2 litre cow milk pathaunu hola."
                ),
                ChatMessage(
                    id = "m2",
                    userId = DEMO_OWNER_UID,
                    threadId = "demo_c1",
                    customerId = "demo_c1",
                    customerAuthUid = "demo_c1",
                    senderUid = DEMO_OWNER_UID,
                    senderName = "Ram Thapa",
                    senderRole = UserRole.OWNER.name,
                    text = "Hunchha Sita ji, bihana 6:30 baje tira puginchha."
                )
            )
        )
    )
    val chatMessages = _chatMessages.asStateFlow()

    private val _members = MutableStateFlow(
        listOf(
            WorkspaceMember(
                id = "demo_staff1",
                memberUid = "demo_staff1",
                ownerId = DEMO_OWNER_UID,
                inviteCode = "DEMO24",
                role = UserRole.STAFF.name,
                displayName = "Bikash KC",
                phone = "+9779801122334",
                canManageCustomers = true,
                canLogDeliveries = true,
                canRecordPayments = true,
                canManageProducts = true,
                canViewFinance = false,
                canViewReports = true,
                canChatCustomers = true
            )
        )
    )
    val members = _members.asStateFlow()

    private val _patroEvents = MutableStateFlow(
        listOf(
            PatroCustomEvent(
                id = "demo_ev1",
                userId = DEMO_OWNER_UID,
                bsYear = NepaliPatro.todayBs().year,
                bsMonth = NepaliPatro.todayBs().month,
                bsDay = NepaliPatro.todayBs().day,
                adDate = today,
                title = "Vet Vitamin & Checkup",
                notes = "Morning checkup for milking cows"
            )
        )
    )
    val patroEvents = _patroEvents.asStateFlow()

    private val _subscription = MutableStateFlow(
        WorkspaceSubscription(
            id = DEMO_OWNER_UID,
            workspaceId = DEMO_OWNER_UID,
            ownerId = DEMO_OWNER_UID,
            ownerName = "Ram Thapa",
            businessName = "Gorus",
            status = SubscriptionStatus.TRIAL.name,
            trialEndsAtMs = System.currentTimeMillis() + 29L * 86_400_000L,
            paidUntilMs = 0L
        )
    )
    val subscription = _subscription.asStateFlow()

    private val _platformConfig = MutableStateFlow(PlatformConfig())
    val platformConfig = _platformConfig.asStateFlow()

    private val _subscriptionPayments = MutableStateFlow<List<SubscriptionPayment>>(emptyList())
    val subscriptionPayments = _subscriptionPayments.asStateFlow()

    private val _invites = MutableStateFlow(
        listOf(
            WorkspaceInvite(
                id = "DEMO24",
                code = "DEMO24",
                ownerId = DEMO_OWNER_UID,
                businessName = "Gorus",
                role = UserRole.STAFF.name
            )
        )
    )
    val invites = _invites.asStateFlow()

    fun updateLanguage(language: AppLanguage) {
        _profile.update { it.copy(language = language.code) }
    }

    fun updateTheme(theme: AppThemePreset) {
        _profile.update { it.copy(appTheme = theme.name) }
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
        theme: AppThemePreset
    ): Result<Unit> {
        _profile.update {
            it.copy(
                businessName = businessName.trim().ifBlank { "Gorus" },
                ownerName = ownerName.trim().ifBlank { "Dairy Manager" },
                phone = phone.trim(),
                phoneNormalized = normalizePhoneKey(phone),
                address = address.trim(),
                defaultPricePerLitre = defaultPrice.coerceIn(1.0, 10000.0),
                cowRatePerLitre = cowRate.coerceIn(1.0, 10000.0),
                buffaloRatePerLitre = buffaloRate.coerceIn(1.0, 10000.0),
                pureRatePerLitre = pureRate.coerceIn(1.0, 10000.0),
                language = language.code,
                appTheme = theme.name
            )
        }
        return Result.success(Unit)
    }

    fun updateMemberPermissions(memberUid: String, perms: StaffPermissions): Result<Unit> {
        _members.update { list ->
            list.map {
                if (it.memberUid == memberUid) {
                    it.copy(
                        canManageCustomers = perms.canManageCustomers,
                        canLogDeliveries = perms.canLogDeliveries,
                        canRecordPayments = perms.canRecordPayments,
                        canManageProducts = perms.canManageProducts,
                        canViewFinance = perms.canViewFinance,
                        canViewReports = perms.canViewReports,
                        canChatCustomers = perms.canChatCustomers
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    fun saveCustomer(customer: Customer, isEdit: Boolean): Result<Unit> {
        val norm = normalizePhoneKey(customer.phone)
        _customers.update { current ->
            if (isEdit) {
                current.map { if (it.id == customer.id) customer.copy(phoneNormalized = norm) else it }
            } else {
                val existing = if (norm.length >= 7) current.firstOrNull { normalizePhoneKey(it.phone) == norm } else null
                if (existing != null) {
                    current.map {
                        if (it.id == existing.id) {
                            customer.copy(id = existing.id, userId = DEMO_OWNER_UID, phoneNormalized = norm)
                        } else it
                    }
                } else {
                    listOf(
                        customer.copy(
                            id = "demo_c_${UUID.randomUUID().toString().take(6)}",
                            userId = DEMO_OWNER_UID,
                            phoneNormalized = norm
                        )
                    ) + current
                }
            }
        }
        return Result.success(Unit)
    }

    fun deleteCustomer(customerId: String): Result<Unit> {
        _customers.update { it.filterNot { c -> c.id == customerId } }
        return Result.success(Unit)
    }

    fun saveDelivery(delivery: MilkDelivery, isEdit: Boolean): Result<Unit> {
        val dup = _deliveries.value.any {
            it.id != delivery.id &&
                it.customerId == delivery.customerId &&
                it.deliveryDate == delivery.deliveryDate &&
                it.deliveryShift == delivery.deliveryShift
        }
        if (dup) return Result.failure(DuplicateDeliveryException())

        _deliveries.update { current ->
            if (isEdit) {
                current.map { if (it.id == delivery.id) delivery else it }
            } else {
                listOf(delivery.copy(id = "demo_d_${UUID.randomUUID().toString().take(6)}", userId = DEMO_OWNER_UID)) + current
            }
        }
        return Result.success(Unit)
    }

    fun deleteDelivery(deliveryId: String): Result<Unit> {
        _deliveries.update { it.filterNot { d -> d.id == deliveryId } }
        return Result.success(Unit)
    }

    fun savePayment(payment: CustomerPayment, isEdit: Boolean): Result<Unit> {
        _payments.update { current ->
            if (isEdit) {
                current.map { if (it.id == payment.id) payment else it }
            } else {
                listOf(payment.copy(id = "demo_p_${UUID.randomUUID().toString().take(6)}", userId = DEMO_OWNER_UID)) + current
            }
        }
        return Result.success(Unit)
    }

    fun deletePayment(paymentId: String): Result<Unit> {
        _payments.update { it.filterNot { p -> p.id == paymentId } }
        return Result.success(Unit)
    }

    fun saveTransaction(tx: FinanceTransaction, isEdit: Boolean): Result<Unit> {
        _transactions.update { current ->
            if (isEdit) {
                current.map { if (it.id == tx.id) tx else it }
            } else {
                listOf(tx.copy(id = "demo_t_${UUID.randomUUID().toString().take(6)}", userId = DEMO_OWNER_UID)) + current
            }
        }
        return Result.success(Unit)
    }

    fun deleteTransaction(txId: String): Result<Unit> {
        _transactions.update { it.filterNot { t -> t.id == txId } }
        return Result.success(Unit)
    }

    fun savePersonalTransaction(tx: PersonalTransaction, isEdit: Boolean): Result<Unit> {
        _personalTransactions.update { current ->
            if (isEdit) {
                current.map { if (it.id == tx.id) tx else it }
            } else {
                listOf(tx.copy(id = "demo_pt_${UUID.randomUUID().toString().take(6)}", userId = DEMO_OWNER_UID)) + current
            }
        }
        return Result.success(Unit)
    }

    fun deletePersonalTransaction(txId: String): Result<Unit> {
        _personalTransactions.update { it.filterNot { t -> t.id == txId } }
        return Result.success(Unit)
    }

    fun saveProduct(product: ProductItem, isEdit: Boolean): Result<Unit> {
        _products.update { current ->
            if (isEdit && product.id.isNotBlank()) {
                current.map { if (it.id == product.id) product else it }
            } else {
                listOf(product.copy(id = "demo_prod_${UUID.randomUUID().toString().take(6)}", userId = DEMO_OWNER_UID)) + current
            }
        }
        return Result.success(Unit)
    }

    fun deleteProduct(productId: String): Result<Unit> {
        _products.update { it.filterNot { p -> p.id == productId } }
        return Result.success(Unit)
    }

    fun createOrder(order: CustomerOrder): Result<Unit> {
        val created = order.copy(id = "demo_ord_${UUID.randomUUID().toString().take(6)}", userId = DEMO_OWNER_UID)
        _orders.update { listOf(created) + it }
        return Result.success(Unit)
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus, paymentStatus: OrderPaymentStatus?): Result<Unit> {
        _orders.update { list ->
            list.map {
                if (it.id == orderId) {
                    it.copy(
                        orderStatus = status.name,
                        paymentStatus = paymentStatus?.name ?: it.paymentStatus
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    fun sendChatMessage(customerId: String, customerName: String, senderName: String, role: UserRole, text: String): Result<Unit> {
        val msg = ChatMessage(
            id = "m_${UUID.randomUUID().toString().take(6)}",
            userId = DEMO_OWNER_UID,
            threadId = customerId,
            customerId = customerId,
            customerAuthUid = customerId,
            senderUid = DEMO_OWNER_UID,
            senderName = senderName,
            senderRole = role.name,
            text = text.trim()
        )
        _chatMessages.update { map ->
            val current = map[customerId].orEmpty()
            map + (customerId to (current + msg))
        }
        _chatThreads.update { list ->
            val updated = ChatThread(
                id = customerId,
                userId = DEMO_OWNER_UID,
                customerId = customerId,
                customerAuthUid = customerId,
                customerName = customerName,
                lastMessage = text.trim(),
                lastSenderRole = role.name
            )
            listOf(updated) + list.filterNot { it.customerId == customerId }
        }
        return Result.success(Unit)
    }

    fun savePatroEvent(event: PatroCustomEvent): Result<Unit> {
        _patroEvents.update {
            listOf(event.copy(id = "demo_ev_${UUID.randomUUID().toString().take(6)}", userId = DEMO_OWNER_UID)) + it
        }
        return Result.success(Unit)
    }

    fun deletePatroEvent(eventId: String): Result<Unit> {
        _patroEvents.update { it.filterNot { e -> e.id == eventId } }
        return Result.success(Unit)
    }

    fun submitSubscriptionPayment(
        amountNpr: Double,
        months: Int,
        method: PaymentMethod,
        reference: String,
        notes: String
    ): Result<Unit> {
        val pay = SubscriptionPayment(
            id = "demo_sp_${UUID.randomUUID().toString().take(6)}",
            workspaceId = DEMO_OWNER_UID,
            ownerId = DEMO_OWNER_UID,
            businessName = _profile.value.businessName,
            amountNpr = amountNpr,
            months = months,
            method = method.name,
            reference = reference,
            notes = notes,
            status = SubscriptionPaymentStatus.PENDING.name
        )
        _subscriptionPayments.update { listOf(pay) + it }
        return Result.success(Unit)
    }

    fun createInvite(
        businessName: String,
        role: UserRole,
        linkedCustomerId: String,
        linkedCustomerName: String
    ): Result<Unit> {
        val code = "DM" + UUID.randomUUID().toString().take(4).uppercase()
        val invite = WorkspaceInvite(
            id = code,
            code = code,
            ownerId = DEMO_OWNER_UID,
            businessName = businessName,
            role = role.name,
            linkedCustomerId = linkedCustomerId,
            linkedCustomerName = linkedCustomerName
        )
        _invites.update { listOf(invite) + it }
        return Result.success(Unit)
    }

    fun deleteInvite(code: String): Result<Unit> {
        _invites.update { it.filterNot { inv -> inv.code == code || inv.id == code } }
        return Result.success(Unit)
    }

    companion object {
        const val DEMO_OWNER_UID = "demo_owner"
    }
}
