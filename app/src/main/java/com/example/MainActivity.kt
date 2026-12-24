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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.sendPasswordResetEmail
import com.example.auth.signInWithEmail
import com.example.auth.signOutAccount
import com.example.auth.signUpWithEmail
import com.example.model.ActiveModal
import com.example.model.ScreenMode
import com.example.ui.components.LocalRegisterTutorialTarget
import com.example.ui.components.MenuTutorialOverlay
import com.example.ui.modals.*
import com.example.ui.screens.GameScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SplashOverlay
import com.example.ui.theme.AppStringsCatalog
import com.example.ui.theme.BladeFightTheme
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldTrim
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.PanelBgBottom
import com.example.ui.theme.PanelBgTop
import com.example.ui.theme.WarmWhite
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (_: Throwable) {
        }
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
    val btState by vm.btState.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()

    val authScope = rememberCoroutineScope()
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var menuMounted by rememberSaveable { mutableStateOf(false) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authNotice by remember { mutableStateOf<String?>(null) }

    DisposableEffect(vm) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null && !authLoading) {
                vm.syncGoogleUser(
                    uid = user.uid,
                    displayName = user.displayName,
                    email = user.email,
                    silent = true,
                    provider = "email"
                )
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        vm.atlas.warmUpAsync(profile.customFace, profile.selectedSkin)
        kotlinx.coroutines.delay(140L)
        menuMounted = true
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
    val appStrings = remember(profile.settings.language) {
        AppStringsCatalog.forLanguage(profile.settings.language)
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.example.ui.theme.LocalClickSound provides { vm.playClick() },
        LocalRegisterTutorialTarget provides { key, rect -> tutorialTargets[key] = rect },
        LocalAppStrings provides appStrings
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        if (menuMounted || screen == ScreenMode.PLAYING) {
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
                    onShareGame = shareGameAction,
                    onAddCoins = { vm.openModal(ActiveModal.SHOP) }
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
                    onLeaveArena = { vm.leaveArena(activity) },
                    onInstantRespawn = { vm.reviveWithCoins() },
                    onReviveAd = { vm.reviveWithAd(activity) },
                    onSkipRevive = { vm.skipReviveToResult() },
                    onActivatePowerUp = { kind -> vm.activatePowerUp(kind) },
                    onPlayAgain = { vm.restartMatch(activity) },
                    onSkipTutorial = { vm.skipTutorial() }
                )
            }
        }
        }

        when (activeModal) {
            ActiveModal.WORKSHOP, ActiveModal.FACE, ActiveModal.ARMORY, ActiveModal.ARENAS -> {
                val initTab = when (activeModal) {
                    ActiveModal.ARMORY -> "swords"
                    ActiveModal.ARENAS -> "decor"
                    else -> "faces"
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
                    onBuyProp = { prop -> vm.unlockArenaProp(prop) },
                    onSelectTaunt = { taunt -> vm.equipTaunt(taunt) }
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
                    authLoading = authLoading,
                    authError = authError,
                    authNotice = authNotice,
                    onEmailSignIn = { email, password ->
                        authError = null
                        authNotice = null
                        authLoading = true
                        signInWithEmail(
                            context = context,
                            email = email,
                            password = password,
                            scope = authScope,
                            onAuthSuccess = { user ->
                                authLoading = false
                                authError = null
                                vm.syncGoogleUser(
                                    uid = user.uid,
                                    displayName = user.displayName,
                                    email = user.email,
                                    silent = false,
                                    provider = "email"
                                )
                            },
                            onAuthError = { msg ->
                                authLoading = false
                                authError = msg
                                vm.showBanner(msg)
                            }
                        )
                    },
                    onEmailSignUp = { email, password, displayName ->
                        authError = null
                        authNotice = null
                        authLoading = true
                        signUpWithEmail(
                            context = context,
                            email = email,
                            password = password,
                            displayName = displayName,
                            scope = authScope,
                            onAuthSuccess = { user ->
                                authLoading = false
                                authError = null
                                vm.syncGoogleUser(
                                    uid = user.uid,
                                    displayName = user.displayName ?: displayName,
                                    email = user.email,
                                    silent = false,
                                    provider = "email"
                                )
                            },
                            onAuthError = { msg ->
                                authLoading = false
                                authError = msg
                                vm.showBanner(msg)
                            }
                        )
                    },
                    onForgotPassword = { email ->
                        authError = null
                        authNotice = null
                        authLoading = true
                        sendPasswordResetEmail(
                            context = context,
                            email = email,
                            scope = authScope,
                            onSuccess = { msg ->
                                authLoading = false
                                authNotice = msg
                                vm.showBanner(msg)
                            },
                            onError = { msg ->
                                authLoading = false
                                authError = msg
                            }
                        )
                    },
                    onSaveName = { name -> vm.loginProfile(name) },
                    onLogout = {
                        authLoading = true
                        authError = null
                        authNotice = null
                        signOutAccount(
                            scope = authScope,
                            onSignOutComplete = {
                                authLoading = false
                                vm.onGoogleSignedOut()
                            }
                        )
                    },
                    onClose = {
                        authError = null
                        authNotice = null
                        vm.openModal(null)
                    }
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
                    onClose = { vm.openModal(null) }
                )
            }

            null -> Unit
        }

        if (screen == ScreenMode.MAIN_MENU) {
            MenuTutorialOverlay(
                profile = profile,
                activeModal = activeModal,
                loadingActive = loadingState.active || showSplash,
                targets = tutorialTargets,
                onSkip = { vm.skipTutorial() }
            )
        }

        // Top-level Toast Banner rendered over active modals (Shop, Pause, Settings, Last Chance, Game Over)
        val modalOrOverlayOpen = activeModal != null ||
            (screen == ScreenMode.PLAYING && (paused || lastChance != null || deathSummary != null))
        if (banner != null && modalOrOverlayOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(40f)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                    .border(2.5.dp, GoldTrim, RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = banner!!,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = WarmWhite,
                    textAlign = TextAlign.Center
                )
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(tween(400))
        ) {
            SplashOverlay(
                onFinished = { showSplash = false }
            )
        }
    }
    }
}
