package com.example.audio

import android.content.Context

/**
 * Vibration is intentionally disabled across core gameplay to ensure
 * a calm, zero-shake, zero-vibration mobile experience.
 */
class HapticsController(@Suppress("UNUSED_PARAMETER") context: Context) {
    @Volatile
    var enabled: Boolean = false

    fun tap() = Unit
    fun clash() = Unit
    fun parry() = Unit
    fun kill() = Unit
    fun damage() = Unit
}
