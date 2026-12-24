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
            cachedBitmaps[key] ?: decodeCompactMarble(context, drawableResFor(key))
                .also { cachedBitmaps[key] = it }
        }
        return BitmapShader(bmp, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR)
    }

    private fun decodeCompactMarble(context: Context, @DrawableRes resId: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts)
            ?: Bitmap.createBitmap(64, 64, Bitmap.Config.RGB_565)
    }
}
