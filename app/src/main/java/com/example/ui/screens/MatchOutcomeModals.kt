package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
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
 * Uses a two-column layout on landscape viewports so the entire screen fits without scrolling.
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
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 520.dp
        val isShort = maxHeight < 370.dp

        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isWide) 680.dp else 440.dp)
        ) {
            if (isWide) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioDisplayTitle(
                            text = "Last chance",
                            fontSize = 25.sp,
                            color = GoldPrimary
                        )
                        Text(
                            text = "Don't lose your progress",
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 13.5.sp,
                            color = WarmWhite
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Column: Countdown Timer + Rank & Score
                        Column(
                            modifier = Modifier.weight(0.78f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReviveCountdownRing(
                                countdownSec = countdownSec,
                                countdownProgress = countdownProgress,
                                ringSize = if (isShort) 82.dp else 94.dp
                            )
                            RankAndScoreRow(
                                rank = snapshot.rank,
                                score = snapshot.score,
                                compact = true
                            )
                        }

                        // Right Column: Stats + Revive Actions + Skip
                        Column(
                            modifier = Modifier.weight(1.22f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatsPillGrid2x2(
                                collected = snapshot.coinsCollected,
                                lifetimeLabel = formatLifetime(snapshot.lifetimeSeconds),
                                defeated = snapshot.defeated,
                                experience = snapshot.experience,
                                modifier = Modifier.fillMaxWidth()
                            )

                            ReviveActionButtonsRow(
                                reviveCost = snapshot.reviveCost,
                                canAfford = canAfford,
                                buttonHeight = 48.dp,
                                onReviveCoins = onReviveCoins,
                                onReviveAd = onReviveAd
                            )

                            SkipReviveLink(
                                onClick = {
                                    clickSfx()
                                    onSkip()
                                }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        StudioDisplayTitle(
                            text = "Last chance",
                            fontSize = 26.sp,
                            color = GoldPrimary
                        )
                        Text(
                            text = "Don't lose your progress",
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 13.sp,
                            color = WarmWhite
                        )
                    }

                    ReviveCountdownRing(
                        countdownSec = countdownSec,
                        countdownProgress = countdownProgress,
                        ringSize = 84.dp
                    )

                    RankAndScoreRow(
                        rank = snapshot.rank,
                        score = snapshot.score,
                        compact = false
                    )

                    StatsPillGrid2x2(
                        collected = snapshot.coinsCollected,
                        lifetimeLabel = formatLifetime(snapshot.lifetimeSeconds),
                        defeated = snapshot.defeated,
                        experience = snapshot.experience,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ReviveActionButtonsRow(
                        reviveCost = snapshot.reviveCost,
                        canAfford = canAfford,
                        buttonHeight = 50.dp,
                        onReviveCoins = onReviveCoins,
                        onReviveAd = onReviveAd
                    )

                    SkipReviveLink(
                        onClick = {
                            clickSfx()
                            onSkip()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviveCountdownRing(
    countdownSec: Int,
    countdownProgress: Float,
    ringSize: Dp
) {
    Box(
        modifier = Modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 8.dp.toPx()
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
            fontSize = if (ringSize < 88.dp) 32.sp else 38.sp,
            color = GoldPrimary
        )
    }
}

@Composable
private fun RankAndScoreRow(
    rank: Int,
    score: Int,
    compact: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 16.dp else 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ui_crown_rank),
                contentDescription = "Rank",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compact) 22.dp else 26.dp)
            )
            Text(
                text = "#$rank",
                fontFamily = AlfaSlabOneFontFamily,
                fontSize = if (compact) 17.sp else 20.sp,
                color = GoldPrimary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Colorize,
                contentDescription = "Score",
                tint = TealAccent,
                modifier = Modifier.size(if (compact) 20.dp else 24.dp)
            )
            Text(
                text = "%,d".format(score),
                fontFamily = AlfaSlabOneFontFamily,
                fontSize = if (compact) 17.sp else 20.sp,
                color = WarmWhite
            )
        }
    }
}

@Composable
private fun ReviveActionButtonsRow(
    reviveCost: Int,
    canAfford: Boolean,
    buttonHeight: Dp,
    onReviveCoins: () -> Unit,
    onReviveAd: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                .height(buttonHeight)
        ) {
            GoldCoinDot(size = 19.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$reviveCost",
                fontFamily = AlfaSlabOneFontFamily,
                fontSize = 17.sp,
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
                .height(buttonHeight)
        ) {
            Icon(
                imageVector = Icons.Rounded.OndemandVideo,
                contentDescription = "Watch Ad to Revive",
                tint = EmeraldDarkText,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

@Composable
private fun SkipReviveLink(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("last_chance_skip_button"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No, thanks",
            fontFamily = PoetsenOneFontFamily,
            fontSize = 13.5.sp,
            color = MutedSlate,
            textDecoration = TextDecoration.Underline,
            maxLines = 1
        )
    }
}

/**
 * Final death "Result" screen inside a beveled slate-blue & gold-trimmed frame
 * featuring glowing rotating rays behind our generated 2D cartoon gold Trophy & Crown badge.
 * Uses a two-column layout on landscape screens so everything fits without scrolling.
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
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 520.dp
        val isShort = maxHeight < 370.dp

        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isWide) 700.dp else 440.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                val homeClickSfx = LocalClickSound.current
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(10f)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            homeClickSfx()
                            onLeave()
                        }
                        .testTag("death_leave_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(CardBg)
                            .border(1.5.dp, GoldTrim, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Main Menu",
                            tint = GoldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (isWide) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioDisplayTitle(
                            text = if (summary.victory) "Victory" else "Result",
                            fontSize = if (isShort) 25.sp else 29.sp,
                            color = GoldPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left Column: Rotating Rays Trophy + Score & Bonus Pills
                            Column(
                                modifier = Modifier.weight(0.84f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TrophySpotlightBadge(
                                    rayAngle = rayAngle,
                                    finalRank = finalRank,
                                    trophyBoxSize = if (isShort) 108.dp else 124.dp
                                )
                                ResultScoreAndCoinsRow(
                                    score = summary.score,
                                    coinsEarned = summary.coinsEarned,
                                    compact = true
                                )
                            }

                            // Right Column: 2x2 Stats Grid + Restart Action Button
                            Column(
                                modifier = Modifier.weight(1.16f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatsPillGrid2x2(
                                    collected = summary.coinsEarned,
                                    lifetimeLabel = formatLifetime(summary.survivalTime),
                                    defeated = summary.kills,
                                    experience = summary.xpEarned,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                RestartImageButton(
                                    width = if (isShort) 184.dp else 206.dp,
                                    height = if (isShort) 56.dp else 64.dp,
                                    onClick = {
                                        clickSfx()
                                        onBoostedRestart()
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioDisplayTitle(
                            text = if (summary.victory) "Victory" else "Result",
                            fontSize = 27.sp,
                            color = GoldPrimary
                        )

                        TrophySpotlightBadge(
                            rayAngle = rayAngle,
                            finalRank = finalRank,
                            trophyBoxSize = 112.dp
                        )

                        ResultScoreAndCoinsRow(
                            score = summary.score,
                            coinsEarned = summary.coinsEarned,
                            compact = false
                        )

                        StatsPillGrid2x2(
                            collected = summary.coinsEarned,
                            lifetimeLabel = formatLifetime(summary.survivalTime),
                            defeated = summary.kills,
                            experience = summary.xpEarned,
                            modifier = Modifier.fillMaxWidth()
                        )

                        RestartImageButton(
                            width = 196.dp,
                            height = 60.dp,
                            onClick = {
                                clickSfx()
                                onBoostedRestart()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrophySpotlightBadge(
    rayAngle: Float,
    finalRank: Int,
    trophyBoxSize: Dp
) {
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
            modifier = Modifier.size(trophyBoxSize * 0.80f)
        )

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
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "#$finalRank",
                fontFamily = AlfaSlabOneFontFamily,
                fontSize = 14.sp,
                color = GoldPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ResultScoreAndCoinsRow(
    score: Int,
    coinsEarned: Int,
    compact: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(WellBg)
                .border(2.dp, BevelRimHighlight, RoundedCornerShape(999.dp))
                .padding(horizontal = 13.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Colorize,
                contentDescription = "Final Score",
                tint = TealAccent,
                modifier = Modifier.size(if (compact) 17.dp else 19.dp)
            )
            Text(
                text = "%,d".format(score),
                fontFamily = AlfaSlabOneFontFamily,
                fontSize = if (compact) 16.sp else 18.sp,
                color = WarmWhite,
                maxLines = 1
            )
        }

        if (coinsEarned > 0) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)))
                    .border(2.dp, GoldTrim, RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                GoldCoinDot(size = 16.dp)
                Text(
                    text = "+%,d".format(coinsEarned),
                    fontFamily = AlfaSlabOneFontFamily,
                    fontSize = if (compact) 14.sp else 16.sp,
                    color = GoldPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RestartImageButton(
    width: Dp,
    height: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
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
                    label = "Collection:",
                    value = "$collected",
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
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = PoetsenOneFontFamily,
            fontSize = 12.5.sp,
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
                fontSize = 13.5.sp,
                color = GoldPrimary,
                maxLines = 1
            )
        }
    }
}
