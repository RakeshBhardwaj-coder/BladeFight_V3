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
    onShareGame: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var nameDraft by remember(profile.username) { mutableStateOf(profile.username) }
    val levelState = remember(profile.xp) { ProgressionSystem.computeLevelState(profile.xp) }
    val dailyReady = remember(profile.dailyStreakDay, profile.lastDailyClaimEpochDay) {
        ProgressionSystem.getDailyStreakStatus(profile).canClaimToday
    }

    val currentSkin = GameCatalog.SWORD_SKINS.find { it.id == profile.selectedSkin }
        ?: GameCatalog.SWORD_SKINS.first()

    val faceBitmap = remember(profile.customFace) {
        atlas.getCustomFaceBitmap(profile.customFace, 180).asImageBitmap()
    }
    val swordBitmap = remember(currentSkin.id) {
        atlas.getSwordBitmap(currentSkin.id).asImageBitmap()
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
                            Color(0x4D090D16),
                            Color(0x18090D16),
                            Color(0x18090D16),
                            Color(0x66090D16)
                        )
                    )
                )
        )

        // 2. Landscape Main Menu Layout:
        //    Top-Left: Login + Daily Gift  |  Top-Right: Coins
        //    Center Middle: Logo + PLAY! button (+ compact name & mode pills)
        //    Bottom-Left: Leaderboard  |  Bottom-Middle: Workshop (Face & Swords)  |  Bottom-Right: Share & Settings
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // TOP ROW: Login (Left) & Coins (Right)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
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
                                .clickable {
                                    giftClickSfx()
                                    onOpenModal(ActiveModal.DAILY_REWARDS, "create")
                                }
                                .testTag("daily_rewards_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = com.example.R.drawable.ic_ui_gift),
                                contentDescription = "Daily Rewards",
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val shopClickSfx = LocalClickSound.current
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(if (isShort) 42.dp else 46.dp)
                            .width(if (isShort) 92.dp else 102.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                shopClickSfx()
                                onOpenModal(ActiveModal.SHOP, "create")
                            }
                            .testTag("shop_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.btn_ui_shop),
                            contentDescription = "Shop",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    CoinTreasuryBadge(
                        coins = profile.coins,
                        onClick = { onOpenModal(ActiveModal.SHOP, "create") }
                    )
                }
            }

            // CENTER MIDDLE: Title + Prominent PLAY! Button + Compact Name Pill
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (isShort) 42.dp else 54.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 8.dp)
            ) {
                BladeFightLogo(
                    fontSize = if (isShort) 27.sp else 33.sp
                )

                val playClickSfx = LocalClickSound.current
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(if (isShort) 186.dp else 218.dp)
                        .height(if (isShort) 86.dp else 100.dp)
                        .clip(RoundedCornerShape(22.dp))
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
                        painter = painterResource(id = com.example.R.drawable.btn_ui_play),
                        contentDescription = "Play",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerNameField(
                        nameDraft = nameDraft,
                        height = 48.dp,
                        modifier = Modifier.width(if (isCompactWidth) 156.dp else 184.dp),
                        onNameChange = { clipped ->
                            nameDraft = clipped
                            if (clipped.trim().isNotEmpty()) onUpdateName(clipped)
                        },
                        onSubmit = {
                            focusManager.clearFocus()
                            onPlaySolo()
                        }
                    )
                    CompactModePill(
                        icon = if (btConnectedPeer != null) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                        label = btConnectedPeer ?: "Local",
                        topColor = if (btConnectedPeer != null) EmeraldTop else SkyTop,
                        bottomColor = if (btConnectedPeer != null) EmeraldBottom else SkyBottom,
                        tint = if (btConnectedPeer != null) EmeraldDarkText else WarmWhite,
                        tag = "bluetooth_room_button",
                        onClick = { onOpenModal(ActiveModal.ROOM, "bluetooth") }
                    )
                    CompactModePill(
                        icon = Icons.Rounded.Public,
                        label = "Online",
                        topColor = CardBgHover,
                        bottomColor = CardBg,
                        tint = EmeraldTop,
                        tag = "online_play_button",
                        onClick = { onOpenModal(ActiveModal.ROOM, "online") }
                    )
                }
            }

            // BOTTOM BAR: Leaderboard (Left) | Workshop: Face & Swords (Middle) | Share & Settings (Right)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Bottom-Left: Leaderboard
                val lbClickSfx = LocalClickSound.current
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            lbClickSfx()
                            onOpenModal(ActiveModal.LEADERBOARD, "create")
                        }
                        .testTag("leaderboard_button")
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.ic_ui_leaderboard),
                        contentDescription = "Leaderboard",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(if (isShort) 50.dp else 56.dp)
                    )
                }

                // Bottom-Middle: Workshop (Face & Swords)
                CartoonPanel(
                    modifier = Modifier.testTag("workshop_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "WORKSHOP",
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = GoldPrimary,
                            maxLines = 1
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WorkshopItemButton(
                                label = "Face",
                                tag = "open_face_customizer",
                                thumbSize = if (isShort) 36.dp else 40.dp,
                                onClick = { onOpenModal(ActiveModal.FACE, "create") }
                            ) {
                                Image(
                                    bitmap = faceBitmap,
                                    contentDescription = "Face Workshop",
                                    modifier = Modifier.size(if (isShort) 32.dp else 36.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            WorkshopItemButton(
                                label = "Swords",
                                tag = "open_armory_modal",
                                thumbSize = if (isShort) 36.dp else 40.dp,
                                onClick = { onOpenModal(ActiveModal.ARMORY, "create") }
                            ) {
                                Image(
                                    bitmap = swordBitmap,
                                    contentDescription = currentSkin.name,
                                    modifier = Modifier.size(if (isShort) 30.dp else 34.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            WorkshopItemButton(
                                label = "Decor",
                                tag = "open_workshop_decor",
                                thumbSize = if (isShort) 36.dp else 40.dp,
                                onClick = { onOpenModal(ActiveModal.WORKSHOP, "create") }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = "Arena Decor Workshop",
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(if (isShort) 22.dp else 25.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom-Right: Share & Settings
                val rightClickSfx = LocalClickSound.current
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (isShort) 50.dp else 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                rightClickSfx()
                                onShareGame()
                            }
                            .testTag("share_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.ic_ui_share),
                            contentDescription = "Share",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (isShort) 50.dp else 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                rightClickSfx()
                                onOpenModal(ActiveModal.SETTINGS, "create")
                            }
                            .testTag("settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.ic_ui_settings),
                            contentDescription = "Settings",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Toast Banner Overlay
        if (banner != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 62.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E3B35))
                    .border(2.5.dp, EmeraldTop, RoundedCornerShape(16.dp))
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        border = BorderStroke(2.5.dp, if (isLoggedIn) EmeraldTop else ComicInk),
        shadowElevation = 5.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .tutorialTarget("profile_level_button")
            .testTag("profile_level_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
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
                            .border(2.dp, EmeraldTop, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.ic_ui_profile),
                        contentDescription = "Login",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(modifier = Modifier.widthIn(min = 56.dp, max = 108.dp)) {
                Text(
                    text = if (isLoggedIn) username else "Login",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isLoggedIn) WarmWhite else GoldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Lv.$level",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 10.sp,
                        color = EmeraldTop,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(ComicInk)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((progressPct / 100f).coerceIn(0.10f, 1f))
                                .background(Brush.horizontalGradient(listOf(EmeraldTop, GoldPrimary)))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkshopItemButton(
    label: String,
    tag: String,
    thumbSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    preview: @Composable () -> Unit
) {
    CartoonCard(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .tutorialTarget(tag)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(thumbSize)
                    .clip(RoundedCornerShape(10.dp))
                    .background(WellBg)
                    .border(2.dp, ComicInk, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                preview()
            }
            Text(
                text = label,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = WarmWhite,
                maxLines = 1
            )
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
    tag: String,
    onClick: () -> Unit
) {
    ArcadeButton(
        onClick = onClick,
        topColor = topColor,
        bottomColor = bottomColor,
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
            color = tint,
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
    CartoonWell(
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
                    fontFamily = GeoFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.sp,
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
                            text = "Player Name",
                            fontFamily = GeoFontFamily,
                            color = SubtleSlate,
                            fontWeight = FontWeight.Normal,
                            fontSize = 17.sp,
                            maxLines = 1
                        )
                    }
                    inner()
                }
            )
        }
    }
}
