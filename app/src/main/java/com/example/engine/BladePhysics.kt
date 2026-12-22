package com.example.engine

import com.example.model.SimPlayer
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure, stateless single-ring geometry & smooth top-down mobile steering math.
 * Zero allocations, logarithmic/clamped growth curve, uniform sword size,
 * and constant smooth ring rotation.
 */
object BladePhysics {
    const val STARTING_SWORDS = 5
    const val MAX_VISUAL_SWORDS = 60
    const val UNIFORM_SWORD_LEN = 46f

    // Controlled logarithmic scaling — never fills the mobile screen even at 100,000 swords
    const val BASE_BODY_RADIUS = 22f
    const val BODY_LOG_SCALE = 15f
    const val MAX_BODY_RADIUS = 64f

    const val BASE_RING_RADIUS = 50f
    const val RING_LOG_SCALE = 26f
    const val MAX_RING_RADIUS = 136f

    // Smooth constant ring rotation (rad/sec)
    const val RING_ROTATION_SPEED = 2.15f

    // Top-down steering & optional dash/boost
    const val BASE_MOVE_SPEED = 300f
    const val BOOST_SPEED_MULT = 1.48f
    const val STEER_ACCEL = 9.0f
    const val STOP_FRICTION = 5.5f

    const val BOOST_DRAIN_PER_SEC = 32f
    const val BOOST_REGEN_PER_SEC = 22f

    const val DASH_SPEED_MULT = 2.15f
    const val DASH_DURATION_SEC = 0.24f
    const val DASH_COOLDOWN_SEC = 1.25f

    // Short gentle magnet extra radius (applied to coins only; swords require direct body touch)
    const val BASE_MAGNET_EXTRA = 34f

    // Universal sword hitbox thickness (same clash rule regardless of player/ring size)
    const val BLADE_HIT_RADIUS = 14f
    const val BASE_CLASH_COOLDOWN_SEC = 0.042f
    const val MIN_CLASH_COOLDOWN_SEC = 0.025f

    // Legacy fallback rate constant
    const val CLASH_SWORDS_PER_SEC = 12f

    /** Skill level drives starting sword count (clamped so spawns stay balanced). */
    fun computeStartingSwords(skillLevel: Int): Int {
        val bonus = (skillLevel.coerceAtLeast(1) - 1).coerceAtMost(7)
        return STARTING_SWORDS + bonus
    }

    /** Skill level drives orbit rotation speed (rad/sec). */
    fun computeOrbitSpeed(skillLevel: Int): Float {
        val lv = (skillLevel.coerceAtLeast(1) - 1).coerceAtMost(15)
        return RING_ROTATION_SPEED * (1f + lv * 0.045f)
    }

    /** Skill level drives base movement speed. */
    fun computeMoveSpeed(skillLevel: Int): Float {
        val lv = (skillLevel.coerceAtLeast(1) - 1).coerceAtMost(15)
        return BASE_MOVE_SPEED * (1f + lv * 0.025f)
    }

    /** Skill level drives dash burst speed multiplier. */
    fun computeDashSpeedMult(skillLevel: Int): Float {
        val lv = (skillLevel.coerceAtLeast(1) - 1).coerceAtMost(15)
        return DASH_SPEED_MULT * (1f + lv * 0.03f)
    }

    /** Skill level reduces dash cooldown for faster attack/evade recovery. */
    fun computeDashCooldown(skillLevel: Int): Float {
        val lv = (skillLevel.coerceAtLeast(1) - 1).coerceAtMost(12)
        return (DASH_COOLDOWN_SEC * (1f - lv * 0.035f)).coerceAtLeast(0.65f)
    }

    /** Skill level speeds up clash recovery between one-by-one sword disarms. */
    fun computeClashCooldown(skillLevel: Int): Float {
        val lv = (skillLevel.coerceAtLeast(1) - 1).coerceAtMost(12)
        return (BASE_CLASH_COOLDOWN_SEC - lv * 0.003f).coerceIn(MIN_CLASH_COOLDOWN_SEC, BASE_CLASH_COOLDOWN_SEC)
    }

    /** Skill level increases pickup magnet pull speed so skilled players reclaim scattered swords faster. */
    fun computeMagnetPullSpeed(player: SimPlayer, strength: Float): Float {
        val lv = (player.skillLevel.coerceAtLeast(1) - 1).coerceAtMost(15)
        val skillMult = 1f + lv * 0.045f
        return (240f + strength * 420f) * skillMult
    }

    /** Maximum reach from center to blade tip for broadphase culling. */
    fun computeOuterReach(player: SimPlayer): Float {
        return if (player.swordCount > 0) {
            player.ringRadius + UNIFORM_SWORD_LEN * 0.52f + BLADE_HIT_RADIUS
        } else {
            player.bodyRadius
        }
    }

    fun computeBodyRadius(swordCount: Int): Float {
        if (swordCount <= 0) return BASE_BODY_RADIUS
        val scaled = BASE_BODY_RADIUS + log10((swordCount + 1).toDouble()).toFloat() * BODY_LOG_SCALE
        return scaled.coerceIn(BASE_BODY_RADIUS, MAX_BODY_RADIUS)
    }

    fun computeRingRadius(swordCount: Int): Float {
        if (swordCount <= 0) return computeBodyRadius(0)
        val scaled = BASE_RING_RADIUS + log10((swordCount + 1).toDouble()).toFloat() * RING_LOG_SCALE
        val minClear = computeBodyRadius(swordCount) + UNIFORM_SWORD_LEN * 0.56f
        return max(minClear, scaled).coerceAtMost(MAX_RING_RADIUS)
    }

    fun computeVisualSwordCount(actualCount: Int): Int {
        return actualCount.coerceIn(0, MAX_VISUAL_SWORDS)
    }

    fun computeMagnetRadius(player: SimPlayer): Float {
        val skillExtra = (player.skillLevel.coerceAtLeast(1) - 1).coerceAtMost(12) * 5f
        return max(player.ringRadius, player.bodyRadius) + BASE_MAGNET_EXTRA + skillExtra
    }

    fun computeTargetCameraZoom(player: SimPlayer, isDemo: Boolean): Float {
        val baseZoom = if (isDemo) 1.02f else 1.10f
        val minZoom = if (isDemo) 0.56f else 0.48f
        val maxZoom = if (isDemo) 1.08f else 1.14f
        val radiusGrowth = (player.ringRadius - BASE_RING_RADIUS).coerceAtLeast(0f)
        val maxGrowth = (MAX_RING_RADIUS - BASE_RING_RADIUS).coerceAtLeast(1f)
        val t = (radiusGrowth / maxGrowth).coerceIn(0f, 1f)
        return (baseZoom - t * (baseZoom - minZoom)).coerceIn(minZoom, maxZoom)
    }

    /**
     * Recompute player radii, visual sword cap, and cached formatted count string
     * ONLY when swordCount actually changes (zero GC in normal frames).
     */
    fun syncPlayerGeometry(player: SimPlayer) {
        val count = player.swordCount.coerceAtLeast(0)
        player.swordCount = count
        if (count > player.maxBladesReached) player.maxBladesReached = count
        player.bodyRadius = computeBodyRadius(count)
        player.ringRadius = computeRingRadius(count)
        player.visualSwordCount = computeVisualSwordCount(count)
        if (player.cachedCountForValue != count) {
            player.cachedCountForValue = count
            player.cachedCountText = formatExactCount(count)
        }
    }

    fun formatExactCount(count: Int): String {
        if (count < 1000) return count.toString()
        val sb = StringBuilder(12)
        val s = count.toString()
        val len = s.length
        for (i in 0 until len) {
            sb.append(s[i])
            val rem = len - 1 - i
            if (rem > 0 && rem % 3 == 0) sb.append(',')
        }
        return sb.toString()
    }

    fun tryActivateDash(player: SimPlayer, inputX: Float, inputY: Float): Boolean {
        if (!player.alive || player.dashCooldown > 0f) return false
        player.dashCooldown = computeDashCooldown(player.skillLevel)
        player.dashTimer = DASH_DURATION_SEC
        val len = hypot(inputX, inputY)
        if (len > 0.1f) {
            player.dashDirX = inputX / len
            player.dashDirY = inputY / len
        } else {
            player.dashDirX = cos(player.aimAngle)
            player.dashDirY = sin(player.aimAngle)
        }
        return true
    }

    /**
     * Exact zero-allocation 2D point-to-segment distance squared.
     */
    fun pointToSegmentDistSq(
        px: Float, py: Float,
        ax: Float, ay: Float,
        bx: Float, by: Float
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val abLenSq = abx * abx + aby * aby
        if (abLenSq <= 0.0001f) {
            val dx = px - ax
            val dy = py - ay
            return dx * dx + dy * dy
        }
        val t = (((px - ax) * abx + (py - ay) * aby) / abLenSq).coerceIn(0f, 1f)
        val cx = ax + abx * t
        val cy = ay + aby * t
        val dx = px - cx
        val dy = py - cy
        return dx * dx + dy * dy
    }

    /**
     * Exact zero-allocation 2D segment-to-segment distance squared.
     * Used for universal blade-to-blade clash detection regardless of ring size.
     */
    fun segmentToSegmentDistSq(
        ax: Float, ay: Float, bx: Float, by: Float,
        cx: Float, cy: Float, dx: Float, dy: Float
    ): Float {
        val rX = bx - ax
        val rY = by - ay
        val sX = dx - cx
        val sY = dy - cy
        val rDotR = rX * rX + rY * rY
        val sDotS = sX * sX + sY * sY
        val tX = ax - cx
        val tY = ay - cy
        val f = sX * tX + sY * tY

        var s: Float
        var t: Float
        if (rDotR <= 1e-6f && sDotS <= 1e-6f) {
            return tX * tX + tY * tY
        }
        if (rDotR <= 1e-6f) {
            s = 0f
            t = (f / sDotS).coerceIn(0f, 1f)
        } else {
            val c = rX * tX + rY * tY
            if (sDotS <= 1e-6f) {
                t = 0f
                s = (-c / rDotR).coerceIn(0f, 1f)
            } else {
                val b = rX * sX + rY * sY
                val denom = rDotR * sDotS - b * b
                s = if (denom != 0f) ((b * f - c * sDotS) / denom).coerceIn(0f, 1f) else 0f
                t = (b * s + f) / sDotS
                if (t < 0f) {
                    t = 0f
                    s = (-c / rDotR).coerceIn(0f, 1f)
                } else if (t > 1f) {
                    t = 1f
                    s = ((b - c) / rDotR).coerceIn(0f, 1f)
                }
            }
        }
        val px = ax + rX * s
        val py = ay + rY * s
        val qx = cx + sX * t
        val qy = cy + sY * t
        val ex = px - qx
        val ey = py - qy
        return ex * ex + ey * ey
    }

    fun stepVelocity(
        curVx: Float,
        curVy: Float,
        dirX: Float,
        dirY: Float,
        targetSpeed: Float,
        hasInput: Boolean,
        dt: Float
    ): Pair<Float, Float> {
        var vx = curVx
        var vy = curVy
        if (hasInput) {
            val tvx = dirX * targetSpeed
            val tvy = dirY * targetSpeed
            val blend = min(1f, STEER_ACCEL * dt)
            vx += (tvx - vx) * blend
            vy += (tvy - vy) * blend
        } else {
            val damp = max(0f, 1f - STOP_FRICTION * dt)
            vx *= damp
            vy *= damp
        }
        return vx to vy
    }

    fun isSameTeam(a: SimPlayer, b: SimPlayer): Boolean {
        if (a.id === b.id || a.id == b.id) return true
        return a.isFriend && b.isFriend
    }
}
