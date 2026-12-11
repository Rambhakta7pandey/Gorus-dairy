package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "rambhaktapandey47@gmail.com"
const val ADMIN_PHONE = "+9779860981847"

fun normalizePhoneKey(raw: String): String {
    val ascii = buildString {
        for (ch in raw) {
            when (ch) {
                in '०'..'९' -> append(('0'.code + (ch.code - '०'.code)).toChar())
                in '0'..'9' -> append(ch)
            }
        }
    }
    return if (ascii.length >= 10) ascii.takeLast(10) else ascii
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    NEPALI("ne");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class AppThemePreset {
    NAGARIK,
    EMERALD,
    HARVEST,
    DARK;

    companion object {
        fun fromRaw(raw: String?): AppThemePreset =
            entries.firstOrNull { it.name == raw } ?: NAGARIK
    }
}

enum class UserRole {
    OWNER,
    STAFF,
    CUSTOMER;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: OWNER
    }
}

enum class CustomerStatus {
    ACTIVE,
    INACTIVE;

    companion object {
        fun fromRaw(raw: String?): CustomerStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class DeliveryShift {
    MORNING,
    EVENING;

    companion object {
        fun fromRaw(raw: String?): DeliveryShift =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class DeliveryShiftPreference {
    MORNING,
    EVENING,
    BOTH;

    companion object {
        fun fromRaw(raw: String?): DeliveryShiftPreference =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class MilkType {
    COW,
    BUFFALO,
    PURE,
    MIXED;

    companion object {
        fun fromRaw(raw: String?): MilkType =
            entries.firstOrNull { it.name == raw } ?: COW
    }
}

enum class PaymentMethod {
    CASH,
    BANK_TRANSFER,
    ESEWA,
    KHALTI,
    OTHER;

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class PaymentApprovalStatus {
    CONFIRMED,
    PENDING,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): PaymentApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class FinanceType {
    INCOME,
    EXPENSE;

    companion object {
        fun fromRaw(raw: String?): FinanceType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class FinanceCategory(val type: FinanceType) {
    MILK_SALES(FinanceType.INCOME),
    PRODUCT_SALES(FinanceType.INCOME),
    CUSTOMER_PAYMENTS(FinanceType.INCOME),
    LOAN_RECEIVED(FinanceType.INCOME),
    OTHER_INCOME(FinanceType.INCOME),
    MILK_PURCHASE(FinanceType.EXPENSE),
    DANA_PITHO(FinanceType.EXPENSE),
    GHAS(FinanceType.EXPENSE),
    LOAN_REPAYMENT(FinanceType.EXPENSE),
    TRANSPORTATION(FinanceType.EXPENSE),
    SALARY(FinanceType.EXPENSE),
    EQUIPMENT(FinanceType.EXPENSE),
    OTHER_EXPENSE(FinanceType.EXPENSE);

    companion object {
        fun forType(type: FinanceType): List<FinanceCategory> =
            entries.filter { it.type == type }

        fun fromRaw(raw: String?, fallbackType: FinanceType = FinanceType.EXPENSE): FinanceCategory =
            entries.firstOrNull { it.name == raw && it.type == fallbackType }
                ?: entries.firstOrNull { it.name == raw }
                ?: if (fallbackType == FinanceType.INCOME) OTHER_INCOME else OTHER_EXPENSE
    }
}

enum class PersonalFinanceCategory(val type: FinanceType) {
    SALARY(FinanceType.INCOME),
    PERSONAL_SALES(FinanceType.INCOME),
    LOAN_RECEIVED(FinanceType.INCOME),
    GIFT(FinanceType.INCOME),
    OTHER_INCOME(FinanceType.INCOME),
    FOOD_TIFFIN(FinanceType.EXPENSE),
    VEGETABLES(FinanceType.EXPENSE),
    SCHOOL_FEES(FinanceType.EXPENSE),
    CLOTHES_DRESS(FinanceType.EXPENSE),
    GAS_ELECTRICITY(FinanceType.EXPENSE),
    HEALTH_MEDICINE(FinanceType.EXPENSE),
    TRANSPORTATION(FinanceType.EXPENSE),
    PERSONAL_LOAN(FinanceType.EXPENSE),
    OTHER_EXPENSE(FinanceType.EXPENSE);

    companion object {
        fun forType(type: FinanceType): List<PersonalFinanceCategory> =
            entries.filter { it.type == type }

        fun fromRaw(raw: String?, fallbackType: FinanceType = FinanceType.EXPENSE): PersonalFinanceCategory =
            entries.firstOrNull { it.name == raw && it.type == fallbackType }
                ?: entries.firstOrNull { it.name == raw }
                ?: if (fallbackType == FinanceType.INCOME) OTHER_INCOME else OTHER_EXPENSE
    }
}

enum class FinanceScope {
    BUSINESS,
    PERSONAL
}

enum class FinancePeriodFilter {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    ALL
}

enum class ProductCategory {
    MILK,
    CURD,
    GHEE,
    PANEER,
    COW_DUNG,
    FEED,
    OTHER;

    companion object {
        fun fromRaw(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class FulfillmentType {
    DELIVERY,
    PICKUP;

    companion object {
        fun fromRaw(raw: String?): FulfillmentType =
            entries.firstOrNull { it.name == raw } ?: DELIVERY
    }
}

enum class OrderStatus {
    PENDING,
    CONFIRMED,
    OUT_FOR_DELIVERY,
    COMPLETED,
    CANCELLED;

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class OrderPaymentStatus {
    PENDING,
    PAID,
    FAILED;

    companion object {
        fun fromRaw(raw: String?): OrderPaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SubscriptionStatus {
    TRIAL,
    ACTIVE,
    EXPIRED,
    SUSPENDED;

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: TRIAL
    }
}

enum class SubscriptionPaymentStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): SubscriptionPaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class FeatureKey {
    STORE,
    CHAT,
    AI_VOICE,
    PATRO,
    FINANCE_REPORTS,
    MULTI_STAFF
}

data class StaffPermissions(
    val canManageCustomers: Boolean = true,
    val canLogDeliveries: Boolean = true,
    val canRecordPayments: Boolean = true,
    val canManageProducts: Boolean = true,
    val canViewFinance: Boolean = false,
    val canViewReports: Boolean = true,
    val canChatCustomers: Boolean = true
) {
    companion object {
        val OWNER_FULL = StaffPermissions(
            canManageCustomers = true,
            canLogDeliveries = true,
            canRecordPayments = true,
            canManageProducts = true,
            canViewFinance = true,
            canViewReports = true,
            canChatCustomers = true
        )

        val CUSTOMER_NONE = StaffPermissions(
            canManageCustomers = false,
            canLogDeliveries = false,
            canRecordPayments = false,
            canManageProducts = false,
            canViewFinance = false,
            canViewReports = false,
            canChatCustomers = false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workspaceId: String = "",
    val role: String = UserRole.OWNER.name,
    val linkedCustomerId: String = "",
    val businessName: String = "Gorus",
    val ownerName: String = "Dairy Manager",
    val phone: String = "",
    val phoneNormalized: String = "",
    val phoneVerified: Boolean = false,
    val address: String = "",
    val defaultPricePerLitre: Double = 110.0,
    val cowRatePerLitre: Double = 105.0,
    val buffaloRatePerLitre: Double = 125.0,
    val pureRatePerLitre: Double = 150.0,
    val language: String = "en",
    val appTheme: String = AppThemePreset.NAGARIK.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole get() = UserRole.fromRaw(role)
    val effectiveWorkspaceId: String get() = workspaceId.ifBlank { userId }
    val themePreset: AppThemePreset get() = AppThemePreset.fromRaw(appTheme)

    fun rateFor(milkType: MilkType): Double = when (milkType) {
        MilkType.COW -> cowRatePerLitre.takeIf { it > 0 } ?: defaultPricePerLitre
        MilkType.BUFFALO -> buffaloRatePerLitre.takeIf { it > 0 } ?: defaultPricePerLitre
        MilkType.PURE -> pureRatePerLitre.takeIf { it > 0 } ?: defaultPricePerLitre
        MilkType.MIXED -> defaultPricePerLitre
    }

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "workspaceId" to workspaceId.ifBlank { uid },
        "role" to userRole.name,
        "linkedCustomerId" to linkedCustomerId.trim().takeIf { it.isNotEmpty() },
        "businessName" to businessName.trim().ifBlank { "Gorus" }.take(100),
        "ownerName" to ownerName.trim().ifBlank { "Dairy Manager" }.take(100),
        "phone" to phone.trim().takeIf { it.isNotEmpty() }?.take(30),
        "phoneNormalized" to normalizePhoneKey(phone).takeIf { it.isNotEmpty() }?.take(20),
        "phoneVerified" to phoneVerified,
        "address" to address.trim().takeIf { it.isNotEmpty() }?.take(200),
        "defaultPricePerLitre" to defaultPricePerLitre.coerceIn(1.0, 10000.0),
        "cowRatePerLitre" to cowRatePerLitre.coerceIn(1.0, 10000.0),
        "buffaloRatePerLitre" to buffaloRatePerLitre.coerceIn(1.0, 10000.0),
        "pureRatePerLitre" to pureRatePerLitre.coerceIn(1.0, 10000.0),
        "language" to AppLanguage.fromCode(language).code,
        "appTheme" to themePreset.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class WorkspaceInvite(
    @DocumentId val id: String = "",
    val code: String = "",
    val ownerId: String = "",
    val businessName: String = "Gorus",
    val role: String = UserRole.STAFF.name,
    val linkedCustomerId: String = "",
    val linkedCustomerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val targetRole: UserRole get() = UserRole.fromRaw(role)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "code" to code,
        "ownerId" to ownerUid,
        "businessName" to businessName.trim().ifBlank { "Gorus" }.take(100),
        "role" to targetRole.name,
        "linkedCustomerId" to linkedCustomerId.trim().takeIf { it.isNotEmpty() },
        "linkedCustomerName" to linkedCustomerName.trim().takeIf { it.isNotEmpty() }?.take(100),
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class WorkspaceMember(
    @DocumentId val id: String = "",
    val memberUid: String = "",
    val ownerId: String = "",
    val inviteCode: String = "",
    val role: String = UserRole.STAFF.name,
    val displayName: String = "",
    val phone: String = "",
    val linkedCustomerId: String = "",
    val canManageCustomers: Boolean = true,
    val canLogDeliveries: Boolean = true,
    val canRecordPayments: Boolean = true,
    val canManageProducts: Boolean = true,
    val canViewFinance: Boolean = false,
    val canViewReports: Boolean = true,
    val canChatCustomers: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPermissions(): StaffPermissions = StaffPermissions(
        canManageCustomers = canManageCustomers,
        canLogDeliveries = canLogDeliveries,
        canRecordPayments = canRecordPayments,
        canManageProducts = canManageProducts,
        canViewFinance = canViewFinance,
        canViewReports = canViewReports,
        canChatCustomers = canChatCustomers
    )

    fun toCreateMap(): Map<String, Any> = mapOf(
        "memberUid" to memberUid,
        "ownerId" to ownerId,
        "inviteCode" to inviteCode,
        "role" to role,
        "displayName" to displayName.trim().take(100),
        "phone" to phone.trim().takeIf { it.isNotEmpty() }?.take(30),
        "linkedCustomerId" to linkedCustomerId.trim().takeIf { it.isNotEmpty() },
        "canManageCustomers" to canManageCustomers,
        "canLogDeliveries" to canLogDeliveries,
        "canRecordPayments" to canRecordPayments,
        "canManageProducts" to canManageProducts,
        "canViewFinance" to canViewFinance,
        "canViewReports" to canViewReports,
        "canChatCustomers" to canChatCustomers,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val phoneNormalized: String = "",
    val address: String = "",
    val notes: String = "",
    val ratePerLitre: Double = 110.0,
    val cowRatePerLitre: Double = 0.0,
    val buffaloRatePerLitre: Double = 0.0,
    val pureRatePerLitre: Double = 0.0,
    val preferredShift: String = DeliveryShiftPreference.MORNING.name,
    val preferredMilkType: String = MilkType.COW.name,
    val linkedAuthUid: String = "",
    val status: String = CustomerStatus.ACTIVE.name,
    val registrationDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val customerStatus: CustomerStatus get() = CustomerStatus.fromRaw(status)
    val shiftPreference: DeliveryShiftPreference get() = DeliveryShiftPreference.fromRaw(preferredShift)
    val milkPreference: MilkType get() = MilkType.fromRaw(preferredMilkType)

    fun rateFor(milkType: MilkType, workspaceProfile: UserProfile? = null): Double {
        return when (milkType) {
            MilkType.COW -> cowRatePerLitre.takeIf { it > 0.0 }
                ?: ratePerLitre.takeIf { it > 0.0 }
                ?: workspaceProfile?.rateFor(MilkType.COW)
                ?: 105.0
            MilkType.BUFFALO -> buffaloRatePerLitre.takeIf { it > 0.0 }
                ?: workspaceProfile?.rateFor(MilkType.BUFFALO)
                ?: ratePerLitre.takeIf { it > 0.0 }
                ?: 125.0
            MilkType.PURE -> pureRatePerLitre.takeIf { it > 0.0 }
                ?: workspaceProfile?.rateFor(MilkType.PURE)
                ?: ratePerLitre.takeIf { it > 0.0 }
                ?: 150.0
            MilkType.MIXED -> ratePerLitre.takeIf { it > 0.0 }
                ?: workspaceProfile?.defaultPricePerLitre
                ?: 110.0
        }
    }

    fun toCreateMap(workspaceOwnerUid: String): Map<String, Any> = mapOf(
        "userId" to workspaceOwnerUid,
        "name" to name.trim(),
        "phone" to phone.trim(),
        "phoneNormalized" to normalizePhoneKey(phone).takeIf { it.isNotEmpty() },
        "address" to address.trim().takeIf { it.isNotEmpty() },
        "notes" to notes.trim().takeIf { it.isNotEmpty() },
        "ratePerLitre" to ratePerLitre.coerceIn(1.0, 10000.0),
        "cowRatePerLitre" to cowRatePerLitre.takeIf { it > 0.0 && it <= 10000.0 },
        "buffaloRatePerLitre" to buffaloRatePerLitre.takeIf { it > 0.0 && it <= 10000.0 },
        "pureRatePerLitre" to pureRatePerLitre.takeIf { it > 0.0 && it <= 10000.0 },
        "preferredShift" to shiftPreference.name,
        "preferredMilkType" to milkPreference.name,
        "linkedAuthUid" to linkedAuthUid.trim().takeIf { it.isNotEmpty() },
        "status" to customerStatus.name,
        "registrationDate" to registrationDate,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class MilkDelivery(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val deliveryDate: String = "",
    val shift: String = DeliveryShift.MORNING.name,
    val milkType: String = MilkType.COW.name,
    val quantityLitres: Double = 0.0,
    val ratePerLitre: Double = 0.0,
    val totalAmount: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val deliveryShift: DeliveryShift get() = DeliveryShift.fromRaw(shift)
    val milkKind: MilkType get() = MilkType.fromRaw(milkType)

    fun toCreateMap(workspaceOwnerUid: String): Map<String, Any> = mapOf(
        "userId" to workspaceOwnerUid,
        "customerId" to customerId,
        "customerName" to customerName.trim(),
        "deliveryDate" to deliveryDate,
        "shift" to deliveryShift.name,
        "milkType" to milkKind.name,
        "quantityLitres" to quantityLitres,
        "ratePerLitre" to ratePerLitre,
        "totalAmount" to totalAmount,
        "notes" to notes.trim().takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class CustomerPayment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerAuthUid: String = "",
    val amount: Double = 0.0,
    val paymentDate: String = "",
    val method: String = PaymentMethod.CASH.name,
    val paymentStatus: String = PaymentApprovalStatus.CONFIRMED.name,
    val reference: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(method)
    val approvalStatus: PaymentApprovalStatus get() = PaymentApprovalStatus.fromRaw(paymentStatus)

    fun toCreateMap(workspaceOwnerUid: String): Map<String, Any> = mapOf(
        "userId" to workspaceOwnerUid,
        "customerId" to customerId,
        "customerName" to customerName.trim(),
        "customerAuthUid" to customerAuthUid.trim().takeIf { it.isNotEmpty() },
        "amount" to amount,
        "paymentDate" to paymentDate,
        "method" to paymentMethod.name,
        "paymentStatus" to approvalStatus.name,
        "reference" to reference.trim().takeIf { it.isNotEmpty() },
        "notes" to notes.trim().takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = FinanceType.EXPENSE.name,
    val category: String = FinanceCategory.OTHER_EXPENSE.name,
    val title: String = "",
    val amount: Double = 0.0,
    val transactionDate: String = "",
    val source: String = "MANUAL",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val financeType: FinanceType get() = FinanceType.fromRaw(type)
    val financeCategory: FinanceCategory get() = FinanceCategory.fromRaw(category, financeType)

    fun toCreateMap(workspaceOwnerUid: String): Map<String, Any> = mapOf(
        "userId" to workspaceOwnerUid,
        "type" to financeType.name,
        "category" to financeCategory.name,
        "title" to title.trim(),
        "amount" to amount,
        "transactionDate" to transactionDate,
        "source" to source.ifBlank { "MANUAL" },
        "notes" to notes.trim().takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class PersonalTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = FinanceType.EXPENSE.name,
    val category: String = PersonalFinanceCategory.OTHER_EXPENSE.name,
    val title: String = "",
    val amount: Double = 0.0,
    val transactionDate: String = "",
    val source: String = "MANUAL",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val financeType: FinanceType get() = FinanceType.fromRaw(type)
    val personalCategory: PersonalFinanceCategory get() = PersonalFinanceCategory.fromRaw(category, financeType)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "type" to financeType.name,
        "category" to personalCategory.name,
        "title" to title.trim(),
        "amount" to amount,
        "transactionDate" to transactionDate,
        "source" to source.ifBlank { "MANUAL" },
        "notes" to notes.trim().takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = ProductCategory.OTHER.name,
    val description: String = "",
    val price: Double = 0.0,
    val unit: String = "Kg",
    val imageBase64: String = "",
    val available: Boolean = true,
    val deliveryAvailable: Boolean = true,
    val visibleToIds: List<String> = listOf("ALL"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val productCategory: ProductCategory get() = ProductCategory.fromRaw(category)
    @get:Exclude
    val isPublicToAllCustomers: Boolean get() = visibleToIds.isEmpty() || "ALL" in visibleToIds

    fun toCreateMap(workspaceOwnerUid: String): Map<String, Any> = mapOf(
        "userId" to workspaceOwnerUid,
        "name" to name.trim().take(100),
        "category" to productCategory.name,
        "description" to description.trim().takeIf { it.isNotEmpty() }?.take(400),
        "price" to price.coerceIn(1.0, 1000000.0),
        "unit" to unit.trim().ifBlank { "Unit" }.take(30),
        "imageBase64" to imageBase64.takeIf { it.isNotBlank() }?.take(240000),
        "available" to available,
        "deliveryAvailable" to deliveryAvailable,
        "visibleToIds" to visibleToIds.ifEmpty { listOf("ALL") }.take(50),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

data class CartLineItem(
    val product: ProductItem,
    val quantity: Int = 1
) {
    val lineTotal: Double get() = product.price * quantity
}

@Keep
@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerAuthUid: String = "",
    val customerName: String = "",
    val itemsSummary: String = "",
    val totalAmount: Double = 0.0,
    val fulfillmentType: String = FulfillmentType.DELIVERY.name,
    val deliveryAddress: String = "",
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentStatus: String = OrderPaymentStatus.PENDING.name,
    val paymentReference: String = "",
    val orderStatus: String = OrderStatus.PENDING.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fulfillment: FulfillmentType get() = FulfillmentType.fromRaw(fulfillmentType)
    val method: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val payStatus: OrderPaymentStatus get() = OrderPaymentStatus.fromRaw(paymentStatus)
    val status: OrderStatus get() = OrderStatus.fromRaw(orderStatus)

    fun toCreateMap(workspaceOwnerUid: String): Map<String, Any> = mapOf(
        "userId" to workspaceOwnerUid,
        "customerId" to customerId,
        "customerAuthUid" to customerAuthUid,
        "customerName" to customerName.trim().take(100),
        "itemsSummary" to itemsSummary.trim().take(500),
        "totalAmount" to totalAmount,
        "fulfillmentType" to fulfillment.name,
        "deliveryAddress" to deliveryAddress.trim().takeIf { it.isNotEmpty() }?.take(200),
        "paymentMethod" to method.name,
        "paymentStatus" to payStatus.name,
        "paymentReference" to paymentReference.trim().takeIf { it.isNotEmpty() }?.take(120),
        "orderStatus" to status.name,
        "notes" to notes.trim().takeIf { it.isNotEmpty() }?.take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerAuthUid: String = "",
    val customerName: String = "",
    val lastMessage: String = "",
    val lastSenderRole: String = UserRole.CUSTOMER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val threadId: String = "",
    val customerId: String = "",
    val customerAuthUid: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = UserRole.CUSTOMER.name,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val role: UserRole get() = UserRole.fromRaw(senderRole)
}

@Keep
@IgnoreExtraProperties
data class PatroCustomEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bsYear: Int = 2083,
    val bsMonth: Int = 1,
    val bsDay: Int = 1,
    val adDate: String = "",
    val title: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "bsYear" to bsYear,
        "bsMonth" to bsMonth,
        "bsDay" to bsDay,
        "adDate" to adDate,
        "title" to title.trim().take(120),
        "notes" to notes.trim().takeIf { it.isNotEmpty() }?.take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "platform",
    val defaultMonthlyPriceNpr: Double = 499.0,
    val trialDays: Int = 30,
    val disabledFeatures: List<String> = emptyList(),
    val paymentInstructions: String = "eSewa / Khalti: 9860981847",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceSubscription(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val businessName: String = "",
    val ownerPhone: String = "",
    val status: String = SubscriptionStatus.TRIAL.name,
    val trialEndsAtMs: Long = 0L,
    val paidUntilMs: Long = 0L,
    val customMonthlyPriceNpr: Double? = null,
    val disabledFeatures: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val subStatus: SubscriptionStatus get() = SubscriptionStatus.fromRaw(status)

    fun effectiveMonthlyPrice(config: PlatformConfig): Double =
        customMonthlyPriceNpr?.takeIf { it >= 0.0 } ?: config.defaultMonthlyPriceNpr

    fun isPremiumActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        return when (subStatus) {
            SubscriptionStatus.SUSPENDED, SubscriptionStatus.EXPIRED -> false
            SubscriptionStatus.ACTIVE -> paidUntilMs == 0L || paidUntilMs >= nowMs
            SubscriptionStatus.TRIAL -> trialEndsAtMs == 0L || trialEndsAtMs >= nowMs
        }
    }

    fun daysRemaining(nowMs: Long = System.currentTimeMillis()): Int {
        val target = when (subStatus) {
            SubscriptionStatus.ACTIVE -> paidUntilMs
            SubscriptionStatus.TRIAL -> trialEndsAtMs
            else -> 0L
        }
        if (target <= nowMs) return 0
        return ((target - nowMs) / 86_400_000L).toInt().coerceAtLeast(0)
    }
}

@Keep
@IgnoreExtraProperties
data class SubscriptionPayment(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val ownerId: String = "",
    val businessName: String = "",
    val amountNpr: Double = 0.0,
    val months: Int = 1,
    val method: String = PaymentMethod.ESEWA.name,
    val reference: String = "",
    val notes: String = "",
    val status: String = SubscriptionPaymentStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paymentStatus: SubscriptionPaymentStatus get() = SubscriptionPaymentStatus.fromRaw(status)
    val payMethod: PaymentMethod get() = PaymentMethod.fromRaw(method)
}

data class CustomerBalanceSummary(
    val customer: Customer,
    val totalLitres: Double,
    val morningLitres: Double,
    val eveningLitres: Double,
    val deliveryCount: Int,
    val totalBilled: Double,
    val totalPaid: Double
) {
    val outstandingBalance: Double get() = (totalBilled - totalPaid).coerceAtLeast(0.0)
    val advanceCredit: Double get() = (totalPaid - totalBilled).coerceAtLeast(0.0)
}
