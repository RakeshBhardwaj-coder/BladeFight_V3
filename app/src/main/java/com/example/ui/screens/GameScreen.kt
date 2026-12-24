package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.LocalSimulation
import com.example.engine.SimEvents
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.canvas.ArenaCanvas
import com.example.ui.components.InGameControlTutorialOverlay
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.hypot

@Composable
fun GameScreen(
    simulation: LocalSimulation,
    atlas: SpriteAtlasManager,
    profile: PlayerProfile,
    hud: HudSnapshot,
    paused: Boolean,
    killFeed: List<KillFeedEntry>,
    killConfirm: KillConfirmBanner?,
    killerSpotlight: KillerSpotlight?,
    deathSummary: MatchSummary?,
    respawnCountdown: Int?,
    lastChance: LastChanceSnapshot? = null,
    reviveProgress: Float = 1f,
    banner: String?,
    onStepEvents: (SimEvents) -> Unit,
    onHudFrame: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    onWatchAdCoins: () -> Unit,
    onUpdatePlayerName: (String) -> Unit,
    onShareGame: () -> Unit,
    onLeaveArena: () -> Unit,
    onInstantRespawn: () -> Unit,
    onReviveAd: () -> Unit = {},
    onSkipRevive: () -> Unit = {},
    onActivatePowerUp: (String) -> Unit = {},
    onPlayAgain: () -> Unit,
    onSkipTutorial: () -> Unit = {}
) {
    val isMuted = !profile.settings.musicEnabled && !profile.settings.sfxEnabled
    val nextAdCoins = ProgressionSystem.nextRewardedCoinAmount(profile.rewardedWatchCount)

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ArenaBg)) {
        val isShort = maxHeight < 380.dp

        val hudSettings = profile.settings
        val baseRadar = if (isShort) 66f else 76f
        val scaledRadarDp = (baseRadar * hudSettings.minimapScale.coerceIn(1.0f, 1.5f)).dp
        val radarAlign = if (hudSettings.minimapOnLeft) Alignment.TopStart else Alignment.TopEnd
        val boardAlign = if (hudSettings.minimapOnLeft) Alignment.TopEnd else Alignment.TopStart

        // 1. Interactive 60 FPS Arena Canvas + Left (1-tap Speed / 2-tap Drift) + Right (Orange Joystick)
        ArenaCanvas(
            simulation = simulation,
            atlas = atlas,
            localCustomFace = profile.customFace,
            isDemo = false,
            paused = paused || lastChance != null,
            reducedParticles = hudSettings.reducedParticles,
            tileId = profile.selectedTileId,
            coinStyleId = profile.selectedCoinStyleId,
            propId = profile.selectedPropId,
            fixedJoystick = hudSettings.fixedJoystick,
            onStepEvents = onStepEvents,
            onHudFrame = onHudFrame
        )

        // Optional arena edge vignette / lighting overlay
        if (hudSettings.arenaOverlayEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0x55030916))
                        )
                    )
            )
        }

        // 2. Main Game Screen HUD Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (hudSettings.hudInterfaceEnabled) {
                // 1. Frameless Leaderboard (flips side with Mini-map position)
                FramelessArenaLeaderboard(
                    totalInArena = hud.totalInArena,
                    leaders = hud.topLeaders,
                    localRank = hud.rank,
                    localName = hud.playerName,
                    localValue = if (hud.score > 0) hud.score else hud.swordCount,
                    modifier = Modifier.align(boardAlign)
                )

                // 2. TOP-CENTER: Quest Box & Active Radial Buff Timers + Clean Kill Banner
                Column(
                    modifier = Modifier.align(Alignment.TopCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestAndBuffsHeader(
                        progress = hud.coins + hud.bankedCoins,
                        kills = hud.kills,
                        boostMagnetLeft = hud.boostMagnetLeft,
                        boostSpeedLeft = hud.boostSpeedLeft,
                        boostZoomLeft = hud.boostZoomLeft,
                        boostShieldLeft = hud.boostShieldLeft,
                        boostMaxDuration = hud.boostMaxDuration,
                        shieldMaxDuration = hud.shieldMaxDuration
                    )

                    if (killConfirm != null && deathSummary == null && lastChance == null) {
                        val accent = when (killConfirm.tier) {
                            "legendary", "king" -> GoldPrimary
                            "epic" -> VioletAccent
                            "rare" -> TealAccent
                            else -> EmeraldTop
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(WellBg.copy(alpha = 0.94f), PanelBgMid.copy(alpha = 0.92f), WellBg.copy(alpha = 0.94f))))
                                .border(2.dp, accent, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = killConfirm.title,
                                fontFamily = AlfaSlabOneFontFamily,
                                fontSize = 13.sp,
                                color = accent,
                                maxLines = 1
                            )
                            if (killConfirm.rewardCoins > 0) {
                                Text(
                                    text = "+${killConfirm.rewardCoins}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = GoldPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 3. Dark rectangular Coin Counter pill + Square Radar Mini-Map (resizable & swappable)
                TopRightCoinAndSquareRadar(
                    totalCoins = profile.coins + hud.coins + hud.bankedCoins,
                    hud = hud,
                    radarSize = scaledRadarDp,
                    alignStart = hudSettings.minimapOnLeft,
                    onPauseClick = onTogglePause,
                    modifier = Modifier.align(radarAlign)
                )

                // 4. BOTTOM-CENTER: 4 Circular Power-Up Dock Buttons when alive, or Killer Taunt Spotlight during 3s death watch
                if (hud.alive) {
                    BottomPowerUpDock(
                        chargesMagnet = hud.chargesMagnet,
                        chargesSpeed = hud.chargesSpeed,
                        chargesZoom = hud.chargesZoom,
                        chargesShield = hud.chargesShield,
                        magnetActive = hud.boostMagnetLeft > 0f,
                        speedActive = hud.boostSpeedLeft > 0f,
                        zoomActive = hud.boostZoomLeft > 0f,
                        shieldActive = hud.boostShieldLeft > 0f,
                        onActivate = onActivatePowerUp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                    )
                } else if (killerSpotlight != null && lastChance == null && deathSummary == null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                            .widthIn(max = 520.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xF0250B16),
                                        PanelBgMid.copy(alpha = 0.96f),
                                        Color(0xF0250B16)
                                    )
                                )
                            )
                            .border(2.2.dp, GoldPrimary, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "💀",
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${killerSpotlight.killerName}:",
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 14.sp,
                            color = RoseDanger,
                            maxLines = 1
                        )
                        Text(
                            text = "\"${killerSpotlight.deathMessage}\"",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = 14.sp,
                            color = GoldPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom-left finite Nitro gauge when boosting or recharging
                if (hud.alive && (hud.boosting || hud.boostExhausted || hud.boostEnergy < 100) && banner == null) {
                    NitroFuelBadge(
                        boostEnergy = hud.boostEnergy,
                        boosting = hud.boosting,
                        exhausted = hud.boostExhausted,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 4.dp, bottom = 4.dp)
                    )
                }

            }

            // Subtle compact toast banner (if triggered)
            if (banner != null && lastChance == null && deathSummary == null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(PanelBgTop.copy(alpha = 0.94f), PanelBgBottom.copy(alpha = 0.96f))))
                        .border(2.dp, GoldTrim, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = banner,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = WarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }

        // First-time in-match interactive hand tutorial
        val showInGameTutorial = !profile.tutorialCompleted &&
            profile.tutorialStep == PlayerProfile.TUTORIAL_PLAY_FIRST_MATCH &&
            !paused &&
            lastChance == null &&
            deathSummary == null
        var battleGuideStage by remember(profile.tutorialCompleted, profile.tutorialStep) {
            mutableIntStateOf(0)
        }
        LaunchedEffect(showInGameTutorial, battleGuideStage) {
            if (!showInGameTutorial) return@LaunchedEffect
            when (battleGuideStage) {
                0 -> {
                    var movedMs = 0
                    while (true) {
                        delay(100)
                        if (hypot(simulation.inputDirX, simulation.inputDirY) > 0.25f) {
                            movedMs += 100
                            if (movedMs >= 450) {
                                battleGuideStage = 1
                                break
                            }
                        }
                    }
                }
                3 -> {
                    delay(3200)
                    battleGuideStage = 4
                }
            }
        }
        LaunchedEffect(showInGameTutorial, battleGuideStage, hud.boosting) {
            if (showInGameTutorial && battleGuideStage == 1 && hud.boosting) {
                delay(400)
                battleGuideStage = 2
            }
        }
        LaunchedEffect(showInGameTutorial, battleGuideStage, hud.isDashing) {
            if (showInGameTutorial && battleGuideStage == 2 && hud.isDashing) {
                delay(450)
                battleGuideStage = 3
            }
        }
        if (showInGameTutorial && battleGuideStage <= 3) {
            InGameControlTutorialOverlay(
                stage = battleGuideStage,
                onSkip = onSkipTutorial
            )
        }

        if (paused) {
            PauseArenaModal(
                hud = hud,
                playerName = profile.username,
                muted = isMuted,
                nextAdCoins = nextAdCoins,
                onUpdateName = onUpdatePlayerName,
                onResume = onTogglePause,
                onWatchAdCoins = onWatchAdCoins,
                onToggleMute = onToggleMute,
                onOpenSettings = onOpenSettings,
                onLeave = onLeaveArena
            )
        }

        // First Death: "Last chance" revive screen with 5..1 radial timer
        if (lastChance != null && deathSummary == null) {
            LastChanceModal(
                snapshot = lastChance,
                countdownSec = respawnCountdown ?: 5,
                countdownProgress = reviveProgress,
                playerCoins = profile.coins,
                onReviveCoins = onInstantRespawn,
                onReviveAd = onReviveAd,
                onSkip = onSkipRevive
            )
        }

        // Final Death: "Result" screen with glowing trophy & boosted restart
        if (deathSummary != null) {
            ResultOutcomeModal(
                summary = deathSummary,
                onShare = onShareGame,
                onBoostedRestart = onPlayAgain,
                onLeave = onLeaveArena
            )
        }
    }
}
