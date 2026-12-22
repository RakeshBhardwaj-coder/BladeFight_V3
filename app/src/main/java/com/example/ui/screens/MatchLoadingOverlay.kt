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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LoadingCountdownState
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ArenaLaunchTips = listOf(
    "Drift boosts blade power & strips higher-level foes.",
    "Collect infinite swords to grow your body & reach equally.",
    "After 3:00 respawns shut off — last survivor wins the arena!"
)

@Composable
fun MatchLoadingOverlay(loadingState: LoadingCountdownState) {
    val cd = loadingState.countdownLabel
    val accentTarget = when (cd) {
        "3" -> SkyTop
        "2" -> GoldPrimary
        "1" -> Color(0xFFFF5E3A)
        "GO!" -> EmeraldTop
        else -> ArcadeOrangeTop
    }
    val accentSecondary = when (cd) {
        "3" -> SkyBottom
        "2" -> GoldAmber
        "1" -> Color(0xFFE11D48)
        "GO!" -> EmeraldBottom
        else -> GoldPrimary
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
    val slowSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "outer_spin"
    )
    val fastSpin by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "spinner_arc"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "core_pulse"
    )
    val shimmerX by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "bar_shimmer"
    )

    // Shockwave burst every time the countdown beat changes
    val waveProgress = remember { Animatable(1f) }
    val beatArcSweep = remember { Animatable(1f) }
    LaunchedEffect(cd) {
        if (cd != null) {
            waveProgress.snapTo(0f)
            waveProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(cd) {
        if (cd != null && cd != "GO!") {
            beatArcSweep.snapTo(1f)
            beatArcSweep.animateTo(0f, tween(620, easing = LinearEasing))
        } else if (cd == "GO!") {
            beatArcSweep.snapTo(1f)
        }
    }

    val tipIndex = remember(loadingState.active) {
        ((System.currentTimeMillis() / 1000L) % ArenaLaunchTips.size).toInt()
    }
    val subCaption = when (cd) {
        "3" -> "LOCKING ARENA"
        "2" -> "SHARPENING BLADES"
        "1" -> "READY TO STRIKE"
        "GO!" -> "FIGHT!"
        else -> "PREPARING MATCH"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xF613203A), Color(0xFA090F1E), Color(0xFF050811))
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
        val isCompactHeight = maxHeight < 460.dp
        val ringDiameter = if (isCompactHeight) 152.dp else 198.dp
        val tip = ArenaLaunchTips[tipIndex]

        // Full-bleed atmospheric spotlight + subtle radar rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * (if (isCompactHeight) 0.48f else 0.47f))
            val maxR = size.maxDimension * 0.55f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = if (cd == "GO!") 0.28f else 0.19f), Color.Transparent),
                    center = center,
                    radius = maxR * 0.72f
                ),
                radius = maxR * 0.72f,
                center = center
            )

            // Faint precision crosshair rings
            val ringBase = ringDiameter.toPx() * 0.5f
            drawCircle(
                color = Color.White.copy(alpha = 0.045f),
                radius = ringBase * 1.48f,
                center = center,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.03f),
                radius = ringBase * 1.92f,
                center = center,
                style = Stroke(width = 1f)
            )

            // Beat shockwave ring
            if (cd != null && waveProgress.value < 0.99f) {
                val wp = waveProgress.value
                drawCircle(
                    color = accent.copy(alpha = (1f - wp) * 0.65f),
                    radius = ringBase * (0.95f + wp * 1.15f),
                    center = center,
                    style = Stroke(width = (1f - wp) * 8f + 1.5f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = if (isCompactHeight) 12.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header: Compact logo + Match Telemetry pills
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp)
            ) {
                BladeFightLogo(fontSize = if (isCompactHeight) 22.sp else 28.sp)

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = loadingState.modeLabel,
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.9.sp,
                            color = WarmWhite,
                            maxLines = 1
                        )
                    }

                    if (loadingState.mapName.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.28f))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = null,
                                tint = SubtleSlate,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = loadingState.mapName.uppercase(),
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (loadingState.fighterCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.28f))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = SubtleSlate,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${loadingState.fighterCount} FIGHTERS",
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.6.sp,
                                color = MutedSlate,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Centerpiece Animated Countdown / Loading Reactor
            Box(
                modifier = Modifier.size(ringDiameter),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeOuter = 3.dp.toPx()
                    val strokeArc = 7.dp.toPx()
                    val rOuter = size.minDimension * 0.5f - strokeOuter
                    val rArc = rOuter - 12.dp.toPx()
                    val c = Offset(size.width / 2f, size.height / 2f)

                    // Rotating tactical tick ring
                    rotate(slowSpin, pivot = c) {
                        val ticks = 24
                        for (i in 0 until ticks) {
                            val angle = (i * 360f / ticks) * (PI / 180.0)
                            val major = i % 6 == 0
                            val len = if (major) 9.dp.toPx() else 4.dp.toPx()
                            val startR = rOuter - len
                            drawLine(
                                color = if (major) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f),
                                start = Offset(c.x + cos(angle).toFloat() * startR, c.y + sin(angle).toFloat() * startR),
                                end = Offset(c.x + cos(angle).toFloat() * rOuter, c.y + sin(angle).toFloat() * rOuter),
                                strokeWidth = if (major) 2.5.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Recessed circular gauge track
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = rArc,
                        center = c,
                        style = Stroke(width = strokeArc)
                    )

                    // Inner soft glass medallion fill
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xE018243E), Color(0xEC0B1120)),
                            center = c,
                            radius = rArc - strokeArc
                        ),
                        radius = rArc - strokeArc * 0.5f,
                        center = c
                    )

                    // Active sweeping arc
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
                        // Glowing arc tip dot
                        if (sweep > 4f) {
                            val endRad = ((-90f + sweep) * PI / 180.0)
                            val tipX = c.x + cos(endRad).toFloat() * rArc
                            val tipY = c.y + sin(endRad).toFloat() * rArc
                            drawCircle(color = WarmWhite, radius = 4.dp.toPx(), center = Offset(tipX, tipY))
                            drawCircle(color = accent.copy(alpha = 0.55f), radius = 9.dp.toPx(), center = Offset(tipX, tipY))
                        }
                    } else {
                        drawArc(
                            color = accent,
                            startAngle = fastSpin,
                            sweepAngle = 105f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeArc, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = SkyTop.copy(alpha = 0.65f),
                            startAngle = fastSpin + 180f,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeArc * 0.7f, cap = StrokeCap.Round)
                        )
                    }
                }

                // Inner animated number / icon + crisp caption
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AnimatedContent(
                        targetState = cd,
                        transitionSpec = {
                            (scaleIn(
                                initialScale = 1.6f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeIn(tween(120))) togetherWith (
                                scaleOut(targetScale = 0.58f, animationSpec = tween(140)) + fadeOut(tween(120))
                                )
                        },
                        label = "countdown_digit"
                    ) { label ->
                        if (label != null) {
                            val isGo = label == "GO!"
                            Text(
                                text = label,
                                fontFamily = AlfaSlabOneFontFamily,
                                fontSize = when {
                                    isGo && isCompactHeight -> 34.sp
                                    isGo -> 46.sp
                                    isCompactHeight -> 58.sp
                                    else -> 76.sp
                                },
                                color = if (isGo) EmeraldTop else WarmWhite,
                                maxLines = 1
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(if (isCompactHeight) 52.dp else 64.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f * pulse))
                                    .border(1.5.dp, accent.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Loading Arena",
                                    tint = accent,
                                    modifier = Modifier.size(if (isCompactHeight) 30.dp else 38.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = subCaption,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactHeight) 9.5.sp else 10.5.sp,
                        letterSpacing = 1.4.sp,
                        color = accent.copy(alpha = 0.92f),
                        maxLines = 1
                    )
                }
            }

            // Bottom Progress Bar + Stage Telemetry + Tactical Tip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = loadingState.stage.uppercase(),
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.0.sp,
                        color = MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${loadingState.progress}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = accent
                    )
                }

                // Slim illuminated progress bar with moving specular highlight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A1120))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress.coerceIn(0.03f, 1f))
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

                // Compact pro tip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = GoldPrimary.copy(alpha = 0.9f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = tip,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = SubtleSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
