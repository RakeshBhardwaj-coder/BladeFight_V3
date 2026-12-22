package com.example.engine

import android.content.Context
import android.graphics.*
import android.util.Xml
import androidx.core.graphics.PathParser
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

internal data class GradientStop(val offset: Float, val color: Int)

internal sealed class SvgGradientDef {
    data class Radial(
        val cxFrac: Float,
        val cyFrac: Float,
        val rFrac: Float,
        val stops: List<GradientStop>
    ) : SvgGradientDef()

    data class Linear(
        val x1Frac: Float,
        val y1Frac: Float,
        val x2Frac: Float,
        val y2Frac: Float,
        val stops: List<GradientStop>
    ) : SvgGradientDef()
}

internal sealed class SvgCommand {
    data class PushGroup(val transform: Matrix) : SvgCommand()
    object PopGroup : SvgCommand()
    data class DrawShape(
        val kind: String, // "circle", "ellipse", "rect", "polygon", "path", "line"
        val attrs: Map<String, String>,
        val transform: Matrix?
    ) : SvgCommand()
}

class ParsedSvgSheet internal constructor(
    val width: Float,
    val height: Float,
    val cols: Int,
    val rows: Int,
    private val gradients: Map<String, SvgGradientDef>,
    private val cellCommands: List<List<SvgCommand>>
) {
    val count: Int get() = cellCommands.size

    fun renderCellBitmap(index: Int, outSize: Int = 160): Bitmap {
        val bmp = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        renderCellToCanvas(canvas, index, outSize.toFloat(), outSize.toFloat())
        return bmp
    }

    fun renderCellToCanvas(canvas: Canvas, index: Int, targetW: Float, targetH: Float) {
        if (index < 0 || index >= cellCommands.size) return
        val cellW = width / cols.toFloat()
        val cellH = height / rows.toFloat()
        val col = index % cols
        val row = index / cols
        val cellOriginX = col * cellW
        val cellOriginY = row * cellH
        val scale = min(targetW / cellW, targetH / cellH) * 0.94f

        canvas.save()
        canvas.translate(targetW * 0.5f, targetH * 0.5f)
        canvas.scale(scale, scale)
        canvas.translate(-(cellOriginX + cellW * 0.5f), -(cellOriginY + cellH * 0.5f))

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        for (cmd in cellCommands[index]) {
            when (cmd) {
                is SvgCommand.PushGroup -> {
                    canvas.save()
                    canvas.concat(cmd.transform)
                }
                SvgCommand.PopGroup -> {
                    canvas.restore()
                }
                is SvgCommand.DrawShape -> {
                    drawShape(canvas, cmd, fillPaint, strokePaint)
                }
            }
        }
        canvas.restore()
    }

    private fun drawShape(
        canvas: Canvas,
        cmd: SvgCommand.DrawShape,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val a = cmd.attrs
        val path = buildPath(cmd.kind, a) ?: return
        val bounds = RectF()
        path.computeBounds(bounds, true)

        val opacity = a["opacity"]?.toFloatOrNull() ?: 1f
        val fillStr = a["fill"] ?: "#000000"
        val strokeStr = a["stroke"]
        val strokeW = a["stroke-width"]?.toFloatOrNull() ?: 0f

        canvas.save()
        if (cmd.transform != null) canvas.concat(cmd.transform)

        if (fillStr != "none") {
            fillPaint.shader = null
            fillPaint.color = Color.BLACK
            fillPaint.alpha = (255 * opacity).toInt().coerceIn(0, 255)
            if (fillStr.startsWith("url(#")) {
                val id = fillStr.removePrefix("url(#").removeSuffix(")")
                fillPaint.shader = buildShader(gradients[id], bounds)
            } else {
                fillPaint.color = parseColorSafe(fillStr, opacity)
            }
            canvas.drawPath(path, fillPaint)
        }

        if (!strokeStr.isNullOrBlank() && strokeStr != "none" && strokeW > 0f) {
            strokePaint.color = parseColorSafe(strokeStr, opacity)
            strokePaint.strokeWidth = strokeW
            strokePaint.strokeCap = when (a["stroke-linecap"]) {
                "round" -> Paint.Cap.ROUND
                "square" -> Paint.Cap.SQUARE
                else -> Paint.Cap.BUTT
            }
            strokePaint.strokeJoin = when (a["stroke-linejoin"]) {
                "round" -> Paint.Join.ROUND
                "bevel" -> Paint.Join.BEVEL
                else -> Paint.Join.MITER
            }
            canvas.drawPath(path, strokePaint)
        }

        canvas.restore()
    }

    private fun buildPath(kind: String, a: Map<String, String>): Path? {
        return when (kind) {
            "circle" -> {
                val cx = a["cx"]?.toFloatOrNull() ?: 0f
                val cy = a["cy"]?.toFloatOrNull() ?: 0f
                val r = a["r"]?.toFloatOrNull() ?: 0f
                Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
            }
            "ellipse" -> {
                val cx = a["cx"]?.toFloatOrNull() ?: 0f
                val cy = a["cy"]?.toFloatOrNull() ?: 0f
                val rx = a["rx"]?.toFloatOrNull() ?: 0f
                val ry = a["ry"]?.toFloatOrNull() ?: 0f
                Path().apply { addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), Path.Direction.CW) }
            }
            "rect" -> {
                val x = a["x"]?.toFloatOrNull() ?: 0f
                val y = a["y"]?.toFloatOrNull() ?: 0f
                val w = a["width"]?.toFloatOrNull() ?: 0f
                val h = a["height"]?.toFloatOrNull() ?: 0f
                val rx = a["rx"]?.toFloatOrNull() ?: 0f
                val ry = a["ry"]?.toFloatOrNull() ?: rx
                Path().apply { addRoundRect(RectF(x, y, x + w, y + h), rx, ry, Path.Direction.CW) }
            }
            "line" -> {
                val x1 = a["x1"]?.toFloatOrNull() ?: 0f
                val y1 = a["y1"]?.toFloatOrNull() ?: 0f
                val x2 = a["x2"]?.toFloatOrNull() ?: 0f
                val y2 = a["y2"]?.toFloatOrNull() ?: 0f
                Path().apply {
                    moveTo(x1, y1)
                    lineTo(x2, y2)
                }
            }
            "polygon" -> {
                val pts = a["points"]?.trim()?.split(Regex("[\\s,]+"))
                    ?.mapNotNull { it.toFloatOrNull() } ?: return null
                if (pts.size < 4) return null
                Path().apply {
                    moveTo(pts[0], pts[1])
                    var i = 2
                    while (i + 1 < pts.size) {
                        lineTo(pts[i], pts[i + 1])
                        i += 2
                    }
                    close()
                }
            }
            "path" -> {
                val d = a["d"] ?: return null
                try {
                    PathParser.createPathFromPathData(d)
                } catch (_: Throwable) {
                    null
                }
            }
            else -> null
        }
    }

    private fun buildShader(def: SvgGradientDef?, bounds: RectF): Shader? {
        def ?: return null
        val w = max(1f, bounds.width())
        val h = max(1f, bounds.height())
        return when (def) {
            is SvgGradientDef.Radial -> {
                val colors = def.stops.map { it.color }.toIntArray()
                val offsets = def.stops.map { it.offset }.toFloatArray()
                val cx = bounds.left + w * def.cxFrac
                val cy = bounds.top + h * def.cyFrac
                val r = max(w, h) * def.rFrac
                RadialGradient(cx, cy, max(1f, r), colors, offsets, Shader.TileMode.CLAMP)
            }
            is SvgGradientDef.Linear -> {
                val colors = def.stops.map { it.color }.toIntArray()
                val offsets = def.stops.map { it.offset }.toFloatArray()
                LinearGradient(
                    bounds.left + w * def.x1Frac,
                    bounds.top + h * def.y1Frac,
                    bounds.left + w * def.x2Frac,
                    bounds.top + h * def.y2Frac,
                    colors,
                    offsets,
                    Shader.TileMode.CLAMP
                )
            }
        }
    }

    private fun parseColorSafe(raw: String, opacity: Float): Int {
        return try {
            val base = Color.parseColor(raw.trim())
            if (opacity >= 0.999f) base
            else {
                val a = (Color.alpha(base) * opacity).toInt().coerceIn(0, 255)
                Color.argb(a, Color.red(base), Color.green(base), Color.blue(base))
            }
        } catch (_: Throwable) {
            Color.BLACK
        }
    }
}

object SvgSheetRenderer {
    fun loadSvgSheet(context: Context, assetPath: String, cols: Int, rows: Int): ParsedSvgSheet {
        context.assets.open(assetPath).use { stream ->
            return parse(stream, cols, rows)
        }
    }

    private fun parse(stream: InputStream, cols: Int, rows: Int): ParsedSvgSheet {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")

        var svgW = 1000f
        var svgH = 1000f
        val gradients = mutableMapOf<String, SvgGradientDef>()
        val cells = mutableListOf<List<SvgCommand>>()

        var currentGradId: String? = null
        var currentGradIsRadial = true
        var gradParams = FloatArray(4)
        var currentStops = mutableListOf<GradientStop>()

        var groupDepth = 0
        var activeCellCmds: MutableList<SvgCommand>? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val name = parser.name
            when (event) {
                XmlPullParser.START_TAG -> {
                    val attrs = readAttrs(parser)
                    when (name) {
                        "svg" -> {
                            svgW = attrs["width"]?.toFloatOrNull() ?: svgW
                            svgH = attrs["height"]?.toFloatOrNull() ?: svgH
                        }
                        "radialGradient" -> {
                            currentGradId = attrs["id"]
                            currentGradIsRadial = true
                            gradParams = floatArrayOf(
                                parseFrac(attrs["cx"], 0.5f),
                                parseFrac(attrs["cy"], 0.5f),
                                parseFrac(attrs["r"], 0.5f),
                                0f
                            )
                            currentStops = mutableListOf()
                        }
                        "linearGradient" -> {
                            currentGradId = attrs["id"]
                            currentGradIsRadial = false
                            gradParams = floatArrayOf(
                                parseFrac(attrs["x1"], 0f),
                                parseFrac(attrs["y1"], 0f),
                                parseFrac(attrs["x2"], 0f),
                                parseFrac(attrs["y2"], 1f)
                            )
                            currentStops = mutableListOf()
                        }
                        "stop" -> {
                            val off = parseFrac(attrs["offset"], 0f)
                            val colStr = attrs["stop-color"] ?: "#FFFFFF"
                            val col = try { Color.parseColor(colStr) } catch (_: Throwable) { Color.WHITE }
                            currentStops.add(GradientStop(off, col))
                        }
                        "g" -> {
                            if (groupDepth == 0) {
                                activeCellCmds = mutableListOf()
                            }
                            groupDepth++
                            val mat = parseTransform(attrs["transform"])
                            activeCellCmds?.add(SvgCommand.PushGroup(mat))
                        }
                        "circle", "ellipse", "rect", "polygon", "path", "line" -> {
                            val mat = attrs["transform"]?.let { parseTransform(it) }
                            activeCellCmds?.add(SvgCommand.DrawShape(name, attrs, mat))
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (name) {
                        "radialGradient", "linearGradient" -> {
                            val id = currentGradId
                            if (id != null && currentStops.isNotEmpty()) {
                                gradients[id] = if (currentGradIsRadial) {
                                    SvgGradientDef.Radial(gradParams[0], gradParams[1], gradParams[2], currentStops)
                                } else {
                                    SvgGradientDef.Linear(gradParams[0], gradParams[1], gradParams[2], gradParams[3], currentStops)
                                }
                            }
                            currentGradId = null
                        }
                        "g" -> {
                            activeCellCmds?.add(SvgCommand.PopGroup)
                            groupDepth = max(0, groupDepth - 1)
                            if (groupDepth == 0 && activeCellCmds != null) {
                                cells.add(activeCellCmds!!)
                                activeCellCmds = null
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }

        return ParsedSvgSheet(svgW, svgH, cols, rows, gradients, cells)
    }

    private fun readAttrs(parser: XmlPullParser): Map<String, String> {
        val map = HashMap<String, String>(parser.attributeCount)
        for (i in 0 until parser.attributeCount) {
            map[parser.getAttributeName(i)] = parser.getAttributeValue(i)
        }
        return map
    }

    private fun parseFrac(raw: String?, fallback: Float): Float {
        val s = raw?.trim() ?: return fallback
        return if (s.endsWith("%")) {
            (s.dropLast(1).toFloatOrNull() ?: (fallback * 100f)) / 100f
        } else {
            s.toFloatOrNull() ?: fallback
        }
    }

    private val TRANSFORM_REGEX = Regex("(translate|scale|rotate)\\(([^)]+)\\)")

    private fun parseTransform(raw: String?): Matrix {
        val mat = Matrix()
        if (raw.isNullOrBlank()) return mat
        for (m in TRANSFORM_REGEX.findAll(raw)) {
            val op = m.groupValues[1]
            val args = m.groupValues[2].trim().split(Regex("[\\s,]+"))
                .mapNotNull { it.toFloatOrNull() }
            when (op) {
                "translate" -> {
                    val tx = args.getOrElse(0) { 0f }
                    val ty = args.getOrElse(1) { 0f }
                    mat.preTranslate(tx, ty)
                }
                "scale" -> {
                    val sx = args.getOrElse(0) { 1f }
                    val sy = args.getOrElse(1) { sx }
                    mat.preScale(sx, sy)
                }
                "rotate" -> {
                    val deg = args.getOrElse(0) { 0f }
                    if (args.size >= 3) {
                        mat.preRotate(deg, args[1], args[2])
                    } else {
                        mat.preRotate(deg)
                    }
                }
            }
        }
        return mat
    }
}
