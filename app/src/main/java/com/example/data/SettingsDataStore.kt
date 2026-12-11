package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppThemePreset
import com.example.ui.auth.OtpRateLimitState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gorus_preferences")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_PRESET = stringPreferencesKey("app_theme_preset")
        val OTP_WINDOW_START_MS = longPreferencesKey("otp_window_start_ms")
        val OTP_REQUEST_COUNT = intPreferencesKey("otp_request_count")
        val OTP_RESEND_AVAILABLE_AT_MS = longPreferencesKey("otp_resend_available_at_ms")
        val OTP_FAILED_ATTEMPTS = intPreferencesKey("otp_failed_attempts")
        val OTP_VERIFY_BLOCKED_UNTIL_MS = longPreferencesKey("otp_verify_blocked_until_ms")
        val OTP_LAST_PHONE = stringPreferencesKey("otp_last_phone")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val themeFlow: Flow<AppThemePreset> = context.dataStore.data.map { prefs ->
        AppThemePreset.fromRaw(prefs[Keys.THEME_PRESET])
    }

    val otpRateLimitFlow: Flow<OtpRateLimitState> = context.dataStore.data.map { prefs ->
        OtpRateLimitState(
            windowStartMs = prefs[Keys.OTP_WINDOW_START_MS] ?: 0L,
            requestCountInWindow = prefs[Keys.OTP_REQUEST_COUNT] ?: 0,
            resendAvailableAtMs = prefs[Keys.OTP_RESEND_AVAILABLE_AT_MS] ?: 0L,
            failedVerifyAttempts = prefs[Keys.OTP_FAILED_ATTEMPTS] ?: 0,
            verifyBlockedUntilMs = prefs[Keys.OTP_VERIFY_BLOCKED_UNTIL_MS] ?: 0L,
            lastPhoneE164 = prefs[Keys.OTP_LAST_PHONE].orEmpty()
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setTheme(theme: AppThemePreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = theme.name
        }
    }

    suspend fun saveOtpRateLimitState(state: OtpRateLimitState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OTP_WINDOW_START_MS] = state.windowStartMs
            prefs[Keys.OTP_REQUEST_COUNT] = state.requestCountInWindow
            prefs[Keys.OTP_RESEND_AVAILABLE_AT_MS] = state.resendAvailableAtMs
            prefs[Keys.OTP_FAILED_ATTEMPTS] = state.failedVerifyAttempts
            prefs[Keys.OTP_VERIFY_BLOCKED_UNTIL_MS] = state.verifyBlockedUntilMs
            prefs[Keys.OTP_LAST_PHONE] = state.lastPhoneE164
        }
    }
}
