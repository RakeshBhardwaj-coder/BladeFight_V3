package com.example

import com.example.engine.BladePhysics
import com.example.engine.LocalSimulation
import com.example.engine.SimCombatAndAi
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class BladeFightGameTest {

    @Test
    fun singleRingCapLogarithmicScalingAndDynamicCameraZoomWork() {
        val p = SimPlayer(id = "p1", name = "Scaler", isLocal = true)

        p.swordCount = 5
        BladePhysics.syncPlayerGeometry(p)
        val body5 = p.bodyRadius
        val ring5 = p.ringRadius
        val zoom5 = BladePhysics.computeTargetCameraZoom(p, isDemo = false)
        assertEquals(5, p.visualSwordCount)
        assertEquals("5", p.cachedCountText)

        p.swordCount = 1_250
        BladePhysics.syncPlayerGeometry(p)
        val body1250 = p.bodyRadius
        val ring1250 = p.ringRadius
        val zoom1250 = BladePhysics.computeTargetCameraZoom(p, isDemo = false)
        assertEquals(BladePhysics.MAX_VISUAL_SWORDS, p.visualSwordCount)
        assertEquals("1,250", p.cachedCountText)
        assertTrue(body1250 > body5)
        assertTrue(ring1250 > ring5)
        assertTrue(zoom1250 < zoom5)

        p.swordCount = 100_000
        BladePhysics.syncPlayerGeometry(p)
        val zoom100k = BladePhysics.computeTargetCameraZoom(p, isDemo = false)
        assertEquals(BladePhysics.MAX_VISUAL_SWORDS, p.visualSwordCount)
        assertEquals("100,000", p.cachedCountText)
        assertTrue(p.bodyRadius <= BladePhysics.MAX_BODY_RADIUS + 0.01f)
        assertTrue(p.ringRadius <= BladePhysics.MAX_RING_RADIUS + 0.01f)
        assertTrue(zoom100k in 0.48f..zoom1250)
    }

    @Test
    fun startMatchSpawnsFiveSwordsMagneticPullAndObjectPoolsStayBounded() {
        val sim = LocalSimulation(isDemo = false, mapId = "default_arena", maxBots = 8)
        sim.startNewMatch(
            playerName = "BladeHero",
            characterId = "crimson_knight",
            skinId = "molten_edge",
            colorTheme = "crimson",
            deathMessage = "GG!"
        )
        val local = sim.findLocalPlayer()!!
        assertEquals("BladeHero", local.name)
        assertEquals(BladePhysics.STARTING_SWORDS, local.swordCount)
        assertTrue(sim.players.size >= 5)

        // Isolate local player and spawn a loose sword & coin within magnet range
        sim.players.forEach {
            if (!it.isLocal) {
                it.alive = false
                it.aiRespawnTimer = 99f
            }
        }
        sim.pickups.forEach { it.active = false }
        local.x = 0f
        local.y = 0f
        val startSwords = local.swordCount
        val startCoins = local.coins

        val swDistX = local.bodyRadius + 55f
        val sw = sim.spawnPooledPickup(
            kind = PooledPickup.KIND_SWORD,
            startX = swDistX,
            startY = 0f,
            targetX = swDistX,
            targetY = 0f,
            value = 1
        )
        val cn = sim.spawnPooledPickup(
            kind = PooledPickup.KIND_COIN,
            startX = 0f,
            startY = local.bodyRadius + 38f,
            targetX = 0f,
            targetY = local.bodyRadius + 38f,
            value = 5
        )
        assertNotNull(sw)
        assertNotNull(cn)

        // Sword outside body collider MUST stay put (no auto-magnet pull)
        repeat(45) { sim.step(1f / 60f) }
        assertTrue(sw.active)
        assertEquals(swDistX, sw.x, 0.01f)
        assertEquals(startSwords, local.swordCount)
        assertTrue(local.coins >= startCoins + 5)

        // Walking player body directly onto sword picks it up immediately
        local.x = sw.x
        local.y = sw.y
        sim.step(1f / 60f)
        assertFalse(sw.active)
        assertEquals(startSwords + 1, local.swordCount)

        // Scattered sword bounces far outward and stops cleanly from linear damping
        val scattered = sim.spawnScatteredSword(0f, 0f, 1f, 0f, skinIdx = 0, pickupDelay = 0.45f)
        local.x = -1200f
        local.y = -1200f
        repeat(90) { sim.step(1f / 60f) }
        assertTrue(scattered.active)
        assertTrue(scattered.x > 120f)
        assertEquals(0f, scattered.z, 0.01f)
        assertEquals(0f, scattered.vx, 0.01f)
        assertEquals(0f, scattered.vy, 0.01f)

        // Object pools must never grow beyond fixed capacities even under heavy spawn pressure
        repeat(500) {
            sim.spawnPooledPickup(PooledPickup.KIND_SWORD, 0f, 0f, 0f, 0f, 1)
            sim.spawnPooledSparks(0f, 0f, 0xFFFFFFFF.toInt(), 4, 120f)
            sim.spawnPooledLabel(0f, 0f, "+1", 0xFFFFFFFF.toInt())
        }
        assertEquals(LocalSimulation.MAX_PICKUPS, sim.pickups.size)
        assertEquals(LocalSimulation.MAX_SPARKS, sim.sparks.size)
        assertEquals(LocalSimulation.MAX_LABELS, sim.labels.size)
    }

    @Test
    fun oneByOneAttritionScattersLootAndZeroSwordKoDropsCoinsAndSwords() {
        val sim = LocalSimulation(isDemo = false, mapId = "default_arena", maxBots = 4)
        sim.startNewMatch(
            playerName = "Duelist",
            characterId = "crimson_knight",
            skinId = "molten_edge",
            colorTheme = "crimson",
            deathMessage = "GG",
            skillLevel = 2
        )
        val a = sim.findLocalPlayer()!!
        val b = sim.players.first { !it.isLocal }
        a.spawnProtectTimer = 0f
        b.spawnProtectTimer = 0f
        a.skillLevel = 2
        b.skillLevel = 2
        a.swordCount = 10
        b.swordCount = 10
        b.coins = 25
        BladePhysics.syncPlayerGeometry(a)
        BladePhysics.syncPlayerGeometry(b)

        // Align opposing blades directly toward each other so segments touch
        sim.pickups.forEach { it.active = false }
        a.x = 0f
        a.y = 0f
        a.orbitPhase = 0f
        b.x = a.ringRadius + b.ringRadius + BladePhysics.UNIFORM_SWORD_LEN - 12f
        b.y = 0f
        b.orbitPhase = Math.PI.toFloat()

        // Single immediate clash disarms 1 sword each (not all at once!) and launches them with bounce physics
        SimCombatAndAi.resolveSwordCombat(sim, 1f / 60f)
        assertEquals(9, a.swordCount)
        assertEquals(9, b.swordCount)
        val bounced = sim.pickups.filter { it.active && it.kind == PooledPickup.KIND_SWORD }
        assertEquals(2, bounced.size)
        assertTrue(bounced.all { it.z > 0f && it.vz > 0f && (it.vx != 0f || it.vy != 0f) })

        // Verify bounce settles back to ground (z == 0) after stepping simulation
        sim.players.forEach {
            if (!it.isLocal) {
                it.alive = false
                it.aiRespawnTimer = 99f
            }
        }
        a.x = 1200f
        a.y = 1200f
        repeat(90) { sim.step(1f / 60f) }
        assertTrue(sim.pickups.any { it.active && it.kind == PooledPickup.KIND_SWORD && it.z == 0f })

        // At 0 swords, an opposing blade touching the defenseless body lands the KO immediately
        sim.pickups.forEach { it.active = false }
        a.x = 0f
        a.y = 0f
        a.orbitPhase = 0f
        a.swordCount = 6
        b.alive = true
        b.swordCount = 0
        b.coins = 40
        BladePhysics.syncPlayerGeometry(a)
        BladePhysics.syncPlayerGeometry(b)
        b.x = a.ringRadius + BladePhysics.UNIFORM_SWORD_LEN * 0.5f + b.bodyRadius - 6f
        b.y = 0f

        SimCombatAndAi.resolveSwordCombat(sim, 1f / 60f)
        assertFalse(b.alive)
        assertTrue(b.deathAnimTimer > 0f)
        assertEquals(1, a.kills)
        val lootSwords = sim.pickups.count { it.active && it.kind == PooledPickup.KIND_SWORD }
        val lootCoins = sim.pickups.count { it.active && it.kind == PooledPickup.KIND_COIN }
        assertTrue(lootSwords >= BladePhysics.STARTING_SWORDS)
        assertTrue(lootCoins > 0)
    }

    @Test
    fun universalBladeCollisionAndSkillBasedResolutionWork() {
        // Skill level drives starting swords, orbit speed, move speed, dash speed, and dash cooldown
        assertTrue(BladePhysics.computeStartingSwords(8) > BladePhysics.computeStartingSwords(1))
        assertTrue(BladePhysics.computeOrbitSpeed(8) > BladePhysics.computeOrbitSpeed(1))
        assertTrue(BladePhysics.computeMoveSpeed(8) > BladePhysics.computeMoveSpeed(1))
        assertTrue(BladePhysics.computeDashSpeedMult(8) > BladePhysics.computeDashSpeedMult(1))
        assertTrue(BladePhysics.computeDashCooldown(8) < BladePhysics.computeDashCooldown(1))

        val sim = LocalSimulation(isDemo = false, mapId = "default_arena", maxBots = 4)
        sim.startNewMatch(
            playerName = "Master",
            characterId = "crimson_knight",
            skinId = "royal_gold",
            colorTheme = "crimson",
            deathMessage = "GG",
            skillLevel = 8
        )
        val master = sim.findLocalPlayer()!!
        val rookie = sim.players.first { !it.isLocal }
        master.spawnProtectTimer = 0f
        rookie.spawnProtectTimer = 0f
        master.skillLevel = 8
        rookie.skillLevel = 1

        // 1) Universal sword collision: tiny 1-sword rookie touching huge 100-sword master triggers clash immediately
        master.swordCount = 100
        rookie.swordCount = 1
        BladePhysics.syncPlayerGeometry(master)
        BladePhysics.syncPlayerGeometry(rookie)
        master.x = 0f
        master.y = 0f
        master.orbitPhase = 0f
        rookie.x = master.ringRadius + BladePhysics.UNIFORM_SWORD_LEN + rookie.ringRadius - 10f
        rookie.y = 0f
        rookie.orbitPhase = Math.PI.toFloat()

        sim.pickups.forEach { it.active = false }
        SimCombatAndAi.resolveSwordCombat(sim, 1f / 60f)
        // Rookie immediately loses their single sword; higher-skill master retains their blade on clash #1!
        assertEquals(0, rookie.swordCount)
        assertEquals(100, master.swordCount)
        assertEquals(1, sim.pickups.count { it.active && it.kind == PooledPickup.KIND_SWORD })

        // 2) Repeated clashes still disarm higher-skill fighter periodically (never invincible)
        rookie.swordCount = 6
        BladePhysics.syncPlayerGeometry(rookie)
        repeat(6) {
            master.clashCooldown = 0f
            rookie.clashCooldown = 0f
            master.x = 0f
            master.y = 0f
            rookie.x = master.ringRadius + BladePhysics.UNIFORM_SWORD_LEN + rookie.ringRadius - 10f
            rookie.y = 0f
            SimCombatAndAi.resolveSwordCombat(sim, 1f / 60f)
        }
        assertEquals(0, rookie.swordCount)
        assertTrue(master.swordCount in 95..99)
    }

    @Test
    fun safeSpawnStaysOutsideEnemyRingsAndCrownTracksLeader() {
        val sim = LocalSimulation(isDemo = false, mapId = "default_arena", maxBots = 6)
        sim.startNewMatch(
            playerName = "Titan",
            characterId = "crimson_knight",
            skinId = "royal_gold",
            colorTheme = "crimson",
            deathMessage = "GG"
        )
        val local = sim.findLocalPlayer()!!
        local.x = 0f
        local.y = 0f
        local.swordCount = 200
        BladePhysics.syncPlayerGeometry(local)

        val giantReach = local.ringRadius + BladePhysics.UNIFORM_SWORD_LEN * 0.55f
        repeat(15) {
            val pt = sim.findSafeSpawnPosition(spawningRingRadius = BladePhysics.BASE_RING_RADIUS, preferNear = null)
            val dist = hypot(pt.first - local.x, pt.second - local.y)
            assertTrue(dist > giantReach)
        }

        // Step once to update leader Crown & leaderboard
        sim.step(1f / 60f)
        val hud = sim.getHudSnapshot()
        assertTrue(local.isKing)
        assertTrue(hud.isKing)
        assertEquals(1, hud.rank)
        assertEquals("200", hud.formattedSwordCount)
        assertTrue(hud.topLeaders.first().isKing)
        assertEquals("Titan", hud.topLeaders.first().name)
    }

    @Test
    fun botAiMovesToLootChasesWeakerAndFleesStronger() {
        val sim = LocalSimulation(isDemo = false, mapId = "default_arena", maxBots = 4)
        sim.startNewMatch(
            playerName = "Player",
            characterId = "crimson_knight",
            skinId = "molten_edge",
            colorTheme = "crimson",
            deathMessage = "GG"
        )
        val local = sim.findLocalPlayer()!!
        val bot = sim.players.first { !it.isLocal }
        sim.players.forEach {
            if (it.id != local.id && it.id != bot.id) {
                it.alive = false
                it.aiRespawnTimer = 99f
            }
        }

        // Clear spawn protection so AI reacts immediately
        local.spawnProtectTimer = 0f
        bot.spawnProtectTimer = 0f

        // 1) Bot with fewer swords flees a giant threat nearby (+x)
        local.x = 0f
        local.y = 0f
        local.swordCount = 80
        BladePhysics.syncPlayerGeometry(local)

        bot.x = 260f
        bot.y = 0f
        bot.swordCount = 3
        BladePhysics.syncPlayerGeometry(bot)
        bot.aiDirTimer = 0f
        bot.vx = 0f
        bot.vy = 0f
        SimCombatAndAi.updateBots(sim, 0.05f)
        assertTrue("Expected fleeing bot targetX > bot.x, got ${bot.aiTargetX}", bot.aiTargetX > bot.x)
        sim.step(1f / 60f)
        assertTrue("Expected fleeing bot to move away (+x), got vx=${bot.vx}", bot.vx > 0f)

        // 2) Bot with big advantage chases weaker player (-x)
        local.swordCount = 2
        BladePhysics.syncPlayerGeometry(local)
        bot.x = 260f
        bot.y = 0f
        bot.swordCount = 40
        BladePhysics.syncPlayerGeometry(bot)
        bot.aiDirTimer = 0f
        bot.vx = 0f
        bot.vy = 0f
        SimCombatAndAi.updateBots(sim, 0.05f)
        assertEquals(local.x, bot.aiTargetX, 1f)
        sim.step(1f / 60f)
        assertTrue("Expected chasing bot to move toward (-x), got vx=${bot.vx}", bot.vx < 0f)

        // 3) Bot with no threats/prey nearby targets a loose sword pickup
        local.alive = false
        local.aiRespawnTimer = 99f
        sim.pickups.forEach { it.active = false }
        sim.spawnPooledPickup(PooledPickup.KIND_SWORD, 420f, 120f, 420f, 120f, value = 1)
        bot.aiDirTimer = 0f
        sim.step(1f / 60f)
        assertEquals(420f, bot.aiTargetX, 1f)
        assertEquals(120f, bot.aiTargetY, 1f)
    }

    @Test
    fun boostDashPhysicsAndDefaultLandscapeBluetoothSyncWork() {
        val settings = PlayerSettings()
        assertEquals("landscape", settings.orientationPref)

        val player = SimPlayer(id = "p1", name = "Dasher", isLocal = true, boostEnergy = 100f)
        assertTrue(BladePhysics.tryActivateDash(player, 1f, 0f))
        assertTrue(player.dashTimer > 0f)
        assertTrue(player.dashCooldown > 0f)
        assertFalse(BladePhysics.tryActivateDash(player, 1f, 0f))

        val sim = LocalSimulation(isDemo = false, mapId = "default_arena", maxBots = 6)
        sim.startNewMatch(
            playerName = "Host",
            characterId = "crimson_knight",
            skinId = "molten_edge",
            colorTheme = "crimson",
            deathMessage = "GG"
        )
        val pkt = com.example.multiplayer.BtGamePacket.PlayerState(
            x = 120f,
            y = -80f,
            vx = 200f,
            vy = 40f,
            aimAngle = 0.4f,
            swordCount = 12,
            score = 450,
            kills = 3,
            alive = true,
            boosting = true,
            dashing = false,
            parrying = false,
            skinId = "glacial_pike",
            name = "PixelFriend"
        )
        sim.upsertRemotePeer(pkt, coopAllies = true)
        val peer = sim.players.find { it.isRemotePeer }
        assertNotNull(peer)
        assertEquals("PixelFriend", peer?.name)
        assertTrue(peer?.isFriend == true)
        assertEquals(12, peer?.swordCount)
        assertEquals("PixelFriend", sim.getHudSnapshot().btPeerName)

        sim.removeRemotePeer()
        assertNull(sim.players.find { it.isRemotePeer })
        assertNull(sim.getHudSnapshot().btPeerName)
    }

    @Test
    fun progressionLevelAndXpCurvesWork() {
        val lv1 = ProgressionSystem.computeLevelState(0)
        assertEquals(1, lv1.level)
        assertEquals(0, lv1.xpIntoLevel)
        assertEquals(100, lv1.xpNeededForNext)

        val lv2 = ProgressionSystem.computeLevelState(100)
        assertEquals(2, lv2.level)
        assertEquals(0, lv2.xpIntoLevel)
        assertEquals(165, lv2.xpNeededForNext)

        val bonusXp = ProgressionSystem.computePurchaseProgressionXp(500)
        assertTrue(bonusXp >= 200)
    }

    @Test
    fun rewardedAdEscalationAndStrictSingleLevelUpWork() {
        val defaults = PlayerSettings()
        assertTrue(defaults.musicEnabled)
        assertTrue(defaults.musicVolume in 0.35f..0.50f)
        assertTrue(defaults.sfxVolume >= 0.80f)

        assertEquals(250, ProgressionSystem.nextRewardedCoinAmount(0))
        assertEquals(500, ProgressionSystem.nextRewardedCoinAmount(1))
        assertEquals(750, ProgressionSystem.nextRewardedCoinAmount(2))

        val lv1 = PlayerProfile(accountLevel = 1, xp = 0)
        val lv2 = ProgressionSystem.advanceExactlyOneLevel(lv1)
        assertEquals(2, lv2.accountLevel)
        assertEquals(ProgressionSystem.getTotalXpForLevel(2), lv2.xp)

        assertEquals(250, ProgressionSystem.swordUpgradeCost(0))
        assertEquals(600, ProgressionSystem.swordUpgradeCost(1))
    }

    @Test
    fun swordProgressionGatesWorkCorrectly() {
        val tier2 = GameCatalog.SWORD_SKINS[1]
        val tier3 = GameCatalog.SWORD_SKINS[2]
        val tier4 = GameCatalog.SWORD_SKINS[3]

        val fresh = PlayerProfile(accountLevel = 1, unlockedSkins = setOf("molten_edge"), swordUpgrades = emptyMap())
        assertFalse(ProgressionSystem.checkSwordUnlockEligibility(fresh, tier2).canUnlock)
        assertFalse(ProgressionSystem.checkSwordUnlockEligibility(fresh, tier3).canUnlock)

        val upgradedT1 = fresh.copy(accountLevel = 2, swordUpgrades = mapOf("molten_edge" to 1))
        assertTrue(ProgressionSystem.checkSwordUnlockEligibility(upgradedT1, tier2).canUnlock)

        val lowLevelForT4 = PlayerProfile(
            accountLevel = 3,
            unlockedSkins = setOf("molten_edge", "silver_cutlass", "glacial_fang"),
            swordUpgrades = mapOf("molten_edge" to 1, "silver_cutlass" to 1, "glacial_fang" to 1)
        )
        assertFalse(ProgressionSystem.checkSwordUnlockEligibility(lowLevelForT4, tier4).canUnlock)
        assertTrue(ProgressionSystem.checkSwordUnlockEligibility(lowLevelForT4.copy(accountLevel = 5), tier4).canUnlock)
    }

    @Test
    fun dailyStreakRewardsUnlockFaceSwordAndResetOnMissedDayWork() {
        assertEquals("default_arena", GameCatalog.ARENA_MAPS.first().id)
        assertEquals("", GameCatalog.ARENA_MAPS.first().assetFile)
        assertTrue(GameCatalog.SWORD_SKINS.last().unlockCoins >= 300_000)
        assertTrue(GameCatalog.CHARACTERS.last().unlockCoins >= 60_000)
        assertTrue(GameCatalog.getKillGratitude(3, combo = 3).contains("TRIPLE KILL", ignoreCase = true))

        var profile = PlayerProfile(coins = 0)
        val day0 = 20_000L

        val r1 = ProgressionSystem.claimDailyReward(profile, day0)!!
        assertEquals(200, r1.coinsAwarded)
        assertEquals(1, r1.profile.dailyStreakDay)
        assertNull(ProgressionSystem.claimDailyReward(r1.profile, day0))
        profile = r1.profile

        val r2 = ProgressionSystem.claimDailyReward(profile, day0 + 1L)!!
        assertEquals(300, r2.coinsAwarded)
        profile = r2.profile

        val r3 = ProgressionSystem.claimDailyReward(profile, day0 + 2L)!!
        assertEquals(35, r3.unlockedFaceIndex)
        assertTrue(35 in r3.profile.unlockedFaces)
        profile = r3.profile

        val r4 = ProgressionSystem.claimDailyReward(profile, day0 + 3L)!!
        assertEquals(450, r4.coinsAwarded)
        profile = r4.profile

        val r5 = ProgressionSystem.claimDailyReward(profile, day0 + 4L)!!
        assertEquals(36, r5.unlockedFaceIndex)
        profile = r5.profile

        val r6 = ProgressionSystem.claimDailyReward(profile, day0 + 5L)!!
        assertEquals(600, r6.coinsAwarded)
        profile = r6.profile

        val r7 = ProgressionSystem.claimDailyReward(profile, day0 + 6L)!!
        assertEquals(37, r7.unlockedFaceIndex)
        assertEquals(7, r7.profile.dailyStreakDay)

        val brokenStatus = ProgressionSystem.getDailyStreakStatus(r3.profile, day0 + 5L)
        assertTrue(brokenStatus.streakBroken)
        assertEquals(1, brokenStatus.currentDay)
    }
}
