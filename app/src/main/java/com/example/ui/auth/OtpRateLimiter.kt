package com.example.ui.auth

data class OtpRateLimitState(
    val windowStartMs: Long = 0L,
    val requestCountInWindow: Int = 0,
    val resendAvailableAtMs: Long = 0L,
    val failedVerifyAttempts: Int = 0,
    val verifyBlockedUntilMs: Long = 0L,
    val lastPhoneE164: String = ""
)

object OtpRateLimiter {
    const val REQUEST_WINDOW_MS = 10 * 60 * 1000L
    const val MAX_REQUESTS_PER_WINDOW = 6
    const val MAX_WRONG_OTP_ATTEMPTS = 5
    const val WRONG_OTP_LOCKOUT_MS = 30_000L
    const val MAX_COOLDOWN_MS = 180_000L

    private val OTP_WORD_BOUNDARY_REGEX = Regex("\\b(\\d{6})\\b")
    private val OTP_FALLBACK_REGEX = Regex("(\\d{6})")

    fun sendCooldownSeconds(state: OtpRateLimitState, nowMs: Long = System.currentTimeMillis()): Long {
        val diff = (state.resendAvailableAtMs - nowMs).coerceAtMost(MAX_COOLDOWN_MS)
        if (diff <= 0L) return 0L
        return (diff + 999L) / 1000L
    }

    fun effectiveSendCooldownSeconds(
        state: OtpRateLimitState,
        candidatePhoneE164: String,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val rawWait = sendCooldownSeconds(state, nowMs)
        if (rawWait <= 0L) return 0L
        if (activeRequestsInWindow(state, nowMs) >= MAX_REQUESTS_PER_WINDOW) return rawWait
        if (candidatePhoneE164.isNotBlank() &&
            state.lastPhoneE164.isNotBlank() &&
            candidatePhoneE164 != state.lastPhoneE164
        ) {
            return 0L
        }
        return rawWait
    }

    fun verifyLockSeconds(state: OtpRateLimitState, nowMs: Long = System.currentTimeMillis()): Long {
        val diff = (state.verifyBlockedUntilMs - nowMs).coerceAtMost(MAX_COOLDOWN_MS)
        if (diff <= 0L) return 0L
        return (diff + 999L) / 1000L
    }

    fun activeRequestsInWindow(state: OtpRateLimitState, nowMs: Long = System.currentTimeMillis()): Int {
        if (state.windowStartMs <= 0L || nowMs - state.windowStartMs > REQUEST_WINDOW_MS) {
            return 0
        }
        return state.requestCountInWindow.coerceAtLeast(0)
    }

    fun isVerifyLocked(state: OtpRateLimitState, nowMs: Long = System.currentTimeMillis()): Boolean {
        return nowMs < state.verifyBlockedUntilMs
    }

    fun remainingVerifyAttempts(state: OtpRateLimitState, nowMs: Long = System.currentTimeMillis()): Int {
        if (state.verifyBlockedUntilMs in 1L..nowMs && state.failedVerifyAttempts >= MAX_WRONG_OTP_ATTEMPTS) {
            return MAX_WRONG_OTP_ATTEMPTS
        }
        return (MAX_WRONG_OTP_ATTEMPTS - state.failedVerifyAttempts).coerceIn(0, MAX_WRONG_OTP_ATTEMPTS)
    }

    /**
     * Progressive OTP cooldown schedule:
     * 1st wait = 25s, 2nd wait = 10s, 3rd wait = 30s, then increases (60s -> 120s -> 180s) if more errors/requests occur.
     */
    fun nextSendCooldownMs(requestCountInWindow: Int): Long = when {
        requestCountInWindow <= 1 -> 25_000L
        requestCountInWindow == 2 -> 10_000L
        requestCountInWindow == 3 -> 30_000L
        requestCountInWindow == 4 -> 60_000L
        requestCountInWindow == 5 -> 120_000L
        else -> MAX_COOLDOWN_MS
    }

    fun onOtpSent(
        state: OtpRateLimitState,
        phoneE164: String,
        nowMs: Long = System.currentTimeMillis()
    ): OtpRateLimitState {
        val expiredWindow = state.windowStartMs <= 0L || (nowMs - state.windowStartMs) > REQUEST_WINDOW_MS
        val newWindowStart = if (expiredWindow) nowMs else state.windowStartMs
        val newCount = if (expiredWindow) 1 else state.requestCountInWindow + 1
        val cooldownMs = nextSendCooldownMs(newCount)
        val currentlyLocked = isVerifyLocked(state, nowMs)
        return state.copy(
            windowStartMs = newWindowStart,
            requestCountInWindow = newCount,
            resendAvailableAtMs = nowMs + cooldownMs,
            failedVerifyAttempts = if (currentlyLocked) state.failedVerifyAttempts else 0,
            verifyBlockedUntilMs = if (currentlyLocked) state.verifyBlockedUntilMs else 0L,
            lastPhoneE164 = phoneE164
        )
    }

    fun onServerRateLimited(
        state: OtpRateLimitState,
        nowMs: Long = System.currentTimeMillis()
    ): OtpRateLimitState {
        val expiredWindow = state.windowStartMs <= 0L || (nowMs - state.windowStartMs) > REQUEST_WINDOW_MS
        val windowStart = if (expiredWindow) nowMs else state.windowStartMs
        val nextCount = if (expiredWindow) 1 else state.requestCountInWindow + 1
        val cooldownMs = nextSendCooldownMs(nextCount)
        return state.copy(
            windowStartMs = windowStart,
            requestCountInWindow = nextCount,
            resendAvailableAtMs = nowMs + cooldownMs
        )
    }

    fun onFailedVerifyAttempt(
        state: OtpRateLimitState,
        nowMs: Long = System.currentTimeMillis()
    ): OtpRateLimitState {
        val lockExpired = state.verifyBlockedUntilMs in 1L..nowMs &&
            state.failedVerifyAttempts >= MAX_WRONG_OTP_ATTEMPTS
        val baseAttempts = if (lockExpired) 0 else state.failedVerifyAttempts
        val nextAttempts = baseAttempts + 1
        val nextBlockedUntil = if (nextAttempts >= MAX_WRONG_OTP_ATTEMPTS) {
            nowMs + WRONG_OTP_LOCKOUT_MS
        } else {
            0L
        }
        return state.copy(
            failedVerifyAttempts = nextAttempts,
            verifyBlockedUntilMs = nextBlockedUntil
        )
    }

    fun onVerifySucceeded(phoneE164: String): OtpRateLimitState {
        return OtpRateLimitState(lastPhoneE164 = phoneE164)
    }

    fun formatCountdown(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        if (clamped < 60L) return "${clamped}s"
        val minutes = clamped / 60L
        val seconds = clamped % 60L
        return "$minutes:${seconds.toString().padStart(2, '0')}"
    }

    fun extractOtpFromSmsMessage(message: String): String? {
        return OTP_WORD_BOUNDARY_REGEX.find(message)?.groupValues?.getOrNull(1)
            ?: OTP_FALLBACK_REGEX.find(message)?.groupValues?.getOrNull(1)
    }
}
