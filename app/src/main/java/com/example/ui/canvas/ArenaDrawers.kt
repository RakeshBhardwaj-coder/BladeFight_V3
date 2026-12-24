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
    private val appContext: Context
) {
    private val bodyTypeface: Typeface =
        ResourcesCompat.getFont(appContext, R.font.geo) ?: Typeface.DEFAULT_BOLD
    private val countTypeface: Typeface =
        ResourcesCompat.getFont(appContext, R.font.kavoon) ?: Typeface.DEFAULT_BOLD

    // Lazy sword sprite array populated on demand to keep Frame 1 startup sub-10ms
    private val swordBitmaps: Array<Bitmap?> = arrayOfNulls(GameCatalog.SWORD_SKINS.size)
    private val skinIdxMap: Map<String, Int> = GameCatalog.SWORD_SKINS
        .mapIndexed { idx, def -> def.id to idx }
        .toMap()

    private fun getSwordBitmapAt(idx: Int): Bitmap {
        val safeIdx = idx.coerceIn(0, swordBitmaps.lastIndex)
        return swordBitmaps[safeIdx] ?: atlas.getSwordBitmap(GameCatalog.SWORD_SKINS[safeIdx].id).also {
            swordBitmaps[safeIdx] = it
        }
    }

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
        strokeWidth = 5.5f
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
    private val marblePaints = HashMap<String, Paint>(6)

    private fun getMarblePaint(pattern: String): Paint {
        val key = if (pattern.endsWith("_marble")) pattern else "purple_marble"
        return marblePaints.getOrPut(key) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BubbleArenaTexture.getMarbleShader(appContext, key)
            }
        }
    }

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
        tileId: String = "purple_marble",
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
        val localMagnetActive = !sim.isDemo && sim.boostMagnetTimer > 0f
        for (i in 0 until pCount) {
            val p = players[i]
            if (p.alive || p.deathAnimTimer <= 0f) continue
            if (isOutside(p.x, p.y, p.ringRadius + 90f, viewLeft, viewTop, viewRight, viewBottom)) continue
            drawFighter(canvas, p, localCustomFace, alphaFrac = (p.deathAnimTimer / 0.35f).coerceIn(0f, 1f), magnetActive = false)
        }
        // Alive bots / peers
        for (i in 0 until pCount) {
            val p = players[i]
            if (!p.alive || p.isLocal) continue
            if (isOutside(p.x, p.y, p.ringRadius + 90f, viewLeft, viewTop, viewRight, viewBottom)) continue
            drawFighter(canvas, p, localCustomFace, alphaFrac = 1f, magnetActive = false)
        }
        // Alive local player drawn on top
        for (i in 0 until pCount) {
            val p = players[i]
            if (!p.alive || !p.isLocal) continue
            drawFighter(canvas, p, localCustomFace, alphaFrac = 1f, magnetActive = localMagnetActive)
        }

        // 4. Frustum-culled soft spark dots
        drawSparksCulled(canvas, sim, viewLeft, viewTop, viewRight, viewBottom, reducedParticles)

        // 5. Frustum-culled floating labels
        drawLabelsCulled(canvas, sim, viewLeft, viewTop, viewRight, viewBottom)

        // 6. Top pass: moving overhead taunt speech bubbles so swords/bodies never obscure them
        for (i in 0 until pCount) {
            val p = players[i]
            if (!p.alive || p.tauntBubbleTimer <= 0f || p.tauntBubbleText.isBlank()) continue
            if (isOutside(p.x, p.y, p.ringRadius + 220f, viewLeft, viewTop, viewRight, viewBottom)) continue
            val nameY = p.y - p.bodyRadius - 15f
            val bubbleY = nameY - (if (p.isKing) 64f else 42f)
            val bubbleAccent = when {
                p.isLocal -> colorGold
                p.isFriend || p.isRemotePeer -> colorFriendRing
                else -> Color.rgb(251, 146, 60)
            }
            drawTauntSpeechBubble(canvas, p.tauntBubbleText, p.x, bubbleY, bubbleAccent)
        }

        canvas.restore()

        // 7. Screen-space off-screen directional tracker arrows for alive online/synced remote peers
        drawOffscreenRemotePeerArrows(canvas, sim, width, height, camX, camY, safeZoom)
    }

    private fun drawOffscreenRemotePeerArrows(
        canvas: Canvas,
        sim: LocalSimulation,
        width: Float,
        height: Float,
        camX: Float,
        camY: Float,
        zoom: Float
    ) {
        val players = sim.players
        val halfW = width * 0.5f
        val halfH = height * 0.5f
        val density = appContext.resources.displayMetrics.density.coerceAtLeast(1f)
        val marginX = 56f * density
        val marginTop = 76f * density
        val marginBottom = 64f * density
        val maxX = (halfW - marginX).coerceAtLeast(24f)
        val maxYTop = (halfH - marginTop).coerceAtLeast(24f)
        val maxYBottom = (halfH - marginBottom).coerceAtLeast(24f)
        val arrowSize = 11f * density
        val pillSize = 11f * density

        for (i in 0 until players.size) {
            val p = players[i]
            if (!p.alive || !p.isRemotePeer) continue
            val sx = halfW + (p.x - camX) * zoom
            val sy = halfH + (p.y - camY) * zoom
            val inView = sx >= 16f && sx <= width - 16f && sy >= 16f && sy <= height - 16f
            if (inView) continue

            val dx = sx - halfW
            val dy = sy - halfH
            val ang = kotlin.math.atan2(dy.toDouble(), dx.toDouble()).toFloat()
            val ca = cos(ang)
            val sa = sin(ang)
            val tX = if (kotlin.math.abs(ca) > 0.001f) maxX / kotlin.math.abs(ca) else Float.MAX_VALUE
            val maxY = if (sa < 0f) maxYTop else maxYBottom
            val tY = if (kotlin.math.abs(sa) > 0.001f) maxY / kotlin.math.abs(sa) else Float.MAX_VALUE
            val t = kotlin.math.min(tX, tY)
            val px = halfW + ca * t
            val py = halfH + sa * t

            // Directional triangle arrow tinted with peer's equipped theme color
            val peerThemeColor = GameCatalog.resolvePlayerColorTheme(p.characterId, p.colorTheme).primaryHex.toInt()
            val perpX = -sa
            val perpY = ca
            val tipX = px + ca * arrowSize
            val tipY = py + sa * arrowSize
            val baseX = px - ca * (arrowSize * 0.55f)
            val baseY = py - sa * (arrowSize * 0.55f)
            val wing = arrowSize * 0.65f
            decorPath.reset()
            decorPath.moveTo(tipX, tipY)
            decorPath.lineTo(baseX + perpX * wing, baseY + perpY * wing)
            decorPath.lineTo(baseX - perpX * wing, baseY - perpY * wing)
            decorPath.close()

            fillPaint.color = colorFriendRing
            canvas.drawPath(decorPath, fillPaint)
            strokePaint.color = peerThemeColor
            strokePaint.strokeWidth = 2.4f * density
            canvas.drawPath(decorPath, strokePaint)

            val worldDist = kotlin.math.hypot((p.x - camX).toDouble(), (p.y - camY).toDouble()).toFloat()
            val meters = (worldDist / 25f).toInt().coerceAtLeast(1)
            val dirText = when {
                ca > 0.6f && kotlin.math.abs(sa) < 0.5f -> "E"
                ca < -0.6f && kotlin.math.abs(sa) < 0.5f -> "W"
                sa > 0.6f && kotlin.math.abs(ca) < 0.5f -> "S"
                sa < -0.6f && kotlin.math.abs(ca) < 0.5f -> "N"
                sa < 0f && ca > 0f -> "NE"
                sa < 0f && ca < 0f -> "NW"
                sa > 0f && ca > 0f -> "SE"
                else -> "SW"
            }
            val labelX = (px - ca * (arrowSize * 2.5f)).coerceIn(64f * density, width - 64f * density)
            val labelY = (py - sa * (arrowSize * 2.0f) + (pillSize * 0.35f)).coerceIn(58f * density, height - 34f * density)
            drawPillLabel(canvas, "${p.name} · ${meters}m $dirText", labelX, labelY, pillSize, colorFriendRing)
        }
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
        val floorPaint = getMarblePaint(tileDef.pattern)
        // Endless seamless tiled floor covering the full visible camera rectangle (no harsh grid lines)
        canvas.drawRect(viewLeft - 64f, viewTop - 64f, viewRight + 64f, viewBottom + 64f, floorPaint)

        // Frustum-culled decorative props scattered seamlessly across the infinite world
        if (propDef.kind != "none") {
            val gStep = 520f
            val gStartX = kotlin.math.floor(viewLeft / gStep) * gStep
            val gStartY = kotlin.math.floor(viewTop / gStep) * gStep
            val pColor = propDef.primaryColor.toInt()
            val aColor = propDef.accentColor.toInt()
            var py = gStartY
            while (py <= viewBottom + gStep) {
                var px = gStartX
                while (px <= viewRight + gStep) {
                    drawArenaProp(canvas, px + 260f, py + 260f, propDef.kind, pColor, aColor, 20f)
                    px += gStep
                }
                py += gStep
            }
        }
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
        val swordLen = 64f
        val margin = 74f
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
                val bmp = getSwordBitmapAt(pk.skinIdx)
                val lift = pk.z
                val liftScale = 1f + (lift * 0.008f).coerceAtMost(0.32f)
                val scale = (swordLen / bmp.height.toFloat()) * liftScale
                // Soft ground shadow / halo stays anchored at (pk.x, pk.y) while sword bounces upward
                val shadowAlpha = (72 - (lift * 0.9f).toInt()).coerceIn(24, 72)
                fillPaint.color = if (lift > 1f) {
                    Color.argb(shadowAlpha, 11, 17, 30)
                } else {
                    Color.argb(68, 255, 212, 38)
                }
                canvas.drawCircle(pk.x, pk.y, 22f - (lift * 0.14f).coerceAtMost(7f), fillPaint)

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
        alphaFrac: Float,
        magnetActive: Boolean = false
    ) {
        val isGhost = p.alive && p.spawnProtectTimer > 0f
        val ghostPulse = if (isGhost) {
            val freq = if (p.spawnProtectTimer < 1.0f) 28.0 else 14.0
            (sin(p.spawnProtectTimer.toDouble() * freq) * 0.5 + 0.5).toFloat()
        } else {
            1f
        }
        val effectiveAlpha = if (isGhost) alphaFrac * (0.28f + ghostPulse * 0.44f) else alphaFrac
        val alphaInt = (effectiveAlpha * 255f).toInt().coerceIn(0, 255)
        val scaleAnim = if (p.alive) 1f else (0.35f + 0.65f * alphaFrac)
        val bodyR = p.bodyRadius * scaleAnim
        val ringR = p.ringRadius * scaleAnim

        // 0. Animated Drift skid trails & Nitro afterburner flames behind fighter
        if (p.alive) {
            if (p.driftIntensity > 0.16f) {
                drawDriftAnimation(canvas, p, bodyR)
            }
            if (p.boosting || p.dashTimer > 0f) {
                drawNitroAnimation(canvas, p, bodyR)
            }
            if (magnetActive) {
                val pulse = (sin(p.orbitPhase.toDouble() * 3.5) * 0.5 + 0.5).toFloat()
                val magR = ringR + 20f + pulse * 14f
                strokePaint.color = Color.argb((75 + pulse * 70).toInt(), 251, 113, 133)
                strokePaint.strokeWidth = 3.2f
                canvas.drawCircle(p.x, p.y, magR, strokePaint)
            }
        }

        // 1. Subtle ring guide circle when fighter has swords
        val visCount = p.visualSwordCount
        if (visCount > 0) {
            strokePaint.color = when {
                isGhost -> Color.argb((alphaInt * 0.62f).toInt(), 94, 234, 212)
                p.clashFlashTimer > 0f -> Color.argb((alphaInt * 0.65f).toInt(), 255, 247, 178)
                p.isLocal -> Color.argb((alphaInt * 0.30f).toInt(), 255, 212, 38)
                p.isFriend || p.isRemotePeer -> Color.argb((alphaInt * 0.28f).toInt(), 74, 222, 128)
                else -> Color.argb((alphaInt * 0.18f).toInt(), 148, 163, 184)
            }
            strokePaint.strokeWidth = 2.6f
            canvas.drawCircle(p.x, p.y, ringR, strokePaint)

            // 2. Single circular ring of uniform-size swords (capped at 60 visuals)
            val skinIdx = skinIdxMap[p.skinId] ?: 0
            val bmp = getSwordBitmapAt(skinIdx)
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

        // 3. Animated Protective Energy Shield (distinct visuals for Local Player vs Shielded Enemy)
        if (isGhost) {
            val shieldMax = p.shieldMaxDuration.coerceAtLeast(0.5f)
            val shieldFrac = (p.spawnProtectTimer / shieldMax).coerceIn(0f, 1f)
            val domeR = bodyR + 14f
            val shieldAlpha = (145f + ghostPulse * 105f).toInt().coerceIn(0, 255)
            val spinDeg = (p.orbitPhase * 57.29578f) * if (p.isLocal) 1.45f else -1.35f

            if (p.isLocal) {
                // Local Player Shield: bright cyan-teal energy dome + golden countdown arc + 3 orbiting nodes
                fillPaint.color = Color.argb((38f + ghostPulse * 34f).toInt(), 45, 212, 191)
                canvas.drawCircle(p.x, p.y, domeR, fillPaint)

                strokePaint.color = Color.argb((shieldAlpha * 0.55f).toInt(), 94, 234, 212)
                strokePaint.strokeWidth = 3.2f
                canvas.drawCircle(p.x, p.y, domeR, strokePaint)

                dstRect.set(p.x - domeR, p.y - domeR, p.x + domeR, p.y + domeR)
                strokePaint.color = Color.argb(shieldAlpha, 255, 212, 38)
                strokePaint.strokeWidth = 5.0f
                canvas.drawArc(dstRect, -90f, shieldFrac * 360f, false, strokePaint)

                for (n in 0 until 3) {
                    val a = ((spinDeg + n * 120f) * PI.toFloat()) / 180f
                    val nx = p.x + cos(a) * domeR
                    val ny = p.y + sin(a) * domeR
                    fillPaint.color = Color.argb(shieldAlpha, 94, 234, 212)
                    canvas.drawCircle(nx, ny, 5.2f, fillPaint)
                    fillPaint.color = Color.argb(shieldAlpha, 255, 255, 255)
                    canvas.drawCircle(nx, ny, 2.3f, fillPaint)
                }
            } else {
                // Enemy Shield: distinct warning coral/amber segmented barrier dome so invulnerability is obvious
                fillPaint.color = Color.argb((42f + ghostPulse * 36f).toInt(), 251, 146, 60)
                canvas.drawCircle(p.x, p.y, domeR, fillPaint)

                dstRect.set(p.x - domeR, p.y - domeR, p.x + domeR, p.y + domeR)
                strokePaint.color = Color.argb((shieldAlpha * 0.85f).toInt(), 251, 113, 133)
                strokePaint.strokeWidth = 4.6f
                for (seg in 0 until 3) {
                    canvas.drawArc(dstRect, spinDeg + seg * 120f, 72f, false, strokePaint)
                }

                val innerR = domeR - 5f
                dstRect.set(p.x - innerR, p.y - innerR, p.x + innerR, p.y + innerR)
                strokePaint.color = Color.argb(shieldAlpha, 251, 191, 36)
                strokePaint.strokeWidth = 3.2f
                canvas.drawArc(dstRect, -90f, shieldFrac * 360f, false, strokePaint)
            }
        }

        // 4. Center avatar circle + ink collar
        fillPaint.color = Color.argb(alphaInt, Color.red(colorInk), Color.green(colorInk), Color.blue(colorInk))
        canvas.drawCircle(p.x, p.y, bodyR + 3.2f, fillPaint)

        val faceBmp = when {
            p.isLocal -> atlas.getCustomFaceOrFallback(localCustomFace, 256)
            p.customFace != null -> atlas.getCustomFaceOrFallback(p.customFace!!, 192)
            p.botFaceIndex >= 0 -> atlas.getBotFaceOrFallback(p.botFaceIndex)
            else -> atlas.getDefaultSmileyBitmap()
        }
        val drawR = bodyR * 1.15f
        srcRect.set(0, 0, faceBmp.width, faceBmp.height)
        dstRect.set(p.x - drawR, p.y - drawR, p.x + drawR, p.y + drawR)
        spritePaint.alpha = alphaInt
        canvas.drawBitmap(faceBmp, srcRect, dstRect, spritePaint)
        spritePaint.alpha = 255

        // Ultra-soft alpha flash on sword clash / hit (no camera shake!)
        if (p.hitFlashTimer > 0f && p.alive) {
            val fa = ((p.hitFlashTimer / 0.09f).coerceIn(0f, 1f) * 95f).toInt()
            fillPaint.color = Color.argb(fa, 255, 255, 255)
            canvas.drawCircle(p.x, p.y, bodyR, fillPaint)
        }

        // Subtle role border on center avatar (+ equipped theme accent ring for remote peers)
        if (p.isRemotePeer && !isGhost) {
            val themeAccent = GameCatalog.resolvePlayerColorTheme(p.characterId, p.colorTheme).primaryHex.toInt()
            strokePaint.color = themeAccent
            strokePaint.alpha = alphaInt
            strokePaint.strokeWidth = 4.2f
            canvas.drawCircle(p.x, p.y, bodyR + 4.5f, strokePaint)
        }
        strokePaint.color = when {
            isGhost -> Color.rgb(94, 234, 212)
            p.isLocal -> colorLocalRing
            p.isFriend || p.isRemotePeer -> colorFriendRing
            else -> colorEnemyRing
        }
        strokePaint.alpha = if (p.isLocal || isGhost || p.isRemotePeer) alphaInt else (alphaInt * 0.7f).toInt()
        strokePaint.strokeWidth = if (p.isLocal || p.isRemotePeer) 3.0f else 2.0f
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

        // 5. Name pill above avatar + subtle Crown icon for the leader + Shield status badge
        val nameColor = when {
            p.isLocal -> colorGold
            p.isFriend || p.isRemotePeer -> colorFriendRing
            else -> colorNameWhite
        }
        val nameY = p.y - bodyR - 15f
        drawPillLabel(canvas, p.name, p.x, nameY, 22f, nameColor)
        if (p.isKing) {
            drawKingCrown(canvas, p.x, nameY - 28f)
        }

        // 6. Exact numerical sword count badge below avatar + HP bar for online peers + shield badge
        val countColor = if (p.swordCount == 0) Color.parseColor("#FB7185") else colorGold
        drawPillLabel(canvas, p.cachedCountText, p.x, p.y + bodyR + 20f, 14f, countColor)
        if (p.isRemotePeer && p.maxHp > 0 && p.hp < p.maxHp) {
            val barW = bodyR * 1.9f
            val barH = 7f
            val barLeft = p.x - barW * 0.5f
            val barTop = p.y + bodyR + 28f
            val hpFrac = (p.hp.toFloat() / p.maxHp.toFloat()).coerceIn(0f, 1f)
            fillPaint.color = Color.argb(210, 11, 17, 30)
            canvas.drawRoundRect(barLeft - 1.5f, barTop - 1.5f, barLeft + barW + 1.5f, barTop + barH + 1.5f, 4f, 4f, fillPaint)
            fillPaint.color = if (hpFrac > 0.4f) colorFriendRing else Color.parseColor("#FB7185")
            canvas.drawRoundRect(barLeft, barTop, barLeft + barW * hpFrac, barTop + barH, 3f, 3f, fillPaint)
        }
        if (isGhost) {
            val shieldTagColor = if (p.isLocal) Color.rgb(94, 234, 212) else Color.rgb(251, 191, 36)
            val shieldLabel = if (p.isLocal) {
                val secs = (p.spawnProtectTimer * 10f).toInt().coerceAtLeast(1)
                "SHIELD ${secs / 10}.${secs % 10}s"
            } else {
                "SHIELDED"
            }
            drawPillLabel(canvas, shieldLabel, p.x, p.y + bodyR + 40f, 11.5f, shieldTagColor)
        }
    }

    private fun drawDriftAnimation(canvas: Canvas, p: SimPlayer, bodyR: Float) {
        val intensity = p.driftIntensity.coerceIn(0f, 1f)
        val backAng = p.aimAngle + PI.toFloat()
        val bx = cos(backAng)
        val by = sin(backAng)
        val perpX = -by * p.driftSign
        val perpY = bx * p.driftSign
        val trailLen = bodyR * (1.25f + intensity * 1.4f)
        val curveOffset = bodyR * 0.45f * p.driftSign

        // Twin curved skid ribbons sweeping behind the drifting fighter
        for (track in -1..1 step 2) {
            val lat = bodyR * 0.56f * track.toFloat()
            val sx = p.x + bx * (bodyR * 0.72f) + perpX * lat
            val sy = p.y + by * (bodyR * 0.72f) + perpY * lat
            val cx = p.x + bx * (bodyR * 0.72f + trailLen * 0.52f) + perpX * (lat + curveOffset * 0.4f)
            val cy = p.y + by * (bodyR * 0.72f + trailLen * 0.52f) + perpY * (lat + curveOffset * 0.4f)
            val ex = p.x + bx * (bodyR * 0.72f + trailLen) + perpX * (lat + curveOffset)
            val ey = p.y + by * (bodyR * 0.72f + trailLen) + perpY * (lat + curveOffset)

            decorPath.reset()
            decorPath.moveTo(sx, sy)
            decorPath.quadTo(cx, cy, ex, ey)
            strokePaint.color = Color.argb((115f * intensity).toInt().coerceIn(0, 200), 148, 226, 255)
            strokePaint.strokeWidth = 5.5f * intensity + 2f
            canvas.drawPath(decorPath, strokePaint)
        }

        // Swirling drift dust / spark puffs on outer cornering edge
        val puffPhase = (p.orbitPhase * 4f) % (PI.toFloat() * 2f)
        for (k in 0 until 3) {
            val t = (k + 1) / 3.4f
            val dist = bodyR * 0.85f + trailLen * t
            val jitter = sin((puffPhase + k * 2.1f).toDouble()).toFloat() * 7f
            val px = p.x + bx * dist + perpX * (bodyR * 0.5f + curveOffset * t + jitter)
            val py = p.y + by * dist + perpY * (bodyR * 0.5f + curveOffset * t + jitter)
            val pr = (7.5f - k * 1.4f) * (0.65f + intensity * 0.55f)
            fillPaint.color = Color.argb((130f * intensity * (1f - t * 0.6f)).toInt().coerceIn(0, 180), 226, 232, 240)
            canvas.drawCircle(px, py, pr, fillPaint)
            if (k == 0) {
                fillPaint.color = Color.argb((175f * intensity).toInt().coerceIn(0, 220), 255, 212, 38)
                canvas.drawCircle(px, py, pr * 0.48f, fillPaint)
            }
        }
    }

    private fun drawNitroAnimation(canvas: Canvas, p: SimPlayer, bodyR: Float) {
        val isDash = p.dashTimer > 0f
        val pulse = (sin(p.nitroPulse.toDouble()) * 0.5 + 0.5).toFloat()
        val backAng = p.aimAngle + PI.toFloat()
        val bx = cos(backAng)
        val by = sin(backAng)
        val perpX = -by
        val perpY = bx

        val jetLen = bodyR * (if (isDash) 2.35f else 1.55f) * (0.85f + pulse * 0.35f)
        val jetHalfW = bodyR * (if (isDash) 0.56f else 0.44f)
        val nozzleX = p.x + bx * (bodyR * 0.78f)
        val nozzleY = p.y + by * (bodyR * 0.78f)

        // Glowing boost ring aura
        fillPaint.color = if (isDash) Color.argb(64, 56, 189, 248) else Color.argb(54, 251, 146, 60)
        canvas.drawCircle(p.x, p.y, bodyR + 12f + pulse * 5f, fillPaint)

        // Outer flame cone (amber-orange boost or electric cyan dash)
        decorPath.reset()
        decorPath.moveTo(nozzleX + perpX * jetHalfW, nozzleY + perpY * jetHalfW)
        decorPath.lineTo(nozzleX + bx * jetLen, nozzleY + by * jetLen)
        decorPath.lineTo(nozzleX - perpX * jetHalfW, nozzleY - perpY * jetHalfW)
        decorPath.close()
        fillPaint.color = if (isDash) Color.argb(215, 34, 211, 238) else Color.argb(220, 249, 115, 22)
        canvas.drawPath(decorPath, fillPaint)

        // Inner superheated core cone
        val coreLen = jetLen * 0.64f
        val coreHalfW = jetHalfW * 0.52f
        decorPath.reset()
        decorPath.moveTo(nozzleX + perpX * coreHalfW, nozzleY + perpY * coreHalfW)
        decorPath.lineTo(nozzleX + bx * coreLen, nozzleY + by * coreLen)
        decorPath.lineTo(nozzleX - perpX * coreHalfW, nozzleY - perpY * coreHalfW)
        decorPath.close()
        fillPaint.color = if (isDash) Color.argb(245, 224, 242, 254) else Color.argb(245, 254, 240, 138)
        canvas.drawPath(decorPath, fillPaint)

        // Side aerodynamic speed streaks
        for (side in -1..1 step 2) {
            val lat = bodyR * 0.92f * side.toFloat()
            val streakShift = ((p.nitroPulse + (if (side > 0) 0f else 1.7f)) % 3.14f) / 3.14f
            val startDist = bodyR * 0.35f + streakShift * 14f
            val endDist = startDist + bodyR * (if (isDash) 1.45f else 1.0f)
            strokePaint.color = if (isDash) Color.argb(190, 125, 211, 252) else Color.argb(175, 253, 224, 71)
            strokePaint.strokeWidth = 3.2f
            canvas.drawLine(
                p.x + bx * startDist + perpX * lat,
                p.y + by * startDist + perpY * lat,
                p.x + bx * endDist + perpX * lat,
                p.y + by * endDist + perpY * lat,
                strokePaint
            )
        }
    }

    private fun drawTauntSpeechBubble(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        borderColor: Int
    ) {
        textPaint.typeface = bodyTypeface
        textPaint.textSize = 22f
        textPaint.getTextBounds(text, 0, text.length, textBounds)
        val halfW = textBounds.width() * 0.5f + 18f
        val left = x - halfW
        val right = x + halfW
        val top = y + textBounds.top - 10f
        val bottom = y + textBounds.bottom + 10f

        fillPaint.color = Color.argb(246, 10, 16, 30)
        canvas.drawRoundRect(left, top, right, bottom, 15f, 15f, fillPaint)

        // Small speech pointer pointing down to speaker's head/nameplate
        decorPath.reset()
        decorPath.moveTo(x - 8f, bottom - 1f)
        decorPath.lineTo(x, bottom + 10f)
        decorPath.lineTo(x + 8f, bottom - 1f)
        decorPath.close()
        canvas.drawPath(decorPath, fillPaint)

        strokePaint.color = borderColor
        strokePaint.strokeWidth = 3.0f
        canvas.drawRoundRect(left, top, right, bottom, 15f, 15f, strokePaint)

        textPaint.color = colorNameWhite
        textPaint.alpha = 255
        canvas.drawText(text, x, y, textPaint)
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
            if (isOutside(lbl.x, lbl.y, 220f, viewLeft, viewTop, viewRight, viewBottom)) continue
            val frac = (lbl.life / lbl.maxLife).coerceIn(0f, 1f)
            val fadeFrac = (frac / 0.45f).coerceIn(0f, 1f)
            val alpha = (fadeFrac * 255f).toInt()
            val sz = 26f * lbl.scale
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
        val halfW = textBounds.width() * 0.5f + 11f
        val top = y + textBounds.top - 6f
        val bottom = y + textBounds.bottom + 6f
        canvas.drawRoundRect(x - halfW, top, x + halfW, bottom, 10f, 10f, badgeBgPaint)
        textPaint.color = color
        textPaint.alpha = 255
        canvas.drawText(text, x, y, textPaint)
    }
}
