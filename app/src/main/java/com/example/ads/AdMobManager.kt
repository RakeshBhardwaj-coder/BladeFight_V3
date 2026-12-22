package com.example.ads

import android.app.Activity
import android.content.Context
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
    val rewardedReady: Boolean = false,
    val rewardedLoading: Boolean = false,
    val swordRewardedReady: Boolean = false,
    val swordRewardedLoading: Boolean = false,
    val arenaRewardedReady: Boolean = false,
    val arenaRewardedLoading: Boolean = false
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
        const val REWARD_COINS_AMOUNT = 250
    }

    private val adScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(AdStatusUiState())
    val state: StateFlow<AdStatusUiState> = _state.asStateFlow()

    private val rewardedAds = mutableMapOf<RewardedSlot, RewardedAd?>()
    private val loadingSlots = mutableSetOf<RewardedSlot>()
    private var initStarted = false

    fun initialize() {
        if (initStarted) return
        initStarted = true
        adScope.launch {
            try {
                MobileAds.initialize(appContext) {
                    _state.value = _state.value.copy(initialized = true)
                    adScope.launch {
                        withContext(Dispatchers.Main) {
                            loadRewardedAd()
                            loadSwordRewardedAd()
                            loadArenaRewardedAd()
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

    private fun updateSlotState(slot: RewardedSlot, ready: Boolean, loading: Boolean) {
        val cur = _state.value
        _state.value = when (slot) {
            RewardedSlot.COINS -> cur.copy(rewardedReady = ready, rewardedLoading = loading)
            RewardedSlot.SWORD -> cur.copy(swordRewardedReady = ready, swordRewardedLoading = loading)
            RewardedSlot.ARENA -> cur.copy(arenaRewardedReady = ready, arenaRewardedLoading = loading)
        }
    }

    private fun loadRewardedSlot(slot: RewardedSlot, adUnitId: String) {
        if (slot in loadingSlots || rewardedAds[slot] != null) return
        loadingSlots.add(slot)
        updateSlotState(slot, ready = false, loading = true)
        try {
            RewardedAd.load(
                appContext,
                adUnitId,
                AdRequest.Builder().build(),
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
        onUserEarnedCoins: (Int) -> Unit,
        onAdNotReady: () -> Unit
    ) {
        showRewardedSlot(
            slot = RewardedSlot.COINS,
            adUnitId = PLAYER_REWARDED_250_COINS_ID,
            activity = activity,
            onBeforeShow = onBeforeShow,
            onAfterDismiss = onAfterDismiss,
            onRewardEarned = { rawAmount ->
                val amount = if (rawAmount > 0) rawAmount else REWARD_COINS_AMOUNT
                onUserEarnedCoins(amount)
            },
            onAdNotReady = onAdNotReady
        )
    }

    fun showRewardedSwordAd(
        activity: Activity?,
        onBeforeShow: () -> Unit = {},
        onAfterDismiss: () -> Unit = {},
        onUserEarnedReward: () -> Unit,
        onAdNotReady: () -> Unit
    ) {
        showRewardedSlot(
            slot = RewardedSlot.SWORD,
            adUnitId = SWORD_REWARDED_ID,
            activity = activity,
            onBeforeShow = onBeforeShow,
            onAfterDismiss = onAfterDismiss,
            onRewardEarned = { onUserEarnedReward() },
            onAdNotReady = onAdNotReady
        )
    }

    fun showRewardedArenaAd(
        activity: Activity?,
        onBeforeShow: () -> Unit = {},
        onAfterDismiss: () -> Unit = {},
        onUserEarnedReward: () -> Unit,
        onAdNotReady: () -> Unit
    ) {
        showRewardedSlot(
            slot = RewardedSlot.ARENA,
            adUnitId = ARENA_REWARDED_ID,
            activity = activity,
            onBeforeShow = onBeforeShow,
            onAfterDismiss = onAfterDismiss,
            onRewardEarned = { onUserEarnedReward() },
            onAdNotReady = onAdNotReady
        )
    }

    private fun showRewardedSlot(
        slot: RewardedSlot,
        adUnitId: String,
        activity: Activity?,
        onBeforeShow: () -> Unit,
        onAfterDismiss: () -> Unit,
        onRewardEarned: (Int) -> Unit,
        onAdNotReady: () -> Unit
    ) {
        val ad = rewardedAds[slot]
        if (activity == null || ad == null) {
            loadRewardedSlot(slot, adUnitId)
            onAdNotReady()
            return
        }

        rewardedAds[slot] = null
        updateSlotState(slot, ready = false, loading = false)
        onBeforeShow()

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                onAfterDismiss()
                loadRewardedSlot(slot, adUnitId)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                onAfterDismiss()
                loadRewardedSlot(slot, adUnitId)
            }
        }

        ad.show(activity) { rewardItem ->
            onRewardEarned(rewardItem.amount)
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
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = AdMobManager.GAME_OVER_BANNER_ID
                    adListener = object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Log.d("BladeFightAds", "GameOver banner load failed: ${error.message}")
                        }
                    }
                    loadAd(AdRequest.Builder().build())
                    adViewRef = this
                }
            } catch (t: Throwable) {
                Log.w("BladeFightAds", "Banner view fallback: ${t.message}")
                View(ctx)
            }
        }
    )
}
