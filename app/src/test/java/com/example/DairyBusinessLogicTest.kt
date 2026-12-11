package com.example

import com.example.data.DemoDairyStore
import com.example.data.DuplicateDeliveryException
import com.example.i18n.stringsFor
import com.example.model.AppLanguage
import com.example.model.Customer
import com.example.model.CustomerBalanceSummary
import com.example.model.CustomerPayment
import com.example.model.FinanceCategory
import com.example.model.FinanceType
import com.example.model.MilkDelivery
import com.example.model.MilkType
import com.example.model.PersonalFinanceCategory
import com.example.model.SubscriptionStatus
import com.example.model.UserProfile
import com.example.model.WorkspaceSubscription
import com.example.model.normalizePhoneKey
import com.example.ui.auth.AuthFailureKind
import com.example.ui.auth.OtpRateLimitState
import com.example.ui.auth.OtpRateLimiter
import com.example.ui.auth.classifyAuthException
import com.example.ui.auth.computeSkyCycle
import com.example.ui.components.PhoneValidationResult
import com.example.ui.components.defaultNepalCountry
import com.example.ui.components.formatE164Phone
import com.example.ui.components.splitE164Phone
import com.example.ui.components.validateAndNormalizeE164Phone
import com.example.util.BsDate
import com.example.util.DairyFormat
import com.example.util.NepaliPatro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DairyBusinessLogicTest {
    @Test
    fun customerBalanceCalculatesDueAndAdvanceCorrectly() {
        val customer = Customer(id = "c1", name = "Sita", phone = "9841000000", ratePerLitre = 110.0)
        val dueSummary = CustomerBalanceSummary(
            customer = customer,
            totalLitres = 10.0,
            morningLitres = 6.0,
            eveningLitres = 4.0,
            deliveryCount = 5,
            totalBilled = 1100.0,
            totalPaid = 700.0
        )
        assertEquals(400.0, dueSummary.outstandingBalance, 0.001)
        assertEquals(0.0, dueSummary.advanceCredit, 0.001)

        val overpaid = dueSummary.copy(totalPaid = 1250.0)
        assertEquals(0.0, overpaid.outstandingBalance, 0.001)
        assertEquals(150.0, overpaid.advanceCredit, 0.001)
    }

    @Test
    fun dateValidationAndRangeWorkCorrectly() {
        assertTrue(DairyFormat.isValidDate("2026-12-10"))
        assertFalse(DairyFormat.isValidDate("2026-13-40"))
        assertFalse(DairyFormat.isValidDate("10-12-2026"))
        assertTrue(DairyFormat.isWithinRange("2026-12-10", "2026-12-01", "2026-12-31"))
        assertFalse(DairyFormat.isWithinRange("2026-11-30", "2026-12-01", "2026-12-31"))
    }

    @Test
    fun financeAndPersonalCategoriesAreComplete() {
        assertEquals(5, FinanceCategory.forType(FinanceType.INCOME).size)
        assertEquals(8, FinanceCategory.forType(FinanceType.EXPENSE).size)
        assertTrue(FinanceCategory.DANA_PITHO in FinanceCategory.forType(FinanceType.EXPENSE))
        assertTrue(FinanceCategory.GHAS in FinanceCategory.forType(FinanceType.EXPENSE))

        assertEquals(5, PersonalFinanceCategory.forType(FinanceType.INCOME).size)
        assertEquals(9, PersonalFinanceCategory.forType(FinanceType.EXPENSE).size)
        assertTrue(PersonalFinanceCategory.SCHOOL_FEES in PersonalFinanceCategory.forType(FinanceType.EXPENSE))
        assertTrue(PersonalFinanceCategory.FOOD_TIFFIN in PersonalFinanceCategory.forType(FinanceType.EXPENSE))
    }

    @Test
    fun nepaliPatroConversionsAndEventsAreAccurate() {
        assertEquals(BsDate(2075, 1, 1), NepaliPatro.adToBs(2018, 4, 14))
        assertEquals(BsDate(2081, 1, 1), NepaliPatro.adToBs(2024, 4, 13))
        assertEquals(BsDate(2082, 1, 1), NepaliPatro.adToBs(2025, 4, 14))
        assertEquals(BsDate(2083, 1, 1), NepaliPatro.adToBs(2026, 4, 14))

        val bsDec11 = NepaliPatro.adDateStringToBs("2026-12-11")
        assertEquals("2026-12-11", NepaliPatro.bsToAdDateString(bsDec11))

        val newYearEvents = NepaliPatro.eventsForBsDate(BsDate(2083, 1, 1))
        assertTrue(newYearEvents.any { it.isPublicHoliday && it.titleEn.contains("New Year") })
        assertEquals("२०८३", NepaliPatro.toDevanagariDigits("2083"))
    }

    @Test
    fun multiTypeMilkRatesAndSubscriptionTrialWork() {
        val profile = UserProfile(
            defaultPricePerLitre = 110.0,
            cowRatePerLitre = 105.0,
            buffaloRatePerLitre = 130.0,
            pureRatePerLitre = 160.0
        )
        val customer = Customer(
            name = "Ram",
            phone = "+9779841234567",
            ratePerLitre = 115.0,
            buffaloRatePerLitre = 135.0
        )
        assertEquals(115.0, customer.rateFor(MilkType.COW, profile), 0.001)
        assertEquals(135.0, customer.rateFor(MilkType.BUFFALO, profile), 0.001)

        val now = 1_000_000_000L
        val activeTrial = WorkspaceSubscription(
            status = SubscriptionStatus.TRIAL.name,
            trialEndsAtMs = now + 5 * 86_400_000L
        )
        assertTrue(activeTrial.isPremiumActive(now))
        assertEquals(5, activeTrial.daysRemaining(now))

        val expiredTrial = activeTrial.copy(trialEndsAtMs = now - 1000L)
        assertFalse(expiredTrial.isPremiumActive(now))
        assertEquals(0, expiredTrial.daysRemaining(now))
    }

    @Test
    fun phoneNormalizationDeduplicatesCustomers() {
        assertEquals("9841223344", normalizePhoneKey("+977 984-122-3344"))
        assertEquals("9841223344", normalizePhoneKey("09841223344"))
        assertEquals("9841223344", normalizePhoneKey("९८४१२२३३४४"))

        val store = DemoDairyStore()
        val startCount = store.customers.value.size
        // Same phone as demo_c1 (+9779841223344) should merge instead of duplicate
        store.saveCustomer(
            Customer(name = "Sita Updated", phone = "09841223344", ratePerLitre = 115.0),
            isEdit = false
        )
        assertEquals(startCount, store.customers.value.size)
        assertTrue(store.customers.value.any { it.name == "Sita Updated" && it.ratePerLitre == 115.0 })
    }

    @Test
    fun nepalCountryDefaultAndPhoneFormattingWork() {
        val nepal = defaultNepalCountry()
        assertEquals("+977", nepal.dialCode)
        assertEquals("+9779841000000", formatE164Phone(nepal, "9841000000"))

        val (parsedCountry, local) = splitE164Phone("+91 9876543210", nepal)
        assertEquals("+91", parsedCountry.dialCode)
        assertEquals("9876543210", local)

        assertEquals(PhoneValidationResult.Valid("+9779841000000"), validateAndNormalizeE164Phone("9841000000"))
        assertEquals(PhoneValidationResult.Valid("+9779741234567"), validateAndNormalizeE164Phone("9741234567"))
        assertEquals(PhoneValidationResult.Valid("+9779612345678"), validateAndNormalizeE164Phone("9612345678"))
        assertEquals(PhoneValidationResult.Valid("+9779123456789"), validateAndNormalizeE164Phone("9123456789"))
        assertEquals(PhoneValidationResult.Valid("+9779841000000"), validateAndNormalizeE164Phone("+9779841000000"))
        assertEquals(PhoneValidationResult.Valid("+9779741234567"), validateAndNormalizeE164Phone("+977 974-123-4567"))
        assertEquals(PhoneValidationResult.Valid("+9779841000000"), validateAndNormalizeE164Phone("9779841000000"))
        assertEquals(PhoneValidationResult.Valid("+9779841000000"), validateAndNormalizeE164Phone("09841000000"))
        assertEquals(PhoneValidationResult.Valid("+9779841000000"), validateAndNormalizeE164Phone("+97709841000000"))
        assertEquals(PhoneValidationResult.Valid("+9779841000000"), validateAndNormalizeE164Phone("009779841000000"))
        assertEquals(PhoneValidationResult.Valid("+9779860981847"), validateAndNormalizeE164Phone("09779860981847"))
        assertEquals(PhoneValidationResult.Valid("+97714412345"), validateAndNormalizeE164Phone("014412345"))
        assertEquals(PhoneValidationResult.Valid("+919876543210"), validateAndNormalizeE164Phone("0919876543210"))
        assertEquals(PhoneValidationResult.Valid("+9779841000000"), validateAndNormalizeE164Phone("९८४१००००००"))
        assertEquals(PhoneValidationResult.TooLong, validateAndNormalizeE164Phone("+9779841000000123"))
        assertEquals(PhoneValidationResult.EmptyOrTooShort, validateAndNormalizeE164Phone("9841"))
    }

    @Test
    fun otpRateLimiterProgressiveCooldownsAndWindowReset() {
        val start = 1_000_000L
        var state = OtpRateLimitState()

        state = OtpRateLimiter.onOtpSent(state, "+9779800000000", start)
        assertEquals(1, state.requestCountInWindow)
        assertEquals(25L, OtpRateLimiter.sendCooldownSeconds(state, start))

        state = OtpRateLimiter.onOtpSent(state, "+9779800000000", start + 30_000L)
        assertEquals(2, state.requestCountInWindow)
        assertEquals(10L, OtpRateLimiter.sendCooldownSeconds(state, start + 30_000L))

        state = OtpRateLimiter.onOtpSent(state, "+9779800000000", start + 45_000L)
        assertEquals(3, state.requestCountInWindow)
        assertEquals(30L, OtpRateLimiter.sendCooldownSeconds(state, start + 45_000L))

        state = OtpRateLimiter.onOtpSent(state, "+9779800000000", start + 80_000L)
        assertEquals(4, state.requestCountInWindow)
        assertEquals(60L, OtpRateLimiter.sendCooldownSeconds(state, start + 80_000L))

        state = OtpRateLimiter.onOtpSent(state, "+9779800000000", start + 145_000L)
        assertEquals(5, state.requestCountInWindow)
        assertEquals(120L, OtpRateLimiter.sendCooldownSeconds(state, start + 145_000L))

        state = OtpRateLimiter.onOtpSent(state, "+9779800000000", start + 270_000L)
        assertEquals(6, state.requestCountInWindow)
        assertEquals(180L, OtpRateLimiter.sendCooldownSeconds(state, start + 270_000L))

        val afterWindow = start + OtpRateLimiter.REQUEST_WINDOW_MS + 10_000L
        state = OtpRateLimiter.onOtpSent(state, "+9779800000000", afterWindow)
        assertEquals(1, state.requestCountInWindow)
        assertEquals(25L, OtpRateLimiter.sendCooldownSeconds(state, afterWindow))
    }

    @Test
    fun otpRateLimiterIncreasesWaitOnRepeatedServerErrors() {
        val now = 5_000_000L
        var state = OtpRateLimitState()

        state = OtpRateLimiter.onServerRateLimited(state, now)
        assertEquals(25L, OtpRateLimiter.sendCooldownSeconds(state, now))

        state = OtpRateLimiter.onServerRateLimited(state, now + 26_000L)
        assertEquals(10L, OtpRateLimiter.sendCooldownSeconds(state, now + 26_000L))

        state = OtpRateLimiter.onServerRateLimited(state, now + 37_000L)
        assertEquals(30L, OtpRateLimiter.sendCooldownSeconds(state, now + 37_000L))

        state = OtpRateLimiter.onServerRateLimited(state, now + 68_000L)
        assertEquals(60L, OtpRateLimiter.sendCooldownSeconds(state, now + 68_000L))
    }

    @Test
    fun otpRateLimiterAllowsCorrectedPhoneNumberDuringSingleNumberCooldown() {
        val now = 3_000_000L
        var state = OtpRateLimiter.onOtpSent(OtpRateLimitState(), "+9779800000001", now)
        assertEquals(25L, OtpRateLimiter.effectiveSendCooldownSeconds(state, "+9779800000001", now))
        assertEquals(0L, OtpRateLimiter.effectiveSendCooldownSeconds(state, "+9779860981847", now))

        // At max window cap, global cooldown protects all numbers
        state = state.copy(requestCountInWindow = OtpRateLimiter.MAX_REQUESTS_PER_WINDOW)
        assertEquals(25L, OtpRateLimiter.effectiveSendCooldownSeconds(state, "+9779860981847", now))
    }

    @Test
    fun otpRateLimiterLocksOutAfterFiveWrongAttemptsAndRecovers() {
        val now = 2_000_000L
        var state = OtpRateLimitState(lastPhoneE164 = "+9779800000000")

        repeat(4) { idx ->
            state = OtpRateLimiter.onFailedVerifyAttempt(state, now + idx * 1_000L)
            assertFalse(OtpRateLimiter.isVerifyLocked(state, now + idx * 1_000L))
            assertEquals(4 - idx, OtpRateLimiter.remainingVerifyAttempts(state, now + idx * 1_000L))
        }

        state = OtpRateLimiter.onFailedVerifyAttempt(state, now + 5_000L)
        assertTrue(OtpRateLimiter.isVerifyLocked(state, now + 5_000L))
        assertEquals(30L, OtpRateLimiter.verifyLockSeconds(state, now + 5_000L))
        assertEquals(0, OtpRateLimiter.remainingVerifyAttempts(state, now + 5_000L))

        val afterLock = now + 5_000L + OtpRateLimiter.WRONG_OTP_LOCKOUT_MS + 1_000L
        assertFalse(OtpRateLimiter.isVerifyLocked(state, afterLock))
        assertEquals(5, OtpRateLimiter.remainingVerifyAttempts(state, afterLock))

        val cleared = OtpRateLimiter.onVerifySucceeded("+9779800000000")
        assertEquals("+9779800000000", cleared.lastPhoneE164)
        assertEquals(0, cleared.failedVerifyAttempts)
        assertEquals(0L, cleared.resendAvailableAtMs)
    }

    @Test
    fun demoDairyStoreSupportsInteractiveCrudAndDuplicateGuard() {
        val store = DemoDairyStore()
        val initialCount = store.customers.value.size
        assertTrue(initialCount >= 3)

        val custResult = store.saveCustomer(
            Customer(name = "Ramesh Karki", phone = "+9779801112233", ratePerLitre = 115.0),
            isEdit = false
        )
        assertTrue(custResult.isSuccess)
        assertEquals(initialCount + 1, store.customers.value.size)

        val today = DairyFormat.todayDate()
        val existing = store.deliveries.value.first { it.deliveryDate == today }
        val dupResult = store.saveDelivery(
            MilkDelivery(
                customerId = existing.customerId,
                customerName = existing.customerName,
                deliveryDate = existing.deliveryDate,
                shift = existing.shift,
                quantityLitres = 1.0,
                ratePerLitre = 110.0,
                totalAmount = 110.0
            ),
            isEdit = false
        )
        assertTrue(dupResult.exceptionOrNull() is DuplicateDeliveryException)

        val payCount = store.payments.value.size
        val payResult = store.savePayment(
            CustomerPayment(
                customerId = existing.customerId,
                customerName = existing.customerName,
                amount = 200.0,
                paymentDate = today
            ),
            isEdit = false
        )
        assertTrue(payResult.isSuccess)
        assertEquals(payCount + 1, store.payments.value.size)
    }

    @Test
    fun smsOtpExtractorParsesSixDigitCodesCleanly() {
        assertEquals("482910", OtpRateLimiter.extractOtpFromSmsMessage("482910 is your verification code for Gorus Dairy."))
        assertEquals("123456", OtpRateLimiter.extractOtpFromSmsMessage("<#> Your Gorus Dairy OTP is 123456\nFA+9qCX9VSu"))
        assertNull(OtpRateLimiter.extractOtpFromSmsMessage("Welcome to Gorus Dairy!"))
    }

    @Test
    fun skyCycleTracksSunriseNoonSunsetAndNight() {
        val sunrise = computeSkyCycle(6.0f)
        assertTrue(sunrise.isDaytime)
        assertTrue(sunrise.sunXFraction < 0.2f)
        assertTrue(sunrise.brightness in 0.4f..0.7f)

        val noon = computeSkyCycle(12.0f)
        assertTrue(noon.isDaytime)
        assertEquals(1.0f, noon.brightness, 0.01f)
        assertEquals(0f, noon.starAlpha, 0.01f)
        assertEquals(0f, noon.houseLightAlpha, 0.01f)
        assertTrue(noon.sunYFraction < sunrise.sunYFraction)

        val sunset = computeSkyCycle(17.75f)
        assertTrue(sunset.isDaytime)
        assertTrue(sunset.sunXFraction > 0.8f)
        assertTrue(sunset.houseLightAlpha > 0.5f)

        val night = computeSkyCycle(22.0f)
        assertFalse(night.isDaytime)
        assertTrue(night.starAlpha > 0.7f)
        assertTrue(night.houseLightAlpha > 0.8f)
        assertTrue(night.brightness < 0.3f)
    }

    @Test
    fun authFailureClassifierMapsSmsRegionAndTooLongErrors() {
        val regionFailure = classifyAuthException(
            IllegalStateException("SMS unable to be sent until this region enabled by the app developer. 17006")
        )
        assertEquals(AuthFailureKind.SMS_REGION_DISABLED, regionFailure.kind)

        val tooLongFailure = classifyAuthException(
            IllegalStateException("The format of the phone number provided is incorrect. [ TOO_LONG ] 17042")
        )
        assertEquals(AuthFailureKind.PHONE_TOO_LONG, tooLongFailure.kind)

        val playIntegrityFailure = classifyAuthException(
            IllegalStateException("Error validating application identity via Play Integrity. 17093")
        )
        assertEquals(AuthFailureKind.VERIFICATION_FAILED, playIntegrityFailure.kind)
    }
}
