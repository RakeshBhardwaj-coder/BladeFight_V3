package com.example

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdMobManager
import com.example.ads.AdStatusUiState
import com.example.audio.HapticsController
import com.example.audio.SoundEngine
import com.example.data.local.CoinTransactionEntity
import com.example.data.local.GameRepository
import com.example.data.local.LeaderboardEntryEntity
import com.example.engine.LocalSimulation
import com.example.engine.SimEvents
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.multiplayer.BluetoothMultiplayerManager
import com.example.multiplayer.BluetoothUiState
import com.example.multiplayer.BtConnectionState
import com.example.multiplayer.BtGamePacket
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

data class LoadingCountdownState(
    val active: Boolean = false,
    val stage: String = "Preparing Arena...",
    val progress: Int = 0,
    val countdownLabel: String? = null,
    val mapName: String = "",
    val modeLabel: String = "SOLO ARENA",
    val fighterCount: Int = 0
)

data class RewardedActionState(
    val active: Boolean = false,
    val title: String = "",
    val progressSec: Int = 0
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)
    val atlas = SpriteAtlasManager(application)
    val soundEngine = SoundEngine(application)
    val haptics = HapticsController(application)
    val bluetoothManager = BluetoothMultiplayerManager(application)
    val btState: StateFlow<BluetoothUiState> = bluetoothManager.state
    val adMobManager = AdMobManager(application)
    val adState: StateFlow<AdStatusUiState> = adMobManager.state

    private val _profile = MutableStateFlow(PlayerProfile())
    val profile: StateFlow<PlayerProfile> = _profile.asStateFlow()

    private val _screen = MutableStateFlow(ScreenMode.MAIN_MENU)
    val screen: StateFlow<ScreenMode> = _screen.asStateFlow()

    private val _activeModal = MutableStateFlow<ActiveModal?>(null)
    val activeModal: StateFlow<ActiveModal?> = _activeModal.asStateFlow()

    private val _paused = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    private val _killFeed = MutableStateFlow<List<KillFeedEntry>>(emptyList())
    val killFeed: StateFlow<List<KillFeedEntry>> = _killFeed.asStateFlow()

    private val _killConfirm = MutableStateFlow<KillConfirmBanner?>(null)
    val killConfirm: StateFlow<KillConfirmBanner?> = _killConfirm.asStateFlow()

    private val _killerSpotlight = MutableStateFlow<KillerSpotlight?>(null)
    val killerSpotlight: StateFlow<KillerSpotlight?> = _killerSpotlight.asStateFlow()

    private val _deathSummary = MutableStateFlow<MatchSummary?>(null)
    val deathSummary: StateFlow<MatchSummary?> = _deathSummary.asStateFlow()

    private val _respawnCountdown = MutableStateFlow<Int?>(null)
    val respawnCountdown: StateFlow<Int?> = _respawnCountdown.asStateFlow()

    private val _lastChance = MutableStateFlow<com.example.ui.screens.LastChanceSnapshot?>(null)
    val lastChance: StateFlow<com.example.ui.screens.LastChanceSnapshot?> = _lastChance.asStateFlow()

    private val _reviveProgress = MutableStateFlow(1f)
    val reviveProgress: StateFlow<Float> = _reviveProgress.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _loadingState = MutableStateFlow(LoadingCountdownState())
    val loadingState: StateFlow<LoadingCountdownState> = _loadingState.asStateFlow()

    val leaderboard: StateFlow<List<LeaderboardEntryEntity>> = repository.leaderboardFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val transactions: StateFlow<List<CoinTransactionEntity>> = repository.transactionsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val demoSimulation = LocalSimulation(isDemo = true, maxBots = 10)
    var battleSimulation = LocalSimulation(isDemo = false, maxBots = 18)
        private set

    private var bannerJob: Job? = null
    private var killConfirmJob: Job? = null
    private var launchJob: Job? = null
    private var coinReviveCount: Int = 0
    private var respawnJob: Job? = null
    private var postDeathDelayJob: Job? = null
    private var lastBtSendMs: Long = 0L
    private var dailyClaimInFlight: Boolean = false
    private var reviveInFlight: Boolean = false
    private var purchaseInFlight: Boolean = false
    private var matchRewardRecorded: Boolean = false
    private var bonusCoinsClaimed: Boolean = false
    private var lastMatchMapId: String? = null
    private var lastMatchFriendBots: Int = 0
    private var lastMatchRoomCode: String? = null
    private var lastMatchFriendsOnly: Boolean = false
    private var gamesSinceInterstitial: Int = 0
    private var nextInterstitialThreshold: Int = Random.nextInt(3, 5)

    init {
        soundEngine.start()
        bluetoothManager.refreshStatus()
        viewModelScope.launch {
            delay(500L)
            adMobManager.initialize()
        }
        viewModelScope.launch {
            val loaded = repository.loadProfile()
            _profile.value = loaded
            atlas.warmUpAsync(loaded.customFace, loaded.selectedSkin)
            soundEngine.applySettings(loaded.settings)
            haptics.enabled = loaded.settings.sfxEnabled
            seedDemoArena(loaded)
        }
        viewModelScope.launch {
            bluetoothManager.incomingPackets.collect { pkt ->
                when (pkt) {
                    is BtGamePacket.Hello -> {
                        showBanner("Bluetooth connected: ${pkt.playerName}")
                    }
                    is BtGamePacket.StartMatch -> {
                        val canAcceptStart = _screen.value != ScreenMode.PLAYING ||
                            battleSimulation.matchEnded ||
                            _deathSummary.value != null ||
                            _lastChance.value != null
                        if (canAcceptStart) {
                            bluetoothManager.setCoopAllies(pkt.coopAllies)
                            bluetoothManager.setFriendsOnly(pkt.friendsOnly)
                            val modeTxt = if (pkt.coopAllies) "Co-op Allies" else "PvP Duel"
                            val botTxt = if (pkt.friendsOnly) "No Bots" else "With Bots"
                            showBanner("${pkt.hostName} launched $modeTxt ($botTxt)!")
                            startSoloMatch(
                                mapOverride = pkt.mapId,
                                friendBots = 0,
                                roomCode = "BT-DUO",
                                friendsOnly = pkt.friendsOnly
                            )
                        }
                    }
                    is BtGamePacket.PlayerState -> {
                        if (_screen.value == ScreenMode.PLAYING) {
                            battleSimulation.upsertRemotePeer(pkt, bluetoothManager.state.value.coopAllies)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            var wasConnected = false
            bluetoothManager.state.collect { st ->
                val isConnected = st.connectionState == BtConnectionState.CONNECTED
                if (isConnected && !wasConnected) {
                    bluetoothManager.sendHello(_profile.value.username)
                }
                wasConnected = isConnected
                if (!isConnected && _screen.value == ScreenMode.PLAYING) {
                    battleSimulation.removeRemotePeer()
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
        bluetoothManager.release()
    }

    private fun seedDemoArena(p: PlayerProfile) {
        demoSimulation.mapId = p.selectedMap
        demoSimulation.startNewMatch(
            playerName = p.username,
            characterId = p.selectedCharacter,
            skinId = p.selectedSkin,
            colorTheme = resolveColorTheme(p),
            deathMessage = p.deathMessage,
            skillLevel = p.accountLevel
        )
    }

    fun resolveColorTheme(p: PlayerProfile): String {
        if (p.customFace.enabled && p.customFace.faceTint != "none") {
            return p.customFace.faceTint
        }
        return GameCatalog.resolvePlayerColorTheme(p.selectedCharacter).id
    }

    fun playClick() {
        soundEngine.play("click")
    }

    fun resetContinuousAdStreak() {
        val cur = _profile.value
        if (cur.rewardedWatchCount != 0) {
            _profile.value = cur.copy(rewardedWatchCount = 0)
        }
    }

    fun openModal(modal: ActiveModal?, roomTab: String = "bluetooth") {
        soundEngine.play("click")
        if (_activeModal.value != modal) {
            resetContinuousAdStreak()
        }
        _activeModal.value = modal
    }

    fun showBanner(msg: String) {
        _banner.value = msg
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(2800)
            _banner.value = null
        }
    }

    fun updatePlayerName(raw: String) {
        val clean = ProgressionSystem.sanitizeUsername(raw)
        val next = _profile.value.copy(username = clean, customName = true)
        saveAndApplyProfile(next)
        demoSimulation.setLocalName(clean)
        battleSimulation.setLocalName(clean)
    }

    private var settingsSaveJob: Job? = null

    fun updateSettings(patch: (PlayerSettings) -> PlayerSettings) {
        val cur = _profile.value
        val nextSettings = patch(cur.settings)
        val next = cur.copy(settings = nextSettings)
        _profile.value = next
        soundEngine.applySettings(nextSettings)
        haptics.enabled = nextSettings.vibrationEnabled
        settingsSaveJob?.cancel()
        settingsSaveJob = viewModelScope.launch {
            delay(140)
            val saved = repository.saveProfile(_profile.value)
            _profile.value = saved
        }
    }

    fun toggleOrientation() {
        val cur = _profile.value.settings.orientationPref
        val nextMode = if (cur == "portrait") "landscape" else "portrait"
        soundEngine.play("click")
        haptics.tap()
        updateSettings { it.copy(orientationPref = nextMode) }
        showBanner(if (nextMode == "portrait") "Switched to Portrait Mode" else "Switched to Landscape Mode")
    }

    fun toggleMute() {
        val s = _profile.value.settings
        val anyOn = s.musicEnabled || s.sfxEnabled
        updateSettings { it.copy(musicEnabled = !anyOn, sfxEnabled = !anyOn) }
        if (!anyOn) soundEngine.play("click")
    }

    fun setCustomMusic(uri: Uri, name: String) {
        try {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Throwable) {}
        soundEngine.setCustomMusicUri(uri, name)
        updateSettings {
            it.copy(musicEnabled = true, musicMode = "custom", customMusicName = name, customMusicUri = uri.toString())
        }
    }

    fun clearCustomMusic() {
        soundEngine.clearCustomMusic()
        updateSettings { it.copy(customMusicName = "", customMusicUri = "", musicMode = "game") }
    }

    private fun saveAndApplyProfile(next: PlayerProfile) {
        viewModelScope.launch {
            val saved = repository.saveProfile(next)
            _profile.value = saved
            demoSimulation.mapId = saved.selectedMap
            demoSimulation.updateDemoLoadout(
                saved.selectedCharacter,
                saved.selectedSkin,
                resolveColorTheme(saved),
                saved.username
            )
        }
    }

    fun claimBonusCoins(amount: Int = 250, label: String = "+250 Free Coins") {
        if (bonusCoinsClaimed) {
            showBanner("Bonus coins already claimed!")
            return
        }
        bonusCoinsClaimed = true
        val safeAmt = amount.coerceIn(1, 250)
        viewModelScope.launch {
            val next = repository.recordCoinReward(
                current = _profile.value,
                coinsDelta = safeAmt,
                xpDelta = 15,
                itemKey = "bonus_coins",
                description = label,
                type = "reward"
            )
            _profile.value = next
            soundEngine.play("coin")
            showBanner("+$safeAmt Coins & +15 XP!")
        }
    }

    fun claimDailyReward() {
        if (dailyClaimInFlight) return
        val cur = _profile.value
        val result = ProgressionSystem.claimDailyReward(cur)
        if (result == null) {
            soundEngine.play("click")
            showBanner("Today's streak reward already claimed! Come back tomorrow.")
            return
        }
        dailyClaimInFlight = true
        val inTutorial = !cur.tutorialCompleted && cur.tutorialStep == PlayerProfile.TUTORIAL_COLLECT_DAY1
        val baseWithStep = if (inTutorial) {
            result.profile.copy(tutorialStep = PlayerProfile.TUTORIAL_PLAY_READY)
        } else {
            result.profile
        }
        // Optimistically lock today's claim synchronously so rapid double-taps cannot re-claim
        _profile.value = baseWithStep
        viewModelScope.launch {
            try {
                val preCoinProfile = baseWithStep.copy(
                    coins = (baseWithStep.coins - result.coinsAwarded).coerceAtLeast(0)
                )
                val saved = repository.recordCoinReward(
                    current = preCoinProfile,
                    coinsDelta = result.coinsAwarded,
                    xpDelta = 25,
                    itemKey = "daily_streak_day_${result.reward.day}",
                    description = result.summaryText,
                    type = "daily_streak"
                )
                _profile.value = saved
                demoSimulation.updateDemoLoadout(
                    saved.selectedCharacter,
                    saved.selectedSkin,
                    resolveColorTheme(saved),
                    saved.username
                )
                val sfx = if (result.reward.kind == DailyRewardKind.COINS && result.reward.day < 7) "coin" else "levelUp"
                soundEngine.play(sfx)
                haptics.tap()
                showBanner(result.summaryText)
                if (inTutorial && _activeModal.value == ActiveModal.DAILY_REWARDS) {
                    delay(550)
                    if (_activeModal.value == ActiveModal.DAILY_REWARDS) _activeModal.value = null
                }
            } finally {
                dailyClaimInFlight = false
            }
        }
    }


    fun watchRewardedForCoins(activity: Activity?, onEarned: (() -> Unit)? = null) {
        soundEngine.play("click")
        if (!adMobManager.isInternetConnected()) {
            showBanner("Please connect to internet")
            return
        }
        adMobManager.showRewardedCoinsAd(
            activity = activity,
            onBeforeShow = { soundEngine.pause() },
            onAfterDismiss = { soundEngine.resume() },
            onDismissedWithoutReward = {
                resetContinuousAdStreak()
                showBanner("Ad closed early — next reward reset to +250 Coins")
            },
            onUserEarnedCoins = { _ ->
                val cur = _profile.value
                val nextCount = (cur.rewardedWatchCount + 1).coerceAtMost(3)
                val rewardCoins = ProgressionSystem.nextRewardedCoinAmount(cur.rewardedWatchCount)
                _profile.value = cur.copy(rewardedWatchCount = nextCount)
                viewModelScope.launch {
                    val saved = repository.recordCoinReward(
                        current = _profile.value,
                        coinsDelta = rewardCoins,
                        xpDelta = 0,
                        itemKey = "rewarded_coins_$nextCount",
                        description = "Rewarded Ad #$nextCount (+$rewardCoins Coins)",
                        type = "reward"
                    )
                    _profile.value = saved.copy(rewardedWatchCount = nextCount)
                    soundEngine.play("coin")
                    showBanner("+$rewardCoins Coins! Watch again for +${ProgressionSystem.nextRewardedCoinAmount(nextCount)}")
                    onEarned?.invoke()
                }
            },
            onAdNotReady = {
                showBanner("Loading rewarded video... please tap again shortly!")
            },
            onBlocked = { msg ->
                showBanner(msg)
            }
        )
    }

    fun syncGoogleUser(
        uid: String,
        displayName: String?,
        email: String?,
        silent: Boolean = false,
        provider: String = "google"
    ) {
        val cur = _profile.value
        val resolvedName = when {
            cur.customName && cur.username.isNotBlank() -> cur.username
            !displayName.isNullOrBlank() -> ProgressionSystem.sanitizeUsername(displayName)
            else -> cur.username
        }
        val cleanEmail = email?.trim().orEmpty()
        val grantBonus = !cur.loginBonusClaimed
        val inTutorial = !cur.tutorialCompleted && cur.tutorialStep == PlayerProfile.TUTORIAL_LOGIN
        val nextStep = if (inTutorial) {
            if (ProgressionSystem.getDailyStreakStatus(cur).canClaimToday) {
                PlayerProfile.TUTORIAL_COLLECT_DAY1
            } else {
                PlayerProfile.TUTORIAL_PLAY_READY
            }
        } else {
            cur.tutorialStep
        }

        val alreadySyncedSame = cur.isLoggedIn &&
            cur.uid == uid &&
            cur.email == cleanEmail &&
            cur.authProvider == provider &&
            !grantBonus
        if (alreadySyncedSame) return

        val baseNext = cur.copy(
            uid = uid.ifBlank { cur.uid },
            username = resolvedName,
            customName = cur.customName || !displayName.isNullOrBlank(),
            email = cleanEmail,
            authProvider = provider,
            isLoggedIn = true,
            loginBonusClaimed = true,
            tutorialStep = nextStep
        )
        _profile.value = baseNext
        demoSimulation.setLocalName(resolvedName)
        battleSimulation.setLocalName(resolvedName)

        if (grantBonus) {
            viewModelScope.launch {
                val bonusDesc = "Account Sign-In Bonus (+${PlayerProfile.LOGIN_BONUS_COINS} Coins)"
                val saved = repository.recordCoinReward(
                    current = baseNext,
                    coinsDelta = PlayerProfile.LOGIN_BONUS_COINS,
                    xpDelta = 20,
                    itemKey = "login_bonus",
                    description = bonusDesc,
                    type = "login_bonus"
                )
                _profile.value = saved
                demoSimulation.updateDemoLoadout(
                    saved.selectedCharacter,
                    saved.selectedSkin,
                    resolveColorTheme(saved),
                    saved.username
                )
                if (!silent) {
                    soundEngine.play("coin")
                    haptics.tap()
                    val signMsg = "Signed in! +${PlayerProfile.LOGIN_BONUS_COINS} Bonus Coins!"
                    showBanner(signMsg)
                    if (inTutorial && _activeModal.value == ActiveModal.ACCOUNT) {
                        delay(450)
                        if (_activeModal.value == ActiveModal.ACCOUNT) _activeModal.value = null
                    }
                }
            }
        } else {
            saveAndApplyProfile(baseNext)
            if (!silent) {
                soundEngine.play("click")
                showBanner("Signed in as $resolvedName")
                if (inTutorial && _activeModal.value == ActiveModal.ACCOUNT) {
                    _activeModal.value = null
                }
            }
        }
    }

    fun onGoogleSignedOut() {
        val cur = _profile.value
        if (!cur.isLoggedIn && cur.authProvider == "guest") return
        soundEngine.play("click")
        saveAndApplyProfile(
            cur.copy(
                isLoggedIn = false,
                email = "",
                authProvider = "guest"
            )
        )
        showBanner("Signed out to Guest Mode")
    }

    fun loginProfile(name: String) {
        val clean = ProgressionSystem.sanitizeUsername(name)
        val cur = _profile.value
        val baseNext = cur.copy(
            username = clean,
            customName = true
        )
        demoSimulation.setLocalName(clean)
        battleSimulation.setLocalName(clean)
        soundEngine.play("click")
        saveAndApplyProfile(baseNext)
        showBanner("Fighter tag saved: $clean")
    }

    fun logoutProfile() {
        onGoogleSignedOut()
    }

    fun skipTutorial() {
        val cur = _profile.value
        if (cur.tutorialCompleted) return
        soundEngine.play("click")
        saveAndApplyProfile(cur.copy(tutorialCompleted = true))
    }

    fun selectMap(mapId: String) {
        soundEngine.play("click")
        val cur = _profile.value
        val inTutorial = !cur.tutorialCompleted && cur.tutorialStep == PlayerProfile.TUTORIAL_SELECT_ARENA
        val next = cur.copy(
            selectedMap = mapId,
            tutorialStep = if (inTutorial) PlayerProfile.TUTORIAL_PLAY_READY else cur.tutorialStep
        )
        saveAndApplyProfile(next)
        demoSimulation.mapId = mapId
        if (inTutorial && _activeModal.value == ActiveModal.ARENAS) {
            _activeModal.value = null
        }
    }

    fun unlockMapWithCoins(map: ArenaMapDef) {
        if (purchaseInFlight) return
        val cur = _profile.value
        if (cur.coins < map.unlockCoins || map.id in cur.unlockedMaps) return
        purchaseInFlight = true
        val xp = ProgressionSystem.computePurchaseProgressionXp(map.unlockCoins)
        viewModelScope.launch {
            try {
                val updated = cur.copy(
                    unlockedMaps = cur.unlockedMaps + map.id,
                    selectedMap = map.id
                )
                val saved = repository.recordCoinReward(
                    updated, -map.unlockCoins, xp, "map_${map.id}", "Unlocked ${map.name}", "purchase"
                )
                _profile.value = saved
                soundEngine.play("coin")
                showBanner("${map.name} Unlocked! +$xp XP")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun watchRewardedForArena(activity: Activity?, map: ArenaMapDef) {
        soundEngine.play("click")
        if (!adMobManager.isInternetConnected()) {
            showBanner("Please connect to internet")
            return
        }
        resetContinuousAdStreak()
        adMobManager.showRewardedArenaAd(
            activity = activity,
            onBeforeShow = { soundEngine.pause() },
            onAfterDismiss = { soundEngine.resume() },
            onUserEarnedReward = { unlockMapWithReward(map) },
            onAdNotReady = {
                showBanner("Loading ad... please tap again shortly!")
            },
            onBlocked = { msg ->
                showBanner(msg)
            }
        )
    }

    fun unlockMapWithReward(map: ArenaMapDef) {
        val cur = _profile.value
        val key = "map_${map.id}"
        val nextCount = (cur.adProgress[key] ?: 0) + 1
        val needed = map.unlockAds.coerceAtLeast(1)
        val unlockedNow = nextCount >= needed
        val nextAdMap = cur.adProgress.toMutableMap().apply { put(key, nextCount) }
        val xp = if (unlockedNow) ProgressionSystem.computeAdUnlockProgressionXp(map.unlockCoins) else 10
        val next = cur.copy(
            adProgress = nextAdMap,
            unlockedMaps = if (unlockedNow) cur.unlockedMaps + map.id else cur.unlockedMaps,
            selectedMap = if (unlockedNow) map.id else cur.selectedMap
        )
        viewModelScope.launch {
            val saved = repository.recordCoinReward(next, 0, xp, key, "Progress: ${map.name}", "unlock_progress")
            _profile.value = saved
            soundEngine.play(if (unlockedNow) "levelUp" else "coin")
            showBanner(if (unlockedNow) "${map.name} Unlocked! +$xp XP" else "${map.name}: $nextCount/$needed")
        }
    }

    fun selectSkin(skinId: String) {
        soundEngine.play("click")
        saveAndApplyProfile(_profile.value.copy(selectedSkin = skinId))
    }

    fun selectArenaTile(tileId: String) {
        soundEngine.play("click")
        saveAndApplyProfile(_profile.value.copy(selectedTileId = tileId))
    }

    fun unlockArenaTile(tile: ArenaTileDef) {
        val cur = _profile.value
        if (tile.id in cur.unlockedTiles) {
            selectArenaTile(tile.id)
            return
        }
        if (purchaseInFlight) return
        if (cur.coins < tile.unlockCoins) {
            showBanner("Need ${tile.unlockCoins} coins!")
            return
        }
        purchaseInFlight = true
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(
                    cur.copy(unlockedTiles = cur.unlockedTiles + tile.id, selectedTileId = tile.id),
                    -tile.unlockCoins,
                    0,
                    "tile_${tile.id}",
                    "Unlocked ${tile.name}",
                    "purchase"
                )
                _profile.value = saved
                soundEngine.play("coin")
                showBanner("${tile.name} Unlocked & Equipped!")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun selectCoinStyle(coinId: String) {
        soundEngine.play("click")
        saveAndApplyProfile(_profile.value.copy(selectedCoinStyleId = coinId))
    }

    fun unlockCoinStyle(style: CoinStyleDef) {
        val cur = _profile.value
        if (style.id in cur.unlockedCoinStyles) {
            selectCoinStyle(style.id)
            return
        }
        if (purchaseInFlight) return
        if (cur.coins < style.unlockCoins) {
            showBanner("Need ${style.unlockCoins} coins!")
            return
        }
        purchaseInFlight = true
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(
                    cur.copy(unlockedCoinStyles = cur.unlockedCoinStyles + style.id, selectedCoinStyleId = style.id),
                    -style.unlockCoins,
                    0,
                    "coin_style_${style.id}",
                    "Unlocked ${style.name}",
                    "purchase"
                )
                _profile.value = saved
                soundEngine.play("coin")
                showBanner("${style.name} Unlocked & Equipped!")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun selectArenaProp(propId: String) {
        soundEngine.play("click")
        saveAndApplyProfile(_profile.value.copy(selectedPropId = propId))
    }

    fun unlockArenaProp(prop: ArenaPropDef) {
        val cur = _profile.value
        if (prop.id in cur.unlockedProps) {
            selectArenaProp(prop.id)
            return
        }
        if (purchaseInFlight) return
        if (cur.coins < prop.unlockCoins) {
            showBanner("Need ${prop.unlockCoins} coins!")
            return
        }
        purchaseInFlight = true
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(
                    cur.copy(unlockedProps = cur.unlockedProps + prop.id, selectedPropId = prop.id),
                    -prop.unlockCoins,
                    0,
                    "prop_${prop.id}",
                    "Unlocked ${prop.name}",
                    "purchase"
                )
                _profile.value = saved
                soundEngine.play("coin")
                showBanner("${prop.name} Unlocked & Equipped!")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun unlockSkinWithCoins(skin: SwordSkinDef) {
        if (purchaseInFlight) return
        val cur = _profile.value
        if (skin.id in cur.unlockedSkins) return
        val check = ProgressionSystem.checkSwordUnlockEligibility(cur, skin)
        if (!check.canUnlock) {
            soundEngine.play("click")
            showBanner(check.message)
            return
        }
        if (cur.coins < skin.unlockCoins) {
            soundEngine.play("click")
            showBanner("Need ${skin.unlockCoins} coins — play or Watch Ad!")
            return
        }
        purchaseInFlight = true
        viewModelScope.launch {
            try {
                val updated = cur.copy(
                    unlockedSkins = cur.unlockedSkins + skin.id,
                    selectedSkin = skin.id
                )
                val saved = repository.recordCoinReward(
                    updated, -skin.unlockCoins, 0, "skin_${skin.id}", "Unlocked ${skin.name}", "purchase"
                )
                _profile.value = saved
                soundEngine.play("coin")
                showBanner("${skin.name} Equipped! Upgrade to unlock next blade.")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun watchRewardedForSword(activity: Activity?, skin: SwordSkinDef) {
        val cur = _profile.value
        val check = ProgressionSystem.checkSwordUnlockEligibility(cur, skin)
        if (!check.canUnlock) {
            soundEngine.play("click")
            showBanner(check.message)
            return
        }
        soundEngine.play("click")
        if (!adMobManager.isInternetConnected()) {
            showBanner("Please connect to internet")
            return
        }
        resetContinuousAdStreak()
        adMobManager.showRewardedSwordAd(
            activity = activity,
            onBeforeShow = { soundEngine.pause() },
            onAfterDismiss = { soundEngine.resume() },
            onUserEarnedReward = { unlockSkinWithReward(skin) },
            onAdNotReady = {
                showBanner("Loading ad... please tap again shortly!")
            },
            onBlocked = { msg ->
                showBanner(msg)
            }
        )
    }

    fun unlockSkinWithReward(skin: SwordSkinDef) {
        val cur = _profile.value
        val check = ProgressionSystem.checkSwordUnlockEligibility(cur, skin)
        if (!check.canUnlock) {
            showBanner(check.message)
            return
        }
        val key = "skin_${skin.id}"
        val nextCount = (cur.adProgress[key] ?: 0) + 1
        val needed = skin.unlockAds.coerceAtLeast(1)
        val unlockedNow = nextCount >= needed
        val nextAdMap = cur.adProgress.toMutableMap().apply { put(key, nextCount) }
        val next = cur.copy(
            adProgress = nextAdMap,
            unlockedSkins = if (unlockedNow) cur.unlockedSkins + skin.id else cur.unlockedSkins,
            selectedSkin = if (unlockedNow) skin.id else cur.selectedSkin
        )
        viewModelScope.launch {
            val saved = repository.recordCoinReward(next, 0, 0, key, "Progress: ${skin.name}", "unlock_progress")
            _profile.value = saved
            soundEngine.play(if (unlockedNow) "levelUp" else "coin")
            showBanner(if (unlockedNow) "${skin.name} Unlocked & Equipped!" else "${skin.name}: $nextCount/$needed")
        }
    }

    fun watchRewardedToUpgradeSword(activity: Activity?, skin: SwordSkinDef) {
        val cur = _profile.value
        val isOwned = skin.id in cur.unlockedSkins || skin.unlockCoins == 0
        if (!isOwned) return
        soundEngine.play("click")
        if (!adMobManager.isInternetConnected()) {
            showBanner("Please connect to internet")
            return
        }
        resetContinuousAdStreak()
        adMobManager.showRewardedSwordAd(
            activity = activity,
            onBeforeShow = { soundEngine.pause() },
            onAfterDismiss = { soundEngine.resume() },
            onUserEarnedReward = { applySwordUpgrade(skin, payWithCoins = false) },
            onAdNotReady = {
                showBanner("Loading ad... please tap again shortly!")
            },
            onBlocked = { msg ->
                showBanner(msg)
            }
        )
    }

    fun upgradeSword(skin: SwordSkinDef) {
        val cur = _profile.value
        val isOwned = skin.id in cur.unlockedSkins || skin.unlockCoins == 0
        if (!isOwned) return
        val currentSwordLv = cur.swordUpgrades[skin.id] ?: 0
        val cost = ProgressionSystem.swordUpgradeCost(currentSwordLv)
        if (cur.coins < cost) {
            showBanner("Need $cost coins — tap Watch Ad to upgrade!")
            return
        }
        applySwordUpgrade(skin, payWithCoins = true)
    }

    private fun applySwordUpgrade(skin: SwordSkinDef, payWithCoins: Boolean) {
        if (payWithCoins && purchaseInFlight) return
        val cur = _profile.value
        val currentSwordLv = cur.swordUpgrades[skin.id] ?: 0
        val cost = if (payWithCoins) ProgressionSystem.swordUpgradeCost(currentSwordLv) else 0
        if (payWithCoins && cur.coins < cost) return
        if (payWithCoins) purchaseInFlight = true
        val nextSwordUpgs = cur.swordUpgrades.toMutableMap().apply { put(skin.id, currentSwordLv + 1) }
        val prevAccountLv = cur.accountLevel
        val updatedBase = cur.copy(
            selectedSkin = skin.id,
            swordUpgrades = nextSwordUpgs
        )
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(
                    current = updatedBase,
                    coinsDelta = -cost,
                    xpDelta = 0,
                    itemKey = "sword_upg_${skin.id}_${currentSwordLv + 1}",
                    description = if (payWithCoins) "Upgraded ${skin.name} Lv.${currentSwordLv + 1}" else "Ad Upgraded ${skin.name} Lv.${currentSwordLv + 1}",
                    type = if (payWithCoins) "upgrade" else "ad_upgrade",
                    strictSingleLevelUp = true
                )
                _profile.value = saved
                demoSimulation.updateDemoLoadout(
                    saved.selectedCharacter,
                    saved.selectedSkin,
                    resolveColorTheme(saved),
                    saved.username
                )
                soundEngine.play("levelUp")
                haptics.tap()
                val newLv = saved.accountLevel
                val newlyEquipped = if (saved.selectedSkin != cur.selectedSkin && saved.selectedSkin != skin.id) {
                    GameCatalog.SWORD_SKINS.find { it.id == saved.selectedSkin }
                } else null
                showBanner(
                    when {
                        newlyEquipped != null -> "LV.$newLv! UNLOCKED & EQUIPPED ${newlyEquipped.name}!"
                        newLv > prevAccountLv -> "LEVEL UP! LV.$newLv · ${skin.name} LV.${currentSwordLv + 2}"
                        else -> "${skin.name} LV.${currentSwordLv + 2}"
                    }
                )
            } finally {
                if (payWithCoins) purchaseInFlight = false
            }
        }
    }

    fun buyShopUpgradeWithCoins(upg: ShopUpgradeDef) {
        if (purchaseInFlight) return
        val cur = _profile.value
        val lv = cur.shopUpgrades[upg.id] ?: 0
        if (lv >= upg.maxLevel) return
        val cost = upg.coinCosts[lv]
        if (cur.coins < cost) return
        purchaseInFlight = true
        val xp = ProgressionSystem.computePurchaseProgressionXp(cost)
        val nextUpgs = cur.shopUpgrades.toMutableMap().apply { put(upg.id, lv + 1) }
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(
                    cur.copy(shopUpgrades = nextUpgs), -cost, xp, "upg_${upg.id}_${lv + 1}", "${upg.name} Lv.${lv + 1}", "upgrade"
                )
                _profile.value = saved
                soundEngine.play("levelUp")
                showBanner("${upg.name} Lv.${lv + 1}! +$xp XP")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun watchRewardedForPowerBoost(activity: Activity?, upg: ShopUpgradeDef) {
        val cur = _profile.value
        val lv = cur.shopUpgrades[upg.id] ?: 0
        if (lv >= upg.maxLevel) return
        soundEngine.play("click")
        if (!adMobManager.isInternetConnected()) {
            showBanner("Please connect to internet")
            return
        }
        resetContinuousAdStreak()
        adMobManager.showRewardedCoinsAd(
            activity = activity,
            onBeforeShow = { soundEngine.pause() },
            onAfterDismiss = { soundEngine.resume() },
            onUserEarnedCoins = { _ -> applyRewardedPowerBoost(upg) },
            onAdNotReady = {
                showBanner("Loading ad... please tap again shortly!")
            },
            onBlocked = { msg ->
                showBanner(msg)
            }
        )
    }

    private fun applyRewardedPowerBoost(upg: ShopUpgradeDef) {
        val cur = _profile.value
        val lv = cur.shopUpgrades[upg.id] ?: 0
        if (lv >= upg.maxLevel) return
        val nextUpgs = cur.shopUpgrades.toMutableMap().apply { put(upg.id, lv + 1) }
        val xp = ProgressionSystem.computeAdUnlockProgressionXp(upg.coinCosts.getOrElse(lv) { 200 })
        viewModelScope.launch {
            val saved = repository.recordCoinReward(
                cur.copy(shopUpgrades = nextUpgs),
                0,
                xp,
                "upg_${upg.id}_${lv + 1}_ad",
                "${upg.name} ${upg.statBadge} (Ad)",
                "upgrade"
            )
            _profile.value = saved
            soundEngine.play("levelUp")
            showBanner("${upg.name} ${upg.statBadge} Boosted! +$xp XP")
        }
    }

    fun purchaseFaceCustomizationBundle(
        cfg: CustomFaceConfig,
        unlockFaceIdx: Int?,
        unlockEyeIdx: Int?,
        unlockEmojiIdx: Int?,
        totalCost: Int
    ) {
        if (purchaseInFlight) return
        val cur = _profile.value
        if (cur.coins < totalCost) return
        purchaseInFlight = true
        val xp = ProgressionSystem.computePurchaseProgressionXp(totalCost)
        val next = cur.copy(
            unlockedFaces = if (unlockFaceIdx != null) cur.unlockedFaces + unlockFaceIdx else cur.unlockedFaces,
            unlockedEyes = if (unlockEyeIdx != null) cur.unlockedEyes + unlockEyeIdx else cur.unlockedEyes,
            unlockedEmojis = if (unlockEmojiIdx != null) cur.unlockedEmojis + unlockEmojiIdx else cur.unlockedEmojis,
            customFace = cfg.copy(enabled = true)
        )
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(next, -totalCost, xp, "custom_face_bundle", "Custom Warrior Style", "purchase")
                _profile.value = saved
                soundEngine.play("levelUp")
                showBanner("Style Unlocked! +$xp XP")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun saveCustomFace(cfg: CustomFaceConfig) {
        soundEngine.play("levelUp")
        saveAndApplyProfile(_profile.value.copy(customFace = cfg))
    }

    fun equipTaunt(taunt: TauntDef) {
        soundEngine.play("click")
        saveAndApplyProfile(_profile.value.copy(deathMessage = taunt.text))
        battleSimulation.setLocalDeathMessage(taunt.text)
        showBanner("Equipped Taunt: \"${taunt.text}\"")
    }

    fun purchaseTaunt(taunt: TauntDef) {
        if (purchaseInFlight) return
        val cur = _profile.value
        if (cur.coins < taunt.coinCost || taunt.id in cur.unlockedTaunts) return
        purchaseInFlight = true
        val xp = ProgressionSystem.computePurchaseProgressionXp(taunt.coinCost)
        val next = cur.copy(
            unlockedTaunts = cur.unlockedTaunts + taunt.id,
            deathMessage = taunt.text
        )
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(next, -taunt.coinCost, xp, "taunt_${taunt.id}", "Taunt: ${taunt.text}", "purchase")
                _profile.value = saved
                soundEngine.play("levelUp")
                showBanner("Taunt Unlocked! +$xp XP")
            } finally {
                purchaseInFlight = false
            }
        }
    }

    fun startSoloMatch(
        mapOverride: String? = null,
        friendBots: Int = 0,
        roomCode: String? = null,
        friendsOnly: Boolean = false,
        boostedStart: Boolean = false
    ) {
        if (launchJob?.isActive == true) return
        soundEngine.play("click")
        resetContinuousAdStreak()
        postDeathDelayJob?.cancel()
        respawnJob?.cancel()
        _activeModal.value = null
        _lastChance.value = null
        _deathSummary.value = null
        _killerSpotlight.value = null
        _killConfirm.value = null
        _killFeed.value = emptyList()
        _respawnCountdown.value = null
        _reviveProgress.value = 1f
        _paused.value = false
        coinReviveCount = 0
        matchRewardRecorded = false

        var p = _profile.value
        if (!p.tutorialCompleted && p.tutorialStep >= PlayerProfile.TUTORIAL_PLAY_READY) {
            p = p.copy(tutorialCompleted = true)
            saveAndApplyProfile(p)
        }
        val targetMap = mapOverride ?: p.selectedMap
        val resolvedMapName = GameCatalog.ARENA_MAPS.find { it.id == targetMap }?.name ?: targetMap
        val activeRoomCode = if (roomCode == "BT-DUO") "BT-DUO" else null
        val resolvedModeLabel = when {
            activeRoomCode == "BT-DUO" -> if (bluetoothManager.state.value.coopAllies) "BT CO-OP" else "BT PVP DUEL"
            friendsOnly -> "FRIENDS ONLY"
            else -> "SOLO ARENA"
        }

        // Remember active match configuration so Restart preserves Bluetooth room & No-Bot mode
        lastMatchMapId = targetMap
        lastMatchFriendBots = friendBots
        lastMatchRoomCode = activeRoomCode
        lastMatchFriendsOnly = friendsOnly

        launchJob = viewModelScope.launch {
            val roomLimit = if (friendsOnly) friendBots.coerceIn(1, 4) else 4
            _loadingState.value = LoadingCountdownState(
                active = true,
                stage = "Preparing Arena...",
                progress = 20,
                countdownLabel = null,
                mapName = resolvedMapName,
                modeLabel = resolvedModeLabel,
                fighterCount = 1
            )
            delay(220)
            _loadingState.value = LoadingCountdownState(
                active = true,
                stage = "Sharpening Blades...",
                progress = 55,
                countdownLabel = null,
                mapName = resolvedMapName,
                modeLabel = resolvedModeLabel,
                fighterCount = 1
            )

            battleSimulation = LocalSimulation(
                isDemo = false,
                mapId = targetMap,
                maxBots = if (friendsOnly) 0 else 9,
                friendSlots = if (friendsOnly) 0 else friendBots,
                friendsOnly = friendsOnly,
                roomMaxPlayers = roomLimit
            )
            if (activeRoomCode == "BT-DUO") {
                battleSimulation.btPeerName = bluetoothManager.state.value.connectedPeerName
                battleSimulation.btCoopAllies = bluetoothManager.state.value.coopAllies
            }
            battleSimulation.startNewMatch(
                playerName = p.username,
                characterId = p.selectedCharacter,
                skinId = p.selectedSkin,
                colorTheme = resolveColorTheme(p),
                deathMessage = p.deathMessage,
                roomCode = activeRoomCode,
                skillLevel = p.accountLevel,
                shopUpgrades = p.shopUpgrades
            )
            if (boostedStart) {
                battleSimulation.applyStartBoosts(20f)
            }
            _hud.value = battleSimulation.getHudSnapshot()
            val totalFighters = battleSimulation.players.size

            for ((digit, pct, waitMs) in listOf(
                Triple("3", 72, 650L),
                Triple("2", 84, 650L),
                Triple("1", 94, 650L),
                Triple("FIGHT!", 100, 380L)
            )) {
                _loadingState.value = LoadingCountdownState(
                    active = true,
                    stage = when (digit) {
                        "3" -> "Get Ready!"
                        "2" -> "Steady Your Blades..."
                        "1" -> "Lock In!"
                        else -> "Battle Live!"
                    },
                    progress = pct,
                    countdownLabel = digit,
                    mapName = resolvedMapName,
                    modeLabel = resolvedModeLabel,
                    fighterCount = maxOf(totalFighters, battleSimulation.players.size)
                )
                soundEngine.play(if (digit == "FIGHT!") "tierUp" else "click")
                delay(waitMs)
            }

            _loadingState.value = LoadingCountdownState(false)
            _screen.value = ScreenMode.PLAYING
            soundEngine.setTheme("battle")
            soundEngine.play("shield")
        }
    }

    fun startBluetoothMatch() {
        val p = _profile.value
        val st = bluetoothManager.state.value
        if (st.connectionState == BtConnectionState.CONNECTED) {
            bluetoothManager.sendStartMatch(p.selectedMap, st.coopAllies, p.username, st.friendsOnly)
        }
        startSoloMatch(
            mapOverride = p.selectedMap,
            friendBots = 0,
            roomCode = "BT-DUO",
            friendsOnly = st.friendsOnly
        )
    }

    fun onSimStepEvents(events: SimEvents) {
        for (snd in events.sounds) {
            soundEngine.play(snd)
            when (snd) {
                "clash", "guardBreak" -> haptics.clash()
                "parry" -> haptics.parry()
                "dash" -> haptics.tap()
                "kill" -> haptics.kill()
                "swordBreak", "defeat" -> haptics.damage()
                "levelUp", "perkPick" -> haptics.tap()
            }
        }
        for (b in events.banners) {
            showBanner(b)
        }
        if (events.killFeed.isNotEmpty()) {
            _killFeed.value = (events.killFeed + _killFeed.value).take(5)
        }
        events.killConfirm?.let { kc ->
            _killConfirm.value = kc
            killConfirmJob?.cancel()
            killConfirmJob = viewModelScope.launch {
                delay(2200)
                if (_killConfirm.value?.id == kc.id) _killConfirm.value = null
            }
        }
        events.killerSpotlight?.let { ks ->
            _killerSpotlight.value = ks
        }
        if (events.respawnRequested) {
            postDeathDelayJob?.cancel()
            postDeathDelayJob = viewModelScope.launch {
                delay(3000L)
                while (_paused.value && _screen.value == ScreenMode.PLAYING && !battleSimulation.matchEnded) {
                    delay(150L)
                }
                if (!battleSimulation.matchEnded && _screen.value == ScreenMode.PLAYING) {
                    triggerLastChanceRevive()
                }
            }
        }
        events.matchSummary?.let { summary ->
            val waitMs = if (summary.reason == "eliminated") 3000L else 0L
            handleMatchSummary(summary, delayBeforeShowMs = waitMs)
        }
    }

    private fun handleMatchSummary(summary: MatchSummary, delayBeforeShowMs: Long) {
        if (matchRewardRecorded) return
        matchRewardRecorded = true
        gamesSinceInterstitial += 1
        if (gamesSinceInterstitial >= nextInterstitialThreshold - 1) {
            adMobManager.loadPostMatchInterstitialAd()
        }
        postDeathDelayJob?.cancel()
        respawnJob?.cancel()
        _respawnCountdown.value = null
        _lastChance.value = null
        postDeathDelayJob = viewModelScope.launch {
            val curProfile = _profile.value
            val nextStep = nextStepAfterFirstMatch(curProfile)
            val prevSkin = curProfile.selectedSkin
            val prevLv = curProfile.accountLevel
            val updated = repository.recordMatchResult(
                curProfile.copy(tutorialStep = nextStep),
                summary
            )
            _profile.value = updated
            demoSimulation.updateDemoLoadout(
                updated.selectedCharacter,
                updated.selectedSkin,
                resolveColorTheme(updated),
                updated.username
            )
            if (delayBeforeShowMs > 0L) {
                delay(delayBeforeShowMs)
                while (_paused.value && _screen.value == ScreenMode.PLAYING) {
                    delay(150L)
                }
            }
            if (_screen.value != ScreenMode.PLAYING) return@launch
            if (updated.selectedSkin != prevSkin && updated.accountLevel > prevLv) {
                val unlockedSword = GameCatalog.SWORD_SKINS.find { it.id == updated.selectedSkin }
                if (unlockedSword != null) {
                    soundEngine.play("levelUp")
                    showBanner("LV.${updated.accountLevel}! UNLOCKED & EQUIPPED ${unlockedSword.name}!")
                }
            }
            _killerSpotlight.value = null
            _deathSummary.value = summary
        }
    }

    private fun nextStepAfterFirstMatch(cur: PlayerProfile): Int {
        if (cur.tutorialCompleted || cur.tutorialStep != PlayerProfile.TUTORIAL_PLAY_FIRST_MATCH) {
            return cur.tutorialStep
        }
        return when {
            !cur.isLoggedIn || !cur.loginBonusClaimed -> PlayerProfile.TUTORIAL_LOGIN
            ProgressionSystem.getDailyStreakStatus(cur).canClaimToday -> PlayerProfile.TUTORIAL_COLLECT_DAY1
            else -> PlayerProfile.TUTORIAL_PLAY_READY
        }
    }

    fun refreshHud() {
        val snap = battleSimulation.getHudSnapshot()
        _hud.value = snap
        broadcastLocalStateIfConnected()
    }

    private fun broadcastLocalStateIfConnected() {
        val local = battleSimulation.findLocalPlayer() ?: return
        val p = _profile.value
        val localCustomFace = if (p.customFace.enabled) p.customFace else null
        if (bluetoothManager.state.value.connectionState == BtConnectionState.CONNECTED) {
            val now = System.currentTimeMillis()
            if (now - lastBtSendMs >= 50L) {
                lastBtSendMs = now
                bluetoothManager.sendPlayerState(
                    BtGamePacket.PlayerState(
                        x = local.x,
                        y = local.y,
                        vx = local.vx,
                        vy = local.vy,
                        aimAngle = local.aimAngle,
                        swordCount = local.swordCount,
                        score = local.score,
                        kills = local.kills,
                        alive = local.alive,
                        boosting = local.boosting,
                        dashing = local.dashTimer > 0f,
                        parrying = false,
                        skinId = local.skinId,
                        name = local.name,
                        characterId = local.characterId,
                        colorTheme = local.colorTheme,
                        deathMessage = local.deathMessage,
                        customFace = localCustomFace
                    )
                )
            }
        }
    }

    fun togglePause() {
        soundEngine.play("click")
        resetContinuousAdStreak()
        _paused.value = !_paused.value
    }

    private fun maybeShowPostMatchInterstitial(activity: Activity?, onContinue: () -> Unit) {
        if (gamesSinceInterstitial >= nextInterstitialThreshold &&
            activity != null &&
            adMobManager.isInternetConnected()
        ) {
            var continued = false
            fun proceedOnce() {
                if (continued) return
                continued = true
                onContinue()
            }
            adMobManager.showPostMatchInterstitialAd(
                activity = activity,
                onBeforeShow = { soundEngine.pause() },
                onAfterDismiss = {
                    soundEngine.resume()
                    gamesSinceInterstitial = 0
                    nextInterstitialThreshold = Random.nextInt(3, 5)
                    proceedOnce()
                },
                onAdNotReady = { proceedOnce() },
                onBlocked = { proceedOnce() }
            )
        } else {
            onContinue()
        }
    }

    fun leaveArena(activity: Activity? = null) {
        soundEngine.play("click")
        resetContinuousAdStreak()
        val wasFinished = battleSimulation.matchEnded || _deathSummary.value != null
        val completeLeave = {
            postDeathDelayJob?.cancel()
            respawnJob?.cancel()
            _respawnCountdown.value = null
            _lastChance.value = null
            _paused.value = false
            _deathSummary.value = null
            _killerSpotlight.value = null
            _killConfirm.value = null
            coinReviveCount = 0
            val cur = _profile.value
            val nextStep = nextStepAfterFirstMatch(cur)
            if (nextStep != cur.tutorialStep) {
                saveAndApplyProfile(cur.copy(tutorialStep = nextStep))
            }
            _screen.value = ScreenMode.MAIN_MENU
            soundEngine.setTheme("lobby")
        }
        if (wasFinished) {
            maybeShowPostMatchInterstitial(activity, completeLeave)
        } else {
            completeLeave()
        }
    }

    fun activatePowerUp(kind: String) {
        if (battleSimulation.activatePowerUp(kind)) {
            soundEngine.play(if (kind == "shield") "shield" else "levelUp")
            haptics.tap()
            _hud.value = battleSimulation.getHudSnapshot()
        } else {
            soundEngine.play("click")
        }
    }

    fun triggerLastChanceRevive() {
        if (respawnJob?.isActive == true || battleSimulation.matchEnded) return
        val local = battleSimulation.findLocalPlayer() ?: return
        val nextReviveCost = 250 * (coinReviveCount + 1)
        val snap = com.example.ui.screens.LastChanceSnapshot(
            rank = battleSimulation.savedDeathRank,
            score = battleSimulation.savedDeathScore,
            coinsCollected = battleSimulation.savedDeathCoins,
            lifetimeSeconds = battleSimulation.matchTime,
            defeated = local.kills,
            experience = (battleSimulation.savedDeathScore / 10 + local.kills * 15),
            reviveCost = nextReviveCost
        )
        _deathSummary.value = null
        _lastChance.value = snap
        adMobManager.loadRespawnAd()
        startLastChanceCountdown()
    }

    private fun startLastChanceCountdown() {
        respawnJob?.cancel()
        _reviveProgress.value = 1f
        respawnJob = viewModelScope.launch {
            val totalMs = 5000L
            val stepMs = 50L
            var elapsed = 0L
            var lastSec = 5
            _respawnCountdown.value = 5
            while (elapsed < totalMs) {
                if (battleSimulation.matchEnded || _lastChance.value == null) return@launch
                val remSec = (((totalMs - elapsed) + 999L) / 1000L).toInt().coerceIn(1, 5)
                if (remSec != lastSec) {
                    lastSec = remSec
                    _respawnCountdown.value = remSec
                    soundEngine.play("click")
                }
                _reviveProgress.value = ((totalMs - elapsed).toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                delay(stepMs)
                elapsed += stepMs
            }
            skipReviveToResult()
        }
    }

    fun reviveWithCoins() {
        if (reviveInFlight) return
        val snap = _lastChance.value ?: return
        val cur = _profile.value
        if (cur.coins < snap.reviveCost) {
            showBanner("Need ${snap.reviveCost} coins to revive!")
            return
        }
        reviveInFlight = true
        coinReviveCount += 1
        postDeathDelayJob?.cancel()
        respawnJob?.cancel()
        _lastChance.value = null
        _respawnCountdown.value = null
        _killerSpotlight.value = null
        // Immediately reflect deduction in memory to prevent double-spend before persistence finishes
        _profile.value = cur.copy(coins = (cur.coins - snap.reviveCost).coerceAtLeast(0))
        viewModelScope.launch {
            try {
                val saved = repository.recordCoinReward(
                    _profile.value,
                    -snap.reviveCost,
                    0,
                    "revive_coins",
                    "Last Chance Revive",
                    "revive"
                )
                _profile.value = saved
            } finally {
                reviveInFlight = false
            }
        }
        battleSimulation.reviveLocalPlayerInPlace()
        _hud.value = battleSimulation.getHudSnapshot()
        soundEngine.play("shield")
        haptics.tap()
    }

    fun reviveWithAd(activity: Activity?) {
        if (_lastChance.value == null) return
        if (!adMobManager.isInternetConnected()) {
            showBanner("Please connect to internet")
            return
        }
        // Pause countdown timer while skippable ad displays and revive at death spot on close
        postDeathDelayJob?.cancel()
        respawnJob?.cancel()
        var reviveHandled = false

        fun completeReviveAtDeathSpot() {
            if (reviveHandled) return
            reviveHandled = true
            _lastChance.value = null
            _respawnCountdown.value = null
            _killerSpotlight.value = null
            battleSimulation.reviveLocalPlayerInPlace()
            _hud.value = battleSimulation.getHudSnapshot()
            soundEngine.play("shield")
            haptics.tap()
        }

        adMobManager.showRespawnAd(
            activity = activity,
            onBeforeShow = { soundEngine.pause() },
            onAfterDismiss = {
                soundEngine.resume()
                completeReviveAtDeathSpot()
            },
            onAdNotReady = {
                showBanner("Ad unavailable — reviving now!")
                completeReviveAtDeathSpot()
            },
            onBlocked = { msg ->
                showBanner(msg)
                if (!adState.value.adShowing && _lastChance.value != null) {
                    startLastChanceCountdown()
                }
            }
        )
    }

    fun skipReviveToResult() {
        postDeathDelayJob?.cancel()
        respawnJob?.cancel()
        _lastChance.value = null
        _respawnCountdown.value = null
        _killerSpotlight.value = null
        if (!battleSimulation.matchEnded) {
            battleSimulation.finishMatch()
            battleSimulation.pendingEvents.matchSummary?.let { summary ->
                battleSimulation.pendingEvents.matchSummary = null
                handleMatchSummary(summary, delayBeforeShowMs = 0L)
            }
        }
    }

    fun restartMatch(activity: Activity? = null) {
        soundEngine.play("click")
        val launchRestart = {
            val prevRoomCode = lastMatchRoomCode
            val prevMap = lastMatchMapId ?: _profile.value.selectedMap
            val prevFriendsOnly = lastMatchFriendsOnly
            val prevFriendBots = lastMatchFriendBots

            if (prevRoomCode == "BT-DUO") {
                val st = bluetoothManager.state.value
                bluetoothManager.setFriendsOnly(prevFriendsOnly)
                if (st.connectionState == BtConnectionState.CONNECTED) {
                    bluetoothManager.sendStartMatch(
                        prevMap,
                        st.coopAllies,
                        _profile.value.username,
                        prevFriendsOnly
                    )
                }
                startSoloMatch(
                    mapOverride = prevMap,
                    friendBots = 0,
                    roomCode = "BT-DUO",
                    friendsOnly = prevFriendsOnly,
                    boostedStart = false
                )
            } else {
                startSoloMatch(
                    mapOverride = prevMap,
                    friendBots = prevFriendBots,
                    roomCode = null,
                    friendsOnly = prevFriendsOnly,
                    boostedStart = false
                )
            }
        }
        maybeShowPostMatchInterstitial(activity, launchRestart)
    }

    fun restartWithBoostAd(activity: Activity?) {
        restartMatch(activity)
    }

    fun executeAutoRespawn() {
        triggerLastChanceRevive()
    }

    fun instantRespawn() {
        reviveWithCoins()
    }
}
