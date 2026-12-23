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
import androidx.compose.ui.platform.testTag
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
                        val dx = cx + toMap(d.x)
                        val dy = cy + toMap(d.y)
                        val dotColor = when (d.kind) {
                            "friend" -> Color(0xFF22C55E)
                            "danger" -> Color(0xFFEF4444)
                            else -> Color(0xFFFACC15)
                        }
                        if (d.kind == "friend") {
                            drawCircle(color = Color(0xFF4ADE80).copy(alpha = 0.45f), radius = 7.2f, center = Offset(dx, dy))
                            drawCircle(color = dotColor, radius = 4.6f, center = Offset(dx, dy))
                        } else {
                            val dotR = if (d.isKing) 4.8f else 3.2f
                            drawCircle(color = dotColor, radius = dotR, center = Offset(dx, dy))
                        }
                    }

                    if (minimap.localAlive) {
                        drawCircle(color = SkyTop.copy(alpha = 0.4f), radius = 8f, center = Offset(cx, cy))
                        drawCircle(color = Color.White, radius = 4.2f, center = Offset(cx, cy))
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ModalBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioDisplayTitle(text = "Paused", fontSize = 28.sp, color = GoldPrimary)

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

                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(52.dp)
                            .aspectRatio(327f / 152f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                clickSfx()
                                onResume()
                            }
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
                        horizontalPadding = 18.dp,
                        tag = "pause_watch_ad_button",
                        modifier = Modifier
                            .height(52.dp)
                            .widthIn(min = 112.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayCircle,
                            contentDescription = "Watch Ad",
                            tint = GoldDarkText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "+$nextAdCoins",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = 15.sp,
                            color = GoldDarkText,
                            maxLines = 1
                        )
                    }
                }

                CartoonCard(
                    bgColor = CardBg,
                    bgColorBottom = CardBgBottom,
                    borderColor = BevelRimHighlight.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "PLAYER NAME",
                                fontFamily = PoetsenOneFontFamily,
                                fontSize = 11.sp,
                                color = TealAccent
                            )
                            if (savedMsg) {
                                Text(
                                    "Saved!",
                                    fontFamily = PoetsenOneFontFamily,
                                    fontSize = 11.sp,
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
                                    onValueChange = { draftName = it.take(16); savedMsg = false },
                                    singleLine = true,
                                    cursorBrush = SolidColor(GoldPrimary),
                                    textStyle = TextStyle(
                                        fontFamily = OswaldFontFamily,
                                        color = WarmWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    ),
                                    modifier = Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(horizontal = 12.dp)
                                )
                            }
                            ArcadeButton(
                                onClick = {
                                    if (draftName.trim().isNotEmpty()) {
                                        onUpdateName(draftName)
                                        savedMsg = true
                                    }
                                },
                                topColor = TealAccent,
                                bottomColor = TealDeep,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Save", fontFamily = PoetsenOneFontFamily, fontSize = 14.sp, color = WarmWhite)
                            }
                        }
                    }
                }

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
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(if (muted) "Unmute" else "Mute", fontFamily = PoetsenOneFontFamily, fontSize = 14.sp, color = WarmWhite, maxLines = 1)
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
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Settings", fontFamily = PoetsenOneFontFamily, fontSize = 14.sp, color = WarmWhite, maxLines = 1)
                    }
                }

                ArcadeButton(
                    onClick = onLeave,
                    topColor = CrimsonTop,
                    bottomColor = CrimsonBottom,
                    tag = "leave_arena_button",
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = WarmWhite)
                    Spacer(Modifier.width(6.dp))
                    Text("Leave Arena", fontFamily = PoetsenOneFontFamily, fontSize = 15.sp, color = WarmWhite)
                }
            }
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
