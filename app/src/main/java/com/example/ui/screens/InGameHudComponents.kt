package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.GameOverBannerAd
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.max

@Composable
fun ArenaMinimapCard(
    hud: HudSnapshot,
    isShrinking: Boolean,
    mapSize: Dp = 76.dp,
    onClick: (() -> Unit)? = null
) {
    val arenaR = max(400f, hud.arenaRadius)
    val minimap = hud.minimap

    CartoonCard(
        shape = RoundedCornerShape(14.dp),
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(if (onClick != null) "hud_pause_button" else "hud_minimap_card")
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier.size(mapSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val mapR = size.minDimension * 0.44f

                    fun toMap(v: Float): Float = (v.coerceIn(-arenaR, arenaR) / arenaR) * mapR

                    drawCircle(color = Color(0xFF0B111E), radius = size.minDimension * 0.48f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFF142238), radius = mapR, center = Offset(cx, cy))
                    drawLine(Color(0x2894A3B8), Offset(cx, cy - mapR), Offset(cx, cy + mapR), strokeWidth = 1f)
                    drawLine(Color(0x2894A3B8), Offset(cx - mapR, cy), Offset(cx + mapR, cy), strokeWidth = 1f)
                    drawCircle(
                        color = if (isShrinking) GoldAmber.copy(alpha = 0.65f) else Color(0x5594A3B8),
                        radius = mapR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2f)
                    )
                    drawCircle(
                        color = Color(0x2894A3B8),
                        radius = mapR * 0.5f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2f)
                    )

                    for (d in minimap.dots) {
                        val dist = kotlin.math.hypot(d.x.toDouble(), d.y.toDouble()).toFloat()
                        val scale = if (dist > arenaR && dist > 0.01f) mapR / dist else mapR / arenaR
                        val dx = cx + d.x * scale
                        val dy = cy + d.y * scale
                        val isOnlineOrFriend = d.kind == "friend" || d.isRemotePeer
                        val dotColor = when {
                            d.isRemotePeer -> EmeraldTop
                            isOnlineOrFriend -> Color(0xFF22C55E)
                            d.kind == "danger" -> Color(0xFFEF4444)
                            else -> Color(0xFFFACC15)
                        }
                        if (isOnlineOrFriend) {
                            drawCircle(color = dotColor.copy(alpha = 0.42f), radius = 5.2.dp.toPx(), center = Offset(dx, dy))
                            drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = Offset(dx, dy))
                            drawCircle(color = dotColor, radius = 2.4.dp.toPx(), center = Offset(dx, dy))
                        } else {
                            val dotR = (if (d.isKing) 3.0.dp else 2.2.dp).toPx()
                            drawCircle(color = dotColor, radius = dotR, center = Offset(dx, dy))
                        }
                    }

                    if (minimap.localAlive) {
                        drawCircle(color = SkyTop.copy(alpha = 0.4f), radius = 4.8.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = Offset(cx, cy))
                    }
                }

                // Compact Pause indicator tucked cleanly inside the minimap
                if (onClick != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(1.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xD80B111E))
                            .border(1.2.dp, Color(0x99FFFFFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause",
                            tint = WarmWhite,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    Text("${hud.enemyCount}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = MutedSlate)
                }
                if (hud.friendCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF22C55E)))
                        Text("${hud.friendCount}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = Color(0xFF4ADE80))
                    }
                }
            }
        }
    }
}

@Composable
fun PauseArenaModal(
    hud: HudSnapshot,
    playerName: String,
    muted: Boolean,
    nextAdCoins: Int,
    onUpdateName: (String) -> Unit,
    onResume: () -> Unit,
    onWatchAdCoins: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    onLeave: () -> Unit
) {
    var draftName by remember(playerName) { mutableStateOf(playerName) }
    var savedMsg by remember { mutableStateOf(false) }

    val clickSfx = LocalClickSound.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ModalBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 520.dp
        val showRoomCard = !hud.roomCode.isNullOrBlank() || hud.onlinePlayers.any { it.isRemotePeer }

        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isWide) 680.dp else 420.dp)
                .heightIn(max = maxHeight - 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioDisplayTitle(text = "Paused", fontSize = 24.sp, color = GoldPrimary)
                        PauseStatsPillsRow(hud = hud)
                    }

                    if (showRoomCard) {
                        PauseRoomCodeAndPlayersCard(hud = hud)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left column: Player Name + Mute / Settings
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PauseNameEditorCard(
                                draftName = draftName,
                                savedMsg = savedMsg,
                                onNameChange = { draftName = it; savedMsg = false },
                                onSave = {
                                    if (draftName.trim().isNotEmpty()) {
                                        onUpdateName(draftName)
                                        savedMsg = true
                                    }
                                }
                            )
                            PauseMuteSettingsRow(
                                muted = muted,
                                onToggleMute = onToggleMute,
                                onOpenSettings = onOpenSettings
                            )
                        }

                        // Right column: Resume + Watch Ad + Leave Arena
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PauseResumeAndAdRow(
                                nextAdCoins = nextAdCoins,
                                onResume = {
                                    clickSfx()
                                    onResume()
                                },
                                onWatchAdCoins = onWatchAdCoins
                            )
                            ArcadeButton(
                                onClick = onLeave,
                                topColor = CrimsonTop,
                                bottomColor = CrimsonBottom,
                                tag = "leave_arena_button",
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = WarmWhite, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Leave Arena", fontFamily = PoetsenOneFontFamily, fontSize = 15.sp, color = WarmWhite, maxLines = 1)
                            }
                        }
                    }
                } else {
                    StudioDisplayTitle(text = "Paused", fontSize = 24.sp, color = GoldPrimary)
                    PauseStatsPillsRow(hud = hud)
                    if (showRoomCard) {
                        PauseRoomCodeAndPlayersCard(hud = hud)
                    }
                    PauseResumeAndAdRow(
                        nextAdCoins = nextAdCoins,
                        onResume = {
                            clickSfx()
                            onResume()
                        },
                        onWatchAdCoins = onWatchAdCoins
                    )
                    PauseNameEditorCard(
                        draftName = draftName,
                        savedMsg = savedMsg,
                        onNameChange = { draftName = it; savedMsg = false },
                        onSave = {
                            if (draftName.trim().isNotEmpty()) {
                                onUpdateName(draftName)
                                savedMsg = true
                            }
                        }
                    )
                    PauseMuteSettingsRow(
                        muted = muted,
                        onToggleMute = onToggleMute,
                        onOpenSettings = onOpenSettings
                    )
                    ArcadeButton(
                        onClick = onLeave,
                        topColor = CrimsonTop,
                        bottomColor = CrimsonBottom,
                        tag = "leave_arena_button",
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = WarmWhite, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Leave Arena", fontFamily = PoetsenOneFontFamily, fontSize = 15.sp, color = WarmWhite, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseRoomCodeAndPlayersCard(hud: HudSnapshot) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val clickSfx = LocalClickSound.current
    var copied by remember { mutableStateOf(false) }

    val isBt = hud.roomCode == "BT-DUO"
    val isLive = hud.roomJoinedCount >= 2 || hud.onlinePlayers.any { it.isRemotePeer }
    val statusColor = if (isLive) EmeraldTop else TealAccent

    CartoonCard(
        bgColor = CardBg,
        bgColorBottom = CardBgBottom,
        borderColor = statusColor.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pause_room_details_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isBt) {
                    val btMode = if (hud.btCoopAllies) "Co-op Allies" else "PvP Duel"
                    val btBots = if (hud.friendsOnly) "No Bots" else "With Bots"
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BLUETOOTH · $btMode",
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 11.sp,
                            color = EmeraldTop,
                            maxLines = 1
                        )
                        Text(
                            text = "${hud.btPeerName ?: "Waiting for peer..."} · $btBots",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = WarmWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "ROOM CODE · ${hud.roomJoinedCount}/${hud.roomMaxPlayers} ${if (isLive) "Live" else "Waiting"}",
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 10.sp,
                            color = statusColor,
                            maxLines = 1
                        )
                        Text(
                            text = hud.roomCode.orEmpty(),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            letterSpacing = 1.5.sp,
                            color = GoldPrimary,
                            maxLines = 1,
                            modifier = Modifier.testTag("pause_room_code_text")
                        )
                    }
                    if (!hud.roomCode.isNullOrBlank()) {
                        ArcadeButton(
                            onClick = {
                                clickSfx()
                                clipboard.setText(AnnotatedString(hud.roomCode))
                                copied = true
                            },
                            topColor = if (copied) EmeraldTop else TealAccent,
                            bottomColor = if (copied) EmeraldBottom else TealDeep,
                            horizontalPadding = 12.dp,
                            tag = "pause_copy_room_code_button",
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Room Code",
                                tint = if (copied) EmeraldDarkText else WarmWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (copied) "Copied" else "Copy",
                                fontFamily = PoetsenOneFontFamily,
                                fontSize = 13.sp,
                                color = if (copied) EmeraldDarkText else WarmWhite,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (hud.onlinePlayers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "PLAYERS IN ARENA (${hud.onlinePlayers.size})",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        color = MutedSlate
                    )
                    hud.onlinePlayers.forEach { pl ->
                        val accent = when {
                            pl.isLocal -> GoldPrimary
                            pl.alive -> EmeraldTop
                            else -> RoseDanger
                        }
                        val hpFrac = (pl.hp.toFloat() / pl.maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(WellBg.copy(alpha = 0.82f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Text(
                                        text = if (pl.isLocal) "${pl.name} (YOU)" else pl.name,
                                        fontFamily = DmSansFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = WarmWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val roleTag = when {
                                        !pl.alive -> "KO"
                                        pl.isHost -> "HOST"
                                        pl.isRemotePeer -> "LIVE"
                                        else -> null
                                    }
                                    if (roleTag != null) {
                                        Text(
                                            text = roleTag,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 8.sp,
                                            color = if (!pl.alive) WarmWhite else Color(0xFF06251F),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (!pl.alive) RoseDanger else accent)
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("⚔${pl.swords}")
                                        append(" · ${pl.kills}K")
                                        append(" · %,d".format(pl.score))
                                        if (pl.isRemotePeer) append(" · ${pl.distance}m")
                                    },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    color = accent,
                                    maxLines = 1
                                )
                            }
                            if (pl.isRemotePeer && pl.maxHp > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Lv.${pl.level} · HP ${pl.hp}/${pl.maxHp}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.5.sp,
                                        color = MutedSlate,
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(CardBgBottom)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(hpFrac.coerceAtLeast(0.02f))
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (hpFrac > 0.4f) EmeraldTop else RoseDanger)
                                        )
                                    }
                                    Text(
                                        text = "${pl.coins}c",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.5.sp,
                                        color = GoldPrimary,
                                        maxLines = 1
                                    )
                                }
                                val charName = GameCatalog.CHARACTERS.find { it.id == pl.characterId }?.name
                                val skinName = GameCatalog.SWORD_SKINS.find { it.id == pl.skinId }?.name
                                val assetLine = listOfNotNull(charName, skinName).joinToString(" · ")
                                if (assetLine.isNotBlank()) {
                                    Text(
                                        text = "Gear: $assetLine",
                                        fontFamily = DmSansFontFamily,
                                        fontSize = 9.sp,
                                        color = TealAccent.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseStatsPillsRow(hud: HudSnapshot) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(WellBg)
                .border(1.8.dp, GoldTrim.copy(alpha = 0.78f), RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
            Text(
                text = "Kills: ${hud.kills}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = WarmWhite,
                maxLines = 1
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(WellBg)
                .border(1.8.dp, BevelRimHighlight.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.Colorize, contentDescription = null, tint = TealAccent, modifier = Modifier.size(14.dp))
            Text(
                text = "Swords: ${hud.formattedSwordCount}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = GoldPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PauseResumeAndAdRow(
    nextAdCoins: Int,
    onResume: () -> Unit,
    onWatchAdCoins: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(50.dp)
                .aspectRatio(327f / 152f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onResume)
                .testTag("resume_button"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = com.example.R.drawable.btn_ui_play),
                contentDescription = "Resume Play",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        ArcadeButton(
            onClick = onWatchAdCoins,
            topColor = GoldPrimary,
            bottomColor = GoldAmber,
            horizontalPadding = 14.dp,
            tag = "pause_watch_ad_button",
            modifier = Modifier
                .height(50.dp)
                .weight(1f)
        ) {
            Icon(
                Icons.Rounded.PlayCircle,
                contentDescription = "Watch Ad",
                tint = GoldDarkText,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "+$nextAdCoins",
                fontFamily = AlfaSlabOneFontFamily,
                fontSize = 14.sp,
                color = GoldDarkText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PauseNameEditorCard(
    draftName: String,
    savedMsg: Boolean,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit
) {
    CartoonCard(
        bgColor = CardBg,
        bgColorBottom = CardBgBottom,
        borderColor = BevelRimHighlight.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "PLAYER NAME",
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 10.5.sp,
                    color = TealAccent
                )
                if (savedMsg) {
                    Text(
                        "Saved!",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 10.5.sp,
                        color = EmeraldTop
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CartoonWell(
                    borderColor = GoldTrim.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    BasicTextField(
                        value = draftName,
                        onValueChange = { onNameChange(it.take(16)) },
                        singleLine = true,
                        cursorBrush = SolidColor(GoldPrimary),
                        textStyle = TextStyle(
                            fontFamily = OswaldFontFamily,
                            color = WarmWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        modifier = Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(horizontal = 12.dp)
                    )
                }
                ArcadeButton(
                    onClick = onSave,
                    topColor = TealAccent,
                    bottomColor = TealDeep,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Save", fontFamily = PoetsenOneFontFamily, fontSize = 14.sp, color = WarmWhite)
                }
            }
        }
    }
}

@Composable
private fun PauseMuteSettingsRow(
    muted: Boolean,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ArcadeButton(
            onClick = onToggleMute,
            topColor = CardBgHover,
            bottomColor = CardBgBottom,
            borderColor = BevelRimHighlight,
            tag = "pause_mute_button",
            modifier = Modifier.weight(1f).height(48.dp)
        ) {
            Icon(
                if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = if (muted) RoseDanger else GoldPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(if (muted) "Unmute" else "Mute", fontFamily = PoetsenOneFontFamily, fontSize = 13.5.sp, color = WarmWhite, maxLines = 1)
        }

        ArcadeButton(
            onClick = onOpenSettings,
            topColor = CardBgHover,
            bottomColor = CardBgBottom,
            borderColor = BevelRimHighlight,
            tag = "pause_settings_button",
            modifier = Modifier.weight(1f).height(48.dp)
        ) {
            Icon(
                Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = TealAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text("Settings", fontFamily = PoetsenOneFontFamily, fontSize = 13.5.sp, color = WarmWhite, maxLines = 1)
        }
    }
}

@Composable
fun DeathSummaryModal(
    summary: MatchSummary,
    bestScore: Int,
    onInstantRespawn: () -> Unit,
    onPlayAgain: () -> Unit,
    onShare: () -> Unit,
    onLeave: () -> Unit
) {
    val winner = summary.topPlayers.firstOrNull()
    val rankMeta = remember(summary.score, summary.bossKills) {
        GameCatalog.getRankMeta(summary.score, summary.bossKills)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8090D16))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CartoonPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (summary.victory) "VICTORY CHAMPION!" else "GAME OVER",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 25.sp,
                        color = if (summary.victory) GoldPrimary else WarmWhite
                    )

                    // Arena Winner Spotlight Card
                    if (winner != null) {
                        CartoonCard(
                            bgColor = if (winner.isLocal) Color(0xFF3E310B) else Color(0xFF1D2842),
                            borderColor = GoldPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("👑", fontSize = 22.sp)
                                    Column {
                                        Text(
                                            text = "ARENA WINNER",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = GoldPrimary
                                        )
                                        Text(
                                            text = if (winner.isLocal) "${winner.name} (YOU)" else winner.name,
                                            fontFamily = GoogleSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = WarmWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "%,d pts".format(winner.score),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = GoldPrimary
                                    )
                                    Text(
                                        text = "💀${winner.kills} · ⚔${winner.swords}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = MutedSlate
                                    )
                                }
                            }
                        }
                    }

                    // 2x2 Personal Stats Grid
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("YOUR SCORE", "%,d".format(summary.score), WarmWhite, Modifier.weight(1f))
                        StatTile("KILLS", "${summary.kills}", RoseDanger, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(
                            "COINS",
                            if (summary.coinsEarned > 0) "+${summary.coinsEarned}" else "0",
                            if (summary.coinsEarned > 0) GoldPrimary else RoseDanger,
                            Modifier.weight(1f)
                        )
                        StatTile("XP GAINED", "+${summary.xpEarned}", EmeraldTop, Modifier.weight(1f))
                    }

                    // Full Arena Leaderboard (ALL players' performance)
                    if (summary.topPlayers.isNotEmpty()) {
                        CartoonCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("#  PLAYER", fontSize = 10.sp, fontWeight = FontWeight.Black, color = SubtleSlate, modifier = Modifier.weight(1f))
                                    Text("KILLS", fontSize = 10.sp, fontWeight = FontWeight.Black, color = SubtleSlate, modifier = Modifier.width(42.dp))
                                    Text("BLADES", fontSize = 10.sp, fontWeight = FontWeight.Black, color = SubtleSlate, modifier = Modifier.width(48.dp))
                                    Text("SCORE", fontSize = 10.sp, fontWeight = FontWeight.Black, color = SubtleSlate, modifier = Modifier.width(56.dp))
                                }
                                summary.topPlayers.forEachIndexed { idx, entry ->
                                    val rowBg = when {
                                        entry.isLocal -> Color(0xFF1D3A2F)
                                        idx == 0 -> Color(0xFF3A3114)
                                        else -> Color(0xFF111827)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(rowBg)
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = if (idx == 0) GoldPrimary else MutedSlate,
                                            modifier = Modifier.width(18.dp)
                                        )
                                        Text(
                                            text = if (entry.isLocal) "${entry.name} (YOU)" else entry.name,
                                            fontFamily = GoogleSansFontFamily,
                                            fontWeight = if (entry.isLocal || idx == 0) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = if (entry.isLocal) EmeraldTop else if (idx == 0) GoldPrimary else WarmWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                        Text(
                                            text = "${entry.kills}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = RoseDanger,
                                            modifier = Modifier.width(42.dp)
                                        )
                                        Text(
                                            text = "${entry.swords}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = SkyTop,
                                            modifier = Modifier.width(48.dp)
                                        )
                                        Text(
                                            text = "%,d".format(entry.score),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = if (idx == 0) GoldPrimary else WarmWhite,
                                            modifier = Modifier.width(56.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CartoonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rank: ${rankMeta.name}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color(rankMeta.colorHex))
                            Text("Best: %,d".format(max(bestScore, summary.score)), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = GoldPrimary)
                        }
                    }

                    // Play Again / Share / Menu on the end-of-match Game Over panel
                    ArcadeButton(
                        onClick = onPlayAgain,
                        topColor = EmeraldTop,
                        bottomColor = EmeraldBottom,
                        tag = "play_again_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, tint = EmeraldDarkText, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play Again", fontFamily = AlfaSlabOneFontFamily, fontWeight = FontWeight.Normal, fontSize = 17.sp, color = EmeraldDarkText)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArcadeButton(
                            onClick = onShare,
                            topColor = CardBgHover,
                            bottomColor = CardBg,
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("Share", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = WarmWhite)
                        }
                        ArcadeButton(
                            onClick = onLeave,
                            topColor = CardBgHover,
                            bottomColor = CardBg,
                            tag = "death_leave_button",
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("Menu", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = MutedSlate)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC101521))
                    .border(1.5.dp, ComicInk, RoundedCornerShape(12.dp))
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                GameOverBannerAd()
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    CartoonCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = SubtleSlate)
            Text(
                text = value,
                fontFamily = ChangaOneFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                letterSpacing = 0.5.sp,
                color = color
            )
        }
    }
}
