package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.SystemClock
import com.example.R
import com.example.model.PlayerSettings
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Low-latency SoundPool + MediaPlayer audio engine for BladeFight.io.
 *
 * Assets in res/raw:
 * - bgm_arcade_groove.ogg (110 BPM seamless looping soundtrack)
 * - sfx_click.ogg (0.2s UI click & subtle dash pop)
 * - sfx_pickup.ogg (0.3s ascending marimba/chime item pickup)
 * - sfx_clash.ogg (0.42s metallic sword clash & whoosh)
 * - sfx_kill.ogg (1.0s punchy KO impact, chime & coin shimmer)
 * - sfx_shield.ogg (1.0s rising warm shield activation shimmer)
 * - sfx_victory_fanfare.ogg (8.0s celebratory brassy fanfare jingle)
 */
class SoundEngine(private val context: Context) {
    @Volatile var masterVolume: Float = 1.0f
    @Volatile var musicVolume: Float = 0.42f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicMode: String = "game"
    @Volatile var currentTheme: String = "lobby"
    @Volatile var customTrackName: String = ""

    @Volatile private var customMusicUri: Uri? = null
    @Volatile private var isStarted: Boolean = false
    @Volatile private var isPaused: Boolean = false
    @Volatile private var fanfarePlaying: Boolean = false

    private val audioLock = Any()
    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "BladeFight-Audio").apply { isDaemon = true }
    }
    private val lastPlayedMs = ConcurrentHashMap<String, Long>()
    private val loadedSamples = ConcurrentHashMap<Int, Boolean>()

    @Volatile private var soundPool: SoundPool? = null
    @Volatile private var clickSoundId: Int = 0
    @Volatile private var pickupSoundId: Int = 0
    @Volatile private var clashSoundId: Int = 0
    @Volatile private var killSoundId: Int = 0
    @Volatile private var shieldSoundId: Int = 0

    private var bgmPlayer: MediaPlayer? = null
    private var loadedBgmKey: String? = null
    private var fanfarePlayer: MediaPlayer? = null
    private var fanfarePausedMidway: Boolean = false

    private fun runOnAudioThread(block: () -> Unit) {
        try {
            audioExecutor.execute(block)
        } catch (_: Throwable) {
        }
    }

    internal fun cooldownMsFor(name: String): Long = when (name) {
        "coin", "sword_pickup" -> 65L
        "clash", "guardBreak", "swordBreak", "parry" -> 95L
        "dash" -> 180L
        "shield" -> 250L
        "victory" -> 1000L
        else -> 40L
    }

    private fun nowMs(): Long = try {
        SystemClock.elapsedRealtime()
    } catch (_: Throwable) {
        System.currentTimeMillis()
    }

    fun applySettings(settings: PlayerSettings) {
        masterVolume = settings.masterVolume.coerceIn(0f, 1f)
        musicVolume = settings.musicVolume.coerceIn(0f, 1f)
        sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        musicEnabled = settings.musicEnabled
        sfxEnabled = settings.sfxEnabled
        musicMode = settings.musicMode
        customTrackName = settings.customMusicName
        val parsedUri = settings.customMusicUri.takeIf { it.isNotBlank() }?.let {
            try {
                Uri.parse(it)
            } catch (_: Throwable) {
                null
            }
        }
        customMusicUri = parsedUri
        runOnAudioThread {
            synchronized(audioLock) {
                if (isStarted) {
                    updateBgmStateLocked()
                    updateFanfareVolumeLocked()
                }
            }
        }
    }

    fun setTheme(theme: String) {
        currentTheme = theme
        runOnAudioThread {
            synchronized(audioLock) {
                // Stop any lingering end-of-match victory fanfare when starting battle or returning to lobby
                stopFanfareLocked()
                if (isStarted) {
                    updateBgmStateLocked()
                }
            }
        }
    }

    fun start() {
        isStarted = true
        isPaused = false
        runOnAudioThread {
            synchronized(audioLock) {
                if (isStarted) {
                    ensureSoundPoolLocked()
                    updateBgmStateLocked()
                }
            }
        }
    }

    fun pause() {
        isPaused = true
        runOnAudioThread {
            synchronized(audioLock) {
                try {
                    soundPool?.autoPause()
                } catch (_: Throwable) {
                }
                try {
                    if (bgmPlayer?.isPlaying == true) {
                        bgmPlayer?.pause()
                    }
                } catch (_: Throwable) {
                }
                try {
                    if (fanfarePlayer?.isPlaying == true) {
                        fanfarePlayer?.pause()
                        fanfarePausedMidway = true
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun resume() {
        isPaused = false
        runOnAudioThread {
            synchronized(audioLock) {
                try {
                    soundPool?.autoResume()
                } catch (_: Throwable) {
                }
                if (isStarted && !isPaused) {
                    if (fanfarePausedMidway) {
                        fanfarePausedMidway = false
                        try {
                            if (sfxEnabled && masterVolume > 0f && sfxVolume > 0f) {
                                updateFanfareVolumeLocked()
                                fanfarePlayer?.start()
                            } else {
                                stopFanfareLocked()
                            }
                        } catch (_: Throwable) {
                            stopFanfareLocked()
                        }
                    }
                    updateBgmStateLocked()
                }
            }
        }
    }

    fun stop() {
        isStarted = false
        isPaused = false
        runOnAudioThread {
            synchronized(audioLock) {
                stopFanfareLocked()
                releaseBgmLocked()
                releaseSoundPoolLocked()
            }
        }
    }

    fun setCustomMusicUri(uri: Uri?, displayName: String = "") {
        customMusicUri = uri
        customTrackName = displayName
        if (uri != null) {
            musicMode = "custom"
        }
        runOnAudioThread {
            synchronized(audioLock) {
                loadedBgmKey = null
                if (isStarted) {
                    updateBgmStateLocked()
                }
            }
        }
    }

    fun clearCustomMusic() {
        customMusicUri = null
        customTrackName = ""
        if (musicMode == "custom") {
            musicMode = "game"
        }
        runOnAudioThread {
            synchronized(audioLock) {
                loadedBgmKey = null
                if (isStarted) {
                    updateBgmStateLocked()
                }
            }
        }
    }

    fun play(name: String) {
        if (!sfxEnabled || masterVolume <= 0f || sfxVolume <= 0f || isPaused) return
        val now = nowMs()
        val prev = lastPlayedMs[name] ?: 0L
        if (now - prev < cooldownMsFor(name)) return
        lastPlayedMs[name] = now

        if (name == "victory") {
            runOnAudioThread { playVictoryFanfare() }
            return
        }

        val pool = soundPool
        if (pool == null) {
            runOnAudioThread {
                synchronized(audioLock) { ensureSoundPoolLocked() }
            }
            return
        }

        val (soundId, gain, rate) = resolveSfxSpec(name) ?: return
        if (soundId == 0) return

        val vol = (masterVolume * sfxVolume * gain).coerceIn(0f, 1f)
        if (vol <= 0f) return
        try {
            if (loadedSamples[soundId] == true) {
                pool.play(soundId, vol, vol, 1, 0, rate)
            }
        } catch (_: Throwable) {
        }
    }

    private fun resolveSfxSpec(name: String): Triple<Int, Float, Float>? = when (name) {
        "click" -> Triple(clickSoundId, 1.0f, 1.0f)
        "dash" -> Triple(clickSoundId, 0.68f, 1.24f)
        "coin" -> Triple(pickupSoundId, 0.94f, 1.0f)
        "sword_pickup" -> Triple(pickupSoundId, 1.0f, 1.12f)
        "tierUp" -> Triple(pickupSoundId, 1.0f, 1.25f)
        "clash" -> Triple(clashSoundId, 1.0f, 1.0f)
        "guardBreak", "swordBreak" -> Triple(clashSoundId, 0.95f, 0.86f)
        "parry" -> Triple(clashSoundId, 1.0f, 1.24f)
        "kill", "kill_confirm" -> Triple(killSoundId, 1.0f, 1.0f)
        "double_kill" -> Triple(killSoundId, 1.0f, 1.06f)
        "triple_kill" -> Triple(killSoundId, 1.0f, 1.12f)
        "mega_kill", "king_kill" -> Triple(killSoundId, 1.0f, 1.18f)
        "shield", "levelUp", "perkPick" -> Triple(shieldSoundId, 1.0f, 1.0f)
        "playerDeath", "defeat" -> Triple(clashSoundId, 0.82f, 0.72f)
        else -> null
    }

    private fun ensureSoundPoolLocked() {
        if (soundPool != null) return
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSamples[sampleId] = true
                }
            }
            clickSoundId = pool.load(context, R.raw.sfx_click, 1)
            pickupSoundId = pool.load(context, R.raw.sfx_pickup, 1)
            clashSoundId = pool.load(context, R.raw.sfx_clash, 1)
            killSoundId = pool.load(context, R.raw.sfx_kill, 1)
            shieldSoundId = pool.load(context, R.raw.sfx_shield, 1)
            soundPool = pool
        } catch (_: Throwable) {
            soundPool = null
        }
    }

    private fun releaseSoundPoolLocked() {
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
        soundPool = null
        loadedSamples.clear()
        clickSoundId = 0
        pickupSoundId = 0
        clashSoundId = 0
        killSoundId = 0
        shieldSoundId = 0
    }

    private fun shouldPlayMusic(): Boolean =
        isStarted && !isPaused && musicEnabled && musicMode != "off" &&
            masterVolume > 0f && musicVolume > 0f

    private fun computeEffectiveBgmVolume(): Float {
        if (!shouldPlayMusic()) return 0f
        val themeGain = if (currentTheme == "battle") 1.0f else 0.78f
        val duckGain = if (fanfarePlaying) 0.20f else 1.0f
        return (masterVolume * musicVolume * themeGain * duckGain).coerceIn(0f, 1f)
    }

    private fun desiredBgmKey(): String {
        val custom = customMusicUri
        return if (musicMode == "custom" && custom != null) {
            "custom:$custom"
        } else {
            "game"
        }
    }

    private fun updateBgmStateLocked() {
        if (!shouldPlayMusic()) {
            try {
                if (bgmPlayer?.isPlaying == true) {
                    bgmPlayer?.pause()
                }
            } catch (_: Throwable) {
            }
            return
        }

        val targetKey = desiredBgmKey()
        if (bgmPlayer == null || loadedBgmKey != targetKey) {
            releaseBgmLocked()
            bgmPlayer = createBgmPlayerLocked(targetKey)
            loadedBgmKey = if (bgmPlayer != null) targetKey else null
        }

        val player = bgmPlayer ?: return
        val vol = computeEffectiveBgmVolume()
        try {
            player.setVolume(vol, vol)
            if (!player.isPlaying) {
                player.start()
            }
        } catch (_: Throwable) {
            releaseBgmLocked()
        }
    }

    private fun createBgmPlayerLocked(targetKey: String): MediaPlayer? {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        if (targetKey.startsWith("custom:")) {
            val uri = customMusicUri
            if (uri != null) {
                try {
                    return MediaPlayer().apply {
                        setAudioAttributes(attrs)
                        setDataSource(context, uri)
                        isLooping = true
                        prepare()
                    }
                } catch (_: Throwable) {
                    // Fall back cleanly to built-in soundtrack
                }
            }
        }

        return try {
            val afd = context.resources.openRawResourceFd(R.raw.bgm_arcade_groove)
            afd.use { fd ->
                MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    isLooping = true
                    prepare()
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun releaseBgmLocked() {
        try {
            bgmPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            bgmPlayer?.release()
        } catch (_: Throwable) {
        }
        bgmPlayer = null
        loadedBgmKey = null
    }

    private fun playVictoryFanfare() {
        synchronized(audioLock) {
            if (!sfxEnabled || masterVolume <= 0f || sfxVolume <= 0f || isPaused) return
            stopFanfareLocked()
            val vol = (masterVolume * sfxVolume).coerceIn(0f, 1f)
            if (vol <= 0f) return
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val afd = context.resources.openRawResourceFd(R.raw.sfx_victory_fanfare)
                val player = afd.use { fd ->
                    MediaPlayer().apply {
                        setAudioAttributes(attrs)
                        setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                        isLooping = false
                        prepare()
                    }
                }
                player.setVolume(vol, vol)
                player.setOnCompletionListener {
                    synchronized(audioLock) {
                        stopFanfareLocked()
                        if (isStarted) {
                            updateBgmStateLocked()
                        }
                    }
                }
                player.setOnErrorListener { _, _, _ ->
                    synchronized(audioLock) {
                        stopFanfareLocked()
                        if (isStarted) {
                            updateBgmStateLocked()
                        }
                    }
                    true
                }
                fanfarePlayer = player
                fanfarePlaying = true
                fanfarePausedMidway = false
                if (isStarted) {
                    updateBgmStateLocked()
                }
                player.start()
            } catch (_: Throwable) {
                stopFanfareLocked()
            }
        }
    }

    private fun updateFanfareVolumeLocked() {
        val player = fanfarePlayer ?: return
        val vol = if (sfxEnabled) (masterVolume * sfxVolume).coerceIn(0f, 1f) else 0f
        try {
            player.setVolume(vol, vol)
        } catch (_: Throwable) {
        }
    }

    private fun stopFanfareLocked() {
        fanfarePlaying = false
        fanfarePausedMidway = false
        try {
            fanfarePlayer?.setOnCompletionListener(null)
            fanfarePlayer?.setOnErrorListener(null)
            if (fanfarePlayer?.isPlaying == true) {
                fanfarePlayer?.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            fanfarePlayer?.release()
        } catch (_: Throwable) {
        }
        fanfarePlayer = null
    }
}
