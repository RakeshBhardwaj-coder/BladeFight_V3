package com.example.engine

import com.example.model.GameCatalog
import com.example.model.GameConstants
import com.example.model.KillConfirmBanner
import com.example.model.KillFeedEntry
import com.example.model.KillerSpotlight
import com.example.model.PlayerProfile
import com.example.model.PooledPickup
import com.example.model.SimPlayer
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-GC universal blade-to-blade combat & Worms Zone-style Bot AI.
 *
 * Combat rules:
 * - Every orbiting sword has an active segment hitbox (hilt to tip), regardless of player/ring size.
 * - Broadphase circle culling keeps checks ultra-fast; exact segment-to-segment math triggers
 *   clashes immediately when any two opposing swords touch.
 * - Swords disarm ONE-BY-ONE and scatter onto the ground as neutral pickups with bounce/knockback physics.
 * - Skill/Level drives starting swords, orbit speed, move/dash speed, clash recovery, and blade retention.
 * - When a fighter hits 0 swords, they become defenseless; any opposing blade touching their body lands the KO.
 * - Zero screen shake, zero vibration, zero hitstop freeze frames.
 */
object SimCombatAndAi {
    private const val CLASH_SPARK_COLOR = 0xFFFEF08A.toInt()
    private const val ELIM_SPARK_COLOR = 0xFFFB7185.toInt()
    private const val KILL_STREAK_WINDOW = 6.5f
    private const val DEATH_ANIM_DURATION = 0.35f
    private const val BOT_RESPAWN_DELAY = 2.6f
    private const val DEMO_RESPAWN_DELAY = 0.8f
    private const val DROP_BASE_SWORDS_ON_DEATH = 5

    // Pre-allocated zero-GC blade segment buffers (capped at MAX_VISUAL_SWORDS = 60)
    private val aHiltX = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val aHiltY = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val aTipX = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val aTipY = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val aMidX = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val aMidY = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)

    private val bHiltX = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val bHiltY = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val bTipX = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val bTipY = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val bMidX = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)
    private val bMidY = FloatArray(BladePhysics.MAX_VISUAL_SWORDS)

    private fun fillBladeSegments(
        p: SimPlayer,
        hx: FloatArray,
        hy: FloatArray,
        tx: FloatArray,
        ty: FloatArray,
        mx: FloatArray,
        my: FloatArray
    ): Int {
        val count = p.visualSwordCount
        if (count <= 0 || p.swordCount <= 0) return 0
        val ringR = p.ringRadius
        val halfLen = BladePhysics.UNIFORM_SWORD_LEN * 0.5f
        val innerR = ringR - halfLen
        val outerR = ringR + halfLen
        val step = (Math.PI * 2.0).toFloat() / count.toFloat()
        val phase = p.orbitPhase
        val px = p.x
        val py = p.y

        for (i in 0 until count) {
            val ang = phase + step * i
            val ca = cos(ang)
            val sa = sin(ang)
            hx[i] = px + ca * innerR
            hy[i] = py + sa * innerR
            tx[i] = px + ca * outerR
            ty[i] = py + sa * outerR
            mx[i] = px + ca * ringR
            my[i] = py + sa * ringR
        }
        return count
    }

    /** Alias kept for callers that invoke resolveCircleCombat. */
    fun resolveCircleCombat(sim: LocalSimulation, dt: Float) {
        resolveSwordCombat(sim, dt)
    }

    fun resolveSwordCombat(sim: LocalSimulation, dt: Float) {
        val players = sim.players
        val count = players.size
        val contactDist = BladePhysics.BLADE_HIT_RADIUS * 2f
        val contactDistSq = contactDist * contactDist
        val halfLen = BladePhysics.UNIFORM_SWORD_LEN * 0.5f

        for (i in 0 until count) {
            val a = players[i]
            if (!a.alive) continue
            val aOuter = BladePhysics.computeOuterReach(a)
            val aCount = if (a.swordCount > 0) {
                fillBladeSegments(a, aHiltX, aHiltY, aTipX, aTipY, aMidX, aMidY)
            } else 0

            for (j in i + 1 until count) {
                val b = players[j]
                if (!b.alive || BladePhysics.isSameTeam(a, b)) continue
                if (a.spawnProtectTimer > 0f || b.spawnProtectTimer > 0f) continue

                val dx = b.x - a.x
                val dy = b.y - a.y
                val distSq = dx * dx + dy * dy
                val bOuter = BladePhysics.computeOuterReach(b)
                val broadDist = aOuter + bOuter
                if (distSq > broadDist * broadDist) continue

                val aHasRing = aCount > 0
                val bHasRing = b.swordCount > 0

                // Case 1: Both defenseless (0 swords) -> soft body separation only
                if (!aHasRing && !bHasRing) {
                    val minBody = a.bodyRadius + b.bodyRadius
                    if (distSq < minBody * minBody) {
                        separateBodies(a, b, dx, dy, distSq, minBody)
                    }
                    continue
                }

                // Case 2: One fighter is defenseless (0 swords) -> instant generous ring/blade KO
                if (aHasRing && !bHasRing) {
                    val killDist = a.ringRadius + halfLen + b.bodyRadius + 16f
                    if (distSq <= killDist * killDist) {
                        eliminatePlayer(sim, victim = b, killer = a)
                    }
                    continue
                }
                if (bHasRing && !aHasRing) {
                    val killDist = b.ringRadius + halfLen + a.bodyRadius + 16f
                    if (distSq <= killDist * killDist) {
                        eliminatePlayer(sim, victim = a, killer = b)
                    }
                    continue
                }

                // Case 3: Universal blade-to-blade collision (ignores size difference!)
                val bCount = fillBladeSegments(b, bHiltX, bHiltY, bTipX, bTipY, bMidX, bMidY)
                var hitFound = false
                var bestDistSq = contactDistSq
                var clashMidX = (a.x + b.x) * 0.5f
                var clashMidY = (a.y + b.y) * 0.5f

                val cullA = bOuter + halfLen + contactDist
                val cullASq = cullA * cullA
                val cullB = aOuter + halfLen + contactDist
                val cullBSq = cullB * cullB

                for (si in 0 until aCount) {
                    val adx = aMidX[si] - b.x
                    val ady = aMidY[si] - b.y
                    if (adx * adx + ady * ady > cullASq) continue

                    for (sj in 0 until bCount) {
                        val bdx = bMidX[sj] - a.x
                        val bdy = bMidY[sj] - a.y
                        if (bdx * bdx + bdy * bdy > cullBSq) continue

                        val segDistSq = BladePhysics.segmentToSegmentDistSq(
                            aHiltX[si], aHiltY[si], aTipX[si], aTipY[si],
                            bHiltX[sj], bHiltY[sj], bTipX[sj], bTipY[sj]
                        )
                        if (segDistSq <= bestDistSq) {
                            bestDistSq = segDistSq
                            clashMidX = (aMidX[si] + bMidX[sj]) * 0.5f
                            clashMidY = (aMidY[si] + bMidY[sj]) * 0.5f
                            hitFound = true
                        }
                    }
                }

                if (!hitFound) continue

                // Gentle body separation so fighters don't tunnel deeply through each other
                val minBody = a.bodyRadius + b.bodyRadius + 10f
                if (distSq < minBody * minBody) {
                    separateBodies(a, b, dx, dy, distSq, minBody)
                }

                // Check direct ring-to-body execute when one fighter has a clear sword advantage
                val aDirectDist = a.ringRadius + halfLen * 0.5f + b.bodyRadius * 0.65f
                if (a.swordCount >= b.swordCount + 3 && distSq <= aDirectDist * aDirectDist) {
                    eliminatePlayer(sim, victim = b, killer = a)
                    continue
                }
                val bDirectDist = b.ringRadius + halfLen * 0.5f + a.bodyRadius * 0.65f
                if (b.swordCount >= a.swordCount + 3 && distSq <= bDirectDist * bDirectDist) {
                    eliminatePlayer(sim, victim = a, killer = b)
                    continue
                }

                // Trigger rapid one-by-one disarming if recovery cooldown is ready
                if (a.clashCooldown > 0f && b.clashCooldown > 0f) continue

                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                val nx = dx / dist
                val ny = dy / dist
                val sideSign = if ((sim.scatterCounter and 1) == 0) 1f else -1f
                sim.scatterCounter++
                val perpX = -ny * sideSign
                val perpY = nx * sideSign

                // Skill + sword-advantage resolution:
                // Equal skill & swords disarm both 1-by-1; higher skill or strong sword advantage retains blades longer
                val skillDiff = a.skillLevel - b.skillLevel
                val swordAdv = a.swordCount - b.swordCount
                val netAdv = skillDiff + (swordAdv / 4)
                val disarmA: Boolean
                val disarmB: Boolean
                when {
                    netAdv == 0 -> {
                        disarmA = a.clashCooldown <= 0f
                        disarmB = b.clashCooldown <= 0f
                    }
                    netAdv > 0 -> {
                        disarmB = b.clashCooldown <= 0f
                        val retainEvery = if (netAdv >= 4) 3 else 2
                        a.skillRetainCounter++
                        disarmA = a.clashCooldown <= 0f && (a.skillRetainCounter % retainEvery == 0)
                    }
                    else -> {
                        disarmA = a.clashCooldown <= 0f
                        val retainEvery = if (netAdv <= -4) 3 else 2
                        b.skillRetainCounter++
                        disarmB = b.clashCooldown <= 0f && (b.skillRetainCounter % retainEvery == 0)
                    }
                }

                if (disarmA && a.swordCount > 0) {
                    a.swordCount -= 1
                    BladePhysics.syncPlayerGeometry(a)
                    sim.spawnScatteredSword(
                        startX = clashMidX,
                        startY = clashMidY,
                        dirX = perpX - nx * 0.35f,
                        dirY = perpY - ny * 0.35f,
                        skinIdx = sim.skinIndexFor(a.skinId),
                        pickupDelay = 0.38f
                    )
                }
                if (disarmB && b.swordCount > 0) {
                    b.swordCount -= 1
                    BladePhysics.syncPlayerGeometry(b)
                    sim.spawnScatteredSword(
                        startX = clashMidX,
                        startY = clashMidY,
                        dirX = -perpX + nx * 0.35f,
                        dirY = -perpY + ny * 0.35f,
                        skinIdx = sim.skinIndexFor(b.skinId),
                        pickupDelay = 0.38f
                    )
                }

                a.clashCooldown = BladePhysics.computeClashCooldown(a.skillLevel)
                b.clashCooldown = BladePhysics.computeClashCooldown(b.skillLevel)
                a.clashFlashTimer = 0.08f
                b.clashFlashTimer = 0.08f
                a.hitFlashTimer = if (disarmA) 0.08f else 0.04f
                b.hitFlashTimer = if (disarmB) 0.08f else 0.04f

                // Minimal soft clash nudge so players stay locked in combat instead of bouncing apart
                val kb = 12f
                a.vx -= nx * kb
                a.vy -= ny * kb
                b.vx += nx * kb
                b.vy += ny * kb

                sim.spawnPooledSparks(clashMidX, clashMidY, CLASH_SPARK_COLOR, 4, 150f)

                if (!sim.isDemo && (a.isLocal || b.isLocal)) {
                    sim.pendingEvents.sounds.add("clash")
                }
            }
        }
    }

    private fun separateBodies(
        a: SimPlayer,
        b: SimPlayer,
        dx: Float,
        dy: Float,
        distSq: Float,
        minBody: Float
    ) {
        val dist = kotlin.math.sqrt(distSq)
        val overlap = (minBody - dist) * 0.5f
        val nx = if (dist > 0.01f) dx / dist else 1f
        val ny = if (dist > 0.01f) dy / dist else 0f
        a.x -= nx * overlap
        a.y -= ny * overlap
        b.x += nx * overlap
        b.y += ny * overlap
    }

    fun eliminatePlayer(sim: LocalSimulation, victim: SimPlayer, killer: SimPlayer?) {
        if (!victim.alive) return
        if (victim.isLocal && !sim.isDemo) {
            sim.captureReviveSnapshot(victim)
        }
        victim.alive = false
        victim.swordCount = 0
        victim.tauntBubbleText = ""
        victim.tauntBubbleTimer = 0f
        BladePhysics.syncPlayerGeometry(victim)
        victim.deathAnimTimer = DEATH_ANIM_DURATION
        victim.aiRespawnTimer = if (victim.isLocal && sim.isDemo) DEMO_RESPAWN_DELAY else BOT_RESPAWN_DELAY

        // Drop a crisp burst of pooled coins (2 coins each) and base swords on the ground
        val coinBurstTotal = victim.coins.coerceAtLeast(10)
        val perCoin = 2
        val dropCoins = (coinBurstTotal / perCoin).coerceIn(3, 12)
        victim.coins = 0

        for (k in 0 until dropCoins) {
            val a = (Math.PI.toFloat() * 2f * k) / dropCoins.toFloat() + Random.nextFloat() * 0.35f
            val r = 56f + Random.nextFloat() * 84f
            sim.spawnPooledPickup(
                kind = PooledPickup.KIND_COIN,
                startX = victim.x,
                startY = victim.y,
                targetX = victim.x + cos(a) * r,
                targetY = victim.y + sin(a) * r,
                value = perCoin,
                skinIdx = 0,
                pickupDelay = 0.28f
            )
        }

        val skinIdx = sim.skinIndexFor(victim.skinId)
        for (k in 0 until DROP_BASE_SWORDS_ON_DEATH) {
            val a = (Math.PI.toFloat() * 2f * k) / DROP_BASE_SWORDS_ON_DEATH.toFloat() + 0.4f
            val r = 74f + Random.nextFloat() * 68f
            sim.spawnPooledPickup(
                kind = PooledPickup.KIND_SWORD,
                startX = victim.x,
                startY = victim.y,
                targetX = victim.x + cos(a) * r,
                targetY = victim.y + sin(a) * r,
                value = 1,
                skinIdx = skinIdx,
                pickupDelay = 0.32f
            )
        }

        sim.spawnPooledSparks(victim.x, victim.y, ELIM_SPARK_COLOR, 8, 175f)

        if (killer != null && killer.id != victim.id) {
            killer.kills += 1
            killer.streakKills += 1
            killer.streakTimer = KILL_STREAK_WINDOW
            killer.score += 100
            val rewardCoins = 12
            sim.awardCoins(killer, rewardCoins)

            val tauntText = killer.deathMessage.ifBlank { PlayerProfile.DEFAULT_DEATH_MESSAGE }
            killer.tauntBubbleText = tauntText
            killer.tauntBubbleTimer = 2.8f

            if (killer.isLocal && !sim.isDemo) {
                val isFirstBlood = !sim.firstBloodClaimed
                sim.firstBloodClaimed = true
                val meta = GameCatalog.getKillStreakMeta(
                    combo = killer.streakKills,
                    totalKills = killer.kills,
                    isFirstBlood = isFirstBlood,
                    isKing = victim.isKing,
                    isBoss = false
                )
                sim.pendingEvents.sounds.add(
                    when {
                        victim.isKing -> "king_kill"
                        killer.streakKills >= 4 -> "mega_kill"
                        killer.streakKills == 3 -> "triple_kill"
                        killer.streakKills == 2 -> "double_kill"
                        else -> "kill"
                    }
                )
                sim.pendingEvents.killConfirm = KillConfirmBanner(
                    id = sim.nextEventSeq++,
                    victimName = victim.name,
                    title = meta.title,
                    gratitude = tauntText,
                    combo = killer.streakKills,
                    tier = meta.tier,
                    rewardCoins = rewardCoins
                )
            }

            if (!sim.isDemo) {
                sim.pendingEvents.killFeed.add(
                    KillFeedEntry(
                        id = sim.nextEventSeq++,
                        killer = killer.name,
                        victim = victim.name,
                        isLocalKiller = killer.isLocal,
                        isLocalVictim = victim.isLocal
                    )
                )
            }
        }

        if (victim.isLocal && !sim.isDemo && !sim.matchEnded) {
            sim.pendingEvents.sounds.add("playerDeath")
            sim.pendingEvents.killerSpotlight = KillerSpotlight(
                key = sim.nextEventSeq++,
                killerName = killer?.name ?: "Arena",
                killerCharacterId = killer?.characterId ?: "crimson_knight",
                deathMessage = killer?.deathMessage ?: "Out of swords!"
            )
            if (sim.isRespawnAllowed()) {
                sim.pendingEvents.respawnRequested = true
            } else {
                sim.finishMatch()
            }
        }
    }

    /**
     * Lightweight Worms Zone-style bot AI:
     * 1. Stay comfortably inside arena border.
     * 2. Flee larger players when sword count is low.
     * 3. Chase smaller players when holding a clear sword advantage.
     * 4. Otherwise prioritize nearby scattered swords & coins.
     */
    fun updateBots(sim: LocalSimulation, dt: Float) {
        val players = sim.players
        val anchor = sim.findLocalPlayer()
        val maxDriftSq = GameConstants.BOT_RECENTER_RADIUS * GameConstants.BOT_RECENTER_RADIUS

        for (i in 0 until players.size) {
            val p = players[i]
            if (!p.alive) continue
            if ((p.isLocal && !sim.isDemo) || p.isRemotePeer) continue

            p.aiDirTimer -= dt
            if (p.aiDirTimer > 0f) continue
            p.aiDirTimer = 0.28f + Random.nextFloat() * 0.26f

            // Gently steer roaming bots back toward the local player's active zone in the infinite world
            if (anchor != null && !p.isLocal) {
                val dx = p.x - anchor.x
                val dy = p.y - anchor.y
                if (dx * dx + dy * dy > maxDriftSq) {
                    p.aiTargetX = anchor.x + (Random.nextFloat() - 0.5f) * 900f
                    p.aiTargetY = anchor.y + (Random.nextFloat() - 0.5f) * 900f
                    p.boosting = false
                    continue
                }
            }

            var threat: SimPlayer? = null
            var bestThreatDistSq = 290f * 290f
            var prey: SimPlayer? = null
            var bestPreyDistSq = 560f * 560f

            for (j in 0 until players.size) {
                if (i == j) continue
                val other = players[j]
                if (!other.alive || BladePhysics.isSameTeam(p, other) || other.spawnProtectTimer > 0f) continue
                val dx = other.x - p.x
                val dy = other.y - p.y
                val dSq = dx * dx + dy * dy

                val isBiggerThreat = (p.swordCount <= 2 && other.swordCount >= 3) ||
                    other.swordCount >= p.swordCount + 5
                val isWeakerPrey = p.swordCount >= 6 &&
                    (other.swordCount == 0 || p.swordCount >= other.swordCount + 4)

                if (isBiggerThreat && dSq < bestThreatDistSq) {
                    bestThreatDistSq = dSq
                    threat = other
                } else if (isWeakerPrey && dSq < bestPreyDistSq) {
                    bestPreyDistSq = dSq
                    prey = other
                }
            }

            when {
                threat != null -> {
                    // Flee gently without panic-boosting so players can actually catch & finish kills
                    val ax = p.x - threat.x
                    val ay = p.y - threat.y
                    p.aiTargetX = p.x + ax * 1.8f
                    p.aiTargetY = p.y + ay * 1.8f
                    p.boosting = false
                }
                prey != null -> {
                    p.aiTargetX = prey.x
                    p.aiTargetY = prey.y
                    p.boosting = p.boostEnergy > 45f && bestPreyDistSq < 300f * 300f
                }
                else -> {
                    // Prioritize loose/scattered swords nearby
                    val targetIdx = sim.findBestPickupForBot(p.x, p.y)
                    if (targetIdx >= 0) {
                        val pk = sim.pickups[targetIdx]
                        p.aiTargetX = pk.x
                        p.aiTargetY = pk.y
                    } else {
                        val ang = Random.nextFloat() * Math.PI.toFloat() * 2f
                        p.aiTargetX = p.x + cos(ang) * 420f
                        p.aiTargetY = p.y + sin(ang) * 420f
                    }
                    p.boosting = false
                }
            }
        }
    }
}
