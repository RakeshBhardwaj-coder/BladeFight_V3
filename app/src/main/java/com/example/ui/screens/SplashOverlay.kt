package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BevelRimHighlight
import com.example.ui.theme.ComicDeepShadow
import com.example.ui.theme.ComicInk
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldTrim
import com.example.ui.theme.PanelBgMid
import com.example.ui.theme.PanelBgTop
import com.example.ui.theme.SkyTop
import com.example.ui.theme.WellBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashOverlay(
    onFinished: () -> Unit,
    durationMs: Long = 1650L
) {
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0.08f) }
    val finishedCalled = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    fun finishOnce() {
        if (finishedCalled.compareAndSet(false, true)) {
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            barProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMs.toInt().coerceAtLeast(400), easing = FastOutSlowInEasing)
            )
        }
        delay(durationMs)
        finishOnce()
    }

    val infinite = rememberInfiniteTransition(label = "splash_fx")
    val raySpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
        label = "splash_rays"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splash_glow"
    )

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
                onClick = {
                    if (barProgress.value >= 0.25f) {
                        finishOnce()
                    }
                }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 410.dp
        val isCompactWidth = maxWidth < 680.dp
        val maxLogoHeight = if (isShort) 172.dp else 246.dp
        val maxLogoWidth = if (isCompactWidth) 290.dp else 420.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.46f)
            val maxR = size.maxDimension * 0.62f
            val rayCount = 14
            rotate(degrees = raySpin, pivot = center) {
                for (i in 0 until rayCount) {
                    val a1 = (i * (360f / rayCount)) * (PI.toFloat() / 180f)
                    val a2 = a1 + 0.16f
                    val path = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(center.x + cos(a1) * maxR, center.y + sin(a1) * maxR)
                        lineTo(center.x + cos(a2) * maxR, center.y + sin(a2) * maxR)
                        close()
                    }
                    drawPath(path, color = BevelRimHighlight.copy(alpha = 0.08f))
                }
            }

            val glowRadius = size.minDimension * 0.42f * glowPulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SkyTop.copy(alpha = 0.28f),
                        GoldPrimary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.bladefight_logo),
                contentDescription = "BladeFight.io",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = maxLogoWidth)
                    .heightIn(max = maxLogoHeight)
                    .aspectRatio(697f / 420f, matchHeightConstraintsFirst = isShort)
                    .alpha(logoAlpha.value)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
                    .testTag("splash_logo")
            )

            Spacer(modifier = Modifier.height(if (isShort) 14.dp else 22.dp))

            // Slim gold-trimmed arcade launch bar
            Box(
                modifier = Modifier
                    .width(if (isCompactWidth) 170.dp else 220.dp)
                    .height(9.dp)
                    .clip(CircleShape)
                    .background(WellBg.copy(alpha = 0.92f))
                    .border(1.5.dp, ComicInk, CircleShape)
                    .padding(1.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(barProgress.value.coerceIn(0.04f, 1f))
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(SkyTop, GoldPrimary, GoldTrim)
                            )
                        )
                )
            }
        }
    }
}
