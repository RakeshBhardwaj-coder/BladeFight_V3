package com.example.ui.modals

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.engine.SpriteAtlasManager
import com.example.model.ArenaPropDef
import com.example.model.ArenaTileDef
import com.example.model.CoinStyleDef
import com.example.model.CustomFaceConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val SCATTER_COIN_OFFSETS = floatArrayOf(
    -0.36f, -0.30f,
    0.34f, -0.32f,
    -0.41f, 0.14f,
    0.40f, 0.18f,
    -0.22f, 0.36f,
    0.20f, 0.37f,
    -0.12f, -0.40f,
    0.16f, -0.38f,
    -0.43f, -0.09f,
    0.44f, -0.06f
)

private val PROP_OFFSETS = floatArrayOf(
    -0.38f, -0.34f,
    0.38f, -0.34f,
    -0.38f, 0.34f,
    0.38f, 0.34f
)

@Composable
fun WorkshopLivePreview(
    atlas: SpriteAtlasManager,
    faceConfig: CustomFaceConfig,
    swordSkinId: String,
    tileDef: ArenaTileDef,
    coinDef: CoinStyleDef,
    propDef: ArenaPropDef,
    modifier: Modifier = Modifier
) {
    val faceBmp = remember(faceConfig) {
        atlas.getCustomFaceBitmap(faceConfig.copy(enabled = true), 256)
    }
    val swordBmp = remember(swordSkinId) {
        atlas.getSwordBitmap(swordSkinId)
    }

    // Reusable native objects for zero-GC 60 FPS preview rendering
    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL } }
    val strokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }
    val spritePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val matrix = remember { Matrix() }
    val path = remember { Path() }
    val srcRect = remember { Rect() }
    val dstRect = remember { RectF() }

    var orbitAngle by remember { mutableFloatStateOf(0f) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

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
                orbitAngle = (orbitAngle + dt * 1.45f) % (PI.toFloat() * 2f)
                elapsedSec += dt
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val minDim = min(w, h)
        val cx = w * 0.5f
        val cy = h * 0.5f

        drawIntoCanvas { c ->
            val canvas = c.nativeCanvas
            val baseInt = tileDef.baseColor.toInt()
            val altInt = tileDef.altColor.toInt()
            val lineInt = tileDef.lineColor.toInt()
            val borderInt = tileDef.borderColor.toInt()

            // 1. Selected Floor Tile Background
            canvas.drawColor(baseInt)
            val tileSize = (minDim * 0.165f).coerceIn(28f, 64f)
            val cols = (w / tileSize).toInt() + 2
            val rows = (h / tileSize).toInt() + 2

            if (tileDef.pattern != "grid") {
                fillPaint.color = altInt
                for (r in 0 until rows) {
                    for (col in 0 until cols) {
                        if ((r + col) and 1 == 0) {
                            val left = col * tileSize
                            val top = r * tileSize
                            canvas.drawRect(left, top, left + tileSize, top + tileSize, fillPaint)
                        }
                    }
                }
            }

            strokePaint.color = android.graphics.Color.argb(
                if (tileDef.pattern == "grid") 78 else 52,
                android.graphics.Color.red(lineInt),
                android.graphics.Color.green(lineInt),
                android.graphics.Color.blue(lineInt)
            )
            strokePaint.strokeWidth = 2f
            for (col in 0..cols) {
                val x = col * tileSize
                canvas.drawLine(x, 0f, x, h, strokePaint)
            }
            for (r in 0..rows) {
                val y = r * tileSize
                canvas.drawLine(0f, y, w, y, strokePaint)
            }

            // Subtle arena spotlight ring around player
            strokePaint.color = android.graphics.Color.argb(
                110,
                android.graphics.Color.red(borderInt),
                android.graphics.Color.green(borderInt),
                android.graphics.Color.blue(borderInt)
            )
            strokePaint.strokeWidth = 3.5f
            canvas.drawCircle(cx, cy, minDim * 0.44f, strokePaint)

            // 2. Decorative Props in corners of preview arena
            if (propDef.kind != "none") {
                val pColor = propDef.primaryColor.toInt()
                val aColor = propDef.accentColor.toInt()
                val pr = minDim * 0.058f
                var i = 0
                while (i < PROP_OFFSETS.size) {
                    val px = cx + PROP_OFFSETS[i] * w
                    val py = cy + PROP_OFFSETS[i + 1] * h
                    drawPreviewProp(canvas, fillPaint, strokePaint, path, px, py, pr, propDef.kind, pColor, aColor)
                    i += 2
                }
            }

            // 3. Scattered Coins around the ring in selected coin style
            val cPrimary = coinDef.primaryColor.toInt()
            val cRim = coinDef.rimColor.toInt()
            val cHi = coinDef.highlightColor.toInt()
            val coinR = (minDim * 0.036f).coerceIn(7f, 15f)
            var ci = 0
            while (ci < SCATTER_COIN_OFFSETS.size) {
                val bob = sin(elapsedSec * 2.8f + ci * 0.9f) * 2.5f
                val px = cx + SCATTER_COIN_OFFSETS[ci] * w
                val py = cy + SCATTER_COIN_OFFSETS[ci + 1] * h + bob
                drawPreviewCoin(canvas, fillPaint, strokePaint, path, px, py, coinR, coinDef.shape, cPrimary, cRim, cHi)
                ci += 2
            }

            // 4. Single Rotating Ring of Equipped Swords (strictly one circle)
            val bodyR = minDim * 0.145f
            val ringR = minDim * 0.285f
            strokePaint.color = android.graphics.Color.argb(95, 255, 212, 38)
            strokePaint.strokeWidth = 2.6f
            canvas.drawCircle(cx, cy, ringR, strokePaint)

            val swordCount = 10
            val swordLen = minDim * 0.205f
            val swordScale = swordLen / swordBmp.height.toFloat().coerceAtLeast(1f)
            val stepAngle = (PI.toFloat() * 2f) / swordCount.toFloat()
            val halfW = -swordBmp.width * 0.5f
            val halfH = -swordBmp.height * 0.5f
            spritePaint.alpha = 255

            for (s in 0 until swordCount) {
                val ang = orbitAngle + stepAngle * s
                val sx = cx + cos(ang) * ringR
                val sy = cy + sin(ang) * ringR
                val deg = ang * 57.29578f + 90f
                matrix.reset()
                matrix.postTranslate(halfW, halfH)
                matrix.postScale(swordScale, swordScale)
                matrix.postRotate(deg)
                matrix.postTranslate(sx, sy)
                canvas.drawBitmap(swordBmp, matrix, spritePaint)
            }

            // 5. Center Equipped Face Avatar
            fillPaint.color = android.graphics.Color.argb(95, 0, 0, 0)
            canvas.drawCircle(cx, cy + 4f, bodyR + 5f, fillPaint)
            fillPaint.color = android.graphics.Color.parseColor("#0B1633")
            canvas.drawCircle(cx, cy, bodyR + 4f, fillPaint)

            drawFaceInCircle(canvas, faceBmp, cx, cy, bodyR * 1.12f, srcRect, dstRect, spritePaint)

            strokePaint.color = android.graphics.Color.parseColor("#FFD426")
            strokePaint.strokeWidth = 3.5f
            canvas.drawCircle(cx, cy, bodyR + 2f, strokePaint)
        }
    }
}

private fun drawFaceInCircle(
    canvas: android.graphics.Canvas,
    bmp: Bitmap,
    cx: Float,
    cy: Float,
    drawR: Float,
    srcRect: Rect,
    dstRect: RectF,
    paint: Paint
) {
    srcRect.set(0, 0, bmp.width, bmp.height)
    dstRect.set(cx - drawR, cy - drawR, cx + drawR, cy + drawR)
    canvas.drawBitmap(bmp, srcRect, dstRect, paint)
}

private fun drawPreviewCoin(
    canvas: android.graphics.Canvas,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
    x: Float,
    y: Float,
    r: Float,
    shape: String,
    primary: Int,
    rim: Int,
    highlight: Int
) {
    val ink = android.graphics.Color.parseColor("#0E1525")
    when (shape) {
        "diamond" -> {
            path.reset()
            path.moveTo(x, y - r * 1.15f)
            path.lineTo(x + r * 0.92f, y)
            path.lineTo(x, y + r * 1.15f)
            path.lineTo(x - r * 0.92f, y)
            path.close()
            fillPaint.color = primary
            canvas.drawPath(path, fillPaint)
            strokePaint.color = ink
            strokePaint.strokeWidth = 2.4f
            canvas.drawPath(path, strokePaint)
            fillPaint.color = highlight
            canvas.drawCircle(x - r * 0.2f, y - r * 0.22f, r * 0.24f, fillPaint)
        }
        "star" -> {
            path.reset()
            val inner = r * 0.48f
            val outer = r * 1.14f
            for (k in 0 until 10) {
                val ang = -PI * 0.5 + k * (PI / 5.0)
                val rr = if (k % 2 == 0) outer else inner
                val px = x + (cos(ang) * rr).toFloat()
                val py = y + (sin(ang) * rr).toFloat()
                if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            fillPaint.color = primary
            canvas.drawPath(path, fillPaint)
            strokePaint.color = rim
            strokePaint.strokeWidth = 2.2f
            canvas.drawPath(path, strokePaint)
            fillPaint.color = highlight
            canvas.drawCircle(x, y - r * 0.08f, r * 0.22f, fillPaint)
        }
        "hex" -> {
            path.reset()
            val outer = r * 1.05f
            for (k in 0 until 6) {
                val ang = k * (PI / 3.0)
                val px = x + (cos(ang) * outer).toFloat()
                val py = y + (sin(ang) * outer).toFloat()
                if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            fillPaint.color = primary
            canvas.drawPath(path, fillPaint)
            strokePaint.color = ink
            strokePaint.strokeWidth = 2.4f
            canvas.drawPath(path, strokePaint)
            fillPaint.color = highlight
            canvas.drawCircle(x - r * 0.2f, y - r * 0.2f, r * 0.24f, fillPaint)
        }
        "crown" -> {
            fillPaint.color = ink
            canvas.drawCircle(x, y, r + 2.2f, fillPaint)
            fillPaint.color = rim
            canvas.drawCircle(x, y, r, fillPaint)
            fillPaint.color = primary
            canvas.drawCircle(x, y, r * 0.80f, fillPaint)
            path.reset()
            path.moveTo(x - r * 0.45f, y + r * 0.30f)
            path.lineTo(x - r * 0.48f, y - r * 0.22f)
            path.lineTo(x - r * 0.16f, y + r * 0.02f)
            path.lineTo(x, y - r * 0.36f)
            path.lineTo(x + r * 0.16f, y + r * 0.02f)
            path.lineTo(x + r * 0.48f, y - r * 0.22f)
            path.lineTo(x + r * 0.45f, y + r * 0.30f)
            path.close()
            fillPaint.color = rim
            canvas.drawPath(path, fillPaint)
        }
        "orb" -> {
            fillPaint.color = android.graphics.Color.argb(
                75,
                android.graphics.Color.red(primary),
                android.graphics.Color.green(primary),
                android.graphics.Color.blue(primary)
            )
            canvas.drawCircle(x, y, r * 1.4f, fillPaint)
            fillPaint.color = ink
            canvas.drawCircle(x, y, r + 1.8f, fillPaint)
            fillPaint.color = rim
            canvas.drawCircle(x, y, r, fillPaint)
            fillPaint.color = primary
            canvas.drawCircle(x, y, r * 0.78f, fillPaint)
            fillPaint.color = highlight
            canvas.drawCircle(x - r * 0.24f, y - r * 0.24f, r * 0.28f, fillPaint)
        }
        else -> {
            fillPaint.color = ink
            canvas.drawCircle(x, y, r + 2.2f, fillPaint)
            fillPaint.color = rim
            canvas.drawCircle(x, y, r, fillPaint)
            fillPaint.color = primary
            canvas.drawCircle(x, y, r * 0.78f, fillPaint)
            fillPaint.color = highlight
            canvas.drawCircle(x - r * 0.24f, y - r * 0.24f, r * 0.24f, fillPaint)
        }
    }
}

private fun drawPreviewProp(
    canvas: android.graphics.Canvas,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
    x: Float,
    y: Float,
    r: Float,
    kind: String,
    primary: Int,
    accent: Int
) {
    val ink = android.graphics.Color.parseColor("#0E1525")
    when (kind) {
        "banners" -> {
            fillPaint.color = android.graphics.Color.argb(75, 0, 0, 0)
            canvas.drawCircle(x, y + 3f, r * 0.9f, fillPaint)
            path.reset()
            path.moveTo(x - r * 0.65f, y - r * 0.72f)
            path.lineTo(x + r * 0.65f, y - r * 0.72f)
            path.lineTo(x + r * 0.65f, y + r * 0.42f)
            path.lineTo(x, y + r * 0.95f)
            path.lineTo(x - r * 0.65f, y + r * 0.42f)
            path.close()
            fillPaint.color = primary
            canvas.drawPath(path, fillPaint)
            strokePaint.color = accent
            strokePaint.strokeWidth = 2.6f
            canvas.drawPath(path, strokePaint)
        }
        "lanterns" -> {
            fillPaint.color = android.graphics.Color.argb(
                70,
                android.graphics.Color.red(accent),
                android.graphics.Color.green(accent),
                android.graphics.Color.blue(accent)
            )
            canvas.drawCircle(x, y, r * 1.45f, fillPaint)
            fillPaint.color = primary
            canvas.drawCircle(x, y, r * 0.68f, fillPaint)
            fillPaint.color = accent
            canvas.drawCircle(x, y, r * 0.36f, fillPaint)
        }
        "pillars" -> {
            fillPaint.color = android.graphics.Color.argb(85, 0, 0, 0)
            canvas.drawCircle(x + 3f, y + 4f, r * 0.95f, fillPaint)
            fillPaint.color = primary
            canvas.drawCircle(x, y, r * 0.85f, fillPaint)
            strokePaint.color = accent
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(x, y, r * 0.56f, strokePaint)
        }
        "crystals" -> {
            path.reset()
            path.moveTo(x, y - r)
            path.lineTo(x + r * 0.72f, y)
            path.lineTo(x, y + r)
            path.lineTo(x - r * 0.72f, y)
            path.close()
            fillPaint.color = primary
            canvas.drawPath(path, fillPaint)
            strokePaint.color = ink
            strokePaint.strokeWidth = 2f
            canvas.drawPath(path, strokePaint)
            fillPaint.color = accent
            canvas.drawCircle(x - r * 0.16f, y - r * 0.22f, r * 0.24f, fillPaint)
        }
        "braziers" -> {
            fillPaint.color = android.graphics.Color.argb(
                80,
                android.graphics.Color.red(primary),
                android.graphics.Color.green(primary),
                android.graphics.Color.blue(primary)
            )
            canvas.drawCircle(x, y, r * 1.4f, fillPaint)
            fillPaint.color = ink
            canvas.drawCircle(x, y, r * 0.80f, fillPaint)
            fillPaint.color = primary
            canvas.drawCircle(x, y, r * 0.58f, fillPaint)
            fillPaint.color = accent
            canvas.drawCircle(x, y, r * 0.30f, fillPaint)
        }
    }
}

@Composable
fun TileSwatchIcon(tile: ArenaTileDef, size: Dp = 44.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cell = w * 0.5f
        drawRoundRect(
            color = Color(tile.baseColor),
            cornerRadius = CornerRadius(10f, 10f)
        )
        if (tile.pattern != "grid") {
            drawRect(color = Color(tile.altColor), topLeft = Offset(0f, 0f), size = Size(cell, cell))
            drawRect(color = Color(tile.altColor), topLeft = Offset(cell, cell), size = Size(cell, cell))
        }
        drawLine(Color(tile.lineColor).copy(alpha = 0.85f), Offset(cell, 2f), Offset(cell, h - 2f), strokeWidth = 2.5f)
        drawLine(Color(tile.lineColor).copy(alpha = 0.85f), Offset(2f, cell), Offset(w - 2f, cell), strokeWidth = 2.5f)
        drawRoundRect(
            color = Color(tile.borderColor),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 3.5f)
        )
    }
}

@Composable
fun CoinStyleIcon(coin: CoinStyleDef, size: Dp = 42.dp) {
    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL } }
    val strokePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE } }
    val path = remember { Path() }
    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.minDimension * 0.38f
        drawPreviewCoin(
            drawContext.canvas.nativeCanvas,
            fillPaint,
            strokePaint,
            path,
            this.size.width * 0.5f,
            this.size.height * 0.5f,
            r,
            coin.shape,
            coin.primaryColor.toInt(),
            coin.rimColor.toInt(),
            coin.highlightColor.toInt()
        )
    }
}

@Composable
fun PropStyleIcon(prop: ArenaPropDef, size: Dp = 42.dp) {
    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL } }
    val strokePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE } }
    val path = remember { Path() }
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val r = this.size.minDimension * 0.36f
        if (prop.kind == "none") {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(prop.accentColor).copy(alpha = 0.25f), Color.Transparent)),
                radius = r * 1.15f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(prop.accentColor),
                radius = r * 0.78f,
                center = Offset(cx, cy),
                style = Stroke(width = 4f)
            )
        } else {
            drawPreviewProp(
                drawContext.canvas.nativeCanvas,
                fillPaint,
                strokePaint,
                path,
                cx,
                cy,
                r,
                prop.kind,
                prop.primaryColor.toInt(),
                prop.accentColor.toInt()
            )
        }
    }
}
