package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

sealed class RewardedAdState {
    data object Idle : RewardedAdState()
    data object Loading : RewardedAdState()
    data object Ready : RewardedAdState()
    data object Showing : RewardedAdState()
    data class Error(val message: String) : RewardedAdState()
}

/**
 * Manages real Google AdMob Rewarded Ads for Spin Wheel and Scratch Card claims.
 *
 * Reads `ADMOB_REWARDED_AD_UNIT_ID` from `BuildConfig` (configured via AI Studio Secrets / `.env`).
 * Falls back to Google's official test rewarded ad unit ID when unset so real video ads still load
 * cleanly during development before production IDs are supplied.
 */
object RewardedAdManager {

    private const val TAG = "RewardedAdManager"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    private val isSdkInitialized = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false
    private var pendingOnLoaded: (() -> Unit)? = null
    private var pendingOnFailed: ((String) -> Unit)? = null

    private val _adState = MutableStateFlow<RewardedAdState>(RewardedAdState.Idle)
    val adState: StateFlow<RewardedAdState> = _adState.asStateFlow()

    val resolvedAdUnitId: String
        get() = BuildConfig.ADMOB_REWARDED_AD_UNIT_ID
            .trim()
            .takeIf { it.startsWith("ca-app-pub-") }
            ?: TEST_REWARDED_AD_UNIT_ID

    val isUsingTestAds: Boolean
        get() = resolvedAdUnitId == TEST_REWARDED_AD_UNIT_ID

    fun initializeAndPreload(context: Context) {
        val appContext = context.applicationContext
        if (isSdkInitialized.compareAndSet(false, true)) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    MobileAds.initialize(appContext) {
                        Log.d(TAG, "MobileAds initialized (testMode=$isUsingTestAds)")
                        mainHandler.post { loadAd(appContext) }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "MobileAds initialization failed", e)
                    isSdkInitialized.set(false)
                    _adState.value = RewardedAdState.Error(
                        e.localizedMessage ?: "Could not initialize Google Mobile Ads."
                    )
                }
            }
        } else {
            mainHandler.post { loadAd(appContext) }
        }
    }

    fun clearPendingCallbacks() {
        pendingOnLoaded = null
        pendingOnFailed = null
    }

    fun loadAd(
        context: Context,
        onLoaded: (() -> Unit)? = null,
        onFailed: ((String) -> Unit)? = null,
    ) {
        val appContext = context.applicationContext
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { loadAd(appContext, onLoaded, onFailed) }
            return
        }

        if (rewardedAd != null) {
            _adState.value = RewardedAdState.Ready
            onLoaded?.invoke()
            return
        }

        if (onLoaded != null) pendingOnLoaded = onLoaded
        if (onFailed != null) pendingOnFailed = onFailed

        if (isLoading) return

        isLoading = true
        _adState.value = RewardedAdState.Loading

        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            resolvedAdUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "Rewarded ad loaded ($resolvedAdUnitId)")
                    rewardedAd = ad
                    isLoading = false
                    _adState.value = RewardedAdState.Ready
                    val cb = pendingOnLoaded
                    pendingOnLoaded = null
                    pendingOnFailed = null
                    cb?.invoke()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Rewarded ad failed to load: ${error.code} - ${error.message}")
                    rewardedAd = null
                    isLoading = false
                    val friendly = if (error.code == AdRequest.ERROR_CODE_NETWORK_ERROR) {
                        "No internet connection. Please connect and retry to watch the ad."
                    } else {
                        error.message.ifBlank { "No ad available right now. Please try again." }
                    }
                    _adState.value = RewardedAdState.Error(friendly)
                    val cb = pendingOnFailed
                    pendingOnLoaded = null
                    pendingOnFailed = null
                    cb?.invoke(friendly)
                }
            },
        )
    }

    /**
     * Shows a real Google AdMob Rewarded Ad.
     *
     * Credits the reward ONLY when the user finishes watching AND closes the ad
     * (`onAdDismissedFullScreenContent` after `onUserEarnedReward` has fired).
     */
    fun showRewardedAd(
        activity: Activity,
        onRewardEarnedAndClosed: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onFailed: (String) -> Unit,
    ) {
        val ad = rewardedAd
        if (ad == null) {
            loadAd(
                context = activity,
                onLoaded = {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        showRewardedAd(
                            activity = activity,
                            onRewardEarnedAndClosed = onRewardEarnedAndClosed,
                            onDismissedWithoutReward = onDismissedWithoutReward,
                            onFailed = onFailed,
                        )
                    } else {
                        onFailed("Screen closed before ad loaded.")
                    }
                },
                onFailed = onFailed,
            )
            return
        }

        val appContext = activity.applicationContext
        var earnedReward = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Rewarded ad displayed full screen.")
                rewardedAd = null
                _adState.value = RewardedAdState.Showing
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                rewardedAd = null
                _adState.value = RewardedAdState.Error(adError.message)
                loadAd(appContext)
                onFailed(adError.message.ifBlank { "Could not display the ad." })
            }

            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Rewarded ad closed (earnedReward=$earnedReward).")
                rewardedAd = null
                _adState.value = RewardedAdState.Idle
                // Always preload the next rewarded ad immediately.
                loadAd(appContext)
                if (earnedReward) {
                    onRewardEarnedAndClosed()
                } else {
                    onDismissedWithoutReward()
                }
            }
        }

        ad.show(activity) { rewardItem ->
            Log.d(TAG, "User earned AdMob reward: ${rewardItem.amount} ${rewardItem.type}")
            earnedReward = true
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
