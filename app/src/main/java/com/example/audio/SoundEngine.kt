package com.example.audio

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import com.example.model.PlayerSettings
import java.util.concurrent.ConcurrentHashMap

/**
 * Minimalist, rate-limited mobile audio hook engine.
 * Built-in audio files were removed so custom compressed SFX/BGM (.ogg/.mp3)
 * can be dropped into res/raw and wired here with zero channel stacking.
 *
 * Supported hooks:
 * - BGM loop: ambient music ("lobby", "battle")
 * - Rate-limited SFX: "coin", "sword_pickup", "clash" (short cooldown prevents lag)
 * - Crisp SFX: "kill", "kill_confirm", "double_kill", "triple_kill", "mega_kill",
 *   "king_kill", "dash", "click", "playerDeath", "victory", "defeat"
 */
class SoundEngine(@Suppress("UNUSED_PARAMETER") private val context: Context) {
    @Volatile var masterVolume: Float = 1.0f
    @Volatile var musicVolume: Float = 0.38f
    @Volatile var sfxVolume: Float = 0.80f
    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicMode: String = "game"
    @Volatile var currentTheme: String = "lobby"
    @Volatile var customTrackName: String = ""

    private val lastPlayedMs = ConcurrentHashMap<String, Long>()

    private fun cooldownMsFor(name: String): Long = when (name) {
        "coin", "sword_pickup" -> 65L
        "clash" -> 95L
        "dash" -> 180L
        else -> 40L
    }

    fun applySettings(settings: PlayerSettings) {
        masterVolume = settings.masterVolume.coerceIn(0f, 1f)
        musicVolume = settings.musicVolume.coerceIn(0f, 1f)
        sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        musicEnabled = settings.musicEnabled
        sfxEnabled = settings.sfxEnabled
        musicMode = settings.musicMode
        customTrackName = settings.customMusicName
    }

    fun setTheme(theme: String) {
        currentTheme = theme
    }

    fun start() = Unit
    fun pause() = Unit
    fun resume() = Unit
    fun stop() = Unit

    fun setCustomMusicUri(@Suppress("UNUSED_PARAMETER") uri: Uri?, displayName: String = "") {
        customTrackName = displayName
    }

    fun clearCustomMusic() {
        customTrackName = ""
    }

    fun play(name: String) {
        if (!sfxEnabled || masterVolume <= 0f || sfxVolume <= 0f) return
        val now = SystemClock.elapsedRealtime()
        val prev = lastPlayedMs[name] ?: 0L
        if (now - prev < cooldownMsFor(name)) return
        lastPlayedMs[name] = now
        // Sound hook intentionally silent — wire custom SoundPool/MediaPlayer assets here.
    }
}
