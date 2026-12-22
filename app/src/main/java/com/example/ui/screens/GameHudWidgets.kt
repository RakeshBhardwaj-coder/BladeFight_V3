package com.example.ui.screens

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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HudSnapshot
import com.example.model.LiveLeaderEntry
import com.example.ui.theme.*
import kotlin.math.max

/**
 * 1. Top-Left frameless Leaderboard panel ("Top players (in the arena: X)")
 * showing ranks 1..9 plus the player's own standing pinned in bright yellow at the bottom.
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
    Column(
        modifier = modifier
            .widthIn(min = 160.dp, max = 212.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Text(
            text = "Top players (in the arena: $totalInArena)",
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            color = WarmWhite.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val showList = leaders.take(9)
        showList.forEachIndexed { idx, entry ->
            val rankNum = idx + 1
            val rowColor = if (entry.isLocal) GoldPrimary else WarmWhite.copy(alpha = 0.88f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$rankNum. ${entry.name}",
                    fontFamily = DmSansFontFamily,
                    fontWeight = if (entry.isLocal) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    color = rowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Text(
                    text = "%,d".format(if (entry.score > 0) entry.score else entry.swords),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = rowColor,
                    maxLines = 1
                )
            }
        }

        // Player's own rank highlighted in bright yellow at bottom row if outside top 9 or always clear
        val localAlreadyInTop = showList.any { it.isLocal }
        if (!localAlreadyInTop) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$localRank. $localName",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = GoldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Text(
                    text = "%,d".format(localValue),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    color = GoldPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 2. Top-Center Quest Box with chest icon + objective + green progress bar,
 * plus circular active power-up radial timer badges underneath.
 */
@Composable
fun QuestAndBuffsHeader(
    progress: Int,
    target: Int = 2200,
    boostMagnetLeft: Float,
    boostSpeedLeft: Float,
    boostZoomLeft: Float,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0, target)
    val frac = (clamped.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 178.dp, max = 236.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xB8081224))
                .border(1.5.dp, Color(0x6693C5FD), RoundedCornerShape(14.dp))
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = com.example.R.drawable.ic_ui_chest),
                contentDescription = "Quest Chest",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(32.dp)
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Collect %,d swords/coins".format(target),
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WarmWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0E1D33))
                        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(999.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(frac.coerceAtLeast(0.03f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF16A34A), Color(0xFF4ADE80))))
                    )
                    Text(
                        text = "$clamped/%,d".format(target),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        color = WarmWhite,
                        maxLines = 1
                    )
                }
            }
        }

        // Active radial buff timers directly below quest box
        if (boostZoomLeft > 0f || boostSpeedLeft > 0f || boostMagnetLeft > 0f) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (boostZoomLeft > 0f) {
                    ActiveBuffTimerChip(Icons.Rounded.ZoomOutMap, boostZoomLeft / 20f, SkyTop, "Zoom Boost")
                }
                if (boostSpeedLeft > 0f) {
                    ActiveBuffTimerChip(Icons.Rounded.Bolt, boostSpeedLeft / 20f, GoldPrimary, "Speed Boost")
                }
                if (boostMagnetLeft > 0f) {
                    ActiveBuffTimerChip(Icons.Rounded.Attractions, boostMagnetLeft / 20f, Color(0xFFFB7185), "Magnet Boost")
                }
            }
        }
    }
}

@Composable
private fun ActiveBuffTimerChip(
    icon: ImageVector,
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
            drawCircle(color = Color(0xD8081426))
            drawArc(
                color = Color(0x334ADE80),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                style = Stroke(width = strokeW)
            )
            drawArc(
                color = Color(0xFF4ADE80),
                startAngle = -90f,
                sweepAngle = progress.coerceIn(0f, 1f) * 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * 3. Top-Right dark rectangular Coin Counter pill + Square semi-transparent radar Mini-Map
 * with green player dot and white/red pickup & enemy dots.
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
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignStart) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Dark rectangular coin counter bar
        Row(
            modifier = Modifier
                .widthIn(min = radarSize + 10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xD8081224))
                .border(1.5.dp, Color(0x6693C5FD), RoundedCornerShape(8.dp))
                .clickable(onClick = onPauseClick)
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
                color = WarmWhite,
                maxLines = 1
            )
        }

        // Semi-transparent dark SQUARE radar directly below coin counter
        val arenaR = max(400f, hud.arenaRadius)
        val minimap = hud.minimap
        Box(
            modifier = Modifier
                .size(radarSize)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xB0071121))
                .border(1.5.dp, Color(0x6693C5FD), RoundedCornerShape(8.dp))
                .clickable(onClick = onPauseClick)
                .testTag("hud_pause_button"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val mapR = size.minDimension * 0.46f
                fun toMap(v: Float): Float = (v.coerceIn(-arenaR, arenaR) / arenaR) * mapR

                // Subtle crosshair grid
                drawLine(Color(0x2894A3B8), Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1f)
                drawLine(Color(0x2894A3B8), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1f)

                for (d in minimap.dots) {
                    val dx = cx + toMap(d.x)
                    val dy = cy + toMap(d.y)
                    when (d.kind) {
                        "pickup" -> drawCircle(Color.White.copy(alpha = 0.62f), radius = 1.6f, center = Offset(dx, dy))
                        "friend" -> drawCircle(Color(0xFF4ADE80), radius = 2.8f, center = Offset(dx, dy))
                        else -> drawCircle(Color(0xFFEF4444), radius = if (d.isKing) 3.4f else 2.5f, center = Offset(dx, dy))
                    }
                }

                // Green dot for player's current position
                if (minimap.localAlive) {
                    val lx = cx + toMap(minimap.localX)
                    val ly = cy + toMap(minimap.localY)
                    drawCircle(Color(0xFF4ADE80).copy(alpha = 0.45f), radius = 6.2f, center = Offset(lx, ly))
                    drawCircle(Color(0xFF22C55E), radius = 3.6f, center = Offset(lx, ly))
                }
            }

            Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = "Pause",
                tint = WarmWhite.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(12.dp)
            )
        }
    }
}

/**
 * 4. Bottom-Center Power-Up Dock: 3 dark glossy blue circular buttons
 * (Magnet, Speed/Dash, Zoom-Out) with light-blue icons and white count badges.
 */
@Composable
fun BottomPowerUpDock(
    chargesMagnet: Int,
    chargesSpeed: Int,
    chargesZoom: Int,
    magnetActive: Boolean,
    speedActive: Boolean,
    zoomActive: Boolean,
    onActivate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PowerUpCircleButton(
            icon = Icons.Rounded.Attractions,
            contentDesc = "Magnet",
            count = chargesMagnet,
            active = magnetActive,
            tag = "powerup_magnet_button",
            onClick = { onActivate("magnet") }
        )
        PowerUpCircleButton(
            icon = Icons.Rounded.Bolt,
            contentDesc = "Speed Boost",
            count = chargesSpeed,
            active = speedActive,
            tag = "powerup_speed_button",
            onClick = { onActivate("speed") }
        )
        PowerUpCircleButton(
            icon = Icons.Rounded.ZoomOutMap,
            contentDesc = "Camera Zoom-Out",
            count = chargesZoom,
            active = zoomActive,
            tag = "powerup_zoom_button",
            onClick = { onActivate("zoom") }
        )
    }
}

@Composable
private fun PowerUpCircleButton(
    icon: ImageVector,
    contentDesc: String,
    count: Int,
    active: Boolean,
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
                .shadow(5.dp, CircleShape)
                .testTag(tag)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (active) listOf(Color(0xFF22C55E), Color(0xFF14532D))
                            else listOf(Color(0xFF1D4CA8), Color(0xFF0A204C))
                        )
                    )
                    .border(
                        2.dp,
                        if (active) Color(0xFF86EFAC) else Color(0xFF60A5FA),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = if (active) WarmWhite else Color(0xFF93C5FD),
                    modifier = Modifier.size(23.dp)
                )
            }
        }

        // Small white count badge on bottom-right
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(18.dp)
                .clip(CircleShape)
                .background(WarmWhite)
                .border(1.5.dp, Color(0xFF0B1528), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$count",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = Color(0xFF0B1528),
                maxLines = 1
            )
        }
    }
}

/**
 * 5. Floating Piggy Bank / Bonus bubble in the bottom-right corner showing accumulated coins.
 */
@Composable
fun FloatingPiggyBankBubble(
    bonusCoins: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFEC4899), Color(0xFF9D174D))))
            .border(2.dp, WarmWhite.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = "Piggy Bank Bonus",
                tint = Color(0xFFFCE7F3),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "%,d".format(bonusCoins),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Black,
                fontSize = 8.5.sp,
                color = GoldPrimary,
                maxLines = 1
            )
        }
    }
}
