package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HudSnapshot
import com.example.model.LiveLeaderEntry
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.max

/**
 * 1. Top-Left frameless Leaderboard panel ("Top players (in the arena: X)")
 * showing ranks 1..9 plus the player's own standing pinned in warm gold at the bottom.
 */
@Composable
fun FramelessArenaLeaderboard(
    totalInArena: Int,
    leaders: List<LiveLeaderEntry>,
    localRank: Int,
    localName: String,
    localValue: Int,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier
            .widthIn(min = 128.dp, max = 166.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(WellBg.copy(alpha = 0.56f))
            .border(1.dp, BevelRimHighlight.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(0.5.dp)
    ) {
        Text(
            text = "${strings.topPlayers} (${strings.inArena}: $totalInArena)",
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            color = TealAccent.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val showList = leaders.take(9)
        showList.forEachIndexed { idx, entry ->
            val rankNum = idx + 1
            val rowColor = when {
                entry.isLocal -> GoldPrimary
                entry.isRemotePeer || entry.isFriend -> EmeraldTop
                else -> WarmWhite.copy(alpha = 0.90f)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (entry.isRemotePeer) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (entry.alive) EmeraldTop else RoseDanger)
                        )
                    }
                    Text(
                        text = "$rankNum. ${entry.name}",
                        fontFamily = DmSansFontFamily,
                        fontWeight = if (entry.isLocal || entry.isRemotePeer) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        color = rowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val metric = if (entry.score > 0) "%,d".format(entry.score) else "⚔${entry.swords}"
                Text(
                    text = metric,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    color = rowColor,
                    maxLines = 1
                )
            }
        }

        val localAlreadyInTop = showList.any { it.isLocal }
        if (!localAlreadyInTop) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 0.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$localRank. $localName",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    color = GoldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                )
                Text(
                    text = "%,d".format(localValue),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    color = GoldPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

private data class ArenaMiniTask(
    val title: String,
    val target: Int,
    val isKills: Boolean = false
)

private val ARENA_MINI_TASKS = listOf(
    ArenaMiniTask("Collect 20 coins", 20, isKills = false),
    ArenaMiniTask("Collect 60 coins", 60, isKills = false),
    ArenaMiniTask("Defeat 1 enemy", 1, isKills = true),
    ArenaMiniTask("Collect 120 coins", 120, isKills = false),
    ArenaMiniTask("Defeat 3 enemies", 3, isKills = true),
    ArenaMiniTask("Collect 250 coins", 250, isKills = false),
    ArenaMiniTask("Defeat 5 enemies", 5, isKills = true),
    ArenaMiniTask("Collect 500 coins", 500, isKills = false)
)

/**
 * 2. Top-Center compact Quest Box that shows briefly for 3 seconds when a task starts
 * or completes (including the final task, so it never stays stuck on screen), plus radial buff timers.
 */
@Composable
fun QuestAndBuffsHeader(
    progress: Int,
    kills: Int = 0,
    boostMagnetLeft: Float,
    boostSpeedLeft: Float,
    boostZoomLeft: Float,
    boostShieldLeft: Float = 0f,
    boostMaxDuration: Float = 20f,
    shieldMaxDuration: Float = 3f,
    modifier: Modifier = Modifier
) {
    var taskIndex by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(true) }
    var completedCelebration by remember { mutableStateOf(false) }
    var allTasksDone by remember { mutableStateOf(false) }

    val currentTask = ARENA_MINI_TASKS[taskIndex.coerceIn(0, ARENA_MINI_TASKS.lastIndex)]
    val currentValue = if (currentTask.isKills) kills else progress
    val clamped = currentValue.coerceIn(0, currentTask.target)
    val frac = (clamped.toFloat() / currentTask.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val isDoneNow = currentValue >= currentTask.target

    LaunchedEffect(isDoneNow, taskIndex, allTasksDone) {
        if (allTasksDone) {
            visible = false
            completedCelebration = false
            return@LaunchedEffect
        }
        if (isDoneNow && taskIndex < ARENA_MINI_TASKS.lastIndex) {
            completedCelebration = true
            visible = true
            delay(1300L)
            completedCelebration = false
            taskIndex += 1
        } else if (isDoneNow) {
            completedCelebration = true
            visible = true
            delay(3000L)
            completedCelebration = false
            visible = false
            allTasksDone = true
        }
    }

    LaunchedEffect(taskIndex) {
        if (allTasksDone) {
            visible = false
            return@LaunchedEffect
        }
        visible = true
        delay(3000L)
        if (!completedCelebration) visible = false
    }

    val panelBorder = if (completedCelebration) EmeraldTop.copy(alpha = 0.90f) else GoldTrim.copy(alpha = 0.75f)
    val panelGradient = if (completedCelebration) {
        listOf(Color(0xFF123B32).copy(alpha = 0.84f), Color(0xFF0A2420).copy(alpha = 0.88f))
    } else {
        listOf(PanelBgTop.copy(alpha = 0.82f), PanelBgBottom.copy(alpha = 0.86f))
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 }
        ) {
            Row(
                modifier = Modifier
                    .widthIn(min = 160.dp, max = 210.dp)
                    .shadow(3.dp, RoundedCornerShape(11.dp))
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(panelGradient))
                    .border(1.4.dp, panelBorder, RoundedCornerShape(11.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (completedCelebration) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(EmeraldTop.copy(alpha = 0.22f))
                            .border(1.2.dp, EmeraldTop, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Task Complete",
                            tint = EmeraldTop,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ui_chest),
                        contentDescription = "Quest Chest",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp)
                    )
                }

                val strings = LocalAppStrings.current
                val localizedTaskTitle = if (currentTask.isKills) {
                    if (currentTask.target == 1) strings.defeatEnemySingular
                    else strings.defeatEnemiesFormat.format(currentTask.target)
                } else {
                    strings.collectCoinsFormat.format(currentTask.target)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (completedCelebration) {
                            Text(
                                text = "TASK COMPLETE!",
                                fontFamily = AlfaSlabOneFontFamily,
                                fontSize = 9.sp,
                                color = EmeraldTop,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            if (taskIndex > 0) {
                                Text(
                                    text = "NEW",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 7.sp,
                                    color = GoldDarkText,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(GoldPrimary)
                                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                                )
                            }
                            Text(
                                text = localizedTaskTitle,
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = WarmWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(WellBg)
                            .border(1.dp, ComicInk, RoundedCornerShape(999.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .fillMaxWidth(if (completedCelebration) 1f else frac.coerceAtLeast(0.05f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (completedCelebration) listOf(EmeraldBottom, EmeraldTop)
                                        else listOf(TealDeep, TealAccent)
                                    )
                                )
                        )
                        Text(
                            text = if (completedCelebration) "${currentTask.target}/%,d".format(currentTask.target) else "$clamped/%,d".format(currentTask.target),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            color = WarmWhite,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (boostZoomLeft > 0f || boostSpeedLeft > 0f || boostMagnetLeft > 0f || boostShieldLeft > 0f) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (boostShieldLeft > 0f) {
                    ActiveBuffTimerChip(Icons.Rounded.Shield, null, (boostShieldLeft / shieldMaxDuration.coerceAtLeast(0.5f)), EmeraldTop, "Defense Shield")
                }
                if (boostZoomLeft > 0f) {
                    ActiveBuffTimerChip(Icons.Rounded.ZoomOutMap, null, boostZoomLeft / boostMaxDuration.coerceAtLeast(1f), TealAccent, "Zoom Boost")
                }
                if (boostSpeedLeft > 0f) {
                    ActiveBuffTimerChip(Icons.Rounded.Bolt, null, boostSpeedLeft / boostMaxDuration.coerceAtLeast(1f), GoldPrimary, "Speed Boost")
                }
                if (boostMagnetLeft > 0f) {
                    ActiveBuffTimerChip(null, R.drawable.ic_magnet, boostMagnetLeft / boostMaxDuration.coerceAtLeast(1f), RoseDanger, "Magnet Boost")
                }
            }
        }
    }
}

@Composable
private fun ActiveBuffTimerChip(
    icon: ImageVector?,
    iconRes: Int?,
    progress: Float,
    tint: Color,
    contentDesc: String
) {
    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 3.dp.toPx()
            val pad = strokeW * 0.5f + 1.dp.toPx()
            drawCircle(color = WellBg.copy(alpha = 0.88f))
            drawArc(
                color = tint.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                style = Stroke(width = strokeW)
            )
            drawArc(
                color = tint,
                startAngle = -90f,
                sweepAngle = progress.coerceIn(0f, 1f) * 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * 3. Top-Right beveled slate-blue Coin Counter pill + Square radar Mini-Map
 */
@Composable
fun TopRightCoinAndSquareRadar(
    totalCoins: Int,
    hud: HudSnapshot,
    radarSize: Dp = 74.dp,
    alignStart: Boolean = false,
    onPauseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickSfx = LocalClickSound.current
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignStart) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = radarSize + 10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(PanelBgTop.copy(alpha = 0.92f), PanelBgBottom.copy(alpha = 0.95f))))
                .border(1.8.dp, GoldTrim.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                .clickable {
                    clickSfx()
                    onPauseClick()
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GoldCoinDot(size = 15.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "%,d".format(totalCoins),
                fontFamily = PoetsenOneFontFamily,
                fontSize = 13.sp,
                color = GoldPrimary,
                maxLines = 1
            )
        }

        val arenaR = max(400f, hud.arenaRadius)
        val minimap = hud.minimap
        Box(
            modifier = Modifier
                .size(radarSize)
                .clip(RoundedCornerShape(10.dp))
                .background(WellBg.copy(alpha = 0.78f))
                .border(1.8.dp, BevelRimHighlight.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                .clickable {
                    clickSfx()
                    onPauseClick()
                }
                .testTag("hud_pause_button"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val mapR = size.minDimension * 0.46f

                // Player-centered infinite radar grid + range ring
                drawLine(Color(0x2894A3B8), Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1.dp.toPx())
                drawLine(Color(0x2894A3B8), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1.dp.toPx())
                drawCircle(
                    color = TealAccent.copy(alpha = 0.25f),
                    radius = mapR * 0.65f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Draw pickups first, then enemies, then synced online peers/friends on top
                for (d in minimap.dots) {
                    if (d.kind != "pickup") continue
                    val dist = kotlin.math.hypot(d.x.toDouble(), d.y.toDouble()).toFloat()
                    if (dist > arenaR) continue
                    val dx = cx + (d.x / arenaR) * mapR
                    val dy = cy + (d.y / arenaR) * mapR
                    drawCircle(Color.White.copy(alpha = 0.55f), radius = 1.1.dp.toPx(), center = Offset(dx, dy))
                }
                for (d in minimap.dots) {
                    if (d.kind == "pickup" || d.kind == "friend" || d.isRemotePeer) continue
                    val dist = kotlin.math.hypot(d.x.toDouble(), d.y.toDouble()).toFloat()
                    val scale = if (dist > arenaR && dist > 0.01f) mapR / dist else mapR / arenaR
                    val dx = cx + d.x * scale
                    val dy = cy + d.y * scale
                    drawCircle(
                        color = RoseDanger,
                        radius = (if (d.isKing) 3.0.dp else 2.2.dp).toPx(),
                        center = Offset(dx, dy)
                    )
                }
                for (d in minimap.dots) {
                    if (d.kind != "friend" && !d.isRemotePeer) continue
                    val dist = kotlin.math.hypot(d.x.toDouble(), d.y.toDouble()).toFloat()
                    val scale = if (dist > arenaR && dist > 0.01f) mapR / dist else mapR / arenaR
                    val dx = cx + d.x * scale
                    val dy = cy + d.y * scale
                    val peerColor = if (d.isRemotePeer) EmeraldTop else TealAccent
                    if (d.isRemotePeer) {
                        drawLine(
                            color = peerColor.copy(alpha = 0.42f),
                            start = Offset(cx, cy),
                            end = Offset(dx, dy),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    drawCircle(peerColor.copy(alpha = 0.38f), radius = 5.5.dp.toPx(), center = Offset(dx, dy))
                    drawCircle(Color.White, radius = 3.4.dp.toPx(), center = Offset(dx, dy))
                    drawCircle(peerColor, radius = 2.6.dp.toPx(), center = Offset(dx, dy))
                }

                // Local player always centered at exact middle of the endless radar
                if (minimap.localAlive) {
                    drawCircle(GoldPrimary.copy(alpha = 0.42f), radius = 5.2.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(GoldPrimary, radius = 2.9.dp.toPx(), center = Offset(cx, cy))
                }
            }

            Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = "Pause",
                tint = GoldPrimary.copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(13.dp)
            )
        }

        // Compact live radar count legend directly beneath the minimap
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(WellBg.copy(alpha = 0.72f))
                .border(1.dp, BevelRimHighlight.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hud.friendCount > 0 || hud.onlinePlayers.any { it.isRemotePeer }) {
                val peerCount = maxOf(hud.friendCount, hud.onlinePlayers.count { it.isRemotePeer && it.alive })
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(EmeraldTop))
                    Text(
                        text = "$peerCount",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        color = EmeraldTop,
                        maxLines = 1
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(RoseDanger))
                Text(
                    text = "${hud.enemyCount}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = WarmWhite.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 4. Bottom-Center Power-Up Dock: glossy beveled slate-blue circular buttons
 * (Shield, Magnet, Speed, Zoom-Out) with crisp gold/teal borders and count badges.
 */
@Composable
fun BottomPowerUpDock(
    chargesMagnet: Int,
    chargesSpeed: Int,
    chargesZoom: Int,
    chargesShield: Int = 1,
    magnetActive: Boolean,
    speedActive: Boolean,
    zoomActive: Boolean,
    shieldActive: Boolean = false,
    onActivate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PowerUpCircleButton(
            icon = Icons.Rounded.Shield,
            iconRes = null,
            contentDesc = "Defense Shield",
            count = chargesShield,
            active = shieldActive,
            tint = EmeraldTop,
            tag = "powerup_shield_button",
            onClick = { onActivate("shield") }
        )
        PowerUpCircleButton(
            icon = null,
            iconRes = R.drawable.ic_magnet,
            contentDesc = "Magnet",
            count = chargesMagnet,
            active = magnetActive,
            tint = RoseDanger,
            tag = "powerup_magnet_button",
            onClick = { onActivate("magnet") }
        )
        PowerUpCircleButton(
            icon = Icons.Rounded.Bolt,
            iconRes = null,
            contentDesc = "Speed Boost",
            count = chargesSpeed,
            active = speedActive,
            tint = GoldPrimary,
            tag = "powerup_speed_button",
            onClick = { onActivate("speed") }
        )
        PowerUpCircleButton(
            icon = Icons.Rounded.ZoomOutMap,
            iconRes = null,
            contentDesc = "Camera Zoom-Out",
            count = chargesZoom,
            active = zoomActive,
            tint = TealAccent,
            tag = "powerup_zoom_button",
            onClick = { onActivate("zoom") }
        )
    }
}

@Composable
private fun PowerUpCircleButton(
    icon: ImageVector?,
    iconRes: Int?,
    contentDesc: String,
    count: Int,
    active: Boolean,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val clickSfx = LocalClickSound.current
    Box(modifier = Modifier.size(52.dp)) {
        Surface(
            onClick = {
                clickSfx()
                onClick()
            },
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .size(48.dp)
                .align(Alignment.Center)
                .shadow(6.dp, CircleShape, ambientColor = ComicDeepShadow, spotColor = ComicDeepShadow)
                .testTag(tag)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (active) listOf(EmeraldTop, EmeraldBottom)
                            else listOf(PanelBgTop, PanelBgBottom)
                        )
                    )
                    .border(
                        2.2.dp,
                        if (active) GoldPrimary else if (count > 0) GoldTrim.copy(alpha = 0.85f) else BevelRimHighlight.copy(alpha = 0.55f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (iconRes != null) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = contentDesc,
                        tint = if (active) EmeraldDarkText else tint,
                        modifier = Modifier.size(23.dp)
                    )
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDesc,
                        tint = if (active) EmeraldDarkText else tint,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(19.dp)
                .clip(CircleShape)
                .background(if (count > 0) GoldPrimary else WarmWhite)
                .border(1.8.dp, ComicInk, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$count",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = ComicInk,
                maxLines = 1
            )
        }
    }
}

/**
 * 5. Compact bottom-left Nitro fuel bar indicating finite boost stamina & recharge state.
 */
@Composable
fun NitroFuelBadge(
    boostEnergy: Int,
    boosting: Boolean,
    exhausted: Boolean,
    modifier: Modifier = Modifier
) {
    val frac = (boostEnergy / 100f).coerceIn(0f, 1f)
    val accent = when {
        exhausted -> SubtleSlate
        boosting -> ArcadeOrangeTop
        else -> GoldPrimary
    }
    Row(
        modifier = modifier
            .widthIn(min = 104.dp, max = 128.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(WellBg.copy(alpha = 0.78f))
            .border(1.4.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = "Nitro",
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (exhausted) "RECHARGING" else "NITRO",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 7.5.sp,
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = "$boostEnergy%",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp,
                    color = WarmWhite,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(CardBgBottom)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac.coerceAtLeast(0.03f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (exhausted) listOf(SubtleSlate, MutedSlate)
                                else listOf(ArcadeOrangeBottom, GoldPrimary)
                            )
                        )
                )
            }
        }
    }
}
