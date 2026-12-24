package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.engine.BladePhysics
import com.example.engine.LocalSimulation
import com.example.engine.SimEvents
import com.example.engine.SpriteAtlasManager
import com.example.model.CustomFaceConfig
import kotlin.math.hypot
import kotlin.math.min

/**
 * Locked 60 FPS Canvas host with zero camera shake, smooth logarithmic zoom-out,
 * floating virtual joystick (right side), and optional boost/dash zone (left side).
 */
@Composable
fun ArenaCanvas(
    simulation: LocalSimulation,
    atlas: SpriteAtlasManager,
    localCustomFace: CustomFaceConfig,
    isDemo: Boolean,
    paused: Boolean,
    reducedParticles: Boolean,
    tileId: String = "purple_marble",
    coinStyleId: String = "classic_gold",
    propId: String = "none_props",
    fixedJoystick: Boolean = false,
    onStepEvents: (SimEvents) -> Unit = {},
    onHudFrame: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val joyMaxRadiusPx = with(density) { 54.dp.toPx() }
    val joyThumbRadiusPx = with(density) { 21.dp.toPx() }
    val joyDeadzonePx = with(density) { 4.dp.toPx() }

    val drawers = remember(atlas, context) { ArenaDrawers(atlas, context) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var camX by remember { mutableFloatStateOf(0f) }
    var camY by remember { mutableFloatStateOf(0f) }
    var camZoom by remember { mutableFloatStateOf(1f) }

    // Floating virtual joystick state (right side) & boost touch state (left side)
    var joyOrigin by remember { mutableStateOf<Offset?>(null) }
    var joyThumb by remember { mutableStateOf<Offset?>(null) }
    var leftTouchPos by remember { mutableStateOf<Offset?>(null) }
    var lastLeftTapMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(simulation, isDemo, paused) {
        var lastNanos = 0L
        var hudAccum = 0f
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val rawDt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos

                if (!paused) {
                    val events = simulation.step(rawDt)
                    if (!isDemo && (
                            events.sounds.isNotEmpty() ||
                                events.banners.isNotEmpty() ||
                                events.killFeed.isNotEmpty() ||
                                events.killConfirm != null ||
                                events.killerSpotlight != null ||
                                events.matchSummary != null ||
                                events.respawnRequested
                            )
                    ) {
                        onStepEvents(events)
                    }

                    val localPlayer = simulation.findLocalPlayer()
                    val target = if (localPlayer != null && !localPlayer.alive && !isDemo) {
                        simulation.players.firstOrNull { it.id == simulation.lastKillerId && it.alive }
                            ?: localPlayer
                    } else {
                        localPlayer ?: simulation.players.firstOrNull { it.alive }
                    }
                    if (target != null) {
                        val posLerp = min(1f, (if (localPlayer?.alive == false) 5.5f else 10f) * rawDt)
                        val leadX = if (isDemo) target.x else target.x + target.vx * 0.12f
                        val leadY = if (isDemo) target.y else target.y + target.vy * 0.12f
                        camX += (leadX - camX) * posLerp
                        camY += (leadY - camY) * posLerp

                        // Smooth logarithmic outward zoom as player's single-ring radius grows
                        val boostZoomFactor = if (!isDemo && simulation.boostZoomTimer > 0f) 0.80f else 1.0f
                        val targetZoom = BladePhysics.computeTargetCameraZoom(target, isDemo) * boostZoomFactor
                        camZoom += (targetZoom - camZoom) * min(1f, 3.6f * rawDt)
                    }

                    if (!isDemo) {
                        hudAccum += rawDt
                        if (hudAccum >= 0.055f) {
                            hudAccum = 0f
                            onHudFrame()
                        }
                    }
                    frameTick++
                }
            }
        }
    }

    DisposableEffect(simulation) {
        onDispose {
            simulation.inputBoosting = false
            simulation.inputDirX = 0f
            simulation.inputDirY = 0f
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val rightZoneStartPx = with(density) { (maxWidth * 0.45f).toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val viewportBaseScale = (min(size.width, size.height) / 620f).coerceIn(0.75f, 2.0f)
            val effectiveZoom = camZoom * viewportBaseScale

            drawIntoCanvas { canvas ->
                drawers.drawWorld(
                    canvas = canvas.nativeCanvas,
                    sim = simulation,
                    width = size.width,
                    height = size.height,
                    camX = camX,
                    camY = camY,
                    zoom = effectiveZoom,
                    localCustomFace = localCustomFace,
                    reducedParticles = reducedParticles,
                    tileId = tileId,
                    coinStyleId = coinStyleId,
                    propId = propId
                )
            }

            // Left-side Boost touch indicator with live finite Nitro gauge arc
            if (!isDemo) {
                val lp = leftTouchPos
                if (lp != null) {
                    val localPlayer = simulation.findLocalPlayer()
                    val energyFrac = ((localPlayer?.boostEnergy ?: 100f) / 100f).coerceIn(0f, 1f)
                    val exhausted = localPlayer?.boostExhausted == true
                    val rPx = with(density) { 40.dp.toPx() }
                    val ringStroke = with(density) { 3.dp.toPx() }
                    val arcColor = if (exhausted) Color(0xFF94A3B8).copy(alpha = 0.55f) else Color(0xFFFB923C).copy(alpha = 0.78f)
                    drawCircle(
                        color = arcColor.copy(alpha = 0.10f),
                        radius = rPx,
                        center = lp
                    )
                    drawCircle(
                        color = arcColor.copy(alpha = 0.18f),
                        radius = rPx,
                        center = lp,
                        style = Stroke(width = ringStroke)
                    )
                    if (energyFrac > 0.01f) {
                        drawArc(
                            color = arcColor,
                            startAngle = -90f,
                            sweepAngle = 360f * energyFrac,
                            useCenter = false,
                            topLeft = Offset(lp.x - rPx, lp.y - rPx),
                            size = Size(rPx * 2f, rPx * 2f),
                            style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                        )
                    }
                }

                // Responsive floating virtual joystick: clean orange ring outline + solid orange inner dot
                val origin = joyOrigin
                val thumb = joyThumb
                if (origin != null && thumb != null) {
                    val ringStroke = with(density) { 2.8.dp.toPx() }
                    drawCircle(
                        color = Color(0xFFFF8E2B).copy(alpha = 0.14f),
                        radius = joyMaxRadiusPx,
                        center = origin
                    )
                    drawCircle(
                        color = Color(0xFFFF8E2B).copy(alpha = 0.85f),
                        radius = joyMaxRadiusPx,
                        center = origin,
                        style = Stroke(width = ringStroke)
                    )
                    drawCircle(
                        color = Color(0xFFFF8E2B).copy(alpha = 0.92f),
                        radius = joyThumbRadiusPx,
                        center = thumb
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.35f),
                        radius = joyThumbRadiusPx * 0.42f,
                        center = Offset(thumb.x - joyThumbRadiusPx * 0.18f, thumb.y - joyThumbRadiusPx * 0.18f)
                    )
                }
            }
        }

        // Independent multi-touch zones: Left = hold Boost / double-tap Dash; Right = Floating Joystick
        if (!isDemo) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .pointerInput(simulation) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val pointerId = down.id
                                val nowMs = down.uptimeMillis
                                val isDoubleTap = (nowMs - lastLeftTapMs) in 1L..320L
                                lastLeftTapMs = if (isDoubleTap) 0L else nowMs

                                leftTouchPos = down.position
                                simulation.inputBoosting = true
                                if (isDoubleTap) {
                                    simulation.triggerDash()
                                }
                                down.consume()

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (!change.pressed) break
                                        leftTouchPos = change.position
                                        change.consume()
                                    }
                                } finally {
                                    leftTouchPos = null
                                    simulation.inputBoosting = false
                                }
                            }
                        }
                )

                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .pointerInput(simulation, joyMaxRadiusPx, rightZoneStartPx, fixedJoystick) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val pointerId = down.id
                                val fixedOrigin = Offset(
                                    x = size.width.toFloat() + rightZoneStartPx - with(density) { 96.dp.toPx() },
                                    y = size.height.toFloat() - with(density) { 78.dp.toPx() }
                                )
                                val origin = if (fixedJoystick) {
                                    fixedOrigin
                                } else {
                                    Offset(down.position.x + rightZoneStartPx, down.position.y)
                                }
                                joyOrigin = origin
                                joyThumb = origin
                                down.consume()

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (!change.pressed) break
                                        val globalPos = Offset(change.position.x + rightZoneStartPx, change.position.y)
                                        val dx = globalPos.x - origin.x
                                        val dy = globalPos.y - origin.y
                                        val dist = hypot(dx, dy)
                                        if (dist > joyDeadzonePx) {
                                            val clamped = min(dist, joyMaxRadiusPx)
                                            val nx = dx / dist
                                            val ny = dy / dist
                                            joyThumb = Offset(origin.x + nx * clamped, origin.y + ny * clamped)
                                            simulation.inputDirX = nx
                                            simulation.inputDirY = ny
                                        } else {
                                            joyThumb = origin
                                            simulation.inputDirX = 0f
                                            simulation.inputDirY = 0f
                                        }
                                        change.consume()
                                    }
                                } finally {
                                    joyOrigin = null
                                    joyThumb = null
                                    simulation.inputDirX = 0f
                                    simulation.inputDirY = 0f
                                }
                            }
                        }
                )
            }
        }
    }
}
