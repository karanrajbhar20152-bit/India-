package com.example.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Official Google AdMob integration using Google's TEST Ad Unit IDs.
 * Replace TEST IDs with your live AdMob IDs before publishing to Google Play.
 * All currency counting functions remain 100% functional even with zero connectivity.
 */
object AdMobManager {

    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    @Volatile
    private var initialized = false

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    fun initializeAsync(context: Context) {
        if (initialized) return
        initialized = true
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MobileAds.initialize(appContext) {
                    loadInterstitial(appContext)
                }
            } catch (_: Throwable) {
                // Safe offline/test fallback — never crash app startup
            }
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }

    fun loadInterstitial(context: Context) {
        if (!isNetworkAvailable(context)) return
        val appContext = context.applicationContext
        try {
            InterstitialAd.load(
                appContext,
                TEST_INTERSTITIAL_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                    }
                }
            )
        } catch (_: Throwable) {
            interstitialAd = null
        }
    }

    /**
     * Shows a preloaded interstitial ad strictly at natural transitions
     * (never over input fields or active counting). Always invokes onComplete.
     */
    fun showInterstitialIfReady(activity: Activity?, onComplete: () -> Unit = {}) {
        val ad = interstitialAd
        if (activity == null || ad == null) {
            onComplete()
            return
        }
        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadInterstitial(activity.applicationContext)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                loadInterstitial(activity.applicationContext)
                onComplete()
            }
        }
        try {
            ad.show(activity)
        } catch (_: Throwable) {
            onComplete()
        }
    }
}

/**
 * Anchored bottom AdMob banner container.
 * Placed safely below navigation content so it never overlaps inputs or buttons.
 * Gracefully displays a subtle non-intrusive offline indicator if no internet is available.
 */
@Composable
fun AdMobBannerFooter(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val online = remember(context) { AdMobManager.isNetworkAvailable(context) }
    var adLoaded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .testTag("admob_banner_container"),
        contentAlignment = Alignment.Center
    ) {
        if (online) {
            var createdAdView by remember { mutableStateOf<AdView?>(null) }

            DisposableEffect(Unit) {
                onDispose {
                    createdAdView?.destroy()
                }
            }

            AndroidView(
                factory = { ctx ->
                    try {
                        AdView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                            adUnitId = AdMobManager.TEST_BANNER_AD_UNIT_ID
                            setAdSize(AdSize.BANNER)
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    adLoaded = true
                                }

                                override fun onAdFailedToLoad(error: LoadAdError) {
                                    adLoaded = false
                                }
                            }
                            loadAd(AdRequest.Builder().build())
                            createdAdView = this
                        }
                    } catch (_: Throwable) {
                        android.view.View(ctx)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!online || !adLoaded) {
            OfflineAdSlotBadge()
        }
    }
}

@Composable
private fun OfflineAdSlotBadge() {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.ad_label),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        )
        Text(
            text = stringResource(R.string.ad_offline_placeholder),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
