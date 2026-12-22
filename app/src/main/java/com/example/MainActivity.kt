package com.example

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ActiveModal
import com.example.model.ScreenMode
import com.example.ui.components.LocalRegisterTutorialTarget
import com.example.ui.components.MenuTutorialOverlay
import com.example.ui.modals.*
import com.example.ui.screens.GameScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.theme.BladeFightTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BladeFightTheme {
                BladeFightRoot(vm = gameViewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModel.soundEngine.pause()
    }

    override fun onResume() {
        super.onResume()
        gameViewModel.soundEngine.resume()
        gameViewModel.bluetoothManager.refreshStatus()
    }
}

@Composable
private fun BladeFightRoot(vm: GameViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val profile by vm.profile.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val activeModal by vm.activeModal.collectAsStateWithLifecycle()
    val roomModalTab by vm.roomModalTab.collectAsStateWithLifecycle()
    val paused by vm.paused.collectAsStateWithLifecycle()
    val banner by vm.banner.collectAsStateWithLifecycle()
    val killFeed by vm.killFeed.collectAsStateWithLifecycle()
    val killConfirm by vm.killConfirm.collectAsStateWithLifecycle()
    val killerSpotlight by vm.killerSpotlight.collectAsStateWithLifecycle()
    val deathSummary by vm.deathSummary.collectAsStateWithLifecycle()
    val respawnCountdown by vm.respawnCountdown.collectAsStateWithLifecycle()
    val lastChance by vm.lastChance.collectAsStateWithLifecycle()
    val reviveProgress by vm.reviveProgress.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val loadingState by vm.loadingState.collectAsStateWithLifecycle()
    val openRooms by vm.openRooms.collectAsStateWithLifecycle()
    val roomsLoading by vm.roomsLoading.collectAsStateWithLifecycle()
    val btState by vm.btState.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()

    LaunchedEffect(activity) {
        if (activity != null && activity.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.bluetoothManager.refreshStatus()
    }

    val btEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        vm.bluetoothManager.refreshStatus()
    }

    val shareGameAction: () -> Unit = {
        val shareText = "Join me in BladeFight.io! Drift, clash orbiting blades, and rule the arena: https://bladefight-io.web.app"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "BladeFight.io")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share BladeFight.io")
        try {
            context.startActivity(chooser)
        } catch (_: Throwable) {
            vm.showBanner("Share link: https://bladefight-io.web.app")
        }
    }

    BackHandler(enabled = activeModal != null || screen == ScreenMode.PLAYING) {
        when {
            activeModal != null -> vm.openModal(null)
            screen == ScreenMode.PLAYING -> {
                if (deathSummary != null) {
                    vm.leaveArena()
                } else {
                    vm.togglePause()
                }
            }
        }
    }

    val tutorialTargets = remember { mutableStateMapOf<String, Rect>() }

    androidx.compose.runtime.CompositionLocalProvider(
        com.example.ui.theme.LocalClickSound provides { vm.playClick() },
        LocalRegisterTutorialTarget provides { key, rect -> tutorialTargets[key] = rect }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        when (screen) {
            ScreenMode.MAIN_MENU -> {
                MainMenuScreen(
                    profile = profile,
                    demoSimulation = vm.demoSimulation,
                    atlas = vm.atlas,
                    loadingState = loadingState,
                    banner = banner,
                    btConnectedPeer = btState.connectedPeerName,
                    onPlaySolo = { vm.startSoloMatch() },
                    onOpenModal = { modal, roomTab -> vm.openModal(modal, roomTab) },
                    onUpdateName = { vm.updatePlayerName(it) },
                    onShareGame = shareGameAction
                )
            }

            ScreenMode.PLAYING -> {
                GameScreen(
                    simulation = vm.battleSimulation,
                    atlas = vm.atlas,
                    profile = profile,
                    hud = hud,
                    paused = paused,
                    killFeed = killFeed,
                    killConfirm = killConfirm,
                    killerSpotlight = killerSpotlight,
                    deathSummary = deathSummary,
                    respawnCountdown = respawnCountdown,
                    lastChance = lastChance,
                    reviveProgress = reviveProgress,
                    banner = banner,
                    onStepEvents = { events -> vm.onSimStepEvents(events) },
                    onHudFrame = { vm.refreshHud() },
                    onTogglePause = { vm.togglePause() },
                    onToggleMute = { vm.toggleMute() },
                    onOpenSettings = { vm.openModal(ActiveModal.SETTINGS) },
                    onWatchAdCoins = { vm.watchRewardedForCoins(activity) },
                    onUpdatePlayerName = { vm.updatePlayerName(it) },
                    onShareGame = shareGameAction,
                    onLeaveArena = { vm.leaveArena() },
                    onInstantRespawn = { vm.reviveWithCoins() },
                    onReviveAd = { vm.reviveWithAd(activity) },
                    onSkipRevive = { vm.skipReviveToResult() },
                    onActivatePowerUp = { kind -> vm.activatePowerUp(kind) },
                    onPlayAgain = { vm.restartWithBoostAd(activity) },
                    onSkipTutorial = { vm.skipTutorial() }
                )
            }
        }

        when (activeModal) {
            ActiveModal.WORKSHOP, ActiveModal.FACE, ActiveModal.ARMORY, ActiveModal.ARENAS -> {
                val initTab = when (activeModal) {
                    ActiveModal.FACE -> "faces"
                    ActiveModal.ARMORY -> "swords"
                    else -> "decor"
                }
                WorkshopModal(
                    profile = profile,
                    atlas = vm.atlas,
                    initialTab = initTab,
                    onAddCoins = { vm.watchRewardedForCoins(activity) },
                    onClose = { vm.openModal(null) },
                    onSelectFaceConfig = { cfg -> vm.saveCustomFace(cfg) },
                    onPurchaseFaceBundle = { cfg, faceIdx, eyeIdx, emojiIdx, cost ->
                        vm.purchaseFaceCustomizationBundle(cfg, faceIdx, eyeIdx, emojiIdx, cost)
                    },
                    onSelectSword = { skinId -> vm.selectSkin(skinId) },
                    onBuySword = { skin -> vm.unlockSkinWithCoins(skin) },
                    onSelectTile = { id -> vm.selectArenaTile(id) },
                    onBuyTile = { tile -> vm.unlockArenaTile(tile) },
                    onSelectCoinStyle = { id -> vm.selectCoinStyle(id) },
                    onBuyCoinStyle = { style -> vm.unlockCoinStyle(style) },
                    onSelectProp = { id -> vm.selectArenaProp(id) },
                    onBuyProp = { prop -> vm.unlockArenaProp(prop) }
                )
            }

            ActiveModal.SHOP -> {
                ShopModal(
                    profile = profile,
                    onClaimCoins = { vm.watchRewardedForCoins(activity) },
                    onBuyWithCoins = { upg -> vm.buyShopUpgradeWithCoins(upg) },
                    onWatchAdBoost = { upg -> vm.watchRewardedForPowerBoost(activity, upg) },
                    onClose = { vm.openModal(null) }
                )
            }

            ActiveModal.DAILY_REWARDS -> {
                DailyRewardsModal(
                    profile = profile,
                    atlas = vm.atlas,
                    onClaimDailyReward = { vm.claimDailyReward() },
                    onClose = { vm.openModal(null) }
                )
            }

            ActiveModal.LEADERBOARD -> {
                LeaderboardModal(
                    profile = profile,
                    entries = leaderboard,
                    onClose = { vm.openModal(null) }
                )
            }

            ActiveModal.ACCOUNT -> {
                ProfileAccountModal(
                    profile = profile,
                    atlas = vm.atlas,
                    onLogin = { name -> vm.loginProfile(name) },
                    onLogout = { vm.logoutProfile() },
                    onClose = { vm.openModal(null) }
                )
            }

            ActiveModal.SETTINGS -> {
                SettingsModal(
                    profile = profile,
                    atlas = vm.atlas,
                    initialTab = "arena",
                    onUpdateSettings = { patch -> vm.updateSettings(patch) },
                    onToggleMute = { vm.toggleMute() },
                    onAddCoins = { vm.watchRewardedForCoins(activity) },
                    onRestorePurchases = { vm.showBanner("Purchases synced!") },
                    onPrivacyPolicy = {
                        try {
                            val privacyIntent = Intent(
                                Intent.ACTION_VIEW,
                                android.net.Uri.parse(com.example.model.GameConstants.PRIVACY_POLICY_URL)
                            )
                            context.startActivity(privacyIntent)
                        } catch (_: Throwable) {
                            vm.showBanner("Privacy Policy: ${com.example.model.GameConstants.PRIVACY_POLICY_URL}")
                        }
                    },
                    onTermsOfService = {
                        try {
                            val termsIntent = Intent(
                                Intent.ACTION_VIEW,
                                android.net.Uri.parse(com.example.model.GameConstants.TERMS_URL)
                            )
                            context.startActivity(termsIntent)
                        } catch (_: Throwable) {
                            vm.showBanner("Terms: ${com.example.model.GameConstants.TERMS_URL}")
                        }
                    },
                    onClose = { vm.openModal(null) }
                )
            }

            ActiveModal.ROOM -> {
                RoomModal(
                    initialTab = roomModalTab,
                    selectedMap = profile.selectedMap,
                    openRooms = openRooms,
                    roomsLoading = roomsLoading,
                    btState = btState,
                    onRequestBtPermissions = {
                        btPermissionLauncher.launch(vm.bluetoothManager.requiredPermissions())
                    },
                    onRequestEnableBt = {
                        try {
                            btEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        } catch (_: Throwable) {
                            vm.showBanner("Open Android Settings to turn on Bluetooth")
                        }
                    },
                    onMakeDiscoverable = {
                        try {
                            val discoverIntent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180)
                            }
                            btEnableLauncher.launch(discoverIntent)
                        } catch (_: Throwable) {
                        }
                    },
                    onSetCoopAllies = { vm.bluetoothManager.setCoopAllies(it) },
                    onSetFriendsOnly = { vm.bluetoothManager.setFriendsOnly(it) },
                    onHostBluetooth = { vm.bluetoothManager.startHosting() },
                    onScanBluetooth = { vm.bluetoothManager.startScan() },
                    onConnectBtDevice = { addr, name -> vm.bluetoothManager.connectToDevice(addr, name) },
                    onDisconnectBt = { vm.bluetoothManager.disconnect() },
                    onStartBtMatch = { vm.startBluetoothMatch() },
                    onRefreshRooms = { vm.refreshOpenRooms() },
                    onStartFriendMatch = { allies, code, friendsOnly ->
                        vm.startSoloMatch(friendBots = allies, roomCode = code, friendsOnly = friendsOnly)
                    },
                    onClose = { vm.openModal(null) }
                )
            }

            null -> Unit
        }

        if (screen == ScreenMode.MAIN_MENU) {
            MenuTutorialOverlay(
                profile = profile,
                activeModal = activeModal,
                loadingActive = loadingState.active,
                targets = tutorialTargets,
                onSkip = { vm.skipTutorial() }
            )
        }
    }
    }
}
