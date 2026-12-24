package com.example.model

enum class ScreenMode {
    MAIN_MENU,
    PLAYING
}

enum class ActiveModal {
    WORKSHOP,
    FACE,
    ARENAS,
    ARMORY,
    SHOP,
    DAILY_REWARDS,
    LEADERBOARD,
    ACCOUNT,
    ROOM,
    SETTINGS
}

data class SimPlayer(
    val id: String,
    var name: String,
    val isLocal: Boolean = false,
    val isBot: Boolean = false,
    val isFriend: Boolean = false,
    val isRemotePeer: Boolean = false,
    var characterId: String = "crimson_knight",
    var skinId: String = "molten_edge",
    var colorTheme: String = "crimson",
    var botFaceIndex: Int = -1,
    var customFace: CustomFaceConfig? = null,
    var deathMessage: String = "Better luck next time!",
    // Spatial state
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var aimAngle: Float = 0f,
    var orbitPhase: Float = 0f,
    // Logarithmic single-ring geometry (updated only when swordCount changes)
    var bodyRadius: Float = 33f,
    var ringRadius: Float = 70f,
    var swordCount: Int = 5,
    var visualSwordCount: Int = 5,
    var cachedCountText: String = "5",
    var cachedCountForValue: Int = 5,
    // Skill/Level progression (drives starting swords, orbit speed, dash speed, recovery)
    var skillLevel: Int = 1,
    // Combat & disarming recovery
    var clashAccum: Float = 0f,
    var clashCooldown: Float = 0f,
    var skillRetainCounter: Int = 0,
    var clashFlashTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    // Elimination fade-out / scale-down animation (no shake, no freeze)
    var alive: Boolean = true,
    var deathAnimTimer: Float = 0f,
    var spawnProtectTimer: Float = 0f,
    var shieldMaxDuration: Float = 3.0f,
    // Boost / Dash (finite nitro energy with recharge cooldown when exhausted)
    var boostEnergy: Float = 100f,
    var boosting: Boolean = false,
    var boostExhausted: Boolean = false,
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var dashDirX: Float = 1f,
    var dashDirY: Float = 0f,
    var driftIntensity: Float = 0f,
    var driftSign: Float = 1f,
    var nitroPulse: Float = 0f,
    // Score / Economy / Progression (purely sword count + coins, zero stat levels)
    var kills: Int = 0,
    var score: Int = 0,
    var coins: Int = 0,
    var bankedCoins: Int = 0,
    var totalCoinsCollected: Int = 0,
    var maxBladesReached: Int = 5,
    var streakKills: Int = 0,
    var streakTimer: Float = 0f,
    var isKing: Boolean = false,
    var isHost: Boolean = false,
    var hp: Int = 100,
    var maxHp: Int = 100,
    var tauntBubbleText: String = "",
    var tauntBubbleTimer: Float = 0f,
    // AI steering state
    var aiRespawnTimer: Float = 0f,
    var aiTargetX: Float = 0f,
    var aiTargetY: Float = 0f,
    var aiDirTimer: Float = 0f,
    var lastHitById: String? = null
)

/**
 * Pooled ground pickup (sword or coin) — zero allocation during gameplay.
 * When scattered from a clash, uses lightweight lerp from (x, y) to (targetX, targetY).
 */
class PooledPickup {
    var active: Boolean = false
    var kind: Int = KIND_COIN // 0 = coin, 1 = sword
    var x: Float = 0f
    var y: Float = 0f
    var targetX: Float = 0f
    var targetY: Float = 0f
    var scatterLerp: Float = 1f // < 1f while gliding to resting spot
    var vx: Float = 0f
    var vy: Float = 0f
    var z: Float = 0f
    var vz: Float = 0f
    var spinSpeed: Float = 0f
    var value: Int = 1
    var skinIdx: Int = 0
    var angle: Float = 0f
    var radius: Float = 12f
    var ttl: Float = 60f
    var pickupDelay: Float = 0f
    // Intrusive spatial grid next pointer (zero-GC)
    var nextInCell: Int = -1

    companion object {
        const val KIND_COIN = 0
        const val KIND_SWORD = 1
    }
}

/**
 * Pooled ultra-soft clash spark dot — zero allocation during combat.
 */
class PooledSpark {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var color: Int = 0xFFFEF08A.toInt()
    var radius: Float = 4f
    var life: Float = 0f
    var maxLife: Float = 0.22f
}

/**
 * Pooled lightweight floating label (e.g. "+1", "+5", "KO") — zero allocation.
 */
class PooledLabel {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vy: Float = -42f
    var text: String = ""
    var color: Int = 0xFFFACC15.toInt()
    var scale: Float = 1f
    var life: Float = 0f
    var maxLife: Float = 0.55f
}

data class LiveLeaderEntry(
    val name: String,
    val swords: Int,
    val score: Int,
    val isLocal: Boolean,
    val isKing: Boolean,
    val isRemotePeer: Boolean = false,
    val isFriend: Boolean = false,
    val kills: Int = 0,
    val alive: Boolean = true
)

data class SyncedPlayerDetail(
    val id: String,
    val name: String,
    val isLocal: Boolean,
    val isRemotePeer: Boolean,
    val isFriend: Boolean,
    val isKing: Boolean,
    val isHost: Boolean,
    val alive: Boolean,
    val swords: Int,
    val score: Int,
    val kills: Int,
    val coins: Int,
    val hp: Int,
    val maxHp: Int,
    val level: Int,
    val distance: Int,
    val characterId: String,
    val skinId: String,
    val colorTheme: String
)

data class MinimapDot(
    val x: Float,
    val y: Float,
    val kind: String, // "friend", "danger", "prey", "pickup"
    val isKing: Boolean = false,
    val isRemotePeer: Boolean = false,
    val name: String = ""
)

data class MinimapSnapshot(
    val localX: Float = 0f,
    val localY: Float = 0f,
    val localAlive: Boolean = false,
    val dots: List<MinimapDot> = emptyList()
)

data class HudSnapshot(
    val alive: Boolean = true,
    val playerName: String = "Warrior",
    val characterId: String = "crimson_knight",
    val colorTheme: String = "crimson",
    val score: Int = 0,
    val coins: Int = 0,
    val bankedCoins: Int = 0,
    val kills: Int = 0,
    val skillLevel: Int = 1,
    val swordCount: Int = 5,
    val formattedSwordCount: String = "5",
    val bladeSkin: SwordSkinDef = GameCatalog.SWORD_SKINS.first(),
    val boostEnergy: Int = 100,
    val boosting: Boolean = false,
    val boostExhausted: Boolean = false,
    val dashCooldown: Float = 0f,
    val dashMaxCooldown: Float = 1.2f,
    val isDashing: Boolean = false,
    val matchTime: Float = 0f,
    val remainingTime: Float = GameConstants.MATCH_DURATION_SECONDS,
    val arenaRadius: Float = GameConstants.ARENA_RADIUS,
    val aliveCount: Int = 0,
    val enemyCount: Int = 0,
    val friendCount: Int = 0,
    val isKing: Boolean = false,
    val rank: Int = 1,
    val totalInArena: Int = 1,
    val boostMagnetLeft: Float = 0f,
    val boostSpeedLeft: Float = 0f,
    val boostZoomLeft: Float = 0f,
    val boostShieldLeft: Float = 0f,
    val boostMaxDuration: Float = 20f,
    val shieldMaxDuration: Float = 3f,
    val chargesMagnet: Int = 1,
    val chargesSpeed: Int = 1,
    val chargesZoom: Int = 1,
    val chargesShield: Int = 1,
    val topLeaders: List<LiveLeaderEntry> = emptyList(),
    val minimap: MinimapSnapshot = MinimapSnapshot(),
    val roomCode: String? = null,
    val btPeerName: String? = null,
    val btCoopAllies: Boolean = false,
    val friendsOnly: Boolean = false,
    val roomMaxPlayers: Int = 4,
    val roomJoinedCount: Int = 1,
    val onlinePlayers: List<SyncedPlayerDetail> = emptyList()
)

data class ActiveHookBanner(
    val title: String,
    val subtitle: String = "",
    val accentHex: Long = 0xFFFBBF24
)

data class KillFeedEntry(
    val id: Long,
    val killer: String,
    val victim: String,
    val isLocalKiller: Boolean = false,
    val isLocalVictim: Boolean = false
)

data class KillConfirmBanner(
    val id: Long,
    val victimName: String,
    val title: String,
    val gratitude: String,
    val combo: Int,
    val tier: String,
    val rewardCoins: Int
)

data class KillerSpotlight(
    val key: Long,
    val killerName: String,
    val killerCharacterId: String,
    val deathMessage: String
)

data class MatchSummary(
    val reason: String, // "eliminated", "victory", "timeout", "outside_zone"
    val victory: Boolean = false,
    val score: Int = 0,
    val kills: Int = 0,
    val bossKills: Int = 0,
    val pvpKills: Int = 0,
    val survivalTime: Float = 0f,
    val maxBlades: Int = 2,
    val coinsEarned: Int = 0,
    val bankedCoins: Int = 0,
    val coinsRobbed: Int = 0,
    val coinsLostToRobbery: Int = 0,
    val xpEarned: Int = 0,
    val killerName: String? = null,
    val killerCharacterId: String? = null,
    val deathMessage: String? = null,
    val autoRespawn: Boolean = false,
    val topPlayers: List<PodiumEntry> = emptyList()
)

data class PodiumEntry(
    val name: String,
    val kills: Int,
    val score: Int,
    val isLocal: Boolean,
    val swords: Int = 0,
    val coins: Int = 0,
    val level: Int = 1
)
