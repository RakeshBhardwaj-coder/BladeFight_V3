package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalClickSound = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Glossy beveled slate-blue HUD / Modal panel with rounded corners,
 * subtle inner bevel, crisp gold trim option, clean drop shadow, and flat readable center.
 */
@Composable
fun CartoonPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    bgColorTop: Color = PanelBgTop,
    bgColorBottom: Color = PanelBgBottom,
    borderColor: Color = ComicInk,
    goldTrim: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .shadow(14.dp, shape, ambientColor = ComicDeepShadow, spotColor = ComicDeepShadow)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0.0f to bgColorTop,
                    0.22f to PanelBgMid,
                    0.82f to PanelBgMid,
                    1.0f to bgColorBottom
                )
            )
            .drawWithContent {
                drawContent()
                val inset = if (goldTrim) 8f else 4f
                // Subtle top cel-bevel rim highlight
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(26f, inset),
                    end = Offset(size.width - 26f, inset),
                    strokeWidth = 3f
                )
                // Grounded bottom lip shadow
                drawLine(
                    color = ComicDeepShadow.copy(alpha = 0.45f),
                    start = Offset(18f, size.height - inset),
                    end = Offset(size.width - 18f, size.height - inset),
                    strokeWidth = 4.5f
                )
            }
            .then(
                if (goldTrim) {
                    Modifier
                        .border(3.dp, ComicInk, shape)
                        .padding(2.5.dp)
                        .border(1.8.dp, GoldTrim.copy(alpha = 0.88f), shape)
                } else {
                    Modifier.border(3.dp, borderColor, shape)
                }
            ),
        content = content
    )
}

@Composable
fun CartoonCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    bgColor: Color = CardBg,
    bgColorBottom: Color = CardBgBottom,
    borderColor: Color = ComicInk,
    goldTrim: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val activeBorder = if (goldTrim && borderColor == ComicInk) GoldTrim else borderColor
    val mod = modifier
        .shadow(6.dp, shape, ambientColor = ComicDeepShadow, spotColor = ComicDeepShadow)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(bgColor, bgColorBottom)))
        .drawWithContent {
            drawContent()
            // Crisp cel top specular line
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(14f, 3.5f),
                end = Offset(size.width - 14f, 3.5f),
                strokeWidth = 2.4f
            )
            // Bottom shadow lip
            drawLine(
                color = ComicDeepShadow.copy(alpha = 0.34f),
                start = Offset(12f, size.height - 3.5f),
                end = Offset(size.width - 12f, size.height - 3.5f),
                strokeWidth = 3.5f
            )
        }
        .border(if (goldTrim) 2.5.dp else 2.2.dp, activeBorder, shape)
        .let { m ->
            if (onClick != null) {
                val clickSfx = LocalClickSound.current
                m.minimumInteractiveComponentSize().clickable {
                    clickSfx()
                    onClick()
                }
            } else m
        }
    Column(modifier = mod, content = content)
}

@Composable
fun CartoonWell(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color = ComicInk,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(WellBg)
            .border(2.2.dp, borderColor, shape)
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    color = ComicDeepShadow.copy(alpha = 0.40f),
                    topLeft = Offset(3f, 2f),
                    size = Size(size.width - 6f, 5f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            },
        content = content
    )
}

@Composable
fun ArcadeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topColor: Color = ArcadeOrangeTop,
    bottomColor: Color = ArcadeOrangeBottom,
    borderColor: Color = ComicInk,
    shape: Shape = RoundedCornerShape(16.dp),
    horizontalPadding: Dp = 14.dp,
    tag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val baseMod = modifier
        .minimumInteractiveComponentSize()
        .heightIn(min = 48.dp)
        .let { if (tag != null) it.testTag(tag) else it }
        .shadow(6.dp, shape, ambientColor = ComicDeepShadow, spotColor = ComicDeepShadow)
        .clip(shape)
        .background(
            Brush.verticalGradient(
                if (enabled) listOf(topColor, bottomColor)
                else listOf(Color(0xFF2B3954), Color(0xFF1A2438))
            )
        )
        .drawWithContent {
            drawContent()
            if (enabled) {
                // Soft 2-tone cel top specular band
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(6f, 3f),
                    size = Size(size.width - 12f, (size.height * 0.34f).coerceAtLeast(8f)),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Bottom grounded lip
                drawLine(
                    color = ComicDeepShadow.copy(alpha = 0.36f),
                    start = Offset(10f, size.height - 4f),
                    end = Offset(size.width - 10f, size.height - 4f),
                    strokeWidth = 4.5f
                )
            }
        }
        .border(2.5.dp, borderColor, shape)
        .let { mod ->
            val clickSfx = LocalClickSound.current
            mod.clickable(enabled = enabled) {
                clickSfx()
                onClick()
            }
        }
        .padding(horizontal = horizontalPadding, vertical = 9.dp)

    Row(
        modifier = baseMod,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun ArcadeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    bgColor: Color = CardBg,
    tint: Color = WarmWhite,
    borderColor: Color = ComicInk,
    tag: String? = null
) {
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(2.5.dp, borderColor),
        shadowElevation = 5.dp,
        modifier = modifier
            .size(48.dp)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(10f, 3.5f),
                        end = Offset(size.width - 10f, 3.5f),
                        strokeWidth = 2.2f
                    )
                    drawLine(
                        color = ComicDeepShadow.copy(alpha = 0.35f),
                        start = Offset(10f, size.height - 3.5f),
                        end = Offset(size.width - 10f, size.height - 3.5f),
                        strokeWidth = 3f
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun StudioCloseButton(
    onClick: () -> Unit,
    contentDescription: String = "Close",
    tag: String? = null,
    modifier: Modifier = Modifier
) {
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        shadowElevation = 5.dp,
        modifier = modifier
            .size(48.dp)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(ArcadeOrangeTop, ArcadeOrangeBottom)))
                .drawWithContent {
                    drawContent()
                    drawLine(
                        color = Color.White.copy(alpha = 0.32f),
                        start = Offset(10f, 3.5f),
                        end = Offset(size.width - 10f, 3.5f),
                        strokeWidth = 2.4f
                    )
                }
                .border(2.5.dp, ComicInk, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = contentDescription,
                tint = WarmWhite,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun StudioDisplayTitle(
    text: String,
    fontSize: TextUnit = 24.sp,
    color: Color = GoldPrimary,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Text(
            text = text,
            fontFamily = AlfaSlabOneFontFamily,
            fontSize = fontSize,
            color = ComicInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.offset(x = 2.dp, y = 2.5.dp)
        )
        Text(
            text = text,
            fontFamily = AlfaSlabOneFontFamily,
            fontSize = fontSize,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StudioCoinPill(
    coins: Int,
    onAddCoins: (() -> Unit)? = null,
    addTag: String? = null,
    modifier: Modifier = Modifier
) {
    val clickSfx = LocalClickSound.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(WellBg)
            .border(2.dp, GoldTrim.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
            .padding(
                start = 10.dp,
                end = if (onAddCoins != null) 4.dp else 11.dp,
                top = 3.dp,
                bottom = 3.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GoldCoinDot(size = 18.dp)
        Text(
            text = "%,d".format(coins),
            fontFamily = PoetsenOneFontFamily,
            fontSize = 14.5.sp,
            color = GoldPrimary,
            maxLines = 1
        )
        if (onAddCoins != null) {
            Surface(
                onClick = {
                    clickSfx()
                    onAddCoins()
                },
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .let { if (addTag != null) it.testTag(addTag) else it }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(TealAccent, TealDeep)))
                        .border(2.dp, ComicInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Coins",
                        tint = TealDarkText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GoldCoinDot(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Image(
        painter = painterResource(id = com.example.R.drawable.ic_ui_coin),
        contentDescription = "Coin",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun CoinTreasuryBadge(
    coins: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onClick()
        },
        shape = RoundedCornerShape(16.dp),
        color = WellBg,
        border = BorderStroke(2.2.dp, GoldTrim.copy(alpha = 0.88f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .testTag("coins_badge_button")
    ) {
        Row(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(CardBg, PanelBgBottom)))
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            GoldCoinDot(size = 20.dp)
            Text(
                text = "%,d".format(coins),
                fontFamily = PoetsenOneFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = GoldPrimary
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(TealAccent, TealDeep)))
                    .border(1.5.dp, ComicInk, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Coins or Power Boosts",
                    tint = TealDarkText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun BladeFightLogo(
    fontSize: TextUnit = 36.sp,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val logoTypeface = remember(context) {
        androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.changa_one)
            ?: android.graphics.Typeface.DEFAULT_BOLD
    }
    val textSizePx = with(density) { fontSize.toPx() }
    val ioSizePx = textSizePx * 0.78f
    val outlinePx = with(density) { (fontSize.value * 0.085f).coerceIn(1.8f, 4.2f).dp.toPx() }
    val shadowOffsetY = with(density) { (fontSize.value * 0.07f).coerceIn(1.5f, 3.5f).dp.toPx() }

    val measurePaint = remember(logoTypeface, textSizePx, ioSizePx) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = logoTypeface
            letterSpacing = 0.02f
        }
    }
    val padX = with(density) { 12.dp.toPx() } + outlinePx
    val padY = with(density) { 6.dp.toPx() } + outlinePx * 0.5f
    val wordGap = textSizePx * 0.06f
    val (wBlade, wFight, wIo, totalW, totalH, baseline) = remember(measurePaint, textSizePx, ioSizePx, padX, padY, wordGap) {
        measurePaint.textSize = textSizePx
        val wb = measurePaint.measureText("Blade")
        val wf = measurePaint.measureText("Fight")
        val fm = measurePaint.fontMetrics
        measurePaint.textSize = ioSizePx
        val wi = measurePaint.measureText(".io")
        val h = (fm.descent - fm.ascent) + padY * 2f + shadowOffsetY
        val base = padY - fm.ascent
        LogoMetrics(wb, wf, wi, wb + wordGap + wf + wi + padX * 2f, h, base)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(with(density) { totalH.toDp() })
            .semantics { contentDescription = "BladeFight.io" }
    ) {
        val native = drawContext.canvas.nativeCanvas
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = logoTypeface
            letterSpacing = 0.03f
            strokeJoin = android.graphics.Paint.Join.ROUND
            strokeCap = android.graphics.Paint.Cap.ROUND
        }

        val fitScale = if (size.width > 0f && totalW > size.width) (size.width / totalW) * 0.96f else 1f
        val drawW = totalW * fitScale
        val startOffsetX = (size.width - drawW) * 0.5f

        native.save()
        native.translate(startOffsetX, (size.height - totalH * fitScale) * 0.5f)
        native.scale(fitScale, fitScale)

        val xBlade = padX
        val xFight = xBlade + wBlade + wordGap
        val xIo = xFight + wFight

        paint.style = android.graphics.Paint.Style.FILL
        paint.color = android.graphics.Color.parseColor("#070B12")
        paint.textSize = textSizePx
        native.drawText("Blade", xBlade, baseline + shadowOffsetY, paint)
        native.drawText("Fight", xFight, baseline + shadowOffsetY, paint)
        paint.textSize = ioSizePx
        native.drawText(".io", xIo, baseline + shadowOffsetY, paint)

        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = outlinePx * 2.15f
        paint.color = android.graphics.Color.parseColor("#0B0F17")
        paint.textSize = textSizePx
        native.drawText("Blade", xBlade, baseline, paint)
        native.drawText("Fight", xFight, baseline, paint)
        paint.textSize = ioSizePx
        native.drawText(".io", xIo, baseline, paint)

        paint.style = android.graphics.Paint.Style.FILL
        paint.textSize = textSizePx
        paint.color = android.graphics.Color.parseColor("#FFD426")
        native.drawText("Blade", xBlade, baseline, paint)
        paint.color = android.graphics.Color.parseColor("#FFFFFF")
        native.drawText("Fight", xFight, baseline, paint)
        paint.textSize = ioSizePx
        paint.color = android.graphics.Color.parseColor("#2DD4BF")
        native.drawText(".io", xIo, baseline, paint)

        native.restore()
    }
}

private data class LogoMetrics(
    val wBlade: Float,
    val wFight: Float,
    val wIo: Float,
    val totalW: Float,
    val totalH: Float,
    val baseline: Float
)
