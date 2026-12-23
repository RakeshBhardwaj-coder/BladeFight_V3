package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LoadingCountdownState
import com.example.R
import com.example.engine.LocalSimulation
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.canvas.ArenaCanvas
import com.example.ui.components.tutorialTarget
import com.example.ui.theme.*

@Composable
fun MainMenuScreen(
    profile: PlayerProfile,
    demoSimulation: LocalSimulation,
    atlas: SpriteAtlasManager,
    loadingState: LoadingCountdownState,
    banner: String?,
    btConnectedPeer: String?,
    onPlaySolo: () -> Unit,
    onOpenModal: (ActiveModal, String) -> Unit,
    onUpdateName: (String) -> Unit,
    onShareGame: () -> Unit,
    onAddCoins: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val focusManager = LocalFocusManager.current
    var nameDraft by remember(profile.username) { mutableStateOf(profile.username) }
    val levelState = remember(profile.xp) { ProgressionSystem.computeLevelState(profile.xp) }
    val dailyReady = remember(profile.dailyStreakDay, profile.lastDailyClaimEpochDay) {
        ProgressionSystem.getDailyStreakStatus(profile).canClaimToday
    }

    val faceBitmap = remember(profile.customFace) {
        atlas.getCustomFaceBitmap(profile.customFace, 180).asImageBitmap()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ArenaBg)) {
        val isShort = maxHeight < 410.dp
        val isCompactWidth = maxWidth < 680.dp

        // 1. Live Demo Battle Arena fully visible in background
        ArenaCanvas(
            simulation = demoSimulation,
            atlas = atlas,
            localCustomFace = profile.customFace,
            isDemo = true,
            paused = loadingState.active,
            reducedParticles = profile.settings.reducedParticles,
            tileId = profile.selectedTileId,
            coinStyleId = profile.selectedCoinStyleId,
            propId = profile.selectedPropId
        )

        // Subtle edge-only vignette scrim so live arena pops behind UI
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x52050811),
                            Color(0x14050811),
                            Color(0x14050811),
                            Color(0x6E050811)
                        )
                    )
                )
        )

        // 2. Landscape Main Menu Layout:
        //    Top-Left: Login + Daily Gift  |  Top-Center: BLADE FIGHT.io Logo  |  Top-Right: Shop + Coins
        //    Center Middle: Unobstructed live arena demo
        //    Bottom-Left: Leaderboard  |  Bottom-Center: (Name + PLAY) above (Workshop | Local | Online)  |  Bottom-Right: Share & Settings
        val logoHeight = when {
            isCompactWidth && isShort -> 78.dp
            isShort -> 94.dp
            isCompactWidth -> 90.dp
            else -> 112.dp
        }
        val logoMaxWidth = if (isCompactWidth) 186.dp else 256.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // TOP-LEFT: Login & Daily Gift
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LoginProfileBadge(
                    isLoggedIn = profile.isLoggedIn,
                    username = profile.username,
                    level = profile.accountLevel,
                    progressPct = levelState.progressPct,
                    faceBitmap = faceBitmap,
                    onClick = { onOpenModal(ActiveModal.ACCOUNT, "create") }
                )
                Box(modifier = Modifier.tutorialTarget("daily_rewards_button")) {
                    val giftClickSfx = LocalClickSound.current
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (isShort) 48.dp else 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                            .border(2.2.dp, if (dailyReady) GoldTrim else ComicInk, RoundedCornerShape(14.dp))
                            .clickable {
                                giftClickSfx()
                                onOpenModal(ActiveModal.DAILY_REWARDS, "create")
                            }
                            .padding(6.dp)
                            .testTag("daily_rewards_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_ui_gift),
                            contentDescription = strings.dailyRewards,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (dailyReady) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(RoseDanger)
                                .border(1.5.dp, WarmWhite, CircleShape)
                        )
                    }
                }
            }

            // TOP-CENTER: BLADE FIGHT.io Energy Clash Logo
            Image(
                painter = painterResource(id = R.drawable.bladefight_logo),
                contentDescription = "BladeFight.io",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .height(logoHeight)
                    .widthIn(max = logoMaxWidth)
            )

            // TOP-RIGHT: Coins
            CoinTreasuryBadge(
                coins = profile.coins,
                onClick = onAddCoins,
                modifier = Modifier.align(Alignment.TopEnd)
            )

            // BOTTOM-LEFT: Leaderboard
            val lbClickSfx = LocalClickSound.current
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .minimumInteractiveComponentSize()
                    .size(if (isShort) 50.dp else 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                    .border(2.2.dp, GoldTrim.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .clickable {
                        lbClickSfx()
                        onOpenModal(ActiveModal.LEADERBOARD, "create")
                    }
                    .padding(6.dp)
                    .testTag("leaderboard_button"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_ui_leaderboard),
                    contentDescription = strings.leaderboard,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // BOTTOM-CENTER: (Name Input + PLAY) above (Workshop | Local | Online)
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 8.dp)
            ) {
                // Upper row: Player Name + Play button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerNameField(
                        nameDraft = nameDraft,
                        height = 48.dp,
                        modifier = Modifier.width(if (isCompactWidth) 150.dp else 188.dp),
                        onNameChange = { clipped ->
                            nameDraft = clipped
                            if (clipped.trim().isNotEmpty()) onUpdateName(clipped)
                        },
                        onSubmit = {
                            focusManager.clearFocus()
                            onPlaySolo()
                        }
                    )

                    val playClickSfx = LocalClickSound.current
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .width(if (isShort) 128.dp else 150.dp)
                            .height(if (isShort) 54.dp else 62.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                playClickSfx()
                                focusManager.clearFocus()
                                onPlaySolo()
                            }
                            .tutorialTarget("play_button")
                            .testTag("play_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.btn_ui_play),
                            contentDescription = strings.play,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Bottom row: Workshop (slate-blue + gold trim + cohesive generated icon), Local, Online
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArcadeButton(
                        onClick = {
                            onOpenModal(ActiveModal.WORKSHOP, "create")
                        },
                        topColor = PanelBgTop,
                        bottomColor = PanelBgBottom,
                        borderColor = GoldTrim,
                        horizontalPadding = 12.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .tutorialTarget("open_face_customizer")
                            .tutorialTarget("open_armory_modal")
                            .testTag("open_workshop_button")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ui_workshop),
                            contentDescription = strings.workshop,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.workshop,
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = if (isShort) 13.sp else 14.sp,
                            color = GoldPrimary,
                            maxLines = 1
                        )
                    }
                    CompactModePill(
                        icon = if (btConnectedPeer != null) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                        label = btConnectedPeer ?: strings.localMode,
                        topColor = if (btConnectedPeer != null) EmeraldTop else TealAccent,
                        bottomColor = if (btConnectedPeer != null) EmeraldBottom else TealDeep,
                        tint = if (btConnectedPeer != null) EmeraldDarkText else WarmWhite,
                        borderColor = ComicInk,
                        tag = "bluetooth_room_button",
                        onClick = { onOpenModal(ActiveModal.ROOM, "bluetooth") }
                    )
                    CompactModePill(
                        icon = Icons.Rounded.Public,
                        label = strings.onlineMode,
                        topColor = CardBgHover,
                        bottomColor = CardBgBottom,
                        tint = TealAccent,
                        borderColor = BevelRimHighlight,
                        tag = "online_play_button",
                        onClick = { onOpenModal(ActiveModal.ROOM, "online") }
                    )
                }
            }

            // BOTTOM-RIGHT: Share & Settings
            val rightClickSfx = LocalClickSound.current
            Row(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (isShort) 50.dp else 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                        .border(2.2.dp, BevelRimHighlight.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                        .clickable {
                            rightClickSfx()
                            onShareGame()
                        }
                        .padding(6.dp)
                        .testTag("share_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ui_share),
                        contentDescription = strings.share,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (isShort) 50.dp else 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                        .border(2.2.dp, GoldTrim.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                        .clickable {
                            rightClickSfx()
                            onOpenModal(ActiveModal.SETTINGS, "create")
                        }
                        .padding(6.dp)
                        .testTag("settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ui_settings),
                        contentDescription = strings.settings,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Toast Banner Overlay (placed just below the top-center logo)
        if (banner != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = logoHeight + 14.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                    .border(2.5.dp, GoldTrim, RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = banner,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = WarmWhite,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 3. Animated 3-2-1-GO Match Launch Overlay
        if (loadingState.active) {
            MatchLoadingOverlay(loadingState = loadingState)
        }
    }
}

@Composable
private fun LoginProfileBadge(
    isLoggedIn: Boolean,
    username: String,
    level: Int,
    progressPct: Int,
    faceBitmap: androidx.compose.ui.graphics.ImageBitmap,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onClick()
        },
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        border = BorderStroke(2.2.dp, if (isLoggedIn) TealAccent else GoldTrim.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .tutorialTarget("profile_level_button")
            .testTag("profile_level_button")
    ) {
        Row(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isLoggedIn) {
                    Image(
                        bitmap = faceBitmap,
                        contentDescription = username,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(2.dp, TealAccent, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ui_profile),
                        contentDescription = strings.login,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(modifier = Modifier.widthIn(min = 56.dp, max = 108.dp)) {
                Text(
                    text = if (isLoggedIn) username else strings.login,
                    fontFamily = OswaldFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isLoggedIn) WarmWhite else GoldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Lv.$level",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 10.sp,
                        color = TealAccent,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(WellBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((progressPct / 100f).coerceIn(0.10f, 1f))
                                .background(Brush.horizontalGradient(listOf(TealAccent, GoldPrimary)))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactModePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    topColor: Color,
    bottomColor: Color,
    tint: Color,
    borderColor: Color = ComicInk,
    tag: String,
    onClick: () -> Unit
) {
    ArcadeButton(
        onClick = onClick,
        topColor = topColor,
        bottomColor = bottomColor,
        borderColor = borderColor,
        horizontalPadding = 10.dp,
        tag = tag,
        modifier = Modifier.height(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = WarmWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayerNameField(
    nameDraft: String,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onNameChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val strings = LocalAppStrings.current
    CartoonWell(
        borderColor = GoldTrim.copy(alpha = 0.78f),
        modifier = modifier.height(height)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = GoldPrimary,
                modifier = Modifier.size(18.dp)
            )
            BasicTextField(
                value = nameDraft,
                onValueChange = { onNameChange(it.take(16)) },
                singleLine = true,
                cursorBrush = SolidColor(GoldPrimary),
                textStyle = TextStyle(
                    fontFamily = OswaldFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = WarmWhite,
                    textAlign = TextAlign.Start
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_name_input"),
                decorationBox = { inner ->
                    if (nameDraft.isEmpty()) {
                        Text(
                            text = strings.playerName,
                            fontFamily = OswaldFontFamily,
                            color = SubtleSlate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1
                        )
                    }
                    inner()
                }
            )
        }
    }
}
