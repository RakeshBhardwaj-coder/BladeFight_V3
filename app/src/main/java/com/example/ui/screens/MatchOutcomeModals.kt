package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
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
import androidx.compose.ui.zIndex
import com.example.R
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

private fun formatLifetime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    return if (total >= 60) "${total / 60}m" else "${total}s"
}

/**
 * First-death "Last chance" revive screen inside a beveled slate-blue & gold-trimmed panel
 * with radial 5..1 countdown timer, escalating Coin Revive, Ad Revive, and "No, thanks" skip.
 */
@Composable
fun LastChanceModal(
    snapshot: LastChanceSnapshot,
    countdownSec: Int,
    countdownProgress: Float,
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
            .background(ModalBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 370.dp

        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = if (isShort) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 9.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StudioDisplayTitle(
                        text = "Last chance",
                        fontSize = if (isShort) 25.sp else 31.sp,
                        color = GoldPrimary
                    )
                    Text(
                        text = "Don't lose your progress",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = if (isShort) 12.5.sp else 14.5.sp,
                        color = WarmWhite
                    )
                }

                // Center Countdown Timer
                val ringSize = if (isShort) 76.dp else 94.dp
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 8.5.dp.toPx()
                        val pad = strokeW * 0.5f + 2.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        drawCircle(
                            color = WellBg,
                            radius = size.minDimension * 0.5f - pad * 0.5f
                        )
                        drawArc(
                            color = CardBg,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(GoldAmber, GoldPrimary, TealAccent, GoldPrimary)),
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
                        fontSize = if (isShort) 34.sp else 40.sp,
                        color = GoldPrimary
                    )
                }

                // Rank & Score Highlight Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ui_crown_rank),
                            contentDescription = "Rank",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (isShort) 24.dp else 28.dp)
                        )
                        Text(
                            text = "#${snapshot.rank}",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = if (isShort) 19.sp else 22.sp,
                            color = GoldPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = "Score",
                            tint = TealAccent,
                            modifier = Modifier.size(if (isShort) 22.dp else 26.dp)
                        )
                        Text(
                            text = "%,d".format(snapshot.score),
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = if (isShort) 19.sp else 22.sp,
                            color = WarmWhite
                        )
                    }
                }

                StatsPillGrid2x2(
                    collected = snapshot.coinsCollected,
                    lifetimeLabel = formatLifetime(snapshot.lifetimeSeconds),
                    defeated = snapshot.defeated,
                    experience = snapshot.experience,
                    modifier = Modifier.fillMaxWidth()
                )

                // Revive Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArcadeButton(
                        topColor = GoldPrimary,
                        bottomColor = GoldAmber,
                        enabled = canAfford,
                        tag = "last_chance_coin_revive_button",
                        onClick = onReviveCoins,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isShort) 48.dp else 54.dp)
                    ) {
                        GoldCoinDot(size = 20.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "${snapshot.reviveCost}",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = 18.sp,
                            color = if (canAfford) GoldDarkText else SubtleSlate,
                            maxLines = 1
                        )
                    }

                    ArcadeButton(
                        topColor = EmeraldTop,
                        bottomColor = EmeraldBottom,
                        tag = "last_chance_ad_revive_button",
                        onClick = onReviveAd,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isShort) 48.dp else 54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OndemandVideo,
                            contentDescription = "Watch Ad to Revive",
                            tint = EmeraldDarkText,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            clickSfx()
                            onSkip()
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("last_chance_skip_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No, thanks",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 14.sp,
                        color = MutedSlate,
                        textDecoration = TextDecoration.Underline,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Final death "Result" screen inside a beveled slate-blue & gold-trimmed frame
 * featuring glowing rotating rays behind our generated 2D cartoon gold Trophy & Crown badge.
 */
@Composable
fun ResultOutcomeModal(
    summary: MatchSummary,
    onShare: () -> Unit = {},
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
            .background(ModalBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 370.dp

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 510.dp)
                .padding(bottom = if (isShort) 68.dp else 80.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isShort) 4.dp else 7.dp)
        ) {
            StudioDisplayTitle(
                text = "Result",
                fontSize = if (isShort) 27.sp else 34.sp,
                color = GoldPrimary
            )

            // Centerpiece 2D Cartoon Trophy with Glowing Warm Gold Rays & Crown Rank Pill
            val trophyBoxSize = if (isShort) 108.dp else 130.dp
            Box(
                modifier = Modifier.size(trophyBoxSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxR = size.minDimension * 0.52f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(GoldPrimary.copy(alpha = 0.42f), GoldAmber.copy(alpha = 0.14f), Color.Transparent),
                            center = c,
                            radius = maxR
                        ),
                        radius = maxR,
                        center = c
                    )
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
                            drawPath(p, color = GoldPrimary.copy(alpha = 0.22f))
                        }
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_ui_trophy),
                    contentDescription = "Final Trophy",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (isShort) 86.dp else 104.dp)
                )

                // Rank Crown Pill anchored at bottom of trophy
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-2).dp)
                        .shadow(5.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(WellBg)
                        .border(2.dp, GoldTrim, RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ui_crown_rank),
                        contentDescription = "Rank",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "#$finalRank",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 13.sp else 15.sp,
                        color = GoldPrimary,
                        maxLines = 1
                    )
                }
            }

            // Final Score pill + Bonus Coins pill side by side
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(WellBg)
                        .border(2.dp, BevelRimHighlight, RoundedCornerShape(999.dp))
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = "Final Score",
                        tint = TealAccent,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "%,d".format(summary.score),
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 17.sp else 20.sp,
                        color = WarmWhite,
                        maxLines = 1
                    )
                }

                if (summary.coinsEarned > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                            .border(2.dp, GoldTrim, RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GoldCoinDot(size = 18.dp)
                        Text(
                            text = "+%,d coins".format(summary.coinsEarned),
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = if (isShort) 14.sp else 16.sp,
                            color = GoldPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            StatsPillGrid2x2(
                collected = summary.coinsEarned,
                lifetimeLabel = formatLifetime(summary.survivalTime),
                defeated = summary.kills,
                experience = summary.xpEarned,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Bottom-Center Action Button: Restart
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .minimumInteractiveComponentSize()
                .width(if (isShort) 176.dp else 206.dp)
                .height(if (isShort) 60.dp else 68.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable {
                    clickSfx()
                    onBoostedRestart()
                }
                .testTag("play_again_button"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.btn_ui_restart),
                contentDescription = "Restart",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        ArcadeIconButton(
            icon = Icons.Rounded.Home,
            contentDescription = "Main Menu",
            bgColor = CardBg,
            tint = GoldPrimary,
            borderColor = GoldTrim,
            tag = "death_leave_button",
            onClick = onLeave,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(10f)
                .padding(top = 2.dp, end = 2.dp)
        )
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
            if (collected > 0) {
                OutcomeStatPill(
                    label = "Collected:",
                    value = "$collected coins",
                    showCoin = true,
                    modifier = Modifier.weight(1f)
                )
            }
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
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(CardBg, CardBgBottom)))
            .border(1.8.dp, BevelRimHighlight.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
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
