package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LoadingCountdownState
import com.example.R
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ArenaLaunchTips = listOf(
    "Drift boosts blade power & strips higher-level foes.",
    "Collect swords to grow your ring and reach equally.",
    "After 3:00 respawns shut off — last survivor wins!"
)

@Composable
fun MatchLoadingOverlay(loadingState: LoadingCountdownState) {
    val cd = loadingState.countdownLabel
    val accentTarget = when (cd) {
        "3" -> TealAccent
        "2" -> GoldPrimary
        "1" -> ArcadeOrangeTop
        "GO!", "FIGHT!" -> EmeraldTop
        else -> GoldPrimary
    }
    val accentSecondary = when (cd) {
        "3" -> TealDeep
        "2" -> GoldAmber
        "1" -> ArcadeOrangeBottom
        "GO!", "FIGHT!" -> EmeraldBottom
        else -> GoldAmber
    }
    val accent by animateColorAsState(
        targetValue = accentTarget,
        animationSpec = tween(220),
        label = "launch_accent"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (loadingState.progress / 100f).coerceIn(0f, 1f),
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "launch_progress"
    )

    val infinite = rememberInfiniteTransition(label = "launch_rings")
    val raySpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "ray_spin"
    )
    val fastSpin by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "spinner_arc"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "core_pulse"
    )
    val shimmerX by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "bar_shimmer"
    )

    val waveProgress = remember { Animatable(1f) }
    val beatArcSweep = remember { Animatable(1f) }
    LaunchedEffect(cd) {
        if (cd != null) {
            waveProgress.snapTo(0f)
            waveProgress.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(cd) {
        if (cd != null && cd != "GO!" && cd != "FIGHT!") {
            beatArcSweep.snapTo(1f)
            beatArcSweep.animateTo(0f, tween(620, easing = LinearEasing))
        } else if (cd == "GO!" || cd == "FIGHT!") {
            beatArcSweep.snapTo(1f)
        }
    }

    val tipIndex = remember(loadingState.active) {
        ((System.currentTimeMillis() / 1000L) % ArenaLaunchTips.size).toInt()
    }
    val subCaption = when (cd) {
        "3" -> "GET READY!"
        "2" -> "BLADES UP..."
        "1" -> "LOCK IN!"
        "GO!", "FIGHT!" -> "BATTLE LIVE!"
        else -> "PREPARING ARENA..."
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(PanelBgTop, PanelBgMid, ComicDeepShadow)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 410.dp
        val ringDiameter = if (isShort) 142.dp else 184.dp
        val tip = ArenaLaunchTips[tipIndex]

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.50f)
            val maxR = size.maxDimension * 0.56f
            val rayCount = 12
            rotate(degrees = raySpin, pivot = center) {
                for (i in 0 until rayCount) {
                    val a1 = (i * (360f / rayCount)) * (PI.toFloat() / 180f)
                    val a2 = a1 + 0.20f
                    val path = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(center.x + cos(a1) * maxR, center.y + sin(a1) * maxR)
                        lineTo(center.x + cos(a2) * maxR, center.y + sin(a2) * maxR)
                        close()
                    }
                    drawPath(path, color = BevelRimHighlight.copy(alpha = 0.08f))
                }
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = if (cd == "GO!" || cd == "FIGHT!") 0.28f else 0.16f), Color.Transparent),
                    center = center,
                    radius = ringDiameter.toPx() * 1.15f
                ),
                radius = ringDiameter.toPx() * 1.15f,
                center = center
            )

            if (cd != null && waveProgress.value < 0.99f) {
                val wp = waveProgress.value
                val baseR = ringDiameter.toPx() * 0.5f
                drawCircle(
                    color = accent.copy(alpha = (1f - wp) * 0.72f),
                    radius = baseR * (0.95f + wp * 1.1f),
                    center = center,
                    style = Stroke(width = (1f - wp) * 9f + 2f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = if (isShort) 10.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header: BLADE FIGHT.io Logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isShort) 4.dp else 8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bladefight_logo),
                    contentDescription = "BladeFight.io",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(if (isShort) 66.dp else 88.dp)
                )
            }

            // Centerpiece Beveled Slate-Blue & Gold-Trimmed Medallion Countdown
            Box(
                modifier = Modifier.size(ringDiameter),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeArc = 9.dp.toPx()
                    val rOuter = size.minDimension * 0.5f - 2.dp.toPx()
                    val rArc = rOuter - 8.dp.toPx()
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)

                    drawCircle(color = ComicInk, radius = rOuter, center = c)
                    drawCircle(
                        color = GoldTrim,
                        radius = rOuter - 2.5.dp.toPx(),
                        center = c,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.verticalGradient(listOf(PanelBgTop, PanelBgBottom)),
                        radius = rOuter - 4.dp.toPx(),
                        center = c
                    )
                    drawCircle(
                        color = WellBg,
                        radius = rArc,
                        center = c,
                        style = Stroke(width = strokeArc)
                    )
                    val arcTopLeft = Offset(c.x - rArc, c.y - rArc)
                    val arcSize = Size(rArc * 2f, rArc * 2f)
                    if (cd != null) {
                        val sweep = 360f * beatArcSweep.value
                        drawArc(
                            brush = Brush.sweepGradient(listOf(accentSecondary, accent, accentSecondary)),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeArc, cap = StrokeCap.Round)
                        )
                    } else {
                        drawArc(
                            color = accent,
                            startAngle = fastSpin,
                            sweepAngle = 115f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeArc, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AnimatedContent(
                        targetState = cd,
                        transitionSpec = {
                            (scaleIn(
                                initialScale = 1.55f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeIn(tween(110))) togetherWith (
                                scaleOut(targetScale = 0.58f, animationSpec = tween(130)) + fadeOut(tween(110))
                                )
                        },
                        label = "countdown_digit"
                    ) { label ->
                        if (label != null) {
                            val isGo = label == "GO!" || label == "FIGHT!"
                            val textSize = when {
                                isGo && isShort -> 26.sp
                                isGo -> 34.sp
                                isShort -> 54.sp
                                else -> 70.sp
                            }
                            StudioDisplayTitle(
                                text = label,
                                fontSize = textSize,
                                color = if (isGo) EmeraldTop else GoldPrimary
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(if (isShort) 48.dp else 60.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary.copy(alpha = 0.18f * pulse))
                                    .border(2.dp, GoldTrim.copy(alpha = 0.78f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_ui_bolt_boost),
                                    contentDescription = "Loading Arena",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(if (isShort) 30.dp else 38.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = subCaption,
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = if (isShort) 9.5.sp else 11.sp,
                        color = WarmWhite.copy(alpha = 0.92f),
                        maxLines = 1
                    )
                }
            }

            // Bottom Progress Bar & Tip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isShort) 5.dp else 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = loadingState.stage.uppercase(),
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 11.5.sp,
                        color = WarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${loadingState.progress}%",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = 13.sp,
                        color = GoldPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(15.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(WellBg)
                        .border(2.2.dp, GoldTrim.copy(alpha = 0.85f), CircleShape)
                        .padding(2.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress.coerceIn(0.04f, 1f))
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(accentSecondary, accent)))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width * shimmerX
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                                    startX = cx - 48f,
                                    endX = cx + 48f
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(PanelBgTop.copy(alpha = 0.96f), WellBg.copy(alpha = 0.96f))))
                        .border(2.dp, GoldTrim.copy(alpha = 0.88f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(GoldPrimary)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = "Tip",
                            tint = GoldDarkText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "TIP",
                            fontFamily = AlfaSlabOneFontFamily,
                            fontSize = 10.sp,
                            color = GoldDarkText,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = tip,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        color = WarmWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
