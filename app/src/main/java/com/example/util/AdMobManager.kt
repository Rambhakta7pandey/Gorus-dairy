package com.example.util

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AdMobManager {
    private const val TAG = "AdMobManager"

    // Google-provided demo anchored adaptive banner unit ID for safe debug/emulator testing
    private const val DEBUG_TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"

    private val initStarted = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun appId(context: Context): String = context.getString(R.string.admob_app_id)

    fun bannerAdUnitId(context: Context): String =
        if (BuildConfig.DEBUG) DEBUG_TEST_BANNER_UNIT_ID
        else context.getString(R.string.admob_banner_ad_unit_id)

    fun initialize(context: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                MobileAds.initialize(
                    appContext,
                    InitializationConfig.Builder(appId(appContext)).build()
                ) {
                    _isInitialized.value = true
                }
            }.onFailure { err ->
                Log.w(TAG, "Mobile Ads SDK initialization skipped/failed", err)
                initStarted.set(false)
            }
        }
    }
}
