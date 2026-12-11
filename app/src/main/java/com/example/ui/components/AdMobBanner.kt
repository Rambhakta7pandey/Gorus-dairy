package com.example.ui.components

import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.util.AdMobManager
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRefreshCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

private const val TAG = "GorusAdBanner"

@Composable
fun GorusAdBannerSlot(
    shouldShowAds: Boolean,
    modifier: Modifier = Modifier,
    maxBannerWidth: Dp = 728.dp
) {
    val isPreview = LocalInspectionMode.current
    val isSdkInitialized by AdMobManager.isInitialized.collectAsStateWithLifecycle()

    if (!shouldShowAds || isPreview || !isSdkInitialized) return

    val context = LocalContext.current
    val adUnitId = remember(context) { AdMobManager.bannerAdUnitId(context) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_banner_slot"),
        contentAlignment = Alignment.Center
    ) {
        val availableWidthDp = minOf(maxWidth, maxBannerWidth).value.toInt()
        if (availableWidthDp < 320) return@BoxWithConstraints

        val adView = remember(context) { AdView(context) }
        var isAdLoaded by remember(adUnitId) { mutableStateOf(false) }
        var adFailed by remember(adUnitId) { mutableStateOf(false) }

        DisposableEffect(adView) {
            onDispose {
                runCatching {
                    (adView.parent as? ViewGroup)?.removeView(adView)
                    adView.destroy()
                }
            }
        }

        LaunchedEffect(adView, adUnitId, availableWidthDp) {
            runCatching {
                adFailed = false
                val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                    context,
                    availableWidthDp
                )
                val adRequest = BannerAdRequest.Builder(adUnitId, adSize).build()
                adView.loadAd(
                    adRequest,
                    object : AdLoadCallback<BannerAd> {
                        override fun onAdLoaded(ad: BannerAd) {
                            adView.post {
                                isAdLoaded = true
                                adFailed = false
                            }
                            ad.adEventCallback = object : BannerAdEventCallback {
                                override fun onAdImpression() {
                                    Log.d(TAG, "Banner ad recorded an impression.")
                                }

                                override fun onAdClicked() {
                                    Log.d(TAG, "Banner ad clicked.")
                                }
                            }
                            ad.bannerAdRefreshCallback = object : BannerAdRefreshCallback {
                                override fun onAdRefreshed() {
                                    adView.post { isAdLoaded = true }
                                    Log.d(TAG, "Banner ad refreshed.")
                                }

                                override fun onAdFailedToRefresh(adError: LoadAdError) {
                                    Log.w(TAG, "Banner ad failed to refresh: $adError")
                                }
                            }
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            adView.post {
                                adFailed = true
                                isAdLoaded = false
                            }
                            Log.w(TAG, "Banner ad failed to load: $adError")
                        }
                    }
                )
            }.onFailure { err ->
                adFailed = true
                isAdLoaded = false
                Log.w(TAG, "Unable to request banner ad", err)
            }
        }

        if (!adFailed) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isAdLoaded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(vertical = if (isAdLoaded) 4.dp else 0.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            modifier = Modifier.wrapContentSize(),
                            factory = { adView }
                        )
                    }
                }
            }
        }
    }
}
