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
import com.example.data.local.OpenRoomInfo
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

    private val _roomModalTab = MutableStateFlow("create")
    val roomModalTab: StateFlow<String> = _roomModalTab.asStateFlow()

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

    private val _openRooms = MutableStateFlow<List<OpenRoomInfo>>(emptyList())
    val openRooms: StateFlow<List<OpenRoomInfo>> = _openRooms.asStateFlow()

    private val _roomsLoading = MutableStateFlow(false)
    val roomsLoading: StateFlow<Boolean> = _roomsLoading.asStateFlow()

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
    private var lastBtSendMs: Long = 0L

    init {
        soundEngine.start()
        bluetoothManager.refreshStatus()
        adMobManager.initialize()
        viewModelScope.launch {
            val loaded = repository.loadProfile()
            _profile.value = loaded
            soundEngine.applySettings(loaded.settings)
            haptics.enabled = loaded.settings.sfxEnabled
            seedDemoArena(loaded)
        }
        viewModelScope.launch {
            bluetoothManager.incomingPackets.collect { pkt ->
                when (pkt) {
                    is BtGamePacket.StartMatch -> {
                        if (_screen.value != ScreenMode.PLAYING) {
                            showBanner("${pkt.hostName} launched Bluetooth Arena!")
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
            bluetoothManager.state.collect { st ->
                if (st.connectionState != BtConnectionState.CONNECTED && _screen.value == ScreenMode.PLAYING) {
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

    fun openModal(modal: ActiveModal?, roomTab: String = "create") {
        soundEngine.play("click")
        if (modal == ActiveModal.ROOM) {
            _roomModalTab.value = roomTab
            refreshOpenRooms()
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
        viewModelScope.launch {
            val next = repository.recordCoinReward(
                current = _profile.value,
                coinsDelta = amount,
                xpDelta = 15,
                itemKey = "bonus_coins",
                description = label,
                type = "reward"
            )
            _profile.value = next
            soundEngine.play("coin")
            showBanner("+$amount Coins & +15 XP!")
        }
    }

    fun claimDailyReward() {
        val cur = _profile.value
        val result = ProgressionSystem.claimDailyReward(cur)
        if (result == null) {
            soundEngine.play("click")
            showBanner("Today's streak reward already claimed! Come back tomorrow.")
            return
        }
        val inTutorial = !cur.tutorialCompleted && cur.tutorialStep == PlayerProfile.TUTORIAL_COLLECT_DAY1
        viewModelScope.launch {
            val baseWithStep = if (inTutorial) {
                result.profile.copy(tutorialStep = PlayerProfile.TUTORIAL_PLAY_READY)
            } else {
                result.profile
            }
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
        }
    }


    fun watchRewardedForCoins(activity: Activity?, onEarned: (() -> Unit)? = null) {
        soundEngine.play("click")
        adMobManager.showRewardedCoinsAd(
            activity = activity,
            onBeforeShow = { soundEngine.pause() },
            onAfterDismiss = { soundEngine.resume() },
            onUserEarnedCoins = { _ ->
                val cur = _profile.value
                val nextCount = cur.rewardedWatchCount + 1
                val rewardCoins = ProgressionSystem.nextRewardedCoinAmount(cur.rewardedWatchCount)
                viewModelScope.launch {
                    val saved = repository.recordCoinReward(
                        current = cur.copy(rewardedWatchCount = nextCount),
                        coinsDelta = rewardCoins,
                        xpDelta = 0,
                        itemKey = "rewarded_coins_$nextCount",
                        description = "Rewarded Ad #${nextCount} (+$rewardCoins Coins)",
                        type = "reward"
                    )
                    _profile.value = saved
                    soundEngine.play("coin")
                    showBanner("+$rewardCoins Coins! Next Ad: +${ProgressionSystem.nextRewardedCoinAmount(nextCount)}")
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
        silent: Boolean = false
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
            cur.authProvider == "google" &&
            !grantBonus
        if (alreadySyncedSame) return

        val baseNext = cur.copy(
            uid = uid.ifBlank { cur.uid },
            username = resolvedName,
            customName = cur.customName || !displayName.isNullOrBlank(),
            email = cleanEmail,
            authProvider = "google",
            isLoggedIn = true,
            loginBonusClaimed = true,
            tutorialStep = nextStep
        )
        demoSimulation.setLocalName(resolvedName)
        battleSimulation.setLocalName(resolvedName)

        if (grantBonus) {
            viewModelScope.launch {
                val saved = repository.recordCoinReward(
                    current = baseNext,
                    coinsDelta = PlayerProfile.LOGIN_BONUS_COINS,
                    xpDelta = 20,
                    itemKey = "login_bonus",
                    description = "Google Sign-In Bonus (+${PlayerProfile.LOGIN_BONUS_COINS} Coins)",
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
                    showBanner("Signed in with Google! +${PlayerProfile.LOGIN_BONUS_COINS} Bonus Coins!")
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
        val cur = _profile.value
        if (cur.coins < map.unlockCoins || map.id in cur.unlockedMaps) return
        val xp = ProgressionSystem.computePurchaseProgressionXp(map.unlockCoins)
        viewModelScope.launch {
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
        }
    }

    fun watchRewardedForArena(activity: Activity?, map: ArenaMapDef) {
        soundEngine.play("click")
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
        if (cur.coins < tile.unlockCoins) {
            showBanner("Need ${tile.unlockCoins} coins!")
            return
        }
        viewModelScope.launch {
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
        if (cur.coins < style.unlockCoins) {
            showBanner("Need ${style.unlockCoins} coins!")
            return
        }
        viewModelScope.launch {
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
        if (cur.coins < prop.unlockCoins) {
            showBanner("Need ${prop.unlockCoins} coins!")
            return
        }
        viewModelScope.launch {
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
        }
    }

    fun unlockSkinWithCoins(skin: SwordSkinDef) {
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
        viewModelScope.launch {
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
        val cur = _profile.value
        val currentSwordLv = cur.swordUpgrades[skin.id] ?: 0
        val cost = if (payWithCoins) ProgressionSystem.swordUpgradeCost(currentSwordLv) else 0
        val nextSwordUpgs = cur.swordUpgrades.toMutableMap().apply { put(skin.id, currentSwordLv + 1) }
        val prevAccountLv = cur.accountLevel
        val updatedBase = cur.copy(
            selectedSkin = skin.id,
            swordUpgrades = nextSwordUpgs
        )
        viewModelScope.launch {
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
        }
    }

    fun buyShopUpgradeWithCoins(upg: ShopUpgradeDef) {
        val cur = _profile.value
        val lv = cur.shopUpgrades[upg.id] ?: 0
        if (lv >= upg.maxLevel) return
        val cost = upg.coinCosts[lv]
        if (cur.coins < cost) return
        val xp = ProgressionSystem.computePurchaseProgressionXp(cost)
        val nextUpgs = cur.shopUpgrades.toMutableMap().apply { put(upg.id, lv + 1) }
        viewModelScope.launch {
            val saved = repository.recordCoinReward(
                cur.copy(shopUpgrades = nextUpgs), -cost, xp, "upg_${upg.id}_${lv + 1}", "${upg.name} Lv.${lv + 1}", "upgrade"
            )
            _profile.value = saved
            soundEngine.play("levelUp")
            showBanner("${upg.name} Lv.${lv + 1}! +$xp XP")
        }
    }

    fun watchRewardedForPowerBoost(activity: Activity?, upg: ShopUpgradeDef) {
        val cur = _profile.value
        val lv = cur.shopUpgrades[upg.id] ?: 0
        if (lv >= upg.maxLevel) return
        soundEngine.play("click")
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
        val cur = _profile.value
        if (cur.coins < totalCost) return
        val xp = ProgressionSystem.computePurchaseProgressionXp(totalCost)
        val next = cur.copy(
            unlockedFaces = if (unlockFaceIdx != null) cur.unlockedFaces + unlockFaceIdx else cur.unlockedFaces,
            unlockedEyes = if (unlockEyeIdx != null) cur.unlockedEyes + unlockEyeIdx else cur.unlockedEyes,
            unlockedEmojis = if (unlockEmojiIdx != null) cur.unlockedEmojis + unlockEmojiIdx else cur.unlockedEmojis,
            customFace = cfg.copy(enabled = true)
        )
        viewModelScope.launch {
            val saved = repository.recordCoinReward(next, -totalCost, xp, "custom_face_bundle", "Custom Warrior Style", "purchase")
            _profile.value = saved
            soundEngine.play("levelUp")
            showBanner("Style Unlocked! +$xp XP")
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
        val cur = _profile.value
        if (cur.coins < taunt.coinCost || taunt.id in cur.unlockedTaunts) return
        val xp = ProgressionSystem.computePurchaseProgressionXp(taunt.coinCost)
        val next = cur.copy(
            unlockedTaunts = cur.unlockedTaunts + taunt.id,
            deathMessage = taunt.text
        )
        viewModelScope.launch {
            val saved = repository.recordCoinReward(next, -taunt.coinCost, xp, "taunt_${taunt.id}", "Taunt: ${taunt.text}", "purchase")
            _profile.value = saved
            soundEngine.play("levelUp")
            showBanner("Taunt Unlocked! +$xp XP")
        }
    }

    fun refreshOpenRooms() {
        viewModelScope.launch {
            _roomsLoading.value = true
            _openRooms.value = repository.fetchOpenRooms()
            _roomsLoading.value = false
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

        var p = _profile.value
        if (!p.tutorialCompleted && p.tutorialStep >= PlayerProfile.TUTORIAL_PLAY_READY) {
            p = p.copy(tutorialCompleted = true)
            saveAndApplyProfile(p)
        }
        val targetMap = mapOverride ?: p.selectedMap
        val resolvedMapName = GameCatalog.ARENA_MAPS.find { it.id == targetMap }?.name ?: targetMap
        val resolvedModeLabel = when {
            roomCode == "BT-DUO" -> "LOCAL DUO"
            friendsOnly -> "FRIENDS ONLY"
            !roomCode.isNullOrBlank() -> "SQUAD ROOM"
            else -> "SOLO ARENA"
        }

        launchJob = viewModelScope.launch {
            if (!roomCode.isNullOrBlank()) {
                repository.pingRoomReservation(targetMap, roomCode)
            }
            _loadingState.value = LoadingCountdownState(
                active = true,
                stage = "Preparing Arena...",
                progress = 20,
                countdownLabel = null,
                mapName = resolvedMapName,
                modeLabel = resolvedModeLabel,
                fighterCount = 0
            )
            delay(220)
            _loadingState.value = LoadingCountdownState(
                active = true,
                stage = "Sharpening Blades...",
                progress = 55,
                countdownLabel = null,
                mapName = resolvedMapName,
                modeLabel = resolvedModeLabel,
                fighterCount = 0
            )

            val roomLimit = if (friendsOnly) friendBots.coerceIn(1, 4) else 4
            battleSimulation = LocalSimulation(
                isDemo = false,
                mapId = targetMap,
                maxBots = if (friendsOnly) 0 else 9,
                friendSlots = if (friendsOnly) 0 else friendBots,
                friendsOnly = friendsOnly,
                roomMaxPlayers = roomLimit
            )
            battleSimulation.startNewMatch(
                playerName = p.username,
                characterId = p.selectedCharacter,
                skinId = p.selectedSkin,
                colorTheme = resolveColorTheme(p),
                deathMessage = p.deathMessage,
                roomCode = roomCode,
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
                    fighterCount = totalFighters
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
            triggerLastChanceRevive()
        }
        events.matchSummary?.let { summary ->
            respawnJob?.cancel()
            _respawnCountdown.value = null
            _lastChance.value = null
            viewModelScope.launch {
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
        if (bluetoothManager.state.value.connectionState != BtConnectionState.CONNECTED) return
        val now = System.currentTimeMillis()
        if (now - lastBtSendMs < 50L) return
        lastBtSendMs = now
        val local = battleSimulation.findLocalPlayer() ?: return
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
                name = local.name
            )
        )
    }

    fun togglePause() {
        soundEngine.play("click")
        _paused.value = !_paused.value
    }

    fun leaveArena() {
        soundEngine.play("click")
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
        val snap = _lastChance.value ?: return
        val cur = _profile.value
        if (cur.coins < snap.reviveCost) {
            showBanner("Need ${snap.reviveCost} coins to revive!")
            return
        }
        coinReviveCount += 1
        respawnJob?.cancel()
        _lastChance.value = null
        _respawnCountdown.value = null
        _killerSpotlight.value = null
        viewModelScope.launch {
            val saved = repository.recordCoinReward(
                cur,
                -snap.reviveCost,
                0,
                "revive_coins",
                "Last Chance Revive",
                "revive"
            )
            _profile.value = saved
        }
        battleSimulation.reviveLocalPlayerInPlace()
        _hud.value = battleSimulation.getHudSnapshot()
        soundEngine.play("shield")
        haptics.tap()
    }

    fun reviveWithAd(activity: Activity?) {
        if (_lastChance.value == null) return
        // Pause countdown timer while skippable ad displays and revive at death spot on close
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
        respawnJob?.cancel()
        _lastChance.value = null
        _respawnCountdown.value = null
        _killerSpotlight.value = null
        if (!battleSimulation.matchEnded) {
            battleSimulation.finishMatch()
            battleSimulation.pendingEvents.matchSummary?.let { summary ->
                onSimStepEvents(battleSimulation.pendingEvents)
            }
        }
    }

    fun restartMatch() {
        soundEngine.play("click")
        startSoloMatch(boostedStart = false)
    }

    fun restartWithBoostAd(activity: Activity?) {
        restartMatch()
    }

    fun executeAutoRespawn() {
        triggerLastChanceRevive()
    }

    fun instantRespawn() {
        reviveWithCoins()
    }
}
