package com.example.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import android.view.View
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AdStatusUiState(
    val initialized: Boolean = false,
    val adShowing: Boolean = false,
    val rewardedReady: Boolean = false,
    val rewardedLoading: Boolean = false,
    val swordRewardedReady: Boolean = false,
    val swordRewardedLoading: Boolean = false,
    val arenaRewardedReady: Boolean = false,
    val arenaRewardedLoading: Boolean = false,
    val respawnAdReady: Boolean = false,
    val respawnAdLoading: Boolean = false,
    val postMatchAdReady: Boolean = false,
    val postMatchAdLoading: Boolean = false
)

private enum class RewardedSlot {
    COINS,
    SWORD,
    ARENA
}

class AdMobManager(private val appContext: Context) {
    companion object {
        private const val TAG = "BladeFightAds"
        const val APP_ID = "ca-app-pub-4868529078599636~8093828885"
        const val GAME_OVER_BANNER_ID = "ca-app-pub-4868529078599636/4091004694"
        const val PLAYER_REWARDED_250_COINS_ID = "ca-app-pub-4868529078599636/1922851403"
        const val SWORD_REWARDED_ID = "ca-app-pub-4868529078599636/3293600790"
        const val ARENA_REWARDED_ID = "ca-app-pub-4868529078599636/4163508534"
        const val RESPAWN_AD_UNIT_ID = "ca-app-pub-4868529078599636/2661218003"
        const val POST_MATCH_INTERSTITIAL_ID = "ca-app-pub-4868529078599636/6542396887"
        const val REWARD_COINS_AMOUNT = 250
        private const val MIN_AD_COOLDOWN_MS = 5_000L

        /**
         * Global Google Mobile Ads request configuration restricted to
         * child-directed, under-age-of-consent, and G-rated family-safe content.
         */
        fun buildFamilyRequestConfiguration(): RequestConfiguration {
            return RequestConfiguration.Builder()
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build()
        }

        fun buildFamilyAdRequest(): AdRequest {
            return AdRequest.Builder().build()
        }
    }

    private val adScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(AdStatusUiState())
    val state: StateFlow<AdStatusUiState> = _state.asStateFlow()

    private val rewardedAds = mutableMapOf<RewardedSlot, RewardedAd?>()
    private val loadingSlots = mutableSetOf<RewardedSlot>()
    private var respawnInterstitialAd: InterstitialAd? = null
    private var respawnInterstitialLoading = false
    private var postMatchInterstitialAd: InterstitialAd? = null
    private var postMatchInterstitialLoading = false
    private var initStarted = false
    @Volatile private var isShowingAd = false
    @Volatile private var lastAdDismissedAtMs = 0L

    fun isInternetConnected(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }

    fun initialize() {
        if (initStarted) return
        initStarted = true
        adScope.launch {
            try {
                // Must apply family/child-directed config before initializing MobileAds
                MobileAds.setRequestConfiguration(buildFamilyRequestConfiguration())
                MobileAds.initialize(appContext) {
                    _state.value = _state.value.copy(initialized = true)
                    adScope.launch {
                        withContext(Dispatchers.Main) {
                            // Limit preloading to a single primary ad at a time
                            loadRewardedAd()
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "MobileAds init error: ${t.message}")
            }
        }
    }

    fun loadRewardedAd() {
        loadRewardedSlot(RewardedSlot.COINS, PLAYER_REWARDED_250_COINS_ID)
    }

    fun loadSwordRewardedAd() {
        loadRewardedSlot(RewardedSlot.SWORD, SWORD_REWARDED_ID)
    }

    fun loadArenaRewardedAd() {
        loadRewardedSlot(RewardedSlot.ARENA, ARENA_REWARDED_ID)
    }

    fun loadRespawnAd() {
        if (!isInternetConnected() || isShowingAd || loadingSlots.isNotEmpty() || respawnInterstitialLoading || postMatchInterstitialLoading || respawnInterstitialAd != null) {
            return
        }
        respawnInterstitialLoading = true
        _state.value = _state.value.copy(respawnAdReady = false, respawnAdLoading = true)
        try {
            InterstitialAd.load(
                appContext,
                RESPAWN_AD_UNIT_ID,
                buildFamilyAdRequest(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        respawnInterstitialAd = ad
                        respawnInterstitialLoading = false
                        _state.value = _state.value.copy(respawnAdReady = true, respawnAdLoading = false)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        respawnInterstitialAd = null
                        respawnInterstitialLoading = false
                        _state.value = _state.value.copy(respawnAdReady = false, respawnAdLoading = false)
                        Log.d(TAG, "RESPAWN interstitial failed to load: ${error.message}")
                    }
                }
            )
        } catch (_: Throwable) {
            respawnInterstitialLoading = false
            _state.value = _state.value.copy(respawnAdReady = false, respawnAdLoading = false)
        }
    }

    fun loadPostMatchInterstitialAd() {
        if (!isInternetConnected() || isShowingAd || loadingSlots.isNotEmpty() || respawnInterstitialLoading || postMatchInterstitialLoading || postMatchInterstitialAd != null) {
            return
        }
        postMatchInterstitialLoading = true
        _state.value = _state.value.copy(postMatchAdReady = false, postMatchAdLoading = true)
        try {
            InterstitialAd.load(
                appContext,
                POST_MATCH_INTERSTITIAL_ID,
                buildFamilyAdRequest(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        postMatchInterstitialAd = ad
                        postMatchInterstitialLoading = false
                        _state.value = _state.value.copy(postMatchAdReady = true, postMatchAdLoading = false)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        postMatchInterstitialAd = null
                        postMatchInterstitialLoading = false
                        _state.value = _state.value.copy(postMatchAdReady = false, postMatchAdLoading = false)
                        Log.d(TAG, "POST_MATCH interstitial failed to load: ${error.message}")
                    }
                }
            )
        } catch (_: Throwable) {
            postMatchInterstitialLoading = false
            _state.value = _state.value.copy(postMatchAdReady = false, postMatchAdLoading = false)
        }
    }

    private fun updateSlotState(slot: RewardedSlot, ready: Boolean, loading: Boolean) {
        val cur = _state.value
        _state.value = when (slot) {
            RewardedSlot.COINS -> cur.copy(rewardedReady = ready, rewardedLoading = loading)
            RewardedSlot.SWORD -> cur.copy(swordRewardedReady = ready, swordRewardedLoading = loading)
            RewardedSlot.ARENA -> cur.copy(arenaRewardedReady = ready, arenaRewardedLoading = loading)
        }
    }

    private fun setAdShowing(showing: Boolean) {
        isShowingAd = showing
        _state.value = _state.value.copy(adShowing = showing)
    }

    private fun remainingCooldownSeconds(): Int {
        val elapsed = System.currentTimeMillis() - lastAdDismissedAtMs
        if (lastAdDismissedAtMs <= 0L || elapsed >= MIN_AD_COOLDOWN_MS) return 0
        return (((MIN_AD_COOLDOWN_MS - elapsed) + 999L) / 1000L).toInt().coerceAtLeast(1)
    }

    private fun loadRewardedSlot(slot: RewardedSlot, adUnitId: String) {
        // Strictly limit to one ad request in flight at a time and never load while offline or showing an ad
        if (!isInternetConnected() || isShowingAd || loadingSlots.isNotEmpty() || respawnInterstitialLoading || postMatchInterstitialLoading || rewardedAds[slot] != null) return
        loadingSlots.add(slot)
        updateSlotState(slot, ready = false, loading = true)
        try {
            RewardedAd.load(
                appContext,
                adUnitId,
                buildFamilyAdRequest(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAds[slot] = ad
                        loadingSlots.remove(slot)
                        updateSlotState(slot, ready = true, loading = false)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAds[slot] = null
                        loadingSlots.remove(slot)
                        updateSlotState(slot, ready = false, loading = false)
                        Log.d(TAG, "$slot rewarded failed to load: ${error.message}")
                    }
                }
            )
        } catch (_: Throwable) {
            loadingSlots.remove(slot)
            updateSlotState(slot, ready = false, loading = false)
        }
    }

    fun showRewardedCoinsAd(
        activity: Activity?,
        onBeforeShow: () -> Unit = {},
        onAfterDismiss: () -> Unit = {},
        onDismissedWithoutReward: () -> Unit = {},
        onUserEarnedCoins: (Int) -> Unit,
        onAdNotReady: () -> Unit,
        onBlocked: (String) -> Unit = {}
    ) {
        showRewardedSlot(
            slot = RewardedSlot.COINS,
            adUnitId = PLAYER_REWARDED_250_COINS_ID,
            activity = activity,
            onBeforeShow = onBeforeShow,
            onAfterDismiss = onAfterDismiss,
            onDismissedWithoutReward = onDismissedWithoutReward,
            onRewardEarned = { rawAmount ->
                val amount = if (rawAmount > 0) rawAmount else REWARD_COINS_AMOUNT
                onUserEarnedCoins(amount)
            },
            onAdNotReady = onAdNotReady,
            onBlocked = onBlocked
        )
    }

    fun showRewardedSwordAd(
        activity: Activity?,
        onBeforeShow: () -> Unit = {},
        onAfterDismiss: () -> Unit = {},
        onUserEarnedReward: () -> Unit,
        onAdNotReady: () -> Unit,
        onBlocked: (String) -> Unit = {}
    ) {
        showRewardedSlot(
            slot = RewardedSlot.SWORD,
            adUnitId = SWORD_REWARDED_ID,
            activity = activity,
            onBeforeShow = onBeforeShow,
            onAfterDismiss = onAfterDismiss,
            onRewardEarned = { onUserEarnedReward() },
            onAdNotReady = onAdNotReady,
            onBlocked = onBlocked
        )
    }

    fun showRewardedArenaAd(
        activity: Activity?,
        onBeforeShow: () -> Unit = {},
        onAfterDismiss: () -> Unit = {},
        onUserEarnedReward: () -> Unit,
        onAdNotReady: () -> Unit,
        onBlocked: (String) -> Unit = {}
    ) {
        showRewardedSlot(
            slot = RewardedSlot.ARENA,
            adUnitId = ARENA_REWARDED_ID,
            activity = activity,
            onBeforeShow = onBeforeShow,
            onAfterDismiss = onAfterDismiss,
            onRewardEarned = { onUserEarnedReward() },
            onAdNotReady = onAdNotReady,
            onBlocked = onBlocked
        )
    }

    fun showRespawnAd(
        activity: Activity?,
        onBeforeShow: () -> Unit = {},
        onAfterDismiss: () -> Unit = {},
        onAdNotReady: () -> Unit = {},
        onBlocked: (String) -> Unit = {}
    ) {
        if (!isInternetConnected()) {
            onBlocked("Please connect to internet")
            return
        }
        if (isShowingAd) {
            onBlocked("An ad is already playing.")
            return
        }
        val waitSec = remainingCooldownSeconds()
        if (waitSec > 0) {
            onBlocked("Please wait ${waitSec}s before the next ad.")
            return
        }

        val interstitial = respawnInterstitialAd
        if (activity == null || interstitial == null) {
            loadRespawnAd()
            onAdNotReady()
            return
        }

        respawnInterstitialAd = null
        _state.value = _state.value.copy(respawnAdReady = false, respawnAdLoading = false)
        setAdShowing(true)
        onBeforeShow()

        interstitial.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastAdDismissedAtMs = System.currentTimeMillis()
                setAdShowing(false)
                onAfterDismiss()
                loadRespawnAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                lastAdDismissedAtMs = System.currentTimeMillis()
                setAdShowing(false)
                onAdNotReady()
                onAfterDismiss()
                loadRespawnAd()
            }
        }

        try {
            interstitial.show(activity)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to show respawn interstitial ad: ${t.message}")
            setAdShowing(false)
            onAdNotReady()
            onAfterDismiss()
        }
    }

    fun showPostMatchInterstitialAd(
        activity: Activity?,
        onBeforeShow: () -> Unit = {},
        onAfterDismiss: () -> Unit = {},
        onAdNotReady: () -> Unit = {},
        onBlocked: (String) -> Unit = {}
    ) {
        if (!isInternetConnected()) {
            onBlocked("Please connect to internet")
            return
        }
        if (isShowingAd) {
            onBlocked("An ad is already playing.")
            return
        }
        val waitSec = remainingCooldownSeconds()
        if (waitSec > 0) {
            onBlocked("Please wait ${waitSec}s before the next ad.")
            return
        }

        val interstitial = postMatchInterstitialAd
        if (activity == null || interstitial == null) {
            loadPostMatchInterstitialAd()
            onAdNotReady()
            return
        }

        postMatchInterstitialAd = null
        _state.value = _state.value.copy(postMatchAdReady = false, postMatchAdLoading = false)
        setAdShowing(true)
        onBeforeShow()

        interstitial.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastAdDismissedAtMs = System.currentTimeMillis()
                setAdShowing(false)
                onAfterDismiss()
                loadPostMatchInterstitialAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                lastAdDismissedAtMs = System.currentTimeMillis()
                setAdShowing(false)
                onAdNotReady()
                onAfterDismiss()
                loadPostMatchInterstitialAd()
            }
        }

        try {
            interstitial.show(activity)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to show post-match interstitial ad: ${t.message}")
            setAdShowing(false)
            onAdNotReady()
            onAfterDismiss()
        }
    }

    private fun showRewardedSlot(
        slot: RewardedSlot,
        adUnitId: String,
        activity: Activity?,
        onBeforeShow: () -> Unit,
        onAfterDismiss: () -> Unit,
        onDismissedWithoutReward: () -> Unit = {},
        onRewardEarned: (Int) -> Unit,
        onAdNotReady: () -> Unit,
        onBlocked: (String) -> Unit
    ) {
        if (!isInternetConnected()) {
            onBlocked("Please connect to internet")
            return
        }
        // Strictly enforce one ad at a time (no overlapping or stacked ads)
        if (isShowingAd) {
            onBlocked("An ad is already playing.")
            return
        }
        val waitSec = remainingCooldownSeconds()
        if (waitSec > 0) {
            onBlocked("Please wait ${waitSec}s before the next ad.")
            return
        }

        val ad = rewardedAds[slot]
        if (activity == null || ad == null) {
            loadRewardedSlot(slot, adUnitId)
            onAdNotReady()
            return
        }

        rewardedAds[slot] = null
        updateSlotState(slot, ready = false, loading = false)
        setAdShowing(true)
        onBeforeShow()
        var earnedReward = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastAdDismissedAtMs = System.currentTimeMillis()
                setAdShowing(false)
                onAfterDismiss()
                if (!earnedReward) {
                    onDismissedWithoutReward()
                }
                loadRewardedSlot(slot, adUnitId)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                lastAdDismissedAtMs = System.currentTimeMillis()
                setAdShowing(false)
                onAfterDismiss()
                loadRewardedSlot(slot, adUnitId)
            }
        }

        try {
            ad.show(activity) { rewardItem ->
                earnedReward = true
                onRewardEarned(rewardItem.amount)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to show rewarded ad: ${t.message}")
            setAdShowing(false)
            onAfterDismiss()
            onAdNotReady()
        }
    }
}

@Composable
fun GameOverBannerAd(modifier: Modifier = Modifier) {
    var adViewRef by remember { mutableStateOf<AdView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                adViewRef?.destroy()
            } catch (_: Throwable) {
            }
        }
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp),
        factory = { ctx ->
            try {
                MobileAds.setRequestConfiguration(AdMobManager.buildFamilyRequestConfiguration())
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = AdMobManager.GAME_OVER_BANNER_ID
                    adListener = object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Log.d("BladeFightAds", "GameOver banner load failed: ${error.message}")
                        }
                    }
                    loadAd(AdMobManager.buildFamilyAdRequest())
                    adViewRef = this
                }
            } catch (t: Throwable) {
                Log.w("BladeFightAds", "Banner view fallback: ${t.message}")
                View(ctx)
            }
        }
    )
}
