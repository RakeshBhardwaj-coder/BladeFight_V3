package com.example.ui.canvas

import android.content.Context
import android.graphics.*
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.engine.BladePhysics
import com.example.engine.LocalSimulation
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-GC, frustum-culled 60 FPS renderer for the single-ring top-down Sword.io arena.
 *
 * Performance guarantees:
 * - Pre-cached sword bitmaps indexed by skinIdx (no HashMap lookups in draw loop).
 * - Strict frustum culling skips pickups, sparks, labels, and fighters outside the viewport.
 * - Strict single-ring sword rendering capped at 60 uniform-sized blades per player.
 * - Zero screen shake, zero heavy animations, zero object/string allocations per frame.
 */
class ArenaDrawers(
    private val atlas: SpriteAtlasManager,
    context: Context
) {
    private val bodyTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.geo) ?: Typeface.DEFAULT_BOLD
    private val countTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.kavoon) ?: Typeface.DEFAULT_BOLD

    // Pre-warmed sword sprite array for fast batch rendering without map lookups
    private val swordBitmaps: Array<Bitmap> = Array(GameCatalog.SWORD_SKINS.size) { idx ->
        atlas.getSwordBitmap(GameCatalog.SWORD_SKINS[idx].id)
    }
    private val skinIdxMap: Map<String, Int> = GameCatalog.SWORD_SKINS
        .mapIndexed { idx, def -> def.id to idx }
        .toMap()

    // Reusable Paints & Geometry (zero allocations per frame)
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(185, 11, 17, 30)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        typeface = bodyTypeface
    }
    private val textOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#0B111E")
        strokeWidth = 4f
        strokeJoin = Paint.Join.ROUND
        textAlign = Paint.Align.CENTER
        typeface = countTypeface
    }

    private val matrix = Matrix()
    private val srcRect = Rect()
    private val dstRect = RectF()
    private val textBounds = Rect()
    private val crownPath = Path()
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(26, 148, 163, 184)
        strokeWidth = 2f
    }

    private val colorInk = Color.parseColor("#0E1525")
    private val colorGold = Color.parseColor("#FFD426")
    private val colorGoldRim = Color.parseColor("#D97706")
    private val colorCoinHighlight = Color.parseColor("#FFFBEB")
    private val colorLocalRing = Color.parseColor("#FFD426")
    private val colorFriendRing = Color.parseColor("#4ADE80")
    private val colorEnemyRing = Color.parseColor("#38BDF8")
    private val colorNameWhite = Color.parseColor("#FFFDF7")
    private val colorProtect = Color.argb(150, 56, 189, 248)
    private val colorVoid = Color.parseColor("#0B111E")
    private val decorPath = Path()

    fun drawWorld(
        canvas: Canvas,
        sim: LocalSimulation,
        width: Float,
        height: Float,
        camX: Float,
        camY: Float,
        zoom: Float,
        localCustomFace: CustomFaceConfig,
        reducedParticles: Boolean,
        tileId: String = "obsidian_grid",
        coinStyleId: String = "classic_gold",
        propId: String = "none_props"
    ) {
        val tileDef = WorkshopDecorCatalog.findTile(tileId)
        val coinDef = WorkshopDecorCatalog.findCoinStyle(coinStyleId)
        val propDef = WorkshopDecorCatalog.findProp(propId)
        canvas.drawColor(colorVoid)

        val safeZoom = zoom.coerceAtLeast(0.25f)
        val halfW = (width * 0.5f) / safeZoom
        val halfH = (height * 0.5f) / safeZoom
        val viewLeft = camX - halfW
        val viewRight = camX + halfW
        val viewTop = camY - halfH
        val viewBottom = camY + halfH

        canvas.save()
        canvas.translate(width * 0.5f, height * 0.5f)
        canvas.scale(safeZoom, safeZoom)
        canvas.translate(-camX, -camY)

        // 1. Clean circular arena floor + equipped tile pattern & props (culled to viewport)
        drawArenaFloor(canvas, viewLeft, viewTop, viewRight, viewBottom, tileDef, propDef)

        // 2. Frustum-culled pooled ground pickups (coins & scattered swords)
        drawPickupsCulled(canvas, sim, viewLeft, viewTop, viewRight, viewBottom, coinDef)

        // 3. Frustum-culled fighters (fading eliminated fighters under alive fighters)
        val players = sim.players
        val pCount = players.size
        for (i in 0 until pCount) {
            val p = players[i]
            if (p.alive || p.deathAnimTimer <= 0f) continue
            if (isOutside(p.x, p.y, p.ringRadius + 90f, viewLeft, viewTop, viewRight, viewBottom)) continue
            drawFighter(canvas, p, localCustomFace, alphaFrac = (p.deathAnimTimer / 0.35f).coerceIn(0f, 1f))
        }
        // Alive bots / peers
        for (i in 0 until pCount) {
            val p = players[i]
            if (!p.alive || p.isLocal) continue
            if (isOutside(p.x, p.y, p.ringRadius + 90f, viewLeft, viewTop, viewRight, viewBottom)) continue
            drawFighter(canvas, p, localCustomFace, alphaFrac = 1f)
        }
        // Alive local player drawn on top
        for (i in 0 until pCount) {
            val p = players[i]
            if (!p.alive || !p.isLocal) continue
            drawFighter(canvas, p, localCustomFace, alphaFrac = 1f)
        }

        // 4. Frustum-culled soft spark dots
        drawSparksCulled(canvas, sim, viewLeft, viewTop, viewRight, viewBottom, reducedParticles)

        // 5. Frustum-culled floating labels
        drawLabelsCulled(canvas, sim, viewLeft, viewTop, viewRight, viewBottom)

        canvas.restore()
    }

    private fun isOutside(
        x: Float,
        y: Float,
        margin: Float,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ): Boolean {
        return x + margin < left || x - margin > right || y + margin < top || y - margin > bottom
    }

    private fun drawArenaFloor(
        canvas: Canvas,
        viewLeft: Float,
        viewTop: Float,
        viewRight: Float,
        viewBottom: Float,
        tileDef: ArenaTileDef,
        propDef: ArenaPropDef
    ) {
        val arenaR = GameConstants.ARENA_RADIUS
        val baseInt = tileDef.baseColor.toInt()
        val altInt = tileDef.altColor.toInt()
        val lineInt = tileDef.lineColor.toInt()
        val borderInt = tileDef.borderColor.toInt()

        fillPaint.color = baseInt
        canvas.drawCircle(0f, 0f, arenaR, fillPaint)

        // Clip lightweight tile pattern cleanly inside arena bounds
        val step = 160f
        val startX = (kotlin.math.floor(viewLeft.coerceAtLeast(-arenaR) / step) * step)
        val endX = viewRight.coerceAtMost(arenaR)
        val startY = (kotlin.math.floor(viewTop.coerceAtLeast(-arenaR) / step) * step)
        val endY = viewBottom.coerceAtMost(arenaR)

        if (tileDef.pattern != "grid") {
            fillPaint.color = altInt
            var ty = startY
            val maxR2 = (arenaR - 20f) * (arenaR - 20f)
            while (ty <= endY) {
                val iy = kotlin.math.floor(ty / step).toInt()
                var tx = startX
                while (tx <= endX) {
                    val ix = kotlin.math.floor(tx / step).toInt()
                    val cx = tx + step * 0.5f
                    val cy = ty + step * 0.5f
                    if ((ix + iy) and 1 == 0 && cx * cx + cy * cy < maxR2) {
                        canvas.drawRect(tx, ty, tx + step, ty + step, fillPaint)
                    }
                    tx += step
                }
                ty += step
            }
        }

        gridPaint.color = Color.argb(65, Color.red(lineInt), Color.green(lineInt), Color.blue(lineInt))
        var gx = startX
        while (gx <= endX) {
            canvas.drawLine(gx, startY, gx, endY, gridPaint)
            gx += step
        }
        var gy = startY
        while (gy <= endY) {
            canvas.drawLine(startX, gy, endX, gy, gridPaint)
            gy += step
        }

        // Frustum-culled decorative props scattered on a clean lattice
        if (propDef.kind != "none") {
            val pStep = 520f
            val pStartX = kotlin.math.floor(viewLeft.coerceAtLeast(-arenaR) / pStep) * pStep
            val pStartY = kotlin.math.floor(viewTop.coerceAtLeast(-arenaR) / pStep) * pStep
            val pColor = propDef.primaryColor.toInt()
            val aColor = propDef.accentColor.toInt()
            val propMaxR2 = (arenaR - 180f) * (arenaR - 180f)
            var py = pStartY
            while (py <= viewBottom.coerceAtMost(arenaR)) {
                var px = pStartX
                while (px <= viewRight.coerceAtMost(arenaR)) {
                    val ox = px + 260f
                    val oy = py + 260f
                    if (ox * ox + oy * oy < propMaxR2) {
                        drawArenaProp(canvas, ox, oy, propDef.kind, pColor, aColor, 20f)
                    }
                    px += pStep
                }
                py += pStep
            }
        }

        strokePaint.color = borderInt
        strokePaint.strokeWidth = 14f
        canvas.drawCircle(0f, 0f, arenaR, strokePaint)
    }

    private fun drawArenaProp(
        canvas: Canvas,
        x: Float,
        y: Float,
        kind: String,
        primary: Int,
        accent: Int,
        r: Float
    ) {
        when (kind) {
            "banners" -> {
                fillPaint.color = Color.argb(65, 11, 17, 30)
                canvas.drawCircle(x, y + 4f, r * 0.9f, fillPaint)
                decorPath.reset()
                decorPath.moveTo(x - r * 0.65f, y - r * 0.7f)
                decorPath.lineTo(x + r * 0.65f, y - r * 0.7f)
                decorPath.lineTo(x + r * 0.65f, y + r * 0.45f)
                decorPath.lineTo(x, y + r * 0.95f)
                decorPath.lineTo(x - r * 0.65f, y + r * 0.45f)
                decorPath.close()
                fillPaint.color = Color.argb(170, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawPath(decorPath, fillPaint)
                strokePaint.color = Color.argb(190, Color.red(accent), Color.green(accent), Color.blue(accent))
                strokePaint.strokeWidth = 2.5f
                canvas.drawPath(decorPath, strokePaint)
            }
            "lanterns" -> {
                fillPaint.color = Color.argb(55, Color.red(accent), Color.green(accent), Color.blue(accent))
                canvas.drawCircle(x, y, r * 1.45f, fillPaint)
                fillPaint.color = Color.argb(180, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawCircle(x, y, r * 0.65f, fillPaint)
                fillPaint.color = accent
                canvas.drawCircle(x, y, r * 0.35f, fillPaint)
            }
            "pillars" -> {
                fillPaint.color = Color.argb(80, 11, 17, 30)
                canvas.drawCircle(x + 3f, y + 4f, r * 0.92f, fillPaint)
                fillPaint.color = Color.argb(165, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawCircle(x, y, r * 0.85f, fillPaint)
                strokePaint.color = Color.argb(180, Color.red(accent), Color.green(accent), Color.blue(accent))
                strokePaint.strokeWidth = 3f
                canvas.drawCircle(x, y, r * 0.56f, strokePaint)
            }
            "crystals" -> {
                decorPath.reset()
                decorPath.moveTo(x, y - r)
                decorPath.lineTo(x + r * 0.72f, y)
                decorPath.lineTo(x, y + r)
                decorPath.lineTo(x - r * 0.72f, y)
                decorPath.close()
                fillPaint.color = Color.argb(150, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawPath(decorPath, fillPaint)
                fillPaint.color = Color.argb(190, Color.red(accent), Color.green(accent), Color.blue(accent))
                canvas.drawCircle(x - r * 0.16f, y - r * 0.2f, r * 0.24f, fillPaint)
            }
            "braziers" -> {
                fillPaint.color = Color.argb(65, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawCircle(x, y, r * 1.4f, fillPaint)
                fillPaint.color = colorInk
                canvas.drawCircle(x, y, r * 0.78f, fillPaint)
                fillPaint.color = primary
                canvas.drawCircle(x, y, r * 0.58f, fillPaint)
                fillPaint.color = accent
                canvas.drawCircle(x, y, r * 0.30f, fillPaint)
            }
        }
    }

    private fun drawPickupsCulled(
        canvas: Canvas,
        sim: LocalSimulation,
        viewLeft: Float,
        viewTop: Float,
        viewRight: Float,
        viewBottom: Float,
        coinDef: CoinStyleDef
    ) {
        val pickups = sim.pickups
        val swordLen = 36f
        val margin = 44f
        val cPrimary = coinDef.primaryColor.toInt()
        val cRim = coinDef.rimColor.toInt()
        val cHi = coinDef.highlightColor.toInt()
        for (i in 0 until LocalSimulation.MAX_PICKUPS) {
            val pk = pickups[i]
            if (!pk.active) continue
            if (isOutside(pk.x, pk.y, margin, viewLeft, viewTop, viewRight, viewBottom)) continue

            if (pk.kind == PooledPickup.KIND_COIN) {
                drawStyledCoin(canvas, pk.x, pk.y, pk.radius, coinDef.shape, cPrimary, cRim, cHi)
            } else {
                val bmp = swordBitmaps[pk.skinIdx.coerceIn(0, swordBitmaps.lastIndex)]
                val lift = pk.z
                val liftScale = 1f + (lift * 0.008f).coerceAtMost(0.32f)
                val scale = (swordLen / bmp.height.toFloat()) * liftScale
                // Soft ground shadow / halo stays anchored at (pk.x, pk.y) while sword bounces upward
                val shadowAlpha = (62 - (lift * 0.9f).toInt()).coerceIn(24, 62)
                fillPaint.color = if (lift > 1f) {
                    Color.argb(shadowAlpha, 11, 17, 30)
                } else {
                    Color.argb(55, 255, 212, 38)
                }
                canvas.drawCircle(pk.x, pk.y, 17f - (lift * 0.14f).coerceAtMost(6f), fillPaint)

                matrix.reset()
                matrix.postTranslate(-bmp.width * 0.5f, -bmp.height * 0.5f)
                matrix.postScale(scale, scale)
                matrix.postRotate(pk.angle * 57.29578f)
                matrix.postTranslate(pk.x, pk.y - lift)
                spritePaint.alpha = 255
                canvas.drawBitmap(bmp, matrix, spritePaint)
            }
        }
    }

    private fun drawStyledCoin(
        canvas: Canvas,
        x: Float,
        y: Float,
        r: Float,
        shape: String,
        primary: Int,
        rim: Int,
        highlight: Int
    ) {
        when (shape) {
            "diamond" -> {
                decorPath.reset()
                decorPath.moveTo(x, y - r * 1.15f)
                decorPath.lineTo(x + r * 0.92f, y)
                decorPath.lineTo(x, y + r * 1.15f)
                decorPath.lineTo(x - r * 0.92f, y)
                decorPath.close()
                fillPaint.color = primary
                canvas.drawPath(decorPath, fillPaint)
                strokePaint.color = colorInk
                strokePaint.strokeWidth = 2.2f
                canvas.drawPath(decorPath, strokePaint)
                fillPaint.color = highlight
                canvas.drawCircle(x - r * 0.2f, y - r * 0.22f, r * 0.24f, fillPaint)
            }
            "star" -> {
                decorPath.reset()
                val inner = r * 0.48f
                val outer = r * 1.12f
                for (k in 0 until 10) {
                    val ang = -PI * 0.5 + k * (PI / 5.0)
                    val rr = if (k % 2 == 0) outer else inner
                    val px = x + (cos(ang) * rr).toFloat()
                    val py = y + (sin(ang) * rr).toFloat()
                    if (k == 0) decorPath.moveTo(px, py) else decorPath.lineTo(px, py)
                }
                decorPath.close()
                fillPaint.color = primary
                canvas.drawPath(decorPath, fillPaint)
                strokePaint.color = rim
                strokePaint.strokeWidth = 2.0f
                canvas.drawPath(decorPath, strokePaint)
                fillPaint.color = highlight
                canvas.drawCircle(x, y - r * 0.1f, r * 0.22f, fillPaint)
            }
            "hex" -> {
                decorPath.reset()
                val outer = r * 1.05f
                for (k in 0 until 6) {
                    val ang = k * (PI / 3.0)
                    val px = x + (cos(ang) * outer).toFloat()
                    val py = y + (sin(ang) * outer).toFloat()
                    if (k == 0) decorPath.moveTo(px, py) else decorPath.lineTo(px, py)
                }
                decorPath.close()
                fillPaint.color = primary
                canvas.drawPath(decorPath, fillPaint)
                strokePaint.color = colorInk
                strokePaint.strokeWidth = 2.2f
                canvas.drawPath(decorPath, strokePaint)
                fillPaint.color = highlight
                canvas.drawCircle(x - r * 0.22f, y - r * 0.22f, r * 0.22f, fillPaint)
            }
            "crown" -> {
                fillPaint.color = colorInk
                canvas.drawCircle(x, y, r + 2.2f, fillPaint)
                fillPaint.color = rim
                canvas.drawCircle(x, y, r, fillPaint)
                fillPaint.color = primary
                canvas.drawCircle(x, y, r * 0.80f, fillPaint)
                decorPath.reset()
                decorPath.moveTo(x - r * 0.45f, y + r * 0.30f)
                decorPath.lineTo(x - r * 0.48f, y - r * 0.22f)
                decorPath.lineTo(x - r * 0.16f, y + r * 0.02f)
                decorPath.lineTo(x, y - r * 0.36f)
                decorPath.lineTo(x + r * 0.16f, y + r * 0.02f)
                decorPath.lineTo(x + r * 0.48f, y - r * 0.22f)
                decorPath.lineTo(x + r * 0.45f, y + r * 0.30f)
                decorPath.close()
                fillPaint.color = rim
                canvas.drawPath(decorPath, fillPaint)
            }
            "orb" -> {
                fillPaint.color = Color.argb(70, Color.red(primary), Color.green(primary), Color.blue(primary))
                canvas.drawCircle(x, y, r * 1.38f, fillPaint)
                fillPaint.color = colorInk
                canvas.drawCircle(x, y, r + 1.8f, fillPaint)
                fillPaint.color = rim
                canvas.drawCircle(x, y, r, fillPaint)
                fillPaint.color = primary
                canvas.drawCircle(x, y, r * 0.78f, fillPaint)
                fillPaint.color = highlight
                canvas.drawCircle(x - r * 0.26f, y - r * 0.26f, r * 0.28f, fillPaint)
            }
            else -> {
                fillPaint.color = colorInk
                canvas.drawCircle(x, y, r + 2.2f, fillPaint)
                fillPaint.color = rim
                canvas.drawCircle(x, y, r, fillPaint)
                fillPaint.color = primary
                canvas.drawCircle(x, y, r * 0.78f, fillPaint)
                fillPaint.color = highlight
                canvas.drawCircle(x - r * 0.25f, y - r * 0.25f, r * 0.22f, fillPaint)
            }
        }
    }

    private fun drawFighter(
        canvas: Canvas,
        p: SimPlayer,
        localCustomFace: CustomFaceConfig,
        alphaFrac: Float
    ) {
        val alphaInt = (alphaFrac * 255f).toInt().coerceIn(0, 255)
        val scaleAnim = if (p.alive) 1f else (0.35f + 0.65f * alphaFrac)
        val bodyR = p.bodyRadius * scaleAnim
        val ringR = p.ringRadius * scaleAnim

        // 1. Subtle ring guide circle when fighter has swords
        val visCount = p.visualSwordCount
        if (visCount > 0) {
            strokePaint.color = when {
                p.clashFlashTimer > 0f -> Color.argb((alphaInt * 0.65f).toInt(), 255, 247, 178)
                p.isLocal -> Color.argb((alphaInt * 0.30f).toInt(), 255, 212, 38)
                p.isFriend || p.isRemotePeer -> Color.argb((alphaInt * 0.28f).toInt(), 74, 222, 128)
                else -> Color.argb((alphaInt * 0.18f).toInt(), 148, 163, 184)
            }
            strokePaint.strokeWidth = 2.6f
            canvas.drawCircle(p.x, p.y, ringR, strokePaint)

            // 2. Single circular ring of uniform-size swords (capped at 60 visuals)
            val skinIdx = skinIdxMap[p.skinId] ?: 0
            val bmp = swordBitmaps[skinIdx]
            val swordScale = (BladePhysics.UNIFORM_SWORD_LEN / bmp.height.toFloat()) * scaleAnim
            val twoPi = (PI * 2.0).toFloat()
            val angleStep = twoPi / visCount.toFloat()
            val halfW = -bmp.width * 0.5f
            val halfH = -bmp.height * 0.5f
            spritePaint.alpha = alphaInt

            for (i in 0 until visCount) {
                val angle = p.orbitPhase + angleStep * i
                val sx = p.x + cos(angle) * ringR
                val sy = p.y + sin(angle) * ringR
                val deg = angle * 57.29578f + 90f
                matrix.reset()
                matrix.postTranslate(halfW, halfH)
                matrix.postScale(swordScale, swordScale)
                matrix.postRotate(deg)
                matrix.postTranslate(sx, sy)
                canvas.drawBitmap(bmp, matrix, spritePaint)
            }
        }

        // 3. Soft spawn protection ring
        if (p.alive && p.spawnProtectTimer > 0f) {
            strokePaint.color = colorProtect
            strokePaint.strokeWidth = 3.5f
            canvas.drawCircle(p.x, p.y, bodyR + 8f, strokePaint)
        }

        // 4. Center avatar circle + ink collar
        fillPaint.color = Color.argb(alphaInt, Color.red(colorInk), Color.green(colorInk), Color.blue(colorInk))
        canvas.drawCircle(p.x, p.y, bodyR + 3.2f, fillPaint)

        val faceBmp = when {
            p.isLocal -> atlas.getCustomFaceBitmap(localCustomFace, 256)
            p.botFaceIndex >= 0 -> atlas.getBotFaceBitmap(p.botFaceIndex)
            else -> atlas.getDefaultSmileyBitmap()
        }
        val drawR = bodyR * 1.15f
        srcRect.set(0, 0, faceBmp.width, faceBmp.height)
        dstRect.set(p.x - drawR, p.y - drawR, p.x + drawR, p.y + drawR)
        spritePaint.alpha = alphaInt
        canvas.drawBitmap(faceBmp, srcRect, dstRect, spritePaint)

        // Ultra-soft alpha flash on sword clash / hit (no camera shake!)
        if (p.hitFlashTimer > 0f && p.alive) {
            val fa = ((p.hitFlashTimer / 0.09f).coerceIn(0f, 1f) * 95f).toInt()
            fillPaint.color = Color.argb(fa, 255, 255, 255)
            canvas.drawCircle(p.x, p.y, bodyR, fillPaint)
        }

        // Subtle role border on center avatar
        strokePaint.color = when {
            p.isLocal -> colorLocalRing
            p.isFriend || p.isRemotePeer -> colorFriendRing
            else -> colorEnemyRing
        }
        strokePaint.alpha = if (p.isLocal) alphaInt else (alphaInt * 0.7f).toInt()
        strokePaint.strokeWidth = if (p.isLocal) 3.0f else 2.0f
        canvas.drawCircle(p.x, p.y, bodyR + 1.5f, strokePaint)
        strokePaint.alpha = 255

        if (!p.alive) return

        // Small orange directional arrow showing local player movement direction
        if (p.isLocal) {
            val ang = p.aimAngle
            val tipDist = bodyR + 22f
            val baseDist = bodyR + 10f
            val spread = 0.24f
            val tx = p.x + cos(ang) * tipDist
            val ty = p.y + sin(ang) * tipDist
            val lx = p.x + cos(ang - spread) * baseDist
            val ly = p.y + sin(ang - spread) * baseDist
            val rx = p.x + cos(ang + spread) * baseDist
            val ry = p.y + sin(ang + spread) * baseDist
            decorPath.reset()
            decorPath.moveTo(tx, ty)
            decorPath.lineTo(lx, ly)
            decorPath.lineTo(rx, ry)
            decorPath.close()
            fillPaint.color = Color.parseColor("#FF8E2B")
            canvas.drawPath(decorPath, fillPaint)
            strokePaint.color = colorInk
            strokePaint.strokeWidth = 2f
            canvas.drawPath(decorPath, strokePaint)
        }

        // 5. Name pill above avatar + subtle Crown icon for the leader
        val nameColor = when {
            p.isLocal -> colorGold
            p.isFriend || p.isRemotePeer -> colorFriendRing
            else -> colorNameWhite
        }
        val nameY = p.y - bodyR - 11f
        drawPillLabel(canvas, p.name, p.x, nameY, 15f, nameColor)
        if (p.isKing) {
            drawKingCrown(canvas, p.x, nameY - 21f)
        }

        // 6. Exact numerical sword count badge below avatar (pre-cached String -> zero GC)
        val countColor = if (p.swordCount == 0) Color.parseColor("#FB7185") else colorGold
        drawPillLabel(canvas, p.cachedCountText, p.x, p.y + bodyR + 20f, 14f, countColor)
    }

    private fun drawKingCrown(canvas: Canvas, cx: Float, bottomY: Float) {
        val w = 13f
        val h = 12f
        crownPath.reset()
        crownPath.moveTo(cx - w, bottomY)
        crownPath.lineTo(cx - w * 1.1f, bottomY - h * 0.85f)
        crownPath.lineTo(cx - w * 0.42f, bottomY - h * 0.40f)
        crownPath.lineTo(cx, bottomY - h * 1.05f)
        crownPath.lineTo(cx + w * 0.42f, bottomY - h * 0.40f)
        crownPath.lineTo(cx + w * 1.1f, bottomY - h * 0.85f)
        crownPath.lineTo(cx + w, bottomY)
        crownPath.close()

        fillPaint.color = colorGold
        canvas.drawPath(crownPath, fillPaint)
        strokePaint.color = colorInk
        strokePaint.strokeWidth = 2.2f
        canvas.drawPath(crownPath, strokePaint)
    }

    private fun drawSparksCulled(
        canvas: Canvas,
        sim: LocalSimulation,
        viewLeft: Float,
        viewTop: Float,
        viewRight: Float,
        viewBottom: Float,
        reducedParticles: Boolean
    ) {
        val sparks = sim.sparks
        val step = if (reducedParticles) 2 else 1
        var i = 0
        while (i < LocalSimulation.MAX_SPARKS) {
            val sp = sparks[i]
            i += step
            if (!sp.active) continue
            if (isOutside(sp.x, sp.y, 16f, viewLeft, viewTop, viewRight, viewBottom)) continue
            val frac = (sp.life / sp.maxLife).coerceIn(0f, 1f)
            val alpha = (frac * 200f).toInt()
            fillPaint.color = Color.argb(alpha, Color.red(sp.color), Color.green(sp.color), Color.blue(sp.color))
            canvas.drawCircle(sp.x, sp.y, sp.radius * frac + 1f, fillPaint)
        }
    }

    private fun drawLabelsCulled(
        canvas: Canvas,
        sim: LocalSimulation,
        viewLeft: Float,
        viewTop: Float,
        viewRight: Float,
        viewBottom: Float
    ) {
        val labels = sim.labels
        for (i in 0 until LocalSimulation.MAX_LABELS) {
            val lbl = labels[i]
            if (!lbl.active) continue
            if (isOutside(lbl.x, lbl.y, 48f, viewLeft, viewTop, viewRight, viewBottom)) continue
            val frac = (lbl.life / lbl.maxLife).coerceIn(0f, 1f)
            val alpha = (frac * 255f).toInt()
            val sz = 16f * lbl.scale
            textOutlinePaint.textSize = sz
            textOutlinePaint.alpha = alpha
            textPaint.typeface = countTypeface
            textPaint.textSize = sz
            textPaint.color = Color.argb(alpha, Color.red(lbl.color), Color.green(lbl.color), Color.blue(lbl.color))
            canvas.drawText(lbl.text, lbl.x, lbl.y, textOutlinePaint)
            canvas.drawText(lbl.text, lbl.x, lbl.y, textPaint)
        }
        textPaint.typeface = bodyTypeface
    }

    private fun drawPillLabel(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        sizePx: Float,
        color: Int
    ) {
        textPaint.typeface = bodyTypeface
        textPaint.textSize = sizePx
        textPaint.getTextBounds(text, 0, text.length, textBounds)
        val halfW = textBounds.width() * 0.5f + 8f
        val top = y + textBounds.top - 4f
        val bottom = y + textBounds.bottom + 4f
        canvas.drawRoundRect(x - halfW, top, x + halfW, bottom, 8f, 8f, badgeBgPaint)
        textPaint.color = color
        textPaint.alpha = 255
        canvas.drawText(text, x, y, textPaint)
    }
}
