package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MatchSummary
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class LastChanceSnapshot(
    val rank: Int,
    val score: Int,
    val coinsCollected: Int,
    val lifetimeSeconds: Float,
    val defeated: Int,
    val experience: Int,
    val reviveCost: Int = 250
)

private val OutcomeBackdrop = Color(0xDC081226)
private val OutcomePillBg = Color(0xFF0A1428)
private val OutcomePillBorder = Color(0xFF284375)
private val GlossyGreenTop = Color(0xFF6EF065)
private val GlossyGreenBottom = Color(0xFF1DB12D)
private val GlossyBlueTop = Color(0xFF62C3FF)
private val GlossyBlueBottom = Color(0xFF1770E6)
private val RayGold = Color(0xFFFFD84D)

private fun formatLifetime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    return if (total >= 60) "${total / 60}m" else "${total}s"
}

/**
 * First-death "Last chance" revive screen with radial 5..1 countdown timer,
 * run summary, Coin Revive (250), Ad Revive, and "No, thanks" skip link.
 */
@Composable
fun LastChanceModal(
    snapshot: LastChanceSnapshot,
    countdownSec: Int,
    countdownProgress: Float, // 1f -> 0f smooth sweep
    playerCoins: Int,
    onReviveCoins: () -> Unit,
    onReviveAd: () -> Unit,
    onSkip: () -> Unit
) {
    val canAfford = playerCoins >= snapshot.reviveCost
    val clickSfx = LocalClickSound.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OutcomeBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 370.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 9.dp)
        ) {
            // Top Header: Bright yellow "Last chance" + white subtitle
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Text(
                        text = "Last chance",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 26.sp else 32.sp,
                        color = Color(0xFF061024),
                        modifier = Modifier.offset(x = 2.dp, y = 3.dp)
                    )
                    Text(
                        text = "Last chance",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 26.sp else 32.sp,
                        color = GoldPrimary
                    )
                }
                Text(
                    text = "Don't lose your progress",
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = if (isShort) 13.sp else 15.sp,
                    color = WarmWhite
                )
            }

            // Center Countdown Timer: circular radial progress ring with large yellow digit
            val ringSize = if (isShort) 78.dp else 96.dp
            Box(
                modifier = Modifier.size(ringSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 9.dp.toPx()
                    val pad = strokeW * 0.5f + 2.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    drawCircle(
                        color = Color(0xCC0A152B),
                        radius = size.minDimension * 0.5f - pad * 0.5f
                    )
                    drawArc(
                        color = Color(0xFF1F355E),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(GoldAmber, GoldPrimary, Color(0xFFFEF08A), GoldPrimary)),
                        startAngle = -90f,
                        sweepAngle = (countdownProgress.coerceIn(0f, 1f)) * 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${countdownSec.coerceIn(0, 5)}",
                    fontFamily = AlfaSlabOneFontFamily,
                    fontSize = if (isShort) 34.sp else 42.sp,
                    color = GoldPrimary
                )
            }

            // Two prominent icon-and-number highlights side by side
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Rank",
                        tint = GoldPrimary,
                        modifier = Modifier.size(if (isShort) 24.dp else 28.dp)
                    )
                    Text(
                        text = "${snapshot.rank}",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 20.sp else 23.sp,
                        color = WarmWhite
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = "Score",
                        tint = SkyTop,
                        modifier = Modifier.size(if (isShort) 23.dp else 27.dp)
                    )
                    Text(
                        text = "%,d".format(snapshot.score),
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 20.sp else 23.sp,
                        color = WarmWhite
                    )
                }
            }

            // 2x2 Grid of dark rounded pill bars with yellow values
            StatsPillGrid2x2(
                collected = snapshot.coinsCollected,
                lifetimeLabel = formatLifetime(snapshot.lifetimeSeconds),
                defeated = snapshot.defeated,
                experience = snapshot.experience,
                modifier = Modifier.fillMaxWidth()
            )

            // Bottom Revive & Skip Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GlossyActionButton(
                        topColor = if (canAfford) GlossyGreenTop else Color(0xFF475569),
                        bottomColor = if (canAfford) GlossyGreenBottom else Color(0xFF334155),
                        enabled = canAfford,
                        tag = "last_chance_coin_revive_button",
                        onClick = {
                            clickSfx()
                            onReviveCoins()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isShort) 48.dp else 54.dp)
                    ) {
                        GoldCoinDot(size = 20.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "${snapshot.reviveCost}",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = 19.sp,
                            color = WarmWhite,
                            maxLines = 1
                        )
                    }

                    // Subtle white "No, thanks" text link below left button
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                clickSfx()
                                onSkip()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("last_chance_skip_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No, thanks",
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 13.5.sp,
                            color = WarmWhite.copy(alpha = 0.82f),
                            textDecoration = TextDecoration.Underline,
                            maxLines = 1
                        )
                    }
                }

                GlossyActionButton(
                    topColor = GlossyGreenTop,
                    bottomColor = GlossyGreenBottom,
                    tag = "last_chance_ad_revive_button",
                    onClick = {
                        clickSfx()
                        onReviveAd()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isShort) 48.dp else 54.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OndemandVideo,
                        contentDescription = "Watch Ad to Revive",
                        tint = WarmWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

/**
 * Final death "Result" screen featuring glowing rotating rays behind a gold trophy
 * with the final rank inside a white crown badge, sword score pill, 2x2 stats grid,
 * glossy blue Share button, and glossy green Ad-Boosted Restart button.
 */
@Composable
fun ResultOutcomeModal(
    summary: MatchSummary,
    onShare: () -> Unit,
    onBoostedRestart: () -> Unit,
    onLeave: () -> Unit
) {
    val clickSfx = LocalClickSound.current
    val finalRank = remember(summary.topPlayers) {
        val idx = summary.topPlayers.indexOfFirst { it.isLocal }
        if (idx >= 0) idx + 1 else (summary.topPlayers.size.coerceAtLeast(1))
    }

    var rayAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                rayAngle = (rayAngle + dt * 18f) % 360f
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OutcomeBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 370.dp

        // Subtle top-right Menu button so user can always navigate back home
        ArcadeIconButton(
            icon = Icons.Rounded.Home,
            contentDescription = "Main Menu",
            bgColor = Color(0xCC0D1B38),
            tint = WarmWhite,
            tag = "death_leave_button",
            onClick = onLeave,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 2.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 510.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isShort) 5.dp else 8.dp)
        ) {
            // Top Header: Bright yellow "Result"
            Box {
                Text(
                    text = "Result",
                    fontFamily = AlfaSlabOneFontFamily,
                    fontSize = if (isShort) 27.sp else 34.sp,
                    color = Color(0xFF061024),
                    modifier = Modifier.offset(x = 2.dp, y = 3.dp)
                )
                Text(
                    text = "Result",
                    fontFamily = AlfaSlabOneFontFamily,
                    fontSize = if (isShort) 27.sp else 34.sp,
                    color = GoldPrimary
                )
            }

            // Center Gold Trophy with Glowing Rays & White Crown Rank Badge
            val trophyBoxSize = if (isShort) 110.dp else 132.dp
            Box(
                modifier = Modifier.size(trophyBoxSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxR = size.minDimension * 0.52f
                    // Soft radial glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(RayGold.copy(alpha = 0.45f), RayGold.copy(alpha = 0.14f), Color.Transparent),
                            center = c,
                            radius = maxR
                        ),
                        radius = maxR,
                        center = c
                    )
                    // Rotating sun rays
                    val rayCount = 10
                    rotate(degrees = rayAngle, pivot = c) {
                        for (i in 0 until rayCount) {
                            val a1 = (i * (360f / rayCount)) * (PI.toFloat() / 180f)
                            val a2 = a1 + 0.24f
                            val p = Path().apply {
                                moveTo(c.x, c.y)
                                lineTo(c.x + cos(a1) * maxR, c.y + sin(a1) * maxR)
                                lineTo(c.x + cos(a2) * maxR, c.y + sin(a2) * maxR)
                                close()
                            }
                            drawPath(p, color = RayGold.copy(alpha = 0.24f))
                        }
                    }
                }

                // Large glossy gold trophy icon
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Final Trophy",
                    tint = GoldAmber,
                    modifier = Modifier
                        .size(if (isShort) 82.dp else 98.dp)
                        .offset(y = 3.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(if (isShort) 78.dp else 94.dp)
                )

                // White crown badge sitting on the trophy displaying final rank number
                Box(
                    modifier = Modifier
                        .offset(y = if (isShort) (-11).dp else (-14).dp)
                        .shadow(4.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(WarmWhite)
                        .border(2.dp, Color(0xFF0B1528), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Rank",
                            tint = GoldAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$finalRank",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = if (isShort) 14.sp else 16.sp,
                            color = Color(0xFF0B1528),
                            maxLines = 1
                        )
                    }
                }
            }

            // Dark pill below trophy showing sword icon + bold white final score
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(OutcomePillBg)
                    .border(2.dp, OutcomePillBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 18.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Colorize,
                    contentDescription = "Final Score",
                    tint = SkyTop,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "%,d".format(summary.score),
                    fontFamily = AlfaSlabOneFontFamily,
                    fontSize = if (isShort) 18.sp else 21.sp,
                    color = WarmWhite,
                    maxLines = 1
                )
            }

            // 2x2 Match Summary Grid
            StatsPillGrid2x2(
                collected = summary.coinsEarned,
                lifetimeLabel = formatLifetime(summary.survivalTime),
                defeated = summary.kills,
                experience = summary.xpEarned,
                modifier = Modifier.fillMaxWidth()
            )

            // Bottom Action Buttons: Share (Blue) & Boosted Restart (Green with top-right perk badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Button: Custom glossy Share icon button
                Box(
                    modifier = Modifier
                        .weight(0.28f)
                        .minimumInteractiveComponentSize()
                        .height(if (isShort) 58.dp else 66.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            clickSfx()
                            onShare()
                        }
                        .testTag("result_share_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.ic_ui_share),
                        contentDescription = "Share Result",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                // Right Button: Custom glossy orange RESTART button with "+ [Magnet, Speed, Zoom]" badge
                Box(modifier = Modifier.weight(0.72f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .height(if (isShort) 62.dp else 72.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                clickSfx()
                                onBoostedRestart()
                            }
                            .testTag("play_again_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.btn_ui_restart),
                            contentDescription = "Restart with Boosts",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Small top-right power-up badge: "+ [Magnet, Speed, Zoom]"
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = (-11).dp)
                            .shadow(4.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF0A1428))
                            .border(1.8.dp, WarmWhite, RoundedCornerShape(999.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "+",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = 11.sp,
                            color = GoldPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Attractions,
                            contentDescription = "Magnet Boost",
                            tint = Color(0xFFFB7185),
                            modifier = Modifier.size(13.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Speed Boost",
                            tint = GoldPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ZoomOutMap,
                            contentDescription = "Zoom Boost",
                            tint = SkyTop,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsPillGrid2x2(
    collected: Int,
    lifetimeLabel: String,
    defeated: Int,
    experience: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutcomeStatPill(
                label = "Collected:",
                value = "$collected",
                showCoin = true,
                modifier = Modifier.weight(1f)
            )
            OutcomeStatPill(
                label = "Defeated:",
                value = "$defeated",
                showCoin = false,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutcomeStatPill(
                label = "Lifetime:",
                value = lifetimeLabel,
                showCoin = false,
                modifier = Modifier.weight(1f)
            )
            OutcomeStatPill(
                label = "Experience:",
                value = "$experience",
                showCoin = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun OutcomeStatPill(
    label: String,
    value: String,
    showCoin: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(OutcomePillBg)
            .border(1.8.dp, OutcomePillBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = PoetsenOneFontFamily,
            fontSize = 13.sp,
            color = WarmWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showCoin) {
                GoldCoinDot(size = 14.dp)
            }
            Text(
                text = value,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 14.sp,
                color = GoldPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GlossyActionButton(
    topColor: Color,
    bottomColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(2.5.dp, WarmWhite),
        shadowElevation = 6.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
        ) {
            // Glossy top highlight strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.24f))
                    .align(Alignment.TopCenter)
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}
