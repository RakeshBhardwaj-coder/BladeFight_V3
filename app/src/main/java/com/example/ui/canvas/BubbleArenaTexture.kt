package com.example.ui.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.annotation.DrawableRes
import com.example.R

/**
 * Zero-GC cached seamless marble arena textures backed by BitmapShader (TileMode.MIRROR).
 * Default arena is "purple_marble" (Royal Purple).
 */
object BubbleArenaTexture {
    private val cachedBitmaps = HashMap<String, Bitmap>(6)

    @DrawableRes
    fun drawableResFor(pattern: String): Int = when (pattern) {
        "crimson_marble" -> R.drawable.arena_crimson_marble
        "teal_marble" -> R.drawable.arena_teal_marble
        "blue_marble" -> R.drawable.arena_blue_marble
        "green_marble" -> R.drawable.arena_green_marble
        "slate_marble" -> R.drawable.arena_slate_marble
        else -> R.drawable.arena_purple_marble
    }

    fun getMarbleShader(context: Context, pattern: String): BitmapShader {
        val key = if (pattern.endsWith("_marble")) pattern else "purple_marble"
        val bmp = synchronized(cachedBitmaps) {
            cachedBitmaps[key] ?: BitmapFactory.decodeResource(
                context.resources,
                drawableResFor(key)
            ).also { cachedBitmaps[key] = it }
        }
        return BitmapShader(bmp, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR)
    }
}
