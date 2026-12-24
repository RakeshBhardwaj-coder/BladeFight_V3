package com.example.engine

import android.content.Context
import android.graphics.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt

class SpriteAtlasManager(private val context: Context) {
    private val swordCache = ConcurrentHashMap<String, Bitmap>()
    private val arenaPatternCache = ConcurrentHashMap<String, Bitmap>()
    private val assetImageCache = ConcurrentHashMap<String, Bitmap>()
    @Volatile
    private var defaultSmileyBitmap: Bitmap? = null
    private val warmUpStarted = AtomicBoolean(false)
    private val pendingFaceJobs = ConcurrentHashMap.newKeySet<String>()
    private val warmUpScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val faceSheet by lazy {
        SvgSheetRenderer.loadSvgSheet(
            context,
            FaceCustomizerCatalog.FACE_SHEET_SPEC.assetPath,
            FaceCustomizerCatalog.FACE_SHEET_SPEC.cols,
            FaceCustomizerCatalog.FACE_SHEET_SPEC.rows
        )
    }
    private val eyeSheet by lazy {
        SvgSheetRenderer.loadSvgSheet(
            context,
            FaceCustomizerCatalog.EYE_SHEET_SPEC.assetPath,
            FaceCustomizerCatalog.EYE_SHEET_SPEC.cols,
            FaceCustomizerCatalog.EYE_SHEET_SPEC.rows
        )
    }
    private val mouthSheet by lazy {
        SvgSheetRenderer.loadSvgSheet(
            context,
            FaceCustomizerCatalog.MOUTH_SHEET_SPEC.assetPath,
            FaceCustomizerCatalog.MOUTH_SHEET_SPEC.cols,
            FaceCustomizerCatalog.MOUTH_SHEET_SPEC.rows
        )
    }

    private val faceCellsCache = ConcurrentHashMap<Int, Bitmap>()
    private val eyeCellsCache = ConcurrentHashMap<Int, Bitmap>()
    private val mouthCellsCache = ConcurrentHashMap<Int, Bitmap>()
    private val composedFaceCache = ConcurrentHashMap<String, Bitmap>()

    fun warmUpAsync(customFace: CustomFaceConfig, skinId: String) {
        if (!warmUpStarted.compareAndSet(false, true)) return
        warmUpScope.launch {
            try {
                getDefaultSmileyBitmap()
                getSwordBitmap(skinId)
                // Parse SVG sheets off the main thread
                faceSheet.count
                eyeSheet.count
                mouthSheet.count
                if (customFace.enabled) {
                    getCustomFaceBitmap(customFace, 256)
                    getCustomFaceBitmap(customFace, 180)
                }
                for (botIdx in 0 until 12) {
                    getBotFaceBitmap(botIdx)
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun getFaceCellBitmap(index: Int): Bitmap {
        FaceCustomizerCatalog.getExclusiveFace(index)?.let { ex ->
            return faceCellsCache.getOrPut(index) {
                val bmp = Bitmap.createBitmap(140, 140, Bitmap.Config.ARGB_8888)
                val loaded = loadAssetBitmap(ex.assetPath, 256)
                if (loaded != null) {
                    val c = Canvas(bmp)
                    val pad = 6f
                    val dst = RectF(pad, pad, 140f - pad, 140f - pad)
                    val src = Rect(0, 0, loaded.width, loaded.height)
                    c.drawBitmap(loaded, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    loaded.recycle()
                }
                bmp
            }
        }
        return faceCellsCache.getOrPut(index) { faceSheet.renderCellBitmap(index, 140) }
    }

    fun getEyeCellBitmap(index: Int): Bitmap =
        eyeCellsCache.getOrPut(index) { eyeSheet.renderCellBitmap(index, 140) }

    fun getMouthCellBitmap(index: Int): Bitmap =
        mouthCellsCache.getOrPut(index) { mouthSheet.renderCellBitmap(index, 140) }

    fun getDefaultSmileyBitmap(): Bitmap {
        defaultSmileyBitmap?.let { return it }
        val bmp = drawDefaultSmileyBitmap(256)
        defaultSmileyBitmap = bmp
        return bmp
    }

    private fun faceCacheKey(cfg: CustomFaceConfig, size: Int): String =
        "${cfg.faceIndex}_${cfg.eyeIndex}_${cfg.mouthIndex}_${cfg.faceTint}_${(cfg.eyeScale * 100).roundToInt()}_${(cfg.eyeY * 100).roundToInt()}_${(cfg.mouthScale * 100).roundToInt()}_${(cfg.mouthY * 100).roundToInt()}_$size"

    fun getCustomFaceBitmap(cfg: CustomFaceConfig, size: Int = 256): Bitmap {
        if (!cfg.enabled) return getDefaultSmileyBitmap()
        val key = faceCacheKey(cfg, size)
        return composedFaceCache.getOrPut(key) {
            composeCustomFaceBitmap(cfg, size)
        }
    }

    fun getCustomFaceOrFallback(cfg: CustomFaceConfig, size: Int = 256): Bitmap {
        if (!cfg.enabled) return getDefaultSmileyBitmap()
        val key = faceCacheKey(cfg, size)
        composedFaceCache[key]?.let { return it }
        if (pendingFaceJobs.add(key)) {
            warmUpScope.launch {
                try {
                    composedFaceCache.getOrPut(key) { composeCustomFaceBitmap(cfg, size) }
                } catch (_: Throwable) {
                } finally {
                    pendingFaceJobs.remove(key)
                }
            }
        }
        return getDefaultSmileyBitmap()
    }

    private fun botFaceConfig(faceIndex: Int): CustomFaceConfig = CustomFaceConfig(
        enabled = true,
        faceIndex = faceIndex % FaceCustomizerCatalog.FACE_SHEET_SPEC.count,
        eyeIndex = (faceIndex * 3 + 7) % FaceCustomizerCatalog.EYE_SHEET_SPEC.count,
        mouthIndex = (faceIndex * 5 + 2) % FaceCustomizerCatalog.MOUTH_SHEET_SPEC.count,
        faceTint = FaceCustomizerCatalog.FACE_TINT_OPTIONS[(faceIndex % FaceCustomizerCatalog.FACE_TINT_OPTIONS.size)].id
    )

    fun getBotFaceBitmap(faceIndex: Int): Bitmap {
        if (faceIndex < 0) return getDefaultSmileyBitmap()
        return getCustomFaceBitmap(botFaceConfig(faceIndex), 192)
    }

    fun getBotFaceOrFallback(faceIndex: Int): Bitmap {
        if (faceIndex < 0) return getDefaultSmileyBitmap()
        return getCustomFaceOrFallback(botFaceConfig(faceIndex), 192)
    }

    private fun composeCustomFaceBitmap(cfg: CustomFaceConfig, size: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = size.toFloat()

        // Exclusive illustrated PNG faces (Days 3, 5, 7) render directly without SVG overlays or tint multiplication
        FaceCustomizerCatalog.getExclusiveFace(cfg.faceIndex)?.let { ex ->
            val loaded = loadAssetBitmap(ex.assetPath, size.coerceAtLeast(160))
            if (loaded != null) {
                val pad = s * 0.04f
                val dst = RectF(pad, pad, s - pad, s - pad)
                val src = Rect(0, 0, loaded.width, loaded.height)
                canvas.drawBitmap(loaded, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                loaded.recycle()
                return out
            }
        }

        // 1. Base face shape rendered into temp bitmap so tinting affects only the face base
        val faceIdx = cfg.faceIndex.coerceIn(0, faceSheet.count - 1)
        val faceLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val faceCanvas = Canvas(faceLayer)
        faceSheet.renderCellToCanvas(faceCanvas, faceIdx, s, s)

        val tintOpt = FaceCustomizerCatalog.FACE_TINT_OPTIONS.find { it.id == cfg.faceTint }
        if (tintOpt?.colorHex != null) {
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(tintOpt.colorHex.toInt(), PorterDuff.Mode.MULTIPLY)
            }
            val tinted = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            Canvas(tinted).drawBitmap(faceLayer, 0f, 0f, tintPaint)
            canvas.drawBitmap(tinted, 0f, 0f, null)
            tinted.recycle()
        } else {
            canvas.drawBitmap(faceLayer, 0f, 0f, null)
        }
        faceLayer.recycle()

        val meta = FaceCustomizerCatalog.FACE_SHAPES_META.getOrElse(faceIdx) { FaceShapeMeta("Default") }

        // 2. Eyes layer
        val eyeIdx = cfg.eyeIndex.coerceIn(0, eyeSheet.count - 1)
        val eyeScale = (meta.eyeScale * cfg.eyeScale).coerceIn(0.65f, 1.35f)
        val eyeSize = s * 0.56f * eyeScale
        val eyeYPos = s * (0.43f + meta.eyeY + cfg.eyeY)
        canvas.save()
        canvas.translate((s - eyeSize) * 0.5f, eyeYPos - eyeSize * 0.5f)
        eyeSheet.renderCellToCanvas(canvas, eyeIdx, eyeSize, eyeSize)
        canvas.restore()

        // 3. Mouth layer
        val mouthIdx = cfg.mouthIndex.coerceIn(0, mouthSheet.count - 1)
        val mouthScale = (meta.mouthScale * cfg.mouthScale).coerceIn(0.65f, 1.35f)
        val mouthSize = s * 0.42f * mouthScale
        val mouthYPos = s * (0.67f + meta.mouthY + cfg.mouthY)
        canvas.save()
        canvas.translate((s - mouthSize) * 0.5f, mouthYPos - mouthSize * 0.5f)
        mouthSheet.renderCellToCanvas(canvas, mouthIdx, mouthSize, mouthSize)
        canvas.restore()

        return out
    }

    fun getSwordBitmap(skinId: String): Bitmap {
        val skin = GameCatalog.SWORD_SKINS.find { it.id == skinId } ?: GameCatalog.SWORD_SKINS.first()
        return swordCache.getOrPut(skin.id) {
            drawCartoonSwordBitmap(skin)
        }
    }

    fun getArenaPatternBitmap(mapId: String): Bitmap? {
        val map = GameCatalog.ARENA_MAPS.find { it.id == mapId } ?: GameCatalog.ARENA_MAPS.firstOrNull()
        if (map == null || map.assetFile.isBlank()) return null
        return arenaPatternCache.getOrPut(map.id) {
            loadAssetBitmap(map.assetFile, maxDim = 256) ?: return null
        }
    }

    fun getAssetBitmap(assetPath: String, maxDim: Int = 512): Bitmap? {
        return assetImageCache.getOrPut("$assetPath:$maxDim") {
            loadAssetBitmap(assetPath, maxDim) ?: return null
        }
    }

    private fun loadAssetBitmap(assetPath: String, maxDim: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Throwable) {
            null
        }
    }

    private fun drawDefaultSmileyBitmap(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = size / 128f
        canvas.scale(s, s)

        val ink = Color.parseColor("#101521")
        val fillTop = Color.parseColor("#FFF7B2")
        val fillMid = Color.parseColor("#FFD426")
        val fillBottom = Color.parseColor("#EA7C08")

        val cy = 64f
        val r = 54f
        val headFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                46f, cy - 22f, r + 14f,
                intArrayOf(fillTop, fillMid, fillBottom),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val headStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = ink
            strokeWidth = 7.2f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawCircle(64f, cy, r, headFill)

        // Cel-shaded bottom shadow crescent
        val headClip = Path().apply { addCircle(64f, cy, r - 2f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(headClip)
        val celShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 140, 45, 0) }
        canvas.drawCircle(76f, cy + 20f, r * 0.96f, celShadow)
        canvas.drawCircle(64f, cy, r, headFill.apply { alpha = 115 })
        canvas.restore()

        canvas.drawCircle(64f, cy, r, headStroke)

        // Rosy cheeks
        val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(105, 251, 95, 130) }
        canvas.drawOval(RectF(36f - 10f, cy + 10f - 5.8f, 36f + 10f, cy + 10f + 5.8f), cheekPaint)
        canvas.drawOval(RectF(92f - 10f, cy + 10f - 5.8f, 92f + 10f, cy + 10f + 5.8f), cheekPaint)

        // Expressive cartoon brows
        val browPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = ink
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(37f, cy - 23f, 52f, cy - 19f, browPaint)
        canvas.drawLine(91f, cy - 23f, 76f, cy - 19f, browPaint)

        // Eyes with shiny highlights
        val eyeY = cy - 7f
        val eyeOff = 18.5f
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        canvas.drawOval(RectF(64f - eyeOff - 6.8f, eyeY - 8.4f, 64f - eyeOff + 6.8f, eyeY + 8.4f), eyePaint)
        canvas.drawOval(RectF(64f + eyeOff - 6.8f, eyeY - 8.4f, 64f + eyeOff + 6.8f, eyeY + 8.4f), eyePaint)

        val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(64f - eyeOff - 2.2f, eyeY - 2.8f, 2.7f, glintPaint)
        canvas.drawCircle(64f + eyeOff - 2.2f, eyeY - 2.8f, 2.7f, glintPaint)
        canvas.drawCircle(64f - eyeOff + 2.4f, eyeY + 3.2f, 1.3f, glintPaint)
        canvas.drawCircle(64f + eyeOff + 2.4f, eyeY + 3.2f, 1.3f, glintPaint)

        // Confident grin
        val smilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = ink
            strokeWidth = 5.6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(RectF(64f - 20f, cy + 5f - 18f, 64f + 20f, cy + 5f + 18f), 28f, 124f, false, smilePaint)
        return bmp
    }

    private fun drawCartoonSwordBitmap(skin: SwordSkinDef): Bitmap {
        val w = 144
        val h = 288
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(1.5f, 1.5f) // Draw sharp 1.5x supersampled cartoon vector blades

        val tier = skin.tier.coerceIn(1, 20)
        val ink = Color.parseColor("#101521")
        val bladeBase = skin.bladeColor.toInt()
        val bladeBright = mixWhite(bladeBase, 0.56f)
        val bladeShadow = shadeColor(bladeBase, 0.66f)
        val edgeColor = skin.edgeColor.toInt()
        val edgeBright = mixWhite(edgeColor, 0.58f)
        val coreColor = skin.coreColor.toInt()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = ink
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

        if (tier >= 4) {
            fillPaint.shader = RadialGradient(
                48f, 84f, 44f,
                intArrayOf(withAlpha(edgeColor, 95), withAlpha(edgeColor, 0)),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawOval(RectF(10f, 10f, 86f, 162f), fillPaint)
            fillPaint.shader = null
        }

        val bladePath = Path().apply {
            when (tier % 5) {
                2 -> {
                    moveTo(52f, 9f)
                    quadTo(74f, 48f, 67f, 132f)
                    lineTo(34f, 132f)
                    quadTo(35f, 58f, 42f, 28f)
                    close()
                }
                3 -> {
                    moveTo(48f, 8f); lineTo(66f, 36f); lineTo(59f, 54f); lineTo(69f, 74f)
                    lineTo(60f, 96f); lineTo(68f, 114f); lineTo(63f, 132f); lineTo(33f, 132f)
                    lineTo(28f, 114f); lineTo(36f, 96f); lineTo(27f, 74f); lineTo(37f, 54f); lineTo(30f, 36f)
                    close()
                }
                4 -> {
                    moveTo(48f, 8f); lineTo(71f, 34f); lineTo(67f, 132f)
                    lineTo(29f, 132f); lineTo(25f, 34f); close()
                }
                0 -> {
                    moveTo(48f, 7f); lineTo(66f, 36f); lineTo(61f, 88f); lineTo(71f, 106f)
                    lineTo(64f, 132f); lineTo(32f, 132f); lineTo(25f, 106f); lineTo(35f, 88f); lineTo(30f, 36f)
                    close()
                }
                else -> {
                    moveTo(48f, 8f); lineTo(65f, 38f); lineTo(64f, 132f)
                    lineTo(32f, 132f); lineTo(31f, 38f); close()
                }
            }
        }

        canvas.save()
        canvas.clipPath(bladePath)
        fillPaint.color = bladeBase
        canvas.drawRect(14f, 4f, 82f, 138f, fillPaint)
        fillPaint.color = bladeShadow
        canvas.drawRect(48f, 4f, 84f, 138f, fillPaint)

        // Crisp cel-shaded left highlight bevel
        fillPaint.color = bladeBright
        val bevel = Path().apply {
            moveTo(48f, 7f); lineTo(29f, 38f); lineTo(31f, 134f)
            lineTo(42f, 134f); lineTo(41f, 42f); close()
        }
        canvas.drawPath(bevel, fillPaint)

        // Glowing central rune fuller
        fillPaint.color = edgeColor
        canvas.drawRoundRect(RectF(43f, 32f, 53f, 126f), 4.5f, 4.5f, fillPaint)
        fillPaint.color = edgeBright
        canvas.drawRoundRect(RectF(45f, 36f, 49f, 120f), 2.5f, 2.5f, fillPaint)

        // Sharp cartoon diagonal shine bands
        fillPaint.color = Color.argb(235, 255, 255, 255)
        val glint = Path().apply {
            moveTo(32f, 48f); lineTo(44f, 36f); lineTo(44f, 44f); lineTo(32f, 56f); close()
        }
        canvas.drawPath(glint, fillPaint)
        val glint2 = Path().apply {
            moveTo(32f, 64f); lineTo(42f, 54f); lineTo(42f, 59f); lineTo(32f, 69f); close()
        }
        canvas.drawPath(glint2, fillPaint)
        canvas.restore()

        strokePaint.strokeWidth = 5.2f
        canvas.drawPath(bladePath, strokePaint)

        // Grip
        fillPaint.color = Color.parseColor("#7C2D12")
        val gripRect = RectF(41f, 140f, 55f, 170f)
        canvas.drawRoundRect(gripRect, 5f, 5f, fillPaint)
        strokePaint.strokeWidth = 4.5f
        canvas.drawRoundRect(gripRect, 5f, 5f, strokePaint)

        val leatherStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            strokeWidth = 2.6f
            strokeCap = Paint.Cap.ROUND
        }
        for (gy in listOf(148f, 155f, 162f)) {
            canvas.drawLine(43f, gy, 53f, gy - 3f, leatherStroke)
        }

        // Crossguard
        val guardPath = Path().apply {
            if (tier >= 10) {
                moveTo(13f, 121f); quadTo(48f, 136f, 83f, 121f)
                lineTo(76f, 143f); quadTo(48f, 149f, 20f, 143f); close()
            } else {
                moveTo(19f, 127f); quadTo(48f, 135f, 77f, 127f)
                lineTo(73f, 144f); quadTo(48f, 148f, 23f, 144f); close()
            }
        }
        fillPaint.color = edgeColor
        canvas.drawPath(guardPath, fillPaint)
        canvas.save()
        canvas.clipPath(guardPath)
        fillPaint.color = edgeBright
        canvas.drawRect(12f, 120f, 84f, 131f, fillPaint)
        canvas.restore()
        strokePaint.strokeWidth = 4.6f
        canvas.drawPath(guardPath, strokePaint)

        // Guard gem
        fillPaint.color = coreColor
        canvas.drawCircle(48f, 136f, 6.6f, fillPaint)
        strokePaint.strokeWidth = 3.2f
        canvas.drawCircle(48f, 136f, 6.6f, strokePaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(46f, 133.5f, 2.2f, fillPaint)

        // Pommel
        fillPaint.color = edgeColor
        canvas.drawCircle(48f, 174f, 10f, fillPaint)
        strokePaint.strokeWidth = 4.5f
        canvas.drawCircle(48f, 174f, 10f, strokePaint)
        fillPaint.color = Color.parseColor("#FFFBEB")
        canvas.drawCircle(45f, 171f, 3f, fillPaint)

        return bmp
    }

    private fun mixWhite(c: Int, amt: Float): Int {
        val r = (Color.red(c) * (1f - amt) + 255f * amt).roundToInt().coerceIn(0, 255)
        val g = (Color.green(c) * (1f - amt) + 255f * amt).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(c) * (1f - amt) + 255f * amt).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun shadeColor(c: Int, factor: Float): Int {
        val r = (Color.red(c) * factor).roundToInt().coerceIn(0, 255)
        val g = (Color.green(c) * factor).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(c) * factor).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun withAlpha(c: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))
}
