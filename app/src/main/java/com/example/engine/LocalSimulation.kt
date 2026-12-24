package com.example.engine

import com.example.model.*
import com.example.multiplayer.BtGamePacket
import kotlin.math.*
import kotlin.random.Random

data class SimEvents(
    val sounds: MutableList<String> = mutableListOf(),
    val banners: MutableList<String> = mutableListOf(),
    val killFeed: MutableList<KillFeedEntry> = mutableListOf(),
    var killConfirm: KillConfirmBanner? = null,
    var killerSpotlight: KillerSpotlight? = null,
    var matchSummary: MatchSummary? = null,
    var respawnRequested: Boolean = false
)

/**
 * Zero-GC, locked-60-FPS 2D top-down Sword.io / Worms Zone-style arena engine.
 *
 * Key architecture:
 * - Pre-warmed fixed Object Pools for ground pickups (swords + coins), sparks, and floating labels.
 * - Intrusive flat-array SpatialGrid for O(1) pickup collection & magnetic pull.
 * - Strict single-ring swords with logarithmic scaling & visual cap (60 rendered, exact count tracked).
 * - Zero screen shake, zero freeze frames, zero stat levels.
 */
class LocalSimulation(
    val isDemo: Boolean = false,
    var mapId: String = "default_arena",
    val maxBots: Int = if (isDemo) 8 else 11,
    val friendSlots: Int = 0,
    val friendsOnly: Boolean = false,
    var roomMaxPlayers: Int = 4
) {
    companion object {
        const val MAX_PICKUPS = 320
        const val MAX_SPARKS = 140
        const val MAX_LABELS = 32
        const val TARGET_SCATTER_SWORDS = 65
        const val TARGET_SCATTER_COINS = 75
        const val NO_RESPAWN_AFTER_SECONDS = 240f
        const val AUTO_BANK_THRESHOLD = 300
        const val MAX_MATCH_COINS = 2500
        const val GHOST_MODE_SECONDS = 3.0f

        // Zero-GC modular spatial hash grid supporting infinite world coordinates
        private const val GRID_CELL_SIZE = 240f
        private const val GRID_CELL_COUNT = 1024 // power of 2
        private const val GRID_HASH_MASK = GRID_CELL_COUNT - 1
    }

    // Active fighter roster
    val players = ArrayList<SimPlayer>(24)

    // Pre-warmed Object Pools (zero allocation during active gameplay)
    val pickups = Array(MAX_PICKUPS) { PooledPickup() }
    val sparks = Array(MAX_SPARKS) { PooledSpark() }
    val labels = Array(MAX_LABELS) { PooledLabel() }
    private var pickupCursor = 0
    private var sparkCursor = 0
    private var labelCursor = 0

    // Intrusive spatial hash grid heads (IntArray, cleared with fill(-1) each tick)
    private val gridHeads = IntArray(GRID_CELL_COUNT) { -1 }

    // Reusable buffers to avoid GC in leaderboard / event dispatch
    private val sortIndices = IntArray(32)
    private val skinIndexMap: Map<String, Int> = GameCatalog.SWORD_SKINS
        .mapIndexed { idx, def -> def.id to idx }
        .toMap()

    // Cached state
    var localId: String = "local_player"
    var matchTime: Float = 0f
    var matchEnded: Boolean = false
    var firstBloodClaimed: Boolean = false
    var kingId: String? = null
    var lastKillerId: String? = null
    var roomCode: String? = null
    var btPeerName: String? = null
    var btCoopAllies: Boolean = false
    var nextEventSeq: Long = 1L
    var scatterCounter: Int = 0

    // Live inputs (set by floating virtual joystick / dash button)
    @Volatile var inputDirX: Float = 0f
    @Volatile var inputDirY: Float = 0f
    @Volatile var inputBoosting: Boolean = false

    // One-time "Last chance" in-place revive snapshot
    var reviveUsedThisMatch: Boolean = false
    var savedDeathX: Float = 0f
    var savedDeathY: Float = 0f
    var savedDeathSwords: Int = 5
    var savedDeathCoins: Int = 0
    var savedDeathScore: Int = 0
    var savedDeathRank: Int = 1

    // Optional Power-Up charges & active timers (Magnet, Speed, Zoom, Shield)
    var boostMagnetTimer: Float = 0f
    var boostSpeedTimer: Float = 0f
    var boostZoomTimer: Float = 0f
    var chargesMagnet: Int = 1
    var chargesSpeed: Int = 1
    var chargesZoom: Int = 1
    var chargesShield: Int = 1

    // Shop upgrade bonuses applied to local player for the current match
    var moveSpeedUpgradeMult: Float = 1f
        private set
    var shieldDurationSeconds: Float = GHOST_MODE_SECONDS
        private set
    var powerUpDurationSeconds: Float = 20f
        private set
    var dashCooldownUpgradeMult: Float = 1f
        private set
    var boostRegenUpgradeMult: Float = 1f
        private set
    var magnetStrengthUpgradeMult: Float = 1f
        private set
    var extraStartBlades: Int = 0
        private set
    var orbitSpinUpgradeMult: Float = 1f
        private set

    fun hasOtherRoomPlayers(): Boolean = !friendsOnly || players.size > 1

    fun populateArenaItemsIfEmpty() {
        val anchor = findLocalPlayer()
        val ax = anchor?.x ?: 0f
        val ay = anchor?.y ?: 0f
        val targetSwords = if (isDemo) 32 else TARGET_SCATTER_SWORDS
        val targetCoins = if (isDemo) 36 else TARGET_SCATTER_COINS
        if (activeSwordPickups < targetSwords) {
            repeat(targetSwords - activeSwordPickups) {
                spawnRandomArenaPickup(PooledPickup.KIND_SWORD, ax, ay)
            }
        }
        if (activeCoinPickups < targetCoins) {
            repeat(targetCoins - activeCoinPickups) {
                spawnRandomArenaPickup(PooledPickup.KIND_COIN, ax, ay)
            }
        }
        rebuildSpatialGrid()
    }

    fun activatePowerUp(kind: String): Boolean {
        return when (kind) {
            "magnet" -> if (chargesMagnet > 0) {
                chargesMagnet--
                boostMagnetTimer = powerUpDurationSeconds
                pendingEvents.sounds.add("levelUp")
                true
            } else false
            "speed" -> if (chargesSpeed > 0) {
                chargesSpeed--
                boostSpeedTimer = powerUpDurationSeconds
                pendingEvents.sounds.add("dash")
                true
            } else false
            "zoom" -> if (chargesZoom > 0) {
                chargesZoom--
                boostZoomTimer = powerUpDurationSeconds
                pendingEvents.sounds.add("click")
                true
            } else false
            "shield" -> if (chargesShield > 0) {
                val local = findLocalPlayer() ?: return false
                chargesShield--
                local.spawnProtectTimer = shieldDurationSeconds
                local.shieldMaxDuration = shieldDurationSeconds
                pendingEvents.sounds.add("shield")
                true
            } else false
            else -> false
        }
    }

    val pendingEvents = SimEvents()

    private val botNames = GameCatalog.BOT_NAMES
    private var botNameCursor = 0
    private var activeSwordPickups = 0
    private var activeCoinPickups = 0
    private var respawnTimerAccum = 0f

    fun skinIndexFor(skinId: String): Int = skinIndexMap[skinId] ?: 0
    fun skinIdForIndex(idx: Int): String {
        val list = GameCatalog.SWORD_SKINS
        return list[idx.coerceIn(0, list.lastIndex)].id
    }

    fun isRespawnAllowed(): Boolean = isDemo || matchTime < NO_RESPAWN_AFTER_SECONDS

    fun startNewMatch(
        playerName: String,
        characterId: String,
        skinId: String,
        colorTheme: String,
        deathMessage: String = PlayerProfile.DEFAULT_DEATH_MESSAGE,
        roomCode: String? = null,
        skillLevel: Int = 1,
        shopUpgrades: Map<String, Int> = emptyMap()
    ) {
        players.clear()
        clearAllPools()
        this.roomCode = roomCode
        matchTime = 0f
        matchEnded = false
        firstBloodClaimed = false
        kingId = null
        lastKillerId = null
        botNameCursor = Random.nextInt(botNames.size)
        activeSwordPickups = 0
        activeCoinPickups = 0
        respawnTimerAccum = 0f
        inputDirX = 0f
        inputDirY = 0f
        inputBoosting = false
        reviveUsedThisMatch = false
        boostMagnetTimer = 0f
        boostSpeedTimer = 0f
        boostZoomTimer = 0f
        chargesMagnet = 1
        chargesSpeed = 1
        chargesZoom = 1
        chargesShield = 1

        val bootsLv = (shopUpgrades["boots"] ?: 0).coerceIn(0, 5)
        val shieldLv = (shopUpgrades["shield"] ?: 0).coerceIn(0, 5)
        val tempoLv = (shopUpgrades["tempo"] ?: 0).coerceIn(0, 5)
        val magnetLv = (shopUpgrades["magnet"] ?: 0).coerceIn(0, 5)
        val bladesLv = (shopUpgrades["blades"] ?: 0).coerceIn(0, 3)
        val forgeLv = (shopUpgrades["forge"] ?: 0).coerceIn(0, 5)

        moveSpeedUpgradeMult = 1f + bootsLv * 0.08f
        shieldDurationSeconds = GHOST_MODE_SECONDS + shieldLv * 0.8f
        powerUpDurationSeconds = 20f + tempoLv * 4f
        dashCooldownUpgradeMult = (1f - tempoLv * 0.08f).coerceAtLeast(0.55f)
        boostRegenUpgradeMult = 1f + tempoLv * 0.14f
        magnetStrengthUpgradeMult = 1f + magnetLv * 0.22f
        extraStartBlades = bladesLv
        orbitSpinUpgradeMult = 1f + forgeLv * 0.10f

        val safeSkill = skillLevel.coerceIn(1, 20)
        val initialShield = if (isDemo) 0f else shieldDurationSeconds
        // Spawn local player with skill + upgrade scaled starting swords & shield
        val spawnX = if (!isDemo && friendsOnly && !roomCode.isNullOrBlank()) Random.nextInt(-160, 161).toFloat() else 0f
        val spawnY = if (!isDemo && friendsOnly && !roomCode.isNullOrBlank()) Random.nextInt(-160, 161).toFloat() else 0f
        val local = SimPlayer(
            id = localId,
            name = playerName,
            isLocal = true,
            isBot = isDemo,
            characterId = characterId,
            skinId = skinId,
            colorTheme = colorTheme,
            deathMessage = deathMessage,
            x = spawnX,
            y = spawnY,
            skillLevel = safeSkill,
            swordCount = BladePhysics.computeStartingSwords(safeSkill) + extraStartBlades,
            spawnProtectTimer = initialShield,
            shieldMaxDuration = shieldDurationSeconds
        )
        BladePhysics.syncPlayerGeometry(local)
        players.add(local)

        if (!friendsOnly) {
            for (f in 0 until friendSlots) {
                spawnBot(isFriend = true, preferNear = local)
            }
            val botsToSpawn = (maxBots - friendSlots).coerceAtLeast(4)
            for (i in 0 until botsToSpawn) {
                spawnBot(isFriend = false, preferNear = null)
            }
        }

        // Only populate swords & coins if the arena has opponents/friends (online friend rooms stay empty until another player enters)
        if (hasOtherRoomPlayers()) {
            populateArenaItemsIfEmpty()
        } else {
            rebuildSpatialGrid()
        }
    }

    fun updateDemoLoadout(
        characterId: String,
        skinId: String,
        colorTheme: String,
        playerName: String? = null
    ) {
        val local = findLocalPlayer() ?: return
        local.characterId = characterId
        local.skinId = skinId
        local.colorTheme = colorTheme
        if (!playerName.isNullOrBlank()) {
            local.name = playerName
        }
    }

    fun setLocalName(name: String) {
        findLocalPlayer()?.name = name
    }

    fun setLocalDeathMessage(msg: String) {
        findLocalPlayer()?.deathMessage = msg
    }

    fun findLocalPlayer(): SimPlayer? {
        for (i in 0 until players.size) {
            val p = players[i]
            if (p.isLocal) return p
        }
        return null
    }

    fun triggerDash() {
        val local = findLocalPlayer() ?: return
        if (BladePhysics.tryActivateDash(local, inputDirX, inputDirY)) {
            local.dashCooldown *= dashCooldownUpgradeMult
            pendingEvents.sounds.add("dash")
        }
    }

    fun setSwordCount(player: SimPlayer, count: Int) {
        player.swordCount = count.coerceAtLeast(0)
        BladePhysics.syncPlayerGeometry(player)
    }

    fun addSwords(player: SimPlayer, amount: Int) {
        if (amount <= 0) return
        player.swordCount += amount
        BladePhysics.syncPlayerGeometry(player)
    }

    fun awardCoins(player: SimPlayer, amount: Int) {
        if (amount <= 0) return
        val safeAmt = amount.coerceAtMost(200)
        val newTotal = (player.totalCoinsCollected + safeAmt).coerceAtMost(MAX_MATCH_COINS)
        val actualGain = (newTotal - player.totalCoinsCollected).coerceAtLeast(0)
        if (actualGain <= 0) return
        player.totalCoinsCollected = newTotal
        player.coins += actualGain
        if (player.coins >= AUTO_BANK_THRESHOLD) {
            val bankAmt = (player.coins / AUTO_BANK_THRESHOLD) * AUTO_BANK_THRESHOLD
            player.coins -= bankAmt
            player.bankedCoins += bankAmt
        }
    }

    fun computeCurrentLocalRank(): Int {
        val local = findLocalPlayer() ?: return players.size.coerceAtLeast(1)
        var better = 0
        for (i in 0 until players.size) {
            val other = players[i]
            if (other.id == local.id) continue
            if (other.swordCount > local.swordCount ||
                (other.swordCount == local.swordCount && other.score > local.score)
            ) {
                better++
            }
        }
        return better + 1
    }

    fun captureReviveSnapshot(victim: SimPlayer) {
        savedDeathX = victim.x
        savedDeathY = victim.y
        savedDeathSwords = victim.swordCount.coerceAtLeast(BladePhysics.computeStartingSwords(victim.skillLevel))
        savedDeathCoins = max(victim.totalCoinsCollected, victim.coins + victim.bankedCoins)
        savedDeathScore = victim.score
        savedDeathRank = computeCurrentLocalRank()
    }

    fun reviveLocalPlayerInPlace() {
        val local = findLocalPlayer() ?: return
        reviveUsedThisMatch = true
        inputDirX = 0f
        inputDirY = 0f
        inputBoosting = false
        local.alive = true
        local.deathAnimTimer = 0f
        local.aiRespawnTimer = 0f
        local.vx = 0f
        local.vy = 0f
        local.x = savedDeathX
        local.y = savedDeathY
        local.boostEnergy = 100f
        local.boosting = false
        local.boostExhausted = false
        local.dashTimer = 0f
        local.dashCooldown = 0f
        local.clashAccum = 0f
        local.clashCooldown = 0f
        local.skillRetainCounter = 0
        local.clashFlashTimer = 0f
        local.hitFlashTimer = 0f
        local.tauntBubbleText = ""
        local.tauntBubbleTimer = 0f
        local.driftIntensity = 0f
        local.nitroPulse = 0f
        lastKillerId = null
        local.spawnProtectTimer = shieldDurationSeconds
        local.shieldMaxDuration = shieldDurationSeconds
        setSwordCount(local, savedDeathSwords.coerceAtLeast(BladePhysics.computeStartingSwords(local.skillLevel)))
        local.score = savedDeathScore
    }

    fun applyStartBoosts(durationSec: Float = 20f) {
        val dur = max(durationSec, powerUpDurationSeconds)
        boostMagnetTimer = dur
        boostSpeedTimer = dur
        boostZoomTimer = dur
    }

    fun respawnLocalPlayer() {
        val local = findLocalPlayer() ?: return
        local.alive = true
        local.deathAnimTimer = 0f
        local.vx = 0f
        local.vy = 0f
        local.boostEnergy = 100f
        local.boosting = false
        local.boostExhausted = false
        local.dashTimer = 0f
        local.dashCooldown = 0f
        local.clashAccum = 0f
        local.clashCooldown = 0f
        local.skillRetainCounter = 0
        local.clashFlashTimer = 0f
        local.hitFlashTimer = 0f
        local.tauntBubbleText = ""
        local.tauntBubbleTimer = 0f
        local.driftIntensity = 0f
        local.nitroPulse = 0f
        lastKillerId = null
        local.spawnProtectTimer = shieldDurationSeconds
        local.shieldMaxDuration = shieldDurationSeconds
        local.coins = 0
        setSwordCount(local, BladePhysics.computeStartingSwords(local.skillLevel) + extraStartBlades)
        val (rx, ry) = findSafeSpawnPosition(local.ringRadius, excludeId = local.id)
        local.x = rx
        local.y = ry
    }

    fun step(rawDt: Float): SimEvents {
        pendingEvents.sounds.clear()
        pendingEvents.banners.clear()
        pendingEvents.killFeed.clear()
        pendingEvents.killConfirm = null
        pendingEvents.killerSpotlight = null
        pendingEvents.matchSummary = null
        pendingEvents.respawnRequested = false

        if (matchEnded) return pendingEvents

        val dt = rawDt.coerceIn(0.001f, 0.05f)
        matchTime += dt
        if (boostMagnetTimer > 0f) boostMagnetTimer = (boostMagnetTimer - dt).coerceAtLeast(0f)
        if (boostSpeedTimer > 0f) boostSpeedTimer = (boostSpeedTimer - dt).coerceAtLeast(0f)
        if (boostZoomTimer > 0f) boostZoomTimer = (boostZoomTimer - dt).coerceAtLeast(0f)

        // 1. Update players movement, rotation, boost, death fade & bot respawn
        val playersCount = players.size
        val twoPi = (Math.PI * 2.0).toFloat()
        for (i in 0 until playersCount) {
            val p = players[i]
            if (!p.alive) {
                if (p.deathAnimTimer > 0f) {
                    p.deathAnimTimer = (p.deathAnimTimer - dt).coerceAtLeast(0f)
                }
                val canRespawnBot = p.isBot && (!p.isLocal || isDemo) && !p.isRemotePeer &&
                    (!friendsOnly || p.isFriend) && isRespawnAllowed()
                if (canRespawnBot) {
                    p.aiRespawnTimer -= dt
                    if (p.aiRespawnTimer <= 0f) {
                        respawnBot(p)
                    }
                }
                continue
            }

            if (p.spawnProtectTimer > 0f) p.spawnProtectTimer = (p.spawnProtectTimer - dt).coerceAtLeast(0f)
            if (p.clashCooldown > 0f) p.clashCooldown = (p.clashCooldown - dt).coerceAtLeast(0f)
            if (p.clashFlashTimer > 0f) p.clashFlashTimer = (p.clashFlashTimer - dt).coerceAtLeast(0f)
            if (p.hitFlashTimer > 0f) p.hitFlashTimer = (p.hitFlashTimer - dt).coerceAtLeast(0f)
            if (p.dashCooldown > 0f) p.dashCooldown = (p.dashCooldown - dt).coerceAtLeast(0f)
            if (p.dashTimer > 0f) p.dashTimer = (p.dashTimer - dt).coerceAtLeast(0f)
            if (p.tauntBubbleTimer > 0f) {
                p.tauntBubbleTimer = (p.tauntBubbleTimer - dt).coerceAtLeast(0f)
                if (p.tauntBubbleTimer <= 0f) p.tauntBubbleText = ""
            }
            if (p.streakTimer > 0f) {
                p.streakTimer -= dt
                if (p.streakTimer <= 0f) p.streakKills = 0
            }

            // Skill + upgrade scaled smooth single-ring orbit rotation
            val spinMult = if (p.isLocal && !isDemo) orbitSpinUpgradeMult else 1f
            p.orbitPhase += BladePhysics.computeOrbitSpeed(p.skillLevel) * spinMult * dt
            if (p.orbitPhase >= twoPi) p.orbitPhase -= twoPi

            if (p.isRemotePeer) {
                p.x += p.vx * dt
                p.y += p.vy * dt
                val damp = max(0f, 1f - 3.5f * dt)
                p.vx *= damp
                p.vy *= damp
                continue
            }

            val dirX: Float
            val dirY: Float
            val wantBoost: Boolean
            if (p.isLocal && !isDemo) {
                dirX = inputDirX
                dirY = inputDirY
                wantBoost = inputBoosting
            } else {
                val dx = p.aiTargetX - p.x
                val dy = p.aiTargetY - p.y
                val d = hypot(dx, dy)
                if (d > 8f) {
                    dirX = dx / d
                    dirY = dy / d
                } else {
                    dirX = 0f
                    dirY = 0f
                }
                wantBoost = p.boosting
            }

            if (p.boostExhausted && p.boostEnergy >= BladePhysics.BOOST_REARM_THRESHOLD) {
                p.boostExhausted = false
            }
            val hasInput = (dirX * dirX + dirY * dirY) > 0.01f
            val canBoost = wantBoost && hasInput && !p.boostExhausted && p.boostEnergy > 0.5f
            val regenMult = if (p.isLocal && !isDemo) boostRegenUpgradeMult else 1f
            if (canBoost) {
                p.boosting = true
                p.boostEnergy = (p.boostEnergy - BladePhysics.BOOST_DRAIN_PER_SEC * dt).coerceAtLeast(0f)
                if (p.boostEnergy <= 0f) {
                    p.boostEnergy = 0f
                    p.boosting = false
                    p.boostExhausted = true
                }
            } else {
                p.boosting = false
                p.boostEnergy = (p.boostEnergy + BladePhysics.BOOST_REGEN_PER_SEC * regenMult * dt).coerceAtMost(100f)
            }

            val speedBoostMult = if (p.isLocal && !isDemo && boostSpeedTimer > 0f) 1.28f else 1f
            val upgradeSpeedMult = if (p.isLocal && !isDemo) moveSpeedUpgradeMult else 1f
            val baseSpd = BladePhysics.computeMoveSpeed(p.skillLevel) * upgradeSpeedMult * speedBoostMult
            val speed = when {
                p.dashTimer > 0f -> baseSpd * BladePhysics.computeDashSpeedMult(p.skillLevel)
                p.boosting -> baseSpd * BladePhysics.BOOST_SPEED_MULT
                else -> baseSpd
            }

            val curVx = p.vx
            val curVy = p.vy
            val curSpeed = hypot(curVx, curVy)
            if (p.dashTimer > 0f) {
                p.vx = p.dashDirX * speed
                p.vy = p.dashDirY * speed
            } else {
                val (nvx, nvy) = BladePhysics.stepVelocity(p.vx, p.vy, dirX, dirY, speed, hasInput, dt)
                p.vx = nvx
                p.vy = nvy
            }

            // Drift slip factor (sharp cornering or high-speed slide) & Nitro pulse phase
            val targetDrift = if (hasInput && curSpeed > 130f) {
                val vNx = curVx / curSpeed
                val vNy = curVy / curSpeed
                val dot = (vNx * dirX + vNy * dirY).coerceIn(-1f, 1f)
                val cross = vNx * dirY - vNy * dirX
                if (cross != 0f) p.driftSign = if (cross > 0f) 1f else -1f
                val turnFactor = ((1f - dot) * 0.85f).coerceIn(0f, 1f)
                val speedFactor = ((curSpeed - 120f) / 220f).coerceIn(0f, 1f)
                (turnFactor * speedFactor * 1.45f).coerceIn(0f, 1f)
            } else if (!hasInput && curSpeed > 170f) {
                ((curSpeed - 170f) / 260f).coerceIn(0f, 0.7f)
            } else {
                0f
            }
            val driftBlend = min(1f, dt * (if (targetDrift > p.driftIntensity) 11f else 7f))
            p.driftIntensity += (targetDrift - p.driftIntensity) * driftBlend

            val nitroActive = p.boosting || p.dashTimer > 0f || (p.isLocal && !isDemo && boostSpeedTimer > 0f)
            if (nitroActive) {
                p.nitroPulse = (p.nitroPulse + dt * 26f) % twoPi
            }

            p.x += p.vx * dt
            p.y += p.vy * dt

            if (p.vx * p.vx + p.vy * p.vy > 400f) {
                p.aimAngle = atan2(p.vy, p.vx)
            }
            // Infinite arena: no circular wall clamp!
        }

        // 2. Update pickups (scatter lerp & TTL) and rebuild intrusive spatial grid
        updatePickupsAndGrid(dt)

        // 3. O(1) spatial-grid pickup collection with smooth magnetic pull
        collectPickupsWithMagnet(dt)

        // 4. Bot AI steering & universal blade-to-blade sword combat
        SimCombatAndAi.updateBots(this, dt)
        SimCombatAndAi.resolveSwordCombat(this, dt)

        // 5. Update pooled sparks & labels
        updateSparksAndLabels(dt)

        // 6. Keep infinite arena populated smoothly around the local player (only once another player is present in friendsOnly mode)
        respawnTimerAccum += dt
        if (respawnTimerAccum >= 0.45f) {
            respawnTimerAccum = 0f
            val anchor = findLocalPlayer()
            val ax = anchor?.x ?: 0f
            val ay = anchor?.y ?: 0f
            if (hasOtherRoomPlayers()) {
                val targetSwords = if (isDemo) 32 else TARGET_SCATTER_SWORDS
                val targetCoins = if (isDemo) 36 else TARGET_SCATTER_COINS
                var sAdd = (targetSwords - activeSwordPickups).coerceIn(0, 3)
                var cAdd = (targetCoins - activeCoinPickups).coerceIn(0, 3)
                while (sAdd > 0) {
                    spawnRandomArenaPickup(PooledPickup.KIND_SWORD, ax, ay)
                    sAdd--
                }
                while (cAdd > 0) {
                    spawnRandomArenaPickup(PooledPickup.KIND_COIN, ax, ay)
                    cAdd--
                }
            }
            // Stream far-behind bots back into the off-screen ring around the player
            if (anchor != null) {
                val recenterSq = GameConstants.BOT_RECENTER_RADIUS * GameConstants.BOT_RECENTER_RADIUS * 1.35f
                for (bi in 0 until players.size) {
                    val b = players[bi]
                    if (!b.alive || !b.isBot || b.isLocal || b.isRemotePeer) continue
                    val dx = b.x - ax
                    val dy = b.y - ay
                    if (dx * dx + dy * dy > recenterSq) {
                        val offscreenMin = if (!isDemo && !b.isFriend) 1250f else 0f
                        val (nx, ny) = findSafeSpawnPosition(
                            spawningRingRadius = b.ringRadius,
                            preferNear = if (b.isFriend) anchor else null,
                            excludeId = b.id,
                            minDistFromLocal = offscreenMin
                        )
                        b.x = nx
                        b.y = ny
                        b.aiTargetX = nx
                        b.aiTargetY = ny
                    }
                }
            }
        }

        // 7. Update single leader Crown owner (highest sword count, tie-break score)
        updateLeaderCrown()

        // 8. Check match timer end
        if (!isDemo && !matchEnded) {
            val remaining = GameConstants.MATCH_DURATION_SECONDS - matchTime
            if (remaining <= 0f) {
                finishMatch()
            }
        }

        return pendingEvents
    }

    private fun clearAllPools() {
        for (i in 0 until MAX_PICKUPS) {
            pickups[i].active = false
            pickups[i].nextInCell = -1
        }
        for (i in 0 until MAX_SPARKS) sparks[i].active = false
        for (i in 0 until MAX_LABELS) labels[i].active = false
        gridHeads.fill(-1)
    }

    private fun hashCell(cx: Int, cy: Int): Int {
        return ((cx * 73856093) xor (cy * 19349663)) and GRID_HASH_MASK
    }

    private fun cellIndex(x: Float, y: Float): Int {
        val cx = floor(x / GRID_CELL_SIZE).toInt()
        val cy = floor(y / GRID_CELL_SIZE).toInt()
        return hashCell(cx, cy)
    }

    private fun rebuildSpatialGrid() {
        gridHeads.fill(-1)
        for (i in 0 until MAX_PICKUPS) {
            val pk = pickups[i]
            if (!pk.active) continue
            val cell = cellIndex(pk.x, pk.y)
            pk.nextInCell = gridHeads[cell]
            gridHeads[cell] = i
        }
    }

    private fun updatePickupsAndGrid(dt: Float) {
        gridHeads.fill(-1)
        var swordCount = 0
        var coinCount = 0
        val anchor = findLocalPlayer()
        val ax = anchor?.x ?: 0f
        val ay = anchor?.y ?: 0f
        val despawnSq = GameConstants.ENTITY_DESPAWN_RADIUS * GameConstants.ENTITY_DESPAWN_RADIUS

        for (i in 0 until MAX_PICKUPS) {
            val pk = pickups[i]
            if (!pk.active) continue

            pk.ttl -= dt
            if (pk.ttl <= 0f) {
                pk.active = false
                continue
            }
            // Recycle pickups that fall far outside the local player's active streaming region
            if (anchor != null) {
                val rdx = pk.x - ax
                val rdy = pk.y - ay
                if (rdx * rdx + rdy * rdy > despawnSq) {
                    pk.active = false
                    continue
                }
            }
            if (pk.pickupDelay > 0f) {
                pk.pickupDelay = (pk.pickupDelay - dt).coerceAtLeast(0f)
            }
            // Lightweight knockback + vertical bounce physics for scattered swords
            val airborne = pk.z > 0f || pk.vz > 0f
            if (airborne) {
                pk.vz -= 680f * dt
                pk.z += pk.vz * dt
                pk.angle += pk.spinSpeed * dt
                if (pk.z <= 0f) {
                    pk.z = 0f
                    if (abs(pk.vz) > 58f) {
                        pk.vz = -pk.vz * 0.38f
                        pk.vx *= 0.52f
                        pk.vy *= 0.52f
                        pk.spinSpeed *= 0.45f
                    } else {
                        pk.vz = 0f
                        pk.spinSpeed = 0f
                    }
                }
            }
            if (pk.vx != 0f || pk.vy != 0f) {
                pk.x += pk.vx * dt
                pk.y += pk.vy * dt
                // Higher linear damping on ground so scattered swords stop firmly where they land
                val drag = if (airborne) max(0f, 1f - 2.2f * dt) else max(0f, 1f - 10.5f * dt)
                pk.vx *= drag
                pk.vy *= drag
                if (abs(pk.vx) < 6f && abs(pk.vy) < 6f) {
                    pk.vx = 0f
                    pk.vy = 0f
                }
            } else if (pk.scatterLerp < 1f) {
                // Lightweight scatter position lerp for non-bounce drops
                val blend = min(1f, dt * 8.5f)
                pk.x += (pk.targetX - pk.x) * blend
                pk.y += (pk.targetY - pk.y) * blend
                pk.scatterLerp = (pk.scatterLerp + dt * 2.8f).coerceAtMost(1f)
            }

            if (pk.kind == PooledPickup.KIND_SWORD) swordCount++ else coinCount++

            val cell = cellIndex(pk.x, pk.y)
            pk.nextInCell = gridHeads[cell]
            gridHeads[cell] = i
        }
        activeSwordPickups = swordCount
        activeCoinPickups = coinCount
    }

    private fun collectPickupsWithMagnet(dt: Float) {
        val playersCount = players.size
        for (i in 0 until playersCount) {
            val p = players[i]
            if (!p.alive) continue

            val hasMagnetBoost = p.isLocal && !isDemo && boostMagnetTimer > 0f
            val baseMagnetExtra = if (hasMagnetBoost) 185f else 52f
            val magnetMult = if (p.isLocal && !isDemo) magnetStrengthUpgradeMult else 1f
            val coinMagnetR = p.bodyRadius + baseMagnetExtra * magnetMult
            val coinMagnetRSq = coinMagnetR * coinMagnetR
            val coinCollectR = p.bodyRadius + 20f
            val coinCollectRSq = coinCollectR * coinCollectR
            val swordMagnetR = when {
                hasMagnetBoost -> coinMagnetR
                p.isLocal && !isDemo && magnetMult > 1.01f -> p.bodyRadius + 68f * magnetMult
                else -> 0f
            }
            val swordMagnetRSq = swordMagnetR * swordMagnetR
            val queryR = max(coinMagnetR, max(swordMagnetR, p.bodyRadius + 24f))

            val minCx = floor((p.x - queryR) / GRID_CELL_SIZE).toInt()
            val maxCx = floor((p.x + queryR) / GRID_CELL_SIZE).toInt()
            val minCy = floor((p.y - queryR) / GRID_CELL_SIZE).toInt()
            val maxCy = floor((p.y + queryR) / GRID_CELL_SIZE).toInt()

            for (cy in minCy..maxCy) {
                for (cx in minCx..maxCx) {
                    var idx = gridHeads[hashCell(cx, cy)]
                    while (idx >= 0) {
                        val pk = pickups[idx]
                        val nextIdx = pk.nextInCell
                        if (pk.active && pk.pickupDelay <= 0f) {
                            val dx = p.x - pk.x
                            val dy = p.y - pk.y
                            val dSq = dx * dx + dy * dy
                            if (pk.kind == PooledPickup.KIND_SWORD) {
                                val swordTouchR = p.bodyRadius + pk.radius
                                if (dSq <= swordTouchR * swordTouchR) {
                                    pk.active = false
                                    activeSwordPickups = (activeSwordPickups - 1).coerceAtLeast(0)
                                    addSwords(p, pk.value)
                                    p.score += pk.value * 5
                                    if (p.isLocal && !isDemo) {
                                        pendingEvents.sounds.add("sword_pickup")
                                    }
                                } else if (swordMagnetRSq > 0f && dSq <= swordMagnetRSq) {
                                    val d = sqrt(dSq).coerceAtLeast(0.01f)
                                    val strength = 1f - (d / swordMagnetR)
                                    val pullSpeed = (175f + strength * 260f) * magnetMult
                                    val step = pullSpeed * dt
                                    pk.x += (dx / d) * step
                                    pk.y += (dy / d) * step
                                    pk.scatterLerp = 1f
                                }
                            } else {
                                // Coins: compact collect + magnet-scaled pull
                                if (dSq <= coinCollectRSq) {
                                    pk.active = false
                                    activeCoinPickups = (activeCoinPickups - 1).coerceAtLeast(0)
                                    awardCoins(p, pk.value)
                                    p.score += pk.value * 3
                                    if (p.isLocal && !isDemo) {
                                        pendingEvents.sounds.add("coin")
                                    }
                                } else if (dSq <= coinMagnetRSq) {
                                    val d = sqrt(dSq).coerceAtLeast(0.01f)
                                    val strength = 1f - (d / coinMagnetR)
                                    val pullSpeed = (140f + strength * 220f) * magnetMult
                                    val step = pullSpeed * dt
                                    pk.x += (dx / d) * step
                                    pk.y += (dy / d) * step
                                    pk.scatterLerp = 1f
                                }
                            }
                        }
                        idx = nextIdx
                    }
                }
            }
        }
    }

    fun findBestPickupForBot(x: Float, y: Float): Int {
        val searchR = 460f
        val minCx = floor((x - searchR) / GRID_CELL_SIZE).toInt()
        val maxCx = floor((x + searchR) / GRID_CELL_SIZE).toInt()
        val minCy = floor((y - searchR) / GRID_CELL_SIZE).toInt()
        val maxCy = floor((y + searchR) / GRID_CELL_SIZE).toInt()

        var bestIdx = -1
        var bestWeightSq = Float.POSITIVE_INFINITY

        for (cy in minCy..maxCy) {
            for (cx in minCx..maxCx) {
                var idx = gridHeads[hashCell(cx, cy)]
                while (idx >= 0) {
                    val pk = pickups[idx]
                    if (pk.active && pk.pickupDelay <= 0f) {
                        val dx = pk.x - x
                        val dy = pk.y - y
                        // Strongly prefer loose/scattered swords over coins
                        val weight = if (pk.kind == PooledPickup.KIND_SWORD) 0.45f else 1.2f
                        val wSq = (dx * dx + dy * dy) * weight
                        if (wSq < bestWeightSq) {
                            bestWeightSq = wSq
                            bestIdx = idx
                        }
                    }
                    idx = pk.nextInCell
                }
            }
        }
        return bestIdx
    }

    fun spawnPooledPickup(
        kind: Int,
        startX: Float,
        startY: Float,
        targetX: Float,
        targetY: Float,
        value: Int,
        skinIdx: Int = 0,
        pickupDelay: Float = 0f
    ): PooledPickup {
        val pk = pickups[pickupCursor]
        pickupCursor = (pickupCursor + 1) % MAX_PICKUPS

        // Track counters if overwriting an active slot
        if (pk.active) {
            if (pk.kind == PooledPickup.KIND_SWORD) activeSwordPickups = (activeSwordPickups - 1).coerceAtLeast(0)
            else activeCoinPickups = (activeCoinPickups - 1).coerceAtLeast(0)
        }

        pk.active = true
        pk.kind = kind
        pk.x = startX
        pk.y = startY
        pk.targetX = targetX
        pk.targetY = targetY
        pk.scatterLerp = if (hypot(targetX - startX, targetY - startY) > 2f) 0f else 1f
        pk.vx = 0f
        pk.vy = 0f
        pk.z = 0f
        pk.vz = 0f
        pk.spinSpeed = 0f
        pk.value = value
        pk.skinIdx = skinIdx
        pk.angle = Random.nextFloat() * 6.28318f
        pk.radius = if (kind == PooledPickup.KIND_SWORD) 16f else 11f
        pk.ttl = if (kind == PooledPickup.KIND_SWORD) 48f else 52f
        pk.pickupDelay = pickupDelay

        if (kind == PooledPickup.KIND_SWORD) activeSwordPickups++ else activeCoinPickups++
        return pk
    }

    /**
     * Spawn a disarmed neutral sword pickup with knockback + vertical bounce physics.
     * Uses the pre-warmed Object Pool (zero allocation).
     */
    fun spawnScatteredSword(
        startX: Float,
        startY: Float,
        dirX: Float,
        dirY: Float,
        skinIdx: Int,
        pickupDelay: Float = 0.28f
    ): PooledPickup {
        val pk = spawnPooledPickup(
            kind = PooledPickup.KIND_SWORD,
            startX = startX,
            startY = startY,
            targetX = startX,
            targetY = startY,
            value = 1,
            skinIdx = skinIdx,
            pickupDelay = pickupDelay
        )
        val len = hypot(dirX, dirY).coerceAtLeast(0.01f)
        val speed = 320f + Random.nextFloat() * 130f
        pk.vx = (dirX / len) * speed
        pk.vy = (dirY / len) * speed
        pk.z = 12f
        pk.vz = 210f + Random.nextFloat() * 70f
        val spinDir = if ((scatterCounter and 1) == 0) 1f else -1f
        pk.spinSpeed = spinDir * (6.5f + Random.nextFloat() * 3.5f)
        pk.scatterLerp = 1f
        return pk
    }

    private fun spawnRandomArenaPickup(
        kind: Int,
        anchorX: Float = 0f,
        anchorY: Float = 0f
    ) {
        val ang = Random.nextFloat() * 6.28318f
        val r = sqrt(Random.nextFloat()) * GameConstants.PICKUP_SPAWN_RADIUS
        val px = anchorX + cos(ang) * r
        val py = anchorY + sin(ang) * r
        val valAmt = if (kind == PooledPickup.KIND_SWORD) 1 else 2
        spawnPooledPickup(
            kind = kind,
            startX = px,
            startY = py,
            targetX = px,
            targetY = py,
            value = valAmt,
            skinIdx = if (kind == PooledPickup.KIND_SWORD) Random.nextInt(6) else 0,
            pickupDelay = 0f
        )
    }

    fun spawnPooledSparks(x: Float, y: Float, color: Int, count: Int, speed: Float) {
        val safeCount = count.coerceAtMost(10)
        for (k in 0 until safeCount) {
            val sp = sparks[sparkCursor]
            sparkCursor = (sparkCursor + 1) % MAX_SPARKS
            val a = Random.nextFloat() * 6.28318f
            val s = speed * (0.4f + Random.nextFloat() * 0.6f)
            sp.active = true
            sp.x = x
            sp.y = y
            sp.vx = cos(a) * s
            sp.vy = sin(a) * s
            sp.color = color
            sp.radius = 3.2f + Random.nextFloat() * 2.8f
            sp.maxLife = 0.22f
            sp.life = 0.22f
        }
    }

    fun spawnPooledLabel(
        x: Float,
        y: Float,
        text: String,
        color: Int,
        scale: Float = 1f,
        duration: Float = 0.55f
    ) {
        val lbl = labels[labelCursor]
        labelCursor = (labelCursor + 1) % MAX_LABELS
        lbl.active = true
        lbl.x = x
        lbl.y = y
        lbl.vy = -44f
        lbl.text = text
        lbl.color = color
        lbl.scale = scale
        lbl.maxLife = duration
        lbl.life = duration
    }

    private fun updateSparksAndLabels(dt: Float) {
        for (i in 0 until MAX_SPARKS) {
            val sp = sparks[i]
            if (!sp.active) continue
            sp.life -= dt
            if (sp.life <= 0f) {
                sp.active = false
            } else {
                sp.x += sp.vx * dt
                sp.y += sp.vy * dt
                val damp = max(0f, 1f - 5f * dt)
                sp.vx *= damp
                sp.vy *= damp
            }
        }
        for (i in 0 until MAX_LABELS) {
            val lbl = labels[i]
            if (!lbl.active) continue
            lbl.life -= dt
            if (lbl.life <= 0f) {
                lbl.active = false
            } else {
                lbl.y += lbl.vy * dt
            }
        }
    }

    private fun updateLeaderCrown() {
        var leader: SimPlayer? = null
        for (i in 0 until players.size) {
            val p = players[i]
            if (!p.alive) {
                p.isKing = false
                continue
            }
            if (leader == null ||
                p.swordCount > leader.swordCount ||
                (p.swordCount == leader.swordCount && p.score > leader.score)
            ) {
                leader = p
            }
        }
        for (i in 0 until players.size) {
            val p = players[i]
            p.isKing = (p === leader && p.swordCount > 0)
        }
        kingId = leader?.id
    }

    fun findSafeSpawnPosition(
        spawningRingRadius: Float,
        preferNear: SimPlayer? = null,
        excludeId: String? = null,
        minDistFromLocal: Float = 0f
    ): Pair<Float, Float> {
        val localPlayer = findLocalPlayer()
        val anchor = preferNear ?: localPlayer
        val ax = anchor?.x ?: 0f
        val ay = anchor?.y ?: 0f
        val spawnBand = GameConstants.PICKUP_SPAWN_RADIUS
        val safeMinR = minDistFromLocal.coerceIn(0f, spawnBand - 120f)
        val startR = max(260f, safeMinR)
        var bestX = ax + safeMinR
        var bestY = ay
        var bestMargin = Float.NEGATIVE_INFINITY

        for (attempt in 0 until 32) {
            val cx: Float
            val cy: Float
            if (preferNear != null && attempt < 14 && minDistFromLocal <= 0f) {
                val a = Random.nextFloat() * 6.28318f
                val d = preferNear.ringRadius + spawningRingRadius + 180f + Random.nextFloat() * 480f
                cx = preferNear.x + cos(a) * d
                cy = preferNear.y + sin(a) * d
            } else {
                val a = Random.nextFloat() * 6.28318f
                val r = startR + sqrt(Random.nextFloat()) * (spawnBand - startR).coerceAtLeast(100f)
                cx = ax + cos(a) * r
                cy = ay + sin(a) * r
            }

            // Never place an off-screen enemy inside the local player's visible zone
            if (minDistFromLocal > 0f && localPlayer != null && localPlayer.id != excludeId) {
                val lDist = hypot(cx - localPlayer.x, cy - localPlayer.y)
                if (lDist < minDistFromLocal) continue
            }

            var minMargin = Float.POSITIVE_INFINITY
            for (i in 0 until players.size) {
                val other = players[i]
                if (!other.alive || other.id == excludeId) continue
                val req = other.ringRadius + spawningRingRadius + 80f
                val m = hypot(cx - other.x, cy - other.y) - req
                if (m < minMargin) minMargin = m
            }
            if (minMargin >= 0f) return cx to cy
            if (minMargin > bestMargin) {
                bestMargin = minMargin
                bestX = cx
                bestY = cy
            }
        }
        return bestX to bestY
    }

    fun spawnBot(isFriend: Boolean = false, preferNear: SimPlayer? = null): SimPlayer {
        val baseName = botNames[botNameCursor % botNames.size]
        botNameCursor++
        val ch = GameCatalog.CHARACTERS[Random.nextInt(GameCatalog.CHARACTERS.size)]
        val skin = GameCatalog.SWORD_SKINS[Random.nextInt(min(10, GameCatalog.SWORD_SKINS.size))]
        val botSkill = Random.nextInt(1, 3)
        // Enemy bots always spawn with 2-3 swords and grow by collecting swords & fighting
        val startSwords = if (isFriend) BladePhysics.computeStartingSwords(botSkill) else Random.nextInt(2, 4)
        val ringR = BladePhysics.computeRingRadius(startSwords)
        val offscreenMin = if (!isDemo && !isFriend) 1150f else 0f
        val (bx, by) = findSafeSpawnPosition(
            spawningRingRadius = ringR,
            preferNear = if (isFriend) preferNear else null,
            minDistFromLocal = offscreenMin
        )
        val botTaunt = GameCatalog.TAUNT_OPTIONS[Random.nextInt(GameCatalog.TAUNT_OPTIONS.size)].text
        val bot = SimPlayer(
            id = "bot_${nextEventSeq++}",
            name = if (isFriend) "Ally_$baseName" else baseName,
            isBot = true,
            isFriend = isFriend,
            characterId = ch.id,
            skinId = skin.id,
            colorTheme = ch.colorTheme,
            deathMessage = botTaunt,
            botFaceIndex = Random.nextInt(0, 35),
            x = bx,
            y = by,
            aiTargetX = bx,
            aiTargetY = by,
            skillLevel = botSkill,
            swordCount = startSwords,
            spawnProtectTimer = 0.8f,
            shieldMaxDuration = 0.8f
        )
        BladePhysics.syncPlayerGeometry(bot)
        players.add(bot)
        return bot
    }

    private fun respawnBot(bot: SimPlayer) {
        bot.alive = true
        bot.deathAnimTimer = 0f
        bot.vx = 0f
        bot.vy = 0f
        bot.boostEnergy = 100f
        bot.boosting = false
        bot.boostExhausted = false
        bot.dashTimer = 0f
        bot.dashCooldown = 0f
        bot.clashAccum = 0f
        bot.clashCooldown = 0f
        bot.skillRetainCounter = 0
        bot.clashFlashTimer = 0f
        bot.hitFlashTimer = 0f
        bot.tauntBubbleText = ""
        bot.tauntBubbleTimer = 0f
        bot.spawnProtectTimer = 1.6f
        bot.shieldMaxDuration = 1.6f
        bot.coins = 0
        // Enemy bots always respawn with 2-3 swords far outside the player's screen
        setSwordCount(bot, if (bot.isFriend) BladePhysics.computeStartingSwords(bot.skillLevel) else Random.nextInt(2, 4))
        val offscreenMin = if (!isDemo && !bot.isFriend) 1200f else 0f
        val (rx, ry) = findSafeSpawnPosition(
            spawningRingRadius = bot.ringRadius,
            excludeId = bot.id,
            minDistFromLocal = offscreenMin
        )
        bot.x = rx
        bot.y = ry
        bot.aiTargetX = rx
        bot.aiTargetY = ry
    }

    fun upsertRemotePeer(pkt: BtGamePacket.PlayerState, coopAllies: Boolean) {
        btPeerName = pkt.name
        btCoopAllies = coopAllies
        val resolvedTheme = pkt.colorTheme.ifBlank { if (coopAllies) "emerald" else "sky" }
        val existing = players.find { it.id == "bt_peer" }
        if (existing == null) {
            val peer = SimPlayer(
                id = "bt_peer",
                name = pkt.name,
                isFriend = coopAllies,
                isRemotePeer = true,
                characterId = pkt.characterId,
                skinId = pkt.skinId,
                colorTheme = resolvedTheme,
                botFaceIndex = if (pkt.customFace?.enabled == true) pkt.customFace.faceIndex else 4,
                customFace = pkt.customFace,
                deathMessage = pkt.deathMessage,
                x = pkt.x,
                y = pkt.y,
                vx = pkt.vx,
                vy = pkt.vy,
                aimAngle = pkt.aimAngle,
                score = pkt.score,
                kills = pkt.kills,
                alive = pkt.alive,
                boosting = pkt.boosting,
                swordCount = pkt.swordCount.coerceAtLeast(0)
            )
            BladePhysics.syncPlayerGeometry(peer)
            players.add(peer)
            if (friendsOnly) {
                populateArenaItemsIfEmpty()
            }
        } else {
            existing.name = pkt.name
            existing.characterId = pkt.characterId
            existing.skinId = pkt.skinId
            existing.colorTheme = resolvedTheme
            existing.deathMessage = pkt.deathMessage
            if (pkt.customFace != null) {
                existing.customFace = pkt.customFace
                existing.botFaceIndex = pkt.customFace.faceIndex
            }
            existing.x += (pkt.x - existing.x) * 0.55f
            existing.y += (pkt.y - existing.y) * 0.55f
            existing.vx = pkt.vx
            existing.vy = pkt.vy
            existing.aimAngle = pkt.aimAngle
            existing.score = pkt.score
            existing.kills = pkt.kills
            existing.alive = pkt.alive
            existing.boosting = pkt.boosting
            if (existing.swordCount != pkt.swordCount) {
                setSwordCount(existing, pkt.swordCount)
            }
        }
    }

    fun removeRemotePeer() {
        btPeerName = null
        players.removeAll { it.id == "bt_peer" }
    }

    fun finishMatch() {
        if (matchEnded) return
        matchEnded = true
        val local = findLocalPlayer()
        val sorted = players.sortedWith(
            compareByDescending<SimPlayer> { it.swordCount }
                .thenByDescending { it.score }
        )
        val isVictory = sorted.firstOrNull()?.isLocal == true
        val heldCoins = (local?.bankedCoins ?: 0) + (local?.coins ?: 0)
        val coinsEarned = max(local?.totalCoinsCollected ?: 0, heldCoins).coerceIn(0, MAX_MATCH_COINS)
        pendingEvents.sounds.add(if (isVictory) "victory" else "defeat")
        pendingEvents.matchSummary = MatchSummary(
            reason = if (isVictory) "victory" else "timeout",
            victory = isVictory,
            score = local?.score ?: 0,
            kills = local?.kills ?: 0,
            bossKills = 0,
            pvpKills = local?.kills ?: 0,
            survivalTime = matchTime,
            maxBlades = local?.maxBladesReached ?: BladePhysics.STARTING_SWORDS,
            coinsEarned = coinsEarned,
            bankedCoins = local?.bankedCoins ?: 0,
            xpEarned = ((local?.score ?: 0) / 10 + (local?.kills ?: 0) * 15),
            topPlayers = sorted.map {
                PodiumEntry(
                    name = it.name,
                    kills = it.kills,
                    score = it.score,
                    isLocal = it.isLocal,
                    swords = it.swordCount,
                    coins = it.coins + it.bankedCoins,
                    level = it.skillLevel
                )
            }
        )
    }

    /**
     * Build HUD snapshot on low-frequency cadence (~18 Hz), never every physics frame.
     */
    fun getHudSnapshot(): HudSnapshot {
        val local = findLocalPlayer() ?: return HudSnapshot()
        val count = players.size.coerceAtMost(sortIndices.size)
        for (i in 0 until count) sortIndices[i] = i
        // Simple insertion sort (tiny n <= 20, zero allocations)
        for (i in 1 until count) {
            val key = sortIndices[i]
            val kp = players[key]
            var j = i - 1
            while (j >= 0) {
                val jp = players[sortIndices[j]]
                val better = kp.swordCount > jp.swordCount ||
                    (kp.swordCount == jp.swordCount && kp.score > jp.score)
                if (!better) break
                sortIndices[j + 1] = sortIndices[j]
                j--
            }
            sortIndices[j + 1] = key
        }

        val topLimit = min(9, count)
        val leaders = ArrayList<LiveLeaderEntry>(topLimit)
        var localRank = 1
        for (r in 0 until count) {
            val p = players[sortIndices[r]]
            if (p.isLocal) localRank = r + 1
            if (r < topLimit) {
                leaders.add(
                    LiveLeaderEntry(
                        name = p.name,
                        swords = p.swordCount,
                        score = p.score,
                        isLocal = p.isLocal,
                        isKing = p.isKing,
                        isRemotePeer = p.isRemotePeer,
                        isFriend = p.isFriend,
                        kills = p.kills,
                        alive = p.alive
                    )
                )
            }
        }

        val onlinePlayersList = ArrayList<SyncedPlayerDetail>(players.size)
        for (r in 0 until count) {
            val p = players[sortIndices[r]]
            if (p.isLocal || p.isRemotePeer || !p.isBot) {
                val distPx = if (p.isLocal) 0f else hypot(p.x - local.x, p.y - local.y)
                onlinePlayersList.add(
                    SyncedPlayerDetail(
                        id = p.id,
                        name = p.name,
                        isLocal = p.isLocal,
                        isRemotePeer = p.isRemotePeer,
                        isFriend = p.isFriend,
                        isKing = p.isKing,
                        isHost = p.isHost,
                        alive = p.alive,
                        swords = p.swordCount,
                        score = p.score,
                        kills = p.kills,
                        coins = p.coins + p.bankedCoins,
                        hp = p.hp,
                        maxHp = p.maxHp.coerceAtLeast(1),
                        level = p.skillLevel.coerceAtLeast(1),
                        distance = (distPx / 25f).roundToInt().coerceAtLeast(0),
                        characterId = p.characterId,
                        skinId = p.skinId,
                        colorTheme = p.colorTheme
                    )
                )
            }
        }

        val dots = ArrayList<MinimapDot>(count + 24)
        var aliveCount = 0
        var enemyCount = 0
        var friendCount = 0
        for (i in 0 until players.size) {
            val p = players[i]
            if (!p.alive) continue
            aliveCount++
            if (p.isLocal) continue
            val kind = when {
                p.isFriend || p.isRemotePeer -> {
                    friendCount++
                    "friend"
                }
                p.swordCount > local.swordCount -> {
                    enemyCount++
                    "danger"
                }
                else -> {
                    enemyCount++
                    "prey"
                }
            }
            dots.add(
                MinimapDot(
                    x = p.x - local.x,
                    y = p.y - local.y,
                    kind = kind,
                    isKing = p.isKing,
                    isRemotePeer = p.isRemotePeer,
                    name = p.name
                )
            )
        }
        // Sample up to 24 active pickups as subtle white dots relative to local player
        var addedPickups = 0
        var pi = 0
        val radarSq = GameConstants.RADAR_RANGE * GameConstants.RADAR_RANGE
        while (pi < MAX_PICKUPS && addedPickups < 24) {
            val pk = pickups[pi]
            if (pk.active) {
                val dx = pk.x - local.x
                val dy = pk.y - local.y
                if (dx * dx + dy * dy <= radarSq) {
                    dots.add(MinimapDot(dx, dy, "pickup", false))
                    addedPickups++
                }
            }
            pi += 11
        }

        val skinDef = GameCatalog.SWORD_SKINS.find { it.id == local.skinId } ?: GameCatalog.SWORD_SKINS.first()
        val remaining = (GameConstants.MATCH_DURATION_SECONDS - matchTime).coerceAtLeast(0f)

        return HudSnapshot(
            alive = local.alive,
            playerName = local.name,
            characterId = local.characterId,
            colorTheme = local.colorTheme,
            score = local.score,
            coins = local.coins,
            bankedCoins = local.bankedCoins,
            kills = local.kills,
            skillLevel = local.skillLevel,
            swordCount = local.swordCount,
            formattedSwordCount = local.cachedCountText,
            bladeSkin = skinDef,
            boostEnergy = local.boostEnergy.roundToInt().coerceIn(0, 100),
            boosting = local.boosting,
            boostExhausted = local.boostExhausted,
            rank = localRank,
            totalInArena = aliveCount.coerceAtLeast(1),
            boostMagnetLeft = boostMagnetTimer,
            boostSpeedLeft = boostSpeedTimer,
            boostZoomLeft = boostZoomTimer,
            boostShieldLeft = local.spawnProtectTimer,
            boostMaxDuration = powerUpDurationSeconds,
            shieldMaxDuration = shieldDurationSeconds,
            chargesMagnet = chargesMagnet,
            chargesSpeed = chargesSpeed,
            chargesZoom = chargesZoom,
            chargesShield = chargesShield,
            dashCooldown = local.dashCooldown,
            dashMaxCooldown = BladePhysics.computeDashCooldown(local.skillLevel) * dashCooldownUpgradeMult,
            isDashing = local.dashTimer > 0f,
            matchTime = matchTime,
            remainingTime = remaining,
            arenaRadius = GameConstants.RADAR_RANGE,
            aliveCount = aliveCount,
            enemyCount = enemyCount,
            friendCount = friendCount,
            isKing = local.isKing,
            topLeaders = leaders,
            minimap = MinimapSnapshot(
                localX = 0f,
                localY = 0f,
                localAlive = local.alive,
                dots = dots
            ),
            roomCode = roomCode,
            btPeerName = btPeerName,
            btCoopAllies = btCoopAllies,
            friendsOnly = friendsOnly,
            roomMaxPlayers = roomMaxPlayers,
            roomJoinedCount = (1 + players.count { it.isRemotePeer }).coerceIn(1, maxOf(roomMaxPlayers, 1 + players.count { it.isRemotePeer })),
            onlinePlayers = onlinePlayersList
        )
    }
}
