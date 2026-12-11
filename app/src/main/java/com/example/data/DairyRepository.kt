package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppThemePreset
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Customer
import com.example.model.CustomerOrder
import com.example.model.CustomerPayment
import com.example.model.FinanceTransaction
import com.example.model.MilkDelivery
import com.example.model.OrderPaymentStatus
import com.example.model.OrderStatus
import com.example.model.PatroCustomEvent
import com.example.model.PaymentApprovalStatus
import com.example.model.PaymentMethod
import com.example.model.PersonalTransaction
import com.example.model.PlatformConfig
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class DuplicateDeliveryException : Exception("DUPLICATE_DELIVERY")
class InvalidInviteException : Exception("INVALID_INVITE_CODE")

class DairyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkspaceProfile(workspaceId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$workspaceId"
        emitAll(
            db.collection("users").document(workspaceId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeCustomers(
        workspaceId: String,
        role: UserRole,
        linkedCustomerId: String
    ): Flow<List<Customer>> = flow {
        val uid = requireUserId()
        val col = db.collection("users").document(workspaceId).collection("customers")
        if (role == UserRole.CUSTOMER) {
            if (linkedCustomerId.isBlank()) {
                emitAll(flowOf(emptyList()))
            } else {
                val path = "users/$workspaceId/customers/$linkedCustomerId"
                emitAll(
                    col.document(linkedCustomerId)
                        .snapshots()
                        .map { snap ->
                            if (snap.exists()) {
                                listOfNotNull(
                                    snap.toObject(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                )
                            } else emptyList()
                        }
                        .catch { error -> handleStreamError(error, uid, path) }
                )
            }
        } else {
            val path = "users/$workspaceId/customers"
            emitAll(
                col.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.name.lowercase() }
                    }
                    .catch { error -> handleStreamError(error, uid, path) }
            )
        }
    }

    fun observeDeliveries(
        workspaceId: String,
        role: UserRole,
        linkedCustomerId: String
    ): Flow<List<MilkDelivery>> = flow {
        val uid = requireUserId()
        val col = db.collection("users").document(workspaceId).collection("deliveries")
        val path = "users/$workspaceId/deliveries"
        if (role == UserRole.CUSTOMER && linkedCustomerId.isBlank()) {
            emitAll(flowOf(emptyList()))
        } else {
            val query = if (role == UserRole.CUSTOMER) {
                col.whereEqualTo("customerId", linkedCustomerId)
            } else col
            emitAll(
                query.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(MilkDelivery::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedWith(
                                compareByDescending<MilkDelivery> { it.deliveryDate }
                                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                            )
                    }
                    .catch { error -> handleStreamError(error, uid, path) }
            )
        }
    }

    fun observePayments(
        workspaceId: String,
        role: UserRole,
        linkedCustomerId: String
    ): Flow<List<CustomerPayment>> = flow {
        val uid = requireUserId()
        val col = db.collection("users").document(workspaceId).collection("payments")
        val path = "users/$workspaceId/payments"
        if (role == UserRole.CUSTOMER && linkedCustomerId.isBlank()) {
            emitAll(flowOf(emptyList()))
        } else {
            val query = if (role == UserRole.CUSTOMER) {
                col.whereEqualTo("customerId", linkedCustomerId)
            } else col
            emitAll(
                query.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(CustomerPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedWith(
                                compareByDescending<CustomerPayment> { it.paymentDate }
                                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                            )
                    }
                    .catch { error -> handleStreamError(error, uid, path) }
            )
        }
    }

    fun observeTransactions(workspaceId: String): Flow<List<FinanceTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$workspaceId/transactions"
        emitAll(
            db.collection("users").document(workspaceId).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<FinanceTransaction> { it.transactionDate }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observePersonalTransactions(userId: String): Flow<List<PersonalTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/personalTransactions"
        emitAll(
            db.collection("users").document(userId).collection("personalTransactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PersonalTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<PersonalTransaction> { it.transactionDate }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeMembers(workspaceId: String, role: UserRole): Flow<List<WorkspaceMember>> = flow {
        val uid = requireUserId()
        val col = db.collection("users").document(workspaceId).collection("members")
        if (role == UserRole.OWNER) {
            val path = "users/$workspaceId/members"
            emitAll(
                col.snapshots()
                    .map { snap ->
                        snap.toObjects(WorkspaceMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.displayName.lowercase() }
                    }
                    .catch { error -> handleStreamError(error, uid, path) }
            )
        } else {
            val path = "users/$workspaceId/members/$uid"
            emitAll(
                col.document(uid)
                    .snapshots()
                    .map { snap ->
                        if (snap.exists()) {
                            listOfNotNull(
                                snap.toObject(WorkspaceMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            )
                        } else emptyList()
                    }
                    .catch { error -> handleStreamError(error, uid, path) }
            )
        }
    }

    fun observeProducts(
        workspaceId: String,
        role: UserRole,
        linkedCustomerId: String
    ): Flow<List<ProductItem>> = flow {
        val uid = requireUserId()
        val col = db.collection("users").document(workspaceId).collection("products")
        val path = "users/$workspaceId/products"
        val query = if (role == UserRole.CUSTOMER) {
            val keys = listOf("ALL", linkedCustomerId.ifBlank { "__NONE__" })
            col.whereArrayContainsAny("visibleToIds", keys)
        } else col
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeOrders(workspaceId: String, role: UserRole): Flow<List<CustomerOrder>> = flow {
        val uid = requireUserId()
        val col = db.collection("users").document(workspaceId).collection("orders")
        val path = "users/$workspaceId/orders"
        val query = if (role == UserRole.CUSTOMER) {
            col.whereEqualTo("customerAuthUid", uid)
        } else col
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CustomerOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeChatThreads(workspaceId: String, role: UserRole): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        val col = db.collection("users").document(workspaceId).collection("chats")
        val path = "users/$workspaceId/chats"
        val query = if (role == UserRole.CUSTOMER) {
            col.whereEqualTo("customerAuthUid", uid)
        } else col
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeChatMessages(workspaceId: String, threadId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        if (threadId.isBlank()) {
            emitAll(flowOf(emptyList()))
            return@flow
        }
        val path = "users/$workspaceId/chats/$threadId/messages"
        emitAll(
            db.collection("users").document(workspaceId)
                .collection("chats").document(threadId)
                .collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observePatroEvents(userId: String): Flow<List<PatroCustomEvent>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/patroEvents"
        emitAll(
            db.collection("users").document(userId).collection("patroEvents")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PatroCustomEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.adDate }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = requireUserId()
        val path = "config/platform"
        emitAll(
            db.collection("config").document("platform")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PlatformConfig()
                    } else PlatformConfig()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError, OperationType.GET, path)
                    }
                    emit(PlatformConfig())
                }
        )
    }

    fun observeWorkspaceSubscription(workspaceId: String): Flow<WorkspaceSubscription?> = flow {
        val uid = requireUserId()
        val path = "subscriptions/$workspaceId"
        emitAll(
            db.collection("subscriptions").document(workspaceId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(WorkspaceSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeMySubscriptionPayments(ownerUid: String): Flow<List<SubscriptionPayment>> = flow {
        val uid = requireUserId()
        val path = "subscriptionPayments"
        emitAll(
            db.collection("subscriptionPayments")
                .whereEqualTo("ownerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeAllSubscriptionsAdmin(): Flow<List<WorkspaceSubscription>> = flow {
        val uid = requireUserId()
        val path = "subscriptions"
        emitAll(
            db.collection("subscriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkspaceSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeAllSubscriptionPaymentsAdmin(): Flow<List<SubscriptionPayment>> = flow {
        val uid = requireUserId()
        val path = "subscriptionPayments"
        emitAll(
            db.collection("subscriptionPayments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeInvites(ownerUid: String): Flow<List<WorkspaceInvite>> = flow {
        val uid = requireUserId()
        check(uid == ownerUid) { "Only workspace owner can list invites." }
        val path = "invites"
        emitAll(
            db.collection("invites")
                .whereEqualTo("ownerId", ownerUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkspaceInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    suspend fun completeRoleSignup(
        businessName: String,
        fullName: String,
        phone: String,
        phoneVerified: Boolean,
        address: String,
        defaultPricePerLitre: Double,
        cowRatePerLitre: Double,
        buffaloRatePerLitre: Double,
        pureRatePerLitre: Double,
        selectedRole: UserRole,
        inviteCode: String,
        language: AppLanguage,
        themePreset: AppThemePreset = AppThemePreset.NAGARIK
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().ifBlank { "Gorus User" }.take(100)
            val cleanPhone = phone.trim().take(30)
            val cleanPhoneNorm = normalizePhoneKey(cleanPhone)
            val cleanAddr = address.trim().take(200)
            val cleanBusiness = businessName.trim().ifBlank { "Gorus" }.take(100)
            val safeRate = defaultPricePerLitre.coerceIn(1.0, 10000.0)
            val safeCow = cowRatePerLitre.takeIf { it > 0.0 }?.coerceIn(1.0, 10000.0) ?: safeRate
            val safeBuffalo = buffaloRatePerLitre.takeIf { it > 0.0 }?.coerceIn(1.0, 10000.0) ?: (safeRate + 15.0).coerceAtMost(10000.0)
            val safePure = pureRatePerLitre.takeIf { it > 0.0 }?.coerceIn(1.0, 10000.0) ?: (safeRate + 35.0).coerceAtMost(10000.0)
            val normalizedCode = inviteCode.trim().uppercase().replace(" ", "")

            if (normalizedCode.isNotEmpty() && selectedRole != UserRole.OWNER) {
                val inviteRef = db.collection("invites").document(normalizedCode)
                docPath = inviteRef.path
                val inviteSnap = inviteRef.get().await()
                if (!inviteSnap.exists()) {
                    return Result.failure(InvalidInviteException())
                }
                val invite = inviteSnap.toObject(WorkspaceInvite::class.java)
                    ?: return Result.failure(InvalidInviteException())

                val assignedRole = UserRole.fromRaw(invite.role).let {
                    if (it == UserRole.OWNER) selectedRole else it
                }
                val targetCustomerId = when {
                    assignedRole != UserRole.CUSTOMER -> ""
                    invite.linkedCustomerId.isNotBlank() -> invite.linkedCustomerId
                    else -> "cust_$uid"
                }

                val profile = UserProfile(
                    userId = uid,
                    workspaceId = invite.ownerId,
                    role = assignedRole.name,
                    linkedCustomerId = targetCustomerId,
                    businessName = invite.businessName.ifBlank { cleanBusiness },
                    ownerName = cleanName,
                    phone = cleanPhone,
                    phoneNormalized = cleanPhoneNorm,
                    phoneVerified = phoneVerified,
                    address = cleanAddr,
                    defaultPricePerLitre = safeRate,
                    cowRatePerLitre = safeCow,
                    buffaloRatePerLitre = safeBuffalo,
                    pureRatePerLitre = safePure,
                    language = language.code,
                    appTheme = themePreset.name
                )
                val member = WorkspaceMember(
                    memberUid = uid,
                    ownerId = invite.ownerId,
                    inviteCode = normalizedCode,
                    role = assignedRole.name,
                    displayName = cleanName,
                    phone = cleanPhone,
                    linkedCustomerId = targetCustomerId
                )

                val userRef = db.collection("users").document(uid)
                val memberRef = db.collection("users").document(invite.ownerId)
                    .collection("members").document(uid)
                docPath = "${memberRef.path} & ${userRef.path}"

                db.runBatch { batch ->
                    batch.set(memberRef, member.toCreateMap())
                    batch.set(userRef, profile.toCreateMap(uid))
                }.await()

                // Auto-link or create customer profile after membership exists (zero duplicate when linked)
                if (assignedRole == UserRole.CUSTOMER && targetCustomerId.isNotBlank()) {
                    val custRef = db.collection("users").document(invite.ownerId)
                        .collection("customers").document(targetCustomerId)
                    docPath = custRef.path
                    val existingCust = custRef.get().await()
                    if (existingCust.exists()) {
                        custRef.update(
                            mapOf(
                                "linkedAuthUid" to uid,
                                "phone" to cleanPhone.ifBlank { existingCust.getString("phone").orEmpty() },
                                "phoneNormalized" to cleanPhoneNorm,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else if (targetCustomerId == "cust_$uid") {
                        val selfCust = Customer(
                            userId = invite.ownerId,
                            name = cleanName,
                            phone = cleanPhone.ifBlank { "9800000000" },
                            phoneNormalized = cleanPhoneNorm,
                            address = cleanAddr,
                            ratePerLitre = safeRate,
                            cowRatePerLitre = safeCow,
                            buffaloRatePerLitre = safeBuffalo,
                            pureRatePerLitre = safePure,
                            linkedAuthUid = uid,
                            registrationDate = DairyFormat.todayDate()
                        )
                        custRef.set(selfCust.toCreateMap(invite.ownerId)).await()
                    }
                }
            } else {
                val profile = UserProfile(
                    userId = uid,
                    workspaceId = uid,
                    role = selectedRole.name,
                    linkedCustomerId = "",
                    businessName = cleanBusiness,
                    ownerName = cleanName,
                    phone = cleanPhone,
                    phoneNormalized = cleanPhoneNorm,
                    phoneVerified = phoneVerified,
                    address = cleanAddr,
                    defaultPricePerLitre = safeRate,
                    cowRatePerLitre = safeCow,
                    buffaloRatePerLitre = safeBuffalo,
                    pureRatePerLitre = safePure,
                    language = language.code,
                    appTheme = themePreset.name
                )
                val userRef = db.collection("users").document(uid)
                val subRef = db.collection("subscriptions").document(uid)
                docPath = userRef.path
                val existingSub = subRef.get().await()
                val trialEndsMs = System.currentTimeMillis() + 30L * 86_400_000L

                db.runBatch { batch ->
                    batch.set(userRef, profile.toCreateMap(uid))
                    if (!existingSub.exists() && selectedRole == UserRole.OWNER) {
                        batch.set(
                            subRef,
                            mapOf(
                                "workspaceId" to uid,
                                "ownerId" to uid,
                                "ownerName" to cleanName,
                                "businessName" to cleanBusiness,
                                "ownerPhone" to cleanPhone,
                                "status" to SubscriptionStatus.TRIAL.name,
                                "trialEndsAtMs" to trialEndsMs,
                                "paidUntilMs" to 0L,
                                "disabledFeatures" to emptyList<String>(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ).filterValues { it != "" }
                        )
                    }
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureTrialSubscription(profile: UserProfile): Result<Unit> {
        val docPath = "subscriptions/${profile.effectiveWorkspaceId}"
        return try {
            val uid = requireUserId()
            if (profile.userRole != UserRole.OWNER || profile.effectiveWorkspaceId != uid) {
                return Result.success(Unit)
            }
            val subRef = db.collection("subscriptions").document(uid)
            val snap = subRef.get().await()
            if (!snap.exists()) {
                val createdMs = profile.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                val trialEndsMs = createdMs + 30L * 86_400_000L
                val payload = mutableMapOf<String, Any>(
                    "workspaceId" to uid,
                    "ownerId" to uid,
                    "ownerName" to profile.ownerName.ifBlank { "Owner" }.take(100),
                    "businessName" to profile.businessName.ifBlank { "Gorus" }.take(100),
                    "status" to SubscriptionStatus.TRIAL.name,
                    "trialEndsAtMs" to trialEndsMs,
                    "paidUntilMs" to 0L,
                    "disabledFeatures" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (profile.phone.isNotBlank()) {
                    payload["ownerPhone"] = profile.phone.take(30)
                }
                subRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPhone(phone: String, verified: Boolean): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "phone" to phone.trim().take(30),
                    "phoneNormalized" to normalizePhoneKey(phone).take(20),
                    "phoneVerified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        defaultPricePerLitre: Double,
        cowRatePerLitre: Double,
        buffaloRatePerLitre: Double,
        pureRatePerLitre: Double,
        language: AppLanguage,
        appTheme: AppThemePreset
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeBusiness = businessName.trim().ifBlank { "Gorus" }.take(100)
            val safeOwner = ownerName.trim().ifBlank { "Dairy Manager" }.take(100)
            val safeRate = defaultPricePerLitre.coerceIn(1.0, 10000.0)
            val safeCow = cowRatePerLitre.coerceIn(1.0, 10000.0)
            val safeBuffalo = buffaloRatePerLitre.coerceIn(1.0, 10000.0)
            val safePure = pureRatePerLitre.coerceIn(1.0, 10000.0)
            docRef.update(
                mapOf(
                    "businessName" to safeBusiness,
                    "ownerName" to safeOwner,
                    "phone" to phone.trim().take(30),
                    "phoneNormalized" to normalizePhoneKey(phone).take(20),
                    "address" to address.trim().take(200),
                    "defaultPricePerLitre" to safeRate,
                    "cowRatePerLitre" to safeCow,
                    "buffaloRatePerLitre" to safeBuffalo,
                    "pureRatePerLitre" to safePure,
                    "language" to language.code,
                    "appTheme" to appTheme.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLanguagePreference(language: AppLanguage): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "language" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateThemePreference(theme: AppThemePreset): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "appTheme" to theme.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemberPermissions(
        ownerUid: String,
        memberUid: String,
        permissions: StaffPermissions
    ): Result<Unit> {
        val docPath = "users/$ownerUid/members/$memberUid"
        return try {
            requireUserId()
            db.collection("users").document(ownerUid)
                .collection("members").document(memberUid)
                .update(
                    mapOf(
                        "canManageCustomers" to permissions.canManageCustomers,
                        "canLogDeliveries" to permissions.canLogDeliveries,
                        "canRecordPayments" to permissions.canRecordPayments,
                        "canManageProducts" to permissions.canManageProducts,
                        "canViewFinance" to permissions.canViewFinance,
                        "canViewReports" to permissions.canViewReports,
                        "canChatCustomers" to permissions.canChatCustomers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createInvite(
        ownerUid: String,
        businessName: String,
        role: UserRole,
        linkedCustomerId: String = "",
        linkedCustomerName: String = ""
    ): Result<String> {
        var docPath = "invites"
        return try {
            val uid = requireUserId()
            check(uid == ownerUid) { "Only workspace owner can create invites." }
            require(role == UserRole.STAFF || role == UserRole.CUSTOMER) { "Invite role must be STAFF or CUSTOMER." }
            val code = generateInviteCode()
            val docRef = db.collection("invites").document(code)
            docPath = docRef.path
            val invite = WorkspaceInvite(
                code = code,
                ownerId = uid,
                businessName = businessName,
                role = role.name,
                linkedCustomerId = linkedCustomerId,
                linkedCustomerName = linkedCustomerName
            )
            docRef.set(invite.toCreateMap(uid)).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInvite(code: String): Result<Unit> {
        var docPath = "invites/$code"
        return try {
            requireUserId()
            require(code.isNotBlank()) { "Invite code required" }
            val docRef = db.collection("invites").document(code)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Zero-duplicate customer addition: if an existing customer in the workspace
     * already shares the same normalized phone number, merges/updates that record instead
     * of inserting a duplicate.
     */
    suspend fun addCustomer(workspaceId: String, customer: Customer): Result<Unit> {
        var docPath = "users/$workspaceId/customers"
        return try {
            requireUserId()
            val cleanName = customer.name.trim()
            val cleanPhone = customer.phone.trim()
            val phoneNorm = normalizePhoneKey(cleanPhone)
            require(cleanName.length in 1..100) { "Invalid customer name" }
            require(cleanPhone.length in 3..30) { "Invalid phone number" }
            require(customer.ratePerLitre > 0.0 && customer.ratePerLitre <= 10000.0) { "Invalid milk rate" }

            val colRef = db.collection("users").document(workspaceId).collection("customers")
            val existingMatch = if (phoneNorm.length >= 7) {
                colRef.get().await().documents.firstOrNull { doc ->
                    val pNorm = doc.getString("phoneNormalized").orEmpty()
                        .ifBlank { normalizePhoneKey(doc.getString("phone").orEmpty()) }
                    pNorm == phoneNorm
                }
            } else null

            if (existingMatch != null) {
                docPath = existingMatch.reference.path
                val updateMap = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "phoneNormalized" to phoneNorm,
                    "address" to customer.address.trim().take(200),
                    "notes" to customer.notes.trim().take(300),
                    "ratePerLitre" to customer.ratePerLitre,
                    "preferredShift" to customer.shiftPreference.name,
                    "preferredMilkType" to customer.milkPreference.name,
                    "status" to customer.customerStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (customer.cowRatePerLitre > 0.0) updateMap["cowRatePerLitre"] = customer.cowRatePerLitre
                if (customer.buffaloRatePerLitre > 0.0) updateMap["buffaloRatePerLitre"] = customer.buffaloRatePerLitre
                if (customer.pureRatePerLitre > 0.0) updateMap["pureRatePerLitre"] = customer.pureRatePerLitre
                existingMatch.reference.update(updateMap).await()
            } else {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(customer.toCreateMap(workspaceId)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCustomer(workspaceId: String, customer: Customer): Result<Unit> {
        var docPath = "users/$workspaceId/customers/${customer.id}"
        return try {
            requireUserId()
            require(customer.id.isNotBlank()) { "Customer ID is required" }
            val cleanName = customer.name.trim()
            val cleanPhone = customer.phone.trim()
            require(cleanName.length in 1..100) { "Invalid customer name" }
            require(cleanPhone.length in 3..30) { "Invalid phone number" }
            require(customer.ratePerLitre > 0.0 && customer.ratePerLitre <= 10000.0) { "Invalid milk rate" }
            val docRef = db.collection("users").document(workspaceId).collection("customers").document(customer.id)
            docPath = docRef.path
            val updateMap = mutableMapOf<String, Any>(
                "name" to cleanName,
                "phone" to cleanPhone,
                "phoneNormalized" to normalizePhoneKey(cleanPhone),
                "address" to customer.address.trim().take(200),
                "notes" to customer.notes.trim().take(300),
                "ratePerLitre" to customer.ratePerLitre,
                "preferredShift" to customer.shiftPreference.name,
                "preferredMilkType" to customer.milkPreference.name,
                "status" to customer.customerStatus.name,
                "registrationDate" to customer.registrationDate,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (customer.cowRatePerLitre > 0.0) updateMap["cowRatePerLitre"] = customer.cowRatePerLitre
            if (customer.buffaloRatePerLitre > 0.0) updateMap["buffaloRatePerLitre"] = customer.buffaloRatePerLitre
            if (customer.pureRatePerLitre > 0.0) updateMap["pureRatePerLitre"] = customer.pureRatePerLitre
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(workspaceId: String, customerId: String): Result<Unit> {
        var docPath = "users/$workspaceId/customers/$customerId"
        return try {
            requireUserId()
            require(customerId.isNotBlank()) { "Customer ID is required" }
            val docRef = db.collection("users").document(workspaceId).collection("customers").document(customerId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addDelivery(workspaceId: String, delivery: MilkDelivery): Result<Unit> {
        var docPath = "users/$workspaceId/deliveries"
        return try {
            requireUserId()
            require(delivery.customerId.isNotBlank()) { "Customer is required" }
            require(delivery.quantityLitres > 0.0 && delivery.quantityLitres <= 10000.0) { "Invalid quantity" }
            require(delivery.ratePerLitre > 0.0 && delivery.ratePerLitre <= 10000.0) { "Invalid rate" }
            val colRef = db.collection("users").document(workspaceId).collection("deliveries")
            val duplicates = colRef
                .whereEqualTo("customerId", delivery.customerId)
                .whereEqualTo("deliveryDate", delivery.deliveryDate)
                .whereEqualTo("shift", delivery.deliveryShift.name)
                .get()
                .await()
            if (!duplicates.isEmpty) {
                return Result.failure(DuplicateDeliveryException())
            }
            val totalAmount = kotlin.math.round(delivery.quantityLitres * delivery.ratePerLitre * 100.0) / 100.0
            val cleanDelivery = delivery.copy(totalAmount = totalAmount)
            val docRef = colRef.document()
            docPath = docRef.path
            docRef.set(cleanDelivery.toCreateMap(workspaceId)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDelivery(workspaceId: String, delivery: MilkDelivery): Result<Unit> {
        var docPath = "users/$workspaceId/deliveries/${delivery.id}"
        return try {
            requireUserId()
            require(delivery.id.isNotBlank()) { "Delivery ID is required" }
            require(delivery.customerId.isNotBlank()) { "Customer is required" }
            require(delivery.quantityLitres > 0.0 && delivery.quantityLitres <= 10000.0) { "Invalid quantity" }
            require(delivery.ratePerLitre > 0.0 && delivery.ratePerLitre <= 10000.0) { "Invalid rate" }
            val colRef = db.collection("users").document(workspaceId).collection("deliveries")
            val duplicates = colRef
                .whereEqualTo("customerId", delivery.customerId)
                .whereEqualTo("deliveryDate", delivery.deliveryDate)
                .whereEqualTo("shift", delivery.deliveryShift.name)
                .get()
                .await()
            if (duplicates.documents.any { it.id != delivery.id }) {
                return Result.failure(DuplicateDeliveryException())
            }
            val totalAmount = kotlin.math.round(delivery.quantityLitres * delivery.ratePerLitre * 100.0) / 100.0
            val docRef = colRef.document(delivery.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "customerId" to delivery.customerId,
                    "customerName" to delivery.customerName.trim(),
                    "deliveryDate" to delivery.deliveryDate,
                    "shift" to delivery.deliveryShift.name,
                    "milkType" to delivery.milkKind.name,
                    "quantityLitres" to delivery.quantityLitres,
                    "ratePerLitre" to delivery.ratePerLitre,
                    "totalAmount" to totalAmount,
                    "notes" to delivery.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDelivery(workspaceId: String, deliveryId: String): Result<Unit> {
        var docPath = "users/$workspaceId/deliveries/$deliveryId"
        return try {
            requireUserId()
            require(deliveryId.isNotBlank()) { "Delivery ID is required" }
            val docRef = db.collection("users").document(workspaceId).collection("deliveries").document(deliveryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPayment(workspaceId: String, payment: CustomerPayment): Result<Unit> {
        var docPath = "users/$workspaceId/payments"
        return try {
            requireUserId()
            require(payment.customerId.isNotBlank()) { "Customer is required" }
            require(payment.amount > 0.0 && payment.amount <= 100000000.0) { "Invalid payment amount" }
            val docRef = db.collection("users").document(workspaceId).collection("payments").document()
            docPath = docRef.path
            docRef.set(payment.toCreateMap(workspaceId)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePayment(workspaceId: String, payment: CustomerPayment): Result<Unit> {
        var docPath = "users/$workspaceId/payments/${payment.id}"
        return try {
            requireUserId()
            require(payment.id.isNotBlank()) { "Payment ID is required" }
            require(payment.amount > 0.0 && payment.amount <= 100000000.0) { "Invalid payment amount" }
            val docRef = db.collection("users").document(workspaceId).collection("payments").document(payment.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "customerId" to payment.customerId,
                    "customerName" to payment.customerName.trim(),
                    "amount" to payment.amount,
                    "paymentDate" to payment.paymentDate,
                    "method" to payment.paymentMethod.name,
                    "paymentStatus" to payment.approvalStatus.name,
                    "reference" to payment.reference.trim().take(120),
                    "notes" to payment.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(workspaceId: String, paymentId: String): Result<Unit> {
        var docPath = "users/$workspaceId/payments/$paymentId"
        return try {
            requireUserId()
            require(paymentId.isNotBlank()) { "Payment ID is required" }
            val docRef = db.collection("users").document(workspaceId).collection("payments").document(paymentId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(workspaceId: String, transaction: FinanceTransaction): Result<Unit> {
        var docPath = "users/$workspaceId/transactions"
        return try {
            requireUserId()
            require(transaction.title.trim().isNotEmpty()) { "Title is required" }
            require(transaction.amount > 0.0 && transaction.amount <= 100000000.0) { "Invalid amount" }
            val docRef = db.collection("users").document(workspaceId).collection("transactions").document()
            docPath = docRef.path
            docRef.set(transaction.toCreateMap(workspaceId)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(workspaceId: String, transaction: FinanceTransaction): Result<Unit> {
        var docPath = "users/$workspaceId/transactions/${transaction.id}"
        return try {
            requireUserId()
            require(transaction.id.isNotBlank()) { "Transaction ID is required" }
            require(transaction.title.trim().isNotEmpty()) { "Title is required" }
            require(transaction.amount > 0.0 && transaction.amount <= 100000000.0) { "Invalid amount" }
            val docRef = db.collection("users").document(workspaceId).collection("transactions").document(transaction.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "type" to transaction.financeType.name,
                    "category" to transaction.financeCategory.name,
                    "title" to transaction.title.trim().take(120),
                    "amount" to transaction.amount,
                    "transactionDate" to transaction.transactionDate,
                    "source" to transaction.source.ifBlank { "MANUAL" },
                    "notes" to transaction.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(workspaceId: String, transactionId: String): Result<Unit> {
        var docPath = "users/$workspaceId/transactions/$transactionId"
        return try {
            requireUserId()
            require(transactionId.isNotBlank()) { "Transaction ID is required" }
            val docRef = db.collection("users").document(workspaceId).collection("transactions").document(transactionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPersonalTransaction(userId: String, tx: PersonalTransaction): Result<Unit> {
        var docPath = "users/$userId/personalTransactions"
        return try {
            val uid = requireUserId()
            require(uid == userId)
            require(tx.title.trim().isNotEmpty()) { "Title is required" }
            require(tx.amount > 0.0 && tx.amount <= 100000000.0) { "Invalid amount" }
            val docRef = db.collection("users").document(uid).collection("personalTransactions").document()
            docPath = docRef.path
            docRef.set(tx.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePersonalTransaction(userId: String, tx: PersonalTransaction): Result<Unit> {
        var docPath = "users/$userId/personalTransactions/${tx.id}"
        return try {
            val uid = requireUserId()
            require(uid == userId && tx.id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("personalTransactions").document(tx.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "type" to tx.financeType.name,
                    "category" to tx.personalCategory.name,
                    "title" to tx.title.trim().take(120),
                    "amount" to tx.amount,
                    "transactionDate" to tx.transactionDate,
                    "source" to tx.source.ifBlank { "MANUAL" },
                    "notes" to tx.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalTransaction(userId: String, txId: String): Result<Unit> {
        var docPath = "users/$userId/personalTransactions/$txId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("personalTransactions").document(txId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(workspaceId: String, product: ProductItem, isEdit: Boolean): Result<Unit> {
        var docPath = "users/$workspaceId/products"
        return try {
            requireUserId()
            require(product.name.trim().isNotEmpty())
            require(product.price > 0.0 && product.price <= 1000000.0)
            val col = db.collection("users").document(workspaceId).collection("products")
            if (isEdit && product.id.isNotBlank()) {
                val docRef = col.document(product.id)
                docPath = docRef.path
                val map = mutableMapOf<String, Any>(
                    "name" to product.name.trim().take(100),
                    "category" to product.productCategory.name,
                    "description" to product.description.trim().take(400),
                    "price" to product.price,
                    "unit" to product.unit.trim().ifBlank { "Unit" }.take(30),
                    "available" to product.available,
                    "deliveryAvailable" to product.deliveryAvailable,
                    "visibleToIds" to product.visibleToIds.ifEmpty { listOf("ALL") }.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (product.imageBase64.isNotBlank()) {
                    map["imageBase64"] = product.imageBase64.take(240000)
                }
                docRef.update(map).await()
            } else {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(product.toCreateMap(workspaceId)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(workspaceId: String, productId: String): Result<Unit> {
        val docPath = "users/$workspaceId/products/$productId"
        return try {
            requireUserId()
            db.collection("users").document(workspaceId).collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createOrder(workspaceId: String, order: CustomerOrder): Result<Unit> {
        var docPath = "users/$workspaceId/orders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(workspaceId).collection("orders").document()
            docPath = docRef.path
            val finalOrder = order.copy(
                customerAuthUid = order.customerAuthUid.ifBlank { uid }
            )
            docRef.set(finalOrder.toCreateMap(workspaceId)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        workspaceId: String,
        orderId: String,
        orderStatus: OrderStatus,
        paymentStatus: OrderPaymentStatus? = null
    ): Result<Unit> {
        val docPath = "users/$workspaceId/orders/$orderId"
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>(
                "orderStatus" to orderStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (paymentStatus != null) {
                map["paymentStatus"] = paymentStatus.name
            }
            db.collection("users").document(workspaceId).collection("orders").document(orderId).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        workspaceId: String,
        customerId: String,
        customerAuthUid: String,
        customerName: String,
        senderName: String,
        senderRole: UserRole,
        text: String
    ): Result<Unit> {
        var docPath = "users/$workspaceId/chats/$customerId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty())
            val threadRef = db.collection("users").document(workspaceId).collection("chats").document(customerId)
            val msgRef = threadRef.collection("messages").document()
            docPath = msgRef.path
            val threadSnap = threadRef.get().await()
            val resolvedAuthUid = customerAuthUid.ifBlank { uid }

            db.runBatch { batch ->
                if (!threadSnap.exists()) {
                    batch.set(
                        threadRef,
                        mapOf(
                            "userId" to workspaceId,
                            "customerId" to customerId,
                            "customerAuthUid" to resolvedAuthUid,
                            "customerName" to customerName.trim().ifBlank { "Customer" }.take(100),
                            "lastMessage" to cleanText.take(300),
                            "lastSenderRole" to senderRole.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        threadRef,
                        mapOf(
                            "lastMessage" to cleanText.take(300),
                            "lastSenderRole" to senderRole.name,
                            "customerName" to customerName.trim().ifBlank { "Customer" }.take(100),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    msgRef,
                    mapOf(
                        "userId" to workspaceId,
                        "threadId" to customerId,
                        "customerId" to customerId,
                        "customerAuthUid" to resolvedAuthUid,
                        "senderUid" to uid,
                        "senderName" to senderName.trim().ifBlank { senderRole.name }.take(100),
                        "senderRole" to senderRole.name,
                        "text" to cleanText,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePatroEvent(userId: String, event: PatroCustomEvent): Result<Unit> {
        var docPath = "users/$userId/patroEvents"
        return try {
            val uid = requireUserId()
            require(uid == userId)
            val docRef = db.collection("users").document(uid).collection("patroEvents").document()
            docPath = docRef.path
            docRef.set(event.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePatroEvent(userId: String, eventId: String): Result<Unit> {
        val docPath = "users/$userId/patroEvents/$eventId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("patroEvents").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitSubscriptionPayment(
        workspaceId: String,
        businessName: String,
        amountNpr: Double,
        months: Int,
        method: PaymentMethod,
        reference: String,
        notes: String
    ): Result<Unit> {
        var docPath = "subscriptionPayments"
        return try {
            val uid = requireUserId()
            val ref = db.collection("subscriptionPayments").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "workspaceId" to workspaceId,
                "ownerId" to uid,
                "businessName" to businessName.trim().ifBlank { "Gorus" }.take(100),
                "amountNpr" to amountNpr.coerceAtLeast(1.0),
                "months" to months.coerceIn(1, 24),
                "method" to method.name,
                "reference" to reference.trim().ifBlank { "APP-PAY" }.take(120),
                "status" to SubscriptionPaymentStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.trim().isNotEmpty()) {
                payload["notes"] = notes.trim().take(300)
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePlatformConfig(config: PlatformConfig): Result<Unit> {
        val docPath = "config/platform"
        return try {
            requireUserId()
            db.collection("config").document("platform").set(
                mapOf(
                    "defaultMonthlyPriceNpr" to config.defaultMonthlyPriceNpr.coerceIn(0.0, 100000.0),
                    "trialDays" to config.trialDays.coerceIn(1, 365),
                    "disabledFeatures" to config.disabledFeatures.take(20),
                    "paymentInstructions" to config.paymentInstructions.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateSubscription(
        workspaceId: String,
        status: SubscriptionStatus,
        paidUntilMs: Long,
        customMonthlyPriceNpr: Double?,
        disabledFeatures: List<String>
    ): Result<Unit> {
        val docPath = "subscriptions/$workspaceId"
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>(
                "status" to status.name,
                "paidUntilMs" to paidUntilMs.coerceAtLeast(0L),
                "disabledFeatures" to disabledFeatures.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (customMonthlyPriceNpr != null && customMonthlyPriceNpr >= 0.0) {
                map["customMonthlyPriceNpr"] = customMonthlyPriceNpr.coerceAtMost(100000.0)
            }
            db.collection("subscriptions").document(workspaceId).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminReviewSubscriptionPayment(
        payment: SubscriptionPayment,
        approved: Boolean
    ): Result<Unit> {
        val payPath = "subscriptionPayments/${payment.id}"
        return try {
            requireUserId()
            val newStatus = if (approved) SubscriptionPaymentStatus.APPROVED else SubscriptionPaymentStatus.REJECTED
            val payRef = db.collection("subscriptionPayments").document(payment.id)
            val subRef = db.collection("subscriptions").document(payment.workspaceId)
            val subSnap = subRef.get().await()

            db.runBatch { batch ->
                batch.update(
                    payRef,
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (approved && subSnap.exists()) {
                    val currentPaid = subSnap.getLong("paidUntilMs") ?: 0L
                    val base = maxOf(System.currentTimeMillis(), currentPaid)
                    val newPaidUntil = base + payment.months.coerceIn(1, 24) * 30L * 86_400_000L
                    batch.update(
                        subRef,
                        mapOf(
                            "status" to SubscriptionStatus.ACTIVE.name,
                            "paidUntilMs" to newPaidUntil,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, payPath)
            Result.failure(e)
        }
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) {
                append(chars[random.nextInt(chars.length)])
            }
        }
    }
}
