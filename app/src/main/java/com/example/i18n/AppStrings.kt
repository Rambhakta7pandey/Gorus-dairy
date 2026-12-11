package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppLanguage
import com.example.model.AppThemePreset
import com.example.model.CustomerStatus
import com.example.model.DeliveryShift
import com.example.model.DeliveryShiftPreference
import com.example.model.FeatureKey
import com.example.model.FinanceCategory
import com.example.model.FinanceType
import com.example.model.MilkType
import com.example.model.OrderStatus
import com.example.model.PaymentApprovalStatus
import com.example.model.PaymentMethod
import com.example.model.PersonalFinanceCategory
import com.example.model.ProductCategory
import com.example.model.UserRole

interface AppStrings {
    val appName: String
    val tagline: String
    val welcomeHeadline: String
    val welcomeDescription: String
    val welcomeQuote: String
    val facilityMilk: String
    val facilityBills: String
    val facilityProfit: String
    val loginOrSignUp: String
    val signInWithGoogle: String
    val signInSubtitle: String
    val signInFeature1: String
    val signInFeature2: String
    val signInFeature3: String

    // Phone OTP, MFA & Recovery
    val phoneLoginTitle: String
    val phoneNumberWithCode: String
    val sendOtp: String
    val resendOtp: String
    val resendOtpWait: String
    val enterOtpCode: String
    val verifyOtp: String
    val changePhoneNumber: String
    val orContinueWith: String
    val otpSentHint: String
    val invalidPhoneE164: String
    val errPhoneTooLong: String
    val invalidOtpCode: String
    val forgotOptionLabel: String
    val forgotDialogTitle: String
    val forgotPhoneOtpNote: String
    val forgotOtpChecklist: String
    val openGoogleRecovery: String
    val mfaChallengeTitle: String
    val mfaChallengeSubtitle: String
    val verifyMfaCode: String
    val sendMfaSms: String
    val mfaSettingsSection: String
    val mfaEnrolledDesc: String
    val mfaNotEnrolledDesc: String
    val enrollMfaButton: String
    val removeMfaButton: String
    val mfaEnrollSuccess: String
    val mfaRemoveSuccess: String
    val autoVerifyingSms: String
    val smsAutofillReadyHint: String
    val otpRateLimitWait: String
    val otpRequestsUsedHint: String
    val wrongOtpRemaining: String
    val otpVerifyLocked: String
    val errTooManyRequests: String
    val errNetworkAuth: String
    val errRecaptchaOrSetup: String
    val errExpiredCode: String
    val errSmsRegionDisabled: String
    val fastRetryWithGoogle: String
    val tryDemoLogin: String
    val demoModeBadge: String
    val demoModeExit: String
    val demoModeNotice: String

    // Role-Based Signup & Invites
    val signupTitle: String
    val signupSubtitle: String
    val chooseRoleLabel: String
    val roleOwner: String
    val roleOwnerDesc: String
    val roleStaff: String
    val roleStaffDesc: String
    val roleCustomer: String
    val roleCustomerDesc: String
    val inviteCodeLabel: String
    val inviteCodeHint: String
    val completeSignup: String
    val invalidInviteCode: String
    val teamInvitesSection: String
    val createStaffInvite: String
    val createCustomerInvite: String
    val activeInvitesLabel: String
    val copyCode: String
    val codeCopied: String
    val inviteCreated: String
    val readOnlyCustomerNotice: String
    val phoneSetupTitle: String
    val phoneSetupSubtitle: String
    val optionalRatesTitle: String

    // Sign Out
    val signOut: String
    val signOutConfirmTitle: String
    val signOutConfirmMsg: String

    // Navigation
    val navDashboard: String
    val navCustomers: String
    val navDeliveries: String
    val navPayments: String
    val navFinance: String
    val navReports: String
    val navSettings: String
    val navMore: String
    val navPatro: String
    val navStore: String
    val navChat: String
    val navAdmin: String

    // Themes
    val themeSection: String
    val themeNagarik: String
    val themeEmerald: String
    val themeHarvest: String
    val themeDark: String

    // Common actions
    val add: String
    val edit: String
    val delete: String
    val save: String
    val cancel: String
    val close: String
    val confirm: String
    val searchPlaceholder: String
    val filterAll: String
    val active: String
    val inactive: String
    val loading: String
    val retry: String
    val today: String
    val thisWeek: String
    val thisMonth: String
    val thisYear: String
    val allTime: String
    val date: String
    val fromDate: String
    val toDate: String
    val notes: String
    val notesOptional: String
    val actions: String
    val litresShort: String
    val currencySymbol: String
    val noRecordsYet: String
    val errorLoadingData: String

    // Milk Types & Shift Preferences
    val milkTypeLabel: String
    val milkCow: String
    val milkBuffalo: String
    val milkPure: String
    val milkMixed: String
    val cowRateLabel: String
    val buffaloRateLabel: String
    val pureRateLabel: String
    val preferredShiftLabel: String
    val shiftBoth: String

    // Dashboard
    val dashboardGreeting: String
    val todayTotalMilk: String
    val morningShift: String
    val eveningShift: String
    val deliveriesCompleted: String
    val activeCustomers: String
    val monthlyMilkSales: String
    val quickActions: String
    val servicesTitle: String
    val addMilkDelivery: String
    val recordPayment: String
    val addCustomer: String
    val addTransaction: String
    val weeklyMilkTrend: String
    val businessSummary: String
    val totalOutstandingDue: String
    val monthlyCollected: String
    val monthlyNetProfit: String
    val recentActivity: String
    val noRecentActivity: String

    // Customers
    val customersTitle: String
    val customerName: String
    val phoneNumber: String
    val address: String
    val ratePerLitre: String
    val registrationDate: String
    val status: String
    val editCustomer: String
    val deleteCustomerTitle: String
    val deleteCustomerMsg: String
    val customerProfile: String
    val totalMilkDelivered: String
    val totalBilled: String
    val totalPaid: String
    val outstandingBalance: String
    val advanceCredit: String
    val deliveryHistory: String
    val paymentHistory: String
    val generateBill: String
    val noCustomersMsg: String
    val customerSaved: String
    val customerDeleted: String

    // Deliveries & Route Checklist
    val deliveriesTitle: String
    val selectCustomer: String
    val quantityLitres: String
    val deliveryShift: String
    val deliveryDate: String
    val estimatedAmount: String
    val editDelivery: String
    val deleteDeliveryTitle: String
    val deleteDeliveryMsg: String
    val dailyHistory: String
    val customerWiseHistory: String
    val routeChecklistTab: String
    val pendingDeliveriesLabel: String
    val deliveredDoneLabel: String
    val markDelivered: String
    val offlineSyncNote: String
    val totalDelivered: String
    val duplicateDeliveryError: String
    val deliverySaved: String
    val deliveryDeleted: String
    val noDeliveriesMsg: String
    val noCustomersToDeliverMsg: String

    // Payments
    val paymentsTitle: String
    val paymentAmount: String
    val paymentDate: String
    val paymentMethod: String
    val methodCash: String
    val methodBankTransfer: String
    val methodEsewa: String
    val methodKhalti: String
    val methodOther: String
    val referenceNumber: String
    val paidLabel: String
    val unpaidLabel: String
    val customerBalances: String
    val transactionHistory: String
    val editPayment: String
    val deletePaymentTitle: String
    val deletePaymentMsg: String
    val paymentSaved: String
    val paymentDeleted: String
    val noPaymentsMsg: String
    val billTitle: String
    val exportBillPdf: String
    val shareBill: String
    val payMilkBill: String
    val paymentPendingBadge: String
    val paymentConfirmedBadge: String
    val paymentRejectedBadge: String
    val approvePayment: String
    val rejectPayment: String

    // Finance (Business & Personal)
    val financeTitle: String
    val financeBusinessTab: String
    val financePersonalTab: String
    val income: String
    val expense: String
    val netProfit: String
    val netLoss: String
    val category: String
    val titleLabel: String
    val transactionDate: String
    val addIncome: String
    val addExpense: String
    val editTransaction: String
    val deleteTransactionTitle: String
    val deleteTransactionMsg: String
    val financialChartTitle: String
    val catMilkSales: String
    val catProductSales: String
    val catCustomerPayments: String
    val catLoanReceived: String
    val catOtherIncome: String
    val catMilkPurchase: String
    val catDanaPitho: String
    val catGhas: String
    val catLoanRepayment: String
    val catTransportation: String
    val catSalary: String
    val catEquipment: String
    val catOtherExpense: String
    val pCatSalary: String
    val pCatPersonalSales: String
    val pCatGift: String
    val pCatFoodTiffin: String
    val pCatVegetables: String
    val pCatSchoolFees: String
    val pCatClothesDress: String
    val pCatGasElectricity: String
    val pCatHealthMedicine: String
    val pCatPersonalLoan: String
    val transactionSaved: String
    val transactionDeleted: String
    val noTransactionsMsg: String
    val exportFullPdf: String

    // Reports
    val reportsTitle: String
    val exportPdf: String
    val exportExcel: String
    val exportSuccess: String
    val exportFailed: String
    val reportDailyDist: String
    val reportShiftDist: String
    val reportMonthlyDist: String
    val reportCustomerDelivery: String
    val reportPaymentCollection: String
    val reportOutstanding: String
    val reportIncomeExpense: String
    val reportProfitLoss: String

    // Store & Orders
    val storeProductsTab: String
    val storeOrdersTab: String
    val storeCartTab: String
    val addProduct: String
    val editProduct: String
    val productName: String
    val productPrice: String
    val productUnit: String
    val productDescription: String
    val productCategory: String
    val pickPhoto: String
    val changePhoto: String
    val availableToggle: String
    val deliveryAvailableToggle: String
    val pickupOnlyBadge: String
    val deliveryAvailableBadge: String
    val visibleToAll: String
    val visibleToSelected: String
    val addToCart: String
    val orderNow: String
    val cartEmpty: String
    val placeOrder: String
    val fulfillmentDelivery: String
    val fulfillmentPickup: String
    val deliveryAddress: String
    val productSaved: String
    val productDeleted: String
    val orderPlacedMsg: String
    val orderUpdatedMsg: String
    val noProductsMsg: String
    val noOrdersMsg: String
    val pDairyMilk: String
    val pDairyCurd: String
    val pDairyGhee: String
    val pDairyPaneer: String
    val pCowDung: String
    val pFeed: String
    val pOther: String
    val orderPending: String
    val orderConfirmed: String
    val orderOutForDelivery: String
    val orderCompleted: String
    val orderCancelled: String

    // Chat
    val chatEmptyMsg: String
    val chatTypeHint: String
    val chatWithFarmer: String
    val send: String

    // Nepali Patro
    val patroTodayBtn: String
    val patroBsLabel: String
    val patroAdLabel: String
    val patroLiveTime: String
    val patroTithiLabel: String
    val patroEventsTitle: String
    val patroNoEvents: String
    val patroConverterBtn: String
    val patroAddEvent: String
    val patroEventTitleHint: String
    val patroEventSaved: String

    // Voice & AI Assistant
    val aiAssistantTitle: String
    val voiceAiEntry: String
    val voiceListening: String
    val voiceAiHint: String
    val voiceLedgerTitle: String
    val voiceLedgerHint: String
    val saveAllEntries: String
    val aiApplyAction: String
    val aiClear: String

    // Settings, Permissions, Subscription & Admin
    val settingsTitle: String
    val languageSetting: String
    val englishLabel: String
    val nepaliLabel: String
    val dairyProfileSection: String
    val businessName: String
    val ownerName: String
    val defaultMilkRate: String
    val profileSaved: String
    val accountSection: String
    val staffPermissionsTitle: String
    val permCustomers: String
    val permDeliveries: String
    val permPayments: String
    val permProducts: String
    val permFinance: String
    val permReports: String
    val permChat: String
    val subscriptionTitle: String
    val trialActiveLabel: String
    val paidActiveLabel: String
    val subscriptionExpiredMsg: String
    val upgradeNow: String
    val submitUpgradePayment: String
    val upgradePendingMsg: String
    val featureLockedMsg: String
    val adminConsoleTitle: String
    val adminFarmsTab: String
    val adminPaymentsTab: String
    val adminConfigTab: String
    val approve: String
    val reject: String
    val defaultPriceLabel: String
    val trialDaysLabel: String
    val paymentInstructionsLabel: String

    // Validation
    val errRequiredField: String
    val errInvalidPhone: String
    val errInvalidNumber: String
    val errInvalidDate: String

    fun roleLabel(role: UserRole): String = when (role) {
        UserRole.OWNER -> roleOwner
        UserRole.STAFF -> roleStaff
        UserRole.CUSTOMER -> roleCustomer
    }

    fun shiftLabel(shift: DeliveryShift): String = when (shift) {
        DeliveryShift.MORNING -> morningShift
        DeliveryShift.EVENING -> eveningShift
    }

    fun shiftPrefLabel(pref: DeliveryShiftPreference): String = when (pref) {
        DeliveryShiftPreference.MORNING -> morningShift
        DeliveryShiftPreference.EVENING -> eveningShift
        DeliveryShiftPreference.BOTH -> shiftBoth
    }

    fun milkTypeLabel(type: MilkType): String = when (type) {
        MilkType.COW -> milkCow
        MilkType.BUFFALO -> milkBuffalo
        MilkType.PURE -> milkPure
        MilkType.MIXED -> milkMixed
    }

    fun statusLabel(status: CustomerStatus): String = when (status) {
        CustomerStatus.ACTIVE -> active
        CustomerStatus.INACTIVE -> inactive
    }

    fun methodLabel(method: PaymentMethod): String = when (method) {
        PaymentMethod.CASH -> methodCash
        PaymentMethod.BANK_TRANSFER -> methodBankTransfer
        PaymentMethod.ESEWA -> methodEsewa
        PaymentMethod.KHALTI -> methodKhalti
        PaymentMethod.OTHER -> methodOther
    }

    fun paymentApprovalLabel(status: PaymentApprovalStatus): String = when (status) {
        PaymentApprovalStatus.CONFIRMED -> paymentConfirmedBadge
        PaymentApprovalStatus.PENDING -> paymentPendingBadge
        PaymentApprovalStatus.REJECTED -> paymentRejectedBadge
    }

    fun financeTypeLabel(type: FinanceType): String = when (type) {
        FinanceType.INCOME -> income
        FinanceType.EXPENSE -> expense
    }

    fun categoryLabel(category: FinanceCategory): String = when (category) {
        FinanceCategory.MILK_SALES -> catMilkSales
        FinanceCategory.PRODUCT_SALES -> catProductSales
        FinanceCategory.CUSTOMER_PAYMENTS -> catCustomerPayments
        FinanceCategory.LOAN_RECEIVED -> catLoanReceived
        FinanceCategory.OTHER_INCOME -> catOtherIncome
        FinanceCategory.MILK_PURCHASE -> catMilkPurchase
        FinanceCategory.DANA_PITHO -> catDanaPitho
        FinanceCategory.GHAS -> catGhas
        FinanceCategory.LOAN_REPAYMENT -> catLoanRepayment
        FinanceCategory.TRANSPORTATION -> catTransportation
        FinanceCategory.SALARY -> catSalary
        FinanceCategory.EQUIPMENT -> catEquipment
        FinanceCategory.OTHER_EXPENSE -> catOtherExpense
    }

    fun personalCategoryLabel(category: PersonalFinanceCategory): String = when (category) {
        PersonalFinanceCategory.SALARY -> pCatSalary
        PersonalFinanceCategory.PERSONAL_SALES -> pCatPersonalSales
        PersonalFinanceCategory.LOAN_RECEIVED -> catLoanReceived
        PersonalFinanceCategory.GIFT -> pCatGift
        PersonalFinanceCategory.OTHER_INCOME -> catOtherIncome
        PersonalFinanceCategory.FOOD_TIFFIN -> pCatFoodTiffin
        PersonalFinanceCategory.VEGETABLES -> pCatVegetables
        PersonalFinanceCategory.SCHOOL_FEES -> pCatSchoolFees
        PersonalFinanceCategory.CLOTHES_DRESS -> pCatClothesDress
        PersonalFinanceCategory.GAS_ELECTRICITY -> pCatGasElectricity
        PersonalFinanceCategory.HEALTH_MEDICINE -> pCatHealthMedicine
        PersonalFinanceCategory.TRANSPORTATION -> catTransportation
        PersonalFinanceCategory.PERSONAL_LOAN -> pCatPersonalLoan
        PersonalFinanceCategory.OTHER_EXPENSE -> catOtherExpense
    }

    fun productCategoryLabel(category: ProductCategory): String = when (category) {
        ProductCategory.MILK -> pDairyMilk
        ProductCategory.CURD -> pDairyCurd
        ProductCategory.GHEE -> pDairyGhee
        ProductCategory.PANEER -> pDairyPaneer
        ProductCategory.COW_DUNG -> pCowDung
        ProductCategory.FEED -> pFeed
        ProductCategory.OTHER -> pOther
    }

    fun orderStatusLabel(status: OrderStatus): String = when (status) {
        OrderStatus.PENDING -> orderPending
        OrderStatus.CONFIRMED -> orderConfirmed
        OrderStatus.OUT_FOR_DELIVERY -> orderOutForDelivery
        OrderStatus.COMPLETED -> orderCompleted
        OrderStatus.CANCELLED -> orderCancelled
    }

    fun themeLabel(theme: AppThemePreset): String = when (theme) {
        AppThemePreset.NAGARIK -> themeNagarik
        AppThemePreset.EMERALD -> themeEmerald
        AppThemePreset.HARVEST -> themeHarvest
        AppThemePreset.DARK -> themeDark
    }

    fun featureLabel(key: FeatureKey): String = when (key) {
        FeatureKey.STORE -> navStore
        FeatureKey.CHAT -> navChat
        FeatureKey.AI_VOICE -> voiceAiEntry
        FeatureKey.PATRO -> navPatro
        FeatureKey.FINANCE_REPORTS -> navReports
        FeatureKey.MULTI_STAFF -> createStaffInvite
    }
}

object EnglishStrings : AppStrings {
    override val appName = "Gorus"
    override val tagline = "Smart Dairy. Clear Accounts."
    override val welcomeHeadline = "Fresh Milk, Smart Dairy"
    override val welcomeDescription = "Daily milk, bills, and farm ledger."
    override val welcomeQuote = "\"Fresh from the farm to every home.\""
    override val facilityMilk = "Daily Milk"
    override val facilityBills = "Instant Bills"
    override val facilityProfit = "Voice Ledger"
    override val loginOrSignUp = "Login / Sign Up"
    override val signInWithGoogle = "Continue with Google"
    override val signInSubtitle = "Sign in quickly"
    override val signInFeature1 = "Morning & Evening Milk"
    override val signInFeature2 = "Customer Bills & Store"
    override val signInFeature3 = "Voice AI Accounts"
    override val phoneLoginTitle = "Phone Login"
    override val phoneNumberWithCode = "+977 Phone Number"
    override val sendOtp = "Send Code"
    override val resendOtp = "Resend"
    override val resendOtpWait = "Wait"
    override val enterOtpCode = "6-Digit Code"
    override val verifyOtp = "Verify"
    override val changePhoneNumber = "Change"
    override val orContinueWith = "OR"
    override val otpSentHint = "Code sent to"
    override val invalidPhoneE164 = "Enter a valid phone number"
    override val errPhoneTooLong = "Number too long. Enter 10 digits without +977."
    override val invalidOtpCode = "Enter 6-digit code"
    override val forgotOptionLabel = "Help?"
    override val forgotDialogTitle = "Sign-In Help"
    override val forgotPhoneOtpNote = "Phone login uses a real 6-digit Firebase SMS OTP."
    override val forgotOtpChecklist = "1. In Firebase Console -> Authentication -> Sign-in method, enable Phone and allow Nepal (+977) under SMS region policy (or add a test phone & code).\n2. Meanwhile, tap Continue with Google to sign in and keep your phone number."
    override val openGoogleRecovery = "Google Help"
    override val mfaChallengeTitle = "2-Step Verification"
    override val mfaChallengeSubtitle = "Enter the SMS code sent to your phone."
    override val verifyMfaCode = "Verify"
    override val sendMfaSms = "Send Code"
    override val mfaSettingsSection = "2-Step Verification"
    override val mfaEnrolledDesc = "SMS 2-step active:"
    override val mfaNotEnrolledDesc = "Optional SMS 2-step protection."
    override val enrollMfaButton = "Enable Phone 2FA"
    override val removeMfaButton = "Remove 2FA"
    override val mfaEnrollSuccess = "2FA enabled"
    override val mfaRemoveSuccess = "2FA removed"
    override val autoVerifyingSms = "Signing in..."
    override val smsAutofillReadyHint = "Auto-fills on SMS"
    override val otpRateLimitWait = "Wait"
    override val otpRequestsUsedHint = "Attempts:"
    override val wrongOtpRemaining = "Wrong code. Left:"
    override val otpVerifyLocked = "Paused for"
    override val errTooManyRequests = "Too many attempts. Wait or use Google."
    override val errNetworkAuth = "Check internet and retry."
    override val errRecaptchaOrSetup = "Phone SMS verification failed on this device. Tap Continue with Google below to keep your phone number."
    override val errExpiredCode = "Code expired. Tap Resend."
    override val errSmsRegionDisabled = "SMS for this country isn't enabled in Firebase yet. Tap Continue with Google below to sign in and keep your phone number."
    override val fastRetryWithGoogle = "Continue with Google"
    override val tryDemoLogin = "Try Demo"
    override val demoModeBadge = "Demo"
    override val demoModeExit = "Exit Demo"
    override val demoModeNotice = "Demo mode active. Sign in to save to cloud."
    override val signupTitle = "Complete Setup"
    override val signupSubtitle = "Select your role"
    override val chooseRoleLabel = "Role"
    override val roleOwner = "Owner"
    override val roleOwnerDesc = "Manage farm, staff & store"
    override val roleStaff = "Staff"
    override val roleStaffDesc = "Deliver milk & take payments"
    override val roleCustomer = "Customer"
    override val roleCustomerDesc = "Milk schedule, bills & store"
    override val inviteCodeLabel = "Invite Code (optional)"
    override val inviteCodeHint = "Enter code from Farm Owner if given"
    override val completeSignup = "Continue"
    override val invalidInviteCode = "Invalid invite code"
    override val teamInvitesSection = "Team & Customer Codes"
    override val createStaffInvite = "Staff Code"
    override val createCustomerInvite = "Customer Code"
    override val activeInvitesLabel = "Active Codes"
    override val copyCode = "Copy"
    override val codeCopied = "Copied"
    override val inviteCreated = "Code created"
    override val readOnlyCustomerNotice = "Customer Portal"
    override val phoneSetupTitle = "Verify Phone Number"
    override val phoneSetupSubtitle = "Add your phone number to link your milk & orders."
    override val optionalRatesTitle = "Milk Rates (Optional)"
    override val signOut = "Logout"
    override val signOutConfirmTitle = "Logout from Gorus?"
    override val signOutConfirmMsg = "Your records remain safely synced."
    override val navDashboard = "Home"
    override val navCustomers = "Customers"
    override val navDeliveries = "Milk Log"
    override val navPayments = "Bills"
    override val navFinance = "Accounts"
    override val navReports = "Reports"
    override val navSettings = "Settings"
    override val navMore = "Menu"
    override val navPatro = "Patro"
    override val navStore = "Store"
    override val navChat = "Chat"
    override val navAdmin = "Admin"
    override val themeSection = "App Theme"
    override val themeNagarik = "Nagarik"
    override val themeEmerald = "Emerald"
    override val themeHarvest = "Harvest"
    override val themeDark = "Dark"
    override val add = "Add"
    override val edit = "Edit"
    override val delete = "Delete"
    override val save = "Save"
    override val cancel = "Cancel"
    override val close = "Close"
    override val confirm = "Confirm"
    override val searchPlaceholder = "Search name or phone..."
    override val filterAll = "All"
    override val active = "Active"
    override val inactive = "Inactive"
    override val loading = "Loading..."
    override val retry = "Retry"
    override val today = "Daily"
    override val thisWeek = "Weekly"
    override val thisMonth = "Monthly"
    override val thisYear = "Yearly"
    override val allTime = "All"
    override val date = "Date"
    override val fromDate = "From"
    override val toDate = "To"
    override val notes = "Notes"
    override val notesOptional = "Notes (optional)"
    override val actions = "Type"
    override val litresShort = "L"
    override val currencySymbol = "Rs."
    override val noRecordsYet = "No records found"
    override val errorLoadingData = "Sync error. Check internet."
    override val milkTypeLabel = "Milk Type"
    override val milkCow = "Cow"
    override val milkBuffalo = "Buffalo"
    override val milkPure = "Pure"
    override val milkMixed = "Mixed"
    override val cowRateLabel = "Cow Rate (Rs./L)"
    override val buffaloRateLabel = "Buffalo Rate (Rs./L)"
    override val pureRateLabel = "Pure Rate (Rs./L)"
    override val preferredShiftLabel = "Delivery Shift"
    override val shiftBoth = "Both"
    override val dashboardGreeting = "Today"
    override val todayTotalMilk = "Today's Milk"
    override val morningShift = "Morning"
    override val eveningShift = "Evening"
    override val deliveriesCompleted = "Deliveries"
    override val activeCustomers = "Customers"
    override val monthlyMilkSales = "Month Sales"
    override val quickActions = "Quick Actions"
    override val servicesTitle = "Services"
    override val addMilkDelivery = "Log Milk"
    override val recordPayment = "Add Payment"
    override val addCustomer = "Add Customer"
    override val addTransaction = "Add Entry"
    override val weeklyMilkTrend = "7-Day Milk (L)"
    override val businessSummary = "Overview"
    override val totalOutstandingDue = "Due Balance"
    override val monthlyCollected = "Collected"
    override val monthlyNetProfit = "Net Profit"
    override val recentActivity = "Recent Activity"
    override val noRecentActivity = "No entries yet today."
    override val customersTitle = "Customers"
    override val customerName = "Customer Name"
    override val phoneNumber = "Phone Number"
    override val address = "Address"
    override val ratePerLitre = "Rate (Rs./L)"
    override val registrationDate = "Start Date"
    override val status = "Status"
    override val editCustomer = "Edit Customer"
    override val deleteCustomerTitle = "Delete Customer?"
    override val deleteCustomerMsg = "Remove customer from active directory?"
    override val customerProfile = "Customer Profile"
    override val totalMilkDelivered = "Total Milk"
    override val totalBilled = "Total Billed"
    override val totalPaid = "Total Paid"
    override val outstandingBalance = "Due Balance"
    override val advanceCredit = "Advance"
    override val deliveryHistory = "Deliveries"
    override val paymentHistory = "Payments"
    override val generateBill = "View Bill"
    override val noCustomersMsg = "No customers yet."
    override val customerSaved = "Customer saved"
    override val customerDeleted = "Customer removed"
    override val deliveriesTitle = "Milk Distribution"
    override val selectCustomer = "Select Customer"
    override val quantityLitres = "Quantity (L)"
    override val deliveryShift = "Shift"
    override val deliveryDate = "Date"
    override val estimatedAmount = "Total"
    override val editDelivery = "Edit Delivery"
    override val deleteDeliveryTitle = "Delete Delivery?"
    override val deleteDeliveryMsg = "Remove this milk record?"
    override val dailyHistory = "History"
    override val customerWiseHistory = "Summary"
    override val routeChecklistTab = "Route List"
    override val pendingDeliveriesLabel = "Remaining"
    override val deliveredDoneLabel = "Done"
    override val markDelivered = "Deliver"
    override val offlineSyncNote = "Works offline while delivering — syncs when online."
    override val totalDelivered = "Total Milk"
    override val duplicateDeliveryError = "Already logged for this customer & shift today."
    override val deliverySaved = "Milk saved"
    override val deliveryDeleted = "Deleted"
    override val noDeliveriesMsg = "No deliveries found."
    override val noCustomersToDeliverMsg = "Add a customer first."
    override val paymentsTitle = "Payments & Bills"
    override val paymentAmount = "Amount (Rs.)"
    override val paymentDate = "Date"
    override val paymentMethod = "Method"
    override val methodCash = "Cash"
    override val methodBankTransfer = "Bank"
    override val methodEsewa = "eSewa"
    override val methodKhalti = "Khalti"
    override val methodOther = "Other"
    override val referenceNumber = "Reference #"
    override val paidLabel = "Paid"
    override val unpaidLabel = "Due"
    override val customerBalances = "Balances"
    override val transactionHistory = "History"
    override val editPayment = "Edit Payment"
    override val deletePaymentTitle = "Delete Payment?"
    override val deletePaymentMsg = "Remove this payment record?"
    override val paymentSaved = "Payment saved"
    override val paymentDeleted = "Deleted"
    override val noPaymentsMsg = "No payments yet."
    override val billTitle = "Milk Statement"
    override val exportBillPdf = "PDF Bill"
    override val shareBill = "Share"
    override val payMilkBill = "Pay Milk Bill"
    override val paymentPendingBadge = "Pending"
    override val paymentConfirmedBadge = "Confirmed"
    override val paymentRejectedBadge = "Rejected"
    override val approvePayment = "Confirm"
    override val rejectPayment = "Reject"
    override val financeTitle = "Income & Expense"
    override val financeBusinessTab = "Business"
    override val financePersonalTab = "Personal"
    override val income = "Income"
    override val expense = "Expense"
    override val netProfit = "Net Profit"
    override val netLoss = "Net Loss"
    override val category = "Category"
    override val titleLabel = "Item / Title"
    override val transactionDate = "Date"
    override val addIncome = "Add Income"
    override val addExpense = "Add Expense"
    override val editTransaction = "Edit Entry"
    override val deleteTransactionTitle = "Delete Entry?"
    override val deleteTransactionMsg = "Remove this finance record?"
    override val financialChartTitle = "Summary"
    override val catMilkSales = "Milk Sales"
    override val catProductSales = "Product Sales"
    override val catCustomerPayments = "Customer Payments"
    override val catLoanReceived = "Loan Received"
    override val catOtherIncome = "Other Income"
    override val catMilkPurchase = "Milk Purchase"
    override val catDanaPitho = "Dana Pitho"
    override val catGhas = "Ghas / Fodder"
    override val catLoanRepayment = "Loan Repayment"
    override val catTransportation = "Transport"
    override val catSalary = "Staff Salary"
    override val catEquipment = "Equipment"
    override val catOtherExpense = "Other Expense"
    override val pCatSalary = "Salary"
    override val pCatPersonalSales = "Personal Sales"
    override val pCatGift = "Gift"
    override val pCatFoodTiffin = "Food & Tiffins"
    override val pCatVegetables = "Vegetables"
    override val pCatSchoolFees = "School Fees"
    override val pCatClothesDress = "Clothes & Dress"
    override val pCatGasElectricity = "Gas & Electricity"
    override val pCatHealthMedicine = "Health & Medicine"
    override val pCatPersonalLoan = "Personal Loan"
    override val transactionSaved = "Saved"
    override val transactionDeleted = "Deleted"
    override val noTransactionsMsg = "No records for this period."
    override val exportFullPdf = "Print PDF"
    override val reportsTitle = "Reports"
    override val exportPdf = "PDF"
    override val exportExcel = "Excel"
    override val exportSuccess = "Ready to share"
    override val exportFailed = "Export failed"
    override val reportDailyDist = "Daily Milk"
    override val reportShiftDist = "Shift Split"
    override val reportMonthlyDist = "Monthly Milk"
    override val reportCustomerDelivery = "By Customer"
    override val reportPaymentCollection = "Collections"
    override val reportOutstanding = "Due List"
    override val reportIncomeExpense = "Ledger"
    override val reportProfitLoss = "Profit & Loss"
    override val storeProductsTab = "Products"
    override val storeOrdersTab = "Orders"
    override val storeCartTab = "Cart"
    override val addProduct = "Add Product"
    override val editProduct = "Edit Product"
    override val productName = "Product Name"
    override val productPrice = "Price (Rs.)"
    override val productUnit = "Unit (Kg/L)"
    override val productDescription = "Description"
    override val productCategory = "Category"
    override val pickPhoto = "Add Photo"
    override val changePhoto = "Change Photo"
    override val availableToggle = "In Stock"
    override val deliveryAvailableToggle = "Home Delivery"
    override val pickupOnlyBadge = "Farm Pickup Only"
    override val deliveryAvailableBadge = "Delivery Available"
    override val visibleToAll = "All Customers"
    override val visibleToSelected = "Selected Only"
    override val addToCart = "Add Cart"
    override val orderNow = "Buy Now"
    override val cartEmpty = "Cart is empty"
    override val placeOrder = "Place Order"
    override val fulfillmentDelivery = "Delivery"
    override val fulfillmentPickup = "Pickup"
    override val deliveryAddress = "Delivery Address"
    override val productSaved = "Product saved"
    override val productDeleted = "Product removed"
    override val orderPlacedMsg = "Order submitted"
    override val orderUpdatedMsg = "Order updated"
    override val noProductsMsg = "No products listed yet."
    override val noOrdersMsg = "No orders yet."
    override val pDairyMilk = "Milk"
    override val pDairyCurd = "Curd / Dahi"
    override val pDairyGhee = "Ghee"
    override val pDairyPaneer = "Paneer"
    override val pCowDung = "Cow Dung / Compost"
    override val pFeed = "Feed"
    override val pOther = "Other"
    override val orderPending = "Pending"
    override val orderConfirmed = "Confirmed"
    override val orderOutForDelivery = "On the Way"
    override val orderCompleted = "Delivered"
    override val orderCancelled = "Cancelled"
    override val chatEmptyMsg = "Start a conversation"
    override val chatTypeHint = "Write or speak message..."
    override val chatWithFarmer = "Message Farmer"
    override val send = "Send"
    override val patroTodayBtn = "Today"
    override val patroBsLabel = "BS"
    override val patroAdLabel = "AD"
    override val patroLiveTime = "Nepal Time"
    override val patroTithiLabel = "Tithi"
    override val patroEventsTitle = "Festivals & Events"
    override val patroNoEvents = "No events on this date"
    override val patroConverterBtn = "BS ↔ AD"
    override val patroAddEvent = "Add Note"
    override val patroEventTitleHint = "Event or reminder..."
    override val patroEventSaved = "Event saved"
    override val aiAssistantTitle = "Gorus Voice AI"
    override val voiceAiEntry = "Voice AI"
    override val voiceListening = "Speak now..."
    override val voiceAiHint = "Speak in Nepali or English (e.g. \"Sita 2L cow milk\", \"Dana pitho 2500\")"
    override val voiceLedgerTitle = "Voice AI Ledger"
    override val voiceLedgerHint = "Speak multiple expenses/income together"
    override val saveAllEntries = "Save All"
    override val aiApplyAction = "Save Now"
    override val aiClear = "Clear"
    override val settingsTitle = "Settings"
    override val languageSetting = "Language / भाषा"
    override val englishLabel = "English"
    override val nepaliLabel = "नेपाली"
    override val dairyProfileSection = "Farm Profile & Rates"
    override val businessName = "Farm Name"
    override val ownerName = "Full Name"
    override val defaultMilkRate = "Default Rate (Rs./L)"
    override val profileSaved = "Saved"
    override val accountSection = "Account"
    override val staffPermissionsTitle = "Staff Access Control"
    override val permCustomers = "Customers"
    override val permDeliveries = "Milk Log"
    override val permPayments = "Payments"
    override val permProducts = "Products"
    override val permFinance = "Finance"
    override val permReports = "Reports"
    override val permChat = "Chat"
    override val subscriptionTitle = "Subscription Plan"
    override val trialActiveLabel = "Free Trial"
    override val paidActiveLabel = "Pro Active"
    override val subscriptionExpiredMsg = "Trial ended. Upgrade to unlock full features."
    override val upgradeNow = "Upgrade Plan"
    override val submitUpgradePayment = "Submit Payment"
    override val upgradePendingMsg = "Payment submitted for Admin verification"
    override val featureLockedMsg = "Feature locked — upgrade plan in Settings."
    override val adminConsoleTitle = "Developer Admin"
    override val adminFarmsTab = "Farms"
    override val adminPaymentsTab = "Payments"
    override val adminConfigTab = "Pricing & Flags"
    override val approve = "Approve"
    override val reject = "Reject"
    override val defaultPriceLabel = "Monthly Price (Rs.)"
    override val trialDaysLabel = "Trial Days"
    override val paymentInstructionsLabel = "Payment Info"
    override val errRequiredField = "Required"
    override val errInvalidPhone = "Enter valid phone"
    override val errInvalidNumber = "Enter valid amount"
    override val errInvalidDate = "Use YYYY-MM-DD"
}

object NepaliStrings : AppStrings {
    override val appName = "गोरस"
    override val tagline = "सजिलो डेरी, स्पष्ट हिसाब"
    override val welcomeHeadline = "ताजा दूध, सजिलो हिसाब"
    override val welcomeDescription = "दूध, बिल र आम्दानी-खर्च एकै ठाउँमा।"
    override val welcomeQuote = "\"गोठदेखि घरघरसम्म ताजा दूध।\""
    override val facilityMilk = "दैनिक दूध"
    override val facilityBills = "तुरुन्त बिल"
    override val facilityProfit = "भ्वाइस हिसाब"
    override val loginOrSignUp = "लगइन / साइन अप"
    override val signInWithGoogle = "Google बाट लगइन"
    override val signInSubtitle = "सजिलो लगइन"
    override val signInFeature1 = "बिहान र बेलुका दूध"
    override val signInFeature2 = "बिल र डेरी पसल"
    override val signInFeature3 = "बोलेरै हिसाब (AI)"
    override val phoneLoginTitle = "फोन लगइन"
    override val phoneNumberWithCode = "+977 फोन नम्बर"
    override val sendOtp = "कोड पठाउनुहोस्"
    override val resendOtp = "पुनः पठाउनुहोस्"
    override val resendOtpWait = "पर्खनुहोस्"
    override val enterOtpCode = "६-अंकको कोड"
    override val verifyOtp = "प्रमाणित गर्नुहोस्"
    override val changePhoneNumber = "बदल्नुहोस्"
    override val orContinueWith = "वा"
    override val otpSentHint = "कोड पठाइयो:"
    override val invalidPhoneE164 = "मान्य फोन नम्बर लेख्नुहोस्"
    override val errPhoneTooLong = "+977 वा सुरुको 0 नराखी १० अंक लेख्नुहोस्।"
    override val invalidOtpCode = "६-अंकको कोड लेख्नुहोस्"
    override val forgotOptionLabel = "सहयोग?"
    override val forgotDialogTitle = "लगइन सहायता"
    override val forgotPhoneOtpNote = "फोन लगइनमा वास्तविक ६-अंकको Firebase SMS OTP प्रयोग हुन्छ।"
    override val forgotOtpChecklist = "१. Firebase Console -> Authentication -> Sign-in method मा Phone र Nepal (+977) SMS region (वा Test phone नम्बर) अन गर्नुहोस्।\n२. अहिलेको लागि Google बाट लगइन गरेर फोन नम्बर सुरक्षित राख्न सकिन्छ।"
    override val openGoogleRecovery = "Google सहायता"
    override val mfaChallengeTitle = "२-चरण सुरक्षा"
    override val mfaChallengeSubtitle = "फोनमा आएको SMS कोड राख्नुहोस्।"
    override val verifyMfaCode = "प्रमाणित गर्नुहोस्"
    override val sendMfaSms = "कोड पठाउनुहोस्"
    override val mfaSettingsSection = "२-चरण सुरक्षा"
    override val mfaEnrolledDesc = "SMS सुरक्षा सक्रिय:"
    override val mfaNotEnrolledDesc = "ऐच्छिक SMS सुरक्षा थप्नुहोस्।"
    override val enrollMfaButton = "फोन 2FA थप्नुहोस्"
    override val removeMfaButton = "हटाउनुहोस्"
    override val mfaEnrollSuccess = "2FA सक्रिय गरियो"
    override val mfaRemoveSuccess = "2FA हटाइयो"
    override val autoVerifyingSms = "लगइन हुँदैछ..."
    override val smsAutofillReadyHint = "कोड स्वतः भरिनेछ"
    override val otpRateLimitWait = "पर्खनुहोस्:"
    override val otpRequestsUsedHint = "प्रयास:"
    override val wrongOtpRemaining = "गलत कोड। बाँकी:"
    override val otpVerifyLocked = "रोकिएको समय:"
    override val errTooManyRequests = "धेरै प्रयास भयो। Google प्रयोग गर्नुहोस्।"
    override val errNetworkAuth = "इन्टरनेट जाँच गर्नुहोस्।"
    override val errRecaptchaOrSetup = "यो डिभाइसमा फोन प्रमाणीकरण सफल भएन। तलको Google बाट लगइन थिच्नुहोस् — फोन नम्बर सुरक्षित रहनेछ।"
    override val errExpiredCode = "कोड सकियो। पुनः पठाउनुहोस्।"
    override val errSmsRegionDisabled = "Firebase मा यो देशको SMS कोड खुलेको छैन। तलको Google बाट लगइन थिच्नुहोस् — फोन नम्बर स्वतः सुरक्षित हुनेछ।"
    override val fastRetryWithGoogle = "Google बाट लगइन"
    override val tryDemoLogin = "डेमो हेर्नुहोस्"
    override val demoModeBadge = "डेमो"
    override val demoModeExit = "डेमो बन्द"
    override val demoModeNotice = "डेमो चलिरहेको छ। सेभ गर्न लगइन गर्नुहोस्।"
    override val signupTitle = "खाता सेटअप"
    override val signupSubtitle = "भूमिका छान्नुहोस्"
    override val chooseRoleLabel = "भूमिका"
    override val roleOwner = "सञ्चालक"
    override val roleOwnerDesc = "फार्म, स्टाफ र पसल सञ्चालन"
    override val roleStaff = "कर्मचारी"
    override val roleStaffDesc = "दूध वितरण र भुक्तानी"
    override val roleCustomer = "ग्राहक"
    override val roleCustomerDesc = "दूध समय, बिल र पसल"
    override val inviteCodeLabel = "आमन्त्रण कोड (ऐच्छिक)"
    override val inviteCodeHint = "सञ्चालकले दिएको कोड लेख्नुहोस्"
    override val completeSignup = "अगाडि बढ्नुहोस्"
    override val invalidInviteCode = "आमन्त्रण कोड मिलेन"
    override val teamInvitesSection = "कर्मचारी र ग्राहक कोड"
    override val createStaffInvite = "कर्मचारी कोड"
    override val createCustomerInvite = "ग्राहक कोड"
    override val activeInvitesLabel = "सक्रिय कोडहरू"
    override val copyCode = "कपी"
    override val codeCopied = "कपी गरियो"
    override val inviteCreated = "कोड तयार भयो"
    override val readOnlyCustomerNotice = "ग्राहक पोर्टल"
    override val phoneSetupTitle = "फोन नम्बर राख्नुहोस्"
    override val phoneSetupSubtitle = "आफ्नो दूध र अर्डर जोड्न फोन नम्बर अनिवार्य छ।"
    override val optionalRatesTitle = "दूधको दर (ऐच्छिक)"
    override val signOut = "लगआउट"
    override val signOutConfirmTitle = "गोरसबाट लगआउट गर्ने?"
    override val signOutConfirmMsg = "तपाईंको डाटा सुरक्षित रहनेछ।"
    override val navDashboard = "गृह"
    override val navCustomers = "ग्राहक"
    override val navDeliveries = "दूध लग"
    override val navPayments = "बिल"
    override val navFinance = "हिसाब"
    override val navReports = "रिपोर्ट"
    override val navSettings = "सेटिङ"
    override val navMore = "मेनु"
    override val navPatro = "पात्रो"
    override val navStore = "पसल"
    override val navChat = "कुराकानी"
    override val navAdmin = "एडमिन"
    override val themeSection = "थिम छान्नुहोस्"
    override val themeNagarik = "नागरिक"
    override val themeEmerald = "हरियो"
    override val themeHarvest = "सुनौलो"
    override val themeDark = "अँध्यारो"
    override val add = "थप्नुहोस्"
    override val edit = "सम्पादन"
    override val delete = "हटाउनुहोस्"
    override val save = "सेभ"
    override val cancel = "रद्द"
    override val close = "बन्द"
    override val confirm = "पक्का"
    override val searchPlaceholder = "नाम वा फोन खोज्नुहोस्..."
    override val filterAll = "सबै"
    override val active = "सक्रिय"
    override val inactive = "निष्क्रिय"
    override val loading = "लोड हुँदैछ..."
    override val retry = "पुनः प्रयास"
    override val today = "दैनिक"
    override val thisWeek = "साप्ताहिक"
    override val thisMonth = "मासिक"
    override val thisYear = "वार्षिक"
    override val allTime = "सबै"
    override val date = "मिति"
    override val fromDate = "देखि"
    override val toDate = "सम्म"
    override val notes = "टिप्पणी"
    override val notesOptional = "टिप्पणी (ऐच्छिक)"
    override val actions = "प्रकार"
    override val litresShort = "लि."
    override val currencySymbol = "रु."
    override val noRecordsYet = "विवरण फेला परेन"
    override val errorLoadingData = "इन्टरनेट जाँच गर्नुहोस्।"
    override val milkTypeLabel = "दूधको प्रकार"
    override val milkCow = "गाई"
    override val milkBuffalo = "भैंसी"
    override val milkPure = "शुद्ध"
    override val milkMixed = "मिश्रित"
    override val cowRateLabel = "गाई दर (रु./लि.)"
    override val buffaloRateLabel = "भैंसी दर (रु./लि.)"
    override val pureRateLabel = "शुद्ध दर (रु./लि.)"
    override val preferredShiftLabel = "वितरण समय"
    override val shiftBoth = "दुवै"
    override val dashboardGreeting = "आज"
    override val todayTotalMilk = "आजको दूध"
    override val morningShift = "बिहान"
    override val eveningShift = "बेलुका"
    override val deliveriesCompleted = "वितरण"
    override val activeCustomers = "ग्राहक"
    override val monthlyMilkSales = "मासिक बिक्री"
    override val quickActions = "छिटो कार्य"
    override val servicesTitle = "सेवाहरू"
    override val addMilkDelivery = "दूध थप्नुहोस्"
    override val recordPayment = "भुक्तानी थप्नुहोस्"
    override val addCustomer = "नयाँ ग्राहक"
    override val addTransaction = "हिसाब थप्नुहोस्"
    override val weeklyMilkTrend = "७-दिने दूध (लि.)"
    override val businessSummary = "सारांश"
    override val totalOutstandingDue = "बाँकी रकम"
    override val monthlyCollected = "संकलन"
    override val monthlyNetProfit = "खुद नाफा"
    override val recentActivity = "हालका गतिविधि"
    override val noRecentActivity = "अहिलेसम्म कुनै विवरण छैन।"
    override val customersTitle = "ग्राहकहरू"
    override val customerName = "ग्राहकको नाम"
    override val phoneNumber = "फोन नम्बर"
    override val address = "ठेगाना"
    override val ratePerLitre = "दर (रु./लि.)"
    override val registrationDate = "सुरु मिति"
    override val status = "अवस्था"
    override val editCustomer = "ग्राहक सम्पादन"
    override val deleteCustomerTitle = "ग्राहक हटाउने?"
    override val deleteCustomerMsg = "सूचीबाट ग्राहक हटाउने?"
    override val customerProfile = "ग्राहक विवरण"
    override val totalMilkDelivered = "कुल दूध"
    override val totalBilled = "कुल बिल"
    override val totalPaid = "कुल तिरेको"
    override val outstandingBalance = "बाँकी रकम"
    override val advanceCredit = "अग्रिम बचत"
    override val deliveryHistory = "दूध विवरण"
    override val paymentHistory = "भुक्तानी"
    override val generateBill = "बिल हेर्नुहोस्"
    override val noCustomersMsg = "ग्राहक सूची खाली छ।"
    override val customerSaved = "ग्राहक सेभ गरियो"
    override val customerDeleted = "हटाइयो"
    override val deliveriesTitle = "दूध वितरण"
    override val selectCustomer = "ग्राहक छान्नुहोस्"
    override val quantityLitres = "परिमाण (लि.)"
    override val deliveryShift = "समय"
    override val deliveryDate = "मिति"
    override val estimatedAmount = "जम्मा"
    override val editDelivery = "वितरण सम्पादन"
    override val deleteDeliveryTitle = "विवरण हटाउने?"
    override val deleteDeliveryMsg = "यो दूध वितरण हटाउने?"
    override val dailyHistory = "इतिहास"
    override val customerWiseHistory = "सारांश"
    override val routeChecklistTab = "वितरण सूची"
    override val pendingDeliveriesLabel = "बाँकी"
    override val deliveredDoneLabel = "सकियो"
    override val markDelivered = "दिएँ"
    override val offlineSyncNote = "बाहिर अफलाइनमा टिक लगाउन मिल्छ — नेट आएपछि आफैं सेभ हुन्छ।"
    override val totalDelivered = "कुल दूध"
    override val duplicateDeliveryError = "यो समयको दूध पहिले नै लेखिसकेको छ।"
    override val deliverySaved = "दूध सेभ गरियो"
    override val deliveryDeleted = "हटाइयो"
    override val noDeliveriesMsg = "वितरण भेटिएन।"
    override val noCustomersToDeliverMsg = "पहिले ग्राहक थप्नुहोस्।"
    override val paymentsTitle = "भुक्तानी र बिल"
    override val paymentAmount = "रकम (रु.)"
    override val paymentDate = "मिति"
    override val paymentMethod = "माध्यम"
    override val methodCash = "नगद"
    override val methodBankTransfer = "बैंक"
    override val methodEsewa = "eSewa"
    override val methodKhalti = "Khalti"
    override val methodOther = "अन्य"
    override val referenceNumber = "रसिद नं."
    override val paidLabel = "तिरेको"
    override val unpaidLabel = "बाँकी"
    override val customerBalances = "बाँकी खाता"
    override val transactionHistory = "इतिहास"
    override val editPayment = "भुक्तानी सम्पादन"
    override val deletePaymentTitle = "भुक्तानी हटाउने?"
    override val deletePaymentMsg = "यो भुक्तानी हटाउने?"
    override val paymentSaved = "भुक्तानी सेभ गरियो"
    override val paymentDeleted = "हटाइयो"
    override val noPaymentsMsg = "भुक्तानी विवरण छैन।"
    override val billTitle = "दूध बिल"
    override val exportBillPdf = "PDF बिल"
    override val shareBill = "सेयर"
    override val payMilkBill = "दूध बिल तिर्नुहोस्"
    override val paymentPendingBadge = "पर्खाइमा"
    override val paymentConfirmedBadge = "स्वीकृत"
    override val paymentRejectedBadge = "अस्वीकृत"
    override val approvePayment = "स्वीकार"
    override val rejectPayment = "अस्वीकार"
    override val financeTitle = "आम्दानी र खर्च"
    override val financeBusinessTab = "व्यवसाय"
    override val financePersonalTab = "व्यक्तिगत"
    override val income = "आम्दानी"
    override val expense = "खर्च"
    override val netProfit = "खुद नाफा"
    override val netLoss = "खुद नोक्सान"
    override val category = "वर्ग"
    override val titleLabel = "शीर्षक / सामान"
    override val transactionDate = "मिति"
    override val addIncome = "आम्दानी थप्नुहोस्"
    override val addExpense = "खर्च थप्नुहोस्"
    override val editTransaction = "सम्पादन"
    override val deleteTransactionTitle = "हटाउने?"
    override val deleteTransactionMsg = "यो हिसाब विवरण हटाउने?"
    override val financialChartTitle = "सारांश"
    override val catMilkSales = "दूध बिक्री"
    override val catProductSales = "सामान बिक्री"
    override val catCustomerPayments = "ग्राहक भुक्तानी"
    override val catLoanReceived = "ऋण लिएको"
    override val catOtherIncome = "अन्य आम्दानी"
    override val catMilkPurchase = "दूध खरिद"
    override val catDanaPitho = "दाना पिठो"
    override val catGhas = "घाँस / पराल"
    override val catLoanRepayment = "ऋण तिरेको"
    override val catTransportation = "यातायात"
    override val catSalary = "तलब"
    override val catEquipment = "उपकरण"
    override val catOtherExpense = "अन्य खर्च"
    override val pCatSalary = "तलब"
    override val pCatPersonalSales = "व्यक्तिगत बिक्री"
    override val pCatGift = "उपहार"
    override val pCatFoodTiffin = "खाना र खाजा"
    override val pCatVegetables = "तरकारी"
    override val pCatSchoolFees = "स्कुल शुल्क"
    override val pCatClothesDress = "लुगा / कपडा"
    override val pCatGasElectricity = "ग्यास र बिजुली"
    override val pCatHealthMedicine = "स्वास्थ्य र औषधि"
    override val pCatPersonalLoan = "व्यक्तिगत ऋण"
    override val transactionSaved = "सेभ गरियो"
    override val transactionDeleted = "हटाइयो"
    override val noTransactionsMsg = "यस अवधिमा विवरण छैन।"
    override val exportFullPdf = "PDF प्रिन्ट"
    override val reportsTitle = "रिपोर्ट"
    override val exportPdf = "PDF"
    override val exportExcel = "Excel"
    override val exportSuccess = "तयार भयो"
    override val exportFailed = "निर्यात भएन"
    override val reportDailyDist = "दैनिक दूध"
    override val reportShiftDist = "समय अनुसार"
    override val reportMonthlyDist = "मासिक दूध"
    override val reportCustomerDelivery = "ग्राहक अनुसार"
    override val reportPaymentCollection = "संकलन"
    override val reportOutstanding = "बाँकी सूची"
    override val reportIncomeExpense = "लेजर"
    override val reportProfitLoss = "नाफा र नोक्सान"
    override val storeProductsTab = "सामान"
    override val storeOrdersTab = "अर्डर"
    override val storeCartTab = "झोला"
    override val addProduct = "सामान थप्नुहोस्"
    override val editProduct = "सामान सम्पादन"
    override val productName = "सामानको नाम"
    override val productPrice = "मूल्य (रु.)"
    override val productUnit = "एकाइ (केजी/लि.)"
    override val productDescription = "विवरण"
    override val productCategory = "प्रकार"
    override val pickPhoto = "फोटो राख्नुहोस्"
    override val changePhoto = "फोटो बदल्नुहोस्"
    override val availableToggle = "उपलब्ध छ"
    override val deliveryAvailableToggle = "डेलिभरी उपलब्ध"
    override val pickupOnlyBadge = "फार्ममा आएर लिने"
    override val deliveryAvailableBadge = "घरमै डेलिभरी"
    override val visibleToAll = "सबै ग्राहकलाई"
    override val visibleToSelected = "छानिएका ग्राहकलाई"
    override val addToCart = "झोलामा"
    override val orderNow = "किन्नुहोस्"
    override val cartEmpty = "झोला खाली छ"
    override val placeOrder = "अर्डर पठाउनुहोस्"
    override val fulfillmentDelivery = "डेलिभरी"
    override val fulfillmentPickup = "फार्मबाट लिने"
    override val deliveryAddress = "डेलिभरी ठेगाना"
    override val productSaved = "सामान सेभ गरियो"
    override val productDeleted = "सामान हटाइयो"
    override val orderPlacedMsg = "अर्डर पठाइयो"
    override val orderUpdatedMsg = "अर्डर अद्यावधिक भयो"
    override val noProductsMsg = "कुनै सामान राखिएको छैन।"
    override val noOrdersMsg = "अर्डर छैन।"
    override val pDairyMilk = "दूध"
    override val pDairyCurd = "दही"
    override val pDairyGhee = "घ्यू"
    override val pDairyPaneer = "पनिर"
    override val pCowDung = "गोबर / मल"
    override val pFeed = "दाना"
    override val pOther = "अन्य"
    override val orderPending = "पर्खाइमा"
    override val orderConfirmed = "स्वीकृत"
    override val orderOutForDelivery = "बाटोमा"
    override val orderCompleted = "पूरा भयो"
    override val orderCancelled = "रद्द"
    override val chatEmptyMsg = "सन्देश सुरु गर्नुहोस्"
    override val chatTypeHint = "लेख्नुहोस् वा बोल्नुहोस्..."
    override val chatWithFarmer = "फार्मरसँग कुराकानी"
    override val send = "पठाउनुहोस्"
    override val patroTodayBtn = "आज"
    override val patroBsLabel = "वि.सं."
    override val patroAdLabel = "इ.सं."
    override val patroLiveTime = "नेपाली समय"
    override val patroTithiLabel = "तिथि"
    override val patroEventsTitle = "चाडपर्व र कार्यक्रम"
    override val patroNoEvents = "कुनै कार्यक्रम छैन"
    override val patroConverterBtn = "वि.सं. ↔ इ.सं."
    override val patroAddEvent = "नोट थप्नुहोस्"
    override val patroEventTitleHint = "कार्यक्रम वा सम्झना..."
    override val patroEventSaved = "सेभ गरियो"
    override val aiAssistantTitle = "गोरस भ्वाइस AI"
    override val voiceAiEntry = "बोलेर लेख्नुहोस्"
    override val voiceListening = "बोल्नुहोस्..."
    override val voiceAiHint = "बोल्नुहोस् (उदा: \"सीतालाई २ लिटर गाईको दूध\", \"दाना पिठो २५००\")"
    override val voiceLedgerTitle = "भ्वाइस AI हिसाब"
    override val voiceLedgerHint = "धेरै खर्च वा आम्दानी एकैचोटि बोल्नुहोस्"
    override val saveAllEntries = "सबै सेभ गर्नुहोस्"
    override val aiApplyAction = "सेभ गर्नुहोस्"
    override val aiClear = "हटाउनुहोस्"
    override val settingsTitle = "सेटिङ"
    override val languageSetting = "भाषा / Language"
    override val englishLabel = "English"
    override val nepaliLabel = "नेपाली"
    override val dairyProfileSection = "फार्म विवरण र दूध दर"
    override val businessName = "फार्मको नाम"
    override val ownerName = "तपाईंको पूरा नाम"
    override val defaultMilkRate = "सामान्य दर (रु./लि.)"
    override val profileSaved = "सेभ गरियो"
    override val accountSection = "खाता"
    override val staffPermissionsTitle = "कर्मचारी अनुमति"
    override val permCustomers = "ग्राहक"
    override val permDeliveries = "दूध लग"
    override val permPayments = "भुक्तानी"
    override val permProducts = "सामान"
    override val permFinance = "हिसाब"
    override val permReports = "रिपोर्ट"
    override val permChat = "कुराकानी"
    override val subscriptionTitle = "सदस्यता योजना"
    override val trialActiveLabel = "निःशुल्क ट्रायल"
    override val paidActiveLabel = "प्रो सक्रिय"
    override val subscriptionExpiredMsg = "ट्रायल सकियो। सबै सुविधा खोल्न अपग्रेड गर्नुहोस्।"
    override val upgradeNow = "अपग्रेड गर्नुहोस्"
    override val submitUpgradePayment = "भुक्तानी पठाउनुहोस्"
    override val upgradePendingMsg = "एडमिन प्रमाणीकरणको लागि पठाइयो"
    override val featureLockedMsg = "सुविधा बन्द छ — सेटिङमा अपग्रेड गर्नुहोस्।"
    override val adminConsoleTitle = "एडमिन प्यानल"
    override val adminFarmsTab = "फार्महरू"
    override val adminPaymentsTab = "भुक्तानी"
    override val adminConfigTab = "मूल्य र सुविधा"
    override val approve = "स्वीकार"
    override val reject = "अस्वीकार"
    override val defaultPriceLabel = "मासिक शुल्क (रु.)"
    override val trialDaysLabel = "ट्रायल दिन"
    override val paymentInstructionsLabel = "भुक्तानी विवरण"
    override val errRequiredField = "आवश्यक छ"
    override val errInvalidPhone = "मान्य फोन नम्बर लेख्नुहोस्"
    override val errInvalidNumber = "मान्य रकम लेख्नुहोस्"
    override val errInvalidDate = "YYYY-MM-DD ढाँचा"
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.NEPALI -> NepaliStrings
}

val LocalStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
