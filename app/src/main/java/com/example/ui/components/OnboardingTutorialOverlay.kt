package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModal
import com.example.model.PlayerProfile
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val LocalRegisterTutorialTarget = compositionLocalOf<(String, Rect) -> Unit> { { _, _ -> } }

fun Modifier.tutorialTarget(key: String): Modifier = composed {
    val register = LocalRegisterTutorialTarget.current
    onGloballyPositioned { coords ->
        if (coords.isAttached) {
            register(key, coords.boundsInRoot())
        }
    }
}

enum class HandGestureMode {
    TAP,
    DOUBLE_TAP,
    HOLD,
    DRAG_CIRCLE
}

private data class MenuTutorialPrompt(
    val targetKey: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val accent: Color
)

@Composable
fun MenuTutorialOverlay(
    profile: PlayerProfile,
    activeModal: ActiveModal?,
    loadingActive: Boolean,
    targets: Map<String, Rect>,
    onSkip: () -> Unit
) {
    if (profile.tutorialCompleted || loadingActive) return

    val prompt = when (profile.tutorialStep) {
        PlayerProfile.TUTORIAL_PLAY_FIRST_MATCH -> if (activeModal == null) {
            MenuTutorialPrompt(
                targetKey = "play_button",
                badge = "STEP 1 OF 4",
                title = "Play Your First Battle",
                subtitle = "Tap PLAY! to learn movement, Nitro & Drift",
                accent = GoldPrimary
            )
        } else null

        PlayerProfile.TUTORIAL_LOGIN -> when (activeModal) {
            null -> MenuTutorialPrompt(
                targetKey = "profile_level_button",
                badge = "STEP 2 OF 4",
                title = "Claim +200 Coin Bonus",
                subtitle = "Tap your Profile badge to sign in",
                accent = EmeraldTop
            )
            ActiveModal.ACCOUNT -> MenuTutorialPrompt(
                targetKey = "profile_login_button",
                badge = "LOGIN BONUS",
                title = "Tap Sign In",
                subtitle = "Get +200 Coins instantly!",
                accent = EmeraldTop
            )
            else -> null
        }

        PlayerProfile.TUTORIAL_COLLECT_DAY1 -> when (activeModal) {
            null -> MenuTutorialPrompt(
                targetKey = "daily_rewards_button",
                badge = "STEP 3 OF 4",
                title = "Collect Day 1 Prize",
                subtitle = "Tap the Gift icon for your daily reward",
                accent = GoldPrimary
            )
            ActiveModal.DAILY_REWARDS -> MenuTutorialPrompt(
                targetKey = "daily_claim_button",
                badge = "DAY 1 GIFT",
                title = "Claim +200 Coins",
                subtitle = "Tap Claim to start your 7-day streak!",
                accent = GoldPrimary
            )
            else -> null
        }

        PlayerProfile.TUTORIAL_SELECT_ARENA,
        PlayerProfile.TUTORIAL_PLAY_READY -> if (activeModal == null) {
            MenuTutorialPrompt(
                targetKey = "play_button",
                badge = "FINAL STEP",
                title = "Enter the Battle!",
                subtitle = "Everything is ready — tap PLAY!",
                accent = GoldPrimary
            )
        } else null

        else -> null
    } ?: return

    val targetRect = targets[prompt.targetKey] ?: return
    if (targetRect.width <= 1f || targetRect.height <= 1f) return

    val density = LocalDensity.current
    val inf = rememberInfiniteTransition(label = "menu_hand_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }

        // Non-blocking highlight ring around the exact target control
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 5.dp.toPx()
            val expand = pulse * 10.dp.toPx()
            drawRoundRect(
                color = prompt.accent.copy(alpha = (1f - pulse) * 0.85f),
                topLeft = Offset(targetRect.left - pad - expand, targetRect.top - pad - expand),
                size = Size(targetRect.width + (pad + expand) * 2f, targetRect.height + (pad + expand) * 2f),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
            drawRoundRect(
                color = prompt.accent,
                topLeft = Offset(targetRect.left - pad, targetRect.top - pad),
                size = Size(targetRect.width + pad * 2f, targetRect.height + pad * 2f),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }

        // Animated pointing hand anchored cleanly to target center
        val handSize = 68.dp
        val handSizePx = with(density) { handSize.toPx() }
        val tipOffsetX = handSizePx * 0.28f
        val tipOffsetY = handSizePx * 0.18f
        val handX = (targetRect.center.x - tipOffsetX).roundToInt().coerceIn(0, (rootWidthPx - handSizePx).roundToInt().coerceAtLeast(0))
        val handY = (targetRect.center.y - tipOffsetY).roundToInt().coerceIn(0, (rootHeightPx - handSizePx).roundToInt().coerceAtLeast(0))

        AnimatedTutorialHand(
            mode = HandGestureMode.TAP,
            accentColor = prompt.accent,
            modifier = Modifier
                .offset { IntOffset(handX, handY) }
                .size(handSize)
        )

        // Instruction banner positioned away from the highlighted button (top or bottom half)
        val targetInUpperHalf = targetRect.center.y < rootHeightPx * 0.48f
        TutorialCalloutPill(
            badge = prompt.badge,
            title = prompt.title,
            subtitle = prompt.subtitle,
            accent = prompt.accent,
            onSkip = onSkip,
            modifier = Modifier
                .align(if (targetInUpperHalf) Alignment.BottomCenter else Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .widthIn(max = 430.dp)
        )
    }
}

@Composable
fun InGameControlTutorialOverlay(
    stage: Int,
    onSkip: () -> Unit
) {
    if (stage > 3) return

    val prompt = when (stage) {
        0 -> MenuTutorialPrompt("", "1/3 · MOVE", "Move Your Fighter", "Drag anywhere on the right side to steer", EmeraldTop)
        1 -> MenuTutorialPrompt("", "2/3 · NITRO", "One-Tap Nitro", "Tap & hold the left Nitro side while moving", GoldPrimary)
        2 -> MenuTutorialPrompt("", "3/3 · DRIFT", "Double-Tap Drift", "Double-tap the left side to dash & parry!", SkyTop)
        else -> MenuTutorialPrompt("", "CONTROLS MASTERED!", "Win Your First Match", "Collect blades, bank at 300 coins & defeat foes!", EmeraldTop)
    }
    val (_, badge, title, subtitle, accent) = prompt

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val isCompact = maxWidth < 500.dp

        // Non-blocking top-center prompt pill with Skip
        TutorialCalloutPill(
            badge = badge,
            title = title,
            subtitle = subtitle,
            accent = accent,
            onSkip = onSkip,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isCompact) 86.dp else 48.dp)
                .widthIn(max = 420.dp)
        )

        when (stage) {
            0 -> {
                // Drag / circle joystick hand on right side
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = if (isCompact) 36.dp else 72.dp, bottom = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedTutorialHand(
                        mode = HandGestureMode.DRAG_CIRCLE,
                        accentColor = EmeraldTop,
                        modifier = Modifier.size(96.dp)
                    )
                    Text(
                        text = "DRAG TO MOVE",
                        fontFamily = FredokaFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldTop,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0B111E))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            1 -> {
                // Hold Nitro hand on bottom-left gauge
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 24.dp, bottom = 68.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedTutorialHand(
                        mode = HandGestureMode.HOLD,
                        accentColor = GoldPrimary,
                        modifier = Modifier.size(76.dp)
                    )
                    Text(
                        text = "HOLD NITRO",
                        fontFamily = FredokaFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0B111E))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            2 -> {
                // Double-tap Drift hand on bottom-left gauge
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 24.dp, bottom = 68.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedTutorialHand(
                        mode = HandGestureMode.DOUBLE_TAP,
                        accentColor = SkyTop,
                        modifier = Modifier.size(76.dp)
                    )
                    Text(
                        text = "DOUBLE-TAP DRIFT",
                        fontFamily = FredokaFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkyTop,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0B111E))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorialCalloutPill(
    badge: String,
    title: String,
    subtitle: String,
    accent: Color,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(PanelBgTop.copy(alpha = 0.96f), PanelBgBottom.copy(alpha = 0.97f))))
            .border(2.5.dp, accent, RoundedCornerShape(18.dp))
            .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badge,
                        fontFamily = FredokaFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComicInk,
                        maxLines = 1
                    )
                }
                Text(
                    text = title,
                    fontFamily = FredokaFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                fontFamily = DmSansFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MutedSlate,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(WellBg)
                .border(1.5.dp, BevelRimHighlight.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .clickable(onClick = onSkip)
                .padding(horizontal = 10.dp)
                .testTag("tutorial_skip_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Skip Tutorial", tint = MutedSlate, modifier = Modifier.size(14.dp))
                Text("Skip", fontFamily = FredokaFontFamily, fontSize = 11.sp, color = MutedSlate)
            }
        }
    }
}

@Composable
fun AnimatedTutorialHand(
    mode: HandGestureMode,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "hand_anim")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    HandGestureMode.DOUBLE_TAP -> 1350
                    HandGestureMode.DRAG_CIRCLE -> 1700
                    HandGestureMode.HOLD -> 1400
                    HandGestureMode.TAP -> 950
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "hand_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        var tapOffsetX = 0f
        var tapOffsetY = 0f
        var tiltDeg = -18f
        var ripple1 = -1f
        var ripple2 = -1f
        var holdGlow = 0f

        when (mode) {
            HandGestureMode.TAP -> {
                val press = if (phase < 0.45f) sin((phase / 0.45f) * PI).toFloat() else 0f
                tapOffsetX = press * (w * 0.06f)
                tapOffsetY = press * (h * 0.08f)
                tiltDeg = -18f + press * 10f
                if (phase in 0.18f..0.75f) {
                    ripple1 = ((phase - 0.18f) / 0.57f).coerceIn(0f, 1f)
                }
            }
            HandGestureMode.DOUBLE_TAP -> {
                val tap1 = if (phase < 0.28f) sin((phase / 0.28f) * PI).toFloat() else 0f
                val tap2 = if (phase in 0.34f..0.62f) sin(((phase - 0.34f) / 0.28f) * PI).toFloat() else 0f
                val press = maxOf(tap1, tap2)
                tapOffsetX = press * (w * 0.05f)
                tapOffsetY = press * (h * 0.08f)
                tiltDeg = -18f + press * 11f
                if (phase in 0.10f..0.48f) ripple1 = ((phase - 0.10f) / 0.38f).coerceIn(0f, 1f)
                if (phase in 0.44f..0.88f) ripple2 = ((phase - 0.44f) / 0.44f).coerceIn(0f, 1f)
            }
            HandGestureMode.HOLD -> {
                val press = when {
                    phase < 0.20f -> phase / 0.20f
                    phase < 0.80f -> 1f
                    else -> 1f - (phase - 0.80f) / 0.20f
                }
                tapOffsetY = press * (h * 0.07f)
                tiltDeg = -18f + press * 8f
                holdGlow = if (phase in 0.20f..0.80f) 0.55f + 0.45f * sin(phase * 18f) else 0f
            }
            HandGestureMode.DRAG_CIRCLE -> {
                val ang = phase * (PI.toFloat() * 2f)
                val r = w * 0.22f
                tapOffsetX = cos(ang) * r
                tapOffsetY = sin(ang) * r
                tiltDeg = -14f

                // Draw joystick drag guide ring
                val cx = w * 0.34f
                val cy = h * 0.26f
                drawCircle(
                    color = accentColor.copy(alpha = 0.22f),
                    radius = r + 10.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.55f),
                    radius = 7.dp.toPx(),
                    center = Offset(cx + tapOffsetX, cy + tapOffsetY)
                )
            }
        }

        val spotCenter = Offset(w * 0.28f + tapOffsetX, h * 0.22f + tapOffsetY)

        if (holdGlow > 0f) {
            drawCircle(
                color = accentColor.copy(alpha = 0.35f * holdGlow),
                radius = w * 0.26f,
                center = spotCenter
            )
            drawCircle(
                color = accentColor,
                radius = w * 0.18f,
                center = spotCenter,
                style = Stroke(width = 3.dp.toPx())
            )
        }
        if (ripple1 >= 0f) {
            drawCircle(
                color = accentColor.copy(alpha = (1f - ripple1) * 0.9f),
                radius = (8.dp.toPx() + ripple1 * (w * 0.26f)),
                center = spotCenter,
                style = Stroke(width = 3.dp.toPx())
            )
        }
        if (ripple2 >= 0f) {
            drawCircle(
                color = Color.White.copy(alpha = (1f - ripple2) * 0.95f),
                radius = (6.dp.toPx() + ripple2 * (w * 0.30f)),
                center = spotCenter,
                style = Stroke(width = 3.dp.toPx())
            )
        }

        // Cartoon comic white gloved pointer hand
        val handCenter = Offset(w * 0.48f + tapOffsetX, h * 0.50f + tapOffsetY)
        rotate(degrees = tiltDeg, pivot = handCenter) {
            val s = w / 100f
            val handPath = Path().apply {
                // Index finger pointing up-left
                moveTo(30f * s + tapOffsetX, 16f * s + tapOffsetY)
                cubicTo(30f * s + tapOffsetX, 8f * s + tapOffsetY, 43f * s + tapOffsetX, 8f * s + tapOffsetY, 43f * s + tapOffsetX, 18f * s + tapOffsetY)
                lineTo(44f * s + tapOffsetX, 42f * s + tapOffsetY)
                // Curled fingers
                cubicTo(48f * s + tapOffsetX, 38f * s + tapOffsetY, 56f * s + tapOffsetX, 39f * s + tapOffsetY, 57f * s + tapOffsetX, 46f * s + tapOffsetY)
                cubicTo(61f * s + tapOffsetX, 42f * s + tapOffsetY, 68f * s + tapOffsetX, 43f * s + tapOffsetY, 69f * s + tapOffsetX, 50f * s + tapOffsetY)
                cubicTo(74f * s + tapOffsetX, 47f * s + tapOffsetY, 80f * s + tapOffsetX, 51f * s + tapOffsetY, 79f * s + tapOffsetX, 60f * s + tapOffsetY)
                // Palm & wrist
                cubicTo(79f * s + tapOffsetX, 74f * s + tapOffsetY, 69f * s + tapOffsetX, 82f * s + tapOffsetY, 62f * s + tapOffsetX, 86f * s + tapOffsetY)
                lineTo(36f * s + tapOffsetX, 86f * s + tapOffsetY)
                // Thumb tucked left
                cubicTo(28f * s + tapOffsetX, 76f * s + tapOffsetY, 17f * s + tapOffsetX, 62f * s + tapOffsetY, 21f * s + tapOffsetX, 52f * s + tapOffsetY)
                cubicTo(24f * s + tapOffsetX, 46f * s + tapOffsetY, 30f * s + tapOffsetX, 49f * s + tapOffsetY, 31f * s + tapOffsetX, 53f * s + tapOffsetY)
                lineTo(30f * s + tapOffsetX, 16f * s + tapOffsetY)
                close()
            }
            // Drop shadow
            drawPath(
                path = handPath,
                color = Color(0x88090D16),
                style = Stroke(width = 6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(path = handPath, color = WarmWhite)
            drawPath(
                path = handPath,
                color = ComicInk,
                style = Stroke(width = 3.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Wrist cuff accent
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(34f * s + tapOffsetX, 80f * s + tapOffsetY),
                size = Size(30f * s, 9f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s)
            )
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(34f * s + tapOffsetX, 80f * s + tapOffsetY),
                size = Size(30f * s, 9f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s),
                style = Stroke(width = 2.6f * s)
            )
        }
    }
}
